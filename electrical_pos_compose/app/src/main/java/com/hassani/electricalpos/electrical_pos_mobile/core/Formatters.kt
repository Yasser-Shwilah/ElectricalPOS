package com.hassani.electricalpos.electrical_pos_mobile.core

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object PosFormatters {
    private val usSymbols = DecimalFormatSymbols(Locale.US)
    private val usdFmt = ThreadLocal.withInitial { DecimalFormat("#,##0.00", usSymbols) }
    private val usdCompactFmt = ThreadLocal.withInitial { DecimalFormat("#,##0", usSymbols) }
    private val sypFmt = ThreadLocal.withInitial { DecimalFormat("#,##0", usSymbols) }
    private val percentFmt = ThreadLocal.withInitial { DecimalFormat("0.0", usSymbols) }
    private val dateTimeFmt = ThreadLocal.withInitial { SimpleDateFormat("yyyy/MM/dd  HH:mm", Locale.US) }
    private val dateOnlyFmt = ThreadLocal.withInitial { SimpleDateFormat("yyyy/MM/dd", Locale.US) }
    private val isoParseFmt = ThreadLocal.withInitial { SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US) }
    private val isoDateOnlyParseFmt = ThreadLocal.withInitial { SimpleDateFormat("yyyy-MM-dd", Locale.US) }

    /** Wrap LTR numeric/code spans in Unicode Left-to-Right Isolate so BiDi never flips signs or symbols. */
    fun ltr(text: String): String = "\u2066$text\u2069"

    fun usd(amount: Double): String = ltr("$${usdFmt.get()!!.format(MoneyMath.roundUsd(amount))}")

    fun negativeUsd(amount: Double): String = ltr("-$${usdFmt.get()!!.format(MoneyMath.roundUsd(kotlin.math.abs(amount)))}")

    fun usdCompact(amount: Double): String = ltr("$${usdCompactFmt.get()!!.format(MoneyMath.finiteOr(amount))}")

    fun syp(amount: Double): String = "${ltr(sypFmt.get()!!.format(MoneyMath.roundSypWhole(amount)))} ل.س"

    fun negativeSyp(amount: Double): String = "${ltr("-${sypFmt.get()!!.format(MoneyMath.roundSypWhole(kotlin.math.abs(amount)))}")} ل.س"

    fun negativeCurrency(amount: Double, isSyp: Boolean): String =
        if (isSyp) negativeSyp(amount) else negativeUsd(amount)

    fun exchangeRateLabel(rate: Double): String =
        "${ltr("1$ = ${sypFmt.get()!!.format(MoneyMath.finiteOr(rate).toLong())}")} ل.س"

    fun qtyTimesPrice(qty: Int, priceText: String): String {
        val unwrapped = priceText.replace("\u2066", "").replace("\u2069", "").trim()
        return if (unwrapped.endsWith(" ل.س")) {
            val num = unwrapped.removeSuffix(" ل.س").trim()
            "${ltr("$qty × $num")} ل.س"
        } else {
            ltr("$qty × $unwrapped")
        }
    }

    fun currency(amountUsd: Double, currency: String, exchangeRate: Double): String =
        if (currency.equals("SYP", ignoreCase = true) && MoneyMath.isPositiveFinite(exchangeRate)) {
            syp(MoneyMath.usdToSyp(amountUsd, exchangeRate))
        } else {
            usd(amountUsd)
        }

    fun intCount(value: Int): String = ltr(sypFmt.get()!!.format(value))

    fun percent(value: Double): String = ltr("${percentFmt.get()!!.format(MoneyMath.finiteOr(value))}%")

    fun dateTime(date: Date): String = ltr(dateTimeFmt.get()!!.format(date))

    fun dateOnly(date: Date): String = ltr(dateOnlyFmt.get()!!.format(date))

    /**
     * Parses an ISO-8601 timestamp strictly, returning `null` if blank or malformed
     * instead of fabricating the current date.
     */
    fun parseIsoDateOrNull(raw: String?): Date? {
        if (raw.isNullOrBlank()) return null
        val cleaned = raw.trim().substringBefore('.').substringBefore('Z').substringBefore('+')
        return try {
            if (cleaned.contains('T')) {
                isoParseFmt.get()?.parse(cleaned)
            } else {
                isoDateOnlyParseFmt.get()?.parse(cleaned)
            }
        } catch (_: Exception) {
            PosLogger.warn("Formatters", "Malformed ISO date received: $raw")
            null
        }
    }

    fun parseIsoDate(raw: String?): Date = parseIsoDateOrNull(raw) ?: Date(0L)

    fun categorySymbol(categoryName: String): String = when {
        categoryName.contains("براد") -> "snowflake"
        categoryName.contains("غسال") -> "washer"
        categoryName.contains("شاش") || categoryName.contains("تلفاز") -> "tv"
        categoryName.contains("مكيف") || categoryName.contains("تبريد") -> "wind"
        categoryName.contains("مطبخ") || categoryName.contains("فرن") -> "flame"
        categoryName.contains("مكنس") -> "fanblades"
        else -> "bolt.fill"
    }
}
