package io.github.a092devs.nexfusion.ui.screens

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import io.github.a092devs.nexfusion.core.BundleManifest
import java.io.File
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.ExperimentalLayoutApi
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.outlined.StopCircle
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.a092devs.nexfusion.core.R
import io.github.a092devs.nexfusion.core.compatibility.CompatibilityEngine
import io.github.a092devs.nexfusion.core.compatibility.CompatibilityStatus
import io.github.a092devs.nexfusion.core.discovery.AppDiscovery
import io.github.a092devs.nexfusion.patchPreferenceKey
import io.github.a092devs.nexfusion.ui.BundlePatches
import io.github.a092devs.nexfusion.ui.ManagerViewModel
import io.github.a092devs.nexfusion.ui.DesignTokens
import io.github.a092devs.nexfusion.ui.theme.isMiuixStyle
import io.github.a092devs.nexfusion.ui.screens.ThemedFilledButton
import top.yukonga.miuix.kmp.basic.Card as MiuixCard
import top.yukonga.miuix.kmp.preference.SwitchPreference

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AppPatchesScreen(
    viewModel: ManagerViewModel,
    packageName: String,
    onBack: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()

    val appItem = state.appCatalog.find { it.packageName == packageName }
    var liveInfo by remember(packageName) {
        mutableStateOf(
            AppDiscovery.getCachedPackage(packageName) ?: io.github.a092devs.nexfusion.core.discovery.PackageLiveInfo(
                packageName = packageName,
                appLabel = appItem?.appName ?: packageName,
                versionName = appItem?.installedVersionName,
                versionCode = appItem?.installedVersionCode ?: 0L,
                isInstalled = appItem?.isInstalled ?: false,
            ),
        )
    }
    LaunchedEffect(packageName) {
        liveInfo = withContext(Dispatchers.IO) { AppDiscovery.queryPackage(context, packageName) }
    }
    val appIcon by produceState(
        initialValue = AppDiscovery.getCachedIcon(packageName),
        packageName,
    ) {
        if (value == null) {
            value = withContext(Dispatchers.IO) { AppDiscovery.loadAppIcon(context, packageName) }
        }
    }
    val appName = appItem?.appName ?: liveInfo.appLabel.ifBlank { packageName }
    val performBack: () -> Unit = onBack

    val initialCached = remember(packageName) { viewModel.getCachedPatches(packageName) }
    var result by remember { mutableStateOf<Result<List<BundlePatches>>?>(initialCached) }
    val initialMap = remember(initialCached) {
        initialCached?.getOrNull()?.flatMap { group ->
            group.patches.map { (patch, on) ->
                patchPreferenceKey(group.bundle.id, patch.name) to on
            }
        }?.toMap().orEmpty()
    }
    val enabled = remember { mutableStateOf(initialMap) }
    var reload by remember { mutableIntStateOf(0) }
    var menu by remember { mutableStateOf(false) }
    var sortMenuExpanded by remember { mutableStateOf(false) }
    val appSettings = remember(context) { io.github.a092devs.nexfusion.updates.AppSettings(context) }
    var patchSortOrder by remember {
        mutableStateOf(
            PatchSortOrder.entries.firstOrNull { it.name == appSettings.patchSortOrder }
                ?: PatchSortOrder.NAME_ASC,
        )
    }
    val selectSortOrder: (PatchSortOrder) -> Unit = { order ->
        patchSortOrder = order
        appSettings.patchSortOrder = order.name
    }
    var patchSearchQuery by remember { mutableStateOf("") }
    val loadedBundleResources = remember(packageName) {
        mutableStateMapOf<String, BundleManifest.BundleResources?>()
    }

    val allMatchingBundles = state.bundles.filter { it.enabled && packageName in it.apps }
    val allTargets = allMatchingBundles.flatMap { it.targets[packageName].orEmpty() }
    val compatibility = remember(liveInfo.versionName, allTargets) {
        CompatibilityEngine.resolve(liveInfo.versionName, allTargets)
    }
    val recommendedVersion = remember(allTargets) {
        CompatibilityEngine.recommendedVersion(allTargets)
    }

    LaunchedEffect(packageName, state.isActive, state.bundles, reload) {
        val loaded = viewModel.patches(packageName)
        val newMap = buildMap {
            loaded.getOrNull()?.forEach { group ->
                group.patches.forEach { (patch, on) ->
                    put(patchPreferenceKey(group.bundle.id, patch.name), on)
                }
            }
        }
        enabled.value = newMap
        result = loaded
        val currentGroups = loaded.getOrNull().orEmpty()
        if (currentGroups.isNotEmpty()) {
            withContext(Dispatchers.IO) {
                for (group in currentGroups) {
                    if (!loadedBundleResources.containsKey(group.bundle.id)) {
                        val apk = File(context.filesDir, "bundles/${group.bundle.fileName}")
                        val res = BundleManifest.getCachedResources(apk) ?: BundleManifest.loadResources(context, apk)
                        withContext(Dispatchers.Main) {
                            loadedBundleResources[group.bundle.id] = res
                        }
                    }
                }
            }
        }
    }

    val isMiuix = isMiuixStyle
    val isLiquidGlass = io.github.a092devs.nexfusion.ui.theme.isLiquidGlassStyle
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val isAmoled = state.currentTheme == io.github.a092devs.nexfusion.updates.AppSettings.THEME_AMOLED
    val icons = appIcons()
    val isExcluded = state.ignoredPackages.contains(packageName)
    val patchMenuItems: List<ThemedMenuItem> = listOf(
        ThemedMenuItem(
            label = stringResource(R.string.action_enable_all),
            onClick = {
                val currentGroups = result?.getOrNull().orEmpty()
                viewModel.setAllPatches(packageName, currentGroups, state = true)
                val newMap = enabled.value.toMutableMap()
                for (group in currentGroups) {
                    for ((patch, _) in group.patches) {
                        newMap[patchPreferenceKey(group.bundle.id, patch.name)] = true
                    }
                }
                enabled.value = newMap
                reload++
            },
        ),
        ThemedMenuItem(
            label = stringResource(R.string.action_disable_all),
            onClick = {
                val currentGroups = result?.getOrNull().orEmpty()
                viewModel.setAllPatches(packageName, currentGroups, state = false)
                val newMap = enabled.value.toMutableMap()
                for (group in currentGroups) {
                    for ((patch, _) in group.patches) {
                        newMap[patchPreferenceKey(group.bundle.id, patch.name)] = false
                    }
                }
                enabled.value = newMap
                reload++
            },
        ),
        ThemedMenuItem(
            label = stringResource(if (isExcluded) R.string.action_include_patching else R.string.action_exclude_patching),
            onClick = {
                viewModel.setAppIgnored(packageName, !isExcluded)
            },
        ),
        ThemedMenuItem(
            label = stringResource(R.string.action_restore_defaults),
            onClick = {
                val currentGroups = result?.getOrNull().orEmpty()
                viewModel.setAllPatches(packageName, currentGroups, state = null)
                val newMap = enabled.value.toMutableMap()
                for (group in currentGroups) {
                    for ((patch, _) in group.patches) {
                        newMap[patchPreferenceKey(group.bundle.id, patch.name)] = patch.use
                    }
                }
                enabled.value = newMap
                reload++
            },
        ),
    )

    val contentBody: @Composable (PaddingValues) -> Unit = { padding ->
        val loaded = result
        when {
            loaded == null -> Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(modifier = Modifier.size(DesignTokens.iconSizeMd))
            }

            loaded.isFailure -> Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(DesignTokens.spaceXxl),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(
                    Icons.Rounded.Warning,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(DesignTokens.iconSizeXl),
                )
                Spacer(Modifier.height(DesignTokens.spaceMd))
                Text(
                    stringResource(R.string.patches_load_failed, loaded.exceptionOrNull()?.message.orEmpty()),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(16.dp))
                ThemedOutlinedButton(
                    label = stringResource(R.string.action_retry),
                    onClick = { reload++ },
                )
            }

            else -> {
                val groups = loaded.getOrThrow()
                LazyColumn(contentPadding = PaddingValues(top = padding.calculateTopPadding(), bottom = 24.dp)) {
                    // Excluded Status Banner
                    if (isExcluded) {
                        item {
                            ThemedCard(
                                containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.5f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 6.dp),
                            ) {
                                Column(Modifier.padding(16.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.weight(1f, fill = false),
                                        ) {
                                            Icon(
                                                Icons.Rounded.Block,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.error,
                                            )
                                            Spacer(Modifier.width(8.dp))
                                            Text(
                                                text = stringResource(R.string.patching_disabled_title),
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onErrorContainer,
                                            )
                                        }
                                        ThemedFilledButton(
                                            label = stringResource(R.string.action_enable),
                                            onClick = { viewModel.setAppIgnored(packageName, false) },
                                        )
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = stringResource(R.string.patching_disabled_text),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                    )
                                }
                            }
                        }
                    }

                    // App Summary Card
                    item {
                        ThemedCard(
                            containerColor = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                        ) {
                            Column(Modifier.padding(16.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    val currentIcon = appIcon
                                    if (currentIcon != null) {
                                        Image(
                                            bitmap = currentIcon,
                                            contentDescription = null,
                                            modifier = Modifier
                                                .size(52.dp)
                                                .clip(RoundedCornerShape(12.dp)),
                                        )
                                    } else {
                                        Box(
                                            modifier = Modifier
                                                .size(52.dp)
                                                .background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(12.dp)),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Text(
                                                text = appName.take(1).uppercase(),
                                                style = MaterialTheme.typography.titleLarge,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            )
                                        }
                                    }

                                    Spacer(Modifier.width(16.dp))

                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            appName,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                        )
                                        Text(
                                            if (liveInfo.isInstalled) {
                                                stringResource(R.string.installed_version, liveInfo.versionName.orEmpty())
                                            } else {
                                                stringResource(R.string.app_not_installed_short)
                                            },
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        if (recommendedVersion != null) {
                                            Text(
                                                stringResource(R.string.recommended_version, recommendedVersion),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                fontWeight = FontWeight.Medium,
                                            )
                                        } else if (allTargets.isEmpty() && allMatchingBundles.isNotEmpty()) {
                                            Text(
                                                stringResource(R.string.recommended_any_version),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.secondary,
                                            )
                                        } else if (allMatchingBundles.isEmpty()) {
                                            Text(
                                                stringResource(R.string.no_recommendation_no_bundle),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.outline,
                                            )
                                        } else {
                                            Text(
                                                stringResource(R.string.no_recommendation_experimental),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.outline,
                                            )
                                        }

                                        if (allMatchingBundles.isNotEmpty()) {
                                            Text(
                                                stringResource(
                                                    R.string.app_patch_source,
                                                    allMatchingBundles.joinToString { b -> "${b.name} (${b.author.ifBlank { "NexFusion" }})" },
                                                ),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.padding(top = 2.dp),
                                            )
                                        }
                                    }
                                }

                                Spacer(Modifier.height(DesignTokens.spaceMd))

                                CompatibilityChip(compatibility)

                                val explanation = when (compatibility) {
                                    is CompatibilityStatus.Compatible -> if (compatibility.isExperimental) {
                                        stringResource(R.string.compat_explanation_experimental)
                                    } else {
                                        stringResource(R.string.compat_explanation_stable)
                                    }
                                    is CompatibilityStatus.CompatibleUntested -> {
                                        stringResource(
                                            R.string.compat_explanation_newer,
                                            compatibility.highestVerified ?: stringResource(R.string.none_value),
                                        )
                                    }
                                    is CompatibilityStatus.Incompatible -> compatibility.reason
                                    is CompatibilityStatus.Dynamic -> stringResource(R.string.compat_explanation_dynamic)
                                    is CompatibilityStatus.NotInstalled -> stringResource(R.string.compat_explanation_not_installed)
                                    is CompatibilityStatus.MissingBundle -> stringResource(R.string.compat_explanation_missing_bundle)
                                    is CompatibilityStatus.Unknown -> compatibility.reason
                                }
                                Text(
                                    text = explanation,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(top = 8.dp),
                                )
                            }
                        }
                    }

                    // Scope Alert Card if installed but not in scope
                    if (liveInfo.isInstalled && packageName in state.missingScope) {
                        item {
                            ActionCard(
                                icon = Icons.Rounded.Warning,
                                title = stringResource(R.string.scope_missing_title),
                                text = stringResource(R.string.scope_missing_app_text),
                                primary = stringResource(R.string.action_request) to {
                                    viewModel.requestMissingScope(listOf(packageName))
                                },
                                containerColor = MaterialTheme.colorScheme.errorContainer,
                            )
                        }
                    }

                    // Search input within patches
                    item(key = "patch_search") {
                        ThemedSearchField(
                            value = patchSearchQuery,
                            onValueChange = { patchSearchQuery = it },
                            placeholder = stringResource(R.string.search_patches_hint),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = DesignTokens.contentPaddingHorizontal, vertical = DesignTokens.spaceXs),
                        )
                    }

                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(
                                    start = if (isMiuix) 32.dp else DesignTokens.contentPaddingHorizontal,
                                    end = DesignTokens.contentPaddingHorizontal,
                                    top = DesignTokens.spaceSm,
                                    bottom = DesignTokens.spaceSm,
                                ),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.force_stop_to_apply_summary),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                ThemedOutlinedButton(
                                    label = stringResource(R.string.action_force_stop),
                                    onClick = { viewModel.forceStopApp(packageName) },
                                    leadingIcon = Icons.Outlined.StopCircle,
                                    modifier = Modifier.weight(1f),
                                )
                                ThemedFilledButton(
                                    label = stringResource(R.string.action_launch),
                                    onClick = { viewModel.launchApp(packageName) },
                                    icon = Icons.AutoMirrored.Rounded.OpenInNew,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }

                    // Patch Groups
                    var totalVisiblePatches = 0
                    for (group in groups) {
                        val bundleRes = loadedBundleResources[group.bundle.id]
                            ?: BundleManifest.getCachedResources(File(context.filesDir, "bundles/${group.bundle.fileName}"))
                        val localizedPatches = group.patches.map { (patch, on) ->
                            val (locName, locDesc) = BundleManifest.resolvePatchStrings(bundleRes, patch.name, patch.description)
                            Triple(patch, locName, locDesc)
                        }
                        val filteredPatches = localizedPatches.filter { (patch, locName, locDesc) ->
                            if (patchSearchQuery.isBlank()) true else {
                                val q = patchSearchQuery.trim().lowercase()
                                patch.name.lowercase().contains(q) ||
                                    patch.description.lowercase().contains(q) ||
                                    locName.lowercase().contains(q) ||
                                    locDesc.lowercase().contains(q)
                            }
                        }.let { list ->
                            when (patchSortOrder) {
                                PatchSortOrder.ENABLED_FIRST -> list.sortedWith { a, b ->
                                    val aOn = enabled.value[patchPreferenceKey(group.bundle.id, a.first.name)] ?: a.first.use
                                    val bOn = enabled.value[patchPreferenceKey(group.bundle.id, b.first.name)] ?: b.first.use
                                    bOn.compareTo(aOn).takeIf { it != 0 } ?: a.second.lowercase().compareTo(b.second.lowercase())
                                }
                                PatchSortOrder.DISABLED_FIRST -> list.sortedWith { a, b ->
                                    val aOn = enabled.value[patchPreferenceKey(group.bundle.id, a.first.name)] ?: a.first.use
                                    val bOn = enabled.value[patchPreferenceKey(group.bundle.id, b.first.name)] ?: b.first.use
                                    aOn.compareTo(bOn).takeIf { it != 0 } ?: a.second.lowercase().compareTo(b.second.lowercase())
                                }
                                PatchSortOrder.NAME_ASC -> list.sortedBy { it.second.lowercase() }
                                PatchSortOrder.NAME_DESC -> list.sortedByDescending { it.second.lowercase() }
                            }
                        }

                        totalVisiblePatches += filteredPatches.size
                        if (filteredPatches.isNotEmpty()) {
                            item(key = group.bundle.id) {
                                val title = if (group.sourceName != null) {
                                    "${group.bundle.name} v${group.bundle.version} \u2022 ${group.sourceName}"
                                } else {
                                    "${group.bundle.name} v${group.bundle.version}"
                                }
                                SectionTitle(title)
                            }

                            if (isMiuix) {
                                item(key = "${group.bundle.id}_card") {
                                    ThemedCard(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = DesignTokens.contentPaddingHorizontal, vertical = DesignTokens.spaceXs),
                                    ) {
                                        filteredPatches.forEachIndexed { idx, (patch, locName, locDesc) ->
                                            val prefKey = patchPreferenceKey(group.bundle.id, patch.name)
                                            androidx.compose.runtime.key(prefKey) {
                                                val checked = enabled.value[prefKey] ?: patch.use
                                                val isDuplicate = patch.name in group.duplicateNames
                                                val descriptionText = locDesc.takeIf { it.isNotEmpty() }
                                                val supportingText = if (isDuplicate) {
                                                    listOfNotNull(descriptionText, "\u26A0\uFE0F Duplicate: also provided by another active bundle. Handled deterministically by patch engine.").joinToString(" \u2022 ")
                                                } else {
                                                    descriptionText
                                                }

                                                if (isLiquidGlass) {
                                                    if (idx > 0) {
                                                        io.github.a092devs.nexfusion.ui.liquid.LiquidGlassDivider(isDark)
                                                    }
                                                    io.github.a092devs.nexfusion.ui.liquid.LiquidGlassSwitchRow(
                                                        title = locName,
                                                        summary = supportingText,
                                                        checked = checked,
                                                        isDark = isDark,
                                                        onCheckedChange = { value ->
                                                            if (!isExcluded) {
                                                                enabled.value = enabled.value + (prefKey to value)
                                                                viewModel.setPatchEnabled(packageName, group.bundle, patch, value)
                                                            }
                                                        },
                                                    )
                                                } else {
                                                    SwitchPreference(
                                                        title = locName,
                                                        summary = supportingText,
                                                        checked = checked,
                                                        onCheckedChange = { value ->
                                                            enabled.value = enabled.value + (prefKey to value)
                                                            viewModel.setPatchEnabled(packageName, group.bundle, patch, value)
                                                        },
                                                        enabled = !isExcluded,
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            } else {
                                item(key = "${group.bundle.id}_m3_card") {
                                    ExpressiveSettingsGroup {
                                        filteredPatches.forEachIndexed { idx, (patch, locName, locDesc) ->
                                            if (idx > 0) {
                                                ExpressiveSettingsDivider()
                                            }
                                            val key = patchPreferenceKey(group.bundle.id, patch.name)
                                            androidx.compose.runtime.key(key) {
                                                val checked = enabled.value[key] ?: patch.use
                                                fun toggle(value: Boolean) {
                                                    if (!isExcluded) {
                                                        enabled.value = enabled.value + (key to value)
                                                        viewModel.setPatchEnabled(packageName, group.bundle, patch, value)
                                                    }
                                                }
                                                val isDuplicate = patch.name in group.duplicateNames
                                                val descriptionText = locDesc.takeIf { it.isNotEmpty() }
                                                val supportingText = if (isDuplicate) {
                                                    listOfNotNull(descriptionText, "\u26A0\uFE0F Duplicate: also provided by another active bundle. Handled deterministically by patch engine.").joinToString(" \u2022 ")
                                                } else {
                                                    descriptionText
                                                }

                                                ListItem(
                                                    headlineContent = {
                                                        Text(
                                                            locName,
                                                            fontWeight = FontWeight.Medium,
                                                        )
                                                    },
                                                    supportingContent = supportingText?.let { { Text(it) } },
                                                    trailingContent = {
                                                        ThemedSwitch(
                                                            checked = checked,
                                                            onCheckedChange = ::toggle,
                                                            enabled = !isExcluded,
                                                        )
                                                    },
                                                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                                                    modifier = if (isExcluded) Modifier else Modifier.clickable { toggle(!checked) },
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    if (totalVisiblePatches == 0) {
                        item(key = "empty_patches_state") {
                            if (groups.isEmpty() || groups.all { it.patches.isEmpty() }) {
                                ActionCard(
                                    title = stringResource(R.string.no_patches_for_app_title),
                                    text = stringResource(R.string.no_patches_for_app_text),
                                )
                            } else {
                                ActionCard(
                                    title = stringResource(R.string.no_matching_patches_title),
                                    text = stringResource(R.string.no_matching_patches_text),
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (isMiuix) {
        val topActions: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit = {
            Box {
                ThemedIconButton(onClick = { sortMenuExpanded = true }) {
                    Icon(
                        sortIconVector,
                        contentDescription = stringResource(R.string.action_sort_patches),
                        tint = if (patchSortOrder != PatchSortOrder.NAME_ASC) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                    )
                }
                ThemedMenu(
                    expanded = sortMenuExpanded,
                    onDismissRequest = { sortMenuExpanded = false },
                    items = listOf(
                        ThemedMenuItem(stringResource(R.string.sort_name_asc), selected = patchSortOrder == PatchSortOrder.NAME_ASC) { selectSortOrder(PatchSortOrder.NAME_ASC) },
                        ThemedMenuItem(stringResource(R.string.sort_name_desc), selected = patchSortOrder == PatchSortOrder.NAME_DESC) { selectSortOrder(PatchSortOrder.NAME_DESC) },
                        ThemedMenuItem(stringResource(R.string.sort_enabled_first), selected = patchSortOrder == PatchSortOrder.ENABLED_FIRST) { selectSortOrder(PatchSortOrder.ENABLED_FIRST) },
                        ThemedMenuItem(stringResource(R.string.sort_disabled_first), selected = patchSortOrder == PatchSortOrder.DISABLED_FIRST) { selectSortOrder(PatchSortOrder.DISABLED_FIRST) },
                    ),
                )
            }
            if (liveInfo.isInstalled) {
                ThemedIconButton(onClick = {
                    context.startActivity(
                        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName"))
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    )
                }) {
                    Icon(
                        icons.info,
                        contentDescription = stringResource(R.string.action_app_info),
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
                    items = patchMenuItems,
                )
            }
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(if (isLiquidGlass) Color.Transparent else MaterialTheme.colorScheme.background),
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
            ) {
                if (isLiquidGlass) {
                    io.github.a092devs.nexfusion.ui.liquid.LiquidGlassTopBar(
                        title = appName,
                        subtitle = packageName,
                        isDark = isDark,
                        navigationIcon = {
                            ThemedIconButton(onClick = performBack) {
                                Icon(
                                    icons.back,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        },
                        actions = topActions,
                    )
                } else {
                    MiuixAlignedTopAppBar(
                        title = appName,
                        subtitle = packageName,
                        color = MaterialTheme.colorScheme.background,
                        navigationIcon = {
                            ThemedIconButton(onClick = performBack) {
                                Icon(icons.back, contentDescription = null)
                            }
                        },
                        actions = topActions,
                    )
                }
                contentBody(PaddingValues(0.dp))
            }
        }
    } else {
        Scaffold(
            modifier = Modifier
                .nestedScroll(scrollBehavior.nestedScrollConnection),
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text(appName)
                            Text(
                                packageName,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background,
                        scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                    ),
                    navigationIcon = {
                        ThemedIconButton(onClick = performBack) {
                            Icon(icons.back, contentDescription = null)
                        }
                    },
                    actions = {
                        Box {
                            ThemedIconButton(onClick = { sortMenuExpanded = true }) {
                                Icon(
                                    sortIconVector,
                                    contentDescription = stringResource(R.string.action_sort_patches),
                                tint = if (patchSortOrder != PatchSortOrder.NAME_ASC) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
                                )
                            }
                            ThemedMenu(
                                expanded = sortMenuExpanded,
                                onDismissRequest = { sortMenuExpanded = false },
                                items = listOf(
                                    ThemedMenuItem(stringResource(R.string.sort_name_asc), selected = patchSortOrder == PatchSortOrder.NAME_ASC) { selectSortOrder(PatchSortOrder.NAME_ASC) },
                                    ThemedMenuItem(stringResource(R.string.sort_name_desc), selected = patchSortOrder == PatchSortOrder.NAME_DESC) { selectSortOrder(PatchSortOrder.NAME_DESC) },
                                    ThemedMenuItem(stringResource(R.string.sort_enabled_first), selected = patchSortOrder == PatchSortOrder.ENABLED_FIRST) { selectSortOrder(PatchSortOrder.ENABLED_FIRST) },
                                    ThemedMenuItem(stringResource(R.string.sort_disabled_first), selected = patchSortOrder == PatchSortOrder.DISABLED_FIRST) { selectSortOrder(PatchSortOrder.DISABLED_FIRST) },
                                ),
                            )
                        }
                        if (liveInfo.isInstalled) {
                            ThemedIconButton(onClick = {
                                context.startActivity(
                                    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName"))
                                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                )
                            }) {
                                Icon(
                                    icons.info,
                                    contentDescription = stringResource(R.string.action_app_info),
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
                                items = patchMenuItems,
                            )
                        }
                    },
                    scrollBehavior = scrollBehavior,
                )
            },
        ) { padding ->
            contentBody(padding)
        }
    }
}

private val sortIconVector: ImageVector by lazy {
    ImageVector.Builder(
        name = "SortLinesArrow",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).apply {
        path(
            stroke = SolidColor(androidx.compose.ui.graphics.Color.Black),
            strokeLineWidth = 2f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
        ) {
            // Three descending bars on the left
            moveTo(3f, 7f)
            lineTo(13f, 7f)
            moveTo(3f, 12f)
            lineTo(10f, 12f)
            moveTo(3f, 17f)
            lineTo(7f, 17f)
            // Downward arrow on the right
            moveTo(17f, 6f)
            lineTo(17f, 18f)
            moveTo(13.5f, 14.5f)
            lineTo(17f, 18f)
            lineTo(20.5f, 14.5f)
        }
    }.build()
}

private enum class PatchSortOrder {
    NAME_ASC,
    NAME_DESC,
    ENABLED_FIRST,
    DISABLED_FIRST,
}
