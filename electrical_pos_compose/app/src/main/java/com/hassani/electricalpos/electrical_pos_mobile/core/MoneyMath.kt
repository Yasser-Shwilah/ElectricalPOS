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

    /**
     * Exact gross line total in the active invoice currency (USD or whole SYP).
     * Avoids floating-point drift and round-tripping through rounded 2-decimal USD.
     */
    fun lineGrossDisplay(lineTotalUsd: Double, currency: String, exchangeRate: Double): Double =
        if (currency.equals("SYP", ignoreCase = true)) {
            roundSypWhole(usdToSyp(lineTotalUsd, exchangeRate))
        } else {
            roundUsd(lineTotalUsd)
        }

    /**
     * Clamps a line discount directly in the invoice currency (whole SYP for SYP, 2-decimal USD for USD)
     * so entering e.g. 100 SYP on a 7,360,000 SYP line subtracts exactly 100 SYP rather than 115 SYP.
     */
    fun lineDiscountDisplay(
        discountInCurrency: Double,
        currency: String,
        exchangeRate: Double,
        lineTotalUsd: Double,
    ): Double {
        val gross = lineGrossDisplay(lineTotalUsd, currency, exchangeRate)
        val raw = decimalOf(discountInCurrency).max(BigDecimal.ZERO)
        val clamped = raw.min(decimalOf(gross))
        return if (currency.equals("SYP", ignoreCase = true)) {
            clamped.setScale(0, RoundingMode.HALF_UP).toDouble()
        } else {
            clamped.setScale(USD_SCALE, RoundingMode.HALF_UP).toDouble()
        }
    }

    /** Exact line net total calculated directly in the active invoice currency (`max(0, gross - discount)`). */
    fun lineNetDisplay(
        lineTotalUsd: Double,
        discountInCurrency: Double,
        currency: String,
        exchangeRate: Double,
    ): Double {
        val gross = decimalOf(lineGrossDisplay(lineTotalUsd, currency, exchangeRate))
        val disc = decimalOf(lineDiscountDisplay(discountInCurrency, currency, exchangeRate, lineTotalUsd))
        val net = gross.subtract(disc, MATH_CTX).max(BigDecimal.ZERO)
        return if (currency.equals("SYP", ignoreCase = true)) {
            net.setScale(0, RoundingMode.HALF_UP).toDouble()
        } else {
            net.setScale(USD_SCALE, RoundingMode.HALF_UP).toDouble()
        }
    }

    /**
     * Parses numeric user input cleanly across Arabic-Indic digits (`٠-٩`), Persian digits (`۰-۹`),
     * Arabic decimal separators (`٫`), and grouping commas/spaces.
     */
    fun parseLocalizedDouble(raw: String?): Double? {
        if (raw.isNullOrBlank()) return null
        val normalized = buildString(raw.length) {
            for (ch in raw.trim()) {
                when (ch) {
                    in '٠'..'٩' -> append('0' + (ch - '٠'))
                    in '۰'..'۹' -> append('0' + (ch - '۰'))
                    '٫' -> append('.')
                    '٬', ' ', '\u00A0', '\u2066', '\u2069' -> Unit
                    else -> append(ch)
                }
            }
        }
        if (normalized.isEmpty()) return null
        // Handle ',' unambiguously: if there's a '.' already, commas are thousands separators;
        // if multiple commas exist, they are thousands separators;
        // if a single comma is followed by 1..2 digits, treat as decimal separator, otherwise thousands separator.
        val cleaned = if (normalized.contains('.')) {
            normalized.replace(",", "")
        } else {
            val commaCount = normalized.count { it == ',' }
            when {
                commaCount == 0 -> normalized
                commaCount > 1 -> normalized.replace(",", "")
                else -> {
                    val afterComma = normalized.substringAfter(',')
                    if (afterComma.length in 1..2) normalized.replace(',', '.')
                    else normalized.replace(",", "")
                }
            }
        }
        return cleaned.toDoubleOrNull()?.takeIf { it.isFinite() }
    }

    /** Formats a positive editable monetary input cleanly without trailing `.0` noise. */
    fun formatEditableAmount(value: Double, isSyp: Boolean): String {
        val safe = finiteOr(value).coerceAtLeast(0.0)
        if (safe <= 0.0) return ""
        return if (isSyp) {
            decimalOf(safe).setScale(0, RoundingMode.HALF_UP).toPlainString()
        } else {
            decimalOf(safe).setScale(USD_SCALE, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()
        }
    }
}

