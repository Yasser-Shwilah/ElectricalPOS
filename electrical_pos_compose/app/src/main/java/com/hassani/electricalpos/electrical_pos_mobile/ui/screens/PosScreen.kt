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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hassani.electricalpos.electrical_pos_mobile.core.MoneyMath
import com.hassani.electricalpos.electrical_pos_mobile.core.PosFormatters
import com.hassani.electricalpos.electrical_pos_mobile.data.PosAppState
import com.hassani.electricalpos.electrical_pos_mobile.data.SaleRecord
import com.hassani.electricalpos.electrical_pos_mobile.theme.LocalPosSemanticColors
import com.hassani.electricalpos.electrical_pos_mobile.ui.components.GlassIconBadge
import com.hassani.electricalpos.electrical_pos_mobile.ui.components.GlassStatusPill
import com.hassani.electricalpos.electrical_pos_mobile.ui.components.PosFrostedCard
import com.hassani.electricalpos.electrical_pos_mobile.ui.components.PosGlassInputField
import com.hassani.electricalpos.electrical_pos_mobile.ui.components.PosGlassSearchBar
import com.hassani.electricalpos.electrical_pos_mobile.ui.components.PosLazyGroupedCardItem
import com.hassani.electricalpos.electrical_pos_mobile.ui.components.PosPinnedGlassListPage
import com.hassani.electricalpos.electrical_pos_mobile.ui.components.SummaryMetricRow
import io.github.neoruaa.glasmio.core.GlasmioTheme
import io.github.neoruaa.glasmio.glass.GlassEmphasis
import io.github.neoruaa.glasmio.glass.GlasmioToolbarActionStyle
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
import io.github.neoruaa.glasmio.ui.GlasmioIconButton
import io.github.neoruaa.glasmio.ui.GlasmioListRow
import io.github.neoruaa.glasmio.ui.GlasmioMenu
import io.github.neoruaa.glasmio.ui.GlasmioMenuItem
import io.github.neoruaa.glasmio.ui.GlasmioMenuSeparator
import io.github.neoruaa.glasmio.ui.GlasmioSegmentedControl
import io.github.neoruaa.glasmio.ui.GlasmioSheetCardList
import io.github.neoruaa.glasmio.ui.GlasmioSheetTopToolbar
import io.github.neoruaa.glasmio.ui.GlasmioStepper
import io.github.neoruaa.glasmio.ui.LocalGlasmioSheetContentPadding
import kotlinx.coroutines.launch
import kotlin.math.max

@Composable
fun PosScreen(
    state: PosAppState,
    listState: LazyListState,
    bottomPadding: Dp,
    onSaleCompleted: (SaleRecord) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = GlasmioTheme.colors
    val semantic = LocalPosSemanticColors.current

    var query by remember { mutableStateOf(TextFieldValue()) }
    var showCheckoutSheet by remember { mutableStateOf(false) }
    var showClearConfirm by remember { mutableStateOf(false) }
    var menuExpanded by remember { mutableStateOf(false) }

    val isSyp = state.invoiceCurrency.equals("SYP", ignoreCase = true)
    val subtotalUsd = state.cartSubtotalUsd
    val subtotalDisplay = if (isSyp) PosFormatters.syp(subtotalUsd * state.exchangeRate) else PosFormatters.usd(subtotalUsd)
    val altDisplay = if (isSyp) PosFormatters.usd(subtotalUsd) else PosFormatters.syp(subtotalUsd * state.exchangeRate)
    val cartQtyMap by remember {
        derivedStateOf { state.cart.associate { it.product.id to it.quantity } }
    }

    val filteredProducts = remember(state.productsRevision, state.products.size, query.text) {
        val q = query.text.trim().lowercase()
        state.products.filter { p ->
            p.quantity > 0 && (
                q.isEmpty() ||
                    p.name.lowercase().contains(q) ||
                    (p.modelNumber?.lowercase()?.contains(q) == true)
                )
        }
    }

    PosPinnedGlassListPage(
        title = "نقطة البيع",
        subtitle = PosFormatters.exchangeRateLabel(state.exchangeRate),
        listState = listState,
        bottomPadding = bottomPadding,
        actionsStyle = GlasmioToolbarActionStyle.Separated,
        verticalArrangement = Arrangement.spacedBy(0.dp),
        actions = {
            GlasmioMenu(
                expanded = menuExpanded,
                onExpandedChange = {
                    if (it && !menuExpanded) state.haptics.tap()
                    menuExpanded = it
                },
                itemCount = if (state.cart.isNotEmpty()) 4 else 2,
                separatorCount = if (state.cart.isNotEmpty()) 1 else 0,
                reserveCheckmarkSpace = true,
                anchor = { open ->
                    GlasmioIconButton(onClick = open) {
                        SfIcon(
                            systemName = "ellipsis",
                            contentDescription = "خيارات نقطة البيع",
                            tint = colors.content,
                            size = 18.dp,
                        )
                    }
                },
            ) { backdrop, close ->
                GlasmioMenuItem(
                    title = "دولار أمريكي (USD)",
                    onClick = { state.haptics.selection(); state.invoiceCurrency = "USD"; close() },
                    checked = !isSyp,
                    systemName = "dollarsign.circle",
                    backdrop = backdrop,
                )
                GlasmioMenuItem(
                    title = "ليرة سورية (SYP)",
                    onClick = { state.haptics.selection(); state.invoiceCurrency = "SYP"; close() },
                    checked = isSyp,
                    systemName = "banknote",
                    backdrop = backdrop,
                )
                if (state.cart.isNotEmpty()) {
                    GlasmioMenuSeparator()
                    GlasmioMenuItem(
                        title = "إتمام الفاتورة",
                        onClick = { state.haptics.sheetOpen(); showCheckoutSheet = true; close() },
                        systemName = "checkmark.circle",
                        backdrop = backdrop,
                    )
                    GlasmioMenuItem(
                        title = "إفراغ السلة",
                        onClick = { state.haptics.warning(); showClearConfirm = true; close() },
                        systemName = "trash",
                        destructive = true,
                        backdrop = backdrop,
                    )
                }
            }
        },
        modifier = modifier.fillMaxSize(),
    ) {
        // Native Glasmio USD / SYP Segmented Control inside fast PosFrostedCard
        item(key = "currency_header") {
            PosFrostedCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 14.dp),
                cornerRadius = 24.dp,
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
                        onSelected = {
                            if (it != state.invoiceCurrency) {
                                state.haptics.selection()
                                state.invoiceCurrency = it
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        height = 36.dp,
                    )

                    if (state.cart.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    state.haptics.sheetOpen()
                                    showCheckoutSheet = true
                                }
                                .padding(top = 2.dp),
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
                                        fontSize = 23.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.content,
                                        lineHeight = 30.sp,
                                    ),
                                    maxLines = 1,
                                )
                                Text(
                                    text = "المعادل: $altDisplay",
                                    style = semantic.tabularStyle.copy(
                                        fontSize = 12.sp,
                                        color = colors.secondaryContent,
                                        lineHeight = 18.sp,
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Spacer(Modifier.width(10.dp))
                            GlasmioButton(
                                onClick = {
                                    state.haptics.sheetOpen()
                                    showCheckoutSheet = true
                                },
                                size = GlasmioButtonSize.Medium,
                                emphasis = GlassEmphasis.Regular,
                            ) {
                                Text("إتمام البيع", maxLines = 1, softWrap = false, color = semantic.accent)
                                Spacer(Modifier.width(5.dp))
                                SfIcon("checkmark.circle.fill", null, tint = semantic.accent, size = 16.dp)
                            }
                        }
                    }
                }
            }
        }

        item(key = "pos_search") {
            PosGlassSearchBar(
                query = query,
                onQueryChange = { query = it },
                placeholder = "ابحث لإضافة منتج إلى السلة...",
                onFocusTick = { state.haptics.focus() },
                onClearClick = { state.haptics.tap() },
                modifier = Modifier.padding(bottom = 14.dp),
            )
        }

        if (state.cart.isNotEmpty()) {
            item(key = "cart_title") {
                GlasmioCardTitle("محتويات السلة (${state.cart.size})", Modifier.padding(bottom = 2.dp))
            }
            item(key = "cart_group") {
                GlasmioGroupedList(modifier = Modifier.padding(bottom = 14.dp)) {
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

        item(key = "catalog_title") {
            GlasmioCardTitle("إضافة سريعة من المخزون", Modifier.padding(bottom = 2.dp))
        }

        if (filteredProducts.isEmpty()) {
            item(key = "empty_pos") {
                GlasmioContentUnavailableView(
                    GlasmioContentUnavailableConfiguration.search(
                        text = "لا توجد منتجات متوفرة",
                        secondaryText = "جرّب البحث باسم منتج آخر.",
                    ),
                    modifier = Modifier.padding(vertical = 32.dp),
                )
            }
        } else {
            val activeCurrency = state.invoiceCurrency
            val activeRate = state.exchangeRate
            itemsIndexed(
                items = filteredProducts,
                key = { _, p -> "pos_${p.id}" },
                contentType = { _, _ -> "pos_product_row" },
            ) { idx, p ->
                val inCartQty = cartQtyMap[p.id] ?: 0
                val categoryIcon = remember(p.categoryName) { PosFormatters.categorySymbol(p.categoryName) }
                val rowSubtitle = remember(p.quantity, p.salePrice, activeCurrency, activeRate) {
                    "المتوفر: ${PosFormatters.intCount(p.quantity)} • ${PosFormatters.currency(p.salePrice, activeCurrency, activeRate)}"
                }
                val qtyBadge = remember(inCartQty) { PosFormatters.ltr("×$inCartQty") }
                PosLazyGroupedCardItem(
                    isFirst = idx == 0,
                    isLast = idx == filteredProducts.lastIndex,
                    onClick = { state.addToCart(p) },
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        GlassIconBadge(
                            systemName = categoryIcon,
                            tint = if (inCartQty > 0) semantic.accent else colors.secondaryContent,
                            background = if (inCartQty > 0) semantic.accentSoft else if (semantic.isDark) Color.White.copy(alpha = 0.08f) else Color(0x14747480),
                            sizeDp = 38,
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = p.name,
                                style = GlasmioTheme.typography.titleSmall.copy(
                                    color = colors.content,
                                    fontWeight = FontWeight.SemiBold,
                                    lineHeight = 20.sp,
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = rowSubtitle,
                                style = semantic.tabularStyle.copy(
                                    fontSize = 12.sp,
                                    color = colors.secondaryContent,
                                    lineHeight = 17.sp,
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            if (inCartQty > 0) {
                                GlassStatusPill(
                                    text = qtyBadge,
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
            onSaleCompleted(receipt)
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
    val listState = rememberLazyListState()

    var discountText by remember(visible) { mutableStateOf("") }
    var customerName by remember(visible) { mutableStateOf("") }
    var customerPhone by remember(visible) { mutableStateOf("") }

    val isSyp = state.invoiceCurrency.equals("SYP", true)
    val subtotalInCurrency = if (isSyp) {
        MoneyMath.roundSypWhole(MoneyMath.usdToSyp(state.cartSubtotalUsd, state.exchangeRate))
    } else {
        MoneyMath.roundUsd(state.cartSubtotalUsd)
    }
    val hasPerItemDiscounts = state.cartHasPerItemDiscounts
    val effectiveDiscountDisplay = if (hasPerItemDiscounts) {
        val rawSum = state.cart.sumOf {
            MoneyMath.lineDiscountDisplay(
                discountInCurrency = it.discountInCurrency,
                currency = state.invoiceCurrency,
                exchangeRate = state.exchangeRate,
                lineTotalUsd = it.lineTotalUsd,
            )
        }
        if (isSyp) MoneyMath.roundSypWhole(rawSum) else MoneyMath.roundUsd(rawSum)
    } else {
        val parsed = MoneyMath.parseLocalizedDouble(discountText)?.coerceAtLeast(0.0) ?: 0.0
        val clamped = parsed.coerceAtMost(subtotalInCurrency)
        if (isSyp) MoneyMath.roundSypWhole(clamped) else MoneyMath.roundUsd(clamped)
    }
    val finalInCurrency = if (isSyp) {
        max(0.0, MoneyMath.roundSypWhole(subtotalInCurrency - effectiveDiscountDisplay))
    } else {
        MoneyMath.lineNetUsd(subtotalInCurrency, effectiveDiscountDisplay)
    }
    val finalUsd = if (isSyp) MoneyMath.sypToUsd(finalInCurrency, state.exchangeRate) else finalInCurrency

    GlasmioBottomSheet(
        visible = visible,
        onDismissRequest = {
            state.haptics.sheetDismiss()
            onDismiss()
        },
        skipPartiallyExpanded = true,
        topBar = { GlasmioSheetTopToolbar(title = "مراجعة وإتمام الفاتورة") },
        topBarBlurProgress = rememberGlasmioHeaderScrollEdge(listState),
    ) {
        val safePadding = LocalGlasmioSheetContentPadding.current
        GlasmioSheetCardList(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            state = listState,
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = safePadding.calculateTopPadding() + 18.dp,
                bottom = safePadding.calculateBottomPadding() + 24.dp,
            ),
        ) {
            item(key = "checkout_items") {
                PosFrostedCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 24.dp) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = "الأصناف والخصم على كل صنف",
                            style = GlasmioTheme.typography.labelLarge.copy(
                                color = colors.content,
                                fontWeight = FontWeight.Bold,
                            ),
                        )
                        state.cart.forEachIndexed { idx, line ->
                            val unitText = if (isSyp) {
                                PosFormatters.syp(MoneyMath.usdToSyp(line.unitPriceUsd, state.exchangeRate))
                            } else {
                                PosFormatters.usd(line.unitPriceUsd)
                            }
                            val lineNetDisplay = MoneyMath.lineNetDisplay(
                                lineTotalUsd = line.lineTotalUsd,
                                discountInCurrency = line.discountInCurrency,
                                currency = state.invoiceCurrency,
                                exchangeRate = state.exchangeRate,
                            )
                            val netText = if (isSyp) PosFormatters.syp(lineNetDisplay) else PosFormatters.usd(lineNetDisplay)
                            var itemDiscText by remember(visible, line.product.id, state.invoiceCurrency) {
                                mutableStateOf(MoneyMath.formatEditableAmount(line.discountInCurrency, isSyp))
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                if (idx > 0) {
                                    androidx.compose.foundation.layout.Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(0.7.dp)
                                            .padding(vertical = 2.dp),
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = line.product.name,
                                            style = GlasmioTheme.typography.titleSmall.copy(
                                                color = colors.content,
                                                fontWeight = FontWeight.SemiBold,
                                            ),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = PosFormatters.qtyTimesPrice(line.quantity, unitText),
                                            style = semantic.tabularStyle.copy(
                                                fontSize = 11.5.sp,
                                                color = colors.secondaryContent,
                                            ),
                                        )
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = netText,
                                        style = semantic.tabularStyle.copy(
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = semantic.accent,
                                        ),
                                    )
                                }
                                PosGlassInputField(
                                    value = itemDiscText,
                                    onValueChange = { raw ->
                                        itemDiscText = raw
                                        val parsed = MoneyMath.parseLocalizedDouble(raw)?.coerceAtLeast(0.0) ?: 0.0
                                        state.updateCartItemDiscount(line.product.id, parsed)
                                    },
                                    placeholder = if (isSyp) "خصم الصنف (ل.س) — اختياري" else "خصم الصنف (USD) — اختياري",
                                    leadingSystemName = "tag.fill",
                                    isLtr = true,
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Decimal,
                                        imeAction = ImeAction.Next,
                                    ),
                                    onFocusTick = { state.haptics.focus() },
                                    onClearClick = {
                                        state.haptics.tap()
                                        itemDiscText = ""
                                        state.updateCartItemDiscount(line.product.id, 0.0)
                                    },
                                )
                            }
                        }
                    }
                }
            }

            item(key = "checkout_inputs") {
                PosFrostedCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 24.dp) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        if (!hasPerItemDiscounts) {
                            PosGlassInputField(
                                value = discountText,
                                onValueChange = { discountText = it },
                                placeholder = "0",
                                label = if (isSyp) "خصم إجمالي على الفاتورة (ل.س)" else "خصم إجمالي على الفاتورة (USD)",
                                leadingSystemName = "percent",
                                isLtr = true,
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Decimal,
                                    imeAction = ImeAction.Next,
                                ),
                                onFocusTick = { state.haptics.focus() },
                                onClearClick = { state.haptics.tap() },
                            )
                        } else {
                            GlassStatusPill(
                                text = "الخصم الإجمالي محسوب تلقائياً من خصومات الأصناف",
                                tint = semantic.accent,
                                background = semantic.accentSoft,
                                systemName = "tag.fill",
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                        PosGlassInputField(
                            value = customerName,
                            onValueChange = { customerName = it },
                            placeholder = "زبون نقدي",
                            label = "اسم العميل (اختياري)",
                            leadingSystemName = "person.fill",
                            isLtr = false,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                            onFocusTick = { state.haptics.focus() },
                            onClearClick = { state.haptics.tap() },
                        )
                        PosGlassInputField(
                            value = customerPhone,
                            onValueChange = { customerPhone = it },
                            placeholder = "09xxxxxxxx",
                            label = "رقم الهاتف (اختياري)",
                            leadingSystemName = "phone.fill",
                            isLtr = true,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Phone,
                                imeAction = ImeAction.Done,
                            ),
                            onFocusTick = { state.haptics.focus() },
                            onClearClick = { state.haptics.tap() },
                        )
                    }
                }
            }

            item(key = "checkout_summary") {
                PosFrostedCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 24.dp) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        SummaryMetricRow(
                            label = "المجموع الفرعي",
                            value = if (isSyp) PosFormatters.syp(subtotalInCurrency) else PosFormatters.usd(subtotalInCurrency),
                        )
                        if (effectiveDiscountDisplay > 0) {
                            SummaryMetricRow(
                                label = if (hasPerItemDiscounts) "إجمالي خصومات الأصناف" else "الخصم",
                                value = PosFormatters.negativeCurrency(effectiveDiscountDisplay, isSyp),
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
                            value = if (isSyp) PosFormatters.usd(finalUsd) else PosFormatters.syp(MoneyMath.usdToSyp(finalUsd, state.exchangeRate)),
                            valueColor = colors.secondaryContent,
                        )
                    }
                }
            }

            item(key = "checkout_submit") {
                GlasmioButton(
                    onClick = {
                        state.haptics.tap()
                        scope.launch {
                            val rec = state.completeSale(effectiveDiscountDisplay, customerName, customerPhone)
                            if (rec != null) onCompleted(rec)
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    size = GlasmioButtonSize.Large,
                    emphasis = GlassEmphasis.Regular,
                    enabled = state.cart.isNotEmpty() && !state.isSubmitting,
                ) {
                    SfIcon("checkmark.seal.fill", null, tint = semantic.accent, size = 18.dp)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (state.isSubmitting) "جارٍ حفظ الفاتورة..." else "تأكيد وإصدار الفاتورة",
                        style = GlasmioTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.Bold,
                            color = semantic.accent,
                        ),
                    )
                }
            }
        }
    }
}
