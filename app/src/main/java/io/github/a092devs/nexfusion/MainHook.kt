package io.github.a092devs.nexfusion

import android.app.Application
import android.widget.Toast
import io.github.a092devs.nexfusion.compat.XposedBridge
import io.github.libxposed.api.XposedInterface
import io.github.libxposed.api.XposedModule
import io.github.libxposed.api.XposedModuleInterface.PackageReadyParam
import io.github.libxposed.api.XposedModuleInterface.SystemServerStartingParam
import io.github.a092devs.nexfusion.core.BuildConfig
import io.github.a092devs.nexfusion.core.BundleClassLoader
import io.github.a092devs.nexfusion.core.BundleManifest
import io.github.a092devs.nexfusion.core.BundleParentClassLoader
import io.github.a092devs.nexfusion.core.BundleRegistry
import io.github.a092devs.nexfusion.core.InstalledBundle
import io.github.a092devs.nexfusion.core.ModuleStatus
import io.github.a092devs.nexfusion.core.PrefKeys
import io.github.a092devs.nexfusion.core.getOrDefault
import io.github.a092devs.nexfusion.core.XposedDexRemapper
import io.github.a092devs.nexfusion.morphe.ResourceFinder
import io.github.a092devs.nexfusion.morphe.resourceMappings
import java.io.File
import java.io.FileInputStream

class MainHook : XposedModule() {
    private var targetPackageName: String? = null
    @Volatile
    private var isHookApplied = false
    private val cleanupExecutor by lazy {
        java.util.concurrent.Executors.newSingleThreadExecutor { r ->
            Thread(r, "NexFusion-Cleanup").apply { isDaemon = true }
        }
    }

    override fun onSystemServerStarting(param: SystemServerStartingParam) {
        val remotePrefs = runCatching { getRemotePreferences(BundleRegistry.PREFS_GROUP) }.getOrNull()
        val remoteBundles = remotePrefs?.let { runCatching { BundleRegistry.read(it) }.getOrNull() }
            ?: runCatching { BundleRegistry.read(getRemotePreferences(PrefKeys.BUNDLES_GROUP)) }.getOrNull()
            ?: return

        if (remoteBundles.none { it.enabled }) return

        XposedBridge.init(this)
        val activityThreadCls = runCatching {
            Class.forName("android.app.ActivityThread", false, param.classLoader)
        }.getOrNull() ?: return
        val systemMainMethod = runCatching { activityThreadCls.getDeclaredMethod("systemMain") }.getOrNull() ?: return
        val sysApplied = java.util.concurrent.atomic.AtomicBoolean(false)

        hook(systemMainMethod).intercept { chain ->
            val thread = chain.proceed()
            if (!sysApplied.compareAndSet(false, true)) return@intercept thread
            runCatching {
                val sysCtx = runCatching {
                    activityThreadCls.getMethod("getSystemContext").invoke(thread) as? android.content.Context
                }.getOrNull() ?: return@runCatching
                val matchingBundles = remoteBundles.filter { it.enabled && sysCtx.packageName in it.apps }
                if (matchingBundles.isEmpty()) return@runCatching
                val dir = runCatching { File(sysCtx.filesDir, "nexfusion").apply { mkdirs() } }
                    .getOrNull()?.takeIf { it.exists() && it.canWrite() }
                    ?: if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.N) {
                        runCatching {
                            File(sysCtx.createDeviceProtectedStorageContext()?.filesDir, "nexfusion").apply { mkdirs() }
                        }.getOrNull()?.takeIf { it.exists() && it.canWrite() }
                    } else null
                    ?: runCatching { File(sysCtx.cacheDir, "nexfusion").apply { mkdirs() } }
                        .getOrNull()?.takeIf { it.exists() && it.canWrite() }
                if (dir == null) {
                    PatcherLog.warn { "NexFusion: no writable directory for system_server bundles" }
                    return@runCatching
                }
                val sessionApplied = mutableSetOf<String>()
                for (bundle in matchingBundles) {
                    runCatching {
                        val apk = File(dir, bundle.fileName)
                        if (!apk.exists() || apk.length() == 0L) {
                            if (apk.exists()) apk.delete()
                            copyRemoteBundle(dir, bundle.fileName, apk)
                        }
                        val manifest = BundleManifest.read(sysCtx.packageManager, apk)
                        val (classLoader, apps) = BundleClassLoader.load(
                            apk, manifest.entryClass, bundleParentClassLoader, remappedDex(dir, apk), param.classLoader
                        )
                        val patches = apps.filter { it.packageName == sysCtx.packageName }
                            .flatMap { it.patches.asList() }
                            .toTypedArray()
                        if (patches.isEmpty()) return@runCatching
                        val info = BundleInfo(manifest.id, manifest.name, manifest.version, apk.path, classLoader)
                        applySystemServerPatches(this, sysCtx, param.classLoader, info, patches, sessionApplied)
                        PatcherLog.info { "NexFusion: system_server applied ${manifest.id} (${patches.size} patches)" }
                    }.onFailure {
                        PatcherLog.error(it) { "NexFusion: system_server failed bundle ${bundle.name}" }
                    }
                }
            }.onFailure {
                PatcherLog.error(it) { "NexFusion: system_server hook setup failed" }
            }
            thread
        }
    }

    override fun onPackageReady(param: PackageReadyParam) {
        if (!param.isFirstPackage) return
        if (param.packageName == moduleApplicationInfo.packageName) {
            reportActive(param.classLoader)
            return
        }
        val remotePrefs = runCatching { getRemotePreferences(BundleRegistry.PREFS_GROUP) }.getOrNull()
        val ignored = remotePrefs?.let { runCatching { it.getStringSet(PrefKeys.IGNORED_PACKAGES, null) }.getOrNull() } ?: emptySet()
        if (param.packageName in ignored) return
        if (targetPackageName != null && targetPackageName != param.packageName) return

        val remoteBundles = remotePrefs?.let { runCatching { BundleRegistry.read(it) }.getOrNull() }
            ?: runCatching { BundleRegistry.read(getRemotePreferences(PrefKeys.BUNDLES_GROUP)) }.getOrNull()

        // Fast path: if remote preferences explicitly responded with bundles, and no enabled bundle targets this app, skip
        if (remoteBundles != null && remoteBundles.isNotEmpty()) {
            val matching = remoteBundles.filter { it.enabled && param.packageName in it.apps }
            if (matching.isEmpty()) return
        }

        targetPackageName = param.packageName

        inContext(param) { app ->
            if (isHookApplied) return@inContext
            isHookApplied = true

            // Initialize in-module XposedBridge with this XposedInterface instance
            XposedBridge.init(this)

            // Install stealth cloak to hide NexFusion from target app package queries & Play Services
            io.github.a092devs.nexfusion.core.StealthCloak.install(app, moduleApplicationInfo.packageName, this)

            if (isPatchedApp(param)) {
                Toast.makeText(app, "NexFusion does not work with patched apps", Toast.LENGTH_LONG).show()
                return@inContext
            }

            fun applyPatchesNow(): Boolean {
                val curRemotePrefs = runCatching { getRemotePreferences(BundleRegistry.PREFS_GROUP) }.getOrNull()
                val curRemoteBundles = curRemotePrefs?.let { runCatching { BundleRegistry.read(it) }.getOrNull() }
                    ?: runCatching { BundleRegistry.read(getRemotePreferences(PrefKeys.BUNDLES_GROUP)) }.getOrNull()

                // Fallback / persistent bundle cache for idle, doze, direct-boot, or binder disconnect resilience
                val localPrefs = runCatching {
                    app.getSharedPreferences("nexfusion_bundles", Application.MODE_PRIVATE)
                }.getOrNull()
                val dpsPrefs = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.N) {
                    runCatching { app.createDeviceProtectedStorageContext()?.getSharedPreferences("nexfusion_bundles", Application.MODE_PRIVATE) }.getOrNull()
                } else null

                val bundles = if (curRemoteBundles != null && curRemoteBundles.isNotEmpty()) {
                    localPrefs?.let { runCatching { BundleRegistry.write(it, curRemoteBundles) } }
                    dpsPrefs?.let { runCatching { BundleRegistry.write(it, curRemoteBundles) } }
                    curRemoteBundles
                } else {
                    val cached = (localPrefs?.let { runCatching { BundleRegistry.read(it) }.getOrNull() } ?: emptyList())
                        .ifEmpty {
                            dpsPrefs?.let { runCatching { BundleRegistry.read(it) }.getOrNull() } ?: emptyList()
                        }
                    if (cached.isNotEmpty()) {
                        PatcherLog.info { "NexFusion: using locally cached bundles for ${param.packageName} (offline/direct-boot fallback)" }
                        cached
                    } else {
                        curRemoteBundles ?: emptyList()
                    }
                }

                val matchingBundles = bundles.filter { it.enabled && param.packageName in it.apps }
                if (matchingBundles.isEmpty()) return false

                resourceMappings = object : ResourceFinder {
                    override operator fun get(type: String, name: String): Int {
                        val id = app.resources.getIdentifier(name, type, app.packageName)
                        if (id == 0) throw Exception("Could not find resource type: $type name: $name")
                        return id
                    }
                }
                val verbosePref = curRemotePrefs?.let {
                    runCatching { it.getBoolean(PrefKeys.VERBOSE_LOGGING, false) }.getOrDefault(false)
                } ?: false
                PatcherLog.verbose = BuildConfig.DEBUG || verbosePref
                runCatching {
                    val logDir = runCatching { File(app.filesDir, "nexfusion").apply { mkdirs() } }
                        .getOrNull()?.takeIf { it.exists() && it.canWrite() }
                        ?: if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.N) {
                            File(app.createDeviceProtectedStorageContext()?.filesDir, "nexfusion").apply { mkdirs() }
                        } else null
                    if (logDir != null) PatcherLog.initFileLogging(File(logDir, "nexfusion.log"))
                }

                val isUserUnlocked = android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.N ||
                    (app.getSystemService(android.os.UserManager::class.java)?.isUserUnlocked != false)
                val session = PatchSession(app, param, this, BuildConfig.COMMIT_HASH, BuildConfig.DEBUG)
                val loaded = matchingBundles.mapNotNull { bundle ->
                    runCatching { loadBundle(app, bundle, matchingBundles) }
                        .onFailure { err ->
                            if (!isUserUnlocked) {
                                PatcherLog.warn { "Deferring bundle ${bundle.name} until user unlock: ${err.message}" }
                            } else {
                                session.reportBundleFailure(bundle.name, err)
                            }
                        }
                        .getOrNull()
                }
                // Register every bundle's resources before any patch adds them to a context.
                loaded.forEach { (info, _) -> BundleResources.register(info.apkPath) }
                // If this app previously took >=1500ms to apply, run only early init patches in
                // attachBaseContext and post the rest to the front of the main Looper so BindApp
                // completes immediately without triggering startup ANRs.
                if (session.isHeavyStartup()) {
                    val deferred = mutableListOf<Pair<BundleInfo, Array<Patch>>>()
                    loaded.forEach { (info, patches) ->
                        val early = patches.filter { it.name.isEmpty() || it.name.startsWith("<") }.toTypedArray()
                        val rest = patches.filter { it.name.isNotEmpty() && !it.name.startsWith("<") }.toTypedArray()
                        if (early.isNotEmpty()) {
                            runCatching { session.apply(info, early) }
                                .onFailure { session.reportBundleFailure(info.name, it) }
                        }
                        if (rest.isNotEmpty()) {
                            deferred.add(info to rest)
                        }
                    }
                    if (deferred.isNotEmpty()) {
                        android.os.Handler(android.os.Looper.getMainLooper()).postAtFrontOfQueue {
                            deferred.forEach { (info, patches) ->
                                runCatching { session.apply(info, patches) }
                                    .onFailure { session.reportBundleFailure(info.name, it) }
                            }
                            session.finish()
                        }
                    } else {
                        session.finish()
                    }
                } else {
                    // A bundle that throws while applying must not abort the others, and the session must
                    // always finish: finish() persists the fingerprint cache, and without that every start
                    // of the app would re-run every finder and toast again.
                    loaded.forEach { (info, patches) ->
                        runCatching { session.apply(info, patches) }
                            .onFailure { session.reportBundleFailure(info.name, it) }
                    }
                    session.finish()
                }
                return loaded.isNotEmpty()
            }

            val applied = applyPatchesNow()
            val um = app.getSystemService(android.os.UserManager::class.java)
            if (!applied && android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.N && um != null && !um.isUserUnlocked) {
                val unlockReceiver = object : android.content.BroadcastReceiver() {
                    override fun onReceive(context: android.content.Context?, intent: android.content.Intent?) {
                        runCatching { app.unregisterReceiver(this) }
                        runCatching { applyPatchesNow() }
                    }
                }
                runCatching {
                    app.registerReceiver(
                        unlockReceiver,
                        android.content.IntentFilter(android.content.Intent.ACTION_USER_UNLOCKED),
                    )
                }
            }
        }
    }

    /**
     * Copies the bundle APK from the module's remote files into the app's persistent internal storage and loads it.
     *
     * Stored in [Application.getFilesDir] so the bundle survives Android OS idle cache trimming, low-memory
     * evictions, and deep doze cycles. The copy is named after the remote file, which changes with every bundle update.
     */
    private fun loadBundle(
        app: Application,
        bundle: InstalledBundle,
        activeBundles: List<InstalledBundle>,
    ): Pair<BundleInfo, Array<Patch>> {
        val dpsDir = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.N) {
            runCatching { File(app.createDeviceProtectedStorageContext()?.filesDir, "nexfusion").apply { mkdirs() } }.getOrNull()
        } else null
        val ceDir = runCatching { File(app.filesDir, "nexfusion").apply { mkdirs() } }
            .getOrNull()?.takeIf { it.exists() && it.canWrite() }
        val dir = ceDir ?: dpsDir ?: throw IllegalStateException("No writable bundle directory for ${app.packageName}")

        var apk = File(dir, bundle.fileName)
        val dpsApk = dpsDir?.let { File(it, bundle.fileName) }

        if (!apk.exists() || apk.length() == 0L) {
            if (apk.exists()) apk.delete()
            if (dpsApk != null && dpsApk.exists() && dpsApk.length() > 0L) {
                runCatching { dpsApk.copyTo(apk, overwrite = true) }
            }
            if (!apk.exists() || apk.length() == 0L) {
                val copyErr = runCatching { copyRemoteBundle(dir, bundle.fileName, apk) }.exceptionOrNull()
                if (copyErr != null) {
                    val fallback = dir.listFiles()
                        ?.filter {
                            it.name.startsWith("${bundle.id}-") &&
                                it.name.endsWith(".apk") &&
                                it.length() > 0L
                        }
                        ?.maxByOrNull { it.lastModified() }
                    if (fallback != null) {
                        PatcherLog.info { "Using cached bundle ${fallback.name} while ${bundle.fileName} syncs" }
                        apk = fallback
                    } else {
                        throw copyErr
                    }
                }
            }
        }
        apk.setReadOnly()
        if (apk.name == bundle.fileName && dpsApk != null && (!dpsApk.exists() || dpsApk.length() != apk.length())) {
            runCatching {
                apk.copyTo(dpsApk, overwrite = true)
                dpsApk.setReadOnly()
            }
        }

        val manifest = BundleManifest.read(app.packageManager, apk)
        val (classLoader, apps) = BundleClassLoader.load(
            apk, manifest.entryClass, bundleParentClassLoader, remappedDex(dir, apk), app.classLoader
        )

        // Clean up legacy codeCacheDir & stale bundles off the main thread after copy + remap complete
        if (apk.name == bundle.fileName) {
            cleanupExecutor.execute {
                runCatching {
                    val legacyDir = File(app.codeCacheDir, "nexfusion")
                    if (legacyDir.exists()) legacyDir.deleteRecursively()
                }
                if (activeBundles.isNotEmpty()) {
                    val now = System.currentTimeMillis()
                    dir.listFiles()?.forEach { file ->
                        val isStaleTmp = file.name.endsWith(".tmp") && (now - file.lastModified() >= 60_000L)
                        val isInactive = activeBundles.none { file.name.startsWith(it.fileName) }
                        if (file.name != "nexfusion.log" && (isInactive || isStaleTmp)) {
                            if (!file.name.endsWith(".tmp") || isStaleTmp) {
                                file.delete()
                            }
                        }
                    }
                }
            }
        }

        val patches = apps.filter { it.packageName == app.packageName }
            .flatMap { it.patches.asList() }.toTypedArray()
        return BundleInfo(manifest.id, manifest.name, manifest.version, apk.path, classLoader) to patches
    }

    /**
     * The framework may rename the Xposed API, see [XposedDexRemapper]. Detected from this module's own code,
     * which the framework rewrote. The original names are assembled at runtime so the framework cannot rewrite them.
     */
    private val remapper by lazy {
        fun slash(vararg parts: String) = "L" + parts.joinToString("/") + "/"
        fun classDesc(vararg parts: String) = "L" + parts.joinToString("/") + ";"
        val extraMappings = mapOf(
            "Lio/github/nexfusion/" to "Lio/github/a092devs/nexfusion/",
            slash("de", "robv", "android", "xposed") to "Lio/github/a092devs/nexfusion/compat/",
            classDesc("android", "app", "AndroidAppHelper") to "Lio/github/a092devs/nexfusion/compat/AndroidAppHelper;",
        )
        fun dot(vararg parts: String) = parts.joinToString(".")
        XposedDexRemapper.detect(
            XposedInterface::class.java to dot("io", "github", "libxposed", "api", "XposedInterface"),
            extraMappings = extraMappings,
        )
    }

    private val bundleParentClassLoader by lazy {
        BundleParentClassLoader(
            MainHook::class.java.classLoader!!,
            listOf(XposedBridge::class.java, XposedInterface::class.java).map { it.name.substringBeforeLast('.') + "." } +
                remapper.renamedClassPrefixes,
        )
    }

    /** The bundle's classes using the renamed Xposed API, rewritten to match it, or null if none need it. */
    private fun remappedDex(dir: File, apk: File): File? {
        if (!remapper.isNeeded) return null
        val dex = File(dir, "${apk.name}-${remapper.key}.dex")
        // Marks bundles without classes to remap, so they are not scanned again.
        val none = File(dir, "${apk.name}-${remapper.key}.none")
        if (dex.exists()) return dex
        if (none.exists()) return null
        val time = System.currentTimeMillis()
        val remapped = remapper.remap(apk, dex)
        PatcherLog.info { "Remapped the Xposed API in ${apk.name} in ${System.currentTimeMillis() - time}ms" }
        if (!remapped) none.createNewFile() else dex.setReadOnly()
        return dex.takeIf { remapped }
    }

    /** Tells NexFusion's own app that the module is active, see [ModuleStatus]. */
    private fun reportActive(classLoader: ClassLoader) {
        val status = classLoader.loadClass(ModuleStatus::class.java.name)
        val framework = "$frameworkName $frameworkVersion"
        hook(status.getMethod("isActive")).intercept { true }
        hook(status.getMethod("frameworkName")).intercept { framework }
    }

    private fun copyRemoteBundle(dir: File, fileName: String, dest: File) {
        val tmp = File(dir, "$fileName.${android.os.Process.myPid()}.tmp")
        openRemoteFile(fileName).use { pfd ->
            FileInputStream(pfd.fileDescriptor).use { input ->
                tmp.outputStream().use { input.copyTo(it) }
            }
        }
        if (tmp.length() == 0L) {
            tmp.delete()
            if (dest.exists() && dest.length() > 0L) return
            throw io.github.a092devs.nexfusion.core.InvalidBundleException("Empty or missing bundle file: $fileName")
        }
        if (!tmp.renameTo(dest)) {
            tmp.delete()
            if (dest.exists() && dest.length() > 0L) return
            throw IllegalStateException("Cannot store bundle $fileName")
        }
        dest.setReadOnly()
    }

    private fun isPatchedApp(param: PackageReadyParam): Boolean = listOf(
        "app.morphe.extension.shared.Utils",
        "app.morphe.extension.shared.utils.Utils",
        "app.revanced.integrations.shared.Utils",
        "app.revanced.integrations.shared.utils.Utils",
        "app.revanced.extension.shared.Utils",
    ).any { runCatching { param.classLoader.loadClass(it) }.isSuccess }
}

context(xposed: XposedInterface)
fun inContext(lpparam: PackageReadyParam, f: (Application) -> Unit) {
    val appClassName = lpparam.applicationInfo.className ?: Application::class.java.name
    val appClazz = runCatching { Class.forName(appClassName, false, lpparam.classLoader) }
        .getOrElse { Application::class.java }
    // Hook attachBaseContext so patches run before ContentProvider.onCreate() and Application.onCreate().
    val attachMethod = runCatching {
        var cls: Class<*>? = appClazz
        var found: java.lang.reflect.Method? = null
        while (cls != null && cls != Any::class.java) {
            found = runCatching {
                cls.getDeclaredMethod("attachBaseContext", android.content.Context::class.java)
            }.getOrNull()
            if (found != null) break
            cls = cls.superclass
        }
        found ?: android.content.ContextWrapper::class.java.getDeclaredMethod(
            "attachBaseContext",
            android.content.Context::class.java,
        )
    }.getOrNull()
    if (attachMethod != null) {
        val getAppCtxMethod = runCatching {
            android.content.ContextWrapper::class.java.getMethod("getApplicationContext")
        }.getOrNull()
        xposed.hook(attachMethod).intercept { chain ->
            val result = chain.proceed()
            val app = chain.thisObject as? Application
            if (app != null) {
                val guard = getAppCtxMethod?.let { m ->
                    runCatching {
                        xposed.hook(m).intercept { ctxChain ->
                            ctxChain.proceed() ?: if (ctxChain.thisObject === app) app else null
                        }
                    }.getOrNull()
                }
                try {
                    runCatching { f(app) }.onFailure {
                        PatcherLog.warn(it) { "NexFusion: inContext hook failed for ${lpparam.packageName}" }
                    }
                } finally {
                    runCatching { guard?.unhook() }
                }
            }
            result
        }
    } else {
        val onCreateMethod = runCatching { appClazz.getDeclaredMethod("onCreate") }
            .getOrElse { Application::class.java.getMethod("onCreate") }
        xposed.hook(onCreateMethod).intercept { chain ->
            runCatching {
                f(chain.thisObject as Application)
            }.onFailure {
                PatcherLog.warn(it) { "NexFusion: inContext hook failed for ${lpparam.packageName}" }
            }
            chain.proceed()
        }
    }
}
