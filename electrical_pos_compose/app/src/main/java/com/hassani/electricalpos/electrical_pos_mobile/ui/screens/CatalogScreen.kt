package com.hassani.electricalpos.electrical_pos_mobile.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hassani.electricalpos.electrical_pos_mobile.core.PosFormatters
import com.hassani.electricalpos.electrical_pos_mobile.data.PosAppState
import com.hassani.electricalpos.electrical_pos_mobile.data.ProductModel
import com.hassani.electricalpos.electrical_pos_mobile.theme.LocalPosSemanticColors
import com.hassani.electricalpos.electrical_pos_mobile.ui.components.GlassCategoryChip
import com.hassani.electricalpos.electrical_pos_mobile.ui.components.GlassIconBadge
import com.hassani.electricalpos.electrical_pos_mobile.ui.components.GlassStatusPill
import com.hassani.electricalpos.electrical_pos_mobile.ui.components.PosLazyGroupedCardItem
import com.hassani.electricalpos.electrical_pos_mobile.ui.components.PosPinnedGlassListPage
import com.hassani.electricalpos.electrical_pos_mobile.ui.components.WateryCircleIconButton
import io.github.neoruaa.glasmio.core.GlasmioTheme
import io.github.neoruaa.glasmio.glass.GlassEmphasis
import io.github.neoruaa.glasmio.glass.GlasmioToolbarActionStyle
import io.github.neoruaa.glasmio.icons.SfIcon
import io.github.neoruaa.glasmio.scaffold.GlasmioContentUnavailableConfiguration
import io.github.neoruaa.glasmio.scaffold.GlasmioContentUnavailableView
import io.github.neoruaa.glasmio.ui.GlasmioBottomSheet
import io.github.neoruaa.glasmio.ui.GlasmioButton
import io.github.neoruaa.glasmio.ui.GlasmioButtonSize
import io.github.neoruaa.glasmio.ui.GlasmioGroupedList
import io.github.neoruaa.glasmio.ui.GlasmioIconButton
import io.github.neoruaa.glasmio.ui.GlasmioListRow
import io.github.neoruaa.glasmio.ui.GlasmioMenu
import io.github.neoruaa.glasmio.ui.GlasmioMenuItem
import io.github.neoruaa.glasmio.ui.GlasmioMenuSeparator
import io.github.neoruaa.glasmio.ui.GlasmioSearchBar
import io.github.neoruaa.glasmio.ui.GlasmioSheetTopToolbar
import io.github.neoruaa.glasmio.ui.GlasmioStepper
import io.github.neoruaa.glasmio.ui.LocalGlasmioSheetContentPadding
import kotlinx.coroutines.launch

@Composable
fun CatalogScreen(
    state: PosAppState,
    listState: LazyListState,
    bottomPadding: Dp,
    initialSearchActive: Boolean = false,
    onSearchConsumed: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val colors = GlasmioTheme.colors
    val semantic = LocalPosSemanticColors.current

    var query by remember { mutableStateOf(TextFieldValue()) }
    var searchActive by remember { mutableStateOf(false) }
    var selectedCategoryId by remember { mutableIntStateOf(0) }
    var stockFilter by remember { mutableIntStateOf(0) }
    var sortOrder by remember { mutableIntStateOf(0) } // 0=Default, 1=Price desc, 2=Qty asc, 3=Name
    var menuExpanded by remember { mutableStateOf(false) }
    var auditProduct by remember { mutableStateOf<ProductModel?>(null) }
    var showProductForm by remember { mutableStateOf(false) }
    var editingProduct by remember { mutableStateOf<ProductModel?>(null) }
    var showCategoriesSheet by remember { mutableStateOf(false) }
    var showMovementsSheet by remember { mutableStateOf(false) }
    var movementsFilterProduct by remember { mutableStateOf<ProductModel?>(null) }

    if (initialSearchActive && !searchActive) {
        searchActive = true
        onSearchConsumed()
    }

    val filtered = remember(state.productsRevision, state.products.size, query.text, selectedCategoryId, stockFilter, sortOrder) {
        val q = query.text.trim().lowercase()
        val list = state.products.filter { p ->
            val catOk = selectedCategoryId == 0 || p.categoryId == selectedCategoryId
            val stockOk = when (stockFilter) {
                1 -> p.isLowStock
                2 -> p.isOutOfStock
                else -> true
            }
            val queryOk = q.isEmpty() ||
                p.name.lowercase().contains(q) ||
                (p.modelNumber?.lowercase()?.contains(q) == true) ||
                p.categoryName.lowercase().contains(q)
            catOk && stockOk && queryOk
        }
        when (sortOrder) {
            1 -> list.sortedByDescending { it.salePrice }
            2 -> list.sortedBy { it.quantity }
            3 -> list.sortedBy { it.name }
            else -> list
        }
    }

    val lowStockCount by remember { derivedStateOf { state.lowStockProductsCount } }

    PosPinnedGlassListPage(
        title = "المنتجات والمخزون",
        subtitle = "${filtered.size} صنف • $lowStockCount تنبيه مخزون",
        listState = listState,
        bottomPadding = bottomPadding,
        actionsStyle = GlasmioToolbarActionStyle.Separated,
        verticalArrangement = Arrangement.spacedBy(0.dp),
        actions = {
            if (state.isAdmin) {
                GlasmioIconButton(onClick = {
                    editingProduct = null
                    showProductForm = true
                }) {
                    SfIcon(
                        systemName = "plus",
                        contentDescription = "إضافة منتج جديد",
                        tint = colors.content,
                        size = 18.dp,
                    )
                }
                Spacer(Modifier.width(8.dp))
            }
            GlasmioMenu(
                expanded = menuExpanded,
                onExpandedChange = { menuExpanded = it },
                itemCount = 8,
                separatorCount = 2,
                reserveCheckmarkSpace = true,
                anchor = { open ->
                    GlasmioIconButton(onClick = open) {
                        SfIcon(
                            systemName = "ellipsis",
                            contentDescription = "تصفية وترتيب",
                            tint = colors.content,
                            size = 18.dp,
                        )
                    }
                },
            ) { backdrop, close ->
                GlasmioMenuItem("كل الحالات", { stockFilter = 0; close() }, checked = stockFilter == 0, systemName = "square.grid.2x2", backdrop = backdrop)
                GlasmioMenuItem("مخزون منخفض", { stockFilter = 1; close() }, checked = stockFilter == 1, systemName = "exclamationmark.triangle", backdrop = backdrop)
                GlasmioMenuItem("نافد فقط", { stockFilter = 2; close() }, checked = stockFilter == 2, systemName = "xmark.circle", backdrop = backdrop)
                GlasmioMenuSeparator()
                GlasmioMenuItem("ترتيب: الأعلى سعراً", { sortOrder = 1; close() }, checked = sortOrder == 1, systemName = "arrow.up.circle", backdrop = backdrop)
                GlasmioMenuItem("ترتيب: الأقل كمية", { sortOrder = 2; close() }, checked = sortOrder == 2, systemName = "arrow.down.circle", backdrop = backdrop)
                GlasmioMenuItem("ترتيب: الاسم", { sortOrder = 3; close() }, checked = sortOrder == 3, systemName = "textformat", backdrop = backdrop)
                GlasmioMenuSeparator()
                GlasmioMenuItem("إدارة التصنيفات", { showCategoriesSheet = true; close() }, systemName = "folder.fill", backdrop = backdrop)
                GlasmioMenuItem("سجل حركات المخزون", { movementsFilterProduct = null; showMovementsSheet = true; close() }, systemName = "clock.arrow.circlepath", backdrop = backdrop)
            }
        },
        modifier = modifier.fillMaxSize(),
    ) {
        item(key = "search_bar") {
            GlasmioSearchBar(
                query = query,
                onQueryChange = { query = it },
                active = searchActive,
                onActiveChange = { searchActive = it },
                onClose = {
                    query = TextFieldValue()
                    searchActive = false
                },
                placeholder = "ابحث بالاسم أو رقم الموديل...",
                closeContentDescription = "إغلاق البحث",
                modifier = Modifier.padding(bottom = 12.dp),
            )
        }

        item(key = "cat_chips") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(bottom = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                GlassCategoryChip(
                    label = "الكل",
                    selected = selectedCategoryId == 0,
                    onClick = { selectedCategoryId = 0 },
                )
                state.categories.forEach { cat ->
                    GlassCategoryChip(
                        label = cat.name,
                        selected = selectedCategoryId == cat.id,
                        onClick = { selectedCategoryId = cat.id },
                    )
                }
            }
        }

        item(key = "stock_chips") {
            Row(
                modifier = Modifier.padding(bottom = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                GlassCategoryChip(
                    label = "كل الحالات",
                    selected = stockFilter == 0,
                    onClick = { stockFilter = 0 },
                )
                GlassCategoryChip(
                    label = "مخزون منخفض",
                    selected = stockFilter == 1,
                    onClick = { stockFilter = 1 },
                )
                GlassCategoryChip(
                    label = "نافد",
                    selected = stockFilter == 2,
                    onClick = { stockFilter = 2 },
                )
            }
        }

        if (filtered.isEmpty()) {
            item(key = "empty") {
                GlasmioContentUnavailableView(
                    GlasmioContentUnavailableConfiguration.search(
                        text = "لا توجد منتجات مطابقة",
                        secondaryText = "جرّب تغيير البحث أو التصنيف المختار.",
                    ),
                    modifier = Modifier.padding(vertical = 48.dp),
                )
            }
        } else {
            itemsIndexed(
                items = filtered,
                key = { _, p -> p.id },
            ) { idx, product ->
                val statusTint = when {
                    product.isOutOfStock -> semantic.danger
                    product.isLowStock -> semantic.warning
                    else -> semantic.success
                }
                val statusBg = when {
                    product.isOutOfStock -> semantic.dangerSoft
                    product.isLowStock -> semantic.warningSoft
                    else -> semantic.successSoft
                }
                PosLazyGroupedCardItem(
                    isFirst = idx == 0,
                    isLast = idx == filtered.lastIndex,
                    onClick = { auditProduct = product },
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 13.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        GlassIconBadge(
                            systemName = PosFormatters.categorySymbol(product.categoryName),
                            tint = statusTint,
                            background = statusBg,
                            sizeDp = 40,
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = product.name,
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
                                text = listOfNotNull(product.categoryName, product.modelNumber?.let(PosFormatters::ltr)).joinToString(" • "),
                                style = GlasmioTheme.typography.bodySmall.copy(color = colors.secondaryContent, lineHeight = 17.sp),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(Modifier.height(4.dp))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = PosFormatters.usd(product.salePrice),
                                    style = semantic.tabularStyle.copy(
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = semantic.accent,
                                        lineHeight = 19.sp,
                                    ),
                                )
                                Text(
                                    text = PosFormatters.syp(product.salePrice * state.exchangeRate),
                                    style = semantic.tabularStyle.copy(
                                        fontSize = 11.sp,
                                        color = colors.tertiaryContent,
                                        lineHeight = 16.sp,
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        Spacer(Modifier.width(8.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            GlassStatusPill(
                                text = if (product.isOutOfStock) "نافد" else PosFormatters.intCount(product.quantity),
                                tint = statusTint,
                                background = statusBg,
                            )
                            if (product.quantity > 0) {
                                WateryCircleIconButton(
                                    onClick = { state.addToCart(product) },
                                    size = 34.dp,
                                ) {
                                    SfIcon(
                                        systemName = "plus",
                                        contentDescription = "إضافة للسلة",
                                        tint = semantic.accent,
                                        size = 16.dp,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    StockAuditSheet(
        product = auditProduct,
        state = state,
        onDismiss = { auditProduct = null },
        onEditProduct = { p ->
            editingProduct = p
            auditProduct = null
            showProductForm = true
        },
        onShowMovements = { p ->
            movementsFilterProduct = p
            auditProduct = null
            showMovementsSheet = true
        },
    )

    ProductFormSheet(
        visible = showProductForm,
        editingProduct = editingProduct,
        state = state,
        onDismiss = { showProductForm = false },
    )

    CategoriesSheet(
        visible = showCategoriesSheet,
        state = state,
        onDismiss = { showCategoriesSheet = false },
    )

    StockMovementsSheet(
        visible = showMovementsSheet,
        filterProduct = movementsFilterProduct,
        state = state,
        onDismiss = { showMovementsSheet = false },
    )
}

@Composable
private fun StockAuditSheet(
    product: ProductModel?,
    state: PosAppState,
    onDismiss: () -> Unit,
    onEditProduct: (ProductModel) -> Unit,
    onShowMovements: (ProductModel) -> Unit,
) {
    val colors = GlasmioTheme.colors
    val semantic = LocalPosSemanticColors.current
    val scope = rememberCoroutineScope()
    val keyboard = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    var qty by remember(product?.id) { mutableIntStateOf(product?.quantity ?: 0) }
    var saving by remember { mutableStateOf(false) }
    var deleteConfirm by remember { mutableStateOf(false) }

    GlasmioBottomSheet(
        visible = product != null,
        onDismissRequest = onDismiss,
        fitContent = true,
        topBar = { GlasmioSheetTopToolbar(title = "تفاصيل المنتج والجرد") },
    ) {
        val safePadding = LocalGlasmioSheetContentPadding.current
        product?.let { p ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        start = 20.dp,
                        end = 20.dp,
                        top = safePadding.calculateTopPadding() + 10.dp,
                        bottom = safePadding.calculateBottomPadding() + 16.dp,
                    ),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Column {
                    Text(
                        text = p.name,
                        style = GlasmioTheme.typography.titleMedium.copy(
                            color = colors.content,
                            fontWeight = FontWeight.Bold,
                            lineHeight = 24.sp,
                        ),
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "${p.categoryName} • شراء ${PosFormatters.usd(p.purchasePrice)} • بيع ${PosFormatters.usd(p.salePrice)}",
                        style = semantic.tabularStyle.copy(fontSize = 12.5.sp, color = colors.secondaryContent, lineHeight = 19.sp),
                    )
                }

                GlasmioGroupedList {
                    GlasmioListRow(
                        title = "الكمية الفعلية في المستودع",
                        subtitle = "$qty قطعة",
                        showTopSeparator = false,
                        adjustment = {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "المسجّلة حالياً: ${PosFormatters.intCount(p.quantity)}",
                                    style = semantic.tabularStyle.copy(fontSize = 13.sp, color = colors.secondaryContent),
                                )
                                GlasmioStepper(
                                    value = qty,
                                    onValueChange = { qty = it },
                                    range = 0..9999,
                                    decreaseContentDescription = "إنقاص الكمية",
                                    increaseContentDescription = "زيادة الكمية",
                                )
                            }
                        },
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    GlasmioButton(
                        onClick = {
                            state.addToCart(p)
                            onDismiss()
                        },
                        modifier = Modifier.weight(1f),
                        size = GlasmioButtonSize.Medium,
                        enabled = p.quantity > 0,
                    ) {
                        SfIcon("cart.badge.plus", null, tint = colors.content, size = 16.dp)
                        Spacer(Modifier.width(6.dp))
                        Text("إضافة للسلة")
                    }
                    GlasmioButton(
                        onClick = {
                            focusManager.clearFocus()
                            keyboard?.hide()
                            scope.launch {
                                saving = true
                                val ok = state.adjustProductStock(p.id, qty, toastDelayMs = 200L)
                                saving = false
                                if (ok) onDismiss()
                            }
                        },
                        modifier = Modifier.weight(1f),
                        size = GlasmioButtonSize.Medium,
                        emphasis = GlassEmphasis.Prominent,
                        enabled = !saving,
                    ) {
                        Text(if (saving) "جارٍ الحفظ..." else "حفظ الجرد")
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    GlasmioButton(
                        onClick = { onShowMovements(p) },
                        modifier = Modifier.weight(1f),
                        size = GlasmioButtonSize.Small,
                    ) { Text("حركات الصنف") }
                    if (state.isAdmin) {
                        GlasmioButton(
                            onClick = { onEditProduct(p) },
                            modifier = Modifier.weight(1f),
                            size = GlasmioButtonSize.Small,
                        ) { Text("تعديل المنتج") }
                        GlasmioButton(
                            onClick = { deleteConfirm = true },
                            modifier = Modifier.weight(0.7f),
                            size = GlasmioButtonSize.Small,
                        ) { Text("حذف", color = semantic.danger) }
                    }
                }
            }
        }
    }

    if (deleteConfirm && product != null) {
        io.github.neoruaa.glasmio.ui.GlasmioAlertDialog(
            visible = true,
            onDismissRequest = { deleteConfirm = false },
            title = "حذف المنتج؟",
            message = "هل تريد حذف «${product.name}» من الكتالوج؟",
            buttons = listOf(
                io.github.neoruaa.glasmio.ui.GlasmioAlertButtonSpec("إلغاء", { deleteConfirm = false }, role = io.github.neoruaa.glasmio.ui.GlasmioAlertButtonRole.Cancel),
                io.github.neoruaa.glasmio.ui.GlasmioAlertButtonSpec(
                    label = "حذف",
                    onClick = {
                        deleteConfirm = false
                        scope.launch {
                            if (state.deleteProduct(product)) onDismiss()
                        }
                    },
                    role = io.github.neoruaa.glasmio.ui.GlasmioAlertButtonRole.Destructive,
                ),
            ),
        )
    }
}
