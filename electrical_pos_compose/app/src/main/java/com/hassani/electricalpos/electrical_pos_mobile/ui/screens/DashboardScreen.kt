package com.hassani.electricalpos.electrical_pos_mobile.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hassani.electricalpos.electrical_pos_mobile.core.AdvisorDrillAction
import com.hassani.electricalpos.electrical_pos_mobile.core.AdvisorSeverity
import com.hassani.electricalpos.electrical_pos_mobile.core.AnalyticsInsight
import com.hassani.electricalpos.electrical_pos_mobile.core.AnalyticsPeriod
import com.hassani.electricalpos.electrical_pos_mobile.core.DashboardAnalyticsEngine
import com.hassani.electricalpos.electrical_pos_mobile.core.DashboardCurrency
import com.hassani.electricalpos.electrical_pos_mobile.core.InsightDrillTarget
import com.hassani.electricalpos.electrical_pos_mobile.core.InsightSeverity
import com.hassani.electricalpos.electrical_pos_mobile.core.KpiMetricKey
import com.hassani.electricalpos.electrical_pos_mobile.core.MetricDelta
import com.hassani.electricalpos.electrical_pos_mobile.core.MoneyMath
import com.hassani.electricalpos.electrical_pos_mobile.core.PosFormatters
import com.hassani.electricalpos.electrical_pos_mobile.core.RankingSort
import com.hassani.electricalpos.electrical_pos_mobile.core.SmartAdvisorEngine
import com.hassani.electricalpos.electrical_pos_mobile.core.TrendGranularity
import com.hassani.electricalpos.electrical_pos_mobile.data.AppTab
import com.hassani.electricalpos.electrical_pos_mobile.data.ChartPoint
import com.hassani.electricalpos.electrical_pos_mobile.data.PosAppState
import com.hassani.electricalpos.electrical_pos_mobile.data.ProductModel
import com.hassani.electricalpos.electrical_pos_mobile.data.ReportSummaryModel
import com.hassani.electricalpos.electrical_pos_mobile.theme.HassaniLogoEmblem
import com.hassani.electricalpos.electrical_pos_mobile.theme.LocalPosSemanticColors
import com.hassani.electricalpos.electrical_pos_mobile.theme.PosRadii
import com.hassani.electricalpos.electrical_pos_mobile.theme.PosSpacing
import com.hassani.electricalpos.electrical_pos_mobile.ui.charts.InteractiveCategoryDonutChart
import com.hassani.electricalpos.electrical_pos_mobile.ui.charts.InteractiveHorizontalRankingChart
import com.hassani.electricalpos.electrical_pos_mobile.ui.charts.InteractiveMonthlyBarChart
import com.hassani.electricalpos.electrical_pos_mobile.ui.charts.InteractiveTrendChart
import com.hassani.electricalpos.electrical_pos_mobile.ui.charts.RankingBarRow
import com.hassani.electricalpos.electrical_pos_mobile.ui.components.AdvisorPrismAvatar
import com.hassani.electricalpos.electrical_pos_mobile.ui.components.AnimatedCountText
import com.hassani.electricalpos.electrical_pos_mobile.ui.components.AnimatedMoneyText
import com.hassani.electricalpos.electrical_pos_mobile.ui.components.BiDeltaPill
import com.hassani.electricalpos.electrical_pos_mobile.ui.components.BiPressCard
import com.hassani.electricalpos.electrical_pos_mobile.ui.components.BiStaggeredEntrance
import com.hassani.electricalpos.electrical_pos_mobile.ui.components.DashboardSkeletonSection
import com.hassani.electricalpos.electrical_pos_mobile.ui.components.GlassIconBadge
import com.hassani.electricalpos.electrical_pos_mobile.ui.components.GlassStatusPill
import com.hassani.electricalpos.electrical_pos_mobile.ui.components.PosErrorRetryCard
import com.hassani.electricalpos.electrical_pos_mobile.ui.components.PosFrostedCard
import com.hassani.electricalpos.electrical_pos_mobile.ui.components.PosGlassChip
import com.hassani.electricalpos.electrical_pos_mobile.ui.components.PosGlassSearchBar
import com.hassani.electricalpos.electrical_pos_mobile.ui.components.PosGlassSegmentedTabs
import com.hassani.electricalpos.electrical_pos_mobile.ui.components.PosPinnedGlassListPage
import com.hassani.electricalpos.electrical_pos_mobile.ui.components.rememberDelayedSkeletonVisibility
import com.kyant.capsule.ContinuousRoundedRectangle
import io.github.neoruaa.glasmio.core.GlasmioTheme
import io.github.neoruaa.glasmio.glass.GlasmioToolbarActionStyle
import io.github.neoruaa.glasmio.icons.SfIcon
import io.github.neoruaa.glasmio.scaffold.GlasmioPullToRefreshBox
import io.github.neoruaa.glasmio.ui.GlasmioCardTitle
import io.github.neoruaa.glasmio.ui.GlasmioGroupedList
import io.github.neoruaa.glasmio.ui.GlasmioIconButton
import io.github.neoruaa.glasmio.ui.GlasmioListRow
import io.github.neoruaa.glasmio.ui.GlasmioMenu
import io.github.neoruaa.glasmio.ui.GlasmioMenuItem
import io.github.neoruaa.glasmio.ui.GlasmioMenuSeparator
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import java.util.Date

private enum class DashboardSection(val label: String) {
    OVERVIEW("نظرة عامة"),
    ANALYTICS("التحليلات"),
    INSIGHTS("الرؤى"),
}

@Composable
fun DashboardScreen(
    state: PosAppState,
    listState: LazyListState,
    bottomPadding: Dp,
    onOpenExchangeSheet: () -> Unit,
    onOpenInvoicesSheet: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = GlasmioTheme.colors
    val semantic = LocalPosSemanticColors.current
    val scope = rememberCoroutineScope()
    val dash = state.dashboard

    var menuExpanded by remember { mutableStateOf(false) }
    var activeSection by rememberSaveable { mutableStateOf(DashboardSection.OVERVIEW) }
    var selectedPeriod by rememberSaveable { mutableStateOf(AnalyticsPeriod.TODAY) }
    var displayCurrency by rememberSaveable { mutableStateOf(DashboardCurrency.USD) }
    var compareEnabled by rememberSaveable { mutableStateOf(true) }
    var trendGranularity by rememberSaveable { mutableStateOf(TrendGranularity.DAILY) }
    var customFromMillis by rememberSaveable { mutableStateOf(System.currentTimeMillis() - 6L * 86_400_000L) }
    var customToMillis by rememberSaveable { mutableStateOf(System.currentTimeMillis()) }

    var productQuery by remember { mutableStateOf(TextFieldValue()) }
    var productSort by remember { mutableStateOf(RankingSort.VALUE_DESC) }

    // Drill-down sheet states
    var selectedKpiSheet by remember { mutableStateOf<KpiMetricKey?>(null) }
    var selectedMonthInfo by remember { mutableStateOf<Pair<Int, ChartPoint>?>(null) }
    var selectedCategorySheet by remember { mutableStateOf<String?>(null) }
    var selectedProductSheet by remember { mutableStateOf<ProductModel?>(null) }
    var showCustomDateSheet by remember { mutableStateOf(false) }
    var showAdvisorSheet by remember { mutableStateOf(false) }
    var showAdvisorExpenses by remember { mutableStateOf(false) }
    var showAdvisorCustomers by remember { mutableStateOf(false) }
    var showAdvisorSuppliers by remember { mutableStateOf(false) }
    var showAdvisorBackups by remember { mutableStateOf(false) }

    // Authoritative server reports (non-demo Admin) cached per (period, customRange, compare)
    var curServerReport by remember { mutableStateOf<ReportSummaryModel?>(null) }
    var prevServerReport by remember { mutableStateOf<ReportSummaryModel?>(null) }
    var isReportLoading by remember { mutableStateOf(false) }
    var yearLoading by remember { mutableStateOf(false) }

    val window = remember(selectedPeriod, customFromMillis, customToMillis) {
        DashboardAnalyticsEngine.resolveWindow(
            period = selectedPeriod,
            customFrom = Date(customFromMillis),
            customTo = Date(customToMillis),
        )
    }

    LaunchedEffect(
        selectedPeriod,
        customFromMillis,
        customToMillis,
        compareEnabled,
        state.isDemoMode,
        state.isAdmin,
        state.lastSyncedAt,
    ) {
        if (!state.isAdmin && !state.isDemoMode) {
            curServerReport = null
            prevServerReport = null
            return@LaunchedEffect
        }
        isReportLoading = true
        try {
            val curDef = async { runCatching { state.buildReportSummary(window.from, window.to) }.getOrNull() }
            val prevDef = if (compareEnabled) {
                async { runCatching { state.buildReportSummary(window.prevFrom, window.prevTo) }.getOrNull() }
            } else null
            curServerReport = curDef.await()
            prevServerReport = prevDef?.await()
        } finally {
            isReportLoading = false
        }
    }

    val rate = if (MoneyMath.isPositiveFinite(state.exchangeRate)) state.exchangeRate else 11_500.0

    val advisorBrief = remember(
        dash,
        state.lastSyncedAt,
        state.products.size,
        state.invoices.size,
        state.purchases.size,
        state.customers.size,
        state.suppliers.size,
        state.cashTransactions.size,
        state.shopExpenses.size,
        state.backups.size,
        displayCurrency,
        rate,
    ) {
        SmartAdvisorEngine.buildBrief(
            dashboard = dash,
            products = state.products,
            invoices = state.invoices,
            purchases = state.purchases,
            customers = state.customers,
            suppliers = state.suppliers,
            cashTransactions = state.cashTransactions,
            shopExpenses = state.shopExpenses,
            backups = state.backups,
            currency = displayCurrency,
            exchangeRate = rate,
        )
    }

    val kpiSnapshot = remember(
        selectedPeriod,
        window,
        dash,
        curServerReport,
        prevServerReport,
        state.invoices.size,
        state.purchases.size,
        state.cashTransactions.size,
        state.shopExpenses.size,
    ) {
        DashboardAnalyticsEngine.buildKpiSnapshot(
            period = selectedPeriod,
            window = window,
            dashboard = dash,
            serverReport = curServerReport,
            prevServerReport = if (compareEnabled) prevServerReport else null,
            invoices = state.invoices,
            purchases = state.purchases,
            cashTransactions = state.cashTransactions,
            shopExpenses = state.shopExpenses,
        )
    }

    val trendPoints = remember(
        trendGranularity,
        dash,
        state.invoices.size,
        state.purchases.size,
        state.cashTransactions.size,
        state.shopExpenses.size,
    ) {
        DashboardAnalyticsEngine.buildTrendSeries(
            granularity = trendGranularity,
            dashboard = dash,
            invoices = state.invoices,
            purchases = state.purchases,
            cashTransactions = state.cashTransactions,
            shopExpenses = state.shopExpenses,
        )
    }

    val productRanking = remember(
        state.productsRevision,
        state.products.size,
        state.invoices.size,
        dash,
        productSort,
        productQuery.text,
    ) {
        DashboardAnalyticsEngine.buildProductPerformance(
            products = state.products,
            invoices = state.invoices,
            dashboard = dash,
            sort = productSort,
            query = productQuery.text,
        )
    }

    val insights = remember(
        kpiSnapshot,
        selectedPeriod,
        dash,
        state.productsRevision,
        state.invoices.size,
        displayCurrency,
        rate,
    ) {
        DashboardAnalyticsEngine.generateInsights(
            kpi = kpiSnapshot,
            period = selectedPeriod,
            dashboard = dash,
            products = state.products,
            invoices = state.invoices,
            currency = displayCurrency,
            exchangeRate = rate,
        )
    }

    val handleInsightAction: (AnalyticsInsight) -> Unit = { insight ->
        state.haptics.selection()
        when (insight.target) {
            InsightDrillTarget.SALES -> selectedKpiSheet = KpiMetricKey.REVENUE
            InsightDrillTarget.PROFIT -> selectedKpiSheet = KpiMetricKey.GROSS_PROFIT
            InsightDrillTarget.EXPENSES, InsightDrillTarget.PURCHASES -> selectedKpiSheet = KpiMetricKey.EXPENSES_AND_PURCHASES
            InsightDrillTarget.INVENTORY_ALERTS -> selectedKpiSheet = KpiMetricKey.INVENTORY_ALERTS
            InsightDrillTarget.CATEGORY -> selectedCategorySheet = insight.targetName
            InsightDrillTarget.PRODUCT -> {
                val found = state.products.firstOrNull { it.name == insight.targetName }
                if (found != null) selectedProductSheet = found else selectedKpiSheet = KpiMetricKey.INVENTORY_ALERTS
            }
        }
    }

    val secondaryCurrency = if (displayCurrency == DashboardCurrency.USD) DashboardCurrency.SYP else DashboardCurrency.USD

    GlasmioPullToRefreshBox(
        isRefreshing = state.isRefreshing,
        onRefresh = {
            state.haptics.refresh()
            state.refreshAllAsync()
        },
        indicatorPadding = PaddingValues(top = 64.dp),
        modifier = modifier.fillMaxSize(),
    ) {
        PosPinnedGlassListPage(
            title = "الحاج حساني",
            subtitle = when {
                state.isDemoMode -> "وضع التجربة • بيانات محاكاة"
                kpiSnapshot.isAuthoritativeServer -> "ذكاء الأعمال • بيانات موثقة"
                else -> "لوحة الإدارة والمؤشرات"
            },
            listState = listState,
            bottomPadding = bottomPadding,
            actionsStyle = GlasmioToolbarActionStyle.Separated,
            verticalArrangement = Arrangement.spacedBy(14.dp),
            actions = {
                var menuBtnCenter by remember { mutableStateOf<Offset?>(null) }
                var themeBtnCenter by remember { mutableStateOf<Offset?>(null) }
                GlasmioMenu(
                    expanded = menuExpanded,
                    onExpandedChange = {
                        if (it && !menuExpanded) state.haptics.tap()
                        menuExpanded = it
                    },
                    itemCount = 6,
                    separatorCount = 1,
                    reserveCheckmarkSpace = true,
                    anchor = { open ->
                        GlasmioIconButton(
                            onClick = open,
                            modifier = Modifier.onGloballyPositioned { coords ->
                                menuBtnCenter = coords.boundsInWindow().center
                            },
                        ) {
                            SfIcon(
                                systemName = "ellipsis",
                                contentDescription = "خيارات لوحة التحكم",
                                tint = colors.content,
                                size = 18.dp,
                            )
                        }
                    },
                ) { backdrop, close ->
                    GlasmioMenuItem(
                        title = "الوضع الداكن",
                        onClick = {
                            close()
                            state.toggleTheme(menuBtnCenter)
                        },
                        checked = state.effectiveIsDark,
                        systemName = "moon.stars",
                        backdrop = backdrop,
                    )
                    GlasmioMenuItem(
                        title = "وضع المقارنة بالفترة السابقة",
                        onClick = {
                            state.haptics.selection()
                            compareEnabled = !compareEnabled
                            close()
                        },
                        checked = compareEnabled,
                        systemName = "arrow.left.arrow.right.square",
                        backdrop = backdrop,
                    )
                    GlasmioMenuSeparator()
                    GlasmioMenuItem(
                        title = "تحديث البيانات",
                        onClick = { state.haptics.refresh(); state.refreshAllAsync(); close() },
                        systemName = "arrow.clockwise",
                        backdrop = backdrop,
                    )
                    GlasmioMenuItem(
                        title = "تعديل سعر الصرف",
                        onClick = { state.haptics.sheetOpen(); onOpenExchangeSheet(); close() },
                        systemName = "arrow.left.arrow.right",
                        backdrop = backdrop,
                    )
                    GlasmioMenuItem(
                        title = "سجل الفواتير",
                        onClick = { state.haptics.sheetOpen(); onOpenInvoicesSheet(); close() },
                        systemName = "doc.text",
                        backdrop = backdrop,
                    )
                    GlasmioMenuItem(
                        title = "فاتورة بيع جديدة",
                        onClick = { state.haptics.tabSwitch(); state.activeTab = AppTab.Pos; close() },
                        systemName = "cart.badge.plus",
                        backdrop = backdrop,
                    )
                }
                Spacer(Modifier.width(8.dp))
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
        ) {
            if (dash == null) {
                item(key = "dash_state") {
                    val showSkeleton = rememberDelayedSkeletonVisibility(
                        isLoading = state.isRefreshing || state.isLoading || state.errorMessage == null,
                        delayMs = 150L,
                    )
                    when {
                        !state.errorMessage.isNullOrBlank() && !state.isRefreshing -> {
                            PosErrorRetryCard(
                                title = "تعذر تحميل المؤشرات",
                                message = state.errorMessage.orEmpty(),
                                onRetry = {
                                    state.haptics.refresh()
                                    state.refreshAllAsync()
                                },
                                modifier = Modifier.padding(top = 12.dp),
                            )
                        }
                        showSkeleton -> DashboardSkeletonSection()
                        else -> Spacer(Modifier.height(1.dp))
                    }
                }
                return@PosPinnedGlassListPage
            }

            // 1. Unified Period Filter + Currency + Comparison Control Bar
            item(key = "bi_controls") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        // Currency Switcher (USD / SYP)
                        Row(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (semantic.isDark) Color(0x28FFFFFF) else Color(0x120B1F3A))
                                .padding(3.dp),
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            DashboardCurrency.entries.forEach { cur ->
                                val isSel = cur == displayCurrency
                                val bg by animateColorAsState(
                                    targetValue = if (isSel) semantic.accent else Color.Transparent,
                                    animationSpec = tween(160),
                                    label = "cur_chip_bg",
                                )
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(bg)
                                        .clickable {
                                            if (!isSel) {
                                                state.haptics.selection()
                                                displayCurrency = cur
                                            }
                                        }
                                        .padding(horizontal = 12.dp, vertical = 4.dp),
                                ) {
                                    Text(
                                        text = cur.label,
                                        style = semantic.tabularStyle.copy(
                                            fontSize = 11.sp,
                                            fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isSel) Color.White else colors.content,
                                        ),
                                    )
                                }
                            }
                        }

                        // Comparison Toggle + Reset Chip
                        Row(horizontalArrangement = Arrangement.spacedBy(PosSpacing.xs), verticalAlignment = Alignment.CenterVertically) {
                            if (selectedPeriod != AnalyticsPeriod.TODAY) {
                                PosGlassChip(
                                    label = "إعادة ضبط",
                                    selected = false,
                                    useSubtleSurface = true,
                                    fontSizeSp = 10.5f,
                                    horizontalPadding = 10.dp,
                                    verticalPadding = 5.dp,
                                    onClick = {
                                        state.haptics.tap()
                                        selectedPeriod = AnalyticsPeriod.TODAY
                                    },
                                )
                            }
                            PosGlassChip(
                                label = "مقارنة",
                                selected = compareEnabled,
                                leadingSystemName = "arrow.left.arrow.right",
                                fontSizeSp = 11f,
                                horizontalPadding = 10.dp,
                                verticalPadding = 5.dp,
                                onClick = {
                                    state.haptics.selection()
                                    compareEnabled = !compareEnabled
                                },
                            )
                        }
                    }

                    // Date Period Chips
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                    ) {
                        AnalyticsPeriod.entries.forEach { period ->
                            PosGlassChip(
                                label = period.shortLabel,
                                selected = period == selectedPeriod,
                                onClick = {
                                    state.haptics.selection()
                                    if (period == AnalyticsPeriod.CUSTOM) {
                                        showCustomDateSheet = true
                                    } else {
                                        selectedPeriod = period
                                    }
                                },
                            )
                        }
                    }

                    // Progressive Disclosure Section Tabs (Spring-animated frosted thumb + Role.Tab semantics)
                    PosGlassSegmentedTabs(
                        items = DashboardSection.entries,
                        selectedItem = activeSection,
                        labelProvider = { it.label },
                        badgeCountProvider = { sec ->
                            if (sec == DashboardSection.INSIGHTS) {
                                insights.count { it.severity == InsightSeverity.CRITICAL || it.severity == InsightSeverity.WARNING }
                            } else 0
                        },
                        onSelected = { sec ->
                            if (sec != activeSection) {
                                state.haptics.tabSwitch()
                                activeSection = sec
                            }
                        },
                    )
                }
            }

            // ─── Section: OVERVIEW ─────────────────────────────────────────────
            if (activeSection == DashboardSection.OVERVIEW) {
                item(key = "hero") {
                    BiStaggeredEntrance(index = 0) {
                        PosFrostedCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    state.haptics.sheetOpen()
                                    selectedKpiSheet = KpiMetricKey.REVENUE
                                },
                            cornerRadius = PosRadii.hero,
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(PosSpacing.heroPadding),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        HassaniLogoEmblem(
                                            size = 44.dp,
                                            cornerRadius = 13.dp,
                                            useGlassFrame = false,
                                            ambientPulse = false,
                                            onTap = { state.haptics.logoPulse() },
                                        )
                                        Column {
                                            Text(
                                                text = "مبيعات ${window.label}",
                                                style = GlasmioTheme.typography.titleSmall.copy(color = colors.secondaryContent, lineHeight = 20.sp),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Text(
                                                text = if (isReportLoading) "جارٍ تحديث المؤشرات..." else (state.currentUser?.fullName ?: "الحاج حساني للتجارة"),
                                                style = GlasmioTheme.typography.labelSmall.copy(color = colors.tertiaryContent, lineHeight = 16.sp),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    Box(modifier = Modifier.clickable { state.haptics.sheetOpen(); onOpenExchangeSheet() }) {
                                        GlassStatusPill(
                                            text = PosFormatters.exchangeRateLabel(rate),
                                            tint = semantic.accent,
                                            background = semantic.accentSoft,
                                            systemName = "arrow.left.arrow.right",
                                        )
                                    }
                                }

                                Spacer(Modifier.height(14.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    AnimatedMoneyText(
                                        amountUsd = kpiSnapshot.revenueUsd,
                                        currency = displayCurrency,
                                        exchangeRate = rate,
                                        style = semantic.tabularStyle.copy(
                                            fontSize = if (displayCurrency == DashboardCurrency.SYP) 27.sp else 33.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = colors.content,
                                            lineHeight = 40.sp,
                                        ),
                                        modifier = Modifier.weight(1f),
                                    )
                                    if (compareEnabled) {
                                        BiDeltaPill(delta = kpiSnapshot.revenueDelta)
                                    }
                                }

                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = DashboardAnalyticsEngine.formatDisplay(kpiSnapshot.revenueUsd, secondaryCurrency, rate),
                                    style = semantic.tabularStyle.copy(
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = colors.secondaryContent,
                                        lineHeight = 20.sp,
                                    ),
                                    maxLines = 1,
                                )

                                Spacer(Modifier.height(14.dp))

                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    GlassStatusPill(
                                        text = "ربح إجمالي ${DashboardAnalyticsEngine.formatDisplay(kpiSnapshot.grossProfitUsd, displayCurrency, rate, true)}",
                                        tint = semantic.success,
                                        background = semantic.successSoft,
                                        systemName = "arrow.up.right",
                                    )
                                    GlassStatusPill(
                                        text = "${kpiSnapshot.invoicesCount} فاتورة",
                                        tint = colors.content,
                                        background = if (semantic.isDark) Color.White.copy(alpha = 0.08f) else Color(0x14747480),
                                        systemName = "doc.text",
                                    )
                                    if (kpiSnapshot.grossMarginPercent > 0.0) {
                                        GlassStatusPill(
                                            text = "هامش ${PosFormatters.percent(kpiSnapshot.grossMarginPercent)}",
                                            tint = semantic.accent,
                                            background = semantic.accentSoft,
                                            systemName = "percent",
                                        )
                                    }
                                }

                                kpiSnapshot.partialDataNote?.let { note ->
                                    Spacer(Modifier.height(8.dp))
                                    Text(
                                        text = note,
                                        style = GlasmioTheme.typography.labelSmall.copy(color = colors.tertiaryContent, fontSize = 10.sp),
                                    )
                                }
                            }
                        }
                    }
                }

                // Interactive 2×2 KPI Cards
                item(key = "kpis") {
                    BiStaggeredEntrance(index = 1) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                InteractiveKpiCard(
                                    title = "إجمالي المبيعات",
                                    amountUsd = kpiSnapshot.revenueUsd,
                                    countValue = null,
                                    currency = displayCurrency,
                                    exchangeRate = rate,
                                    subtitle = if (compareEnabled && kpiSnapshot.revenueDelta.hasComparison) {
                                        "مقابل ${window.prevLabel}"
                                    } else {
                                        "${kpiSnapshot.invoicesCount} فاتورة • اضغط للتفاصيل"
                                    },
                                    delta = if (compareEnabled) kpiSnapshot.revenueDelta else null,
                                    systemName = "chart.line.uptrend.xyaxis",
                                    tint = semantic.accent,
                                    bg = semantic.accentSoft,
                                    onClick = { state.haptics.sheetOpen(); selectedKpiSheet = KpiMetricKey.REVENUE },
                                    modifier = Modifier.weight(1f),
                                )
                                InteractiveKpiCard(
                                    title = "الربح الإجمالي",
                                    amountUsd = kpiSnapshot.grossProfitUsd,
                                    countValue = null,
                                    currency = displayCurrency,
                                    exchangeRate = rate,
                                    subtitle = "هامش ${PosFormatters.percent(kpiSnapshot.grossMarginPercent)} قبل المصاريف",
                                    delta = if (compareEnabled) kpiSnapshot.profitDelta else null,
                                    systemName = "dollarsign.circle.fill",
                                    tint = semantic.success,
                                    bg = semantic.successSoft,
                                    onClick = { state.haptics.sheetOpen(); selectedKpiSheet = KpiMetricKey.GROSS_PROFIT },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                InteractiveKpiCard(
                                    title = "المصاريف التشغيلية",
                                    amountUsd = kpiSnapshot.operatingExpensesUsd,
                                    countValue = null,
                                    currency = displayCurrency,
                                    exchangeRate = rate,
                                    subtitle = "المشتريات: ${DashboardAnalyticsEngine.formatDisplay(kpiSnapshot.purchaseCostsUsd, displayCurrency, rate, true)}",
                                    delta = if (compareEnabled) kpiSnapshot.expensesDelta else null,
                                    invertDeltaColors = true,
                                    systemName = "creditcard.fill",
                                    tint = semantic.warning,
                                    bg = semantic.warningSoft,
                                    onClick = { state.haptics.sheetOpen(); selectedKpiSheet = KpiMetricKey.EXPENSES_AND_PURCHASES },
                                    modifier = Modifier.weight(1f),
                                )
                                InteractiveKpiCard(
                                    title = "تنبيهات المخزون",
                                    amountUsd = null,
                                    countValue = dash.lowStockCount + dash.outOfStockCount,
                                    currency = displayCurrency,
                                    exchangeRate = rate,
                                    subtitle = "${dash.outOfStockCount} نافد • ${dash.lowStockCount} منخفض",
                                    delta = null,
                                    systemName = "exclamationmark.triangle.fill",
                                    tint = if (dash.outOfStockCount > 0) semantic.danger else semantic.warning,
                                    bg = if (dash.outOfStockCount > 0) semantic.dangerSoft else semantic.warningSoft,
                                    onClick = { state.haptics.sheetOpen(); selectedKpiSheet = KpiMetricKey.INVENTORY_ALERTS },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }

                // Signature Smart Advisor Card (static avatar -> zero idle GPU cost on 120Hz tabs)
                item(key = "smart_advisor_banner") {
                    val topDecision = advisorBrief.decisions.firstOrNull()
                    val urgentCount = advisorBrief.decisions.count {
                        it.severity == AdvisorSeverity.CRITICAL || it.severity == AdvisorSeverity.WARNING
                    }
                    val bannerBrush = remember(semantic.isDark) {
                        Brush.linearGradient(
                            if (semantic.isDark) {
                                listOf(Color(0xFF0A1B36), Color(0xFF102A4F), Color(0xFF0A182D))
                            } else {
                                listOf(Color(0xFF0B1F3A), Color(0xFF154B9E), Color(0xFF0E2A52))
                            },
                        )
                    }
                    BiStaggeredEntrance(index = 2) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .graphicsLayer {}
                                .clip(ContinuousRoundedRectangle(PosRadii.card))
                                .background(bannerBrush)
                                .border(0.9.dp, Color(0x4893C5FD), ContinuousRoundedRectangle(PosRadii.card))
                                .clickable {
                                    state.haptics.sheetOpen()
                                    showAdvisorSheet = true
                                }
                                .padding(16.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                AdvisorPrismAvatar(size = 48.dp, animate = false)
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(3.dp),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Text(
                                            text = "مستشار حساني الذكي",
                                            style = GlasmioTheme.typography.titleSmall.copy(
                                                color = Color.White,
                                                fontWeight = FontWeight.Bold,
                                                lineHeight = 20.sp,
                                            ),
                                            maxLines = 1,
                                        )
                                        Box(
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .background(Color(0x3360A5FA))
                                                .padding(horizontal = 7.dp, vertical = 2.dp),
                                        ) {
                                            Text(
                                                text = "${advisorBrief.healthScore}/100",
                                                style = semantic.tabularStyle.copy(
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color(0xFFDBEAFE),
                                                ),
                                            )
                                        }
                                    }
                                    Text(
                                        text = topDecision?.title ?: "جميع مؤشرات المحل مستقرة اليوم — اضغط للأسئلة والتوقعات",
                                        style = GlasmioTheme.typography.bodySmall.copy(
                                            color = Color(0xE0DBEAFE),
                                            lineHeight = 17.sp,
                                            fontSize = 11.5.sp,
                                        ),
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = if (urgentCount > 0) "$urgentCount تنبيه يحتاج قرارك • فتح المستشار" else "قرارات وتوقعات موثّقة • فتح المستشار",
                                            style = GlasmioTheme.typography.labelSmall.copy(
                                                color = Color(0xFF93C5FD),
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 10.5.sp,
                                            ),
                                        )
                                        SfIcon("chevron.left", null, tint = Color(0xFF93C5FD), size = 10.dp)
                                    }
                                }
                            }
                        }
                    }
                }

                // Interactive Revenue & Financial Trend Card
                item(key = "chart_trend") {
                    BiStaggeredEntrance(index = 2) {
                        FrostedChartCard(
                            title = "منحنى المبيعات والأداء المالي",
                            subtitle = "اسحب أفقياً أو فعّل/عطّل السلاسل للمقارنة",
                            trailing = {
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    TrendGranularity.entries.forEach { g ->
                                        val isSel = g == trendGranularity
                                        Box(
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .background(if (isSel) semantic.accent else if (semantic.isDark) Color(0x22FFFFFF) else Color(0x100B1F3A))
                                                .clickable {
                                                    if (!isSel) {
                                                        state.haptics.selection()
                                                        trendGranularity = g
                                                    }
                                                }
                                                .padding(horizontal = 8.dp, vertical = 3.dp),
                                        ) {
                                            Text(
                                                text = g.label,
                                                style = GlasmioTheme.typography.labelSmall.copy(
                                                    fontSize = 10.sp,
                                                    fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                                                    color = if (isSel) Color.White else colors.secondaryContent,
                                                ),
                                            )
                                        }
                                    }
                                }
                            },
                        ) {
                            InteractiveTrendChart(
                                points = trendPoints,
                                currency = displayCurrency,
                                exchangeRate = rate,
                                onPointTick = { state.haptics.selection() },
                            )
                        }
                    }
                }

                // Interactive Annual Monthly Column Chart
                item(key = "chart_12m") {
                    BiStaggeredEntrance(index = 3) {
                        FrostedChartCard(
                            title = "الأداء الشهري لعام ${dash.selectedYear}",
                            subtitle = if (yearLoading) "جارٍ تحميل بيانات السنة..." else "اضغط على أي شهر لمقارنته بالمتوسط وفتح تفاصيله",
                        ) {
                            InteractiveMonthlyBarChart(
                                points = dash.monthlySales,
                                selectedYear = dash.selectedYear,
                                availableYears = dash.availableYears.ifEmpty { listOf(dash.selectedYear) },
                                currency = displayCurrency,
                                exchangeRate = rate,
                                onSelectYear = { yr ->
                                    scope.launch {
                                        yearLoading = true
                                        state.fetchDashboardForYear(yr)
                                        yearLoading = false
                                    }
                                },
                                onOpenMonthDetail = { idx, pt ->
                                    state.haptics.sheetOpen()
                                    selectedMonthInfo = idx to pt
                                },
                                onPointTick = { state.haptics.selection() },
                            )
                        }
                    }
                }

                // Insights Preview
                if (insights.isNotEmpty()) {
                    item(key = "insights_preview") {
                        BiStaggeredEntrance(index = 4) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    GlasmioCardTitle("رؤى ذكية مبنية على بياناتك")
                                    Text(
                                        text = "عرض الكل (${insights.size})",
                                        style = GlasmioTheme.typography.labelMedium.copy(
                                            color = semantic.accent,
                                            fontWeight = FontWeight.Bold,
                                        ),
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .clickable {
                                                state.haptics.tabSwitch()
                                                activeSection = DashboardSection.INSIGHTS
                                            }
                                            .padding(horizontal = 8.dp, vertical = 4.dp),
                                    )
                                }
                                insights.take(2).forEach { insight ->
                                    InsightCard(insight = insight, onClick = { handleInsightAction(insight) })
                                }
                            }
                        }
                    }
                }

                // Quick Actions (preserved)
                item(key = "quick_actions") {
                    Column {
                        GlasmioCardTitle("إجراءات سريعة")
                        GlasmioGroupedList {
                            GlasmioListRow(
                                title = "إنشاء فاتورة بيع جديدة",
                                subtitle = "الدفع بالدولار أو الليرة السورية",
                                leading = {
                                    GlassIconBadge("cart.fill.badge.plus", semantic.accent, semantic.accentSoft, sizeDp = 34)
                                },
                                showTopSeparator = false,
                                onClick = { state.haptics.tabSwitch(); state.activeTab = AppTab.Pos },
                            )
                            GlasmioListRow(
                                title = "تعديل سعر الصرف النشط",
                                detail = PosFormatters.syp(rate),
                                leading = {
                                    GlassIconBadge("arrow.left.arrow.right", semantic.success, semantic.successSoft, sizeDp = 34)
                                },
                                onClick = { state.haptics.sheetOpen(); onOpenExchangeSheet() },
                            )
                            GlasmioListRow(
                                title = "استعراض سجل الفواتير",
                                detail = PosFormatters.intCount(state.invoices.size),
                                leading = {
                                    GlassIconBadge("doc.text.fill", semantic.warning, semantic.warningSoft, sizeDp = 34)
                                },
                                onClick = { state.haptics.sheetOpen(); onOpenInvoicesSheet() },
                            )
                        }
                    }
                }
            }

            // ─── Section: ANALYTICS ────────────────────────────────────────────
            if (activeSection == DashboardSection.ANALYTICS) {
                item(key = "ana_comparison") {
                    FrostedChartCard(
                        title = "مقارنة الإيرادات والأرباح والتكاليف",
                        subtitle = "المبيعات والربح الإجمالي منفصلة عن المشتريات والمصاريف",
                    ) {
                        val compPoints = remember(dash, state.invoices.size, state.purchases.size, state.cashTransactions.size, state.shopExpenses.size) {
                            DashboardAnalyticsEngine.buildTrendSeries(
                                granularity = TrendGranularity.MONTHLY,
                                dashboard = dash,
                                invoices = state.invoices,
                                purchases = state.purchases,
                                cashTransactions = state.cashTransactions,
                                shopExpenses = state.shopExpenses,
                            )
                        }
                        InteractiveTrendChart(
                            points = compPoints,
                            currency = displayCurrency,
                            exchangeRate = rate,
                            showPurchasesAndExpenses = true,
                            onPointTick = { state.haptics.selection() },
                        )
                    }
                }

                item(key = "ana_donut") {
                    FrostedChartCard(
                        title = "توزيع التصنيفات التفاعلي",
                        subtitle = "بدّل بين المبيعات والأرباح والمخزون واضغط لاستكشاف الأصناف",
                    ) {
                        InteractiveCategoryDonutChart(
                            salesItems = dash.categorySales,
                            profitItems = dash.profitByCategory,
                            inventoryItems = dash.inventoryByCategory,
                            currency = displayCurrency,
                            exchangeRate = rate,
                            onOpenCategoryDetail = { catName ->
                                state.haptics.sheetOpen()
                                selectedCategorySheet = catName
                            },
                            onSelectTick = { state.haptics.selection() },
                        )
                    }
                }

                item(key = "ana_top_products") {
                    FrostedChartCard(
                        title = "ترتيب أداء الأصناف",
                        subtitle = "ابحث ورتّب واضغط على أي صنف لعرض تاريخه ومخزونه",
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            PosGlassSearchBar(
                                query = productQuery,
                                onQueryChange = { productQuery = it },
                                placeholder = "ابحث باسم الصنف أو التصنيف...",
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(PosSpacing.xs)) {
                                RankingSort.entries.forEach { s ->
                                    PosGlassChip(
                                        label = s.label,
                                        selected = productSort == s,
                                        onClick = { state.haptics.selection(); productSort = s },
                                        verticalPadding = 5.dp,
                                    )
                                }
                            }
                            val rows = productRanking.take(10).mapIndexed { idx, p ->
                                RankingBarRow(
                                    id = p.productId?.toString() ?: "n_$idx",
                                    title = p.name,
                                    subtitle = "${p.categoryName} • المباع: ${p.quantitySold} • المخزون: ${p.stockQty}",
                                    value = if (p.revenueUsd > 0.0) p.revenueUsd else p.unitProfitUsd,
                                    formattedValue = if (p.revenueUsd > 0.0) {
                                        DashboardAnalyticsEngine.formatDisplay(p.revenueUsd, displayCurrency, rate, true)
                                    } else {
                                        "هامش ${DashboardAnalyticsEngine.formatDisplay(p.unitProfitUsd, displayCurrency, rate, true)}"
                                    },
                                    accent = semantic.chartPalette[idx % semantic.chartPalette.size],
                                )
                            }
                            InteractiveHorizontalRankingChart(
                                rows = rows,
                                onRowClick = { row ->
                                    val product = state.products.firstOrNull { it.id.toString() == row.id || it.name == row.title }
                                    if (product != null) {
                                        state.haptics.sheetOpen()
                                        selectedProductSheet = product
                                    }
                                },
                            )
                        }
                    }
                }
            }

            // ─── Section: INSIGHTS & ALERTS ────────────────────────────────────
            if (activeSection == DashboardSection.INSIGHTS) {
                item(key = "ins_banner") {
                    GlassStatusPill(
                        text = "تحليلات محلية فورية مستخرجة من بياناتك الفعلية فقط — دون أرقام مصطنعة أو اتصال سحابي",
                        tint = semantic.accent,
                        background = semantic.accentSoft,
                        systemName = "sparkles",
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                if (insights.isEmpty()) {
                    item(key = "ins_empty") {
                        PosFrostedCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 24.dp) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                GlassIconBadge("checkmark.seal.fill", semantic.success, semantic.successSoft, sizeDp = 42)
                                Text(
                                    text = "لا توجد تنبيهات أو ملاحظات حرجة حالياً",
                                    style = GlasmioTheme.typography.titleSmall.copy(color = colors.content, fontWeight = FontWeight.Bold),
                                )
                                Text(
                                    text = "مع تراكم فواتير إضافية ستظهر هنا رؤى مقارنة دقيقة تلقائياً.",
                                    style = GlasmioTheme.typography.bodySmall.copy(color = colors.secondaryContent),
                                )
                            }
                        }
                    }
                } else {
                    insights.forEachIndexed { idx, insight ->
                        item(key = "ins_${insight.id}") {
                            BiStaggeredEntrance(index = idx) {
                                InsightCard(insight = insight, onClick = { handleInsightAction(insight) })
                            }
                        }
                    }
                }
            }
        }
    }

    // Drill-Down Bottom Sheets
    KpiDetailSheet(
        metric = selectedKpiSheet,
        state = state,
        kpi = kpiSnapshot,
        window = window,
        currency = displayCurrency,
        trendPoints = trendPoints,
        onOpenInvoicesSheet = onOpenInvoicesSheet,
        onOpenProductDetail = { prod ->
            selectedKpiSheet = null
            selectedProductSheet = prod
        },
        onDismiss = { selectedKpiSheet = null },
    )

    MonthDetailSheet(
        monthIndex = selectedMonthInfo?.first,
        point = selectedMonthInfo?.second,
        selectedYear = dash?.selectedYear ?: java.util.Calendar.getInstance().get(java.util.Calendar.YEAR),
        allMonths = dash?.monthlySales.orEmpty(),
        currency = displayCurrency,
        exchangeRate = rate,
        onOpenInvoicesSheet = onOpenInvoicesSheet,
        onDismiss = { selectedMonthInfo = null },
    )

    CategoryDetailSheet(
        categoryName = selectedCategorySheet,
        state = state,
        currency = displayCurrency,
        exchangeRate = rate,
        onSelectProduct = { prod ->
            selectedCategorySheet = null
            selectedProductSheet = prod
        },
        onDismiss = { selectedCategorySheet = null },
    )

    ProductDetailSheet(
        product = selectedProductSheet,
        state = state,
        currency = displayCurrency,
        exchangeRate = rate,
        onDismiss = { selectedProductSheet = null },
    )

    CustomDateRangeSheet(
        visible = showCustomDateSheet,
        initialFrom = Date(customFromMillis),
        initialTo = Date(customToMillis),
        onApply = { from, to ->
            customFromMillis = from.time
            customToMillis = to.time
            selectedPeriod = AnalyticsPeriod.CUSTOM
        },
        onDismiss = { showCustomDateSheet = false },
    )

    SmartAdvisorSheet(
        visible = showAdvisorSheet,
        state = state,
        brief = advisorBrief,
        initialCurrency = displayCurrency,
        onDrillAction = { action, productId ->
            showAdvisorSheet = false
            when (action) {
                AdvisorDrillAction.OPEN_INVENTORY_ALERTS -> selectedKpiSheet = KpiMetricKey.INVENTORY_ALERTS
                AdvisorDrillAction.OPEN_INVOICES -> onOpenInvoicesSheet()
                AdvisorDrillAction.OPEN_EXCHANGE_RATE -> onOpenExchangeSheet()
                AdvisorDrillAction.OPEN_EXPENSES -> showAdvisorExpenses = true
                AdvisorDrillAction.OPEN_CUSTOMERS -> showAdvisorCustomers = true
                AdvisorDrillAction.OPEN_SUPPLIERS -> showAdvisorSuppliers = true
                AdvisorDrillAction.OPEN_BACKUPS -> showAdvisorBackups = true
                AdvisorDrillAction.OPEN_CATALOG -> state.activeTab = AppTab.Catalog
                AdvisorDrillAction.OPEN_PRODUCT -> {
                    val target = state.products.firstOrNull { it.id == productId }
                    if (target != null) {
                        selectedProductSheet = target
                    } else {
                        state.activeTab = AppTab.Catalog
                    }
                }
                AdvisorDrillAction.NONE -> Unit
            }
        },
        onDismiss = { state.haptics.sheetDismiss(); showAdvisorSheet = false },
    )

    ShopExpensesSheet(
        visible = showAdvisorExpenses,
        state = state,
        onDismiss = { state.haptics.sheetDismiss(); showAdvisorExpenses = false },
    )
    PartnersManagementSheet(
        visible = showAdvisorCustomers,
        isCustomer = true,
        state = state,
        onDismiss = { state.haptics.sheetDismiss(); showAdvisorCustomers = false },
    )
    PartnersManagementSheet(
        visible = showAdvisorSuppliers,
        isCustomer = false,
        state = state,
        onDismiss = { state.haptics.sheetDismiss(); showAdvisorSuppliers = false },
    )
    BackupsSheet(
        visible = showAdvisorBackups,
        state = state,
        onDismiss = { state.haptics.sheetDismiss(); showAdvisorBackups = false },
    )
}

@Composable
private fun InteractiveKpiCard(
    title: String,
    amountUsd: Double?,
    countValue: Int?,
    currency: DashboardCurrency,
    exchangeRate: Double,
    subtitle: String,
    delta: MetricDelta?,
    invertDeltaColors: Boolean = false,
    systemName: String,
    tint: Color,
    bg: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = GlasmioTheme.colors
    val semantic = LocalPosSemanticColors.current
    BiPressCard(onClick = onClick, modifier = modifier, cornerRadius = 24.dp) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(15.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = title,
                    style = GlasmioTheme.typography.labelMedium.copy(color = colors.secondaryContent, lineHeight = 17.sp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(6.dp))
                GlassIconBadge(systemName = systemName, tint = tint, background = bg, sizeDp = 28)
            }
            if (amountUsd != null) {
                AnimatedMoneyText(
                    amountUsd = amountUsd,
                    currency = currency,
                    exchangeRate = exchangeRate,
                    compact = currency == DashboardCurrency.USD,
                    style = semantic.tabularStyle.copy(
                        fontSize = if (currency == DashboardCurrency.SYP) 16.5.sp else 21.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.content,
                        lineHeight = 27.sp,
                    ),
                )
            } else {
                AnimatedCountText(
                    count = countValue ?: 0,
                    style = semantic.tabularStyle.copy(
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.content,
                        lineHeight = 28.sp,
                    ),
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = subtitle,
                    style = semantic.tabularStyle.copy(
                        fontSize = 10.5.sp,
                        color = colors.tertiaryContent,
                        lineHeight = 15.sp,
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (delta != null && delta.hasComparison && delta.percentChange != null) {
                    Spacer(Modifier.width(4.dp))
                    BiDeltaPill(delta = delta, invertColors = invertDeltaColors)
                }
            }
        }
    }
}

@Composable
private fun InsightCard(
    insight: AnalyticsInsight,
    onClick: () -> Unit,
) {
    val colors = GlasmioTheme.colors
    val semantic = LocalPosSemanticColors.current
    val (tint, soft, icon) = when (insight.severity) {
        InsightSeverity.POSITIVE -> Triple(semantic.success, semantic.successSoft, "arrow.up.right.circle.fill")
        InsightSeverity.INFO -> Triple(semantic.accent, semantic.accentSoft, "sparkles")
        InsightSeverity.WARNING -> Triple(semantic.warning, semantic.warningSoft, "exclamationmark.triangle.fill")
        InsightSeverity.CRITICAL -> Triple(semantic.danger, semantic.dangerSoft, "exclamationmark.octagon.fill")
    }
    BiPressCard(onClick = onClick, modifier = Modifier.fillMaxWidth(), cornerRadius = 22.dp) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    GlassIconBadge(systemName = icon, tint = tint, background = soft, sizeDp = 30)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${insight.category} • ${insight.comparisonPeriod}",
                            style = GlasmioTheme.typography.labelSmall.copy(color = tint, fontWeight = FontWeight.SemiBold, fontSize = 10.5.sp),
                            maxLines = 1,
                        )
                        Text(
                            text = insight.title,
                            style = GlasmioTheme.typography.titleSmall.copy(color = colors.content, fontWeight = FontWeight.Bold, lineHeight = 20.sp),
                        )
                    }
                }
                SfIcon("chevron.left", null, tint = colors.tertiaryContent, size = 12.dp)
            }
            Text(
                text = insight.explanation,
                style = GlasmioTheme.typography.bodySmall.copy(color = colors.secondaryContent, lineHeight = 19.sp),
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(ContinuousRoundedRectangle(10.dp))
                    .background(if (semantic.isDark) Color.White.copy(alpha = 0.05f) else Color(0x0A0B1F3A))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
            ) {
                Text(
                    text = "الدليل: ${insight.evidence}",
                    style = semantic.tabularStyle.copy(fontSize = 11.sp, color = colors.content, lineHeight = 16.sp),
                )
            }
            Text(
                text = "التوصية: ${insight.suggestedAction}",
                style = GlasmioTheme.typography.labelSmall.copy(color = semantic.accent, fontWeight = FontWeight.SemiBold),
            )
        }
    }
}

@Composable
private fun FrostedChartCard(
    title: String,
    subtitle: String,
    trailing: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val colors = GlasmioTheme.colors
    PosFrostedCard(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {},
        cornerRadius = 26.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = GlasmioTheme.typography.titleMedium.copy(
                            color = colors.content,
                            fontWeight = FontWeight.Bold,
                            lineHeight = 23.sp,
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        style = GlasmioTheme.typography.bodySmall.copy(color = colors.secondaryContent, lineHeight = 18.sp),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (trailing != null) {
                Spacer(Modifier.height(10.dp))
                Box(modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    trailing()
                }
            }
            Spacer(Modifier.height(14.dp))
            content()
        }
    }
}
