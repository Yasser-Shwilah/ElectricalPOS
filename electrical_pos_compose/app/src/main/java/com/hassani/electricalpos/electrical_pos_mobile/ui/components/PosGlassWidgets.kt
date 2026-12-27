package com.hassani.electricalpos.electrical_pos_mobile.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hassani.electricalpos.electrical_pos_mobile.theme.LocalPosSemanticColors
import com.kyant.capsule.ContinuousRoundedRectangle
import io.github.neoruaa.glasmio.core.GlasmioTheme
import io.github.neoruaa.glasmio.glass.GlassEmphasis
import io.github.neoruaa.glasmio.glass.GlassSurface
import io.github.neoruaa.glasmio.icons.SfIcon
import kotlinx.coroutines.delay

/**
 * Lightweight frosted card designed for scrolling content inside LazyColumn.
 * Visually mirrors Glasmio's Liquid Glass material (continuous corners, top-lit
 * specular hairline rim, subtle translucent surface) while avoiding per-frame
 * nested AGSL offscreen render-target passes during 120Hz scrolling.
 */
@Composable
fun PosFrostedCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 24.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    val semantic = LocalPosSemanticColors.current
    val isDark = semantic.isDark
    val reduce = GlasmioTheme.appearance.reduceTransparency
    val shape = remember(cornerRadius) { ContinuousRoundedRectangle(cornerRadius) }

    val fillBrush = remember(isDark, reduce) {
        if (reduce) {
            val solid = if (isDark) Color(0xFF1A1E26) else Color.White
            Brush.verticalGradient(listOf(solid, solid))
        } else if (isDark) {
            Brush.verticalGradient(
                listOf(Color(0xD8202631), Color(0xC8141820)),
            )
        } else {
            Brush.verticalGradient(
                listOf(Color(0xF0FFFFFF), Color(0xDCF6F8FC)),
            )
        }
    }

    val borderBrush = remember(isDark) {
        if (isDark) {
            Brush.verticalGradient(
                listOf(Color(0x36FFFFFF), Color(0x10FFFFFF), Color(0x18FFFFFF)),
            )
        } else {
            Brush.verticalGradient(
                listOf(Color(0xCCFFFFFF), Color(0x1E0F172A), Color(0x140F172A)),
            )
        }
    }

    Column(
        modifier = modifier
            .clip(shape)
            .background(fillBrush)
            .border(0.75.dp, borderBrush, shape),
        content = content,
    )
}

/**
 * Grouped-list item card wrapper for lazy lists (itemsIndexed), keeping rounded
 * corners only on top/bottom items with hairline separators between rows so
 * hundreds of products scroll at locked 120fps.
 */
@Composable
fun PosLazyGroupedCardItem(
    isFirst: Boolean,
    isLast: Boolean,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val semantic = LocalPosSemanticColors.current
    val isDark = semantic.isDark
    val colors = GlasmioTheme.colors
    val reduce = GlasmioTheme.appearance.reduceTransparency
    val r = 24.dp
    val shape = remember(isFirst, isLast) {
        ContinuousRoundedRectangle(
            topStart = if (isFirst) r else 0.dp,
            topEnd = if (isFirst) r else 0.dp,
            bottomStart = if (isLast) r else 0.dp,
            bottomEnd = if (isLast) r else 0.dp,
        )
    }
    val bgColor = when {
        reduce && isDark -> Color(0xFF1A1E26)
        reduce -> Color.White
        isDark -> Color(0xD2181C24)
        else -> Color(0xEBFFFFFF)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(bgColor)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
    ) {
        if (!isFirst) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 68.dp, end = 16.dp)
                    .height(0.6.dp)
                    .background(colors.separator.copy(alpha = if (isDark) 0.55f else 0.45f)),
            )
        }
        content()
    }
}

@Composable
fun GlassStatusPill(
    text: String,
    tint: Color,
    background: Color,
    modifier: Modifier = Modifier,
    systemName: String? = null,
) {
    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(background)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        if (systemName != null) {
            SfIcon(systemName = systemName, contentDescription = null, tint = tint, size = 12.dp)
        }
        Text(
            text = text,
            style = GlasmioTheme.typography.labelSmall.copy(
                color = tint,
                fontWeight = FontWeight.SemiBold,
                fontFeatureSettings = "tnum",
                lineHeight = 16.sp,
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun GlassCategoryChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = GlasmioTheme.colors
    val semantic = LocalPosSemanticColors.current
    val bg = if (selected) semantic.accent else if (semantic.isDark) Color.White.copy(alpha = 0.09f) else Color(0x14747480)
    val fg = if (selected) Color.White else colors.content

    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(bg)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = GlasmioTheme.typography.labelMedium.copy(
                color = fg,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                lineHeight = 18.sp,
            ),
            maxLines = 1,
        )
    }
}

@Composable
fun GlassIconBadge(
    systemName: String,
    tint: Color,
    background: Color,
    modifier: Modifier = Modifier,
    sizeDp: Int = 38,
) {
    Box(
        modifier = modifier
            .size(sizeDp.dp)
            .clip(ContinuousRoundedRectangle((sizeDp * 0.30f).dp))
            .background(background),
        contentAlignment = Alignment.Center,
    ) {
        SfIcon(
            systemName = systemName,
            contentDescription = null,
            tint = tint,
            size = (sizeDp * 0.50f).dp,
        )
    }
}

@Composable
fun GlassFloatingToast(
    message: String?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LaunchedEffect(message) {
        if (message != null) {
            delay(2500L)
            onDismiss()
        }
    }

    AnimatedVisibility(
        visible = message != null,
        enter = slideInVertically { -it } + fadeIn(),
        exit = slideOutVertically { -it } + fadeOut(),
        modifier = modifier
            .statusBarsPadding()
            .padding(top = 10.dp, start = 18.dp, end = 18.dp),
    ) {
        val colors = GlasmioTheme.colors
        val semantic = LocalPosSemanticColors.current
        GlassSurface(
            shape = CircleShape,
            emphasis = GlassEmphasis.Regular,
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onDismiss),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SfIcon(
                    systemName = "checkmark.circle.fill",
                    contentDescription = null,
                    tint = semantic.accent,
                    size = 18.dp,
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = message.orEmpty(),
                    style = GlasmioTheme.typography.bodyMedium.copy(
                        color = colors.content,
                        fontWeight = FontWeight.Medium,
                        fontSize = 13.5.sp,
                        lineHeight = 20.sp,
                    ),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
fun SummaryMetricRow(
    label: String,
    value: String,
    valueColor: Color = GlasmioTheme.colors.content,
    bold: Boolean = false,
) {
    val colors = GlasmioTheme.colors
    val semantic = LocalPosSemanticColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = GlasmioTheme.typography.bodyMedium.copy(
                color = if (bold) colors.content else colors.secondaryContent,
                fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
                lineHeight = 21.sp,
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = value,
            style = semantic.tabularStyle.copy(
                fontSize = if (bold) 16.sp else 14.sp,
                fontWeight = if (bold) FontWeight.Bold else FontWeight.SemiBold,
                color = valueColor,
                lineHeight = 22.sp,
            ),
            maxLines = 1,
        )
    }
}
