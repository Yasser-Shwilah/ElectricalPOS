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
    private val appContext = context.applicationContext

    @Volatile
    var enabled: Boolean = true

    @Volatile
    private var lastEventTimeMs: Long = 0L

    private val vibrator: Vibrator? = runCatching {
        val manager = appContext.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
        manager?.defaultVibrator?.takeIf { it.hasVibrator() }
    }.getOrNull()

    private val hasClick: Boolean = vibrator?.areAllPrimitivesSupported(VibrationEffect.Composition.PRIMITIVE_CLICK) == true
    private val hasTick: Boolean = vibrator?.areAllPrimitivesSupported(VibrationEffect.Composition.PRIMITIVE_TICK) == true
    private val hasLowTick: Boolean = vibrator?.areAllPrimitivesSupported(VibrationEffect.Composition.PRIMITIVE_LOW_TICK) == true
    private val hasQuickRise: Boolean = vibrator?.areAllPrimitivesSupported(VibrationEffect.Composition.PRIMITIVE_QUICK_RISE) == true
    private val hasThud: Boolean = vibrator?.areAllPrimitivesSupported(VibrationEffect.Composition.PRIMITIVE_THUD) == true

    private fun isSystemHapticAllowed(): Boolean = runCatching {
        android.provider.Settings.System.getInt(
            appContext.contentResolver,
            android.provider.Settings.System.HAPTIC_FEEDBACK_ENABLED,
            1,
        ) != 0
    }.getOrDefault(true)

    /** Ultra-delicate mechanical whisper when focusing an input field. */
    fun focus() = play(minIntervalMs = 45L) {
        if (hasLowTick) {
            VibrationEffect.startComposition()
                .addPrimitive(VibrationEffect.Composition.PRIMITIVE_LOW_TICK, 0.30f)
                .compose()
        } else if (hasTick) {
            VibrationEffect.startComposition()
                .addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, 0.28f)
                .compose()
        } else {
            VibrationEffect.createPredefined(VibrationEffect.EFFECT_TICK)
        }
    }

    /** Crisp detent for chips, segmented controls, sort/filter options, and menu selections. */
    fun selection() = play(minIntervalMs = 38L) {
        if (hasLowTick) {
            VibrationEffect.startComposition()
                .addPrimitive(VibrationEffect.Composition.PRIMITIVE_LOW_TICK, 0.52f)
                .compose()
        } else if (hasTick) {
            VibrationEffect.startComposition()
                .addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, 0.48f)
                .compose()
        } else {
            VibrationEffect.createPredefined(VibrationEffect.EFFECT_TICK)
        }
    }

    /** Subtle mechanical tick for buttons, rows, and menus. */
    fun tap() = play(minIntervalMs = 35L) {
        if (hasTick) {
            VibrationEffect.startComposition()
                .addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, 0.55f)
                .compose()
        } else {
            VibrationEffect.createPredefined(VibrationEffect.EFFECT_CLICK)
        }
    }

    /** Feather-light feedback when opening a modal sheet or dialog. */
    fun sheetOpen() = play(minIntervalMs = 90L) {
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
            VibrationEffect.createPredefined(VibrationEffect.EFFECT_TICK)
        }
    }

    /** Soft gentle detent when dismissing a sheet. */
    fun sheetDismiss() = play(minIntervalMs = 90L) {
        if (hasLowTick) {
            VibrationEffect.startComposition()
                .addPrimitive(VibrationEffect.Composition.PRIMITIVE_LOW_TICK, 0.32f)
                .compose()
        } else {
            VibrationEffect.createPredefined(VibrationEffect.EFFECT_TICK)
        }
    }

    /** Ultra-light detent when switching bottom-bar tabs. */
    fun tabSwitch() = play(minIntervalMs = 55L) {
        if (hasLowTick) {
            VibrationEffect.startComposition()
                .addPrimitive(VibrationEffect.Composition.PRIMITIVE_LOW_TICK, 0.45f)
                .compose()
        } else if (hasTick) {
            VibrationEffect.startComposition()
                .addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, 0.40f)
                .compose()
        } else {
            VibrationEffect.createPredefined(VibrationEffect.EFFECT_TICK)
        }
    }

    /** Subtle elastic tick for pull-to-refresh or manual sync triggers. */
    fun refresh() = play(minIntervalMs = 120L) {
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
    fun addItem() = play(minIntervalMs = 45L) {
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
            VibrationEffect.createPredefined(VibrationEffect.EFFECT_CLICK)
        }
    }

    /** Crisp single click for steppers and quantity increments. */
    fun stepper() = play(minIntervalMs = 32L) {
        if (hasTick) {
            VibrationEffect.startComposition()
                .addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, 0.65f)
                .compose()
        } else {
            VibrationEffect.createPredefined(VibrationEffect.EFFECT_TICK)
        }
    }

    /** Distinctive tactile switch click reflecting on/off state. */
    fun toggle(checked: Boolean) = play(minIntervalMs = 55L) {
        if (checked && hasClick) {
            VibrationEffect.startComposition()
                .addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 0.72f)
                .compose()
        } else if (!checked && hasLowTick) {
            VibrationEffect.startComposition()
                .addPrimitive(VibrationEffect.Composition.PRIMITIVE_LOW_TICK, 0.50f)
                .compose()
        } else {
            VibrationEffect.createPredefined(
                if (checked) VibrationEffect.EFFECT_CLICK else VibrationEffect.EFFECT_TICK,
            )
        }
    }

    /** Signature rising celebratory double-pulse (rate saved, CRUD save, login success). */
    fun success() = play(minIntervalMs = 80L) {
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
            VibrationEffect.createPredefined(VibrationEffect.EFFECT_DOUBLE_CLICK)
        }
    }

    /**
     * Celebratory multi-beat crescendo for completed sales — timed with the animated
     * checkmark lock-in and optical pulse rings in [SaleSuccessOverlay].
     */
    fun saleCelebration() = play(minIntervalMs = 200L) {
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
            VibrationEffect.createPredefined(VibrationEffect.EFFECT_DOUBLE_CLICK)
        }
    }

    /** Soft firm double-thud for validation warnings, out-of-stock, or failed requests. */
    fun warning() = play(minIntervalMs = 80L) {
        if (hasThud) {
            VibrationEffect.startComposition()
                .addPrimitive(VibrationEffect.Composition.PRIMITIVE_THUD, 0.72f)
                .addPrimitive(VibrationEffect.Composition.PRIMITIVE_THUD, 0.55f, 75)
                .compose()
        } else {
            VibrationEffect.createPredefined(VibrationEffect.EFFECT_HEAVY_CLICK)
        }
    }

    /** Heavy decisive confirm thud for destructive actions (delete / clear cart). */
    fun destructive() = play(minIntervalMs = 100L) {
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
            VibrationEffect.createPredefined(VibrationEffect.EFFECT_HEAVY_CLICK)
        }
    }

    /** Delicate resonant pulse when tapping the living Apex Prism emblem. */
    fun logoPulse() = play(minIntervalMs = 110L) {
        if (hasQuickRise && hasTick) {
            VibrationEffect.startComposition()
                .addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, 0.45f)
                .addPrimitive(VibrationEffect.Composition.PRIMITIVE_QUICK_RISE, 0.58f, 38)
                .compose()
        } else {
            VibrationEffect.createPredefined(VibrationEffect.EFFECT_CLICK)
        }
    }

    private inline fun play(minIntervalMs: Long = 35L, build: () -> VibrationEffect) {
        if (!enabled) return
        if (!isSystemHapticAllowed()) return
        val now = android.os.SystemClock.uptimeMillis()
        if (now - lastEventTimeMs < minIntervalMs) return
        val v = vibrator ?: return
        lastEventTimeMs = now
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
