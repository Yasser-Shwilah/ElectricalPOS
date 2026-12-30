package com.hassani.electricalpos.electrical_pos_mobile.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hassani.electricalpos.electrical_pos_mobile.theme.CairoFontFamily
import com.hassani.electricalpos.electrical_pos_mobile.theme.LocalPosSemanticColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Minimal, restrained architectural splash animation (~1.42s) for AL-HAJ HASSNI TRADING.
 * Assembles the 4 exact geometric segments of "Apex Prism" in sequence with natural
 * cubic-bezier easing, emits a single crisp diamond ripple, reveals the brand name,
 * and smoothly dissolves into the live application without blocking initialization.
 */
@Composable
fun CinematicStartupOverlay(
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val reducedMotion = com.hassani.electricalpos.electrical_pos_mobile.core.LocalReducedMotion.current
    val isDark = LocalPosSemanticColors.current.isDark
    val bgColor = if (isDark) Color(0xFF070D17) else Color(0xFFF6F8FC)
    val titleColor = if (isDark) Color(0xFFF5F8FD) else Color(0xFF0B1F3A)

    val leftWing = remember { Animatable(0f) }
    val rightWing = remember { Animatable(0f) }
    val foundationBar = remember { Animatable(0f) }
    val energyCore = remember { Animatable(0f) }
    val coreRotation = remember { Animatable(-45f) }
    val coreRipple = remember { Animatable(0f) }
    val textAlpha = remember { Animatable(0f) }
    val textLift = remember { Animatable(14f) }
    val exitAlpha = remember { Animatable(1f) }
    val exitScale = remember { Animatable(1f) }

    LaunchedEffect(reducedMotion) {
        if (reducedMotion) {
            onFinished()
            return@LaunchedEffect
        }
        val archEase = CubicBezierEasing(0.20f, 1f, 0.34f, 1f)

        // Sequential architectural assembly (no bouncing, no clutter)
        launch { leftWing.animateTo(1f, tween(380, easing = archEase)) }
        launch {
            delay(95)
            rightWing.animateTo(1f, tween(380, easing = archEase))
        }
        launch {
            delay(190)
            foundationBar.animateTo(1f, tween(360, easing = archEase))
        }
        launch {
            delay(310)
            energyCore.animateTo(1f, tween(360, easing = archEase))
        }
        launch {
            delay(310)
            coreRotation.animateTo(0f, tween(420, easing = archEase))
        }

        // Single restrained geometric opacity ripple from the settled energy core
        launch {
            delay(560)
            coreRipple.animateTo(1f, tween(520, easing = CubicBezierEasing(0.16f, 1f, 0.30f, 1f)))
        }

        // Brand typography rises cleanly beneath the assembled symbol
        launch {
            delay(460)
            textAlpha.animateTo(1f, tween(360, easing = FastOutSlowInEasing))
        }
        launch {
            delay(460)
            textLift.animateTo(0f, tween(380, easing = archEase))
        }

        // Smooth forward dissolve into the live application
        delay(1080)
        launch { exitScale.animateTo(1.035f, tween(340, easing = FastOutSlowInEasing)) }
        exitAlpha.animateTo(0f, tween(340, easing = FastOutSlowInEasing))
        onFinished()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer {
                alpha = exitAlpha.value
                scaleX = exitScale.value
                scaleY = exitScale.value
            }
            .background(bgColor)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onFinished,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(bottom = 36.dp),
        ) {
            ApexPrismMark(
                size = 128.dp,
                ambientPulse = false,
                leftProgress = leftWing.value,
                rightProgress = rightWing.value,
                baseProgress = foundationBar.value,
                coreProgress = energyCore.value,
                coreRotationDeg = coreRotation.value,
                rippleProgress = coreRipple.value,
            )

            Spacer(Modifier.height(22.dp))

            Text(
                text = "الحاج حساني للتجارة",
                fontFamily = CairoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 25.sp,
                lineHeight = 34.sp,
                color = titleColor,
                modifier = Modifier.graphicsLayer {
                    alpha = textAlpha.value
                    translationY = textLift.value
                },
            )
        }
    }
}
