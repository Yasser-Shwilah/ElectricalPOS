package com.hassani.electricalpos.electrical_pos_mobile.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hassani.electricalpos.electrical_pos_mobile.core.DashboardAnalyticsEngine
import com.hassani.electricalpos.electrical_pos_mobile.core.DashboardCurrency
import com.hassani.electricalpos.electrical_pos_mobile.core.FinancialSeriesPoint
import com.hassani.electricalpos.electrical_pos_mobile.core.KpiMetricKey
import com.hassani.electricalpos.electrical_pos_mobile.core.MetricDelta
import com.hassani.electricalpos.electrical_pos_mobile.core.MoneyMath
import com.hassani.electricalpos.electrical_pos_mobile.core.PeriodKpiSnapshot
import com.hassani.electricalpos.electrical_pos_mobile.core.PeriodWindow
import com.hassani.electricalpos.electrical_pos_mobile.core.PosFormatters
import com.hassani.electricalpos.electrical_pos_mobile.core.RankingSort
import com.hassani.electricalpos.electrical_pos_mobile.data.ChartPoint
import com.hassani.electricalpos.electrical_pos_mobile.data.PosAppState
import com.hassani.electricalpos.electrical_pos_mobile.data.ProductModel
import com.hassani.electricalpos.electrical_pos_mobile.theme.LocalPosSemanticColors
import com.hassani.electricalpos.electrical_pos_mobile.ui.charts.InteractiveTrendChart
import com.hassani.electricalpos.electrical_pos_mobile.ui.components.BiDeltaPill
import com.hassani.electricalpos.electrical_pos_mobile.ui.components.GlassIconBadge
import com.hassani.electricalpos.electrical_pos_mobile.ui.components.GlassStatusPill
import com.hassani.electricalpos.electrical_pos_mobile.ui.components.PosFrostedCard
import com.hassani.electricalpos.electrical_pos_mobile.ui.components.PosGlassSearchBar
import com.hassani.electricalpos.electrical_pos_mobile.ui.components.SummaryMetricRow
import com.kyant.capsule.ContinuousRoundedRectangle
import io.github.neoruaa.glasmio.core.GlasmioTheme
import io.github.neoruaa.glasmio.glass.GlassEmphasis
import io.github.neoruaa.glasmio.icons.SfIcon
import io.github.neoruaa.glasmio.scaffold.rememberGlasmioHeaderScrollEdge
import io.github.neoruaa.glasmio.ui.GlasmioBottomSheet
import io.github.neoruaa.glasmio.ui.GlasmioButton
import io.github.neoruaa.glasmio.ui.GlasmioButtonSize
import io.github.neoruaa.glasmio.ui.GlasmioCardTitle
import io.github.neoruaa.glasmio.ui.GlasmioGroupedList
import io.github.neoruaa.glasmio.ui.GlasmioListRow
import io.github.neoruaa.glasmio.ui.GlasmioSheetCardList
import io.github.neoruaa.glasmio.ui.GlasmioSheetTopToolbar
import io.github.neoruaa.glasmio.ui.LocalGlasmioSheetContentPadding
import java.util.Date
import kotlin.math.abs

// ─── KPI Contextual Detail Sheet ──────────────────────────────────────────────

@Composable
fun KpiDetailSheet(
    metric: KpiMetricKey?,
    state: PosAppState,
    kpi: PeriodKpiSnapshot,
    window: PeriodWindow,
    currency: DashboardCurrency,
    trendPoints: List<FinancialSeriesPoint>,
    onOpenInvoicesSheet: () -> Unit,
    onOpenProductDetail: (ProductModel) -> Unit,
    onDismiss: () -> Unit,
) {
    val visible = metric != null
    val activeMetric = metric ?: KpiMetricKey.REVENUE
    val semantic = LocalPosSemanticColors.current
    val colors = GlasmioTheme.colors
    val listState = rememberLazyListState()
    val rate = state.exchangeRate

    val (currentVal, delta, formulaText) = when (activeMetric) {
        KpiMetricKey.REVENUE -> Triple(
            kpi.revenueUsd,
            kpi.revenueDelta,
            "مجموع صافي فواتير البيع بعد الخصومات خلال الفترة المحددة (الإيراد ≠ الربح).",
        )
        KpiMetricKey.GROSS_PROFIT -> Triple(
            kpi.grossProfitUsd,
            kpi.profitDelta,
            "الربح الإجمالي = إجمالي المبيعات − تكلفة البضاعة المباعة (قبل خصم المصاريف التشغيلية).",
        )
        KpiMetricKey.EXPENSES_AND_PURCHASES -> Triple(
            kpi.operatingExpensesUsd,
            kpi.expensesDelta,
            "تم الفصل بين المصاريف التشغيلية (${DashboardAnalyticsEngine.formatDisplay(kpi.operatingExpensesUsd, currency, rate, true)}) وتكاليف المشتريات (${DashboardAnalyticsEngine.formatDisplay(kpi.purchaseCostsUsd, currency, rate, true)}).",
        )
        KpiMetricKey.INVENTORY_ALERTS -> Triple(
            0.0,
            MetricDelta(0.0, null, null, null),
            "يعرض الأصناف النافدة (0 قطعة) والمنخفضة (1–4 قطع) وفق المخزون الحي الحالي.",
        )
    }

    GlasmioBottomSheet(
        visible = visible,
        onDismissRequest = onDismiss,
        skipPartiallyExpanded = true,
        topBar = { GlasmioSheetTopToolbar(title = activeMetric.title) },
        topBarBlurProgress = rememberGlasmioHeaderScrollEdge(listState),
    ) {
        val safe = LocalGlasmioSheetContentPadding.current
        GlasmioSheetCardList(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            state = listState,
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = safe.calculateTopPadding() + 14.dp,
                bottom = safe.calculateBottomPadding() + 24.dp,
            ),
        ) {
            if (activeMetric == KpiMetricKey.INVENTORY_ALERTS) {
                val outItems = state.products.filter { it.isOutOfStock }
                val lowItems = state.products.filter { it.isLowStock }.sortedBy { it.quantity }
                item(key = "inv_summary") {
                    PosFrostedCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 22.dp) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            SummaryMetricRow("منتجات نافدة تماماً", PosFormatters.intCount(outItems.size), valueColor = semantic.danger, bold = true)
                            SummaryMetricRow("مخزون منخفض (1–4)", PosFormatters.intCount(lowItems.size), valueColor = semantic.warning, bold = true)
                            SummaryMetricRow("إجمالي الأصناف المسجلة", PosFormatters.intCount(state.products.size))
                        }
                    }
                }
                if (outItems.isNotEmpty()) {
                    item(key = "inv_out_list") {
                        Column {
                            GlasmioCardTitle("نافد تماماً (${outItems.size})")
                            GlasmioGroupedList {
                                outItems.forEachIndexed { idx, p ->
                                    GlasmioListRow(
                                        title = p.name,
                                        subtitle = "${p.categoryName} • بيع: ${DashboardAnalyticsEngine.formatDisplay(p.salePrice, currency, rate, true)}",
                                        detail = "0 قطعة",
                                        leading = { GlassIconBadge("xmark.circle.fill", semantic.danger, semantic.dangerSoft, sizeDp = 32) },
                                        showTopSeparator = idx > 0,
                                        onClick = { onOpenProductDetail(p) },
                                    )
                                }
                            }
                        }
                    }
                }
                if (lowItems.isNotEmpty()) {
                    item(key = "inv_low_list") {
                        Column {
                            GlasmioCardTitle("مخزون منخفض (${lowItems.size})")
                            GlasmioGroupedList {
                                lowItems.forEachIndexed { idx, p ->
                                    GlasmioListRow(
                                        title = p.name,
                                        subtitle = "${p.categoryName} • بيع: ${DashboardAnalyticsEngine.formatDisplay(p.salePrice, currency, rate, true)}",
                                        detail = "${p.quantity} قطعة",
                                        leading = { GlassIconBadge("exclamationmark.triangle.fill", semantic.warning, semantic.warningSoft, sizeDp = 32) },
                                        showTopSeparator = idx > 0,
                                        onClick = { onOpenProductDetail(p) },
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                item(key = "kpi_hero") {
                    PosFrostedCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 24.dp) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = window.label,
                                    style = GlasmioTheme.typography.labelMedium.copy(color = colors.secondaryContent),
                                )
                                BiDeltaPill(
                                    delta = delta,
                                    invertColors = activeMetric == KpiMetricKey.EXPENSES_AND_PURCHASES,
                                )
                            }
                            Text(
                                text = DashboardAnalyticsEngine.formatDisplay(currentVal, currency, rate),
                                style = semantic.tabularStyle.copy(
                                    fontSize = 26.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.content,
                                ),
                            )
                            Text(
                                text = if (currency == DashboardCurrency.USD) {
                                    "المعادل: ${PosFormatters.syp(MoneyMath.usdToSyp(currentVal, rate))}"
                                } else {
                                    "المعادل: ${PosFormatters.usd(currentVal)}"
                                },
                                style = semantic.tabularStyle.copy(fontSize = 12.5.sp, color = colors.secondaryContent),
                            )
                        }
                    }
                }

                item(key = "kpi_compare") {
                    PosFrostedCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 22.dp) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = "المقارنة بالفترة السابقة (${window.prevLabel})",
                                style = GlasmioTheme.typography.labelLarge.copy(color = colors.content, fontWeight = FontWeight.Bold),
                            )
                            if (delta.hasComparison && delta.previous != null && delta.absoluteDiff != null) {
                                SummaryMetricRow("الفترة الحالية", DashboardAnalyticsEngine.formatDisplay(delta.current, currency, rate))
                                SummaryMetricRow("الفترة السابقة", DashboardAnalyticsEngine.formatDisplay(delta.previous, currency, rate))
                                val diffStr = (if (delta.absoluteDiff >= 0) "+" else "-") +
                                    DashboardAnalyticsEngine.formatDisplay(abs(delta.absoluteDiff), currency, rate)
                                SummaryMetricRow(
                                    "الفارق المطلق",
                                    diffStr,
                                    valueColor = if (delta.absoluteDiff >= 0) semantic.success else semantic.danger,
                                    bold = true,
                                )
                                SummaryMetricRow(
                                    "نسبة التغيّر",
                                    delta.percentChange?.let { PosFormatters.percent(it) } ?: "غير قابلة للحساب (السابق 0)",
                                )
                            } else {
                                Text(
                                    text = "لا توجد بيانات مقارنة كافية للفترة السابقة (${window.prevLabel}).",
                                    style = GlasmioTheme.typography.bodySmall.copy(color = colors.secondaryContent),
                                )
                            }
                            if (activeMetric == KpiMetricKey.EXPENSES_AND_PURCHASES) {
                                Spacer(Modifier.height(4.dp))
                                SummaryMetricRow("مصاريف تشغيلية", DashboardAnalyticsEngine.formatDisplay(kpi.operatingExpensesUsd, currency, rate), valueColor = semantic.warning)
                                SummaryMetricRow("تكاليف مشتريات", DashboardAnalyticsEngine.formatDisplay(kpi.purchaseCostsUsd, currency, rate), valueColor = Color(0xFF8B5CF6))
                                SummaryMetricRow("الصافي التشغيلي (ربح − مصاريف)", DashboardAnalyticsEngine.formatDisplay(kpi.netOperatingUsd, currency, rate), bold = true)
                            } else if (activeMetric == KpiMetricKey.GROSS_PROFIT) {
                                Spacer(Modifier.height(4.dp))
                                SummaryMetricRow("هامش الربح الإجمالي", PosFormatters.percent(kpi.grossMarginPercent), valueColor = semantic.success)
                                SummaryMetricRow("إجمالي الخصومات", DashboardAnalyticsEngine.formatDisplay(kpi.discountUsd, currency, rate), valueColor = semantic.warning)
                                SummaryMetricRow("الصافي بعد المصاريف", DashboardAnalyticsEngine.formatDisplay(kpi.netOperatingUsd, currency, rate), bold = true)
                            }
                        }
                    }
                }

                if (trendPoints.isNotEmpty()) {
                    item(key = "kpi_trend") {
                        PosFrostedCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 22.dp) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "الاتجاه الزمني الداعم",
                                    style = GlasmioTheme.typography.labelLarge.copy(color = colors.content, fontWeight = FontWeight.Bold),
                                )
                                InteractiveTrendChart(
                                    points = trendPoints,
                                    currency = currency,
                                    exchangeRate = rate,
                                    showPurchasesAndExpenses = activeMetric == KpiMetricKey.EXPENSES_AND_PURCHASES,
                                    onPointTick = { state.haptics.selection() },
                                )
                            }
                        }
                    }
                }

                // Supporting records slice
                if (activeMetric == KpiMetricKey.EXPENSES_AND_PURCHASES) {
                    val expRows = state.shopExpenses.filter { it.date in window.from..window.to }.take(10)
                    if (expRows.isNotEmpty()) {
                        item(key = "kpi_exp_rows") {
                            Column {
                                GlasmioCardTitle("أبرز المصاريف التشغيلية (${expRows.size})")
                                GlasmioGroupedList {
                                    expRows.forEachIndexed { idx, e ->
                                        GlasmioListRow(
                                            title = e.description,
                                            subtitle = "${e.category} • ${PosFormatters.dateTime(e.date)}",
                                            detail = DashboardAnalyticsEngine.formatDisplay(e.amountUsd, currency, rate, true),
                                            showTopSeparator = idx > 0,
                                            showDisclosure = false,
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else {
                    val invRows = state.invoices.filter { it.date in window.from..window.to }.take(10)
                    if (invRows.isNotEmpty()) {
                        item(key = "kpi_inv_rows") {
                            Column {
                                GlasmioCardTitle("أحدث الفواتير الداعمة (${invRows.size})")
                                GlasmioGroupedList {
                                    invRows.forEachIndexed { idx, inv ->
                                        val detailText = if (activeMetric == KpiMetricKey.GROSS_PROFIT) {
                                            "ربح ${DashboardAnalyticsEngine.formatDisplay(inv.profit, currency, rate, true)}"
                                        } else {
                                            DashboardAnalyticsEngine.formatDisplay(inv.totalAmount, currency, rate, true)
                                        }
                                        GlasmioListRow(
                                            title = inv.invoiceNumber,
                                            subtitle = "${inv.customerName ?: "زبون نقدي"} • ${PosFormatters.dateTime(inv.date)}",
                                            detail = detailText,
                                            showTopSeparator = idx > 0,
                                            onClick = { onDismiss(); onOpenInvoicesSheet() },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                item(key = "kpi_formula") {
                    GlassStatusPill(
                        text = formulaText,
                        tint = semantic.accent,
                        background = semantic.accentSoft,
                        systemName = "info.circle.fill",
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                item(key = "kpi_action") {
                    GlasmioButton(
                        onClick = {
                            onDismiss()
                            onOpenInvoicesSheet()
                        },
                        modifier = Modifier.fillMaxWidth(),
                        size = GlasmioButtonSize.Medium,
                        emphasis = GlassEmphasis.Prominent,
                    ) {
                        Text("استعراض سجل الفواتير الكامل", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

// ─── Month Drill-Down Sheet ───────────────────────────────────────────────────

@Composable
fun MonthDetailSheet(
    monthIndex: Int?,
    point: ChartPoint?,
    selectedYear: Int,
    allMonths: List<ChartPoint>,
    currency: DashboardCurrency,
    exchangeRate: Double,
    onOpenInvoicesSheet: () -> Unit,
    onDismiss: () -> Unit,
) {
    val visible = monthIndex != null && point != null
    val idx = monthIndex ?: 0
    val pt = point ?: ChartPoint("", 0.0, 0.0)
    val semantic = LocalPosSemanticColors.current
    val colors = GlasmioTheme.colors
    val listState = rememberLazyListState()

    val prevMonth = if (idx > 0) allMonths.getOrNull(idx - 1) else null
    val delta = DashboardAnalyticsEngine.computeDelta(pt.sales, prevMonth?.sales?.takeIf { it > 0.0 })
    val nonZero = allMonths.filter { it.sales > 0.0 }
    val avg = if (nonZero.isNotEmpty()) nonZero.sumOf { it.sales } / nonZero.size else 0.0
    val margin = MoneyMath.marginPercent(pt.profit, pt.sales)

    GlasmioBottomSheet(
        visible = visible,
        onDismissRequest = onDismiss,
        skipPartiallyExpanded = true,
        topBar = { GlasmioSheetTopToolbar(title = "أداء شهر ${pt.label} $selectedYear") },
        topBarBlurProgress = rememberGlasmioHeaderScrollEdge(listState),
    ) {
        val safe = LocalGlasmioSheetContentPadding.current
        GlasmioSheetCardList(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            state = listState,
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = safe.calculateTopPadding() + 14.dp,
                bottom = safe.calculateBottomPadding() + 24.dp,
            ),
        ) {
            item(key = "month_card") {
                PosFrostedCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 24.dp) {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SummaryMetricRow("إجمالي المبيعات", DashboardAnalyticsEngine.formatDisplay(pt.sales, currency, exchangeRate), valueColor = semantic.accent, bold = true)
                        SummaryMetricRow("الربح الإجمالي", DashboardAnalyticsEngine.formatDisplay(pt.profit, currency, exchangeRate), valueColor = semantic.success, bold = true)
                        SummaryMetricRow("هامش الربح الإجمالي", PosFormatters.percent(margin))
                        if (avg > 0.0) {
                            SummaryMetricRow("المتوسط الشهري لعام $selectedYear", DashboardAnalyticsEngine.formatDisplay(avg, currency, exchangeRate))
                            val diff = pt.sales - avg
                            SummaryMetricRow(
                                "الفارق عن المتوسط",
                                (if (diff >= 0) "+" else "-") + DashboardAnalyticsEngine.formatDisplay(abs(diff), currency, exchangeRate),
                                valueColor = if (diff >= 0) semantic.success else semantic.warning,
                            )
                        }
                        if (delta.hasComparison && prevMonth != null) {
                            SummaryMetricRow(
                                "مقارنةً بـ ${prevMonth.label}",
                                delta.percentChange?.let { PosFormatters.percent(it) } ?: "—",
                                valueColor = if (delta.isUp) semantic.success else semantic.danger,
                            )
                        }
                    }
                }
            }
            item(key = "month_note") {
                Text(
                    text = "الأرقام أعلاه مجمّعة مباشرةً من السيرفر لعام $selectedYear وتشمل إجمالي المبيعات والربح الإجمالي قبل المصاريف التشغيلية.",
                    style = GlasmioTheme.typography.bodySmall.copy(color = colors.secondaryContent, lineHeight = 20.sp),
                )
            }
            item(key = "month_action") {
                GlasmioButton(
                    onClick = { onDismiss(); onOpenInvoicesSheet() },
                    modifier = Modifier.fillMaxWidth(),
                    size = GlasmioButtonSize.Medium,
                    emphasis = GlassEmphasis.Prominent,
                ) {
                    Text("فتح سجل الفواتير", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

// ─── Category Drill-Down Sheet ────────────────────────────────────────────────

@Composable
fun CategoryDetailSheet(
    categoryName: String?,
    state: PosAppState,
    currency: DashboardCurrency,
    exchangeRate: Double,
    onSelectProduct: (ProductModel) -> Unit,
    onDismiss: () -> Unit,
) {
    val visible = categoryName != null
    val cat = categoryName.orEmpty()
    val semantic = LocalPosSemanticColors.current
    val listState = rememberLazyListState()
    var query by remember(categoryName) { mutableStateOf(TextFieldValue()) }
    var sort by remember(categoryName) { mutableStateOf(RankingSort.VALUE_DESC) }

    val productsInCat = remember(state.productsRevision, cat) {
        state.products.filter { it.categoryName == cat }
    }
    val perf = remember(productsInCat, state.invoices.size, query.text, sort) {
        DashboardAnalyticsEngine.buildProductPerformance(
            products = productsInCat,
            invoices = state.invoices,
            dashboard = state.dashboard,
            sort = sort,
            query = query.text,
        )
    }
    val totalCatSales = state.dashboard?.categorySales?.firstOrNull { it.name == cat }?.value ?: 0.0
    val totalAllSales = state.dashboard?.categorySales?.sumOf { it.value } ?: 0.0
    val share = if (totalAllSales > 0.0) MoneyMath.marginPercent(totalCatSales, totalAllSales) else 0.0

    GlasmioBottomSheet(
        visible = visible,
        onDismissRequest = onDismiss,
        skipPartiallyExpanded = true,
        topBar = { GlasmioSheetTopToolbar(title = "تصنيف: $cat") },
        topBarBlurProgress = rememberGlasmioHeaderScrollEdge(listState),
    ) {
        val safe = LocalGlasmioSheetContentPadding.current
        GlasmioSheetCardList(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            state = listState,
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = safe.calculateTopPadding() + 14.dp,
                bottom = safe.calculateBottomPadding() + 24.dp,
            ),
        ) {
            item(key = "cat_summary") {
                PosFrostedCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 22.dp) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SummaryMetricRow("إجمالي مبيعات التصنيف", DashboardAnalyticsEngine.formatDisplay(totalCatSales, currency, exchangeRate), valueColor = semantic.accent, bold = true)
                        SummaryMetricRow("المساهمة من إجمالي المبيعات", PosFormatters.percent(share))
                        SummaryMetricRow("عدد الأصناف المسجّلة", PosFormatters.intCount(productsInCat.size))
                        SummaryMetricRow("القطع المتوفرة بالمخزون", PosFormatters.intCount(productsInCat.sumOf { it.quantity }))
                    }
                }
            }
            item(key = "cat_search") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    PosGlassSearchBar(
                        query = query,
                        onQueryChange = { query = it },
                        placeholder = "ابحث داخل «$cat»...",
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        RankingSort.entries.forEach { s ->
                            val isSel = sort == s
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(if (isSel) semantic.accent else if (semantic.isDark) Color(0x28FFFFFF) else Color(0x120B1F3A))
                                    .clickable { state.haptics.selection(); sort = s }
                                    .padding(horizontal = 12.dp, vertical = 5.dp),
                            ) {
                                Text(
                                    text = s.label,
                                    style = GlasmioTheme.typography.labelSmall.copy(
                                        color = if (isSel) Color.White else GlasmioTheme.colors.content,
                                        fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                                    ),
                                )
                            }
                        }
                    }
                }
            }
            item(key = "cat_list") {
                GlasmioGroupedList {
                    perf.forEachIndexed { idx, item ->
                        val product = productsInCat.firstOrNull { it.id == item.productId }
                        GlasmioListRow(
                            title = item.name,
                            subtitle = "المباع: ${item.quantitySold} • المخزون: ${item.stockQty} • هامش القطعة: ${DashboardAnalyticsEngine.formatDisplay(item.unitProfitUsd, currency, exchangeRate, true)}",
                            detail = DashboardAnalyticsEngine.formatDisplay(item.revenueUsd, currency, exchangeRate, true),
                            showTopSeparator = idx > 0,
                            onClick = if (product != null) ({ onSelectProduct(product) }) else null,
                        )
                    }
                }
            }
        }
    }
}

// ─── Product Drill-Down Sheet ─────────────────────────────────────────────────

@Composable
fun ProductDetailSheet(
    product: ProductModel?,
    state: PosAppState,
    currency: DashboardCurrency,
    exchangeRate: Double,
    onDismiss: () -> Unit,
) {
    val visible = product != null
    val p = product ?: return
    val semantic = LocalPosSemanticColors.current
    val listState = rememberLazyListState()

    val marginUsd = MoneyMath.subtractUsd(p.salePrice, p.purchasePrice)
    val marginPct = MoneyMath.marginPercent(marginUsd, p.salePrice)
    val relatedSales = remember(p.id, state.invoices.size) {
        state.invoices.filter { inv -> inv.items.any { it.productId == p.id } }.take(12)
    }
    val relatedMoves = remember(p.id, state.stockMovements.size) {
        state.stockMovements.filter { it.productId == p.id }.take(10)
    }

    GlasmioBottomSheet(
        visible = visible,
        onDismissRequest = onDismiss,
        skipPartiallyExpanded = true,
        topBar = { GlasmioSheetTopToolbar(title = p.name) },
        topBarBlurProgress = rememberGlasmioHeaderScrollEdge(listState),
    ) {
        val safe = LocalGlasmioSheetContentPadding.current
        GlasmioSheetCardList(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            state = listState,
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = safe.calculateTopPadding() + 14.dp,
                bottom = safe.calculateBottomPadding() + 24.dp,
            ),
        ) {
            item(key = "prod_stats") {
                PosFrostedCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 24.dp) {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(p.categoryName, style = GlasmioTheme.typography.labelLarge.copy(color = GlasmioTheme.colors.secondaryContent))
                            GlassStatusPill(
                                text = when {
                                    p.isOutOfStock -> "نافد من المخزون"
                                    p.isLowStock -> "مخزون منخفض (${p.quantity})"
                                    else -> "متوفر (${p.quantity})"
                                },
                                tint = when {
                                    p.isOutOfStock -> semantic.danger
                                    p.isLowStock -> semantic.warning
                                    else -> semantic.success
                                },
                                background = when {
                                    p.isOutOfStock -> semantic.dangerSoft
                                    p.isLowStock -> semantic.warningSoft
                                    else -> semantic.successSoft
                                },
                                systemName = when {
                                    p.isOutOfStock -> "xmark.circle.fill"
                                    p.isLowStock -> "exclamationmark.triangle.fill"
                                    else -> "checkmark.circle.fill"
                                },
                            )
                        }
                        SummaryMetricRow("سعر البيع", DashboardAnalyticsEngine.formatDisplay(p.salePrice, currency, exchangeRate), valueColor = semantic.accent, bold = true)
                        SummaryMetricRow("سعر التكلفة", DashboardAnalyticsEngine.formatDisplay(p.purchasePrice, currency, exchangeRate))
                        SummaryMetricRow("هامش ربح القطعة", "${DashboardAnalyticsEngine.formatDisplay(marginUsd, currency, exchangeRate)} (${PosFormatters.percent(marginPct)})", valueColor = semantic.success, bold = true)
                        p.modelNumber?.takeIf { it.isNotBlank() }?.let {
                            SummaryMetricRow("رقم الموديل", PosFormatters.ltr(it))
                        }
                    }
                }
            }

            if (relatedSales.isNotEmpty()) {
                item(key = "prod_sales") {
                    Column {
                        GlasmioCardTitle("آخر فواتير البيع التي تشمل الصنف (${relatedSales.size})")
                        GlasmioGroupedList {
                            relatedSales.forEachIndexed { idx, inv ->
                                val itemLine = inv.items.firstOrNull { it.productId == p.id }
                                GlasmioListRow(
                                    title = inv.invoiceNumber,
                                    subtitle = "${inv.customerName ?: "زبون نقدي"} • ${PosFormatters.dateTime(inv.date)}",
                                    detail = "×${itemLine?.quantity ?: 1} • ${DashboardAnalyticsEngine.formatDisplay(itemLine?.netTotalUsd ?: 0.0, currency, exchangeRate, true)}",
                                    showTopSeparator = idx > 0,
                                    showDisclosure = false,
                                )
                            }
                        }
                    }
                }
            }

            if (relatedMoves.isNotEmpty()) {
                item(key = "prod_moves") {
                    Column {
                        GlasmioCardTitle("سجل حركات المخزون (${relatedMoves.size})")
                        GlasmioGroupedList {
                            relatedMoves.forEachIndexed { idx, mv ->
                                val sign = if (mv.quantity >= 0) "+" else ""
                                GlasmioListRow(
                                    title = "${mv.movementType} • ${mv.relatedDocument}",
                                    subtitle = PosFormatters.dateTime(mv.date),
                                    detail = PosFormatters.ltr("$sign${mv.quantity}"),
                                    showTopSeparator = idx > 0,
                                    showDisclosure = false,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// ─── Custom Date Range Picker Sheet ───────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomDateRangeSheet(
    visible: Boolean,
    initialFrom: Date,
    initialTo: Date,
    onApply: (from: Date, to: Date) -> Unit,
    onDismiss: () -> Unit,
) {
    val semantic = LocalPosSemanticColors.current
    val listState = rememberLazyListState()
    var fromDate by remember(visible, initialFrom) { mutableStateOf(initialFrom) }
    var toDate by remember(visible, initialTo) { mutableStateOf(initialTo) }
    var pickingStart by remember { mutableStateOf<Boolean?>(null) }

    pickingStart?.let { isStart ->
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = if (isStart) fromDate.time else toDate.time,
        )
        DatePickerDialog(
            onDismissRequest = { pickingStart = null },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            if (isStart) {
                                fromDate = DashboardAnalyticsEngine.startOfDay(Date(millis))
                                if (toDate.before(fromDate)) toDate = DashboardAnalyticsEngine.endOfDay(fromDate)
                            } else {
                                toDate = DashboardAnalyticsEngine.endOfDay(Date(millis))
                                if (toDate.before(fromDate)) fromDate = DashboardAnalyticsEngine.startOfDay(toDate)
                            }
                        }
                        pickingStart = null
                    },
                ) {
                    Text("تأكيد")
                }
            },
            dismissButton = {
                TextButton(onClick = { pickingStart = null }) { Text("إلغاء") }
            },
        ) {
            DatePicker(state = pickerState)
        }
    }

    GlasmioBottomSheet(
        visible = visible,
        onDismissRequest = onDismiss,
        skipPartiallyExpanded = true,
        topBar = { GlasmioSheetTopToolbar(title = "اختيار فترة زمنية مخصصة") },
        topBarBlurProgress = rememberGlasmioHeaderScrollEdge(listState),
    ) {
        val safe = LocalGlasmioSheetContentPadding.current
        GlasmioSheetCardList(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            state = listState,
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = safe.calculateTopPadding() + 14.dp,
                bottom = safe.calculateBottomPadding() + 24.dp,
            ),
        ) {
            item(key = "date_rows") {
                GlasmioGroupedList {
                    GlasmioListRow(
                        title = "من تاريخ",
                        detail = PosFormatters.dateOnly(fromDate),
                        leading = { GlassIconBadge("calendar", semantic.accent, semantic.accentSoft, sizeDp = 32) },
                        showTopSeparator = false,
                        onClick = { pickingStart = true },
                    )
                    GlasmioListRow(
                        title = "إلى تاريخ",
                        detail = PosFormatters.dateOnly(toDate),
                        leading = { GlassIconBadge("calendar.badge.clock", semantic.success, semantic.successSoft, sizeDp = 32) },
                        onClick = { pickingStart = false },
                    )
                }
            }
            item(key = "date_apply") {
                GlasmioButton(
                    onClick = {
                        onApply(DashboardAnalyticsEngine.startOfDay(fromDate), DashboardAnalyticsEngine.endOfDay(toDate))
                        onDismiss()
                    },
                    modifier = Modifier.fillMaxWidth(),
                    size = GlasmioButtonSize.Large,
                    emphasis = GlassEmphasis.Prominent,
                ) {
                    SfIcon("checkmark.circle.fill", null, tint = Color.White, size = 16.dp)
                    Spacer(Modifier.width(8.dp))
                    Text("تطبيق الفترة", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
