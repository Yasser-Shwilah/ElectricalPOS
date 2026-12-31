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
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hassani.electricalpos.electrical_pos_mobile.core.InvoicePrinter
import com.hassani.electricalpos.electrical_pos_mobile.core.PosFormatters
import com.hassani.electricalpos.electrical_pos_mobile.data.CashTransactionModel
import com.hassani.electricalpos.electrical_pos_mobile.data.PosAppState
import com.hassani.electricalpos.electrical_pos_mobile.data.SaleRecord
import com.hassani.electricalpos.electrical_pos_mobile.theme.HassaniLogoEmblem
import com.hassani.electricalpos.electrical_pos_mobile.theme.LocalPosSemanticColors
import com.hassani.electricalpos.electrical_pos_mobile.ui.components.GlassIconBadge
import com.hassani.electricalpos.electrical_pos_mobile.ui.components.GlassStatusPill
import com.hassani.electricalpos.electrical_pos_mobile.ui.components.PosFrostedCard
import com.hassani.electricalpos.electrical_pos_mobile.ui.components.PosGlassInputField
import com.hassani.electricalpos.electrical_pos_mobile.ui.components.PosGlassSearchBar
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

    var showPurchasesSheet by remember { mutableStateOf(false) }
    var showCategoriesSheet by remember { mutableStateOf(false) }
    var showMovementsSheet by remember { mutableStateOf(false) }
    var showCustomersSheet by remember { mutableStateOf(false) }
    var showSuppliersSheet by remember { mutableStateOf(false) }
    var showCashSheet by remember { mutableStateOf(false) }
    var showShopExpensesSheet by remember { mutableStateOf(false) }
    var showReportsSheet by remember { mutableStateOf(false) }
    var showUsersSheet by remember { mutableStateOf(false) }
    var showBackupsSheet by remember { mutableStateOf(false) }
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
                onExpandedChange = {
                    if (it && !menuExpanded) state.haptics.tap()
                    menuExpanded = it
                },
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
                GlasmioMenuItem("تحديث البيانات", { state.haptics.refresh(); state.refreshAllAsync(); close() }, systemName = "arrow.clockwise", backdrop = backdrop)
                GlasmioMenuItem("تعديل سعر الصرف", { state.haptics.sheetOpen(); onOpenExchangeSheet(); close() }, systemName = "arrow.left.arrow.right", backdrop = backdrop)
                GlasmioMenuItem("إعدادات السيرفر", { state.haptics.sheetOpen(); showServerSheet = true; close() }, systemName = "server.rack", backdrop = backdrop)
                GlasmioMenuSeparator()
                GlasmioMenuItem("تسجيل الخروج", { state.haptics.warning(); showLogoutDialog = true; close() }, systemName = "rectangle.portrait.and.arrow.right", destructive = true, backdrop = backdrop)
            }
            Spacer(Modifier.width(8.dp))
            var themeBtnCenter by remember { mutableStateOf<androidx.compose.ui.geometry.Offset?>(null) }
            GlasmioIconButton(
                onClick = { state.toggleTheme(themeBtnCenter) },
                modifier = Modifier.onGloballyPositioned { coords ->
                    themeBtnCenter = coords.boundsInWindow().center
                },
            ) {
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
                        ambientPulse = false,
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
                            text = "الصلاحية: ${if (state.isAdmin) "مدير النظام (Admin)" else "محاسب"}",
                            style = GlasmioTheme.typography.bodySmall.copy(color = colors.secondaryContent, lineHeight = 18.sp),
                        )
                        Spacer(Modifier.height(6.dp))
                        GlassStatusPill(
                            text = when {
                                state.isDemoMode -> "وضع التجربة (كافة الوظائف)"
                                state.settings.connectionMode == com.hassani.electricalpos.electrical_pos_mobile.data.ConnectionMode.TAILSCALE -> "متصل عبر Tailscale المشفّر"
                                else -> "متصل عبر الشبكة المحلية (LAN)"
                            },
                            tint = when {
                                state.isDemoMode -> semantic.warning
                                state.settings.connectionMode == com.hassani.electricalpos.electrical_pos_mobile.data.ConnectionMode.TAILSCALE -> semantic.accent
                                else -> semantic.success
                            },
                            background = when {
                                state.isDemoMode -> semantic.warningSoft
                                state.settings.connectionMode == com.hassani.electricalpos.electrical_pos_mobile.data.ConnectionMode.TAILSCALE -> semantic.accentSoft
                                else -> semantic.successSoft
                            },
                            systemName = when {
                                state.isDemoMode -> "info.circle.fill"
                                state.settings.connectionMode == com.hassani.electricalpos.electrical_pos_mobile.data.ConnectionMode.TAILSCALE -> "lock.shield.fill"
                                else -> "checkmark.seal.fill"
                            },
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
                        onClick = { state.haptics.sheetOpen(); onOpenExchangeSheet() },
                        size = GlasmioButtonSize.Small,
                        emphasis = GlassEmphasis.Prominent,
                    ) {
                        Text("تعديل")
                    }
                }
            }
        }

        item(key = "ops_inventory_group") {
            Column {
                GlasmioCardTitle("العمليات والمخزون")
                GlasmioGroupedList {
                    GlasmioListRow(
                        title = "سجل الفواتير والطباعة",
                        subtitle = "استعراض، طباعة حرارية/PDF، دفعات وحذف",
                        detail = PosFormatters.intCount(state.invoices.size),
                        leading = { GlassIconBadge("doc.text.fill", semantic.accent, semantic.accentSoft, sizeDp = 34) },
                        showTopSeparator = false,
                        onClick = { state.haptics.sheetOpen(); onOpenInvoicesSheet() },
                    )
                    if (state.isAdmin) {
                        GlasmioListRow(
                            title = "المشتريات والتوريد",
                            subtitle = "فواتير الشراء وتوريد المخزون للموردين",
                            detail = PosFormatters.intCount(state.purchases.size),
                            leading = { GlassIconBadge("shippingbox.and.arrow.backward.fill", semantic.warning, semantic.warningSoft, sizeDp = 34) },
                            onClick = { state.haptics.sheetOpen(); showPurchasesSheet = true },
                        )
                    }
                    GlasmioListRow(
                        title = "إدارة التصنيفات",
                        subtitle = "إضافة وتعديل وحذف فئات الأجهزة",
                        detail = PosFormatters.intCount(state.categories.size),
                        leading = { GlassIconBadge("folder.fill", semantic.accent, semantic.accentSoft, sizeDp = 34) },
                        onClick = { state.haptics.sheetOpen(); showCategoriesSheet = true },
                    )
                    GlasmioListRow(
                        title = "سجل حركات المخزون",
                        subtitle = "تتبع البيع والشراء والجرد التفصيلي",
                        detail = PosFormatters.intCount(state.stockMovements.size),
                        leading = { GlassIconBadge("clock.arrow.circlepath", semantic.success, semantic.successSoft, sizeDp = 34) },
                        onClick = { state.haptics.sheetOpen(); showMovementsSheet = true },
                    )
                }
            }
        }

        item(key = "accounts_reports_group") {
            Column {
                GlasmioCardTitle("الحسابات والتقارير")
                GlasmioGroupedList {
                    GlasmioListRow(
                        title = "العملاء والذمم المدينة",
                        subtitle = "إضافة، تعديل، حذف، وتسديد ذمم",
                        detail = PosFormatters.usdCompact(state.totalCustomerDebtUsd),
                        leading = { GlassIconBadge("person.2.fill", semantic.success, semantic.successSoft, sizeDp = 34) },
                        showTopSeparator = false,
                        onClick = { state.haptics.sheetOpen(); showCustomersSheet = true },
                    )
                    GlasmioListRow(
                        title = "الموردون والذمم الدائنة",
                        subtitle = "إدارة الموردين وسداد المستحقات",
                        detail = PosFormatters.usdCompact(state.totalSupplierDebtUsd),
                        leading = { GlassIconBadge("shippingbox.fill", semantic.warning, semantic.warningSoft, sizeDp = 34) },
                        onClick = { state.haptics.sheetOpen(); showSuppliersSheet = true },
                    )
                    GlasmioListRow(
                        title = "الصندوق والحركات المالية",
                        subtitle = "الرصيد: ${PosFormatters.usdCompact(state.cashBalanceUsd)} (إضافة / تعديل / حذف)",
                        leading = { GlassIconBadge("banknote.fill", semantic.accent, semantic.accentSoft, sizeDp = 34) },
                        onClick = { state.haptics.sheetOpen(); showCashSheet = true },
                    )
                    if (state.isAdmin) {
                        GlasmioListRow(
                            title = "مصاريف المحل التشغيلية",
                            subtitle = "إيجار، رواتب، كهرباء، نقل — مع التحقق من الرصيد",
                            detail = PosFormatters.intCount(state.shopExpenses.size),
                            leading = { GlassIconBadge("creditcard.fill", semantic.danger, semantic.dangerSoft, sizeDp = 34) },
                            onClick = { state.haptics.sheetOpen(); showShopExpensesSheet = true },
                        )
                    }
                    GlasmioListRow(
                        title = "التقارير المالية المفصّلة",
                        subtitle = "اليوم / الأسبوع / الشهر / السنة + طباعة PDF",
                        leading = { GlassIconBadge("chart.bar.xaxis", semantic.accent, semantic.accentSoft, sizeDp = 34) },
                        onClick = { state.haptics.sheetOpen(); showReportsSheet = true },
                    )
                }
            }
        }

        if (state.isAdmin) {
            item(key = "admin_system_group") {
                Column {
                    GlasmioCardTitle("الإدارة والنظام")
                    GlasmioGroupedList {
                        GlasmioListRow(
                            title = "المستخدمون والصلاحيات",
                            subtitle = "إضافة حسابات وتغيير كلمات المرور",
                            detail = PosFormatters.intCount(state.users.size),
                            leading = { GlassIconBadge("person.badge.key.fill", semantic.accent, semantic.accentSoft, sizeDp = 34) },
                            showTopSeparator = false,
                            onClick = { state.haptics.sheetOpen(); showUsersSheet = true },
                        )
                        GlasmioListRow(
                            title = "النسخ الاحتياطي (SQL Server)",
                            subtitle = "إنشاء وإدارة نسخ قاعدة البيانات",
                            detail = PosFormatters.intCount(state.backups.size),
                            leading = { GlassIconBadge("externaldrive.fill", semantic.success, semantic.successSoft, sizeDp = 34) },
                            onClick = { state.haptics.sheetOpen(); showBackupsSheet = true },
                        )
                    }
                }
            }
        }

        item(key = "glasmio_prefs") {
            Column {
                GlasmioPreferenceGroupTitle("مظهر Glasmio والزجاج السائل")
                GlasmioGroupedList {
                    com.hassani.electricalpos.electrical_pos_mobile.ui.components.ThemeModeSelectorRow(
                        selectedMode = state.settings.themeMode,
                        effectiveIsDark = state.effectiveIsDark,
                        onSelectMode = { mode, origin ->
                            state.requestThemeMode(mode, origin)
                        },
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
                        icon = { GlassIconBadge("square.grid.2x2", semantic.accent, semantic.accentSoft, sizeDp = 32) },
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
                                onValueChange = { v ->
                                    state.updateSettings { it.copy(glassDiffusion = v) }
                                },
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
                GlasmioCardTitle("الاتصال والحساب (LAN / Tailscale)")
                GlasmioGroupedList {
                    GlasmioListRow(
                        title = if (state.settings.connectionMode == com.hassani.electricalpos.electrical_pos_mobile.data.ConnectionMode.TAILSCALE) {
                            "التبديل السريع إلى الشبكة المحلية (LAN)"
                        } else {
                            "التبديل السريع إلى Tailscale عن بُعد"
                        },
                        subtitle = if (state.settings.connectionMode == com.hassani.electricalpos.electrical_pos_mobile.data.ConnectionMode.TAILSCALE) {
                            PosFormatters.ltr(state.settings.lanUrl)
                        } else {
                            PosFormatters.ltr(state.settings.tailscaleUrl)
                        },
                        leading = { GlassIconBadge("lock.shield.fill", semantic.accent, semantic.accentSoft, sizeDp = 34) },
                        showTopSeparator = false,
                        onClick = {
                            val next = if (state.settings.connectionMode == com.hassani.electricalpos.electrical_pos_mobile.data.ConnectionMode.TAILSCALE) {
                                com.hassani.electricalpos.electrical_pos_mobile.data.ConnectionMode.LAN
                            } else {
                                com.hassani.electricalpos.electrical_pos_mobile.data.ConnectionMode.TAILSCALE
                            }
                            state.switchConnectionMode(next)
                        },
                    )
                    GlasmioListRow(
                        title = "إعدادات السيرفر و Tailscale",
                        subtitle = PosFormatters.ltr(state.settings.activeServerUrl),
                        leading = { GlassIconBadge("server.rack", semantic.success, semantic.successSoft, sizeDp = 34) },
                        onClick = { state.haptics.sheetOpen(); showServerSheet = true },
                    )
                    GlasmioListRow(
                        title = "تسجيل الخروج",
                        titleColor = semantic.danger,
                        leading = { GlassIconBadge("rectangle.portrait.and.arrow.right", semantic.danger, semantic.dangerSoft, sizeDp = 34) },
                        showDisclosure = false,
                        onClick = { state.haptics.warning(); showLogoutDialog = true },
                    )
                }
            }
        }
    }

    PurchasesSheet(visible = showPurchasesSheet, state = state, onDismiss = { state.haptics.sheetDismiss(); showPurchasesSheet = false })
    CategoriesSheet(visible = showCategoriesSheet, state = state, onDismiss = { state.haptics.sheetDismiss(); showCategoriesSheet = false })
    StockMovementsSheet(visible = showMovementsSheet, filterProduct = null, state = state, onDismiss = { state.haptics.sheetDismiss(); showMovementsSheet = false })
    PartnersManagementSheet(visible = showCustomersSheet, isCustomer = true, state = state, onDismiss = { state.haptics.sheetDismiss(); showCustomersSheet = false })
    PartnersManagementSheet(visible = showSuppliersSheet, isCustomer = false, state = state, onDismiss = { state.haptics.sheetDismiss(); showSuppliersSheet = false })
    CashbookSheet(visible = showCashSheet, state = state, onDismiss = { state.haptics.sheetDismiss(); showCashSheet = false })
    ShopExpensesSheet(visible = showShopExpensesSheet, state = state, onDismiss = { showShopExpensesSheet = false })
    ReportsSheet(visible = showReportsSheet, state = state, onDismiss = { state.haptics.sheetDismiss(); showReportsSheet = false })
    UsersSheet(visible = showUsersSheet, state = state, onDismiss = { state.haptics.sheetDismiss(); showUsersSheet = false })
    BackupsSheet(visible = showBackupsSheet, state = state, onDismiss = { state.haptics.sheetDismiss(); showBackupsSheet = false })
    ServerConfigSheet(visible = showServerSheet, state = state, onDismiss = { showServerSheet = false })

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
            PosGlassInputField(
                value = input,
                onValueChange = { input = it },
                placeholder = "11500",
                label = "سعر الصرف (ل.س لكل 1$)",
                leadingSystemName = "arrow.left.arrow.right",
                isLtr = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                onFocusTick = { state.haptics.focus() },
                onClearClick = { state.haptics.tap() },
            )
            GlasmioButton(
                onClick = {
                    state.haptics.tap()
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
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    var searchQuery by remember(visible) { mutableStateOf(TextFieldValue()) }
    var selected by remember { mutableStateOf<SaleRecord?>(null) }
    var deleteTarget by remember { mutableStateOf<SaleRecord?>(null) }

    val filtered = remember(state.invoices.size, searchQuery.text, state.invoices.toList()) {
        val q = searchQuery.text.trim().lowercase()
        if (q.isEmpty()) state.invoices.toList()
        else state.invoices.filter {
            it.invoiceNumber.lowercase().contains(q) || (it.customerName?.lowercase()?.contains(q) == true)
        }
    }

    GlasmioBottomSheet(
        visible = visible,
        onDismissRequest = onDismiss,
        skipPartiallyExpanded = true,
        topBar = { GlasmioSheetTopToolbar(title = "سجل الفواتير والطباعة") },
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
            item(key = "inv_search") {
                PosGlassSearchBar(
                    query = searchQuery,
                    onQueryChange = { searchQuery = it },
                    placeholder = "ابحث برقم الفاتورة أو اسم العميل...",
                    onFocusTick = { state.haptics.focus() },
                    onClearClick = { state.haptics.tap() },
                )
            }

            if (filtered.isEmpty()) {
                item(key = "inv_empty") {
                    GlasmioContentUnavailableView(
                        GlasmioContentUnavailableConfiguration.empty(
                            text = "لا توجد فواتير مطابقة",
                            secondaryText = "ستظهر الفواتير المصدرة من نقطة البيع هنا.",
                        ),
                    )
                }
            } else {
                item(key = "inv_group") {
                    GlasmioGroupedList {
                        filtered.forEachIndexed { idx, inv ->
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
                                onClick = { state.haptics.sheetOpen(); selected = inv },
                            )
                        }
                    }
                }
            }
        }
    }

    selected?.let { inv ->
        var payAmt by remember(inv.id) { mutableStateOf("") }
        var payCurrency by remember(inv.id) { mutableStateOf("USD") }
        var savingPay by remember { mutableStateOf(false) }

        val totalText = if (inv.currency.equals("SYP", true) && inv.originalSypTotal != null) {
            PosFormatters.syp(inv.originalSypTotal)
        } else {
            PosFormatters.usd(inv.totalAmount)
        }

        GlasmioBottomSheet(
            visible = true,
            onDismissRequest = { selected = null },
            skipPartiallyExpanded = true,
            topBar = { GlasmioSheetTopToolbar(title = PosFormatters.ltr(inv.invoiceNumber)) },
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
                item(key = "inv_det_sum") {
                    PosFrostedCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 22.dp) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            SummaryMetricRow("العميل", inv.customerName ?: "زبون نقدي")
                            SummaryMetricRow("التاريخ", PosFormatters.dateTime(inv.date))
                            SummaryMetricRow("العملة", inv.currency)
                            if (inv.discount > 0) SummaryMetricRow("الخصم", PosFormatters.usd(inv.discount))
                            SummaryMetricRow("الإجمالي", totalText, semantic.accent, bold = true)
                            SummaryMetricRow("صافي الربح", PosFormatters.usd(inv.profit), semantic.success)
                        }
                    }
                }

                if (inv.items.isNotEmpty()) {
                    val isSypInv = inv.currency.equals("SYP", true)
                    val invRate = inv.exchangeRateAtSale ?: state.exchangeRate
                    item(key = "inv_det_items") {
                        Column {
                            GlasmioCardTitle("الأصناف")
                            GlasmioGroupedList {
                                inv.items.forEachIndexed { idx, it ->
                                    val unitStr = when {
                                        isSypInv && it.originalSypUnitPrice != null -> PosFormatters.syp(it.originalSypUnitPrice)
                                        isSypInv && invRate > 0 -> PosFormatters.syp(it.unitPrice * invRate)
                                        else -> PosFormatters.usd(it.unitPrice)
                                    }
                                    val discVal = when {
                                        isSypInv && it.originalSypDiscountAmount != null -> com.hassani.electricalpos.electrical_pos_mobile.core.MoneyMath.roundSypWhole(it.originalSypDiscountAmount)
                                        isSypInv && invRate > 0 -> com.hassani.electricalpos.electrical_pos_mobile.core.MoneyMath.roundSypWhole(com.hassani.electricalpos.electrical_pos_mobile.core.MoneyMath.usdToSyp(it.discountAmount, invRate))
                                        else -> it.discountAmount
                                    }
                                    val grossVal = when {
                                        isSypInv && it.originalSypTotalPrice != null -> com.hassani.electricalpos.electrical_pos_mobile.core.MoneyMath.roundSypWhole(it.originalSypTotalPrice)
                                        isSypInv && invRate > 0 -> com.hassani.electricalpos.electrical_pos_mobile.core.MoneyMath.roundSypWhole(com.hassani.electricalpos.electrical_pos_mobile.core.MoneyMath.usdToSyp(it.totalPrice, invRate))
                                        else -> it.totalPrice
                                    }
                                    val netVal = (grossVal - discVal).coerceAtLeast(0.0)
                                    val discSuffix = if (discVal > 0.0) {
                                        val dStr = if (isSypInv) PosFormatters.syp(discVal) else PosFormatters.usd(discVal)
                                        " • خصم $dStr"
                                    } else ""
                                    GlasmioListRow(
                                        title = it.productName,
                                        subtitle = PosFormatters.qtyTimesPrice(it.quantity, unitStr) + discSuffix,
                                        detail = if (isSypInv) PosFormatters.syp(netVal) else PosFormatters.usd(netVal),
                                        showTopSeparator = idx > 0,
                                        showDisclosure = false,
                                    )
                                }
                            }
                        }
                    }
                }

                item(key = "inv_det_actions") {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        GlasmioButton(
                            onClick = {
                                state.haptics.success()
                                InvoicePrinter.printSaleInvoice(context, inv, state.exchangeRate)
                            },
                            modifier = Modifier.weight(1f),
                            size = GlasmioButtonSize.Medium,
                            emphasis = GlassEmphasis.Prominent,
                        ) {
                            SfIcon("printer.fill", null, tint = androidx.compose.ui.graphics.Color.White, size = 15.dp)
                            Spacer(Modifier.width(6.dp))
                            Text("طباعة PDF", maxLines = 1, softWrap = false, color = androidx.compose.ui.graphics.Color.White)
                        }
                        GlasmioButton(
                            onClick = {
                                state.haptics.tap()
                                InvoicePrinter.shareSaleText(context, inv, state.exchangeRate)
                            },
                            modifier = Modifier.weight(1f),
                            size = GlasmioButtonSize.Medium,
                        ) {
                            SfIcon("square.and.arrow.up", null, tint = GlasmioTheme.colors.content, size = 15.dp)
                            Spacer(Modifier.width(6.dp))
                            Text("مشاركة")
                        }
                    }
                }

                item(key = "inv_det_pay") {
                    PosFrostedCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 22.dp) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                "تسجيل دفعة عميل على الفاتورة",
                                style = GlasmioTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, color = GlasmioTheme.colors.content),
                            )
                            GlasmioSegmentedControl(
                                items = listOf("USD" to "USD", "SYP" to "SYP"),
                                selected = payCurrency,
                                onSelected = { state.haptics.selection(); payCurrency = it },
                                modifier = Modifier.fillMaxWidth(),
                            )
                            PosGlassInputField(
                                value = payAmt,
                                onValueChange = { payAmt = it },
                                placeholder = "مبلغ الدفعة",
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
                                        savingPay = true
                                        val ok = state.recordSalePayment(inv, payAmt.toDoubleOrNull() ?: 0.0, payCurrency)
                                        savingPay = false
                                        if (ok) payAmt = ""
                                    }
                                },
                                modifier = Modifier.fillMaxWidth(),
                                size = GlasmioButtonSize.Medium,
                                enabled = !savingPay,
                            ) { Text(if (savingPay) "جارٍ التسجيل..." else "حفظ الدفعة") }
                        }
                    }
                }

                if (state.isAdmin) {
                    item(key = "inv_det_del") {
                        GlasmioButton(
                            onClick = { state.haptics.warning(); deleteTarget = inv; selected = null },
                            modifier = Modifier.fillMaxWidth(),
                            size = GlasmioButtonSize.Medium,
                        ) { Text("حذف الفاتورة وإرجاع المخزون", color = semantic.danger) }
                    }
                }
            }
        }
    }

    deleteTarget?.let { inv ->
        GlasmioAlertDialog(
            visible = true,
            onDismissRequest = { deleteTarget = null },
            title = "حذف ${inv.invoiceNumber}؟",
            message = "سيتم إرجاع الكميات إلى المخزون وحذف حركة الصندوق المرتبطة.",
            buttons = listOf(
                GlasmioAlertButtonSpec("إلغاء", { deleteTarget = null }, role = GlasmioAlertButtonRole.Cancel),
                GlasmioAlertButtonSpec(
                    label = "حذف",
                    onClick = { state.haptics.destructive(); scope.launch { state.deleteInvoice(inv) }; deleteTarget = null },
                    role = GlasmioAlertButtonRole.Destructive,
                ),
            ),
        )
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

    var editingTx by remember(visible) { mutableStateOf<CashTransactionModel?>(null) }
    var txType by remember(visible, editingTx?.id) { mutableStateOf(editingTx?.type ?: "Expense") }
    var txCurrency by remember(visible, editingTx?.id) { mutableStateOf(editingTx?.currency ?: "USD") }
    var txAmount by remember(visible, editingTx?.id) { mutableStateOf(editingTx?.originalAmount?.toString().orEmpty()) }
    var txDesc by remember(visible, editingTx?.id) { mutableStateOf(editingTx?.description.orEmpty()) }
    var deleteTarget by remember { mutableStateOf<CashTransactionModel?>(null) }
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
                            text = if (editingTx == null) "تسجيل حركة جديدة" else "تعديل الحركة المالية",
                            style = GlasmioTheme.typography.titleSmall.copy(
                                color = GlasmioTheme.colors.content,
                                fontWeight = FontWeight.Bold,
                            ),
                        )
                        GlasmioSegmentedControl(
                            items = listOf("Income" to "إيراد / قبض", "Expense" to "مصروف / دفع"),
                            selected = txType,
                            onSelected = { state.haptics.selection(); txType = it },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        GlasmioSegmentedControl(
                            items = listOf("USD" to "USD", "SYP" to "SYP"),
                            selected = txCurrency,
                            onSelected = { state.haptics.selection(); txCurrency = it },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        PosGlassInputField(
                            value = txAmount,
                            onValueChange = { txAmount = it },
                            placeholder = "المبلغ",
                            leadingSystemName = "banknote.fill",
                            isLtr = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            onFocusTick = { state.haptics.focus() },
                            onClearClick = { state.haptics.tap() },
                        )
                        PosGlassInputField(
                            value = txDesc,
                            onValueChange = { txDesc = it },
                            placeholder = "البيان / الوصف",
                            leadingSystemName = "note.text",
                            onFocusTick = { state.haptics.focus() },
                            onClearClick = { state.haptics.tap() },
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (editingTx != null) {
                                GlasmioButton(
                                    onClick = { state.haptics.tap(); editingTx = null },
                                    modifier = Modifier.weight(0.55f),
                                    size = GlasmioButtonSize.Medium,
                                ) { Text("إلغاء") }
                                GlasmioButton(
                                    onClick = {
                                        state.haptics.warning()
                                        deleteTarget = editingTx
                                        editingTx = null
                                    },
                                    modifier = Modifier.weight(0.55f),
                                    size = GlasmioButtonSize.Medium,
                                ) { Text("حذف", color = semantic.danger) }
                            }
                            GlasmioButton(
                                onClick = {
                                    state.haptics.tap()
                                    val amt = txAmount.toDoubleOrNull() ?: 0.0
                                    scope.launch {
                                        saving = true
                                        val ok = state.saveCashEntry(editingTx?.id, txType, amt, txCurrency, txDesc)
                                        saving = false
                                        if (ok) {
                                            editingTx = null
                                            txAmount = ""
                                            txDesc = ""
                                        }
                                    }
                                },
                                modifier = Modifier.weight(1f),
                                size = GlasmioButtonSize.Medium,
                                emphasis = GlassEmphasis.Prominent,
                                enabled = !saving,
                            ) {
                                Text(if (saving) "جارٍ الحفظ..." else if (editingTx == null) "حفظ الحركة" else "تحديث")
                            }
                        }
                    }
                }
            }

            if (state.cashTransactions.isNotEmpty()) {
                item(key = "cash_history") {
                    Column {
                        GlasmioCardTitle("آخر الحركات (اضغط للتعديل أو الحذف)")
                        GlasmioGroupedList {
                            state.cashTransactions.take(40).forEachIndexed { idx, tx ->
                                val isIncome = tx.isIncome
                                val sign = if (isIncome) "+" else "-"
                                val display = if (tx.currency.equals("SYP", true)) PosFormatters.syp(tx.originalAmount) else PosFormatters.usd(tx.originalAmount)
                                val sub = listOfNotNull(
                                    tx.expenseCategory,
                                    PosFormatters.dateTime(tx.date),
                                ).joinToString(" • ")
                                GlasmioListRow(
                                    title = tx.description.ifBlank { if (isIncome) "إيراد" else "مصروف" },
                                    subtitle = sub,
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
                                    onClick = { state.haptics.selection(); editingTx = tx },
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    deleteTarget?.let { tx ->
        GlasmioAlertDialog(
            visible = true,
            onDismissRequest = { deleteTarget = null },
            title = "حذف الحركة المالية؟",
            message = "هل تريد حذف «${tx.description}»؟",
            buttons = listOf(
                GlasmioAlertButtonSpec("إلغاء", { deleteTarget = null }, role = GlasmioAlertButtonRole.Cancel),
                GlasmioAlertButtonSpec(
                    label = "حذف",
                    onClick = { scope.launch { state.deleteCashEntry(tx) }; deleteTarget = null },
                    role = GlasmioAlertButtonRole.Destructive,
                ),
            ),
        )
    }
}
