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
import androidx.compose.ui.graphics.Brush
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
import io.github.neoruaa.glasmio.core.GlasmioTheme
import io.github.neoruaa.glasmio.glass.GlassEmphasis
import io.github.neoruaa.glasmio.glass.GlassSurface
import io.github.neoruaa.glasmio.glass.LocalGlassBackdrop
import io.github.neoruaa.glasmio.icons.SfIcon
import io.github.neoruaa.glasmio.ui.GlasmioSegmentedControl

/**
 * Unified, accessible, theme-aware Liquid Glass filter/action chip.
 *
 * Defaults to a zero-shader optical Liquid Glass capsule (translucent vertical fill +
 * crisp top-lit specular hairline rim) so horizontal rows and scrolling `LazyColumn`s
 * glide at locked 120fps without spawning 8–16 simultaneous AGSL refraction passes.
 * Standalone CTAs can opt into live [GlassSurface] refraction via [useLiveGlass] = true.
 */
@Composable
fun PosGlassChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingSystemName: String? = null,
    accentColor: Color? = null,
    horizontalPadding: Dp = 13.dp,
    verticalPadding: Dp = 6.5.dp,
    fontSizeSp: Float = 11.5f,
    useSubtleSurface: Boolean = false,
    useLiveGlass: Boolean = false,
) {
    val colors = GlasmioTheme.colors
    val semantic = LocalPosSemanticColors.current
    val isDark = semantic.isDark
    val reduce = GlasmioTheme.appearance.reduceTransparency
    val reduced = LocalReducedMotion.current
    val interaction = remember { MutableInteractionSource() }
    val activeAccent = accentColor ?: semantic.accent

    val fg by animateColorAsState(
        targetValue = if (selected) activeAccent else colors.content,
        animationSpec = PosMotion.colorSpec(reducedMotion = reduced),
        label = "pos_glass_chip_fg",
    )

    val chipContent: @Composable () -> Unit = {
        Row(
            modifier = Modifier
                .clip(CircleShape)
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

    if (useLiveGlass) {
        val backdrop = LocalGlassBackdrop.current
        val rimColor by animateColorAsState(
            targetValue = if (selected) activeAccent.copy(alpha = if (isDark) 0.55f else 0.42f) else Color.Transparent,
            animationSpec = PosMotion.colorSpec(reducedMotion = reduced),
            label = "pos_glass_chip_rim",
        )
        GlassSurface(
            modifier = modifier
                .semantics {
                    this.role = Role.Button
                    this.selected = selected
                }
                .posPressScale(pressedScale = 0.93f, interactionSource = interaction)
                .then(
                    if (selected) Modifier.border(1.0.dp, rimColor, CircleShape) else Modifier,
                ),
            backdrop = backdrop,
            shape = CircleShape,
            emphasis = GlassEmphasis.Regular,
        ) {
            Box(
                modifier = Modifier.background(
                    if (selected) activeAccent.copy(alpha = if (isDark) 0.14f else 0.10f) else Color.Transparent,
                ),
            ) {
                chipContent()
            }
        }
    } else {
        val fillBrush = remember(selected, isDark, useSubtleSurface, reduce, activeAccent) {
            when {
                selected && isDark -> Brush.verticalGradient(
                    listOf(activeAccent.copy(alpha = 0.25f), activeAccent.copy(alpha = 0.13f)),
                )
                selected -> Brush.verticalGradient(
                    listOf(activeAccent.copy(alpha = 0.16f), activeAccent.copy(alpha = 0.08f)),
                )
                reduce && isDark -> Brush.verticalGradient(listOf(Color(0xFF1D2430), Color(0xFF171D27)))
                reduce -> Brush.verticalGradient(listOf(Color.White, Color(0xFFF3F6FA)))
                isDark && useSubtleSurface -> Brush.verticalGradient(listOf(Color(0x1EFFFFFF), Color(0x0EFFFFFF)))
                isDark -> Brush.verticalGradient(listOf(Color(0x28FFFFFF), Color(0x14FFFFFF)))
                useSubtleSurface -> Brush.verticalGradient(listOf(Color(0xD8FFFFFF), Color(0xB8F1F5FA)))
                else -> Brush.verticalGradient(listOf(Color(0xF0FFFFFF), Color(0xCCEEF3FA)))
            }
        }
        val borderBrush = remember(selected, isDark, useSubtleSurface, activeAccent) {
            when {
                selected && isDark -> Brush.verticalGradient(
                    listOf(activeAccent.copy(alpha = 0.68f), activeAccent.copy(alpha = 0.36f)),
                )
                selected -> Brush.verticalGradient(
                    listOf(activeAccent.copy(alpha = 0.52f), activeAccent.copy(alpha = 0.28f)),
                )
                isDark && useSubtleSurface -> Brush.verticalGradient(listOf(Color(0x2AFFFFFF), Color(0x10FFFFFF)))
                isDark -> Brush.verticalGradient(listOf(Color(0x3DFFFFFF), Color(0x12FFFFFF), Color(0x1CFFFFFF)))
                useSubtleSurface -> Brush.verticalGradient(listOf(Color(0xE6FFFFFF), Color(0x140B1F3A)))
                else -> Brush.verticalGradient(listOf(Color(0xFFFFFFFF), Color(0x180B1F3A), Color(0x240B1F3A)))
            }
        }
        Box(
            modifier = modifier
                .semantics {
                    this.role = Role.Button
                    this.selected = selected
                }
                .posPressScale(pressedScale = 0.94f, interactionSource = interaction)
                .clip(CircleShape)
                .background(fillBrush)
                .border(if (selected) 1.0.dp else 0.75.dp, borderBrush, CircleShape),
        ) {
            chipContent()
        }
    }
}

/**
 * Compact Liquid Glass sliding capsule toggle (e.g. USD | SYP) powered by
 * Glasmio's official [GlasmioSegmentedControl] refractive droplet thumb.
 */
@Composable
fun <T> PosLiquidPillToggle(
    items: List<T>,
    selectedItem: T,
    labelProvider: (T) -> String,
    onSelected: (T) -> Unit,
    modifier: Modifier = Modifier,
    itemWidth: Dp = 54.dp,
    height: Dp = 36.dp,
) {
    if (items.isEmpty()) return
    val semantic = LocalPosSemanticColors.current
    val colors = GlasmioTheme.colors
    val backdrop = LocalGlassBackdrop.current
    val pairs = remember(items) { items.map { it to labelProvider(it) } }

    GlasmioSegmentedControl(
        items = pairs,
        selected = selectedItem,
        onSelected = onSelected,
        modifier = modifier.width(itemWidth * items.size + 8.dp),
        backdrop = backdrop,
        height = height,
    ) { item, isSel ->
        Text(
            text = labelProvider(item),
            style = semantic.tabularStyle.copy(
                fontSize = 11.5.sp,
                fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                color = if (isSel) semantic.accent else colors.secondaryContent,
            ),
            maxLines = 1,
        )
    }
}

/**
 * Unified Liquid Glass segmented tab strip powered by Glasmio's official
 * [GlasmioSegmentedControl] refractive water-droplet thumb with optional alert badges.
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
    val backdrop = LocalGlassBackdrop.current
    val pairs = remember(items) { items.map { it to labelProvider(it) } }

    GlasmioSegmentedControl(
        items = pairs,
        selected = selectedItem,
        onSelected = onSelected,
        modifier = modifier.fillMaxWidth(),
        backdrop = backdrop,
        height = height,
    ) { item, isSel ->
        val badgeCount = badgeCountProvider?.invoke(item) ?: 0
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(PosSpacing.xxs),
        ) {
            Text(
                text = labelProvider(item),
                style = GlasmioTheme.typography.labelMedium.copy(
                    fontSize = 12.sp,
                    fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                    color = if (isSel) semantic.accent else colors.secondaryContent,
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
