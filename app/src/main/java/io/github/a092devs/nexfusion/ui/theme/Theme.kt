package io.github.a092devs.nexfusion.ui.theme

import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CardColors
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.movableContentOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import io.github.a092devs.nexfusion.ui.theme.ColorPalette.MiuixDarkScheme
import io.github.a092devs.nexfusion.ui.theme.ColorPalette.MiuixLightScheme
import io.github.a092devs.nexfusion.ui.theme.ColorPalette.materialSchemeFromSeed
import io.github.a092devs.nexfusion.ui.theme.ColorPalette.schemeSeed
import io.github.a092devs.nexfusion.updates.AppPreferenceNames
import io.github.a092devs.nexfusion.updates.AppSettings
import top.yukonga.miuix.kmp.theme.ColorSchemeMode
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.ThemeController


enum class ThemeStyle {
    MATERIAL3,
    MIUIX,
    LIQUID_GLASS,
}

val LocalThemeStyle = staticCompositionLocalOf { ThemeStyle.MATERIAL3 }

val isMiuixStyle: Boolean
    @Composable
    get() = LocalThemeStyle.current == ThemeStyle.MIUIX || LocalThemeStyle.current == ThemeStyle.LIQUID_GLASS

val isLiquidGlassStyle: Boolean
    @Composable
    get() = LocalThemeStyle.current == ThemeStyle.LIQUID_GLASS

val LocalLiquidGlassBackdrop = staticCompositionLocalOf<top.yukonga.miuix.kmp.blur.Backdrop?> { null }

/**
 * Configuration parameters for NexFusion's adaptive visual theme.
 */
data class NexFusionThemeConfig(
    /** True while the official Miuix design system is active. */
    val isMiuix: Boolean = false,
    /** True while the Apple-inspired Liquid Glass design system is active. */
    val isLiquidGlass: Boolean = false,
    val cardShape: RoundedCornerShape = RoundedCornerShape(16.dp),
    val cardBorder: BorderStroke? = null,
)

val LocalNexFusionThemeConfig = staticCompositionLocalOf { NexFusionThemeConfig() }

@Composable
fun nexFusionCardShape(): RoundedCornerShape = LocalNexFusionThemeConfig.current.cardShape

@Composable
fun nexFusionCardBorder(): BorderStroke? = LocalNexFusionThemeConfig.current.cardBorder

@Composable
fun nexFusionCardColors(
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainer,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
): CardColors {
    val cfg = LocalNexFusionThemeConfig.current
    val actualContainer = when {
        cfg.isLiquidGlass -> containerColor.copy(alpha = 0.52f)
        cfg.isMiuix -> containerColor.copy(alpha = 0.82f)
        else -> containerColor
    }
    return CardDefaults.cardColors(
        containerColor = actualContainer,
        contentColor = contentColor,
    )
}

private fun ColorScheme.toAmoled(): ColorScheme = copy(
    background = Color.Black,
    surface = Color.Black,
    surfaceContainerLowest = Color.Black,
    surfaceContainerLow = Color(0xFF0A0A0A),
    surfaceContainer = Color(0xFF101010),
    surfaceContainerHigh = Color(0xFF161616),
    surfaceContainerHighest = Color(0xFF1E1E1E),
    surfaceVariant = Color(0xFF141414),
)

/**
 * Apple HIG-aligned neutral stage + vivid high-chroma accent scheme for Liquid Glass.
 * Keeps content backgrounds clean obsidian (Dark/AMOLED) or cool alabaster (Light) so
 * floating optical glass bars, pills, and toggles pop without muddy surface tinting.
 */
private fun liquidGlassColorScheme(
    schemeName: String,
    isDark: Boolean,
    isAmoled: Boolean,
): ColorScheme {
    val vibrantPrimary = when (schemeName) {
        AppPreferenceNames.COLOR_SCHEME_SUNSET -> if (isDark) Color(0xFFFF6E40) else Color(0xFFF4511E)
        AppPreferenceNames.COLOR_SCHEME_EMERALD -> if (isDark) Color(0xFF30D158) else Color(0xFF10B981)
        AppPreferenceNames.COLOR_SCHEME_ROSE -> if (isDark) Color(0xFFFF375F) else Color(0xFFE11D48)
        AppPreferenceNames.COLOR_SCHEME_AMBER -> if (isDark) Color(0xFFFFB340) else Color(0xFFD97706)
        AppPreferenceNames.COLOR_SCHEME_INDIGO -> if (isDark) Color(0xFF6E6CF6) else Color(0xFF4F46E5)
        AppPreferenceNames.COLOR_SCHEME_FUCHSIA -> if (isDark) Color(0xFFDA62FF) else Color(0xFFC026D3)
        AppPreferenceNames.COLOR_SCHEME_LIME -> if (isDark) Color(0xFFA3E635) else Color(0xFF65A30D)
        else -> if (isDark) Color(0xFF0A84FF) else Color(0xFF007AFF)
    }
    val vibrantTertiary = when (schemeName) {
        AppPreferenceNames.COLOR_SCHEME_SUNSET -> if (isDark) Color(0xFFFFAB40) else Color(0xFFFB8C00)
        AppPreferenceNames.COLOR_SCHEME_EMERALD -> if (isDark) Color(0xFF40C4FF) else Color(0xFF0284C7)
        AppPreferenceNames.COLOR_SCHEME_ROSE -> if (isDark) Color(0xFFBF5AF2) else Color(0xFF9333EA)
        AppPreferenceNames.COLOR_SCHEME_AMBER -> if (isDark) Color(0xFFFF6E40) else Color(0xFFEA580C)
        AppPreferenceNames.COLOR_SCHEME_INDIGO -> if (isDark) Color(0xFF64D2FF) else Color(0xFF0284C7)
        AppPreferenceNames.COLOR_SCHEME_FUCHSIA -> if (isDark) Color(0xFFFF375F) else Color(0xFFDB2777)
        AppPreferenceNames.COLOR_SCHEME_LIME -> if (isDark) Color(0xFF30D158) else Color(0xFF059669)
        else -> if (isDark) Color(0xFF5E5CE6) else Color(0xFF5856D6)
    }
    val onAccent = if (schemeName == AppPreferenceNames.COLOR_SCHEME_LIME || (isDark && schemeName == AppPreferenceNames.COLOR_SCHEME_AMBER)) {
        Color(0xFF0A0D10)
    } else {
        Color.White
    }
    val base = materialSchemeFromSeed(vibrantPrimary, isDark)
    val darkBg = if (isAmoled) Color.Black else Color(0xFF08090D)
    val lightBg = Color(0xFFF2F4F8)
    return if (isDark) {
        base.copy(
            primary = vibrantPrimary,
            onPrimary = onAccent,
            primaryContainer = lerp(darkBg, vibrantPrimary, 0.24f),
            onPrimaryContainer = lerp(vibrantPrimary, Color.White, 0.72f),
            secondary = lerp(vibrantPrimary, Color.White, 0.20f),
            secondaryContainer = Color(0xFF1E222C),
            onSecondaryContainer = Color(0xFFE5EAF2),
            tertiary = vibrantTertiary,
            tertiaryContainer = lerp(darkBg, vibrantTertiary, 0.22f),
            onTertiaryContainer = lerp(vibrantTertiary, Color.White, 0.72f),
            background = darkBg,
            onBackground = Color(0xFFF5F7FA),
            surface = if (isAmoled) Color.Black else Color(0xFF0E1016),
            onSurface = Color(0xFFF5F7FA),
            surfaceVariant = Color(0xFF1C1F28),
            onSurfaceVariant = Color(0xFF9EA6B8),
            surfaceContainerLowest = if (isAmoled) Color.Black else Color(0xFF0B0D12),
            surfaceContainerLow = if (isAmoled) Color(0xFF0C0D12) else Color(0xFF12141C),
            surfaceContainer = if (isAmoled) Color(0xFF12141B) else Color(0xFF161922),
            surfaceContainerHigh = if (isAmoled) Color(0xFF191C26) else Color(0xFF1E222D),
            surfaceContainerHighest = if (isAmoled) Color(0xFF232734) else Color(0xFF272C3A),
            outline = Color(0xFF565E70),
            outlineVariant = Color(0xFF2B303E),
        )
    } else {
        base.copy(
            primary = vibrantPrimary,
            onPrimary = onAccent,
            primaryContainer = lerp(lightBg, vibrantPrimary, 0.16f),
            onPrimaryContainer = lerp(vibrantPrimary, Color.Black, 0.40f),
            secondary = lerp(vibrantPrimary, Color.Black, 0.15f),
            secondaryContainer = Color(0xFFE8ECF4),
            onSecondaryContainer = Color(0xFF161A22),
            tertiary = vibrantTertiary,
            tertiaryContainer = lerp(lightBg, vibrantTertiary, 0.16f),
            onTertiaryContainer = lerp(vibrantTertiary, Color.Black, 0.40f),
            background = lightBg,
            onBackground = Color(0xFF111318),
            surface = Color(0xFFFFFFFF),
            onSurface = Color(0xFF111318),
            surfaceVariant = Color(0xFFE5E9F0),
            onSurfaceVariant = Color(0xFF5A6270),
            surfaceContainerLowest = Color(0xFFFFFFFF),
            surfaceContainerLow = Color(0xFFFAFBFD),
            surfaceContainer = Color(0xFFFFFFFF),
            surfaceContainerHigh = Color(0xFFF3F5FA),
            surfaceContainerHighest = Color(0xFFE8ECF4),
            outline = Color(0xFF7B8394),
            outlineVariant = Color(0xFFD5DBE6),
        )
    }
}

/**
 * NexFusion adaptive dual-theme system supporting both standard AndroidX Material 3
 * and official Miuix (Xiaomi HyperOS) design system with squircle and blur support.
 *
 * [colorSchemeRaw] selects the accent palette: "default" keeps each design system's own
 * palette, while a named scheme ("violet", "emerald", "amber", "rose", "ocean") applies a
 * fixed seed to both design systems.
 */
@Composable
fun NexFusionTheme(
    themeModeRaw: String = AppSettings.THEME_SYSTEM,
    themeStyle: String = AppSettings.THEME_STYLE_MATERIAL3,
    colorSchemeRaw: String = AppSettings.COLOR_SCHEME_DEFAULT,
    content: @Composable () -> Unit,
) {
    val systemDark = isSystemInDarkTheme()
    val themeMode = AppPreferenceNames.normalizeTheme(themeModeRaw)
    val colorScheme = AppPreferenceNames.normalizeColorScheme(colorSchemeRaw)
    val isAmoled = themeMode == AppSettings.THEME_AMOLED
    val isDark = when (themeMode) {
        AppSettings.THEME_LIGHT -> false
        AppSettings.THEME_DARK, AppSettings.THEME_AMOLED -> true
        else -> systemDark
    }

    val style = when {
        AppPreferenceNames.isLiquidGlass(themeStyle) -> ThemeStyle.LIQUID_GLASS
        AppPreferenceNames.isMiuix(themeStyle) -> ThemeStyle.MIUIX
        else -> ThemeStyle.MATERIAL3
    }
    val context = LocalContext.current
    val accent = when {
        colorScheme == AppSettings.COLOR_SCHEME_DEFAULT &&
            style == ThemeStyle.MATERIAL3 &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (isDark) dynamicDarkColorScheme(context).primary else dynamicLightColorScheme(context).primary
        }
        colorScheme == AppSettings.COLOR_SCHEME_DEFAULT && style == ThemeStyle.MIUIX -> {
            if (isDark) MiuixDarkScheme.primary else MiuixLightScheme.primary
        }
        else -> schemeSeed(colorScheme)
    }

    val currentContent by rememberUpdatedState(content)
    val movableContent = remember {
        movableContentOf {
            currentContent()
        }
    }

    val view = androidx.compose.ui.platform.LocalView.current
    if (!view.isInEditMode) {
        androidx.compose.runtime.SideEffect {
            val window = (view.context as? android.app.Activity)?.window
            if (window != null) {
                val insetsController = androidx.core.view.WindowCompat.getInsetsController(window, view)
                insetsController.isAppearanceLightStatusBars = !isDark
                insetsController.isAppearanceLightNavigationBars = !isDark
            }
        }
    }

    if (style == ThemeStyle.LIQUID_GLASS) {
        val colorSchemeMode = if (isDark) ColorSchemeMode.MonetDark else ColorSchemeMode.MonetLight
        val controller = remember(colorSchemeMode, accent, isDark) {
            ThemeController(
                colorSchemeMode = colorSchemeMode,
                keyColor = accent,
                isDark = isDark,
            )
        }
        val m3Equivalent = remember(colorScheme, isDark, isAmoled) {
            liquidGlassColorScheme(
                schemeName = colorScheme,
                isDark = isDark,
                isAmoled = isAmoled,
            )
        }
        val borderColor = m3Equivalent.outlineVariant.copy(alpha = if (isDark) 0.55f else 0.70f)
        val themeConfig = NexFusionThemeConfig(
            isMiuix = true,
            isLiquidGlass = true,
            cardShape = RoundedCornerShape(24.dp),
            cardBorder = BorderStroke(0.85.dp, borderColor),
        )
        val baseMiuixColors = controller.currentColors()
        val miuixColors = baseMiuixColors.copy(
            primary = m3Equivalent.primary,
            onPrimary = m3Equivalent.onPrimary,
            primaryVariant = m3Equivalent.primaryContainer,
            onPrimaryVariant = m3Equivalent.onPrimaryContainer,
            primaryContainer = m3Equivalent.primaryContainer,
            onPrimaryContainer = m3Equivalent.onPrimaryContainer,
            background = Color.Transparent,
            surface = m3Equivalent.surface,
            surfaceContainer = m3Equivalent.surfaceContainer,
            surfaceContainerHigh = m3Equivalent.surfaceContainerHigh,
            surfaceContainerHighest = m3Equivalent.surfaceContainerHighest,
            onSurface = m3Equivalent.onSurface,
            onSurfaceContainer = m3Equivalent.onSurface,
            outline = m3Equivalent.outlineVariant,
        )

        CompositionLocalProvider(
            LocalThemeStyle provides ThemeStyle.LIQUID_GLASS,
            LocalNexFusionThemeConfig provides themeConfig,
            io.github.a092devs.nexfusion.ui.designsystem.LocalDesignSystem provides io.github.a092devs.nexfusion.ui.designsystem.designSystemFor(ThemeStyle.LIQUID_GLASS),
        ) {
            io.github.a092devs.nexfusion.ui.layout.ProvideAdaptiveLayout {
                MiuixTheme(colors = miuixColors) {
                    MaterialTheme(colorScheme = m3Equivalent) {
                        CompositionLocalProvider(
                            LocalContentColor provides m3Equivalent.onBackground,
                        ) {
                            movableContent()
                        }
                    }
                }
            }
        }
    } else if (style == ThemeStyle.MIUIX) {
        val colorSchemeMode = if (isDark) ColorSchemeMode.MonetDark else ColorSchemeMode.MonetLight
        val controller = remember(colorSchemeMode, accent, isDark) {
            ThemeController(
                colorSchemeMode = colorSchemeMode,
                keyColor = accent,
                isDark = isDark,
            )
        }
        val m3Equivalent = remember(colorScheme, accent, isDark, isAmoled) {
            if (colorScheme == AppSettings.COLOR_SCHEME_DEFAULT) {
                (if (isDark) MiuixDarkScheme else MiuixLightScheme).let { if (isAmoled) it.toAmoled() else it }
            } else {
                materialSchemeFromSeed(accent, isDark).let { if (isAmoled) it.toAmoled() else it }
            }
        }

        val themeConfig = NexFusionThemeConfig(
            isMiuix = true,
            cardShape = RoundedCornerShape(22.dp),
            cardBorder = null,
        )

        val baseMiuixColors = controller.currentColors()
        val miuixColors = baseMiuixColors.copy(
            primary = m3Equivalent.primary,
            onPrimary = m3Equivalent.onPrimary,
            primaryVariant = m3Equivalent.primaryContainer,
            onPrimaryVariant = m3Equivalent.onPrimaryContainer,
            primaryContainer = m3Equivalent.primaryContainer,
            onPrimaryContainer = m3Equivalent.onPrimaryContainer,
            background = if (isAmoled) m3Equivalent.background else baseMiuixColors.background,
            surface = if (isAmoled) m3Equivalent.surface else baseMiuixColors.surface,
            surfaceContainer = if (isAmoled) m3Equivalent.surfaceContainer else baseMiuixColors.surfaceContainer,
            surfaceContainerHigh = if (isAmoled) m3Equivalent.surfaceContainerHigh else baseMiuixColors.surfaceContainerHigh,
            surfaceContainerHighest = if (isAmoled) m3Equivalent.surfaceContainerHighest else baseMiuixColors.surfaceContainerHighest,
        )

        CompositionLocalProvider(
            LocalThemeStyle provides ThemeStyle.MIUIX,
            LocalNexFusionThemeConfig provides themeConfig,
            io.github.a092devs.nexfusion.ui.designsystem.LocalDesignSystem provides io.github.a092devs.nexfusion.ui.designsystem.designSystemFor(ThemeStyle.MIUIX),
        ) {
            io.github.a092devs.nexfusion.ui.layout.ProvideAdaptiveLayout {
                MiuixTheme(colors = miuixColors) {
                    MaterialTheme(colorScheme = m3Equivalent) {
                        CompositionLocalProvider(
                            LocalContentColor provides m3Equivalent.onBackground,
                        ) {
                            movableContent()
                        }
                    }
                }
            }
        }
    } else {
        val m3Colors = remember(colorScheme, accent, isDark, isAmoled) {
            if (colorScheme == AppSettings.COLOR_SCHEME_DEFAULT && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val base = if (isDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
                if (isAmoled) base.toAmoled() else base
            } else {
                materialSchemeFromSeed(accent, isDark).let {
                    if (isAmoled) it.toAmoled() else it
                }
            }
        }

        val themeConfig = NexFusionThemeConfig(
            isMiuix = false,
            cardShape = RoundedCornerShape(24.dp),
            cardBorder = null,
        )

        CompositionLocalProvider(
            LocalThemeStyle provides ThemeStyle.MATERIAL3,
            LocalNexFusionThemeConfig provides themeConfig,
            io.github.a092devs.nexfusion.ui.designsystem.LocalDesignSystem provides io.github.a092devs.nexfusion.ui.designsystem.designSystemFor(ThemeStyle.MATERIAL3),
        ) {
            io.github.a092devs.nexfusion.ui.layout.ProvideAdaptiveLayout {
                MaterialTheme(colorScheme = m3Colors) {
                    movableContent()
                }
            }
        }
    }
}
