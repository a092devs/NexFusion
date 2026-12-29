package io.github.a092devs.nexfusion.ui.liquid

import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Centralized Liquid Glass surface preset tokens calibrated to stay clean, luminous,
 * and distortion-free across dark and light modes.
 *
 * Dark mode tint alphas are strictly capped below 0.20f to preserve translucency
 * and avoid flat "solid box" surfaces. Material 3 and MIUIX never consume these tokens.
 */
object LiquidGlassTokens {
    /** Global backdrop saturation boost so blurred colors remain vibrant behind glass. */
    const val SaturationBoost: Float = 1.2f

    @Immutable
    data class SurfacePreset(
        val blurRadius: Dp,
        val darkTintAlpha: Float,
        val lightTintAlpha: Float,
        val refractionHeight: Dp,
        val refractionAmount: Dp,
        val chromaticAberration: Float,
        val rimLightAlphaDark: Float,
        val rimLightAlphaLight: Float,
        val glassEnabled: Boolean,
    ) {
        fun tintAlpha(isDark: Boolean): Float = if (isDark) darkTintAlpha else lightTintAlpha
        fun rimLightAlpha(isDark: Boolean): Float = if (isDark) rimLightAlphaDark else rimLightAlphaLight
    }

    /** 1. Content Cards & Settings Panels: subtle rim, very low refraction so text stays razor sharp. */
    val Card = SurfacePreset(
        blurRadius = 18.dp,
        darkTintAlpha = 0.10f,
        lightTintAlpha = 0.26f,
        refractionHeight = 4.dp,
        refractionAmount = 6.dp,
        chromaticAberration = 0.0f,
        rimLightAlphaDark = 0.24f,
        rimLightAlphaLight = 0.72f,
        glassEnabled = true,
    )

    /** 2. Floating Bottom Nav Bar, Pills & Floating Controls: luminous lens signature look. */
    val FloatingControl = SurfacePreset(
        blurRadius = 24.dp,
        darkTintAlpha = 0.14f,
        lightTintAlpha = 0.32f,
        refractionHeight = 10.dp,
        refractionAmount = 14.dp,
        chromaticAberration = 0.02f,
        rimLightAlphaDark = 0.34f,
        rimLightAlphaLight = 0.88f,
        glassEnabled = true,
    )

    /** 3. Dialogs, Pop-ups & Modal Bottom Sheets: readable over busy backgrounds. */
    val Overlay = SurfacePreset(
        blurRadius = 26.dp,
        darkTintAlpha = 0.16f,
        lightTintAlpha = 0.40f,
        refractionHeight = 5.dp,
        refractionAmount = 8.dp,
        chromaticAberration = 0.008f,
        rimLightAlphaDark = 0.28f,
        rimLightAlphaLight = 0.80f,
        glassEnabled = true,
    )

    /** 4. Top App Bars & Bottom Chrome: progressive fade with glass refraction disabled. */
    val Chrome = SurfacePreset(
        blurRadius = 20.dp,
        darkTintAlpha = 0.08f,
        lightTintAlpha = 0.22f,
        refractionHeight = 0.dp,
        refractionAmount = 0.dp,
        chromaticAberration = 0.0f,
        rimLightAlphaDark = 0.16f,
        rimLightAlphaLight = 0.55f,
        glassEnabled = false,
    )

    /** 5. Back-Gesture Transition Veil: interpolated smoothly with BackEventCompat.progress. */
    val BackVeilMaxRadius: Dp = 14.dp
    const val BackVeilMaxTintAlpha: Float = 0.08f

    fun backVeilTintAlpha(progress: Float): Float = BackVeilMaxTintAlpha * progress.coerceIn(0f, 1f)
    fun backVeilRadius(progress: Float): Dp = BackVeilMaxRadius * progress.coerceIn(0f, 1f)
}
