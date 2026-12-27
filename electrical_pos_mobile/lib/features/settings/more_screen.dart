import 'package:material_ui/material_ui.dart';
import 'package:intl/intl.dart' hide TextDirection;
import '../../core/motion/motion_widgets.dart';
import '../../core/state/app_controller.dart';
import '../../core/theme/app_colors.dart';

class MoreScreen extends StatelessWidget {
  final AppController controller;
  const MoreScreen({super.key, required this.controller});

  String _syp(double v) => NumberFormat('#,##0', 'en_US').format(v);

  void _openExchangeRateSheet(BuildContext context) {
    final ctrl = TextEditingController(text: controller.exchangeRate.toStringAsFixed(0));
    showModalBottomSheet(
      context: context,
      isScrollControlled: true,
      backgroundColor: Colors.transparent,
      builder: (ctx) => Padding(
        padding: EdgeInsets.only(bottom: MediaQuery.of(ctx).viewInsets.bottom),
        child: Container(
          padding: const EdgeInsets.fromLTRB(22, 16, 22, 26),
          decoration: BoxDecoration(
            color: ctx.surfaceColor,
            borderRadius: const BorderRadius.vertical(top: Radius.circular(26)),
          ),
          child: Column(
            mainAxisSize: MainAxisSize.min,
            crossAxisAlignment: CrossAxisAlignment.stretch,
            children: [
              Text('تحديث سعر الصرف الحي', style: TextStyle(fontSize: 18, fontWeight: FontWeight.w700, color: ctx.textColor)),
              const SizedBox(height: 6),
              Text('ينعكس فوراً على جميع الأجهزة المتصلة بالسيرفر', style: TextStyle(fontSize: 12.5, color: ctx.mutedColor)),
              const SizedBox(height: 16),
              TextField(
                controller: ctrl,
                keyboardType: TextInputType.number,
                textDirection: TextDirection.ltr,
                decoration: const InputDecoration(
                  labelText: 'سعر 1 دولار بالليرة السورية',
                  prefixIcon: Icon(Icons.currency_exchange_rounded),
                ),
              ),
              const SizedBox(height: 16),
              PressBounce(
                onTap: () async {
                  final r = double.tryParse(ctrl.text.trim());
                  if (r == null || r <= 0) return;
                  final ok = await controller.updateExchangeRate(r);
                  if (ctx.mounted) {
                    Navigator.pop(ctx);
                    ScaffoldMessenger.of(ctx).showSnackBar(
                      SnackBar(
                        content: Text(ok ? 'تم تحديث سعر الصرف إلى ${_syp(r)} ل.س' : 'تعذر تحديث سعر الصرف'),
                        backgroundColor: ok ? AppColors.emerald : AppColors.crimson,
                      ),
                    );
                  }
                },
                child: Container(
                  height: 50,
                  decoration: BoxDecoration(gradient: AppColors.brandGradient, borderRadius: BorderRadius.circular(14)),
                  child: const Center(
                    child: Text('حفظ السعر الجديد', style: TextStyle(color: Colors.white, fontWeight: FontWeight.w700, fontSize: 15)),
                  ),
                ),
              ),
            ],
          ),
        ),
      ),
    );
  }

  void _openInvoicesSheet(BuildContext context) {
    showModalBottomSheet(
      context: context,
      isScrollControlled: true,
      backgroundColor: Colors.transparent,
      builder: (ctx) => Container(
        height: MediaQuery.of(ctx).size.height * 0.72,
        padding: const EdgeInsets.fromLTRB(20, 16, 20, 16),
        decoration: BoxDecoration(
          color: ctx.surfaceColor,
          borderRadius: const BorderRadius.vertical(top: Radius.circular(26)),
        ),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            Text('آخر الفواتير (${controller.invoices.length})',
                style: TextStyle(fontSize: 18, fontWeight: FontWeight.w700, color: ctx.textColor)),
            const SizedBox(height: 12),
            Expanded(
              child: ListView.separated(
                itemCount: controller.invoices.length,
                separatorBuilder: (_, _) => const SizedBox(height: 8),
                itemBuilder: (_, i) {
                  final inv = controller.invoices[i];
                  return Container(
                    padding: const EdgeInsets.all(14),
                    decoration: BoxDecoration(
                      color: ctx.surfaceAltColor,
                      borderRadius: BorderRadius.circular(16),
                      border: Border.all(color: ctx.borderColor),
                    ),
                    child: Row(
                      children: [
                        Expanded(
                          child: Column(
                            crossAxisAlignment: CrossAxisAlignment.start,
                            children: [
                              Text(inv.invoiceNumber,
                                  textDirection: TextDirection.ltr,
                                  style: TextStyle(fontWeight: FontWeight.w700, fontSize: 13, color: ctx.textColor)),
                              Text('${inv.customerName ?? 'زبون نقدي'} • ${inv.itemsCount} صنف',
                                  style: TextStyle(fontSize: 11.5, color: ctx.mutedColor)),
                            ],
                          ),
                        ),
                        Column(
                          crossAxisAlignment: CrossAxisAlignment.end,
                          children: [
                            Text('\$${inv.totalAmount.toStringAsFixed(2)}',
                                textDirection: TextDirection.ltr,
                                style: const TextStyle(fontWeight: FontWeight.w700, color: AppColors.emeraldLight)),
                            Text(inv.currency, style: TextStyle(fontSize: 10.5, color: ctx.mutedColor)),
                          ],
                        ),
                      ],
                    ),
                  );
                },
              ),
            ),
          ],
        ),
      ),
    );
  }

  void _openPartnersSheet(BuildContext context, String title, List partners) {
    showModalBottomSheet(
      context: context,
      isScrollControlled: true,
      backgroundColor: Colors.transparent,
      builder: (ctx) => Container(
        height: MediaQuery.of(ctx).size.height * 0.62,
        padding: const EdgeInsets.fromLTRB(20, 16, 20, 16),
        decoration: BoxDecoration(
          color: ctx.surfaceColor,
          borderRadius: const BorderRadius.vertical(top: Radius.circular(26)),
        ),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            Text(title, style: TextStyle(fontSize: 18, fontWeight: FontWeight.w700, color: ctx.textColor)),
            const SizedBox(height: 12),
            Expanded(
              child: ListView.separated(
                itemCount: partners.length,
                separatorBuilder: (_, _) => const SizedBox(height: 8),
                itemBuilder: (_, i) {
                  final p = partners[i];
                  return Container(
                    padding: const EdgeInsets.all(14),
                    decoration: BoxDecoration(
                      color: ctx.surfaceAltColor,
                      borderRadius: BorderRadius.circular(16),
                      border: Border.all(color: ctx.borderColor),
                    ),
                    child: Row(
                      children: [
                        Expanded(
                          child: Column(
                            crossAxisAlignment: CrossAxisAlignment.start,
                            children: [
                              Text(p.name, style: TextStyle(fontWeight: FontWeight.w700, color: ctx.textColor)),
                              Text(p.contactInfo, textDirection: TextDirection.ltr, style: TextStyle(fontSize: 12, color: ctx.mutedColor)),
                            ],
                          ),
                        ),
                        Text(
                          '\$${p.totalDebt.toStringAsFixed(0)}',
                          textDirection: TextDirection.ltr,
                          style: TextStyle(
                            fontWeight: FontWeight.w700,
                            color: p.totalDebt > 0 ? AppColors.roseLight : AppColors.emeraldLight,
                          ),
                        ),
                      ],
                    ),
                  );
                },
              ),
            ),
          ],
        ),
      ),
    );
  }

  @override
  Widget build(BuildContext context) {
    final c = controller;
    return SafeArea(
      bottom: false,
      child: ListView(
        padding: const EdgeInsets.fromLTRB(16, 14, 16, 110),
        physics: const BouncingScrollPhysics(),
        children: [
          Text('الإدارة والإعدادات', style: TextStyle(fontSize: 21, fontWeight: FontWeight.w700, color: context.textColor)),
          const SizedBox(height: 14),

          // Live Exchange Rate Hero Tile
          Container(
            padding: const EdgeInsets.all(18),
            decoration: BoxDecoration(gradient: AppColors.heroGradient, borderRadius: BorderRadius.circular(22)),
            child: Row(
              children: [
                Container(
                  width: 46,
                  height: 46,
                  decoration: BoxDecoration(
                    color: AppColors.amberLight.withValues(alpha: 0.2),
                    borderRadius: BorderRadius.circular(14),
                  ),
                  child: const Icon(Icons.currency_exchange_rounded, color: Color(0xFFFCD34D)),
                ),
                const SizedBox(width: 12),
                Expanded(
                  child: Column(
                    crossAxisAlignment: CrossAxisAlignment.start,
                    children: [
                      const Text('سعر الصرف الفعّال', style: TextStyle(color: Color(0xFFCBD5E1), fontSize: 12)),
                      Text(
                        '1\$ = ${_syp(c.exchangeRate)} ل.س',
                        textDirection: TextDirection.ltr,
                        style: const TextStyle(color: Colors.white, fontSize: 19, fontWeight: FontWeight.w700),
                      ),
                    ],
                  ),
                ),
                if (c.currentUser?.isAdmin == true)
                  PressBounce(
                    onTap: () => _openExchangeRateSheet(context),
                    child: Container(
                      padding: const EdgeInsets.symmetric(horizontal: 14, vertical: 8),
                      decoration: BoxDecoration(
                        color: Colors.white.withValues(alpha: 0.16),
                        borderRadius: BorderRadius.circular(12),
                      ),
                      child: const Text('تعديل', style: TextStyle(color: Colors.white, fontWeight: FontWeight.w700)),
                    ),
                  ),
              ],
            ),
          ),
          const SizedBox(height: 18),

          _MenuTile(
            icon: Icons.receipt_long_rounded,
            accent: AppColors.indigoLight,
            title: 'سجل الفواتير',
            subtitle: '${c.invoices.length} فاتورة مسجّلة',
            onTap: () => _openInvoicesSheet(context),
          ),
          if (c.currentUser?.isAdmin == true) ...[
            _MenuTile(
              icon: Icons.groups_rounded,
              accent: AppColors.skyLight,
              title: 'العملاء والذمم',
              subtitle: '${c.customers.length} عميل',
              onTap: () => _openPartnersSheet(context, 'العملاء والذمم', c.customers),
            ),
            _MenuTile(
              icon: Icons.local_shipping_rounded,
              accent: AppColors.amberLight,
              title: 'الموردون والديون',
              subtitle: '${c.suppliers.length} مورد',
              onTap: () => _openPartnersSheet(context, 'الموردون والديون', c.suppliers),
            ),
          ],
          _MenuTile(
            icon: c.isDarkMode ? Icons.light_mode_rounded : Icons.dark_mode_rounded,
            accent: AppColors.violet,
            title: c.isDarkMode ? 'التبديل للوضع الفاتح' : 'التبديل للوضع الداكن',
            subtitle: 'يُحفظ اختيارك تلقائياً',
            onTap: c.toggleTheme,
          ),
          _MenuTile(
            icon: Icons.dns_rounded,
            accent: AppColors.emeraldLight,
            title: 'عنوان السيرفر',
            subtitle: c.isDemoMode ? 'وضع التجربة (Demo)' : c.serverUrl,
            onTap: () {},
          ),
          const SizedBox(height: 12),
          PressBounce(
            onTap: c.logout,
            child: Container(
              height: 50,
              decoration: BoxDecoration(
                color: AppColors.crimson.withValues(alpha: 0.14),
                borderRadius: BorderRadius.circular(16),
                border: Border.all(color: AppColors.roseLight.withValues(alpha: 0.35)),
              ),
              child: const Row(
                mainAxisAlignment: MainAxisAlignment.center,
                children: [
                  Icon(Icons.logout_rounded, color: AppColors.roseLight, size: 19),
                  SizedBox(width: 8),
                  Text('تسجيل الخروج', style: TextStyle(color: AppColors.roseLight, fontWeight: FontWeight.w700)),
                ],
              ),
            ),
          ),
        ],
      ),
    );
  }
}

class _MenuTile extends StatelessWidget {
  final IconData icon;
  final Color accent;
  final String title;
  final String subtitle;
  final VoidCallback onTap;

  const _MenuTile({
    required this.icon,
    required this.accent,
    required this.title,
    required this.subtitle,
    required this.onTap,
  });

  @override
  Widget build(BuildContext context) {
    return Padding(
      padding: const EdgeInsets.only(bottom: 10),
      child: PressBounce(
        scaleDown: 0.985,
        onTap: onTap,
        child: Container(
          padding: const EdgeInsets.all(14),
          decoration: BoxDecoration(
            color: context.surfaceColor,
            borderRadius: BorderRadius.circular(18),
            border: Border.all(color: context.borderColor),
          ),
          child: Row(
            children: [
              Container(
                width: 42,
                height: 42,
                decoration: BoxDecoration(
                  color: accent.withValues(alpha: 0.14),
                  borderRadius: BorderRadius.circular(12),
                ),
                child: Icon(icon, color: accent, size: 21),
              ),
              const SizedBox(width: 12),
              Expanded(
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Text(title, style: TextStyle(fontSize: 14, fontWeight: FontWeight.w700, color: context.textColor)),
                    Text(subtitle, style: TextStyle(fontSize: 11.5, color: context.mutedColor)),
                  ],
                ),
              ),
              Icon(Icons.chevron_left_rounded, color: context.mutedColor),
            ],
          ),
        ),
      ),
    );
  }
}
