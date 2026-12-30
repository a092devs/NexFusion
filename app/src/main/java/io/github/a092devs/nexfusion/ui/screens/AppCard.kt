package io.github.a092devs.nexfusion.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.outlined.StopCircle
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.a092devs.nexfusion.core.R
import io.github.a092devs.nexfusion.core.compatibility.CompatibilityStatus
import io.github.a092devs.nexfusion.core.compatibility.VersionComparator
import io.github.a092devs.nexfusion.core.discovery.AppDiscovery
import io.github.a092devs.nexfusion.core.discovery.AppItemState
import io.github.a092devs.nexfusion.ui.designsystem.adaptiveClickable
import io.github.a092devs.nexfusion.ui.theme.isLiquidGlassStyle
import io.github.a092devs.nexfusion.ui.theme.isMiuixStyle
import io.github.a092devs.nexfusion.ui.theme.nexFusionCardBorder
import io.github.a092devs.nexfusion.ui.theme.nexFusionCardShape
import top.yukonga.miuix.kmp.basic.Card as MiuixCard


/**
 * Modern Material 3 & Miuix application card.
 *
 * Displays live installed package status, verified compatibility badge,
 * recommended version, and module scope alerts without decorative clutter.
 */
@Composable
fun AppCard(
    app: AppItemState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    matchedPatches: List<String> = emptyList(),
    showPackageName: Boolean = true,
    compact: Boolean = false,
    onLaunch: (() -> Unit)? = null,
    onForceStop: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val icon by produceState(
        initialValue = if (app.isInstalled) AppDiscovery.getCachedIcon(app.packageName) else null,
        app.packageName,
        app.isInstalled,
    ) {
        if (app.isInstalled && value == null) {
            value = withContext(Dispatchers.IO) {
                AppDiscovery.loadAppIcon(context, app.packageName)
            }
        } else if (!app.isInstalled && value != null) {
            value = null
        }
    }

    val isMiuix = isMiuixStyle
    val baseContainer = if (app.isInstalled) {
        MaterialTheme.colorScheme.surfaceContainer
    } else {
        MaterialTheme.colorScheme.surfaceContainerLowest
    }
    val containerColor = if (isMiuix) baseContainer.copy(alpha = 0.82f) else baseContainer

    if (isMiuix) {
        ThemedCard(
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            onClick = onClick,
        ) {
            AppCardDetails(
                app = app,
                icon = icon,
                matchedPatches = matchedPatches,
                showPackageName = showPackageName,
                compact = compact,
                onLaunch = onLaunch,
                onForceStop = onForceStop,
            )
        }
    } else {
        Card(
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp)
                .adaptiveClickable(onClick = onClick, shape = nexFusionCardShape()),
            colors = CardDefaults.cardColors(containerColor = containerColor),
            shape = nexFusionCardShape(),
            border = nexFusionCardBorder(),
        ) {
            AppCardDetails(
                app = app,
                icon = icon,
                matchedPatches = matchedPatches,
                showPackageName = showPackageName,
                compact = compact,
                onLaunch = onLaunch,
                onForceStop = onForceStop,
            )
        }
    }
}

@Composable
private fun AppCardDetails(
    app: AppItemState,
    icon: ImageBitmap?,
    matchedPatches: List<String> = emptyList(),
    showPackageName: Boolean = true,
    compact: Boolean = false,
    onLaunch: (() -> Unit)? = null,
    onForceStop: (() -> Unit)? = null,
) {
    Column(modifier = Modifier.padding(if (compact) 10.dp else 14.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            AppIconBadge(icon = icon, brandColor = app.appIconColor, appName = app.appName)

            Spacer(Modifier.width(if (compact) 12.dp else 16.dp))

            val adaptive = io.github.a092devs.nexfusion.ui.layout.LocalAdaptiveLayout.current
            val isLandscapeGrid = adaptive.isLandscape && compact
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = if (isLandscapeGrid) Alignment.CenterHorizontally else Alignment.Start,
            ) {
                if (!isLandscapeGrid) {
                    Text(
                        text = app.appName,
                        style = if (compact) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (showPackageName && !compact) {
                    Text(
                        text = app.packageName,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Spacer(Modifier.size(4.dp))

                val isCompatible = app.compatibility is CompatibilityStatus.Compatible
                val shouldShowRec = app.recommendedVersion != null && (
                    !app.isInstalled || (!isCompatible && app.installedVersionName != null && VersionComparator.compare(app.installedVersionName, app.recommendedVersion) != 0)
                )

                if (!isLandscapeGrid) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        val installedText = if (app.isInstalled) {
                            when {
                                app.installedVersionName != null -> "v${app.installedVersionName}"
                                app.isDualApp -> stringResource(R.string.badge_dual_app)
                                else -> "v?"
                            }
                        } else {
                            stringResource(R.string.status_not_installed)
                        }
                        Text(
                            text = installedText,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (app.isInstalled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outline,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = if (shouldShowRec) Modifier.weight(1f, fill = false) else Modifier,
                        )

                        if (shouldShowRec) {
                            Text(
                                text = "• Rec: v${app.recommendedVersion}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.Normal,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false),
                            )
                        }
                    }
                } else {
                    // Omit app name label cleanly in landscape grid cells when narrow so no "..." ever appears.
                    Text(
                        text = app.appName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Clip,
                    )
                }
            }

            if (app.isInstalled && !app.isExcluded && app.inScope && onLaunch != null && onForceStop != null) {
                val useMiuixTokens = isMiuixStyle && !isLiquidGlassStyle
                val stopBg = if (useMiuixTokens) {
                    top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme.onSurfaceContainer.copy(alpha = 0.11f)
                } else {
                    MaterialTheme.colorScheme.secondaryContainer
                }
                val stopTint = if (useMiuixTokens) {
                    top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme.onSurfaceContainer
                } else {
                    MaterialTheme.colorScheme.onSecondaryContainer
                }
                val launchBg = if (useMiuixTokens) {
                    top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.primaryContainer
                }
                val launchTint = if (useMiuixTokens) {
                    top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onPrimaryContainer
                }

                Spacer(Modifier.width(8.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .widthIn(min = 48.dp)
                            .heightIn(min = 36.dp)
                            .clip(RoundedCornerShape(50))
                            .background(stopBg)
                            .adaptiveClickable(onClick = onForceStop, shape = RoundedCornerShape(50), enableScale = true, pressedScale = 0.94f)
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.StopCircle,
                            contentDescription = stringResource(R.string.action_force_stop),
                            tint = stopTint,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Box(
                        modifier = Modifier
                            .widthIn(min = 48.dp)
                            .heightIn(min = 36.dp)
                            .clip(RoundedCornerShape(50))
                            .background(launchBg)
                            .adaptiveClickable(onClick = onLaunch, shape = RoundedCornerShape(50), enableScale = true, pressedScale = 0.94f)
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                            contentDescription = stringResource(R.string.action_launch),
                            tint = launchTint,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }

        // Evidence-based Badges row; FlowRow so badge sets wrap instead of overflowing on
        // narrow windows or scaled-text densities.
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 10.dp),
        ) {
            if (app.isExcluded) {
                StatusChip(
                    label = stringResource(R.string.filter_excluded),
                    icon = Icons.Rounded.Block,
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                CompatibilityChip(app.compatibility)
            }

            if (app.isDualApp) {
                StatusChip(
                    label = if (app.dualProfileCount > 1) {
                        stringResource(R.string.badge_dual_app_count, app.dualProfileCount)
                    } else {
                        stringResource(R.string.badge_dual_app)
                    },
                    icon = Icons.Rounded.Layers,
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                )
            }

            if (app.hasConflicts) {
                StatusChip(
                    label = stringResource(R.string.badge_dual_bundle),
                    icon = Icons.Rounded.WarningAmber,
                    containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                    contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                )
            }

            app.sourceNames.take(2).forEach { srcName ->
                StatusChip(
                    label = srcName,
                    icon = null,
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            if (app.isInstalled && !app.inScope) {
                StatusChip(
                    label = stringResource(R.string.badge_not_in_scope),
                    icon = Icons.Rounded.WarningAmber,
                    containerColor = MaterialTheme.colorScheme.errorContainer,
                    contentColor = MaterialTheme.colorScheme.onErrorContainer,
                )
            }
        }

        val isUpdatedPastRecommended = app.isInstalled &&
            !app.isExcluded &&
            app.compatibility is CompatibilityStatus.CompatibleUntested &&
            app.recommendedVersion != null &&
            app.installedVersionName != null &&
            VersionComparator.compare(app.installedVersionName, app.recommendedVersion) > 0

        if (isUpdatedPastRecommended) {
            val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
            val warnColor = if (isDark) Color(0xFFFCD34D) else Color(0xFF92400E)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier.padding(top = 8.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.WarningAmber,
                    contentDescription = null,
                    tint = warnColor,
                    modifier = Modifier.size(14.dp),
                )
                Text(
                    text = stringResource(R.string.app_updated_warning, app.recommendedVersion!!),
                    style = MaterialTheme.typography.labelSmall,
                    color = warnColor,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        if (matchedPatches.isNotEmpty()) {
            val preview = if (matchedPatches.size > 2) {
                stringResource(
                    R.string.matched_patches_more,
                    matchedPatches.take(2).joinToString(", "),
                    matchedPatches.size - 2,
                )
            } else {
                stringResource(
                    R.string.matched_patches_preview,
                    matchedPatches.joinToString(", "),
                )
            }
            Text(
                text = preview,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 6.dp),
            )
        }
    }
}


@Composable
private fun AppIconBadge(
    icon: ImageBitmap?,
    brandColor: Int?,
    appName: String,
) {
    if (icon != null) {
        Image(
            bitmap = icon,
            contentDescription = null,
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(12.dp)),
        )
    } else {
        val bg = brandColor?.let { Color(it or (0xFF shl 24)) } ?: MaterialTheme.colorScheme.primaryContainer
        val fg = if (brandColor != null) Color.White else MaterialTheme.colorScheme.onPrimaryContainer
        Box(
            modifier = Modifier
                .size(48.dp)
                .background(bg, RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = appName.take(1).uppercase(),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = fg,
            )
        }
    }
}

@Composable
fun CompatibilityChip(status: CompatibilityStatus) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    when (status) {
        is CompatibilityStatus.Compatible -> StatusChip(
            label = if (status.isExperimental) {
                stringResource(R.string.status_compatible_experimental)
            } else {
                stringResource(R.string.status_compatible)
            },
            icon = if (status.isExperimental) Icons.Rounded.Science else Icons.Rounded.CheckCircle,
            containerColor = if (isDark) Color(0xFF10B981).copy(alpha = 0.22f) else Color(0xFF10B981).copy(alpha = 0.12f),
            contentColor = if (isDark) Color(0xFF34D399) else Color(0xFF065F46),
        )

        is CompatibilityStatus.Dynamic -> StatusChip(
            label = stringResource(R.string.status_dynamic),
            icon = Icons.Rounded.AutoAwesome,
            containerColor = if (isDark) Color(0xFF0284C7).copy(alpha = 0.22f) else Color(0xFF0284C7).copy(alpha = 0.12f),
            contentColor = if (isDark) Color(0xFF38BDF8) else Color(0xFF075985),
        )

        is CompatibilityStatus.CompatibleUntested -> StatusChip(
            label = stringResource(R.string.status_untested),
            icon = Icons.AutoMirrored.Rounded.HelpOutline,
            containerColor = if (isDark) Color(0xFFF59E0B).copy(alpha = 0.22f) else Color(0xFFF59E0B).copy(alpha = 0.14f),
            contentColor = if (isDark) Color(0xFFFCD34D) else Color(0xFF92400E),
        )

        is CompatibilityStatus.Incompatible -> StatusChip(
            label = stringResource(R.string.status_incompatible),
            icon = Icons.Rounded.ErrorOutline,
            containerColor = MaterialTheme.colorScheme.errorContainer,
            contentColor = MaterialTheme.colorScheme.onErrorContainer,
        )

        is CompatibilityStatus.MissingBundle -> StatusChip(
            label = stringResource(R.string.status_missing_bundle),
            icon = Icons.Rounded.WarningAmber,
            containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        is CompatibilityStatus.NotInstalled -> StatusChip(
            label = stringResource(R.string.status_not_installed),
            icon = null,
            containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        is CompatibilityStatus.Unknown -> StatusChip(
            label = status.reason,
            icon = Icons.AutoMirrored.Rounded.HelpOutline,
            containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
fun StatusChip(
    label: String,
    icon: ImageVector?,
    containerColor: Color,
    contentColor: Color,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier
            .background(containerColor, RoundedCornerShape(8.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp),
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(13.dp),
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Medium,
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
