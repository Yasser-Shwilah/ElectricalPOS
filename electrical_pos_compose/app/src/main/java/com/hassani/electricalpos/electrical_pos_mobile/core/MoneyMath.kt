package com.hassani.electricalpos.electrical_pos_mobile.core

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

/**
 * Centralized exact decimal financial math helper matching Windows WPF
 * `Services/CurrencyService.cs` (`MidpointRounding.AwayFromZero` == `RoundingMode.HALF_UP`).
 *
 * Eliminates IEEE-754 floating-point drift and guards against NaN/Infinity poisoning
 * across all USD / SYP calculations while preserving existing Double model signatures.
 */
object MoneyMath {
    private val MATH_CTX = MathContext.DECIMAL128
    private const val USD_SCALE = 2
    private const val SYP_SCALE = 2

    /** Returns a finite value or [fallback] if null, NaN, or infinite. */
    fun finiteOr(value: Double?, fallback: Double = 0.0): Double =
        if (value != null && value.isFinite()) value else fallback

    fun isPositiveFinite(value: Double): Boolean = value.isFinite() && value > 0.0

    fun isNonNegativeFinite(value: Double): Boolean = value.isFinite() && value >= 0.0

    fun decimalOf(value: Double): BigDecimal =
        if (value.isFinite()) BigDecimal.valueOf(value) else BigDecimal.ZERO

    fun roundUsd(value: Double): Double =
        decimalOf(value).setScale(USD_SCALE, RoundingMode.HALF_UP).toDouble()

    fun roundSyp(value: Double): Double =
        decimalOf(value).setScale(SYP_SCALE, RoundingMode.HALF_UP).toDouble()

    fun roundSypWhole(value: Double): Double =
        decimalOf(value).setScale(0, RoundingMode.HALF_UP).toDouble()

    fun addUsd(a: Double, b: Double): Double =
        decimalOf(a).add(decimalOf(b), MATH_CTX).setScale(USD_SCALE, RoundingMode.HALF_UP).toDouble()

    fun subtractUsd(a: Double, b: Double): Double =
        decimalOf(a).subtract(decimalOf(b), MATH_CTX).setScale(USD_SCALE, RoundingMode.HALF_UP).toDouble()

    fun multiplyUsd(unitPrice: Double, quantity: Int): Double =
        decimalOf(unitPrice)
            .multiply(BigDecimal.valueOf(quantity.toLong()), MATH_CTX)
            .setScale(USD_SCALE, RoundingMode.HALF_UP)
            .toDouble()

    fun sumUsd(values: Iterable<Double>): Double {
        var total = BigDecimal.ZERO
        for (v in values) {
            if (v.isFinite()) {
                total = total.add(BigDecimal.valueOf(v), MATH_CTX)
            }
        }
        return total.setScale(USD_SCALE, RoundingMode.HALF_UP).toDouble()
    }

    /** Converts USD -> SYP using exact decimal arithmetic and HALF_UP rounding. */
    fun usdToSyp(amountUsd: Double, usdToSypRate: Double): Double {
        if (!isNonNegativeFinite(amountUsd) || !isPositiveFinite(usdToSypRate)) return 0.0
        return decimalOf(amountUsd)
            .multiply(decimalOf(usdToSypRate), MATH_CTX)
            .setScale(SYP_SCALE, RoundingMode.HALF_UP)
            .toDouble()
    }

    /** Converts SYP -> USD using exact decimal arithmetic and HALF_UP rounding. */
    fun sypToUsd(amountSyp: Double, usdToSypRate: Double): Double {
        if (!isNonNegativeFinite(amountSyp) || !isPositiveFinite(usdToSypRate)) return 0.0
        return decimalOf(amountSyp)
            .divide(decimalOf(usdToSypRate), MATH_CTX)
            .setScale(USD_SCALE, RoundingMode.HALF_UP)
            .toDouble()
    }

    /** Converts a discount entered in [currency] into exact USD, strictly clamped to `[0, maxUsd]`. */
    fun lineDiscountUsd(
        discountInCurrency: Double,
        currency: String,
        exchangeRate: Double,
        lineTotalUsd: Double,
    ): Double {
        val safeMax = decimalOf(lineTotalUsd).max(BigDecimal.ZERO)
        val raw = decimalOf(discountInCurrency).max(BigDecimal.ZERO)
        val discountUsd = if (currency.equals("SYP", ignoreCase = true)) {
            if (!isPositiveFinite(exchangeRate)) BigDecimal.ZERO
            else raw.divide(decimalOf(exchangeRate), MATH_CTX)
        } else {
            raw
        }
        return discountUsd.min(safeMax).setScale(USD_SCALE, RoundingMode.HALF_UP).toDouble()
    }

    /** Exact line net total (`max(0, gross - discount)`). */
    fun lineNetUsd(grossUsd: Double, discountUsd: Double): Double =
        decimalOf(grossUsd)
            .subtract(decimalOf(discountUsd), MATH_CTX)
            .max(BigDecimal.ZERO)
            .setScale(USD_SCALE, RoundingMode.HALF_UP)
            .toDouble()

    /** Safely computes profit margin percentage without NaN/Infinity. */
    fun marginPercent(profitUsd: Double, salesUsd: Double): Double {
        if (!isPositiveFinite(salesUsd) || !profitUsd.isFinite()) return 0.0
        return decimalOf(profitUsd)
            .multiply(BigDecimal.valueOf(100), MATH_CTX)
            .divide(decimalOf(salesUsd), MATH_CTX)
            .setScale(2, RoundingMode.HALF_UP)
            .toDouble()
    }
}
