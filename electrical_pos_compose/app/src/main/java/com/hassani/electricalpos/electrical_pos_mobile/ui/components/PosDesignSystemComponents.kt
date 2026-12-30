package com.hassani.electricalpos.electrical_pos_mobile.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hassani.electricalpos.electrical_pos_mobile.core.LocalReducedMotion
import com.hassani.electricalpos.electrical_pos_mobile.core.PosMotion
import com.hassani.electricalpos.electrical_pos_mobile.core.posPressScale
import com.hassani.electricalpos.electrical_pos_mobile.theme.LocalPosSemanticColors
import com.hassani.electricalpos.electrical_pos_mobile.theme.PosRadii
import com.hassani.electricalpos.electrical_pos_mobile.theme.PosSpacing
import com.kyant.capsule.ContinuousRoundedRectangle
import io.github.neoruaa.glasmio.core.GlasmioTheme
import io.github.neoruaa.glasmio.icons.SfIcon

/**
 * Unified, accessible, theme-aware Liquid Glass filter/action chip.
 * Replaces duplicated inline chip boxes across Dashboard, Drill-down sheets, and Charts.
 */
@Composable
fun PosGlassChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingSystemName: String? = null,
    accentColor: Color? = null,
    horizontalPadding: Dp = 12.dp,
    verticalPadding: Dp = 6.dp,
    fontSizeSp: Float = 11.5f,
    useSubtleSurface: Boolean = false,
) {
    val colors = GlasmioTheme.colors
    val semantic = LocalPosSemanticColors.current
    val reduced = LocalReducedMotion.current
    val interaction = remember { MutableInteractionSource() }
    val activeAccent = accentColor ?: semantic.accent

    val bg by animateColorAsState(
        targetValue = when {
            selected -> activeAccent
            useSubtleSurface -> semantic.glass.chipSurfaceSubtle
            else -> semantic.glass.chipSurface
        },
        animationSpec = PosMotion.colorSpec(reducedMotion = reduced),
        label = "pos_glass_chip_bg",
    )
    val fg by animateColorAsState(
        targetValue = if (selected) Color.White else colors.content,
        animationSpec = PosMotion.colorSpec(reducedMotion = reduced),
        label = "pos_glass_chip_fg",
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) Color.Transparent else semantic.glass.chipBorder,
        animationSpec = PosMotion.colorSpec(reducedMotion = reduced),
        label = "pos_glass_chip_border",
    )

    Row(
        modifier = modifier
            .semantics {
                this.role = Role.Button
                this.selected = selected
            }
            .posPressScale(pressedScale = 0.94f, interactionSource = interaction)
            .clip(CircleShape)
            .background(bg)
            .border(0.7.dp, borderColor, CircleShape)
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick,
            )
            .padding(horizontal = horizontalPadding, vertical = verticalPadding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        if (leadingSystemName != null) {
            SfIcon(
                systemName = leadingSystemName,
                contentDescription = null,
                tint = fg,
                size = 11.dp,
            )
        }
        Text(
            text = label,
            style = GlasmioTheme.typography.labelSmall.copy(
                color = fg,
                fontSize = fontSizeSp.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                lineHeight = (fontSizeSp + 4f).sp,
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * Unified glass segmented tab strip with a spring-animated sliding frosted thumb.
 * Fully RTL-aware via Compose's directional `offset(x = ...)` and exposes `Role.Tab` semantics.
 */
@Composable
fun <T> PosGlassSegmentedTabs(
    items: List<T>,
    selectedItem: T,
    labelProvider: (T) -> String,
    onSelected: (T) -> Unit,
    modifier: Modifier = Modifier,
    badgeCountProvider: ((T) -> Int)? = null,
    height: Dp = 42.dp,
) {
    if (items.isEmpty()) return
    val colors = GlasmioTheme.colors
    val semantic = LocalPosSemanticColors.current
    val reduced = LocalReducedMotion.current
    val selectedIndex = items.indexOf(selectedItem).coerceAtLeast(0)

    val trackShape = remember { ContinuousRoundedRectangle(PosRadii.md) }
    val thumbShape = remember { ContinuousRoundedRectangle(PosRadii.sm - 1.dp) }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(trackShape)
            .background(semantic.glass.trackSurface)
            .border(0.7.dp, semantic.glass.trackBorder, trackShape)
            .padding(3.dp),
    ) {
        val segmentWidth = maxWidth / items.size
        val thumbOffset by animateDpAsState(
            targetValue = segmentWidth * selectedIndex,
            animationSpec = PosMotion.snappy(reduced),
            label = "seg_thumb_offset",
        )

        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .width(segmentWidth)
                .fillMaxHeight()
                .clip(thumbShape)
                .background(semantic.glass.thumbSurface)
                .border(
                    width = 0.65.dp,
                    color = if (semantic.isDark) semantic.accent.copy(alpha = 0.36f) else semantic.glass.borderSubtle,
                    shape = thumbShape,
                ),
        )

        Row(modifier = Modifier.fillMaxSize()) {
            items.forEach { item ->
                val isSel = item == selectedItem
                val textColor by animateColorAsState(
                    targetValue = when {
                        isSel && semantic.isDark -> Color.White
                        isSel -> semantic.accent
                        else -> colors.secondaryContent
                    },
                    animationSpec = PosMotion.colorSpec(reducedMotion = reduced),
                    label = "seg_label_color",
                )
                val badgeCount = badgeCountProvider?.invoke(item) ?: 0
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .semantics {
                            role = Role.Tab
                            selected = isSel
                        }
                        .clip(thumbShape)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) {
                            onSelected(item)
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(PosSpacing.xxs),
                    ) {
                        Text(
                            text = labelProvider(item),
                            style = GlasmioTheme.typography.labelMedium.copy(
                                fontSize = 12.sp,
                                fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                                color = textColor,
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (badgeCount > 0) {
                            Box(
                                modifier = Modifier
                                    .size(16.dp)
                                    .clip(CircleShape)
                                    .background(semantic.warning),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = badgeCount.toString(),
                                    style = semantic.tabularStyle.copy(
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                    ),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Reusable spring-animated expandable glass card supporting progressive disclosure
 * with accessible expanded/collapsed state descriptions and chevron rotation.
 */
@Composable
fun PosAnimatedExpandable(
    title: String,
    subtitle: String? = null,
    expanded: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    leading: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val colors = GlasmioTheme.colors
    val reduced = LocalReducedMotion.current
    val rotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = PosMotion.snappy(reduced),
        label = "expand_chevron_rot",
    )

    PosFrostedCard(modifier = modifier.fillMaxWidth(), cornerRadius = PosRadii.cardCompact) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics {
                        role = Role.Button
                        stateDescription = if (expanded) "مفتوح" else "مغلق"
                    }
                    .clickable(onClick = onToggle)
                    .padding(horizontal = PosSpacing.lg, vertical = PosSpacing.md + 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(PosSpacing.md),
            ) {
                if (leading != null) leading()
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = GlasmioTheme.typography.titleSmall.copy(
                            color = colors.content,
                            fontWeight = FontWeight.Bold,
                            lineHeight = 20.sp,
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (!subtitle.isNullOrBlank()) {
                        Text(
                            text = subtitle,
                            style = GlasmioTheme.typography.bodySmall.copy(
                                color = colors.secondaryContent,
                                lineHeight = 17.sp,
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                SfIcon(
                    systemName = "chevron.down",
                    contentDescription = null,
                    tint = colors.secondaryContent,
                    size = 13.dp,
                    modifier = Modifier.graphicsLayer { rotationZ = rotation },
                )
            }
            AnimatedVisibility(
                visible = expanded,
                enter = PosMotion.expandEnter(reduced),
                exit = PosMotion.expandExit(reduced),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            start = PosSpacing.lg,
                            end = PosSpacing.lg,
                            bottom = PosSpacing.lg,
                        ),
                ) {
                    content()
                }
            }
        }
    }
}
