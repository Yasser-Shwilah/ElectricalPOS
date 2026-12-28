package com.hassani.electricalpos.electrical_pos_mobile.core

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object PosFormatters {
    private val usSymbols = DecimalFormatSymbols(Locale.US)
    private val usdFmt = DecimalFormat("#,##0.00", usSymbols)
    private val usdCompactFmt = DecimalFormat("#,##0", usSymbols)
    private val sypFmt = DecimalFormat("#,##0", usSymbols)
    private val percentFmt = DecimalFormat("0.0", usSymbols)
    private val dateTimeFmt = SimpleDateFormat("yyyy/MM/dd  HH:mm", Locale.US)
    private val dateOnlyFmt = SimpleDateFormat("yyyy/MM/dd", Locale.US)
    private val isoParseFmt = ThreadLocal.withInitial { SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US) }

    /** Wrap LTR numeric/code spans in Unicode Left-to-Right Isolate so BiDi never flips signs or symbols. */
    fun ltr(text: String): String = "\u2066$text\u2069"

    fun usd(amount: Double): String = ltr("$${usdFmt.format(amount)}")

    fun usdCompact(amount: Double): String = ltr("$${usdCompactFmt.format(amount)}")

    fun syp(amount: Double): String = "${ltr(sypFmt.format(amount))} ل.س"

    fun exchangeRateLabel(rate: Double): String = "${ltr("1$ = ${sypFmt.format(rate.toLong())}")} ل.س"

    fun qtyTimesPrice(qty: Int, priceText: String): String = "${ltr("$qty ×")} $priceText"

    fun currency(amountUsd: Double, currency: String, exchangeRate: Double): String =
        if (currency.equals("SYP", ignoreCase = true) && exchangeRate > 0) {
            syp(amountUsd * exchangeRate)
        } else {
            usd(amountUsd)
        }

    fun intCount(value: Int): String = ltr(sypFmt.format(value))

    fun percent(value: Double): String = ltr("${percentFmt.format(value)}%")

    fun dateTime(date: Date): String = ltr(dateTimeFmt.format(date))

    fun dateOnly(date: Date): String = ltr(dateOnlyFmt.format(date))

    fun parseIsoDate(raw: String?): Date {
        if (raw.isNullOrBlank()) return Date()
        val cleaned = raw.substringBefore('.').substringBefore('Z').substringBefore('+')
        return try {
            isoParseFmt.get()?.parse(cleaned) ?: Date()
        } catch (_: Exception) {
            Date()
        }
    }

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
