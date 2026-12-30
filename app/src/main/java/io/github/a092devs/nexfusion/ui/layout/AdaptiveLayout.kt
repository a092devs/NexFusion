package io.github.a092devs.nexfusion.ui.layout

import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Single source of truth for orientation- and width-adaptive layout metrics across NexFusion.
 * Screens consume [LocalAdaptiveLayout] instead of duplicating orientation checks.
 */
@Immutable
data class AdaptiveLayoutMetrics(
    val isLandscape: Boolean,
    val screenWidthDp: Int,
    val isExpanded: Boolean,
    val useSideRail: Boolean,
    val homeGridColumns: Int,
    val readingMaxWidth: Dp,
    val wideContentMaxWidth: Dp,
    val horizontalGutter: Dp,
) {
    companion object {
        val PhonePortrait = AdaptiveLayoutMetrics(
            isLandscape = false,
            screenWidthDp = 412,
            isExpanded = false,
            useSideRail = false,
            homeGridColumns = 1,
            readingMaxWidth = Dp.Unspecified,
            wideContentMaxWidth = 840.dp,
            horizontalGutter = 16.dp,
        )
    }
}

val LocalAdaptiveLayout = staticCompositionLocalOf { AdaptiveLayoutMetrics.PhonePortrait }

@Composable
fun ProvideAdaptiveLayout(content: @Composable () -> Unit) {
    val config = LocalConfiguration.current
    val isLandscape = config.orientation == Configuration.ORIENTATION_LANDSCAPE
    val widthDp = config.screenWidthDp
    val metrics = remember(isLandscape, widthDp) {
        val isExpanded = widthDp >= 600
        val useSideRail = isLandscape && widthDp >= 600
        val homeGridColumns = if (isLandscape && widthDp >= 720) 2 else 1
        AdaptiveLayoutMetrics(
            isLandscape = isLandscape,
            screenWidthDp = widthDp,
            isExpanded = isExpanded,
            useSideRail = useSideRail,
            homeGridColumns = homeGridColumns,
            readingMaxWidth = if (isLandscape) 680.dp else Dp.Unspecified,
            wideContentMaxWidth = if (isLandscape) 1040.dp else 840.dp,
            horizontalGutter = if (isLandscape && widthDp >= 840) 24.dp else 16.dp,
        )
    }
    CompositionLocalProvider(LocalAdaptiveLayout provides metrics) {
        content()
    }
}
