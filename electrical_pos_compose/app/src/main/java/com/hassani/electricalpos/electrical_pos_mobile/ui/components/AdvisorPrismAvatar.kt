package com.hassani.electricalpos.electrical_pos_mobile.ui.components

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.hassani.electricalpos.electrical_pos_mobile.core.LocalReducedMotion
import com.hassani.electricalpos.electrical_pos_mobile.theme.LocalPosSemanticColors
import com.kyant.capsule.ContinuousRoundedRectangle
import kotlin.math.cos
import kotlin.math.sin

/**
 * Signature visual identity emblem for "مستشار حساني الذكي" (Hassani Smart Advisor).
 * Evolves the official AL-HAJ HASSNI TRADING Apex Prism brandmark into a jewel-like
 * precision optical intelligence emblem — uniting:
 *   - Deep Midnight Navy & Crystal Electric Blue glass chamber
 *   - Architectural precision ring + 4 cardinal electrical node markers
 *   - Centered official ApexPrismMark geometry
 *   - Optional ultra-smooth orbit glint (strictly deferred inside Canvas draw phase;
 *     disabled on retained background tabs to preserve locked 120Hz idle GPU!)
 */
@Composable
fun AdvisorPrismAvatar(
    size: Dp = 52.dp,
    animate: Boolean = false,
    onTap: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val semantic = LocalPosSemanticColors.current
    val isDark = semantic.isDark
    val reducedMotion = LocalReducedMotion.current
    val activeAnim = animate && !reducedMotion

    val chamberBrush = remember(isDark) {
        if (isDark) {
            Brush.linearGradient(
                colors = listOf(Color(0xFF0A1B36), Color(0xFF0F2D59), Color(0xFF081428)),
                start = Offset.Zero,
                end = Offset(160f, 160f),
            )
        } else {
            Brush.linearGradient(
                colors = listOf(Color(0xFF0D2548), Color(0xFF154B9E), Color(0xFF0B1F3A)),
                start = Offset.Zero,
                end = Offset(160f, 160f),
            )
        }
    }
    val rimBrush = remember(isDark) {
        Brush.linearGradient(
            colors = if (isDark) {
                listOf(Color(0x9993C5FD), Color(0x283B82F6), Color(0x55FFFFFF))
            } else {
                listOf(Color(0xCCF8FAFC), Color(0x662575FC), Color(0x8893C5FD))
            },
        )
    }

    val transition = if (activeAnim) rememberInfiniteTransition(label = "advisor_prism_orbit") else null
    val orbitDegState = transition?.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 9000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "advisor_orbit_deg",
    )
    val glowPulseState = transition?.animateFloat(
        initialValue = 0.72f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "advisor_glow_pulse",
    )

    val cornerRatio = (size.value * 0.34f).dp
    val finalShape = remember(cornerRatio) { ContinuousRoundedRectangle(cornerRatio) }
    val innerMarkSize = remember(size) { size * 0.62f }

    Box(
        modifier = modifier
            .size(size)
            .graphicsLayer {}
            .clip(finalShape)
            .background(chamberBrush)
            .border(1.1.dp, rimBrush, finalShape),
        contentAlignment = Alignment.Center,
    ) {
        // Precision optical ring, 4 electrical node accents & spark diamond
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height
            val cx = w / 2f
            val cy = h / 2f
            val r = minOf(w, h) * 0.41f
            val pulse = glowPulseState?.value ?: 0.85f
            val orbitDeg = orbitDegState?.value ?: 38f

            // Ambient radial crystal core glow (matches brand electric blue)
            drawCircle(
                color = Color(0xFF3B82F6).copy(alpha = 0.22f * pulse),
                radius = r * 1.02f,
                center = Offset(cx, cy),
            )

            // Crisp architectural ring
            drawCircle(
                color = Color(0xFF93C5FD).copy(alpha = 0.26f),
                radius = r,
                center = Offset(cx, cy),
                style = Stroke(width = 1.0.dp.toPx()),
            )

            // Precision angled electrical arc sweep
            rotate(degrees = orbitDeg, pivot = Offset(cx, cy)) {
                drawArc(
                    color = Color(0xFF60A5FA).copy(alpha = 0.78f),
                    startAngle = -36f,
                    sweepAngle = 72f,
                    useCenter = false,
                    topLeft = Offset(cx - r, cy - r),
                    size = Size(r * 2f, r * 2f),
                    style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round),
                )
                // Bright electron node gliding on the arc tip
                val rad = Math.toRadians(36.0)
                val nx = cx + (r * cos(rad)).toFloat()
                val ny = cy + (r * sin(rad)).toFloat()
                drawCircle(color = Color(0xFFDBEAFE), radius = 2.0.dp.toPx(), center = Offset(nx, ny))
                drawCircle(color = Color(0xFF3B82F6).copy(alpha = 0.45f), radius = 4.2.dp.toPx(), center = Offset(nx, ny))
            }

            // Subtle upper-right specular glass sheen
            val sheenPath = Path().apply {
                moveTo(0f, 0f)
                lineTo(w, 0f)
                lineTo(w * 0.42f, h * 0.42f)
                lineTo(0f, h * 0.28f)
                close()
            }
            drawPath(sheenPath, color = Color.White.copy(alpha = 0.08f))

            // Subtle 4-point intelligence spark star at top-end corner
            val sx = w * 0.79f
            val sy = h * 0.21f
            val sr = minOf(w, h) * 0.085f * pulse
            val spark = Path().apply {
                moveTo(sx, sy - sr)
                quadraticTo(sx, sy, sx + sr, sy)
                quadraticTo(sx, sy, sx, sy + sr)
                quadraticTo(sx, sy, sx - sr, sy)
                quadraticTo(sx, sy, sx, sy - sr)
                close()
            }
            drawPath(spark, color = Color(0xFFBFDBFE))
        }

        // Official Apex Prism logo rendered in high-contrast crystal white & electric blue
        ApexPrismMark(
            size = innerMarkSize,
            ambientPulse = false,
            monochromeColor = Color.White.copy(alpha = 0.96f),
            onTap = onTap,
        )
    }
}

/**
 * Refined 3-node electrical pulse indicator shown while awaiting a server LLM advisor response.
 */
@Composable
fun AdvisorThinkingIndicator(modifier: Modifier = Modifier) {
    val reducedMotion = LocalReducedMotion.current
    val semantic = LocalPosSemanticColors.current
    val transition = if (!reducedMotion) rememberInfiniteTransition(label = "adv_thinking") else null
    val phaseState = transition?.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1050, easing = CubicBezierEasing(0.32f, 0f, 0.2f, 1f)),
            repeatMode = RepeatMode.Restart,
        ),
        label = "adv_thinking_phase",
    )

    Row(
        modifier = modifier.padding(horizontal = 4.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(3) { idx ->
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .graphicsLayer {
                        val p = phaseState?.value ?: 0.5f
                        val wave = sin(((p + idx * 0.28f) * Math.PI * 2.0)).toFloat() * 0.5f + 0.5f
                        alpha = 0.35f + wave * 0.65f
                        val s = 0.80f + wave * 0.35f
                        scaleX = s
                        scaleY = s
                    }
                    .clip(CircleShape)
                    .background(semantic.accent),
            )
        }
    }
}
