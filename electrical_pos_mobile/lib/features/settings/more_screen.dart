import 'package:material_ui/material_ui.dart';
import '../../core/models/pos_models.dart';
import '../../core/motion/motion_widgets.dart';
import '../../core/state/app_controller.dart';
import '../../core/theme/app_colors.dart';
import '../../core/theme/app_tokens.dart';
import '../../core/utils/formatters.dart';
import '../../core/widgets/liquid_glass.dart';

class MoreScreen extends StatelessWidget {
  final AppController controller;
  const MoreScreen({super.key, required this.controller});

  void _openExchangeRateSheet(BuildContext context) {
    final ctrl = TextEditingController(text: controller.exchangeRate.toStringAsFixed(0));
    bool saving = false;

    showLiquidGlassSheet(
      context: context,
      builder: (ctx) => StatefulBuilder(
        builder: (ctx, setSheetState) => Column(
          mainAxisSize: MainAxisSize.min,
          crossAxisAlignment: CrossAxisAlignment.stretch,
          children: [
            Text('تحديث سعر الصرف الحي', style: Theme.of(ctx).textTheme.titleLarge),
            const SizedBox(height: 4),
            Text('ينعكس فوراً على نقطة البيع ولائحة الأسعار المتصلة بالسيرفر',
                style: Theme.of(ctx).textTheme.bodySmall),
            const SizedBox(height: 16),
            TextField(
              controller: ctrl,
              keyboardType: TextInputType.number,
              textDirection: TextDirection.ltr,
              style: Theme.of(ctx).textTheme.headlineSmall?.copyWith(fontFeatures: AppTokens.tabular),
              decoration: const InputDecoration(
                labelText: 'سعر 1 دولار (ل.س)',
                prefixIcon: Icon(Icons.currency_exchange_rounded),
              ),
            ),
            const SizedBox(height: 16),
            LiquidGlassButton(
              label: 'حفظ سعر الصرف',
              icon: Icons.check_rounded,
              isLoading: saving,
              onTap: () async {
                final r = double.tryParse(ctrl.text.trim());
                if (r == null || r <= 0) return;
                setSheetState(() => saving = true);
                final ok = await controller.updateExchangeRate(r);
                if (ctx.mounted) Navigator.pop(ctx);
                if (!context.mounted) return;
                showGlassSnackBar(
                  context,
                  ok ? 'تم تحديث سعر الصرف إلى ${PosFormatters.syp(r)}' : 'تعذر تحديث سعر الصرف',
                  isError: !ok,
                );
              },
            ),
          ],
        ),
      ),
    );
  }

  void _openServerSheet(BuildContext context) {
    final urlCtrl = TextEditingController(text: controller.serverUrl);
    String? statusMsg;
    bool okStatus = false;
    bool testing = false;

    showLiquidGlassSheet(
      context: context,
      builder: (ctx) => StatefulBuilder(
        builder: (ctx, setSheetState) => Column(
          mainAxisSize: MainAxisSize.min,
          crossAxisAlignment: CrossAxisAlignment.stretch,
          children: [
            Text('إعدادات السيرفر المحلي', style: Theme.of(ctx).textTheme.titleLarge),
            const SizedBox(height: 4),
            Text('عنوان API على كمبيوتر المحل أو Tailscale', style: Theme.of(ctx).textTheme.bodySmall),
            const SizedBox(height: 14),
            TextField(
              controller: urlCtrl,
              textDirection: TextDirection.ltr,
              keyboardType: TextInputType.url,
              decoration: const InputDecoration(
                labelText: 'عنوان API',
                hintText: 'http://192.168.1.100:5000',
                prefixIcon: Icon(Icons.dns_outlined),
              ),
            ),
            if (statusMsg != null) ...[
              const SizedBox(height: 10),
              Text(
                statusMsg!,
                style: TextStyle(
                  fontSize: 12.5,
                  fontWeight: FontWeight.w600,
                  color: okStatus ? ctx.successColor : ctx.dangerColor,
                ),
              ),
            ],
            const SizedBox(height: 16),
            Row(
              children: [
                Expanded(
                  child: LiquidGlassButton(
                    label: 'فحص الاتصال',
                    variant: LiquidButtonVariant.secondary,
                    isLoading: testing,
                    height: 46,
                    onTap: () async {
                      setSheetState(() => testing = true);
                      await controller.setServerUrl(urlCtrl.text);
                      final ok = await controller.testConnection();
                      setSheetState(() {
                        testing = false;
                        okStatus = ok;
                        statusMsg = ok ? 'متصل بالسيرفر بنجاح' : 'تعذر الوصول إلى السيرفر';
                      });
                    },
                  ),
                ),
                const SizedBox(width: 10),
                Expanded(
                  child: LiquidGlassButton(
                    label: 'حفظ',
                    height: 46,
                    onTap: () async {
                      await controller.setServerUrl(urlCtrl.text);
                      if (ctx.mounted) Navigator.pop(ctx);
                    },
                  ),
                ),
              ],
            ),
          ],
        ),
      ),
    );
  }

  void _openInvoicesSheet(BuildContext context) {
    showLiquidGlassSheet(
      context: context,
      builder: (ctx) => SizedBox(
        height: MediaQuery.of(ctx).size.height * 0.64,
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            Row(
              mainAxisAlignment: MainAxisAlignment.spaceBetween,
              children: [
                Text('سجل الفواتير', style: Theme.of(ctx).textTheme.titleLarge),
                LiquidGlassBadge(label: '${controller.invoices.length} فاتورة', color: ctx.accentColor),
              ],
            ),
            const SizedBox(height: 12),
            Expanded(
              child: controller.invoices.isEmpty
                  ? const LiquidGlassEmptyState(
                      icon: Icons.receipt_long_outlined,
                      title: 'لا توجد فواتير مسجّلة',
                      subtitle: 'ستظهر الفواتير الصادرة من الجوال والكمبيوتر هنا',
                    )
                  : ListView.separated(
                      physics: const BouncingScrollPhysics(),
                      itemCount: controller.invoices.length,
                      separatorBuilder: (_, _) => const Divider(),
                      itemBuilder: (_, i) {
                        final inv = controller.invoices[i];
                        return InkWell(
                          borderRadius: BorderRadius.circular(AppTokens.rSm),
                          onTap: () => showLiquidGlassDialog(
                            context: ctx,
                            title: inv.invoiceNumber,
                            message:
                                'العميل: ${inv.customerName ?? 'زبون نقدي'}\n'
                                'التاريخ: ${PosFormatters.dateTime(inv.date)}\n'
                                'عدد الأصناف: ${inv.itemsCount}\n'
                                'الخصم: ${PosFormatters.usd(inv.discount)}\n'
                                'الإجمالي: ${PosFormatters.usd(inv.totalAmount)} (${inv.currency})',
                            confirmLabel: 'حسناً',
                            cancelLabel: 'إغلاق',
                            icon: Icons.receipt_long_rounded,
                          ),
                          child: Padding(
                            padding: const EdgeInsets.symmetric(vertical: 10, horizontal: 4),
                            child: Row(
                              children: [
                                Container(
                                  width: 38,
                                  height: 38,
                                  decoration: BoxDecoration(
                                    color: ctx.accentColor.withValues(alpha: 0.10),
                                    borderRadius: BorderRadius.circular(11),
                                  ),
                                  child: Icon(Icons.receipt_outlined, size: 19, color: ctx.accentColor),
                                ),
                                const SizedBox(width: 10),
                                Expanded(
                                  child: Column(
                                    crossAxisAlignment: CrossAxisAlignment.start,
                                    children: [
                                      Text(
                                        inv.invoiceNumber,
                                        textDirection: TextDirection.ltr,
                                        style: Theme.of(ctx).textTheme.titleMedium?.copyWith(
                                              fontSize: 13,
                                              fontFeatures: AppTokens.tabular,
                                            ),
                                      ),
                                      Text(
                                        '${inv.customerName ?? 'زبون نقدي'} • ${PosFormatters.dateOnly(inv.date)}',
                                        style: Theme.of(ctx).textTheme.bodySmall,
                                      ),
                                    ],
                                  ),
                                ),
                                Column(
                                  crossAxisAlignment: CrossAxisAlignment.end,
                                  children: [
                                    Text(
                                      PosFormatters.usd(inv.totalAmount),
                                      textDirection: TextDirection.ltr,
                                      style: TextStyle(
                                        fontWeight: FontWeight.w700,
                                        color: ctx.successColor,
                                        fontSize: 13.5,
                                        fontFeatures: AppTokens.tabular,
                                      ),
                                    ),
                                    Text(inv.currency, style: Theme.of(ctx).textTheme.labelSmall),
                                  ],
                                ),
                              ],
                            ),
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

  void _openPartnersSheet(BuildContext context, String title, List<PartnerModel> partners) {
    final totalDebt = partners.fold<double>(0, (s, p) => s + p.totalDebt);
    showLiquidGlassSheet(
      context: context,
      builder: (ctx) => SizedBox(
        height: MediaQuery.of(ctx).size.height * 0.58,
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            Row(
              mainAxisAlignment: MainAxisAlignment.spaceBetween,
              children: [
                Text(title, style: Theme.of(ctx).textTheme.titleLarge),
                LiquidGlassBadge(
                  label: 'الإجمالي ${PosFormatters.usd(totalDebt, showDecimals: false)}',
                  color: totalDebt > 0 ? ctx.dangerColor : ctx.successColor,
                ),
              ],
            ),
            const SizedBox(height: 12),
            Expanded(
              child: partners.isEmpty
                  ? LiquidGlassEmptyState(
                      icon: Icons.groups_outlined,
                      title: 'لا توجد سجلات',
                      subtitle: 'لا توجد بيانات مسجّلة في $title حالياً',
                    )
                  : ListView.separated(
                      physics: const BouncingScrollPhysics(),
                      itemCount: partners.length,
                      separatorBuilder: (_, _) => const Divider(),
                      itemBuilder: (_, i) {
                        final p = partners[i];
                        return Padding(
                          padding: const EdgeInsets.symmetric(vertical: 10, horizontal: 4),
                          child: Row(
                            children: [
                              Expanded(
                                child: Column(
                                  crossAxisAlignment: CrossAxisAlignment.start,
                                  children: [
                                    Text(p.name, style: Theme.of(ctx).textTheme.titleMedium?.copyWith(fontSize: 13.5)),
                                    Text(
                                      p.contactInfo,
                                      textDirection: TextDirection.ltr,
                                      style: Theme.of(ctx).textTheme.bodySmall?.copyWith(fontFeatures: AppTokens.tabular),
                                    ),
                                  ],
                                ),
                              ),
                              Text(
                                PosFormatters.usd(p.totalDebt),
                                textDirection: TextDirection.ltr,
                                style: TextStyle(
                                  fontWeight: FontWeight.w700,
                                  fontSize: 14,
                                  fontFeatures: AppTokens.tabular,
                                  color: p.totalDebt > 0 ? ctx.dangerColor : ctx.successColor,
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
        padding: const EdgeInsets.fromLTRB(16, 14, 16, 114),
        physics: const BouncingScrollPhysics(),
        children: [
          Text('الإدارة والإعدادات', style: Theme.of(context).textTheme.headlineSmall),
          const SizedBox(height: 2),
          Text('${c.currentUser?.fullName ?? ''} • ${c.currentUser?.roleLabel ?? ''}',
              style: Theme.of(context).textTheme.bodySmall),
          const SizedBox(height: 16),

          // Live Exchange Rate Hero Glass Card
          FadeSlideIn(
            child: LiquidGlassSurface(
              tier: GlassTier.elevated,
              borderRadius: AppTokens.rXl,
              padding: const EdgeInsets.all(18),
              child: Row(
                children: [
                  Container(
                    width: 46,
                    height: 46,
                    decoration: BoxDecoration(
                      color: context.accentColor.withValues(alpha: 0.11),
                      borderRadius: BorderRadius.circular(14),
                    ),
                    child: Icon(Icons.currency_exchange_rounded, color: context.accentColor, size: 22),
                  ),
                  const SizedBox(width: 12),
                  Expanded(
                    child: Column(
                      crossAxisAlignment: CrossAxisAlignment.start,
                      children: [
                        Text('سعر الصرف الفعّال', style: Theme.of(context).textTheme.bodySmall),
                        Text(
                          '1\$ = ${PosFormatters.syp(c.exchangeRate)}',
                          textDirection: TextDirection.ltr,
                          style: Theme.of(context).textTheme.titleLarge?.copyWith(fontFeatures: AppTokens.tabular),
                        ),
                      ],
                    ),
                  ),
                  if (c.currentUser?.isAdmin == true)
                    LiquidGlassButton(
                      label: 'تعديل',
                      variant: LiquidButtonVariant.secondary,
                      height: 38,
                      borderRadius: 12,
                      onTap: () => _openExchangeRateSheet(context),
                    ),
                ],
              ),
            ),
          ),
          const SizedBox(height: 18),

          // Grouped Section 1: Business Records
          Padding(
            padding: const EdgeInsets.only(right: 6, bottom: 8),
            child: Text('العمليات والسجلات', style: Theme.of(context).textTheme.labelMedium),
          ),
          LiquidGlassSurface(
            tier: GlassTier.regular,
            borderRadius: AppTokens.rXl,
            padding: const EdgeInsets.symmetric(vertical: 4),
            child: Column(
              children: [
                _GroupedTile(
                  icon: Icons.receipt_long_outlined,
                  accent: context.accentColor,
                  title: 'سجل الفواتير',
                  subtitle: '${c.invoices.length} فاتورة مسجّلة',
                  onTap: () => _openInvoicesSheet(context),
                ),
                if (c.currentUser?.isAdmin == true) ...[
                  const Padding(padding: EdgeInsets.symmetric(horizontal: 16), child: Divider()),
                  _GroupedTile(
                    icon: Icons.groups_outlined,
                    accent: context.infoColor,
                    title: 'العملاء والذمم',
                    subtitle: '${c.customers.length} عميل',
                    onTap: () => _openPartnersSheet(context, 'العملاء والذمم', c.customers),
                  ),
                  const Padding(padding: EdgeInsets.symmetric(horizontal: 16), child: Divider()),
                  _GroupedTile(
                    icon: Icons.local_shipping_outlined,
                    accent: context.warningColor,
                    title: 'الموردون والديون',
                    subtitle: '${c.suppliers.length} مورد',
                    onTap: () => _openPartnersSheet(context, 'الموردون والديون', c.suppliers),
                  ),
                ],
              ],
            ),
          ),
          const SizedBox(height: 18),

          // Grouped Section 2: Appearance & Connection
          Padding(
            padding: const EdgeInsets.only(right: 6, bottom: 8),
            child: Text('المظهر والاتصال', style: Theme.of(context).textTheme.labelMedium),
          ),
          LiquidGlassSurface(
            tier: GlassTier.regular,
            borderRadius: AppTokens.rXl,
            padding: const EdgeInsets.symmetric(vertical: 4),
            child: Column(
              children: [
                Padding(
                  padding: const EdgeInsets.symmetric(horizontal: 16, vertical: 10),
                  child: Row(
                    children: [
                      Container(
                        width: 36,
                        height: 36,
                        decoration: BoxDecoration(
                          color: context.accentColor.withValues(alpha: 0.10),
                          borderRadius: BorderRadius.circular(11),
                        ),
                        child: Icon(
                          c.isDarkMode ? Icons.dark_mode_outlined : Icons.light_mode_outlined,
                          color: context.accentColor,
                          size: 19,
                        ),
                      ),
                      const SizedBox(width: 12),
                      Expanded(child: Text('المظهر', style: Theme.of(context).textTheme.titleMedium?.copyWith(fontSize: 14))),
                      LiquidGlassSegmented<bool>(
                        items: const [(false, 'فاتح'), (true, 'داكن')],
                        selected: c.isDarkMode,
                        onChanged: (dark) {
                          if (dark != c.isDarkMode) c.toggleTheme();
                        },
                      ),
                    ],
                  ),
                ),
                const Padding(padding: EdgeInsets.symmetric(horizontal: 16), child: Divider()),
                _GroupedTile(
                  icon: Icons.dns_outlined,
                  accent: context.successColor,
                  title: 'إعدادات السيرفر',
                  subtitle: c.isDemoMode ? 'وضع التجربة (Demo)' : c.serverUrl,
                  onTap: () => _openServerSheet(context),
                ),
              ],
            ),
          ),
          const SizedBox(height: 20),

          LiquidGlassButton(
            label: 'تسجيل الخروج',
            icon: Icons.logout_rounded,
            variant: LiquidButtonVariant.danger,
            onTap: () async {
              final confirm = await showLiquidGlassDialog(
                context: context,
                title: 'تسجيل الخروج',
                message: 'هل تريد العودة إلى شاشة تسجيل الدخول؟',
                confirmLabel: 'خروج',
                destructive: true,
                icon: Icons.logout_rounded,
              );
              if (confirm) c.logout();
            },
          ),
        ],
      ),
    );
  }
}

class _GroupedTile extends StatelessWidget {
  final IconData icon;
  final Color accent;
  final String title;
  final String subtitle;
  final VoidCallback onTap;

  const _GroupedTile({
    required this.icon,
    required this.accent,
    required this.title,
    required this.subtitle,
    required this.onTap,
  });

  @override
  Widget build(BuildContext context) {
    return InkWell(
      borderRadius: BorderRadius.circular(AppTokens.rLg),
      onTap: onTap,
      child: Padding(
        padding: const EdgeInsets.symmetric(horizontal: 16, vertical: 12),
        child: Row(
          children: [
            Container(
              width: 36,
              height: 36,
              decoration: BoxDecoration(
                color: accent.withValues(alpha: context.isDark ? 0.16 : 0.10),
                borderRadius: BorderRadius.circular(11),
              ),
              child: Icon(icon, color: accent, size: 19),
            ),
            const SizedBox(width: 12),
            Expanded(
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Text(title, style: Theme.of(context).textTheme.titleMedium?.copyWith(fontSize: 14)),
                  Text(
                    subtitle,
                    textDirection: subtitle.startsWith('http') ? TextDirection.ltr : null,
                    textAlign: TextAlign.right,
                    style: Theme.of(context).textTheme.bodySmall,
                    maxLines: 1,
                    overflow: TextOverflow.ellipsis,
                  ),
                ],
              ),
            ),
            Icon(Icons.chevron_left_rounded, color: context.mutedColor, size: 20),
          ],
        ),
      ),
    );
  }
}
