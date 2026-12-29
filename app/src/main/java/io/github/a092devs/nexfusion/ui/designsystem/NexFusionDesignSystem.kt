package io.github.a092devs.nexfusion.ui.designsystem

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import io.github.a092devs.nexfusion.ui.designsystem.liquidglass.LiquidGlassDesignSystem
import io.github.a092devs.nexfusion.ui.designsystem.material.MaterialDesignSystem
import io.github.a092devs.nexfusion.ui.designsystem.miuix.MiuixDesignSystem
import io.github.a092devs.nexfusion.ui.theme.ThemeStyle

/**
 * Strategy contract implemented independently by each UI style (Material You, MIUIX, Liquid Glass).
 * Keeping style-specific chrome, surfaces, and borders behind this interface ensures changes in
 * one visual system cannot accidentally break another.
 */
@Immutable
interface NexFusionDesignSystem {
    val style: ThemeStyle
    val usesMiuix: Boolean
    val isLiquidGlass: Boolean
    val cardShape: Shape
    val cardCornerRadius: Dp
    val prefersFloatingNav: Boolean

    @Composable
    fun AmbientBackground(
        isDark: Boolean,
        isAmoled: Boolean,
        modifier: Modifier,
    )

    @Composable
    fun cardBorder(isDark: Boolean): BorderStroke?

    @Composable
    fun NavRailContainer(
        isDark: Boolean,
        modifier: Modifier,
        content: @Composable ColumnScope.() -> Unit,
    )
}

fun designSystemFor(style: ThemeStyle): NexFusionDesignSystem = when (style) {
    ThemeStyle.MATERIAL3 -> MaterialDesignSystem
    ThemeStyle.MIUIX -> MiuixDesignSystem
    ThemeStyle.LIQUID_GLASS -> LiquidGlassDesignSystem
}

val LocalDesignSystem = staticCompositionLocalOf<NexFusionDesignSystem> { MaterialDesignSystem }
