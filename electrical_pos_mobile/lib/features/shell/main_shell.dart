import 'dart:ui';
import 'package:material_ui/material_ui.dart';
import 'package:flutter/services.dart';
import '../../core/state/app_controller.dart';
import '../../core/theme/app_colors.dart';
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
      const _NavMeta(Icons.space_dashboard_rounded, 'الرئيسية'),
      const _NavMeta(Icons.local_offer_rounded, 'الأسعار'),
      _NavMeta(Icons.point_of_sale_rounded, 'نقطة البيع', badge: c.cartItemsCount),
      const _NavMeta(Icons.tune_rounded, 'المزيد'),
    ];

    return Scaffold(
      extendBody: true,
      body: AnimatedSwitcher(
        duration: const Duration(milliseconds: 260),
        switchInCurve: Curves.easeOutCubic,
        switchOutCurve: Curves.easeIn,
        transitionBuilder: (child, anim) => FadeTransition(
          opacity: anim,
          child: SlideTransition(
            position: Tween<Offset>(begin: const Offset(0, 0.025), end: Offset.zero).animate(anim),
            child: child,
          ),
        ),
        child: KeyedSubtree(key: ValueKey(_index), child: pages[_index]),
      ),
      bottomNavigationBar: SafeArea(
        child: Padding(
          padding: const EdgeInsets.fromLTRB(16, 0, 16, 12),
          child: ClipRRect(
            borderRadius: BorderRadius.circular(24),
            child: BackdropFilter(
              filter: ImageFilter.blur(sigmaX: 16, sigmaY: 16),
              child: Container(
                height: 68,
                padding: const EdgeInsets.symmetric(horizontal: 8, vertical: 6),
                decoration: BoxDecoration(
                  color: context.surfaceColor.withValues(alpha: context.isDark ? 0.86 : 0.92),
                  borderRadius: BorderRadius.circular(24),
                  border: Border.all(color: context.borderColor),
                  boxShadow: [
                    BoxShadow(
                      color: Colors.black.withValues(alpha: context.isDark ? 0.42 : 0.10),
                      blurRadius: 24,
                      offset: const Offset(0, 10),
                    ),
                  ],
                ),
                child: Row(
                  mainAxisAlignment: MainAxisAlignment.spaceAround,
                  children: List.generate(navItems.length, (i) {
                    final item = navItems[i];
                    final selected = _index == i;
                    return Expanded(
                      child: GestureDetector(
                        behavior: HitTestBehavior.opaque,
                        onTap: () => _selectTab(i),
                        child: AnimatedContainer(
                          duration: const Duration(milliseconds: 240),
                          curve: Curves.easeOutCubic,
                          padding: const EdgeInsets.symmetric(vertical: 6, horizontal: 6),
                          decoration: BoxDecoration(
                            color: selected ? AppColors.indigo.withValues(alpha: context.isDark ? 0.25 : 0.12) : Colors.transparent,
                            borderRadius: BorderRadius.circular(18),
                          ),
                          child: Column(
                            mainAxisSize: MainAxisSize.min,
                            children: [
                              Stack(
                                clipBehavior: Clip.none,
                                children: [
                                  AnimatedScale(
                                    scale: selected ? 1.12 : 1.0,
                                    duration: const Duration(milliseconds: 220),
                                    curve: Curves.easeOutBack,
                                    child: Icon(
                                      item.icon,
                                      size: 23,
                                      color: selected ? AppColors.indigoLight : context.mutedColor,
                                    ),
                                  ),
                                  if (item.badge > 0)
                                    Positioned(
                                      top: -5,
                                      right: -9,
                                      child: Container(
                                        padding: const EdgeInsets.symmetric(horizontal: 5, vertical: 1),
                                        decoration: const BoxDecoration(
                                          color: AppColors.emeraldLight,
                                          shape: BoxShape.rectangle,
                                          borderRadius: BorderRadius.all(Radius.circular(99)),
                                        ),
                                        child: Text(
                                          '${item.badge}',
                                          style: const TextStyle(color: Colors.white, fontSize: 10, fontWeight: FontWeight.w700),
                                        ),
                                      ),
                                    ),
                                ],
                              ),
                              const SizedBox(height: 2),
                              Text(
                                item.label,
                                style: TextStyle(
                                  fontSize: 11,
                                  fontWeight: selected ? FontWeight.w700 : FontWeight.w500,
                                  color: selected ? AppColors.indigoLight : context.mutedColor,
                                ),
                              ),
                            ],
                          ),
                        ),
                      ),
                    );
                  }),
                ),
              ),
            ),
          ),
        ),
      ),
    );
  }
}

class _NavMeta {
  final IconData icon;
  final String label;
  final int badge;
  const _NavMeta(this.icon, this.label, {this.badge = 0});
}
