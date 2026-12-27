import 'package:fl_chart/fl_chart.dart';
import 'package:material_ui/material_ui.dart';
import '../../core/models/pos_models.dart';
import '../../core/motion/motion_widgets.dart';
import '../../core/state/app_controller.dart';
import '../../core/theme/app_colors.dart';
import '../../core/theme/app_tokens.dart';
import '../../core/utils/formatters.dart';
import '../../core/widgets/liquid_glass.dart';

class DashboardScreen extends StatelessWidget {
  final AppController controller;
  final void Function(int) onQuickNavigate;

  const DashboardScreen({
    super.key,
    required this.controller,
    required this.onQuickNavigate,
  });

  @override
  Widget build(BuildContext context) {
    final c = controller;
    final d = c.dashboard;

    return RefreshIndicator(
      onRefresh: c.refreshAll,
      color: context.accentColor,
      child: ListView(
        padding: const EdgeInsets.fromLTRB(16, 12, 16, 114),
        physics: const AlwaysScrollableScrollPhysics(parent: BouncingScrollPhysics()),
        children: [
          // Clean Executive Header
          SafeArea(
            bottom: false,
            child: Row(
              children: [
                LiquidGlassSurface(
                  tier: GlassTier.elevated,
                  width: 44,
                  height: 44,
                  borderRadius: 14,
                  child: Center(
                    child: Text(
                      c.currentUser?.initial ?? 'م',
                      style: TextStyle(
                        color: context.accentColor,
                        fontSize: 18,
                        fontWeight: FontWeight.w700,
                      ),
                    ),
                  ),
                ),
                const SizedBox(width: 12),
                Expanded(
                  child: Column(
                    crossAxisAlignment: CrossAxisAlignment.start,
                    children: [
                      Text(
                        'مرحباً، ${c.currentUser?.fullName ?? 'المدير'}',
                        style: Theme.of(context).textTheme.titleLarge,
                        maxLines: 1,
                        overflow: TextOverflow.ellipsis,
                      ),
                      Row(
                        children: [
                          Text(c.currentUser?.roleLabel ?? '', style: Theme.of(context).textTheme.bodySmall),
                          if (c.isDemoMode) ...[
                            const SizedBox(width: 8),
                            LiquidGlassBadge(
                              label: 'عرض تجريبي',
                              color: context.warningColor,
                            ),
                          ],
                        ],
                      ),
                    ],
                  ),
                ),
                LiquidGlassIconButton(
                  icon: c.isDarkMode ? Icons.light_mode_outlined : Icons.dark_mode_outlined,
                  tooltip: 'تغيير المظهر',
                  onTap: c.toggleTheme,
                ),
              ],
            ),
          ),
          const SizedBox(height: 16),

          // Hero Financial Summary Card (Elevated Frosted Glass)
          FadeSlideIn(
            child: LiquidGlassSurface(
              tier: GlassTier.elevated,
              borderRadius: AppTokens.rXl,
              padding: const EdgeInsets.all(20),
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Wrap(
                    alignment: WrapAlignment.spaceBetween,
                    crossAxisAlignment: WrapCrossAlignment.center,
                    spacing: 8,
                    runSpacing: 8,
                    children: [
                      Text('ملخص مبيعات اليوم', style: Theme.of(context).textTheme.titleSmall),
                      PressBounce(
                        onTap: () => onQuickNavigate(3),
                        child: LiquidGlassSurface(
                          tier: GlassTier.inset,
                          borderRadius: AppTokens.rPill,
                          padding: const EdgeInsets.symmetric(horizontal: 10, vertical: 4),
                          child: Row(
                            mainAxisSize: MainAxisSize.min,
                            children: [
                              Icon(Icons.currency_exchange_rounded, size: 13, color: context.accentColor),
                              const SizedBox(width: 5),
                              Text(
                                '1\$ = ${PosFormatters.syp(c.exchangeRate)}',
                                textDirection: TextDirection.ltr,
                                style: TextStyle(
                                  fontSize: 11.5,
                                  fontWeight: FontWeight.w700,
                                  color: context.textColor,
                                  fontFeatures: AppTokens.tabular,
                                ),
                              ),
                            ],
                          ),
                        ),
                      ),
                    ],
                  ),
                  const SizedBox(height: 10),
                  AnimatedCounter(
                    value: d?.todaySales ?? 0,
                    formatter: (v) => PosFormatters.usd(v),
                    style: Theme.of(context).textTheme.displaySmall!.copyWith(fontSize: 33),
                  ),
                  const SizedBox(height: 10),
                  Wrap(
                    spacing: 8,
                    runSpacing: 6,
                    children: [
                      LiquidGlassBadge(
                        icon: Icons.trending_up_rounded,
                        label: 'ربح اليوم ${PosFormatters.usd(d?.todayProfit ?? 0, showDecimals: false)}',
                        color: context.successColor,
                      ),
                      LiquidGlassBadge(
                        icon: Icons.percent_rounded,
                        label: 'هامش ${PosFormatters.percent(d?.todayMargin ?? 0)}',
                        color: context.accentColor,
                      ),
                      LiquidGlassBadge(
                        icon: Icons.receipt_outlined,
                        label: '${PosFormatters.intCount(d?.todaySalesCount ?? 0)} فاتورة',
                        color: context.mutedColor,
                      ),
                    ],
                  ),
                  const SizedBox(height: 18),
                  Row(
                    children: [
                      Expanded(
                        child: LiquidGlassButton(
                          label: 'فاتورة جديدة',
                          icon: Icons.add_rounded,
                          height: 46,
                          onTap: () => onQuickNavigate(2),
                        ),
                      ),
                      const SizedBox(width: 10),
                      Expanded(
                        child: LiquidGlassButton(
                          label: 'لائحة الأسعار',
                          icon: Icons.search_rounded,
                          variant: LiquidButtonVariant.secondary,
                          height: 46,
                          onTap: () => onQuickNavigate(1),
                        ),
                      ),
                    ],
                  ),
                ],
              ),
            ),
          ),
          const SizedBox(height: 14),

          // Loading Skeleton vs Real Analytics
          if (c.isLoading && d == null) ...[
            const Row(
              children: [
                Expanded(child: GlassShimmer(height: 108, radius: AppTokens.rLg)),
                SizedBox(width: 12),
                Expanded(child: GlassShimmer(height: 108, radius: AppTokens.rLg)),
              ],
            ),
            const SizedBox(height: 14),
            const GlassShimmer(height: 240, radius: AppTokens.rLg),
          ] else if (d == null) ...[
            const LiquidGlassEmptyState(
              icon: Icons.analytics_outlined,
              title: 'لا تتوفر إحصائيات حالياً',
              subtitle: 'اسحب للأسفل لإعادة التحديث أو راجع صلاحيات الحساب',
            ),
          ] else ...[
            // 2×2 Primary Financial KPI Grid
            GridView.count(
              crossAxisCount: 2,
              shrinkWrap: true,
              physics: const NeverScrollableScrollPhysics(),
              crossAxisSpacing: 12,
              mainAxisSpacing: 12,
              childAspectRatio: 1.42,
              children: [
                _GlassKpiCard(
                  title: 'مبيعات الشهر',
                  value: d.monthSales,
                  formatter: (v) => PosFormatters.usd(v, showDecimals: false),
                  subtitle: 'هامش ${PosFormatters.percent(d.monthMargin)}',
                  icon: Icons.calendar_today_outlined,
                  accent: context.accentColor,
                  delayMs: 40,
                ),
                _GlassKpiCard(
                  title: 'صافي ربح الشهر',
                  value: d.monthProfit,
                  formatter: (v) => PosFormatters.usd(v, showDecimals: false),
                  subtitle: 'المصروفات ${PosFormatters.usd(d.monthExpenses, showDecimals: false)}',
                  icon: Icons.account_balance_wallet_outlined,
                  accent: context.successColor,
                  delayMs: 80,
                ),
                _GlassKpiCard(
                  title: 'مبيعات الأسبوع',
                  value: d.weekSales,
                  formatter: (v) => PosFormatters.usd(v, showDecimals: false),
                  subtitle: 'ربح ${PosFormatters.usd(d.weekProfit, showDecimals: false)}',
                  icon: Icons.show_chart_rounded,
                  accent: context.infoColor,
                  delayMs: 120,
                ),
                _GlassKpiCard(
                  title: 'تنبيهات المخزون',
                  value: d.lowStockCount.toDouble(),
                  formatter: (v) => '${v.round()} صنف',
                  subtitle: '${d.outOfStockCount} نفد تماماً',
                  icon: Icons.inventory_2_outlined,
                  accent: d.outOfStockCount > 0 ? context.dangerColor : context.warningColor,
                  delayMs: 160,
                ),
              ],
            ),
            const SizedBox(height: 14),

            // 1. 7-Day Financial Trend (Refined Sapphire + Emerald Spline)
            FadeSlideIn(
              delay: const Duration(milliseconds: 180),
              child: _GlassChartCard(
                title: 'الأداء المالي — آخر 7 أيام',
                subtitle: 'مقارنة المبيعات اليومية بصافي الربح',
                trailing: Row(
                  mainAxisSize: MainAxisSize.min,
                  children: [
                    _LegendDot(color: context.accentColor, label: 'مبيعات'),
                    const SizedBox(width: 10),
                    _LegendDot(color: context.successColor, label: 'ربح'),
                  ],
                ),
                height: 210,
                child: _SalesTrendChart(points: d.last7Days),
              ),
            ),
            const SizedBox(height: 14),

            // 2. Monthly Revenue Bar Chart (new executive visualization powered by existing API data!)
            FadeSlideIn(
              delay: const Duration(milliseconds: 220),
              child: _GlassChartCard(
                title: 'المبيعات الشهرية — ${d.selectedYear}',
                subtitle: 'إجمالي الإيرادات والأرباح لكل شهر',
                height: 210,
                child: _MonthlyBarsChart(points: d.monthlySales),
              ),
            ),
            const SizedBox(height: 14),

            // 3. Category Distribution Donut
            FadeSlideIn(
              delay: const Duration(milliseconds: 260),
              child: _GlassChartCard(
                title: 'المبيعات حسب التصنيف',
                subtitle: 'توزيع الإيرادات على فئات الأجهزة',
                height: 205,
                child: _CategoryDonutChart(points: d.categorySales),
              ),
            ),
          ],
        ],
      ),
    );
  }
}

class _LegendDot extends StatelessWidget {
  final Color color;
  final String label;
  const _LegendDot({required this.color, required this.label});

  @override
  Widget build(BuildContext context) {
    return Row(
      mainAxisSize: MainAxisSize.min,
      children: [
        Container(width: 8, height: 8, decoration: BoxDecoration(color: color, shape: BoxShape.circle)),
        const SizedBox(width: 4),
        Text(label, style: Theme.of(context).textTheme.bodySmall),
      ],
    );
  }
}

class _GlassKpiCard extends StatelessWidget {
  final String title;
  final double value;
  final String Function(double) formatter;
  final String subtitle;
  final IconData icon;
  final Color accent;
  final int delayMs;

  const _GlassKpiCard({
    required this.title,
    required this.value,
    required this.formatter,
    required this.subtitle,
    required this.icon,
    required this.accent,
    required this.delayMs,
  });

  @override
  Widget build(BuildContext context) {
    return FadeSlideIn(
      delay: Duration(milliseconds: delayMs),
      child: LiquidGlassSurface(
        tier: GlassTier.regular,
        borderRadius: AppTokens.rLg,
        padding: const EdgeInsets.all(15),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          mainAxisAlignment: MainAxisAlignment.spaceBetween,
          children: [
            Row(
              mainAxisAlignment: MainAxisAlignment.spaceBetween,
              children: [
                Expanded(
                  child: Text(
                    title,
                    style: Theme.of(context).textTheme.bodySmall?.copyWith(fontWeight: FontWeight.w600),
                    maxLines: 1,
                    overflow: TextOverflow.ellipsis,
                  ),
                ),
                Container(
                  width: 30,
                  height: 30,
                  decoration: BoxDecoration(
                    color: accent.withValues(alpha: context.isDark ? 0.16 : 0.10),
                    borderRadius: BorderRadius.circular(10),
                  ),
                  child: Icon(icon, size: 16, color: accent),
                ),
              ],
            ),
            AnimatedCounter(
              value: value,
              formatter: formatter,
              style: Theme.of(context).textTheme.headlineSmall!.copyWith(fontSize: 21),
            ),
            Text(
              subtitle,
              style: TextStyle(
                fontSize: 11,
                color: context.mutedColor,
                fontWeight: FontWeight.w600,
                fontFeatures: AppTokens.tabular,
              ),
              maxLines: 1,
              overflow: TextOverflow.ellipsis,
            ),
          ],
        ),
      ),
    );
  }
}

class _GlassChartCard extends StatelessWidget {
  final String title;
  final String subtitle;
  final Widget? trailing;
  final double height;
  final Widget child;

  const _GlassChartCard({
    required this.title,
    required this.subtitle,
    this.trailing,
    required this.height,
    required this.child,
  });

  @override
  Widget build(BuildContext context) {
    return LiquidGlassSurface(
      tier: GlassTier.regular,
      borderRadius: AppTokens.rXl,
      padding: const EdgeInsets.fromLTRB(16, 16, 16, 14),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Row(
            children: [
              Expanded(
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Text(title, style: Theme.of(context).textTheme.titleMedium),
                    Text(subtitle, style: Theme.of(context).textTheme.bodySmall),
                  ],
                ),
              ),
              ?trailing,
            ],
          ),
          const SizedBox(height: 16),
          SizedBox(height: height, child: child),
        ],
      ),
    );
  }
}

class _SalesTrendChart extends StatelessWidget {
  final List<ChartPoint> points;
  const _SalesTrendChart({required this.points});

  @override
  Widget build(BuildContext context) {
    if (points.isEmpty) {
      return Center(child: Text('لا توجد بيانات للفترة', style: Theme.of(context).textTheme.bodySmall));
    }

    final accent = context.accentColor;
    final success = context.successColor;
    final gridColor = context.dividerColor;

    return LineChart(
      LineChartData(
        gridData: FlGridData(
          drawVerticalLine: false,
          getDrawingHorizontalLine: (_) => FlLine(color: gridColor, strokeWidth: 0.9, dashArray: [4, 4]),
        ),
        borderData: FlBorderData(show: false),
        titlesData: FlTitlesData(
          topTitles: const AxisTitles(sideTitles: SideTitles(showTitles: false)),
          rightTitles: const AxisTitles(sideTitles: SideTitles(showTitles: false)),
          leftTitles: AxisTitles(
            sideTitles: SideTitles(
              showTitles: true,
              reservedSize: 44,
              getTitlesWidget: (v, _) => Text(
                PosFormatters.usdCompact(v),
                textDirection: TextDirection.ltr,
                style: TextStyle(color: context.mutedColor, fontSize: 10, fontFeatures: AppTokens.tabular),
              ),
            ),
          ),
          bottomTitles: AxisTitles(
            sideTitles: SideTitles(
              showTitles: true,
              interval: 1,
              getTitlesWidget: (v, _) {
                final i = v.toInt();
                if (i < 0 || i >= points.length) return const SizedBox.shrink();
                return Padding(
                  padding: const EdgeInsets.only(top: 6),
                  child: Text(points[i].label,
                      style: TextStyle(color: context.mutedColor, fontSize: 10, fontFeatures: AppTokens.tabular)),
                );
              },
            ),
          ),
        ),
        lineTouchData: LineTouchData(
          touchTooltipData: LineTouchTooltipData(
            getTooltipColor: (_) => context.isDark ? const Color(0xF01C2536) : const Color(0xF50F172A),
            tooltipPadding: const EdgeInsets.symmetric(horizontal: 12, vertical: 8),
            tooltipBorderRadius: BorderRadius.circular(10),
            getTooltipItems: (items) => items
                .map((it) => LineTooltipItem(
                      '${it.barIndex == 0 ? 'مبيعات' : 'ربح'}: ${PosFormatters.usd(it.y, showDecimals: false)}',
                      TextStyle(
                        color: it.barIndex == 0 ? const Color(0xFF93C5FD) : const Color(0xFF86EFAC),
                        fontWeight: FontWeight.w700,
                        fontSize: 11.5,
                        fontFamily: 'Cairo',
                      ),
                    ))
                .toList(),
          ),
        ),
        lineBarsData: [
          LineChartBarData(
            spots: List.generate(points.length, (i) => FlSpot(i.toDouble(), points[i].sales)),
            isCurved: true,
            curveSmoothness: 0.36,
            color: accent,
            barWidth: 2.6,
            dotData: const FlDotData(show: false),
            belowBarData: BarAreaData(
              show: true,
              gradient: LinearGradient(
                begin: Alignment.topCenter,
                end: Alignment.bottomCenter,
                colors: [accent.withValues(alpha: 0.18), accent.withValues(alpha: 0.0)],
              ),
            ),
          ),
          LineChartBarData(
            spots: List.generate(points.length, (i) => FlSpot(i.toDouble(), points[i].profit)),
            isCurved: true,
            curveSmoothness: 0.36,
            color: success,
            barWidth: 2.2,
            dotData: const FlDotData(show: false),
            belowBarData: BarAreaData(
              show: true,
              gradient: LinearGradient(
                begin: Alignment.topCenter,
                end: Alignment.bottomCenter,
                colors: [success.withValues(alpha: 0.14), success.withValues(alpha: 0.0)],
              ),
            ),
          ),
        ],
      ),
      duration: AppTokens.slow,
      curve: AppTokens.easeOut,
    );
  }
}

class _MonthlyBarsChart extends StatelessWidget {
  final List<ChartPoint> points;
  const _MonthlyBarsChart({required this.points});

  @override
  Widget build(BuildContext context) {
    if (points.isEmpty) {
      return Center(child: Text('لا توجد بيانات شهرية', style: Theme.of(context).textTheme.bodySmall));
    }

    final accent = context.accentColor;
    final success = context.successColor;
    final maxY = points.fold<double>(0, (m, p) => p.sales > m ? p.sales : m) * 1.18;

    return BarChart(
      BarChartData(
        maxY: maxY <= 0 ? 100 : maxY,
        gridData: FlGridData(
          drawVerticalLine: false,
          getDrawingHorizontalLine: (_) => FlLine(color: context.dividerColor, strokeWidth: 0.9, dashArray: [4, 4]),
        ),
        borderData: FlBorderData(show: false),
        barTouchData: BarTouchData(
          touchTooltipData: BarTouchTooltipData(
            getTooltipColor: (_) => context.isDark ? const Color(0xF01C2536) : const Color(0xF50F172A),
            tooltipBorderRadius: BorderRadius.circular(10),
            getTooltipItem: (group, _, rod, rodIdx) {
              final pt = points[group.x];
              return BarTooltipItem(
                '${pt.label}\n${rodIdx == 0 ? 'مبيعات' : 'ربح'}: ${PosFormatters.usd(rod.toY, showDecimals: false)}',
                TextStyle(
                  color: rodIdx == 0 ? const Color(0xFF93C5FD) : const Color(0xFF86EFAC),
                  fontSize: 11,
                  fontWeight: FontWeight.w700,
                  fontFamily: 'Cairo',
                ),
              );
            },
          ),
        ),
        titlesData: FlTitlesData(
          topTitles: const AxisTitles(sideTitles: SideTitles(showTitles: false)),
          rightTitles: const AxisTitles(sideTitles: SideTitles(showTitles: false)),
          leftTitles: AxisTitles(
            sideTitles: SideTitles(
              showTitles: true,
              reservedSize: 44,
              getTitlesWidget: (v, _) => Text(
                PosFormatters.usdCompact(v),
                textDirection: TextDirection.ltr,
                style: TextStyle(color: context.mutedColor, fontSize: 10, fontFeatures: AppTokens.tabular),
              ),
            ),
          ),
          bottomTitles: AxisTitles(
            sideTitles: SideTitles(
              showTitles: true,
              getTitlesWidget: (v, _) {
                final i = v.toInt();
                if (i < 0 || i >= points.length || i.isOdd && points.length > 8) {
                  return const SizedBox.shrink();
                }
                return Padding(
                  padding: const EdgeInsets.only(top: 6),
                  child: Text(points[i].label, style: TextStyle(color: context.mutedColor, fontSize: 9.5)),
                );
              },
            ),
          ),
        ),
        barGroups: List.generate(
          points.length,
          (i) => BarChartGroupData(
            x: i,
            barsSpace: 2,
            barRods: [
              BarChartRodData(
                toY: points[i].sales,
                width: 7,
                color: accent,
                borderRadius: const BorderRadius.vertical(top: Radius.circular(4)),
              ),
              BarChartRodData(
                toY: points[i].profit,
                width: 7,
                color: success.withValues(alpha: 0.85),
                borderRadius: const BorderRadius.vertical(top: Radius.circular(4)),
              ),
            ],
          ),
        ),
      ),
      duration: AppTokens.slow,
      curve: AppTokens.easeOut,
    );
  }
}

class _CategoryDonutChart extends StatelessWidget {
  final List<NameValuePoint> points;
  const _CategoryDonutChart({required this.points});

  @override
  Widget build(BuildContext context) {
    if (points.isEmpty) {
      return Center(child: Text('لا توجد مبيعات مصنّفة', style: Theme.of(context).textTheme.bodySmall));
    }
    final palette = context.chartColors;
    final total = points.fold<double>(0, (s, p) => s + p.value);

    return Row(
      children: [
        Expanded(
          child: Stack(
            alignment: Alignment.center,
            children: [
              PieChart(
                PieChartData(
                  centerSpaceRadius: 52,
                  sectionsSpace: 2.5,
                  sections: List.generate(points.length, (i) {
                    final pct = total <= 0 ? 0 : (points[i].value / total) * 100;
                    return PieChartSectionData(
                      value: points[i].value,
                      color: palette[i % palette.length],
                      radius: 22,
                      title: pct >= 11 ? '${pct.toStringAsFixed(0)}%' : '',
                      titleStyle: const TextStyle(color: Colors.white, fontSize: 10, fontWeight: FontWeight.w700),
                    );
                  }),
                ),
              ),
              Column(
                mainAxisSize: MainAxisSize.min,
                children: [
                  Text('الإجمالي', style: Theme.of(context).textTheme.labelSmall),
                  Text(
                    PosFormatters.usdCompact(total),
                    textDirection: TextDirection.ltr,
                    style: Theme.of(context).textTheme.titleMedium?.copyWith(fontFeatures: AppTokens.tabular),
                  ),
                ],
              ),
            ],
          ),
        ),
        const SizedBox(width: 14),
        SizedBox(
          width: 136,
          child: Column(
            mainAxisAlignment: MainAxisAlignment.center,
            crossAxisAlignment: CrossAxisAlignment.start,
            children: List.generate(points.length.clamp(0, 6), (i) {
              final pct = total <= 0 ? 0 : (points[i].value / total) * 100;
              return Padding(
                padding: const EdgeInsets.symmetric(vertical: 4),
                child: Row(
                  children: [
                    Container(
                      width: 8,
                      height: 8,
                      decoration: BoxDecoration(color: palette[i % palette.length], shape: BoxShape.circle),
                    ),
                    const SizedBox(width: 7),
                    Expanded(
                      child: Text(
                        points[i].name,
                        maxLines: 1,
                        overflow: TextOverflow.ellipsis,
                        style: Theme.of(context).textTheme.bodySmall?.copyWith(
                              color: context.textColor,
                              fontWeight: FontWeight.w600,
                            ),
                      ),
                    ),
                    Text(
                      '${pct.toStringAsFixed(0)}%',
                      textDirection: TextDirection.ltr,
                      style: Theme.of(context).textTheme.labelSmall?.copyWith(fontFeatures: AppTokens.tabular),
                    ),
                  ],
                ),
              );
            }),
          ),
        ),
      ],
    );
  }
}
