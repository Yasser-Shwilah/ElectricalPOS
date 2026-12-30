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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hassani.electricalpos.electrical_pos_mobile.core.PosFormatters
import com.hassani.electricalpos.electrical_pos_mobile.data.DemoData
import com.hassani.electricalpos.electrical_pos_mobile.data.PosAppState
import com.hassani.electricalpos.electrical_pos_mobile.data.ShopExpenseModel
import com.hassani.electricalpos.electrical_pos_mobile.theme.LocalPosSemanticColors
import com.hassani.electricalpos.electrical_pos_mobile.ui.components.GlassCategoryChip
import com.hassani.electricalpos.electrical_pos_mobile.ui.components.GlassIconBadge
import com.hassani.electricalpos.electrical_pos_mobile.ui.components.GlassStatusPill
import com.hassani.electricalpos.electrical_pos_mobile.ui.components.PosFrostedCard
import com.hassani.electricalpos.electrical_pos_mobile.ui.components.PosGlassInputField
import com.hassani.electricalpos.electrical_pos_mobile.ui.components.PosListRowsSkeleton
import com.hassani.electricalpos.electrical_pos_mobile.ui.components.SummaryMetricRow
import com.hassani.electricalpos.electrical_pos_mobile.ui.components.rememberDelayedSkeletonVisibility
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

/**
 * Admin-only Shop Expenses management sheet matching desktop ShopExpensesView / ShopExpensesViewModel
 * (from commit 8975210): dual-currency display toggle (USD / SYP), live estimated USD conversion,
 * 10 standard Arabic categories, cash balance guard, beneficiary/reference fields, and safe delete.
 */
@Composable
fun ShopExpensesSheet(
    visible: Boolean,
    state: PosAppState,
    onDismiss: () -> Unit,
) {
    val colors = GlasmioTheme.colors
    val semantic = LocalPosSemanticColors.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    var displayCurrency by remember(visible) { mutableStateOf("USD") }
    var filterCategory by remember(visible) { mutableStateOf<String?>(null) }
    var showAddForm by remember { mutableStateOf(false) }
    var deleteTarget by remember { mutableStateOf<ShopExpenseModel?>(null) }
    var loadingList by remember(visible) { mutableStateOf(false) }

    LaunchedEffect(visible, filterCategory) {
        if (!visible || !state.isAdmin) return@LaunchedEffect
        loadingList = true
        state.refreshShopExpenses(filterCategory)
        loadingList = false
    }

    val showSkeleton = rememberDelayedSkeletonVisibility(loadingList && state.shopExpenses.isEmpty())
    val summary = state.shopExpensesSummary
    val isSypDisplay = displayCurrency == "SYP"
    val rate = summary?.activeExchangeRate?.takeIf { it > 0 } ?: state.exchangeRate

    val filtered = remember(state.shopExpenses.size, state.shopExpenses.toList(), filterCategory) {
        if (filterCategory.isNullOrBlank()) state.shopExpenses.toList()
        else state.shopExpenses.filter { it.category == filterCategory }
    }

    val balanceUsd = summary?.currentBalanceUsd ?: state.cashBalanceUsd
    val todayUsd = summary?.todayExpensesUsd ?: 0.0
    val todaySyp = summary?.todayExpensesSyp ?: (todayUsd * rate)
    val monthUsd = summary?.monthExpensesUsd ?: 0.0
    val monthSyp = summary?.monthExpensesSyp ?: (monthUsd * rate)

    GlasmioBottomSheet(
        visible = visible,
        onDismissRequest = {
            state.haptics.sheetDismiss()
            onDismiss()
        },
        skipPartiallyExpanded = true,
        topBar = { GlasmioSheetTopToolbar(title = "مصاريف المحل التشغيلية") },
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
            item(key = "exp_display_toggle") {
                GlasmioSegmentedControl(
                    items = listOf("USD" to "عرض بالدولار (USD)", "SYP" to "عرض بالليرة (SYP)"),
                    selected = displayCurrency,
                    onSelected = {
                        if (it != displayCurrency) {
                            state.haptics.selection()
                            displayCurrency = it
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            item(key = "exp_summary") {
                PosFrostedCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 24.dp) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        SummaryMetricRow(
                            label = "رصيد الصندوق المتاح",
                            value = if (isSypDisplay && rate > 0) PosFormatters.syp(balanceUsd * rate) else PosFormatters.usd(balanceUsd),
                            valueColor = if (balanceUsd >= 0) semantic.success else semantic.danger,
                            bold = true,
                        )
                        SummaryMetricRow(
                            label = "مصاريف اليوم",
                            value = if (isSypDisplay) PosFormatters.syp(todaySyp) else PosFormatters.usd(todayUsd),
                            valueColor = semantic.warning,
                        )
                        SummaryMetricRow(
                            label = "مصاريف هذا الشهر",
                            value = if (isSypDisplay) PosFormatters.syp(monthSyp) else PosFormatters.usd(monthUsd),
                            valueColor = semantic.danger,
                        )
                        SummaryMetricRow(
                            label = "سعر الصرف المعتمد",
                            value = PosFormatters.exchangeRateLabel(rate),
                            valueColor = colors.secondaryContent,
                        )
                        Spacer(Modifier.height(4.dp))
                        GlasmioButton(
                            onClick = {
                                state.haptics.sheetOpen()
                                showAddForm = true
                            },
                            modifier = Modifier.fillMaxWidth(),
                            size = GlasmioButtonSize.Medium,
                            emphasis = GlassEmphasis.Prominent,
                        ) {
                            SfIcon("plus.circle.fill", null, tint = Color.White, size = 16.dp)
                            Spacer(Modifier.width(6.dp))
                            Text("تسجيل مصروف محل جديد", color = Color.White)
                        }
                    }
                }
            }

            item(key = "exp_categories") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    GlassCategoryChip(
                        label = "الكل",
                        selected = filterCategory == null,
                        onClick = { state.haptics.selection(); filterCategory = null },
                    )
                    DemoData.SHOP_EXPENSE_CATEGORIES.forEach { cat ->
                        GlassCategoryChip(
                            label = cat,
                            selected = filterCategory == cat,
                            onClick = { state.haptics.selection(); filterCategory = cat },
                        )
                    }
                }
            }

            if (showSkeleton) {
                item(key = "exp_skeleton") {
                    PosListRowsSkeleton(rowCount = 4)
                }
            } else if (filtered.isEmpty()) {
                item(key = "exp_empty") {
                    GlasmioContentUnavailableView(
                        GlasmioContentUnavailableConfiguration.empty(
                            text = "لا توجد مصاريف مسجّلة",
                            secondaryText = "سجّل إيجار المحل والرواتب والكهرباء وغيرها مع التحقق التلقائي من رصيد الصندوق.",
                        ),
                    )
                }
            } else {
                item(key = "exp_list") {
                    Column {
                        GlasmioCardTitle("سجل المصاريف (${filtered.size})")
                        GlasmioGroupedList {
                            filtered.forEachIndexed { idx, exp ->
                                val expAmtDisplay = if (isSypDisplay) {
                                    val sypVal = if (exp.currency.equals("SYP", true) && exp.originalAmount > 0) {
                                        exp.originalAmount
                                    } else exp.amountUsd * rate
                                    PosFormatters.syp(sypVal)
                                } else {
                                    PosFormatters.usd(exp.amountUsd)
                                }
                                val meta = listOfNotNull(
                                    exp.category,
                                    exp.paidTo?.let { "إلى: $it" },
                                    exp.referenceNumber?.let { "مرجع: ${PosFormatters.ltr(it)}" },
                                    PosFormatters.dateTime(exp.date),
                                ).joinToString(" • ")

                                GlasmioListRow(
                                    title = exp.description,
                                    subtitle = meta,
                                    detail = PosFormatters.ltr("- ") + expAmtDisplay,
                                    leading = {
                                        GlassIconBadge(
                                            systemName = expenseCategorySymbol(exp.category),
                                            tint = semantic.danger,
                                            background = semantic.dangerSoft,
                                            sizeDp = 34,
                                        )
                                    },
                                    showTopSeparator = idx > 0,
                                    onClick = {
                                        state.haptics.warning()
                                        deleteTarget = exp
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddForm) {
        AddShopExpenseSheet(
            state = state,
            availableBalanceUsd = balanceUsd,
            onDismiss = {
                state.haptics.sheetDismiss()
                showAddForm = false
            },
        )
    }

    deleteTarget?.let { exp ->
        GlasmioAlertDialog(
            visible = true,
            onDismissRequest = { deleteTarget = null },
            title = "حذف المصروف وإعادة الرصيد؟",
            message = "سيتم حذف «${exp.description}» (${PosFormatters.usd(exp.amountUsd)}) وإعادة قيمته إلى رصيد الصندوق.",
            buttons = listOf(
                GlasmioAlertButtonSpec("إلغاء", { deleteTarget = null }, role = GlasmioAlertButtonRole.Cancel),
                GlasmioAlertButtonSpec(
                    label = "حذف وإعادة الرصيد",
                    onClick = {
                        state.haptics.destructive()
                        deleteTarget = null
                        scope.launch { state.deleteShopExpense(exp) }
                    },
                    role = GlasmioAlertButtonRole.Destructive,
                ),
            ),
        )
    }
}

@Composable
private fun AddShopExpenseSheet(
    state: PosAppState,
    availableBalanceUsd: Double,
    onDismiss: () -> Unit,
) {
    val semantic = LocalPosSemanticColors.current
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current

    var currency by remember { mutableStateOf("SYP") }
    var amountText by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(DemoData.SHOP_EXPENSE_CATEGORIES.first()) }
    var description by remember { mutableStateOf("") }
    var paidTo by remember { mutableStateOf("") }
    var reference by remember { mutableStateOf("") }
    var saving by remember { mutableStateOf(false) }

    val listState = rememberLazyListState()
    val rawAmt = amountText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    val estimatedUsd = if (currency == "USD") rawAmt
    else if (state.exchangeRate > 0) rawAmt / state.exchangeRate else 0.0
    val exceedsBalance = estimatedUsd > availableBalanceUsd

    GlasmioBottomSheet(
        visible = true,
        onDismissRequest = onDismiss,
        skipPartiallyExpanded = true,
        topBar = { GlasmioSheetTopToolbar(title = "تسجيل مصروف محل") },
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
                top = safe.calculateTopPadding() + 12.dp,
                bottom = safe.calculateBottomPadding() + 24.dp,
            ),
        ) {
            item(key = "expense_form") {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    GlasmioSegmentedControl(
                        items = listOf("SYP" to "ليرة سورية (SYP)", "USD" to "دولار (USD)"),
                        selected = currency,
                        onSelected = { state.haptics.selection(); currency = it },
                        modifier = Modifier.fillMaxWidth(),
                    )

                    PosGlassInputField(
                        value = amountText,
                        onValueChange = { amountText = it },
                        placeholder = if (currency == "SYP") "مثال: 500000" else "مثال: 50",
                        label = if (currency == "SYP") "المبلغ (ل.س)" else "المبلغ (USD)",
                        leadingSystemName = "banknote.fill",
                        isLtr = true,
                        isError = exceedsBalance && rawAmt > 0,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Decimal,
                            imeAction = ImeAction.Next,
                        ),
                        onFocusTick = { state.haptics.focus() },
                        onClearClick = { state.haptics.tap() },
                    )

                    if (rawAmt > 0) {
                        GlassStatusPill(
                            text = if (exceedsBalance) {
                                "رصيد الصندوق غير كافٍ (المتاح ${PosFormatters.usd(availableBalanceUsd)})"
                            } else {
                                "المعادل المخصوم من الصندوق: ${PosFormatters.usd(estimatedUsd)}"
                            },
                            tint = if (exceedsBalance) semantic.danger else semantic.accent,
                            background = if (exceedsBalance) semantic.dangerSoft else semantic.accentSoft,
                            systemName = if (exceedsBalance) "exclamationmark.triangle.fill" else "arrow.left.arrow.right",
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "تصنيف المصروف",
                            style = GlasmioTheme.typography.labelMedium.copy(
                                color = GlasmioTheme.colors.secondaryContent,
                                fontWeight = FontWeight.SemiBold,
                            ),
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            DemoData.SHOP_EXPENSE_CATEGORIES.forEach { cat ->
                                GlassCategoryChip(
                                    label = cat,
                                    selected = category == cat,
                                    onClick = { state.haptics.selection(); category = cat },
                                )
                            }
                        }
                    }

                    PosGlassInputField(
                        value = description,
                        onValueChange = { description = it },
                        placeholder = "وصف واضح للمصروف...",
                        label = "البيان / الوصف",
                        leadingSystemName = "note.text",
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                        onFocusTick = { state.haptics.focus() },
                        onClearClick = { state.haptics.tap() },
                    )

                    PosGlassInputField(
                        value = paidTo,
                        onValueChange = { paidTo = it },
                        placeholder = "اسم المستفيد أو الجهة (اختياري)",
                        label = "المدفوع له",
                        leadingSystemName = "person.fill",
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                        onFocusTick = { state.haptics.focus() },
                        onClearClick = { state.haptics.tap() },
                    )

                    PosGlassInputField(
                        value = reference,
                        onValueChange = { reference = it },
                        placeholder = "رقم الفاتورة أو الإيصال (اختياري)",
                        label = "الرقم المرجعي",
                        leadingSystemName = "number",
                        isLtr = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        onFocusTick = { state.haptics.focus() },
                        onClearClick = { state.haptics.tap() },
                    )

                    GlasmioButton(
                        onClick = {
                            focusManager.clearFocus()
                            keyboard?.hide()
                            state.haptics.tap()
                            scope.launch {
                                saving = true
                                val ok = state.createShopExpense(
                                    amount = rawAmt,
                                    currency = currency,
                                    category = category,
                                    description = description,
                                    paidTo = paidTo,
                                    referenceNumber = reference,
                                )
                                saving = false
                                if (ok) onDismiss()
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        size = GlasmioButtonSize.Large,
                        emphasis = GlassEmphasis.Prominent,
                        enabled = !saving && !exceedsBalance,
                    ) {
                        Text(if (saving) "جارٍ الحفظ والتحقق..." else "حفظ المصروف وخصمه من الصندوق", color = Color.White)
                    }
                }
            }
        }
    }
}

private fun expenseCategorySymbol(category: String): String = when {
    category.contains("إيجار") -> "building.2.fill"
    category.contains("رواتب") -> "person.2.fill"
    category.contains("كهرباء") -> "bolt.fill"
    category.contains("اتصالات") -> "wifi"
    category.contains("نقل") -> "shippingbox.fill"
    category.contains("صيانة") -> "wrench.and.screwdriver.fill"
    category.contains("رسوم") -> "doc.text.fill"
    else -> "creditcard.fill"
}
