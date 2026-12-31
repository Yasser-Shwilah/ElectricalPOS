package com.hassani.electricalpos.electrical_pos_mobile.ui.charts

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hassani.electricalpos.electrical_pos_mobile.core.CategoryMetric
import com.hassani.electricalpos.electrical_pos_mobile.core.DashboardAnalyticsEngine
import com.hassani.electricalpos.electrical_pos_mobile.core.DashboardCurrency
import com.hassani.electricalpos.electrical_pos_mobile.core.FinancialSeriesPoint
import com.hassani.electricalpos.electrical_pos_mobile.core.LocalReducedMotion
import com.hassani.electricalpos.electrical_pos_mobile.core.MoneyMath
import com.hassani.electricalpos.electrical_pos_mobile.core.PosFormatters
import com.hassani.electricalpos.electrical_pos_mobile.core.PosMotion
import com.hassani.electricalpos.electrical_pos_mobile.data.ChartPoint
import com.hassani.electricalpos.electrical_pos_mobile.data.NameValuePoint
import com.hassani.electricalpos.electrical_pos_mobile.theme.LocalPosSemanticColors
import com.kyant.capsule.ContinuousRoundedRectangle
import io.github.neoruaa.glasmio.core.GlasmioTheme
import io.github.neoruaa.glasmio.icons.SfIcon
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin

// ─── Interactive Multi-Series Time-Series Chart ───────────────────────────────

@Composable
fun InteractiveTrendChart(
    points: List<FinancialSeriesPoint>,
    currency: DashboardCurrency,
    exchangeRate: Double,
    showPurchasesAndExpenses: Boolean = true,
    onPointTick: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val semantic = LocalPosSemanticColors.current
    val colors = GlasmioTheme.colors
    val reducedMotion = LocalReducedMotion.current

    var showSales by remember { mutableStateOf(true) }
    var showProfit by remember { mutableStateOf(true) }
    var showPurchases by remember { mutableStateOf(false) }
    var showExpenses by remember { mutableStateOf(false) }
    var selectedIdx by remember(points) { mutableIntStateOf(-1) }

    val progress = remember { Animatable(if (reducedMotion) 1f else 0f) }
    LaunchedEffect(points.size, points.firstOrNull()?.label, points.lastOrNull()?.salesUsd, reducedMotion) {
        if (reducedMotion) {
            progress.snapTo(1f)
        } else {
            progress.snapTo(0.12f)
            progress.animateTo(1f, tween(durationMillis = 520, easing = FastOutSlowInEasing))
        }
    }

    if (points.isEmpty()) {
        EmptyChartNotice("لا توجد بيانات زمنية كافية لعرض المنحنى حالياً.")
        return
    }

    val hasPurchases = remember(points) { points.any { it.purchasesUsd > 0.0 } }
    val hasExpenses = remember(points) { points.any { it.expensesUsd > 0.0 } }
    val activeMaxRaw = remember(points, showSales, showProfit, showPurchases, showExpenses, showPurchasesAndExpenses) {
        points.maxOf { p ->
            max(
                max(if (showSales) p.salesUsd else 0.0, if (showProfit) p.profitUsd else 0.0),
                max(
                    if (showPurchasesAndExpenses && showPurchases) p.purchasesUsd else 0.0,
                    if (showPurchasesAndExpenses && showExpenses) p.expensesUsd else 0.0,
                ),
            )
        }
    }
    val targetMax = max(50.0, activeMaxRaw * 1.18)
    val animatedMax by animateFloatAsState(
        targetValue = targetMax.toFloat(),
        animationSpec = PosMotion.standard(reducedMotion),
        label = "trend_max_y",
    )
    val safeMax = animatedMax.toDouble().coerceAtLeast(1.0)

    val purchaseColor = semantic.glass.chartPurple
    val expenseColor = semantic.warning

    Column(modifier = modifier.fillMaxWidth()) {
        // Interactive toggleable legend chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ToggleLegendChip(
                color = semantic.accent,
                label = "المبيعات",
                selected = showSales,
                onClick = {
                    if (!showSales || showProfit || showPurchases || showExpenses) {
                        showSales = !showSales
                    }
                },
            )
            ToggleLegendChip(
                color = semantic.success,
                label = "الأرباح",
                selected = showProfit,
                onClick = {
                    if (!showProfit || showSales || showPurchases || showExpenses) {
                        showProfit = !showProfit
                    }
                },
            )
            if (showPurchasesAndExpenses && hasPurchases) {
                ToggleLegendChip(
                    color = purchaseColor,
                    label = "المشتريات",
                    selected = showPurchases,
                    onClick = {
                        if (!showPurchases || showSales || showProfit || showExpenses) {
                            showPurchases = !showPurchases
                        }
                    },
                )
            }
            if (showPurchasesAndExpenses && hasExpenses) {
                ToggleLegendChip(
                    color = expenseColor,
                    label = "المصاريف",
                    selected = showExpenses,
                    onClick = {
                        if (!showExpenses || showSales || showProfit || showPurchases) {
                            showExpenses = !showExpenses
                        }
                    },
                )
            }
        }

        // Contextual floating inspection card when touching/dragging
        val inspectedPoint = points.getOrNull(selectedIdx)
        AnimatedVisibility(
            visible = inspectedPoint != null,
            enter = PosMotion.expandEnter(reducedMotion),
            exit = PosMotion.expandExit(reducedMotion),
        ) {
            inspectedPoint?.let { pt ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp)
                        .clip(ContinuousRoundedRectangle(com.hassani.electricalpos.electrical_pos_mobile.theme.PosRadii.md))
                        .background(if (semantic.isDark) semantic.accentSoft else semantic.glass.subtleOverlay)
                        .border(0.75.dp, semantic.accent.copy(alpha = 0.28f), ContinuousRoundedRectangle(com.hassani.electricalpos.electrical_pos_mobile.theme.PosRadii.md))
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = PosFormatters.ltr(pt.fullDateLabel),
                            style = semantic.tabularStyle.copy(
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.content,
                            ),
                        )
                        if (pt.invoicesCount > 0) {
                            Text(
                                text = "${pt.invoicesCount} فاتورة",
                                style = GlasmioTheme.typography.labelSmall.copy(color = colors.secondaryContent),
                            )
                        }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        if (showSales) {
                            InlineMetricBadge("المبيعات", DashboardAnalyticsEngine.formatDisplay(pt.salesUsd, currency, exchangeRate, compact = true), semantic.accent)
                        }
                        if (showProfit) {
                            InlineMetricBadge("الربح", DashboardAnalyticsEngine.formatDisplay(pt.profitUsd, currency, exchangeRate, compact = true), semantic.success)
                        }
                        if (showPurchasesAndExpenses && showPurchases) {
                            InlineMetricBadge("المشتريات", DashboardAnalyticsEngine.formatDisplay(pt.purchasesUsd, currency, exchangeRate, compact = true), purchaseColor)
                        }
                        if (showPurchasesAndExpenses && showExpenses) {
                            InlineMetricBadge("المصاريف", DashboardAnalyticsEngine.formatDisplay(pt.expensesUsd, currency, exchangeRate, compact = true), expenseColor)
                        }
                    }
                }
            }
        }

        if (inspectedPoint == null) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = "المس أو اسحب على الرسم لاستكشاف تفاصيل كل نقطة",
                style = GlasmioTheme.typography.labelSmall.copy(color = colors.tertiaryContent, fontSize = 10.5.sp),
            )
        }

        Spacer(Modifier.height(10.dp))

        // Always render time axes strictly LTR chronologically so dates read naturally left-to-right
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier
                        .width(46.dp)
                        .height(176.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.End,
                ) {
                    Text(
                        text = DashboardAnalyticsEngine.formatAbbreviated(safeMax, currency, exchangeRate),
                        style = semantic.tabularStyle.copy(fontSize = 9.5.sp, color = colors.tertiaryContent),
                        maxLines = 1,
                    )
                    Text(
                        text = DashboardAnalyticsEngine.formatAbbreviated(safeMax / 2.0, currency, exchangeRate),
                        style = semantic.tabularStyle.copy(fontSize = 9.5.sp, color = colors.tertiaryContent),
                        maxLines = 1,
                    )
                    Text(
                        text = "0",
                        style = semantic.tabularStyle.copy(fontSize = 9.5.sp, color = colors.tertiaryContent),
                        maxLines = 1,
                    )
                }

                Spacer(Modifier.width(6.dp))

                Column(modifier = Modifier.weight(1f)) {
                    val dashEffect = remember { PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f) }
                    val reusableLinePath = remember { Path() }
                    val reusableAreaPath = remember { Path() }
                    val reusableOffsets = remember { ArrayList<Offset>(32) }
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(176.dp)
                            .graphicsLayer {}
                            .pointerInput(points.size) {
                                fun pickIndex(x: Float): Int {
                                    if (points.size <= 1) return 0
                                    val frac = (x / size.width.toFloat()).coerceIn(0f, 1f)
                                    return (frac * (points.size - 1)).roundToInt().coerceIn(0, points.lastIndex)
                                }
                                detectTapGestures { offset ->
                                    val next = pickIndex(offset.x)
                                    selectedIdx = if (selectedIdx == next) -1 else next
                                    onPointTick()
                                }
                            }
                            .pointerInput(points.size) {
                                fun pickIndex(x: Float): Int {
                                    if (points.size <= 1) return 0
                                    val frac = (x / size.width.toFloat()).coerceIn(0f, 1f)
                                    return (frac * (points.size - 1)).roundToInt().coerceIn(0, points.lastIndex)
                                }
                                detectHorizontalDragGestures(
                                    onDragStart = { offset ->
                                        val next = pickIndex(offset.x)
                                        if (next != selectedIdx) {
                                            selectedIdx = next
                                            onPointTick()
                                        }
                                    },
                                    onHorizontalDrag = { change, _ ->
                                        change.consume()
                                        val next = pickIndex(change.position.x)
                                        if (next != selectedIdx) {
                                            selectedIdx = next
                                            onPointTick()
                                        }
                                    },
                                )
                            },
                    ) {
                        val padTop = 10.dp.toPx()
                        val padBottom = 10.dp.toPx()
                        val usableH = size.height - padTop - padBottom
                        val gridColor = colors.separator.copy(alpha = 0.36f)

                        for (i in 0..2) {
                            val y = padTop + usableH * (i / 2f)
                            drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f, pathEffect = if (i == 2) null else dashEffect)
                        }

                        fun fillCoords(selector: (FinancialSeriesPoint) -> Double) {
                            reusableOffsets.clear()
                            val count = points.size
                            if (count == 1) {
                                val v = (selector(points[0]) / safeMax).coerceIn(0.0, 1.0).toFloat() * progress.value
                                reusableOffsets.add(Offset(size.width / 2f, padTop + usableH * (1f - v)))
                                return
                            }
                            val denom = (count - 1).toFloat()
                            val prog = progress.value
                            for (idx in 0 until count) {
                                val x = size.width * (idx / denom)
                                val v = (selector(points[idx]) / safeMax).coerceIn(0.0, 1.0).toFloat() * prog
                                reusableOffsets.add(Offset(x, padTop + usableH * (1f - v)))
                            }
                        }

                        fun fillSmoothPath(target: Path, pts: List<Offset>) {
                            target.reset()
                            if (pts.isEmpty()) return
                            target.moveTo(pts.first().x, pts.first().y)
                            for (i in 1 until pts.size) {
                                val prev = pts[i - 1]
                                val curr = pts[i]
                                val cx = (prev.x + curr.x) / 2f
                                target.cubicTo(cx, prev.y, cx, curr.y, curr.x, curr.y)
                            }
                        }

                        // Crosshair vertical tracking indicator
                        if (selectedIdx in points.indices) {
                            val cx = if (points.size == 1) size.width / 2f else size.width * (selectedIdx.toFloat() / (points.size - 1))
                            drawLine(
                                color = semantic.accent.copy(alpha = 0.55f),
                                start = Offset(cx, padTop - 4.dp.toPx()),
                                end = Offset(cx, size.height - padBottom),
                                strokeWidth = 1.4.dp.toPx(),
                                pathEffect = dashEffect,
                            )
                        }

                        fun drawSeries(
                            pts: List<Offset>,
                            color: Color,
                            strokeDp: Float,
                            withArea: Boolean = false,
                        ) {
                            if (pts.isEmpty()) return
                            fillSmoothPath(reusableLinePath, pts)
                            if (withArea && pts.size > 1) {
                                reusableAreaPath.reset()
                                reusableAreaPath.addPath(reusableLinePath)
                                reusableAreaPath.lineTo(pts.last().x, size.height - padBottom)
                                reusableAreaPath.lineTo(pts.first().x, size.height - padBottom)
                                reusableAreaPath.close()
                                drawPath(
                                    path = reusableAreaPath,
                                    color = color.copy(alpha = if (semantic.isDark) 0.14f else 0.10f),
                                )
                            }
                            if (pts.size > 1) {
                                drawPath(
                                    path = reusableLinePath,
                                    color = color,
                                    style = Stroke(width = strokeDp.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
                                )
                            }
                            pts.forEachIndexed { idx, pt ->
                                val isSel = idx == selectedIdx
                                if (isSel) {
                                    drawCircle(color = color.copy(alpha = 0.28f), radius = 10.dp.toPx(), center = pt)
                                    drawCircle(color = color, radius = 5.dp.toPx(), center = pt)
                                    drawCircle(color = Color.White, radius = 2.dp.toPx(), center = pt)
                                } else if (pts.size <= 12) {
                                    drawCircle(color = color.copy(alpha = 0.22f), radius = 5.dp.toPx(), center = pt)
                                    drawCircle(color = color, radius = 2.6.dp.toPx(), center = pt)
                                }
                            }
                        }

                        if (showPurchasesAndExpenses && showPurchases) {
                            fillCoords { it.purchasesUsd }
                            drawSeries(reusableOffsets, purchaseColor, strokeDp = 2.0f)
                        }
                        if (showPurchasesAndExpenses && showExpenses) {
                            fillCoords { it.expensesUsd }
                            drawSeries(reusableOffsets, expenseColor, strokeDp = 2.0f)
                        }
                        if (showProfit) {
                            fillCoords { it.profitUsd }
                            drawSeries(reusableOffsets, semantic.success, strokeDp = 2.3f)
                        }
                        if (showSales) {
                            fillCoords { it.salesUsd }
                            drawSeries(reusableOffsets, semantic.accent, strokeDp = 2.7f, withArea = true)
                        }
                    }

                    Spacer(Modifier.height(6.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        val step = when {
                            points.size > 10 -> 2
                            else -> 1
                        }
                        points.forEachIndexed { i, p ->
                            val showLabel = i == 0 || i == points.lastIndex || i % step == 0
                            Text(
                                text = if (showLabel) p.label else "",
                                style = semantic.tabularStyle.copy(
                                    fontSize = 9.5.sp,
                                    fontWeight = if (i == selectedIdx) FontWeight.Bold else FontWeight.Normal,
                                    color = if (i == selectedIdx) semantic.accent else colors.secondaryContent,
                                    lineHeight = 14.sp,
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

/** Backward-compatible wrapper so existing references continue compiling cleanly. */
@Composable
fun GlassSplineChart(
    points: List<ChartPoint>,
    modifier: Modifier = Modifier,
) {
    val converted = remember(points) {
        points.map { FinancialSeriesPoint(it.label, it.label, it.sales, it.profit, 0.0, 0.0, 0) }
    }
    InteractiveTrendChart(
        points = converted,
        currency = DashboardCurrency.USD,
        exchangeRate = 1.0,
        showPurchasesAndExpenses = false,
        modifier = modifier,
    )
}

// ─── Interactive Annual Monthly Column Chart ──────────────────────────────────

@Composable
fun InteractiveMonthlyBarChart(
    points: List<ChartPoint>,
    selectedYear: Int,
    availableYears: List<Int>,
    currency: DashboardCurrency,
    exchangeRate: Double,
    onSelectYear: (Int) -> Unit = {},
    onOpenMonthDetail: (monthIndex: Int, point: ChartPoint) -> Unit = { _, _ -> },
    onPointTick: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val semantic = LocalPosSemanticColors.current
    val colors = GlasmioTheme.colors
    val reducedMotion = LocalReducedMotion.current

    var selectedIdx by remember(selectedYear, points.size) { mutableIntStateOf(-1) }
    val progress = remember { Animatable(if (reducedMotion) 1f else 0f) }

    val salesSum = remember(points) { points.sumOf { it.sales } }
    LaunchedEffect(selectedYear, salesSum, reducedMotion) {
        if (reducedMotion) {
            progress.snapTo(1f)
        } else {
            progress.snapTo(0.08f)
            progress.animateTo(1f, spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow))
        }
    }

    if (points.isEmpty()) {
        EmptyChartNotice("لا توجد بيانات شهرية متاحة لعام $selectedYear.")
        return
    }

    val (maxVal, monthlyAvg) = remember(points) {
        val m = max(100.0, points.maxOf { max(it.sales, it.profit) } * 1.14)
        val nonZero = points.filter { it.sales > 0.0 }
        val avg = if (nonZero.isNotEmpty()) nonZero.sumOf { it.sales } / nonZero.size else 0.0
        m to avg
    }

    Column(modifier = modifier.fillMaxWidth()) {
        if (availableYears.size > 1) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(bottom = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                availableYears.forEach { yr ->
                    val isSel = yr == selectedYear
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(if (isSel) semantic.accent else if (semantic.isDark) Color(0x28FFFFFF) else Color(0x120B1F3A))
                            .clickable {
                                if (!isSel) {
                                    onPointTick()
                                    onSelectYear(yr)
                                }
                            }
                            .padding(horizontal = 12.dp, vertical = 5.dp),
                    ) {
                        Text(
                            text = PosFormatters.ltr(yr.toString()),
                            style = semantic.tabularStyle.copy(
                                fontSize = 11.5.sp,
                                fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSel) Color.White else colors.content,
                            ),
                        )
                    }
                }
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ChartLegendDot(color = semantic.accent, label = "المبيعات الشهرية")
            ChartLegendDot(color = semantic.success, label = "الربح الإجمالي")
        }

        Spacer(Modifier.height(12.dp))

        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            val avgDash = remember { PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f) }
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(166.dp)
                    .graphicsLayer {}
                    .pointerInput(points.size) {
                        detectTapGestures { offset ->
                            val groupW = size.width / points.size.toFloat()
                            val idx = (offset.x / groupW).toInt().coerceIn(0, points.lastIndex)
                            selectedIdx = if (selectedIdx == idx) -1 else idx
                            onPointTick()
                        }
                    },
            ) {
                val gridColor = colors.separator.copy(alpha = 0.36f)
                for (i in 0..3) {
                    val y = size.height * (i / 3f)
                    drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                }

                // Dashed monthly average reference line
                if (monthlyAvg > 0.0) {
                    val avgY = size.height - ((monthlyAvg / maxVal).toFloat() * size.height).coerceIn(0f, size.height)
                    drawLine(
                        color = semantic.accent.copy(alpha = 0.40f),
                        start = Offset(0f, avgY),
                        end = Offset(size.width, avgY),
                        strokeWidth = 1.2.dp.toPx(),
                        pathEffect = avgDash,
                    )
                }

                val groupW = size.width / points.size.toFloat()
                val barW = (groupW * 0.30f).coerceAtLeast(3.dp.toPx())
                val gap = 2.dp.toPx()
                val corner = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                val selCorner = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                val selBgColor = semantic.accent.copy(alpha = 0.14f)

                points.forEachIndexed { idx, p ->
                    val isSel = idx == selectedIdx
                    val dim = if (selectedIdx >= 0 && !isSel) 0.36f else 1f
                    val cx = groupW * idx + groupW / 2f

                    if (isSel) {
                        drawRoundRect(
                            color = selBgColor,
                            topLeft = Offset(groupW * idx + 1.dp.toPx(), 0f),
                            size = Size(groupW - 2.dp.toPx(), size.height),
                            cornerRadius = selCorner,
                        )
                    }

                    val sH = ((p.sales / maxVal).toFloat() * size.height * progress.value).coerceAtLeast(if (p.sales > 0) 4f else 2f)
                    val pH = ((p.profit / maxVal).toFloat() * size.height * progress.value).coerceAtLeast(if (p.profit > 0) 4f else 2f)
                    drawRoundRect(
                        color = semantic.accent.copy(alpha = 0.92f * dim),
                        topLeft = Offset(cx - barW - gap / 2f, size.height - sH),
                        size = Size(barW, sH),
                        cornerRadius = corner,
                    )
                    drawRoundRect(
                        color = semantic.success.copy(alpha = 0.88f * dim),
                        topLeft = Offset(cx + gap / 2f, size.height - pH),
                        size = Size(barW, pH),
                        cornerRadius = corner,
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                points.forEachIndexed { i, p ->
                    val isSel = i == selectedIdx
                    Text(
                        text = if (isSel || i % 2 == 0) p.label else "",
                        style = GlasmioTheme.typography.labelSmall.copy(
                            fontSize = 9.sp,
                            fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal,
                            color = if (isSel) semantic.accent else colors.secondaryContent,
                            lineHeight = 14.sp,
                        ),
                        maxLines = 1,
                    )
                }
            }
        }

        // Contextual selected-month panel
        val selPoint = points.getOrNull(selectedIdx)
        AnimatedVisibility(
            visible = selPoint != null,
            enter = fadeIn(tween(150)) + expandVertically(),
            exit = fadeOut(tween(120)) + shrinkVertically(),
        ) {
            selPoint?.let { pt ->
                val margin = MoneyMath.marginPercent(pt.profit, pt.sales)
                val diffVsAvg = pt.sales - monthlyAvg
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp)
                        .clip(ContinuousRoundedRectangle(16.dp))
                        .background(if (semantic.isDark) Color(0x3020324D) else Color(0x100B5CD6))
                        .border(0.75.dp, semantic.accent.copy(alpha = 0.25f), ContinuousRoundedRectangle(16.dp))
                        .clickable { onOpenMonthDetail(selectedIdx, pt) }
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "شهر ${pt.label} ${PosFormatters.ltr(selectedYear.toString())}",
                            style = GlasmioTheme.typography.titleSmall.copy(
                                color = colors.content,
                                fontWeight = FontWeight.Bold,
                            ),
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = "التفاصيل",
                                style = GlasmioTheme.typography.labelSmall.copy(color = semantic.accent, fontWeight = FontWeight.SemiBold),
                            )
                            SfIcon("chevron.left", null, tint = semantic.accent, size = 11.dp)
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        InlineMetricBadge("المبيعات", DashboardAnalyticsEngine.formatDisplay(pt.sales, currency, exchangeRate, compact = true), semantic.accent)
                        InlineMetricBadge("الربح", DashboardAnalyticsEngine.formatDisplay(pt.profit, currency, exchangeRate, compact = true), semantic.success)
                        InlineMetricBadge("الهامش", PosFormatters.percent(margin), colors.content)
                    }
                    if (monthlyAvg > 0.0 && pt.sales > 0.0) {
                        val above = diffVsAvg >= 0
                        Text(
                            text = (if (above) "أعلى من المتوسط الشهري بـ " else "أقل من المتوسط الشهري بـ ") +
                                DashboardAnalyticsEngine.formatDisplay(kotlin.math.abs(diffVsAvg), currency, exchangeRate, compact = true),
                            style = GlasmioTheme.typography.labelSmall.copy(
                                color = if (above) semantic.success else semantic.warning,
                            ),
                        )
                    }
                }
            }
        }
        if (selPoint == null) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = "اضغط على أي شهر لعرض أدائه التفصيلي ومقارنته بالمتوسط",
                style = GlasmioTheme.typography.labelSmall.copy(color = colors.tertiaryContent, fontSize = 10.5.sp),
            )
        }
    }
}

@Composable
fun GlassMonthlyBarChart(
    points: List<ChartPoint>,
    modifier: Modifier = Modifier,
) {
    InteractiveMonthlyBarChart(
        points = points,
        selectedYear = java.util.Calendar.getInstance().get(java.util.Calendar.YEAR),
        availableYears = emptyList(),
        currency = DashboardCurrency.USD,
        exchangeRate = 1.0,
        modifier = modifier,
    )
}

// ─── Interactive Category Donut Chart ─────────────────────────────────────────

@Composable
fun InteractiveCategoryDonutChart(
    salesItems: List<NameValuePoint>,
    profitItems: List<NameValuePoint>,
    inventoryItems: List<NameValuePoint>,
    currency: DashboardCurrency,
    exchangeRate: Double,
    onOpenCategoryDetail: (categoryName: String) -> Unit = {},
    onSelectTick: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val semantic = LocalPosSemanticColors.current
    val colors = GlasmioTheme.colors
    val reducedMotion = LocalReducedMotion.current

    var activeMetric by remember { mutableStateOf(CategoryMetric.SALES) }
    var selectedIdx by remember(activeMetric) { mutableIntStateOf(-1) }

    val availableMetrics = remember(salesItems, profitItems, inventoryItems) {
        buildList {
            if (salesItems.any { it.value > 0 }) add(CategoryMetric.SALES)
            if (profitItems.any { it.value > 0 }) add(CategoryMetric.PROFIT)
            if (inventoryItems.any { it.value > 0 }) add(CategoryMetric.INVENTORY)
        }.ifEmpty { listOf(CategoryMetric.SALES) }
    }
    if (activeMetric !in availableMetrics) activeMetric = availableMetrics.first()

    val (items, total) = remember(activeMetric, salesItems, profitItems, inventoryItems) {
        val list = when (activeMetric) {
            CategoryMetric.SALES -> salesItems
            CategoryMetric.PROFIT -> profitItems
            CategoryMetric.INVENTORY -> inventoryItems
        }.filter { it.value > 0.0 }
        list to list.sumOf { it.value }
    }

    val progress = remember { Animatable(if (reducedMotion) 1f else 0f) }
    LaunchedEffect(activeMetric, items.size, reducedMotion) {
        if (reducedMotion) {
            progress.snapTo(1f)
        } else {
            progress.snapTo(0f)
            progress.animateTo(1f, spring(dampingRatio = 0.86f, stiffness = Spring.StiffnessMediumLow))
        }
    }

    if (items.isEmpty() || total <= 0.0) {
        EmptyChartNotice("لا توجد بيانات تصنيفات متاحة حالياً.")
        return
    }

    val selectedItem = items.getOrNull(selectedIdx)
    val formatVal: (Double) -> String = { v ->
        if (activeMetric == CategoryMetric.INVENTORY) {
            "${PosFormatters.intCount(v.roundToInt())} قطعة"
        } else {
            DashboardAnalyticsEngine.formatAbbreviated(v, currency, exchangeRate)
        }
    }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (availableMetrics.size > 1) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                availableMetrics.forEach { metric ->
                    val isSel = metric == activeMetric
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(if (isSel) semantic.accent else if (semantic.isDark) Color(0x28FFFFFF) else Color(0x120B1F3A))
                            .clickable {
                                if (!isSel) {
                                    onSelectTick()
                                    activeMetric = metric
                                }
                            }
                            .padding(horizontal = 12.dp, vertical = 5.dp),
                    ) {
                        Text(
                            text = metric.label,
                            style = GlasmioTheme.typography.labelSmall.copy(
                                color = if (isSel) Color.White else colors.content,
                                fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                            ),
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Box(
                modifier = Modifier.size(144.dp),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(
                    modifier = Modifier
                        .size(136.dp)
                        .graphicsLayer {}
                        .pointerInput(items) {
                            detectTapGestures { offset ->
                                val cx = size.width / 2f
                                val cy = size.height / 2f
                                val dx = offset.x - cx
                                val dy = offset.y - cy
                                val dist = hypot(dx, dy)
                                val outerR = size.width / 2f
                                if (dist < outerR * 0.36f || dist > outerR) {
                                    selectedIdx = -1
                                    return@detectTapGestures
                                }
                                var angle = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat() + 90f
                                if (angle < 0f) angle += 360f
                                var acc = 0f
                                var hit = -1
                                items.forEachIndexed { idx, item ->
                                    val sweep = ((item.value / total) * 360.0).toFloat()
                                    if (angle in acc..(acc + sweep)) {
                                        hit = idx
                                    }
                                    acc += sweep
                                }
                                selectedIdx = if (selectedIdx == hit) -1 else hit
                                onSelectTick()
                            }
                        },
                ) {
                    val baseStroke = 17.dp.toPx()
                    val selectedStroke = 23.dp.toPx()
                    val baseStrokeStyle = Stroke(width = baseStroke, cap = StrokeCap.Butt)
                    val selectedStrokeStyle = Stroke(width = selectedStroke, cap = StrokeCap.Butt)
                    val inset = selectedStroke / 2f + 3.dp.toPx()
                    val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)
                    val topLeft = Offset(inset, inset)
                    var startAngle = -90f
                    val gap = if (items.size > 1) 2.5f else 0f

                    items.forEachIndexed { i, item ->
                        val isSel = i == selectedIdx
                        val dim = if (selectedIdx >= 0 && !isSel) 0.35f else 1f
                        val sweep = ((item.value / total) * 360.0 * progress.value).toFloat()
                        val drawSweep = (sweep - gap).coerceAtLeast(0.6f)
                        drawArc(
                            color = semantic.chartPalette[i % semantic.chartPalette.size].copy(alpha = dim),
                            startAngle = startAngle,
                            sweepAngle = drawSweep,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = if (isSel) selectedStrokeStyle else baseStrokeStyle,
                        )
                        startAngle += sweep
                    }
                }
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(horizontal = 24.dp),
                ) {
                    Text(
                        text = selectedItem?.name ?: "الإجمالي",
                        style = GlasmioTheme.typography.labelSmall.copy(
                            color = colors.secondaryContent,
                            lineHeight = 14.sp,
                            fontSize = 10.sp,
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        text = formatVal(selectedItem?.value ?: total),
                        style = semantic.tabularStyle.copy(
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.content,
                            lineHeight = 18.sp,
                        ),
                        maxLines = 1,
                    )
                    if (selectedItem != null) {
                        Text(
                            text = PosFormatters.percent(MoneyMath.marginPercent(selectedItem.value, total)),
                            style = semantic.tabularStyle.copy(
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = semantic.accent,
                            ),
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                items.forEachIndexed { i, item ->
                    val isSel = i == selectedIdx
                    val pct = MoneyMath.marginPercent(item.value, total)
                    val dotColor = semantic.chartPalette[i % semantic.chartPalette.size]
                    val rowBg by animateColorAsState(
                        targetValue = if (isSel) dotColor.copy(alpha = 0.14f) else Color.Transparent,
                        animationSpec = tween(150),
                        label = "donut_row_bg",
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(ContinuousRoundedRectangle(10.dp))
                            .background(rowBg)
                            .clickable {
                                onSelectTick()
                                selectedIdx = if (isSel) -1 else i
                            }
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            Modifier
                                .size(if (isSel) 11.dp else 8.dp)
                                .background(dotColor, CircleShape),
                        )
                        Spacer(Modifier.width(7.dp))
                        Text(
                            text = item.name,
                            style = GlasmioTheme.typography.bodySmall.copy(
                                color = colors.content,
                                fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                                lineHeight = 17.sp,
                            ),
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = PosFormatters.percent(pct),
                            style = semantic.tabularStyle.copy(
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isSel) dotColor else colors.secondaryContent,
                            ),
                        )
                    }
                }
            }
        }

        // Direct drill-down action for selected category
        AnimatedVisibility(
            visible = selectedItem != null,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically(),
        ) {
            selectedItem?.let { cat ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(ContinuousRoundedRectangle(12.dp))
                        .background(semantic.accentSoft)
                        .clickable { onOpenCategoryDetail(cat.name) }
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "استعراض منتجات «${cat.name}» (${formatVal(cat.value)})",
                        style = GlasmioTheme.typography.labelMedium.copy(
                            color = semantic.accent,
                            fontWeight = FontWeight.Bold,
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(8.dp))
                    SfIcon("chevron.left", null, tint = semantic.accent, size = 12.dp)
                }
            }
        }
    }
}

@Composable
fun GlassCategoryDonutChart(
    items: List<NameValuePoint>,
    modifier: Modifier = Modifier,
) {
    InteractiveCategoryDonutChart(
        salesItems = items,
        profitItems = emptyList(),
        inventoryItems = emptyList(),
        currency = DashboardCurrency.USD,
        exchangeRate = 1.0,
        modifier = modifier,
    )
}

// ─── Interactive Horizontal Product Ranking Chart ────────────────────────────

@androidx.compose.runtime.Immutable
data class RankingBarRow(
    val id: String,
    val title: String,
    val subtitle: String,
    val value: Double,
    val formattedValue: String,
    val accent: Color,
)

@Composable
fun InteractiveHorizontalRankingChart(
    rows: List<RankingBarRow>,
    onRowClick: (RankingBarRow) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = GlasmioTheme.colors
    val semantic = LocalPosSemanticColors.current
    val reducedMotion = LocalReducedMotion.current
    if (rows.isEmpty()) {
        EmptyChartNotice("لا توجد أصناف مطابقة للعرض حالياً.")
        return
    }
    val maxValue = remember(rows) { max(1.0, rows.maxOf { it.value }) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        rows.forEachIndexed { idx, row ->
            val ratio = (row.value / maxValue).coerceIn(0.0, 1.0).toFloat()
            val animRatio by animateFloatAsState(
                targetValue = ratio,
                animationSpec = PosMotion.standard(reducedMotion),
                label = "rank_bar_$idx",
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(ContinuousRoundedRectangle(14.dp))
                    .clickable { onRowClick(row) }
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(row.accent.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = PosFormatters.ltr("${idx + 1}"),
                                style = semantic.tabularStyle.copy(
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = row.accent,
                                ),
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = row.title,
                                style = GlasmioTheme.typography.titleSmall.copy(
                                    fontSize = 13.sp,
                                    color = colors.content,
                                    fontWeight = FontWeight.SemiBold,
                                    lineHeight = 18.sp,
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = row.subtitle,
                                style = GlasmioTheme.typography.labelSmall.copy(
                                    fontSize = 10.5.sp,
                                    color = colors.tertiaryContent,
                                    lineHeight = 14.sp,
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = row.formattedValue,
                        style = semantic.tabularStyle.copy(
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = row.accent,
                        ),
                        maxLines = 1,
                    )
                }
                val barBrush = remember(row.accent) {
                    Brush.horizontalGradient(
                        listOf(row.accent, row.accent.copy(alpha = 0.62f)),
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(CircleShape)
                        .background(if (semantic.isDark) Color.White.copy(alpha = 0.08f) else Color(0x120B1F3A)),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(animRatio.coerceAtLeast(0.03f))
                            .fillMaxHeight()
                            .clip(CircleShape)
                            .background(barBrush),
                    )
                }
            }
        }
    }
}

// ─── Shared Helpers ───────────────────────────────────────────────────────────

@Composable
private fun ToggleLegendChip(
    color: Color,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = GlasmioTheme.colors
    val semantic = LocalPosSemanticColors.current
    val bg by animateColorAsState(
        targetValue = if (selected) color.copy(alpha = if (semantic.isDark) 0.24f else 0.14f) else Color.Transparent,
        animationSpec = tween(150),
        label = "legend_bg",
    )
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(bg)
            .border(
                width = 0.75.dp,
                color = if (selected) color.copy(alpha = 0.45f) else colors.separator.copy(alpha = 0.45f),
                shape = CircleShape,
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Box(
            Modifier
                .size(7.dp)
                .background(if (selected) color else colors.tertiaryContent.copy(alpha = 0.4f), CircleShape),
        )
        Text(
            text = label,
            style = GlasmioTheme.typography.labelSmall.copy(
                fontSize = 11.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                color = if (selected) colors.content else colors.tertiaryContent,
                lineHeight = 14.sp,
            ),
            maxLines = 1,
        )
    }
}

@Composable
private fun InlineMetricBadge(label: String, value: String, color: Color) {
    val colors = GlasmioTheme.colors
    val semantic = LocalPosSemanticColors.current
    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
        Text(
            text = label,
            style = GlasmioTheme.typography.labelSmall.copy(fontSize = 10.sp, color = colors.secondaryContent, lineHeight = 13.sp),
        )
        Text(
            text = value,
            style = semantic.tabularStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.Bold, color = color, lineHeight = 16.sp),
        )
    }
}

@Composable
private fun ChartLegendDot(color: Color, label: String) {
    val colors = GlasmioTheme.colors
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .size(8.dp)
                .background(color, CircleShape),
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = label,
            style = GlasmioTheme.typography.labelSmall.copy(color = colors.secondaryContent, lineHeight = 16.sp),
        )
    }
}

@Composable
private fun EmptyChartNotice(message: String) {
    val colors = GlasmioTheme.colors
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(92.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = message,
            style = GlasmioTheme.typography.bodySmall.copy(color = colors.secondaryContent),
            textAlign = TextAlign.Center,
        )
    }
}
