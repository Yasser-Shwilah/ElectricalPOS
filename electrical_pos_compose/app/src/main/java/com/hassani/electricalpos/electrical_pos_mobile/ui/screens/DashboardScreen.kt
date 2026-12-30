package com.hassani.electricalpos.electrical_pos_mobile.ui.screens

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hassani.electricalpos.electrical_pos_mobile.core.PosFormatters
import com.hassani.electricalpos.electrical_pos_mobile.data.AppTab
import com.hassani.electricalpos.electrical_pos_mobile.data.PosAppState
import com.hassani.electricalpos.electrical_pos_mobile.theme.HassaniLogoEmblem
import com.hassani.electricalpos.electrical_pos_mobile.theme.LocalPosSemanticColors
import com.hassani.electricalpos.electrical_pos_mobile.ui.charts.GlassCategoryDonutChart
import com.hassani.electricalpos.electrical_pos_mobile.ui.charts.GlassMonthlyBarChart
import com.hassani.electricalpos.electrical_pos_mobile.ui.charts.GlassSplineChart
import com.hassani.electricalpos.electrical_pos_mobile.ui.components.GlassIconBadge
import com.hassani.electricalpos.electrical_pos_mobile.ui.components.GlassStatusPill
import com.hassani.electricalpos.electrical_pos_mobile.ui.components.PosFrostedCard
import com.hassani.electricalpos.electrical_pos_mobile.ui.components.PosPinnedGlassListPage
import com.kyant.capsule.ContinuousRoundedRectangle
import io.github.neoruaa.glasmio.core.GlasmioTheme
import io.github.neoruaa.glasmio.glass.GlassEmphasis
import io.github.neoruaa.glasmio.glass.GlassSurface
import io.github.neoruaa.glasmio.glass.GlasmioToolbarActionStyle
import io.github.neoruaa.glasmio.icons.SfIcon
import io.github.neoruaa.glasmio.scaffold.GlasmioContentUnavailableConfiguration
import io.github.neoruaa.glasmio.scaffold.GlasmioContentUnavailableView
import io.github.neoruaa.glasmio.scaffold.GlasmioPullToRefreshBox
import io.github.neoruaa.glasmio.ui.GlasmioCardTitle
import io.github.neoruaa.glasmio.ui.GlasmioGroupedList
import io.github.neoruaa.glasmio.ui.GlasmioIconButton
import io.github.neoruaa.glasmio.ui.GlasmioListRow
import io.github.neoruaa.glasmio.ui.GlasmioMenu
import io.github.neoruaa.glasmio.ui.GlasmioMenuItem
import io.github.neoruaa.glasmio.ui.GlasmioMenuSeparator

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
    val dash = state.dashboard
    var menuExpanded by remember { mutableStateOf(false) }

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
            subtitle = if (state.isDemoMode) "وضع التجربة • بيانات محاكية" else "لوحة الإدارة والمؤشرات",
            listState = listState,
            bottomPadding = bottomPadding,
            actionsStyle = GlasmioToolbarActionStyle.Separated,
            verticalArrangement = Arrangement.spacedBy(16.dp),
            actions = {
                var menuBtnCenter by remember { mutableStateOf<androidx.compose.ui.geometry.Offset?>(null) }
                var themeBtnCenter by remember { mutableStateOf<androidx.compose.ui.geometry.Offset?>(null) }
                GlasmioMenu(
                    expanded = menuExpanded,
                    onExpandedChange = {
                        if (it && !menuExpanded) state.haptics.tap()
                        menuExpanded = it
                    },
                    itemCount = 5,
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
                    val showSkeleton = com.hassani.electricalpos.electrical_pos_mobile.ui.components.rememberDelayedSkeletonVisibility(
                        isLoading = state.isRefreshing || state.isLoading || state.errorMessage == null,
                        delayMs = 150L,
                    )
                    when {
                        !state.errorMessage.isNullOrBlank() && !state.isRefreshing -> {
                            com.hassani.electricalpos.electrical_pos_mobile.ui.components.PosErrorRetryCard(
                                title = "تعذر تحميل المؤشرات",
                                message = state.errorMessage.orEmpty(),
                                onRetry = {
                                    state.haptics.refresh()
                                    state.refreshAllAsync()
                                },
                                modifier = Modifier.padding(top = 12.dp),
                            )
                        }
                        showSkeleton -> {
                            com.hassani.electricalpos.electrical_pos_mobile.ui.components.DashboardSkeletonSection()
                        }
                        else -> {
                            Spacer(Modifier.height(1.dp))
                        }
                    }
                }
                return@PosPinnedGlassListPage
            }

            item(key = "hero") {
                GlassSurface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = ContinuousRoundedRectangle(28.dp),
                    emphasis = GlassEmphasis.Regular,
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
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
                                    size = 46.dp,
                                    cornerRadius = 14.dp,
                                    useGlassFrame = false,
                                    ambientPulse = true,
                                    onTap = { state.haptics.logoPulse() },
                                )
                                Column {
                                    Text(
                                        text = "مبيعات اليوم",
                                        style = GlasmioTheme.typography.titleSmall.copy(color = colors.secondaryContent, lineHeight = 20.sp),
                                        maxLines = 1,
                                    )
                                    Text(
                                        text = state.currentUser?.fullName ?: "الحاج حساني للتجارة",
                                        style = GlasmioTheme.typography.labelSmall.copy(color = colors.tertiaryContent, lineHeight = 16.sp),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            Spacer(Modifier.width(8.dp))
                            GlassStatusPill(
                                text = PosFormatters.exchangeRateLabel(state.exchangeRate),
                                tint = semantic.accent,
                                background = semantic.accentSoft,
                                systemName = "arrow.left.arrow.right",
                            )
                        }

                        Spacer(Modifier.height(16.dp))

                        Text(
                            text = PosFormatters.usd(dash.todaySales),
                            style = semantic.tabularStyle.copy(
                                fontSize = 34.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.content,
                                lineHeight = 42.sp,
                            ),
                            maxLines = 1,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = PosFormatters.syp(dash.todaySales * state.exchangeRate),
                            style = semantic.tabularStyle.copy(
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                color = colors.secondaryContent,
                                lineHeight = 21.sp,
                            ),
                            maxLines = 1,
                        )

                        Spacer(Modifier.height(14.dp))

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            GlassStatusPill(
                                text = "الربح ${PosFormatters.usdCompact(dash.todayProfit)}",
                                tint = semantic.success,
                                background = semantic.successSoft,
                                systemName = "arrow.up.right",
                            )
                            GlassStatusPill(
                                text = "${dash.todaySalesCount} فاتورة",
                                tint = colors.content,
                                background = if (semantic.isDark) Color.White.copy(alpha = 0.08f) else Color(0x14747480),
                                systemName = "doc.text",
                            )
                        }
                    }
                }
            }

            item(key = "kpis") {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        KpiFrostedCard(
                            title = "مبيعات الشهر",
                            value = PosFormatters.usdCompact(dash.monthSales),
                            subtitle = "الأسبوع ${PosFormatters.usdCompact(dash.weekSales)}",
                            systemName = "chart.line.uptrend.xyaxis",
                            tint = semantic.accent,
                            bg = semantic.accentSoft,
                            modifier = Modifier.weight(1f),
                        )
                        KpiFrostedCard(
                            title = "صافي ربح الشهر",
                            value = PosFormatters.usdCompact(dash.monthProfit),
                            subtitle = "هامش ${PosFormatters.percent(dash.monthMarginPercent)}",
                            systemName = "dollarsign.circle.fill",
                            tint = semantic.success,
                            bg = semantic.successSoft,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        KpiFrostedCard(
                            title = "مصاريف الشهر",
                            value = PosFormatters.usdCompact(dash.monthExpenses),
                            subtitle = "${dash.totalCustomers} عميل مسجّل",
                            systemName = "creditcard.fill",
                            tint = semantic.warning,
                            bg = semantic.warningSoft,
                            modifier = Modifier.weight(1f),
                        )
                        KpiFrostedCard(
                            title = "تنبيهات المخزون",
                            value = PosFormatters.intCount(dash.lowStockCount + dash.outOfStockCount),
                            subtitle = "${dash.outOfStockCount} نافد • ${dash.lowStockCount} منخفض",
                            systemName = "exclamationmark.triangle.fill",
                            tint = if (dash.outOfStockCount > 0) semantic.danger else semantic.warning,
                            bg = if (dash.outOfStockCount > 0) semantic.dangerSoft else semantic.warningSoft,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            item(key = "chart_7d") {
                FrostedChartCard(
                    title = "المبيعات والأرباح — آخر 7 أيام",
                    subtitle = "تحليل يومي مباشر بالدولار الأمريكي",
                ) {
                    GlassSplineChart(points = dash.last7Days)
                }
            }

            item(key = "chart_12m") {
                FrostedChartCard(
                    title = "الأداء الشهري لعام ${dash.selectedYear}",
                    subtitle = "مقارنة المبيعات بصافي الأرباح",
                ) {
                    GlassMonthlyBarChart(points = dash.monthlySales)
                }
            }

            item(key = "chart_cat") {
                FrostedChartCard(
                    title = "توزيع المبيعات حسب التصنيف",
                    subtitle = "أعلى فئات الأجهزة المنزلية مبيعاً",
                ) {
                    GlassCategoryDonutChart(items = dash.categorySales)
                }
            }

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
                            detail = PosFormatters.syp(state.exchangeRate),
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
    }
}

@Composable
private fun KpiFrostedCard(
    title: String,
    value: String,
    subtitle: String,
    systemName: String,
    tint: Color,
    bg: Color,
    modifier: Modifier = Modifier,
) {
    val colors = GlasmioTheme.colors
    val semantic = LocalPosSemanticColors.current
    PosFrostedCard(modifier = modifier, cornerRadius = 24.dp) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = title,
                    style = GlasmioTheme.typography.labelMedium.copy(color = colors.secondaryContent, lineHeight = 18.sp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(6.dp))
                GlassIconBadge(systemName = systemName, tint = tint, background = bg, sizeDp = 30)
            }
            Text(
                text = value,
                style = semantic.tabularStyle.copy(
                    fontSize = 23.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.content,
                    lineHeight = 30.sp,
                ),
                maxLines = 1,
            )
            Text(
                text = subtitle,
                style = semantic.tabularStyle.copy(
                    fontSize = 11.5.sp,
                    color = colors.tertiaryContent,
                    lineHeight = 17.sp,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun FrostedChartCard(
    title: String,
    subtitle: String,
    content: @Composable () -> Unit,
) {
    val colors = GlasmioTheme.colors
    PosFrostedCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 26.dp) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
        ) {
            Text(
                text = title,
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
                text = subtitle,
                style = GlasmioTheme.typography.bodySmall.copy(color = colors.secondaryContent, lineHeight = 18.sp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(14.dp))
            content()
        }
    }
}
