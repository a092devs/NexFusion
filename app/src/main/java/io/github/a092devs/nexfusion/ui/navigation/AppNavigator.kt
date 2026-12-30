package io.github.a092devs.nexfusion.ui.navigation

import androidx.activity.BackEventCompat
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.a092devs.nexfusion.ui.designsystem.LocalDesignSystem
import io.github.a092devs.nexfusion.ui.designsystem.adaptiveClickable
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Retained 2-tier navigation host inspired by native iOS/MIUIX push stacks:
 * - [baseContent] stays mounted continuously so Back pops at GPU speed with zero recomposition.
 * - [detailContent] slides in as a solid opaque layer with live Predictive Back edge scrubbing.
 *
 * Uses [NonCancellable] on cancel so aborting a back swipe midway ALWAYS springs back to 0 offset
 * instead of freezing half-open with a gap along the left edge.
 */
@Composable
fun AdaptiveDetailHost(
    activeDetailKey: String?,
    renderedDetailKey: String?,
    onDetailClosed: () -> Unit,
    isDark: Boolean,
    isAmoled: Boolean,
    baseContent: @Composable () -> Unit,
    detailContent: @Composable (key: String, onClose: () -> Unit) -> Unit,
) {
    val designSystem = LocalDesignSystem.current
    val canvasBg = MaterialTheme.colorScheme.background
    val detailTransition = remember { Animatable(if (activeDetailKey != null) 1f else 0f) }
    // +1f = swipe from left edge (left-to-right), -1f = swipe from right edge (right-to-left)
    var swipeDirection by remember { mutableFloatStateOf(1f) }
    val coroutineScope = rememberCoroutineScope()
    val detailAnimSpec = remember {
        spring<Float>(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = 700f,
            visibilityThreshold = 0.001f,
        )
    }

    // Drive forward push animation whenever a new detail key becomes active.
    LaunchedEffect(activeDetailKey) {
        if (activeDetailKey != null) {
            swipeDirection = 1f
            detailTransition.animateTo(1f, detailAnimSpec)
        } else if (detailTransition.value > 0f) {
            detailTransition.animateTo(0f, detailAnimSpec)
            onDetailClosed()
        }
    }

    val closeWithAnimation: () -> Unit = {
        swipeDirection = 1f
        coroutineScope.launch {
            detailTransition.animateTo(0f, detailAnimSpec)
            onDetailClosed()
        }
    }

    PredictiveBackHandler(enabled = activeDetailKey != null) { progress: Flow<BackEventCompat> ->
        try {
            progress.collect { backEvent ->
                swipeDirection = if (backEvent.swipeEdge == BackEventCompat.EDGE_RIGHT) -1f else 1f
                detailTransition.snapTo((1f - backEvent.progress).coerceIn(0f, 1f))
            }
            // Committed back gesture: finish smoothly with no-bounce medium-low spring.
            detailTransition.animateTo(0f, detailAnimSpec)
            onDetailClosed()
        } catch (_: CancellationException) {
            // Cancelled mid-swipe: MUST run under NonCancellable or cancellation aborts animateTo.
            withContext(NonCancellable) {
                detailTransition.animateTo(1f, detailAnimSpec)
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Tier 1: Retained base layer — stays full-bleed edge-to-edge with gentle parallax (never shrinks into a box).
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val p = detailTransition.value
                    if (p > 0f) {
                        translationX = -size.width * 0.18f * p * swipeDirection
                    }
                },
        ) {
            baseContent()
        }

        // Clean soft scrim veil between base and outgoing detail layer (no heavy blur distortion).
        if (detailTransition.value > 0f || activeDetailKey != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawBehind {
                        val p = detailTransition.value
                        val veilColor = if (designSystem.isLiquidGlass) {
                            val a = io.github.a092devs.nexfusion.ui.liquid.LiquidGlassTokens.backVeilTintAlpha(p)
                            if (isDark) Color.Black.copy(alpha = a) else Color.White.copy(alpha = a)
                        } else {
                            Color.Black.copy(alpha = 0.24f * p)
                        }
                        if (p > 0.005f) drawRect(veilColor)
                    }
                    .then(
                        if (activeDetailKey != null) {
                            Modifier.clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = {},
                            )
                        } else {
                            Modifier
                        },
                    ),
            )
        }

        // Tier 2: Full-bleed 1:1 gesture-following detail screen (zero back arrow, zero squarish shrink,
        // pure GPU translationX inside graphicsLayer for locked 120fps).
        renderedDetailKey?.let { key ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val p = detailTransition.value
                        val backAmt = (1f - p).coerceIn(0f, 1f)
                        translationX = size.width * backAmt * swipeDirection
                        shadowElevation = if (backAmt > 0.004f) 18.dp.toPx() else 0f
                    }
                    .background(canvasBg),
                contentAlignment = Alignment.TopCenter,
            ) {
                designSystem.AmbientBackground(
                    isDark = isDark,
                    isAmoled = isAmoled,
                    modifier = Modifier.fillMaxSize(),
                )
                detailContent(key, closeWithAnimation)
            }
        }
    }
}

data class SideRailItem(
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val badgeCount: Int = 0,
)

/**
 * Compact, vertically centered side navigation rail for landscape screens.
 * Supports smooth spring-sliding capsule animation for Liquid Glass and floating MIUIX modes,
 * plus clean pill styling in Material You.
 */
@Composable
fun AdaptiveSideNavRail(
    items: List<SideRailItem>,
    selectedIndex: Int,
    onSelected: (Int) -> Unit,
    isDark: Boolean,
    isFloating: Boolean = true,
    enableDragSlide: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val designSystem = LocalDesignSystem.current
    val cs = MaterialTheme.colorScheme
    val itemHeight = 58.dp
    val itemSpacing = 4.dp
    val stepDp = itemHeight + itemSpacing
    val density = LocalDensity.current
    val stepPx = with(density) { stepDp.toPx() }
    val maxIndex = (items.size - 1).coerceAtLeast(0)
    val coroutineScope = rememberCoroutineScope()
    val dragOffsetPx = remember { Animatable(selectedIndex.coerceIn(0, maxIndex) * stepPx) }
    var isDragging by remember { androidx.compose.runtime.mutableStateOf(false) }

    LaunchedEffect(selectedIndex, stepPx) {
        if (!isDragging) {
            dragOffsetPx.animateTo(
                targetValue = selectedIndex.coerceIn(0, maxIndex) * stepPx,
                animationSpec = spring(
                    dampingRatio = 0.85f,
                    stiffness = 620f,
                ),
            )
        }
    }

    // Pure concentric stadium capsule matching the outer NavRailContainer CircleShape identically.
    val railShape = CircleShape
    val showFloatingPill = designSystem.isLiquidGlass || (designSystem.usesMiuix && isFloating)
    val railElevation = if (showFloatingPill) 8.dp else 0.dp

    Box(
        modifier = modifier
            .fillMaxHeight()
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Start + WindowInsetsSides.Vertical))
            .padding(start = 12.dp, top = 12.dp, bottom = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .then(
                    if (railElevation > 0.dp) {
                        Modifier.shadow(
                            elevation = railElevation,
                            shape = railShape,
                            spotColor = Color.Black.copy(alpha = if (isDark) 0.24f else 0.12f),
                            ambientColor = Color.Black.copy(alpha = if (isDark) 0.12f else 0.06f),
                        )
                    } else {
                        Modifier
                    },
                ),
        ) {
            designSystem.NavRailContainer(
                isDark = isDark,
                modifier = Modifier.width(68.dp),
            ) {
                Box(
                    modifier = Modifier
                        .width(56.dp)
                        .then(
                            if (enableDragSlide && items.size > 1) {
                                Modifier.pointerInput(items.size, stepPx) {
                                    detectVerticalDragGestures(
                                        onDragStart = { isDragging = true },
                                        onDragEnd = {
                                            isDragging = false
                                            val snapped = (dragOffsetPx.value / stepPx).toInt().coerceIn(0, maxIndex)
                                            val rounded = kotlin.math.round(dragOffsetPx.value / stepPx).toInt().coerceIn(0, maxIndex)
                                            val targetIdx = if (rounded in 0..maxIndex) rounded else snapped
                                            onSelected(targetIdx)
                                            coroutineScope.launch {
                                                dragOffsetPx.animateTo(
                                                    targetValue = targetIdx * stepPx,
                                                    animationSpec = spring(
                                                        dampingRatio = 0.85f,
                                                        stiffness = 620f,
                                                    ),
                                                )
                                            }
                                        },
                                        onDragCancel = {
                                            isDragging = false
                                            coroutineScope.launch {
                                                dragOffsetPx.animateTo(
                                                    targetValue = selectedIndex.coerceIn(0, maxIndex) * stepPx,
                                                    animationSpec = spring(
                                                        dampingRatio = 0.85f,
                                                        stiffness = 620f,
                                                    ),
                                                )
                                            }
                                        },
                                        onVerticalDrag = { _, dragAmount ->
                                            coroutineScope.launch {
                                                val next = (dragOffsetPx.value + dragAmount).coerceIn(0f, maxIndex * stepPx)
                                                dragOffsetPx.snapTo(next)
                                            }
                                        },
                                    )
                                }
                            } else {
                                Modifier
                            },
                        ),
                ) {
                    // Concentric CircleShape sliding pill indicator (supports both tap & vertical drag!)
                    val pillShape = CircleShape
                    val indicatorBrush = when {
                        designSystem.isLiquidGlass -> Brush.verticalGradient(
                            if (isDark) {
                                listOf(Color.White.copy(alpha = 0.22f), cs.primary.copy(alpha = 0.26f))
                            } else {
                                listOf(Color.White.copy(alpha = 0.92f), cs.primary.copy(alpha = 0.18f))
                            },
                        )
                        showFloatingPill -> Brush.verticalGradient(
                            listOf(
                                cs.primary.copy(alpha = if (isDark) 0.26f else 0.16f),
                                cs.primary.copy(alpha = if (isDark) 0.20f else 0.12f),
                            ),
                        )
                        else -> Brush.verticalGradient(
                            listOf(cs.secondaryContainer, cs.secondaryContainer),
                        )
                    }
                    Box(
                        modifier = Modifier
                            .graphicsLayer {
                                translationY = dragOffsetPx.value
                                val lift = if (isDragging) 1.07f else 1f
                                scaleX = lift
                                scaleY = lift
                            }
                            .width(56.dp)
                            .height(itemHeight)
                            .clip(pillShape)
                            .background(indicatorBrush, pillShape)
                            .then(
                                if (designSystem.isLiquidGlass) {
                                    Modifier.border(
                                        width = 0.7.dp,
                                        color = if (isDark) Color.White.copy(alpha = 0.28f) else Color.White.copy(alpha = 0.85f),
                                        shape = pillShape,
                                    )
                                } else {
                                    Modifier
                                },
                            ),
                    )

                    Column(
                        verticalArrangement = Arrangement.spacedBy(itemSpacing),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        items.forEachIndexed { index, item ->
                            val selected = index == selectedIndex
                            val fg by animateColorAsState(
                                targetValue = when {
                                    selected && designSystem.isLiquidGlass -> cs.primary
                                    selected && !designSystem.usesMiuix -> cs.onSecondaryContainer
                                    selected -> cs.primary
                                    else -> cs.onSurfaceVariant
                                },
                                label = "side_rail_fg",
                            )
                            Column(
                                modifier = Modifier
                                    .width(56.dp)
                                    .height(itemHeight)
                                    .adaptiveClickable(
                                        onClick = { onSelected(index) },
                                        shape = CircleShape,
                                        enableScale = false,
                                    ),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                            ) {
                                Box {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = stringResource(item.labelRes),
                                        tint = fg,
                                        modifier = Modifier.size(22.dp),
                                    )
                                    if (item.badgeCount > 0) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .offset(x = 6.dp, y = (-4).dp)
                                                .size(16.dp)
                                                .clip(CircleShape)
                                                .background(cs.primary),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Text(
                                                text = if (item.badgeCount > 9) "9+" else item.badgeCount.toString(),
                                                color = cs.onPrimary,
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold,
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = stringResource(item.labelRes),
                                    color = fg,
                                    fontSize = 10.5.sp,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
