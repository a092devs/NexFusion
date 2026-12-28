@file:OptIn(DexKitExperimentalApi::class)

package io.github.a092devs.nexfusion

import android.app.Application
import android.content.Context.MODE_PRIVATE
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import io.github.a092devs.nexfusion.compat.XposedBridge
import io.github.libxposed.api.XposedInterface
import io.github.libxposed.api.XposedModuleInterface
import io.github.a092devs.nexfusion.core.PrefKeys
import org.luckypray.dexkit.DexKitCacheBridge
import org.luckypray.dexkit.annotations.DexKitExperimentalApi
import kotlin.system.measureTimeMillis

@Suppress("UNCHECKED_CAST")
class SharedPrefCache(app: Application) : DexKitCacheBridge.Cache {
    val pref = runCatching { app.getSharedPreferences(PrefKeys.DEXKIT_CACHE, MODE_PRIVATE) }.getOrNull()
    private val dpsPref = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
        runCatching { app.createDeviceProtectedStorageContext()?.getSharedPreferences(PrefKeys.DEXKIT_CACHE, MODE_PRIVATE) }.getOrNull()
    } else null

    private var dirty = false

    private val map = java.util.concurrent.ConcurrentHashMap<String, String>().apply {
        pref?.let { runCatching { putAll(it.all as Map<String, String>) } }
        if (isEmpty() && dpsPref != null) {
            runCatching { putAll(dpsPref.all as Map<String, String>) }
        }
    }

    override fun clearAll() {
        if (map.isNotEmpty()) {
            map.clear()
            dirty = true
        }
    }

    override fun getString(key: String, default: String?): String? = map.getOrDefault(key, default)

    override fun getAllKeys(): Collection<String> = map.keys

    override fun getStringList(
        key: String, default: List<String>?
    ): List<String>? =
        map.getOrDefault(key, null)?.takeIf(String::isNotBlank)?.split('|') ?: default

    override fun putString(key: String, value: String) {
        if (map.put(key, value) != value) {
            dirty = true
        }
    }

    override fun putStringList(key: String, value: List<String>) {
        val joined = value.joinToString("|")
        if (map.put(key, joined) != joined) {
            dirty = true
        }
    }

    override fun remove(key: String) {
        if (map.remove(key) != null) {
            dirty = true
        }
    }

    fun saveCache() {
        if (!dirty) return
        dirty = false
        val snapshot = HashMap(map)
        SAVE_EXECUTOR.execute {
            pref?.let { p ->
                runCatching {
                    val edit = p.edit()
                    edit.clear()
                    snapshot.forEach { (k, v) ->
                        edit.putString(k, v)
                    }
                    edit.apply()
                }
            }

            dpsPref?.let { dps ->
                runCatching {
                    val dpsEdit = dps.edit()
                    dpsEdit.clear()
                    snapshot.forEach { (k, v) -> dpsEdit.putString(k, v) }
                    dpsEdit.apply()
                }
            }
        }
    }

    private companion object {
        val SAVE_EXECUTOR: java.util.concurrent.ExecutorService =
            java.util.concurrent.Executors.newSingleThreadExecutor { r ->
                Thread(r, "NexFusion-CacheSave").apply { isDaemon = true }
            }
    }
}

/**
 * Applies the patches of every loaded bundle to one app process.
 *
 * Fingerprint matches are cached per bundle and invalidated whenever the app, NexFusion or the bundle changes.
 */
open class PatchSession(
    private val app: Application,
    private val lpparam: XposedModuleInterface.PackageReadyParam,
    private val xposed: XposedInterface,
    /** Identifies the NexFusion build; part of every cache key. */
    private val coreVersion: String,
    /** Enables the debug-only success log. */
    private val debug: Boolean,
) {
    private val cache = SharedPrefCache(app)
    private val failedPatches = mutableListOf<String>()
    private val allOutcomes = mutableListOf<PatchOutcome>()
    private val appVersion by lazy { readAppVersion() }
    private val sessionAppliedPatches = mutableSetOf<String>()

    init {
        XposedBridge.init(xposed)
        System.loadLibrary("dexkit")
        DexKitCacheBridge.init(cache)
        installCrashBreadcrumbHandler()
    }

    private fun installCrashBreadcrumbHandler() {
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        if (previous is NexFusionCrashHandler) return
        Thread.setDefaultUncaughtExceptionHandler(
            NexFusionCrashHandler(previous, lpparam.packageName, sessionAppliedPatches)
        )
    }

    private class NexFusionCrashHandler(
        private val previous: Thread.UncaughtExceptionHandler?,
        private val packageName: String,
        private val appliedPatches: Set<String>,
    ) : Thread.UncaughtExceptionHandler {
        override fun uncaughtException(t: Thread, e: Throwable) {
            runCatching {
                val summary = if (appliedPatches.isEmpty()) "none" else appliedPatches.joinToString()
                PatcherLog.error(e) {
                    "[Crash] pkg=$packageName thread=${t.name} appliedPatches=[$summary]"
                }
            }
            previous?.uncaughtException(t, e)
        }
    }

    fun apply(bundle: BundleInfo, patches: Array<Patch>) {
        val time = measureTimeMillis {
            loadCacheIfValid(bundle)
            val executor = PatchExecutor(
                app, lpparam, xposed, bundle,
                DexKitCacheBridge.create(bundle.id, lpparam.applicationInfo.sourceDir),
                sessionAppliedPatches = sessionAppliedPatches,
                negativeCache = cache,
            )
            try {
                executor.executePatches(patches)
            } finally {
                executor.closeDexKit()
            }
            executor.failedPatches.mapTo(failedPatches) { "${it.name} (${bundle.name})" }
            allOutcomes += executor.patchOutcomes
        }
        PatcherLog.state { "${lpparam.packageName}: applied ${bundle.id} in ${time}ms" }
        val prevMax = cache.getString("last_apply_ms", "0")?.toLongOrNull() ?: 0L
        if (time > prevMax) {
            cache.putString("last_apply_ms", time.toString())
        }
    }

    fun isHeavyStartup(): Boolean =
        (cache.getString("last_apply_ms", "0")?.toLongOrNull() ?: 0L) >= 400L

    /** Records a bundle that could not be loaded at all. */
    fun reportBundleFailure(bundleName: String, error: Throwable) {
        XposedBridge.log(error)
        PatcherLog.error(error) { "Failed to load bundle $bundleName: ${error.message ?: error.javaClass.simpleName}" }
        val msg = error.message?.takeIf { it.isNotBlank() } ?: error.javaClass.simpleName
        failedPatches.add("all patches ($bundleName: $msg)")
    }

    fun finish() {
        val signature = failedPatches.joinToString()
        if (signature.isNotEmpty()) {
            PatcherLog.error { "${lpparam.packageName} version: $appVersion: failing patches: $signature" }
            // A deterministic miss would toast on every start of the affected app until the system
            // blocks the app's toasts outright (and eats the message); only a change in the failing
            // set is news, the log line above carries the rest.
            val previous = cache.getString(PrefKeys.FAILED_PATCHES, null)
            if (signature != previous) {
                cache.putString(PrefKeys.FAILED_PATCHES, signature)
                showToast("Patch error (${lpparam.packageName}): $signature")
            }
        } else {
            if (cache.getString(PrefKeys.FAILED_PATCHES, null)?.isNotEmpty() == true) {
                cache.putString(PrefKeys.FAILED_PATCHES, "")
            }
            if (debug) {
                XposedBridge.log("${lpparam.packageName} version: $appVersion: patches applied successfully")
            }
        }
        val appliedCount = allOutcomes.count { it.status == PatchStatus.APPLIED }
        val partialOutcomes = allOutcomes.filter { it.status == PatchStatus.PARTIAL }
        val unsupportedOutcomes = allOutcomes.filter { it.status == PatchStatus.UNSUPPORTED }
        val skippedCount = allOutcomes.count { it.status == PatchStatus.SKIPPED }
        val disabledCount = allOutcomes.count { it.status == PatchStatus.DISABLED }

        val failedOutcomes = allOutcomes.filter { it.status == PatchStatus.FAILED }
        if (failedOutcomes.isNotEmpty()) {
            val summary = failedOutcomes.joinToString("; ") { "${it.name}(${it.details.joinToString(",")})" }
            PatcherLog.error { "[Failed] pkg=${lpparam.packageName} count=${failedOutcomes.size}: $summary" }
        }
        if (partialOutcomes.isNotEmpty()) {
            val summary = partialOutcomes.joinToString("; ") { "${it.name}(${it.details.joinToString(",")})" }
            PatcherLog.warn { "[Partial] pkg=${lpparam.packageName} count=${partialOutcomes.size}: $summary" }
        }
        if (unsupportedOutcomes.isNotEmpty()) {
            val summary = unsupportedOutcomes.joinToString("; ") { "${it.name}(${it.details.joinToString(",")})" }
            PatcherLog.warn { "[Unsupported] pkg=${lpparam.packageName} count=${unsupportedOutcomes.size}: $summary" }
        }
        PatcherLog.state {
            "[Process] pkg=${lpparam.packageName} ver=${appVersion ?: "unknown"} " +
                "sdk=${Build.VERSION.SDK_INT} fw=${xposed.frameworkName} ${xposed.frameworkVersion} " +
                "applied=$appliedCount partial=${partialOutcomes.size} failed=${failedPatches.size} " +
                "unsupported=${unsupportedOutcomes.size} skipped=$skippedCount disabled=$disabledCount"
        }
        cache.saveCache()
    }

    private fun loadCacheIfValid(bundle: BundleInfo) {
        val packageInfo = app.packageManager.getPackageInfo(app.packageName, 0)
        val idKey = PrefKeys.bundleCacheId(bundle.id)
        val appTimeKey = "${idKey}_app_time"
        val bundleHash = java.io.File(bundle.apkPath).nameWithoutExtension
        val appTime = packageInfo.lastUpdateTime.toString()
        val id = "$appTime-$coreVersion-${bundle.version}-$bundleHash"
        val cachedId = cache.getString(idKey, null)
        val cachedAppTime = cache.getString(appTimeKey, null)
        val isCached = cachedId == id
        val appChanged = cachedAppTime != appTime

        PatcherLog.state { "${bundle.id} cache ID: $id, cached ID: $cachedId, using cache: $isCached" }

        if (!isCached) {
            cache.remove("last_apply_ms")
            // Only wipe DexKit's resolved method/class cache when the target app APK itself changed.
            // When only the bundle updates, keeping existing DexKit entries avoids a full DEX rescan.
            if (appChanged) {
                DexKitCacheBridge.clearCache(bundle.id)
                val missPrefix = "${bundle.id}:miss"
                cache.getAllKeys().filter { it.startsWith(missPrefix) }.forEach { cache.remove(it) }
                cache.putString(appTimeKey, appTime)
                showToast("NexFusion is initializing ${bundle.name}, please wait...")
            }
            cache.putString(idKey, id)
        }
    }

    private fun readAppVersion(): String {
        val packageInfo = app.packageManager.getPackageInfo(app.packageName, 0)
        val versionCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            packageInfo.longVersionCode
        } else {
            @Suppress("DEPRECATION") packageInfo.versionCode.toLong()
        }
        return "${packageInfo.versionName} ($versionCode)"
    }

    private fun isMainProcess(): Boolean {
        val currentProcess = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            Application.getProcessName()
        } else {
            runCatching {
                val am = app.getSystemService(android.content.Context.ACTIVITY_SERVICE) as? android.app.ActivityManager
                val pid = android.os.Process.myPid()
                am?.runningAppProcesses?.firstOrNull { it.pid == pid }?.processName
            }.getOrNull() ?: app.packageName
        }
        return currentProcess == app.packageName
    }

    private fun showToast(message: String) {
        if (!isMainProcess()) return
        Handler(Looper.getMainLooper()).post {
            Toast.makeText(app, message, Toast.LENGTH_LONG).show()
        }
    }
}

fun applySystemServerPatches(
    xposed: XposedInterface,
    sysCtx: android.content.Context,
    classLoader: ClassLoader,
    bundle: BundleInfo,
    patches: Array<Patch>,
    sessionApplied: MutableSet<String>,
) {
    XposedBridge.init(xposed)
    val fakeApp = object : Application() {
        init {
            attachBaseContext(sysCtx)
        }
    }
    val sysAppInfo = sysCtx.applicationInfo
    val fakeParam = java.lang.reflect.Proxy.newProxyInstance(
        XposedModuleInterface.PackageReadyParam::class.java.classLoader,
        arrayOf(XposedModuleInterface.PackageReadyParam::class.java),
    ) { _, method, _ ->
        when (method.name) {
            "getPackageName" -> sysCtx.packageName
            "getClassLoader" -> classLoader
            "isFirstPackage" -> true
            "getApplicationInfo" -> sysAppInfo
            else -> null
        }
    } as XposedModuleInterface.PackageReadyParam
    val executor = PatchExecutor(
        fakeApp,
        fakeParam,
        xposed,
        bundle,
        DexKitCacheBridge.create(bundle.id, sysAppInfo.sourceDir),
        sessionAppliedPatches = sessionApplied,
    )
    try {
        executor.executePatches(patches)
    } finally {
        executor.closeDexKit()
    }
}
