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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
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
import com.kyant.capsule.ContinuousRoundedRectangle
import io.github.neoruaa.glasmio.core.GlasmioTheme
import io.github.neoruaa.glasmio.glass.GlassEmphasis
import io.github.neoruaa.glasmio.glass.GlassSurface
import io.github.neoruaa.glasmio.icons.SfIcon
import io.github.neoruaa.glasmio.scaffold.GlasmioContentUnavailableConfiguration
import io.github.neoruaa.glasmio.scaffold.GlasmioContentUnavailableView
import io.github.neoruaa.glasmio.scaffold.GlasmioPinnedListPage
import io.github.neoruaa.glasmio.scaffold.GlasmioPullToRefreshBox
import io.github.neoruaa.glasmio.ui.GlasmioCardTitle
import io.github.neoruaa.glasmio.ui.GlasmioGroupedList
import io.github.neoruaa.glasmio.ui.GlasmioIconButton
import io.github.neoruaa.glasmio.ui.GlasmioListRow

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

    GlasmioPullToRefreshBox(
        isRefreshing = state.isRefreshing,
        onRefresh = { state.refreshAllAsync() },
        indicatorPadding = PaddingValues(top = 64.dp),
        modifier = modifier.fillMaxSize(),
    ) {
        GlasmioPinnedListPage(
            title = "الحاج حساني",
            subtitle = if (state.isDemoMode) "وضع التجربة • بيانات محاكية" else "لوحة الإدارة والمؤشرات",
            listState = listState,
            bottomPadding = bottomPadding,
            backgroundColor = Color.Transparent,
            verticalArrangement = Arrangement.spacedBy(16.dp),
            actions = {
                GlasmioIconButton(onClick = { state.refreshAllAsync() }) {
                    SfIcon(
                        systemName = "arrow.clockwise",
                        contentDescription = "تحديث",
                        tint = colors.content,
                        size = 17.dp,
                    )
                }
                GlasmioIconButton(
                    onClick = { state.updateSettings { it.copy(isDark = !it.isDark) } },
                ) {
                    SfIcon(
                        systemName = if (semantic.isDark) "sun.max.fill" else "moon.fill",
                        contentDescription = "تبديل المظهر",
                        tint = colors.content,
                        size = 17.dp,
                    )
                }
            },
        ) {
            if (dash == null) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 72.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        GlasmioContentUnavailableView(
                            GlasmioContentUnavailableConfiguration.loading(text = "جارٍ تحميل المؤشرات..."),
                        )
                    }
                }
                return@GlasmioPinnedListPage
            }

            // Hero Financial Card with official Hassani logo
            item {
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
                                    size = 42.dp,
                                    cornerRadius = 13.dp,
                                    useGlassFrame = false,
                                )
                                Column {
                                    Text(
                                        text = "مبيعات اليوم",
                                        style = GlasmioTheme.typography.titleSmall.copy(color = colors.secondaryContent),
                                    )
                                    Text(
                                        text = state.currentUser?.fullName ?: "مركز الحاج حساني",
                                        style = GlasmioTheme.typography.labelSmall.copy(color = colors.tertiaryContent),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            GlassStatusPill(
                                text = "1$ = ${PosFormatters.intCount(state.exchangeRate.toInt())} ل.س",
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
                            ),
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = PosFormatters.syp(dash.todaySales * state.exchangeRate),
                            style = semantic.tabularStyle.copy(
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                color = colors.secondaryContent,
                            ),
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

            // 2x2 KPI Grid
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        KpiGlassCard(
                            title = "مبيعات الشهر",
                            value = PosFormatters.usdCompact(dash.monthSales),
                            subtitle = "الأسبوع ${PosFormatters.usdCompact(dash.weekSales)}",
                            systemName = "chart.line.uptrend.xyaxis",
                            tint = semantic.accent,
                            bg = semantic.accentSoft,
                            modifier = Modifier.weight(1f),
                        )
                        KpiGlassCard(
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
                        KpiGlassCard(
                            title = "مصاريف الشهر",
                            value = PosFormatters.usdCompact(dash.monthExpenses),
                            subtitle = "${dash.totalCustomers} عميل مسجّل",
                            systemName = "creditcard.fill",
                            tint = semantic.warning,
                            bg = semantic.warningSoft,
                            modifier = Modifier.weight(1f),
                        )
                        KpiGlassCard(
                            title = "تنبيهات المخزون",
                            value = "${dash.lowStockCount + dash.outOfStockCount}",
                            subtitle = "${dash.outOfStockCount} نافد • ${dash.lowStockCount} منخفض",
                            systemName = "exclamationmark.triangle.fill",
                            tint = if (dash.outOfStockCount > 0) semantic.danger else semantic.warning,
                            bg = if (dash.outOfStockCount > 0) semantic.dangerSoft else semantic.warningSoft,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            // 7-Day Spline Chart
            item {
                GlassChartCard(
                    title = "المبيعات والأرباح — آخر 7 أيام",
                    subtitle = "تحليل يومي مباشر بالدولار الأمريكي",
                ) {
                    GlassSplineChart(points = dash.last7Days)
                }
            }

            // 12-Month Dual Bar Chart
            item {
                GlassChartCard(
                    title = "الأداء الشهري لعام ${dash.selectedYear}",
                    subtitle = "مقارنة المبيعات بصافي الأرباح",
                ) {
                    GlassMonthlyBarChart(points = dash.monthlySales)
                }
            }

            // Category Donut Chart
            item {
                GlassChartCard(
                    title = "توزيع المبيعات حسب التصنيف",
                    subtitle = "أعلى فئات الأجهزة المنزلية مبيعاً",
                ) {
                    GlassCategoryDonutChart(items = dash.categorySales)
                }
            }

            // Quick Actions Grouped List (native Glasmio)
            item {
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
                            onClick = { state.activeTab = AppTab.Pos },
                        )
                        GlasmioListRow(
                            title = "تعديل سعر الصرف النشط",
                            detail = "${PosFormatters.intCount(state.exchangeRate.toInt())} ل.س",
                            leading = {
                                GlassIconBadge("arrow.left.arrow.right", semantic.success, semantic.successSoft, sizeDp = 34)
                            },
                            onClick = onOpenExchangeSheet,
                        )
                        GlasmioListRow(
                            title = "استعراض سجل الفواتير",
                            detail = "${state.invoices.size}",
                            leading = {
                                GlassIconBadge("doc.text.fill", semantic.warning, semantic.warningSoft, sizeDp = 34)
                            },
                            onClick = onOpenInvoicesSheet,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun KpiGlassCard(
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
    GlassSurface(
        modifier = modifier,
        shape = ContinuousRoundedRectangle(24.dp),
        emphasis = GlassEmphasis.Regular,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = title,
                    style = GlasmioTheme.typography.labelMedium.copy(color = colors.secondaryContent),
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
                ),
                maxLines = 1,
            )
            Text(
                text = subtitle,
                style = semantic.tabularStyle.copy(
                    fontSize = 11.5.sp,
                    color = colors.tertiaryContent,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun GlassChartCard(
    title: String,
    subtitle: String,
    content: @Composable () -> Unit,
) {
    val colors = GlasmioTheme.colors
    GlassSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = ContinuousRoundedRectangle(26.dp),
        emphasis = GlassEmphasis.Regular,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
        ) {
            Text(
                text = title,
                style = GlasmioTheme.typography.titleMedium.copy(color = colors.content, fontWeight = FontWeight.Bold),
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = GlasmioTheme.typography.bodySmall.copy(color = colors.secondaryContent),
            )
            Spacer(Modifier.height(14.dp))
            content()
        }
    }
}
