import 'package:dio/dio.dart';
import 'package:material_ui/material_ui.dart';
import 'package:shared_preferences/shared_preferences.dart';
import '../data/demo_data.dart';
import '../data/pos_api_client.dart';
import '../models/pos_models.dart';

class AppController extends ChangeNotifier {
  static const _prefDark = 'is_dark_mode';
  static const _prefServer = 'server_url';

  late SharedPreferences _prefs;
  late PosApiClient _api;

  bool isInitialized = false;
  bool isDarkMode = true;
  bool isDemoMode = true;
  bool isLoading = false;
  String serverUrl = 'http://192.168.1.100:5000';
  String? errorMessage;

  UserModel? currentUser;
  DashboardData? dashboard;
  List<CategoryModel> categories = [];
  List<ProductModel> products = [];
  List<SaleRecord> invoices = [];
  List<PartnerModel> customers = [];
  List<PartnerModel> suppliers = [];
  double exchangeRate = DemoData.exchangeRate;

  // POS Cart state
  final List<CartLine> cart = [];
  String invoiceCurrency = 'USD';
  double discount = 0;

  double get cartSubtotalUsd => cart.fold(0, (sum, item) => sum + item.totalUsd);
  double get cartFinalUsd => (cartSubtotalUsd - discountUsd).clamp(0, double.infinity);
  double get discountUsd => invoiceCurrency == 'SYP' && exchangeRate > 0 ? discount / exchangeRate : discount;
  int get cartItemsCount => cart.fold(0, (sum, item) => sum + item.quantity);

  double usdToDisplay(double usd) => invoiceCurrency == 'SYP' && exchangeRate > 0 ? usd * exchangeRate : usd;

  Future<void> init() async {
    _prefs = await SharedPreferences.getInstance();
    isDarkMode = _prefs.getBool(_prefDark) ?? false;
    serverUrl = _prefs.getString(_prefServer) ?? 'http://192.168.1.100:5000';
    _api = PosApiClient(baseUrl: serverUrl);
    isInitialized = true;
    notifyListeners();
  }

  Future<void> toggleTheme() async {
    isDarkMode = !isDarkMode;
    await _prefs.setBool(_prefDark, isDarkMode);
    notifyListeners();
  }

  Future<void> setServerUrl(String url) async {
    serverUrl = url.trim();
    await _prefs.setString(_prefServer, serverUrl);
    _api.updateBaseUrl(serverUrl);
    notifyListeners();
  }

  Future<bool> testConnection() => _api.checkHealth();

  Future<void> enterDemoMode() async {
    isDemoMode = true;
    isLoading = true;
    errorMessage = null;
    notifyListeners();

    await Future.delayed(const Duration(milliseconds: 220));
    currentUser = DemoData.demoAdmin;
    exchangeRate = DemoData.exchangeRate;
    categories = List.of(DemoData.categories);
    products = DemoData.createProducts();
    invoices = DemoData.createInvoices();
    customers = List.of(DemoData.customers);
    suppliers = List.of(DemoData.suppliers);
    dashboard = DemoData.createDashboard(exchangeRate);
    isLoading = false;
    notifyListeners();
  }

  Future<bool> login(String username, String password) async {
    isLoading = true;
    errorMessage = null;
    notifyListeners();

    try {
      final result = await _api.login(username.trim(), password);
      isDemoMode = false;
      currentUser = result.user;
      await refreshAll();
      isLoading = false;
      notifyListeners();
      return true;
    } on DioException catch (e) {
      isLoading = false;
      final serverMsg = e.response?.data is Map ? (e.response?.data['message']?.toString()) : null;
      errorMessage = serverMsg ?? 'تعذر الاتصال بالسيرفر — تأكد من عنوان IP أو جرّب وضع العرض التجريبي';
      notifyListeners();
      return false;
    } catch (_) {
      isLoading = false;
      errorMessage = 'حدث خطأ غير متوقع أثناء تسجيل الدخول';
      notifyListeners();
      return false;
    }
  }

  Future<void> refreshAll() async {
    if (isDemoMode) {
      dashboard = DemoData.createDashboard(exchangeRate);
      notifyListeners();
      return;
    }

    try {
      final rateFuture = _api.fetchActiveExchangeRate();
      final catsFuture = _api.fetchCategories();
      final prodsFuture = _api.fetchProducts();
      final salesFuture = _api.fetchSales();

      exchangeRate = await rateFuture;
      categories = await catsFuture;
      products = await prodsFuture;
      invoices = await salesFuture;

      if (currentUser?.isAdmin == true) {
        dashboard = await _api.fetchDashboard();
        customers = await _api.fetchCustomers();
        suppliers = await _api.fetchSuppliers();
      }
      notifyListeners();
    } catch (e) {
      errorMessage = 'تعذر تحديث البيانات من السيرفر';
      notifyListeners();
    }
  }

  Future<bool> updateExchangeRate(double newRate) async {
    if (newRate <= 0) return false;
    if (isDemoMode) {
      exchangeRate = newRate;
      dashboard = DemoData.createDashboard(newRate);
      notifyListeners();
      return true;
    }

    try {
      await _api.updateExchangeRate(newRate);
      exchangeRate = newRate;
      await refreshAll();
      return true;
    } catch (_) {
      return false;
    }
  }

  Future<bool> adjustProductStock(ProductModel product, int newQty) async {
    if (newQty < 0) return false;
    if (isDemoMode) {
      product.quantity = newQty;
      notifyListeners();
      return true;
    }
    try {
      final updated = await _api.adjustStock(product.id, newQty);
      final idx = products.indexWhere((p) => p.id == product.id);
      if (idx >= 0) products[idx] = updated;
      notifyListeners();
      return true;
    } catch (_) {
      return false;
    }
  }

  // ==================== Cart Logic ====================
  void addToCart(ProductModel product) {
    if (product.quantity <= 0) return;
    final idx = cart.indexWhere((l) => l.product.id == product.id);
    if (idx >= 0) {
      if (cart[idx].quantity < product.quantity) cart[idx].quantity++;
    } else {
      cart.add(CartLine(product: product));
    }
    notifyListeners();
  }

  void updateCartQty(CartLine line, int qty) {
    if (qty <= 0) {
      cart.remove(line);
    } else if (qty <= line.product.quantity) {
      line.quantity = qty;
    }
    notifyListeners();
  }

  void setCurrency(String currency) {
    invoiceCurrency = currency;
    discount = 0;
    notifyListeners();
  }

  void setDiscount(double value) {
    discount = value < 0 ? 0 : value;
    notifyListeners();
  }

  void clearCart() {
    cart.clear();
    discount = 0;
    notifyListeners();
  }

  Future<SaleRecord?> completeSale({String? customerName, String? customerPhone}) async {
    if (cart.isEmpty) return null;

    if (isDemoMode) {
      final invNo = 'INV-${DateTime.now().year}${DateTime.now().month.toString().padLeft(2, '0')}${DateTime.now().day.toString().padLeft(2, '0')}-${(invoices.length + 15).toString().padLeft(4, '0')}';
      double cost = 0;
      for (final line in cart) {
        cost += line.product.purchasePrice * line.quantity;
        line.product.quantity = (line.product.quantity - line.quantity).clamp(0, 99999);
      }
      final record = SaleRecord(
        id: invoices.length + 1,
        invoiceNumber: invNo,
        date: DateTime.now(),
        totalAmount: cartFinalUsd,
        discount: discountUsd,
        profit: cartFinalUsd - cost,
        currency: invoiceCurrency,
        customerName: (customerName?.trim().isEmpty ?? true) ? 'زبون نقدي' : customerName!.trim(),
        itemsCount: cartItemsCount,
      );
      invoices.insert(0, record);
      clearCart();
      notifyListeners();
      return record;
    }

    try {
      final apiItems = cart.map((l) => CartLine(
            product: l.product,
            quantity: l.quantity,
            unitPriceUsd: invoiceCurrency == 'SYP' && exchangeRate > 0 ? l.unitPriceUsd * exchangeRate : l.unitPriceUsd,
          )).toList();

      final sale = await _api.createSale(
        items: apiItems,
        discount: discount,
        currency: invoiceCurrency,
        customerName: customerName,
        customerPhone: customerPhone,
      );
      clearCart();
      await refreshAll();
      return sale;
    } catch (_) {
      return null;
    }
  }

  void logout() {
    currentUser = null;
    _api.setToken(null);
    clearCart();
    errorMessage = null;
    notifyListeners();
  }
}
