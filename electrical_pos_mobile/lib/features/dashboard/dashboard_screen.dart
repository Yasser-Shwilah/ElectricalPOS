import 'package:fl_chart/fl_chart.dart';
import 'package:material_ui/material_ui.dart';
import 'package:intl/intl.dart' hide TextDirection;
import '../../core/models/pos_models.dart';
import '../../core/motion/motion_widgets.dart';
import '../../core/state/app_controller.dart';
import '../../core/theme/app_colors.dart';

class DashboardScreen extends StatelessWidget {
  final AppController controller;
  final void Function(int) onQuickNavigate;

  const DashboardScreen({
    super.key,
    required this.controller,
    required this.onQuickNavigate,
  });

  String _money(double v) => '\$${NumberFormat('#,##0', 'en_US').format(v)}';
  String _syp(double v) => NumberFormat('#,##0', 'en_US').format(v);

  @override
  Widget build(BuildContext context) {
    final c = controller;
    final d = c.dashboard;

    return RefreshIndicator(
      onRefresh: c.refreshAll,
      color: AppColors.indigoLight,
      child: ListView(
        padding: const EdgeInsets.fromLTRB(16, 12, 16, 110),
        physics: const AlwaysScrollableScrollPhysics(parent: BouncingScrollPhysics()),
        children: [
          SafeArea(
            bottom: false,
            child: Row(
              children: [
                Container(
                  width: 44,
                  height: 44,
                  decoration: BoxDecoration(
                    gradient: AppColors.brandGradient,
                    borderRadius: BorderRadius.circular(14),
                  ),
                  child: Center(
                    child: Text(
                      c.currentUser?.initial ?? 'م',
                      style: const TextStyle(color: Colors.white, fontSize: 18, fontWeight: FontWeight.w700),
                    ),
                  ),
                ),
                const SizedBox(width: 12),
                Expanded(
                  child: Column(
                    crossAxisAlignment: CrossAxisAlignment.start,
                    children: [
                      Text('مرحباً، ${c.currentUser?.fullName ?? 'المدير'}',
                          style: TextStyle(fontSize: 17, fontWeight: FontWeight.w700, color: context.textColor)),
                      Row(
                        children: [
                          Text(c.currentUser?.roleLabel ?? '', style: TextStyle(fontSize: 12, color: context.mutedColor)),
                          if (c.isDemoMode) ...[
                            const SizedBox(width: 8),
                            Container(
                              padding: const EdgeInsets.symmetric(horizontal: 7, vertical: 1),
                              decoration: BoxDecoration(
                                color: AppColors.amberLight.withValues(alpha: 0.18),
                                borderRadius: BorderRadius.circular(99),
                              ),
                              child: const Text('وضع تجريبي',
                                  style: TextStyle(color: AppColors.amberLight, fontSize: 10, fontWeight: FontWeight.w700)),
                            ),
                          ],
                        ],
                      ),
                    ],
                  ),
                ),
                PressBounce(
                  onTap: c.toggleTheme,
                  child: Container(
                    width: 42,
                    height: 42,
                    decoration: BoxDecoration(
                      color: context.surfaceColor,
                      borderRadius: BorderRadius.circular(13),
                      border: Border.all(color: context.borderColor),
                    ),
                    child: Icon(
                      c.isDarkMode ? Icons.light_mode_rounded : Icons.dark_mode_rounded,
                      color: c.isDarkMode ? AppColors.amberLight : AppColors.indigo,
                      size: 20,
                    ),
                  ),
                ),
              ],
            ),
          ),
          const SizedBox(height: 16),

          // Hero Balance & Exchange Rate Card
          FadeSlideIn(
            child: Container(
              padding: const EdgeInsets.all(20),
              decoration: BoxDecoration(
                gradient: AppColors.heroGradient,
                borderRadius: BorderRadius.circular(24),
                boxShadow: [
                  BoxShadow(
                    color: AppColors.indigo.withValues(alpha: 0.28),
                    blurRadius: 24,
                    offset: const Offset(0, 10),
                  ),
                ],
              ),
              child: Stack(
                children: [
                  const Positioned(left: -40, top: -40, child: AmbientOrb(size: 130, color: Color(0x446366F1))),
                  Column(
                    crossAxisAlignment: CrossAxisAlignment.start,
                    children: [
                      Row(
                        mainAxisAlignment: MainAxisAlignment.spaceBetween,
                        children: [
                          const Text('مبيعات اليوم', style: TextStyle(color: Color(0xFFCBD5E1), fontSize: 13)),
                          Container(
                            padding: const EdgeInsets.symmetric(horizontal: 10, vertical: 4),
                            decoration: BoxDecoration(
                              color: Colors.white.withValues(alpha: 0.12),
                              borderRadius: BorderRadius.circular(99),
                            ),
                            child: Text(
                              '1\$ = ${_syp(c.exchangeRate)} ل.س',
                              textDirection: TextDirection.ltr,
                              style: const TextStyle(color: Color(0xFFFCD34D), fontSize: 11.5, fontWeight: FontWeight.w700),
                            ),
                          ),
                        ],
                      ),
                      const SizedBox(height: 8),
                      AnimatedCounter(
                        value: d?.todaySales ?? 0,
                        formatter: (v) => _money(v),
                        style: const TextStyle(color: Colors.white, fontSize: 34, fontWeight: FontWeight.w700),
                      ),
                      const SizedBox(height: 12),
                      Row(
                        children: [
                          _HeroChip(
                            icon: Icons.trending_up_rounded,
                            label: 'ربح اليوم ${_money(d?.todayProfit ?? 0)}',
                            color: const Color(0xFF6EE7B7),
                          ),
                          const SizedBox(width: 8),
                          _HeroChip(
                            icon: Icons.percent_rounded,
                            label: 'هامش ${(d?.todayMargin ?? 0).toStringAsFixed(1)}%',
                            color: const Color(0xFFA5B4FC),
                          ),
                        ],
                      ),
                      const SizedBox(height: 16),
                      Row(
                        children: [
                          Expanded(
                            child: _HeroActionBtn(
                              label: 'بيع سريع',
                              icon: Icons.add_shopping_cart_rounded,
                              filled: true,
                              onTap: () => onQuickNavigate(2),
                            ),
                          ),
                          const SizedBox(width: 10),
                          Expanded(
                            child: _HeroActionBtn(
                              label: 'كشف سعر',
                              icon: Icons.search_rounded,
                              filled: false,
                              onTap: () => onQuickNavigate(1),
                            ),
                          ),
                        ],
                      ),
                    ],
                  ),
                ],
              ),
            ),
          ),
          const SizedBox(height: 16),

          // 4 KPI Cards (2x2 Grid)
          if (d != null) ...[
            GridView.count(
              crossAxisCount: 2,
              shrinkWrap: true,
              physics: const NeverScrollableScrollPhysics(),
              crossAxisSpacing: 12,
              mainAxisSpacing: 12,
              childAspectRatio: 1.48,
              children: [
                _KpiCard(
                  title: 'مبيعات الشهر',
                  value: d.monthSales,
                  formatter: _money,
                  subtitle: 'هامش ${d.monthMargin.toStringAsFixed(1)}%',
                  icon: Icons.calendar_month_rounded,
                  accent: AppColors.indigoLight,
                  delayMs: 80,
                ),
                _KpiCard(
                  title: 'أرباح الشهر',
                  value: d.monthProfit,
                  formatter: _money,
                  subtitle: 'صافي الربح',
                  icon: Icons.savings_rounded,
                  accent: AppColors.emeraldLight,
                  delayMs: 130,
                ),
                _KpiCard(
                  title: 'مبيعات الأسبوع',
                  value: d.weekSales,
                  formatter: _money,
                  subtitle: '${d.todaySalesCount} عملية اليوم',
                  icon: Icons.show_chart_rounded,
                  accent: AppColors.skyLight,
                  delayMs: 180,
                ),
                _KpiCard(
                  title: 'مخزون منخفض',
                  value: d.lowStockCount.toDouble(),
                  formatter: (v) => '${v.round()} صنف',
                  subtitle: '${d.outOfStockCount} نفد تماماً',
                  icon: Icons.warning_amber_rounded,
                  accent: AppColors.roseLight,
                  delayMs: 230,
                ),
              ],
            ),
            const SizedBox(height: 16),

            // 1. Dual-Gradient Area Spline (Last 7 Days)
            FadeSlideIn(
              delay: const Duration(milliseconds: 240),
              child: _ChartCard(
                title: 'المبيعات والربح — آخر 7 أيام',
                subtitle: 'منحنى انسيابي تفاعلي باللمس',
                accent: AppColors.indigoLight,
                height: 220,
                child: _SalesTrendChart(points: d.last7Days),
              ),
            ),
            const SizedBox(height: 16),

            // 2. Category Donut Chart
            FadeSlideIn(
              delay: const Duration(milliseconds: 300),
              child: _ChartCard(
                title: 'توزيع المبيعات حسب التصنيف',
                subtitle: 'أعلى الفئات أداءً',
                accent: AppColors.violet,
                height: 210,
                child: _CategoryDonutChart(points: d.categorySales),
              ),
            ),
          ],
        ],
      ),
    );
  }
}

class _HeroChip extends StatelessWidget {
  final IconData icon;
  final String label;
  final Color color;
  const _HeroChip({required this.icon, required this.label, required this.color});

  @override
  Widget build(BuildContext context) {
    return Container(
      padding: const EdgeInsets.symmetric(horizontal: 10, vertical: 5),
      decoration: BoxDecoration(
        color: Colors.white.withValues(alpha: 0.10),
        borderRadius: BorderRadius.circular(99),
      ),
      child: Row(
        mainAxisSize: MainAxisSize.min,
        children: [
          Icon(icon, size: 14, color: color),
          const SizedBox(width: 5),
          Text(label, style: TextStyle(color: color, fontSize: 11.5, fontWeight: FontWeight.w700)),
        ],
      ),
    );
  }
}

class _HeroActionBtn extends StatelessWidget {
  final String label;
  final IconData icon;
  final bool filled;
  final VoidCallback onTap;
  const _HeroActionBtn({required this.label, required this.icon, required this.filled, required this.onTap});

  @override
  Widget build(BuildContext context) {
    return PressBounce(
      onTap: onTap,
      child: Container(
        height: 44,
        decoration: BoxDecoration(
          gradient: filled ? AppColors.emeraldGradient : null,
          color: filled ? null : Colors.white.withValues(alpha: 0.12),
          borderRadius: BorderRadius.circular(14),
          border: filled ? null : Border.all(color: Colors.white.withValues(alpha: 0.2)),
        ),
        child: Row(
          mainAxisAlignment: MainAxisAlignment.center,
          children: [
            Icon(icon, color: Colors.white, size: 18),
            const SizedBox(width: 7),
            Text(label, style: const TextStyle(color: Colors.white, fontSize: 13.5, fontWeight: FontWeight.w700)),
          ],
        ),
      ),
    );
  }
}

class _KpiCard extends StatelessWidget {
  final String title;
  final double value;
  final String Function(double) formatter;
  final String subtitle;
  final IconData icon;
  final Color accent;
  final int delayMs;

  const _KpiCard({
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
      child: Container(
        padding: const EdgeInsets.all(14),
        decoration: BoxDecoration(
          color: context.surfaceColor,
          borderRadius: BorderRadius.circular(18),
          border: Border.all(color: context.borderColor),
        ),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          mainAxisAlignment: MainAxisAlignment.spaceBetween,
          children: [
            Row(
              mainAxisAlignment: MainAxisAlignment.spaceBetween,
              children: [
                Text(title, style: TextStyle(fontSize: 12, fontWeight: FontWeight.w600, color: context.mutedColor)),
                Container(
                  width: 30,
                  height: 30,
                  decoration: BoxDecoration(
                    color: accent.withValues(alpha: 0.14),
                    borderRadius: BorderRadius.circular(9),
                  ),
                  child: Icon(icon, size: 16, color: accent),
                ),
              ],
            ),
            AnimatedCounter(
              value: value,
              formatter: formatter,
              style: TextStyle(fontSize: 20, fontWeight: FontWeight.w700, color: context.textColor),
            ),
            Text(subtitle, style: TextStyle(fontSize: 11, color: accent, fontWeight: FontWeight.w600)),
          ],
        ),
      ),
    );
  }
}

class _ChartCard extends StatelessWidget {
  final String title;
  final String subtitle;
  final Color accent;
  final double height;
  final Widget child;

  const _ChartCard({
    required this.title,
    required this.subtitle,
    required this.accent,
    required this.height,
    required this.child,
  });

  @override
  Widget build(BuildContext context) {
    return Container(
      padding: const EdgeInsets.fromLTRB(16, 16, 16, 14),
      decoration: BoxDecoration(
        color: context.surfaceColor,
        borderRadius: BorderRadius.circular(20),
        border: Border.all(color: context.borderColor),
      ),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Row(
            children: [
              Container(width: 9, height: 9, decoration: BoxDecoration(color: accent, borderRadius: BorderRadius.circular(3))),
              const SizedBox(width: 8),
              Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Text(title, style: TextStyle(fontSize: 14.5, fontWeight: FontWeight.w700, color: context.textColor)),
                  Text(subtitle, style: TextStyle(fontSize: 11, color: context.mutedColor)),
                ],
              ),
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
    if (points.isEmpty) return Center(child: Text('لا توجد بيانات', style: TextStyle(color: context.mutedColor)));

    final salesSpots = List.generate(points.length, (i) => FlSpot(i.toDouble(), points[i].sales));
    final profitSpots = List.generate(points.length, (i) => FlSpot(i.toDouble(), points[i].profit));

    return LineChart(
      LineChartData(
        gridData: FlGridData(
          drawVerticalLine: false,
          getDrawingHorizontalLine: (_) => FlLine(color: context.borderColor, strokeWidth: 1, dashArray: [5, 5]),
        ),
        borderData: FlBorderData(show: false),
        titlesData: FlTitlesData(
          topTitles: const AxisTitles(sideTitles: SideTitles(showTitles: false)),
          rightTitles: const AxisTitles(sideTitles: SideTitles(showTitles: false)),
          leftTitles: AxisTitles(
            sideTitles: SideTitles(
              showTitles: true,
              reservedSize: 42,
              getTitlesWidget: (v, _) => Text(
                '\$${(v / 1000).toStringAsFixed(1)}k',
                style: TextStyle(color: context.mutedColor, fontSize: 10),
              ),
            ),
          ),
          bottomTitles: AxisTitles(
            sideTitles: SideTitles(
              showTitles: true,
              getTitlesWidget: (v, _) {
                final i = v.toInt();
                if (i < 0 || i >= points.length) return const SizedBox.shrink();
                return Padding(
                  padding: const EdgeInsets.only(top: 6),
                  child: Text(points[i].label, style: TextStyle(color: context.mutedColor, fontSize: 10)),
                );
              },
            ),
          ),
        ),
        lineTouchData: LineTouchData(
          touchTooltipData: LineTouchTooltipData(
            getTooltipColor: (_) => context.isDark ? const Color(0xFF1E293B) : const Color(0xFF0F172A),
            getTooltipItems: (items) => items
                .map((it) => LineTooltipItem(
                      '${it.barIndex == 0 ? 'مبيعات' : 'ربح'}: \$${it.y.toStringAsFixed(0)}',
                      TextStyle(
                        color: it.barIndex == 0 ? const Color(0xFFA5B4FC) : const Color(0xFF6EE7B7),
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
            spots: salesSpots,
            isCurved: true,
            curveSmoothness: 0.38,
            color: AppColors.indigoLight,
            barWidth: 3,
            dotData: const FlDotData(show: false),
            belowBarData: BarAreaData(
              show: true,
              gradient: LinearGradient(
                begin: Alignment.topCenter,
                end: Alignment.bottomCenter,
                colors: [AppColors.indigoLight.withValues(alpha: 0.32), AppColors.indigoLight.withValues(alpha: 0.0)],
              ),
            ),
          ),
          LineChartBarData(
            spots: profitSpots,
            isCurved: true,
            curveSmoothness: 0.38,
            color: AppColors.emeraldLight,
            barWidth: 2.6,
            dotData: const FlDotData(show: false),
            belowBarData: BarAreaData(
              show: true,
              gradient: LinearGradient(
                begin: Alignment.topCenter,
                end: Alignment.bottomCenter,
                colors: [AppColors.emeraldLight.withValues(alpha: 0.25), AppColors.emeraldLight.withValues(alpha: 0.0)],
              ),
            ),
          ),
        ],
      ),
      duration: const Duration(milliseconds: 550),
      curve: Curves.easeOutCubic,
    );
  }
}

class _CategoryDonutChart extends StatelessWidget {
  final List<NameValuePoint> points;
  const _CategoryDonutChart({required this.points});

  static const _palette = [
    AppColors.indigoLight,
    AppColors.emeraldLight,
    AppColors.amberLight,
    AppColors.skyLight,
    AppColors.violet,
    AppColors.roseLight,
  ];

  @override
  Widget build(BuildContext context) {
    if (points.isEmpty) return Center(child: Text('لا توجد بيانات', style: TextStyle(color: context.mutedColor)));
    final total = points.fold<double>(0, (s, p) => s + p.value);

    return Row(
      children: [
        Expanded(
          child: Stack(
            alignment: Alignment.center,
            children: [
              PieChart(
                PieChartData(
                  centerSpaceRadius: 50,
                  sectionsSpace: 3,
                  sections: List.generate(points.length, (i) {
                    final pct = total <= 0 ? 0 : (points[i].value / total) * 100;
                    return PieChartSectionData(
                      value: points[i].value,
                      color: _palette[i % _palette.length],
                      radius: 26,
                      title: pct >= 10 ? '${pct.toStringAsFixed(0)}%' : '',
                      titleStyle: const TextStyle(color: Colors.white, fontSize: 10.5, fontWeight: FontWeight.w700),
                    );
                  }),
                ),
              ),
              Column(
                mainAxisSize: MainAxisSize.min,
                children: [
                  Text('الإجمالي', style: TextStyle(fontSize: 10.5, color: context.mutedColor)),
                  Text(
                    '\$${(total / 1000).toStringAsFixed(1)}K',
                    textDirection: TextDirection.ltr,
                    style: TextStyle(fontSize: 16, fontWeight: FontWeight.w700, color: context.textColor),
                  ),
                ],
              ),
            ],
          ),
        ),
        const SizedBox(width: 12),
        SizedBox(
          width: 128,
          child: Column(
            mainAxisAlignment: MainAxisAlignment.center,
            crossAxisAlignment: CrossAxisAlignment.start,
            children: List.generate(points.length.clamp(0, 6), (i) {
              return Padding(
                padding: const EdgeInsets.symmetric(vertical: 4),
                child: Row(
                  children: [
                    Container(width: 9, height: 9, decoration: BoxDecoration(color: _palette[i % _palette.length], shape: BoxShape.circle)),
                    const SizedBox(width: 7),
                    Expanded(
                      child: Text(
                        points[i].name,
                        maxLines: 1,
                        overflow: TextOverflow.ellipsis,
                        style: TextStyle(fontSize: 12, fontWeight: FontWeight.w600, color: context.textColor),
                      ),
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
