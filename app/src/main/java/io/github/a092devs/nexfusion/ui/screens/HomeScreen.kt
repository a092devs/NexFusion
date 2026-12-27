package io.github.a092devs.nexfusion.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import io.github.a092devs.nexfusion.core.BuildConfig
import io.github.a092devs.nexfusion.core.discovery.AppItemState
import io.github.a092devs.nexfusion.core.R
import io.github.a092devs.nexfusion.core.compatibility.VersionComparator
import io.github.a092devs.nexfusion.ui.MainActivity
import io.github.a092devs.nexfusion.ui.ManagerState
import io.github.a092devs.nexfusion.ui.ManagerViewModel
import io.github.a092devs.nexfusion.ui.navigateTopLevel
import io.github.a092devs.nexfusion.ui.theme.isMiuixStyle
import io.github.a092devs.nexfusion.ui.theme.nexFusionCardBorder
import io.github.a092devs.nexfusion.ui.theme.nexFusionCardShape
import io.github.a092devs.nexfusion.ui.DesignTokens
import io.github.a092devs.nexfusion.updates.AppInstaller
import io.github.a092devs.nexfusion.updates.AppRelease
import io.github.a092devs.nexfusion.updates.UpdateDownloadState
import top.yukonga.miuix.kmp.basic.Button as MiuixButton
import top.yukonga.miuix.kmp.basic.Card as MiuixCard
import top.yukonga.miuix.kmp.basic.SmallTopAppBar as UnusedMiuixTopAppBar

private enum class AppFilter {
    ALL,
    UPDATES,
    SCOPE,
    EXCLUDED,
    CONFLICTS,
}

@Composable
fun HomeScreen(
    viewModel: ManagerViewModel,
    navController: NavHostController,
    outerPadding: PaddingValues,
    onOpenPatches: () -> Unit = { navController.navigateTopLevel(MainActivity.DESTINATION_PATCHES) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    HomeContent(
        state = state,
        outerPadding = outerPadding,
        onSearchQueryChange = viewModel::setSearchQuery,
        onCheckUpdates = { viewModel.checkUpdates(userInitiated = true) },
        onUpdateAll = viewModel::updateAll,
        onRequestScope = { viewModel.requestMissingScope() },
        onSetAppIgnored = viewModel::setAppIgnored,
        onOpenPatches = onOpenPatches,
        onOpenApp = { navController.navigate("${MainActivity.DESTINATION_APP}/$it") },
        onLaunchApp = viewModel::launchApp,
        onForceStopApp = viewModel::forceStopApp,
        onDownloadUpdate = viewModel::downloadAndInstallUpdate,
        onToggleHideUninstalled = { viewModel.setHideUninstalledApps(!state.hideUninstalledApps) },
        onDismissStaleScope = viewModel::dismissStaleScopeDialog,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeContent(
    state: ManagerState,
    outerPadding: PaddingValues,
    onSearchQueryChange: (String) -> Unit,
    onCheckUpdates: () -> Unit,
    onUpdateAll: () -> Unit,
    onRequestScope: () -> Unit,
    onSetAppIgnored: (String, Boolean) -> Unit = { _, _ -> },
    onOpenPatches: () -> Unit,
    onOpenApp: (String) -> Unit,
    onLaunchApp: (String) -> Unit = {},
    onForceStopApp: (String) -> Unit = {},
    onDownloadUpdate: (AppRelease) -> Unit = {},
    onToggleHideUninstalled: () -> Unit = {},
    onDismissStaleScope: () -> Unit = {},
) {
    val context = LocalContext.current
    val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior()
    var changelog by remember { mutableStateOf<Pair<String, String>?>(null) }
    var showExcludeDialog by remember { mutableStateOf(false) }
    var selectedFilter by remember { mutableStateOf(AppFilter.ALL) }
    val isMiuix = isMiuixStyle

    val listContent: @Composable (PaddingValues) -> Unit = { padding ->
        ThemedPullToRefreshBox(
            isRefreshing = state.checkingUpdates,
            onRefresh = onCheckUpdates,
            modifier = Modifier
                .fillMaxSize()
                .padding(top = padding.calculateTopPadding()),
        ) {
            LazyColumn(
                contentPadding = PaddingValues(
                    bottom = DesignTokens.sectionSpacing + outerPadding.calculateBottomPadding(),
                ),
                modifier = Modifier.fillMaxSize(),
            ) {
                // Module Status Card - Placed at the top immediately below top bar
                item {
                    StatusCard(
                        active = state.isActive,
                        title = stringResource(if (state.isActive) R.string.module_active_title else R.string.module_inactive_title),
                        text = if (state.isActive) stringResource(R.string.module_active_summary, BuildConfig.VERSION_NAME) else stringResource(R.string.module_inactive_summary),
                    )
                }

                // Scope Missing Warning
                if (state.missingScope.isNotEmpty()) {
                    item {
                        ActionCard(
                            icon = Icons.Rounded.Warning,
                            title = stringResource(R.string.scope_missing_title),
                            text = stringResource(
                                R.string.scope_missing_text,
                                state.missingScope.mapNotNull { state.apps[it] }.joinToString()
                            ),
                            primary = stringResource(R.string.action_request) to onRequestScope,
                            secondary = (if (state.missingScope.size == 1) stringResource(R.string.action_dont_patch) else stringResource(R.string.action_exclude_ellipsis)) to {
                                if (state.missingScope.size == 1) {
                                    onSetAppIgnored(state.missingScope.first(), true)
                                } else {
                                    showExcludeDialog = true
                                }
                            },
                            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                        )
                    }
                }

                // App Update Notification
                state.appUpdate?.let { release ->
                    item {
                        val downloadState = state.updateDownloadState
                        val isDownloading = downloadState is UpdateDownloadState.Downloading
                        val downloadProgress = if (downloadState is UpdateDownloadState.Downloading && downloadState.progress >= 0f) {
                            (downloadState.progress * 100).toInt()
                        } else null

                        val primaryLabel = when {
                            isDownloading && downloadProgress != null -> stringResource(R.string.downloading_update, downloadProgress)
                            isDownloading -> stringResource(R.string.downloading_update_indeterminate)
                            downloadState is UpdateDownloadState.ReadyToInstall -> stringResource(R.string.action_install)
                            else -> stringResource(R.string.action_download)
                        }

                        val isSwitchingVariant = io.github.a092devs.nexfusion.core.BuildConfig.DEBUG && !release.isDebugAsset
                        val variantSuffix = stringResource(R.string.update_build_type_release)
                        val updateTitle = if (isSwitchingVariant) {
                            stringResource(R.string.app_update_title, "${release.tag} ($variantSuffix)")
                        } else {
                            stringResource(R.string.app_update_title, release.tag)
                        }
                        val updateText = if (downloadState is UpdateDownloadState.Error) {
                            stringResource(R.string.download_failed, downloadState.message)
                        } else if (isSwitchingVariant) {
                            stringResource(R.string.switch_build_variant, variantSuffix)
                        } else {
                            stringResource(R.string.app_update_text)
                        }

                        val icons = appIcons()
                        ThemedCard(
                            containerColor = if (isMiuix) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.82f) else MaterialTheme.colorScheme.secondaryContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 6.dp),
                        ) {
                            Column(Modifier.padding(18.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        Icons.Rounded.Notifications,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(24.dp),
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            updateTitle,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                        if (updateText.isNotBlank()) {
                                            Spacer(Modifier.height(2.dp))
                                            Text(
                                                updateText,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                }

                                if (isDownloading) {
                                    Spacer(Modifier.height(8.dp))
                                    val dlProgress = (downloadState as? UpdateDownloadState.Downloading)?.progress ?: -1f
                                    if (dlProgress >= 0f) {
                                        LinearProgressIndicator(
                                            progress = { dlProgress },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(4.dp)
                                                .clip(RoundedCornerShape(2.dp)),
                                        )
                                    } else {
                                        LinearProgressIndicator(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(4.dp)
                                                .clip(RoundedCornerShape(2.dp)),
                                        )
                                    }
                                }

                                Spacer(Modifier.height(12.dp))

                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                                    verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    if (release.notes.isNotBlank()) {
                                        ThemedCompactTonalButton(
                                            label = stringResource(R.string.action_changelog),
                                            onClick = { changelog = release.tag to release.notes },
                                        )
                                    }
                                    ThemedCompactFilledButton(
                                        label = primaryLabel,
                                        icon = if (downloadState is UpdateDownloadState.ReadyToInstall) icons.install else icons.update,
                                        loading = isDownloading,
                                        onClick = {
                                            if (downloadState is UpdateDownloadState.ReadyToInstall) {
                                                AppInstaller.installApk(context, downloadState.apkFile)
                                            } else if (!isDownloading) {
                                                onDownloadUpdate(release)
                                            }
                                        },
                                    )
                                }
                            }
                        }
                    }
                }

                // Patch Updates Available
                val updates = state.sourcesWithUpdates
                if (updates.isNotEmpty() && state.isActive) {
                    item {
                        val isDownloadingPatches = state.sourceDownloadProgress.isNotEmpty()
                        val activeEntry = state.sourceDownloadProgress.entries.firstOrNull()
                        val activeProgress = activeEntry?.value
                        val activeSourceName = activeEntry?.key?.let { sid ->
                            state.sources.find { it.id == sid }?.name
                        }
                        val statusText = when {
                            activeProgress != null && activeProgress.isInstalling -> stringResource(R.string.source_installing)
                            activeProgress != null && activeProgress.progress >= 0f -> {
                                val pct = (activeProgress.progress * 100).toInt()
                                if (activeProgress.totalBundles > 1) {
                                    stringResource(
                                        R.string.downloading_bundles_progress,
                                        activeProgress.bundleIndex,
                                        activeProgress.totalBundles,
                                        pct,
                                    )
                                } else {
                                    stringResource(R.string.downloading_update, pct)
                                }
                            }
                            activeProgress != null -> stringResource(R.string.downloading)
                            state.busySources.isNotEmpty() -> stringResource(R.string.downloading)
                            updates.size == 1 -> stringResource(R.string.action_update)
                            else -> stringResource(R.string.action_update_all)
                        }
                        val primaryLabel = if (activeSourceName != null && (isDownloadingPatches || state.busySources.isNotEmpty())) {
                            "$activeSourceName: $statusText"
                        } else {
                            statusText
                        }
                        val primaryAction = if (isDownloadingPatches || state.busySources.isNotEmpty()) {
                            {}
                        } else onUpdateAll
                        val updatesWithChangelog = updates.mapNotNull { src ->
                            val rel = state.releases[src.id]?.getOrNull()
                            if (rel != null && rel.changelog.isNotBlank()) src to rel else null
                        }

                        val icons = appIcons()
                        ThemedCard(
                            containerColor = if (isMiuix) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.82f) else MaterialTheme.colorScheme.secondaryContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 6.dp),
                        ) {
                            Column(Modifier.padding(18.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        Icons.Rounded.Notifications,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(24.dp),
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            stringResource(R.string.patch_updates_title),
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                        Spacer(Modifier.height(2.dp))
                                        Text(
                                            updates.joinToString { "${it.name} ${state.releases[it.id]?.getOrNull()?.version}" },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }

                                if ((activeProgress != null && !activeProgress.isInstalling) || (state.busySources.isNotEmpty() && activeProgress == null)) {
                                    Spacer(Modifier.height(8.dp))
                                    if (activeProgress != null && activeProgress.progress >= 0f) {
                                        LinearProgressIndicator(
                                            progress = { activeProgress.progress },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(4.dp)
                                                .clip(RoundedCornerShape(2.dp)),
                                        )
                                    } else {
                                        LinearProgressIndicator(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(4.dp)
                                                .clip(RoundedCornerShape(2.dp)),
                                        )
                                    }
                                }

                                Spacer(Modifier.height(12.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                                    verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    if (updatesWithChangelog.isNotEmpty()) {
                                        ThemedCompactTonalButton(
                                            label = stringResource(R.string.action_changelog),
                                            onClick = {
                                                val title = updatesWithChangelog.joinToString(" • ") { (src, rel) ->
                                                    "${src.name} ${rel.version}"
                                                }
                                                val notes = updatesWithChangelog.joinToString("\n\n---\n\n") { (src, rel) ->
                                                    if (updatesWithChangelog.size > 1) "### ${src.name} ${rel.version}\n\n${rel.changelog}" else rel.changelog
                                                }
                                                changelog = title to notes
                                            },
                                        )
                                    }
                                    ThemedCompactTonalButton(
                                        label = stringResource(R.string.nav_patches),
                                        onClick = onOpenPatches,
                                    )
                                    ThemedCompactFilledButton(
                                        label = primaryLabel,
                                        icon = icons.update,
                                        loading = isDownloadingPatches || state.busySources.isNotEmpty(),
                                        onClick = primaryAction,
                                    )
                                }
                            }
                        }
                    }
                }

                // Empty State when no bundles installed (wait for initial refresh to avoid cold-start flash)
                if (state.hasLoadedBundles && state.bundles.isEmpty()) {
                    item {
                        ThemedCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(56.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primaryContainer),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = appIcons().bundle,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(28.dp),
                                    )
                                }
                                Spacer(Modifier.height(16.dp))
                                Text(
                                    text = stringResource(R.string.no_bundles_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = stringResource(R.string.no_bundles_text_detailed),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                    modifier = Modifier.padding(horizontal = 8.dp),
                                )
                                Spacer(Modifier.height(20.dp))
                                ThemedCompactFilledButton(
                                    label = stringResource(R.string.action_install_bundle),
                                    icon = appIcons().install,
                                    onClick = onOpenPatches,
                                )
                            }
                        }
                    }
                } else {
                    // Live Search Bar
                    item {
                        ThemedSearchField(
                            value = state.searchQuery,
                            onValueChange = onSearchQueryChange,
                            placeholder = stringResource(R.string.search_apps_hint),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 6.dp),
                        )
                    }

                val q = state.searchQuery.trim().lowercase()
                val matchedPatchesFor: (String) -> List<String> = { pkg ->
                    if (q.isEmpty()) emptyList()
                    else state.patchSearchIndex[pkg].orEmpty()
                        .filter { entry ->
                            entry.rawName.lowercase().contains(q) ||
                                entry.localizedName.lowercase().contains(q) ||
                                entry.localizedDescription.lowercase().contains(q)
                        }
                        .map { it.localizedName }
                        .distinct()
                }
                val matchesQuery: (AppItemState) -> Boolean = { item ->
                    if (q.isEmpty()) true
                    else {
                        item.appName.lowercase().contains(q) ||
                            item.packageName.lowercase().contains(q) ||
                            matchedPatchesFor(item.packageName).isNotEmpty()
                    }
                }

                val installedApps = state.appCatalog.filter { it.isInstalled && !it.isExcluded && matchesQuery(it) }
                val supportedApps = state.appCatalog.filter { !it.isInstalled && !it.isExcluded && matchesQuery(it) }
                val excludedApps = state.appCatalog.filter { it.isInstalled && it.isExcluded && matchesQuery(it) }
                val updatesApps = installedApps.filter { app ->
                    app.recommendedVersion != null &&
                        app.installedVersionName != null &&
                        VersionComparator.compare(app.installedVersionName, app.recommendedVersion) < 0
                }
                val scopeApps = installedApps.filter { !it.inScope }
                val conflictApps = installedApps.filter { it.hasConflicts }

                // Filter Chips
                item {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        item {
                            ThemedChip(
                                label = "${stringResource(R.string.filter_all)} (${installedApps.size})",
                                selected = selectedFilter == AppFilter.ALL,
                                onClick = { selectedFilter = AppFilter.ALL },
                            )
                        }
                        item {
                            ThemedChip(
                                label = if (updatesApps.isEmpty()) {
                                    stringResource(R.string.filter_updates)
                                } else {
                                    "${stringResource(R.string.filter_updates)} (${updatesApps.size})"
                                },
                                selected = selectedFilter == AppFilter.UPDATES,
                                onClick = { selectedFilter = AppFilter.UPDATES },
                            )
                        }
                        item {
                            ThemedChip(
                                label = if (scopeApps.isEmpty()) {
                                    stringResource(R.string.filter_scope)
                                } else {
                                    "${stringResource(R.string.filter_scope)} (${scopeApps.size})"
                                },
                                selected = selectedFilter == AppFilter.SCOPE,
                                onClick = { selectedFilter = AppFilter.SCOPE },
                            )
                        }
                        if (state.ignoredPackages.isNotEmpty() || selectedFilter == AppFilter.EXCLUDED) {
                            item {
                                ThemedChip(
                                    label = if (state.ignoredPackages.isEmpty()) {
                                        stringResource(R.string.filter_excluded)
                                    } else {
                                        stringResource(R.string.filter_excluded_count, state.ignoredPackages.size)
                                    },
                                    selected = selectedFilter == AppFilter.EXCLUDED,
                                    onClick = { selectedFilter = AppFilter.EXCLUDED },
                                )
                            }
                        }
                        if (conflictApps.isNotEmpty() || selectedFilter == AppFilter.CONFLICTS) {
                            item {
                                ThemedChip(
                                    label = if (conflictApps.isEmpty()) {
                                        stringResource(R.string.filter_conflicts)
                                    } else {
                                        "${stringResource(R.string.filter_conflicts)} (${conflictApps.size})"
                                    },
                                    selected = selectedFilter == AppFilter.CONFLICTS,
                                    onClick = { selectedFilter = AppFilter.CONFLICTS },
                                )
                            }
                        }
                    }
                }

                val filteredApps = when (selectedFilter) {
                    AppFilter.ALL -> installedApps
                    AppFilter.UPDATES -> updatesApps
                    AppFilter.SCOPE -> scopeApps
                    AppFilter.EXCLUDED -> excludedApps
                    AppFilter.CONFLICTS -> conflictApps
                }

                if (selectedFilter == AppFilter.EXCLUDED) {
                    if (excludedApps.isEmpty()) {
                        item {
                            ActionCard(
                                title = stringResource(R.string.no_excluded_title),
                                text = stringResource(R.string.no_excluded_text),
                            )
                        }
                    } else {
                        item {
                            SectionTitle(stringResource(R.string.excluded_apps_count, excludedApps.size))
                        }
                        items(excludedApps, key = { it.packageName }) { app ->
                            AppCard(
                                app = app,
                                matchedPatches = matchedPatchesFor(app.packageName),
                                onClick = { onOpenApp(app.packageName) },
                            )
                        }
                    }
                } else {
                    if (filteredApps.isNotEmpty()) {
                        item {
                            SectionTitle(stringResource(R.string.category_installed_apps))
                        }
                        items(filteredApps, key = { it.packageName }) { app ->
                            AppCard(
                                app = app,
                                matchedPatches = matchedPatchesFor(app.packageName),
                                onClick = { onOpenApp(app.packageName) },
                                onLaunch = { onLaunchApp(app.packageName) },
                                onForceStop = { onForceStopApp(app.packageName) },
                            )
                        }
                    }

                    if (selectedFilter == AppFilter.ALL && excludedApps.isNotEmpty() && !state.hideUninstalledApps) {
                        item {
                            SectionTitle(stringResource(R.string.excluded_apps_count, excludedApps.size))
                        }
                        items(excludedApps, key = { "excluded_" + it.packageName }) { app ->
                            AppCard(
                                app = app,
                                matchedPatches = matchedPatchesFor(app.packageName),
                                onClick = { onOpenApp(app.packageName) },
                            )
                        }
                    }

                    if (selectedFilter == AppFilter.ALL && supportedApps.isNotEmpty() && !state.hideUninstalledApps) {
                        item {
                            SectionTitle(stringResource(R.string.category_supported_apps))
                        }
                        items(supportedApps, key = { it.packageName }) { app ->
                            AppCard(
                                app = app,
                                matchedPatches = matchedPatchesFor(app.packageName),
                                onClick = { onOpenApp(app.packageName) },
                            )
                        }
                    }
                }
            }
        }
    }
    }

    if (isMiuix) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
        ) {
            MiuixAlignedTopAppBar(
                title = stringResource(R.string.app_name),
                color = MaterialTheme.colorScheme.background,
                actions = {
                    ThemedIconButton(onClick = onToggleHideUninstalled) {
                        Icon(
                            imageVector = if (state.hideUninstalledApps) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                            contentDescription = if (state.hideUninstalledApps) {
                                stringResource(R.string.action_show_all_apps)
                            } else {
                                stringResource(R.string.action_hide_uninstalled)
                            },
                        )
                    }
                },
            )
            listContent(PaddingValues(0.dp))
        }
    } else {
        Scaffold(
            modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                TopAppBar(
                    title = { Text(stringResource(R.string.app_name)) },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background,
                        scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                    ),
                    actions = {
                        ThemedIconButton(onClick = onToggleHideUninstalled) {
                            Icon(
                                imageVector = if (state.hideUninstalledApps) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = if (state.hideUninstalledApps) {
                                    stringResource(R.string.action_show_all_apps)
                                } else {
                                    stringResource(R.string.action_hide_uninstalled)
                                },
                            )
                        }
                    },
                    scrollBehavior = scrollBehavior,
                )
            },
        ) { padding ->
            listContent(padding)
        }
    }

    changelog?.let { (title, notes) ->
        ThemedDialog(
            show = true,
            title = title,
            onDismissRequest = { changelog = null },
            confirmText = stringResource(android.R.string.ok),
            onConfirm = { changelog = null },
        ) {
            ChangelogText(notes)
        }
    }

    if (state.staleScopePackages.isNotEmpty()) {
        val listText = state.staleScopePackages.joinToString("\n") { "• $it" }
        ThemedDialog(
            show = true,
            title = stringResource(R.string.stale_scope_dialog_title),
            onDismissRequest = onDismissStaleScope,
            confirmText = stringResource(android.R.string.ok),
            onConfirm = onDismissStaleScope,
        ) {
            Text(
                text = stringResource(R.string.stale_scope_dialog_message, listText),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }

    if (showExcludeDialog && state.missingScope.isNotEmpty()) {
        ThemedDialog(
            show = true,
            title = stringResource(R.string.exclude_dialog_title),
            onDismissRequest = { showExcludeDialog = false },
            confirmText = stringResource(R.string.action_exclude_all),
            onConfirm = {
                state.missingScope.forEach { pkg -> onSetAppIgnored(pkg, true) }
                showExcludeDialog = false
            },
            dismissText = stringResource(android.R.string.cancel),
            onDismiss = { showExcludeDialog = false },
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = stringResource(R.string.exclude_dialog_text),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                state.missingScope.forEach { pkg ->
                    val appName = state.apps[pkg] ?: pkg
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = appName,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.weight(1f),
                        )
                        ThemedOutlinedButton(
                            label = stringResource(R.string.action_dont_patch),
                            onClick = {
                                onSetAppIgnored(pkg, true)
                                if (state.missingScope.size <= 1) showExcludeDialog = false
                            },
                        )
                    }
                }
            }
        }
    }
}

private data class StatusPalette(
    val bg: Color,
    val border: Color,
    val badge: Color,
    val icon: Color,
    val title: Color,
    val desc: Color,
)

@Composable
private fun StatusCard(active: Boolean, title: String, text: String) {
    val isDark = isSystemInDarkTheme()
    val shape = DesignTokens.shapeXLarge

    val palette = if (active) {
        if (isDark) {
            StatusPalette(
                bg = Color(0xFF0D3320),
                border = Color(0xFF1B6B40),
                badge = Color(0xFF165331),
                icon = Color(0xFF4CAF50),
                title = Color(0xFFE8F5E9),
                desc = Color(0xFFA5D6A7),
            )
        } else {
            StatusPalette(
                bg = Color(0xFFE8F5E9),
                border = Color(0xFFA5D6A7),
                badge = Color(0xFFC8E6C9),
                icon = Color(0xFF2E7D32),
                title = Color(0xFF1B5E20),
                desc = Color(0xFF2E7D32),
            )
        }
    } else {
        if (isDark) {
            StatusPalette(
                bg = Color(0xFF381414),
                border = Color(0xFF6B2424),
                badge = Color(0xFF521C1C),
                icon = Color(0xFFEF5350),
                title = Color(0xFFFFEBEE),
                desc = Color(0xFFFFCDD2),
            )
        } else {
            StatusPalette(
                bg = Color(0xFFFFEBEE),
                border = Color(0xFFFFCDD2),
                badge = Color(0xFFFFCDD2),
                icon = Color(0xFFC62828),
                title = Color(0xFFB71C1C),
                desc = Color(0xFFC62828),
            )
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = DesignTokens.contentPaddingHorizontal, vertical = DesignTokens.spaceSm)
            .clip(shape)
            .background(palette.bg)
            .border(DesignTokens.borderWidthThin, palette.border, shape)
            .padding(DesignTokens.cardPaddingMd),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(palette.badge),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (active) Icons.Rounded.CheckCircle else Icons.Rounded.Warning,
                    contentDescription = null,
                    tint = palette.icon,
                    modifier = Modifier.size(DesignTokens.iconSizeLg),
                )
            }
            Spacer(Modifier.width(DesignTokens.spaceMd))
            Column(modifier = Modifier.weight(1f)) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(DesignTokens.spaceSm),
                    verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = palette.title,
                    )
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(palette.icon.copy(alpha = 0.2f))
                            .padding(horizontal = 8.dp, vertical = 2.dp),
                    ) {
                        Text(
                            text = if (active) stringResource(R.string.status_active) else stringResource(R.string.status_inactive),
                            fontSize = DesignTokens.fontSizeLabelMedium,
                            fontWeight = FontWeight.Bold,
                            color = palette.icon,
                        )
                    }
                }
                if (text.isNotEmpty()) {
                    Spacer(Modifier.height(DesignTokens.spaceXs))
                    Text(
                        text = text,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.desc,
                        maxLines = 2,
                    )
                }
            }
        }
    }
}

@Composable
fun ActionCard(
    title: String,
    text: String,
    icon: ImageVector? = null,
    primary: Pair<String, () -> Unit>? = null,
    secondary: Pair<String, () -> Unit>? = null,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
) {
    val isMiuix = isMiuixStyle
    val actualContainer = if (isMiuix) containerColor.copy(alpha = DesignTokens.floatingBarTranslucentOpacity) else containerColor

    if (isMiuix) {
        MiuixCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = DesignTokens.contentPaddingHorizontal, vertical = DesignTokens.spaceSm),
        ) {
            ActionCardContent(title, text, icon, primary, secondary, containerColor, isMiuix = true)
        }
    } else {
        Card(
            colors = CardDefaults.cardColors(containerColor = actualContainer),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = DesignTokens.contentPaddingHorizontal, vertical = DesignTokens.spaceSm),
            shape = nexFusionCardShape(),
            border = nexFusionCardBorder(),
        ) {
            ActionCardContent(title, text, icon, primary, secondary, containerColor, isMiuix = false)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ActionCardContent(
    title: String,
    text: String,
    icon: ImageVector?,
    primary: Pair<String, () -> Unit>?,
    secondary: Pair<String, () -> Unit>?,
    containerColor: Color,
    isMiuix: Boolean,
) {
    Column(Modifier.padding(18.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (icon != null) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = LocalContentColor.current.takeIf {
                        containerColor != MaterialTheme.colorScheme.surfaceContainerHigh
                    } ?: MaterialTheme.colorScheme.primary,
                )
                Spacer(Modifier.width(12.dp))
            }
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        }
        if (text.isNotEmpty()) {
            Text(text, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 6.dp))
        }
        if (primary != null || secondary != null) {
            // FlowRow so two long (localized) labels wrap and stay tappable instead of squeezing.
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                itemVerticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp),
            ) {
                secondary?.let { (label, action) ->
                    ThemedOutlinedButton(label = label, onClick = action)
                }
                primary?.let { (label, action) ->
                    ThemedFilledButton(label = label, onClick = action)
                }
            }
        }
    }
}
