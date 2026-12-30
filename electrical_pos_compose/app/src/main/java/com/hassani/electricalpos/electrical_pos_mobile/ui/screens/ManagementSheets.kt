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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hassani.electricalpos.electrical_pos_mobile.core.PosFormatters
import com.hassani.electricalpos.electrical_pos_mobile.data.BackupRecord
import com.hassani.electricalpos.electrical_pos_mobile.data.CategoryModel
import com.hassani.electricalpos.electrical_pos_mobile.data.PartnerModel
import com.hassani.electricalpos.electrical_pos_mobile.data.PosAppState
import com.hassani.electricalpos.electrical_pos_mobile.data.ProductModel
import com.hassani.electricalpos.electrical_pos_mobile.data.UserModel
import com.hassani.electricalpos.electrical_pos_mobile.theme.LocalPosSemanticColors
import com.hassani.electricalpos.electrical_pos_mobile.ui.components.GlassCategoryChip
import com.hassani.electricalpos.electrical_pos_mobile.ui.components.GlassIconBadge
import com.hassani.electricalpos.electrical_pos_mobile.ui.components.GlassStatusPill
import com.hassani.electricalpos.electrical_pos_mobile.ui.components.PosFrostedCard
import com.hassani.electricalpos.electrical_pos_mobile.ui.components.PosGlassInputField
import com.hassani.electricalpos.electrical_pos_mobile.ui.components.PosGlassSearchBar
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

// ─── 1. Product Add / Edit Sheet ──────────────────────────────────────────────

@Composable
fun ProductFormSheet(
    visible: Boolean,
    editingProduct: ProductModel?,
    state: PosAppState,
    onDismiss: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val colors = GlasmioTheme.colors
    val keyboard = LocalSoftwareKeyboardController.current
    val focus = LocalFocusManager.current
    val listState = rememberLazyListState()

    var name by remember(visible, editingProduct?.id) { mutableStateOf(editingProduct?.name.orEmpty()) }
    var model by remember(visible, editingProduct?.id) { mutableStateOf(editingProduct?.modelNumber.orEmpty()) }
    var catId by remember(visible, editingProduct?.id, state.categories.size) {
        mutableIntStateOf(editingProduct?.categoryId ?: state.categories.firstOrNull()?.id ?: 0)
    }
    var buyPrice by remember(visible, editingProduct?.id) {
        mutableStateOf(editingProduct?.purchasePrice?.toString().orEmpty())
    }
    var sellPrice by remember(visible, editingProduct?.id) {
        mutableStateOf(editingProduct?.salePrice?.toString().orEmpty())
    }
    var qty by remember(visible, editingProduct?.id) {
        mutableStateOf(editingProduct?.quantity?.toString() ?: "0")
    }
    var saving by remember { mutableStateOf(false) }

    GlasmioBottomSheet(
        visible = visible,
        onDismissRequest = onDismiss,
        skipPartiallyExpanded = true,
        topBar = { GlasmioSheetTopToolbar(title = if (editingProduct == null) "إضافة منتج جديد" else "تعديل بيانات المنتج") },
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
            item(key = "prod_form") {
                PosFrostedCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 24.dp) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        PosGlassInputField(
                            value = name,
                            onValueChange = { name = it },
                            placeholder = "براد سامسونج إنفرتر 18 قدم",
                            label = "اسم المنتج",
                            leadingSystemName = "shippingbox.fill",
                            onFocusTick = { state.haptics.focus() },
                            onClearClick = { state.haptics.tap() },
                        )

                        PosGlassInputField(
                            value = model,
                            onValueChange = { model = it },
                            placeholder = "SM-RB38",
                            label = "رقم الموديل / الكود (اختياري)",
                            leadingSystemName = "barcode",
                            isLtr = true,
                            onFocusTick = { state.haptics.focus() },
                            onClearClick = { state.haptics.tap() },
                        )

                        Text(
                            text = "التصنيف",
                            style = GlasmioTheme.typography.labelMedium.copy(color = colors.secondaryContent),
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            state.categories.forEach { cat ->
                                GlassCategoryChip(
                                    label = cat.name,
                                    selected = catId == cat.id,
                                    onClick = { state.haptics.selection(); catId = cat.id },
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            PosGlassInputField(
                                value = buyPrice,
                                onValueChange = { buyPrice = it },
                                placeholder = "0.00",
                                label = "سعر الشراء (USD)",
                                isLtr = true,
                                modifier = Modifier.weight(1f),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                onFocusTick = { state.haptics.focus() },
                                onClearClick = { state.haptics.tap() },
                            )
                            PosGlassInputField(
                                value = sellPrice,
                                onValueChange = { sellPrice = it },
                                placeholder = "0.00",
                                label = "سعر البيع (USD)",
                                isLtr = true,
                                modifier = Modifier.weight(1f),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                onFocusTick = { state.haptics.focus() },
                                onClearClick = { state.haptics.tap() },
                            )
                        }

                        PosGlassInputField(
                            value = qty,
                            onValueChange = { qty = it },
                            placeholder = "0",
                            label = "الكمية في المخزون",
                            leadingSystemName = "number",
                            isLtr = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            onFocusTick = { state.haptics.focus() },
                            onClearClick = { state.haptics.tap() },
                        )

                        Spacer(Modifier.height(4.dp))
                        GlasmioButton(
                            onClick = {
                                state.haptics.tap()
                                focus.clearFocus()
                                keyboard?.hide()
                                scope.launch {
                                    saving = true
                                    val ok = state.saveProduct(
                                        editingId = editingProduct?.id,
                                        name = name,
                                        categoryId = catId,
                                        purchasePrice = buyPrice.toDoubleOrNull() ?: 0.0,
                                        salePrice = sellPrice.toDoubleOrNull() ?: 0.0,
                                        modelNumber = model,
                                        quantity = qty.toIntOrNull() ?: 0,
                                    )
                                    saving = false
                                    if (ok) onDismiss()
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            size = GlasmioButtonSize.Large,
                            emphasis = GlassEmphasis.Prominent,
                            enabled = !saving,
                        ) {
                            Text(if (saving) "جارٍ الحفظ..." else if (editingProduct == null) "إضافة المنتج" else "حفظ التعديلات")
                        }
                    }
                }
            }
        }
    }
}

// ─── 2. Categories CRUD Sheet ─────────────────────────────────────────────────

@Composable
fun CategoriesSheet(
    visible: Boolean,
    state: PosAppState,
    onDismiss: () -> Unit,
) {
    val semantic = LocalPosSemanticColors.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    var editing by remember { mutableStateOf<CategoryModel?>(null) }
    var nameInput by remember(visible, editing?.id) { mutableStateOf(editing?.name.orEmpty()) }
    var deleteTarget by remember { mutableStateOf<CategoryModel?>(null) }
    var saving by remember { mutableStateOf(false) }

    GlasmioBottomSheet(
        visible = visible,
        onDismissRequest = onDismiss,
        skipPartiallyExpanded = false,
        topBar = { GlasmioSheetTopToolbar(title = "إدارة التصنيفات") },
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
            if (state.isAdmin) {
                item(key = "cat_form") {
                    PosFrostedCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 22.dp) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = if (editing == null) "إضافة تصنيف جديد" else "تعديل: ${editing!!.name}",
                                style = GlasmioTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, color = GlasmioTheme.colors.content),
                            )
                            PosGlassInputField(
                                value = nameInput,
                                onValueChange = { nameInput = it },
                                placeholder = "اسم التصنيف (مثال: مكانس كهربائية)",
                                leadingSystemName = "folder.fill",
                                onFocusTick = { state.haptics.focus() },
                                onClearClick = { state.haptics.tap() },
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (editing != null) {
                                    GlasmioButton(
                                        onClick = { editing = null; nameInput = "" },
                                        size = GlasmioButtonSize.Medium,
                                        modifier = Modifier.weight(0.55f),
                                    ) { Text("إلغاء") }
                                    GlasmioButton(
                                        onClick = {
                                            deleteTarget = editing
                                            editing = null
                                            nameInput = ""
                                        },
                                        size = GlasmioButtonSize.Medium,
                                        modifier = Modifier.weight(0.55f),
                                    ) { Text("حذف", color = semantic.danger) }
                                }
                                GlasmioButton(
                                    onClick = {
                                        scope.launch {
                                            saving = true
                                            val ok = state.saveCategory(editing?.id, nameInput)
                                            saving = false
                                            if (ok) {
                                                editing = null
                                                nameInput = ""
                                            }
                                        }
                                    },
                                    modifier = Modifier.weight(1f),
                                    size = GlasmioButtonSize.Medium,
                                    emphasis = GlassEmphasis.Prominent,
                                    enabled = !saving,
                                ) {
                                    Text(if (saving) "جارٍ الحفظ..." else if (editing == null) "إضافة" else "تحديث")
                                }
                            }
                        }
                    }
                }
            }

            if (state.categories.isEmpty()) {
                item(key = "cat_empty") {
                    GlasmioContentUnavailableView(
                        GlasmioContentUnavailableConfiguration.empty(text = "لا توجد تصنيفات بعد"),
                    )
                }
            } else {
                item(key = "cat_list") {
                    GlasmioGroupedList {
                        state.categories.forEachIndexed { idx, cat ->
                            GlasmioListRow(
                                title = cat.name,
                                subtitle = "${cat.productCount} منتج مرتبط",
                                detail = PosFormatters.intCount(cat.productCount),
                                leading = {
                                    GlassIconBadge(
                                        systemName = PosFormatters.categorySymbol(cat.name),
                                        tint = semantic.accent,
                                        background = semantic.accentSoft,
                                        sizeDp = 34,
                                    )
                                },
                                showTopSeparator = idx > 0,
                                onClick = if (state.isAdmin) ({ editing = cat; nameInput = cat.name }) else null,
                            )
                        }
                    }
                }
            }
        }
    }

    deleteTarget?.let { cat ->
        GlasmioAlertDialog(
            visible = true,
            onDismissRequest = { deleteTarget = null },
            title = "حذف التصنيف؟",
            message = "هل تريد حذف «${cat.name}»؟",
            buttons = listOf(
                GlasmioAlertButtonSpec("إلغاء", { deleteTarget = null }, role = GlasmioAlertButtonRole.Cancel),
                GlasmioAlertButtonSpec(
                    label = "حذف",
                    onClick = {
                        scope.launch { state.deleteCategory(cat) }
                        deleteTarget = null
                    },
                    role = GlasmioAlertButtonRole.Destructive,
                ),
            ),
        )
    }
}

// ─── 3. Stock Movements Audit Log Sheet ───────────────────────────────────────

@Composable
fun StockMovementsSheet(
    visible: Boolean,
    filterProduct: ProductModel? = null,
    state: PosAppState,
    onDismiss: () -> Unit,
) {
    val semantic = LocalPosSemanticColors.current
    val listState = rememberLazyListState()
    val items = remember(state.stockMovements.size, filterProduct?.id) {
        if (filterProduct == null) state.stockMovements.toList()
        else state.stockMovements.filter { it.productId == filterProduct.id }
    }

    GlasmioBottomSheet(
        visible = visible,
        onDismissRequest = onDismiss,
        skipPartiallyExpanded = false,
        topBar = {
            GlasmioSheetTopToolbar(
                title = if (filterProduct == null) "سجل حركات المخزون" else "حركات: ${filterProduct.name}",
            )
        },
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
            if (items.isEmpty()) {
                item(key = "mv_empty") {
                    GlasmioContentUnavailableView(
                        GlasmioContentUnavailableConfiguration.empty(
                            text = "لا توجد حركات مخزنية مسجّلة",
                            secondaryText = "تظهر هنا حركات البيع والشراء والجرد.",
                        ),
                    )
                }
            } else {
                item(key = "mv_list") {
                    GlasmioGroupedList {
                        items.forEachIndexed { idx, mv ->
                            val isPos = mv.quantity >= 0
                            val typeLabel = when (mv.movementType) {
                                "Sale" -> "بيع"
                                "Purchase" -> "شراء"
                                "Return" -> "مرتجع"
                                "Initial" -> "رصيد افتتاحي"
                                else -> "جرد / تعديل"
                            }
                            GlasmioListRow(
                                title = mv.productName,
                                subtitle = "$typeLabel • ${mv.relatedDocument} • ${PosFormatters.dateTime(mv.date)}",
                                detail = PosFormatters.ltr(if (isPos) "+${mv.quantity}" else "${mv.quantity}"),
                                leading = {
                                    GlassIconBadge(
                                        systemName = if (isPos) "arrow.down.left" else "arrow.up.right",
                                        tint = if (isPos) semantic.success else semantic.danger,
                                        background = if (isPos) semantic.successSoft else semantic.dangerSoft,
                                        sizeDp = 34,
                                    )
                                },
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

// ─── 4. Customers & Suppliers CRUD + Debt Payment Sheet ───────────────────────

@Composable
fun PartnersManagementSheet(
    visible: Boolean,
    isCustomer: Boolean,
    state: PosAppState,
    onDismiss: () -> Unit,
) {
    val semantic = LocalPosSemanticColors.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val partners = if (isCustomer) state.customers else state.suppliers
    val title = if (isCustomer) "العملاء والذمم المدينة" else "الموردون والذمم الدائنة"
    val debtLabel = if (isCustomer) "إجمالي الذمم على العملاء" else "إجمالي المستحقات للموردين"

    var searchQuery by remember(visible) { mutableStateOf(TextFieldValue()) }
    var editing by remember { mutableStateOf<PartnerModel?>(null) }
    var showForm by remember { mutableStateOf(false) }
    var payTarget by remember { mutableStateOf<PartnerModel?>(null) }
    var deleteTarget by remember { mutableStateOf<PartnerModel?>(null) }

    val filtered = remember(partners.size, searchQuery.text, partners.toList()) {
        val q = searchQuery.text.trim().lowercase()
        if (q.isEmpty()) partners.toList()
        else partners.filter { it.name.lowercase().contains(q) || it.contactInfo.lowercase().contains(q) }
    }
    val totalDebt = partners.sumOf { it.totalDebt }

    GlasmioBottomSheet(
        visible = visible,
        onDismissRequest = onDismiss,
        skipPartiallyExpanded = true,
        topBar = { GlasmioSheetTopToolbar(title = title) },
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
            item(key = "partners_summary") {
                PosFrostedCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 22.dp) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        SummaryMetricRow(
                            label = debtLabel,
                            value = PosFormatters.usd(totalDebt),
                            valueColor = if (totalDebt > 0) semantic.warning else semantic.success,
                            bold = true,
                        )
                        SummaryMetricRow(
                            label = "المعادل بالليرة السورية",
                            value = PosFormatters.syp(totalDebt * state.exchangeRate),
                        )
                        if (state.isAdmin) {
                            GlasmioButton(
                                onClick = { state.haptics.sheetOpen(); editing = null; showForm = true },
                                modifier = Modifier.fillMaxWidth(),
                                size = GlasmioButtonSize.Medium,
                                emphasis = GlassEmphasis.Prominent,
                            ) {
                                SfIcon("plus.circle.fill", null, tint = androidx.compose.ui.graphics.Color.White, size = 16.dp)
                                Spacer(Modifier.width(6.dp))
                                Text(if (isCustomer) "إضافة عميل جديد" else "إضافة مورد جديد")
                            }
                        }
                    }
                }
            }

            item(key = "partners_search") {
                PosGlassSearchBar(
                    query = searchQuery,
                    onQueryChange = { searchQuery = it },
                    placeholder = "بحث بالاسم أو الهاتف...",
                    onFocusTick = { state.haptics.focus() },
                    onClearClick = { state.haptics.tap() },
                )
            }

            if (filtered.isEmpty()) {
                item(key = "partners_empty") {
                    GlasmioContentUnavailableView(
                        GlasmioContentUnavailableConfiguration.empty(
                            text = if (isCustomer) "لا يوجد عملاء" else "لا يوجد موردون",
                        ),
                    )
                }
            } else {
                item(key = "partners_list") {
                    GlasmioGroupedList {
                        filtered.forEachIndexed { idx, p ->
                            GlasmioListRow(
                                title = p.name,
                                subtitle = if (p.contactInfo.isBlank()) "بدون رقم هاتف" else PosFormatters.ltr(p.contactInfo),
                                detail = PosFormatters.usd(p.totalDebt),
                                leading = {
                                    GlassIconBadge(
                                        systemName = if (isCustomer) "person.fill" else "shippingbox.fill",
                                        tint = if (p.totalDebt > 0) semantic.warning else semantic.success,
                                        background = if (p.totalDebt > 0) semantic.warningSoft else semantic.successSoft,
                                        sizeDp = 34,
                                    )
                                },
                                showTopSeparator = idx > 0,
                                onClick = { state.haptics.sheetOpen(); payTarget = p },
                            )
                        }
                    }
                }
            }
        }
    }

    // Add / Edit Partner Form
    if (showForm) {
        var name by remember(editing?.id) { mutableStateOf(editing?.name.orEmpty()) }
        var phone by remember(editing?.id) { mutableStateOf(editing?.contactInfo.orEmpty()) }
        var debt by remember(editing?.id) { mutableStateOf(editing?.totalDebt?.toString() ?: "0") }
        var saving by remember { mutableStateOf(false) }

        GlasmioBottomSheet(
            visible = true,
            onDismissRequest = { showForm = false },
            fitContent = true,
            topBar = {
                GlasmioSheetTopToolbar(
                    title = when {
                        isCustomer && editing == null -> "عميل جديد"
                        isCustomer -> "تعديل العميل"
                        editing == null -> "مورد جديد"
                        else -> "تعديل المورد"
                    },
                )
            },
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
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                PosGlassInputField(
                    value = name,
                    onValueChange = { name = it },
                    placeholder = "الاسم الكامل / اسم المحل",
                    leadingSystemName = "person.fill",
                    onFocusTick = { state.haptics.focus() },
                    onClearClick = { state.haptics.tap() },
                )
                PosGlassInputField(
                    value = phone,
                    onValueChange = { phone = it },
                    placeholder = "رقم الهاتف أو العنوان",
                    leadingSystemName = "phone.fill",
                    isLtr = true,
                    onFocusTick = { state.haptics.focus() },
                    onClearClick = { state.haptics.tap() },
                )
                PosGlassInputField(
                    value = debt,
                    onValueChange = { debt = it },
                    placeholder = "الرصيد / الذمة (USD)",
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
                            val ok = state.savePartner(isCustomer, editing?.id, name, phone, debt.toDoubleOrNull() ?: 0.0)
                            saving = false
                            if (ok) showForm = false
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    size = GlasmioButtonSize.Large,
                    emphasis = GlassEmphasis.Prominent,
                    enabled = !saving,
                ) {
                    Text(if (saving) "جارٍ الحفظ..." else "حفظ")
                }
            }
        }
    }

    // Debt Payment & Actions Sheet
    payTarget?.let { p ->
        var amount by remember(p.id) { mutableStateOf("") }
        var currency by remember(p.id) { mutableStateOf("USD") }
        var notes by remember(p.id) { mutableStateOf("") }
        var saving by remember { mutableStateOf(false) }

        GlasmioBottomSheet(
            visible = true,
            onDismissRequest = { payTarget = null },
            fitContent = true,
            topBar = { GlasmioSheetTopToolbar(title = p.name) },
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
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                SummaryMetricRow(
                    label = if (isCustomer) "الذمة الحالية على العميل" else "المستحق الحالي للمورد",
                    value = PosFormatters.usd(p.totalDebt),
                    valueColor = if (p.totalDebt > 0) semantic.warning else semantic.success,
                    bold = true,
                )
                GlasmioSegmentedControl(
                    items = listOf("USD" to "USD", "SYP" to "SYP"),
                    selected = currency,
                    onSelected = { state.haptics.selection(); currency = it },
                    modifier = Modifier.fillMaxWidth(),
                )
                PosGlassInputField(
                    value = amount,
                    onValueChange = { amount = it },
                    placeholder = "مبلغ الدفعة",
                    leadingSystemName = "banknote.fill",
                    isLtr = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    onFocusTick = { state.haptics.focus() },
                    onClearClick = { state.haptics.tap() },
                )
                PosGlassInputField(
                    value = notes,
                    onValueChange = { notes = it },
                    placeholder = "ملاحظة (اختياري)",
                    leadingSystemName = "note.text",
                    onFocusTick = { state.haptics.focus() },
                    onClearClick = { state.haptics.tap() },
                )
                GlasmioButton(
                    onClick = {
                        scope.launch {
                            saving = true
                            val ok = state.payPartnerDebt(isCustomer, p, amount.toDoubleOrNull() ?: 0.0, currency, notes)
                            saving = false
                            if (ok) payTarget = null
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    size = GlasmioButtonSize.Large,
                    emphasis = GlassEmphasis.Prominent,
                    enabled = !saving,
                ) {
                    Text(if (saving) "جارٍ التسجيل..." else "تسجيل دفعة سداد")
                }
                if (state.isAdmin) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        GlasmioButton(
                            onClick = {
                                editing = p
                                payTarget = null
                                showForm = true
                            },
                            modifier = Modifier.weight(1f),
                            size = GlasmioButtonSize.Medium,
                        ) { Text("تعديل البيانات") }
                        GlasmioButton(
                            onClick = {
                                deleteTarget = p
                                payTarget = null
                            },
                            modifier = Modifier.weight(1f),
                            size = GlasmioButtonSize.Medium,
                        ) { Text("حذف", color = semantic.danger) }
                    }
                }
            }
        }
    }

    deleteTarget?.let { p ->
        GlasmioAlertDialog(
            visible = true,
            onDismissRequest = { deleteTarget = null },
            title = "تأكيد الحذف؟",
            message = "هل تريد حذف «${p.name}» نهائياً؟",
            buttons = listOf(
                GlasmioAlertButtonSpec("إلغاء", { deleteTarget = null }, role = GlasmioAlertButtonRole.Cancel),
                GlasmioAlertButtonSpec(
                    label = "حذف",
                    onClick = {
                        scope.launch { state.deletePartner(isCustomer, p) }
                        deleteTarget = null
                    },
                    role = GlasmioAlertButtonRole.Destructive,
                ),
            ),
        )
    }
}

// ─── 5. Users & Permissions Sheet (Admin) ─────────────────────────────────────

@Composable
fun UsersSheet(
    visible: Boolean,
    state: PosAppState,
    onDismiss: () -> Unit,
) {
    val semantic = LocalPosSemanticColors.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    var editing by remember { mutableStateOf<UserModel?>(null) }
    var showForm by remember { mutableStateOf(false) }
    var resetTarget by remember { mutableStateOf<UserModel?>(null) }
    var deleteTarget by remember { mutableStateOf<UserModel?>(null) }

    GlasmioBottomSheet(
        visible = visible,
        onDismissRequest = onDismiss,
        skipPartiallyExpanded = false,
        topBar = { GlasmioSheetTopToolbar(title = "المستخدمون والصلاحيات") },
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
            item(key = "usr_add") {
                GlasmioButton(
                    onClick = { state.haptics.sheetOpen(); editing = null; showForm = true },
                    modifier = Modifier.fillMaxWidth(),
                    size = GlasmioButtonSize.Medium,
                    emphasis = GlassEmphasis.Prominent,
                ) {
                    SfIcon("person.badge.plus", null, tint = androidx.compose.ui.graphics.Color.White, size = 16.dp)
                    Spacer(Modifier.width(6.dp))
                    Text("إضافة مستخدم جديد")
                }
            }

            item(key = "usr_list") {
                GlasmioGroupedList {
                    state.users.forEachIndexed { idx, user ->
                        val isAdminRole = user.role.equals("Admin", true)
                        GlasmioListRow(
                            title = user.fullName,
                            subtitle = PosFormatters.ltr("@${user.username}"),
                            detail = if (isAdminRole) "مدير" else "محاسب",
                            leading = {
                                GlassIconBadge(
                                    systemName = if (isAdminRole) "person.badge.key.fill" else "person.fill",
                                    tint = if (isAdminRole) semantic.accent else semantic.success,
                                    background = if (isAdminRole) semantic.accentSoft else semantic.successSoft,
                                    sizeDp = 34,
                                )
                            },
                            showTopSeparator = idx > 0,
                            onClick = { state.haptics.sheetOpen(); editing = user; showForm = true },
                        )
                    }
                }
            }
        }
    }

    if (showForm) {
        var username by remember(editing?.id) { mutableStateOf(editing?.username.orEmpty()) }
        var fullName by remember(editing?.id) { mutableStateOf(editing?.fullName.orEmpty()) }
        var password by remember(editing?.id) { mutableStateOf("") }
        var role by remember(editing?.id) { mutableStateOf(editing?.role ?: "Accountant") }
        var saving by remember { mutableStateOf(false) }

        GlasmioBottomSheet(
            visible = true,
            onDismissRequest = { showForm = false },
            fitContent = true,
            topBar = { GlasmioSheetTopToolbar(title = if (editing == null) "مستخدم جديد" else "تعديل: ${editing!!.username}") },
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
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (editing == null) {
                    PosGlassInputField(
                        value = username,
                        onValueChange = { username = it },
                        placeholder = "اسم المستخدم (إنجليزي)",
                        leadingSystemName = "person.fill",
                        isLtr = true,
                        onFocusTick = { state.haptics.focus() },
                        onClearClick = { state.haptics.tap() },
                    )
                    PosGlassInputField(
                        value = password,
                        onValueChange = { password = it },
                        placeholder = "كلمة المرور (4 أحرف+)",
                        leadingSystemName = "key.fill",
                        isLtr = true,
                        isPassword = true,
                        onFocusTick = { state.haptics.focus() },
                        onClearClick = { state.haptics.tap() },
                        onPasswordToggleClick = { state.haptics.selection() },
                    )
                }
                PosGlassInputField(
                    value = fullName,
                    onValueChange = { fullName = it },
                    placeholder = "الاسم الكامل",
                    leadingSystemName = "person.text.rectangle",
                    onFocusTick = { state.haptics.focus() },
                    onClearClick = { state.haptics.tap() },
                )
                GlasmioSegmentedControl(
                    items = listOf("Admin" to "مدير (Admin)", "Accountant" to "محاسب"),
                    selected = role,
                    onSelected = { state.haptics.selection(); role = it },
                    modifier = Modifier.fillMaxWidth(),
                )
                GlasmioButton(
                    onClick = {
                        state.haptics.tap()
                        scope.launch {
                            saving = true
                            val ok = state.saveUser(editing?.id, username, password, fullName, role)
                            saving = false
                            if (ok) showForm = false
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    size = GlasmioButtonSize.Large,
                    emphasis = GlassEmphasis.Prominent,
                    enabled = !saving,
                ) { Text(if (saving) "جارٍ الحفظ..." else "حفظ") }

                editing?.let { u ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        GlasmioButton(
                            onClick = { state.haptics.sheetOpen(); resetTarget = u; showForm = false },
                            modifier = Modifier.weight(1f),
                            size = GlasmioButtonSize.Medium,
                        ) { Text("تغيير كلمة المرور") }
                        if (u.id != state.currentUser?.id) {
                            GlasmioButton(
                                onClick = { state.haptics.warning(); deleteTarget = u; showForm = false },
                                modifier = Modifier.weight(1f),
                                size = GlasmioButtonSize.Medium,
                            ) { Text("حذف", color = semantic.danger) }
                        }
                    }
                }
            }
        }
    }

    resetTarget?.let { u ->
        var newPass by remember(u.id) { mutableStateOf("") }
        GlasmioBottomSheet(
            visible = true,
            onDismissRequest = { resetTarget = null },
            fitContent = true,
            topBar = { GlasmioSheetTopToolbar(title = "كلمة مرور جديدة: ${u.username}") },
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
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                PosGlassInputField(
                    value = newPass,
                    onValueChange = { newPass = it },
                    placeholder = "كلمة المرور الجديدة",
                    leadingSystemName = "key.fill",
                    isLtr = true,
                    isPassword = true,
                    onFocusTick = { state.haptics.focus() },
                    onClearClick = { state.haptics.tap() },
                    onPasswordToggleClick = { state.haptics.selection() },
                )
                GlasmioButton(
                    onClick = {
                        state.haptics.tap()
                        scope.launch {
                            if (state.resetUserPassword(u.id, newPass)) resetTarget = null
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    size = GlasmioButtonSize.Large,
                    emphasis = GlassEmphasis.Prominent,
                ) { Text("تحديث كلمة المرور") }
            }
        }
    }

    deleteTarget?.let { u ->
        GlasmioAlertDialog(
            visible = true,
            onDismissRequest = { deleteTarget = null },
            title = "حذف المستخدم؟",
            message = "هل تريد حذف «${u.fullName}»؟",
            buttons = listOf(
                GlasmioAlertButtonSpec("إلغاء", { deleteTarget = null }, role = GlasmioAlertButtonRole.Cancel),
                GlasmioAlertButtonSpec(
                    label = "حذف",
                    onClick = { state.haptics.destructive(); scope.launch { state.deleteUser(u) }; deleteTarget = null },
                    role = GlasmioAlertButtonRole.Destructive,
                ),
            ),
        )
    }
}

// ─── 6. Database Backups Sheet (Admin) ────────────────────────────────────────

@Composable
fun BackupsSheet(
    visible: Boolean,
    state: PosAppState,
    onDismiss: () -> Unit,
) {
    val semantic = LocalPosSemanticColors.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    var desc by remember(visible) { mutableStateOf("") }
    var creating by remember { mutableStateOf(false) }
    var deleteTarget by remember { mutableStateOf<BackupRecord?>(null) }

    GlasmioBottomSheet(
        visible = visible,
        onDismissRequest = onDismiss,
        skipPartiallyExpanded = false,
        topBar = { GlasmioSheetTopToolbar(title = "النسخ الاحتياطي لقاعدة البيانات") },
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
            item(key = "bk_create") {
                PosFrostedCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 22.dp) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = "إنشاء نسخة احتياطية فورية",
                            style = GlasmioTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, color = GlasmioTheme.colors.content),
                        )
                        PosGlassInputField(
                            value = desc,
                            onValueChange = { desc = it },
                            placeholder = "وصف النسخة (اختياري)",
                            leadingSystemName = "externaldrive.fill",
                            onFocusTick = { state.haptics.focus() },
                            onClearClick = { state.haptics.tap() },
                        )
                        GlasmioButton(
                            onClick = {
                                state.haptics.tap()
                                scope.launch {
                                    creating = true
                                    val ok = state.createBackup(desc)
                                    creating = false
                                    if (ok) desc = ""
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            size = GlasmioButtonSize.Medium,
                            emphasis = GlassEmphasis.Prominent,
                            enabled = !creating,
                        ) {
                            SfIcon("externaldrive.badge.plus", null, tint = androidx.compose.ui.graphics.Color.White, size = 16.dp)
                            Spacer(Modifier.width(6.dp))
                            Text(if (creating) "جارٍ إنشاء النسخة..." else "نسخ احتياطي الآن")
                        }
                    }
                }
            }

            if (state.backups.isEmpty()) {
                item(key = "bk_empty") {
                    GlasmioContentUnavailableView(
                        GlasmioContentUnavailableConfiguration.empty(text = "لا توجد نسخ احتياطية مسجّلة"),
                    )
                }
            } else {
                item(key = "bk_list") {
                    Column {
                        GlasmioCardTitle("سجل النسخ")
                        GlasmioGroupedList {
                            state.backups.forEachIndexed { idx, bk ->
                                val ok = bk.status.equals("Completed", true)
                                val mb = bk.fileSize / (1024.0 * 1024.0)
                                GlasmioListRow(
                                    title = bk.description.ifBlank { bk.fileName },
                                    subtitle = "${PosFormatters.dateTime(bk.createdAt)} • ${bk.createdBy}",
                                    detail = if (ok) String.format("%.1f MB", mb) else "فشلت",
                                    leading = {
                                        GlassIconBadge(
                                            systemName = if (ok) "checkmark.icloud.fill" else "exclamationmark.triangle.fill",
                                            tint = if (ok) semantic.success else semantic.danger,
                                            background = if (ok) semantic.successSoft else semantic.dangerSoft,
                                            sizeDp = 34,
                                        )
                                    },
                                    showTopSeparator = idx > 0,
                                    onClick = { deleteTarget = bk },
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    deleteTarget?.let { bk ->
        GlasmioAlertDialog(
            visible = true,
            onDismissRequest = { deleteTarget = null },
            title = "تفاصيل / حذف النسخة",
            message = "الملف: ${bk.fileName}\nالمسار: ${bk.filePath}\nالنوع: ${bk.backupType}${bk.errorMessage?.let { "\nخطأ: $it" } ?: ""}",
            buttons = listOf(
                GlasmioAlertButtonSpec("إغلاق", { deleteTarget = null }, role = GlasmioAlertButtonRole.Cancel),
                GlasmioAlertButtonSpec(
                    label = "حذف السجل",
                    onClick = { scope.launch { state.deleteBackup(bk) }; deleteTarget = null },
                    role = GlasmioAlertButtonRole.Destructive,
                ),
            ),
        )
    }
}
