package io.github.a092devs.nexfusion.ui.liquid

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.fastCoerceAtMost
import androidx.compose.ui.util.fastCoerceIn
import androidx.compose.ui.util.lerp
import dev.blurengine.mrsluffy.compose.blurSurface
import dev.blurengine.mrsluffy.core.BlurGradient
import dev.blurengine.mrsluffy.core.BlurQuality
import io.github.a092devs.nexfusion.ui.designsystem.adaptiveClickable
import io.github.a092devs.nexfusion.ui.theme.LocalLiquidGlassBackdrop
import kotlinx.coroutines.flow.collectLatest
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.blur.blur
import top.yukonga.miuix.kmp.blur.drawBackdrop
import top.yukonga.miuix.kmp.blur.highlight.BloomStroke
import top.yukonga.miuix.kmp.blur.highlight.Highlight
import top.yukonga.miuix.kmp.blur.highlight.LightPosition
import top.yukonga.miuix.kmp.blur.highlight.LightSource
import top.yukonga.miuix.kmp.blur.isRuntimeShaderSupported
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.tanh

/**
 * Luminous spatial stage behind Liquid Glass cards & floating chrome.
 * Uses crisp deep obsidian (Dark/AMOLED) or cool alabaster (Light) with smooth multi-stop
 * aurora glows so frosted cards and floating glass bars visibly shimmer without muddying contrast.
 */
@Composable
fun LiquidGlassAmbientCanvas(
    isDark: Boolean,
    isAmoled: Boolean = false,
    accent: Color = MaterialTheme.colorScheme.primary,
    secondary: Color = MaterialTheme.colorScheme.secondary,
    tertiary: Color = MaterialTheme.colorScheme.tertiary,
    modifier: Modifier = Modifier,
) {
    val baseBg = when {
        isAmoled -> Color.Black
        else -> MaterialTheme.colorScheme.background
    }
    val topGlow = if (isAmoled) 0.30f else if (isDark) 0.42f else 0.24f
    val sideGlow = if (isAmoled) 0.22f else if (isDark) 0.34f else 0.18f
    val lowerGlow = if (isAmoled) 0.18f else if (isDark) 0.28f else 0.16f

    Box(
        modifier = modifier
            .background(baseBg)
            .drawWithCache {
                val w = size.width
                val h = size.height
                val c1 = Offset(w * 0.18f, h * 0.08f)
                val r1 = maxOf(w, h) * 0.54f
                val b1 = Brush.radialGradient(
                    colors = listOf(accent.copy(alpha = topGlow), Color.Transparent),
                    center = c1,
                    radius = r1,
                )
                val c2 = Offset(w * 0.88f, h * 0.26f)
                val r2 = maxOf(w, h) * 0.46f
                val b2 = Brush.radialGradient(
                    colors = listOf(tertiary.copy(alpha = sideGlow), Color.Transparent),
                    center = c2,
                    radius = r2,
                )
                val c3 = Offset(w * 0.35f, h * 0.78f)
                val r3 = maxOf(w, h) * 0.50f
                val b3 = Brush.radialGradient(
                    colors = listOf(accent.copy(alpha = lowerGlow), Color.Transparent),
                    center = c3,
                    radius = r3,
                )
                onDrawBehind {
                    drawCircle(brush = b1, radius = r1, center = c1)
                    drawCircle(brush = b2, radius = r2, center = c2)
                    drawCircle(brush = b3, radius = r3, center = c3)
                }
            },
    )
}

/**
 * Dual-peak specular highlight rim mimicking curved Liquid Glass catching directional light.
 */
@Composable
fun liquidGlassBorderBrush(isDark: Boolean): Brush {
    val cs = MaterialTheme.colorScheme
    return remember(isDark, cs) {
        Brush.linearGradient(
            colors = if (isDark) {
                listOf(
                    Color.White.copy(alpha = 0.42f),
                    Color.White.copy(alpha = 0.08f),
                    Color.White.copy(alpha = 0.24f),
                )
            } else {
                listOf(
                    Color.White.copy(alpha = 0.96f),
                    cs.outlineVariant.copy(alpha = 0.32f),
                    Color.White.copy(alpha = 0.65f),
                )
            },
        )
    }
}

private fun glassSpecularHighlight(isDark: Boolean, highlightTint: Color): Highlight = Highlight(
    width = 1.dp,
    alpha = if (isDark) 0.90f else 1f,
    style = BloomStroke(
        color = highlightTint.copy(alpha = if (isDark) 0.16f else 0.42f),
        innerBlurRadius = 1.8.dp,
        primaryLight = LightSource(
            position = LightPosition(0.5f, -0.35f, -0.08f),
            color = highlightTint,
            intensity = 1f,
        ),
        secondaryLight = LightSource(
            position = LightPosition(0.5f, 0.85f, -0.5f),
            color = highlightTint,
            intensity = 0.4f,
        ),
        dualPeak = true,
    ),
)

@Composable
fun Modifier.liquidGlassChrome(
    shape: Shape,
    isDark: Boolean,
    backdrop: Backdrop? = LocalLiquidGlassBackdrop.current,
    blurRadius: Dp = 20.dp,
    tintAlpha: Float = if (isDark) 0.44f else 0.66f,
    refraction: Boolean = true,
    elevated: Boolean = true,
): Modifier {
    val shaderSupported = isRuntimeShaderSupported()
    val cs = MaterialTheme.colorScheme
    val tintColor = cs.surfaceContainer.copy(alpha = tintAlpha)
    val highlightTint = if (isDark) cs.onSurface else cs.surfaceContainerLowest
    val borderBrush = liquidGlassBorderBrush(isDark)
    val shadowModifier = if (elevated) {
        Modifier.shadow(
            elevation = if (isDark) 14.dp else 10.dp,
            shape = shape,
            ambientColor = cs.scrim.copy(alpha = if (isDark) 0.40f else 0.10f),
            spotColor = cs.scrim.copy(alpha = if (isDark) 0.45f else 0.14f),
        )
    } else Modifier

    val surfaceModifier = if (backdrop != null && shaderSupported) {
        val density = LocalDensity.current
        Modifier.drawBackdrop(
            backdrop = backdrop,
            shape = { shape },
            effects = {
                vibrancy()
                blur(with(density) { blurRadius.toPx() })
                if (refraction) {
                    lens(
                        refractionHeight = with(density) { 10.dp.toPx() },
                        refractionAmount = with(density) { 18.dp.toPx() },
                        chromaticAberration = 0.012f,
                    )
                }
            },
            highlight = { glassSpecularHighlight(isDark, highlightTint) },
            onDrawSurface = {
                drawRect(tintColor)
            },
        )
    } else {
        Modifier
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        cs.surfaceContainer.copy(alpha = (tintAlpha + 0.14f).coerceAtMost(0.92f)),
                        cs.surfaceContainerHigh.copy(alpha = tintAlpha),
                    ),
                ),
            )
    }

    return this
        .then(shadowModifier)
        .then(surfaceModifier)
        .border(
            width = 0.85.dp,
            brush = borderBrush,
            shape = shape,
        )
}

/**
 * Clean floating Liquid Glass header bar (iOS 26 style).
 * Clean title alignment without boxed pill clutter, with optional status badge & glass circular action pills.
 */
@Composable
fun LiquidGlassTopBar(
    title: String,
    isDark: Boolean,
    subtitle: String? = null,
    statusLabel: String? = null,
    statusActive: Boolean? = null,
    navigationIcon: (@Composable () -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = if (isDark) {
                        listOf(
                            Color.Black.copy(alpha = 0.42f),
                            Color.Black.copy(alpha = 0.18f),
                            Color.Transparent,
                        )
                    } else {
                        listOf(
                            Color.White.copy(alpha = 0.72f),
                            Color.White.copy(alpha = 0.30f),
                            Color.Transparent,
                        )
                    },
                ),
            )
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (navigationIcon != null) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .liquidGlassChrome(
                        shape = CircleShape,
                        isDark = isDark,
                        blurRadius = 18.dp,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                navigationIcon()
            }
            Spacer(Modifier.width(12.dp))
        }

        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = title,
                    fontSize = if (subtitle != null) 20.sp else 26.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.4).sp,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (statusLabel != null && statusActive != null) {
                    val dotColor = if (statusActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(dotColor.copy(alpha = if (isDark) 0.18f else 0.14f))
                            .border(0.6.dp, dotColor.copy(alpha = 0.35f), CircleShape)
                            .padding(horizontal = 8.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(dotColor),
                        )
                        Text(
                            text = statusLabel,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = dotColor,
                            maxLines = 1,
                        )
                    }
                }
            }
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        Spacer(Modifier.width(8.dp))
        Row(
            modifier = Modifier
                .defaultMinSize(minWidth = 44.dp, minHeight = 44.dp)
                .liquidGlassChrome(
                    shape = CircleShape,
                    isDark = isDark,
                    blurRadius = 18.dp,
                )
                .padding(2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            content = actions,
        )
    }
}

/**
 * Compact frosted Liquid Glass metric tile for dashboard Bento grids.
 */
@Composable
fun LiquidGlassStatTile(
    value: String,
    label: String,
    icon: ImageVector,
    isDark: Boolean,
    modifier: Modifier = Modifier,
    tint: Color = MaterialTheme.colorScheme.primary,
    onClick: (() -> Unit)? = null,
) {
    LiquidGlassCard(
        modifier = modifier,
        shape = RoundedCornerShape(22.dp),
        isDark = isDark,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        onClick = onClick,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(tint.copy(alpha = if (isDark) 0.22f else 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(16.dp),
                )
            }
            Spacer(Modifier.width(8.dp))
            Text(
                text = value,
                fontSize = if (value.length > 4) 15.5.sp else 20.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * Frosted translucent Liquid Glass card container with top-to-bottom optical sheen
 * and curved specular edge highlights.
 */
@Composable
fun LiquidGlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    isDark: Boolean = isSystemInDarkTheme(),
    contentPadding: PaddingValues = PaddingValues(0.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val fillBrush = remember(isDark, cs) {
        Brush.verticalGradient(
            colors = if (isDark) {
                listOf(
                    Color.White.copy(alpha = 0.16f),
                    Color.White.copy(alpha = 0.06f),
                )
            } else {
                listOf(
                    Color.White.copy(alpha = 0.84f),
                    Color.White.copy(alpha = 0.58f),
                )
            },
        )
    }
    val effectiveBorderBrush = liquidGlassBorderBrush(isDark)
    // Pure GPU frosted glass sheen + diagonal specular rim for locked 120fps scrolling.
    Column(
        modifier = modifier
            .clip(shape)
            .background(fillBrush)
            .border(width = 1.dp, brush = effectiveBorderBrush, shape = shape)
            .then(
                if (onClick != null) {
                    Modifier.adaptiveClickable(
                        onClick = onClick,
                        shape = shape,
                        enableScale = false,
                    )
                } else Modifier,
            )
            .padding(contentPadding),
        content = content,
    )
}

/** Clean uppercase/tracked section header for Liquid Glass groups. */
@Composable
fun LiquidGlassSectionHeader(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text.uppercase(),
        fontSize = 11.5.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.6.sp,
        color = MaterialTheme.colorScheme.primary,
        modifier = modifier.padding(start = 24.dp, end = 24.dp, top = 16.dp, bottom = 6.dp),
    )
}

/** Subtle translucent hairline divider inside Liquid Glass cards. */
@Composable
fun LiquidGlassDivider(isDark: Boolean) {
    HorizontalDivider(
        modifier = Modifier.padding(horizontal = 18.dp),
        thickness = 0.55.dp,
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDark) 0.40f else 0.45f),
    )
}

/**
 * Authentic iOS 26 Liquid Glass toggle switch adapted from Kyant0/AndroidLiquidGlass.
 * Features a crisp luminous capsule thumb that expands and turns into crystal-clear
 * refracting glass with chromatic aberration when pressed or dragged, sliding over a
 * frosted OFF track or vivid color-scheme-matched ON track.
 */
@Composable
fun LiquidGlassToggle(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    isDark: Boolean,
    backdrop: Backdrop? = LocalLiquidGlassBackdrop.current,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val accentColor = cs.primary
    val trackOffColor = lerp(
        cs.surfaceContainerHighest,
        cs.onSurface,
        if (isDark) 0.18f else 0.14f,
    )

    val density = LocalDensity.current
    val isLtr = LocalLayoutDirection.current == LayoutDirection.Ltr
    val dragWidth = with(density) { 22.dp.toPx() }
    val animationScope = rememberCoroutineScope()
    var didDrag by remember { mutableStateOf(false) }
    var fraction by remember { mutableFloatStateOf(if (checked) 1f else 0f) }

    val currentChecked by rememberUpdatedState(checked)
    val currentOnCheckedChange by rememberUpdatedState(onCheckedChange)
    val dampedDragAnimation = remember(animationScope) {
        DampedDragAnimation(
            animationScope = animationScope,
            initialValue = fraction,
            valueRange = 0f..1f,
            visibilityThreshold = 0.001f,
            initialScale = 1f,
            pressedScale = 1.38f,
            onDragStarted = {},
            onDragStopped = {
                if (didDrag) {
                    val next = targetValue >= 0.5f
                    fraction = if (next) 1f else 0f
                    didDrag = false
                    if (next != currentChecked) currentOnCheckedChange(next)
                } else {
                    val next = !currentChecked
                    fraction = if (next) 1f else 0f
                    currentOnCheckedChange(next)
                }
            },
            onDrag = { _, dragAmount ->
                if (!didDrag && abs(dragAmount.x) > 1.5f) didDrag = true
                val delta = dragAmount.x / dragWidth
                fraction = if (isLtr) {
                    (fraction + delta).fastCoerceIn(0f, 1f)
                } else {
                    (fraction - delta).fastCoerceIn(0f, 1f)
                }
            },
        )
    }

    LaunchedEffect(dampedDragAnimation) {
        snapshotFlow { fraction }.collectLatest { dampedDragAnimation.updateValue(it) }
    }
    LaunchedEffect(checked) {
        val target = if (checked) 1f else 0f
        if (target != fraction) {
            fraction = target
            dampedDragAnimation.animateToValue(target)
        }
    }

    val shaderSupported = isRuntimeShaderSupported()
    val isInteracting = dampedDragAnimation.pressProgress > 0.02f

    Box(
        modifier = modifier
            .clip(CircleShape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Switch,
                onClick = { currentOnCheckedChange(!currentChecked) },
            ),
        contentAlignment = Alignment.CenterStart,
    ) {
        val trackBackdrop = if (isInteracting && shaderSupported) rememberLayerBackdrop() else null
        val trackModifier = Modifier
            .then(if (trackBackdrop != null) Modifier.layerBackdrop(trackBackdrop) else Modifier)
            .clip(CircleShape)
            .drawBehind {
                drawRect(lerp(trackOffColor, accentColor, dampedDragAnimation.value))
            }
            .border(
                width = 0.75.dp,
                brush = liquidGlassBorderBrush(isDark),
                shape = CircleShape,
            )
            .size(58.dp, 30.dp)

        Box(trackModifier)

        val thumbModifier = Modifier
            .graphicsLayer {
                val f = dampedDragAnimation.value
                val pad = 3.dp.toPx()
                translationX = if (isLtr) lerp(pad, pad + dragWidth, f) else lerp(-pad, -(pad + dragWidth), f)
            }
            .semantics { role = Role.Switch }
            .then(dampedDragAnimation.modifier)

        val thumbColor = if (isDark) lerp(cs.onSurface, Color.White, 0.92f) else Color.White

        val thumbSurface = if (isInteracting && shaderSupported && trackBackdrop != null) {
            val combinedBackdrop = rememberCombinedBackdrop(backdrop ?: trackBackdrop, trackBackdrop)
            thumbModifier
                .shadow(
                    elevation = if (isDark) 4.dp else 3.dp,
                    shape = CircleShape,
                    ambientColor = cs.scrim.copy(alpha = 0.28f),
                    spotColor = cs.scrim.copy(alpha = 0.35f),
                )
                .drawBackdrop(
                    backdrop = combinedBackdrop,
                    shape = { CircleShape },
                    effects = {
                        val p = dampedDragAnimation.pressProgress
                        lens(
                            refractionHeight = with(density) { 5.dp.toPx() } * p,
                            refractionAmount = with(density) { 10.dp.toPx() } * p,
                            chromaticAberration = 0.025f,
                        )
                    },
                    highlight = {
                        glassSpecularHighlight(isDark = false, highlightTint = Color.White)
                            .copy(alpha = dampedDragAnimation.pressProgress.coerceAtLeast(0.55f))
                    },
                    layerBlock = {
                        scaleX = dampedDragAnimation.scaleX
                        scaleY = dampedDragAnimation.scaleY
                        val v = dampedDragAnimation.velocity / 50f
                        scaleX /= 1f - (v * 0.75f).fastCoerceIn(-0.2f, 0.2f)
                        scaleY *= 1f - (v * 0.25f).fastCoerceIn(-0.2f, 0.2f)
                    },
                    onDrawSurface = {
                        val p = dampedDragAnimation.pressProgress
                        drawRect(thumbColor.copy(alpha = 1f - p * 0.78f))
                    },
                )
        } else {
            thumbModifier
                .graphicsLayer {
                    scaleX = dampedDragAnimation.scaleX
                    scaleY = dampedDragAnimation.scaleY
                }
                .shadow(if (isDark) 4.dp else 3.dp, CircleShape)
                .clip(CircleShape)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(thumbColor, thumbColor.copy(alpha = 0.92f)),
                    ),
                )
                .border(0.6.dp, Color.White.copy(alpha = 0.85f), CircleShape)
        }

        Box(thumbSurface.size(32.dp, 24.dp))
    }
}

/** iOS 26 Liquid Glass Settings row with optional glass leading icon & interactive [LiquidGlassToggle]. */
@Composable
fun LiquidGlassSwitchRow(
    title: String,
    summary: String? = null,
    checked: Boolean,
    isDark: Boolean,
    leadingIcon: ImageVector? = null,
    leadingTint: Color = MaterialTheme.colorScheme.primary,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .adaptiveClickable(onClick = { onCheckedChange(!checked) })
            .padding(horizontal = 16.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (leadingIcon != null) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(leadingTint.copy(alpha = if (isDark) 0.22f else 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = leadingTint,
                    modifier = Modifier.size(18.dp),
                )
            }
            Spacer(Modifier.width(12.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (!summary.isNullOrBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = summary,
                    fontSize = 12.5.sp,
                    lineHeight = 16.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        LiquidGlassToggle(
            checked = checked,
            onCheckedChange = onCheckedChange,
            isDark = isDark,
        )
    }
}

/** iOS 26 Liquid Glass Settings navigation row with optional leading icon & trailing chevron. */
@Composable
fun LiquidGlassArrowRow(
    title: String,
    summary: String? = null,
    isDark: Boolean,
    showArrow: Boolean = true,
    leadingIcon: ImageVector? = null,
    leadingTint: Color = MaterialTheme.colorScheme.primary,
    onClick: (() -> Unit)? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.adaptiveClickable(onClick = onClick) else Modifier)
            .padding(horizontal = 16.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (leadingIcon != null) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(leadingTint.copy(alpha = if (isDark) 0.22f else 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = leadingTint,
                    modifier = Modifier.size(18.dp),
                )
            }
            Spacer(Modifier.width(12.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (!summary.isNullOrBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = summary,
                    fontSize = 12.5.sp,
                    lineHeight = 16.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (showArrow && onClick != null) {
            Spacer(Modifier.width(8.dp))
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

/**
 * Interactive floating Liquid Glass pill button with Kyant0-style elastic deformation.
 */
@Composable
fun LiquidGlassPill(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isDark: Boolean = isSystemInDarkTheme(),
    tint: Color = Color.Unspecified,
    contentPadding: PaddingValues = PaddingValues(horizontal = 18.dp, vertical = 11.dp),
    content: @Composable BoxScope.() -> Unit,
) {
    val scope = rememberCoroutineScope()
    val highlight = remember(scope) { InteractiveHighlight(animationScope = scope) }
    val backdrop = LocalLiquidGlassBackdrop.current
    val shaderSupported = isRuntimeShaderSupported()
    val density = LocalDensity.current

    val highlightTint = if (isDark) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.surfaceContainerLowest
    val pillSurfaceColor = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = if (isDark) 0.56f else 0.76f)
    val baseModifier = if (backdrop != null && shaderSupported) {
        modifier.drawBackdrop(
            backdrop = backdrop,
            shape = { CircleShape },
            effects = {
                vibrancy()
                blur(with(density) { 10.dp.toPx() })
                lens(
                    refractionHeight = with(density) { 10.dp.toPx() },
                    refractionAmount = with(density) { 20.dp.toPx() },
                    chromaticAberration = 0.015f,
                )
            },
            highlight = { glassSpecularHighlight(isDark, highlightTint) },
            layerBlock = {
                val off = highlight.offset
                val p = (off.getDistance() / 40f).fastCoerceIn(0f, 1f)
                val sc = lerp(1f, 1.04f, p)
                val maxOff = size.minDimension
                translationX = maxOff * tanh(0.04f * off.x / maxOff)
                translationY = maxOff * tanh(0.04f * off.y / maxOff)
                val ang = atan2(off.y, off.x)
                scaleX = sc + 0.03f * abs(cos(ang) * off.x / size.maxDimension) * (size.width / size.height).fastCoerceAtMost(1f)
                scaleY = sc + 0.03f * abs(sin(ang) * off.y / size.maxDimension) * (size.height / size.width).fastCoerceAtMost(1f)
            },
            onDrawSurface = {
                if (tint != Color.Unspecified) {
                    drawRect(tint, blendMode = BlendMode.Hue)
                    drawRect(tint.copy(alpha = 0.45f))
                } else {
                    drawRect(pillSurfaceColor)
                }
            },
        )
    } else {
        modifier.liquidGlassChrome(shape = CircleShape, isDark = isDark, backdrop = backdrop)
    }

    Box(
        modifier = baseModifier
            .border(0.85.dp, liquidGlassBorderBrush(isDark), CircleShape)
            .clickable(interactionSource = null, indication = null, role = Role.Button, onClick = onClick)
            .then(highlight.modifier)
            .then(highlight.gestureModifier)
            .padding(contentPadding),
        contentAlignment = Alignment.Center,
        content = content,
    )
}

/**
 * Floating Liquid Glass segmented capsule tabs with animated sliding lens pill indicator.
 */
@Composable
fun LiquidGlassSegmentedTabs(
    tabs: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    isDark: Boolean,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(44.dp)
            .liquidGlassChrome(
                shape = CircleShape,
                isDark = isDark,
                blurRadius = 18.dp,
                tintAlpha = if (isDark) 0.24f else 0.44f,
            )
            .padding(4.dp),
    ) {
        val tabWidth = maxWidth / tabs.size.coerceAtLeast(1)
        val indicatorOffset by animateDpAsState(
            targetValue = tabWidth * selectedIndex,
            animationSpec = spring(dampingRatio = 0.78f, stiffness = 500f),
            label = "glass_seg_offset",
        )
        val indicatorFill = MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (isDark) 0.55f else 0.85f)
        Box(
            modifier = Modifier
                .offset(x = indicatorOffset)
                .width(tabWidth)
                .fillMaxHeight()
                .clip(CircleShape)
                .background(indicatorFill)
                .border(0.7.dp, liquidGlassBorderBrush(isDark), CircleShape),
        )
        Row(modifier = Modifier.fillMaxWidth().fillMaxHeight()) {
            tabs.forEachIndexed { idx, label ->
                val selected = idx == selectedIndex
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .adaptiveClickable(
                            onClick = { onSelect(idx) },
                            shape = CircleShape,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = label,
                        fontSize = 13.5.sp,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        color = if (selected) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
