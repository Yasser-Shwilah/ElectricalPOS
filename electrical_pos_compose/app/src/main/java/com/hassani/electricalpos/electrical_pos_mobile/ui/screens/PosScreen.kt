package com.hassani.electricalpos.electrical_pos_mobile.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hassani.electricalpos.electrical_pos_mobile.core.PosFormatters
import com.hassani.electricalpos.electrical_pos_mobile.data.PosAppState
import com.hassani.electricalpos.electrical_pos_mobile.data.SaleRecord
import com.hassani.electricalpos.electrical_pos_mobile.theme.LocalPosSemanticColors
import com.hassani.electricalpos.electrical_pos_mobile.ui.components.GlassIconBadge
import com.hassani.electricalpos.electrical_pos_mobile.ui.components.GlassStatusPill
import com.hassani.electricalpos.electrical_pos_mobile.ui.components.SummaryMetricRow
import com.kyant.capsule.ContinuousRoundedRectangle
import io.github.neoruaa.glasmio.core.GlasmioTheme
import io.github.neoruaa.glasmio.glass.GlassEmphasis
import io.github.neoruaa.glasmio.glass.GlassSurface
import io.github.neoruaa.glasmio.icons.SfIcon
import io.github.neoruaa.glasmio.scaffold.GlasmioContentUnavailableConfiguration
import io.github.neoruaa.glasmio.scaffold.GlasmioContentUnavailableView
import io.github.neoruaa.glasmio.scaffold.GlasmioPinnedListPage
import io.github.neoruaa.glasmio.ui.GlasmioAlertButtonRole
import io.github.neoruaa.glasmio.ui.GlasmioAlertButtonSpec
import io.github.neoruaa.glasmio.ui.GlasmioAlertDialog
import io.github.neoruaa.glasmio.ui.GlasmioBottomSheet
import io.github.neoruaa.glasmio.ui.GlasmioButton
import io.github.neoruaa.glasmio.ui.GlasmioButtonSize
import io.github.neoruaa.glasmio.ui.GlasmioCardTitle
import io.github.neoruaa.glasmio.ui.GlasmioGroupedList
import io.github.neoruaa.glasmio.ui.GlasmioIconButton
import io.github.neoruaa.glasmio.ui.GlasmioListRow
import io.github.neoruaa.glasmio.ui.GlasmioSearchBar
import io.github.neoruaa.glasmio.ui.GlasmioSegmentedControl
import io.github.neoruaa.glasmio.ui.GlasmioSheetTopToolbar
import io.github.neoruaa.glasmio.ui.GlasmioStepper
import io.github.neoruaa.glasmio.ui.GlasmioTextField
import kotlinx.coroutines.launch
import kotlin.math.max

@Composable
fun PosScreen(
    state: PosAppState,
    listState: LazyListState,
    bottomPadding: Dp,
    modifier: Modifier = Modifier,
) {
    val colors = GlasmioTheme.colors
    val semantic = LocalPosSemanticColors.current

    var query by remember { mutableStateOf(TextFieldValue()) }
    var searchActive by remember { mutableStateOf(false) }
    var showCheckoutSheet by remember { mutableStateOf(false) }
    var showClearConfirm by remember { mutableStateOf(false) }
    var completedReceipt by remember { mutableStateOf<SaleRecord?>(null) }

    val isSyp = state.invoiceCurrency.equals("SYP", ignoreCase = true)
    val subtotalUsd = state.cartSubtotalUsd
    val subtotalDisplay = if (isSyp) PosFormatters.syp(subtotalUsd * state.exchangeRate) else PosFormatters.usd(subtotalUsd)
    val altDisplay = if (isSyp) PosFormatters.usd(subtotalUsd) else PosFormatters.syp(subtotalUsd * state.exchangeRate)

    val filteredProducts = remember(state.products.toList(), query.text) {
        val q = query.text.trim().lowercase()
        state.products.filter { p ->
            p.quantity > 0 && (
                q.isEmpty() ||
                    p.name.lowercase().contains(q) ||
                    (p.modelNumber?.lowercase()?.contains(q) == true)
                )
        }
    }

    GlasmioPinnedListPage(
        title = "نقطة البيع",
        subtitle = "1$ = ${PosFormatters.intCount(state.exchangeRate.toInt())} ل.س",
        listState = listState,
        bottomPadding = bottomPadding,
        backgroundColor = Color.Transparent,
        verticalArrangement = Arrangement.spacedBy(14.dp),
        actions = {
            if (state.cart.isNotEmpty()) {
                GlasmioIconButton(onClick = { showClearConfirm = true }) {
                    SfIcon(
                        systemName = "trash",
                        contentDescription = "إفراغ السلة",
                        tint = semantic.danger,
                        size = 17.dp,
                    )
                }
            }
        },
        modifier = modifier.fillMaxSize(),
    ) {
        // Native Glasmio USD / SYP Segmented Control inside GlassSurface
        item {
            GlassSurface(
                modifier = Modifier.fillMaxWidth(),
                shape = ContinuousRoundedRectangle(22.dp),
                emphasis = GlassEmphasis.Regular,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    GlasmioSegmentedControl(
                        items = listOf(
                            "USD" to "دولار (USD)",
                            "SYP" to "ليرة سورية (SYP)",
                        ),
                        selected = state.invoiceCurrency,
                        onSelected = { state.invoiceCurrency = it },
                        modifier = Modifier.fillMaxWidth(),
                        height = 36.dp,
                    )

                    if (state.cart.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showCheckoutSheet = true },
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                GlassStatusPill(
                                    text = "${state.cartItemsCount} قطعة في السلة",
                                    tint = semantic.accent,
                                    background = semantic.accentSoft,
                                    systemName = "cart.fill",
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = subtotalDisplay,
                                    style = semantic.tabularStyle.copy(
                                        fontSize = 22.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.content,
                                    ),
                                )
                                Text(
                                    text = "المعادل: $altDisplay",
                                    style = semantic.tabularStyle.copy(
                                        fontSize = 12.sp,
                                        color = colors.secondaryContent,
                                    ),
                                )
                            }
                            GlasmioButton(
                                onClick = { showCheckoutSheet = true },
                                size = GlasmioButtonSize.Medium,
                                emphasis = GlassEmphasis.Prominent,
                            ) {
                                Text("إتمام البيع")
                                Spacer(Modifier.width(4.dp))
                                SfIcon("checkmark.circle.fill", null, tint = colors.content, size = 16.dp)
                            }
                        }
                    }
                }
            }
        }

        // Quick Search Bar
        item {
            GlasmioSearchBar(
                query = query,
                onQueryChange = { query = it },
                active = searchActive,
                onActiveChange = { searchActive = it },
                onClose = {
                    query = TextFieldValue()
                    searchActive = false
                },
                placeholder = "ابحث لإضافة منتج إلى السلة...",
                closeContentDescription = "إغلاق البحث",
            )
        }

        // Active Cart Lines
        if (state.cart.isNotEmpty()) {
            item {
                Column {
                    GlasmioCardTitle("محتويات السلة (${state.cart.size})")
                    GlasmioGroupedList {
                        state.cart.forEachIndexed { idx, line ->
                            GlasmioListRow(
                                title = line.product.name,
                                subtitle = PosFormatters.currency(line.lineTotalUsd, state.invoiceCurrency, state.exchangeRate),
                                showTopSeparator = idx > 0,
                                adjustment = {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = "سعر القطعة: ${PosFormatters.currency(line.unitPriceUsd, state.invoiceCurrency, state.exchangeRate)}",
                                            style = semantic.tabularStyle.copy(fontSize = 12.sp, color = colors.secondaryContent),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f),
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        GlasmioStepper(
                                            value = line.quantity,
                                            onValueChange = { state.updateCartQuantity(line.product.id, it) },
                                            range = 0..max(1, line.product.quantity),
                                            decreaseContentDescription = "إنقاص",
                                            increaseContentDescription = "زيادة",
                                        )
                                    }
                                },
                            )
                        }
                    }
                }
            }
        }

        // Quick Add Product Catalog
        item {
            Column {
                GlasmioCardTitle("إضافة سريعة من المخزون")
                if (filteredProducts.isEmpty()) {
                    GlasmioContentUnavailableView(
                        GlasmioContentUnavailableConfiguration.search(
                            text = "لا توجد منتجات متوفرة",
                            secondaryText = "جرّب البحث باسم منتج آخر.",
                        ),
                        modifier = Modifier.padding(vertical = 32.dp),
                    )
                } else {
                    GlasmioGroupedList {
                        filteredProducts.forEachIndexed { idx, p ->
                            val inCartQty = state.cart.firstOrNull { it.product.id == p.id }?.quantity ?: 0
                            GlasmioListRow(
                                title = p.name,
                                subtitle = "المتوفر: ${p.quantity}  •  ${PosFormatters.currency(p.salePrice, state.invoiceCurrency, state.exchangeRate)}",
                                leading = {
                                    GlassIconBadge(
                                        systemName = PosFormatters.categorySymbol(p.categoryName),
                                        tint = if (inCartQty > 0) semantic.accent else colors.secondaryContent,
                                        background = if (inCartQty > 0) semantic.accentSoft else if (semantic.isDark) Color.White.copy(alpha = 0.08f) else Color(0x14747480),
                                        sizeDp = 36,
                                    )
                                },
                                trailing = {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        if (inCartQty > 0) {
                                            GlassStatusPill(
                                                text = "×$inCartQty",
                                                tint = semantic.accent,
                                                background = semantic.accentSoft,
                                            )
                                        }
                                        SfIcon(
                                            systemName = "plus.circle.fill",
                                            contentDescription = "إضافة",
                                            tint = semantic.accent,
                                            size = 24.dp,
                                        )
                                    }
                                },
                                showTopSeparator = idx > 0,
                                showDisclosure = false,
                                onClick = { state.addToCart(p) },
                            )
                        }
                    }
                }
            }
        }
    }

    CheckoutSheet(
        visible = showCheckoutSheet,
        state = state,
        onDismiss = { showCheckoutSheet = false },
        onCompleted = { receipt ->
            showCheckoutSheet = false
            completedReceipt = receipt
        },
    )

    GlasmioAlertDialog(
        visible = showClearConfirm,
        onDismissRequest = { showClearConfirm = false },
        title = "إفراغ السلة؟",
        message = "سيتم حذف جميع المنتجات المضافة حالياً من الفاتورة.",
        buttons = listOf(
            GlasmioAlertButtonSpec("إلغاء", { showClearConfirm = false }, role = GlasmioAlertButtonRole.Cancel),
            GlasmioAlertButtonSpec(
                label = "إفراغ",
                onClick = {
                    state.clearCart()
                    showClearConfirm = false
                },
                role = GlasmioAlertButtonRole.Destructive,
            ),
        ),
    )

    completedReceipt?.let { rec ->
        val totalText = if (rec.currency.equals("SYP", true) && rec.originalSypTotal != null) {
            PosFormatters.syp(rec.originalSypTotal)
        } else {
            PosFormatters.currency(rec.totalAmount, rec.currency, rec.exchangeRateAtSale ?: state.exchangeRate)
        }
        GlasmioAlertDialog(
            visible = true,
            onDismissRequest = { completedReceipt = null },
            title = "تم حفظ الفاتورة بنجاح",
            message = "رقم الفاتورة: ${rec.invoiceNumber}\nالإجمالي: $totalText\nالعميل: ${rec.customerName ?: "زبون نقدي"}",
            buttons = listOf(
                GlasmioAlertButtonSpec("موافق", { completedReceipt = null }),
            ),
        )
    }
}

@Composable
private fun CheckoutSheet(
    visible: Boolean,
    state: PosAppState,
    onDismiss: () -> Unit,
    onCompleted: (SaleRecord) -> Unit,
) {
    val colors = GlasmioTheme.colors
    val semantic = LocalPosSemanticColors.current
    val scope = rememberCoroutineScope()

    var discountText by remember(visible) { mutableStateOf("") }
    var customerName by remember(visible) { mutableStateOf("") }
    var customerPhone by remember(visible) { mutableStateOf("") }

    val isSyp = state.invoiceCurrency.equals("SYP", true)
    val subtotalInCurrency = if (isSyp) state.cartSubtotalUsd * state.exchangeRate else state.cartSubtotalUsd
    val discountVal = discountText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    val finalInCurrency = max(0.0, subtotalInCurrency - discountVal)
    val finalUsd = if (isSyp && state.exchangeRate > 0) finalInCurrency / state.exchangeRate else finalInCurrency

    GlasmioBottomSheet(
        visible = visible,
        onDismissRequest = onDismiss,
        skipPartiallyExpanded = false,
        topBar = { GlasmioSheetTopToolbar(title = "مراجعة وإتمام الفاتورة") },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            GlasmioGroupedList {
                state.cart.forEachIndexed { idx, line ->
                    val lineVal = if (isSyp) line.lineTotalUsd * state.exchangeRate else line.lineTotalUsd
                    GlasmioListRow(
                        title = line.product.name,
                        subtitle = "${line.quantity} × ${if (isSyp) PosFormatters.syp(line.unitPriceUsd * state.exchangeRate) else PosFormatters.usd(line.unitPriceUsd)}",
                        detail = if (isSyp) PosFormatters.syp(lineVal) else PosFormatters.usd(lineVal),
                        showTopSeparator = idx > 0,
                        showDisclosure = false,
                    )
                }
            }

            GlasmioTextField(
                value = discountText,
                onValueChange = { discountText = it },
                placeholder = if (isSyp) "الخصم (بالليرة السورية)" else "الخصم (بالدولار USD)",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            )
            GlasmioTextField(
                value = customerName,
                onValueChange = { customerName = it },
                placeholder = "اسم العميل (اختياري)",
            )
            GlasmioTextField(
                value = customerPhone,
                onValueChange = { customerPhone = it },
                placeholder = "رقم الهاتف (اختياري)",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            )

            GlassSurface(
                modifier = Modifier.fillMaxWidth(),
                shape = ContinuousRoundedRectangle(22.dp),
                emphasis = GlassEmphasis.Regular,
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    SummaryMetricRow(
                        label = "المجموع الفرعي",
                        value = if (isSyp) PosFormatters.syp(subtotalInCurrency) else PosFormatters.usd(subtotalInCurrency),
                    )
                    if (discountVal > 0) {
                        SummaryMetricRow(
                            label = "الخصم",
                            value = "- ${if (isSyp) PosFormatters.syp(discountVal) else PosFormatters.usd(discountVal)}",
                            valueColor = semantic.warning,
                        )
                    }
                    SummaryMetricRow(
                        label = "الصافي المستحق",
                        value = if (isSyp) PosFormatters.syp(finalInCurrency) else PosFormatters.usd(finalInCurrency),
                        valueColor = semantic.accent,
                        bold = true,
                    )
                    SummaryMetricRow(
                        label = "المعادل",
                        value = if (isSyp) PosFormatters.usd(finalUsd) else PosFormatters.syp(finalUsd * state.exchangeRate),
                        valueColor = colors.secondaryContent,
                    )
                }
            }

            GlasmioButton(
                onClick = {
                    scope.launch {
                        val rec = state.completeSale(discountVal, customerName, customerPhone)
                        if (rec != null) onCompleted(rec)
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                size = GlasmioButtonSize.Large,
                emphasis = GlassEmphasis.Prominent,
                enabled = state.cart.isNotEmpty() && !state.isSubmitting,
            ) {
                SfIcon("checkmark.seal.fill", null, tint = colors.content, size = 18.dp)
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (state.isSubmitting) "جارٍ حفظ الفاتورة..." else "تأكيد وإصدار الفاتورة",
                    style = GlasmioTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                )
            }
            Spacer(Modifier.height(22.dp))
        }
    }
}
