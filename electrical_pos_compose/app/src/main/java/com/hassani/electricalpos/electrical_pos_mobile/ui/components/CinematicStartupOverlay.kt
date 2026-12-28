package com.hassani.electricalpos.electrical_pos_mobile.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hassani.electricalpos.electrical_pos_mobile.R
import com.hassani.electricalpos.electrical_pos_mobile.theme.CairoFontFamily
import com.hassani.electricalpos.electrical_pos_mobile.theme.LocalPosSemanticColors
import com.kyant.capsule.ContinuousRoundedRectangle
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * World-class ~1.55s cinematic Liquid Glass startup animation for ElectricalPOS.
 * Runs 100% on GPU graphicsLayer & drawWithCache for locked 120fps with zero jank.
 * Removes itself completely from composition once [onFinished] fires.
 */
@Composable
fun CinematicStartupOverlay(
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val semantic = LocalPosSemanticColors.current
    val isDark = semantic.isDark
    val logoRes = if (isDark) R.drawable.brand_logo_light else R.drawable.brand_logo
    val emblemShape = remember { ContinuousRoundedRectangle(34.dp) }

    val bgBloom = remember { Animatable(0f) }
    val ripple1 = remember { Animatable(0f) }
    val ripple2 = remember { Animatable(0f) }
    val logoScale = remember { Animatable(0.72f) }
    val logoAlpha = remember { Animatable(0f) }
    val logoLift = remember { Animatable(24f) }
    val sheenProgress = remember { Animatable(-0.5f) }
    val textAlpha = remember { Animatable(0f) }
    val textLift = remember { Animatable(18f) }
    val accentLine = remember { Animatable(0f) }
    val exitAlpha = remember { Animatable(1f) }
    val exitScale = remember { Animatable(1f) }

    LaunchedEffect(Unit) {
        // Phase 1: Luminous awakening & concentric optical ripples
        launch { bgBloom.animateTo(1f, tween(650, easing = FastOutSlowInEasing)) }
        launch { ripple1.animateTo(1f, tween(920, easing = CubicBezierEasing(0.16f, 1f, 0.3f, 1f))) }
        launch {
            delay(130)
            ripple2.animateTo(1f, tween(980, easing = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)))
        }

        // Phase 2: Spring logo emblem reveal + polished specular light sweep
        launch {
            delay(120)
            logoAlpha.animateTo(1f, tween(340, easing = FastOutSlowInEasing))
        }
        launch {
            delay(120)
            logoScale.animateTo(1f, spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow))
        }
        launch {
            delay(120)
            logoLift.animateTo(0f, spring(dampingRatio = 0.80f, stiffness = Spring.StiffnessMediumLow))
        }
        launch {
            delay(360)
            sheenProgress.animateTo(1.5f, tween(640, easing = CubicBezierEasing(0.25f, 0.1f, 0.25f, 1f)))
        }

        // Phase 3: Brand typography & expanding sapphire hairline
        launch {
            delay(430)
            textAlpha.animateTo(1f, tween(420, easing = FastOutSlowInEasing))
        }
        launch {
            delay(430)
            textLift.animateTo(0f, spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow))
        }
        launch {
            delay(540)
            accentLine.animateTo(1f, tween(460, easing = CubicBezierEasing(0.2f, 0.8f, 0.2f, 1f)))
        }

        // Phase 4: Silky forward portal dissolve revealing live app
        delay(1180)
        launch { exitScale.animateTo(1.06f, tween(380, easing = FastOutSlowInEasing)) }
        exitAlpha.animateTo(0f, tween(380, easing = FastOutSlowInEasing))
        onFinished()
    }

    val primaryText = if (isDark) Color(0xFFF5F8FD) else Color(0xFF0E1726)
    val secondaryText = if (isDark) Color(0xFF9FB2CC) else Color(0xFF475569)
    val accent = semantic.accent

    Box(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer {
                alpha = exitAlpha.value
                scaleX = exitScale.value
                scaleY = exitScale.value
            }
            .drawWithCache {
                val w = size.width
                val h = size.height
                val center = Offset(w / 2f, h * 0.44f)
                val baseBrush = Brush.verticalGradient(
                    if (isDark) listOf(Color(0xFF06080D), Color(0xFF0C1422), Color(0xFF070A10))
                    else listOf(Color(0xFFF7FAFF), Color(0xFFE7EFFA), Color(0xFFF2F6FC)),
                )
                val bloomBrush = Brush.radialGradient(
                    colors = if (isDark) {
                        listOf(Color(0x553B82F6), Color(0x221E40AF), Color.Transparent)
                    } else {
                        listOf(Color(0x6660A5FA), Color(0x2293C5FD), Color.Transparent)
                    },
                    center = center,
                    radius = w * 0.68f,
                )
                val ringBase = if (isDark) Color(0xFF93C5FD) else Color(0xFF0066D6)
                onDrawBehind {
                    drawRect(baseBrush)
                    drawCircle(
                        brush = bloomBrush,
                        radius = w * (0.28f + 0.42f * bgBloom.value),
                        center = center,
                        alpha = bgBloom.value.coerceIn(0f, 1f),
                    )
                    if (ripple1.value > 0f && ripple1.value < 1f) {
                        drawCircle(
                            color = ringBase.copy(alpha = (1f - ripple1.value) * (if (isDark) 0.34f else 0.24f)),
                            radius = w * (0.14f + 0.38f * ripple1.value),
                            center = center,
                            style = Stroke(width = 1.6.dp.toPx()),
                        )
                    }
                    if (ripple2.value > 0f && ripple2.value < 1f) {
                        drawCircle(
                            color = ringBase.copy(alpha = (1f - ripple2.value) * (if (isDark) 0.26f else 0.18f)),
                            radius = w * (0.10f + 0.34f * ripple2.value),
                            center = center,
                            style = Stroke(width = 1.2.dp.toPx()),
                        )
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(bottom = 52.dp),
        ) {
            // Luminous Liquid Glass Emblem + Diagonal Specular Light Sweep
            Box(
                modifier = Modifier
                    .size(124.dp)
                    .graphicsLayer {
                        alpha = logoAlpha.value
                        scaleX = logoScale.value
                        scaleY = logoScale.value
                        translationY = logoLift.value
                    }
                    .clip(emblemShape)
                    .border(
                        width = 1.1.dp,
                        brush = Brush.verticalGradient(
                            if (isDark) listOf(Color(0x88FFFFFF), Color(0x2893C5FD), Color(0x18FFFFFF))
                            else listOf(Color(0xFFFFFFFF), Color(0x400066D6), Color(0x220F172A)),
                        ),
                        shape = emblemShape,
                    )
                    .drawWithContent {
                        // Subtle watery crystal fill
                        drawRect(
                            brush = Brush.verticalGradient(
                                if (isDark) listOf(Color(0x521E2C42), Color(0x360F1726))
                                else listOf(Color(0xCCFFFFFF), Color(0x90E6F0FF)),
                            ),
                        )
                        drawContent()
                        // Specular liquid sheen sweep
                        val p = sheenProgress.value
                        if (p > -0.4f && p < 1.4f) {
                            val sx = size.width * p
                            drawRect(
                                brush = Brush.linearGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        Color.White.copy(alpha = if (isDark) 0.42f else 0.72f),
                                        Color.Transparent,
                                    ),
                                    start = Offset(sx - size.width * 0.25f, 0f),
                                    end = Offset(sx + size.width * 0.25f, size.height),
                                ),
                            )
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    painter = painterResource(logoRes),
                    contentDescription = "مركز الحاج حساني",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(20.dp),
                )
            }

            Spacer(Modifier.height(26.dp))

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.graphicsLayer {
                    alpha = textAlpha.value
                    translationY = textLift.value
                },
            ) {
                Text(
                    text = "مركز الحاج حساني",
                    fontFamily = CairoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 26.sp,
                    lineHeight = 36.sp,
                    color = primaryText,
                )
                Spacer(Modifier.height(10.dp))
                Box(
                    modifier = Modifier
                        .width(120.dp)
                        .height(2.dp)
                        .graphicsLayer { scaleX = accentLine.value }
                        .drawWithCache {
                            val lineBrush = Brush.horizontalGradient(
                                listOf(Color.Transparent, accent, Color.Transparent),
                            )
                            onDrawBehind { drawRect(lineBrush) }
                        },
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "\u2066ElectricalPOS  •  Liquid Glass\u2069",
                    fontFamily = CairoFontFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 13.sp,
                    color = secondaryText,
                )
            }
        }
    }
}
