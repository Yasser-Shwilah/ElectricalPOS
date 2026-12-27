import 'package:flutter/services.dart';
import 'package:material_ui/material_ui.dart';
import '../../core/state/app_controller.dart';
import '../../core/theme/app_colors.dart';
import '../../core/theme/app_tokens.dart';
import '../../core/widgets/liquid_glass.dart';
import '../catalog/price_list_screen.dart';
import '../dashboard/dashboard_screen.dart';
import '../pos/mobile_pos_screen.dart';
import '../settings/more_screen.dart';

class MainShell extends StatefulWidget {
  final AppController controller;
  const MainShell({super.key, required this.controller});

  @override
  State<MainShell> createState() => _MainShellState();
}

class _MainShellState extends State<MainShell> {
  int _index = 0;

  void _selectTab(int idx) {
    if (_index == idx) return;
    HapticFeedback.selectionClick();
    setState(() => _index = idx);
  }

  @override
  Widget build(BuildContext context) {
    final c = widget.controller;
    final pages = [
      DashboardScreen(controller: c, onQuickNavigate: _selectTab),
      PriceListScreen(controller: c),
      MobilePosScreen(controller: c),
      MoreScreen(controller: c),
    ];

    final navItems = [
      const _NavMeta(Icons.grid_view_outlined, Icons.grid_view_rounded, 'الرئيسية'),
      const _NavMeta(Icons.sell_outlined, Icons.sell_rounded, 'الأسعار'),
      _NavMeta(Icons.point_of_sale_outlined, Icons.point_of_sale_rounded, 'البيع', badge: c.cartItemsCount),
      const _NavMeta(Icons.tune_outlined, Icons.tune_rounded, 'المزيد'),
    ];

    return Scaffold(
      extendBody: true,
      body: LiquidGlassCanvas(
        child: AnimatedSwitcher(
          duration: AppTokens.standard,
          switchInCurve: AppTokens.easeOut,
          switchOutCurve: Curves.easeIn,
          transitionBuilder: (child, anim) => FadeTransition(
            opacity: anim,
            child: SlideTransition(
              position: Tween<Offset>(begin: const Offset(0, 0.015), end: Offset.zero).animate(anim),
              child: child,
            ),
          ),
          child: KeyedSubtree(key: ValueKey(_index), child: pages[_index]),
        ),
      ),
      bottomNavigationBar: SafeArea(
        top: false,
        child: Padding(
          padding: const EdgeInsets.fromLTRB(16, 0, 16, 12),
          child: LiquidGlassSurface(
            tier: GlassTier.floating,
            borderRadius: 30,
            height: 66,
            padding: const EdgeInsets.all(5),
            child: LayoutBuilder(
              builder: (context, constraints) {
                final itemWidth = constraints.maxWidth / navItems.length;
                final dark = context.isDark;
                return Stack(
                  children: [
                    // Sliding frosted Liquid Glass selection lens (RTL-aware right offset!)
                    AnimatedPositioned(
                      duration: AppTokens.medium,
                      curve: AppTokens.spring,
                      top: 0,
                      bottom: 0,
                      right: _index * itemWidth,
                      width: itemWidth,
                      child: DecoratedBox(
                        decoration: BoxDecoration(
                          borderRadius: BorderRadius.circular(25),
                          color: dark ? const Color(0x2BFFFFFF) : const Color(0xE6FFFFFF),
                          border: Border.all(
                            color: dark ? const Color(0x2EFFFFFF) : const Color(0xFFFFFFFF),
                            width: 0.9,
                          ),
                          boxShadow: [
                            BoxShadow(
                              color: Colors.black.withValues(alpha: dark ? 0.30 : 0.07),
                              blurRadius: 10,
                              offset: const Offset(0, 3),
                            ),
                          ],
                        ),
                      ),
                    ),
                    Row(
                      children: List.generate(navItems.length, (i) {
                        final item = navItems[i];
                        final selected = _index == i;
                        final activeColor = context.accentColor;
                        final inactiveColor = context.mutedColor;
                        return Expanded(
                          child: GestureDetector(
                            behavior: HitTestBehavior.opaque,
                            onTap: () => _selectTab(i),
                            child: Center(
                              child: Column(
                                mainAxisSize: MainAxisSize.min,
                                children: [
                                  Stack(
                                    clipBehavior: Clip.none,
                                    children: [
                                      AnimatedScale(
                                        scale: selected ? 1.06 : 1.0,
                                        duration: AppTokens.standard,
                                        curve: AppTokens.spring,
                                        child: Icon(
                                          selected ? item.activeIcon : item.icon,
                                          size: 22,
                                          color: selected ? activeColor : inactiveColor,
                                        ),
                                      ),
                                      if (item.badge > 0)
                                        Positioned(
                                          top: -5,
                                          left: -9,
                                          child: Container(
                                            padding: const EdgeInsets.symmetric(horizontal: 5, vertical: 1),
                                            decoration: BoxDecoration(
                                              color: context.accentColor,
                                              borderRadius: BorderRadius.circular(AppTokens.rPill),
                                              border: Border.all(
                                                color: dark ? AppColors.darkSurfaceSolid : Colors.white,
                                                width: 1.2,
                                              ),
                                            ),
                                            child: Text(
                                              '${item.badge}',
                                              style: const TextStyle(
                                                color: Colors.white,
                                                fontSize: 9.5,
                                                fontWeight: FontWeight.w700,
                                                fontFeatures: AppTokens.tabular,
                                              ),
                                            ),
                                          ),
                                        ),
                                    ],
                                  ),
                                  const SizedBox(height: 1),
                                  Text(
                                    item.label,
                                    style: TextStyle(
                                      fontSize: 10.5,
                                      fontWeight: selected ? FontWeight.w700 : FontWeight.w600,
                                      color: selected ? activeColor : inactiveColor,
                                    ),
                                  ),
                                ],
                              ),
                            ),
                          ),
                        );
                      }),
                    ),
                  ],
                );
              },
            ),
          ),
        ),
      ),
    );
  }
}

class _NavMeta {
  final IconData icon;
  final IconData activeIcon;
  final String label;
  final int badge;
  const _NavMeta(this.icon, this.activeIcon, this.label, {this.badge = 0});
}
