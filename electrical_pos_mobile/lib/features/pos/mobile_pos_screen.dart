import 'package:flutter/services.dart';
import 'package:material_ui/material_ui.dart';
import '../../core/models/pos_models.dart';
import '../../core/motion/motion_widgets.dart';
import '../../core/state/app_controller.dart';
import '../../core/theme/app_colors.dart';
import '../../core/theme/app_tokens.dart';
import '../../core/utils/formatters.dart';
import '../../core/widgets/liquid_glass.dart';

class MobilePosScreen extends StatefulWidget {
  final AppController controller;
  const MobilePosScreen({super.key, required this.controller});

  @override
  State<MobilePosScreen> createState() => _MobilePosScreenState();
}

class _MobilePosScreenState extends State<MobilePosScreen> {
  String _query = '';

  void _showReceiptModal(SaleRecord sale) {
    showLiquidGlassDialog(
      context: context,
      title: 'تم إصدار الفاتورة بنجاح',
      message:
          'رقم الفاتورة: ${sale.invoiceNumber}\n'
          'عدد الأصناف: ${sale.itemsCount}\n'
          'المبلغ النهائي: ${PosFormatters.usd(sale.totalAmount)} (${sale.currency})',
      confirmLabel: 'تم',
      cancelLabel: 'إغلاق',
      icon: Icons.check_circle_outline_rounded,
    );
  }

  void _openCheckoutSheet() {
    final c = widget.controller;
    final nameCtrl = TextEditingController();
    final phoneCtrl = TextEditingController();
    final discountCtrl = TextEditingController(text: c.discount > 0 ? '${c.discount}' : '');
    bool busy = false;

    showLiquidGlassSheet(
      context: context,
      builder: (ctx) => StatefulBuilder(
        builder: (ctx, setSheetState) {
          final subtotal = c.usdToDisplay(c.cartSubtotalUsd);
          final finalAmount = c.usdToDisplay(c.cartFinalUsd);
          return ConstrainedBox(
            constraints: BoxConstraints(maxHeight: MediaQuery.of(ctx).size.height * 0.78),
            child: Column(
              mainAxisSize: MainAxisSize.min,
              crossAxisAlignment: CrossAxisAlignment.stretch,
              children: [
                Row(
                  mainAxisAlignment: MainAxisAlignment.spaceBetween,
                  children: [
                    Column(
                      crossAxisAlignment: CrossAxisAlignment.start,
                      children: [
                        Text('مراجعة الفاتورة', style: Theme.of(ctx).textTheme.titleLarge),
                        Text('${c.cartItemsCount} قطعة • العملة ${c.invoiceCurrency}',
                            style: Theme.of(ctx).textTheme.bodySmall),
                      ],
                    ),
                    TextButton.icon(
                      onPressed: () async {
                        final confirm = await showLiquidGlassDialog(
                          context: ctx,
                          title: 'مسح السلة؟',
                          message: 'سيتم إزالة جميع الأصناف المضافة إلى الفاتورة الحالية.',
                          confirmLabel: 'مسح السلة',
                          destructive: true,
                          icon: Icons.delete_outline_rounded,
                        );
                        if (confirm) {
                          c.clearCart();
                          if (ctx.mounted) Navigator.pop(ctx);
                        }
                      },
                      icon: Icon(Icons.delete_outline_rounded, color: ctx.dangerColor, size: 18),
                      label: Text('مسح', style: TextStyle(color: ctx.dangerColor, fontWeight: FontWeight.w700)),
                    ),
                  ],
                ),
                const SizedBox(height: 10),

                // Structured receipt table header
                Padding(
                  padding: const EdgeInsets.symmetric(horizontal: 6, vertical: 4),
                  child: Row(
                    children: [
                      Expanded(child: Text('الصنف', style: Theme.of(ctx).textTheme.labelSmall)),
                      SizedBox(width: 96, child: Text('الكمية', textAlign: TextAlign.center, style: Theme.of(ctx).textTheme.labelSmall)),
                      SizedBox(width: 82, child: Text('الإجمالي', textAlign: TextAlign.left, style: Theme.of(ctx).textTheme.labelSmall)),
                    ],
                  ),
                ),
                const Divider(),

                Flexible(
                  child: ListView.separated(
                    shrinkWrap: true,
                    itemCount: c.cart.length,
                    separatorBuilder: (_, _) => const Divider(),
                    itemBuilder: (_, i) {
                      final line = c.cart[i];
                      return Padding(
                        padding: const EdgeInsets.symmetric(vertical: 8, horizontal: 4),
                        child: Row(
                          children: [
                            Expanded(
                              child: Column(
                                crossAxisAlignment: CrossAxisAlignment.start,
                                children: [
                                  Text(
                                    line.product.name,
                                    maxLines: 1,
                                    overflow: TextOverflow.ellipsis,
                                    style: Theme.of(ctx).textTheme.titleMedium?.copyWith(fontSize: 13),
                                  ),
                                  Text(
                                    PosFormatters.currency(c.usdToDisplay(line.unitPriceUsd), c.invoiceCurrency),
                                    textDirection: TextDirection.ltr,
                                    style: Theme.of(ctx).textTheme.bodySmall?.copyWith(fontFeatures: AppTokens.tabular),
                                  ),
                                ],
                              ),
                            ),
                            SizedBox(
                              width: 96,
                              child: Row(
                                mainAxisAlignment: MainAxisAlignment.center,
                                children: [
                                  _QtyButton(
                                    icon: Icons.remove_rounded,
                                    onTap: () {
                                      c.updateCartQty(line, line.quantity - 1);
                                      if (c.cart.isEmpty) {
                                        Navigator.pop(ctx);
                                      } else {
                                        setSheetState(() {});
                                      }
                                    },
                                  ),
                                  Padding(
                                    padding: const EdgeInsets.symmetric(horizontal: 8),
                                    child: Text(
                                      '${line.quantity}',
                                      style: Theme.of(ctx).textTheme.titleMedium?.copyWith(fontFeatures: AppTokens.tabular),
                                    ),
                                  ),
                                  _QtyButton(
                                    icon: Icons.add_rounded,
                                    onTap: () {
                                      c.updateCartQty(line, line.quantity + 1);
                                      setSheetState(() {});
                                    },
                                  ),
                                ],
                              ),
                            ),
                            SizedBox(
                              width: 82,
                              child: Text(
                                PosFormatters.currency(c.usdToDisplay(line.totalUsd), c.invoiceCurrency),
                                textDirection: TextDirection.ltr,
                                textAlign: TextAlign.left,
                                style: TextStyle(
                                  fontSize: 12.5,
                                  fontWeight: FontWeight.w700,
                                  color: ctx.accentColor,
                                  fontFeatures: AppTokens.tabular,
                                ),
                              ),
                            ),
                          ],
                        ),
                      );
                    },
                  ),
                ),
                const SizedBox(height: 12),

                // Customer & Discount Row
                Row(
                  children: [
                    Expanded(
                      child: TextField(
                        controller: nameCtrl,
                        decoration: const InputDecoration(labelText: 'اسم الزبون (اختياري)', isDense: true),
                      ),
                    ),
                    const SizedBox(width: 10),
                    SizedBox(
                      width: 124,
                      child: TextField(
                        controller: discountCtrl,
                        keyboardType: TextInputType.number,
                        textDirection: TextDirection.ltr,
                        onChanged: (v) {
                          c.setDiscount(double.tryParse(v) ?? 0);
                          setSheetState(() {});
                        },
                        decoration: InputDecoration(labelText: 'خصم (${c.invoiceCurrency})', isDense: true),
                      ),
                    ),
                  ],
                ),
                const SizedBox(height: 10),
                TextField(
                  controller: phoneCtrl,
                  keyboardType: TextInputType.phone,
                  textDirection: TextDirection.ltr,
                  decoration: const InputDecoration(labelText: 'رقم الهاتف (اختياري)', isDense: true),
                ),
                const SizedBox(height: 14),

                // Crisp Inset Summary Breakdown
                LiquidGlassSurface(
                  tier: GlassTier.inset,
                  borderRadius: AppTokens.rMd,
                  padding: const EdgeInsets.all(14),
                  child: Column(
                    children: [
                      _SummaryRow(label: 'المجموع الفرعي', value: PosFormatters.currency(subtotal, c.invoiceCurrency)),
                      if (c.discount > 0) ...[
                        const SizedBox(height: 6),
                        _SummaryRow(
                          label: 'الخصم',
                          value: '- ${PosFormatters.currency(c.discount, c.invoiceCurrency)}',
                          valueColor: ctx.dangerColor,
                        ),
                      ],
                      const Padding(padding: EdgeInsets.symmetric(vertical: 8), child: Divider()),
                      Row(
                        mainAxisAlignment: MainAxisAlignment.spaceBetween,
                        children: [
                          Text('الصافي للدفع', style: Theme.of(ctx).textTheme.titleMedium),
                          Text(
                            PosFormatters.currency(finalAmount, c.invoiceCurrency),
                            textDirection: TextDirection.ltr,
                            style: TextStyle(
                              fontSize: 21,
                              fontWeight: FontWeight.w700,
                              color: ctx.successColor,
                              fontFeatures: AppTokens.tabular,
                            ),
                          ),
                        ],
                      ),
                    ],
                  ),
                ),
                const SizedBox(height: 14),

                LiquidGlassButton(
                  label: 'إتمام البيع وإصدار الفاتورة',
                  icon: Icons.check_circle_outline_rounded,
                  variant: LiquidButtonVariant.success,
                  isLoading: busy,
                  height: 52,
                  onTap: () async {
                    setSheetState(() => busy = true);
                    final sale = await c.completeSale(customerName: nameCtrl.text, customerPhone: phoneCtrl.text);
                    if (ctx.mounted) Navigator.pop(ctx);
                    if (!mounted) return;
                    if (sale != null) {
                      HapticFeedback.mediumImpact();
                      _showReceiptModal(sale);
                    } else {
                      showGlassSnackBar(context, 'تعذر إتمام البيع — تحقق من الاتصال أو المخزون', isError: true);
                    }
                  },
                ),
              ],
            ),
          );
        },
      ),
    );
  }

  @override
  Widget build(BuildContext context) {
    final c = widget.controller;
    final available = c.products.where((p) {
      if (p.quantity <= 0) return false;
      if (_query.isEmpty) return true;
      return p.name.toLowerCase().contains(_query.toLowerCase()) ||
          (p.modelNumber?.toLowerCase().contains(_query.toLowerCase()) ?? false);
    }).toList();

    return SafeArea(
      bottom: false,
      child: Stack(
        children: [
          Column(
            children: [
              Padding(
                padding: const EdgeInsets.fromLTRB(16, 14, 16, 10),
                child: Column(
                  children: [
                    Row(
                      children: [
                        Expanded(
                          child: Column(
                            crossAxisAlignment: CrossAxisAlignment.start,
                            children: [
                              Text('نقطة البيع',
                                  maxLines: 1,
                                  overflow: TextOverflow.ellipsis,
                                  style: Theme.of(context).textTheme.headlineSmall),
                              Text('اختر الأصناف لإضافتها إلى الفاتورة',
                                  maxLines: 1,
                                  overflow: TextOverflow.ellipsis,
                                  style: Theme.of(context).textTheme.bodySmall),
                            ],
                          ),
                        ),
                        const SizedBox(width: 8),
                        LiquidGlassSegmented<String>(
                          items: const [('USD', 'USD'), ('SYP', 'SYP')],
                          selected: c.invoiceCurrency,
                          onChanged: c.setCurrency,
                        ),
                      ],
                    ),
                    const SizedBox(height: 12),
                    TextField(
                      onChanged: (v) => setState(() => _query = v.trim()),
                      decoration: InputDecoration(
                        hintText: 'ابحث لإضافة منتج إلى السلة...',
                        prefixIcon: Icon(Icons.search_rounded, color: context.mutedColor, size: 20),
                        suffixIcon: _query.isEmpty
                            ? null
                            : IconButton(
                                icon: const Icon(Icons.close_rounded, size: 18),
                                onPressed: () => setState(() => _query = ''),
                              ),
                      ),
                    ),
                  ],
                ),
              ),
              Expanded(
                child: available.isEmpty
                    ? const LiquidGlassEmptyState(
                        icon: Icons.shopping_bag_outlined,
                        title: 'لا توجد منتجات متاحة',
                        subtitle: 'جرّب البحث باسم آخر أو تحقق من توفر المخزون',
                      )
                    : ListView.builder(
                        padding: EdgeInsets.fromLTRB(16, 4, 16, c.cart.isNotEmpty ? 185 : 114),
                        physics: const BouncingScrollPhysics(),
                        itemCount: available.length,
                        itemBuilder: (_, i) {
                          final p = available[i];
                          final inCart = c.cart.where((l) => l.product.id == p.id).fold<int>(0, (s, l) => s + l.quantity);
                          final isAdded = inCart > 0;

                          return Padding(
                            padding: const EdgeInsets.only(bottom: 10),
                            child: PressBounce(
                              scaleDown: 0.985,
                              onTap: () {
                                HapticFeedback.lightImpact();
                                c.addToCart(p);
                              },
                              child: LiquidGlassSurface(
                                tier: GlassTier.regular,
                                borderRadius: AppTokens.rLg,
                                borderHighlight: isAdded ? context.accentColor.withValues(alpha: 0.55) : null,
                                padding: const EdgeInsets.all(14),
                                child: Row(
                                  children: [
                                    Expanded(
                                      child: Column(
                                        crossAxisAlignment: CrossAxisAlignment.start,
                                        children: [
                                          Text(
                                            p.name,
                                            maxLines: 1,
                                            overflow: TextOverflow.ellipsis,
                                            style: Theme.of(context).textTheme.titleMedium?.copyWith(fontSize: 13.8),
                                          ),
                                          const SizedBox(height: 3),
                                          Text(
                                            '${p.categoryName} • متوفر: ${p.quantity}',
                                            style: Theme.of(context).textTheme.bodySmall?.copyWith(fontFeatures: AppTokens.tabular),
                                          ),
                                        ],
                                      ),
                                    ),
                                    const SizedBox(width: 10),
                                    Column(
                                      crossAxisAlignment: CrossAxisAlignment.end,
                                      children: [
                                        Text(
                                          PosFormatters.currency(c.usdToDisplay(p.salePrice), c.invoiceCurrency),
                                          textDirection: TextDirection.ltr,
                                          style: TextStyle(
                                            fontSize: 14.2,
                                            fontWeight: FontWeight.w700,
                                            color: context.textColor,
                                            fontFeatures: AppTokens.tabular,
                                          ),
                                        ),
                                        const SizedBox(height: 5),
                                        LiquidGlassBadge(
                                          label: isAdded ? 'في السلة: $inCart' : 'إضافة',
                                          icon: isAdded ? Icons.check_rounded : Icons.add_rounded,
                                          color: isAdded ? context.successColor : context.accentColor,
                                        ),
                                      ],
                                    ),
                                  ],
                                ),
                              ),
                            ),
                          );
                        },
                      ),
              ),
            ],
          ),

          // Floating Liquid Glass Cart Capsule
          if (c.cart.isNotEmpty)
            Positioned(
              left: 16,
              right: 16,
              bottom: 92,
              child: FadeSlideIn(
                offsetY: 20,
                duration: AppTokens.standard,
                child: PressBounce(
                  onTap: _openCheckoutSheet,
                  child: LiquidGlassSurface(
                    tier: GlassTier.floating,
                    borderRadius: 22,
                    tintColor: context.accentColor,
                    borderHighlight: context.accentColor.withValues(alpha: 0.45),
                    padding: const EdgeInsets.symmetric(horizontal: 16, vertical: 13),
                    child: Row(
                      mainAxisAlignment: MainAxisAlignment.spaceBetween,
                      children: [
                        Row(
                          children: [
                            Container(
                              padding: const EdgeInsets.symmetric(horizontal: 9, vertical: 3),
                              decoration: BoxDecoration(
                                color: context.accentColor,
                                borderRadius: BorderRadius.circular(AppTokens.rPill),
                              ),
                              child: Text(
                                '${c.cartItemsCount}',
                                style: const TextStyle(
                                  color: Colors.white,
                                  fontSize: 12,
                                  fontWeight: FontWeight.w700,
                                  fontFeatures: AppTokens.tabular,
                                ),
                              ),
                            ),
                            const SizedBox(width: 10),
                            Text(
                              'مراجعة وإتمام البيع',
                              style: Theme.of(context).textTheme.titleMedium?.copyWith(color: context.accentColor),
                            ),
                          ],
                        ),
                        Text(
                          PosFormatters.currency(c.usdToDisplay(c.cartFinalUsd), c.invoiceCurrency),
                          textDirection: TextDirection.ltr,
                          style: TextStyle(
                            fontSize: 15.5,
                            fontWeight: FontWeight.w700,
                            color: context.textColor,
                            fontFeatures: AppTokens.tabular,
                          ),
                        ),
                      ],
                    ),
                  ),
                ),
              ),
            ),
        ],
      ),
    );
  }
}

class _QtyButton extends StatelessWidget {
  final IconData icon;
  final VoidCallback onTap;
  const _QtyButton({required this.icon, required this.onTap});

  @override
  Widget build(BuildContext context) {
    return PressBounce(
      onTap: onTap,
      child: Container(
        width: 28,
        height: 28,
        decoration: BoxDecoration(
          color: context.insetFill,
          borderRadius: BorderRadius.circular(8),
          border: Border.all(color: context.borderColor, width: 0.8),
        ),
        child: Icon(icon, size: 15, color: context.textColor),
      ),
    );
  }
}

class _SummaryRow extends StatelessWidget {
  final String label;
  final String value;
  final Color? valueColor;
  const _SummaryRow({required this.label, required this.value, this.valueColor});

  @override
  Widget build(BuildContext context) {
    return Row(
      mainAxisAlignment: MainAxisAlignment.spaceBetween,
      children: [
        Text(label, style: Theme.of(context).textTheme.bodyMedium),
        Text(
          value,
          textDirection: TextDirection.ltr,
          style: TextStyle(
            fontSize: 13.5,
            fontWeight: FontWeight.w700,
            color: valueColor ?? context.textColor,
            fontFeatures: AppTokens.tabular,
          ),
        ),
      ],
    );
  }
}
