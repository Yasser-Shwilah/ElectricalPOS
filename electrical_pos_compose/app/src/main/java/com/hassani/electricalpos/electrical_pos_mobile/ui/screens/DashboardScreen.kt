package com.hassani.electricalpos.electrical_pos_mobile.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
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
import androidx.compose.runtime.CompositionLocalProvider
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hassani.electricalpos.electrical_pos_mobile.core.AnalyticsInsight
import com.hassani.electricalpos.electrical_pos_mobile.core.AnalyticsPeriod
import com.hassani.electricalpos.electrical_pos_mobile.core.DashboardAnalyticsEngine
import com.hassani.electricalpos.electrical_pos_mobile.core.DashboardCurrency
import com.hassani.electricalpos.electrical_pos_mobile.core.InsightDrillTarget
import com.hassani.electricalpos.electrical_pos_mobile.core.InsightSeverity
import com.hassani.electricalpos.electrical_pos_mobile.core.KpiMetricKey
import com.hassani.electricalpos.electrical_pos_mobile.core.LocalReducedMotion
import com.hassani.electricalpos.electrical_pos_mobile.core.MetricDelta
import com.hassani.electricalpos.electrical_pos_mobile.core.MoneyMath
import com.hassani.electricalpos.electrical_pos_mobile.core.PosFormatters
import com.hassani.electricalpos.electrical_pos_mobile.core.PosMotion
import com.hassani.electricalpos.electrical_pos_mobile.core.PosMotionDurations
import com.hassani.electricalpos.electrical_pos_mobile.core.RankingSort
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
import com.hassani.electricalpos.electrical_pos_mobile.ui.components.PosLiquidPillToggle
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

    val kpiSnapshot = remember(
        selectedPeriod,
        compareEnabled,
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
        activeSection == DashboardSection.ANALYTICS,
        state.productsRevision,
        state.products.size,
        state.invoices.size,
        dash,
        productSort,
        productQuery.text,
    ) {
        if (activeSection != DashboardSection.ANALYTICS) emptyList()
        else DashboardAnalyticsEngine.buildProductPerformance(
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
    val insightAlertCount = remember(insights) {
        insights.count { it.severity == InsightSeverity.CRITICAL || it.severity == InsightSeverity.WARNING }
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
                        systemName = "moon.fill",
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

            // 1. Unified Liquid Glass Control Bar
            item(key = "bi_controls") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        PosLiquidPillToggle(
                            items = DashboardCurrency.entries,
                            selectedItem = displayCurrency,
                            labelProvider = { it.label },
                            onSelected = { cur ->
                                if (cur != displayCurrency) {
                                    state.haptics.selection()
                                    displayCurrency = cur
                                }
                            },
                            itemWidth = 52.dp,
                            height = 34.dp,
                        )

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(PosSpacing.xs),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (selectedPeriod != AnalyticsPeriod.TODAY) {
                                PosGlassChip(
                                    label = "اليوم",
                                    selected = false,
                                    leadingSystemName = "arrow.clockwise",
                                    useSubtleSurface = true,
                                    fontSizeSp = 10.5f,
                                    horizontalPadding = 10.dp,
                                    verticalPadding = 6.dp,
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
                                horizontalPadding = 11.dp,
                                verticalPadding = 6.dp,
                                onClick = {
                                    state.haptics.selection()
                                    compareEnabled = !compareEnabled
                                },
                            )
                        }
                    }

                    // Liquid Glass Period Strip
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        AnalyticsPeriod.entries.forEach { period ->
                            PosGlassChip(
                                label = period.shortLabel,
                                selected = period == selectedPeriod,
                                horizontalPadding = 13.dp,
                                verticalPadding = 6.5.dp,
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
                        Spacer(Modifier.width(4.dp))
                    }

                    // Liquid Glass Section Switcher with spring sliding thumb
                    PosGlassSegmentedTabs(
                        items = DashboardSection.entries,
                        selectedItem = activeSection,
                        labelProvider = { it.label },
                        badgeCountProvider = { sec ->
                            if (sec == DashboardSection.INSIGHTS) insightAlertCount else 0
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

            // ─── Smooth Spring-Animated Section Body (RTL Slide + Crossfade) ─────
            item(key = "dashboard_section_body") {
                val reducedMotion = LocalReducedMotion.current
                AnimatedContent(
                    targetState = activeSection,
                    transitionSpec = {
                        val forward = targetState.ordinal >= initialState.ordinal
                        if (reducedMotion) {
                            fadeIn(PosMotion.fadeSpec(1, true)) togetherWith fadeOut(PosMotion.fadeSpec(1, true))
                        } else {
                            (fadeIn(PosMotion.fadeSpec(PosMotionDurations.SMALL, false)) +
                                slideInHorizontally(PosMotion.standard(false)) { w -> if (forward) -w / 8 else w / 8 })
                                .togetherWith(
                                    fadeOut(PosMotion.fadeSpec(PosMotionDurations.MICRO, false)) +
                                        slideOutHorizontally(PosMotion.snappy(false)) { w -> if (forward) w / 10 else -w / 10 },
                                )
                        }
                    },
                    label = "dash_section_transition",
                ) { section ->
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        // ─── Section: OVERVIEW ─────────────────────────────────────────────
                        if (section == DashboardSection.OVERVIEW) {
                            androidx.compose.runtime.key("hero") {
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
            
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(0.75.dp)
                                                    .background(colors.separator.copy(alpha = if (semantic.isDark) 0.45f else 0.35f)),
                                            )
            
                                            Spacer(Modifier.height(12.dp))
            
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                HeroStatColumn(
                                                    label = "الربح الإجمالي",
                                                    value = DashboardAnalyticsEngine.formatDisplay(kpiSnapshot.grossProfitUsd, displayCurrency, rate, true),
                                                    valueColor = semantic.success,
                                                    modifier = Modifier.weight(1.2f),
                                                )
                                                Box(
                                                    modifier = Modifier
                                                        .width(0.75.dp)
                                                        .height(28.dp)
                                                        .background(colors.separator.copy(alpha = if (semantic.isDark) 0.45f else 0.35f)),
                                                )
                                                HeroStatColumn(
                                                    label = "الفواتير",
                                                    value = PosFormatters.intCount(kpiSnapshot.invoicesCount),
                                                    valueColor = colors.content,
                                                    modifier = Modifier.weight(0.85f),
                                                )
                                                Box(
                                                    modifier = Modifier
                                                        .width(0.75.dp)
                                                        .height(28.dp)
                                                        .background(colors.separator.copy(alpha = if (semantic.isDark) 0.45f else 0.35f)),
                                                )
                                                HeroStatColumn(
                                                    label = "الهامش",
                                                    value = PosFormatters.percent(kpiSnapshot.grossMarginPercent),
                                                    valueColor = semantic.accent,
                                                    modifier = Modifier.weight(0.95f),
                                                )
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
                            androidx.compose.runtime.key("kpis") {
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
            
                            // Interactive Revenue & Financial Trend Card
                            androidx.compose.runtime.key("chart_trend") {
                                BiStaggeredEntrance(index = 2) {
                                    FrostedChartCard(
                                        title = "منحنى المبيعات والأداء المالي",
                                        subtitle = "اسحب أفقياً أو فعّل/عطّل السلاسل للمقارنة",
                                        trailing = {
                                            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                                TrendGranularity.entries.forEach { g ->
                                                    PosGlassChip(
                                                        label = g.label,
                                                        selected = g == trendGranularity,
                                                        fontSizeSp = 10.5f,
                                                        horizontalPadding = 10.dp,
                                                        verticalPadding = 4.5.dp,
                                                        useSubtleSurface = true,
                                                        onClick = {
                                                            if (g != trendGranularity) {
                                                                state.haptics.selection()
                                                                trendGranularity = g
                                                            }
                                                        },
                                                    )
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
                            androidx.compose.runtime.key("chart_12m") {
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
                                androidx.compose.runtime.key("insights_preview") {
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
                            androidx.compose.runtime.key("quick_actions") {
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
                        if (section == DashboardSection.ANALYTICS) {
                            androidx.compose.runtime.key("ana_comparison") {
                                FrostedChartCard(
                                    title = "مقارنة الإيرادات والأرباح والتكاليف",
                                    subtitle = "المبيعات والربح الإجمالي منفصلة عن المشتريات والمصاريف",
                                ) {
                                    val compPoints = remember(trendGranularity, trendPoints, dash, state.invoices.size, state.purchases.size, state.cashTransactions.size, state.shopExpenses.size) {
                                        if (trendGranularity == TrendGranularity.MONTHLY) {
                                            trendPoints
                                        } else {
                                            DashboardAnalyticsEngine.buildTrendSeries(
                                                granularity = TrendGranularity.MONTHLY,
                                                dashboard = dash,
                                                invoices = state.invoices,
                                                purchases = state.purchases,
                                                cashTransactions = state.cashTransactions,
                                                shopExpenses = state.shopExpenses,
                                            )
                                        }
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
            
                            androidx.compose.runtime.key("ana_donut") {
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
            
                            androidx.compose.runtime.key("ana_top_products") {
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
                        if (section == DashboardSection.INSIGHTS) {
                            if (insights.isEmpty()) {
                                androidx.compose.runtime.key("ins_empty") {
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
                                    androidx.compose.runtime.key("ins_${insight.id}") {
                                        BiStaggeredEntrance(index = idx) {
                                            InsightCard(insight = insight, onClick = { handleInsightAction(insight) })
                                        }
                                    }
                                }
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
private fun HeroStatColumn(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier,
) {
    val colors = GlasmioTheme.colors
    val semantic = LocalPosSemanticColors.current
    Column(
        modifier = modifier.padding(horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = label,
            style = GlasmioTheme.typography.labelSmall.copy(
                fontSize = 10.sp,
                color = colors.tertiaryContent,
                lineHeight = 14.sp,
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Text(
                text = value,
                style = semantic.tabularStyle.copy(
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = valueColor,
                    lineHeight = 18.sp,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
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
    val (tint, soft) = when (insight.severity) {
        InsightSeverity.POSITIVE -> semantic.success to semantic.successSoft
        InsightSeverity.INFO -> semantic.accent to semantic.accentSoft
        InsightSeverity.WARNING -> semantic.warning to semantic.warningSoft
        InsightSeverity.CRITICAL -> semantic.danger to semantic.dangerSoft
    }
    val icon = when {
        insight.severity == InsightSeverity.WARNING || insight.severity == InsightSeverity.CRITICAL -> "exclamationmark.triangle.fill"
        insight.target == InsightDrillTarget.PROFIT -> "dollarsign.circle.fill"
        insight.target == InsightDrillTarget.EXPENSES || insight.target == InsightDrillTarget.PURCHASES -> "creditcard.fill"
        insight.target == InsightDrillTarget.INVENTORY_ALERTS -> "exclamationmark.triangle.fill"
        insight.target == InsightDrillTarget.CATEGORY -> "square.grid.2x2"
        insight.target == InsightDrillTarget.PRODUCT -> "tag.fill"
        insight.severity == InsightSeverity.POSITIVE -> "arrow.up.right"
        insight.id == "peak_day" -> "clock.arrow.circlepath"
        else -> "chart.line.uptrend.xyaxis"
    }

    // Parse "Label: Value • Label: Value" evidence into clean BiDi-safe chips so "$" never flips in RTL.
    val evidenceSegments = remember(insight.evidence) {
        insight.evidence.split("•").mapNotNull { part ->
            val trimmed = part.trim()
            if (trimmed.isEmpty()) return@mapNotNull null
            val idx = trimmed.indexOf(':')
            if (idx in 1 until trimmed.lastIndex) {
                trimmed.substring(0, idx).trim() to trimmed.substring(idx + 1).trim()
            } else {
                "" to trimmed
            }
        }
    }

    BiPressCard(onClick = onClick, modifier = Modifier.fillMaxWidth(), cornerRadius = PosRadii.cardCompact) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 15.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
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
                    GlassIconBadge(systemName = icon, tint = tint, background = soft, sizeDp = 34)
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Text(
                            text = "${insight.category} · ${insight.comparisonPeriod}",
                            style = GlasmioTheme.typography.labelSmall.copy(
                                color = colors.tertiaryContent,
                                fontWeight = FontWeight.Medium,
                                fontSize = 10.5.sp,
                                lineHeight = 14.sp,
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = insight.title,
                            style = GlasmioTheme.typography.titleSmall.copy(
                                color = colors.content,
                                fontWeight = FontWeight.Bold,
                                lineHeight = 20.sp,
                            ),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Spacer(Modifier.width(6.dp))
                SfIcon("chevron.left", null, tint = colors.tertiaryContent, size = 12.dp)
            }

            if (evidenceSegments.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    evidenceSegments.forEach { (label, value) ->
                        Row(
                            modifier = Modifier
                                .clip(ContinuousRoundedRectangle(PosRadii.xs))
                                .background(semantic.glass.subtleOverlay)
                                .border(0.6.dp, semantic.glass.borderSubtle, ContinuousRoundedRectangle(PosRadii.xs))
                                .padding(horizontal = 9.dp, vertical = 5.dp),
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (label.isNotEmpty()) {
                                Text(
                                    text = label,
                                    style = GlasmioTheme.typography.labelSmall.copy(
                                        fontSize = 10.sp,
                                        color = colors.secondaryContent,
                                    ),
                                    maxLines = 1,
                                )
                            }
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Text(
                                    text = value.replace("\u2066", "").replace("\u2069", ""),
                                    style = semantic.tabularStyle.copy(
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.content,
                                    ),
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }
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
