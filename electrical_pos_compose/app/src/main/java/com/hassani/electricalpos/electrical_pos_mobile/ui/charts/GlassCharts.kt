package com.hassani.electricalpos.electrical_pos_mobile.ui.charts

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hassani.electricalpos.electrical_pos_mobile.core.PosFormatters
import com.hassani.electricalpos.electrical_pos_mobile.data.ChartPoint
import com.hassani.electricalpos.electrical_pos_mobile.data.NameValuePoint
import com.hassani.electricalpos.electrical_pos_mobile.theme.LocalPosSemanticColors
import io.github.neoruaa.glasmio.core.GlasmioTheme
import kotlin.math.max

@Composable
fun GlassSplineChart(
    points: List<ChartPoint>,
    modifier: Modifier = Modifier,
) {
    val semantic = LocalPosSemanticColors.current
    val colors = GlasmioTheme.colors
    var animatedOnce by rememberSaveable { mutableStateOf(false) }
    val progress = remember { Animatable(if (animatedOnce) 1f else 0f) }

    LaunchedEffect(points.size) {
        if (!animatedOnce) {
            progress.animateTo(1f, spring(dampingRatio = 0.86f, stiffness = Spring.StiffnessMediumLow))
            animatedOnce = true
        } else {
            progress.snapTo(1f)
        }
    }

    if (points.isEmpty()) return
    val maxVal = max(100.0, points.maxOf { max(it.sales, it.profit) } * 1.15)

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ChartLegendDot(color = semantic.accent, label = "المبيعات")
            ChartLegendDot(color = semantic.success, label = "الأرباح")
        }
        Spacer(Modifier.height(14.dp))
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(170.dp),
        ) {
            val padTop = 10.dp.toPx()
            val padBottom = 10.dp.toPx()
            val usableH = size.height - padTop - padBottom
            val gridColor = colors.separator.copy(alpha = 0.45f)

            for (i in 0..3) {
                val y = padTop + usableH * (i / 3f)
                drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
            }

            fun coords(selector: (ChartPoint) -> Double): List<Offset> {
                val count = points.size
                if (count == 1) {
                    val v = (selector(points[0]) / maxVal).toFloat() * progress.value
                    return listOf(Offset(size.width / 2f, padTop + usableH * (1f - v)))
                }
                return points.mapIndexed { idx, p ->
                    val x = size.width * (idx.toFloat() / (count - 1))
                    val v = (selector(p) / maxVal).toFloat() * progress.value
                    Offset(x, padTop + usableH * (1f - v))
                }
            }

            fun buildSmoothPath(pts: List<Offset>): Path {
                val path = Path()
                if (pts.isEmpty()) return path
                path.moveTo(pts.first().x, pts.first().y)
                for (i in 1 until pts.size) {
                    val prev = pts[i - 1]
                    val curr = pts[i]
                    val cx = (prev.x + curr.x) / 2f
                    path.cubicTo(cx, prev.y, cx, curr.y, curr.x, curr.y)
                }
                return path
            }

            val salesPts = coords { it.sales }
            val profitPts = coords { it.profit }

            val salesLine = buildSmoothPath(salesPts)
            val areaPath = Path().apply {
                addPath(salesLine)
                lineTo(salesPts.last().x, size.height - padBottom)
                lineTo(salesPts.first().x, size.height - padBottom)
                close()
            }
            drawPath(
                path = areaPath,
                brush = Brush.verticalGradient(
                    colors = listOf(semantic.accent.copy(alpha = 0.28f), semantic.accent.copy(alpha = 0.01f)),
                    startY = padTop,
                    endY = size.height - padBottom,
                ),
            )
            drawPath(
                path = salesLine,
                color = semantic.accent,
                style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
            drawPath(
                path = buildSmoothPath(profitPts),
                color = semantic.success,
                style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
            )

            salesPts.forEach { pt ->
                drawCircle(color = semantic.accent.copy(alpha = 0.25f), radius = 6.dp.toPx(), center = pt)
                drawCircle(color = semantic.accent, radius = 3.2.dp.toPx(), center = pt)
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            points.forEach { p ->
                Text(
                    text = PosFormatters.ltr(p.label),
                    style = semantic.tabularStyle.copy(fontSize = 10.sp, color = colors.secondaryContent, lineHeight = 14.sp),
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
fun GlassMonthlyBarChart(
    points: List<ChartPoint>,
    modifier: Modifier = Modifier,
) {
    val semantic = LocalPosSemanticColors.current
    val colors = GlasmioTheme.colors
    var animatedOnce by rememberSaveable { mutableStateOf(false) }
    val progress = remember { Animatable(if (animatedOnce) 1f else 0f) }

    LaunchedEffect(points.size) {
        if (!animatedOnce) {
            progress.animateTo(1f, spring(dampingRatio = 0.86f, stiffness = Spring.StiffnessMediumLow))
            animatedOnce = true
        } else {
            progress.snapTo(1f)
        }
    }

    if (points.isEmpty()) return
    val maxVal = max(100.0, points.maxOf { max(it.sales, it.profit) } * 1.12)

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ChartLegendDot(color = semantic.accent, label = "المبيعات الشهرية")
            ChartLegendDot(color = semantic.success, label = "صافي الربح")
        }
        Spacer(Modifier.height(14.dp))
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(160.dp),
        ) {
            val gridColor = colors.separator.copy(alpha = 0.40f)
            for (i in 0..3) {
                val y = size.height * (i / 3f)
                drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
            }
            val groupW = size.width / points.size.toFloat()
            val barW = (groupW * 0.30f).coerceAtLeast(3.dp.toPx())
            val gap = 2.dp.toPx()

            points.forEachIndexed { idx, p ->
                val cx = groupW * idx + groupW / 2f
                val sH = ((p.sales / maxVal).toFloat() * size.height * progress.value).coerceAtLeast(2f)
                val pH = ((p.profit / maxVal).toFloat() * size.height * progress.value).coerceAtLeast(2f)
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        listOf(semantic.accent, semantic.accent.copy(alpha = 0.55f)),
                        startY = size.height - sH,
                        endY = size.height,
                    ),
                    topLeft = Offset(cx - barW - gap / 2f, size.height - sH),
                    size = Size(barW, sH),
                    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                )
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        listOf(semantic.success, semantic.success.copy(alpha = 0.55f)),
                        startY = size.height - pH,
                        endY = size.height,
                    ),
                    topLeft = Offset(cx + gap / 2f, size.height - pH),
                    size = Size(barW, pH),
                    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            points.forEachIndexed { i, p ->
                Text(
                    text = if (i % 2 == 0) p.label else "",
                    style = GlasmioTheme.typography.labelSmall.copy(fontSize = 9.sp, color = colors.secondaryContent, lineHeight = 14.sp),
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
fun GlassCategoryDonutChart(
    items: List<NameValuePoint>,
    modifier: Modifier = Modifier,
) {
    val semantic = LocalPosSemanticColors.current
    val colors = GlasmioTheme.colors
    var animatedOnce by rememberSaveable { mutableStateOf(false) }
    val progress = remember { Animatable(if (animatedOnce) 1f else 0f) }

    LaunchedEffect(items.size) {
        if (!animatedOnce) {
            progress.animateTo(1f, spring(dampingRatio = 0.86f, stiffness = Spring.StiffnessMediumLow))
            animatedOnce = true
        } else {
            progress.snapTo(1f)
        }
    }

    val total = items.sumOf { it.value }
    if (items.isEmpty() || total <= 0.0) return

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        Box(
            modifier = Modifier.size(134.dp),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(Modifier.size(126.dp)) {
                val stroke = 17.dp.toPx()
                val arcSize = Size(size.width - stroke, size.height - stroke)
                val topLeft = Offset(stroke / 2f, stroke / 2f)
                var startAngle = -90f
                val gap = if (items.size > 1) 2.5f else 0f

                items.forEachIndexed { i, item ->
                    val sweep = ((item.value / total) * 360.0 * progress.value).toFloat()
                    val drawSweep = (sweep - gap).coerceAtLeast(0.5f)
                    drawArc(
                        color = semantic.chartPalette[i % semantic.chartPalette.size],
                        startAngle = startAngle,
                        sweepAngle = drawSweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = stroke, cap = StrokeCap.Butt),
                    )
                    startAngle += sweep
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "الإجمالي",
                    style = GlasmioTheme.typography.labelSmall.copy(color = colors.secondaryContent, lineHeight = 15.sp),
                )
                Text(
                    text = PosFormatters.usdCompact(total),
                    style = semantic.tabularStyle.copy(
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.content,
                        lineHeight = 20.sp,
                    ),
                )
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(9.dp),
        ) {
            items.forEachIndexed { i, item ->
                val pct = (item.value / total) * 100.0
                val dotColor = semantic.chartPalette[i % semantic.chartPalette.size]
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        Modifier
                            .size(9.dp)
                            .background(dotColor, CircleShape),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = item.name,
                        style = GlasmioTheme.typography.bodySmall.copy(
                            color = colors.content,
                            fontWeight = FontWeight.Medium,
                            lineHeight = 18.sp,
                        ),
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = PosFormatters.percent(pct),
                        style = semantic.tabularStyle.copy(
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.secondaryContent,
                            lineHeight = 16.sp,
                        ),
                    )
                }
            }
        }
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
