package com.hassani.electricalpos.electrical_pos_mobile.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.hassani.electricalpos.electrical_pos_mobile.theme.LocalPosSemanticColors
import kotlinx.coroutines.launch

/**
 * Living native Compose vector brandmark for AL-HAJ HASSNI TRADING ("Apex Prism").
 * Built directly from the exact 240x240 mathematical architectural geometry:
 *   - Exact 45° pitched apex
 *   - Uniform 36u walls & foundation bar
 *   - Uniform 16u negative-space channels
 *   - Centered Electric Blue diamond energy core
 *
 * Supports:
 *   - Controlled 4-part sequential assembly (for the cinematic splash screen)
 *   - Subtle living ambient energy pulse on the core diamond (zero battery overhead)
 *   - Interactive spring press + energy ripple on tap
 *   - Automatic Light/Dark palette switching
 */
@Composable
fun ApexPrismMark(
    size: Dp = 84.dp,
    modifier: Modifier = Modifier,
    ambientPulse: Boolean = false,
    monochromeColor: Color? = null,
    leftProgress: Float = 1f,
    rightProgress: Float = 1f,
    baseProgress: Float = 1f,
    coreProgress: Float = 1f,
    coreRotationDeg: Float = 0f,
    rippleProgress: Float = 0f,
    onTap: (() -> Unit)? = null,
) {
    val isDark = LocalPosSemanticColors.current.isDark
    val reducedMotion = com.hassani.electricalpos.electrical_pos_mobile.core.LocalReducedMotion.current
    val pulseActive = ambientPulse && !reducedMotion

    val navyColor = monochromeColor ?: if (isDark) Color(0xFFF5F8FD) else Color(0xFF0B1F3A)
    val royalColor = monochromeColor ?: if (isDark) Color(0xFF93C5FD) else Color(0xFF154B9E)
    val electricColor = monochromeColor ?: if (isDark) Color(0xFF3B82F6) else Color(0xFF2575FC)

    // Ultra-subtle ambient breathing pulse on the Electric Blue diamond core when explicitly enabled
    // (never enabled inside permanently retained navigationBackdrop tabs to keep idle GPU at 0%).
    val ambientTransition = if (pulseActive) rememberInfiniteTransition(label = "apex_prism_ambient") else null
    val ambientScaleState = ambientTransition?.animateFloat(
        initialValue = 1f,
        targetValue = 1.09f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "diamond_scale",
    )
    val ambientRingState = ambientTransition?.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3200, easing = CubicBezierEasing(0.18f, 1f, 0.35f, 1f)),
            repeatMode = RepeatMode.Restart,
        ),
        label = "ring_progress",
    )

    // Interactive spring tap response (magnetic core turn + crisp ripple)
    val scope = rememberCoroutineScope()
    val tapScale = remember { Animatable(1f) }
    val tapSpin = remember { Animatable(0f) }
    val tapRipple = remember { Animatable(0f) }

    val clickModifier = if (onTap != null) {
        val interaction = remember { MutableInteractionSource() }
        Modifier.clickable(
            interactionSource = interaction,
            indication = null,
        ) {
            onTap()
            scope.launch {
                tapScale.snapTo(0.90f)
                launch {
                    tapScale.animateTo(1f, spring(dampingRatio = 0.56f, stiffness = Spring.StiffnessMediumLow))
                }
                launch {
                    tapSpin.snapTo(0f)
                    tapSpin.animateTo(90f, tween(durationMillis = 480, easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)))
                    tapSpin.snapTo(0f)
                }
                launch {
                    tapRipple.snapTo(0f)
                    tapRipple.animateTo(1f, tween(durationMillis = 520, easing = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)))
                    tapRipple.snapTo(0f)
                }
            }
        }
    } else Modifier

    val leftPath = remember {
        Path().apply {
            moveTo(112f, 38f)
            lineTo(40f, 110f)
            lineTo(40f, 202f)
            lineTo(76f, 202f)
            lineTo(76f, 125f)
            lineTo(112f, 89f)
            close()
        }
    }
    val rightPath = remember {
        Path().apply {
            moveTo(128f, 38f)
            lineTo(200f, 110f)
            lineTo(200f, 150f)
            lineTo(164f, 150f)
            lineTo(164f, 125f)
            lineTo(128f, 89f)
            close()
        }
    }
    val diamondPath = remember {
        Path().apply {
            moveTo(120f, 104f)
            lineTo(143f, 127f)
            lineTo(120f, 150f)
            lineTo(97f, 127f)
            close()
        }
    }

    Canvas(
        modifier = modifier
            .size(size)
            .semantics { contentDescription = "شعار الحاج حساني للتجارة" }
            .then(clickModifier),
    ) {
        val s = this.size.minDimension / 240f
        withTransform({
            scale(scaleX = s * tapScale.value, scaleY = s * tapScale.value, pivot = Offset.Zero)
        }) {
            val l = leftProgress.coerceIn(0f, 1f)
            val r = rightProgress.coerceIn(0f, 1f)
            val b = baseProgress.coerceIn(0f, 1f)
            val c = coreProgress.coerceIn(0f, 1f)

            // 1. Left structural wing (slides subtly from bottom-left along its architectural axis)
            if (l > 0.005f) {
                val dx = -(1f - l) * 20f
                val dy = (1f - l) * 16f
                withTransform({ translate(dx, dy) }) {
                    drawPath(path = leftPath, color = navyColor.copy(alpha = l))
                }
            }

            // 2. Right architectural wing (glides subtly from top-right to lock across the 16u apex channel)
            if (r > 0.005f) {
                val dx = (1f - r) * 20f
                val dy = -(1f - r) * 14f
                withTransform({ translate(dx, dy) }) {
                    drawPath(path = rightPath, color = royalColor.copy(alpha = r))
                }
            }

            // 3. Commerce foundation bar (anchors firmly from right/bottom)
            if (b > 0.005f) {
                val dy = (1f - b) * 18f
                val barW = 108f * (0.45f + 0.55f * b)
                withTransform({ translate(0f, dy) }) {
                    drawRect(
                        color = navyColor.copy(alpha = b),
                        topLeft = Offset(92f, 166f),
                        size = Size(barW, 36f),
                    )
                }
            }

            // Subtle expanding geometric ripple from the energy core (splash or ambient or tap)
            val ambientRing = ambientRingState?.value ?: 0f
            val ambientScale = ambientScaleState?.value ?: 1f
            val activeRipple = maxOf(rippleProgress, tapRipple.value, if (pulseActive) ambientRing else 0f)
            if (activeRipple > 0.01f && activeRipple < 0.99f && c >= 0.85f) {
                val ringScale = 1f + activeRipple * (if (tapRipple.value > 0f) 2.2f else 1.55f)
                val ringAlpha = (1f - activeRipple) * (if (tapRipple.value > 0f) 0.42f else if (rippleProgress > 0f) 0.30f else 0.16f)
                withTransform({
                    scale(ringScale, ringScale, pivot = Offset(120f, 127f))
                }) {
                    drawPath(
                        path = diamondPath,
                        color = electricColor.copy(alpha = ringAlpha),
                        style = Stroke(width = 3.2f / ringScale.coerceAtLeast(1f)),
                    )
                }
            }

            // 4. Precision Electric Blue diamond energy core (rotates & settles at exact center)
            if (c > 0.005f) {
                val coreScale = (0.58f + 0.42f * c) * ambientScale
                withTransform({
                    rotate(degrees = coreRotationDeg + tapSpin.value, pivot = Offset(120f, 127f))
                    scale(scaleX = coreScale, scaleY = coreScale, pivot = Offset(120f, 127f))
                }) {
                    drawPath(path = diamondPath, color = electricColor.copy(alpha = c))
                }
            }
        }
    }
}
