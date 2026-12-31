package com.hassani.electricalpos.electrical_pos_mobile.core

import androidx.compose.runtime.Immutable
import com.hassani.electricalpos.electrical_pos_mobile.data.BackupRecord
import com.hassani.electricalpos.electrical_pos_mobile.data.CashTransactionModel
import com.hassani.electricalpos.electrical_pos_mobile.data.DashboardData
import com.hassani.electricalpos.electrical_pos_mobile.data.PartnerModel
import com.hassani.electricalpos.electrical_pos_mobile.data.ProductModel
import com.hassani.electricalpos.electrical_pos_mobile.data.PurchaseRecord
import com.hassani.electricalpos.electrical_pos_mobile.data.SaleRecord
import com.hassani.electricalpos.electrical_pos_mobile.data.ShopExpenseModel
import java.util.Calendar
import java.util.Date
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.roundToInt

enum class AdvisorLevel(val label: String, val badgeSymbol: String) {
    ALL("الكل", "sparkles"),
    DAILY("يومي", "sun.max.fill"),
    INVENTORY("مخزون", "shippingbox.fill"),
    FINANCIAL("مالي", "dollarsign.circle.fill"),
    ADMIN("إداري", "briefcase.fill"),
    ORGANIZATIONAL("تنظيمي", "slider.horizontal.3"),
}

enum class AdvisorSeverity {
    CRITICAL,
    WARNING,
    POSITIVE,
    INFO,
}

enum class AdvisorConfidence(val label: String) {
    VERIFIED("مؤكد من البيانات"),
    ESTIMATED("تقدير إحصائي"),
    INSUFFICIENT_DATA("بيانات غير كافية"),
}

enum class AdvisorDrillAction {
    NONE,
    OPEN_INVENTORY_ALERTS,
    OPEN_INVOICES,
    OPEN_EXPENSES,
    OPEN_EXCHANGE_RATE,
    OPEN_CUSTOMERS,
    OPEN_SUPPLIERS,
    OPEN_BACKUPS,
    OPEN_CATALOG,
    OPEN_PRODUCT,
}

@Immutable
data class AdvisorMetricPill(
    val label: String,
    val value: String,
    val tone: String, // accent | success | warning | danger | neutral
)

@Immutable
data class AdvisorDecision(
    val id: String,
    val level: AdvisorLevel,
    val severity: AdvisorSeverity,
    val confidence: AdvisorConfidence,
    val title: String,
    val summary: String,
    val evidence: String,
    val expectedImpact: String,
    val recommendedAction: String,
    val actionLabel: String? = null,
    val drillAction: AdvisorDrillAction = AdvisorDrillAction.NONE,
    val productId: Int? = null,
)

@Immutable
data class AdvisorForecast(
    val horizonDays: Int,
    val available: Boolean,
    val confidence: AdvisorConfidence,
    val projectedSalesUsd: Double,
    val projectedProfitUsd: Double,
    val dailyAverageUsd: Double,
    val sampleDays: Int,
    val note: String,
)

@Immutable
data class AdvisorReorderCandidate(
    val productId: Int,
    val name: String,
    val categoryName: String,
    val currentStock: Int,
    val avgDailySold: Double,
    val daysOfCover: Int?,
    val suggestedOrderQty: Int,
    val estimatedCostUsd: Double,
)

@Immutable
data class AdvisorDeadStockCandidate(
    val productId: Int,
    val name: String,
    val categoryName: String,
    val currentStock: Int,
    val frozenCapitalUsd: Double,
)

@Immutable
data class AdvisorCrossSellPair(
    val firstProduct: String,
    val secondProduct: String,
    val coPurchaseCount: Int,
)

@Immutable
data class AdvisorLocalBrief(
    val todaySalesUsd: Double,
    val todayProfitUsd: Double,
    val todayInvoicesCount: Int,
    val last30SalesUsd: Double,
    val prev30SalesUsd: Double,
    val last30ProfitUsd: Double,
    val last30ExpensesUsd: Double,
    val prev30ExpensesUsd: Double,
    val last30PurchasesUsd: Double,
    val totalCustomerDebtUsd: Double,
    val debtorsCount: Int,
    val totalSupplierDebtUsd: Double,
    val creditorsCount: Int,
    val deadStockCapitalUsd: Double,
    val outOfStockCount: Int,
    val lowStockCount: Int,
    val peakDayLabel: String?,
    val peakHour: Int?,
    val activeSalesDays: Int,
    val historySpanDays: Int,
    val sypInvoiceRatioPercent: Double,
    val healthScore: Int, // 0..100 honest composite indicator
    val decisions: List<AdvisorDecision>,
    val forecasts: List<AdvisorForecast>,
    val reorderCandidates: List<AdvisorReorderCandidate>,
    val deadStockCandidates: List<AdvisorDeadStockCandidate>,
    val crossSellPairs: List<AdvisorCrossSellPair>,
)

@Immutable
data class AdvisorAnswer(
    val question: String,
    val source: String, // local_verified | llm_grounded
    val provider: String,
    val headline: String,
    val answer: String,
    val disclaimer: String,
    val metrics: List<AdvisorMetricPill>,
    val suggestedFollowUps: List<String>,
    val fallbackNote: String? = null,
)

@Immutable
data class AdvisorServerStatus(
    val provider: String = "Local",
    val llmConfigured: Boolean = false,
    val model: String = "deterministic-local-engine",
    val privacyMode: String = "local-only",
    val dailyRequestsUsed: Int = 0,
    val dailyLimit: Int = 0,
    val cacheMinutes: Int = 0,
    val readOnly: Boolean = true,
    val message: String = "يعمل بالوضع المحلي الحتمي أوفلاين (دقة حسابية 100%).",
    val reachable: Boolean = false,
)

/**
 * Pure, deterministic, offline-first Business Advisor Engine for ElectricalPOS.
 * Guarantees zero fabricated numbers, strict separation between revenue/profit/expenses/purchases,
 * honest "insufficient data" states, and zero mutation of financial records.
 */
object SmartAdvisorEngine {
    private val arabicDays = arrayOf(
        "الأحد", "الاثنين", "الثلاثاء", "الأربعاء", "الخميس", "الجمعة", "السبت",
    )

    val quickQuestions: List<String> = listOf(
        "ما أهم 3 قرارات لليوم؟",
        "أي أصناف يجب طلبها الآن؟",
        "أين يتجمّد رأس المال؟",
        "ملخص الديون والسيولة",
        "كيف وضع المصاريف والمشتريات؟",
        "توقع المبيعات للأيام القادمة",
        "تحليل هامش الربح وسعر الصرف",
        "توصيات تنظيمية للمحل",
    )

    fun buildBrief(
        dashboard: DashboardData?,
        products: List<ProductModel>,
        invoices: List<SaleRecord>,
        purchases: List<PurchaseRecord>,
        customers: List<PartnerModel>,
        suppliers: List<PartnerModel>,
        cashTransactions: List<CashTransactionModel>,
        shopExpenses: List<ShopExpenseModel>,
        backups: List<BackupRecord>,
        currency: DashboardCurrency,
        exchangeRate: Double,
        now: Date = Date(),
    ): AdvisorLocalBrief {
        val safeRate = if (exchangeRate.isFinite() && exchangeRate > 0.0) exchangeRate else 1.0
        val todayStart = DashboardAnalyticsEngine.startOfDay(now)
        val start30 = addDays(todayStart, -29)
        val start60 = addDays(todayStart, -59)
        val start90 = addDays(todayStart, -89)

        val todayInvoices = invoices.filter { !it.date.before(todayStart) && !it.date.after(now) }
        val inv30 = invoices.filter { !it.date.before(start30) && !it.date.after(now) }
        val prevInv30 = invoices.filter { !it.date.before(start60) && it.date.before(start30) }
        val inv90 = invoices.filter { !it.date.before(start90) && !it.date.after(now) }

        val oldestInvoiceDate = invoices.minByOrNull { it.date.time }?.date
        val historySpanDays = if (oldestInvoiceDate != null) {
            max(1, ((todayStart.time - DashboardAnalyticsEngine.startOfDay(oldestInvoiceDate).time) / 86_400_000L).toInt() + 1)
        } else {
            0
        }

        val todaySalesUsd = dashboard?.todaySales?.takeIf { todayInvoices.isEmpty() }
            ?: MoneyMath.sumUsd(todayInvoices.map { it.totalAmount })
        val todayProfitUsd = dashboard?.todayProfit?.takeIf { todayInvoices.isEmpty() }
            ?: MoneyMath.sumUsd(todayInvoices.map { it.profit })
        val todayCount = if (todayInvoices.isNotEmpty()) todayInvoices.size else (dashboard?.todaySalesCount ?: 0)

        val last30SalesUsd = MoneyMath.sumUsd(inv30.map { it.totalAmount }).let {
            if (it <= 0.0 && invoices.isEmpty() && dashboard != null) dashboard.monthSales else it
        }
        val last30ProfitUsd = MoneyMath.sumUsd(inv30.map { it.profit }).let {
            if (it <= 0.0 && invoices.isEmpty() && dashboard != null) dashboard.monthProfit else it
        }
        val prev30SalesUsd = MoneyMath.sumUsd(prevInv30.map { it.totalAmount })

        // Strictly separate operating expenses from inventory purchases
        val expenseValues30 = if (shopExpenses.isNotEmpty()) {
            shopExpenses.filter { !it.date.before(start30) && !it.date.after(now) }.map { it.amountUsd }
        } else {
            cashTransactions.filter { it.isExpense && !it.date.before(start30) && !it.date.after(now) }.map { it.amountUsd }
        }
        val prevExpenseValues30 = if (shopExpenses.isNotEmpty()) {
            shopExpenses.filter { !it.date.before(start60) && it.date.before(start30) }.map { it.amountUsd }
        } else {
            cashTransactions.filter { it.isExpense && !it.date.before(start60) && it.date.before(start30) }.map { it.amountUsd }
        }
        val last30ExpensesUsd = MoneyMath.sumUsd(expenseValues30).let {
            if (it <= 0.0 && expenseValues30.isEmpty() && dashboard != null) dashboard.monthExpenses else it
        }
        val prev30ExpensesUsd = MoneyMath.sumUsd(prevExpenseValues30)
        val last30PurchasesUsd = MoneyMath.sumUsd(
            purchases.filter { !it.date.before(start30) && !it.date.after(now) }.map { it.totalAmount },
        )

        val debtorList = customers.filter { it.totalDebt > 0.009 }
        val creditorList = suppliers.filter { it.totalDebt > 0.009 }
        val totalCustDebt = MoneyMath.sumUsd(debtorList.map { it.totalDebt })
        val totalSuppDebt = MoneyMath.sumUsd(creditorList.map { it.totalDebt })

        val outOfStock = products.filter { it.isOutOfStock }
        val lowStock = products.filter { it.isLowStock }

        // Velocity & Reorder Points (strictly over actual invoice span capped at 30 days)
        val velocityDays = historySpanDays.coerceIn(7, 30)
        val soldQtyMap = mutableMapOf<Int, Int>()
        inv30.forEach { sale ->
            sale.items.forEach { item ->
                soldQtyMap[item.productId] = (soldQtyMap[item.productId] ?: 0) + item.quantity
            }
        }

        val reorderCandidates = products.map { p ->
            val soldQty = soldQtyMap[p.id] ?: 0
            val avgDaily = if (velocityDays > 0) soldQty.toDouble() / velocityDays.toDouble() else 0.0
            val daysCover = if (avgDaily > 0.0) floor(max(0, p.quantity) / avgDaily).toInt() else null
            val targetQty = ceil(avgDaily * 14.0).toInt()
            var suggested = max(0, targetQty - max(0, p.quantity))
            if (p.quantity <= 0 && suggested == 0) suggested = max(5, soldQty)
            AdvisorReorderCandidate(
                productId = p.id,
                name = p.name,
                categoryName = p.categoryName,
                currentStock = p.quantity,
                avgDailySold = (avgDaily * 100.0).roundToInt() / 100.0,
                daysOfCover = daysCover,
                suggestedOrderQty = suggested,
                estimatedCostUsd = MoneyMath.roundUsd(suggested * max(0.0, p.purchasePrice)),
            )
        }.filter { it.currentStock <= 0 || (it.daysOfCover != null && it.daysOfCover <= 10) }
            .sortedWith(compareBy<AdvisorReorderCandidate> { it.daysOfCover ?: if (it.currentStock <= 0) -1 else 999 }.thenByDescending { it.avgDailySold })
            .take(8)

        // Dead stock ONLY when invoice history actually covers >= 30 days (prevents false positives!)
        val deadStockCandidates = if (historySpanDays >= 30) {
            products.filter { it.quantity > 0 && (soldQtyMap[it.id] ?: 0) == 0 }
                .map { p ->
                    AdvisorDeadStockCandidate(
                        productId = p.id,
                        name = p.name,
                        categoryName = p.categoryName,
                        currentStock = p.quantity,
                        frozenCapitalUsd = MoneyMath.roundUsd(p.quantity * max(0.0, p.purchasePrice)),
                    )
                }
                .sortedByDescending { it.frozenCapitalUsd }
                .take(8)
        } else {
            emptyList()
        }
        val deadStockCapitalUsd = MoneyMath.sumUsd(deadStockCandidates.map { it.frozenCapitalUsd })

        // Cross-sell co-purchase pairs
        val pairMap = mutableMapOf<Pair<String, String>, Int>()
        inv90.forEach { sale ->
            val names = sale.items.map { it.productName.trim() }
                .filter { it.isNotEmpty() }
                .distinct()
                .sorted()
                .take(8)
            for (i in names.indices) {
                for (j in i + 1 until names.size) {
                    val key = names[i] to names[j]
                    pairMap[key] = (pairMap[key] ?: 0) + 1
                }
            }
        }
        val crossSellPairs = pairMap.entries
            .filter { it.value >= 2 }
            .sortedByDescending { it.value }
            .take(5)
            .map { AdvisorCrossSellPair(it.key.first, it.key.second, it.value) }

        // Peak day & hour
        var peakDayLabel: String? = null
        var peakHour: Int? = null
        if (inv90.size >= 5) {
            val cal = Calendar.getInstance()
            val byDay = inv90.groupingBy {
                cal.time = it.date
                cal.get(Calendar.DAY_OF_WEEK)
            }.eachCount().maxByOrNull { it.value }
            if (byDay != null) {
                peakDayLabel = arabicDays[(byDay.key - 1).coerceIn(0, 6)]
            }
            val byHour = inv90.groupingBy {
                cal.time = it.date
                cal.get(Calendar.HOUR_OF_DAY)
            }.eachCount().maxByOrNull { it.value }
            if (byHour != null) {
                peakHour = byHour.key
            }
        }

        // SYP currency exposure
        val sypCount = inv30.count { it.currency.equals("SYP", ignoreCase = true) }
        val sypRatio = if (inv30.isNotEmpty()) (sypCount.toDouble() / inv30.size.toDouble()) * 100.0 else 0.0

        // Daily series for honest statistical forecasting
        val dailyGrouped = inv30.groupBy { DashboardAnalyticsEngine.startOfDay(it.date) }
            .entries.sortedBy { it.key.time }
            .map { Triple(it.key, MoneyMath.sumUsd(it.value.map { s -> s.totalAmount }), MoneyMath.sumUsd(it.value.map { s -> s.profit })) }

        val forecasts = computeForecasts(dailyGrouped, todayStart)

        // Helper formatter
        fun fmt(usd: Double): String = DashboardAnalyticsEngine.formatDisplay(usd, currency, safeRate, compact = true)

        val decisions = mutableListOf<AdvisorDecision>()

        // 1. Daily executive momentum
        if (last30SalesUsd > 0.0 && prev30SalesUsd > 0.0) {
            val pct = ((last30SalesUsd - prev30SalesUsd) / prev30SalesUsd) * 100.0
            decisions += AdvisorDecision(
                id = "sales_momentum",
                level = AdvisorLevel.DAILY,
                severity = when {
                    pct >= 5.0 -> AdvisorSeverity.POSITIVE
                    pct <= -10.0 -> AdvisorSeverity.WARNING
                    else -> AdvisorSeverity.INFO
                },
                confidence = AdvisorConfidence.VERIFIED,
                title = if (pct >= 0) "زخم إيجابي في المبيعات (+${PosFormatters.percent(abs(pct))})" else "تراجع في المبيعات (${PosFormatters.percent(abs(pct))})",
                summary = "مبيعات آخر 30 يوماً ${fmt(last30SalesUsd)} مقابل ${fmt(prev30SalesUsd)} في الفترة السابقة.",
                evidence = "الربح الإجمالي: ${fmt(last30ProfitUsd)} • الهامش: ${PosFormatters.percent(MoneyMath.marginPercent(last30ProfitUsd, last30SalesUsd))}",
                expectedImpact = if (pct >= 0) "تثبيت التوريد يحمي هذا النمو." else "المراجعة المبكرة تمنع استمرار التباطؤ.",
                recommendedAction = if (pct >= 0) "حافظ على توافر الأصناف الأسرع دوراناً." else "افحص الأصناف التي تراجع بيعها وراجع التسعير.",
                actionLabel = "فتح الفواتير",
                drillAction = AdvisorDrillAction.OPEN_INVOICES,
            )
        } else if (todayCount > 0 || todaySalesUsd > 0.0) {
            decisions += AdvisorDecision(
                id = "today_snapshot",
                level = AdvisorLevel.DAILY,
                severity = AdvisorSeverity.POSITIVE,
                confidence = AdvisorConfidence.VERIFIED,
                title = "أداء اليوم الحي: $todayCount فاتورة",
                summary = "حقّق المحل اليوم مبيعات بقيمة ${fmt(todaySalesUsd)} وربحاً إجمالياً ${fmt(todayProfitUsd)}.",
                evidence = "الهامش الإجمالي اليوم: ${PosFormatters.percent(MoneyMath.marginPercent(todayProfitUsd, todaySalesUsd))}",
                expectedImpact = "متابعة الإقفال اليومي تحافظ على انضباط الصندوق والمخزون.",
                recommendedAction = "راجع الفواتير والخصومات قبل إغلاق اليوم.",
                actionLabel = "سجل الفواتير",
                drillAction = AdvisorDrillAction.OPEN_INVOICES,
            )
        }

        // 2. Inventory reorder / stockout
        if (reorderCandidates.isNotEmpty()) {
            val top = reorderCandidates.first()
            decisions += AdvisorDecision(
                id = "inventory_reorder",
                level = AdvisorLevel.INVENTORY,
                severity = if (outOfStock.isNotEmpty()) AdvisorSeverity.CRITICAL else AdvisorSeverity.WARNING,
                confidence = AdvisorConfidence.VERIFIED,
                title = if (outOfStock.isNotEmpty()) {
                    "نفاد ${outOfStock.size} صنف وتنبيه إعادة طلب (${reorderCandidates.size})"
                } else {
                    "أصناف تقترب من النفاد (${reorderCandidates.size} صنف)"
                },
                summary = "الأعلى أولوية: «${top.name}» (الرصيد: ${top.currentStock} قطعة${top.daysOfCover?.let { "، يكفي ≈ $it يوم" } ?: ""}).",
                evidence = "الطلب المقترح لتغطية 14 يوماً: ${top.suggestedOrderQty} قطعة (≈ ${fmt(top.estimatedCostUsd)})",
                expectedImpact = "يمنع ضياع المبيعات اليومية ويحافظ على ولاء الزبائن.",
                recommendedAction = "أدرج الأصناف النافدة ضمن طلب الشراء القادم فوراً.",
                actionLabel = "عرض المخزون",
                drillAction = AdvisorDrillAction.OPEN_INVENTORY_ALERTS,
                productId = top.productId,
            )
        }

        // 3. Dead stock / frozen capital
        if (deadStockCandidates.isNotEmpty() && deadStockCapitalUsd > 0.0) {
            val top = deadStockCandidates.first()
            decisions += AdvisorDecision(
                id = "dead_stock",
                level = AdvisorLevel.FINANCIAL,
                severity = if (deadStockCapitalUsd >= max(400.0, last30SalesUsd * 0.25)) AdvisorSeverity.WARNING else AdvisorSeverity.INFO,
                confidence = AdvisorConfidence.VERIFIED,
                title = "رأس مال مجمّد في أصناف راكدة (${fmt(deadStockCapitalUsd)})",
                summary = "${deadStockCandidates.size}+ صنف لم تُسجّل بيعاً خلال آخر 30 يوماً رغم توفرها بالمخزون.",
                evidence = "الأكثر تجميداً: «${top.name}» (${top.currentStock} قطعة — ${fmt(top.frozenCapitalUsd)})",
                expectedImpact = "تحرير السيولة لإعادة تدويرها في البضائع الأكثر ربحية.",
                recommendedAction = "أنشئ عرض دمج أو خصم تصفية محسوب دون النزول تحت سعر التكلفة.",
                actionLabel = "فحص الصنف",
                drillAction = AdvisorDrillAction.OPEN_PRODUCT,
                productId = top.productId,
            )
        }

        // 4. Low margin & FX protection
        val lowMarginProducts = products.filter { it.salePrice > 0.0 && it.purchasePrice > 0.0 && MoneyMath.marginPercent(it.profitMarginUsd, it.salePrice) < 8.0 }
        if (lowMarginProducts.isNotEmpty() || sypRatio >= 40.0) {
            val worst = lowMarginProducts.minByOrNull { MoneyMath.marginPercent(it.profitMarginUsd, it.salePrice) }
            decisions += AdvisorDecision(
                id = "margin_fx_guard",
                level = AdvisorLevel.FINANCIAL,
                severity = if (lowMarginProducts.any { it.profitMarginUsd <= 0.0 }) AdvisorSeverity.CRITICAL else AdvisorSeverity.WARNING,
                confidence = AdvisorConfidence.VERIFIED,
                title = if (worst != null) "حماية هامش الربح (${lowMarginProducts.size} صنف بهامش ضيق)" else "تعرض مرتفع لتقلبات سعر الصرف",
                summary = buildString {
                    if (worst != null) {
                        append("أدنى هامش: «${worst.name}» (${PosFormatters.percent(MoneyMath.marginPercent(worst.profitMarginUsd, worst.salePrice))}). ")
                    }
                    if (sypRatio >= 40.0) {
                        append("${PosFormatters.percent(sypRatio)} من فواتير آخر 30 يوماً بالليرة السورية.")
                    }
                }.trim(),
                evidence = "سعر الصرف النشط: ${PosFormatters.exchangeRateLabel(safeRate)}",
                expectedImpact = "يحمي القوة الشرائية لرأس المال عند تغير الصرف.",
                recommendedAction = "راجع أسعار الأصناف ذات الهامش الضيق وحدّث سعر الصرف فور تغيّره.",
                actionLabel = "سعر الصرف",
                drillAction = AdvisorDrillAction.OPEN_EXCHANGE_RATE,
            )
        }

        // 5. Operating expenses vs purchases
        if (last30ExpensesUsd > 0.0) {
            val ratio = if (last30SalesUsd > 0.0) (last30ExpensesUsd / last30SalesUsd) * 100.0 else 0.0
            val spike = prev30ExpensesUsd > 0.0 && last30ExpensesUsd > prev30ExpensesUsd * 1.2
            decisions += AdvisorDecision(
                id = "expenses_discipline",
                level = AdvisorLevel.ADMIN,
                severity = if (spike || ratio > 20.0) AdvisorSeverity.WARNING else AdvisorSeverity.INFO,
                confidence = AdvisorConfidence.VERIFIED,
                title = if (spike) "ارتفاع ملحوظ في المصاريف التشغيلية" else "ضبط المصاريف التشغيلية",
                summary = "المصاريف آخر 30 يوماً: ${fmt(last30ExpensesUsd)} منفصلة عن المشتريات (${fmt(last30PurchasesUsd)}).",
                evidence = if (prev30ExpensesUsd > 0.0) {
                    "الفترة السابقة: ${fmt(prev30ExpensesUsd)} • نسبة للمبيعات: ${PosFormatters.percent(ratio)}"
                } else {
                    "نسبة المصاريف للمبيعات: ${PosFormatters.percent(ratio)}"
                },
                expectedImpact = "تقليص الهدر التشغيلي يرفع صافي الربح مباشرة.",
                recommendedAction = "راجع أعلى بنود الصرف وضع حداً شهرياً واضحاً لكل بند.",
                actionLabel = "المصاريف",
                drillAction = AdvisorDrillAction.OPEN_EXPENSES,
            )
        }

        // 6. Debt management
        if (totalCustDebt > 0.0 || totalSuppDebt > 0.0) {
            val netDebt = totalCustDebt - totalSuppDebt
            decisions += AdvisorDecision(
                id = "debt_management",
                level = AdvisorLevel.ADMIN,
                severity = if (totalCustDebt > max(1.0, last30SalesUsd)) AdvisorSeverity.WARNING else AdvisorSeverity.INFO,
                confidence = AdvisorConfidence.VERIFIED,
                title = "متابعة الذمم والسيولة العاملة",
                summary = "لك على العملاء ${fmt(totalCustDebt)} (${debtorList.size} حساب) وعليك للموردين ${fmt(totalSuppDebt)} (${creditorList.size} مورد).",
                evidence = "صافي مركز الذمم (لك − عليك): ${fmt(netDebt)}",
                expectedImpact = "تحصيل الذمم يخفف الضغط النقدي ويموّل المشتريات الجديدة.",
                recommendedAction = "جدول متابعة تحصيل أسبوعية لأكبر الذمم المستحقة.",
                actionLabel = "العملاء",
                drillAction = AdvisorDrillAction.OPEN_CUSTOMERS,
            )
        }

        // 7. Organizational — backup hygiene
        val latestBackup = backups.filter { it.status.equals("Completed", ignoreCase = true) }.maxByOrNull { it.createdAt.time }
        val backupDaysAgo = latestBackup?.let { ((now.time - it.createdAt.time) / 86_400_000L).toInt() }
        if (backups.isNotEmpty() && (backupDaysAgo == null || backupDaysAgo >= 7)) {
            decisions += AdvisorDecision(
                id = "backup_hygiene",
                level = AdvisorLevel.ORGANIZATIONAL,
                severity = AdvisorSeverity.CRITICAL,
                confidence = AdvisorConfidence.VERIFIED,
                title = "حماية البيانات: تحديث النسخة الاحتياطية",
                summary = if (backupDaysAgo != null) "آخر نسخة احتياطية مكتملة قبل $backupDaysAgo يوماً." else "لم تُرصد نسخة احتياطية مكتملة.",
                evidence = "السياسة الموصى بها: نسخة احتياطية أسبوعية على الأقل.",
                expectedImpact = "حماية كاملة لسجلات البيع والمخزون والديون من أي عطل مفاجئ.",
                recommendedAction = "نفّذ نسخة احتياطية جديدة الآن واحفظ نسخة إضافية خارجية.",
                actionLabel = "النسخ الاحتياطي",
                drillAction = AdvisorDrillAction.OPEN_BACKUPS,
            )
        }

        // 8. Organizational — peak hours & cross-sell layout
        if (peakDayLabel != null && peakHour != null) {
            decisions += AdvisorDecision(
                id = "org_peak_hours",
                level = AdvisorLevel.ORGANIZATIONAL,
                severity = AdvisorSeverity.INFO,
                confidence = AdvisorConfidence.VERIFIED,
                title = "تنظيم ساعات الذروة: $peakDayLabel الساعة ${"%02d:00".format(peakHour)}",
                summary = "أظهرت حركة آخر 90 يوماً أعلى كثافة فواتير خلال هذا التوقيت.",
                evidence = "مبني على ${inv90.size} فاتورة فعلية مسجلة.",
                expectedImpact = "تقليل وقت انتظار الزبائن وزيادة جودة الخدمة.",
                recommendedAction = "وجّه الموظفين للبيع السريع في الذروة وأجّل الجرد وإدخال البضاعة للهدوء.",
                actionLabel = "الفواتير",
                drillAction = AdvisorDrillAction.OPEN_INVOICES,
            )
        }
        if (crossSellPairs.isNotEmpty()) {
            val pair = crossSellPairs.first()
            decisions += AdvisorDecision(
                id = "org_cross_sell",
                level = AdvisorLevel.ORGANIZATIONAL,
                severity = AdvisorSeverity.POSITIVE,
                confidence = AdvisorConfidence.VERIFIED,
                title = "فرصة بيع مشترك وتنظيم رفوف",
                summary = "«${pair.firstProduct}» و«${pair.secondProduct}» طُلبا معاً في ${pair.coPurchaseCount} فواتير.",
                evidence = "تحليل فواتير متعددة الأصناف خلال آخر 90 يوماً.",
                expectedImpact = "رفع متوسط قيمة الفاتورة وتسهيل تجهيز طلبات الزبائن.",
                recommendedAction = "ضعهما متجاورين أو اقترحهما معاً عند نقطة البيع.",
                actionLabel = "الكتالوج",
                drillAction = AdvisorDrillAction.OPEN_CATALOG,
            )
        }

        val missingModels = products.count { it.modelNumber.isNullOrBlank() }
        if (products.isNotEmpty() && missingModels > products.size / 3) {
            decisions += AdvisorDecision(
                id = "org_catalog_quality",
                level = AdvisorLevel.ORGANIZATIONAL,
                severity = AdvisorSeverity.INFO,
                confidence = AdvisorConfidence.VERIFIED,
                title = "تحسين تنظيم بطاقات الأصناف",
                summary = "يوجد $missingModels صنف من أصل ${products.size} بدون رقم موديل مسجّل.",
                evidence = "اكتمال الموديلات يرفع سرعة البحث ودقة المطابقة مع الموردين.",
                expectedImpact = "تقليل الأخطاء اليومية وتسريع عمل الكاشير.",
                recommendedAction = "أضف رقم الموديل للأصناف الأكثر حركة تدريجياً.",
                actionLabel = "الكتالوج",
                drillAction = AdvisorDrillAction.OPEN_CATALOG,
            )
        }

        // Honest composite business health score (only reflects actual measured issues)
        var score = 100
        score -= (outOfStock.size * 5).coerceAtMost(25)
        score -= (lowStock.size * 2).coerceAtMost(12)
        if (deadStockCapitalUsd > max(400.0, last30SalesUsd * 0.25)) score -= 10
        if (prev30ExpensesUsd > 0.0 && last30ExpensesUsd > prev30ExpensesUsd * 1.2) score -= 8
        if (lowMarginProducts.any { it.profitMarginUsd <= 0.0 }) score -= 10
        if (backupDaysAgo != null && backupDaysAgo >= 7) score -= 8
        score = score.coerceIn(25, 100)

        return AdvisorLocalBrief(
            todaySalesUsd = todaySalesUsd,
            todayProfitUsd = todayProfitUsd,
            todayInvoicesCount = todayCount,
            last30SalesUsd = last30SalesUsd,
            prev30SalesUsd = prev30SalesUsd,
            last30ProfitUsd = last30ProfitUsd,
            last30ExpensesUsd = last30ExpensesUsd,
            prev30ExpensesUsd = prev30ExpensesUsd,
            last30PurchasesUsd = last30PurchasesUsd,
            totalCustomerDebtUsd = totalCustDebt,
            debtorsCount = debtorList.size,
            totalSupplierDebtUsd = totalSuppDebt,
            creditorsCount = creditorList.size,
            deadStockCapitalUsd = deadStockCapitalUsd,
            outOfStockCount = outOfStock.size,
            lowStockCount = lowStock.size,
            peakDayLabel = peakDayLabel,
            peakHour = peakHour,
            activeSalesDays = dailyGrouped.size,
            historySpanDays = historySpanDays,
            sypInvoiceRatioPercent = sypRatio,
            healthScore = score,
            decisions = decisions.sortedBy { severityRank(it.severity) },
            forecasts = forecasts,
            reorderCandidates = reorderCandidates,
            deadStockCandidates = deadStockCandidates,
            crossSellPairs = crossSellPairs,
        )
    }

    fun answerLocally(
        question: String,
        brief: AdvisorLocalBrief,
        currency: DashboardCurrency,
        exchangeRate: Double,
    ): AdvisorAnswer {
        val safeRate = if (exchangeRate.isFinite() && exchangeRate > 0.0) exchangeRate else 1.0
        val q = question.trim().lowercase()
        fun fmt(usd: Double): String = DashboardAnalyticsEngine.formatDisplay(usd, currency, safeRate, compact = true)

        return when {
            containsAny(q, "طلب", "نفد", "مخزون", "بضاعة", "شراء", "إعادة", "ناقص", "خلص", "reorder", "stock") -> {
                val lines = if (brief.reorderCandidates.isEmpty()) {
                    "جميع الأصناف الحالية في مستوى آمن مقارنة بسرعة البيع الفعلية."
                } else {
                    buildString {
                        appendLine("بناءً على حركة البيع المسجّلة، هذه الأولويات المقترح طلبها:")
                        brief.reorderCandidates.take(5).forEach { r ->
                            val cover = r.daysOfCover?.let { "$it يوم" } ?: "نفاد فوري"
                            appendLine("• ${r.name}: الرصيد ${r.currentStock} | يكفي ≈ $cover | اطلب ${r.suggestedOrderQty} قطعة (≈ ${fmt(r.estimatedCostUsd)})")
                        }
                    }.trim()
                }
                AdvisorAnswer(
                    question = question,
                    source = "local_verified",
                    provider = "محرك ElectricalPOS المحلي",
                    headline = "توصيات إعادة التموين والمخزون",
                    answer = lines,
                    disclaimer = "حساب حتمي مبني على الفواتير والرصيد الحالي فقط — دون تخمين.",
                    metrics = listOf(
                        AdvisorMetricPill("نافد تماماً", PosFormatters.intCount(brief.outOfStockCount), if (brief.outOfStockCount > 0) "danger" else "success"),
                        AdvisorMetricPill("منخفض (1–4)", PosFormatters.intCount(brief.lowStockCount), if (brief.lowStockCount > 0) "warning" else "success"),
                        AdvisorMetricPill("أولويات طلب", PosFormatters.intCount(brief.reorderCandidates.size), "accent"),
                    ),
                    suggestedFollowUps = listOf("أين يتجمّد رأس المال؟", "ملخص الديون والسيولة", "توقع المبيعات للأيام القادمة"),
                )
            }

            containsAny(q, "راكد", "مجمّد", "مجمد", "تصفية", "كاسد", "بطيء", "dead", "slow") -> {
                val text = when {
                    brief.historySpanDays < 30 -> "تغطية سجل الفواتير الحالية (${brief.historySpanDays} يوم) أقل من 30 يوماً — لا نُصنّف الأصناف كراكدة قبل اكتمال 30 يوماً من البيانات لمنع النتائج المضللة."
                    brief.deadStockCandidates.isEmpty() -> "لا توجد أصناف راكدة بدون مبيعات خلال آخر 30 يوماً وفق السجل الحالي."
                    else -> buildString {
                        appendLine("أصناف لم تُسجّل بيعاً منذ 30 يوماً وتُجمّد سيولة المحل:")
                        brief.deadStockCandidates.take(5).forEach { d ->
                            appendLine("• ${d.name} (${d.categoryName}): ${d.currentStock} قطعة — ${fmt(d.frozenCapitalUsd)}")
                        }
                        append("القرار المقترح: دمجها بباقات مع الأصناف الرائجة أو خصم محسوب فوق سعر التكلفة.")
                    }
                }
                AdvisorAnswer(
                    question = question,
                    source = "local_verified",
                    provider = "محرك ElectricalPOS المحلي",
                    headline = "تحليل الأصناف الراكدة ورأس المال المجمّد",
                    answer = text,
                    disclaimer = "لا تُصنّف الأصناف كراكدة إلا عند توفر 30 يوماً من سجل الفواتير.",
                    metrics = listOf(
                        AdvisorMetricPill("أصناف راكدة", PosFormatters.intCount(brief.deadStockCandidates.size), if (brief.deadStockCandidates.isNotEmpty()) "warning" else "success"),
                        AdvisorMetricPill("رأس مال مجمّد", fmt(brief.deadStockCapitalUsd), "warning"),
                    ),
                    suggestedFollowUps = listOf("أي أصناف يجب طلبها الآن؟", "تحليل هامش الربح وسعر الصرف", "توصيات تنظيمية للمحل"),
                )
            }

            containsAny(q, "دين", "ديون", "ذمم", "مورد", "عميل", "عملاء", "زبائن", "تحصيل", "debt") -> {
                val net = brief.totalCustomerDebtUsd - brief.totalSupplierDebtUsd
                AdvisorAnswer(
                    question = question,
                    source = "local_verified",
                    provider = "محرك ElectricalPOS المحلي",
                    headline = "ملخص الذمم والسيولة",
                    answer = "إجمالي الذمم لك على العملاء: ${fmt(brief.totalCustomerDebtUsd)} (${brief.debtorsCount} حساب مدين).\n" +
                        "إجمالي المستحقات عليك للموردين: ${fmt(brief.totalSupplierDebtUsd)} (${brief.creditorsCount} مورد).\n" +
                        "صافي مركز الذمم: ${fmt(net)}.\n" +
                        "القرار المقترح: أعطِ أولوية لتحصيل أكبر الذمم قبل جدولة مشتريات آجلة جديدة.",
                    disclaimer = "أرقام مباشرة من حسابات العملاء والموردين — خصوصية الأسماء محمية محلياً.",
                    metrics = listOf(
                        AdvisorMetricPill("لك على العملاء", fmt(brief.totalCustomerDebtUsd), "accent"),
                        AdvisorMetricPill("عليك للموردين", fmt(brief.totalSupplierDebtUsd), if (brief.totalSupplierDebtUsd > 0) "warning" else "success"),
                        AdvisorMetricPill("الصافي", fmt(net), if (net >= 0) "success" else "danger"),
                    ),
                    suggestedFollowUps = listOf("كيف وضع المصاريف والمشتريات؟", "ما أهم 3 قرارات لليوم؟", "توقع المبيعات للأيام القادمة"),
                )
            }

            containsAny(q, "مصروف", "مصاريف", "نفقات", "تكاليف", "مشتريات", "expense") -> {
                val ratio = if (brief.last30SalesUsd > 0.0) (brief.last30ExpensesUsd / brief.last30SalesUsd) * 100.0 else 0.0
                AdvisorAnswer(
                    question = question,
                    source = "local_verified",
                    provider = "محرك ElectricalPOS المحلي",
                    headline = "تحليل المصاريف التشغيلية والمشتريات",
                    answer = "المصاريف التشغيلية آخر 30 يوماً: ${fmt(brief.last30ExpensesUsd)}" +
                        (if (brief.prev30ExpensesUsd > 0.0) " (الفترة السابقة: ${fmt(brief.prev30ExpensesUsd)})." else ".") + "\n" +
                        "تكاليف مشتريات البضاعة: ${fmt(brief.last30PurchasesUsd)} (مفصولة عن المصاريف التشغيلية لعدم تشويه الربح).",
                    disclaimer = "تم الفصل المحاسبي الكامل بين المصاريف التشغيلية وتكلفة المشتريات.",
                    metrics = listOf(
                        AdvisorMetricPill("مصاريف 30 يوم", fmt(brief.last30ExpensesUsd), "warning"),
                        AdvisorMetricPill("مشتريات 30 يوم", fmt(brief.last30PurchasesUsd), "accent"),
                        AdvisorMetricPill("نسبة للمبيعات", PosFormatters.percent(ratio), if (ratio > 20.0) "danger" else "neutral"),
                    ),
                    suggestedFollowUps = listOf("تحليل هامش الربح وسعر الصرف", "ملخص الديون والسيولة", "ما أهم 3 قرارات لليوم؟"),
                )
            }

            containsAny(q, "توقع", "مستقبل", "القادمة", "الشهر القادم", "forecast") -> {
                val f7 = brief.forecasts.firstOrNull { it.horizonDays == 7 }
                val f30 = brief.forecasts.firstOrNull { it.horizonDays == 30 }
                val text = if (f7 != null && f7.available) {
                    buildString {
                        appendLine("استناداً إلى ${f7.sampleDays} يوم بيع فعلي (متوسط مرجّح بأحدث الأيام):")
                        appendLine("• توقع 7 أيام: مبيعات ${fmt(f7.projectedSalesUsd)} | ربح إجمالي ${fmt(f7.projectedProfitUsd)}")
                        if (f30 != null && f30.available) {
                            appendLine("• توقع 30 يوماً: مبيعات ${fmt(f30.projectedSalesUsd)} | ربح إجمالي ${fmt(f30.projectedProfitUsd)}")
                        } else {
                            appendLine("• توقع 30 يوماً: يحتاج تراكم سجل بيع أطول (7 أيام فعلية على الأقل).")
                        }
                        append("ملاحظة: هذه تقديرات إحصائية تتأثر بتقلّب سعر الصرف والمواسم.")
                    }
                } else {
                    "لا تتوفر حالياً أيام بيع كافية (أقل من 5 أيام فعلية) لبناء توقع إحصائي موثوق — نرفض اختلاق أي أرقام غير مدعومة بالبيانات."
                }
                val pills = buildList {
                    if (f7 != null && f7.available) {
                        add(AdvisorMetricPill("توقع 7 أيام", fmt(f7.projectedSalesUsd), "accent"))
                        add(AdvisorMetricPill("ربح متوقع", fmt(f7.projectedProfitUsd), "success"))
                    }
                    if (f30 != null && f30.available) {
                        add(AdvisorMetricPill("توقع 30 يوم", fmt(f30.projectedSalesUsd), "neutral"))
                    }
                    if (isEmpty()) {
                        add(AdvisorMetricPill("أيام البيع المسجّلة", "${brief.activeSalesDays}", "warning"))
                    }
                }
                AdvisorAnswer(
                    question = question,
                    source = "local_verified",
                    provider = "محرك ElectricalPOS المحلي",
                    headline = "التوقعات الإحصائية للمبيعات والأرباح",
                    answer = text,
                    disclaimer = "التوقعات تُصنّف كتقدير إحصائي وليست ضماناً مالياً.",
                    metrics = pills,
                    suggestedFollowUps = listOf("أي أصناف يجب طلبها الآن؟", "ما أهم 3 قرارات لليوم؟", "توصيات تنظيمية للمحل"),
                )
            }

            containsAny(q, "ربح", "هامش", "صرف", "ليرة", "دولار", "تسعير", "profit", "margin", "fx") -> {
                val margin = MoneyMath.marginPercent(brief.last30ProfitUsd, brief.last30SalesUsd)
                AdvisorAnswer(
                    question = question,
                    source = "local_verified",
                    provider = "محرك ElectricalPOS المحلي",
                    headline = "تحليل الربحية وحساسية سعر الصرف",
                    answer = "الربح الإجمالي خلال آخر 30 يوماً: ${fmt(brief.last30ProfitUsd)} من مبيعات ${fmt(brief.last30SalesUsd)} (هامش ${PosFormatters.percent(margin)}).\n" +
                        "نسبة الفواتير بالليرة السورية: ${PosFormatters.percent(brief.sypInvoiceRatioPercent)} عند سعر صرف نشط ${PosFormatters.exchangeRateLabel(safeRate)}.\n" +
                        "القرار المقترح: راجع أي أصناف بهامش أقل من 8% فور أي تغيّر ملموس في سعر الصرف.",
                    disclaimer = "الربح الإجمالي يُحسب قبل خصم المصاريف التشغيلية.",
                    metrics = listOf(
                        AdvisorMetricPill("ربح 30 يوم", fmt(brief.last30ProfitUsd), "success"),
                        AdvisorMetricPill("الهامش", PosFormatters.percent(margin), if (margin >= 15.0) "success" else "warning"),
                        AdvisorMetricPill("نسبة الليرة", PosFormatters.percent(brief.sypInvoiceRatioPercent), "accent"),
                    ),
                    suggestedFollowUps = listOf("كيف وضع المصاريف والمشتريات؟", "أين يتجمّد رأس المال؟", "ما أهم 3 قرارات لليوم؟"),
                )
            }

            containsAny(q, "تنظيم", "إداري", "ذروة", "رف", "نسخ", "باكب", "موظف", "backup", "org") -> {
                val sb = buildString {
                    if (brief.peakDayLabel != null && brief.peakHour != null) {
                        appendLine("• ساعة الذروة الفعلية: يوم ${brief.peakDayLabel} حوالي الساعة ${"%02d:00".format(brief.peakHour)} — خصّصها للبيع السريع.")
                    }
                    if (brief.crossSellPairs.isNotEmpty()) {
                        val p = brief.crossSellPairs.first()
                        appendLine("• ترتيب الرفوف: «${p.firstProduct}» و«${p.secondProduct}» بِيعا معاً في ${p.coPurchaseCount} فواتير.")
                    }
                    brief.decisions.filter { it.level == AdvisorLevel.ORGANIZATIONAL || it.level == AdvisorLevel.ADMIN }
                        .take(3)
                        .forEach { d -> appendLine("• ${d.title}: ${d.recommendedAction}") }
                    if (isEmpty()) append("الهيكل التنظيمي وسلامة النسخ الاحتياطية بحالة جيدة حالياً.")
                }.trim()
                AdvisorAnswer(
                    question = question,
                    source = "local_verified",
                    provider = "محرك ElectricalPOS المحلي",
                    headline = "توصيات إدارية وتنظيمية للمحل",
                    answer = sb,
                    disclaimer = "مبني على أوقات الفواتير وسجل النسخ الاحتياطية الفعلي.",
                    metrics = listOf(
                        AdvisorMetricPill("مؤشر السلامة", "${brief.healthScore}/100", if (brief.healthScore >= 75) "success" else "warning"),
                        AdvisorMetricPill("يوم الذروة", brief.peakDayLabel ?: "—", "accent"),
                    ),
                    suggestedFollowUps = listOf("ما أهم 3 قرارات لليوم؟", "أي أصناف يجب طلبها الآن؟", "ملخص الديون والسيولة"),
                )
            }

            else -> {
                val top3 = brief.decisions.take(3)
                val body = buildString {
                    appendLine("اليوم: ${brief.todayInvoicesCount} فاتورة | مبيعات ${fmt(brief.todaySalesUsd)} | ربح إجمالي ${fmt(brief.todayProfitUsd)}.")
                    if (top3.isNotEmpty()) {
                        appendLine("أهم قرارات موصى بها حالياً:")
                        top3.forEachIndexed { idx, d ->
                            appendLine("${idx + 1}. ${d.title} — ${d.recommendedAction}")
                        }
                    } else {
                        append("الوضع التشغيلي مستقر حالياً ولا توجد تنبيهات حرجة.")
                    }
                }.trim()
                AdvisorAnswer(
                    question = question,
                    source = "local_verified",
                    provider = "محرك ElectricalPOS المحلي",
                    headline = "الملخص الإداري التنفيذي لليوم",
                    answer = body,
                    disclaimer = "محسوب محلياً من البيانات الحقيقية في التطبيق دون اختلاق أرقام.",
                    metrics = listOf(
                        AdvisorMetricPill("مبيعات اليوم", fmt(brief.todaySalesUsd), "accent"),
                        AdvisorMetricPill("ربح اليوم", fmt(brief.todayProfitUsd), "success"),
                        AdvisorMetricPill("مؤشر السلامة", "${brief.healthScore}/100", if (brief.healthScore >= 75) "success" else "warning"),
                    ),
                    suggestedFollowUps = listOf("أي أصناف يجب طلبها الآن؟", "أين يتجمّد رأس المال؟", "توقع المبيعات للأيام القادمة"),
                )
            }
        }
    }

    private fun computeForecasts(
        dailyPoints: List<Triple<Date, Double, Double>>,
        todayStart: Date,
    ): List<AdvisorForecast> {
        val activeDays = dailyPoints.size
        if (activeDays < 5) {
            return listOf(
                AdvisorForecast(7, false, AdvisorConfidence.INSUFFICIENT_DATA, 0.0, 0.0, 0.0, activeDays, "يلزم 5 أيام بيع فعلية على الأقل لبناء توقع صادق."),
                AdvisorForecast(30, false, AdvisorConfidence.INSUFFICIENT_DATA, 0.0, 0.0, 0.0, activeDays, "توقع 30 يوماً يتفعّل تلقائياً مع تراكم البيانات."),
            )
        }

        var wSales = 0.0
        var wProfit = 0.0
        var wTotal = 0.0
        dailyPoints.forEach { (day, s, p) ->
            val daysAgo = max(0L, (todayStart.time - day.time) / 86_400_000L).toInt()
            val w = when {
                daysAgo <= 6 -> 1.6
                daysAgo <= 13 -> 1.25
                else -> 1.0
            }
            wSales += s * w
            wProfit += p * w
            wTotal += w
        }
        val avgDailySales = if (wTotal > 0.0) wSales / wTotal else 0.0
        val avgDailyProfit = if (wTotal > 0.0) wProfit / wTotal else 0.0
        val span = (((todayStart.time - dailyPoints.first().first.time) / 86_400_000L).toInt() + 1).coerceIn(7, 30)
        val activityRatio = (activeDays.toDouble() / span.toDouble()).coerceIn(0.25, 1.0)
        val effDailySales = MoneyMath.roundUsd(avgDailySales * activityRatio)
        val effDailyProfit = MoneyMath.roundUsd(avgDailyProfit * activityRatio)

        return listOf(
            AdvisorForecast(
                horizonDays = 7,
                available = true,
                confidence = if (activeDays >= 7) AdvisorConfidence.ESTIMATED else AdvisorConfidence.INSUFFICIENT_DATA,
                projectedSalesUsd = MoneyMath.roundUsd(effDailySales * 7.0),
                projectedProfitUsd = MoneyMath.roundUsd(effDailyProfit * 7.0),
                dailyAverageUsd = effDailySales,
                sampleDays = activeDays,
                note = "متوسط مرجّح بأحدث 7 أيام فعلية.",
            ),
            AdvisorForecast(
                horizonDays = 30,
                available = activeDays >= 7,
                confidence = if (activeDays >= 15) AdvisorConfidence.ESTIMATED else AdvisorConfidence.INSUFFICIENT_DATA,
                projectedSalesUsd = MoneyMath.roundUsd(effDailySales * 30.0),
                projectedProfitUsd = MoneyMath.roundUsd(effDailyProfit * 30.0),
                dailyAverageUsd = effDailySales,
                sampleDays = activeDays,
                note = if (activeDays >= 7) "تقدير مبني على وتيرة آخر 30 يوماً." else "يلزم 7 أيام بيع فعلية على الأقل.",
            ),
        )
    }

    private fun severityRank(s: AdvisorSeverity): Int = when (s) {
        AdvisorSeverity.CRITICAL -> 0
        AdvisorSeverity.WARNING -> 1
        AdvisorSeverity.POSITIVE -> 2
        AdvisorSeverity.INFO -> 3
    }

    private fun addDays(base: Date, days: Int): Date {
        val cal = Calendar.getInstance()
        cal.time = base
        cal.add(Calendar.DAY_OF_YEAR, days)
        return cal.time
    }

    private fun containsAny(text: String, vararg terms: String): Boolean =
        terms.any { text.contains(it, ignoreCase = true) }
}
