class UserModel {
  final int id;
  final String username;
  final String fullName;
  final String role;

  const UserModel({
    required this.id,
    required this.username,
    required this.fullName,
    required this.role,
  });

  bool get isAdmin => role.toLowerCase() == 'admin';
  String get roleLabel => isAdmin ? 'مدير النظام' : 'محاسب';
  String get initial => fullName.trim().isEmpty ? 'م' : fullName.trim()[0].toUpperCase();

  factory UserModel.fromJson(Map<String, dynamic> j) => UserModel(
        id: (j['id'] as num?)?.toInt() ?? 0,
        username: (j['username'] ?? '').toString(),
        fullName: (j['fullName'] ?? j['username'] ?? '').toString(),
        role: (j['role'] ?? 'Accountant').toString(),
      );
}

class CategoryModel {
  final int id;
  final String name;
  final int productCount;

  const CategoryModel({required this.id, required this.name, required this.productCount});

  factory CategoryModel.fromJson(Map<String, dynamic> j) => CategoryModel(
        id: (j['id'] as num?)?.toInt() ?? 0,
        name: (j['name'] ?? '').toString(),
        productCount: (j['productCount'] as num?)?.toInt() ?? 0,
      );
}

class ProductModel {
  final int id;
  final String name;
  final int categoryId;
  final String categoryName;
  final double purchasePrice;
  final double salePrice;
  final String? modelNumber;
  int quantity;

  ProductModel({
    required this.id,
    required this.name,
    required this.categoryId,
    required this.categoryName,
    required this.purchasePrice,
    required this.salePrice,
    this.modelNumber,
    required this.quantity,
  });

  double get unitProfit => salePrice - purchasePrice;

  factory ProductModel.fromJson(Map<String, dynamic> j) => ProductModel(
        id: (j['id'] as num?)?.toInt() ?? 0,
        name: (j['name'] ?? '').toString(),
        categoryId: (j['categoryId'] as num?)?.toInt() ?? 0,
        categoryName: (j['categoryName'] ?? 'عام').toString(),
        purchasePrice: (j['purchasePrice'] as num?)?.toDouble() ?? 0,
        salePrice: (j['salePrice'] as num?)?.toDouble() ?? 0,
        modelNumber: j['modelNumber']?.toString(),
        quantity: (j['quantity'] as num?)?.toInt() ?? 0,
      );
}

class CartLine {
  final ProductModel product;
  int quantity;
  double unitPriceUsd;

  CartLine({required this.product, this.quantity = 1, double? unitPriceUsd})
      : unitPriceUsd = unitPriceUsd ?? product.salePrice;

  double get totalUsd => unitPriceUsd * quantity;
}

class SaleRecord {
  final int id;
  final String invoiceNumber;
  final DateTime date;
  final double totalAmount;
  final double discount;
  final double profit;
  final String currency;
  final String? customerName;
  final int itemsCount;

  const SaleRecord({
    required this.id,
    required this.invoiceNumber,
    required this.date,
    required this.totalAmount,
    required this.discount,
    required this.profit,
    required this.currency,
    this.customerName,
    required this.itemsCount,
  });

  factory SaleRecord.fromJson(Map<String, dynamic> j) => SaleRecord(
        id: (j['id'] as num?)?.toInt() ?? 0,
        invoiceNumber: (j['invoiceNumber'] ?? '').toString(),
        date: DateTime.tryParse((j['date'] ?? '').toString()) ?? DateTime.now(),
        totalAmount: (j['totalAmount'] as num?)?.toDouble() ?? 0,
        discount: (j['discount'] as num?)?.toDouble() ?? 0,
        profit: (j['profit'] as num?)?.toDouble() ?? 0,
        currency: (j['invoiceCurrency'] ?? 'USD').toString(),
        customerName: j['customerName']?.toString(),
        itemsCount: (j['itemsCount'] as num?)?.toInt() ?? 0,
      );
}

class PartnerModel {
  final int id;
  final String name;
  final String contactInfo;
  final double totalDebt;

  const PartnerModel({
    required this.id,
    required this.name,
    required this.contactInfo,
    required this.totalDebt,
  });

  factory PartnerModel.fromJson(Map<String, dynamic> j) => PartnerModel(
        id: (j['id'] as num?)?.toInt() ?? 0,
        name: (j['name'] ?? '').toString(),
        contactInfo: (j['contactInfo'] ?? '').toString(),
        totalDebt: (j['totalDebt'] as num?)?.toDouble() ?? 0,
      );
}

class ChartPoint {
  final String label;
  final double sales;
  final double profit;

  const ChartPoint({required this.label, required this.sales, required this.profit});
}

class NameValuePoint {
  final String name;
  final double value;

  const NameValuePoint({required this.name, required this.value});
}

class DashboardData {
  final int selectedYear;
  final double todaySales;
  final double todayProfit;
  final int todaySalesCount;
  final double weekSales;
  final double weekProfit;
  final double monthSales;
  final double monthProfit;
  final double monthExpenses;
  final int totalProducts;
  final int totalCustomers;
  final int lowStockCount;
  final int outOfStockCount;
  final double activeExchangeRate;
  final List<ChartPoint> last7Days;
  final List<ChartPoint> monthlySales;
  final List<NameValuePoint> categorySales;

  const DashboardData({
    required this.selectedYear,
    required this.todaySales,
    required this.todayProfit,
    required this.todaySalesCount,
    required this.weekSales,
    required this.weekProfit,
    required this.monthSales,
    required this.monthProfit,
    required this.monthExpenses,
    required this.totalProducts,
    required this.totalCustomers,
    required this.lowStockCount,
    required this.outOfStockCount,
    required this.activeExchangeRate,
    required this.last7Days,
    required this.monthlySales,
    required this.categorySales,
  });

  double get todayMargin => todaySales <= 0 ? 0 : (todayProfit / todaySales) * 100;
  double get monthMargin => monthSales <= 0 ? 0 : (monthProfit / monthSales) * 100;

  factory DashboardData.fromJson(Map<String, dynamic> j) {
    final s = (j['summary'] as Map<String, dynamic>?) ?? {};
    final days = (j['last7DaysSales'] as List<dynamic>? ?? [])
        .map((e) => ChartPoint(
              label: (e['dayName'] ?? '').toString(),
              sales: (e['sales'] as num?)?.toDouble() ?? 0,
              profit: (e['profit'] as num?)?.toDouble() ?? 0,
            ))
        .toList();
    final months = (j['monthlySales'] as List<dynamic>? ?? [])
        .map((e) => ChartPoint(
              label: (e['monthName'] ?? '').toString(),
              sales: (e['sales'] as num?)?.toDouble() ?? 0,
              profit: (e['profit'] as num?)?.toDouble() ?? 0,
            ))
        .toList();
    final cats = (j['categorySales'] as List<dynamic>? ?? [])
        .map((e) => NameValuePoint(
              name: (e['name'] ?? '').toString(),
              value: (e['value'] as num?)?.toDouble() ?? 0,
            ))
        .toList();

    return DashboardData(
      selectedYear: (j['selectedYear'] as num?)?.toInt() ?? DateTime.now().year,
      todaySales: (s['todaySales'] as num?)?.toDouble() ?? 0,
      todayProfit: (s['todayProfit'] as num?)?.toDouble() ?? 0,
      todaySalesCount: (s['todaySalesCount'] as num?)?.toInt() ?? 0,
      weekSales: (s['weekSales'] as num?)?.toDouble() ?? 0,
      weekProfit: (s['weekProfit'] as num?)?.toDouble() ?? 0,
      monthSales: (s['monthSales'] as num?)?.toDouble() ?? 0,
      monthProfit: (s['monthProfit'] as num?)?.toDouble() ?? 0,
      monthExpenses: (s['monthExpenses'] as num?)?.toDouble() ?? 0,
      totalProducts: (s['totalProducts'] as num?)?.toInt() ?? 0,
      totalCustomers: (s['totalCustomers'] as num?)?.toInt() ?? 0,
      lowStockCount: (s['lowStockCount'] as num?)?.toInt() ?? 0,
      outOfStockCount: (s['outOfStockCount'] as num?)?.toInt() ?? 0,
      activeExchangeRate: (s['activeExchangeRate'] as num?)?.toDouble() ?? 0,
      last7Days: days,
      monthlySales: months,
      categorySales: cats,
    );
  }
}
