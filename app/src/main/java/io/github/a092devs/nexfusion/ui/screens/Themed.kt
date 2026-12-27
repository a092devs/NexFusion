package io.github.a092devs.nexfusion.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SystemUpdateAlt
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.a092devs.nexfusion.core.R
import io.github.a092devs.nexfusion.ui.theme.isMiuixStyle
import io.github.a092devs.nexfusion.ui.theme.nexFusionCardBorder
import io.github.a092devs.nexfusion.ui.theme.nexFusionCardShape
import top.yukonga.miuix.kmp.basic.Button as MiuixButton
import top.yukonga.miuix.kmp.basic.Card as MiuixCard
import top.yukonga.miuix.kmp.basic.Checkbox as MiuixCheckbox
import top.yukonga.miuix.kmp.basic.DropdownImpl
import top.yukonga.miuix.kmp.basic.IconButton as MiuixIconButton
import top.yukonga.miuix.kmp.basic.ListPopupColumn
import top.yukonga.miuix.kmp.basic.RadioButton as MiuixRadioButton
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Switch as MiuixSwitch
import top.yukonga.miuix.kmp.basic.TextButton as MiuixTextButton
import top.yukonga.miuix.kmp.basic.TextField as MiuixTextField
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Add as MiuixAddIcon
import top.yukonga.miuix.kmp.icon.extended.Back as MiuixBackIcon
import top.yukonga.miuix.kmp.icon.extended.Clear as MiuixClearIcon
import top.yukonga.miuix.kmp.icon.extended.Delete as MiuixDeleteIcon
import top.yukonga.miuix.kmp.icon.extended.Download as MiuixDownloadIcon
import top.yukonga.miuix.kmp.icon.extended.File as MiuixFileIcon
import top.yukonga.miuix.kmp.icon.extended.Info as MiuixInfoIcon
import top.yukonga.miuix.kmp.icon.extended.Lock as MiuixLockIcon
import top.yukonga.miuix.kmp.icon.extended.More as MiuixMoreIcon
import top.yukonga.miuix.kmp.icon.extended.Ok as MiuixOkIcon
import top.yukonga.miuix.kmp.icon.extended.Refresh as MiuixRefreshIcon
import top.yukonga.miuix.kmp.icon.extended.Search as MiuixSearchIcon
import top.yukonga.miuix.kmp.icon.extended.Update as MiuixUpdateIcon
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.window.WindowDialog
import top.yukonga.miuix.kmp.window.WindowListPopup
import kotlin.math.roundToInt

/**
 * One deliberate, theme-specific icon set per design system: the official Miuix icons while the
 * Miuix theme is active, Material icons with Material 3. The official Miuix set has no glyph for a
 * few states (e.g. a warning triangle); those keep the Material glyph in both themes.
 */
data class AppIcons(
    val search: ImageVector,
    val clear: ImageVector,
    val add: ImageVector,
    val delete: ImageVector,
    val refresh: ImageVector,
    val more: ImageVector,
    val back: ImageVector,
    val install: ImageVector,
    val update: ImageVector,
    val info: ImageVector,
    val check: ImageVector,
    val bundle: ImageVector,
    val security: ImageVector,
    val warning: ImageVector = Icons.Rounded.Warning,
)

@Composable
fun appIcons(): AppIcons {
    val isMiuix = isMiuixStyle
    return remember(isMiuix) {
        if (isMiuix) {
            AppIcons(
                search = Icons.Rounded.Search,
                clear = Icons.Rounded.Clear,
                add = Icons.Rounded.Add,
                delete = Icons.Rounded.Delete,
                refresh = Icons.Rounded.Refresh,
                more = Icons.Rounded.MoreVert,
                back = Icons.AutoMirrored.Rounded.ArrowBack,
                install = Icons.Rounded.Download,
                update = Icons.Rounded.SystemUpdateAlt,
                info = Icons.Rounded.Info,
                check = Icons.Rounded.CheckCircle,
                bundle = Icons.Rounded.FolderZip,
                security = Icons.Rounded.Security,
                warning = Icons.Rounded.Warning,
            )
        } else {
            AppIcons(
                search = Icons.Rounded.Search,
                clear = Icons.Rounded.Clear,
                add = Icons.Rounded.Add,
                delete = Icons.Rounded.Delete,
                refresh = Icons.Rounded.Refresh,
                more = Icons.Rounded.MoreVert,
                back = Icons.AutoMirrored.Rounded.ArrowBack,
                install = Icons.Rounded.Download,
                update = Icons.Rounded.SystemUpdateAlt,
                info = Icons.Rounded.Info,
                check = Icons.Rounded.CheckCircle,
                bundle = Icons.Rounded.FolderZip,
                security = Icons.Rounded.Security,
                warning = Icons.Rounded.Warning,
            )
        }
    }
}

/**
 * Modern floating action button matching NexFusion's rounded squircle aesthetic.
 * Features ambient glow drop-shadow, subtle lighting gradient, glass highlight outline,
 * and tactile spring press physics.
 */
@Composable
fun ThemedFloatingActionButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector = Icons.Rounded.Add,
    contentDescription: String? = null,
) {
    val isMiuix = isMiuixStyle
    val fabBg = if (isMiuix) MiuixTheme.colorScheme.primary else MaterialTheme.colorScheme.primary
    val fabFg = if (fabBg.luminance() > 0.5f) Color(0xFF0F172A) else Color.White
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.92f else 1.0f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMediumLow),
        label = "fab_press_scale",
    )
    val shape = RoundedCornerShape(22.dp)

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .shadow(
                elevation = 10.dp,
                shape = shape,
                ambientColor = fabBg.copy(alpha = 0.35f),
                spotColor = fabBg.copy(alpha = 0.50f),
            )
            .clip(shape)
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        fabBg,
                        lerp(fabBg, Color.Black, 0.08f),
                    ),
                ),
            )
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.40f),
                        Color.White.copy(alpha = 0.10f),
                    ),
                ),
                shape = shape,
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            )
            .size(56.dp),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = fabFg,
            modifier = Modifier.size(28.dp),
        )
    }
}

/** Section header: Miuix [SmallTitle] while Miuix is active, the shared M3 style otherwise. */
@Composable
fun SectionTitle(text: String) {
    if (isMiuixStyle) {
        // The stock onBackgroundVariant sits at ~4.2:1 on the dark window background; the
        // summary role keeps the section label legible while staying secondary in hierarchy.
        SmallTitle(
            text = text,
            textColor = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            insideMargin = MiuixSectionTitleMargin,
        )
    } else {
        SectionHeader(text)
    }
}

/**
 * Miuix section titles default to a 28dp start inset while the row text inside cards starts at
 * 36dp; this margin lines the heading up with the row text column for a tidy layout.
 */
val MiuixSectionTitleMargin = PaddingValues(start = 32.dp, end = 32.dp, top = 8.dp, bottom = 8.dp)

/**
 * Miuix segmented control for in-page tabs: one stadium container with a selection pill that
 * slides between equal segments, sharing the floating navigation bar's motion. Unlike the stock
 * Miuix TabRow the pill is inset with concentric corners and the container draws no stroke, so no
 * edge slivers or stray border lines appear at the corners.
 */
@Composable
fun MiuixSegmentedTabs(
    tabs: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    isDark: Boolean,
    modifier: Modifier = Modifier,
) {
    val corner = 24.dp
    val gap = 3.dp
    val animatedIndex = remember { Animatable(selectedIndex.toFloat()) }
    LaunchedEffect(selectedIndex) {
        animatedIndex.animateTo(
            targetValue = selectedIndex.toFloat(),
            animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow),
        )
    }
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(corner * 2)
            .clip(RoundedCornerShape(corner))
            .background(MiuixTheme.colorScheme.surfaceContainer),
    ) {
        val segmentWidth = (maxWidth - gap * 2) / tabs.size
        val slidePx = with(LocalDensity.current) { segmentWidth.toPx() }
        val indicatorColor = MiuixTheme.colorScheme.primary.copy(alpha = if (isDark) 0.26f else 0.16f)
        Box(
            modifier = Modifier
                .offset {
                    IntOffset(
                        x = (gap.toPx() + animatedIndex.value * slidePx).roundToInt(),
                        y = gap.toPx().roundToInt(),
                    )
                }
                .size(width = segmentWidth, height = corner * 2 - gap * 2)
                .clip(RoundedCornerShape(corner - gap))
                .background(indicatorColor),
        )
        Row(modifier = Modifier.fillMaxSize()) {
            tabs.forEachIndexed { index, label ->
                val selected = index == selectedIndex
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .selectable(
                            selected = selected,
                            role = Role.Tab,
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { onSelect(index) },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = label,
                        fontSize = 15.sp,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (selected) {
                            MiuixTheme.colorScheme.onSurfaceContainer
                        } else {
                            MiuixTheme.colorScheme.onSurfaceSecondary
                        },
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

/**
 * Card surface on the active design system: the official Miuix card (which uses the Miuix surface
 * roles) or the Material 3 card with the shared shape, border, and container colour.
 */
@Composable
fun ThemedCard(
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainer,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    if (isMiuixStyle) {
        MiuixCard(modifier = modifier, onClick = onClick) { content() }
    } else {
        Card(
            colors = CardDefaults.cardColors(containerColor = containerColor),
            shape = nexFusionCardShape(),
            border = nexFusionCardBorder(),
            modifier = modifier,
        ) { content() }
    }
}

/** Switch: the official Miuix switch or the Material 3 switch, matching the active theme. */
@Composable
fun ThemedSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    if (isMiuixStyle) {
        MiuixSwitch(checked = checked, onCheckedChange = onCheckedChange, modifier = modifier, enabled = enabled)
    } else {
        Switch(checked = checked, onCheckedChange = onCheckedChange, modifier = modifier, enabled = enabled)
    }
}

/** Checkbox: the official Miuix checkbox or the Material 3 checkbox. */
@Composable
fun ThemedCheckbox(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (isMiuixStyle) {
        MiuixCheckbox(
            state = ToggleableState(checked),
            onClick = { onCheckedChange(!checked) },
            modifier = modifier,
        )
    } else {
        Checkbox(checked = checked, onCheckedChange = onCheckedChange, modifier = modifier)
    }
}

/** Left-aligned single-row top bar for Miuix, matching Material 3 TopAppBar alignment. */
@Composable
fun MiuixAlignedTopAppBar(
    title: String,
    color: Color,
    subtitle: String? = null,
    navigationIcon: (@Composable () -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(color)
            .statusBarsPadding()
            .height(64.dp)
            .padding(start = if (navigationIcon != null) 4.dp else 16.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (navigationIcon != null) {
            navigationIcon()
            Spacer(modifier = Modifier.width(4.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, content = actions)
    }
}

/** Icon-only button on the active theme's press semantics. */
@Composable
fun ThemedIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable () -> Unit,
) {
    if (isMiuixStyle) {
        MiuixIconButton(onClick = onClick, modifier = modifier, enabled = enabled) { content() }
    } else {
        IconButton(onClick = onClick, modifier = modifier, enabled = enabled) { content() }
    }
}

/** Text-only action button. */
@Composable
fun ThemedTextButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    if (isMiuixStyle) {
        MiuixTextButton(text = label, onClick = onClick, modifier = modifier, enabled = enabled)
    } else {
        TextButton(onClick = onClick, modifier = modifier, enabled = enabled) { Text(label) }
    }
}

/** Emphasised action button, optionally with a leading icon. */
@Composable
fun ThemedFilledButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
) {
    val shape = RoundedCornerShape(18.dp)
    if (isMiuixStyle) {
        val bg = if (enabled) MiuixTheme.colorScheme.primary else MiuixTheme.colorScheme.disabledPrimaryButton
        val fg = if (enabled) MiuixTheme.colorScheme.onPrimary else MiuixTheme.colorScheme.disabledOnPrimaryButton
        Row(
            modifier = modifier
                .heightIn(min = 36.dp)
                .clip(shape)
                .background(bg)
                .clickable(enabled = enabled, onClick = onClick)
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
            }
            Text(label, color = fg, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
        }
    } else {
        FilledTonalButton(
            onClick = onClick,
            modifier = modifier.heightIn(min = 36.dp),
            enabled = enabled,
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            shape = shape,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                if (icon != null) {
                    Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                }
                Text(label, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
            }
        }
    }
}

/** Secondary (outlined) action button. */
@Composable
fun ThemedOutlinedButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: ImageVector? = null,
) {
    val shape = RoundedCornerShape(18.dp)
    if (isMiuixStyle) {
        val bg = MiuixTheme.colorScheme.surfaceContainerHighest
        val fg = MiuixTheme.colorScheme.onSurfaceContainerHighest
        Row(
            modifier = modifier
                .heightIn(min = 36.dp)
                .clip(shape)
                .background(if (enabled) bg else bg.copy(alpha = 0.5f))
                .clickable(enabled = enabled, onClick = onClick)
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = if (enabled) fg else fg.copy(alpha = 0.5f),
                    modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.width(6.dp))
            }
            Text(
                text = label,
                color = if (enabled) fg else fg.copy(alpha = 0.5f),
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
            )
        }
    } else {
        OutlinedButton(
            onClick = onClick,
            modifier = modifier.heightIn(min = 36.dp),
            enabled = enabled,
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            shape = shape,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                if (leadingIcon != null) {
                    Icon(
                        imageVector = leadingIcon,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                }
                Text(label, fontSize = 13.sp, fontWeight = FontWeight.Medium, maxLines = 1)
            }
        }
    }
}

/** Selectable filter pill: a Miuix-styled capsule or the Material 3 filter chip. */
@Composable
fun ThemedChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (isMiuixStyle) {
        val background = if (selected) MiuixTheme.colorScheme.primary else MiuixTheme.colorScheme.secondaryContainer
        // The stock dark pairing onSecondaryContainer (#7C7C7C) on secondaryContainer (#434343)
        // measures ~2.6:1; the surface-container content role keeps the capsule label readable.
        val content = if (selected) MiuixTheme.colorScheme.onPrimary else MiuixTheme.colorScheme.onSurfaceContainer
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = content,
            modifier = modifier
                .clip(CircleShape)
                .background(background)
                .clickable(onClick = onClick)
                .padding(horizontal = 14.dp, vertical = 7.dp),
        )
    } else {
        FilterChip(selected = selected, onClick = onClick, label = { Text(label) }, modifier = modifier)
    }
}

/**
 * Compact filled action button sized specifically for cards, preventing
 * oversized buttons while maintaining a comfortable touch target.
 */
@Composable
fun ThemedCompactFilledButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
    icon: ImageVector? = null,
) {
    val isMiuix = isMiuixStyle
    val shape = RoundedCornerShape(17.dp)
    if (isMiuix) {
        val bg = if (enabled || loading) MiuixTheme.colorScheme.primary else MiuixTheme.colorScheme.disabledPrimaryButton
        val fg = if (enabled || loading) MiuixTheme.colorScheme.onPrimary else MiuixTheme.colorScheme.disabledOnPrimaryButton
        Row(
            modifier = modifier
                .heightIn(min = 34.dp)
                .clip(shape)
                .background(bg)
                .clickable(enabled = enabled && !loading, onClick = onClick)
                .padding(horizontal = 14.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            if (loading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(15.dp),
                    color = fg,
                    strokeWidth = 2.dp,
                )
                Spacer(Modifier.width(6.dp))
            } else if (icon != null) {
                Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
            }
            Text(label, color = fg, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        }
    } else {
        FilledTonalButton(
            onClick = onClick,
            modifier = modifier.heightIn(min = 34.dp),
            enabled = enabled && !loading,
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
            shape = shape,
            colors = if (loading) ButtonDefaults.filledTonalButtonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            ) else ButtonDefaults.filledTonalButtonColors(),
        ) {
            if (loading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(15.dp),
                    color = if (loading) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                    strokeWidth = 2.dp,
                )
                Spacer(Modifier.width(6.dp))
            } else if (icon != null) {
                Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
            }
            Text(label, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

/**
 * Compact secondary action button (e.g. Changelog).
 */
@Composable
fun ThemedCompactTonalButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
) {
    val isMiuix = isMiuixStyle
    val shape = RoundedCornerShape(17.dp)
    if (isMiuix) {
        val bg = MiuixTheme.colorScheme.surfaceContainerHighest
        val fg = MiuixTheme.colorScheme.onSurfaceContainerHighest
        Row(
            modifier = modifier
                .heightIn(min = 34.dp)
                .clip(shape)
                .background(bg)
                .clickable(enabled = enabled, onClick = onClick)
                .padding(horizontal = 14.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
            }
            Text(label, color = fg, fontSize = 13.sp, fontWeight = FontWeight.Medium)
        }
    } else {
        OutlinedButton(
            onClick = onClick,
            modifier = modifier.heightIn(min = 34.dp),
            enabled = enabled,
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
            shape = shape,
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
            }
            Text(label, fontSize = 13.sp, fontWeight = FontWeight.Medium)
        }
    }
}

/**
 * Single-line search field with a leading search glyph and a clear action.
 * Uses a centered capsule layout with precise vertical alignment between
 * the leading search glyph and the placeholder/input text on both MIUIX and Material 3.
 */
@Composable
fun ThemedSearchField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
) {
    val icons = appIcons()
    val isMiuix = isMiuixStyle
    val shape = RoundedCornerShape(24.dp)
    val backgroundColor = if (isMiuix) {
        MiuixTheme.colorScheme.surfaceContainer
    } else {
        MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val contentColor = if (isMiuix) {
        MiuixTheme.colorScheme.onSurfaceContainer
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    val placeholderColor = if (isMiuix) {
        MiuixTheme.colorScheme.onSurfaceSecondary
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    val iconTint = if (isMiuix) {
        MiuixTheme.colorScheme.onSurfaceVariantSummary
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 46.dp)
            .clip(shape)
            .background(backgroundColor)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icons.search,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(20.dp),
        )
        Spacer(modifier = Modifier.width(10.dp))
        Box(
            modifier = Modifier.weight(1f),
            contentAlignment = Alignment.CenterStart,
        ) {
            if (value.isEmpty()) {
                Text(
                    text = placeholder,
                    color = placeholderColor,
                    fontSize = 15.sp,
                    maxLines = 1,
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = TextStyle(
                    color = contentColor,
                    fontSize = 15.sp,
                ),
                cursorBrush = SolidColor(
                    if (isMiuix) MiuixTheme.colorScheme.primary else MaterialTheme.colorScheme.primary
                ),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (value.isNotEmpty()) {
            Spacer(modifier = Modifier.width(6.dp))
            ThemedIconButton(
                onClick = { onValueChange("") },
                modifier = Modifier.size(28.dp),
            ) {
                Icon(
                    imageVector = icons.clear,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

/** Labelled single-line text input on the active theme. */
@Composable
fun ThemedTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    singleLine: Boolean = true,
) {
    if (isMiuixStyle) {
        MiuixTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = modifier,
            label = label,
            // See ThemedSearchField: keep the label and input text readable on dark/light surfaces.
            labelColor = MiuixTheme.colorScheme.onSurfaceSecondary,
            textStyle = MiuixTheme.textStyles.main.copy(color = MiuixTheme.colorScheme.onSurface),
            singleLine = singleLine,
        )
    } else {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = modifier,
            label = { Text(label) },
            singleLine = singleLine,
        )
    }
}

/**
 * Dialog on the active theme: the official Miuix [WindowDialog] with Miuix text buttons, or the
 * Material 3 [AlertDialog].
 */
@Composable
fun ThemedDialog(
    show: Boolean,
    title: String?,
    onDismissRequest: () -> Unit,
    confirmText: String? = null,
    onConfirm: (() -> Unit)? = null,
    confirmEnabled: Boolean = true,
    dismissText: String? = null,
    onDismiss: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    if (!show) return

    if (isMiuixStyle) {
        WindowDialog(show = true, title = title, onDismissRequest = onDismissRequest) {
            Column {
                content()
                if (confirmText != null || dismissText != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        if (dismissText != null) {
                            MiuixTextButton(
                                text = dismissText,
                                onClick = { onDismiss?.invoke() ?: onDismissRequest() },
                                modifier = Modifier.weight(1f),
                            )
                        }
                        if (confirmText != null) {
                            MiuixTextButton(
                                text = confirmText,
                                onClick = { onConfirm?.invoke() ?: onDismissRequest() },
                                enabled = confirmEnabled,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
        }
    } else {
        val titleValue = title
        val confirmValue = confirmText
        val dismissValue = dismissText
        val titleContent: (@Composable () -> Unit)? = if (titleValue != null) {
            { Text(titleValue) }
        } else {
            null
        }
        val confirmButton: (@Composable () -> Unit)? = if (confirmValue != null) {
            {
                TextButton(onClick = { onConfirm?.invoke() ?: onDismissRequest() }, enabled = confirmEnabled) {
                    Text(confirmValue)
                }
            }
        } else {
            null
        }
        val dismissButton: (@Composable () -> Unit)? = if (dismissValue != null) {
            {
                TextButton(onClick = { onDismiss?.invoke() ?: onDismissRequest() }) {
                    Text(dismissValue)
                }
            }
        } else {
            null
        }
        AlertDialog(
            onDismissRequest = onDismissRequest,
            title = titleContent,
            text = { Column { content() } },
            confirmButton = confirmButton ?: {},
            dismissButton = dismissButton,
        )
    }
}

/**
 * Single-choice dialog built on [ThemedDialog]: used for the design-system and colour-mode pickers
 * so those pages stay inside the active theme as well.
 */
@Composable
fun ThemedRadioDialog(
    show: Boolean,
    title: String,
    options: List<Pair<String, String>>,
    selected: String,
    onSelect: (String) -> Unit,
    onDismissRequest: () -> Unit,
    colorMap: ((String) -> Color?)? = null,
) {
    ThemedDialog(
        show = show,
        title = title,
        onDismissRequest = onDismissRequest,
        confirmText = stringResource(android.R.string.cancel),
        onConfirm = onDismissRequest,
    ) {
        Column {
            options.forEach { (value, label) ->
                val select = {
                    onSelect(value)
                    onDismissRequest()
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = select)
                        .padding(vertical = 8.dp),
                ) {
                    if (isMiuixStyle) {
                        MiuixRadioButton(selected = selected == value, onClick = select)
                    } else {
                        RadioButton(selected = selected == value, onClick = select)
                    }
                    val swatch = colorMap?.invoke(value)
                    if (swatch != null) {
                        Spacer(Modifier.width(6.dp))
                        Box(
                            modifier = Modifier
                                .size(16.dp)
                                .clip(CircleShape)
                                .background(swatch),
                        )
                        Spacer(Modifier.width(8.dp))
                    } else {
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(text = label)
                }
            }
        }
    }
}

/**
 * Clean, readable, scrollable changelog view with markdown section headers, clean bullet points,
 * comfortable typography, and inline markdown (code spans, emphasis, strikethrough and links)
 * rendered through [changelogAnnotatedString] instead of shown as raw markers.
 */
@Composable
fun ChangelogText(
    notes: String,
    modifier: Modifier = Modifier,
) {
    val scrollState = rememberScrollState()
    val isMiuix = isMiuixStyle
    val textColor = if (isMiuix) MiuixTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface
    val subtextColor = if (isMiuix) MiuixTheme.colorScheme.onSurfaceVariantSummary else MaterialTheme.colorScheme.onSurfaceVariant
    val accentColor = if (isMiuix) MiuixTheme.colorScheme.primary else MaterialTheme.colorScheme.primary
    val codeBackground = accentColor.copy(alpha = 0.14f)

    if (notes.isBlank()) {
        Text(
            text = stringResource(R.string.no_changelog),
            style = MaterialTheme.typography.bodyMedium,
            color = subtextColor,
            modifier = modifier.padding(vertical = 12.dp),
        )
        return
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(max = 420.dp)
            .verticalScroll(scrollState)
            .padding(vertical = 4.dp),
    ) {
        val blocks = remember(notes) { changelogBlocks(notes) }
        for (block in blocks) {
            when {
                block.divider -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp)
                            .height(1.dp)
                            .background(subtextColor.copy(alpha = 0.22f)),
                    )
                }
                block.text.isEmpty() -> {
                    Spacer(Modifier.height(6.dp))
                }
                block.header -> {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = changelogAnnotatedString(block.text, codeBackground, accentColor),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = accentColor,
                    )
                    Spacer(Modifier.height(4.dp))
                }
                block.bullet -> {
                    val bulletMarker = when (block.level) {
                        0 -> "•"
                        1 -> "◦"
                        else -> "▪"
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = (block.level * 14).dp)
                            .padding(vertical = 2.5.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Text(
                            text = bulletMarker,
                            fontSize = if (block.level == 0) 15.sp else 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = accentColor,
                            modifier = Modifier.padding(start = 2.dp, end = 8.dp),
                        )
                        Text(
                            text = changelogAnnotatedString(block.text, codeBackground, accentColor),
                            fontSize = 14.sp,
                            lineHeight = 20.sp,
                            color = textColor,
                        )
                    }
                }
                else -> {
                    Text(
                        text = changelogAnnotatedString(block.text, codeBackground, accentColor),
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                        color = textColor,
                        modifier = Modifier.padding(vertical = 2.dp),
                    )
                }
            }
        }
    }
}

/**
 * Maps the inline markdown of one changelog line onto an [AnnotatedString]: `code` runs in a
 * monospace face with a tinted background, **bold**, *italic* and ~~strikethrough~~ merge with
 * the body text, and links (markdown or bare URLs) become tappable.
 */
private fun changelogAnnotatedString(
    text: String,
    codeBackground: Color,
    linkColor: Color,
): AnnotatedString = buildAnnotatedString {
    for (span in parseMarkdownSpans(text)) {
        if (span.url != null) {
            withLink(
                LinkAnnotation.Url(
                    url = span.url,
                    styles = TextLinkStyles(
                        style = SpanStyle(color = linkColor, textDecoration = TextDecoration.Underline),
                    ),
                ),
            ) { append(span.text) }
        } else {
            withStyle(
                SpanStyle(
                    fontFamily = if (span.code) FontFamily.Monospace else null,
                    background = if (span.code) codeBackground else Color.Unspecified,
                    fontWeight = if (span.bold) FontWeight.Bold else null,
                    fontStyle = if (span.italic) FontStyle.Italic else null,
                    textDecoration = if (span.strikethrough) TextDecoration.LineThrough else null,
                ),
            ) { append(span.text) }
        }
    }
}

/** One entry of a [ThemedMenu]. */
data class ThemedMenuItem(
    val label: String,
    val icon: ImageVector? = null,
    val selected: Boolean = false,
    val onClick: () -> Unit,
)

/** Overflow menu on the active theme: unified DropdownMenu positioned below the anchor with safe screen margins. */
@Composable
fun ThemedMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    items: List<ThemedMenuItem>,
    modifier: Modifier = Modifier,
) {
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
        shape = RoundedCornerShape(16.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = modifier,
    ) {
        items.forEach { item ->
            DropdownMenuItem(
                text = {
                    Text(
                        text = item.label,
                        fontWeight = if (item.selected) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (item.selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                    )
                },
                leadingIcon = item.icon?.let { icon -> { Icon(icon, contentDescription = null) } },
                trailingIcon = if (item.selected) {
                    {
                        Icon(
                            Icons.Rounded.Check,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                } else {
                    null
                },
                onClick = {
                    onDismissRequest()
                    item.onClick()
                },
            )
        }
    }
}

/**
 * Pull-to-refresh container matching the active theme: Miuix [PullToRefresh] with spring overscroll
 * when the Miuix theme is active, or Material 3 [PullToRefreshBox] otherwise.
 */
@Composable
fun ThemedPullToRefreshBox(
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    if (isMiuixStyle) {
        top.yukonga.miuix.kmp.basic.PullToRefresh(
            isRefreshing = isRefreshing,
            onRefresh = onRefresh,
            modifier = modifier,
            content = content,
        )
    } else {
        androidx.compose.material3.pulltorefresh.PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = onRefresh,
            modifier = modifier,
        ) {
            content()
        }
    }
}
