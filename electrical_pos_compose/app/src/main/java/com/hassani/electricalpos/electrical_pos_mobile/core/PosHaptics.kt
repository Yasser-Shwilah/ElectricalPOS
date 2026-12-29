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

    /** Ultra-delicate mechanical whisper when focusing an input field. */
    fun focus() = play {
        if (hasLowTick) {
            VibrationEffect.startComposition()
                .addPrimitive(VibrationEffect.Composition.PRIMITIVE_LOW_TICK, 0.30f)
                .compose()
        } else if (hasTick) {
            VibrationEffect.startComposition()
                .addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, 0.28f)
                .compose()
        } else {
            VibrationEffect.createOneShot(6L, 38)
        }
    }

    /** Crisp detent for chips, segmented controls, sort/filter options, and menu selections. */
    fun selection() = play {
        if (hasLowTick) {
            VibrationEffect.startComposition()
                .addPrimitive(VibrationEffect.Composition.PRIMITIVE_LOW_TICK, 0.52f)
                .compose()
        } else if (hasTick) {
            VibrationEffect.startComposition()
                .addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, 0.48f)
                .compose()
        } else {
            VibrationEffect.createOneShot(9L, 58)
        }
    }

    /** Subtle mechanical tick for buttons, rows, and menus. */
    fun tap() = play {
        if (hasTick) {
            VibrationEffect.startComposition()
                .addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, 0.55f)
                .compose()
        } else {
            VibrationEffect.createOneShot(10L, 65)
        }
    }

    /** Feather-light feedback when opening a modal sheet or dialog. */
    fun sheetOpen() = play {
        if (hasLowTick && hasTick) {
            VibrationEffect.startComposition()
                .addPrimitive(VibrationEffect.Composition.PRIMITIVE_LOW_TICK, 0.34f)
                .addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, 0.42f, 22)
                .compose()
        } else if (hasLowTick) {
            VibrationEffect.startComposition()
                .addPrimitive(VibrationEffect.Composition.PRIMITIVE_LOW_TICK, 0.44f)
                .compose()
        } else {
            VibrationEffect.createOneShot(9L, 52)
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

    /** Subtle elastic tick for pull-to-refresh or manual sync triggers. */
    fun refresh() = play {
        if (hasTick && hasLowTick) {
            VibrationEffect.startComposition()
                .addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, 0.38f)
                .addPrimitive(VibrationEffect.Composition.PRIMITIVE_LOW_TICK, 0.56f, 40)
                .compose()
        } else {
            VibrationEffect.createWaveform(
                longArrayOf(0L, 8L, 38L, 12L),
                intArrayOf(0, 62, 0, 96),
                -1,
            )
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

    /** Signature Duolingo rising celebratory double-pulse (rate saved, CRUD save, login success). */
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

    /**
     * Celebratory multi-beat crescendo for completed sales — timed with the animated
     * checkmark lock-in and optical pulse rings in [SaleSuccessOverlay].
     */
    fun saleCelebration() = play {
        if (hasLowTick && hasTick && hasClick && hasQuickRise) {
            VibrationEffect.startComposition()
                .addPrimitive(VibrationEffect.Composition.PRIMITIVE_LOW_TICK, 0.45f)
                .addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, 0.62f, 52)
                .addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 0.86f, 68)
                .addPrimitive(VibrationEffect.Composition.PRIMITIVE_QUICK_RISE, 1.0f, 74)
                .compose()
        } else if (hasClick) {
            VibrationEffect.startComposition()
                .addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 0.48f)
                .addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 0.72f, 58)
                .addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 1.0f, 72)
                .compose()
        } else {
            VibrationEffect.createWaveform(
                longArrayOf(0L, 14L, 46L, 18L, 58L, 34L),
                intArrayOf(0, 95, 0, 145, 0, 235),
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

    /** Heavy decisive confirm thud for destructive actions (delete / clear cart). */
    fun destructive() = play {
        if (hasThud && hasClick) {
            VibrationEffect.startComposition()
                .addPrimitive(VibrationEffect.Composition.PRIMITIVE_THUD, 0.88f)
                .addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 0.58f, 65)
                .compose()
        } else if (hasThud) {
            VibrationEffect.startComposition()
                .addPrimitive(VibrationEffect.Composition.PRIMITIVE_THUD, 0.90f)
                .compose()
        } else {
            VibrationEffect.createWaveform(
                longArrayOf(0L, 36L, 50L, 16L),
                intArrayOf(0, 195, 0, 115),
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
