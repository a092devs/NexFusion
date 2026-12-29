package io.github.a092devs.nexfusion.ui.screens

import android.text.format.DateUtils
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Autorenew
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.a092devs.nexfusion.core.AppLocale
import io.github.a092devs.nexfusion.core.BuildConfig
import io.github.a092devs.nexfusion.core.R
import io.github.a092devs.nexfusion.manager.PatchBackupData
import io.github.a092devs.nexfusion.ui.ManagerViewModel
import androidx.compose.foundation.isSystemInDarkTheme
import io.github.a092devs.nexfusion.ui.liquid.LiquidGlassArrowRow
import io.github.a092devs.nexfusion.ui.liquid.LiquidGlassCard
import io.github.a092devs.nexfusion.ui.liquid.LiquidGlassDivider
import io.github.a092devs.nexfusion.ui.liquid.LiquidGlassSectionHeader
import io.github.a092devs.nexfusion.ui.liquid.LiquidGlassSwitchRow
import io.github.a092devs.nexfusion.ui.liquid.LiquidGlassTopBar
import io.github.a092devs.nexfusion.ui.theme.ColorPalette
import io.github.a092devs.nexfusion.ui.theme.isLiquidGlassStyle
import io.github.a092devs.nexfusion.ui.theme.isMiuixStyle
import io.github.a092devs.nexfusion.updates.AppPreferenceNames
import io.github.a092devs.nexfusion.updates.AppSettings
import top.yukonga.miuix.kmp.basic.Card as MiuixCard
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.SmallTopAppBar as UnusedMiuixTopAppBar
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.preference.SwitchPreference

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(viewModel: ManagerViewModel, outerPadding: PaddingValues) {
    val context = LocalContext.current
    val settings = viewModel.settings
    val state by viewModel.state.collectAsState()
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()
    val isMiuix = isMiuixStyle
    val isLiquidGlass = isLiquidGlassStyle

    var notifyApp by remember { mutableStateOf(settings.notifyAppUpdates) }
    var notifyPatches by remember { mutableStateOf(settings.notifyPatchUpdates) }
    var autoUpdatePatches by remember { mutableStateOf(settings.autoUpdatePatches) }
    var iconHidden by remember { mutableStateOf(viewModel.launcherIconHidden) }
    var showThemeDialog by remember { mutableStateOf(false) }
    var showThemeStyleDialog by remember { mutableStateOf(false) }
    var showLayoutDialog by remember { mutableStateOf(false) }
    var showColorSchemeDialog by remember { mutableStateOf(false) }
    var showLanguageDialog by remember { mutableStateOf(false) }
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

    val currentThemeLabel = when (state.currentTheme) {
        AppSettings.THEME_LIGHT -> stringResource(R.string.theme_light)
        AppSettings.THEME_DARK -> stringResource(R.string.theme_dark)
        AppSettings.THEME_AMOLED -> stringResource(R.string.theme_amoled)
        else -> stringResource(R.string.theme_system)
    }

    val currentThemeStyleLabel = when (state.currentThemeStyle) {
        AppSettings.THEME_STYLE_LIQUID_GLASS -> stringResource(R.string.theme_style_liquid_glass)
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

    val isDark = when (state.currentTheme) {
        AppSettings.THEME_LIGHT -> false
        AppSettings.THEME_DARK, AppSettings.THEME_AMOLED -> true
        else -> isSystemInDarkTheme()
    }

    if (isLiquidGlass) {
        val cs = MaterialTheme.colorScheme
        Column(modifier = Modifier.fillMaxSize()) {
            LiquidGlassTopBar(
                title = stringResource(R.string.nav_settings),
                isDark = isDark,
                actions = {
                    ThemedIconButton(onClick = { showLanguageDialog = true }) {
                        Icon(
                            imageVector = Icons.Rounded.Translate,
                            contentDescription = stringResource(R.string.language_title),
                            tint = cs.onSurface,
                        )
                    }
                },
            )
            LazyColumn(
                contentPadding = PaddingValues(top = 4.dp, bottom = 24.dp + outerPadding.calculateBottomPadding()),
                modifier = Modifier.fillMaxSize(),
            ) {
                item { LiquidGlassSectionHeader(stringResource(R.string.settings_appearance)) }
                item {
                    LiquidGlassCard(
                        isDark = isDark,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                    ) {
                        LiquidGlassArrowRow(
                            title = stringResource(R.string.theme_title),
                            summary = currentThemeLabel,
                            isDark = isDark,
                            leadingIcon = Icons.Rounded.Brightness6,
                            leadingTint = cs.primary,
                            onClick = { showThemeDialog = true },
                        )
                        LiquidGlassDivider(isDark)
                        LiquidGlassArrowRow(
                            title = stringResource(R.string.theme_style_title),
                            summary = currentThemeStyleLabel,
                            isDark = isDark,
                            leadingIcon = Icons.Rounded.AutoAwesome,
                            leadingTint = cs.tertiary,
                            onClick = { showThemeStyleDialog = true },
                        )
                        LiquidGlassDivider(isDark)
                        LiquidGlassArrowRow(
                            title = stringResource(R.string.color_scheme_title),
                            summary = currentColorSchemeLabel,
                            isDark = isDark,
                            leadingIcon = Icons.Rounded.Palette,
                            leadingTint = cs.secondary,
                            onClick = { showColorSchemeDialog = true },
                        )
                        LiquidGlassDivider(isDark)
                        val appListLabel = when (state.appListMode) {
                            io.github.a092devs.nexfusion.updates.AppPreferenceNames.APP_LIST_COMPACT -> "Compact"
                            io.github.a092devs.nexfusion.updates.AppPreferenceNames.APP_LIST_GRID -> "Grid"
                            else -> "Standard"
                        }
                        LiquidGlassArrowRow(
                            title = "App list layout",
                            summary = appListLabel,
                            isDark = isDark,
                            leadingIcon = Icons.Rounded.Dashboard,
                            leadingTint = cs.primary,
                            onClick = { showLayoutDialog = true },
                        )
                        LiquidGlassDivider(isDark)
                        LiquidGlassSwitchRow(
                            title = "Show package name",
                            summary = "Display package IDs under app titles on Home",
                            checked = state.showPackageName,
                            isDark = isDark,
                            leadingIcon = Icons.Rounded.Code,
                            leadingTint = cs.tertiary,
                            onCheckedChange = { viewModel.setShowPackageName(it) },
                        )
                    }
                }

                item { LiquidGlassSectionHeader(stringResource(R.string.settings_updates)) }
                item {
                    LiquidGlassCard(
                        isDark = isDark,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                    ) {
                        LiquidGlassSwitchRow(
                            title = stringResource(R.string.setting_notify_app),
                            summary = stringResource(R.string.setting_notify_app_summary),
                            checked = notifyApp,
                            isDark = isDark,
                            leadingIcon = Icons.Rounded.Notifications,
                            leadingTint = cs.primary,
                            onCheckedChange = { notifyApp = it; settings.notifyAppUpdates = it },
                        )
                        LiquidGlassDivider(isDark)
                        LiquidGlassSwitchRow(
                            title = stringResource(R.string.setting_notify_patches),
                            summary = stringResource(R.string.setting_notify_patches_summary),
                            checked = notifyPatches,
                            isDark = isDark,
                            leadingIcon = Icons.Rounded.SystemUpdate,
                            leadingTint = cs.secondary,
                            onCheckedChange = { notifyPatches = it; settings.notifyPatchUpdates = it },
                        )
                        LiquidGlassDivider(isDark)
                        LiquidGlassSwitchRow(
                            title = stringResource(R.string.setting_auto_update_patches),
                            summary = stringResource(R.string.setting_auto_update_patches_summary),
                            checked = autoUpdatePatches,
                            isDark = isDark,
                            leadingIcon = Icons.Rounded.Autorenew,
                            leadingTint = cs.tertiary,
                            onCheckedChange = {
                                autoUpdatePatches = it
                                settings.autoUpdatePatches = it
                                if (it) {
                                    io.github.a092devs.nexfusion.updates.UpdateWorker.checkNow(context)
                                    viewModel.checkUpdates(userInitiated = true)
                                }
                            },
                        )
                        LiquidGlassDivider(isDark)
                        LiquidGlassArrowRow(
                            title = stringResource(R.string.check_for_update_title),
                            summary = if (state.checkingUpdates) stringResource(R.string.source_checking) else null,
                            isDark = isDark,
                            leadingIcon = Icons.Rounded.Refresh,
                            leadingTint = cs.primary,
                            onClick = { if (!state.checkingUpdates) viewModel.checkUpdates(userInitiated = true) },
                        )
                    }
                }

                item { LiquidGlassSectionHeader(stringResource(R.string.settings_general)) }
                item {
                    LiquidGlassCard(
                        isDark = isDark,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                    ) {
                        LiquidGlassSwitchRow(
                            title = stringResource(R.string.hide_icon_title),
                            summary = stringResource(R.string.hide_icon_summary),
                            checked = iconHidden,
                            isDark = isDark,
                            leadingIcon = Icons.Rounded.VisibilityOff,
                            leadingTint = cs.secondary,
                            onCheckedChange = { iconHidden = it; viewModel.launcherIconHidden = it },
                        )
                        LiquidGlassDivider(isDark)
                        LiquidGlassSwitchRow(
                            title = stringResource(R.string.hide_uninstalled_apps_title),
                            summary = stringResource(R.string.hide_uninstalled_apps_summary),
                            checked = state.hideUninstalledApps,
                            isDark = isDark,
                            leadingIcon = Icons.Rounded.Apps,
                            leadingTint = cs.primary,
                            onCheckedChange = { viewModel.setHideUninstalledApps(it) },
                        )
                        LiquidGlassDivider(isDark)
                        LiquidGlassSwitchRow(
                            title = stringResource(R.string.verbose_logging_title),
                            summary = stringResource(R.string.verbose_logging_summary),
                            checked = state.verboseLogging,
                            isDark = isDark,
                            leadingIcon = Icons.Rounded.BugReport,
                            leadingTint = cs.tertiary,
                            onCheckedChange = { viewModel.setVerboseLogging(it) },
                        )
                        LiquidGlassDivider(isDark)
                        LiquidGlassArrowRow(
                            title = stringResource(R.string.export_logs_title),
                            summary = stringResource(R.string.export_logs_summary),
                            isDark = isDark,
                            leadingIcon = Icons.Rounded.UploadFile,
                            leadingTint = cs.primary,
                            onClick = { exportLogsLauncher.launch(defaultLogsFilename) },
                        )
                        LiquidGlassDivider(isDark)
                        LiquidGlassArrowRow(
                            title = stringResource(R.string.action_clear_cache),
                            summary = stringResource(R.string.action_clear_cache_summary, viewModel.cacheSizeText.value),
                            isDark = isDark,
                            leadingIcon = Icons.Rounded.DeleteSweep,
                            leadingTint = cs.secondary,
                            onClick = { viewModel.clearCache() },
                        )
                    }
                }

                item { LiquidGlassSectionHeader(stringResource(R.string.settings_backup_restore)) }
                item {
                    LiquidGlassCard(
                        isDark = isDark,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                    ) {
                        LiquidGlassArrowRow(
                            title = stringResource(R.string.backup_patch_preferences_title),
                            summary = stringResource(R.string.backup_patch_preferences_summary),
                            isDark = isDark,
                            leadingIcon = Icons.Rounded.CloudUpload,
                            leadingTint = cs.primary,
                            onClick = { exportLauncher.launch(defaultBackupFilename) },
                        )
                        LiquidGlassDivider(isDark)
                        LiquidGlassArrowRow(
                            title = stringResource(R.string.restore_patch_preferences_title),
                            summary = stringResource(R.string.restore_patch_preferences_summary),
                            isDark = isDark,
                            leadingIcon = Icons.Rounded.CloudDownload,
                            leadingTint = cs.tertiary,
                            onClick = { importLauncher.launch(arrayOf("application/json", "*/*")) },
                        )
                    }
                }

                item { LiquidGlassSectionHeader(stringResource(R.string.settings_about)) }
                item {
                    LiquidGlassCard(
                        isDark = isDark,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                    ) {
                        LiquidGlassArrowRow(
                            title = "${stringResource(R.string.app_name)} ${BuildConfig.VERSION_NAME}",
                            summary = "${BuildConfig.COMMIT_HASH} ${BuildConfig.BUILD_TYPE} · ${DateUtils.getRelativeTimeSpanString(BuildConfig.COMMIT_DATE * 1000)}",
                            isDark = isDark,
                            leadingIcon = Icons.Rounded.Info,
                            leadingTint = cs.primary,
                            showArrow = false,
                        )
                        LiquidGlassDivider(isDark)
                        LiquidGlassArrowRow(
                            title = stringResource(R.string.source_code),
                            summary = stringResource(R.string.source_code_summary),
                            isDark = isDark,
                            leadingIcon = Icons.Rounded.Code,
                            leadingTint = cs.secondary,
                            onClick = { openUrl(context, "https://github.com/${BuildConfig.UPDATE_REPOSITORY}") },
                        )
                        LiquidGlassDivider(isDark)
                        LiquidGlassArrowRow(
                            title = stringResource(R.string.telegram_channel),
                            summary = stringResource(R.string.telegram_channel_summary),
                            isDark = isDark,
                            leadingIcon = Icons.AutoMirrored.Rounded.Send,
                            leadingTint = cs.tertiary,
                            onClick = { openUrl(context, "https://t.me/nexfusion") },
                        )
                        LiquidGlassDivider(isDark)
                        LiquidGlassArrowRow(
                            title = stringResource(R.string.open_source_license),
                            summary = stringResource(R.string.license_summary),
                            isDark = isDark,
                            leadingIcon = Icons.Rounded.Gavel,
                            leadingTint = cs.primary,
                            onClick = { openUrl(context, "https://github.com/${BuildConfig.UPDATE_REPOSITORY}/blob/main/LICENSE") },
                        )
                    }
                }

                item {
                    Text(
                        stringResource(R.string.slogan_summary),
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant,
                        modifier = Modifier.padding(22.dp),
                    )
                }
            }
        }
    } else if (isMiuix) {
        // Genuine HyperOS / Miuix layout with large editorial header, squircle quick-switch Bento & Miuix cards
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
                contentPadding = PaddingValues(top = 4.dp, bottom = 24.dp + outerPadding.calculateBottomPadding()),
                modifier = Modifier.fillMaxSize(),
            ) {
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
                        val appListLabelMiuix = when (state.appListMode) {
                            io.github.a092devs.nexfusion.updates.AppPreferenceNames.APP_LIST_COMPACT -> "Compact"
                            io.github.a092devs.nexfusion.updates.AppPreferenceNames.APP_LIST_GRID -> "Grid"
                            else -> "Standard"
                        }
                        ArrowPreference(
                            title = "App list layout",
                            summary = appListLabelMiuix,
                            onClick = { showLayoutDialog = true },
                        )
                        SwitchPreference(
                            title = "Show package name",
                            summary = "Display package IDs under app titles on Home",
                            checked = state.showPackageName,
                            onCheckedChange = { viewModel.setShowPackageName(it) },
                        )
                    }
                }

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
                            title = stringResource(R.string.check_for_update_title),
                            summary = if (state.checkingUpdates) stringResource(R.string.source_checking) else null,
                            onClick = { if (!state.checkingUpdates) viewModel.checkUpdates(userInitiated = true) },
                        )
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
                            summary = stringResource(R.string.source_code_summary),
                            onClick = { openUrl(context, "https://github.com/${BuildConfig.UPDATE_REPOSITORY}") },
                        )
                        ArrowPreference(
                            title = stringResource(R.string.telegram_channel),
                            summary = stringResource(R.string.telegram_channel_summary),
                            onClick = { openUrl(context, "https://t.me/nexfusion") },
                        )
                        ArrowPreference(
                            title = stringResource(R.string.open_source_license),
                            summary = stringResource(R.string.license_summary),
                            onClick = { openUrl(context, "https://github.com/${BuildConfig.UPDATE_REPOSITORY}/blob/main/LICENSE") },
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
        // Material You Expressive layout with tonal grouped containers & leading icon badges
        val cs = MaterialTheme.colorScheme
        Scaffold(
            modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
            containerColor = cs.background,
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            stringResource(R.string.nav_settings),
                            fontWeight = FontWeight.Bold,
                        )
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = cs.background,
                        scrolledContainerColor = cs.background,
                    ),
                    actions = {
                        ThemedIconButton(onClick = { showLanguageDialog = true }) {
                            Icon(
                                imageVector = Icons.Rounded.Translate,
                                contentDescription = stringResource(R.string.language_title),
                                tint = cs.onSurface,
                            )
                        }
                    },
                    scrollBehavior = scrollBehavior,
                )
            },
        ) { padding ->
            LazyColumn(
                contentPadding = PaddingValues(top = padding.calculateTopPadding() + 4.dp, bottom = 24.dp + outerPadding.calculateBottomPadding()),
                modifier = Modifier.fillMaxSize(),
            ) {
                item { SectionHeader(stringResource(R.string.settings_appearance)) }
                item {
                    ExpressiveSettingsGroup {
                        ExpressiveSettingsNavRow(
                            title = stringResource(R.string.theme_title),
                            summary = currentThemeLabel,
                            icon = Icons.Rounded.Brightness6,
                            iconTint = cs.primary,
                            onClick = { showThemeDialog = true },
                        )
                        ExpressiveSettingsDivider()
                        ExpressiveSettingsNavRow(
                            title = stringResource(R.string.theme_style_title),
                            summary = currentThemeStyleLabel,
                            icon = Icons.Rounded.AutoAwesome,
                            iconTint = cs.tertiary,
                            onClick = { showThemeStyleDialog = true },
                        )
                        ExpressiveSettingsDivider()
                        ExpressiveSettingsNavRow(
                            title = stringResource(R.string.color_scheme_title),
                            summary = currentColorSchemeLabel,
                            icon = Icons.Rounded.Palette,
                            iconTint = cs.secondary,
                            onClick = { showColorSchemeDialog = true },
                        )
                        ExpressiveSettingsDivider()
                        val appListLabelM3 = when (state.appListMode) {
                            io.github.a092devs.nexfusion.updates.AppPreferenceNames.APP_LIST_COMPACT -> "Compact"
                            io.github.a092devs.nexfusion.updates.AppPreferenceNames.APP_LIST_GRID -> "Grid"
                            else -> "Standard"
                        }
                        ExpressiveSettingsNavRow(
                            title = "App list layout",
                            summary = appListLabelM3,
                            icon = Icons.Rounded.Dashboard,
                            iconTint = cs.primary,
                            onClick = { showLayoutDialog = true },
                        )
                        ExpressiveSettingsDivider()
                        ExpressiveSettingsSwitchRow(
                            title = "Show package name",
                            summary = "Display package IDs under app titles on Home",
                            checked = state.showPackageName,
                            icon = Icons.Rounded.Code,
                            iconTint = cs.tertiary,
                            onCheckedChange = { viewModel.setShowPackageName(it) },
                        )
                    }
                }

                item { SectionHeader(stringResource(R.string.settings_updates)) }
                item {
                    ExpressiveSettingsGroup {
                        ExpressiveSettingsSwitchRow(
                            title = stringResource(R.string.setting_notify_app),
                            summary = stringResource(R.string.setting_notify_app_summary),
                            checked = notifyApp,
                            icon = Icons.Rounded.Notifications,
                            iconTint = cs.primary,
                            onCheckedChange = { notifyApp = it; settings.notifyAppUpdates = it },
                        )
                        ExpressiveSettingsDivider()
                        ExpressiveSettingsSwitchRow(
                            title = stringResource(R.string.setting_notify_patches),
                            summary = stringResource(R.string.setting_notify_patches_summary),
                            checked = notifyPatches,
                            icon = Icons.Rounded.SystemUpdate,
                            iconTint = cs.secondary,
                            onCheckedChange = { notifyPatches = it; settings.notifyPatchUpdates = it },
                        )
                        ExpressiveSettingsDivider()
                        ExpressiveSettingsSwitchRow(
                            title = stringResource(R.string.setting_auto_update_patches),
                            summary = stringResource(R.string.setting_auto_update_patches_summary),
                            checked = autoUpdatePatches,
                            icon = Icons.Rounded.Autorenew,
                            iconTint = cs.tertiary,
                            onCheckedChange = {
                                autoUpdatePatches = it
                                settings.autoUpdatePatches = it
                                if (it) {
                                    io.github.a092devs.nexfusion.updates.UpdateWorker.checkNow(context)
                                    viewModel.checkUpdates(userInitiated = true)
                                }
                            },
                        )
                        ExpressiveSettingsDivider()
                        ExpressiveSettingsNavRow(
                            title = stringResource(R.string.check_for_update_title),
                            summary = if (state.checkingUpdates) stringResource(R.string.source_checking) else null,
                            icon = Icons.Rounded.Refresh,
                            iconTint = cs.primary,
                            onClick = { if (!state.checkingUpdates) viewModel.checkUpdates(userInitiated = true) },
                        )
                    }
                }

                item { SectionHeader(stringResource(R.string.settings_general)) }
                item {
                    ExpressiveSettingsGroup {
                        ExpressiveSettingsSwitchRow(
                            title = stringResource(R.string.hide_icon_title),
                            summary = stringResource(R.string.hide_icon_summary),
                            checked = iconHidden,
                            icon = Icons.Rounded.VisibilityOff,
                            iconTint = cs.secondary,
                            onCheckedChange = { iconHidden = it; viewModel.launcherIconHidden = it },
                        )
                        ExpressiveSettingsDivider()
                        ExpressiveSettingsSwitchRow(
                            title = stringResource(R.string.hide_uninstalled_apps_title),
                            summary = stringResource(R.string.hide_uninstalled_apps_summary),
                            checked = state.hideUninstalledApps,
                            icon = Icons.Rounded.Apps,
                            iconTint = cs.primary,
                            onCheckedChange = { viewModel.setHideUninstalledApps(it) },
                        )
                        ExpressiveSettingsDivider()
                        ExpressiveSettingsSwitchRow(
                            title = stringResource(R.string.verbose_logging_title),
                            summary = stringResource(R.string.verbose_logging_summary),
                            checked = state.verboseLogging,
                            icon = Icons.Rounded.BugReport,
                            iconTint = cs.tertiary,
                            onCheckedChange = { viewModel.setVerboseLogging(it) },
                        )
                        ExpressiveSettingsDivider()
                        ExpressiveSettingsNavRow(
                            title = stringResource(R.string.export_logs_title),
                            summary = stringResource(R.string.export_logs_summary),
                            icon = Icons.Rounded.UploadFile,
                            iconTint = cs.primary,
                            onClick = { exportLogsLauncher.launch(defaultLogsFilename) },
                        )
                        ExpressiveSettingsDivider()
                        ExpressiveSettingsNavRow(
                            title = stringResource(R.string.action_clear_cache),
                            summary = stringResource(R.string.action_clear_cache_summary, viewModel.cacheSizeText.value),
                            icon = Icons.Rounded.DeleteSweep,
                            iconTint = cs.secondary,
                            onClick = { viewModel.clearCache() },
                        )
                    }
                }

                item { SectionHeader(stringResource(R.string.settings_backup_restore)) }
                item {
                    ExpressiveSettingsGroup {
                        ExpressiveSettingsNavRow(
                            title = stringResource(R.string.backup_patch_preferences_title),
                            summary = stringResource(R.string.backup_patch_preferences_summary),
                            icon = Icons.Rounded.CloudUpload,
                            iconTint = cs.primary,
                            onClick = { exportLauncher.launch(defaultBackupFilename) },
                        )
                        ExpressiveSettingsDivider()
                        ExpressiveSettingsNavRow(
                            title = stringResource(R.string.restore_patch_preferences_title),
                            summary = stringResource(R.string.restore_patch_preferences_summary),
                            icon = Icons.Rounded.CloudDownload,
                            iconTint = cs.tertiary,
                            onClick = { importLauncher.launch(arrayOf("application/json", "*/*")) },
                        )
                    }
                }

                item { SectionHeader(stringResource(R.string.settings_about)) }
                item {
                    ExpressiveSettingsGroup {
                        ExpressiveSettingsNavRow(
                            title = "${stringResource(R.string.app_name)} ${BuildConfig.VERSION_NAME}",
                            summary = "${BuildConfig.COMMIT_HASH} ${BuildConfig.BUILD_TYPE} · ${DateUtils.getRelativeTimeSpanString(BuildConfig.COMMIT_DATE * 1000)}",
                            icon = Icons.Rounded.Info,
                            iconTint = cs.primary,
                            showChevron = false,
                        )
                        ExpressiveSettingsDivider()
                        ExpressiveSettingsNavRow(
                            title = stringResource(R.string.source_code),
                            summary = stringResource(R.string.source_code_summary),
                            icon = Icons.Rounded.Code,
                            iconTint = cs.secondary,
                            onClick = { openUrl(context, "https://github.com/${BuildConfig.UPDATE_REPOSITORY}") },
                        )
                        ExpressiveSettingsDivider()
                        ExpressiveSettingsNavRow(
                            title = stringResource(R.string.telegram_channel),
                            summary = stringResource(R.string.telegram_channel_summary),
                            icon = Icons.AutoMirrored.Rounded.Send,
                            iconTint = cs.tertiary,
                            onClick = { openUrl(context, "https://t.me/nexfusion") },
                        )
                        ExpressiveSettingsDivider()
                        ExpressiveSettingsNavRow(
                            title = stringResource(R.string.open_source_license),
                            summary = stringResource(R.string.license_summary),
                            icon = Icons.Rounded.Gavel,
                            iconTint = cs.primary,
                            onClick = { openUrl(context, "https://github.com/${BuildConfig.UPDATE_REPOSITORY}/blob/main/LICENSE") },
                        )
                    }
                }

                item {
                    Text(
                        stringResource(R.string.slogan_summary),
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant,
                        modifier = Modifier.padding(20.dp),
                    )
                }
            }
        }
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

    if (showLayoutDialog) {
        val isDarkDialog = isSystemInDarkTheme()
        val isDarkResolved = when (state.currentTheme) {
            AppSettings.THEME_LIGHT -> false
            AppSettings.THEME_DARK, AppSettings.THEME_AMOLED -> true
            else -> isDarkDialog
        }
        ThemedDialog(
            show = true,
            title = "App list layout",
            onDismissRequest = { showLayoutDialog = false },
            dismissText = stringResource(android.R.string.cancel),
            onDismiss = { showLayoutDialog = false },
            content = {
                LayoutPreviewRow(
                    selectedMode = state.appListMode,
                    isDark = isDarkResolved,
                    onSelectMode = { mode ->
                        viewModel.setAppListMode(mode)
                        showLayoutDialog = false
                    },
                )
            },
        )
    }

    if (showThemeStyleDialog) {
        ThemedRadioDialog(
            show = true,
            title = stringResource(R.string.theme_style_title),
            options = listOf(
                AppSettings.THEME_STYLE_MATERIAL3 to stringResource(R.string.theme_style_material3),
                AppSettings.THEME_STYLE_MIUIX to stringResource(R.string.theme_style_miuix),
                AppSettings.THEME_STYLE_LIQUID_GLASS to stringResource(R.string.theme_style_liquid_glass),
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

    LaunchedEffect(showLanguageDialog) {
        if (showLanguageDialog) {
            viewModel.refreshOtaLanguages()
        }
    }

    if (showLanguageDialog) {
        ThemedRadioDialog(
            show = true,
            title = stringResource(R.string.language_title),
            options = state.availableLanguages.map { tag ->
                tag to AppLocale.displayNameFor(tag, context)
            },
            selected = state.currentLanguage,
            onSelect = { language ->
                viewModel.selectLanguage(language) {
                    context.findActivity()?.recreate()
                }
            },
            onDismissRequest = { showLanguageDialog = false },
        )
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
