package com.hassani.electricalpos.electrical_pos_mobile.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hassani.electricalpos.electrical_pos_mobile.core.DashboardAnalyticsEngine
import com.hassani.electricalpos.electrical_pos_mobile.core.DashboardCurrency
import com.hassani.electricalpos.electrical_pos_mobile.core.LocalReducedMotion
import com.hassani.electricalpos.electrical_pos_mobile.core.MetricDelta
import com.hassani.electricalpos.electrical_pos_mobile.core.MoneyMath
import com.hassani.electricalpos.electrical_pos_mobile.core.PosFormatters
import com.hassani.electricalpos.electrical_pos_mobile.core.PosMotion
import com.hassani.electricalpos.electrical_pos_mobile.core.PosMotionDurations
import com.hassani.electricalpos.electrical_pos_mobile.core.PosMotionEasings
import com.hassani.electricalpos.electrical_pos_mobile.theme.LocalPosSemanticColors
import com.hassani.electricalpos.electrical_pos_mobile.theme.PosRadii
import io.github.neoruaa.glasmio.icons.SfIcon
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Smoothly animates a monetary value between its previous value and the new target value
 * without restarting on ordinary widget rebuilds or spinning noisy decimal digits on SYP.
 */
@Composable
fun AnimatedMoneyText(
    amountUsd: Double,
    currency: DashboardCurrency,
    exchangeRate: Double,
    style: TextStyle,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    maxLines: Int = 1,
) {
    val reducedMotion = LocalReducedMotion.current
    val safeTarget = MoneyMath.finiteOr(amountUsd)
    var lastTarget by remember { mutableDoubleStateOf(safeTarget) }
    val anim = remember { Animatable(0f) }

    LaunchedEffect(safeTarget, reducedMotion) {
        if (reducedMotion || abs(safeTarget - anim.value.toDouble()) < 0.01) {
            anim.snapTo(safeTarget.toFloat())
            lastTarget = safeTarget
        } else {
            // Animate strictly from the currently displayed value (0 on first mount, previous on update).
            anim.animateTo(
                targetValue = safeTarget.toFloat(),
                animationSpec = tween(durationMillis = PosMotionDurations.COUNTER, easing = PosMotionEasings.Standard),
            )
            lastTarget = safeTarget
        }
    }

    val displayedUsd = if (anim.isRunning || lastTarget != safeTarget) anim.value.toDouble() else safeTarget
    val text = DashboardAnalyticsEngine.formatDisplay(
        amountUsd = displayedUsd,
        currency = currency,
        exchangeRate = exchangeRate,
        compact = compact,
    )

    Text(
        text = text,
        style = style,
        modifier = modifier,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
    )
}

@Composable
fun AnimatedCountText(
    count: Int,
    style: TextStyle,
    modifier: Modifier = Modifier,
    maxLines: Int = 1,
) {
    val reducedMotion = LocalReducedMotion.current
    val anim = remember { Animatable(0f) }

    LaunchedEffect(count, reducedMotion) {
        if (reducedMotion || count == 0) {
            anim.snapTo(count.toFloat())
        } else {
            anim.animateTo(
                targetValue = count.toFloat(),
                animationSpec = tween(durationMillis = PosMotionDurations.EMPHASIS, easing = PosMotionEasings.Standard),
            )
        }
    }

    Text(
        text = PosFormatters.intCount(anim.value.roundToInt()),
        style = style,
        modifier = modifier,
        maxLines = maxLines,
    )
}

/**
 * Subtle staggered fade + lift entrance that runs once per mounted key and respects reduced motion.
 */
@Composable
fun BiStaggeredEntrance(
    index: Int,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val reducedMotion = LocalReducedMotion.current
    var shown by remember { mutableStateOf(reducedMotion) }

    LaunchedEffect(Unit) {
        if (!reducedMotion && !shown) {
            val delayMs = (index.coerceAtMost(5) * 40L)
            if (delayMs > 0L) kotlinx.coroutines.delay(delayMs)
            shown = true
        }
    }

    val alpha by animateFloatAsState(
        targetValue = if (shown) 1f else 0f,
        animationSpec = PosMotion.fadeSpec(PosMotionDurations.STANDARD, reducedMotion),
        label = "bi_enter_alpha",
    )
    val translationY by animateFloatAsState(
        targetValue = if (shown) 0f else 18f,
        animationSpec = PosMotion.standard(reducedMotion),
        label = "bi_enter_y",
    )

    androidx.compose.foundation.layout.Box(
        modifier = modifier.graphicsLayer {
            this.alpha = alpha
            this.translationY = translationY
        },
    ) {
        content()
    }
}

/**
 * Interactive frosted glass card with spring press response, accessibility role, and subtle tap affordance.
 */
@Composable
fun BiPressCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = PosRadii.card,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit,
) {
    val reducedMotion = LocalReducedMotion.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && !reducedMotion) 0.972f else 1f,
        animationSpec = PosMotion.snappy(reducedMotion),
        label = "bi_card_scale",
    )

    PosFrostedCard(
        modifier = modifier
            .semantics { role = Role.Button }
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick,
            ),
        cornerRadius = cornerRadius,
        content = content,
    )
}

/**
 * Honest period-over-period delta pill. Displays "—" or hides percent if previous data is zero/missing.
 */
@Composable
fun BiDeltaPill(
    delta: MetricDelta,
    invertColors: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val semantic = LocalPosSemanticColors.current
    if (!delta.hasComparison || delta.percentChange == null) return

    val pct = delta.percentChange
    val isUp = pct > 0.05
    val isDown = pct < -0.05
    val isPositiveOutcome = if (invertColors) isDown else isUp
    val isNegativeOutcome = if (invertColors) isUp else isDown

    val tint = when {
        isPositiveOutcome -> semantic.success
        isNegativeOutcome -> semantic.danger
        else -> semantic.accent
    }
    val bg = when {
        isPositiveOutcome -> semantic.successSoft
        isNegativeOutcome -> semantic.dangerSoft
        else -> semantic.accentSoft
    }
    val symbol = when {
        isUp -> "arrow.up.right"
        isDown -> "arrow.down.right"
        else -> "minus"
    }
    val sign = if (isUp) "+" else if (isDown) "-" else ""

    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(bg)
            .border(0.6.dp, tint.copy(alpha = 0.25f), CircleShape)
            .padding(horizontal = 8.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        SfIcon(systemName = symbol, contentDescription = null, tint = tint, size = 10.dp)
        Text(
            text = PosFormatters.ltr("$sign${String.format(java.util.Locale.US, "%.1f", abs(pct))}%"),
            style = semantic.tabularStyle.copy(
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = tint,
                lineHeight = 14.sp,
            ),
            maxLines = 1,
        )
    }
}
