package io.github.a092devs.nexfusion.ui.screens

import android.text.format.DateUtils
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.a092devs.nexfusion.core.BuildConfig
import io.github.a092devs.nexfusion.core.R
import io.github.a092devs.nexfusion.manager.PatchBackupData
import io.github.a092devs.nexfusion.ui.ManagerViewModel
import io.github.a092devs.nexfusion.ui.theme.ColorPalette
import io.github.a092devs.nexfusion.ui.theme.isMiuixStyle
import io.github.a092devs.nexfusion.updates.AppPreferenceNames
import io.github.a092devs.nexfusion.updates.AppSettings
import top.yukonga.miuix.kmp.basic.Card as MiuixCard
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.SmallTopAppBar as UnusedMiuixTopAppBar
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.preference.SwitchPreference

private val licenses = listOf(
    Triple("compose-miuix-ui", "Apache License 2.0, YuKongA", "https://github.com/compose-miuix-ui/miuix"),
    Triple("Morphe Patcher", "GNU General Public License v3.0", "https://github.com/MorpheApp/morphe-patcher"),
    Triple("DexKit", "LGPL-3.0, LuckyPray", "https://github.com/LuckyPray/DexKit"),
    Triple("smali / dexlib2", "BSD 3-Clause, Google", "https://github.com/google/smali"),
    Triple("Kotlin", "Apache License 2.0, JetBrains", "https://kotlinlang.org"),
    Triple("AndroidX, Jetpack Compose", "Apache License 2.0, Google", "https://developer.android.com/jetpack/androidx"),
    Triple("libxposed", "Apache License 2.0", "https://github.com/libxposed"),
    Triple("LSPosed", "GNU General Public License v3.0", "https://github.com/LSPosed/LSPosed"),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(viewModel: ManagerViewModel, outerPadding: PaddingValues) {
    val context = LocalContext.current
    val settings = viewModel.settings
    val state by viewModel.state.collectAsState()
    val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior()
    val isMiuix = isMiuixStyle

    var notifyApp by remember { mutableStateOf(settings.notifyAppUpdates) }
    var notifyPatches by remember { mutableStateOf(settings.notifyPatchUpdates) }
    var autoUpdatePatches by remember { mutableStateOf(settings.autoUpdatePatches) }
    var iconHidden by remember { mutableStateOf(viewModel.launcherIconHidden) }
    var showThemeDialog by remember { mutableStateOf(false) }
    var showUpdateChannelDialog by remember { mutableStateOf(false) }
    var showBuildTypeDialog by remember { mutableStateOf(false) }
    var showThemeStyleDialog by remember { mutableStateOf(false) }
    var showColorSchemeDialog by remember { mutableStateOf(false) }
    var showLanguageDialog by remember { mutableStateOf(false) }
    var showLicenses by remember { mutableStateOf(false) }
    var pendingRestoreBackup by remember { mutableStateOf<PatchBackupData?>(null) }
    val defaultBackupFilename = remember {
        val date = java.text.SimpleDateFormat("yyyyMMdd", java.util.Locale.US).format(java.util.Date())
        "nexfusion-patches-backup-$date.json"
    }
    val defaultLogsFilename = remember {
        val date = java.text.SimpleDateFormat("yyyyMMdd-HHmm", java.util.Locale.US).format(java.util.Date())
        "nexfusion-diagnostics-$date.txt"
    }

    val exportLogsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/plain")
    ) { uri ->
        if (uri != null) {
            viewModel.exportDiagnosticsAndLogs(uri)
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            viewModel.exportPatchPreferences(uri)
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.parseBackupFile(uri) { parsed ->
                if (parsed != null) {
                    pendingRestoreBackup = parsed
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        viewModel.refreshCacheSize()
    }

    val transparent = ListItemDefaults.colors(containerColor = Color.Transparent)

    val currentThemeLabel = when (state.currentTheme) {
        AppSettings.THEME_LIGHT -> stringResource(R.string.theme_light)
        AppSettings.THEME_DARK -> stringResource(R.string.theme_dark)
        AppSettings.THEME_AMOLED -> stringResource(R.string.theme_amoled)
        else -> stringResource(R.string.theme_system)
    }

    val currentUpdateChannelLabel = when (state.updateChannel) {
        AppSettings.UPDATE_CHANNEL_BETA -> stringResource(R.string.update_channel_beta)
        else -> stringResource(R.string.update_channel_stable)
    }

    val currentBuildTypeLabel = when (state.updateBuildType) {
        AppSettings.BUILD_TYPE_DEBUG -> stringResource(R.string.update_build_type_debug)
        else -> stringResource(R.string.update_build_type_release)
    }

    val currentThemeStyleLabel = when (state.currentThemeStyle) {
        AppSettings.THEME_STYLE_MIUIX -> stringResource(R.string.theme_style_miuix)
        else -> stringResource(R.string.theme_style_material3)
    }

    val currentColorSchemeLabel = when (state.currentColorScheme) {
        AppPreferenceNames.COLOR_SCHEME_SUNSET -> stringResource(R.string.color_scheme_sunset)
        AppPreferenceNames.COLOR_SCHEME_EMERALD -> stringResource(R.string.color_scheme_emerald)
        AppPreferenceNames.COLOR_SCHEME_ROSE -> stringResource(R.string.color_scheme_rose)
        AppPreferenceNames.COLOR_SCHEME_AMBER -> stringResource(R.string.color_scheme_amber)
        AppPreferenceNames.COLOR_SCHEME_INDIGO -> stringResource(R.string.color_scheme_indigo)
        AppPreferenceNames.COLOR_SCHEME_FUCHSIA -> stringResource(R.string.color_scheme_fuchsia)
        AppPreferenceNames.COLOR_SCHEME_LIME -> stringResource(R.string.color_scheme_lime)
        else -> stringResource(R.string.color_scheme_default)
    }

    if (isMiuix) {
        // Genuine Miuix layout with Card containers, SmallTitle headers, and native Miuix preferences
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
        ) {
            MiuixAlignedTopAppBar(
                title = stringResource(R.string.nav_settings),
                color = MaterialTheme.colorScheme.background,
                actions = {
                    ThemedIconButton(onClick = { showLanguageDialog = true }) {
                        Icon(
                            imageVector = Icons.Rounded.Translate,
                            contentDescription = stringResource(R.string.language_title),
                            tint = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                },
            )

            LazyColumn(
                contentPadding = PaddingValues(top = 8.dp, bottom = 24.dp + outerPadding.calculateBottomPadding()),
                modifier = Modifier.fillMaxSize(),
            ) {
                item { SmallTitle(insideMargin = MiuixSectionTitleMargin, text = stringResource(R.string.settings_updates)) }
                item {
                    MiuixCard(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)) {
                        SwitchPreference(
                            title = stringResource(R.string.setting_notify_app),
                            summary = stringResource(R.string.setting_notify_app_summary),
                            checked = notifyApp,
                            onCheckedChange = { notifyApp = it; settings.notifyAppUpdates = it },
                        )
                        SwitchPreference(
                            title = stringResource(R.string.setting_notify_patches),
                            summary = stringResource(R.string.setting_notify_patches_summary),
                            checked = notifyPatches,
                            onCheckedChange = { notifyPatches = it; settings.notifyPatchUpdates = it },
                        )
                        SwitchPreference(
                            title = stringResource(R.string.setting_auto_update_patches),
                            summary = stringResource(R.string.setting_auto_update_patches_summary),
                            checked = autoUpdatePatches,
                            onCheckedChange = {
                                autoUpdatePatches = it
                                settings.autoUpdatePatches = it
                                if (it) {
                                    io.github.a092devs.nexfusion.updates.UpdateWorker.checkNow(context)
                                    viewModel.checkUpdates(userInitiated = true)
                                }
                            },
                        )
                        ArrowPreference(
                            title = stringResource(R.string.update_channel_title),
                            summary = currentUpdateChannelLabel,
                            onClick = { showUpdateChannelDialog = true },
                        )
                        ArrowPreference(
                            title = stringResource(R.string.update_build_type_title),
                            summary = currentBuildTypeLabel,
                            onClick = { showBuildTypeDialog = true },
                        )
                        ArrowPreference(
                            title = stringResource(R.string.check_for_update_title),
                            summary = if (state.checkingUpdates) stringResource(R.string.source_checking) else null,
                            onClick = { if (!state.checkingUpdates) viewModel.checkUpdates(userInitiated = true) },
                        )
                    }
                }

                item { SmallTitle(insideMargin = MiuixSectionTitleMargin, text = stringResource(R.string.settings_appearance)) }
                item {
                    MiuixCard(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)) {
                        ArrowPreference(
                            title = stringResource(R.string.theme_title),
                            summary = currentThemeLabel,
                            onClick = { showThemeDialog = true },
                        )
                        ArrowPreference(
                            title = stringResource(R.string.theme_style_title),
                            summary = currentThemeStyleLabel,
                            onClick = { showThemeStyleDialog = true },
                        )
                        ArrowPreference(
                            title = stringResource(R.string.color_scheme_title),
                            summary = currentColorSchemeLabel,
                            onClick = { showColorSchemeDialog = true },
                        )
                        // Floating navigation is a Miuix-only arrangement, so this row only exists in
                        // the Miuix presentation. It is off by default and can be enabled here.
                        SwitchPreference(
                            title = stringResource(R.string.miuix_floating_nav_title),
                            summary = stringResource(R.string.miuix_floating_nav_summary),
                            checked = state.floatingNavigation,
                            onCheckedChange = { viewModel.setFloatingNavigation(it) },
                        )
                        if (state.floatingNavigation) {
                            SwitchPreference(
                                title = stringResource(R.string.miuix_floating_nav_translucent_title),
                                summary = stringResource(R.string.miuix_floating_nav_translucent_summary),
                                checked = state.floatingBarTranslucent,
                                onCheckedChange = { viewModel.setFloatingBarTranslucent(it) },
                            )
                        }
                    }
                }

                item { SmallTitle(insideMargin = MiuixSectionTitleMargin, text = stringResource(R.string.settings_general)) }
                item {
                    MiuixCard(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)) {
                        SwitchPreference(
                            title = stringResource(R.string.hide_icon_title),
                            summary = stringResource(R.string.hide_icon_summary),
                            checked = iconHidden,
                            onCheckedChange = { iconHidden = it; viewModel.launcherIconHidden = it },
                        )
                        SwitchPreference(
                            title = stringResource(R.string.hide_uninstalled_apps_title),
                            summary = stringResource(R.string.hide_uninstalled_apps_summary),
                            checked = state.hideUninstalledApps,
                            onCheckedChange = { viewModel.setHideUninstalledApps(it) },
                        )
                        SwitchPreference(
                            title = stringResource(R.string.verbose_logging_title),
                            summary = stringResource(R.string.verbose_logging_summary),
                            checked = state.verboseLogging,
                            onCheckedChange = { viewModel.setVerboseLogging(it) },
                        )
                        ArrowPreference(
                            title = stringResource(R.string.export_logs_title),
                            summary = stringResource(R.string.export_logs_summary),
                            onClick = { exportLogsLauncher.launch(defaultLogsFilename) },
                        )
                        ArrowPreference(
                            title = stringResource(R.string.action_clear_cache),
                            summary = stringResource(R.string.action_clear_cache_summary, viewModel.cacheSizeText.value),
                            onClick = { viewModel.clearCache() },
                        )
                    }
                }

                item { SmallTitle(insideMargin = MiuixSectionTitleMargin, text = stringResource(R.string.settings_backup_restore)) }
                item {
                    MiuixCard(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)) {
                        ArrowPreference(
                            title = stringResource(R.string.backup_patch_preferences_title),
                            summary = stringResource(R.string.backup_patch_preferences_summary),
                            onClick = { exportLauncher.launch(defaultBackupFilename) },
                        )
                        ArrowPreference(
                            title = stringResource(R.string.restore_patch_preferences_title),
                            summary = stringResource(R.string.restore_patch_preferences_summary),
                            onClick = { importLauncher.launch(arrayOf("application/json", "*/*")) },
                        )
                    }
                }

                item { SmallTitle(insideMargin = MiuixSectionTitleMargin, text = stringResource(R.string.settings_about)) }
                item {
                    MiuixCard(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)) {
                        ArrowPreference(
                            title = "${stringResource(R.string.app_name)} ${BuildConfig.VERSION_NAME}",
                            summary = "${BuildConfig.COMMIT_HASH} ${BuildConfig.BUILD_TYPE} · ${DateUtils.getRelativeTimeSpanString(BuildConfig.COMMIT_DATE * 1000)}",
                        )
                        ArrowPreference(
                            title = stringResource(R.string.source_code),
                            summary = "github.com/${BuildConfig.UPDATE_REPOSITORY}",
                            onClick = { openUrl(context, "https://github.com/${BuildConfig.UPDATE_REPOSITORY}") },
                        )
                        ArrowPreference(
                            title = stringResource(R.string.telegram_channel),
                            summary = stringResource(R.string.telegram_channel_summary),
                            onClick = { openUrl(context, "https://t.me/nexfusion") },
                        )
                        ArrowPreference(
                            title = stringResource(R.string.open_source_license),
                            onClick = { showLicenses = true },
                        )
                    }
                }

                item {
                    Text(
                        stringResource(R.string.slogan_summary),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(20.dp),
                    )
                }
            }
        }
    } else {
        // Standard Material 3 layout
        Scaffold(
            modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                TopAppBar(
                    title = { Text(stringResource(R.string.nav_settings)) },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background,
                        scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                    ),
                    actions = {
                        ThemedIconButton(onClick = { showLanguageDialog = true }) {
                            Icon(
                                imageVector = Icons.Rounded.Translate,
                                contentDescription = stringResource(R.string.language_title),
                                tint = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    },
                    scrollBehavior = scrollBehavior,
                )
            },
        ) { padding ->
            LazyColumn(
                contentPadding = PaddingValues(top = padding.calculateTopPadding(), bottom = 24.dp + outerPadding.calculateBottomPadding()),
                modifier = Modifier.fillMaxSize(),
            ) {
                item { SectionHeader(stringResource(R.string.settings_updates)) }
                item {
                    ListItem(
                        headlineContent = { Text(stringResource(R.string.setting_notify_app)) },
                        supportingContent = { Text(stringResource(R.string.setting_notify_app_summary)) },
                        trailingContent = {
                            Switch(notifyApp, { notifyApp = it; settings.notifyAppUpdates = it })
                        },
                        colors = transparent,
                        modifier = Modifier.clickable { notifyApp = !notifyApp; settings.notifyAppUpdates = notifyApp },
                    )
                }
                item {
                    ListItem(
                        headlineContent = { Text(stringResource(R.string.setting_notify_patches)) },
                        supportingContent = { Text(stringResource(R.string.setting_notify_patches_summary)) },
                        trailingContent = {
                            Switch(notifyPatches, { notifyPatches = it; settings.notifyPatchUpdates = it })
                        },
                        colors = transparent,
                        modifier = Modifier.clickable { notifyPatches = !notifyPatches; settings.notifyPatchUpdates = notifyPatches },
                    )
                }
                item {
                    ListItem(
                        headlineContent = { Text(stringResource(R.string.setting_auto_update_patches)) },
                        supportingContent = { Text(stringResource(R.string.setting_auto_update_patches_summary)) },
                        trailingContent = {
                            Switch(autoUpdatePatches, {
                                autoUpdatePatches = it
                                settings.autoUpdatePatches = it
                                if (it) {
                                    io.github.a092devs.nexfusion.updates.UpdateWorker.checkNow(context)
                                    viewModel.checkUpdates(userInitiated = true)
                                }
                            })
                        },
                        colors = transparent,
                        modifier = Modifier.clickable {
                            autoUpdatePatches = !autoUpdatePatches
                            settings.autoUpdatePatches = autoUpdatePatches
                            if (autoUpdatePatches) {
                                io.github.a092devs.nexfusion.updates.UpdateWorker.checkNow(context)
                                viewModel.checkUpdates(userInitiated = true)
                            }
                        },
                    )
                }
                item {
                    ListItem(
                        headlineContent = { Text(stringResource(R.string.update_channel_title)) },
                        supportingContent = { Text(currentUpdateChannelLabel) },
                        colors = transparent,
                        modifier = Modifier.clickable { showUpdateChannelDialog = true },
                    )
                }
                item {
                    ListItem(
                        headlineContent = { Text(stringResource(R.string.update_build_type_title)) },
                        supportingContent = { Text(currentBuildTypeLabel) },
                        colors = transparent,
                        modifier = Modifier.clickable { showBuildTypeDialog = true },
                    )
                }
                item {
                    ListItem(
                        headlineContent = { Text(stringResource(R.string.check_for_update_title)) },
                        supportingContent = if (state.checkingUpdates) {
                            { Text(stringResource(R.string.source_checking)) }
                        } else null,
                        colors = transparent,
                        modifier = Modifier.clickable {
                            if (!state.checkingUpdates) viewModel.checkUpdates(userInitiated = true)
                        },
                    )
                }

                item { SectionHeader(stringResource(R.string.settings_appearance)) }
                item {
                    ListItem(
                        headlineContent = { Text(stringResource(R.string.theme_title)) },
                        supportingContent = { Text(currentThemeLabel) },
                        colors = transparent,
                        modifier = Modifier.clickable { showThemeDialog = true },
                    )
                }
                item {
                    ListItem(
                        headlineContent = { Text(stringResource(R.string.theme_style_title)) },
                        supportingContent = { Text(currentThemeStyleLabel) },
                        colors = transparent,
                        modifier = Modifier.clickable { showThemeStyleDialog = true },
                    )
                }
                item {
                    ListItem(
                        headlineContent = { Text(stringResource(R.string.color_scheme_title)) },
                        supportingContent = { Text(currentColorSchemeLabel) },
                        colors = transparent,
                        modifier = Modifier.clickable { showColorSchemeDialog = true },
                    )
                }

                item { SectionHeader(stringResource(R.string.settings_general)) }
                item {
                    ListItem(
                        headlineContent = { Text(stringResource(R.string.hide_icon_title)) },
                        supportingContent = { Text(stringResource(R.string.hide_icon_summary)) },
                        trailingContent = { Switch(iconHidden, { iconHidden = it; viewModel.launcherIconHidden = it }) },
                        colors = transparent,
                    )
                }
                item {
                    ListItem(
                        headlineContent = { Text(stringResource(R.string.hide_uninstalled_apps_title)) },
                        supportingContent = { Text(stringResource(R.string.hide_uninstalled_apps_summary)) },
                        trailingContent = { Switch(state.hideUninstalledApps, { viewModel.setHideUninstalledApps(it) }) },
                        colors = transparent,
                    )
                }
                item {
                    ListItem(
                        headlineContent = { Text(stringResource(R.string.verbose_logging_title)) },
                        supportingContent = { Text(stringResource(R.string.verbose_logging_summary)) },
                        trailingContent = { Switch(state.verboseLogging, { viewModel.setVerboseLogging(it) }) },
                        colors = transparent,
                    )
                }
                item {
                    ListItem(
                        headlineContent = { Text(stringResource(R.string.export_logs_title)) },
                        supportingContent = { Text(stringResource(R.string.export_logs_summary)) },
                        colors = transparent,
                        modifier = Modifier.clickable { exportLogsLauncher.launch(defaultLogsFilename) },
                    )
                }
                item {
                    ListItem(
                        headlineContent = { Text(stringResource(R.string.action_clear_cache)) },
                        supportingContent = { Text(stringResource(R.string.action_clear_cache_summary, viewModel.cacheSizeText.value)) },
                        colors = transparent,
                        modifier = Modifier.clickable { viewModel.clearCache() },
                    )
                }

                item { SectionHeader(stringResource(R.string.settings_backup_restore)) }
                item {
                    ListItem(
                        headlineContent = { Text(stringResource(R.string.backup_patch_preferences_title)) },
                        supportingContent = { Text(stringResource(R.string.backup_patch_preferences_summary)) },
                        colors = transparent,
                        modifier = Modifier.clickable { exportLauncher.launch(defaultBackupFilename) },
                    )
                }
                item {
                    ListItem(
                        headlineContent = { Text(stringResource(R.string.restore_patch_preferences_title)) },
                        supportingContent = { Text(stringResource(R.string.restore_patch_preferences_summary)) },
                        colors = transparent,
                        modifier = Modifier.clickable { importLauncher.launch(arrayOf("application/json", "*/*")) },
                    )
                }

                item { SectionHeader(stringResource(R.string.settings_about)) }
                item {
                    ListItem(
                        headlineContent = { Text("${stringResource(R.string.app_name)} ${BuildConfig.VERSION_NAME}") },
                        supportingContent = {
                            Text(
                                "${BuildConfig.COMMIT_HASH} ${BuildConfig.BUILD_TYPE} · " +
                                    DateUtils.getRelativeTimeSpanString(BuildConfig.COMMIT_DATE * 1000)
                            )
                        },
                        colors = transparent,
                    )
                }
                item {
                    ListItem(
                        headlineContent = { Text(stringResource(R.string.source_code)) },
                        supportingContent = { Text("github.com/${BuildConfig.UPDATE_REPOSITORY}") },
                        colors = transparent,
                        modifier = Modifier.clickable { openUrl(context, "https://github.com/${BuildConfig.UPDATE_REPOSITORY}") },
                    )
                }
                item {
                    ListItem(
                        headlineContent = { Text(stringResource(R.string.telegram_channel)) },
                        supportingContent = { Text(stringResource(R.string.telegram_channel_summary)) },
                        colors = transparent,
                        modifier = Modifier.clickable { openUrl(context, "https://t.me/nexfusion") },
                    )
                }
                item {
                    ListItem(
                        headlineContent = { Text(stringResource(R.string.open_source_license)) },
                        colors = transparent,
                        modifier = Modifier.clickable { showLicenses = true },
                    )
                }
                item {
                    Text(
                        stringResource(R.string.slogan_summary),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp),
                    )
                }
            }
        }
    }

    if (showUpdateChannelDialog) {
        ThemedRadioDialog(
            show = true,
            title = stringResource(R.string.update_channel_title),
            options = listOf(
                AppSettings.UPDATE_CHANNEL_STABLE to stringResource(R.string.update_channel_stable),
                AppSettings.UPDATE_CHANNEL_BETA to stringResource(R.string.update_channel_beta),
            ),
            selected = state.updateChannel,
            onSelect = { viewModel.setUpdateChannel(it) },
            onDismissRequest = { showUpdateChannelDialog = false },
        )
    }

    if (showBuildTypeDialog) {
        ThemedRadioDialog(
            show = true,
            title = stringResource(R.string.update_build_type_title),
            options = listOf(
                AppSettings.BUILD_TYPE_RELEASE to stringResource(R.string.update_build_type_release),
                AppSettings.BUILD_TYPE_DEBUG to stringResource(R.string.update_build_type_debug),
            ),
            selected = state.updateBuildType,
            onSelect = { viewModel.setUpdateBuildType(it) },
            onDismissRequest = { showBuildTypeDialog = false },
        )
    }

    if (showThemeDialog) {
        ThemedRadioDialog(
            show = true,
            title = stringResource(R.string.theme_title),
            options = listOf(
                AppSettings.THEME_SYSTEM to stringResource(R.string.theme_system),
                AppSettings.THEME_LIGHT to stringResource(R.string.theme_light),
                AppSettings.THEME_DARK to stringResource(R.string.theme_dark),
                AppSettings.THEME_AMOLED to stringResource(R.string.theme_amoled),
            ),
            selected = state.currentTheme,
            onSelect = { viewModel.setTheme(it) },
            onDismissRequest = { showThemeDialog = false },
        )
    }

    if (showThemeStyleDialog) {
        ThemedRadioDialog(
            show = true,
            title = stringResource(R.string.theme_style_title),
            options = listOf(
                AppSettings.THEME_STYLE_MATERIAL3 to stringResource(R.string.theme_style_material3),
                AppSettings.THEME_STYLE_MIUIX to stringResource(R.string.theme_style_miuix),
            ),
            selected = state.currentThemeStyle,
            onSelect = { viewModel.setThemeStyle(it) },
            onDismissRequest = { showThemeStyleDialog = false },
        )
    }

    if (showColorSchemeDialog) {
        ThemedRadioDialog(
            show = true,
            title = stringResource(R.string.color_scheme_title),
            options = listOf(
                AppPreferenceNames.COLOR_SCHEME_DEFAULT to stringResource(R.string.color_scheme_default),
                AppPreferenceNames.COLOR_SCHEME_SUNSET to stringResource(R.string.color_scheme_sunset),
                AppPreferenceNames.COLOR_SCHEME_EMERALD to stringResource(R.string.color_scheme_emerald),
                AppPreferenceNames.COLOR_SCHEME_ROSE to stringResource(R.string.color_scheme_rose),
                AppPreferenceNames.COLOR_SCHEME_AMBER to stringResource(R.string.color_scheme_amber),
                AppPreferenceNames.COLOR_SCHEME_INDIGO to stringResource(R.string.color_scheme_indigo),
                AppPreferenceNames.COLOR_SCHEME_FUCHSIA to stringResource(R.string.color_scheme_fuchsia),
                AppPreferenceNames.COLOR_SCHEME_LIME to stringResource(R.string.color_scheme_lime),
            ),
            selected = state.currentColorScheme,
            onSelect = { viewModel.setColorScheme(it) },
            onDismissRequest = { showColorSchemeDialog = false },
            colorMap = { ColorPalette.schemeSeed(it) },
        )
    }

    if (showLanguageDialog) {
        val englishLabel = stringResource(R.string.language_english)
        val chineseLabel = stringResource(R.string.language_chinese)
        ThemedRadioDialog(
            show = true,
            title = stringResource(R.string.language_title),
            options = AppPreferenceNames.LANGUAGES.map { tag ->
                tag to when (tag) {
                    AppPreferenceNames.LANGUAGE_SIMPLIFIED_CHINESE -> chineseLabel
                    else -> englishLabel
                }
            },
            selected = state.currentLanguage,
            onSelect = { language ->
                viewModel.setLanguage(language)
                context.findActivity()?.recreate()
            },
            onDismissRequest = { showLanguageDialog = false },
        )
    }

    if (showLicenses) {
        ThemedDialog(
            show = true,
            title = stringResource(R.string.open_source_license),
            onDismissRequest = { showLicenses = false },
            confirmText = stringResource(android.R.string.ok),
            onConfirm = { showLicenses = false },
        ) {
            Column {
                licenses.forEach { (name, license, url) ->
                    ListItem(
                        headlineContent = { Text(name) },
                        supportingContent = { Text(license) },
                        colors = transparent,
                        modifier = Modifier.clickable { openUrl(context, url) },
                    )
                }
            }
        }
    }

    pendingRestoreBackup?.let { backup ->
        ThemedDialog(
            show = true,
            title = stringResource(R.string.restore_dialog_title),
            onDismissRequest = { pendingRestoreBackup = null },
            confirmText = stringResource(R.string.action_restore),
            onConfirm = {
                viewModel.restorePatchPreferences(backup)
                pendingRestoreBackup = null
            },
            dismissText = stringResource(android.R.string.cancel),
            onDismiss = { pendingRestoreBackup = null },
        ) {
            Text(
                stringResource(R.string.restore_dialog_message, backup.packages.size, backup.totalPatches),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}
