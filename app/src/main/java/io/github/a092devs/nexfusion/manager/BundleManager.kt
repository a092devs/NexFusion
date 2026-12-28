package io.github.a092devs.nexfusion.manager

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import io.github.libxposed.service.XposedService
import io.github.a092devs.nexfusion.AppPatchInfo
import io.github.a092devs.nexfusion.core.BundleClassLoader
import io.github.a092devs.nexfusion.core.BundleManifest
import io.github.a092devs.nexfusion.core.BundleParentClassLoader
import io.github.a092devs.nexfusion.core.BundleRegistry
import io.github.a092devs.nexfusion.core.InstalledBundle
import io.github.a092devs.nexfusion.core.InvalidBundleException
import io.github.a092devs.nexfusion.core.PrefKeys
import io.github.a092devs.nexfusion.core.XposedDexRemapper
import io.github.a092devs.nexfusion.core.getOrDefault
import java.io.File
import java.io.FileInputStream
import java.io.FileNotFoundException
import java.io.FileOutputStream
import java.io.InputStream
import java.security.MessageDigest
import java.util.concurrent.ConcurrentHashMap

/**
 * Installs, updates and removes patch bundles.
 *
 * Bundle APKs are stored twice: as a remote file of the Xposed service, which hooked apps read,
 * and in the manager's own storage, from which the manager lists their patches.
 *
 * Offline resilience: reads from local preferences when the XposedService is inactive.
 */
class BundleManager(private val context: Context, private val service: XposedService? = null) {
    private val localPrefs get() = context.getSharedPreferences(PrefKeys.BUNDLES_GROUP, Context.MODE_PRIVATE)
    private val registryPrefs get() = service?.takeIf {
        runCatching { it.getRemotePreferences(PrefKeys.BUNDLES_GROUP) }.isSuccess
    }?.getRemotePreferences(PrefKeys.BUNDLES_GROUP)

    private val localDir get() = File(context.filesDir, "bundles").apply { mkdirs() }

    val installed: List<InstalledBundle>
        get() {
            val remote = registryPrefs?.let { runCatching { BundleRegistry.read(it) }.getOrNull() }
            val baseList = if (remote != null) {
                // Sync to local preferences for offline access
                BundleRegistry.write(localPrefs, remote)
                remote
            } else {
                BundleRegistry.read(localPrefs)
            }

            var changed = false
            val refreshed = baseList.map { bundle ->
                val localFile = File(localDir, bundle.fileName)
                if (localFile.exists() && localFile.length() > 0L) {
                    val freshDesc = runCatching {
                        BundleManifest.read(context.packageManager, localFile).description
                    }.getOrNull()
                    if (!freshDesc.isNullOrEmpty() && freshDesc != bundle.description) {
                        changed = true
                        bundle.copy(description = freshDesc)
                    } else bundle
                } else bundle
            }

            if (changed) {
                registryPrefs?.let { runCatching { BundleRegistry.write(it, refreshed) } }
                BundleRegistry.write(localPrefs, refreshed)
            }

            return refreshed
        }

    /**
     * Cleans up stale/orphan bundle files in the local bundles directory that are
     * not associated with any actively registered bundle.
     */
    fun pruneOrphanBundles() {
        synchronized(installLock) {
            val validFileNames = runCatching {
                val fromInstalled = installed.map { it.fileName }
                val fromLocal = BundleRegistry.read(localPrefs).map { it.fileName }
                (fromInstalled + fromLocal).toSet()
            }.getOrDefault(emptySet())
            if (validFileNames.isEmpty()) return@synchronized
            localDir.listFiles()?.forEach { file ->
                if (file.isFile && file.name !in validFileNames && !file.name.endsWith(".tmp")) {
                    file.setWritable(true)
                    if (!file.delete()) {
                        runCatching {
                            Runtime.getRuntime().exec(arrayOf("su", "-c", "rm -f '${file.absolutePath}'")).waitFor()
                        }
                    }
                }
            }
        }
    }

    /**
     * Checks if a NexFusion patches bundle is installed on the system as an APK with a strictly
     * newer versionCode or if it is missing from installed bundles and has not been explicitly uninstalled.
     */
    fun syncInstalledSystemPackage(): InstalledBundle? {
        val candidates = listOf(
            "io.github.a092devs.nexfusion.patches",
            "io.github.a092devs.nexfusion",
            "io.github.a092devs.nexfusion.patches",
        )
        for (pkgName in candidates) {
            val sysPkg = runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    context.packageManager.getPackageInfo(pkgName, PackageManager.PackageInfoFlags.of(PackageManager.GET_META_DATA.toLong()))
                } else {
                    @Suppress("DEPRECATION")
                    context.packageManager.getPackageInfo(pkgName, PackageManager.GET_META_DATA)
                }
            }.getOrNull() ?: continue

            val appInfo = sysPkg.applicationInfo ?: continue
            val meta = appInfo.metaData
            if (meta == null || !meta.containsKey(BundleManifest.META_ENTRY)) continue

            val sourceDir = appInfo.publicSourceDir ?: appInfo.sourceDir ?: continue
            val sysApk = File(sourceDir)
            if (!sysApk.exists()) continue

            val sysVersionCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) sysPkg.longVersionCode else @Suppress("DEPRECATION") sysPkg.versionCode.toLong()
            val currentList = installed
            val existing = currentList.find { it.id == pkgName }

            // If the bundle is not currently installed, verify if the user explicitly uninstalled it
            if (existing == null) {
                val uninstalledCode = localPrefs.getLong("uninstalled_${sysPkg.packageName}_code", -1L)
                val uninstalledTime = localPrefs.getLong("uninstalled_${sysPkg.packageName}_time", -1L)
                if (uninstalledCode != -1L && sysVersionCode <= uninstalledCode && sysApk.lastModified() <= uninstalledTime) {
                    continue
                }
                val installed = runCatching {
                    sysApk.inputStream().use { stream ->
                        install(stream, "default")
                    }
                }.getOrNull()
                if (installed != null) return installed
                continue
            }

            // Bundle is already installed: only upgrade from system package if the system APK is strictly NEWER,
            // or if the existing local file is missing/empty, or if reinstalled with newer modification time and different size.
            val existingFile = File(localDir, existing.fileName)
            val fileMissing = !existingFile.exists() || existingFile.length() == 0L
            val sysIsNewer = sysVersionCode > existing.versionCode
            val apkUpdated = sysVersionCode == existing.versionCode && existingFile.exists() &&
                (sysApk.lastModified() > existingFile.lastModified() || sysApk.length() != existingFile.length())

            if (fileMissing || sysIsNewer || apkUpdated) {
                val updated = runCatching {
                    sysApk.inputStream().use { stream ->
                        install(stream, existing.sourceId ?: "default")
                    }
                }.getOrNull()
                if (updated != null) return updated
            }
        }
        return null
    }

    fun updateInstalled(bundles: List<InstalledBundle>) {
        registryPrefs?.let { runCatching { BundleRegistry.write(it, bundles) } }
        BundleRegistry.write(localPrefs, bundles)
    }

    /**
     * Synchronizes local bundles and their APK files to the XposedService remote storage.
     * Ensures target hooked processes can access bundle APKs and registry metadata.
     */
    fun syncToService() {
        val svc = service ?: return
        val current = installed
        if (current.isNotEmpty()) {
            registryPrefs?.let { runCatching { BundleRegistry.write(it, current) } }
            for (bundle in current) {
                val localFile = File(localDir, bundle.fileName)
                if (localFile.exists() && localFile.length() > 0L) {
                    runCatching {
                        svc.openRemoteFile(bundle.fileName).use { pfd ->
                            if (pfd.statSize == 0L || pfd.statSize != localFile.length()) {
                                FileOutputStream(pfd.fileDescriptor).use { output ->
                                    output.channel.truncate(0)
                                    localFile.inputStream().use { it.copyTo(output) }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    private val installLock = Any()

    /** Installs or updates a bundle. Blocking; call off the main thread. */
    fun install(
        input: InputStream,
        sourceId: String?,
        totalBytes: Long = -1L,
        expectedSha256: String? = null,
        maxBytes: Long = SourceClient.MAX_BUNDLE_BYTES,
        enforceSignerMatch: Boolean = (sourceId != null),
        onProgress: ((downloaded: Long, total: Long) -> Unit)? = null,
    ): InstalledBundle = synchronized(installLock) {
        if (totalBytes > maxBytes) {
            throw InvalidBundleException("Bundle too large ($totalBytes bytes; max $maxBytes)")
        }
        // Clean up any stale temporary bundle downloads older than 5 minutes
        context.cacheDir?.listFiles()?.forEach { file ->
            if (file.isFile && (file.name.endsWith(".tmp") || (file.name.startsWith("bundle") && file.name.endsWith(".apk")))) {
                if (System.currentTimeMillis() - file.lastModified() > 5 * 60 * 1000L) {
                    file.delete()
                }
            }
        }
        val tmp = File.createTempFile("bundle", ".apk", context.cacheDir)
        var createdLocal: File? = null
        try {
            val digest = MessageDigest.getInstance("SHA-256")
            tmp.outputStream().use { output ->
                val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                var downloaded = 0L
                while (true) {
                    val read = input.read(buffer)
                    if (read < 0) break
                    downloaded += read
                    if (downloaded > maxBytes) {
                        throw InvalidBundleException("Bundle exceeded maximum allowed size ($maxBytes bytes)")
                    }
                    digest.update(buffer, 0, read)
                    output.write(buffer, 0, read)
                    onProgress?.invoke(downloaded, totalBytes)
                }
            }
            val fullHash = digest.digest().joinToString("") { "%02x".format(it) }
            if (!expectedSha256.isNullOrBlank() && !fullHash.equals(expectedSha256.trim(), ignoreCase = true)) {
                throw InvalidBundleException("Bundle checksum mismatch (expected ${expectedSha256.take(12)}, got ${fullHash.take(12)})")
            }
            val hash = fullHash.take(16)

            val manifest = BundleManifest.read(context.packageManager, tmp)
            if (manifest.id.contains("..") || manifest.id.contains("/") || manifest.id.contains("\\") || !manifest.id.matches(Regex("^[a-zA-Z0-9_.]+$"))) {
                throw InvalidBundleException("Invalid bundle ID: ${manifest.id}")
            }
            val compatibilityWarning = manifest.checkCompatibilityWarning()

            var clash = installed.find {
                it.id != manifest.id && manifest.resourcePackageId != 0 && it.resourcePackageId == manifest.resourcePackageId
            }
            var migratedClash: InstalledBundle? = null
            // A source that renamed its bundle, or seamless migration from legacy/modern bundle IDs:
            val isRenamedMigration = clash != null && (
                clash.name.equals(manifest.name, ignoreCase = true) ||
                (clash.id.startsWith("io.github.nexfusion") && manifest.id.startsWith("io.github.a092devs.nexfusion")) ||
                (clash.id.startsWith("io.github.a092devs.nexfusion") && manifest.id.startsWith("io.github.nexfusion")) ||
                (sourceId != null && (clash.sourceId == sourceId || clash.sourceId == null || clash.sourceId == "default")) ||
                (clash.sourceId == "default" || sourceId == "default")
            )
            if (isRenamedMigration) {
                migratedClash = clash
                clash = null
            }
            if (clash != null) throw InvalidBundleException(
                "${manifest.name} uses the resource package id 0x%02x of ${clash.name}; both cannot be installed."
                    .format(manifest.resourcePackageId)
            )
            val fileName = "${manifest.id}-$hash.apk"
            val local = File(localDir, fileName)
            val localExistedBefore = local.exists()
            if (!localExistedBefore || local.length() != tmp.length()) {
                if (localExistedBefore) local.setWritable(true)
                tmp.copyTo(local, overwrite = true)
                if (!localExistedBefore) createdLocal = local
            }
            // Fails here, before anything is published or old bundle removed, if the bundle's code cannot be loaded.
            val apps = loadApps(local, manifest.entryClass)

            service?.let { svc ->
                runCatching {
                    svc.openRemoteFile(fileName).use { pfd ->
                        FileOutputStream(pfd.fileDescriptor).use { output ->
                            output.channel.truncate(0)
                            local.inputStream().use { it.copyTo(output) }
                        }
                    }
                }
            }

            val previous = installed.find { it.id == manifest.id } ?: migratedClash
            if (enforceSignerMatch &&
                previous != null &&
                previous.signingCertSha256.isNotEmpty() &&
                manifest.signingCertSha256.isNotEmpty() &&
                !previous.signingCertSha256.equals(manifest.signingCertSha256, ignoreCase = true)
            ) {
                throw InvalidBundleException(
                    "Signing certificate mismatch for ${manifest.name}. Uninstall the existing bundle first if you trust the new signer."
                )
            }
            val bundle = InstalledBundle(
                id = manifest.id,
                name = manifest.name,
                version = manifest.version,
                versionCode = manifest.versionCode,
                author = manifest.author,
                description = manifest.description,
                fileName = fileName,
                enabled = previous?.enabled ?: true,
                sourceId = sourceId ?: previous?.sourceId,
                apps = apps.associate { it.packageName to it.appName },
                resourcePackageId = manifest.resourcePackageId,
                compatibilitySeries = manifest.compatibilitySeries,
                minManagerVersion = manifest.minManagerVersion,
                maxManagerVersion = manifest.maxManagerVersion,
                compatibilityWarning = compatibilityWarning,
                signingCertSha256 = manifest.signingCertSha256,
                targets = apps.filter { it.targets.isNotEmpty() }.associate { it.packageName to it.targets },
                appIconColors = apps.mapNotNull { app -> app.appIconColor?.let { app.packageName to it } }.toMap(),
            )
            val updated = installed.filter { it.id != bundle.id && it.id != migratedClash?.id } + bundle

            registryPrefs?.let { BundleRegistry.write(it, updated) }
            BundleRegistry.write(localPrefs, updated)

            // Clear uninstalled marker for this bundle ID
            localPrefs.edit()
                .remove("uninstalled_${manifest.id}_code")
                .remove("uninstalled_${manifest.id}_time")
                .apply()

            if (migratedClash != null && migratedClash.fileName != fileName) deleteFiles(migratedClash.fileName)
            if (previous != null && previous !== migratedClash && previous.fileName != fileName) deleteFiles(previous.fileName)
            createdLocal = null
            pruneOrphanBundles()
            return@synchronized bundle
        } catch (t: Throwable) {
            createdLocal?.delete()
            throw t
        } finally {
            tmp.delete()
        }
    }

    fun uninstall(bundle: InstalledBundle) {
        val updated = installed.filter { it.id != bundle.id }
        registryPrefs?.let { BundleRegistry.write(it, updated) }
        BundleRegistry.write(localPrefs, updated)
        deleteFiles(bundle.fileName)

        // Record that this bundle was explicitly uninstalled by the user
        // so syncInstalledSystemPackage does not immediately resurrect it.
        localPrefs.edit()
            .putLong("uninstalled_${bundle.id}_code", bundle.versionCode)
            .putLong("uninstalled_${bundle.id}_time", System.currentTimeMillis())
            .apply()

        pruneOrphanBundles()

        // If the uninstalled bundle is also installed on the system as an APK, remove it via root if available
        if (bundle.id == "io.github.a092devs.nexfusion.patches" || bundle.id == "io.github.a092devs.nexfusion.patches") {
            if (bundle.id.matches(Regex("^[a-zA-Z0-9_.]+$"))) {
                runCatching {
                    Runtime.getRuntime().exec(arrayOf("su", "-c", "pm uninstall ${bundle.id}")).waitFor()
                }
            }
        }
    }

    fun setEnabled(bundle: InstalledBundle, enabled: Boolean) {
        val updated = installed.map {
            if (it.id == bundle.id) it.copy(enabled = enabled) else it
        }
        registryPrefs?.let { BundleRegistry.write(it, updated) }
        BundleRegistry.write(localPrefs, updated)
    }

    val ignoredPackages: Set<String>
        get() {
            val remote = registryPrefs?.let { runCatching { it.getStringSet(PrefKeys.IGNORED_PACKAGES, null) }.getOrNull() }
            return remote ?: localPrefs.getStringSet(PrefKeys.IGNORED_PACKAGES, null) ?: io.github.a092devs.nexfusion.updates.AppSettings(context).ignoredPackages
        }

    fun setPackageIgnored(packageName: String, ignored: Boolean) {
        val current = ignoredPackages.toMutableSet()
        if (ignored) current.add(packageName) else current.remove(packageName)
        localPrefs.edit().putStringSet(PrefKeys.IGNORED_PACKAGES, current).apply()
        registryPrefs?.let { runCatching { it.edit().putStringSet(PrefKeys.IGNORED_PACKAGES, current).apply() } }
        io.github.a092devs.nexfusion.updates.AppSettings(context).setPackageIgnored(packageName, ignored)
    }

    /**
     * Installed apps patched by enabled bundles that are not yet in the module scope.
     *
     * Apps that are not installed or explicitly excluded/ignored by the user are left out.
     */
    fun missingScope(): List<String> {
        val svc = service ?: return emptyList()
        val scope = runCatching { svc.scope.toSet() }.getOrDefault(emptySet())
        val ignored = ignoredPackages
        return installed.filter { it.enabled }.flatMap { it.apps.keys }.distinct()
            .filter { it !in scope && isInstalled(it) && it !in ignored }
    }

    /**
     * Packages currently in LSPosed scope that are no longer supported by any enabled bundle,
     * have been explicitly excluded by the user, or have been uninstalled from the device.
     */
    fun staleScope(): List<String> {
        val svc = service ?: return emptyList()
        val enabledBundles = installed.filter { it.enabled }
        val supported = if (enabledBundles.isEmpty()) {
            emptySet()
        } else {
            enabledBundles.flatMap { it.apps.keys }.toSet() - ignoredPackages
        }
        val scope = runCatching { svc.scope }.getOrDefault(emptyList())
        return scope.filter { pkg ->
            pkg != context.packageName &&
                (pkg !in supported || !io.github.a092devs.nexfusion.core.discovery.AppDiscovery.isInstalledAnywhere(context, pkg))
        }
    }

    /**
     * Attempts to remove [packages] from the module scope via [XposedService.removeScope].
     * Returns any packages that remain in scope (e.g. if the framework does not support automatic removal).
     */
    fun removeScope(packages: List<String>): List<String> {
        if (packages.isEmpty()) return emptyList()
        val svc = service ?: return packages
        runCatching { svc.removeScope(packages) }
        val remaining = runCatching { svc.scope.toSet() }.getOrDefault(emptySet())
        return packages.filter { it in remaining }
    }

    private fun isInstalled(packageName: String) =
        io.github.a092devs.nexfusion.core.discovery.AppDiscovery.queryPackage(context, packageName).isInstalled

    fun requestScope(packages: List<String>, onResult: (String) -> Unit) {
        val svc = service ?: run {
            onResult("Xposed framework service is currently inactive")
            return
        }
        runCatching {
            svc.requestScope(packages, object : XposedService.OnScopeEventListener {
                override fun onScopeRequestApproved(approved: List<String>) {
                    val message = when {
                        approved.isEmpty() -> "Scope updated"
                        approved.size == 1 -> {
                            val appLabel = io.github.a092devs.nexfusion.core.discovery.AppDiscovery.queryPackage(context, approved[0]).appLabel
                            "Added $appLabel to module scope"
                        }
                        approved.size <= 2 -> {
                            val names = approved.map { io.github.a092devs.nexfusion.core.discovery.AppDiscovery.queryPackage(context, it).appLabel }
                            "Added ${names.joinToString(", ")} to module scope"
                        }
                        else -> {
                            "Added ${approved.size} apps to module scope"
                        }
                    }
                    onResult(message)
                }

                override fun onScopeRequestFailed(message: String) = onResult(message)
            })
        }.onFailure { err ->
            onResult("Scope request failed: ${err.localizedMessage ?: err.javaClass.simpleName}")
        }
    }

    /** The patches of an installed bundle, loaded from the manager's copy of the bundle. */
    fun patches(bundle: InstalledBundle): List<AppPatchInfo> {
        val cached = loadedApps[bundle.fileName]
        if (cached != null) return cached
        var local = File(localDir, bundle.fileName)
        if (!local.exists() || local.length() == 0L) {
            local.delete()
            val svc = service
            if (svc != null) {
                runCatching {
                    svc.openRemoteFile(bundle.fileName).use { pfd ->
                        if (pfd.statSize > 0L) {
                            FileInputStream(pfd.fileDescriptor).use { input ->
                                local.outputStream().use { input.copyTo(it) }
                            }
                        }
                    }
                }
            }
        }
        if (!local.exists() || local.length() == 0L) {
            local.delete()
            val fallback = localDir.listFiles()?.firstOrNull {
                it.name.startsWith(bundle.id) && it.name.endsWith(".apk") && it.length() > 1024L
            }
            if (fallback != null) {
                local = fallback
            } else {
                throw FileNotFoundException("Bundle ${bundle.name} file missing or empty")
            }
        }
        val manifest = BundleManifest.read(context.packageManager, local)
        val apps = loadApps(local, manifest.entryClass)
        // If the bundle on disk has targets or apps that were missing when registered, backfill them
        if ((bundle.targets.isEmpty() || bundle.apps.isEmpty()) && apps.isNotEmpty()) {
            val updatedTargets = if (bundle.targets.isEmpty()) {
                apps.filter { it.targets.isNotEmpty() }.associate { it.packageName to it.targets }
            } else bundle.targets
            val updatedApps = if (bundle.apps.isEmpty()) {
                apps.associate { it.packageName to it.appName }
            } else bundle.apps
            val updatedBundle = bundle.copy(targets = updatedTargets, apps = updatedApps)
            val updated = installed.filter { it.id != bundle.id } + updatedBundle
            registryPrefs?.let { BundleRegistry.write(it, updated) }
            BundleRegistry.write(localPrefs, updated)
        }
        return apps
    }

    private val remapper by lazy {
        XposedDexRemapper(mapOf(
            "Lio/github/nexfusion/" to "Lio/github/a092devs/nexfusion/",
            "Lde/robv/android/xposed/" to "Lio/github/a092devs/nexfusion/compat/",
        ))
    }

    private fun remappedDex(apk: File): File? {
        val dir = File(context.cacheDir, "remapped").apply { mkdirs() }
        val dex = File(dir, "${apk.name}-${remapper.key}.dex")
        val none = File(dir, "${apk.name}-${remapper.key}.none")
        if (dex.exists()) return dex
        if (none.exists()) return null
        return runCatching {
            val remapped = remapper.remap(apk, dex)
            if (!remapped) none.createNewFile()
            dex.takeIf { remapped }
        }.getOrNull()
    }

    private fun loadApps(apk: File, entryClass: String): List<AppPatchInfo> {
        val cached = loadedApps[apk.name]
        if (cached != null && cached.any { it.patches.isNotEmpty() }) {
            return cached
        }
        val lock = loadLocks.getOrPut(apk.name) { Any() }
        synchronized(lock) {
            val rechecked = loadedApps[apk.name]
            if (rechecked != null && rechecked.any { it.patches.isNotEmpty() }) {
                return rechecked
            }
            val prepended = remappedDex(apk)
            val loaded = BundleClassLoader.load(
                apk = apk,
                entryClass = entryClass,
                parent = BundleParentClassLoader(BundleManager::class.java.classLoader!!),
                prependedDex = prepended,
            ).second
            if (loaded.isNotEmpty()) {
                loadedApps[apk.name] = loaded
            }
            return loaded
        }
    }

    private fun deleteFiles(fileName: String) {
        if (fileName.contains("..") || fileName.contains("/") || fileName.contains("\\")) return
        service?.let { runCatching { it.deleteRemoteFile(fileName) } }
        val f = File(localDir, fileName)
        if (f.canonicalFile.parentFile != localDir.canonicalFile) return
        if (f.exists()) {
            f.setWritable(true)
            if (!f.delete()) {
                val safePath = f.canonicalFile.absolutePath.replace("'", "\\'")
                runCatching {
                    Runtime.getRuntime().exec(arrayOf("su", "-c", "rm -f '$safePath'")).waitFor()
                }
            }
        }
        loadedApps.remove(fileName)
    }

    fun getCachedPatches(bundle: InstalledBundle): List<AppPatchInfo>? = loadedApps[bundle.fileName]

    private companion object {
        /** Bundles are loaded at most once per manager process; their file names change with every update. */
        val loadedApps = ConcurrentHashMap<String, List<AppPatchInfo>>()
        val loadLocks = ConcurrentHashMap<String, Any>()
    }
}
