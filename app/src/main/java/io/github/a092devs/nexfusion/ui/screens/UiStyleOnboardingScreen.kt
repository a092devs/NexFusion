package io.github.a092devs.nexfusion.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.a092devs.nexfusion.core.R
import io.github.a092devs.nexfusion.ui.designsystem.adaptiveClickable
import io.github.a092devs.nexfusion.ui.liquid.LiquidGlassAmbientCanvas
import io.github.a092devs.nexfusion.ui.liquid.liquidGlassBorderBrush
import io.github.a092devs.nexfusion.updates.AppSettings

/**
 * First-launch interface style picker.
 *
 * Lets users preview and choose between Liquid Glass (Apple-inspired translucent floating UI),
 * Miuix (HyperOS squircles), and Material 3 (standard Android tonal design). Selection previews
 * immediately and can be changed anytime in Settings → Appearance → Design system.
 */
@Composable
fun UiStyleOnboardingScreen(
    selectedStyle: String,
    selectedLayout: String = io.github.a092devs.nexfusion.updates.AppPreferenceNames.APP_LIST_STANDARD,
    themeMode: String,
    onSelectStyle: (String) -> Unit,
    onSelectLayout: (String) -> Unit = {},
    onContinue: () -> Unit,
) {
    val systemDark = isSystemInDarkTheme()
    val isAmoled = themeMode == AppSettings.THEME_AMOLED
    val isDark = when (themeMode) {
        AppSettings.THEME_LIGHT -> false
        AppSettings.THEME_DARK, AppSettings.THEME_AMOLED -> true
        else -> systemDark
    }
    val accent = MaterialTheme.colorScheme.primary
    val adaptive = io.github.a092devs.nexfusion.ui.layout.LocalAdaptiveLayout.current
    val cs = MaterialTheme.colorScheme
    val btnShape = when (selectedStyle) {
        AppSettings.THEME_STYLE_LIQUID_GLASS -> CircleShape
        AppSettings.THEME_STYLE_MIUIX -> RoundedCornerShape(16.dp)
        else -> RoundedCornerShape(28.dp)
    }
    val btnBg = when (selectedStyle) {
        AppSettings.THEME_STYLE_LIQUID_GLASS -> cs.primary.copy(alpha = if (isDark) 0.44f else 0.88f)
        else -> cs.primary
    }
    val btnFg = if (selectedStyle == AppSettings.THEME_STYLE_LIQUID_GLASS && isDark) {
        cs.onSurface
    } else {
        cs.onPrimary
    }

    val heroBlock: @Composable () -> Unit = {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                accent.copy(alpha = if (isDark) 0.35f else 0.22f),
                                MaterialTheme.colorScheme.tertiary.copy(alpha = if (isDark) 0.28f else 0.16f),
                            ),
                        ),
                    )
                    .border(
                        width = 1.dp,
                        brush = liquidGlassBorderBrush(isDark),
                        shape = RoundedCornerShape(18.dp),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(26.dp),
                )
            }
            Spacer(Modifier.height(14.dp))
            Text(
                text = stringResource(R.string.onboarding_title),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.onboarding_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 8.dp),
            )
        }
    }

    val continueButton: @Composable () -> Unit = {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .shadow(
                    elevation = if (selectedStyle == AppSettings.THEME_STYLE_LIQUID_GLASS) 14.dp else 4.dp,
                    shape = btnShape,
                    ambientColor = accent.copy(alpha = 0.30f),
                    spotColor = accent.copy(alpha = 0.40f),
                )
                .clip(btnShape)
                .background(btnBg)
                .then(
                    if (selectedStyle == AppSettings.THEME_STYLE_LIQUID_GLASS) {
                        Modifier.border(
                            width = 1.dp,
                            brush = liquidGlassBorderBrush(isDark),
                            shape = btnShape,
                        )
                    } else Modifier,
                )
                .adaptiveClickable(
                    onClick = onContinue,
                    shape = btnShape,
                    enableScale = true,
                    pressedScale = 0.96f,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = stringResource(R.string.onboarding_continue),
                color = btnFg,
                fontSize = 15.5.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }

    val pickerCards: @Composable () -> Unit = {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            StyleOptionCard(
                title = stringResource(R.string.theme_style_material3),
                description = stringResource(R.string.onboarding_material3_desc),
                icon = Icons.Rounded.Palette,
                selected = selectedStyle == AppSettings.THEME_STYLE_MATERIAL3,
                isDark = isDark,
                accent = accent,
                previewStyle = AppSettings.THEME_STYLE_MATERIAL3,
                onClick = { onSelectStyle(AppSettings.THEME_STYLE_MATERIAL3) },
            )
            Spacer(Modifier.height(10.dp))
            StyleOptionCard(
                title = stringResource(R.string.theme_style_miuix),
                description = stringResource(R.string.onboarding_miuix_desc),
                icon = Icons.Rounded.Dashboard,
                selected = selectedStyle == AppSettings.THEME_STYLE_MIUIX,
                isDark = isDark,
                accent = accent,
                previewStyle = AppSettings.THEME_STYLE_MIUIX,
                onClick = { onSelectStyle(AppSettings.THEME_STYLE_MIUIX) },
            )
            Spacer(Modifier.height(10.dp))
            StyleOptionCard(
                title = stringResource(R.string.theme_style_liquid_glass),
                description = stringResource(R.string.onboarding_liquid_glass_desc),
                icon = Icons.Rounded.AutoAwesome,
                selected = selectedStyle == AppSettings.THEME_STYLE_LIQUID_GLASS,
                isDark = isDark,
                accent = accent,
                previewStyle = AppSettings.THEME_STYLE_LIQUID_GLASS,
                onClick = { onSelectStyle(AppSettings.THEME_STYLE_LIQUID_GLASS) },
            )
            Spacer(Modifier.height(16.dp))
            Text(
                text = "App layout",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
            )
            Spacer(Modifier.height(10.dp))
            LayoutPreviewRow(
                selectedMode = selectedLayout,
                isDark = isDark,
                onSelectMode = onSelectLayout,
            )
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        if (selectedStyle == AppSettings.THEME_STYLE_LIQUID_GLASS) {
            LiquidGlassAmbientCanvas(
                isDark = isDark,
                isAmoled = isAmoled,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background),
            )
        }

        if (adaptive.isLandscape) {
            // Balanced 2-pane landscape layout respecting system bars + camera cutouts
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(horizontal = 28.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(28.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier
                        .weight(0.40f)
                        .padding(horizontal = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    heroBlock()
                    Spacer(Modifier.height(24.dp))
                    continueButton()
                }
                Column(
                    modifier = Modifier
                        .weight(0.60f)
                        .verticalScroll(rememberScrollState())
                        .padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    pickerCards()
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Column(
                    modifier = Modifier.widthIn(max = 620.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Spacer(Modifier.height(10.dp))
                    heroBlock()
                    Spacer(Modifier.height(18.dp))
                    pickerCards()
                    Spacer(Modifier.height(20.dp))
                    continueButton()
                    Spacer(Modifier.height(8.dp))
                }
            }
        }
    }
}

@Composable
private fun StyleOptionCard(
    title: String,
    description: String,
    icon: ImageVector,
    selected: Boolean,
    isDark: Boolean,
    accent: Color,
    previewStyle: String,
    onClick: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(24.dp)
    val borderWidth by animateDpAsState(if (selected) 2.dp else 0.85.dp, label = "style_border_w")
    val borderColor by animateColorAsState(
        targetValue = if (selected) accent else cs.outlineVariant.copy(alpha = 0.55f),
        label = "style_border_c",
    )
    val cardBg by animateColorAsState(
        targetValue = when {
            selected -> cs.primaryContainer.copy(alpha = if (isDark) 0.36f else 0.48f)
            else -> cs.surfaceContainer.copy(alpha = if (isDark) 0.60f else 0.82f)
        },
        label = "style_bg",
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(cardBg)
            .border(width = borderWidth, color = borderColor, shape = shape)
            .adaptiveClickable(
                onClick = onClick,
                shape = shape,
                enableScale = true,
                pressedScale = 0.985f,
            )
            .padding(horizontal = 14.dp, vertical = 12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(accent.copy(alpha = if (selected) 0.22f else 0.12f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(21.dp),
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 16.sp,
                )
            }
            Spacer(Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(if (selected) accent else Color.Transparent)
                    .border(
                        width = if (selected) 0.dp else 1.5.dp,
                        color = if (selected) Color.Transparent else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                        shape = CircleShape,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                if (selected) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(15.dp),
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        MiniStylePreview(previewStyle = previewStyle, isDark = isDark, accent = accent)
    }
}

@Composable
private fun MiniStylePreview(
    previewStyle: String,
    isDark: Boolean,
    accent: Color,
) {
    val cs = MaterialTheme.colorScheme
    val brightThumb = if (isDark) lerp(cs.onSurface, Color.White, 0.90f) else Color.White

    when (previewStyle) {
        AppSettings.THEME_STYLE_LIQUID_GLASS -> {
            // Spatial frosted strip with luminous white-pill Liquid Glass switch & floating capsule
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(42.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                accent.copy(alpha = if (isDark) 0.22f else 0.14f),
                                cs.tertiary.copy(alpha = if (isDark) 0.18f else 0.12f),
                                cs.surfaceContainer.copy(alpha = if (isDark) 0.50f else 0.75f),
                            ),
                        ),
                    )
                    .border(0.8.dp, liquidGlassBorderBrush(isDark), RoundedCornerShape(16.dp))
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(accent.copy(alpha = 0.28f))
                            .border(0.6.dp, liquidGlassBorderBrush(isDark), CircleShape),
                    )
                    Box(
                        modifier = Modifier
                            .width(64.dp)
                            .height(8.dp)
                            .clip(CircleShape)
                            .background(cs.onSurface.copy(alpha = 0.28f)),
                    )
                }
                // Mini Liquid Glass Toggle (vivid track + luminous white pill thumb)
                Box(
                    modifier = Modifier
                        .width(34.dp)
                        .height(18.dp)
                        .clip(CircleShape)
                        .background(accent)
                        .border(0.5.dp, liquidGlassBorderBrush(isDark), CircleShape)
                        .padding(2.dp),
                    contentAlignment = Alignment.CenterEnd,
                ) {
                    Box(
                        modifier = Modifier
                            .size(width = 18.dp, height = 14.dp)
                            .clip(CircleShape)
                            .background(brightThumb),
                    )
                }
            }
        }
        AppSettings.THEME_STYLE_MIUIX -> {
            // Dual borderless HyperOS squircle bento + crisp Miuix switch
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .height(42.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(cs.surfaceContainerHigh)
                        .padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Box(
                        modifier = Modifier
                            .width(42.dp)
                            .height(8.dp)
                            .clip(CircleShape)
                            .background(cs.onSurface.copy(alpha = 0.28f)),
                    )
                    Box(
                        modifier = Modifier
                            .width(28.dp)
                            .height(16.dp)
                            .clip(CircleShape)
                            .background(accent)
                            .padding(2.dp),
                        contentAlignment = Alignment.CenterEnd,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .clip(CircleShape)
                                .background(cs.onPrimary),
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .weight(0.6f)
                        .height(42.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(cs.primaryContainer.copy(alpha = if (isDark) 0.55f else 0.75f))
                        .padding(horizontal = 10.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    Box(
                        modifier = Modifier
                            .width(34.dp)
                            .height(8.dp)
                            .clip(CircleShape)
                            .background(accent.copy(alpha = 0.75f)),
                    )
                }
            }
        }
        else -> {
            // Material You Expressive tonal group with leading badge & M3 pill switch
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(42.dp)
                    .clip(RoundedCornerShape(21.dp))
                    .background(cs.surfaceContainerHigh)
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(cs.primaryContainer),
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Box(
                            modifier = Modifier
                                .width(60.dp)
                                .height(7.dp)
                                .clip(CircleShape)
                                .background(cs.onSurface.copy(alpha = 0.30f)),
                        )
                        Box(
                            modifier = Modifier
                                .width(36.dp)
                                .height(5.dp)
                                .clip(CircleShape)
                                .background(cs.onSurfaceVariant.copy(alpha = 0.25f)),
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .width(32.dp)
                        .height(18.dp)
                        .clip(CircleShape)
                        .background(accent)
                        .padding(2.dp),
                    contentAlignment = Alignment.CenterEnd,
                ) {
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .clip(CircleShape)
                            .background(cs.onPrimary),
                    )
                }
            }
        }
    }
}
