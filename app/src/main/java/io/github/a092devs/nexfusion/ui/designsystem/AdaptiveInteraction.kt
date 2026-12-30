package io.github.a092devs.nexfusion.ui.designsystem

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.Role
import io.github.a092devs.nexfusion.ui.theme.LocalThemeStyle
import io.github.a092devs.nexfusion.ui.theme.ThemeStyle

/**
 * Fully dynamic, zero-hardcode semantic palette derived from [MaterialTheme.colorScheme]
 * for each design system (Material You, HyperOS, Liquid Glass).
 */
@Immutable
data class NexFusionAdaptivePalette(
    val groupedBackground: Color,
    val groupedSurface: Color,
    val groupedInset: Color,
    val dialogSurface: Color,
    val separator: Color,
    val rippleTint: Color,
)

@Composable
fun rememberAdaptivePalette(): NexFusionAdaptivePalette {
    val style = LocalThemeStyle.current
    val cs = MaterialTheme.colorScheme
    val isDark = cs.background.luminance() < 0.5f

    return remember(style, cs, isDark) {
        when (style) {
            ThemeStyle.LIQUID_GLASS -> NexFusionAdaptivePalette(
                groupedBackground = cs.background,
                groupedSurface = cs.surfaceContainer.copy(alpha = if (isDark) 0.56f else 0.78f),
                groupedInset = cs.surfaceContainerHigh.copy(alpha = if (isDark) 0.72f else 0.88f),
                dialogSurface = cs.surfaceContainerHigh.copy(alpha = if (isDark) 0.95f else 0.97f),
                separator = cs.outlineVariant.copy(alpha = if (isDark) 0.40f else 0.45f),
                rippleTint = cs.primary.copy(alpha = if (isDark) 0.22f else 0.16f),
            )
            ThemeStyle.MIUIX -> NexFusionAdaptivePalette(
                groupedBackground = cs.background,
                groupedSurface = cs.surfaceContainer,
                groupedInset = cs.surfaceContainerHigh,
                dialogSurface = cs.surfaceContainerHigh,
                separator = cs.outlineVariant.copy(alpha = 0.45f),
                rippleTint = cs.onSurface.copy(alpha = if (isDark) 0.11f else 0.08f),
            )
            ThemeStyle.MATERIAL3 -> NexFusionAdaptivePalette(
                groupedBackground = cs.background,
                groupedSurface = cs.surfaceContainer,
                groupedInset = cs.surfaceContainerHigh,
                dialogSurface = cs.surfaceContainerHigh,
                separator = cs.outlineVariant.copy(alpha = 0.55f),
                rippleTint = cs.primary.copy(alpha = if (isDark) 0.18f else 0.14f),
            )
        }
    }
}

/**
 * Lightweight, zero-jank clickable surface using [LocalIndication] for scrolling cards/rows,
 * allocating spring press scaling only when [enableScale] is explicitly requested on buttons.
 */
@Composable
fun Modifier.adaptiveClickable(
    onClick: () -> Unit,
    enabled: Boolean = true,
    shape: Shape = RectangleShape,
    bounded: Boolean = true,
    enableScale: Boolean = false,
    pressedScale: Float = 0.975f,
    role: Role? = null,
): Modifier {
    val interactionSource = remember { MutableInteractionSource() }
    val localIndication = LocalIndication.current
    val base = if (shape != RectangleShape) Modifier.clip(shape) else Modifier

    val scaledModifier = if (enableScale) {
        val isPressed by interactionSource.collectIsPressedAsState()
        val scale by animateFloatAsState(
            targetValue = if (isPressed) pressedScale else 1f,
            animationSpec = spring(
                dampingRatio = 0.85f,
                stiffness = 650f,
            ),
            label = "adaptive_press_scale",
        )
        this.graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
    } else {
        this
    }

    return scaledModifier
        .then(base)
        .indication(interactionSource, localIndication)
        .clickable(
            interactionSource = interactionSource,
            indication = null,
            enabled = enabled,
            role = role,
            onClick = onClick,
        )
}
