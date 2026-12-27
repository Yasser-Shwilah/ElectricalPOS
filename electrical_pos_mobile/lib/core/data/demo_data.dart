import '../models/pos_models.dart';

/// Rich realistic Arabic dataset for instant zero-config Demo Mode preview on Android.
abstract final class DemoData {
  static const double exchangeRate = 11500;

  static const demoAdmin = UserModel(
    id: 1,
    username: 'admin',
    fullName: 'نبيل الحساني',
    role: 'Admin',
  );

  static final categories = <CategoryModel>[
    const CategoryModel(id: 1, name: 'برادات', productCount: 3),
    const CategoryModel(id: 2, name: 'غسالات', productCount: 3),
    const CategoryModel(id: 3, name: 'شاشات', productCount: 2),
    const CategoryModel(id: 4, name: 'مكيفات', productCount: 2),
    const CategoryModel(id: 5, name: 'أجهزة مطبخ', productCount: 3),
  ];

  static List<ProductModel> createProducts() => [
        ProductModel(id: 101, name: 'براد سامسونج إنفرتر 18 قدم', categoryId: 1, categoryName: 'برادات', purchasePrice: 520, salePrice: 640, modelNumber: 'SM-RB38', quantity: 9),
        ProductModel(id: 102, name: 'براد LG ديجيتال 21 قدم', categoryId: 1, categoryName: 'برادات', purchasePrice: 690, salePrice: 830, modelNumber: 'LG-GN602', quantity: 4),
        ProductModel(id: 103, name: 'براد هاير نوفروست 14 قدم', categoryId: 1, categoryName: 'برادات', purchasePrice: 360, salePrice: 445, modelNumber: 'HR-320', quantity: 14),
        ProductModel(id: 104, name: 'غسالة LG أوتوماتيك 9 كيلو', categoryId: 2, categoryName: 'غسالات', purchasePrice: 410, salePrice: 510, modelNumber: 'LG-F4V5', quantity: 7),
        ProductModel(id: 105, name: 'غسالة سامسونج إيكوبابل 8 كيلو', categoryId: 2, categoryName: 'غسالات', purchasePrice: 375, salePrice: 465, modelNumber: 'SM-WW80', quantity: 3),
        ProductModel(id: 106, name: 'غسالة بيكو نصف أوتوماتيك 10 كيلو', categoryId: 2, categoryName: 'غسالات', purchasePrice: 175, salePrice: 230, modelNumber: 'BK-TT10', quantity: 16),
        ProductModel(id: 107, name: 'شاشة سامسونج سمارت 55 بوصة 4K', categoryId: 3, categoryName: 'شاشات', purchasePrice: 390, salePrice: 485, modelNumber: 'SM-DU7000', quantity: 6),
        ProductModel(id: 108, name: 'شاشة TCL QLED 50 بوصة', categoryId: 3, categoryName: 'شاشات', purchasePrice: 295, salePrice: 370, modelNumber: 'TCL-C645', quantity: 0),
        ProductModel(id: 109, name: 'مكيف جري إنفرتر 1.5 طن', categoryId: 4, categoryName: 'مكيفات', purchasePrice: 455, salePrice: 560, modelNumber: 'GR-18INV', quantity: 11),
        ProductModel(id: 110, name: 'مكيف ميديا سبليت 2 طن', categoryId: 4, categoryName: 'مكيفات', purchasePrice: 540, salePrice: 660, modelNumber: 'MD-24PRO', quantity: 2),
        ProductModel(id: 111, name: 'خلاط براون مالتي كويك 9', categoryId: 5, categoryName: 'أجهزة مطبخ', purchasePrice: 62, salePrice: 88, modelNumber: 'BR-MQ9', quantity: 24),
        ProductModel(id: 112, name: 'ميكروويف سامسونج 28 لتر', categoryId: 5, categoryName: 'أجهزة مطبخ', purchasePrice: 98, salePrice: 132, modelNumber: 'SM-MG28', quantity: 12),
        ProductModel(id: 113, name: 'قلاية هوائية فيليبس XXL', categoryId: 5, categoryName: 'أجهزة مطبخ', purchasePrice: 115, salePrice: 158, modelNumber: 'PH-HD9650', quantity: 18),
      ];

  static List<SaleRecord> createInvoices() => [
        SaleRecord(id: 1, invoiceNumber: 'INV-20261227-0014', date: DateTime.now().subtract(const Duration(minutes: 25)), totalAmount: 1150, discount: 20, profit: 235, currency: 'USD', customerName: 'أحمد العلي', itemsCount: 2),
        SaleRecord(id: 2, invoiceNumber: 'INV-20261227-0013', date: DateTime.now().subtract(const Duration(hours: 2)), totalAmount: 560, discount: 0, profit: 105, currency: 'SYP', customerName: 'سامر الحسن', itemsCount: 1),
        SaleRecord(id: 3, invoiceNumber: 'INV-20261227-0012', date: DateTime.now().subtract(const Duration(hours: 4)), totalAmount: 290, discount: 10, profit: 72, currency: 'USD', customerName: 'منى خليل', itemsCount: 3),
        SaleRecord(id: 4, invoiceNumber: 'INV-20261226-0041', date: DateTime.now().subtract(const Duration(days: 1)), totalAmount: 1470, discount: 30, profit: 295, currency: 'USD', customerName: 'ورشة النور', itemsCount: 4),
        SaleRecord(id: 5, invoiceNumber: 'INV-20261225-0038', date: DateTime.now().subtract(const Duration(days: 2)), totalAmount: 830, discount: 0, profit: 140, currency: 'SYP', customerName: 'محمود درويش', itemsCount: 1),
      ];

  static const customers = <PartnerModel>[
    PartnerModel(id: 1, name: 'معرض النور للكهربائيات', contactInfo: '0944 123 456', totalDebt: 1450),
    PartnerModel(id: 2, name: 'أحمد العلي', contactInfo: '0933 882 119', totalDebt: 320),
    PartnerModel(id: 3, name: 'مؤسسة الشام التجارية', contactInfo: '0955 771 204', totalDebt: 0),
  ];

  static const suppliers = <PartnerModel>[
    PartnerModel(id: 1, name: 'شركة المتوسط للتوريدات', contactInfo: '011 223 4455', totalDebt: 4200),
    PartnerModel(id: 2, name: 'الوكيل المعتمد للأجهزة الحديثة', contactInfo: '0944 990 112', totalDebt: 1850),
  ];

  static DashboardData createDashboard(double rate) => DashboardData(
        selectedYear: DateTime.now().year,
        todaySales: 2000,
        todayProfit: 412,
        todaySalesCount: 9,
        weekSales: 14850,
        weekProfit: 3120,
        monthSales: 52400,
        monthProfit: 11280,
        monthExpenses: 1940,
        totalProducts: 13,
        totalCustomers: 48,
        lowStockCount: 3,
        outOfStockCount: 1,
        activeExchangeRate: rate,
        last7Days: const [
          ChartPoint(label: '12/21', sales: 1620, profit: 340),
          ChartPoint(label: '12/22', sales: 2140, profit: 465),
          ChartPoint(label: '12/23', sales: 1890, profit: 390),
          ChartPoint(label: '12/24', sales: 2780, profit: 610),
          ChartPoint(label: '12/25', sales: 2320, profit: 495),
          ChartPoint(label: '12/26', sales: 2100, profit: 408),
          ChartPoint(label: '12/27', sales: 2000, profit: 412),
        ],
        monthlySales: const [
          ChartPoint(label: 'ك1', sales: 4100, profit: 820),
          ChartPoint(label: 'شباط', sales: 3800, profit: 790),
          ChartPoint(label: 'آذار', sales: 4650, profit: 980),
          ChartPoint(label: 'نيسان', sales: 4920, profit: 1090),
          ChartPoint(label: 'أيار', sales: 5300, profit: 1150),
          ChartPoint(label: 'حزيران', sales: 6100, profit: 1340),
          ChartPoint(label: 'تموز', sales: 5850, profit: 1290),
          ChartPoint(label: 'آب', sales: 6420, profit: 1410),
          ChartPoint(label: 'أيلول', sales: 5200, profit: 1110),
          ChartPoint(label: 'ت1', sales: 4880, profit: 1040),
          ChartPoint(label: 'ت2', sales: 5450, profit: 1190),
          ChartPoint(label: 'ك2', sales: 5900, profit: 1280),
        ],
        categorySales: const [
          NameValuePoint(name: 'برادات', value: 18400),
          NameValuePoint(name: 'غسالات', value: 12900),
          NameValuePoint(name: 'مكيفات', value: 10600),
          NameValuePoint(name: 'شاشات', value: 6400),
          NameValuePoint(name: 'أجهزة مطبخ', value: 4100),
        ],
      );
}
