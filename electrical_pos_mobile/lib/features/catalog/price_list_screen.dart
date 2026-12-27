import 'package:material_ui/material_ui.dart';
import '../../core/models/pos_models.dart';
import '../../core/motion/motion_widgets.dart';
import '../../core/state/app_controller.dart';
import '../../core/theme/app_colors.dart';
import '../../core/theme/app_tokens.dart';
import '../../core/utils/formatters.dart';
import '../../core/widgets/liquid_glass.dart';

class PriceListScreen extends StatefulWidget {
  final AppController controller;
  const PriceListScreen({super.key, required this.controller});

  @override
  State<PriceListScreen> createState() => _PriceListScreenState();
}

class _PriceListScreenState extends State<PriceListScreen> {
  String _query = '';
  int _selectedCatId = 0;

  IconData _categoryIcon(String name) {
    if (name.contains('براد')) return Icons.kitchen_outlined;
    if (name.contains('غسال')) return Icons.local_laundry_service_outlined;
    if (name.contains('شاش')) return Icons.tv_outlined;
    if (name.contains('مكيف')) return Icons.ac_unit_rounded;
    if (name.contains('مطبخ')) return Icons.blender_outlined;
    return Icons.electrical_services_outlined;
  }

  void _openStockAdjust(ProductModel product) {
    final qtyCtrl = TextEditingController(text: '${product.quantity}');
    bool saving = false;

    showLiquidGlassSheet(
      context: context,
      builder: (ctx) => StatefulBuilder(
        builder: (ctx, setSheetState) {
          void step(int delta) {
            final current = int.tryParse(qtyCtrl.text.trim()) ?? product.quantity;
            final next = (current + delta).clamp(0, 999999);
            qtyCtrl.text = '$next';
            setSheetState(() {});
          }

          return Column(
            mainAxisSize: MainAxisSize.min,
            crossAxisAlignment: CrossAxisAlignment.stretch,
            children: [
              Row(
                children: [
                  Container(
                    width: 44,
                    height: 44,
                    decoration: BoxDecoration(
                      color: ctx.accentColor.withValues(alpha: 0.11),
                      borderRadius: BorderRadius.circular(13),
                    ),
                    child: Icon(_categoryIcon(product.categoryName), color: ctx.accentColor, size: 22),
                  ),
                  const SizedBox(width: 12),
                  Expanded(
                    child: Column(
                      crossAxisAlignment: CrossAxisAlignment.start,
                      children: [
                        Text('جرد وتعديل الكمية', style: Theme.of(ctx).textTheme.titleLarge),
                        Text(product.name,
                            maxLines: 1,
                            overflow: TextOverflow.ellipsis,
                            style: Theme.of(ctx).textTheme.bodySmall),
                      ],
                    ),
                  ),
                ],
              ),
              const SizedBox(height: 18),
              LiquidGlassSurface(
                tier: GlassTier.inset,
                borderRadius: AppTokens.rMd,
                padding: const EdgeInsets.symmetric(horizontal: 14, vertical: 10),
                child: Row(
                  mainAxisAlignment: MainAxisAlignment.spaceBetween,
                  children: [
                    Text('الكمية المسجّلة حالياً', style: Theme.of(ctx).textTheme.bodyMedium),
                    Text(
                      PosFormatters.intCount(product.quantity),
                      style: Theme.of(ctx).textTheme.titleMedium?.copyWith(fontFeatures: AppTokens.tabular),
                    ),
                  ],
                ),
              ),
              const SizedBox(height: 14),
              Row(
                children: [
                  LiquidGlassIconButton(icon: Icons.remove_rounded, size: 48, onTap: () => step(-1)),
                  const SizedBox(width: 10),
                  Expanded(
                    child: TextField(
                      controller: qtyCtrl,
                      keyboardType: TextInputType.number,
                      textAlign: TextAlign.center,
                      textDirection: TextDirection.ltr,
                      style: Theme.of(ctx).textTheme.headlineSmall?.copyWith(fontFeatures: AppTokens.tabular),
                      decoration: const InputDecoration(labelText: 'الكمية الفعلية الجديدة'),
                    ),
                  ),
                  const SizedBox(width: 10),
                  LiquidGlassIconButton(icon: Icons.add_rounded, size: 48, onTap: () => step(1)),
                ],
              ),
              const SizedBox(height: 18),
              LiquidGlassButton(
                label: 'حفظ الجرد',
                icon: Icons.check_rounded,
                variant: LiquidButtonVariant.success,
                isLoading: saving,
                onTap: () async {
                  final newQty = int.tryParse(qtyCtrl.text.trim());
                  if (newQty == null || newQty < 0) return;
                  setSheetState(() => saving = true);
                  final ok = await widget.controller.adjustProductStock(product, newQty);
                  if (ctx.mounted) Navigator.pop(ctx);
                  if (!mounted) return;
                  showGlassSnackBar(
                    context,
                    ok ? 'تم تحديث كمية ${product.name}' : 'تعذر تحديث المخزون',
                    isError: !ok,
                  );
                },
              ),
            ],
          );
        },
      ),
    );
  }

  @override
  Widget build(BuildContext context) {
    final c = widget.controller;
    final filtered = c.products.where((p) {
      if (_selectedCatId > 0 && p.categoryId != _selectedCatId) return false;
      if (_query.isEmpty) return true;
      final q = _query.toLowerCase();
      return p.name.toLowerCase().contains(q) || (p.modelNumber?.toLowerCase().contains(q) ?? false);
    }).toList();

    return SafeArea(
      bottom: false,
      child: Column(
        children: [
          // Header + Translucent Search + Filter Pills
          Padding(
            padding: const EdgeInsets.fromLTRB(16, 14, 16, 10),
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Row(
                  children: [
                    Expanded(
                      child: Column(
                        crossAxisAlignment: CrossAxisAlignment.start,
                        children: [
                          Text('لائحة الأسعار والمخزون',
                              maxLines: 1,
                              overflow: TextOverflow.ellipsis,
                              style: Theme.of(context).textTheme.headlineSmall),
                          Text(
                            '${PosFormatters.intCount(filtered.length)} منتج • 1\$ = ${PosFormatters.syp(c.exchangeRate)}',
                            maxLines: 1,
                            overflow: TextOverflow.ellipsis,
                            style: Theme.of(context).textTheme.bodySmall?.copyWith(fontFeatures: AppTokens.tabular),
                          ),
                        ],
                      ),
                    ),
                    if (c.currentUser?.isAdmin == true) ...[
                      const SizedBox(width: 8),
                      LiquidGlassBadge(
                        label: 'اضغط للجرد',
                        color: context.accentColor,
                        icon: Icons.edit_outlined,
                      ),
                    ],
                  ],
                ),
                const SizedBox(height: 12),
                TextField(
                  onChanged: (v) => setState(() => _query = v.trim()),
                  decoration: InputDecoration(
                    hintText: 'ابحث بالاسم أو رقم الموديل...',
                    prefixIcon: Icon(Icons.search_rounded, color: context.mutedColor, size: 20),
                    suffixIcon: _query.isEmpty
                        ? null
                        : IconButton(
                            icon: const Icon(Icons.close_rounded, size: 18),
                            onPressed: () => setState(() => _query = ''),
                          ),
                  ),
                ),
                const SizedBox(height: 10),
                SizedBox(
                  height: 36,
                  child: ListView(
                    scrollDirection: Axis.horizontal,
                    physics: const BouncingScrollPhysics(),
                    children: [
                      _FilterPill(
                        label: 'الكل (${c.products.length})',
                        selected: _selectedCatId == 0,
                        onTap: () => setState(() => _selectedCatId = 0),
                      ),
                      ...c.categories.map((cat) => _FilterPill(
                            label: cat.name,
                            selected: _selectedCatId == cat.id,
                            onTap: () => setState(() => _selectedCatId = cat.id),
                          )),
                    ],
                  ),
                ),
              ],
            ),
          ),

          // Product List
          Expanded(
            child: RefreshIndicator(
              onRefresh: c.refreshAll,
              color: context.accentColor,
              child: filtered.isEmpty
                  ? ListView(
                      physics: const AlwaysScrollableScrollPhysics(parent: BouncingScrollPhysics()),
                      children: const [
                        SizedBox(height: 60),
                        LiquidGlassEmptyState(
                          icon: Icons.search_off_rounded,
                          title: 'لا توجد منتجات مطابقة',
                          subtitle: 'جرّب تعديل كلمة البحث أو اختيار تصنيف آخر',
                        ),
                      ],
                    )
                  : ListView.builder(
                      padding: const EdgeInsets.fromLTRB(16, 4, 16, 114),
                      physics: const AlwaysScrollableScrollPhysics(parent: BouncingScrollPhysics()),
                      itemCount: filtered.length,
                      itemBuilder: (_, i) {
                        final p = filtered[i];
                        final stockColor = p.quantity <= 0
                            ? context.dangerColor
                            : p.quantity <= 5
                                ? context.warningColor
                                : context.successColor;
                        final stockLabel = p.quantity <= 0
                            ? 'نفد'
                            : p.quantity <= 5
                                ? 'منخفض (${p.quantity})'
                                : 'متوفر (${p.quantity})';

                        return Padding(
                          padding: const EdgeInsets.only(bottom: 10),
                          child: PressBounce(
                            scaleDown: 0.985,
                            onTap: c.currentUser?.isAdmin == true ? () => _openStockAdjust(p) : null,
                            child: LiquidGlassSurface(
                              tier: GlassTier.regular,
                              borderRadius: AppTokens.rLg,
                              padding: const EdgeInsets.all(14),
                              child: Row(
                                children: [
                                  Container(
                                    width: 44,
                                    height: 44,
                                    decoration: BoxDecoration(
                                      color: context.accentColor.withValues(alpha: context.isDark ? 0.14 : 0.08),
                                      borderRadius: BorderRadius.circular(13),
                                    ),
                                    child: Icon(_categoryIcon(p.categoryName), color: context.accentColor, size: 21),
                                  ),
                                  const SizedBox(width: 12),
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
                                        const SizedBox(height: 2),
                                        Text(
                                          p.modelNumber != null && p.modelNumber!.isNotEmpty
                                              ? '${p.categoryName} • ${p.modelNumber!}'
                                              : p.categoryName,
                                          maxLines: 1,
                                          overflow: TextOverflow.ellipsis,
                                          style: Theme.of(context).textTheme.bodySmall?.copyWith(
                                                fontFeatures: AppTokens.tabular,
                                              ),
                                        ),
                                        const SizedBox(height: 6),
                                        LiquidGlassBadge(label: stockLabel, color: stockColor),
                                      ],
                                    ),
                                  ),
                                  const SizedBox(width: 10),
                                  Column(
                                    crossAxisAlignment: CrossAxisAlignment.end,
                                    children: [
                                      Text(
                                        PosFormatters.usd(p.salePrice),
                                        textDirection: TextDirection.ltr,
                                        style: TextStyle(
                                          fontSize: 15.5,
                                          fontWeight: FontWeight.w700,
                                          color: context.accentColor,
                                          fontFeatures: AppTokens.tabular,
                                        ),
                                      ),
                                      const SizedBox(height: 2),
                                      Text(
                                        PosFormatters.syp(p.salePrice * c.exchangeRate),
                                        textDirection: TextDirection.ltr,
                                        style: Theme.of(context).textTheme.bodySmall?.copyWith(
                                              fontFeatures: AppTokens.tabular,
                                              fontWeight: FontWeight.w600,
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
          ),
        ],
      ),
    );
  }
}

class _FilterPill extends StatelessWidget {
  final String label;
  final bool selected;
  final VoidCallback onTap;
  const _FilterPill({required this.label, required this.selected, required this.onTap});

  @override
  Widget build(BuildContext context) {
    final dark = context.isDark;
    return Padding(
      padding: const EdgeInsets.only(left: 8),
      child: PressBounce(
        onTap: onTap,
        child: AnimatedContainer(
          duration: AppTokens.standard,
          curve: AppTokens.easeOut,
          padding: const EdgeInsets.symmetric(horizontal: 14, vertical: 6),
          decoration: BoxDecoration(
            color: selected
                ? context.accentColor
                : (dark ? const Color(0x1CFFFFFF) : const Color(0xB8FFFFFF)),
            borderRadius: BorderRadius.circular(AppTokens.rPill),
            border: Border.all(
              color: selected
                  ? Colors.transparent
                  : (dark ? const Color(0x22FFFFFF) : const Color(0x140F172A)),
              width: 0.9,
            ),
          ),
          child: Center(
            child: Text(
              label,
              style: TextStyle(
                fontSize: 12,
                fontWeight: FontWeight.w700,
                color: selected ? Colors.white : context.secondaryTextColor,
              ),
            ),
          ),
        ),
      ),
    );
  }
}
