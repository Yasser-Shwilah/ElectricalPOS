package com.hassani.electricalpos.electrical_pos_mobile.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hassani.electricalpos.electrical_pos_mobile.theme.LiquidGlassAmbientBackdrop
import com.hassani.electricalpos.electrical_pos_mobile.theme.LocalPosSemanticColors
import com.kyant.capsule.ContinuousRoundedRectangle
import io.github.neoruaa.glasmio.core.GlasmioTheme
import io.github.neoruaa.glasmio.core.IosTypography
import io.github.neoruaa.glasmio.glass.GlasmioToolbarActionStyle
import io.github.neoruaa.glasmio.icons.SfIcon
import io.github.neoruaa.glasmio.scaffold.GlasmioPinnedPage
import io.github.neoruaa.glasmio.scaffold.rememberGlasmioFlingBehavior
import io.github.neoruaa.glasmio.scaffold.rememberGlasmioHeaderCollapseState
import io.github.neoruaa.glasmio.scaffold.rememberGlasmioHeaderScrollEdgeState
import kotlinx.coroutines.delay

/**
 * Watery translucent Liquid Glass card for scrolling KPIs, charts, summaries, and forms.
 * Allows sculpted satin ribbons & ambient light behind the card to shine cleanly through
 * with a top-lit specular crystal rim — matching Glasmio's Hero GlassSurface aesthetic
 * while maintaining locked 120fps scrolling (zero per-card offscreen AGSL mip passes).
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
        when {
            reduce && isDark -> Brush.verticalGradient(listOf(Color(0xFF1A1E26), Color(0xFF171B22)))
            reduce -> Brush.verticalGradient(listOf(Color.White, Color(0xFFF9FBFE)))
            isDark -> Brush.verticalGradient(
                listOf(Color(0x7026364F), Color(0x46131C2B), Color(0x5E1B2940)),
            )
            else -> Brush.verticalGradient(
                listOf(Color(0x9EFFFFFF), Color(0x52EBF3FF), Color(0x7CF4F8FF)),
            )
        }
    }

    val borderBrush = remember(isDark, reduce) {
        when {
            reduce && isDark -> Brush.verticalGradient(listOf(Color(0x28FFFFFF), Color(0x14FFFFFF)))
            reduce -> Brush.verticalGradient(listOf(Color(0x1A0F172A), Color(0x100F172A)))
            isDark -> Brush.verticalGradient(
                listOf(Color(0x58DBEAFE), Color(0x1E93C5FD), Color(0x30FFFFFF)),
            )
            else -> Brush.verticalGradient(
                listOf(Color(0xEEFFFFFF), Color(0x3893C5FD), Color(0x88FFFFFF)),
            )
        }
    }

    Column(
        modifier = modifier
            .clip(shape)
            .background(fillBrush)
            .border(0.9.dp, borderBrush, shape),
        content = content,
    )
}

/**
 * Watery translucent grouped-list item wrapper for lazy lists (itemsIndexed).
 * Keeps rounded corners strictly on top/bottom items with hairline separators between rows.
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
    val clipModifier = if (isFirst || isLast) {
        val r = 24.dp
        val shape = remember(isFirst, isLast) {
            ContinuousRoundedRectangle(
                topStart = if (isFirst) r else 0.dp,
                topEnd = if (isFirst) r else 0.dp,
                bottomStart = if (isLast) r else 0.dp,
                bottomEnd = if (isLast) r else 0.dp,
            )
        }
        Modifier.clip(shape)
    } else {
        Modifier
    }
    val bgBrush = remember(isDark, reduce) {
        when {
            reduce && isDark -> Brush.verticalGradient(listOf(Color(0xFF1A1E26), Color(0xFF1A1E26)))
            reduce -> Brush.verticalGradient(listOf(Color.White, Color.White))
            isDark -> Brush.verticalGradient(listOf(Color(0x661E293B), Color(0x52121A26)))
            else -> Brush.verticalGradient(listOf(Color(0x8CFFFFFF), Color(0x70F3F7FD)))
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .then(clipModifier)
            .background(bgBrush)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
    ) {
        if (!isFirst) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 68.dp, end = 16.dp)
                    .height(0.6.dp)
                    .background(colors.separator.copy(alpha = if (isDark) 0.50f else 0.42f)),
            )
        }
        content()
    }
}

/**
 * Official GlasmioPinnedPage wrapper that embeds [LiquidGlassAmbientBackdrop] directly
 * inside the page's own background slot!
 *
 * WHY: Glasmio's pinned top toolbar buttons sample ONLY their own page's background + body.
 * Passing Color.Transparent caused transparent-black (0x00000000) dark/flickering buttons
 * in Light Mode. Embedding the sculpted satin wallpaper here guarantees crystal-clear,
 * stable, luminous Liquid Glass toolbar circles in both Light & Dark Mode with 0 flicker!
 */
@Composable
fun PosPinnedGlassListPage(
    title: String,
    subtitle: String? = null,
    listState: LazyListState,
    bottomPadding: Dp,
    horizontalContentPadding: Dp = 16.dp,
    modifier: Modifier = Modifier,
    verticalArrangement: Arrangement.Vertical = Arrangement.spacedBy(10.dp),
    actionsStyle: GlasmioToolbarActionStyle = GlasmioToolbarActionStyle.Separated,
    actions: @Composable RowScope.() -> Unit = {},
    content: LazyListScope.() -> Unit,
) {
    val colors = GlasmioTheme.colors
    val animatedCollapseState = rememberGlasmioHeaderCollapseState(state = listState)
    val collapseProvider = remember(animatedCollapseState) { { animatedCollapseState.value } }
    val scrollEdgeState = rememberGlasmioHeaderScrollEdgeState(listState)
    val scrollEdgeProvider = remember(scrollEdgeState) { { scrollEdgeState.value } }

    GlasmioPinnedPage(
        title = title,
        scrollBarState = listState,
        subtitle = subtitle,
        bottomPadding = bottomPadding,
        modifier = modifier.fillMaxSize(),
        actions = actions,
        actionsStyle = actionsStyle,
        collapseProgressProvider = collapseProvider,
        topBarBlurProgressProvider = scrollEdgeProvider,
        background = { LiquidGlassAmbientBackdrop() },
        showScrollBar = true,
    ) { contentPadding ->
        val listContentPadding = remember(contentPadding, horizontalContentPadding) {
            object : PaddingValues by contentPadding {
                override fun calculateLeftPadding(layoutDirection: LayoutDirection): Dp = horizontalContentPadding
                override fun calculateRightPadding(layoutDirection: LayoutDirection): Dp = horizontalContentPadding
            }
        }
        key(listState) {
            LazyColumn(
                state = listState,
                flingBehavior = rememberGlasmioFlingBehavior(),
                modifier = Modifier.fillMaxSize(),
                contentPadding = listContentPadding,
                verticalArrangement = verticalArrangement,
            ) {
                item(key = "pos-large-title:$title") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .graphicsLayer {
                                val collapse = animatedCollapseState.value.coerceIn(0f, 1f)
                                alpha = 1f - collapse
                                val s = 1f - 0.04f * collapse
                                scaleX = s
                                scaleY = s
                            }
                            .offset(y = (-8).dp)
                            .padding(horizontal = 4.dp, vertical = 6.dp),
                    ) {
                        Text(
                            text = title,
                            style = IosTypography.largeTitle.copy(
                                fontFamily = GlasmioTheme.typography.displayLarge.fontFamily,
                                fontWeight = FontWeight.Bold,
                                color = colors.content,
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        subtitle?.let {
                            Text(
                                text = it,
                                style = IosTypography.subheadline.copy(
                                    fontFamily = GlasmioTheme.typography.bodyMedium.fontFamily,
                                    color = colors.secondaryContent,
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(top = 2.dp),
                            )
                        }
                    }
                }
                content()
            }
        }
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
    val bg = when {
        selected -> semantic.accent
        semantic.isDark -> Color(0x52FFFFFF).copy(alpha = 0.14f)
        else -> Color(0x88FFFFFF)
    }
    val fg = if (selected) Color.White else colors.content
    val borderColor = when {
        selected -> Color.Transparent
        semantic.isDark -> Color(0x28FFFFFF)
        else -> Color(0x66FFFFFF)
    }

    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(bg)
            .border(0.7.dp, borderColor, CircleShape)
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

/**
 * Ultra-lightweight watery Liquid Glass circular action button for scrolling LazyColumn rows.
 * Renders at locked 120fps with zero per-row AGSL shader passes while matching Glasmio's
 * specular rim aesthetic and tactile spring press scale.
 */
@Composable
fun WateryCircleIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 36.dp,
    content: @Composable () -> Unit,
) {
    val isDark = LocalPosSemanticColors.current.isDark
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.90f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium),
        label = "circle_btn_scale",
    )
    val fillBrush = remember(isDark) {
        if (isDark) {
            Brush.verticalGradient(listOf(Color(0x523B4E6B), Color(0x361E293B)))
        } else {
            Brush.verticalGradient(listOf(Color(0xCCFFFFFF), Color(0x90E6F0FF)))
        }
    }
    val borderBrush = remember(isDark) {
        if (isDark) {
            Brush.verticalGradient(listOf(Color(0x66DBEAFE), Color(0x2293C5FD), Color(0x28FFFFFF)))
        } else {
            Brush.verticalGradient(listOf(Color(0xFFFFFFFF), Color(0x3093C5FD), Color(0x66FFFFFF)))
        }
    }

    Box(
        modifier = modifier
            .size(size)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .background(fillBrush)
            .border(0.85.dp, borderBrush, CircleShape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

@Composable
fun GlassFloatingToast(
    message: String?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // Keep the last non-null text visible while sliding out so the pill never collapses mid-exit.
    var displayedMessage by remember { mutableStateOf(message.orEmpty()) }
    if (message != null) {
        displayedMessage = message
    }

    LaunchedEffect(message) {
        if (message != null) {
            delay(2400L)
            onDismiss()
        }
    }

    val isDark = LocalPosSemanticColors.current.isDark
    val colors = GlasmioTheme.colors
    val semantic = LocalPosSemanticColors.current
    val fillBrush = remember(isDark) {
        if (isDark) {
            Brush.verticalGradient(listOf(Color(0xEE1F2B3D), Color(0xE8131B28)))
        } else {
            Brush.verticalGradient(listOf(Color(0xF5FFFFFF), Color(0xEEF0F6FF)))
        }
    }
    val borderBrush = remember(isDark) {
        if (isDark) {
            Brush.verticalGradient(listOf(Color(0x70DBEAFE), Color(0x2493C5FD), Color(0x28FFFFFF)))
        } else {
            Brush.verticalGradient(listOf(Color(0xFFFFFFFF), Color(0x3893C5FD), Color(0x70CBD5E1)))
        }
    }

    val enterEasing = remember { CubicBezierEasing(0.18f, 1f, 0.3f, 1f) }
    val exitEasing = remember { CubicBezierEasing(0.4f, 0f, 1f, 1f) }

    AnimatedVisibility(
        visible = message != null,
        enter = slideInVertically(
            animationSpec = tween(durationMillis = 280, easing = enterEasing),
            initialOffsetY = { -it - 28 },
        ) + fadeIn(animationSpec = tween(durationMillis = 200, easing = enterEasing)) +
            scaleIn(
                initialScale = 0.92f,
                animationSpec = tween(durationMillis = 280, easing = enterEasing),
            ),
        exit = slideOutVertically(
            animationSpec = tween(durationMillis = 210, easing = exitEasing),
            targetOffsetY = { -it - 24 },
        ) + fadeOut(animationSpec = tween(durationMillis = 170, easing = exitEasing)) +
            scaleOut(
                targetScale = 0.94f,
                animationSpec = tween(durationMillis = 210, easing = exitEasing),
            ),
        modifier = modifier
            .statusBarsPadding()
            .padding(top = 10.dp, start = 18.dp, end = 18.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(
                    elevation = if (isDark) 14.dp else 10.dp,
                    shape = CircleShape,
                    ambientColor = Color.Black.copy(alpha = if (isDark) 0.45f else 0.14f),
                    spotColor = Color.Black.copy(alpha = if (isDark) 0.45f else 0.16f),
                )
                .clip(CircleShape)
                .background(fillBrush)
                .border(0.9.dp, borderBrush, CircleShape)
                .clickable(onClick = onDismiss)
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
                text = displayedMessage,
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
