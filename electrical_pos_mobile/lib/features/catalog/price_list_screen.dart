import 'package:material_ui/material_ui.dart';
import 'package:intl/intl.dart' hide TextDirection;
import '../../core/models/pos_models.dart';
import '../../core/motion/motion_widgets.dart';
import '../../core/state/app_controller.dart';
import '../../core/theme/app_colors.dart';

class PriceListScreen extends StatefulWidget {
  final AppController controller;
  const PriceListScreen({super.key, required this.controller});

  @override
  State<PriceListScreen> createState() => _PriceListScreenState();
}

class _PriceListScreenState extends State<PriceListScreen> {
  String _query = '';
  int _selectedCatId = 0;

  String _syp(double v) => NumberFormat('#,##0', 'en_US').format(v);

  void _openStockAdjust(ProductModel product) {
    final qtyCtrl = TextEditingController(text: '${product.quantity}');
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
              Text('تعديل الكمية / جرد سريع', style: TextStyle(fontSize: 17, fontWeight: FontWeight.w700, color: ctx.textColor)),
              const SizedBox(height: 4),
              Text(product.name, style: TextStyle(fontSize: 13, color: ctx.mutedColor)),
              const SizedBox(height: 16),
              TextField(
                controller: qtyCtrl,
                keyboardType: TextInputType.number,
                textDirection: TextDirection.ltr,
                decoration: const InputDecoration(labelText: 'الكمية الفعلية الجديدة', prefixIcon: Icon(Icons.inventory_2_outlined)),
              ),
              const SizedBox(height: 16),
              PressBounce(
                onTap: () async {
                  final newQty = int.tryParse(qtyCtrl.text.trim());
                  if (newQty == null || newQty < 0) return;
                  final ok = await widget.controller.adjustProductStock(product, newQty);
                  if (ctx.mounted) {
                    Navigator.pop(ctx);
                    ScaffoldMessenger.of(ctx).showSnackBar(
                      SnackBar(
                        content: Text(ok ? 'تم تحديث المخزون بنجاح' : 'تعذر تحديث المخزون'),
                        backgroundColor: ok ? AppColors.emerald : AppColors.crimson,
                      ),
                    );
                  }
                },
                child: Container(
                  height: 48,
                  decoration: BoxDecoration(gradient: AppColors.emeraldGradient, borderRadius: BorderRadius.circular(14)),
                  child: const Center(
                    child: Text('حفظ الجرد', style: TextStyle(color: Colors.white, fontWeight: FontWeight.w700, fontSize: 15)),
                  ),
                ),
              ),
            ],
          ),
        ),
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
          Padding(
            padding: const EdgeInsets.fromLTRB(16, 14, 16, 10),
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Text('لائحة الأسعار والمخزون',
                    style: TextStyle(fontSize: 21, fontWeight: FontWeight.w700, color: context.textColor)),
                const SizedBox(height: 10),
                TextField(
                  onChanged: (v) => setState(() => _query = v.trim()),
                  decoration: InputDecoration(
                    hintText: 'ابحث بالاسم أو رقم الموديل...',
                    prefixIcon: const Icon(Icons.search_rounded),
                    suffixIcon: _query.isEmpty
                        ? null
                        : IconButton(icon: const Icon(Icons.close_rounded), onPressed: () => setState(() => _query = '')),
                  ),
                ),
                const SizedBox(height: 10),
                SizedBox(
                  height: 36,
                  child: ListView(
                    scrollDirection: Axis.horizontal,
                    physics: const BouncingScrollPhysics(),
                    children: [
                      _CategoryChip(
                        label: 'الكل (${c.products.length})',
                        selected: _selectedCatId == 0,
                        onTap: () => setState(() => _selectedCatId = 0),
                      ),
                      ...c.categories.map((cat) => _CategoryChip(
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
          Expanded(
            child: filtered.isEmpty
                ? Center(child: Text('لا توجد منتجات مطابقة', style: TextStyle(color: context.mutedColor)))
                : ListView.builder(
                    padding: const EdgeInsets.fromLTRB(16, 4, 16, 110),
                    physics: const BouncingScrollPhysics(),
                    itemCount: filtered.length,
                    itemBuilder: (_, i) {
                      final p = filtered[i];
                      final stockColor = p.quantity <= 0
                          ? AppColors.roseLight
                          : p.quantity <= 5
                              ? AppColors.amberLight
                              : AppColors.emeraldLight;
                      return Padding(
                        padding: const EdgeInsets.only(bottom: 10),
                        child: PressBounce(
                          scaleDown: 0.985,
                          onTap: c.currentUser?.isAdmin == true ? () => _openStockAdjust(p) : null,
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
                                  width: 46,
                                  height: 46,
                                  decoration: BoxDecoration(
                                    color: AppColors.indigoLight.withValues(alpha: 0.12),
                                    borderRadius: BorderRadius.circular(14),
                                  ),
                                  child: const Icon(Icons.electrical_services_rounded, color: AppColors.indigoLight),
                                ),
                                const SizedBox(width: 12),
                                Expanded(
                                  child: Column(
                                    crossAxisAlignment: CrossAxisAlignment.start,
                                    children: [
                                      Text(p.name,
                                          maxLines: 1,
                                          overflow: TextOverflow.ellipsis,
                                          style: TextStyle(fontSize: 13.5, fontWeight: FontWeight.w700, color: context.textColor)),
                                      const SizedBox(height: 3),
                                      Row(
                                        children: [
                                          Text(p.categoryName, style: TextStyle(fontSize: 11, color: context.mutedColor)),
                                          if (p.modelNumber != null && p.modelNumber!.isNotEmpty) ...[
                                            Text(' • ', style: TextStyle(color: context.mutedColor)),
                                            Text(p.modelNumber!,
                                                textDirection: TextDirection.ltr,
                                                style: TextStyle(fontSize: 11, color: context.mutedColor)),
                                          ],
                                        ],
                                      ),
                                      const SizedBox(height: 5),
                                      Container(
                                        padding: const EdgeInsets.symmetric(horizontal: 8, vertical: 2),
                                        decoration: BoxDecoration(
                                          color: stockColor.withValues(alpha: 0.14),
                                          borderRadius: BorderRadius.circular(99),
                                        ),
                                        child: Text(
                                          p.quantity <= 0 ? 'نفد المخزون' : 'متوفر: ${p.quantity}',
                                          style: TextStyle(fontSize: 10.5, fontWeight: FontWeight.w700, color: stockColor),
                                        ),
                                      ),
                                    ],
                                  ),
                                ),
                                const SizedBox(width: 8),
                                Column(
                                  crossAxisAlignment: CrossAxisAlignment.end,
                                  children: [
                                    Text(
                                      '\$${p.salePrice.toStringAsFixed(2)}',
                                      textDirection: TextDirection.ltr,
                                      style: const TextStyle(fontSize: 16, fontWeight: FontWeight.w700, color: AppColors.indigoLight),
                                    ),
                                    Text(
                                      '${_syp(p.salePrice * c.exchangeRate)} ل.س',
                                      textDirection: TextDirection.ltr,
                                      style: TextStyle(fontSize: 11, color: context.mutedColor, fontWeight: FontWeight.w600),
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
    );
  }
}

class _CategoryChip extends StatelessWidget {
  final String label;
  final bool selected;
  final VoidCallback onTap;
  const _CategoryChip({required this.label, required this.selected, required this.onTap});

  @override
  Widget build(BuildContext context) {
    return Padding(
      padding: const EdgeInsets.only(left: 8),
      child: PressBounce(
        onTap: onTap,
        child: AnimatedContainer(
          duration: const Duration(milliseconds: 200),
          padding: const EdgeInsets.symmetric(horizontal: 14, vertical: 6),
          decoration: BoxDecoration(
            gradient: selected ? AppColors.brandGradient : null,
            color: selected ? null : context.surfaceColor,
            borderRadius: BorderRadius.circular(99),
            border: selected ? null : Border.all(color: context.borderColor),
          ),
          child: Text(
            label,
            style: TextStyle(
              fontSize: 12,
              fontWeight: FontWeight.w700,
              color: selected ? Colors.white : context.mutedColor,
            ),
          ),
        ),
      ),
    );
  }
}
