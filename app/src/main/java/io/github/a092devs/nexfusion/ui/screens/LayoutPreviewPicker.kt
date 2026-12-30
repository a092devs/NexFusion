package io.github.a092devs.nexfusion.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.a092devs.nexfusion.ui.designsystem.adaptiveClickable
import io.github.a092devs.nexfusion.updates.AppPreferenceNames

/**
 * Interactive visual layout selector displaying mini-wireframe mockups for
 * Standard, Compact, and Grid app list modes so users clearly see each layout before choosing.
 */
@Composable
fun LayoutPreviewRow(
    selectedMode: String,
    isDark: Boolean,
    onSelectMode: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        LayoutPreviewCard(
            title = "Standard",
            mode = AppPreferenceNames.APP_LIST_STANDARD,
            selected = selectedMode == AppPreferenceNames.APP_LIST_STANDARD,
            isDark = isDark,
            onClick = { onSelectMode(AppPreferenceNames.APP_LIST_STANDARD) },
            modifier = Modifier.weight(1f),
        )
        LayoutPreviewCard(
            title = "Compact",
            mode = AppPreferenceNames.APP_LIST_COMPACT,
            selected = selectedMode == AppPreferenceNames.APP_LIST_COMPACT,
            isDark = isDark,
            onClick = { onSelectMode(AppPreferenceNames.APP_LIST_COMPACT) },
            modifier = Modifier.weight(1f),
        )
        LayoutPreviewCard(
            title = "Grid",
            mode = AppPreferenceNames.APP_LIST_GRID,
            selected = selectedMode == AppPreferenceNames.APP_LIST_GRID,
            isDark = isDark,
            onClick = { onSelectMode(AppPreferenceNames.APP_LIST_GRID) },
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun LayoutPreviewCard(
    title: String,
    mode: String,
    selected: Boolean,
    isDark: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(18.dp)
    val borderColor by animateColorAsState(
        targetValue = if (selected) cs.primary else cs.outlineVariant.copy(alpha = if (isDark) 0.35f else 0.50f),
        animationSpec = spring(stiffness = 450f),
        label = "layout_border",
    )
    val bgColor by animateColorAsState(
        targetValue = when {
            selected -> cs.primary.copy(alpha = if (isDark) 0.18f else 0.10f)
            isDark -> Color.White.copy(alpha = 0.06f)
            else -> cs.surfaceContainerLow
        },
        animationSpec = spring(stiffness = 450f),
        label = "layout_bg",
    )

    Column(
        modifier = modifier
            .clip(shape)
            .background(bgColor, shape)
            .border(width = if (selected) 1.6.dp else 0.9.dp, color = borderColor, shape = shape)
            .adaptiveClickable(onClick = onClick, shape = shape, enableScale = true, pressedScale = 0.96f)
            .padding(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // Wireframe preview viewport
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(if (isDark) Color.Black.copy(alpha = 0.30f) else Color.White.copy(alpha = 0.72f))
                .padding(6.dp),
            contentAlignment = Alignment.Center,
        ) {
            val lineColor = cs.onSurface.copy(alpha = 0.24f)
            val accentBlock = cs.primary.copy(alpha = if (selected) 0.80f else 0.45f)
            when (mode) {
                AppPreferenceNames.APP_LIST_COMPACT -> {
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        repeat(3) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(14.dp)
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(cs.surfaceContainerHighest.copy(alpha = 0.65f))
                                    .padding(horizontal = 4.dp),
                            ) {
                                Box(Modifier.size(8.dp).clip(CircleShape).background(accentBlock))
                                Box(Modifier.weight(1f).height(4.dp).clip(CircleShape).background(lineColor))
                            }
                        }
                    }
                }
                AppPreferenceNames.APP_LIST_GRID -> {
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        repeat(2) {
                            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                repeat(2) {
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(23.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(cs.surfaceContainerHighest.copy(alpha = 0.65f))
                                            .padding(4.dp),
                                        verticalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Box(Modifier.size(7.dp).clip(RoundedCornerShape(2.dp)).background(accentBlock))
                                        Box(Modifier.fillMaxWidth(0.75f).height(3.dp).clip(CircleShape).background(lineColor))
                                    }
                                }
                            }
                        }
                    }
                }
                else -> {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        repeat(2) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(22.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(cs.surfaceContainerHighest.copy(alpha = 0.65f))
                                    .padding(horizontal = 5.dp),
                            ) {
                                Box(Modifier.size(11.dp).clip(RoundedCornerShape(3.dp)).background(accentBlock))
                                Column(verticalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.weight(1f)) {
                                    Box(Modifier.fillMaxWidth(0.8f).height(4.dp).clip(CircleShape).background(lineColor))
                                    Box(Modifier.fillMaxWidth(0.5f).height(3.dp).clip(CircleShape).background(lineColor.copy(alpha = 0.55f)))
                                }
                            }
                        }
                    }
                }
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = title,
                fontSize = 12.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) cs.primary else cs.onSurface,
            )
            if (selected) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = cs.primary,
                    modifier = Modifier.size(13.dp),
                )
            }
        }
    }
}
