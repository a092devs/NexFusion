package io.github.a092devs.nexfusion.ui

import android.app.Application
import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.OpenableColumns
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import io.github.libxposed.service.XposedService
import io.github.a092devs.nexfusion.AppPatchInfo
import io.github.a092devs.nexfusion.Patch
import io.github.a092devs.nexfusion.PatcherLog
import io.github.a092devs.nexfusion.activity.SettingApplication
import io.github.a092devs.nexfusion.core.AppLocale
import io.github.a092devs.nexfusion.core.BuildConfig
import io.github.a092devs.nexfusion.core.BundleManifest
import io.github.a092devs.nexfusion.core.CacheManager
import io.github.a092devs.nexfusion.core.InstalledBundle
import io.github.a092devs.nexfusion.core.ModuleStatus
import io.github.a092devs.nexfusion.core.PrefKeys
import io.github.a092devs.nexfusion.core.R
import io.github.a092devs.nexfusion.core.compatibility.VersionComparator
import io.github.a092devs.nexfusion.core.discovery.AppDiscovery
import io.github.a092devs.nexfusion.core.discovery.AppItemState
import io.github.a092devs.nexfusion.manager.BundleManager
import io.github.a092devs.nexfusion.manager.PatchBackupData
import io.github.a092devs.nexfusion.manager.PatchSettingsBackup
import io.github.a092devs.nexfusion.manager.PatchSource
import io.github.a092devs.nexfusion.manager.SourceClient
import io.github.a092devs.nexfusion.manager.SourceProvenance
import io.github.a092devs.nexfusion.manager.SourceRelease
import io.github.a092devs.nexfusion.manager.SourceReleaseCache
import io.github.a092devs.nexfusion.manager.SourceStore
import io.github.a092devs.nexfusion.patchPreferenceKey
import io.github.a092devs.nexfusion.updates.AppInstaller
import io.github.a092devs.nexfusion.updates.AppPreferenceNames
import io.github.a092devs.nexfusion.updates.AppRelease
import io.github.a092devs.nexfusion.updates.AppSettings
import io.github.a092devs.nexfusion.updates.AppUpdateChecker
import io.github.a092devs.nexfusion.updates.UpdateDownloadState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import java.io.File

data class SourceDownloadProgress(
    val bundleName: String,
    val bundleIndex: Int,
    val totalBundles: Int,
    val progress: Float, // 0f..1f, or -1f if indeterminate
    val bytesDownloaded: Long,
    val totalBytes: Long,
    val isInstalling: Boolean = false,
)

data class PatchSearchEntry(
    val rawName: String,
    val localizedName: String,
    val localizedDescription: String,
)

data class PendingBundleImport(
    val uri: Uri,
    val fileName: String?,
    val name: String,
    val version: String,
    val author: String?,
    val description: String?,
    val installedVersion: String?,
)

data class SnackbarMessage(
    val text: String,
    val actionLabel: String? = null,
    val onAction: (() -> Unit)? = null,
)

data class ManagerState(
    /** The Xposed service, null while the module is not active. */
    val service: XposedService? = null,
    /** Name and version of the framework running the module. */
    val framework: String? = null,
    val bundles: List<InstalledBundle> = emptyList(),
    /** True once the initial bundle/source refresh has completed, preventing a cold-start empty flash. */
    val hasLoadedBundles: Boolean = false,
    val sources: List<PatchSource> = emptyList(),
    /** Latest release of each source, or the error fetching it. */
    val releases: Map<String, Result<SourceRelease>> = emptyMap(),
    /** Sources currently performing an install/download operation. */
    val busySources: Set<String> = emptySet(),
    /** Live download progress per source id. */
    val sourceDownloadProgress: Map<String, SourceDownloadProgress> = emptyMap(),
    /** Installed apps patched by enabled bundles that are missing from the module scope. */
    val missingScope: List<String> = emptyList(),
    /** Unsupported or excluded packages that could not be removed automatically from LSPosed scope. */
    val staleScopePackages: List<String> = emptyList(),
    val appUpdate: AppRelease? = null,
    val updateDownloadState: UpdateDownloadState = UpdateDownloadState.Idle,
    val checkingUpdates: Boolean = false,
    /** Full catalog of supported and installed applications. */
    val appCatalog: List<AppItemState> = emptyList(),
    val currentTheme: String = AppSettings.THEME_SYSTEM,
    val currentThemeStyle: String = AppSettings.THEME_STYLE_MATERIAL3,
    val currentColorScheme: String = AppSettings.COLOR_SCHEME_DEFAULT,
    val showUiOnboarding: Boolean = false,
    /** App language code (e.g. "en", "zh-CN", "ar", "hi", or OTA-discovered code). */
    val currentLanguage: String = AppPreferenceNames.LANGUAGE_ENGLISH,
    val availableLanguages: List<String> = AppPreferenceNames.LANGUAGES,
    /** Miuix-only: floating navigation bar preference. Disabled by default. */
    val floatingNavigation: Boolean = AppPreferenceNames.DEFAULT_FLOATING_NAVIGATION,
    /** Miuix-only: translucent liquid glass blur on floating navigation bar. Disabled by default. */
    val floatingBarTranslucent: Boolean = AppPreferenceNames.DEFAULT_FLOATING_BAR_TRANSLUCENT,
    /** Whether to hide uninstalled applications from the Home screen. */
    val hideUninstalledApps: Boolean = false,
    val appListMode: String = AppPreferenceNames.APP_LIST_STANDARD,
    val showPackageName: Boolean = true,
    val verboseLogging: Boolean = false,
    /** Packages explicitly excluded/ignored from patching by the user. */
    val ignoredPackages: Set<String> = emptySet(),
    val searchQuery: String = "",
    /** Lightweight index of enabled bundle patches per package name for global Home search. */
    val patchSearchIndex: Map<String, List<PatchSearchEntry>> = emptyMap(),
    /** Bundle waiting for user confirmation after opening a .nxb file externally. */
    val pendingImport: PendingBundleImport? = null,
) {
    val isActive get() = service != null || ModuleStatus.isActive()

    /** Package name to display name of the apps patched by enabled bundles. */
    val apps: Map<String, String>
        get() = bundles.filter { it.enabled }.flatMap { it.apps.entries }
            .associate { it.key to it.value }

    fun hasUpdate(source: PatchSource): Boolean {
        if (!source.enabled) return false
        val release = releases[source.id]?.getOrNull() ?: return false
        val installed = source.installedVersion ?: return false
        if (release.version.equals("beta", ignoreCase = true)) {
            return false
        }
        return VersionComparator.compare(release.version, installed) > 0
    }

    fun isDowngrade(source: PatchSource): Boolean {
        // A newer installed version (e.g. beta or manually installed bundle) should not be flagged as a downgrade
        return false
    }

    val sourcesWithUpdates get() = sources.filter { it.enabled }.filter(::hasUpdate)
}

/** The patches of one bundle for one app, with whether each is enabled and any duplicates. */
class BundlePatches(
    val bundle: InstalledBundle,
    val patches: List<Pair<Patch, Boolean>>,
    val duplicateNames: Set<String> = emptySet(),
    val sourceName: String? = null,
)

class ManagerViewModel(application: Application) : AndroidViewModel(application),
    SettingApplication.ServiceStateListener {

    private val context get() = getApplication<Application>()
    private val store = SourceStore(application)
    private val releaseCache = SourceReleaseCache(application)
    val settings = AppSettings(application)

    private val _state = MutableStateFlow(
        ManagerState(
            framework = ModuleStatus.frameworkName(),
            sources = store.all(),
            currentTheme = settings.theme,
            currentThemeStyle = settings.themeStyle,
            currentColorScheme = settings.colorScheme,
            showUiOnboarding = !settings.hasCompletedUiOnboarding,
            currentLanguage = settings.language,
            floatingNavigation = settings.miuixFloatingNavigation,
            floatingBarTranslucent = settings.miuixFloatingBarTranslucent,
            hideUninstalledApps = settings.hideUninstalledApps,
            appListMode = settings.appListMode,
            showPackageName = settings.showPackageName,
            verboseLogging = settings.verboseLogging,
            releases = loadInitialReleases(),
        )
    )
    val state: StateFlow<ManagerState> = _state.asStateFlow()

    private val _messages = MutableSharedFlow<SnackbarMessage>(extraBufferCapacity = 8)
    /** One-off messages for a snackbar. */
    val messages = _messages.asSharedFlow()

    private var ownScopeRequested = false
    private val promptedStaleScope = mutableSetOf<String>()
    /** Current update-check job so repeated taps cancel the previous one. */
    private var updateCheckJob: Job? = null

    private val packageChangeReceiver = object : android.content.BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: android.content.Intent?) {
            val action = intent?.action ?: return
            if (action == android.content.Intent.ACTION_PACKAGE_ADDED ||
                action == android.content.Intent.ACTION_PACKAGE_REMOVED ||
                action == android.content.Intent.ACTION_PACKAGE_FULLY_REMOVED
            ) {
                refresh()
            }
        }
    }

    var cacheSizeText = mutableStateOf("0 B")
        private set

    init {
        SettingApplication.addServiceStateListener(this, true)
        runCatching {
            val filter = android.content.IntentFilter().apply {
                addAction(android.content.Intent.ACTION_PACKAGE_ADDED)
                addAction(android.content.Intent.ACTION_PACKAGE_REMOVED)
                addAction(android.content.Intent.ACTION_PACKAGE_FULLY_REMOVED)
                addDataScheme("package")
            }
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                context.registerReceiver(packageChangeReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
            } else {
                @Suppress("UnspecifiedRegisterReceiverFlag")
                context.registerReceiver(packageChangeReceiver, filter)
            }
        }
        // Ensure moduleSettingsAlias is always enabled so Vector / LSPosed can always launch NexFusion
        runCatching {
            val pm = context.packageManager
            if (pm.getComponentEnabledSetting(moduleSettingsAlias) == PackageManager.COMPONENT_ENABLED_STATE_DISABLED) {
                pm.setComponentEnabledSetting(moduleSettingsAlias, PackageManager.COMPONENT_ENABLED_STATE_ENABLED, PackageManager.DONT_KILL_APP)
            }
        }
        refresh()
        checkUpdates()
        refreshCacheSize()
    }

    private fun loadInitialReleases(): Map<String, Result<SourceRelease>> {
        return store.all().mapNotNull { source ->
            releaseCache.get(source.id)?.let { source.id to Result.success(it) }
        }.toMap()
    }

    override fun onCleared() {
        SettingApplication.removeServiceStateListener(this)
        runCatching { context.unregisterReceiver(packageChangeReceiver) }
    }

    override fun onServiceStateChanged(service: XposedService?) {
        val active = service?.takeIf {
            runCatching { it.getRemotePreferences(PrefKeys.BUNDLES_GROUP) }.isSuccess
        } ?: service
        val framework = active?.let { "${it.frameworkName} ${it.frameworkVersion}" }
            ?: ModuleStatus.frameworkName() ?: _state.value.framework
        _state.update { it.copy(service = active, framework = framework) }
        refresh()
        if (active != null) {
            viewModelScope.launch(Dispatchers.IO) {
                runCatching { BundleManager(context, active).syncToService() }
            }
            requestOwnScope(active)
        }
    }

    private val manager get() = BundleManager(context, _state.value.service)

    fun message(text: String) {
        _messages.tryEmit(SnackbarMessage(text))
    }

    fun message(resource: Int, vararg args: Any?) {
        _messages.tryEmit(SnackbarMessage(localizedString(resource, *args)))
    }

    fun actionMessage(text: String, actionLabel: String, onAction: () -> Unit) {
        _messages.tryEmit(SnackbarMessage(text, actionLabel, onAction))
    }

    /** Resolves a string with the language currently selected in Settings. */
    private fun localizedString(resource: Int, vararg args: Any?): String =
        AppLocale.wrap(context).getString(resource, *args)

    fun setSearchQuery(query: String) {
        _state.update { it.copy(searchQuery = query) }
    }

    fun setTheme(theme: String) {
        settings.theme = theme
        _state.update { it.copy(currentTheme = theme) }
    }

    fun setThemeStyle(style: String) {
        val normalized = AppPreferenceNames.normalizeStyle(style)
        settings.themeStyle = normalized
        _state.update { it.copy(currentThemeStyle = normalized) }
    }

    fun completeUiOnboarding(style: String) {
        val normalized = AppPreferenceNames.normalizeStyle(style)
        settings.themeStyle = normalized
        settings.hasCompletedUiOnboarding = true
        _state.update {
            it.copy(
                currentThemeStyle = normalized,
                showUiOnboarding = false,
            )
        }
    }

    /** Selects the accent colour scheme applied to both design systems. */
    fun setColorScheme(scheme: String) {
        val normalized = AppPreferenceNames.normalizeColorScheme(scheme)
        settings.colorScheme = normalized
        _state.update { it.copy(currentColorScheme = normalized) }
    }

    /**
     * Selects the app language. The caller recreates the activity so resources reload.
     */
    fun setLanguage(language: String) {
        val supported = io.github.a092devs.nexfusion.core.OtaTranslations.knownLanguageCodes(context)
        val normalized = AppPreferenceNames.normalizeLanguage(language, supported)
        settings.language = normalized
        _state.update { it.copy(currentLanguage = normalized, availableLanguages = supported) }
    }

    /** Refreshes the OTA translation index and updates available languages in UI state. */
    fun refreshOtaLanguages() {
        viewModelScope.launch(Dispatchers.IO) {
            io.github.a092devs.nexfusion.core.OtaTranslations.syncIndex(context)
            val supported = io.github.a092devs.nexfusion.core.OtaTranslations.knownLanguageCodes(context)
            _state.update { it.copy(availableLanguages = supported) }
        }
    }

    /** Downloads the OTA language JSON if available, saves the preference, and invokes [onReady]. */
    fun selectLanguage(language: String, onReady: () -> Unit) {
        viewModelScope.launch {
            val supported = withContext(Dispatchers.IO) {
                io.github.a092devs.nexfusion.core.OtaTranslations.downloadLanguage(context, language)
                io.github.a092devs.nexfusion.core.OtaTranslations.knownLanguageCodes(context)
            }
            val normalized = AppPreferenceNames.normalizeLanguage(language, supported)
            settings.language = normalized
            _state.update { it.copy(currentLanguage = normalized, availableLanguages = supported) }
            onReady()
        }
    }

    /**
     * Miuix-only floating navigation bar. Disabled by default; switching this only changes which
     * Miuix navigation arrangement is used and never touches patch configuration.
     */
    fun setFloatingNavigation(enabled: Boolean) {
        settings.miuixFloatingNavigation = enabled
        _state.update { it.copy(floatingNavigation = enabled) }
    }

    /**
     * Miuix-only translucent liquid glass blur on floating navigation bar.
     */
    fun setFloatingBarTranslucent(enabled: Boolean) {
        settings.miuixFloatingBarTranslucent = enabled
        _state.update { it.copy(floatingBarTranslucent = enabled) }
    }

    fun setHideUninstalledApps(hide: Boolean) {
        settings.hideUninstalledApps = hide
        _state.update { it.copy(hideUninstalledApps = hide) }
    }

    fun setAppListMode(mode: String) {
        val normalized = AppPreferenceNames.normalizeAppListMode(mode)
        settings.appListMode = normalized
        _state.update { it.copy(appListMode = normalized) }
    }

    fun setShowPackageName(show: Boolean) {
        settings.showPackageName = show
        _state.update { it.copy(showPackageName = show) }
    }

    fun setVerboseLogging(enabled: Boolean) {
        settings.verboseLogging = enabled
        PatcherLog.verbose = BuildConfig.DEBUG || enabled
        _state.update { it.copy(verboseLogging = enabled) }
        val service = _state.value.service ?: return
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val prefs = service.getRemotePreferences(PrefKeys.BUNDLES_GROUP)
                if (!prefs.edit().putBoolean(PrefKeys.VERBOSE_LOGGING, enabled).commit()) {
                    prefs.edit().putBoolean(PrefKeys.VERBOSE_LOGGING, enabled).apply()
                }
            }
        }
    }

    fun exportDiagnosticsAndLogs(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val current = _state.value
                val sb = StringBuilder()
                sb.appendLine("=== NexFusion Diagnostics ===")
                sb.appendLine("App: ${BuildConfig.VERSION_NAME} (${BuildConfig.COMMIT_HASH} ${BuildConfig.BUILD_TYPE})")
                sb.appendLine("Framework: ${current.framework ?: "Unavailable"}")
                sb.appendLine("Verbose logging: ${current.verboseLogging}")
                sb.appendLine("Device: ${android.os.Build.MANUFACTURER} ${android.os.Build.MODEL} (${android.os.Build.DEVICE})")
                sb.appendLine("OS: Android ${android.os.Build.VERSION.RELEASE} (SDK ${android.os.Build.VERSION.SDK_INT})")
                sb.appendLine("Build: ${android.os.Build.DISPLAY}")
                sb.appendLine("ABIs: ${android.os.Build.SUPPORTED_ABIS.joinToString()}")
                sb.appendLine()
                sb.appendLine("=== Bundles (${current.bundles.size}) ===")
                current.bundles.forEach { b ->
                    sb.appendLine("- ${b.name} (${b.id}) v${b.version} enabled=${b.enabled} packages=${b.apps.size}")
                }
                sb.appendLine()
                sb.appendLine("=== Logs ===")
                sb.appendLine(collectLogcatLines())

                val out = context.contentResolver.openOutputStream(uri)
                    ?: throw java.io.IOException("Cannot open output stream for $uri")
                out.bufferedWriter(Charsets.UTF_8).use { it.write(sb.toString()) }
            }.onSuccess {
                message(R.string.export_logs_success)
            }.onFailure { err ->
                message(R.string.export_logs_failed, err.message ?: err.javaClass.simpleName)
            }
        }
    }

    private fun collectLogcatLines(): String {
        val sections = mutableListOf<String>()
        val hasRoot = runShellCommand(arrayOf("su", "-c", "id")) != null

        if (hasRoot) {
            val targetLogs = runShellCommand(
                arrayOf(
                    "su",
                    "-c",
                    "for f in /data/user/0/*/files/nexfusion/nexfusion.log /data/user_de/0/*/files/nexfusion/nexfusion.log; do " +
                        "[ -f \"\$f\" ] && echo \"=== \$f ===\" && tail -n 200 \"\$f\"; " +
                        "done",
                ),
            )
            if (!targetLogs.isNullOrBlank()) {
                sections += "--- Target App Patcher Logs ---\n$targetLogs"
            }

            val lspdLog = runShellCommand(
                arrayOf(
                    "su",
                    "-c",
                    "for f in /data/adb/lspd/log/modules_*.log /data/adb/lspd/log.old/modules_*.log /data/adb/lspd/log/all.log /data/adb/lspd/log/verbose_*.log; do " +
                        "[ -f \"\$f\" ] && echo \"=== \$f ===\" && tail -n 500 \"\$f\"; " +
                        "done",
                ),
            )
            if (!lspdLog.isNullOrBlank()) {
                sections += "--- LSPosed Module Log ---\n$lspdLog"
            }
        }

        val logcatCommands = listOfNotNull(
            if (hasRoot) {
                arrayOf("su", "-c", "logcat -d -v time -s NexFusion:V Xposed:V LSPosed-Bridge:V AndroidRuntime:E")
            } else {
                null
            },
            arrayOf("logcat", "-d", "-v", "time", "-s", "NexFusion:V", "Xposed:V", "LSPosed-Bridge:V", "AndroidRuntime:E"),
        )
        for (cmd in logcatCommands) {
            val out = runShellCommand(cmd)
            if (!out.isNullOrBlank()) {
                val filtered = out.lines().filterNot { it.startsWith("--------- beginning of ") }
                if (filtered.isNotEmpty()) {
                    val note = if (!hasRoot) " (non-root: target app & LSPosed logs omitted)" else ""
                    sections += "--- Logcat$note ---\n${filtered.takeLast(1500).joinToString("\n")}"
                    break
                }
            }
        }

        return if (sections.isNotEmpty()) {
            sections.joinToString("\n\n")
        } else if (!hasRoot) {
            "(No logs captured: NexFusion Manager does not have root access, so Android blocks reading target app logs and system logcat. Grant root to NexFusion Manager or export logs directly from LSPosed Manager.)"
        } else {
            "(No NexFusion or LSPosed log lines found)"
        }
    }

    private fun runShellCommand(cmd: Array<String>): String? = runCatching {
        val proc = ProcessBuilder(*cmd).redirectErrorStream(true).start()
        val text = proc.inputStream.bufferedReader().use { it.readText() }.trim()
        val code = proc.waitFor()
        if (code == 0 && text.isNotBlank()) text else null
    }.getOrNull()

    /** Re-reads bundles, sources, scope, and reconstructs the app catalog. */
    private var searchIndexJob: Job? = null

    fun refresh() {
        viewModelScope.launch(Dispatchers.IO) {
            val mgr = manager
            runCatching { mgr.syncInstalledSystemPackage() }
            val sources = store.all()
            val bundles = runCatching { mgr.installed }.getOrDefault(emptyList())
                .sortedWith(InstalledBundle.DisplayComparator)
            val stale = runCatching { mgr.staleScope() }.getOrDefault(emptyList())
            val remainingStale = if (stale.isNotEmpty()) {
                runCatching { mgr.removeScope(stale) }.getOrDefault(stale)
            } else {
                emptyList()
            }
            val unpromptedStale = remainingStale.filter { it !in promptedStaleScope }
            val missing = runCatching { mgr.missingScope() }.getOrDefault(emptyList())
            val ignored = runCatching { mgr.ignoredPackages }.getOrDefault(emptySet())

            // Synchronize each source's installedVersion with the actually installed bundle
            val syncedSources = sources.map { source ->
                val matchingBundle = bundles.find { it.sourceId == source.id }
                    ?: bundles.find { matchesKnownSource(it.id, source) }
                if (matchingBundle != null && matchingBundle.version != source.installedVersion) {
                    val updated = source.copy(installedVersion = matchingBundle.version)
                    store.save(updated)
                    updated
                } else if (matchingBundle == null && source.installedVersion != null) {
                    val updated = source.copy(installedVersion = null)
                    store.save(updated)
                    updated
                } else {
                    source
                }
            }

            var catalog = AppDiscovery.buildCatalog(context, bundles, missing.toSet(), syncedSources, ignored)
            val uninstalledIgnored = catalog.filter { it.isExcluded && !it.isInstalled }.map { it.packageName }
            val effectiveIgnored = if (uninstalledIgnored.isNotEmpty()) {
                uninstalledIgnored.forEach { pkg -> runCatching { mgr.setPackageIgnored(pkg, false) } }
                val cleaned = runCatching { mgr.ignoredPackages }.getOrDefault(ignored - uninstalledIgnored.toSet())
                catalog = AppDiscovery.buildCatalog(context, bundles, missing.toSet(), syncedSources, cleaned)
                cleaned
            } else {
                ignored
            }
            _state.update { state ->
                state.copy(
                    sources = syncedSources,
                    bundles = bundles,
                    hasLoadedBundles = true,
                    missingScope = missing,
                    staleScopePackages = unpromptedStale,
                    ignoredPackages = effectiveIgnored,
                    appCatalog = catalog,
                    currentTheme = settings.theme,
                    currentThemeStyle = settings.themeStyle,
                    currentColorScheme = settings.colorScheme,
                    currentLanguage = settings.language,
                    floatingNavigation = settings.miuixFloatingNavigation,
                    floatingBarTranslucent = settings.miuixFloatingBarTranslucent,
                )
            }

            searchIndexJob?.cancel()
            searchIndexJob = viewModelScope.launch(Dispatchers.IO) {
                val index = buildPatchSearchIndex(bundles)
                _state.update { it.copy(patchSearchIndex = index) }
            }
        }
    }

    private fun buildPatchSearchIndex(bundles: List<InstalledBundle>): Map<String, List<PatchSearchEntry>> {
        val mgr = manager
        val index = mutableMapOf<String, MutableList<PatchSearchEntry>>()
        val sortedBundles = bundles.sortedBy {
            File(context.filesDir, "bundles/${it.fileName}").length()
        }
        for (bundle in sortedBundles) {
            if (!bundle.enabled) continue
            val apps = runCatching { mgr.patches(bundle) }.getOrNull() ?: continue
            val bundleRes = BundleManifest.loadResources(
                context,
                File(context.filesDir, "bundles/${bundle.fileName}"),
            )
            for (appInfo in apps) {
                val list = index.getOrPut(appInfo.packageName) { mutableListOf() }
                for (patch in appInfo.patches) {
                    if (patch.name.isEmpty() || patch.name.startsWith("<")) continue
                    val (locName, locDesc) = BundleManifest.resolvePatchStrings(bundleRes, patch.name, patch.description)
                    list.add(PatchSearchEntry(patch.name, locName, locDesc))
                }
            }
        }
        return index
    }

    /** Checks NexFusion and all enabled sources for updates independently. */
    fun checkUpdates(userInitiated: Boolean = false) {
        // Cancel any in-progress check so repeated taps don't stack up.
        updateCheckJob?.cancel()
        val startMs = android.os.SystemClock.uptimeMillis()
        _state.update { it.copy(checkingUpdates = true) }
        updateCheckJob = viewModelScope.launch {
            try {
                if (!userInitiated) {
                    delay(150)
                }
            val appUpdate = withContext(Dispatchers.IO) { runCatching { AppUpdateChecker.latest() } }
            val sources = store.all()
            val currentReleases = _state.value.releases.toMutableMap()

            withContext(Dispatchers.IO) {
                for (source in sources) {
                    if (!source.enabled) continue
                    val result = runCatching { SourceClient.latestRelease(source, includePrerelease = false) }
                    if (result.isSuccess) {
                        val rel = result.getOrThrow()
                        releaseCache.put(source.id, rel)
                        store.updateStatus(source.id, System.currentTimeMillis(), null)
                        currentReleases[source.id] = Result.success(rel)
                    } else {
                        val err = result.exceptionOrNull()
                        store.updateStatus(source.id, source.lastRefreshTime, err?.message)
                        val cached = releaseCache.get(source.id)
                        if (cached != null) {
                            // Preserve cached release data so failure does not wipe the card
                            currentReleases[source.id] = Result.success(cached)
                        } else {
                            currentReleases[source.id] = Result.failure(err ?: Exception(localizedString(R.string.error_unknown)))
                        }
                    }
                }
            }

            _state.update {
                it.copy(
                    sources = store.all(),
                    appUpdate = appUpdate.getOrNull()?.takeIf { release -> release.isAvailable() },
                    releases = currentReleases,
                    checkingUpdates = false,
                )
            }
            if (settings.autoUpdatePatches) {
                for (source in store.all()) {
                    if (!source.enabled || source.installedVersion == null) continue
                    val rel = currentReleases[source.id]?.getOrNull() ?: continue
                    if (rel.version != source.installedVersion) {
                        install(source)
                    }
                }
            }
            if (userInitiated) {
                val state = _state.value
                val update = state.appUpdate
                when {
                    appUpdate.isFailure -> message(R.string.update_check_failed, appUpdate.exceptionOrNull()?.message)
                    update != null -> message(R.string.app_update_available, update.tag)
                    state.sourcesWithUpdates.isNotEmpty() -> message(R.string.patch_updates_available)
                    else -> message(R.string.up_to_date)
                }
            }
            } finally {
                if (userInitiated) {
                    val elapsed = android.os.SystemClock.uptimeMillis() - startMs
                    if (elapsed < 400L) {
                        delay(400L - elapsed)
                    }
                }
                _state.update { it.copy(checkingUpdates = false) }
            }
        }
    }

    /**
     * Directly downloads and installs an update for NexFusion in-app without third-party browsers.
     */
    fun downloadAndInstallUpdate(release: AppRelease) {
        val apkUrl = release.apkUrl
        if (apkUrl.isNullOrBlank()) {
            message(R.string.app_update_no_apk)
            return
        }

        viewModelScope.launch {
            val result = AppInstaller.downloadApk(
                context = context,
                tag = release.tag,
                apkUrl = apkUrl,
                onProgress = { downloadState ->
                    _state.update { it.copy(updateDownloadState = downloadState) }
                },
            )

            result.onSuccess { apkFile ->
                _state.update { it.copy(updateDownloadState = UpdateDownloadState.ReadyToInstall(apkFile)) }
                val installResult = AppInstaller.installApk(context, apkFile)
                installResult.onFailure { err ->
                    message(R.string.install_failed, err.message)
                }
            }.onFailure { err ->
                _state.update { it.copy(updateDownloadState = UpdateDownloadState.Error(err.message ?: localizedString(R.string.error_download_failed))) }
                message(R.string.download_failed, err.message)
            }
        }
    }

    // region Sources

    /** Refreshes a single source independently. */
    fun refreshSource(source: PatchSource) {
        _state.update { it.copy(busySources = it.busySources + source.id) }
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching { SourceClient.latestRelease(source, includePrerelease = false) }
            }
            _state.update { it.copy(busySources = it.busySources - source.id) }
            result.onSuccess { release ->
                releaseCache.put(source.id, release)
                store.updateStatus(source.id, System.currentTimeMillis(), null)
                _state.update {
                    it.copy(
                        releases = it.releases + (source.id to Result.success(release)),
                        sources = store.all(),
                    )
                }
                message(R.string.source_refreshed, source.name)
                if (settings.autoUpdatePatches && source.installedVersion != null && release.version != source.installedVersion) {
                    install(source)
                }
            }.onFailure { err ->
                store.updateStatus(source.id, source.lastRefreshTime, err.message)
                val cached = releaseCache.get(source.id)
                val effective = if (cached != null) Result.success(cached) else Result.failure(err)
                _state.update {
                    it.copy(
                        releases = it.releases + (source.id to effective),
                        sources = store.all(),
                    )
                }
                message(R.string.source_refresh_failed, source.name, err.message)
            }
        }
    }

    fun setSourceEnabled(source: PatchSource, enabled: Boolean) {
        store.setEnabled(source.id, enabled)
        refresh()
    }

    fun install(source: PatchSource) {
        val mgr = manager
        _state.update {
            it.copy(
                busySources = it.busySources + source.id,
                sourceDownloadProgress = it.sourceDownloadProgress + (source.id to SourceDownloadProgress(
                    bundleName = "",
                    bundleIndex = 1,
                    totalBundles = 1,
                    progress = -1f,
                    bytesDownloaded = 0L,
                    totalBytes = 0L,
                    isInstalling = false,
                ))
            )
        }
        val before = mgr.installed
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val release = runCatching {
                        SourceClient.latestRelease(source, includePrerelease = false)
                    }.getOrElse { err ->
                        _state.value.releases[source.id]?.getOrNull() ?: throw err
                    }
                    val totalBundles = release.bundles.size
                    val bundles = release.bundles.mapIndexed { index, (bundleName, url) ->
                        val connection = SourceClient.open(url)
                        val totalBytes = connection.contentLengthLong
                        _state.update {
                            it.copy(
                                sourceDownloadProgress = it.sourceDownloadProgress + (source.id to SourceDownloadProgress(
                                    bundleName = bundleName,
                                    bundleIndex = index + 1,
                                    totalBundles = totalBundles,
                                    progress = if (totalBytes > 0) 0f else -1f,
                                    bytesDownloaded = 0L,
                                    totalBytes = totalBytes,
                                    isInstalling = false,
                                ))
                            )
                        }
                        var lastReportedPct = -1
                        var lastReportedTime = 0L
                        connection.inputStream.use { stream ->
                            mgr.install(
                                input = stream,
                                sourceId = source.id,
                                totalBytes = totalBytes,
                                expectedSha256 = release.bundleChecksums[bundleName],
                            ) { downloaded, total ->
                                val pct = if (total > 0) (downloaded.toFloat() / total).coerceIn(0f, 1f) else -1f
                                val pctInt = if (pct >= 0f) (pct * 100).toInt() else -1
                                val now = System.currentTimeMillis()
                                if (pctInt != lastReportedPct || now - lastReportedTime > 100L || downloaded == total) {
                                    lastReportedPct = pctInt
                                    lastReportedTime = now
                                    _state.update {
                                        it.copy(
                                            sourceDownloadProgress = it.sourceDownloadProgress + (source.id to SourceDownloadProgress(
                                                bundleName = bundleName,
                                                bundleIndex = index + 1,
                                                totalBundles = totalBundles,
                                                progress = pct,
                                                bytesDownloaded = downloaded,
                                                totalBytes = total,
                                                isInstalling = false,
                                            ))
                                        )
                                    }
                                }
                            }
                        }
                    }
                    _state.update {
                        it.copy(
                            sourceDownloadProgress = it.sourceDownloadProgress + (source.id to SourceDownloadProgress(
                                bundleName = "",
                                bundleIndex = totalBundles,
                                totalBundles = totalBundles,
                                progress = 1f,
                                bytesDownloaded = 0L,
                                totalBytes = 0L,
                                isInstalling = true,
                            ))
                        )
                    }
                    releaseCache.put(source.id, release)
                    store.save(source.copy(installedVersion = release.version, lastRefreshTime = System.currentTimeMillis(), lastError = null))
                    release to bundles
                }
            }
            _state.update {
                it.copy(
                    busySources = it.busySources - source.id,
                    sourceDownloadProgress = it.sourceDownloadProgress - source.id,
                )
            }
            result.onSuccess { (release, bundles) ->
                _state.update { it.copy(releases = it.releases + (source.id to Result.success(release)), sources = store.all()) }
                message(R.string.bundles_installed, bundles.joinToString { "${it.name} ${it.version}" })
                requestMissingScope(bundles.flatMap { newApps(it, before) })
            }.onFailure { err ->
                actionMessage(
                    text = localizedString(R.string.install_failed, err.message),
                    actionLabel = localizedString(R.string.action_retry),
                ) { install(source) }
            }
            refresh()
        }
    }

    fun updateAll() = _state.value.sourcesWithUpdates.forEach(::install)

    fun addSource(name: String, url: String, prerelease: Boolean) {
        val trimmed = url.trim()
        if (trimmed.isEmpty()) return
        val provenance = SourceProvenance.fromUrl(trimmed)
        val source = PatchSource.create(
            name = name.trim().ifEmpty { trimmed.substringAfterLast('/') },
            url = trimmed,
            prerelease = prerelease,
            provenance = provenance,
        )
        store.save(source)
        refresh()
        refreshSource(source)
    }

    fun removeSource(source: PatchSource) {
        store.remove(source.id)
        releaseCache.remove(source.id)
        refresh()
    }

    /** Inspects an externally opened .nxb URI and queues a confirmation dialog before installing. */
    fun prepareBundleImport(uri: Uri) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val fileName = runCatching {
                        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                            if (cursor.moveToFirst()) cursor.getString(0) else null
                        }
                    }.getOrNull() ?: uri.lastPathSegment?.substringAfterLast('/')

                    val tmp = File.createTempFile("preview", ".apk", context.cacheDir)
                    try {
                        val stream = context.contentResolver.openInputStream(uri)
                            ?: error("Cannot open file")
                        stream.use { input ->
                            tmp.outputStream().use { output -> input.copyTo(output) }
                        }
                        val manifest = io.github.a092devs.nexfusion.core.BundleManifest.read(context.packageManager, tmp)
                        val existing = manager.installed.find { it.id == manifest.id }
                        PendingBundleImport(
                            uri = uri,
                            fileName = fileName,
                            name = manifest.name,
                            version = manifest.version,
                            author = manifest.author,
                            description = manifest.description,
                            installedVersion = existing?.version,
                        )
                    } finally {
                        tmp.delete()
                    }
                }
            }
            result.onSuccess { pending ->
                _state.update { it.copy(pendingImport = pending) }
            }.onFailure {
                message(R.string.install_failed, it.message)
            }
        }
    }

    fun confirmPendingImport() {
        val pending = _state.value.pendingImport ?: return
        _state.update { it.copy(pendingImport = null) }
        importBundle(pending.uri)
    }

    fun dismissPendingImport() {
        _state.update { it.copy(pendingImport = null) }
    }

    fun importBundle(uri: Uri) {
        val displayName = resolveDocumentName(uri)
        if (displayName != null && !displayName.endsWith(".nxb", ignoreCase = true)) {
            message(R.string.message_import_nxb_only)
            return
        }
        val mgr = manager
        val before = mgr.installed
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openInputStream(uri)!!.use { stream ->
                        val installed = mgr.install(stream, null)
                        val matchingSource = store.all().find { s ->
                            s.id == installed.sourceId || matchesKnownSource(installed.id, s)
                        }
                        if (matchingSource != null) {
                            if (installed.sourceId == null) {
                                val updatedBundle = installed.copy(sourceId = matchingSource.id)
                                val updatedList = mgr.installed.map { if (it.id == updatedBundle.id) updatedBundle else it }
                                mgr.updateInstalled(updatedList)
                            }
                            store.save(matchingSource.copy(installedVersion = installed.version))
                        }
                        installed
                    }
                }
            }
            result.onSuccess {
                message(R.string.bundles_installed, "${it.name} ${it.version}")
                requestMissingScope(newApps(it, before))
            }.onFailure { message(R.string.install_failed, it.message) }
            refresh()
        }
    }

    // endregion

    // region Bundles

    fun setEnabled(bundle: InstalledBundle, enabled: Boolean) {
        val mgr = manager
        mgr.setEnabled(bundle, enabled)
        if (enabled) requestMissingScope(bundle.apps.keys)
        refresh()
    }

    fun uninstall(bundle: InstalledBundle) {
        viewModelScope.launch(Dispatchers.IO) {
            val mgr = manager
            mgr.uninstall(bundle)
            store.all().find {
                it.id == bundle.sourceId || matchesKnownSource(bundle.id, it)
            }?.let { source ->
                if (mgr.installed.none { it.sourceId == source.id || matchesKnownSource(it.id, source) }) {
                    store.save(source.copy(installedVersion = null))
                }
            }
            refresh()
        }
    }

    /** Apps of [bundle] it did not patch before this install, so updates do not ask again for declined apps. */
    private fun newApps(bundle: InstalledBundle, before: List<InstalledBundle>): Set<String> =
        bundle.apps.keys - before.find { it.id == bundle.id }?.apps?.keys.orEmpty()

    // endregion

    // region Scope

    /** Hooked apps only load bundles if the app is in the module scope. */
    fun setAppIgnored(packageName: String, ignored: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            manager.setPackageIgnored(packageName, ignored)
            val appName = AppDiscovery.queryPackage(context, packageName).appLabel
            val msg = if (ignored) {
                localizedString(R.string.message_package_excluded, appName)
            } else {
                localizedString(R.string.message_package_included, appName)
            }
            message(msg)
            if (!ignored) {
                requestMissingScope(listOf(packageName))
            } else {
                val remaining = runCatching { manager.removeScope(listOf(packageName)) }.getOrDefault(listOf(packageName))
                if (remaining.isNotEmpty()) {
                    _state.update { it.copy(staleScopePackages = (it.staleScopePackages + remaining).distinct()) }
                }
            }
            refresh()
        }
    }

    fun dismissStaleScopeDialog() {
        promptedStaleScope.addAll(_state.value.staleScopePackages)
        _state.update { it.copy(staleScopePackages = emptyList()) }
    }

    fun requestMissingScope(packages: Collection<String> = _state.value.missingScope) {
        val mgr = manager
        val missing = runCatching { mgr.missingScope() }.getOrDefault(emptyList()).filter { it in packages }
        if (missing.isEmpty()) return
        mgr.requestScope(missing) { result ->
            message(result)
            viewModelScope.launch { refresh() }
        }
    }

    /** Frameworks only put a legacy module's own app in its scope by themselves, so NexFusion asks for it. */
    private fun requestOwnScope(service: XposedService) {
        if (ownScopeRequested) return
        ownScopeRequested = true
        val packageName = context.packageName
        if (runCatching { packageName in service.scope }.getOrDefault(true)) return
        runCatching { service.requestScope(listOf(packageName), object : XposedService.OnScopeEventListener {}) }
    }

    // endregion

    // region Patches of an app

    private fun activeBundlesFor(state: ManagerState, packageName: String): List<InstalledBundle> {
        val enabledSourceIds = state.sources.filter { it.enabled }.map { it.id }.toSet()
        return state.bundles
            .filter { it.enabled && (it.sourceId == null || it.sourceId in enabledSourceIds) && packageName in it.apps }
            .sortedWith(InstalledBundle.DisplayComparator)
    }

    /** Synchronously returns cached patches if already loaded into memory. */
    fun getCachedPatches(packageName: String): Result<List<BundlePatches>>? {
        val state = _state.value
        val mgr = manager
        val activeBundles = activeBundlesFor(state, packageName)
        if (activeBundles.isEmpty()) return null
        if (!activeBundles.all { mgr.getCachedPatches(it) != null }) return null
        return runCatching {
            val service = state.service
            val prefs = service?.let { runCatching { it.getRemotePreferences(packageName) }.getOrNull() }
            val pkgPrefs = runCatching {
                context.getSharedPreferences("nexfusion_prefs_$packageName", Context.MODE_PRIVATE)
            }.getOrNull()
            val bundlePatchLists = activeBundles.map { bundle ->
                val apps: List<AppPatchInfo> = mgr.getCachedPatches(bundle).orEmpty().filter { it.packageName == packageName }
                val localPrefs = runCatching {
                    context.getSharedPreferences("nexfusion_patch_prefs_${bundle.id}", Context.MODE_PRIVATE)
                }.getOrNull()
                val pendingMigrations = mutableListOf<Pair<String, Boolean>>()
                val patches = apps.flatMap { it.patches.asList() }
                    .filter { it.name.isNotEmpty() && !it.name.startsWith("<") }
                    .sortedBy { it.name }
                    .map { patch ->
                        val key = patchPreferenceKey(bundle.id, patch.name)
                        val isEnabled = prefs?.let { p ->
                            if (p.contains(key)) p.getBoolean(key, patch.use) else null
                        } ?: pkgPrefs?.takeIf { it.contains(key) }?.getBoolean(key, patch.use)
                        ?: localPrefs?.takeIf { it.contains(key) }?.getBoolean(key, patch.use)
                        ?: patch.use
                        if (prefs != null && !prefs.contains(key)) {
                            if (pkgPrefs?.contains(key) == true || localPrefs?.contains(key) == true) {
                                pendingMigrations += key to isEnabled
                            }
                        }
                        patch to isEnabled
                    }
                if (prefs != null && pendingMigrations.isNotEmpty()) {
                    runCatching {
                        prefs.edit().apply {
                            for ((k, v) in pendingMigrations) putBoolean(k, v)
                        }.apply()
                    }
                }
                val sourceName = state.sources.find { it.id == bundle.sourceId }?.name
                Triple(bundle, patches, sourceName)
            }
            val allNames = bundlePatchLists.flatMap { (_, patches, _) -> patches.map { it.first.name } }
            val duplicates = allNames.groupingBy { it }.eachCount().filter { it.value > 1 }.keys
            bundlePatchLists.map { (bundle, patches, sourceName) ->
                BundlePatches(bundle, patches, duplicates, sourceName)
            }
        }
    }

    /** Loads the patches enabled bundles provide for [packageName], with offline fallback. */
    suspend fun patches(packageName: String): Result<List<BundlePatches>> = withContext(Dispatchers.IO) {
        runCatching {
            val state = _state.value
            val service = state.service
            val mgr = manager
            val prefs = service?.let { runCatching { it.getRemotePreferences(packageName) }.getOrNull() }
            val pkgPrefs = runCatching {
                context.getSharedPreferences("nexfusion_prefs_$packageName", Context.MODE_PRIVATE)
            }.getOrNull()
            val activeBundles = activeBundlesFor(state, packageName)
            val bundlePatchLists = activeBundles.map { bundle ->
                val apps: List<AppPatchInfo> = mgr.patches(bundle).filter { it.packageName == packageName }
                val localPrefs = runCatching {
                    context.getSharedPreferences("nexfusion_patch_prefs_${bundle.id}", Context.MODE_PRIVATE)
                }.getOrNull()
                val pendingMigrations = mutableListOf<Pair<String, Boolean>>()
                val patches = apps.flatMap { it.patches.asList() }
                    .filter { it.name.isNotEmpty() && !it.name.startsWith("<") }
                    .sortedBy { it.name }
                    .map { patch ->
                        val key = patchPreferenceKey(bundle.id, patch.name)
                        val isEnabled = prefs?.let { p ->
                            if (p.contains(key)) p.getBoolean(key, patch.use) else null
                        } ?: pkgPrefs?.takeIf { it.contains(key) }?.getBoolean(key, patch.use)
                        ?: localPrefs?.takeIf { it.contains(key) }?.getBoolean(key, patch.use)
                        ?: patch.use
                        if (prefs != null && !prefs.contains(key)) {
                            if (pkgPrefs?.contains(key) == true || localPrefs?.contains(key) == true) {
                                pendingMigrations += key to isEnabled
                            }
                        }
                        patch to isEnabled
                    }
                if (prefs != null && pendingMigrations.isNotEmpty()) {
                    runCatching {
                        prefs.edit().apply {
                            for ((k, v) in pendingMigrations) putBoolean(k, v)
                        }.apply()
                    }
                }
                val sourceName = state.sources.find { it.id == bundle.sourceId }?.name
                Triple(bundle, patches, sourceName)
            }
            val allNames = bundlePatchLists.flatMap { (_, patches, _) -> patches.map { it.first.name } }
            val duplicates = allNames.groupingBy { it }.eachCount().filter { it.value > 1 }.keys
            bundlePatchLists.map { (bundle, patches, sourceName) ->
                BundlePatches(bundle, patches, duplicates, sourceName)
            }
        }
    }

    fun setPatchEnabled(packageName: String, bundle: InstalledBundle, patch: Patch, enabled: Boolean) {
        val service = _state.value.service
        val key = patchPreferenceKey(bundle.id, patch.name)
        val now = System.currentTimeMillis()
        var remoteSuccess = false
        if (service != null) {
            runCatching {
                val prefs = service.getRemotePreferences(packageName)
                if (!prefs.edit().putBoolean(key, enabled).commit()) {
                    prefs.edit().putBoolean(key, enabled).apply()
                }
                remoteSuccess = true
            }.onFailure {
                android.util.Log.w("NexFusion", "Failed to write remote preferences for $packageName: ${it.message}")
                runCatching { requestMissingScope(listOf(packageName)) }
            }
        }
        runCatching {
            val pkgPrefs = context.getSharedPreferences("nexfusion_prefs_$packageName", Context.MODE_PRIVATE)
            pkgPrefs.edit().putBoolean(key, enabled).putLong("${key}_timestamp", now).apply()
        }
        runCatching {
            val localPrefs = context.getSharedPreferences("nexfusion_patch_prefs_${bundle.id}", Context.MODE_PRIVATE)
            localPrefs.edit().putBoolean(key, enabled).putLong("${key}_timestamp", now).apply()
        }
        if (service == null) {
            message(R.string.message_settings_pending_lsposed)
        }
    }

    /** Sets every patch of the app to enabled, to its default, or to disabled. */
    fun setAllPatches(packageName: String, patches: List<BundlePatches>, state: Boolean? = null) {
        val service = _state.value.service
        var remoteSuccess = false
        if (service != null) {
            runCatching {
                val prefs = service.getRemotePreferences(packageName)
                val editor = prefs.edit()
                for (group in patches) for ((patch, _) in group.patches) {
                    val value = state ?: patch.use
                    editor.putBoolean(patchPreferenceKey(group.bundle.id, patch.name), value)
                }
                if (!editor.commit()) {
                    editor.apply()
                }
                remoteSuccess = true
            }.onFailure {
                android.util.Log.w("NexFusion", "Failed to write remote preferences for $packageName: ${it.message}")
                runCatching { requestMissingScope(listOf(packageName)) }
            }
        }
        val now = System.currentTimeMillis()
        runCatching {
            val pkgPrefs = context.getSharedPreferences("nexfusion_prefs_$packageName", Context.MODE_PRIVATE)
            val pkgEditor = pkgPrefs.edit()
            for (group in patches) for ((patch, _) in group.patches) {
                val value = state ?: patch.use
                val key = patchPreferenceKey(group.bundle.id, patch.name)
                pkgEditor.putBoolean(key, value).putLong("${key}_timestamp", now)
            }
            pkgEditor.apply()
        }
        for (group in patches) {
            runCatching {
                val localPrefs = context.getSharedPreferences("nexfusion_patch_prefs_${group.bundle.id}", Context.MODE_PRIVATE)
                val localEditor = localPrefs.edit()
                for ((patch, _) in group.patches) {
                    val value = state ?: patch.use
                    val key = patchPreferenceKey(group.bundle.id, patch.name)
                    localEditor.putBoolean(key, value).putLong("${key}_timestamp", now)
                }
                localEditor.apply()
            }
        }
        if (service == null) {
            message(R.string.message_lsposed_inactive)
        }
    }

    /** Sets every patch of the app to its default (or to off, if [defaults] is false). */
    fun resetPatches(packageName: String, patches: List<BundlePatches>, defaults: Boolean) {
        setAllPatches(packageName, patches, if (defaults) null else false)
    }

    /** Force stops the target application via root 'am force-stop' with background process kill fallback. */
    fun forceStopApp(packageName: String) {
        viewModelScope.launch(Dispatchers.IO) {
            var stoppedViaRoot = false
            val rootCommands = listOf(
                "/system/bin/am force-stop --user 0 $packageName",
                "/system/bin/am force-stop $packageName",
                "am force-stop $packageName",
            )
            for (cmd in rootCommands) {
                if (stoppedViaRoot) break
                runCatching {
                    val process = Runtime.getRuntime().exec(arrayOf("su", "-c", cmd))
                    process.inputStream.bufferedReader().use { it.readText() }
                    process.errorStream.bufferedReader().use { it.readText() }
                    val finished = process.waitFor(3, java.util.concurrent.TimeUnit.SECONDS)
                    if (finished && process.exitValue() == 0) {
                        stoppedViaRoot = true
                    } else if (!finished) {
                        process.destroyForcibly()
                    }
                }
            }
            if (!stoppedViaRoot) {
                runCatching {
                    val am = context.getSystemService(android.content.Context.ACTIVITY_SERVICE) as? android.app.ActivityManager
                    am?.killBackgroundProcesses(packageName)
                }
            }
            val appLabel = runCatching {
                val pm = context.packageManager
                pm.getApplicationLabel(pm.getApplicationInfo(packageName, 0)).toString()
            }.getOrDefault(packageName)

            withContext(Dispatchers.Main) {
                if (stoppedViaRoot) {
                    message(R.string.message_app_force_stopped, appLabel)
                } else {
                    openAppInfo(packageName)
                    message(R.string.message_app_info_opened, appLabel)
                }
            }
        }
    }

    /** Opens Android System App Info settings page for the specified package. */
    fun openAppInfo(packageName: String) {
        val intent = android.content.Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = android.net.Uri.fromParts("package", packageName, null)
            flags = android.content.Intent.FLAG_ACTIVITY_NEW_TASK
        }
        runCatching {
            context.startActivity(intent)
        }.onFailure {
            message(R.string.message_app_info_failed, packageName)
        }
    }

    /** Launches the target application via its default launcher intent. */
    fun launchApp(packageName: String) {
        val pm = context.packageManager
        val appLabel = runCatching {
            pm.getApplicationLabel(pm.getApplicationInfo(packageName, 0)).toString()
        }.getOrDefault(packageName)
        val intent = pm.getLaunchIntentForPackage(packageName)?.apply {
            addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (intent == null) {
            message(R.string.message_app_launch_failed, appLabel)
            return
        }
        runCatching {
            context.startActivity(intent)
        }.onFailure {
            message(R.string.message_app_launch_failed, appLabel)
        }
    }

    private fun resolveDocumentName(uri: Uri): String? {
        runCatching {
            context.contentResolver.query(
                uri,
                arrayOf(android.provider.OpenableColumns.DISPLAY_NAME),
                null,
                null,
                null,
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) return cursor.getString(idx)
                }
            }
        }
        return uri.lastPathSegment
    }

    // endregion

    // region Diagnostics & Cache

    fun refreshCacheSize() {
        viewModelScope.launch(Dispatchers.IO) {
            val bytes = CacheManager.getCacheSize(context)
            cacheSizeText.value = CacheManager.formatSize(bytes)
        }
    }

    fun clearCache() {
        viewModelScope.launch(Dispatchers.IO) {
            val freedBytes = CacheManager.clearAll(context)
            val freedStr = CacheManager.formatSize(freedBytes)
            refreshCacheSize()
            message(R.string.cache_cleared, freedStr)
        }
    }

    fun clearDexKitCache() = clearCache()

    // endregion

    // region Launcher icon & Stealth

    private val launcherAlias get() = ComponentName(context, "io.github.a092devs.nexfusion.ui.MainActivityAlias")
    private val moduleSettingsAlias get() = ComponentName(context, "io.github.a092devs.nexfusion.ui.ModuleSettingsAlias")

    var launcherIconHidden: Boolean
        get() = context.packageManager.getComponentEnabledSetting(launcherAlias) ==
            PackageManager.COMPONENT_ENABLED_STATE_DISABLED
        set(hidden) {
            val state = if (hidden) PackageManager.COMPONENT_ENABLED_STATE_DISABLED else PackageManager.COMPONENT_ENABLED_STATE_ENABLED
            if (hidden) {
                runCatching {
                    val intent = android.content.Intent(context, MainActivity::class.java).apply {
                        putExtra(MainActivity.EXTRA_DESTINATION, MainActivity.DESTINATION_SETTINGS)
                        addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK or android.content.Intent.FLAG_ACTIVITY_NO_ANIMATION)
                    }
                    context.startActivity(intent)
                }
                android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
                    runCatching {
                        context.packageManager.setComponentEnabledSetting(launcherAlias, state, PackageManager.DONT_KILL_APP)
                    }
                }, 250L)
            } else {
                context.packageManager.setComponentEnabledSetting(launcherAlias, state, PackageManager.DONT_KILL_APP)
            }
            // Ensure moduleSettingsAlias is always enabled so Vector / LSPosed can launch the app even if hidden from launcher
            runCatching {
                context.packageManager.setComponentEnabledSetting(
                    moduleSettingsAlias,
                    PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                    PackageManager.DONT_KILL_APP,
                )
            }
        }

    // endregion

    // region Backup & Restore

    fun exportPatchPreferences(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            val service = _state.value.service
            val bundles = _state.value.bundles
            val knownPackages = (_state.value.bundles.flatMap { it.apps.keys } + _state.value.appCatalog.map { it.packageName }).distinct()
            val ignored = _state.value.ignoredPackages
            val enabledSources = _state.value.sources.filter { it.enabled }.map { it.id }.toSet()
            val backup = PatchSettingsBackup.createBackup(context, service, bundles, knownPackages, ignored, enabledSources)

            runCatching {
                val output = context.contentResolver.openOutputStream(uri)
                    ?: throw java.io.IOException("Cannot open output stream for $uri")
                output.use { PatchSettingsBackup.exportToStream(it, backup) }
                withContext(Dispatchers.Main) {
                    message(R.string.message_backup_export_success, backup.packages.size, backup.totalPatches)
                }
            }.onFailure { err ->
                withContext(Dispatchers.Main) {
                    message(R.string.message_backup_export_failed, err.localizedMessage ?: err.javaClass.simpleName)
                }
            }
        }
    }

    fun parseBackupFile(uri: Uri, onResult: (PatchBackupData?) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            val parsed = runCatching {
                val input = context.contentResolver.openInputStream(uri)
                    ?: throw java.io.IOException("Cannot open input stream for $uri")
                input.use { PatchSettingsBackup.parseFromStream(it) }
            }.onFailure { err ->
                withContext(Dispatchers.Main) {
                    message(R.string.error_invalid_backup_file)
                }
            }.getOrNull()

            withContext(Dispatchers.Main) {
                onResult(parsed)
            }
        }
    }

    fun restorePatchPreferences(backup: PatchBackupData) {
        viewModelScope.launch(Dispatchers.IO) {
            val service = _state.value.service
            val bundles = _state.value.bundles
            val result = PatchSettingsBackup.applyBackup(context, service, bundles, backup) { pkg, ignored ->
                setAppIgnored(pkg, ignored)
            }

            withContext(Dispatchers.Main) {
                if (result.success) {
                    message(R.string.message_restore_success, result.packagesRestored, result.patchesRestored)
                    if (result.missingScopePackages.isNotEmpty()) {
                        requestMissingScope(result.missingScopePackages)
                    }
                    refresh()
                } else {
                    message(R.string.message_restore_failed, result.error ?: context.getString(R.string.error_unknown))
                }
            }
        }
    }

    // endregion

    private fun isDefaultPatchesBundleId(id: String): Boolean =
        id == "io.github.a092devs.nexfusion" || id == "io.github.a092devs.nexfusion.patches"

    private fun isExtrasBundleId(id: String): Boolean =
        id == "io.github.a092devs.nexfusion.extras"

    private fun matchesKnownSource(bundleId: String, source: PatchSource): Boolean =
        (isDefaultPatchesBundleId(bundleId) && (source.id == PatchSource.default.id || source.url.contains("Nexfusion-Patches", ignoreCase = true))) ||
            (isExtrasBundleId(bundleId) && (source.id == PatchSource.extras.id || source.url.contains("NexFusion-Extras", ignoreCase = true)))
}
