package com.hassani.electricalpos.electrical_pos_mobile.core

import com.hassani.electricalpos.electrical_pos_mobile.data.CashTransactionModel
import com.hassani.electricalpos.electrical_pos_mobile.data.DashboardData
import com.hassani.electricalpos.electrical_pos_mobile.data.NameValuePoint
import com.hassani.electricalpos.electrical_pos_mobile.data.ProductModel
import com.hassani.electricalpos.electrical_pos_mobile.data.PurchaseRecord
import com.hassani.electricalpos.electrical_pos_mobile.data.ReportSummaryModel
import com.hassani.electricalpos.electrical_pos_mobile.data.SaleRecord
import com.hassani.electricalpos.electrical_pos_mobile.data.ShopExpenseModel
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs

enum class AnalyticsPeriod(val label: String, val shortLabel: String) {
    TODAY("اليوم", "اليوم"),
    YESTERDAY("أمس", "أمس"),
    LAST_7_DAYS("آخر 7 أيام", "7 أيام"),
    LAST_30_DAYS("آخر 30 يوم", "30 يوم"),
    THIS_MONTH("هذا الشهر", "الشهر"),
    PREV_MONTH("الشهر السابق", "السابق"),
    THIS_YEAR("هذه السنة", "السنة"),
    CUSTOM("فترة مخصصة", "مخصص"),
}

enum class DashboardCurrency(val code: String, val label: String) {
    USD("USD", "USD"),
    SYP("SYP", "ل.س"),
}

enum class TrendGranularity(val label: String) {
    DAILY("يومي"),
    WEEKLY("أسبوعي"),
    MONTHLY("شهري"),
    YEARLY("سنوي"),
}

enum class CategoryMetric(val label: String) {
    SALES("المبيعات"),
    PROFIT("الأرباح"),
    INVENTORY("المخزون"),
}

enum class RankingSort(val label: String) {
    VALUE_DESC("الأعلى"),
    VALUE_ASC("الأقل"),
    ALPHA_ASC("أبجدياً"),
}

enum class InsightSeverity {
    POSITIVE,
    INFO,
    WARNING,
    CRITICAL,
}

enum class InsightDrillTarget {
    SALES,
    PROFIT,
    EXPENSES,
    PURCHASES,
    INVENTORY_ALERTS,
    CATEGORY,
    PRODUCT,
}

enum class KpiMetricKey(val title: String) {
    REVENUE("إجمالي المبيعات"),
    GROSS_PROFIT("إجمالي الأرباح"),
    EXPENSES_AND_PURCHASES("المصاريف والمشتريات"),
    INVENTORY_ALERTS("تنبيهات المخزون"),
}

@androidx.compose.runtime.Immutable
data class PeriodWindow(
    val from: Date,
    val to: Date,
    val prevFrom: Date,
    val prevTo: Date,
    val label: String,
    val prevLabel: String,
)

/**
 * Exact comparison delta between a current value and a comparable previous value.
 * [percentChange] is strictly `null` when previous data is missing or zero — NEVER fabricates 0%.
 */
@androidx.compose.runtime.Immutable
data class MetricDelta(
    val current: Double,
    val previous: Double?,
    val absoluteDiff: Double?,
    val percentChange: Double?,
) {
    val hasComparison: Boolean get() = previous != null && absoluteDiff != null
    val isUp: Boolean get() = (absoluteDiff ?: 0.0) > 0.0001
    val isDown: Boolean get() = (absoluteDiff ?: 0.0) < -0.0001
}

@androidx.compose.runtime.Immutable
data class FinancialSeriesPoint(
    val label: String,
    val fullDateLabel: String,
    val salesUsd: Double,
    val profitUsd: Double,
    val purchasesUsd: Double,
    val expensesUsd: Double,
    val invoicesCount: Int,
)

@androidx.compose.runtime.Immutable
data class ProductPerformanceItem(
    val productId: Int?,
    val name: String,
    val categoryName: String,
    val quantitySold: Int,
    val revenueUsd: Double,
    val unitProfitUsd: Double,
    val stockQty: Int,
    val estimatedGrossProfitUsd: Double,
)

@androidx.compose.runtime.Immutable
data class AnalyticsInsight(
    val id: String,
    val category: String,
    val severity: InsightSeverity,
    val title: String,
    val explanation: String,
    val evidence: String,
    val comparisonPeriod: String,
    val suggestedAction: String,
    val target: InsightDrillTarget,
    val targetName: String? = null,
)

@androidx.compose.runtime.Immutable
data class PeriodKpiSnapshot(
    val revenueUsd: Double,
    val grossProfitUsd: Double,
    val discountUsd: Double,
    val operatingExpensesUsd: Double,
    val purchaseCostsUsd: Double,
    val invoicesCount: Int,
    val purchasesCount: Int,
    val grossMarginPercent: Double,
    val netOperatingUsd: Double,
    val revenueDelta: MetricDelta,
    val profitDelta: MetricDelta,
    val expensesDelta: MetricDelta,
    val purchasesDelta: MetricDelta,
    val isAuthoritativeServer: Boolean,
    val partialDataNote: String? = null,
)

/**
 * Pure, deterministic Business Intelligence computation engine operating strictly on real
 * ElectricalPOS records. Zero UI dependencies and zero fabricated figures.
 */
object DashboardAnalyticsEngine {
    private val dayLabelFmt = SimpleDateFormat("MM/dd", Locale.US)
    private val fullDateFmt = SimpleDateFormat("yyyy/MM/dd", Locale.US)
    private val monthShortFmt = SimpleDateFormat("MM/yyyy", Locale.US)

    fun startOfDay(date: Date): Date {
        val cal = Calendar.getInstance().apply {
            time = date
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.time
    }

    fun endOfDay(date: Date): Date {
        val cal = Calendar.getInstance().apply {
            time = date
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        }
        return cal.time
    }

    fun resolveWindow(
        period: AnalyticsPeriod,
        now: Date = Date(),
        customFrom: Date? = null,
        customTo: Date? = null,
    ): PeriodWindow {
        val cal = Calendar.getInstance().apply { time = now }
        return when (period) {
            AnalyticsPeriod.TODAY -> {
                val from = startOfDay(now)
                val to = endOfDay(now)
                cal.add(Calendar.DAY_OF_YEAR, -1)
                PeriodWindow(from, to, startOfDay(cal.time), endOfDay(cal.time), "اليوم", "أمس")
            }
            AnalyticsPeriod.YESTERDAY -> {
                cal.add(Calendar.DAY_OF_YEAR, -1)
                val from = startOfDay(cal.time)
                val to = endOfDay(cal.time)
                cal.add(Calendar.DAY_OF_YEAR, -1)
                PeriodWindow(from, to, startOfDay(cal.time), endOfDay(cal.time), "أمس", "أول أمس")
            }
            AnalyticsPeriod.LAST_7_DAYS -> {
                val to = endOfDay(now)
                cal.add(Calendar.DAY_OF_YEAR, -6)
                val from = startOfDay(cal.time)
                cal.add(Calendar.DAY_OF_YEAR, -1)
                val prevTo = endOfDay(cal.time)
                cal.add(Calendar.DAY_OF_YEAR, -6)
                val prevFrom = startOfDay(cal.time)
                PeriodWindow(from, to, prevFrom, prevTo, "آخر 7 أيام", "الـ 7 أيام السابقة")
            }
            AnalyticsPeriod.LAST_30_DAYS -> {
                val to = endOfDay(now)
                cal.add(Calendar.DAY_OF_YEAR, -29)
                val from = startOfDay(cal.time)
                cal.add(Calendar.DAY_OF_YEAR, -1)
                val prevTo = endOfDay(cal.time)
                cal.add(Calendar.DAY_OF_YEAR, -29)
                val prevFrom = startOfDay(cal.time)
                PeriodWindow(from, to, prevFrom, prevTo, "آخر 30 يوم", "الـ 30 يوم السابقة")
            }
            AnalyticsPeriod.THIS_MONTH -> {
                cal.set(Calendar.DAY_OF_MONTH, 1)
                val from = startOfDay(cal.time)
                val to = endOfDay(now)
                val prevCal = Calendar.getInstance().apply {
                    time = from
                    add(Calendar.DAY_OF_MONTH, -1)
                }
                val prevTo = endOfDay(prevCal.time)
                prevCal.set(Calendar.DAY_OF_MONTH, 1)
                val prevFrom = startOfDay(prevCal.time)
                PeriodWindow(from, to, prevFrom, prevTo, "هذا الشهر", "الشهر السابق")
            }
            AnalyticsPeriod.PREV_MONTH -> {
                cal.set(Calendar.DAY_OF_MONTH, 1)
                cal.add(Calendar.DAY_OF_MONTH, -1)
                val to = endOfDay(cal.time)
                cal.set(Calendar.DAY_OF_MONTH, 1)
                val from = startOfDay(cal.time)
                val prevCal = Calendar.getInstance().apply {
                    time = from
                    add(Calendar.DAY_OF_MONTH, -1)
                }
                val prevTo = endOfDay(prevCal.time)
                prevCal.set(Calendar.DAY_OF_MONTH, 1)
                val prevFrom = startOfDay(prevCal.time)
                PeriodWindow(from, to, prevFrom, prevTo, "الشهر السابق", "الشهر الذي قبله")
            }
            AnalyticsPeriod.THIS_YEAR -> {
                val year = cal.get(Calendar.YEAR)
                cal.set(year, Calendar.JANUARY, 1)
                val from = startOfDay(cal.time)
                val to = endOfDay(now)
                cal.set(year - 1, Calendar.JANUARY, 1)
                val prevFrom = startOfDay(cal.time)
                cal.set(year - 1, Calendar.DECEMBER, 31)
                val prevTo = endOfDay(cal.time)
                PeriodWindow(from, to, prevFrom, prevTo, "عام $year", "عام ${year - 1}")
            }
            AnalyticsPeriod.CUSTOM -> {
                val safeFrom = startOfDay(customFrom ?: now)
                val rawTo = endOfDay(customTo ?: now)
                val safeTo = if (rawTo.before(safeFrom)) endOfDay(safeFrom) else rawTo
                val spanMs = (safeTo.time - safeFrom.time).coerceAtLeast(86_400_000L - 1L)
                val prevTo = Date(safeFrom.time - 1L)
                val prevFrom = startOfDay(Date(prevTo.time - spanMs))
                val label = "${fullDateFmt.format(safeFrom)} → ${fullDateFmt.format(safeTo)}"
                PeriodWindow(safeFrom, safeTo, prevFrom, prevTo, label, "الفترة المكافئة السابقة")
            }
        }
    }

    fun computeDelta(current: Double, previous: Double?): MetricDelta {
        val safeCur = MoneyMath.roundUsd(current)
        if (previous == null || !previous.isFinite()) {
            return MetricDelta(safeCur, null, null, null)
        }
        val safePrev = MoneyMath.roundUsd(previous)
        val diff = MoneyMath.subtractUsd(safeCur, safePrev)
        val pct = if (abs(safePrev) > 0.0001) {
            MoneyMath.marginPercent(diff, abs(safePrev))
        } else {
            null
        }
        return MetricDelta(safeCur, safePrev, diff, pct)
    }

    /**
     * Converts a USD base value into the requested display currency using the single active rate.
     */
    fun toDisplayAmount(amountUsd: Double, currency: DashboardCurrency, exchangeRate: Double): Double =
        when (currency) {
            DashboardCurrency.USD -> MoneyMath.roundUsd(amountUsd)
            DashboardCurrency.SYP -> MoneyMath.roundSypWhole(MoneyMath.usdToSyp(amountUsd, exchangeRate))
        }

    fun formatDisplay(amountUsd: Double, currency: DashboardCurrency, exchangeRate: Double, compact: Boolean = false): String =
        when (currency) {
            DashboardCurrency.USD -> if (compact) PosFormatters.usdCompact(amountUsd) else PosFormatters.usd(amountUsd)
            DashboardCurrency.SYP -> PosFormatters.syp(MoneyMath.usdToSyp(amountUsd, exchangeRate))
        }

    fun formatAbbreviated(amountUsd: Double, currency: DashboardCurrency, exchangeRate: Double): String {
        val value = toDisplayAmount(amountUsd, currency, exchangeRate)
        val sign = if (value < 0) "-" else ""
        val absVal = abs(value)
        return when (currency) {
            DashboardCurrency.USD -> {
                val formatted = when {
                    absVal >= 1_000_000 -> String.format(Locale.US, "%.1fM", absVal / 1_000_000.0)
                    absVal >= 1_000 -> String.format(Locale.US, "%.1fk", absVal / 1_000.0)
                    else -> String.format(Locale.US, "%.0f", absVal)
                }
                PosFormatters.ltr("$sign$$formatted")
            }
            DashboardCurrency.SYP -> {
                val formatted = when {
                    absVal >= 1_000_000_000 -> String.format(Locale.US, "%.1fB", absVal / 1_000_000_000.0)
                    absVal >= 1_000_000 -> String.format(Locale.US, "%.1fM", absVal / 1_000_000.0)
                    absVal >= 1_000 -> String.format(Locale.US, "%.0fk", absVal / 1_000.0)
                    else -> String.format(Locale.US, "%.0f", absVal)
                }
                "${PosFormatters.ltr("$sign$formatted")} ل.س"
            }
        }
    }

    /**
     * Builds the active period KPI snapshot prioritizing authoritative server reports when available,
     * falling back cleanly to `DashboardData` summary anchors for standard periods (`TODAY`, `LAST_7_DAYS`, `THIS_MONTH`).
     */
    fun buildKpiSnapshot(
        period: AnalyticsPeriod,
        window: PeriodWindow,
        dashboard: DashboardData?,
        serverReport: ReportSummaryModel?,
        prevServerReport: ReportSummaryModel?,
        invoices: List<SaleRecord>,
        purchases: List<PurchaseRecord>,
        cashTransactions: List<CashTransactionModel>,
        shopExpenses: List<ShopExpenseModel>,
    ): PeriodKpiSnapshot {
        if (serverReport != null) {
            val rev = MoneyMath.roundUsd(serverReport.totalSales)
            val profit = MoneyMath.roundUsd(serverReport.totalProfit)
            val disc = MoneyMath.roundUsd(serverReport.totalDiscount)
            val exp = MoneyMath.roundUsd(serverReport.totalExpenses)
            val pur = MoneyMath.roundUsd(serverReport.totalPurchases)
            val prevHasAny = prevServerReport != null && (
                prevServerReport.invoicesCount > 0 ||
                    prevServerReport.totalSales > 0.0 ||
                    prevServerReport.totalExpenses > 0.0 ||
                    prevServerReport.totalPurchases > 0.0
                )
            return PeriodKpiSnapshot(
                revenueUsd = rev,
                grossProfitUsd = profit,
                discountUsd = disc,
                operatingExpensesUsd = exp,
                purchaseCostsUsd = pur,
                invoicesCount = serverReport.invoicesCount,
                purchasesCount = serverReport.purchasesCount,
                grossMarginPercent = MoneyMath.marginPercent(profit, rev),
                netOperatingUsd = MoneyMath.subtractUsd(profit, exp),
                revenueDelta = computeDelta(rev, if (prevHasAny) prevServerReport.totalSales else null),
                profitDelta = computeDelta(profit, if (prevHasAny) prevServerReport.totalProfit else null),
                expensesDelta = computeDelta(exp, if (prevHasAny && prevServerReport.totalExpenses > 0.0) prevServerReport.totalExpenses else null),
                purchasesDelta = computeDelta(pur, if (prevHasAny && prevServerReport.totalPurchases > 0.0) prevServerReport.totalPurchases else null),
                isAuthoritativeServer = true,
            )
        }

        // Local fallback using loaded slices & authoritative DashboardData anchors
        val curSales = invoices.filter { it.date in window.from..window.to }
        val prevSales = invoices.filter { it.date in window.prevFrom..window.prevTo }
        val curPurchases = purchases.filter { it.date in window.from..window.to }
        val prevPurchases = purchases.filter { it.date in window.prevFrom..window.prevTo }
        val curExpenses = resolveExpensesInRange(window.from, window.to, cashTransactions, shopExpenses)
        val prevExpenses = resolveExpensesInRange(window.prevFrom, window.prevTo, cashTransactions, shopExpenses)

        val (rev, profit, count, exp) = when {
            period == AnalyticsPeriod.TODAY && dashboard != null -> Quad(
                dashboard.todaySales,
                dashboard.todayProfit,
                dashboard.todaySalesCount,
                curExpenses,
            )
            period == AnalyticsPeriod.LAST_7_DAYS && dashboard != null -> Quad(
                dashboard.weekSales,
                dashboard.weekProfit,
                curSales.size,
                curExpenses,
            )
            period == AnalyticsPeriod.THIS_MONTH && dashboard != null -> Quad(
                dashboard.monthSales,
                dashboard.monthProfit,
                curSales.size,
                dashboard.monthExpenses,
            )
            else -> Quad(
                MoneyMath.sumUsd(curSales.map { it.totalAmount }),
                MoneyMath.sumUsd(curSales.map { it.profit }),
                curSales.size,
                curExpenses,
            )
        }

        val disc = MoneyMath.sumUsd(curSales.map { it.discount })
        val pur = MoneyMath.sumUsd(curPurchases.map { it.totalAmount })
        val hasPrevSales = prevSales.isNotEmpty()
        val hasPrevPur = prevPurchases.isNotEmpty()
        val hasPrevExp = prevExpenses > 0.0
        val note = if (period in listOf(AnalyticsPeriod.LAST_30_DAYS, AnalyticsPeriod.PREV_MONTH, AnalyticsPeriod.THIS_YEAR, AnalyticsPeriod.CUSTOM)) {
            "محسوب من أحدث السجلات المحمّلة على الجهاز"
        } else {
            null
        }

        return PeriodKpiSnapshot(
            revenueUsd = MoneyMath.roundUsd(rev),
            grossProfitUsd = MoneyMath.roundUsd(profit),
            discountUsd = disc,
            operatingExpensesUsd = exp,
            purchaseCostsUsd = pur,
            invoicesCount = count,
            purchasesCount = curPurchases.size,
            grossMarginPercent = MoneyMath.marginPercent(profit, rev),
            netOperatingUsd = MoneyMath.subtractUsd(profit, exp),
            revenueDelta = computeDelta(rev, if (hasPrevSales) MoneyMath.sumUsd(prevSales.map { it.totalAmount }) else null),
            profitDelta = computeDelta(profit, if (hasPrevSales) MoneyMath.sumUsd(prevSales.map { it.profit }) else null),
            expensesDelta = computeDelta(exp, if (hasPrevExp) prevExpenses else null),
            purchasesDelta = computeDelta(pur, if (hasPrevPur) MoneyMath.sumUsd(prevPurchases.map { it.totalAmount }) else null),
            isAuthoritativeServer = false,
            partialDataNote = note,
        )
    }

    private data class Quad(val rev: Double, val profit: Double, val count: Int, val exp: Double)

    private fun resolveExpensesInRange(
        from: Date,
        to: Date,
        cashTransactions: List<CashTransactionModel>,
        shopExpenses: List<ShopExpenseModel>,
    ): Double {
        val fromCash = MoneyMath.sumUsd(
            cashTransactions
                .filter { it.isExpense && it.date in from..to }
                .map { it.amountUsd },
        )
        if (fromCash > 0.0) return fromCash
        return MoneyMath.sumUsd(shopExpenses.filter { it.date in from..to }.map { it.amountUsd })
    }

    /**
     * Builds an interactive multi-series trend matching the selected granularity.
     * Uses real loaded records + authoritative `DashboardData` points without inventing missing days.
     */
    fun buildTrendSeries(
        granularity: TrendGranularity,
        dashboard: DashboardData?,
        invoices: List<SaleRecord>,
        purchases: List<PurchaseRecord>,
        cashTransactions: List<CashTransactionModel>,
        shopExpenses: List<ShopExpenseModel>,
        now: Date = Date(),
    ): List<FinancialSeriesPoint> {
        return when (granularity) {
            TrendGranularity.DAILY -> {
                if (dashboard != null && dashboard.last7Days.isNotEmpty() && invoices.isEmpty()) {
                    dashboard.last7Days.map {
                        FinancialSeriesPoint(it.label, it.label, it.sales, it.profit, 0.0, 0.0, 0)
                    }
                } else {
                    val cal = Calendar.getInstance().apply { time = startOfDay(now) }
                    cal.add(Calendar.DAY_OF_YEAR, -6)
                    val days = (0..6).map { offset ->
                        val dayStart = startOfDay(Date(cal.timeInMillis + offset * 86_400_000L))
                        val dayEnd = endOfDay(dayStart)
                        val dayInv = invoices.filter { it.date in dayStart..dayEnd }
                        val dayPur = purchases.filter { it.date in dayStart..dayEnd }
                        val dayExp = resolveExpensesInRange(dayStart, dayEnd, cashTransactions, shopExpenses)
                        val fallbackPoint = dashboard?.last7Days?.getOrNull(offset)
                        val sales = if (dayInv.isNotEmpty()) MoneyMath.sumUsd(dayInv.map { it.totalAmount }) else fallbackPoint?.sales ?: 0.0
                        val profit = if (dayInv.isNotEmpty()) MoneyMath.sumUsd(dayInv.map { it.profit }) else fallbackPoint?.profit ?: 0.0
                        FinancialSeriesPoint(
                            label = fallbackPoint?.label ?: dayLabelFmt.format(dayStart),
                            fullDateLabel = fullDateFmt.format(dayStart),
                            salesUsd = sales,
                            profitUsd = profit,
                            purchasesUsd = MoneyMath.sumUsd(dayPur.map { it.totalAmount }),
                            expensesUsd = dayExp,
                            invoicesCount = dayInv.size,
                        )
                    }
                    days
                }
            }
            TrendGranularity.WEEKLY -> {
                val end = endOfDay(now)
                (3 downTo 0).map { weeksAgo ->
                    val wEndCal = Calendar.getInstance().apply {
                        time = end
                        add(Calendar.DAY_OF_YEAR, -weeksAgo * 7)
                    }
                    val wEnd = endOfDay(wEndCal.time)
                    wEndCal.add(Calendar.DAY_OF_YEAR, -6)
                    val wStart = startOfDay(wEndCal.time)
                    val invs = invoices.filter { it.date in wStart..wEnd }
                    val purs = purchases.filter { it.date in wStart..wEnd }
                    val exps = resolveExpensesInRange(wStart, wEnd, cashTransactions, shopExpenses)
                    FinancialSeriesPoint(
                        label = "أ${4 - weeksAgo}",
                        fullDateLabel = "${dayLabelFmt.format(wStart)}–${dayLabelFmt.format(wEnd)}",
                        salesUsd = MoneyMath.sumUsd(invs.map { it.totalAmount }),
                        profitUsd = MoneyMath.sumUsd(invs.map { it.profit }),
                        purchasesUsd = MoneyMath.sumUsd(purs.map { it.totalAmount }),
                        expensesUsd = exps,
                        invoicesCount = invs.size,
                    )
                }
            }
            TrendGranularity.MONTHLY -> {
                val months = dashboard?.monthlySales.orEmpty()
                val year = dashboard?.selectedYear ?: Calendar.getInstance().get(Calendar.YEAR)
                months.mapIndexed { idx, p ->
                    val mStart = Calendar.getInstance().apply { set(year, idx, 1) }.time.let(::startOfDay)
                    val mEnd = Calendar.getInstance().apply {
                        set(year, idx, 1)
                        set(Calendar.DAY_OF_MONTH, getActualMaximum(Calendar.DAY_OF_MONTH))
                    }.time.let(::endOfDay)
                    val invs = invoices.filter { it.date in mStart..mEnd }
                    val purs = purchases.filter { it.date in mStart..mEnd }
                    val exps = resolveExpensesInRange(mStart, mEnd, cashTransactions, shopExpenses)
                    FinancialSeriesPoint(
                        label = p.label,
                        fullDateLabel = "${p.label} $year",
                        salesUsd = p.sales,
                        profitUsd = p.profit,
                        purchasesUsd = MoneyMath.sumUsd(purs.map { it.totalAmount }),
                        expensesUsd = exps,
                        invoicesCount = invs.size,
                    )
                }
            }
            TrendGranularity.YEARLY -> {
                val grouped = invoices.groupBy {
                    Calendar.getInstance().apply { time = it.date }.get(Calendar.YEAR)
                }
                val years = (grouped.keys + listOfNotNull(dashboard?.selectedYear)).distinct().sorted()
                if (years.isEmpty()) return emptyList()
                years.map { yr ->
                    val invs = grouped[yr].orEmpty()
                    val purs = purchases.filter { Calendar.getInstance().apply { time = it.date }.get(Calendar.YEAR) == yr }
                    val yStart = Calendar.getInstance().apply { set(yr, Calendar.JANUARY, 1) }.time.let(::startOfDay)
                    val yEnd = Calendar.getInstance().apply { set(yr, Calendar.DECEMBER, 31) }.time.let(::endOfDay)
                    val exps = resolveExpensesInRange(yStart, yEnd, cashTransactions, shopExpenses)
                    val totalSales = if (yr == dashboard?.selectedYear && dashboard.monthlySales.isNotEmpty()) {
                        MoneyMath.sumUsd(dashboard.monthlySales.map { it.sales })
                    } else {
                        MoneyMath.sumUsd(invs.map { it.totalAmount })
                    }
                    val totalProfit = if (yr == dashboard?.selectedYear && dashboard.monthlySales.isNotEmpty()) {
                        MoneyMath.sumUsd(dashboard.monthlySales.map { it.profit })
                    } else {
                        MoneyMath.sumUsd(invs.map { it.profit })
                    }
                    FinancialSeriesPoint(
                        label = yr.toString(),
                        fullDateLabel = "عام $yr",
                        salesUsd = totalSales,
                        profitUsd = totalProfit,
                        purchasesUsd = MoneyMath.sumUsd(purs.map { it.totalAmount }),
                        expensesUsd = exps,
                        invoicesCount = invs.size,
                    )
                }
            }
        }
    }

    /**
     * Merges product performance from actual loaded sales lines + product catalog metadata
     * (and server `topSellingProducts` when invoice item details aren't available).
     */
    fun buildProductPerformance(
        products: List<ProductModel>,
        invoices: List<SaleRecord>,
        dashboard: DashboardData?,
        sort: RankingSort,
        query: String = "",
    ): List<ProductPerformanceItem> {
        val soldQty = mutableMapOf<Int, Int>()
        val soldRev = mutableMapOf<Int, Double>()
        val soldByName = mutableMapOf<String, Pair<Int, Double>>()

        for (inv in invoices) {
            for (item in inv.items) {
                soldQty[item.productId] = (soldQty[item.productId] ?: 0) + item.quantity
                soldRev[item.productId] = MoneyMath.addUsd(soldRev[item.productId] ?: 0.0, item.netTotalUsd)
                val prev = soldByName[item.productName] ?: (0 to 0.0)
                soldByName[item.productName] = (prev.first + item.quantity) to MoneyMath.addUsd(prev.second, item.netTotalUsd)
            }
        }

        val serverTopMap = dashboard?.topSellingProducts
            ?.associate { it.name to it.value.toInt() }
            .orEmpty()

        val items = if (products.isNotEmpty()) {
            products.map { p ->
                val qtyFromInv = soldQty[p.id] ?: soldByName[p.name]?.first ?: 0
                val qty = if (qtyFromInv > 0) qtyFromInv else (serverTopMap[p.name] ?: 0)
                val revFromInv = soldRev[p.id] ?: soldByName[p.name]?.second ?: 0.0
                val revenue = if (revFromInv > 0.0) revFromInv else MoneyMath.multiplyUsd(p.salePrice, qty)
                ProductPerformanceItem(
                    productId = p.id,
                    name = p.name,
                    categoryName = p.categoryName,
                    quantitySold = qty,
                    revenueUsd = revenue,
                    unitProfitUsd = MoneyMath.subtractUsd(p.salePrice, p.purchasePrice),
                    stockQty = p.quantity,
                    estimatedGrossProfitUsd = MoneyMath.multiplyUsd(
                        MoneyMath.subtractUsd(p.salePrice, p.purchasePrice),
                        qty,
                    ),
                )
            }
        } else {
            dashboard?.topSellingProducts.orEmpty().map {
                ProductPerformanceItem(null, it.name, "—", it.value.toInt(), 0.0, 0.0, 0, 0.0)
            }
        }

        val q = query.trim().lowercase()
        val filtered = if (q.isEmpty()) items else items.filter {
            it.name.lowercase().contains(q) || it.categoryName.lowercase().contains(q)
        }

        return when (sort) {
            RankingSort.VALUE_DESC -> filtered.sortedWith(compareByDescending<ProductPerformanceItem> { it.revenueUsd }.thenByDescending { it.quantitySold })
            RankingSort.VALUE_ASC -> filtered.sortedWith(compareBy<ProductPerformanceItem> { it.revenueUsd }.thenBy { it.quantitySold })
            RankingSort.ALPHA_ASC -> filtered.sortedBy { it.name }
        }
    }

    /**
     * Local deterministic Business Insights engine.
     * Produces observations strictly backed by actual records; returns empty when data is insufficient.
     */
    fun generateInsights(
        kpi: PeriodKpiSnapshot,
        period: AnalyticsPeriod,
        dashboard: DashboardData?,
        products: List<ProductModel>,
        invoices: List<SaleRecord>,
        currency: DashboardCurrency,
        exchangeRate: Double,
    ): List<AnalyticsInsight> {
        val insights = mutableListOf<AnalyticsInsight>()

        // 1. Revenue comparison vs preceding comparable period (strictly when real data exists!)
        val revDelta = kpi.revenueDelta
        if (revDelta.hasComparison && revDelta.percentChange != null && kpi.revenueUsd > 0.0) {
            val pct = revDelta.percentChange
            if (abs(pct) >= 3.0) {
                val up = pct > 0
                insights += AnalyticsInsight(
                    id = "rev_trend",
                    category = "أداء المبيعات",
                    severity = if (up) InsightSeverity.POSITIVE else InsightSeverity.WARNING,
                    title = if (up) "نمو المبيعات بنسبة ${PosFormatters.percent(abs(pct))}" else "انخفاض المبيعات بنسبة ${PosFormatters.percent(abs(pct))}",
                    explanation = if (up) {
                        "ارتفع إجمالي الإيرادات مقارنةً بالفترة السابقة المكافئة."
                    } else {
                        "تراجعت الإيرادات مقارنةً بالفترة السابقة المكافئة؛ يستحسن مراجعة حركة الأصناف والأسعار."
                    },
                    evidence = "الحالي: ${formatDisplay(kpi.revenueUsd, currency, exchangeRate)} • السابق: ${formatDisplay(revDelta.previous ?: 0.0, currency, exchangeRate)}",
                    comparisonPeriod = period.label,
                    suggestedAction = if (up) "حافظ على توفر الأصناف الأكثر طلباً" else "استعرض سجل الفواتير لتحديد الأصناف المتراجعة",
                    target = InsightDrillTarget.SALES,
                )
            }
        }

        // 2. Peak day in last 7 days
        val bestDay = dashboard?.last7Days?.maxByOrNull { it.sales }
        if (bestDay != null && bestDay.sales > 0.0 && (dashboard.last7Days.count { it.sales > 0 } >= 2)) {
            val avg = dashboard.last7Days.filter { it.sales > 0 }.map { it.sales }.average()
            if (avg > 0 && bestDay.sales >= avg * 1.15) {
                insights += AnalyticsInsight(
                    id = "peak_day",
                    category = "ذروة المبيعات",
                    severity = InsightSeverity.INFO,
                    title = "أعلى يوم مبيعاً: ${PosFormatters.ltr(bestDay.label)}",
                    explanation = "سجّل هذا اليوم مبيعات تتجاوز المتوسط اليومي لآخر 7 أيام.",
                    evidence = "المبيعات: ${formatDisplay(bestDay.sales, currency, exchangeRate)} • المتوسط: ${formatDisplay(avg, currency, exchangeRate)}",
                    comparisonPeriod = "آخر 7 أيام",
                    suggestedAction = "تأكد من جاهزية المخزون قبل أيام الذروة المشابهة",
                    target = InsightDrillTarget.SALES,
                )
            }
        }

        // 3. Gross margin clarity
        if (kpi.revenueUsd > 0.0 && kpi.grossProfitUsd != 0.0) {
            val margin = kpi.grossMarginPercent
            val healthy = margin >= 18.0
            insights += AnalyticsInsight(
                id = "gross_margin",
                category = "الربحية الإجمالية",
                severity = if (healthy) InsightSeverity.POSITIVE else InsightSeverity.WARNING,
                title = if (healthy) "هامش ربح إجمالي قوي (${PosFormatters.percent(margin)})" else "هامش ربح إجمالي منخفض نسبياً (${PosFormatters.percent(margin)})",
                explanation = "يمثّل إجمالي الربح قبل خصم المصاريف التشغيلية.",
                evidence = "الربح الإجمالي: ${formatDisplay(kpi.grossProfitUsd, currency, exchangeRate)} من أصل ${formatDisplay(kpi.revenueUsd, currency, exchangeRate)}",
                comparisonPeriod = period.label,
                suggestedAction = if (healthy) "راقب المصاريف التشغيلية للحفاظ على الصافي" else "راجع تكاليف الشراء والخصومات الممنوحة",
                target = InsightDrillTarget.PROFIT,
            )
        }

        // 4. Category concentration (real dashboard.categorySales)
        val cats = dashboard?.categorySales.orEmpty().filter { it.value > 0.0 }
        val totalCatSales = cats.sumOf { it.value }
        val topCat = cats.maxByOrNull { it.value }
        if (topCat != null && totalCatSales > 0.0) {
            val share = MoneyMath.marginPercent(topCat.value, totalCatSales)
            insights += AnalyticsInsight(
                id = "top_category",
                category = "أداء التصنيفات",
                severity = InsightSeverity.INFO,
                title = "«${topCat.name}» يقود المبيعات بنسبة ${PosFormatters.percent(share)}",
                explanation = if (share >= 40.0) {
                    "نسبة عالية من الإيرادات تتركز في تصنيف واحد — التنويع يقلل مخاطر نفاد البضاعة."
                } else {
                    "هذا التصنيف هو الأعلى مساهمةً في إيرادات التصنيفات الحالية."
                },
                evidence = "مساهمة التصنيف: ${formatDisplay(topCat.value, currency, exchangeRate)} من ${formatDisplay(totalCatSales, currency, exchangeRate)}",
                comparisonPeriod = "عام ${dashboard?.selectedYear ?: Calendar.getInstance().get(Calendar.YEAR)}",
                suggestedAction = "اضغط لعرض أصناف التصنيف وربحيتها",
                target = InsightDrillTarget.CATEGORY,
                targetName = topCat.name,
            )
        }

        // 5. Operating expenses vs gross profit
        if (kpi.operatingExpensesUsd > 0.0 && kpi.grossProfitUsd > 0.0) {
            val ratio = MoneyMath.marginPercent(kpi.operatingExpensesUsd, kpi.grossProfitUsd)
            if (ratio >= 35.0) {
                insights += AnalyticsInsight(
                    id = "expense_ratio",
                    category = "الأداء المالي",
                    severity = if (ratio >= 75.0) InsightSeverity.CRITICAL else InsightSeverity.WARNING,
                    title = "المصاريف التشغيلية تلتهم ${PosFormatters.percent(ratio)} من الربح الإجمالي",
                    explanation = "تم الفصل بين المصاريف التشغيلية وتكاليف المشتريات لضمان دقة القراءة المالية.",
                    evidence = "المصاريف: ${formatDisplay(kpi.operatingExpensesUsd, currency, exchangeRate)} • الصافي التشغيلي: ${formatDisplay(kpi.netOperatingUsd, currency, exchangeRate)}",
                    comparisonPeriod = period.label,
                    suggestedAction = "راجع أكبر بنود المصاريف في السجل",
                    target = InsightDrillTarget.EXPENSES,
                )
            }
        }

        // 6. Out-of-stock critical alert (exact real products)
        val outOfStock = products.filter { it.isOutOfStock }
        if (outOfStock.isNotEmpty()) {
            val sample = outOfStock.take(2).joinToString("، ") { it.name }
            insights += AnalyticsInsight(
                id = "stock_out",
                category = "المخزون",
                severity = InsightSeverity.CRITICAL,
                title = "${outOfStock.size} منتج نافد تماماً من المخزون",
                explanation = "نفاد هذه الأصناف يعني خسارة مبيعات محتملة مباشرة.",
                evidence = if (outOfStock.size > 2) "$sample (+${outOfStock.size - 2} أخرى)" else sample,
                comparisonPeriod = "الوضع الحالي",
                suggestedAction = "أنشئ فاتورة شراء لإعادة التوريد",
                target = InsightDrillTarget.INVENTORY_ALERTS,
            )
        }

        // 7. Low-stock warning
        val lowStock = products.filter { it.isLowStock }
        if (lowStock.isNotEmpty()) {
            val sample = lowStock.take(2).joinToString("، ") { "${it.name} (${it.quantity})" }
            insights += AnalyticsInsight(
                id = "stock_low",
                category = "المخزون",
                severity = InsightSeverity.WARNING,
                title = "${lowStock.size} منتج بمخزون منخفض (4 قطع أو أقل)",
                explanation = "يقترب هذا العدد من النفاد ويحتاج متابعة قريبة.",
                evidence = if (lowStock.size > 2) "$sample (+${lowStock.size - 2} أخرى)" else sample,
                comparisonPeriod = "الوضع الحالي",
                suggestedAction = "راجع قائمة التنبيهات لتحديد أولوية الشراء",
                target = InsightDrillTarget.INVENTORY_ALERTS,
            )
        }

        // 8. Slow-moving inventory (only when we have actual invoice item details loaded!)
        val soldProductIds = invoices.flatMap { it.items }.map { it.productId }.toSet()
        if (soldProductIds.isNotEmpty()) {
            val slowMovers = products.filter { it.quantity > 0 && it.id !in soldProductIds }
            if (slowMovers.isNotEmpty()) {
                val sample = slowMovers.take(2).joinToString("، ") { it.name }
                insights += AnalyticsInsight(
                    id = "slow_movers",
                    category = "حركة المخزون",
                    severity = InsightSeverity.INFO,
                    title = "${slowMovers.size} صنف متوفر دون مبيعات في السجل المحمّل",
                    explanation = "ملاحظة مبنية على أحدث الفواتير المتوفرة في التطبيق فقط وليست تقييماً سنوياً كاملاً.",
                    evidence = if (slowMovers.size > 2) "$sample (+${slowMovers.size - 2} أخرى)" else sample,
                    comparisonPeriod = "أحدث ${invoices.size} فاتورة محمّلة",
                    suggestedAction = "راجع تسعير هذه الأصناف أو فكر في عروض ترويجية",
                    target = InsightDrillTarget.PRODUCT,
                    targetName = slowMovers.first().name,
                )
            }
        }

        return insights
    }

    fun formatDateRange(from: Date, to: Date): String =
        "${fullDateFmt.format(from)} — ${fullDateFmt.format(to)}"

    fun formatMonthYear(date: Date): String = monthShortFmt.format(date)
}
