package com.hassani.electricalpos.electrical_pos_mobile.ui.screens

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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hassani.electricalpos.electrical_pos_mobile.core.PosFormatters
import com.hassani.electricalpos.electrical_pos_mobile.data.PartnerModel
import com.hassani.electricalpos.electrical_pos_mobile.data.PosAppState
import com.hassani.electricalpos.electrical_pos_mobile.data.SaleRecord
import com.hassani.electricalpos.electrical_pos_mobile.theme.HassaniLogoEmblem
import com.hassani.electricalpos.electrical_pos_mobile.theme.LocalPosSemanticColors
import com.hassani.electricalpos.electrical_pos_mobile.ui.components.GlassIconBadge
import com.hassani.electricalpos.electrical_pos_mobile.ui.components.GlassStatusPill
import com.hassani.electricalpos.electrical_pos_mobile.ui.components.PosFrostedCard
import com.hassani.electricalpos.electrical_pos_mobile.ui.components.PosPinnedGlassListPage
import com.hassani.electricalpos.electrical_pos_mobile.ui.components.SummaryMetricRow
import io.github.neoruaa.glasmio.core.GlasmioTheme
import io.github.neoruaa.glasmio.glass.GlassEmphasis
import io.github.neoruaa.glasmio.glass.GlasmioToolbarActionStyle
import io.github.neoruaa.glasmio.icons.SfIcon
import io.github.neoruaa.glasmio.preference.GlasmioPreferenceGroupTitle
import io.github.neoruaa.glasmio.preference.GlasmioSwitchPreference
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
import io.github.neoruaa.glasmio.ui.GlasmioSlider
import io.github.neoruaa.glasmio.ui.GlasmioTextField
import io.github.neoruaa.glasmio.ui.LocalGlasmioSheetContentPadding
import kotlinx.coroutines.launch

@Composable
fun MoreScreen(
    state: PosAppState,
    listState: LazyListState,
    bottomPadding: Dp,
    onOpenExchangeSheet: () -> Unit,
    onOpenInvoicesSheet: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = GlasmioTheme.colors
    val semantic = LocalPosSemanticColors.current

    var showCustomersSheet by remember { mutableStateOf(false) }
    var showSuppliersSheet by remember { mutableStateOf(false) }
    var showCashSheet by remember { mutableStateOf(false) }
    var showServerSheet by remember { mutableStateOf(false) }
    var showLogoutDialog by remember { mutableStateOf(false) }
    var menuExpanded by remember { mutableStateOf(false) }

    PosPinnedGlassListPage(
        title = "الإعدادات والمزيد",
        subtitle = state.currentUser?.fullName ?: "الحاج حساني للتجارة",
        listState = listState,
        bottomPadding = bottomPadding,
        actionsStyle = GlasmioToolbarActionStyle.Separated,
        verticalArrangement = Arrangement.spacedBy(18.dp),
        actions = {
            GlasmioMenu(
                expanded = menuExpanded,
                onExpandedChange = { menuExpanded = it },
                itemCount = 4,
                separatorCount = 1,
                reserveCheckmarkSpace = true,
                anchor = { open ->
                    GlasmioIconButton(onClick = open) {
                        SfIcon(
                            systemName = "ellipsis",
                            contentDescription = "خيارات سريعة",
                            tint = colors.content,
                            size = 18.dp,
                        )
                    }
                },
            ) { backdrop, close ->
                GlasmioMenuItem("تحديث البيانات", { state.refreshAllAsync(); close() }, systemName = "arrow.clockwise", backdrop = backdrop)
                GlasmioMenuItem("تعديل سعر الصرف", { onOpenExchangeSheet(); close() }, systemName = "arrow.left.arrow.right", backdrop = backdrop)
                GlasmioMenuItem("إعدادات السيرفر", { showServerSheet = true; close() }, systemName = "server.rack", backdrop = backdrop)
                GlasmioMenuSeparator()
                GlasmioMenuItem("تسجيل الخروج", { showLogoutDialog = true; close() }, systemName = "rectangle.portrait.and.arrow.right", destructive = true, backdrop = backdrop)
            }
            Spacer(Modifier.width(8.dp))
            GlasmioIconButton(onClick = {
                val nextDark = !state.settings.isDark
                state.haptics.toggle(nextDark)
                state.updateSettings { it.copy(isDark = nextDark) }
            }) {
                SfIcon(
                    systemName = if (semantic.isDark) "sun.max.fill" else "moon.fill",
                    contentDescription = "تبديل المظهر",
                    tint = colors.content,
                    size = 18.dp,
                )
            }
        },
        modifier = modifier.fillMaxSize(),
    ) {
        item(key = "brand_card") {
            PosFrostedCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 26.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    HassaniLogoEmblem(
                        size = 60.dp,
                        cornerRadius = 18.dp,
                        useGlassFrame = true,
                        ambientPulse = true,
                        onTap = { state.haptics.logoPulse() },
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = state.currentUser?.fullName ?: "الحاج حساني للتجارة",
                            style = GlasmioTheme.typography.titleMedium.copy(
                                color = colors.content,
                                fontWeight = FontWeight.Bold,
                                lineHeight = 24.sp,
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "الصلاحية: ${state.currentUser?.role ?: "User"}",
                            style = GlasmioTheme.typography.bodySmall.copy(color = colors.secondaryContent, lineHeight = 18.sp),
                        )
                        Spacer(Modifier.height(6.dp))
                        GlassStatusPill(
                            text = if (state.isDemoMode) "وضع التجربة (Demo)" else "متصل بالسيرفر الرسمي",
                            tint = if (state.isDemoMode) semantic.warning else semantic.success,
                            background = if (state.isDemoMode) semantic.warningSoft else semantic.successSoft,
                            systemName = if (state.isDemoMode) "sparkles" else "checkmark.seal.fill",
                        )
                    }
                }
            }
        }

        item(key = "rate_card") {
            PosFrostedCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 24.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "سعر الصرف النشط",
                            style = GlasmioTheme.typography.labelMedium.copy(color = colors.secondaryContent, lineHeight = 18.sp),
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = PosFormatters.exchangeRateLabel(state.exchangeRate),
                            style = semantic.tabularStyle.copy(
                                fontSize = 19.sp,
                                fontWeight = FontWeight.Bold,
                                color = semantic.accent,
                                lineHeight = 26.sp,
                            ),
                            maxLines = 1,
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    GlasmioButton(
                        onClick = onOpenExchangeSheet,
                        size = GlasmioButtonSize.Small,
                        emphasis = GlassEmphasis.Prominent,
                    ) {
                        Text("تعديل")
                    }
                }
            }
        }

        item(key = "ops_group") {
            Column {
                GlasmioCardTitle("العمليات والحسابات")
                GlasmioGroupedList {
                    GlasmioListRow(
                        title = "سجل الفواتير",
                        subtitle = "استعراض آخر المبيعات والإيصالات",
                        detail = PosFormatters.intCount(state.invoices.size),
                        leading = { GlassIconBadge("doc.text.fill", semantic.accent, semantic.accentSoft, sizeDp = 34) },
                        showTopSeparator = false,
                        onClick = onOpenInvoicesSheet,
                    )
                    GlasmioListRow(
                        title = "العملاء والذمم المدينة",
                        detail = PosFormatters.intCount(state.customers.size),
                        leading = { GlassIconBadge("person.2.fill", semantic.success, semantic.successSoft, sizeDp = 34) },
                        onClick = { showCustomersSheet = true },
                    )
                    GlasmioListRow(
                        title = "الموردون والذمم الدائنة",
                        detail = PosFormatters.intCount(state.suppliers.size),
                        leading = { GlassIconBadge("shippingbox.fill", semantic.warning, semantic.warningSoft, sizeDp = 34) },
                        onClick = { showSuppliersSheet = true },
                    )
                    GlasmioListRow(
                        title = "الصندوق والحركات المالية",
                        subtitle = "الرصيد: ${PosFormatters.usdCompact(state.cashBalanceUsd)}",
                        leading = { GlassIconBadge("banknote.fill", semantic.accent, semantic.accentSoft, sizeDp = 34) },
                        onClick = { showCashSheet = true },
                    )
                }
            }
        }

        item(key = "glasmio_prefs") {
            Column {
                GlasmioPreferenceGroupTitle("مظهر Glasmio والزجاج السائل")
                GlasmioGroupedList {
                    GlasmioSwitchPreference(
                        title = { Text("المظهر الداكن (Dark Liquid Glass)") },
                        description = "خلفية أحادية اللون عميقة مع انعكاسات زجاجية",
                        icon = { GlassIconBadge("moon.stars.fill", semantic.accent, semantic.accentSoft, sizeDp = 32) },
                        checked = state.settings.isDark,
                        onCheckedChange = { enabled ->
                            state.haptics.toggle(enabled)
                            state.updateSettings { it.copy(isDark = enabled) }
                        },
                        rowClickable = true,
                        switchContentDescription = "المظهر الداكن",
                        showTopSeparator = false,
                    )
                    GlasmioSwitchPreference(
                        title = { Text("الاهتزاز التفاعلي الذكي (Haptics)") },
                        description = "اهتزاز متدرج عند البيع وإضافة المنتجات والتنقل",
                        icon = { GlassIconBadge("waveform.path", semantic.success, semantic.successSoft, sizeDp = 32) },
                        checked = state.settings.hapticsEnabled,
                        onCheckedChange = { enabled ->
                            state.updateSettings { it.copy(hapticsEnabled = enabled) }
                            if (enabled) state.haptics.success()
                        },
                        rowClickable = true,
                        switchContentDescription = "الاهتزاز التفاعلي",
                    )
                    GlasmioSwitchPreference(
                        title = { Text("تفعيل الانكسار الزجاجي السائل") },
                        description = "AGSL Optical Refraction على Android 13+",
                        icon = { GlassIconBadge("sparkles", semantic.accent, semantic.accentSoft, sizeDp = 32) },
                        checked = state.settings.liquidGlassEnabled,
                        onCheckedChange = { enabled ->
                            state.haptics.toggle(enabled)
                            state.updateSettings { it.copy(liquidGlassEnabled = enabled) }
                        },
                        rowClickable = true,
                        switchContentDescription = "الانكسار الزجاجي",
                    )
                    GlasmioSwitchPreference(
                        title = { Text("تقليل الشفافية (Reduce Transparency)") },
                        description = "أسطح أوضح مع تباين أعلى وتوفير للطاقة",
                        icon = { GlassIconBadge("eye.fill", semantic.warning, semantic.warningSoft, sizeDp = 32) },
                        checked = state.settings.reduceTransparency,
                        onCheckedChange = { enabled ->
                            state.haptics.toggle(enabled)
                            state.updateSettings { it.copy(reduceTransparency = enabled) }
                        },
                        rowClickable = true,
                        switchContentDescription = "تقليل الشفافية",
                    )
                    GlasmioListRow(
                        title = "نعومة انتشار الزجاج",
                        subtitle = PosFormatters.percent(state.settings.glassDiffusion * 100.0),
                        adjustment = {
                            GlasmioSlider(
                                value = state.settings.glassDiffusion,
                                onValueChange = { v -> state.updateSettings { it.copy(glassDiffusion = v) } },
                                valueRange = 0f..1f,
                                enabled = !state.settings.reduceTransparency,
                            )
                        },
                    )
                }
            }
        }

        item(key = "connection_group") {
            Column {
                GlasmioCardTitle("الاتصال والحساب")
                GlasmioGroupedList {
                    GlasmioListRow(
                        title = "إعدادات السيرفر",
                        subtitle = PosFormatters.ltr(state.settings.serverUrl),
                        leading = { GlassIconBadge("server.rack", semantic.accent, semantic.accentSoft, sizeDp = 34) },
                        showTopSeparator = false,
                        onClick = { showServerSheet = true },
                    )
                    GlasmioListRow(
                        title = "تسجيل الخروج",
                        titleColor = semantic.danger,
                        leading = { GlassIconBadge("rectangle.portrait.and.arrow.right", semantic.danger, semantic.dangerSoft, sizeDp = 34) },
                        showDisclosure = false,
                        onClick = { showLogoutDialog = true },
                    )
                }
            }
        }
    }

    PartnersSheet(
        visible = showCustomersSheet,
        title = "العملاء والذمم المدينة",
        partners = state.customers,
        emptyText = "لا يوجد عملاء مسجّلون",
        debtLabel = "إجمالي الذمم على العملاء",
        onDismiss = { showCustomersSheet = false },
    )

    PartnersSheet(
        visible = showSuppliersSheet,
        title = "الموردون والذمم الدائنة",
        partners = state.suppliers,
        emptyText = "لا يوجد موردون مسجّلون",
        debtLabel = "إجمالي المستحقات للموردين",
        onDismiss = { showSuppliersSheet = false },
    )

    CashbookSheet(
        visible = showCashSheet,
        state = state,
        onDismiss = { showCashSheet = false },
    )

    ServerConfigSheet(
        visible = showServerSheet,
        state = state,
        onDismiss = { showServerSheet = false },
    )

    GlasmioAlertDialog(
        visible = showLogoutDialog,
        onDismissRequest = { showLogoutDialog = false },
        title = "تسجيل الخروج؟",
        message = "ستعود إلى شاشة الدخول ويُمسح محتوى السلة غير المحفوظ.",
        buttons = listOf(
            GlasmioAlertButtonSpec("إلغاء", { showLogoutDialog = false }, role = GlasmioAlertButtonRole.Cancel),
            GlasmioAlertButtonSpec(
                label = "خروج",
                onClick = {
                    showLogoutDialog = false
                    state.logout()
                },
                role = GlasmioAlertButtonRole.Destructive,
            ),
        ),
    )
}

@Composable
fun ExchangeRateSheet(
    visible: Boolean,
    state: PosAppState,
    onDismiss: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val keyboard = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    var input by remember(visible, state.exchangeRate) { mutableStateOf(state.exchangeRate.toLong().toString()) }
    var saving by remember { mutableStateOf(false) }

    GlasmioBottomSheet(
        visible = visible,
        onDismissRequest = onDismiss,
        fitContent = true,
        topBar = { GlasmioSheetTopToolbar(title = "تعديل سعر الصرف") },
    ) {
        val safePadding = LocalGlasmioSheetContentPadding.current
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
            Text(
                text = "حدد سعر صرف الدولار الأمريكي مقابل الليرة السورية (${PosFormatters.ltr("USD → SYP")}).",
                style = GlasmioTheme.typography.bodyMedium.copy(color = GlasmioTheme.colors.secondaryContent, lineHeight = 22.sp),
            )
            GlasmioTextField(
                value = input,
                onValueChange = { input = it },
                placeholder = "مثال: 11500",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            )
            GlasmioButton(
                onClick = {
                    val value = input.toDoubleOrNull() ?: 0.0
                    focusManager.clearFocus()
                    keyboard?.hide()
                    scope.launch {
                        saving = true
                        val ok = state.saveExchangeRate(value, toastDelayMs = 220L)
                        saving = false
                        if (ok) onDismiss()
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                size = GlasmioButtonSize.Large,
                emphasis = GlassEmphasis.Prominent,
                enabled = !saving,
            ) {
                Text(if (saving) "جارٍ الحفظ..." else "حفظ سعر الصرف")
            }
        }
    }
}

@Composable
fun InvoicesSheet(
    visible: Boolean,
    state: PosAppState,
    onDismiss: () -> Unit,
) {
    val semantic = LocalPosSemanticColors.current
    val listState = rememberLazyListState()
    var selected by remember { mutableStateOf<SaleRecord?>(null) }

    GlasmioBottomSheet(
        visible = visible,
        onDismissRequest = onDismiss,
        skipPartiallyExpanded = false,
        topBar = { GlasmioSheetTopToolbar(title = "سجل الفواتير") },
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
                top = safePadding.calculateTopPadding() + 10.dp,
                bottom = safePadding.calculateBottomPadding() + 24.dp,
            ),
        ) {
            if (state.invoices.isEmpty()) {
                item(key = "inv_empty") {
                    GlasmioContentUnavailableView(
                        GlasmioContentUnavailableConfiguration.empty(
                            text = "لا توجد فواتير بعد",
                            secondaryText = "ستظهر الفواتير المصدرة من نقطة البيع هنا.",
                        ),
                    )
                }
            } else {
                item(key = "inv_group") {
                    GlasmioGroupedList {
                        state.invoices.forEachIndexed { idx, inv ->
                            val amountText = if (inv.currency.equals("SYP", true) && inv.originalSypTotal != null) {
                                PosFormatters.syp(inv.originalSypTotal)
                            } else {
                                PosFormatters.usd(inv.totalAmount)
                            }
                            GlasmioListRow(
                                title = PosFormatters.ltr(inv.invoiceNumber),
                                subtitle = "${inv.customerName ?: "زبون نقدي"} • ${PosFormatters.dateTime(inv.date)}",
                                detail = amountText,
                                leading = {
                                    GlassIconBadge(
                                        systemName = "doc.text.fill",
                                        tint = semantic.accent,
                                        background = semantic.accentSoft,
                                        sizeDp = 34,
                                    )
                                },
                                showTopSeparator = idx > 0,
                                onClick = { selected = inv },
                            )
                        }
                    }
                }
            }
        }
    }

    selected?.let { inv ->
        val totalText = if (inv.currency.equals("SYP", true) && inv.originalSypTotal != null) {
            PosFormatters.syp(inv.originalSypTotal)
        } else {
            PosFormatters.usd(inv.totalAmount)
        }
        val itemsSummary = if (inv.items.isNotEmpty()) {
            "\n\nالأصناف:\n" + inv.items.joinToString("\n") { "• ${it.productName} ${PosFormatters.ltr("(×${it.quantity})")}" }
        } else ""
        GlasmioAlertDialog(
            visible = true,
            onDismissRequest = { selected = null },
            title = PosFormatters.ltr(inv.invoiceNumber),
            message = "العميل: ${inv.customerName ?: "زبون نقدي"}\nالتاريخ: ${PosFormatters.dateTime(inv.date)}\nالعملة: ${inv.currency}\nالإجمالي: $totalText\nالربح: ${PosFormatters.usd(inv.profit)}$itemsSummary",
            buttons = listOf(GlasmioAlertButtonSpec("إغلاق", { selected = null })),
        )
    }
}

@Composable
private fun PartnersSheet(
    visible: Boolean,
    title: String,
    partners: List<PartnerModel>,
    emptyText: String,
    debtLabel: String,
    onDismiss: () -> Unit,
) {
    val semantic = LocalPosSemanticColors.current
    val listState = rememberLazyListState()
    val totalDebt = partners.sumOf { it.totalDebt }

    GlasmioBottomSheet(
        visible = visible,
        onDismissRequest = onDismiss,
        skipPartiallyExpanded = false,
        topBar = { GlasmioSheetTopToolbar(title = title) },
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
                top = safePadding.calculateTopPadding() + 10.dp,
                bottom = safePadding.calculateBottomPadding() + 24.dp,
            ),
        ) {
            item(key = "partners_summary") {
                PosFrostedCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 22.dp) {
                    Column(Modifier.padding(16.dp)) {
                        SummaryMetricRow(
                            label = debtLabel,
                            value = PosFormatters.usd(totalDebt),
                            valueColor = if (totalDebt > 0) semantic.warning else semantic.success,
                            bold = true,
                        )
                    }
                }
            }
            if (partners.isEmpty()) {
                item(key = "partners_empty") {
                    GlasmioContentUnavailableView(
                        GlasmioContentUnavailableConfiguration.empty(text = emptyText),
                    )
                }
            } else {
                item(key = "partners_list") {
                    GlasmioGroupedList {
                        partners.forEachIndexed { idx, p ->
                            GlasmioListRow(
                                title = p.name,
                                subtitle = if (p.contactInfo.isBlank()) "بدون رقم هاتف" else PosFormatters.ltr(p.contactInfo),
                                detail = PosFormatters.usd(p.totalDebt),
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

@Composable
private fun CashbookSheet(
    visible: Boolean,
    state: PosAppState,
    onDismiss: () -> Unit,
) {
    val semantic = LocalPosSemanticColors.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    var txType by remember(visible) { mutableStateOf("Expense") }
    var txCurrency by remember(visible) { mutableStateOf("USD") }
    var txAmount by remember(visible) { mutableStateOf("") }
    var txDesc by remember(visible) { mutableStateOf("") }
    var saving by remember { mutableStateOf(false) }

    GlasmioBottomSheet(
        visible = visible,
        onDismissRequest = onDismiss,
        skipPartiallyExpanded = true,
        topBar = { GlasmioSheetTopToolbar(title = "الصندوق والحركات المالية") },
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
                top = safePadding.calculateTopPadding() + 10.dp,
                bottom = safePadding.calculateBottomPadding() + 24.dp,
            ),
        ) {
            item(key = "cash_summary") {
                PosFrostedCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 22.dp) {
                    Column(Modifier.padding(16.dp)) {
                        SummaryMetricRow(
                            label = "صافي الرصيد",
                            value = PosFormatters.usd(state.cashBalanceUsd),
                            valueColor = if (state.cashBalanceUsd >= 0) semantic.success else semantic.danger,
                            bold = true,
                        )
                        SummaryMetricRow(
                            label = "المعادل بالليرة",
                            value = PosFormatters.syp(state.cashBalanceUsd * state.exchangeRate),
                        )
                    }
                }
            }

            item(key = "cash_form") {
                PosFrostedCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 24.dp) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = "تسجيل حركة جديدة",
                            style = GlasmioTheme.typography.titleSmall.copy(
                                color = GlasmioTheme.colors.content,
                                fontWeight = FontWeight.Bold,
                            ),
                        )
                        GlasmioSegmentedControl(
                            items = listOf("Income" to "إيراد / قبض", "Expense" to "مصروف / دفع"),
                            selected = txType,
                            onSelected = { txType = it },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        GlasmioSegmentedControl(
                            items = listOf("USD" to "USD", "SYP" to "SYP"),
                            selected = txCurrency,
                            onSelected = { txCurrency = it },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        GlasmioTextField(
                            value = txAmount,
                            onValueChange = { txAmount = it },
                            placeholder = "المبلغ",
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        )
                        GlasmioTextField(
                            value = txDesc,
                            onValueChange = { txDesc = it },
                            placeholder = "البيان / الوصف",
                        )
                        GlasmioButton(
                            onClick = {
                                val amt = txAmount.toDoubleOrNull() ?: 0.0
                                scope.launch {
                                    saving = true
                                    val ok = state.addCashEntry(txType, amt, txCurrency, txDesc)
                                    saving = false
                                    if (ok) {
                                        txAmount = ""
                                        txDesc = ""
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            size = GlasmioButtonSize.Medium,
                            emphasis = GlassEmphasis.Prominent,
                            enabled = !saving,
                        ) {
                            SfIcon("plus.circle.fill", null, tint = GlasmioTheme.colors.content, size = 16.dp)
                            Spacer(Modifier.width(6.dp))
                            Text(if (saving) "جارٍ الحفظ..." else "حفظ الحركة المالية")
                        }
                    }
                }
            }

            if (state.cashTransactions.isNotEmpty()) {
                item(key = "cash_history") {
                    Column {
                        GlasmioCardTitle("آخر الحركات")
                        GlasmioGroupedList {
                            state.cashTransactions.take(25).forEachIndexed { idx, tx ->
                                val isIncome = tx.type.equals("Income", true)
                                val sign = if (isIncome) "+" else "-"
                                val display = if (tx.currency.equals("SYP", true)) PosFormatters.syp(tx.originalAmount) else PosFormatters.usd(tx.originalAmount)
                                GlasmioListRow(
                                    title = tx.description.ifBlank { if (isIncome) "إيراد" else "مصروف" },
                                    subtitle = PosFormatters.dateTime(tx.date),
                                    detail = "${PosFormatters.ltr(sign)}$display",
                                    leading = {
                                        GlassIconBadge(
                                            systemName = if (isIncome) "arrow.down.left" else "arrow.up.right",
                                            tint = if (isIncome) semantic.success else semantic.danger,
                                            background = if (isIncome) semantic.successSoft else semantic.dangerSoft,
                                            sizeDp = 32,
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
}
