package com.hassani.electricalpos.electrical_pos_mobile.core

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/**
 * Tactile haptic engine inspired by Duolingo's crisp mechanical feedback patterns.
 * Uses Android 12+ (minSdk 31) VibratorManager & VibrationEffect.Composition primitives
 * when supported by the motor, with tuned waveform fallbacks for universal consistency.
 */
class PosHaptics(context: Context) {
    @Volatile
    var enabled: Boolean = true

    private val vibrator: Vibrator? = runCatching {
        val manager = context.applicationContext.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
        manager?.defaultVibrator?.takeIf { it.hasVibrator() }
    }.getOrNull()

    private val hasClick: Boolean = vibrator?.areAllPrimitivesSupported(VibrationEffect.Composition.PRIMITIVE_CLICK) == true
    private val hasTick: Boolean = vibrator?.areAllPrimitivesSupported(VibrationEffect.Composition.PRIMITIVE_TICK) == true
    private val hasLowTick: Boolean = vibrator?.areAllPrimitivesSupported(VibrationEffect.Composition.PRIMITIVE_LOW_TICK) == true
    private val hasQuickRise: Boolean = vibrator?.areAllPrimitivesSupported(VibrationEffect.Composition.PRIMITIVE_QUICK_RISE) == true
    private val hasThud: Boolean = vibrator?.areAllPrimitivesSupported(VibrationEffect.Composition.PRIMITIVE_THUD) == true

    /** Subtle mechanical tick for buttons, chips, and menus. */
    fun tap() = play {
        if (hasTick) {
            VibrationEffect.startComposition()
                .addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, 0.55f)
                .compose()
        } else {
            VibrationEffect.createOneShot(10L, 65)
        }
    }

    /** Ultra-light detent when switching bottom-bar tabs. */
    fun tabSwitch() = play {
        if (hasLowTick) {
            VibrationEffect.startComposition()
                .addPrimitive(VibrationEffect.Composition.PRIMITIVE_LOW_TICK, 0.45f)
                .compose()
        } else if (hasTick) {
            VibrationEffect.startComposition()
                .addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, 0.40f)
                .compose()
        } else {
            VibrationEffect.createOneShot(8L, 48)
        }
    }

    /** Snappy Duolingo-style "pop-tick" when adding a product to the cart. */
    fun addItem() = play {
        if (hasLowTick && hasClick) {
            VibrationEffect.startComposition()
                .addPrimitive(VibrationEffect.Composition.PRIMITIVE_LOW_TICK, 0.48f)
                .addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 0.72f, 28)
                .compose()
        } else if (hasClick) {
            VibrationEffect.startComposition()
                .addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 0.70f)
                .compose()
        } else {
            VibrationEffect.createWaveform(
                longArrayOf(0L, 11L, 26L, 14L),
                intArrayOf(0, 90, 0, 150),
                -1,
            )
        }
    }

    /** Crisp single click for steppers and quantity increments. */
    fun stepper() = play {
        if (hasTick) {
            VibrationEffect.startComposition()
                .addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, 0.65f)
                .compose()
        } else {
            VibrationEffect.createOneShot(12L, 85)
        }
    }

    /** Distinctive tactile switch click reflecting on/off state. */
    fun toggle(checked: Boolean) = play {
        if (checked && hasClick) {
            VibrationEffect.startComposition()
                .addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 0.72f)
                .compose()
        } else if (!checked && hasLowTick) {
            VibrationEffect.startComposition()
                .addPrimitive(VibrationEffect.Composition.PRIMITIVE_LOW_TICK, 0.50f)
                .compose()
        } else {
            VibrationEffect.createOneShot(if (checked) 16L else 10L, if (checked) 120 else 65)
        }
    }

    /** Signature Duolingo rising celebratory double-pulse (sale complete, rate saved, login success). */
    fun success() = play {
        if (hasLowTick && hasQuickRise) {
            VibrationEffect.startComposition()
                .addPrimitive(VibrationEffect.Composition.PRIMITIVE_LOW_TICK, 0.60f)
                .addPrimitive(VibrationEffect.Composition.PRIMITIVE_QUICK_RISE, 0.85f, 52)
                .compose()
        } else if (hasClick) {
            VibrationEffect.startComposition()
                .addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 0.62f)
                .addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 0.95f, 62)
                .compose()
        } else {
            VibrationEffect.createWaveform(
                longArrayOf(0L, 18L, 48L, 28L),
                intArrayOf(0, 110, 0, 210),
                -1,
            )
        }
    }

    /** Soft firm double-thud for validation warnings, out-of-stock, or failed requests. */
    fun warning() = play {
        if (hasThud) {
            VibrationEffect.startComposition()
                .addPrimitive(VibrationEffect.Composition.PRIMITIVE_THUD, 0.72f)
                .addPrimitive(VibrationEffect.Composition.PRIMITIVE_THUD, 0.55f, 75)
                .compose()
        } else {
            VibrationEffect.createWaveform(
                longArrayOf(0L, 28L, 65L, 24L),
                intArrayOf(0, 155, 0, 115),
                -1,
            )
        }
    }

    /** Delicate resonant pulse when tapping the living Apex Prism emblem. */
    fun logoPulse() = play {
        if (hasQuickRise && hasTick) {
            VibrationEffect.startComposition()
                .addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, 0.45f)
                .addPrimitive(VibrationEffect.Composition.PRIMITIVE_QUICK_RISE, 0.58f, 38)
                .compose()
        } else {
            VibrationEffect.createWaveform(
                longArrayOf(0L, 10L, 35L, 16L),
                intArrayOf(0, 75, 0, 125),
                -1,
            )
        }
    }

    private inline fun play(build: () -> VibrationEffect) {
        if (!enabled) return
        val v = vibrator ?: return
        runCatching {
            val effect = build()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                v.vibrate(effect)
            } else {
                @Suppress("DEPRECATION")
                v.vibrate(effect)
            }
        }
    }
}
