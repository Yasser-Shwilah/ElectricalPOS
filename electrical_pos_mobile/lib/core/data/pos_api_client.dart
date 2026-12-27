import 'package:dio/dio.dart';
import '../models/pos_models.dart';

class PosApiClient {
  late Dio _dio;
  String? _token;

  PosApiClient({required String baseUrl}) {
    _dio = _buildDio(baseUrl);
  }

  Dio _buildDio(String baseUrl) {
    final normalized = baseUrl.trim().replaceAll(RegExp(r'/+$'), '');
    final dio = Dio(
      BaseOptions(
        baseUrl: normalized,
        connectTimeout: const Duration(seconds: 7),
        receiveTimeout: const Duration(seconds: 12),
        headers: {'Content-Type': 'application/json'},
      ),
    );
    dio.interceptors.add(
      InterceptorsWrapper(
        onRequest: (options, handler) {
          if (_token != null && _token!.isNotEmpty) {
            options.headers['Authorization'] = 'Bearer $_token';
          }
          handler.next(options);
        },
      ),
    );
    return dio;
  }

  void updateBaseUrl(String baseUrl) {
    _dio = _buildDio(baseUrl);
  }

  void setToken(String? token) {
    _token = token;
  }

  Future<bool> checkHealth() async {
    try {
      final res = await _dio.get('/api/health');
      return res.statusCode == 200;
    } catch (_) {
      return false;
    }
  }

  Future<({String token, UserModel user})> login(String username, String password) async {
    final res = await _dio.post('/api/auth/login', data: {
      'username': username,
      'password': password,
    });
    final data = res.data as Map<String, dynamic>;
    final token = (data['token'] ?? '').toString();
    _token = token;
    return (token: token, user: UserModel.fromJson(data['user'] as Map<String, dynamic>));
  }

  Future<DashboardData> fetchDashboard({int? year}) async {
    final res = await _dio.get('/api/dashboard', queryParameters: year == null ? null : {'year': year});
    return DashboardData.fromJson(res.data as Map<String, dynamic>);
  }

  Future<List<ProductModel>> fetchProducts({String? search, int? categoryId}) async {
    final res = await _dio.get('/api/products', queryParameters: {
      if (search != null && search.isNotEmpty) 'search': search,
      if (categoryId != null && categoryId > 0) 'categoryId': categoryId,
    });
    return (res.data as List<dynamic>).map((e) => ProductModel.fromJson(e as Map<String, dynamic>)).toList();
  }

  Future<List<CategoryModel>> fetchCategories() async {
    final res = await _dio.get('/api/categories');
    return (res.data as List<dynamic>).map((e) => CategoryModel.fromJson(e as Map<String, dynamic>)).toList();
  }

  Future<double> fetchActiveExchangeRate() async {
    final res = await _dio.get('/api/exchange-rates/active');
    if (res.data == null) return 0;
    return ((res.data as Map<String, dynamic>)['usdToSYP'] as num?)?.toDouble() ??
        ((res.data as Map<String, dynamic>)['USDToSYP'] as num?)?.toDouble() ??
        0;
  }

  Future<void> updateExchangeRate(double rate) async {
    await _dio.post('/api/exchange-rates', data: {'rate': rate});
  }

  Future<SaleRecord> createSale({
    required List<CartLine> items,
    required double discount,
    required String currency,
    String? customerName,
    String? customerPhone,
  }) async {
    final res = await _dio.post('/api/sales', data: {
      'items': items
          .map((i) => {
                'productId': i.product.id,
                'quantity': i.quantity,
                'unitPrice': i.unitPriceUsd,
              })
          .toList(),
      'discount': discount,
      'invoiceCurrency': currency,
      'customerName': customerName,
      'customerPhone': customerPhone,
    });
    return SaleRecord.fromJson(res.data as Map<String, dynamic>);
  }

  Future<List<SaleRecord>> fetchSales() async {
    final res = await _dio.get('/api/sales', queryParameters: {'take': 40});
    return (res.data as List<dynamic>).map((e) => SaleRecord.fromJson(e as Map<String, dynamic>)).toList();
  }

  Future<ProductModel> adjustStock(int productId, int newQuantity) async {
    final res = await _dio.post('/api/inventory/adjust', data: {
      'productId': productId,
      'newQuantity': newQuantity,
      'reason': 'جرد عبر تطبيق الأندرويد',
    });
    return ProductModel.fromJson(res.data as Map<String, dynamic>);
  }

  Future<List<PartnerModel>> fetchCustomers() async {
    final res = await _dio.get('/api/customers');
    return (res.data as List<dynamic>).map((e) => PartnerModel.fromJson(e as Map<String, dynamic>)).toList();
  }

  Future<List<PartnerModel>> fetchSuppliers() async {
    final res = await _dio.get('/api/suppliers');
    return (res.data as List<dynamic>).map((e) => PartnerModel.fromJson(e as Map<String, dynamic>)).toList();
  }
}
