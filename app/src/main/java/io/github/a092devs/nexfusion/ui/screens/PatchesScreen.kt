package io.github.a092devs.nexfusion.ui.screens

import android.content.res.Configuration
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.a092devs.nexfusion.core.InstalledBundle
import io.github.a092devs.nexfusion.core.R
import io.github.a092devs.nexfusion.core.discovery.AppDiscovery
import io.github.a092devs.nexfusion.manager.PatchSource
import io.github.a092devs.nexfusion.manager.SourceProvenance
import io.github.a092devs.nexfusion.ui.ManagerState
import io.github.a092devs.nexfusion.ui.ManagerViewModel
import io.github.a092devs.nexfusion.ui.theme.isMiuixStyle
import io.github.a092devs.nexfusion.updates.AppSettings
import top.yukonga.miuix.kmp.basic.SmallTopAppBar as UnusedMiuixTopAppBar

@Composable
fun PatchesScreen(viewModel: ManagerViewModel, outerPadding: PaddingValues) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    PatchesContent(
        state = state,
        outerPadding = outerPadding,
        onCheckUpdates = { viewModel.checkUpdates(userInitiated = true) },
        onImport = viewModel::importBundle,
        onInstall = viewModel::install,
        onUpdateAll = viewModel::updateAll,
        onSetSourceEnabled = viewModel::setSourceEnabled,
        onRemoveSource = viewModel::removeSource,
        onAddSource = viewModel::addSource,
        onSetEnabled = viewModel::setEnabled,
        onUninstall = viewModel::uninstall,
    )
}

private val NXB_MIME_TYPES = arrayOf(
    "application/octet-stream",
    "application/zip",
    "application/x-zip-compressed",
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PatchesContent(
    state: ManagerState,
    outerPadding: PaddingValues,
    onCheckUpdates: () -> Unit,
    onImport: (Uri) -> Unit,
    onInstall: (PatchSource) -> Unit,
    onUpdateAll: () -> Unit,
    onSetSourceEnabled: (PatchSource, Boolean) -> Unit,
    onRemoveSource: (PatchSource) -> Unit,
    onAddSource: (String, String, Boolean) -> Unit,
    onSetEnabled: (InstalledBundle, Boolean) -> Unit,
    onUninstall: (InstalledBundle) -> Unit,
) {
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()
    var selectedTab by remember { mutableIntStateOf(0) }
    var menu by remember { mutableStateOf(false) }
    var addSource by remember { mutableStateOf(false) }
    var changelog by remember { mutableStateOf<Pair<String, String>?>(null) }
    var confirm by remember { mutableStateOf<Pair<String, () -> Unit>?>(null) }
    val importer = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) onImport(uri)
    }

    val isMiuix = isMiuixStyle
    val icons = appIcons()

    val bodyContent: @Composable (PaddingValues) -> Unit = { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = padding.calculateTopPadding()),
        ) {
            if (io.github.a092devs.nexfusion.ui.theme.isLiquidGlassStyle) {
                io.github.a092devs.nexfusion.ui.liquid.LiquidGlassSegmentedTabs(
                    tabs = listOf(
                        "${stringResource(R.string.tab_sources)} (${state.sources.size})",
                        "${stringResource(R.string.tab_bundles)} (${state.bundles.size})",
                    ),
                    selectedIndex = selectedTab,
                    onSelect = { selectedTab = it },
                    isDark = when (state.currentTheme) {
                        AppSettings.THEME_LIGHT -> false
                        AppSettings.THEME_DARK, AppSettings.THEME_AMOLED -> true
                        else -> isSystemInDarkTheme()
                    },
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                )
            } else if (isMiuix) {
                MiuixSegmentedTabs(
                    tabs = listOf(
                        "${stringResource(R.string.tab_sources)} (${state.sources.size})",
                        "${stringResource(R.string.tab_bundles)} (${state.bundles.size})",
                    ),
                    selectedIndex = selectedTab,
                    onSelect = { selectedTab = it },
                    isDark = when (state.currentTheme) {
                        AppSettings.THEME_LIGHT -> false
                        AppSettings.THEME_DARK, AppSettings.THEME_AMOLED -> true
                        else -> isSystemInDarkTheme()
                    },
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                )
            } else {
                PrimaryTabRow(selectedTabIndex = selectedTab) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        text = { Text("${stringResource(R.string.tab_sources)} (${state.sources.size})") },
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        text = { Text("${stringResource(R.string.tab_bundles)} (${state.bundles.size})") },
                    )
                }
            }

            ThemedPullToRefreshBox(
                isRefreshing = state.checkingUpdates,
                onRefresh = onCheckUpdates,
                modifier = Modifier.fillMaxSize(),
            ) {
                LazyColumn(
                    contentPadding = PaddingValues(bottom = 96.dp + outerPadding.calculateBottomPadding()),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    if (selectedTab == 0) {
                        // Sources Tab
                        if (!state.isActive) {
                            item {
                                ActionCard(
                                    title = stringResource(R.string.module_inactive_title),
                                    text = stringResource(R.string.module_inactive_summary),
                                    icon = icons.warning,
                                    containerColor = MaterialTheme.colorScheme.errorContainer,
                                )
                            }
                        }

                        if (state.sourcesWithUpdates.isNotEmpty()) {
                            item {
                                val updatingAll = state.busySources.isNotEmpty() || state.sourceDownloadProgress.isNotEmpty()
                                ThemedCard(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 6.dp),
                                ) {
                                    Column(Modifier.padding(18.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                icons.install,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                            )
                                            Spacer(Modifier.width(12.dp))
                                            Text(
                                                stringResource(R.string.patch_updates_available),
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.SemiBold,
                                            )
                                        }
                                        val updateNames = state.sourcesWithUpdates.joinToString(", ") { it.name }
                                        if (updateNames.isNotEmpty()) {
                                            Text(
                                                updateNames,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.padding(top = 6.dp),
                                            )
                                        }
                                        Spacer(Modifier.height(10.dp))
                                        Row(
                                            horizontalArrangement = Arrangement.End,
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            ThemedCompactFilledButton(
                                                label = stringResource(
                                                    if (state.sourcesWithUpdates.size == 1) R.string.action_update else R.string.action_update_all
                                                ),
                                                icon = icons.update,
                                                loading = updatingAll,
                                                onClick = onUpdateAll,
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        items(state.sources, key = { it.id }) { source ->
                            SourceCard(
                                source = source,
                                state = state,
                                onInstall = { onInstall(source) },
                                onEnabledChange = { onSetSourceEnabled(source, it) },
                                onChangelog = { release -> changelog = "${source.name} ${release.first}" to release.second },
                                onRemove = { confirm = source.name to { onRemoveSource(source) } },
                            )
                        }

                        item {
                            Text(
                                stringResource(R.string.patch_sources_summary),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(16.dp),
                            )
                        }
                    } else {
                        // Installed Bundles Tab
                        if (state.bundles.isEmpty()) {
                            item {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(32.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    Icon(
                                        icons.bundle,
                                        contentDescription = null,
                                        modifier = Modifier.size(56.dp),
                                        tint = MaterialTheme.colorScheme.outline,
                                    )
                                    Spacer(Modifier.height(16.dp))
                                    Text(
                                        stringResource(R.string.no_bundles_text),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        } else {
                            items(state.bundles.sortedWith(InstalledBundle.DisplayComparator), key = { it.id }) { bundle ->
                                BundleCard(
                                    bundle = bundle,
                                    sources = state.sources,
                                    onEnabled = { onSetEnabled(bundle, it) },
                                    onUninstall = { confirm = bundle.name to { onUninstall(bundle) } },
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE

    if (isMiuix) {
        val isLiquidGlass = io.github.a092devs.nexfusion.ui.theme.isLiquidGlassStyle
        val isDark = when (state.currentTheme) {
            AppSettings.THEME_LIGHT -> false
            AppSettings.THEME_DARK, AppSettings.THEME_AMOLED -> true
            else -> isSystemInDarkTheme()
        }
        val topActions: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit = {
            if (isLandscape && selectedTab == 0) {
                ThemedIconButton(onClick = { addSource = true }) {
                    Icon(
                        icons.add,
                        contentDescription = stringResource(R.string.add_source_title),
                        tint = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
            Box {
                ThemedIconButton(onClick = { menu = true }) {
                    Icon(
                        icons.more,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurface,
                    )
                }
                ThemedMenu(
                    expanded = menu,
                    onDismissRequest = { menu = false },
                    items = listOf(
                        ThemedMenuItem(
                            label = stringResource(R.string.import_bundle_title),
                            icon = icons.bundle,
                            onClick = { importer.launch(NXB_MIME_TYPES) },
                        ),
                    ),
                )
            }
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(if (isLiquidGlass) androidx.compose.ui.graphics.Color.Transparent else MaterialTheme.colorScheme.background),
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                if (isLiquidGlass) {
                    io.github.a092devs.nexfusion.ui.liquid.LiquidGlassTopBar(
                        title = stringResource(R.string.nav_patches),
                        isDark = isDark,
                        actions = topActions,
                    )
                } else {
                    MiuixAlignedTopAppBar(
                        title = stringResource(R.string.nav_patches),
                        color = MaterialTheme.colorScheme.background,
                        actions = topActions,
                    )
                }
                bodyContent(PaddingValues(0.dp))
            }
            if (selectedTab == 0 && !isLandscape) {
                ThemedFloatingActionButton(
                    onClick = { addSource = true },
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 20.dp, bottom = 20.dp + outerPadding.calculateBottomPadding()),
                    icon = icons.add,
                    contentDescription = stringResource(R.string.add_source_title),
                )
            }
        }
    } else {
        Scaffold(
            modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            stringResource(R.string.nav_patches),
                            fontWeight = FontWeight.Bold,
                        )
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background,
                        scrolledContainerColor = MaterialTheme.colorScheme.background,
                    ),
                    actions = {
                        if (isLandscape && selectedTab == 0) {
                            ThemedIconButton(onClick = { addSource = true }) {
                                Icon(icons.add, contentDescription = stringResource(R.string.add_source_title))
                            }
                        }
                        Box {
                            ThemedIconButton(onClick = { menu = true }) {
                                Icon(icons.more, contentDescription = null)
                            }
                            ThemedMenu(
                                expanded = menu,
                                onDismissRequest = { menu = false },
                                items = listOf(
                                    ThemedMenuItem(
                                        label = stringResource(R.string.import_bundle_title),
                                        icon = icons.bundle,
                                        onClick = { importer.launch(NXB_MIME_TYPES) },
                                    ),
                                ),
                            )
                        }
                    },
                    scrollBehavior = scrollBehavior,
                )
            },
            floatingActionButton = {
                if (selectedTab == 0 && !isLandscape) {
                    ThemedFloatingActionButton(
                        onClick = { addSource = true },
                        modifier = Modifier.padding(bottom = outerPadding.calculateBottomPadding()),
                        icon = icons.add,
                        contentDescription = stringResource(R.string.add_source_title),
                    )
                }
            },
        ) { padding ->
            bodyContent(padding)
        }
    }

    if (addSource) {
        AddSourceDialog(
            existingSources = state.sources,
            onDismiss = { addSource = false },
        ) { name, url, prerelease ->
            addSource = false
            onAddSource(name, url, prerelease)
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

    confirm?.let { (name, action) ->
        ThemedDialog(
            show = true,
            title = stringResource(R.string.remove_title, name),
            onDismissRequest = { confirm = null },
            confirmText = stringResource(R.string.action_remove),
            onConfirm = {
                confirm = null
                action()
            },
            dismissText = stringResource(android.R.string.cancel),
            onDismiss = { confirm = null },
        ) {}
    }
}

@Composable
private fun formatRelativeTime(timestamp: Long): String {
    if (timestamp <= 0L) return stringResource(R.string.time_never)
    val diff = System.currentTimeMillis() - timestamp
    val mins = diff / (60 * 1000)
    val hours = mins / 60
    val days = hours / 24
    return when {
        mins < 1 -> stringResource(R.string.time_just_now)
        mins < 60 -> stringResource(R.string.time_minutes_ago, mins)
        hours < 24 -> stringResource(R.string.time_hours_ago, hours)
        else -> stringResource(R.string.time_days_ago, days)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SourceCard(
    source: PatchSource,
    state: ManagerState,
    onInstall: () -> Unit,
    onEnabledChange: (Boolean) -> Unit,
    onChangelog: (Pair<String, String>) -> Unit,
    onRemove: () -> Unit,
) {
    val release = state.releases[source.id]
    val busy = source.id in state.busySources
    val hasUpdate = state.hasUpdate(source)
    val isDowngrade = state.isDowngrade(source)

    val isMiuix = isMiuixStyle
    val icons = appIcons()
    val baseContainer = when {
        !source.enabled -> MaterialTheme.colorScheme.surfaceContainerLowest
        hasUpdate -> MaterialTheme.colorScheme.secondaryContainer
        else -> MaterialTheme.colorScheme.surfaceContainer
    }
    val containerColor = if (isMiuix) baseContainer.copy(alpha = 0.82f) else baseContainer

    ThemedCard(
        containerColor = containerColor,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
    ) {
        Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    FlowRow(
                        verticalArrangement = Arrangement.Center,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            source.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = if (source.enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outline,
                        )
                        // Provenance Badge
                        ProvenanceBadge(source.provenance)
                        if (source.prerelease) {
                            Text(
                                stringResource(R.string.source_prerelease_badge),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(
                        source.url,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(start = 8.dp),
                ) {
                    ThemedSwitch(
                        checked = source.enabled,
                        onCheckedChange = onEnabledChange,
                    )
                    ThemedIconButton(onClick = onRemove) {
                        Icon(icons.delete, contentDescription = stringResource(R.string.action_remove))
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            // Refresh status & relative time
            val downloadProgress = state.sourceDownloadProgress[source.id]
            val statusText = when {
                downloadProgress != null -> {
                    if (downloadProgress.isInstalling) {
                        stringResource(R.string.source_installing)
                    } else if (downloadProgress.progress >= 0f) {
                        val pct = (downloadProgress.progress * 100).toInt()
                        if (downloadProgress.totalBundles > 1) {
                            stringResource(
                                R.string.downloading_bundle_progress,
                                downloadProgress.bundleIndex,
                                downloadProgress.totalBundles,
                                downloadProgress.bundleName,
                                pct,
                            )
                        } else {
                            stringResource(R.string.downloading_update, pct)
                        }
                    } else {
                        if (downloadProgress.bundleName.isNotBlank()) {
                            stringResource(R.string.downloading_bundle, downloadProgress.bundleName)
                        } else {
                            stringResource(R.string.downloading_update_indeterminate)
                        }
                    }
                }
                busy -> stringResource(R.string.downloading_update_indeterminate)
                release == null -> stringResource(R.string.source_checking)
                release.isFailure -> stringResource(R.string.source_error, release.exceptionOrNull()?.message.orEmpty())
                source.installedVersion == null -> stringResource(R.string.source_available, release.getOrThrow().version)
                hasUpdate -> stringResource(R.string.source_update_available, source.installedVersion.orEmpty(), release.getOrThrow().version)
                isDowngrade -> stringResource(R.string.source_downgrade_available, source.installedVersion.orEmpty(), release.getOrThrow().version)
                else -> stringResource(R.string.source_up_to_date, source.installedVersion.orEmpty())
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    statusText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (release?.isFailure == true) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
                if (source.lastRefreshTime > 0L) {
                    Text(
                        stringResource(R.string.last_refreshed, formatRelativeTime(source.lastRefreshTime)),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.outline,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }

            if ((downloadProgress != null && !downloadProgress.isInstalling) || (busy && downloadProgress == null)) {
                Spacer(Modifier.height(8.dp))
                ThemedDownloadProgress(progress = downloadProgress?.progress)
            }

            // Error notice banner if last attempt failed but cached release is kept
            if (source.lastError != null && release?.isSuccess == true) {
                Spacer(Modifier.height(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .background(MaterialTheme.colorScheme.errorContainer, RoundedCornerShape(8.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                ) {
                    Icon(
                        icons.warning,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        stringResource(R.string.source_refresh_error_cached, source.lastError),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                    )
                }
            }

            // Show individual bundle assets in the release if available
            val latest = release?.getOrNull()
            if (latest != null && latest.bundles.isNotEmpty()) {
                Spacer(Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    latest.bundles.forEach { (bundleFileName, _) ->
                        Text(
                            text = bundleFileName,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .background(MaterialTheme.colorScheme.surfaceContainerHighest, RoundedCornerShape(6.dp))
                                .padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                itemVerticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                if (latest != null && latest.changelog.isNotBlank()) {
                    ThemedCompactTonalButton(
                        label = stringResource(R.string.action_changelog),
                        onClick = { onChangelog(latest.version to latest.changelog) },
                    )
                }
                if (busy || source.enabled) {
                    ThemedCompactFilledButton(
                        label = stringResource(
                            when {
                                busy && downloadProgress?.isInstalling == true -> R.string.source_installing
                                busy -> R.string.downloading
                                source.installedVersion == null -> R.string.action_install
                                hasUpdate -> R.string.action_update
                                isDowngrade -> R.string.action_downgrade
                                else -> R.string.action_reinstall
                            }
                        ),
                        icon = if (hasUpdate || isDowngrade) icons.update else icons.install,
                        loading = busy,
                        enabled = !busy,
                        onClick = { if (!busy) onInstall() },
                    )
                }
            }
        }
    }
}

@Composable
private fun ProvenanceBadge(provenance: SourceProvenance) {
    val (label, bg, fg) = when (provenance) {
        SourceProvenance.OFFICIAL -> Triple(
            stringResource(R.string.provenance_official),
            MaterialTheme.colorScheme.primaryContainer,
            MaterialTheme.colorScheme.onPrimaryContainer,
        )
        SourceProvenance.NEXFUSION -> Triple(
            stringResource(R.string.provenance_nexfusion),
            MaterialTheme.colorScheme.secondaryContainer,
            MaterialTheme.colorScheme.onSecondaryContainer,
        )
        SourceProvenance.COMMUNITY -> Triple(
            stringResource(R.string.provenance_community),
            MaterialTheme.colorScheme.tertiaryContainer,
            MaterialTheme.colorScheme.onTertiaryContainer,
        )
        SourceProvenance.CUSTOM -> Triple(
            stringResource(R.string.provenance_custom),
            MaterialTheme.colorScheme.surfaceVariant,
            MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }

    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(4.dp))
            .background(bg)
            .padding(horizontal = 6.dp, vertical = 2.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            maxLines = 1,
            softWrap = false,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BundleCard(
    bundle: InstalledBundle,
    sources: List<PatchSource>,
    onEnabled: (Boolean) -> Unit,
    onUninstall: () -> Unit,
) {
    val source = sources.find { it.id == bundle.sourceId }

    val isMiuix = isMiuixStyle
    val icons = appIcons()
    val baseContainer = if (bundle.enabled) MaterialTheme.colorScheme.surfaceContainer else MaterialTheme.colorScheme.surfaceContainerLowest
    val containerColor = if (isMiuix) baseContainer.copy(alpha = 0.82f) else baseContainer

    ThemedCard(
        containerColor = containerColor,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
    ) {
        Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "${bundle.name} v${bundle.version}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (bundle.author.isNotEmpty()) {
                            Text(
                                stringResource(R.string.bundle_author, bundle.author),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (source != null) {
                            Text(
                                "• ${source.name}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }
                ThemedSwitch(checked = bundle.enabled, onCheckedChange = onEnabled)
            }

            val displayDesc = if (bundle.description.startsWith("Unified patch suite for ")) {
                stringResource(R.string.bundle_description_unified)
            } else {
                bundle.description
            }
            if (displayDesc.isNotEmpty()) {
                Text(
                    displayDesc,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }

            if (bundle.compatibilityWarning != null) {
                Spacer(Modifier.height(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.4f),
                            RoundedCornerShape(8.dp),
                        )
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                ) {
                    Icon(
                        imageVector = icons.warning,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        bundle.compatibilityWarning,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            // Targeted apps chips: only the apps present on this device, so a bundle stops
            // naming apps the user has uninstalled.
            val context = LocalContext.current
            val appNames by produceState(
                initialValue = AppDiscovery.installedAppNames(bundle.apps) {
                    AppDiscovery.getCachedPackage(it)?.isInstalled == true
                },
                bundle.id,
                bundle.apps,
            ) {
                value = withContext(Dispatchers.IO) {
                    AppDiscovery.installedAppNames(bundle.apps) { pkg ->
                        (AppDiscovery.getCachedPackage(pkg) ?: AppDiscovery.queryPackage(context, pkg)).isInstalled
                    }
                }
            }
            if (appNames.isEmpty()) {
                Text(
                    stringResource(R.string.bundle_no_installed_apps),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.outline,
                )
            } else {
                var expanded by remember { mutableStateOf(false) }
                val maxInitial = 4
                val popularOrder = remember {
                    listOf("YouTube", "YouTube Music", "Reddit", "Spotify", "X", "Instagram", "Google Maps", "Google Photos")
                }
                val sortedApps = remember(appNames) {
                    appNames.sortedWith(
                        compareBy<String> { name ->
                            val idx = popularOrder.indexOf(name)
                            if (idx >= 0) idx else 100
                        }.thenBy { it.lowercase() }
                    )
                }
                val hasMore = sortedApps.size > maxInitial
                val displayedApps = if (expanded || !hasMore) sortedApps else sortedApps.take(maxInitial)

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.animateContentSize(),
                ) {
                    displayedApps.forEach { appName ->
                        Text(
                            text = appName,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier
                                .background(MaterialTheme.colorScheme.secondaryContainer, RoundedCornerShape(6.dp))
                                .padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                    if (hasMore) {
                        Text(
                            text = if (expanded) stringResource(R.string.show_less) else stringResource(R.string.more_apps, sortedApps.size - maxInitial),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f))
                                .clickable { expanded = !expanded }
                                .padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                if (isMiuix) {
                    ThemedTextButton(
                        label = stringResource(R.string.action_uninstall),
                        onClick = onUninstall,
                    )
                } else {
                    TextButton(onClick = onUninstall) {
                        Text(
                            stringResource(R.string.action_uninstall),
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddSourceDialog(
    existingSources: List<PatchSource>,
    onDismiss: () -> Unit,
    onAdd: (String, String, Boolean) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var url by remember { mutableStateOf("") }
    var prerelease by remember { mutableStateOf(false) }

    val isValid = url.trim().isNotBlank()
    val isMiuix = isMiuixStyle

    ThemedDialog(
        show = true,
        title = stringResource(R.string.add_source_title),
        onDismissRequest = onDismiss,
        confirmText = stringResource(R.string.action_add),
        confirmEnabled = isValid,
        onConfirm = { onAdd(name, url, prerelease) },
        dismissText = stringResource(android.R.string.cancel),
        onDismiss = onDismiss,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            // Trust Warning Alert
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.errorContainer, RoundedCornerShape(8.dp))
                    .padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    appIcons().security,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.size(24.dp),
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    stringResource(R.string.add_source_warning),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                )
            }

            // Suggestions Quick-Add
            val availablePresets = PatchSource.SUGGESTED_SOURCES.filter { preset ->
                existingSources.none { it.url.equals(preset.url, ignoreCase = true) }
            }
            if (availablePresets.isNotEmpty()) {
                Text(
                    stringResource(R.string.preset_sources_title),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.outline,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    availablePresets.forEach { preset ->
                        if (isMiuix) {
                            ThemedChip(
                                label = preset.name,
                                selected = false,
                                onClick = {
                                    name = preset.name
                                    url = preset.url
                                    prerelease = preset.prerelease
                                },
                            )
                        } else {
                            SuggestionChip(
                                onClick = {
                                    name = preset.name
                                    url = preset.url
                                    prerelease = preset.prerelease
                                },
                                label = { Text(preset.name, style = MaterialTheme.typography.labelSmall) },
                            )
                        }
                    }
                }
            }

            ThemedTextField(
                value = url,
                onValueChange = { url = it },
                label = stringResource(R.string.source_url_hint),
                modifier = Modifier.fillMaxWidth(),
            )
            ThemedTextField(
                value = name,
                onValueChange = { name = it },
                label = stringResource(R.string.source_name_hint),
                modifier = Modifier.fillMaxWidth(),
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                ThemedCheckbox(checked = prerelease, onCheckedChange = { prerelease = it })
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.source_prerelease))
            }
        }
    }
}
