package com.hassani.electricalpos.electrical_pos_mobile.core

import android.content.Context
import android.provider.Settings
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext

/**
 * Provides whether Android system reduced-motion / disabled animator scale is active.
 */
val LocalReducedMotion = compositionLocalOf { false }

/**
 * Reads Android's global animator duration scale so animations gracefully respect
 * accessibility & developer reduced-motion settings.
 */
fun isSystemReducedMotion(context: Context): Boolean = runCatching {
    val scale = Settings.Global.getFloat(
        context.contentResolver,
        Settings.Global.ANIMATOR_DURATION_SCALE,
        1f,
    )
    scale <= 0.05f
}.getOrDefault(false)

@Composable
fun rememberSystemReducedMotion(): Boolean {
    val context = LocalContext.current
    return remember(context) { isSystemReducedMotion(context) }
}

object PosMotionDurations {
    const val MICRO: Int = 130
    const val SMALL: Int = 180
    const val STANDARD: Int = 260
    const val EMPHASIS: Int = 340
    const val REVEAL: Int = 460
    const val COUNTER: Int = 500
}

object PosMotionEasings {
    val Decelerate = androidx.compose.animation.core.CubicBezierEasing(0.22f, 1.0f, 0.36f, 1.0f)
    val Standard = androidx.compose.animation.core.FastOutSlowInEasing
    val Exit = androidx.compose.animation.core.CubicBezierEasing(0.4f, 0.0f, 1.0f, 1.0f)
}

/**
 * Centralized physics-based motion language for ElectricalPOS.
 * Tuned for crisp, zero-jitter 120Hz responsiveness without excessive bouncing.
 */
object PosMotion {
    /** Snappy detent for chips, buttons, press feedback, and toggles. */
    fun <T> snappy(reducedMotion: Boolean = false): FiniteAnimationSpec<T> =
        if (reducedMotion) snap() else spring(
            dampingRatio = 0.76f,
            stiffness = Spring.StiffnessMedium,
        )

    /** Balanced physical motion for tab transitions, cards, and layout shifts. */
    fun <T> standard(reducedMotion: Boolean = false): FiniteAnimationSpec<T> =
        if (reducedMotion) snap() else spring(
            dampingRatio = 0.84f,
            stiffness = Spring.StiffnessMediumLow,
        )

    /** Smooth gentle motion for floating toasts and ambient reveals. */
    fun <T> gentle(reducedMotion: Boolean = false): FiniteAnimationSpec<T> =
        if (reducedMotion) snap() else spring(
            dampingRatio = 0.90f,
            stiffness = Spring.StiffnessLow,
        )

    /** Subtle tactile pop reserved strictly for celebratory badges and added items. */
    fun <T> subtlePop(reducedMotion: Boolean = false): FiniteAnimationSpec<T> =
        if (reducedMotion) snap() else spring(
            dampingRatio = 0.64f,
            stiffness = Spring.StiffnessMedium,
        )

    /** Fast opacity settle paired with spring translations. */
    fun fadeSpec(durationMs: Int = PosMotionDurations.SMALL, reducedMotion: Boolean = false): FiniteAnimationSpec<Float> =
        if (reducedMotion) snap() else tween(durationMillis = durationMs, easing = PosMotionEasings.Standard)

    /** Consistent color tint transition for chips, tabs, borders, and selection indicators. */
    fun colorSpec(durationMs: Int = PosMotionDurations.MICRO, reducedMotion: Boolean = false): FiniteAnimationSpec<androidx.compose.ui.graphics.Color> =
        if (reducedMotion) snap() else tween(durationMillis = durationMs, easing = PosMotionEasings.Standard)

    /** Smooth enter transition for expandable lists and contextual tooltips. */
    fun expandEnter(reducedMotion: Boolean = false): androidx.compose.animation.EnterTransition =
        if (reducedMotion) {
            androidx.compose.animation.fadeIn(snap())
        } else {
            androidx.compose.animation.fadeIn(tween(PosMotionDurations.MICRO, easing = PosMotionEasings.Decelerate)) +
                androidx.compose.animation.expandVertically(standard(false))
        }

    /** Clean exit transition for expandable lists and contextual tooltips. */
    fun expandExit(reducedMotion: Boolean = false): androidx.compose.animation.ExitTransition =
        if (reducedMotion) {
            androidx.compose.animation.fadeOut(snap())
        } else {
            androidx.compose.animation.fadeOut(tween(PosMotionDurations.MICRO, easing = PosMotionEasings.Exit)) +
                androidx.compose.animation.shrinkVertically(snappy(false))
        }
}

/**
 * Lightweight GPU-only spring press scale modifier (`graphicsLayer` only, zero relayout).
 */
fun Modifier.posPressScale(
    pressedScale: Float = 0.96f,
    interactionSource: MutableInteractionSource? = null,
): Modifier = composed {
    val reduced = LocalReducedMotion.current
    val source = interactionSource ?: remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && !reduced) pressedScale else 1f,
        animationSpec = PosMotion.snappy(reduced),
        label = "pos_press_scale",
    )
    graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/**
 * Clickable modifier with subtle spring press scaling for interactive glass cards & chips.
 */
fun Modifier.posSpringClickable(
    pressedScale: Float = 0.965f,
    enabled: Boolean = true,
    onClick: () -> Unit,
): Modifier = composed {
    val source = remember { MutableInteractionSource() }
    this
        .posPressScale(pressedScale = pressedScale, interactionSource = source)
        .clickable(
            interactionSource = source,
            indication = null,
            enabled = enabled,
            onClick = onClick,
        )
}
