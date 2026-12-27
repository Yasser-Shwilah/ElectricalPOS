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
    private val dateTimeFmt = SimpleDateFormat("yyyy/MM/dd  HH:mm", Locale.US)
    private val dateOnlyFmt = SimpleDateFormat("yyyy/MM/dd", Locale.US)

    fun usd(amount: Double): String = "$${usdFmt.format(amount)}"

    fun usdCompact(amount: Double): String = "$${usdCompactFmt.format(amount)}"

    fun syp(amount: Double): String = "${sypFmt.format(amount)} ل.س"

    fun currency(amountUsd: Double, currency: String, exchangeRate: Double): String =
        if (currency.equals("SYP", ignoreCase = true) && exchangeRate > 0) {
            syp(amountUsd * exchangeRate)
        } else {
            usd(amountUsd)
        }

    fun intCount(value: Int): String = sypFmt.format(value)

    fun percent(value: Double): String = "${DecimalFormat("0.0", usSymbols).format(value)}%"

    fun dateTime(date: Date): String = dateTimeFmt.format(date)

    fun dateOnly(date: Date): String = dateOnlyFmt.format(date)

    fun parseIsoDate(raw: String?): Date {
        if (raw.isNullOrBlank()) return Date()
        val cleaned = raw.substringBefore('.').substringBefore('Z').substringBefore('+')
        return try {
            SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).parse(cleaned) ?: Date()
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
