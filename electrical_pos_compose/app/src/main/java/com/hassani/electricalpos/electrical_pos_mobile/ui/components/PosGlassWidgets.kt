package com.hassani.electricalpos.electrical_pos_mobile.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hassani.electricalpos.electrical_pos_mobile.theme.LocalPosSemanticColors
import com.kyant.capsule.ContinuousRoundedRectangle
import io.github.neoruaa.glasmio.core.GlasmioTheme
import io.github.neoruaa.glasmio.glass.GlassEmphasis
import io.github.neoruaa.glasmio.glass.GlassSurface
import io.github.neoruaa.glasmio.icons.SfIcon
import kotlinx.coroutines.delay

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
    val bg = if (selected) semantic.accent else if (semantic.isDark) Color.White.copy(alpha = 0.08f) else Color(0x14747480)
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
            delay(2600L)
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
                modifier = Modifier
                    .padding(horizontal = 16.dp, vertical = 12.dp),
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
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = GlasmioTheme.typography.bodyMedium.copy(
                color = if (bold) colors.content else colors.secondaryContent,
                fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
            ),
        )
        Text(
            text = value,
            style = semantic.tabularStyle.copy(
                fontSize = if (bold) 16.sp else 14.sp,
                fontWeight = if (bold) FontWeight.Bold else FontWeight.SemiBold,
                color = valueColor,
            ),
        )
    }
}
