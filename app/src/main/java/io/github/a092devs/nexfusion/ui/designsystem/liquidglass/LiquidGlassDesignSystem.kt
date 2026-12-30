package io.github.a092devs.nexfusion.ui.designsystem.liquidglass

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.a092devs.nexfusion.ui.designsystem.NexFusionDesignSystem
import io.github.a092devs.nexfusion.ui.liquid.LiquidGlassAmbientCanvas
import io.github.a092devs.nexfusion.ui.liquid.liquidGlassBorderBrush
import io.github.a092devs.nexfusion.ui.theme.ThemeStyle

@Immutable
object LiquidGlassDesignSystem : NexFusionDesignSystem {
    override val style: ThemeStyle = ThemeStyle.LIQUID_GLASS
    override val usesMiuix: Boolean = true
    override val isLiquidGlass: Boolean = true
    override val cardCornerRadius: Dp = 24.dp
    override val cardShape: Shape = RoundedCornerShape(cardCornerRadius)
    override val prefersFloatingNav: Boolean = true

    @Composable
    override fun AmbientBackground(
        isDark: Boolean,
        isAmoled: Boolean,
        modifier: Modifier,
    ) {
        LiquidGlassAmbientCanvas(
            isDark = isDark,
            isAmoled = isAmoled,
            modifier = modifier,
        )
    }

    @Composable
    override fun cardBorder(isDark: Boolean): BorderStroke {
        val color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDark) 0.55f else 0.70f)
        return BorderStroke(0.85.dp, color)
    }

    @Composable
    override fun NavRailContainer(
        isDark: Boolean,
        modifier: Modifier,
        content: @Composable ColumnScope.() -> Unit,
    ) {
        val shape = androidx.compose.foundation.shape.CircleShape
        val cs = MaterialTheme.colorScheme
        val fill = Brush.verticalGradient(
            if (isDark) {
                listOf(Color.White.copy(alpha = 0.16f), cs.surfaceContainer.copy(alpha = 0.28f))
            } else {
                listOf(Color.White.copy(alpha = 0.82f), Color.White.copy(alpha = 0.58f))
            },
        )
        Column(
            modifier = modifier
                .clip(shape)
                .background(fill, shape)
                .border(0.75.dp, liquidGlassBorderBrush(isDark), shape)
                .padding(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
            content = content,
        )
    }
}
