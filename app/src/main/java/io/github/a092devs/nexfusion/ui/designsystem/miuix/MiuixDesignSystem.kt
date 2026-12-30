package io.github.a092devs.nexfusion.ui.designsystem.miuix

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.a092devs.nexfusion.ui.designsystem.NexFusionDesignSystem
import io.github.a092devs.nexfusion.ui.theme.ThemeStyle
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Immutable
object MiuixDesignSystem : NexFusionDesignSystem {
    override val style: ThemeStyle = ThemeStyle.MIUIX
    override val usesMiuix: Boolean = true
    override val isLiquidGlass: Boolean = false
    override val cardCornerRadius: Dp = 22.dp
    override val cardShape: Shape = RoundedCornerShape(cardCornerRadius)
    override val prefersFloatingNav: Boolean = false

    @Composable
    override fun AmbientBackground(
        isDark: Boolean,
        isAmoled: Boolean,
        modifier: Modifier,
    ) {
        Box(modifier = modifier.background(MaterialTheme.colorScheme.background))
    }

    @Composable
    override fun cardBorder(isDark: Boolean): BorderStroke? = null

    @Composable
    override fun NavRailContainer(
        isDark: Boolean,
        modifier: Modifier,
        content: @Composable ColumnScope.() -> Unit,
    ) {
        val shape = androidx.compose.foundation.shape.CircleShape
        Column(
            modifier = modifier
                .clip(shape)
                .background(MiuixTheme.colorScheme.surfaceContainer, shape)
                .padding(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
            content = content,
        )
    }
}
