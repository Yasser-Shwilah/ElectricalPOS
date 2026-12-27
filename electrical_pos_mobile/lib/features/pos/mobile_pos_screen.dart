import 'package:material_ui/material_ui.dart';
import 'package:flutter/services.dart';
import 'package:intl/intl.dart' hide TextDirection;
import '../../core/motion/motion_widgets.dart';
import '../../core/state/app_controller.dart';
import '../../core/theme/app_colors.dart';

class MobilePosScreen extends StatefulWidget {
  final AppController controller;
  const MobilePosScreen({super.key, required this.controller});

  @override
  State<MobilePosScreen> createState() => _MobilePosScreenState();
}

class _MobilePosScreenState extends State<MobilePosScreen> {
  String _query = '';

  String _fmt(double v, String currency) {
    if (currency == 'SYP') return '${NumberFormat('#,##0', 'en_US').format(v)} ل.س';
    return '\$${NumberFormat('#,##0.00', 'en_US').format(v)}';
  }

  void _openCheckoutSheet() {
    final c = widget.controller;
    final nameCtrl = TextEditingController();
    final phoneCtrl = TextEditingController();
    final discountCtrl = TextEditingController(text: c.discount > 0 ? '${c.discount}' : '');
    bool busy = false;

    showModalBottomSheet(
      context: context,
      isScrollControlled: true,
      backgroundColor: Colors.transparent,
      builder: (ctx) => StatefulBuilder(
        builder: (ctx, setSheetState) {
          final finalAmount = c.usdToDisplay(c.cartFinalUsd);
          return Padding(
            padding: EdgeInsets.only(bottom: MediaQuery.of(ctx).viewInsets.bottom),
            child: Container(
              constraints: BoxConstraints(maxHeight: MediaQuery.of(ctx).size.height * 0.85),
              padding: const EdgeInsets.fromLTRB(20, 14, 20, 22),
              decoration: BoxDecoration(
                color: ctx.surfaceColor,
                borderRadius: const BorderRadius.vertical(top: Radius.circular(28)),
                border: Border.all(color: ctx.borderColor),
              ),
              child: Column(
                mainAxisSize: MainAxisSize.min,
                crossAxisAlignment: CrossAxisAlignment.stretch,
                children: [
                  Center(
                    child: Container(
                      width: 40,
                      height: 4,
                      decoration: BoxDecoration(color: ctx.borderColor, borderRadius: BorderRadius.circular(99)),
                    ),
                  ),
                  const SizedBox(height: 14),
                  Row(
                    mainAxisAlignment: MainAxisAlignment.spaceBetween,
                    children: [
                      Text('سلة المبيعات (${c.cartItemsCount})',
                          style: TextStyle(fontSize: 18, fontWeight: FontWeight.w700, color: ctx.textColor)),
                      TextButton.icon(
                        onPressed: () {
                          c.clearCart();
                          Navigator.pop(ctx);
                        },
                        icon: const Icon(Icons.delete_outline_rounded, color: AppColors.roseLight, size: 18),
                        label: const Text('مسح', style: TextStyle(color: AppColors.roseLight)),
                      ),
                    ],
                  ),
                  const SizedBox(height: 8),
                  Flexible(
                    child: ListView.separated(
                      shrinkWrap: true,
                      itemCount: c.cart.length,
                      separatorBuilder: (_, _) => Divider(color: ctx.borderColor, height: 14),
                      itemBuilder: (_, i) {
                        final line = c.cart[i];
                        return Row(
                          children: [
                            Expanded(
                              child: Column(
                                crossAxisAlignment: CrossAxisAlignment.start,
                                children: [
                                  Text(line.product.name,
                                      maxLines: 1,
                                      overflow: TextOverflow.ellipsis,
                                      style: TextStyle(fontWeight: FontWeight.w700, fontSize: 13, color: ctx.textColor)),
                                  Text(
                                    _fmt(c.usdToDisplay(line.totalUsd), c.invoiceCurrency),
                                    textDirection: TextDirection.ltr,
                                    style: const TextStyle(color: AppColors.indigoLight, fontWeight: FontWeight.w700, fontSize: 12.5),
                                  ),
                                ],
                              ),
                            ),
                            _QtyBtn(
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
                              padding: const EdgeInsets.symmetric(horizontal: 10),
                              child: Text('${line.quantity}', style: TextStyle(fontWeight: FontWeight.w700, color: ctx.textColor)),
                            ),
                            _QtyBtn(
                              icon: Icons.add_rounded,
                              onTap: () {
                                c.updateCartQty(line, line.quantity + 1);
                                setSheetState(() {});
                              },
                            ),
                          ],
                        );
                      },
                    ),
                  ),
                  const SizedBox(height: 12),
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
                        width: 120,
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
                  const SizedBox(height: 14),
                  Container(
                    padding: const EdgeInsets.all(16),
                    decoration: BoxDecoration(
                      gradient: AppColors.heroGradient,
                      borderRadius: BorderRadius.circular(18),
                    ),
                    child: Row(
                      mainAxisAlignment: MainAxisAlignment.spaceBetween,
                      children: [
                        const Text('الصافي للدفع', style: TextStyle(color: Color(0xFFCBD5E1), fontWeight: FontWeight.w600)),
                        Text(
                          _fmt(finalAmount, c.invoiceCurrency),
                          textDirection: TextDirection.ltr,
                          style: const TextStyle(color: Color(0xFF6EE7B7), fontSize: 22, fontWeight: FontWeight.w700),
                        ),
                      ],
                    ),
                  ),
                  const SizedBox(height: 14),
                  PressBounce(
                    onTap: busy
                        ? null
                        : () async {
                            setSheetState(() => busy = true);
                            final sale = await c.completeSale(customerName: nameCtrl.text, customerPhone: phoneCtrl.text);
                            if (ctx.mounted) Navigator.pop(ctx);
                            if (!mounted) return;
                            if (sale != null) {
                              HapticFeedback.mediumImpact();
                              ScaffoldMessenger.of(context).showSnackBar(
                                SnackBar(
                                  backgroundColor: AppColors.emerald,
                                  content: Text('تم إصدار الفاتورة ${sale.invoiceNumber} بنجاح!'),
                                ),
                              );
                            } else {
                              ScaffoldMessenger.of(context).showSnackBar(
                                const SnackBar(
                                  backgroundColor: AppColors.crimson,
                                  content: Text('تعذر إتمام البيع — تحقق من الاتصال أو المخزون'),
                                ),
                              );
                            }
                          },
                    child: Container(
                      height: 52,
                      decoration: BoxDecoration(gradient: AppColors.emeraldGradient, borderRadius: BorderRadius.circular(16)),
                      child: Center(
                        child: busy
                            ? const SizedBox(width: 22, height: 22, child: CircularProgressIndicator(color: Colors.white, strokeWidth: 2.2))
                            : const Row(
                                mainAxisSize: MainAxisSize.min,
                                children: [
                                  Icon(Icons.check_circle_rounded, color: Colors.white, size: 20),
                                  SizedBox(width: 8),
                                  Text('إتمام البيع وإصدار الفاتورة',
                                      style: TextStyle(color: Colors.white, fontSize: 15, fontWeight: FontWeight.w700)),
                                ],
                              ),
                      ),
                    ),
                  ),
                ],
              ),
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
                      mainAxisAlignment: MainAxisAlignment.spaceBetween,
                      children: [
                        Text('نقطة البيع السريعة',
                            style: TextStyle(fontSize: 21, fontWeight: FontWeight.w700, color: context.textColor)),
                        // Dual Currency Segmented Pill
                        Container(
                          padding: const EdgeInsets.all(3),
                          decoration: BoxDecoration(
                            color: context.surfaceColor,
                            borderRadius: BorderRadius.circular(12),
                            border: Border.all(color: context.borderColor),
                          ),
                          child: Row(
                            children: ['USD', 'SYP'].map((cur) {
                              final active = c.invoiceCurrency == cur;
                              return PressBounce(
                                onTap: () => c.setCurrency(cur),
                                child: AnimatedContainer(
                                  duration: const Duration(milliseconds: 200),
                                  padding: const EdgeInsets.symmetric(horizontal: 12, vertical: 5),
                                  decoration: BoxDecoration(
                                    gradient: active ? AppColors.brandGradient : null,
                                    borderRadius: BorderRadius.circular(9),
                                  ),
                                  child: Text(
                                    cur,
                                    style: TextStyle(
                                      fontSize: 12,
                                      fontWeight: FontWeight.w700,
                                      color: active ? Colors.white : context.mutedColor,
                                    ),
                                  ),
                                ),
                              );
                            }).toList(),
                          ),
                        ),
                      ],
                    ),
                    const SizedBox(height: 10),
                    TextField(
                      onChanged: (v) => setState(() => _query = v.trim()),
                      decoration: const InputDecoration(
                        hintText: 'ابحث لإضافة منتج للسلة...',
                        prefixIcon: Icon(Icons.add_shopping_cart_rounded),
                      ),
                    ),
                  ],
                ),
              ),
              Expanded(
                child: ListView.builder(
                  padding: const EdgeInsets.fromLTRB(16, 4, 16, 185),
                  physics: const BouncingScrollPhysics(),
                  itemCount: available.length,
                  itemBuilder: (_, i) {
                    final p = available[i];
                    final inCart = c.cart.where((l) => l.product.id == p.id).fold<int>(0, (s, l) => s + l.quantity);
                    return Padding(
                      padding: const EdgeInsets.only(bottom: 10),
                      child: PressBounce(
                        scaleDown: 0.98,
                        onTap: () {
                          HapticFeedback.lightImpact();
                          c.addToCart(p);
                        },
                        child: Container(
                          padding: const EdgeInsets.all(14),
                          decoration: BoxDecoration(
                            color: context.surfaceColor,
                            borderRadius: BorderRadius.circular(18),
                            border: Border.all(color: inCart > 0 ? AppColors.emeraldLight : context.borderColor, width: inCart > 0 ? 1.5 : 1),
                          ),
                          child: Row(
                            children: [
                              Expanded(
                                child: Column(
                                  crossAxisAlignment: CrossAxisAlignment.start,
                                  children: [
                                    Text(p.name, style: TextStyle(fontSize: 13.5, fontWeight: FontWeight.w700, color: context.textColor)),
                                    const SizedBox(height: 3),
                                    Text('متوفر: ${p.quantity} • ${p.categoryName}',
                                        style: TextStyle(fontSize: 11.5, color: context.mutedColor)),
                                  ],
                                ),
                              ),
                              Column(
                                crossAxisAlignment: CrossAxisAlignment.end,
                                children: [
                                  Text(
                                    _fmt(c.usdToDisplay(p.salePrice), c.invoiceCurrency),
                                    textDirection: TextDirection.ltr,
                                    style: const TextStyle(fontSize: 14, fontWeight: FontWeight.w700, color: AppColors.indigoLight),
                                  ),
                                  const SizedBox(height: 4),
                                  Container(
                                    padding: const EdgeInsets.symmetric(horizontal: 10, vertical: 3),
                                    decoration: BoxDecoration(
                                      gradient: inCart > 0 ? AppColors.emeraldGradient : AppColors.brandGradient,
                                      borderRadius: BorderRadius.circular(99),
                                    ),
                                    child: Text(
                                      inCart > 0 ? 'في السلة: $inCart' : '+ إضافة',
                                      style: const TextStyle(color: Colors.white, fontSize: 11, fontWeight: FontWeight.w700),
                                    ),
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

          // Floating Cart Summary Bar
          if (c.cart.isNotEmpty)
            Positioned(
              left: 16,
              right: 16,
              bottom: 92,
              child: FadeSlideIn(
                offsetY: 24,
                duration: const Duration(milliseconds: 280),
                child: PressBounce(
                  onTap: _openCheckoutSheet,
                  child: Container(
                    padding: const EdgeInsets.symmetric(horizontal: 18, vertical: 14),
                    decoration: BoxDecoration(
                      gradient: AppColors.emeraldGradient,
                      borderRadius: BorderRadius.circular(20),
                      boxShadow: [
                        BoxShadow(
                          color: AppColors.emerald.withValues(alpha: 0.42),
                          blurRadius: 20,
                          offset: const Offset(0, 8),
                        ),
                      ],
                    ),
                    child: Row(
                      mainAxisAlignment: MainAxisAlignment.spaceBetween,
                      children: [
                        Row(
                          children: [
                            Container(
                              padding: const EdgeInsets.symmetric(horizontal: 9, vertical: 3),
                              decoration: BoxDecoration(
                                color: Colors.white.withValues(alpha: 0.22),
                                borderRadius: BorderRadius.circular(99),
                              ),
                              child: Text('${c.cartItemsCount}',
                                  style: const TextStyle(color: Colors.white, fontWeight: FontWeight.w700)),
                            ),
                            const SizedBox(width: 10),
                            const Text('عرض السلة وإتمام البيع',
                                style: TextStyle(color: Colors.white, fontWeight: FontWeight.w700, fontSize: 14)),
                          ],
                        ),
                        Text(
                          _fmt(c.usdToDisplay(c.cartFinalUsd), c.invoiceCurrency),
                          textDirection: TextDirection.ltr,
                          style: const TextStyle(color: Colors.white, fontWeight: FontWeight.w700, fontSize: 15),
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

class _QtyBtn extends StatelessWidget {
  final IconData icon;
  final VoidCallback onTap;
  const _QtyBtn({required this.icon, required this.onTap});

  @override
  Widget build(BuildContext context) {
    return PressBounce(
      onTap: onTap,
      child: Container(
        width: 32,
        height: 32,
        decoration: BoxDecoration(
          color: context.surfaceAltColor,
          borderRadius: BorderRadius.circular(9),
          border: Border.all(color: context.borderColor),
        ),
        child: Icon(icon, size: 17, color: context.textColor),
      ),
    );
  }
}
