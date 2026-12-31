package com.hassani.electricalpos.electrical_pos_mobile.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hassani.electricalpos.electrical_pos_mobile.core.PosFormatters
import com.hassani.electricalpos.electrical_pos_mobile.data.SaleRecord
import com.hassani.electricalpos.electrical_pos_mobile.theme.LocalPosSemanticColors
import com.kyant.capsule.ContinuousRoundedRectangle
import io.github.neoruaa.glasmio.core.GlasmioTheme
import io.github.neoruaa.glasmio.glass.GlassEmphasis
import io.github.neoruaa.glasmio.icons.SfIcon
import io.github.neoruaa.glasmio.ui.GlasmioButton
import io.github.neoruaa.glasmio.ui.GlasmioButtonSize
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.sin

private data class PrismSpark(
    val angleRad: Float,
    val distanceFactor: Float,
    val sizeDp: Float,
    val isAccent: Boolean,
    val spinDeg: Float,
)

/**
 * Celebratory interactive Liquid Glass sale-completion overlay inspired by Apple Pay / Revolut / Duolingo.
 * Pure Compose Canvas + graphicsLayer choreography (locked 120fps, zero heavy blur shaders):
 * - Expanding concentric emerald & blue optical pulse rings
 * - PathMeasure-drawn checkmark badge with restrained geometric Apex Prism diamond glints
 * - Live count-up invoice total in sold currency + dual USD/SYP equivalent
 * - Synced rising haptic crescendo via [onCelebrationTick]
 * - One-tap Print/PDF, Share, and New Sale buttons
 */
@Composable
fun SaleSuccessOverlay(
    sale: SaleRecord?,
    activeExchangeRate: Double,
    onCelebrationTick: () -> Unit,
    onPrint: (SaleRecord) -> Unit,
    onShare: (SaleRecord) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // Keep last non-null record mounted while animating out smoothly
    var displayed by remember { mutableStateOf(sale) }
    if (sale != null) displayed = sale

    val ringProgress = remember { Animatable(0f) }
    val checkProgress = remember { Animatable(0f) }
    val sparksProgress = remember { Animatable(0f) }
    val countProgress = remember { Animatable(0f) }
    val badgePop = remember { Animatable(0.55f) }

    val sparks = remember {
        val count = 12
        List(count) { i ->
            val deg = i * (360f / count) + (if (i % 2 == 0) 6f else -4f)
            PrismSpark(
                angleRad = Math.toRadians(deg.toDouble()).toFloat(),
                distanceFactor = if (i % 2 == 0) 1.0f else 0.78f,
                sizeDp = if (i % 3 == 0) 7.5f else 5f,
                isAccent = i % 2 == 1,
                spinDeg = if (i % 2 == 0) 45f else 135f,
            )
        }
    }

    LaunchedEffect(sale?.id) {
        if (sale != null) {
            ringProgress.snapTo(0f)
            checkProgress.snapTo(0f)
            sparksProgress.snapTo(0f)
            countProgress.snapTo(0f)
            badgePop.snapTo(0.55f)

            // Synced tactile crescendo right as the badge locks in
            launch {
                delay(55L)
                onCelebrationTick()
            }
            launch {
                badgePop.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(dampingRatio = 0.56f, stiffness = Spring.StiffnessMediumLow),
                )
            }
            launch {
                ringProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 820, easing = FastOutSlowInEasing),
                )
            }
            launch {
                delay(110L)
                checkProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
                )
            }
            launch {
                delay(140L)
                sparksProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 740, easing = FastOutSlowInEasing),
                )
            }
            launch {
                delay(90L)
                countProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 560, easing = FastOutSlowInEasing),
                )
            }
        }
    }

    AnimatedVisibility(
        visible = sale != null,
        enter = fadeIn(tween(durationMillis = 190, easing = FastOutSlowInEasing)),
        exit = fadeOut(tween(durationMillis = 170, easing = FastOutSlowInEasing)),
        modifier = modifier.fillMaxSize(),
    ) {
        val rec = displayed ?: return@AnimatedVisibility
        val colors = GlasmioTheme.colors
        val semantic = LocalPosSemanticColors.current
        val isDark = semantic.isDark

        val cardScale by animateFloatAsState(
            targetValue = if (sale != null) 1f else 0.88f,
            animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium),
            label = "sale_card_scale",
        )

        val isSyp = rec.currency.equals("SYP", true)
        val saleRate = rec.exchangeRateAtSale ?: activeExchangeRate
        val primaryTarget = if (isSyp && rec.originalSypTotal != null) rec.originalSypTotal else rec.totalAmount
        val currentPrimary = primaryTarget * countProgress.value
        val formattedPrimary = if (isSyp && rec.originalSypTotal != null) {
            PosFormatters.syp(currentPrimary)
        } else {
            PosFormatters.usd(currentPrimary)
        }
        val altText = if (isSyp && rec.originalSypTotal != null) {
            PosFormatters.usd(rec.totalAmount)
        } else {
            PosFormatters.syp(rec.totalAmount * saleRate)
        }

        val cardFill = remember(isDark) {
            if (isDark) {
                Brush.verticalGradient(listOf(Color(0xF51A2230), Color(0xF2121823)))
            } else {
                Brush.verticalGradient(listOf(Color(0xFCFFFFFF), Color(0xF7F2F6FC)))
            }
        }
        val cardBorder = remember(isDark) {
            if (isDark) {
                Brush.verticalGradient(
                    listOf(Color(0x5534D399), Color(0x284EA1FF), Color(0x22FFFFFF)),
                )
            } else {
                Brush.verticalGradient(
                    listOf(Color(0xFFFFFFFF), Color(0x38059669), Color(0x220B1F3A)),
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = if (isDark) 0.70f else 0.48f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss,
                )
                .padding(horizontal = 20.dp, vertical = 20.dp)
                .statusBarsPadding()
                .navigationBarsPadding(),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        scaleX = cardScale
                        scaleY = cardScale
                        translationY = (1f - cardScale) * 90f
                    }
                    .shadow(
                        elevation = if (isDark) 28.dp else 22.dp,
                        shape = ContinuousRoundedRectangle(32.dp),
                        ambientColor = semantic.success.copy(alpha = 0.25f),
                        spotColor = Color.Black.copy(alpha = 0.35f),
                    )
                    .clip(ContinuousRoundedRectangle(32.dp))
                    .background(cardFill)
                    .border(1.1.dp, cardBorder, ContinuousRoundedRectangle(32.dp))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { /* consume taps inside card */ },
                    )
                    .padding(horizontal = 20.dp, vertical = 26.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // Hero animated checkmark + optical pulse rings + Apex Prism diamond sparks
                Box(
                    modifier = Modifier.size(144.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val center = Offset(size.width / 2f, size.height / 2f)
                        val maxR = size.minDimension / 2f

                        // Ring 1 (outer emerald wave)
                        val r1 = ringProgress.value
                        if (r1 > 0f) {
                            drawCircle(
                                color = semantic.success.copy(alpha = (1f - r1) * 0.42f),
                                radius = maxR * (0.36f + 0.62f * r1),
                                center = center,
                                style = Stroke(width = 2.dp.toPx() * (1f - r1 * 0.5f)),
                            )
                        }
                        // Ring 2 (delayed electric blue wave)
                        val r2 = ((ringProgress.value - 0.16f) / 0.84f).coerceIn(0f, 1f)
                        if (r2 > 0f) {
                            drawCircle(
                                color = semantic.accent.copy(alpha = (1f - r2) * 0.36f),
                                radius = maxR * (0.34f + 0.54f * r2),
                                center = center,
                                style = Stroke(width = 1.6.dp.toPx() * (1f - r2 * 0.4f)),
                            )
                        }

                        // Soft radial emerald aura behind the central medallion
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    semantic.success.copy(alpha = if (isDark) 0.28f else 0.18f),
                                    Color.Transparent,
                                ),
                                center = center,
                                radius = maxR * 0.72f,
                            ),
                            radius = maxR * 0.72f,
                            center = center,
                        )

                        // Restrained geometric Apex Prism diamond glints
                        val sp = sparksProgress.value
                        if (sp > 0f && sp < 1f) {
                            val alpha = (1f - sp).coerceIn(0f, 1f) * (sp * 4f).coerceIn(0f, 1f)
                            sparks.forEach { s ->
                                val dist = maxR * (0.42f + 0.52f * sp * s.distanceFactor)
                                val sx = center.x + cos(s.angleRad) * dist
                                val sy = center.y + sin(s.angleRad) * dist
                                val sz = s.sizeDp.dp.toPx() * (1f - sp * 0.45f)
                                val color = (if (s.isAccent) semantic.accent else semantic.success).copy(alpha = alpha)
                                rotate(degrees = s.spinDeg + sp * 45f, pivot = Offset(sx, sy)) {
                                    drawRect(
                                        color = color,
                                        topLeft = Offset(sx - sz / 2f, sy - sz / 2f),
                                        size = androidx.compose.ui.geometry.Size(sz, sz),
                                    )
                                }
                            }
                        }
                    }

                    // Central Emerald Checkmark Medallion
                    Box(
                        modifier = Modifier
                            .size(82.dp)
                            .graphicsLayer {
                                scaleX = badgePop.value
                                scaleY = badgePop.value
                            }
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(semantic.success, Color(0xFF0EA5E9)),
                                ),
                            )
                            .border(2.dp, Color.White.copy(alpha = 0.45f), CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Canvas(modifier = Modifier.size(44.dp)) {
                            val checkPath = Path().apply {
                                moveTo(size.width * 0.20f, size.height * 0.52f)
                                lineTo(size.width * 0.42f, size.height * 0.74f)
                                lineTo(size.width * 0.82f, size.height * 0.28f)
                            }
                            val pathMeasure = PathMeasure()
                            pathMeasure.setPath(checkPath, false)
                            val segment = Path()
                            pathMeasure.getSegment(
                                startDistance = 0f,
                                stopDistance = pathMeasure.length * checkProgress.value,
                                destination = segment,
                                startWithMoveTo = true,
                            )
                            drawPath(
                                path = segment,
                                color = Color.White,
                                style = Stroke(
                                    width = 4.6.dp.toPx(),
                                    cap = StrokeCap.Round,
                                    join = StrokeJoin.Round,
                                ),
                            )
                        }
                    }
                }

                Spacer(Modifier.height(6.dp))

                Text(
                    text = "تم إتمام البيع بنجاح",
                    style = GlasmioTheme.typography.headlineSmall.copy(
                        color = colors.content,
                        fontWeight = FontWeight.Bold,
                        fontSize = 21.sp,
                    ),
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                )

                Spacer(Modifier.height(8.dp))

                GlassStatusPill(
                    text = PosFormatters.ltr(rec.invoiceNumber),
                    tint = semantic.accent,
                    background = semantic.accentSoft,
                    systemName = "doc.text.fill",
                )

                Spacer(Modifier.height(16.dp))

                // Total display with animated count-up
                Text(
                    text = formattedPrimary,
                    style = semantic.tabularStyle.copy(
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.content,
                        lineHeight = 40.sp,
                    ),
                    maxLines = 1,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "المعادل: $altText",
                    style = semantic.tabularStyle.copy(
                        fontSize = 13.sp,
                        color = colors.secondaryContent,
                        lineHeight = 19.sp,
                    ),
                    maxLines = 1,
                )

                Spacer(Modifier.height(14.dp))

                // Details summary pills (Customer / Items / Profit)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    GlassStatusPill(
                        text = "${rec.itemsCount} صنف",
                        tint = colors.content,
                        background = if (isDark) Color.White.copy(alpha = 0.08f) else Color(0x120B1F3A),
                        systemName = "bag.fill",
                    )
                    GlassStatusPill(
                        text = "الربح ${PosFormatters.usd(rec.profit)}",
                        tint = semantic.success,
                        background = semantic.successSoft,
                        systemName = "arrow.up.right",
                    )
                }

                Spacer(Modifier.height(8.dp))

                Text(
                    text = "العميل: ${rec.customerName ?: "زبون نقدي"}",
                    style = GlasmioTheme.typography.bodySmall.copy(
                        color = colors.tertiaryContent,
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                Spacer(Modifier.height(20.dp))

                // Single-line balanced capsule action buttons (guaranteed ZERO wrap / clip!)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    GlasmioButton(
                        onClick = { onPrint(rec) },
                        modifier = Modifier
                            .weight(1.1f)
                            .height(46.dp),
                        size = GlasmioButtonSize.Medium,
                    ) {
                        SfIcon("printer.fill", null, tint = colors.content, size = 15.dp)
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "طباعة PDF",
                            style = GlasmioTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.5.sp,
                                lineHeight = 18.sp,
                            ),
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                    GlasmioButton(
                        onClick = { onShare(rec) },
                        modifier = Modifier
                            .weight(0.95f)
                            .height(46.dp),
                        size = GlasmioButtonSize.Medium,
                    ) {
                        SfIcon("square.and.arrow.up", null, tint = colors.content, size = 15.dp)
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "مشاركة",
                            style = GlasmioTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.5.sp,
                                lineHeight = 18.sp,
                            ),
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))

                GlasmioButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    size = GlasmioButtonSize.Large,
                    emphasis = GlassEmphasis.Regular,
                ) {
                    SfIcon("plus.circle.fill", null, tint = semantic.accent, size = 17.dp)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "فاتورة جديدة",
                        style = GlasmioTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.Bold,
                            color = semantic.accent,
                        ),
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
        }
    }
}
