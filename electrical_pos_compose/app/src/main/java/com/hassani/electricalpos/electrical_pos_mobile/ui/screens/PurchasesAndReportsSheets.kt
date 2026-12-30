package com.hassani.electricalpos.electrical_pos_mobile.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hassani.electricalpos.electrical_pos_mobile.core.InvoicePrinter
import com.hassani.electricalpos.electrical_pos_mobile.core.PosFormatters
import com.hassani.electricalpos.electrical_pos_mobile.data.PosAppState
import com.hassani.electricalpos.electrical_pos_mobile.data.PurchaseItemModel
import com.hassani.electricalpos.electrical_pos_mobile.data.PurchaseRecord
import com.hassani.electricalpos.electrical_pos_mobile.data.ReportSummaryModel
import com.hassani.electricalpos.electrical_pos_mobile.theme.LocalPosSemanticColors
import com.hassani.electricalpos.electrical_pos_mobile.ui.components.GlassCategoryChip
import com.hassani.electricalpos.electrical_pos_mobile.ui.components.GlassIconBadge
import com.hassani.electricalpos.electrical_pos_mobile.ui.components.GlassStatusPill
import com.hassani.electricalpos.electrical_pos_mobile.ui.components.PosFrostedCard
import com.hassani.electricalpos.electrical_pos_mobile.ui.components.PosGlassInputField
import com.hassani.electricalpos.electrical_pos_mobile.ui.components.SummaryMetricRow
import io.github.neoruaa.glasmio.core.GlasmioTheme
import io.github.neoruaa.glasmio.glass.GlassEmphasis
import io.github.neoruaa.glasmio.icons.SfIcon
import io.github.neoruaa.glasmio.scaffold.GlasmioContentUnavailableConfiguration
import io.github.neoruaa.glasmio.scaffold.GlasmioContentUnavailableView
import io.github.neoruaa.glasmio.scaffold.rememberGlasmioHeaderScrollEdge
import io.github.neoruaa.glasmio.ui.GlasmioAlertButtonRole
import io.github.neoruaa.glasmio.ui.GlasmioAlertButtonSpec
import io.github.neoruaa.glasmio.ui.GlasmioAlertDialog
import io.github.neoruaa.glasmio.ui.GlasmioBottomSheet
import io.github.neoruaa.glasmio.ui.GlasmioButton
import io.github.neoruaa.glasmio.ui.GlasmioButtonSize
import io.github.neoruaa.glasmio.ui.GlasmioCardTitle
import io.github.neoruaa.glasmio.ui.GlasmioGroupedList
import io.github.neoruaa.glasmio.ui.GlasmioListRow
import io.github.neoruaa.glasmio.ui.GlasmioSegmentedControl
import io.github.neoruaa.glasmio.ui.GlasmioSheetCardList
import io.github.neoruaa.glasmio.ui.GlasmioSheetTopToolbar
import io.github.neoruaa.glasmio.ui.LocalGlasmioSheetContentPadding
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.Date

// ─── Purchases Management Sheet ───────────────────────────────────────────────

@Composable
fun PurchasesSheet(
    visible: Boolean,
    state: PosAppState,
    onDismiss: () -> Unit,
) {
    val semantic = LocalPosSemanticColors.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    var showCreate by remember { mutableStateOf(false) }
    var selected by remember { mutableStateOf<PurchaseRecord?>(null) }
    var deleteTarget by remember { mutableStateOf<PurchaseRecord?>(null) }

    val totalPurchases = state.purchases.sumOf { it.totalAmount }
    val totalDebt = state.purchases.sumOf { it.debt }

    GlasmioBottomSheet(
        visible = visible,
        onDismissRequest = onDismiss,
        skipPartiallyExpanded = true,
        topBar = { GlasmioSheetTopToolbar(title = "المشتريات والتوريد") },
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
                top = safe.calculateTopPadding() + 10.dp,
                bottom = safe.calculateBottomPadding() + 24.dp,
            ),
        ) {
            item(key = "pur_summary") {
                PosFrostedCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 22.dp) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        SummaryMetricRow("إجمالي المشتريات", PosFormatters.usd(totalPurchases), bold = true)
                        SummaryMetricRow(
                            "الذمم المتبقية للموردين",
                            PosFormatters.usd(totalDebt),
                            valueColor = if (totalDebt > 0) semantic.warning else semantic.success,
                        )
                        if (state.isAdmin) {
                            Spacer(Modifier.height(4.dp))
                            GlasmioButton(
                                onClick = { state.haptics.sheetOpen(); showCreate = true },
                                modifier = Modifier.fillMaxWidth(),
                                size = GlasmioButtonSize.Medium,
                                emphasis = GlassEmphasis.Prominent,
                            ) {
                                SfIcon("plus.circle.fill", null, tint = androidx.compose.ui.graphics.Color.White, size = 16.dp)
                                Spacer(Modifier.width(6.dp))
                                Text("فاتورة شراء جديدة (توريد مخزون)")
                            }
                        }
                    }
                }
            }

            if (state.purchases.isEmpty()) {
                item(key = "pur_empty") {
                    GlasmioContentUnavailableView(
                        GlasmioContentUnavailableConfiguration.empty(
                            text = "لا توجد فواتير شراء بعد",
                            secondaryText = "سجّل أول عملية توريد لزيادة كميات المخزون تلقائياً.",
                        ),
                    )
                }
            } else {
                item(key = "pur_list") {
                    GlasmioGroupedList {
                        state.purchases.forEachIndexed { idx, pur ->
                            GlasmioListRow(
                                title = "PUR-${pur.id} • ${pur.supplierName}",
                                subtitle = "${PosFormatters.dateTime(pur.date)} • ${if (pur.isPaid) "مدفوعة" else "متبقٍ ${PosFormatters.usd(pur.debt)}"}",
                                detail = PosFormatters.usd(pur.totalAmount),
                                leading = {
                                    GlassIconBadge(
                                        systemName = "shippingbox.and.arrow.backward.fill",
                                        tint = if (pur.isPaid) semantic.success else semantic.warning,
                                        background = if (pur.isPaid) semantic.successSoft else semantic.warningSoft,
                                        sizeDp = 34,
                                    )
                                },
                                showTopSeparator = idx > 0,
                                onClick = { state.haptics.sheetOpen(); selected = pur },
                            )
                        }
                    }
                }
            }
        }
    }

    // Create Purchase Builder
    if (showCreate) {
        var supplierId by remember { mutableIntStateOf(state.suppliers.firstOrNull()?.id ?: 0) }
        var pickedProductId by remember { mutableIntStateOf(state.products.firstOrNull()?.id ?: 0) }
        var qtyInput by remember { mutableStateOf("1") }
        var costInput by remember(pickedProductId) {
            mutableStateOf(state.products.firstOrNull { it.id == pickedProductId }?.purchasePrice?.toString().orEmpty())
        }
        var paidInput by remember { mutableStateOf("") }
        val draftItems = remember { mutableStateListOf<PurchaseItemModel>() }
        var saving by remember { mutableStateOf(false) }
        val total = draftItems.sumOf { it.totalPrice }

        GlasmioBottomSheet(
            visible = true,
            onDismissRequest = { showCreate = false },
            skipPartiallyExpanded = true,
            topBar = { GlasmioSheetTopToolbar(title = "فاتورة شراء جديدة") },
        ) {
            val safe = LocalGlasmioSheetContentPadding.current
            GlasmioSheetCardList(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                state = rememberLazyListState(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = safe.calculateTopPadding() + 10.dp,
                    bottom = safe.calculateBottomPadding() + 24.dp,
                ),
            ) {
                item(key = "pur_sup") {
                    PosFrostedCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 22.dp) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("اختر المورد", style = GlasmioTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, color = GlasmioTheme.colors.content))
                            if (state.suppliers.isEmpty()) {
                                Text("أضف مورداً أولاً من قسم الموردين", style = GlasmioTheme.typography.bodySmall.copy(color = semantic.warning))
                            } else {
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    state.suppliers.forEach { sup ->
                                        GlassCategoryChip(
                                            label = sup.name,
                                            selected = supplierId == sup.id,
                                            onClick = { state.haptics.selection(); supplierId = sup.id },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                item(key = "pur_add_item") {
                    PosFrostedCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 22.dp) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("إضافة صنف للتوريد", style = GlasmioTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, color = GlasmioTheme.colors.content))
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                state.products.forEach { prod ->
                                    GlassCategoryChip(
                                        label = prod.name,
                                        selected = pickedProductId == prod.id,
                                        onClick = { state.haptics.selection(); pickedProductId = prod.id },
                                    )
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                PosGlassInputField(
                                    value = qtyInput,
                                    onValueChange = { qtyInput = it },
                                    placeholder = "1",
                                    label = "الكمية",
                                    isLtr = true,
                                    modifier = Modifier.weight(1f),
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    onFocusTick = { state.haptics.focus() },
                                    onClearClick = { state.haptics.tap() },
                                )
                                PosGlassInputField(
                                    value = costInput,
                                    onValueChange = { costInput = it },
                                    placeholder = "0.00",
                                    label = "سعر الشراء (USD)",
                                    isLtr = true,
                                    modifier = Modifier.weight(1f),
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    onFocusTick = { state.haptics.focus() },
                                    onClearClick = { state.haptics.tap() },
                                )
                            }
                            GlasmioButton(
                                onClick = {
                                    val p = state.products.firstOrNull { it.id == pickedProductId } ?: return@GlasmioButton
                                    val q = (qtyInput.toIntOrNull() ?: 0).coerceAtLeast(1)
                                    val cost = (costInput.toDoubleOrNull() ?: p.purchasePrice).coerceAtLeast(0.0)
                                    draftItems.add(PurchaseItemModel(p.id, p.name, q, cost, q * cost))
                                    state.haptics.addItem()
                                },
                                modifier = Modifier.fillMaxWidth(),
                                size = GlasmioButtonSize.Medium,
                            ) { Text("إضافة إلى القائمة") }
                        }
                    }
                }

                if (draftItems.isNotEmpty()) {
                    item(key = "pur_draft") {
                        GlasmioGroupedList {
                            draftItems.forEachIndexed { idx, line ->
                                GlasmioListRow(
                                    title = line.productName,
                                    subtitle = "${line.quantity} × ${PosFormatters.usd(line.unitPrice)}",
                                    detail = PosFormatters.usd(line.totalPrice),
                                    showTopSeparator = idx > 0,
                                    showDisclosure = false,
                                    onClick = { draftItems.removeAt(idx) },
                                )
                            }
                        }
                    }
                }

                item(key = "pur_finish") {
                    PosFrostedCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 22.dp) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            SummaryMetricRow("إجمالي الفاتورة", PosFormatters.usd(total), bold = true)
                            PosGlassInputField(
                                value = paidInput,
                                onValueChange = { paidInput = it },
                                placeholder = "المبلغ المدفوع الآن (USD)",
                                leadingSystemName = "banknote.fill",
                                isLtr = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                onFocusTick = { state.haptics.focus() },
                                onClearClick = { state.haptics.tap() },
                            )
                            GlasmioButton(
                                onClick = {
                                    state.haptics.tap()
                                    scope.launch {
                                        saving = true
                                        val ok = state.createPurchase(supplierId, draftItems.toList(), paidInput.toDoubleOrNull() ?: 0.0)
                                        saving = false
                                        if (ok) showCreate = false
                                    }
                                },
                                modifier = Modifier.fillMaxWidth(),
                                size = GlasmioButtonSize.Large,
                                emphasis = GlassEmphasis.Prominent,
                                enabled = !saving && draftItems.isNotEmpty() && supplierId > 0,
                            ) { Text(if (saving) "جارٍ الحفظ..." else "اعتماد فاتورة الشراء") }
                        }
                    }
                }
            }
        }
    }

    // Purchase Detail + Settle Debt
    selected?.let { pur ->
        var payAmount by remember(pur.id) { mutableStateOf(if (pur.debt > 0) pur.debt.toString() else "") }
        var currency by remember(pur.id) { mutableStateOf("USD") }
        var saving by remember { mutableStateOf(false) }

        GlasmioBottomSheet(
            visible = true,
            onDismissRequest = { selected = null },
            fitContent = true,
            topBar = { GlasmioSheetTopToolbar(title = "PUR-${pur.id} • ${pur.supplierName}") },
        ) {
            val safe = LocalGlasmioSheetContentPadding.current
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        start = 20.dp,
                        end = 20.dp,
                        top = safe.calculateTopPadding() + 10.dp,
                        bottom = safe.calculateBottomPadding() + 16.dp,
                    ),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    GlassStatusPill(
                        text = if (pur.isPaid) "مدفوعة بالكامل" else "ذمة متبقية",
                        tint = if (pur.isPaid) semantic.success else semantic.warning,
                        background = if (pur.isPaid) semantic.successSoft else semantic.warningSoft,
                    )
                    Text(PosFormatters.dateTime(pur.date), style = GlasmioTheme.typography.bodySmall.copy(color = GlasmioTheme.colors.secondaryContent))
                }
                SummaryMetricRow("الإجمالي", PosFormatters.usd(pur.totalAmount), bold = true)
                SummaryMetricRow("المدفوع", PosFormatters.usd(pur.paidAmount), valueColor = semantic.success)
                SummaryMetricRow("المتبقي", PosFormatters.usd(pur.debt), valueColor = if (pur.debt > 0) semantic.warning else semantic.success)
                if (pur.items.isNotEmpty()) {
                    GlasmioGroupedList {
                        pur.items.forEachIndexed { idx, it ->
                            GlasmioListRow(
                                title = it.productName,
                                subtitle = "${it.quantity} × ${PosFormatters.usd(it.unitPrice)}",
                                detail = PosFormatters.usd(it.totalPrice),
                                showTopSeparator = idx > 0,
                                showDisclosure = false,
                            )
                        }
                    }
                }
                if (pur.debt > 0 && state.isAdmin) {
                    GlasmioSegmentedControl(
                        items = listOf("USD" to "USD", "SYP" to "SYP"),
                        selected = currency,
                        onSelected = { state.haptics.selection(); currency = it },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    PosGlassInputField(
                        value = payAmount,
                        onValueChange = { payAmount = it },
                        placeholder = "مبلغ السداد",
                        leadingSystemName = "dollarsign.circle.fill",
                        isLtr = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        onFocusTick = { state.haptics.focus() },
                        onClearClick = { state.haptics.tap() },
                    )
                    GlasmioButton(
                        onClick = {
                            state.haptics.tap()
                            scope.launch {
                                saving = true
                                val ok = state.payPurchaseDebt(pur, payAmount.toDoubleOrNull() ?: 0.0, currency, null)
                                saving = false
                                if (ok) selected = null
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        size = GlasmioButtonSize.Medium,
                        emphasis = GlassEmphasis.Prominent,
                        enabled = !saving,
                    ) { Text(if (saving) "جارٍ السداد..." else "تسجيل سداد للمورد") }
                }
                if (state.isAdmin) {
                    GlasmioButton(
                        onClick = { state.haptics.warning(); deleteTarget = pur; selected = null },
                        modifier = Modifier.fillMaxWidth(),
                        size = GlasmioButtonSize.Medium,
                    ) { Text("حذف فاتورة الشراء", color = semantic.danger) }
                }
            }
        }
    }

    deleteTarget?.let { pur ->
        GlasmioAlertDialog(
            visible = true,
            onDismissRequest = { deleteTarget = null },
            title = "حذف PUR-${pur.id}؟",
            message = "سيتم خصم الكميات المورّدة وتحديث ذمة المورد.",
            buttons = listOf(
                GlasmioAlertButtonSpec("إلغاء", { deleteTarget = null }, role = GlasmioAlertButtonRole.Cancel),
                GlasmioAlertButtonSpec(
                    label = "حذف",
                    onClick = { scope.launch { state.deletePurchase(pur) }; deleteTarget = null },
                    role = GlasmioAlertButtonRole.Destructive,
                ),
            ),
        )
    }
}

// ─── Detailed Financial Reports Sheet ─────────────────────────────────────────

@Composable
fun ReportsSheet(
    visible: Boolean,
    state: PosAppState,
    onDismiss: () -> Unit,
) {
    val semantic = LocalPosSemanticColors.current
    val context = LocalContext.current
    val listState = rememberLazyListState()

    var preset by remember(visible) { mutableIntStateOf(2) } // 0=Today,1=7d,2=Month,3=Year
    var report by remember { mutableStateOf<ReportSummaryModel?>(null) }
    var reportError by remember { mutableStateOf<String?>(null) }
    var retryToken by remember { mutableIntStateOf(0) }

    val presetTitle = when (preset) {
        0 -> "تقرير اليوم"
        1 -> "تقرير آخر 7 أيام"
        2 -> "التقرير الشهري"
        else -> "التقرير السنوي"
    }

    LaunchedEffect(visible, preset, retryToken, state.invoices.size, state.purchases.size, state.cashTransactions.size) {
        if (!visible) return@LaunchedEffect
        reportError = null
        val now = Calendar.getInstance()
        val end = now.time
        val startCal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            when (preset) {
                0 -> Unit
                1 -> add(Calendar.DAY_OF_YEAR, -6)
                2 -> set(Calendar.DAY_OF_MONTH, 1)
                else -> set(Calendar.DAY_OF_YEAR, 1)
            }
        }
        try {
            report = state.buildReportSummary(startCal.time, end)
        } catch (e: Exception) {
            report = null
            reportError = e.message ?: "تعذر تحميل التقرير المالي من الخادم"
        }
    }

    GlasmioBottomSheet(
        visible = visible,
        onDismissRequest = onDismiss,
        skipPartiallyExpanded = true,
        topBar = { GlasmioSheetTopToolbar(title = "التقارير المالية المفصّلة") },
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
                top = safe.calculateTopPadding() + 10.dp,
                bottom = safe.calculateBottomPadding() + 24.dp,
            ),
        ) {
            item(key = "rep_preset") {
                GlasmioSegmentedControl(
                    items = listOf(0 to "اليوم", 1 to "7 أيام", 2 to "الشهر", 3 to "السنة"),
                    selected = preset,
                    onSelected = { preset = it; state.haptics.stepper() },
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            if (reportError != null) {
                item(key = "rep_error") {
                    com.hassani.electricalpos.electrical_pos_mobile.ui.components.PosErrorRetryCard(
                        title = "تعذر تحميل التقرير الموثوق",
                        message = reportError!!,
                        onRetry = {
                            state.haptics.tap()
                            retryToken++
                        },
                    )
                }
            } else if (report == null) {
                item(key = "rep_skeleton") {
                    val showRepSkeleton = com.hassani.electricalpos.electrical_pos_mobile.ui.components.rememberDelayedSkeletonVisibility(
                        isLoading = true,
                        delayMs = 140L,
                    )
                    if (showRepSkeleton) {
                        com.hassani.electricalpos.electrical_pos_mobile.ui.components.ReportsSkeletonSection()
                    } else {
                        Spacer(Modifier.height(1.dp))
                    }
                }
            }

            report?.let { r ->
                item(key = "rep_kpi") {
                    PosFrostedCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 24.dp) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            SummaryMetricRow("إجمالي المبيعات (${r.invoicesCount} فاتورة)", PosFormatters.usd(r.totalSales), semantic.accent, bold = true)
                            SummaryMetricRow("صافي الربح (${PosFormatters.percent(r.marginPercent)})", PosFormatters.usd(r.totalProfit), semantic.success, bold = true)
                            SummaryMetricRow("المشتريات (${r.purchasesCount})", PosFormatters.usd(r.totalPurchases))
                            SummaryMetricRow("المصاريف", PosFormatters.usd(r.totalExpenses), semantic.danger)
                            SummaryMetricRow("صافي التدفق النقدي", PosFormatters.usd(r.netCashFlow), if (r.netCashFlow >= 0) semantic.success else semantic.danger, bold = true)
                            SummaryMetricRow("المعادل بالليرة", PosFormatters.syp(r.totalSales * state.exchangeRate))
                        }
                    }
                }

                item(key = "rep_debts") {
                    PosFrostedCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 22.dp) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            SummaryMetricRow("الذمم المدينة (على العملاء)", PosFormatters.usd(r.totalCustomerDebt), semantic.warning)
                            SummaryMetricRow("الذمم الدائنة (للموردين)", PosFormatters.usd(r.totalSupplierDebt), semantic.danger)
                        }
                    }
                }

                if (r.categorySales.isNotEmpty()) {
                    item(key = "rep_cats") {
                        Column {
                            GlasmioCardTitle("المبيعات حسب التصنيف")
                            GlasmioGroupedList {
                                r.categorySales.forEachIndexed { idx, it ->
                                    GlasmioListRow(
                                        title = it.name,
                                        detail = PosFormatters.usd(it.value),
                                        showTopSeparator = idx > 0,
                                        showDisclosure = false,
                                    )
                                }
                            }
                        }
                    }
                }

                if (r.topProducts.isNotEmpty()) {
                    item(key = "rep_prods") {
                        Column {
                            GlasmioCardTitle("المنتجات الأكثر مبيعاً")
                            GlasmioGroupedList {
                                r.topProducts.forEachIndexed { idx, it ->
                                    GlasmioListRow(
                                        title = it.name,
                                        detail = "${it.value.toInt()} قطعة",
                                        showTopSeparator = idx > 0,
                                        showDisclosure = false,
                                    )
                                }
                            }
                        }
                    }
                }

                item(key = "rep_print") {
                    GlasmioButton(
                        onClick = {
                            state.haptics.success()
                            InvoicePrinter.printReport(context, presetTitle, r, state.exchangeRate)
                        },
                        modifier = Modifier.fillMaxWidth(),
                        size = GlasmioButtonSize.Large,
                        emphasis = GlassEmphasis.Prominent,
                    ) {
                        SfIcon("printer.fill", null, tint = androidx.compose.ui.graphics.Color.White, size = 16.dp)
                        Spacer(Modifier.width(8.dp))
                        Text("طباعة التقرير / حفظ PDF")
                    }
                }
            }
        }
    }
}
