package com.hassani.electricalpos.electrical_pos_mobile.data

import com.hassani.electricalpos.electrical_pos_mobile.core.IdempotencyKeys
import com.hassani.electricalpos.electrical_pos_mobile.core.MoneyMath
import com.hassani.electricalpos.electrical_pos_mobile.core.PosFormatters
import com.hassani.electricalpos.electrical_pos_mobile.core.PosLogger
import com.hassani.electricalpos.electrical_pos_mobile.core.UrlValidator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.ConnectionPool
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

class PosApiException(
    message: String,
    val statusCode: Int? = null,
    val requestId: String? = null,
) : IOException(message) {
    val isUnauthorized: Boolean get() = statusCode == 401
    val isForbidden: Boolean get() = statusCode == 403
}

class PosApiClient(initialBaseUrl: String) {
    private val jsonMedia = "application/json; charset=utf-8".toMediaType()
    private val client = OkHttpClient.Builder()
        .connectTimeout(7, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .connectionPool(ConnectionPool(8, 2, TimeUnit.MINUTES))
        .build()

    @Volatile
    var baseUrl: String = normalize(initialBaseUrl)
        private set

    @Volatile
    var token: String? = null

    /** Optional hook invoked when an authenticated request returns HTTP 401 (expired/revoked JWT). */
    @Volatile
    var onUnauthorized: (() -> Unit)? = null

    fun updateBaseUrl(url: String) {
        baseUrl = normalize(url)
    }

    private fun normalize(url: String): String = url.trim().trimEnd('/')

    private fun encodeParam(value: String): String = URLEncoder.encode(value, "UTF-8")

    private fun JSONObject.optFiniteDouble(key: String, fallback: Double = 0.0): Double =
        if (!has(key) || isNull(key)) fallback else MoneyMath.finiteOr(optDouble(key, fallback), fallback)

    private fun JSONObject.optNullableFiniteDouble(key: String): Double? =
        if (!has(key) || isNull(key)) null else optDouble(key).takeIf { it.isFinite() }

    private fun requestBuilder(path: String, idempotencyKey: String? = null): Request.Builder {
        val validated = UrlValidator.normalizeAndValidate(baseUrl)
            .getOrElse { throw PosApiException(it.message ?: "عنوان السيرفر غير صالح") }
        val requestId = IdempotencyKeys.newRequestId()
        val builder = Request.Builder()
            .url("$validated$path")
            .addHeader("X-Request-ID", requestId)
        if (!idempotencyKey.isNullOrBlank()) {
            builder.addHeader("X-Idempotency-Key", idempotencyKey)
        }
        token?.takeIf { it.isNotBlank() }?.let {
            builder.addHeader("Authorization", "Bearer $it")
        }
        return builder
    }

    private fun executeJson(request: Request, isAuthLogin: Boolean = false): String {
        val canRetry = request.method.equals("GET", ignoreCase = true)
        val maxAttempts = if (canRetry) 2 else 1
        val reqId = request.header("X-Request-ID")
        var lastError: IOException? = null

        for (attempt in 1..maxAttempts) {
            try {
                client.newCall(request).execute().use { response ->
                    val body = response.body?.string().orEmpty()
                    if (!response.isSuccessful) {
                        val msg = try {
                            JSONObject(body).optString("message").ifBlank { "خطأ من السيرفر (${response.code})" }
                        } catch (_: Exception) {
                            "خطأ من السيرفر (${response.code})"
                        }
                        PosLogger.warn("API", "${request.method} ${request.url.encodedPath} -> ${response.code} reqId=$reqId")
                        if (response.code == 401 && !isAuthLogin && !token.isNullOrBlank()) {
                            onUnauthorized?.invoke()
                        }
                        // Retry only on transient 502/503/504 for idempotent GET requests.
                        if (canRetry && attempt < maxAttempts && response.code in 502..504) {
                            Thread.sleep(220L)
                            return@use
                        }
                        throw PosApiException(msg, statusCode = response.code, requestId = reqId)
                    }
                    return body
                }
            } catch (e: PosApiException) {
                throw e
            } catch (e: IOException) {
                lastError = e
                PosLogger.warn("API", "${request.method} ${request.url.encodedPath} IO error attempt=$attempt reqId=$reqId: ${e.message}")
                if (canRetry && attempt < maxAttempts) {
                    runCatching { Thread.sleep(220L) }
                } else {
                    throw e
                }
            }
        }
        throw lastError ?: PosApiException("تعذر الاتصال بالسيرفر", requestId = reqId)
    }

    suspend fun checkHealth(): Boolean = checkHealthDetailed().ok

    suspend fun checkHealthDetailed(): HealthCheckResult = withContext(Dispatchers.IO) {
        val startedNs = System.nanoTime()
        try {
            val req = requestBuilder("/api/health").get().build()
            client.newCall(req).execute().use { resp ->
                val latencyMs = ((System.nanoTime() - startedNs) / 1_000_000L).coerceAtLeast(1L)
                if (!resp.isSuccessful) {
                    return@withContext HealthCheckResult(
                        ok = false,
                        latencyMs = latencyMs,
                        message = "السيرفر استجاب برمز خطأ (${resp.code})",
                    )
                }
                val body = resp.body?.string().orEmpty()
                val obj = runCatching { JSONObject(body) }.getOrNull()
                val dbOk = obj?.takeIf { it.has("databaseConnected") }?.optBoolean("databaseConnected")
                val version = obj?.optString("version")?.takeIf { it.isNotBlank() }
                val dbHint = when (dbOk) {
                    true -> " • SQL Server متصل"
                    false -> " • تنبيه: SQL Server غير متصل"
                    null -> ""
                }
                HealthCheckResult(
                    ok = true,
                    latencyMs = latencyMs,
                    databaseConnected = dbOk,
                    version = version,
                    message = "متصل (${latencyMs}ms)$dbHint",
                )
            }
        } catch (e: Exception) {
            val hint = if (UrlValidator.isTailscaleHost(baseUrl)) {
                "تعذر الوصول — تأكد من تشغيل Tailscale على الجهازين وعمل الخادم"
            } else {
                "تعذر الوصول إلى السيرفر — تحقق من العنوان والشبكة والمنفذ 5000"
            }
            HealthCheckResult(ok = false, message = hint)
        }
    }

    suspend fun login(username: String, password: String): Pair<String, UserModel> = withContext(Dispatchers.IO) {
        val payload = JSONObject()
            .put("username", username.trim())
            .put("password", password)
        val req = requestBuilder("/api/auth/login")
            .post(payload.toString().toRequestBody(jsonMedia))
            .build()
        val obj = JSONObject(executeJson(req, isAuthLogin = true))
        val jwt = obj.optString("token")
        if (jwt.isBlank()) throw PosApiException("استجابة تسجيل الدخول غير صالحة (رمز الجلسة مفقود)")
        token = jwt
        jwt to obj.getJSONObject("user").toUser()
    }

    suspend fun fetchDashboard(year: Int? = null): DashboardData = withContext(Dispatchers.IO) {
        val path = if (year != null) "/api/dashboard?year=$year" else "/api/dashboard"
        val obj = JSONObject(executeJson(requestBuilder(path).get().build()))
        val sum = obj.getJSONObject("summary")
        val yearsArr = obj.optJSONArray("availableYears")
        val years = if (yearsArr != null) {
            List(yearsArr.length()) { i -> yearsArr.optInt(i) }.filter { it > 2000 }
        } else {
            emptyList()
        }
        val topSellArr = obj.optJSONArray("topSellingProducts")
        val topSell = if (topSellArr != null) {
            List(topSellArr.length()) { i ->
                val item = topSellArr.getJSONObject(i)
                NameValuePoint(item.optString("name"), item.optFiniteDouble("quantity"))
            }
        } else {
            emptyList()
        }
        DashboardData(
            selectedYear = obj.optInt("selectedYear"),
            todaySales = sum.optFiniteDouble("todaySales"),
            todayProfit = sum.optFiniteDouble("todayProfit"),
            todaySalesCount = sum.optInt("todaySalesCount"),
            weekSales = sum.optFiniteDouble("weekSales"),
            weekProfit = sum.optFiniteDouble("weekProfit"),
            monthSales = sum.optFiniteDouble("monthSales"),
            monthProfit = sum.optFiniteDouble("monthProfit"),
            monthExpenses = sum.optFiniteDouble("monthExpenses"),
            totalProducts = sum.optInt("totalProducts"),
            totalCustomers = sum.optInt("totalCustomers"),
            lowStockCount = sum.optInt("lowStockCount"),
            outOfStockCount = sum.optInt("outOfStockCount"),
            activeExchangeRate = sum.optFiniteDouble("activeExchangeRate"),
            last7Days = obj.optJSONArray("last7DaysSales").toChartPoints("dayName"),
            monthlySales = obj.optJSONArray("monthlySales").toChartPoints("monthName"),
            categorySales = obj.optJSONArray("categorySales").toNameValuePoints(),
            availableYears = years,
            profitByCategory = obj.optJSONArray("profitByCategory").toNameValuePoints(),
            topSellingProducts = topSell,
            topProfitableProducts = obj.optJSONArray("topProfitableProducts").toNameValuePoints(),
            inventoryByCategory = obj.optJSONArray("inventoryByCategory").toNameValuePoints(),
        )
    }

    // ─── Categories CRUD ──────────────────────────────────────────────────────

    suspend fun fetchCategories(): List<CategoryModel> = withContext(Dispatchers.IO) {
        val arr = JSONArray(executeJson(requestBuilder("/api/categories").get().build()))
        List(arr.length()) { i -> arr.getJSONObject(i).toCategory() }
    }

    suspend fun createCategory(name: String): CategoryModel = withContext(Dispatchers.IO) {
        val payload = JSONObject().put("name", name.trim())
        JSONObject(executeJson(requestBuilder("/api/categories").post(payload.toString().toRequestBody(jsonMedia)).build())).toCategory()
    }

    suspend fun updateCategory(id: Int, name: String): CategoryModel = withContext(Dispatchers.IO) {
        val payload = JSONObject().put("name", name.trim())
        JSONObject(executeJson(requestBuilder("/api/categories/$id").put(payload.toString().toRequestBody(jsonMedia)).build())).toCategory()
    }

    suspend fun deleteCategory(id: Int): Unit = withContext(Dispatchers.IO) {
        executeJson(requestBuilder("/api/categories/$id").delete().build())
    }

    // ─── Products CRUD & Stock Movements ──────────────────────────────────────

    suspend fun fetchProducts(): List<ProductModel> = withContext(Dispatchers.IO) {
        val arr = JSONArray(executeJson(requestBuilder("/api/products").get().build()))
        List(arr.length()) { i -> arr.getJSONObject(i).toProduct() }
    }

    suspend fun createProduct(
        name: String,
        categoryId: Int,
        purchasePrice: Double,
        salePrice: Double,
        modelNumber: String?,
        quantity: Int,
    ): ProductModel = withContext(Dispatchers.IO) {
        val payload = JSONObject()
            .put("name", name.trim())
            .put("categoryId", categoryId)
            .put("purchasePrice", purchasePrice)
            .put("salePrice", salePrice)
            .put("modelNumber", modelNumber?.trim()?.takeIf { it.isNotEmpty() })
            .put("quantity", quantity)
        JSONObject(executeJson(requestBuilder("/api/products").post(payload.toString().toRequestBody(jsonMedia)).build())).toProduct()
    }

    suspend fun updateProduct(
        id: Int,
        name: String,
        categoryId: Int,
        purchasePrice: Double,
        salePrice: Double,
        modelNumber: String?,
        quantity: Int,
    ): ProductModel = withContext(Dispatchers.IO) {
        val payload = JSONObject()
            .put("name", name.trim())
            .put("categoryId", categoryId)
            .put("purchasePrice", purchasePrice)
            .put("salePrice", salePrice)
            .put("modelNumber", modelNumber?.trim()?.takeIf { it.isNotEmpty() })
            .put("quantity", quantity)
        JSONObject(executeJson(requestBuilder("/api/products/$id").put(payload.toString().toRequestBody(jsonMedia)).build())).toProduct()
    }

    suspend fun deleteProduct(id: Int): Unit = withContext(Dispatchers.IO) {
        executeJson(requestBuilder("/api/products/$id").delete().build())
    }

    suspend fun adjustStock(productId: Int, newQuantity: Int, reason: String? = null): ProductModel = withContext(Dispatchers.IO) {
        val payload = JSONObject()
            .put("productId", productId)
            .put("newQuantity", newQuantity)
            .put("reason", reason?.trim()?.takeIf { it.isNotEmpty() } ?: "جرد عبر تطبيق الأندرويد")
        val body = executeJson(requestBuilder("/api/inventory/adjust").post(payload.toString().toRequestBody(jsonMedia)).build())
        JSONObject(body).toProduct()
    }

    suspend fun fetchStockMovements(productId: Int? = null, take: Int = 100): List<StockMovementModel> = withContext(Dispatchers.IO) {
        val q = if (productId != null) "/api/inventory/movements?productId=$productId&take=$take" else "/api/inventory/movements?take=$take"
        val arr = JSONArray(executeJson(requestBuilder(q).get().build()))
        List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            StockMovementModel(
                id = o.optInt("id"),
                productId = o.optInt("productId"),
                productName = o.optString("productName"),
                movementType = o.optString("movementType"),
                quantity = o.optInt("quantity"),
                date = PosFormatters.parseIsoDate(o.optString("date")),
                relatedDocument = o.optString("relatedDocument"),
            )
        }
    }

    // ─── Exchange Rates ───────────────────────────────────────────────────────

    suspend fun fetchActiveExchangeRate(): Double = withContext(Dispatchers.IO) {
        val body = executeJson(requestBuilder("/api/exchange-rates/active").get().build())
        if (body.isBlank() || body == "null") return@withContext 0.0
        val obj = JSONObject(body)
        if (obj.has("usdToSYP")) obj.optFiniteDouble("usdToSYP") else obj.optFiniteDouble("USDToSYP")
    }

    suspend fun updateExchangeRate(rate: Double): Unit = withContext(Dispatchers.IO) {
        val payload = JSONObject().put("rate", rate)
        executeJson(requestBuilder("/api/exchange-rates").post(payload.toString().toRequestBody(jsonMedia)).build())
    }

    // ─── Sales, Delete & Customer Payments ────────────────────────────────────

    suspend fun createSale(
        items: List<CartLine>,
        discount: Double,
        currency: String,
        rate: Double,
        customerName: String?,
        customerPhone: String?,
        idempotencyKey: String = IdempotencyKeys.newIdempotencyKey("sale"),
    ): SaleRecord = withContext(Dispatchers.IO) {
        val isSyp = currency.equals("SYP", ignoreCase = true)
        val itemsArr = JSONArray()
        items.forEach { line ->
            val unitPriceForApi = if (isSyp && MoneyMath.isPositiveFinite(rate)) {
                MoneyMath.usdToSyp(line.unitPriceUsd, rate)
            } else {
                MoneyMath.roundUsd(line.unitPriceUsd)
            }
            val discForApi = if (isSyp) {
                MoneyMath.roundSyp(line.discountInCurrency.coerceAtLeast(0.0))
            } else {
                MoneyMath.roundUsd(line.discountInCurrency.coerceAtLeast(0.0))
            }
            itemsArr.put(
                JSONObject()
                    .put("productId", line.product.id)
                    .put("quantity", line.quantity)
                    .put("unitPrice", unitPriceForApi)
                    .put("discountAmount", discForApi),
            )
        }
        val payload = JSONObject()
            .put("items", itemsArr)
            .put("discount", if (isSyp) MoneyMath.roundSyp(discount) else MoneyMath.roundUsd(discount))
            .put("invoiceCurrency", currency)
            .put("customerName", customerName?.trim()?.takeIf { it.isNotEmpty() })
            .put("customerPhone", customerPhone?.trim()?.takeIf { it.isNotEmpty() })
            .apply {
                if (isSyp && MoneyMath.isPositiveFinite(rate)) {
                    put("expectedExchangeRate", rate)
                }
            }
        val req = requestBuilder("/api/sales", idempotencyKey = idempotencyKey)
            .post(payload.toString().toRequestBody(jsonMedia))
            .build()
        JSONObject(executeJson(req)).toSaleRecord()
    }

    suspend fun fetchSales(take: Int = 60): List<SaleRecord> = withContext(Dispatchers.IO) {
        val arr = JSONArray(executeJson(requestBuilder("/api/sales?take=$take").get().build()))
        List(arr.length()) { i -> arr.getJSONObject(i).toSaleRecord() }
    }

    suspend fun deleteSale(id: Int): Unit = withContext(Dispatchers.IO) {
        executeJson(requestBuilder("/api/sales/$id").delete().build())
    }

    suspend fun recordSalePayment(
        saleId: Int,
        amount: Double,
        currency: String,
        method: String,
        idempotencyKey: String = IdempotencyKeys.newIdempotencyKey("salepay"),
    ): CustomerPaymentModel = withContext(Dispatchers.IO) {
        val payload = JSONObject()
            .put("amount", MoneyMath.roundUsd(amount))
            .put("currency", currency)
            .put("paymentMethod", method)
        val req = requestBuilder("/api/sales/$saleId/payments", idempotencyKey = idempotencyKey)
            .post(payload.toString().toRequestBody(jsonMedia))
            .build()
        val o = JSONObject(executeJson(req))
        CustomerPaymentModel(
            id = o.optInt("id"),
            saleId = o.optInt("saleId"),
            originalAmount = o.optFiniteDouble("originalAmount"),
            currency = o.optString("paymentCurrency", currency),
            exchangeRateAtPayment = o.optFiniteDouble("exchangeRateAtPayment"),
            amountInUsd = o.optFiniteDouble("amountInUSD"),
            paymentDate = PosFormatters.parseIsoDate(o.optString("paymentDate")),
            paymentMethod = o.optString("paymentMethod", method),
            accountantName = o.optString("accountantName"),
        )
    }

    // ─── Purchases & Supplier Debt ────────────────────────────────────────────

    suspend fun fetchPurchases(take: Int = 80): List<PurchaseRecord> = withContext(Dispatchers.IO) {
        val arr = JSONArray(executeJson(requestBuilder("/api/purchases?take=$take").get().build()))
        List(arr.length()) { i -> arr.getJSONObject(i).toPurchase() }
    }

    suspend fun createPurchase(
        supplierId: Int,
        items: List<PurchaseItemModel>,
        paidAmount: Double,
        idempotencyKey: String = IdempotencyKeys.newIdempotencyKey("purchase"),
    ): PurchaseRecord = withContext(Dispatchers.IO) {
        val arr = JSONArray()
        items.forEach {
            arr.put(
                JSONObject()
                    .put("productId", it.productId)
                    .put("quantity", it.quantity)
                    .put("unitPrice", MoneyMath.roundUsd(it.unitPrice)),
            )
        }
        val payload = JSONObject()
            .put("supplierId", supplierId)
            .put("items", arr)
            .put("paidAmount", MoneyMath.roundUsd(paidAmount))
        val req = requestBuilder("/api/purchases", idempotencyKey = idempotencyKey)
            .post(payload.toString().toRequestBody(jsonMedia))
            .build()
        JSONObject(executeJson(req)).toPurchase()
    }

    suspend fun payPurchaseDebt(
        purchaseId: Int,
        amount: Double,
        currency: String,
        notes: String?,
        idempotencyKey: String = IdempotencyKeys.newIdempotencyKey("purpay"),
    ): PurchaseRecord = withContext(Dispatchers.IO) {
        val payload = JSONObject()
            .put("amount", MoneyMath.roundUsd(amount))
            .put("currency", currency)
            .put("notes", notes?.trim()?.takeIf { it.isNotEmpty() })
        val req = requestBuilder("/api/purchases/$purchaseId/pay", idempotencyKey = idempotencyKey)
            .post(payload.toString().toRequestBody(jsonMedia))
            .build()
        JSONObject(executeJson(req)).toPurchase()
    }

    suspend fun deletePurchase(id: Int): Unit = withContext(Dispatchers.IO) {
        executeJson(requestBuilder("/api/purchases/$id").delete().build())
    }

    // ─── Customers & Suppliers CRUD + Debt ────────────────────────────────────

    suspend fun fetchCustomers(): List<PartnerModel> = withContext(Dispatchers.IO) {
        val arr = JSONArray(executeJson(requestBuilder("/api/customers").get().build()))
        List(arr.length()) { i -> arr.getJSONObject(i).toPartner() }
    }

    suspend fun createCustomer(name: String, contactInfo: String, totalDebt: Double): PartnerModel = withContext(Dispatchers.IO) {
        val payload = JSONObject().put("name", name.trim()).put("contactInfo", contactInfo.trim()).put("totalDebt", MoneyMath.roundUsd(totalDebt))
        JSONObject(executeJson(requestBuilder("/api/customers").post(payload.toString().toRequestBody(jsonMedia)).build())).toPartner()
    }

    suspend fun updateCustomer(id: Int, name: String, contactInfo: String, totalDebt: Double): PartnerModel = withContext(Dispatchers.IO) {
        val payload = JSONObject().put("name", name.trim()).put("contactInfo", contactInfo.trim()).put("totalDebt", MoneyMath.roundUsd(totalDebt))
        JSONObject(executeJson(requestBuilder("/api/customers/$id").put(payload.toString().toRequestBody(jsonMedia)).build())).toPartner()
    }

    suspend fun deleteCustomer(id: Int): Unit = withContext(Dispatchers.IO) {
        executeJson(requestBuilder("/api/customers/$id").delete().build())
    }

    suspend fun payCustomerDebt(
        id: Int,
        amount: Double,
        currency: String,
        notes: String?,
        idempotencyKey: String = IdempotencyKeys.newIdempotencyKey("custpay"),
    ): PartnerModel = withContext(Dispatchers.IO) {
        val payload = JSONObject().put("amount", MoneyMath.roundUsd(amount)).put("currency", currency).put("notes", notes)
        val req = requestBuilder("/api/customers/$id/pay-debt", idempotencyKey = idempotencyKey)
            .post(payload.toString().toRequestBody(jsonMedia))
            .build()
        JSONObject(executeJson(req)).toPartner()
    }

    suspend fun fetchSuppliers(): List<PartnerModel> = withContext(Dispatchers.IO) {
        val arr = JSONArray(executeJson(requestBuilder("/api/suppliers").get().build()))
        List(arr.length()) { i -> arr.getJSONObject(i).toPartner() }
    }

    suspend fun createSupplier(name: String, contactInfo: String, totalDebt: Double): PartnerModel = withContext(Dispatchers.IO) {
        val payload = JSONObject().put("name", name.trim()).put("contactInfo", contactInfo.trim()).put("totalDebt", MoneyMath.roundUsd(totalDebt))
        JSONObject(executeJson(requestBuilder("/api/suppliers").post(payload.toString().toRequestBody(jsonMedia)).build())).toPartner()
    }

    suspend fun updateSupplier(id: Int, name: String, contactInfo: String, totalDebt: Double): PartnerModel = withContext(Dispatchers.IO) {
        val payload = JSONObject().put("name", name.trim()).put("contactInfo", contactInfo.trim()).put("totalDebt", MoneyMath.roundUsd(totalDebt))
        JSONObject(executeJson(requestBuilder("/api/suppliers/$id").put(payload.toString().toRequestBody(jsonMedia)).build())).toPartner()
    }

    suspend fun deleteSupplier(id: Int): Unit = withContext(Dispatchers.IO) {
        executeJson(requestBuilder("/api/suppliers/$id").delete().build())
    }

    suspend fun paySupplierDebt(
        id: Int,
        amount: Double,
        currency: String,
        notes: String?,
        idempotencyKey: String = IdempotencyKeys.newIdempotencyKey("suppay"),
    ): PartnerModel = withContext(Dispatchers.IO) {
        val payload = JSONObject().put("amount", MoneyMath.roundUsd(amount)).put("currency", currency).put("notes", notes)
        val req = requestBuilder("/api/suppliers/$id/pay-debt", idempotencyKey = idempotencyKey)
            .post(payload.toString().toRequestBody(jsonMedia))
            .build()
        JSONObject(executeJson(req)).toPartner()
    }

    // ─── Cashbook CRUD ────────────────────────────────────────────────────────

    suspend fun fetchCashTransactions(take: Int = 80): List<CashTransactionModel> = withContext(Dispatchers.IO) {
        val arr = JSONArray(executeJson(requestBuilder("/api/cash?take=$take").get().build()))
        List(arr.length()) { i -> arr.getJSONObject(i).toCashTx() }
    }

    suspend fun addCashTransaction(
        type: String,
        amount: Double,
        currency: String,
        description: String,
        idempotencyKey: String = IdempotencyKeys.newIdempotencyKey("cash"),
    ): CashTransactionModel = withContext(Dispatchers.IO) {
        val payload = JSONObject()
            .put("type", type)
            .put("amount", MoneyMath.roundUsd(amount))
            .put("currency", currency)
            .put("description", description.trim())
        val req = requestBuilder("/api/cash", idempotencyKey = idempotencyKey)
            .post(payload.toString().toRequestBody(jsonMedia))
            .build()
        JSONObject(executeJson(req)).toCashTx()
    }

    suspend fun updateCashTransaction(id: Int, type: String, amount: Double, currency: String, description: String): CashTransactionModel = withContext(Dispatchers.IO) {
        val payload = JSONObject()
            .put("type", type)
            .put("amount", MoneyMath.roundUsd(amount))
            .put("currency", currency)
            .put("description", description.trim())
        JSONObject(executeJson(requestBuilder("/api/cash/$id").put(payload.toString().toRequestBody(jsonMedia)).build())).toCashTx()
    }

    suspend fun deleteCashTransaction(id: Int): Unit = withContext(Dispatchers.IO) {
        executeJson(requestBuilder("/api/cash/$id").delete().build())
    }

    // ─── Shop Expenses (Admin) ────────────────────────────────────────────────

    suspend fun fetchShopExpenses(
        startDateIso: String? = null,
        endDateIso: String? = null,
        category: String? = null,
        take: Int = 150,
    ): List<ShopExpenseModel> = withContext(Dispatchers.IO) {
        val params = mutableListOf("take=$take")
        startDateIso?.takeIf { it.isNotBlank() }?.let { params.add("startDate=${encodeParam(it)}") }
        endDateIso?.takeIf { it.isNotBlank() }?.let { params.add("endDate=${encodeParam(it)}") }
        category?.takeIf { it.isNotBlank() }?.let { params.add("category=${encodeParam(it)}") }
        val arr = JSONArray(executeJson(requestBuilder("/api/expenses?${params.joinToString("&")}").get().build()))
        List(arr.length()) { i -> arr.getJSONObject(i).toShopExpense() }
    }

    suspend fun fetchShopExpensesSummary(
        startDateIso: String? = null,
        endDateIso: String? = null,
    ): ShopExpensesSummaryModel = withContext(Dispatchers.IO) {
        val params = mutableListOf<String>()
        startDateIso?.takeIf { it.isNotBlank() }?.let { params.add("startDate=${encodeParam(it)}") }
        endDateIso?.takeIf { it.isNotBlank() }?.let { params.add("endDate=${encodeParam(it)}") }
        val suffix = if (params.isEmpty()) "" else "?${params.joinToString("&")}"
        val o = JSONObject(executeJson(requestBuilder("/api/expenses/summary$suffix").get().build()))
        ShopExpensesSummaryModel(
            currentBalanceUsd = o.optFiniteDouble("currentBalanceUsd"),
            todayExpensesUsd = o.optFiniteDouble("todayExpensesUsd"),
            todayExpensesSyp = o.optFiniteDouble("todayExpensesSyp"),
            monthExpensesUsd = o.optFiniteDouble("monthExpensesUsd"),
            monthExpensesSyp = o.optFiniteDouble("monthExpensesSyp"),
            filteredExpensesUsd = o.optFiniteDouble("filteredExpensesUsd"),
            filteredExpensesSyp = o.optFiniteDouble("filteredExpensesSyp"),
            activeExchangeRate = o.optFiniteDouble("activeExchangeRate"),
            filteredCount = o.optInt("filteredCount"),
        )
    }

    suspend fun createShopExpense(
        amount: Double,
        currency: String,
        category: String,
        description: String,
        paidTo: String?,
        referenceNumber: String?,
        expenseDateIso: String?,
        idempotencyKey: String = IdempotencyKeys.newIdempotencyKey("expense"),
    ): ShopExpenseModel = withContext(Dispatchers.IO) {
        val payload = JSONObject()
            .put("amount", MoneyMath.roundUsd(amount))
            .put("currency", currency)
            .put("category", category.trim())
            .put("description", description.trim())
            .put("paidTo", paidTo?.trim()?.takeIf { it.isNotEmpty() })
            .put("referenceNumber", referenceNumber?.trim()?.takeIf { it.isNotEmpty() })
            .put("expenseDate", expenseDateIso?.takeIf { it.isNotBlank() })
        val req = requestBuilder("/api/expenses", idempotencyKey = idempotencyKey)
            .post(payload.toString().toRequestBody(jsonMedia))
            .build()
        JSONObject(executeJson(req)).toShopExpense()
    }

    suspend fun deleteShopExpense(id: Int): Unit = withContext(Dispatchers.IO) {
        executeJson(requestBuilder("/api/expenses/$id").delete().build())
    }

    // ─── Users CRUD ───────────────────────────────────────────────────────────

    suspend fun fetchUsers(): List<UserModel> = withContext(Dispatchers.IO) {
        val arr = JSONArray(executeJson(requestBuilder("/api/users").get().build()))
        List(arr.length()) { i -> arr.getJSONObject(i).toUser() }
    }

    suspend fun createUser(username: String, password: String, fullName: String, role: String): UserModel = withContext(Dispatchers.IO) {
        val payload = JSONObject()
            .put("username", username.trim())
            .put("password", password)
            .put("fullName", fullName.trim())
            .put("role", role)
        JSONObject(executeJson(requestBuilder("/api/users").post(payload.toString().toRequestBody(jsonMedia)).build())).toUser()
    }

    suspend fun updateUser(id: Int, fullName: String, role: String): UserModel = withContext(Dispatchers.IO) {
        val payload = JSONObject().put("fullName", fullName.trim()).put("role", role)
        JSONObject(executeJson(requestBuilder("/api/users/$id").put(payload.toString().toRequestBody(jsonMedia)).build())).toUser()
    }

    suspend fun resetUserPassword(id: Int, newPassword: String): Unit = withContext(Dispatchers.IO) {
        val payload = JSONObject().put("newPassword", newPassword)
        executeJson(requestBuilder("/api/users/$id/reset-password").post(payload.toString().toRequestBody(jsonMedia)).build())
    }

    suspend fun deleteUser(id: Int): Unit = withContext(Dispatchers.IO) {
        executeJson(requestBuilder("/api/users/$id").delete().build())
    }

    // ─── Reports & Backups ────────────────────────────────────────────────────

    suspend fun fetchReportSummary(fromIso: String, toIso: String): ReportSummaryModel = withContext(Dispatchers.IO) {
        val o = JSONObject(
            executeJson(
                requestBuilder("/api/reports/summary?from=${encodeParam(fromIso)}&to=${encodeParam(toIso)}")
                    .get()
                    .build(),
            ),
        )
        ReportSummaryModel(
            fromDate = PosFormatters.parseIsoDate(o.optString("fromDate")),
            toDate = PosFormatters.parseIsoDate(o.optString("toDate")),
            invoicesCount = o.optInt("invoicesCount"),
            purchasesCount = o.optInt("purchasesCount"),
            totalSales = o.optFiniteDouble("totalSales"),
            totalDiscount = o.optFiniteDouble("totalDiscount"),
            totalProfit = o.optFiniteDouble("totalProfit"),
            totalPurchases = o.optFiniteDouble("totalPurchases"),
            totalExpenses = o.optFiniteDouble("totalExpenses"),
            totalIncome = o.optFiniteDouble("totalOtherIncome"),
            netCashFlow = o.optFiniteDouble("netCashFlow"),
            marginPercent = o.optFiniteDouble("marginPercent"),
            totalCustomerDebt = o.optFiniteDouble("totalCustomerDebt"),
            totalSupplierDebt = o.optFiniteDouble("totalSupplierDebt"),
            topProducts = o.optJSONArray("topSellingProducts").toProductQtyPoints(),
            categorySales = o.optJSONArray("categorySales").toNameValuePoints(),
        )
    }

    suspend fun fetchBackups(): List<BackupRecord> = withContext(Dispatchers.IO) {
        val arr = JSONArray(executeJson(requestBuilder("/api/backups").get().build()))
        List(arr.length()) { i -> arr.getJSONObject(i).toBackup() }
    }

    suspend fun createBackup(description: String): BackupRecord = withContext(Dispatchers.IO) {
        val payload = JSONObject().put("description", description.trim())
        JSONObject(executeJson(requestBuilder("/api/backups").post(payload.toString().toRequestBody(jsonMedia)).build())).toBackup()
    }

    suspend fun deleteBackup(id: Int): Unit = withContext(Dispatchers.IO) {
        executeJson(requestBuilder("/api/backups/$id").delete().build())
    }

    // ─── Mappers ──────────────────────────────────────────────────────────────

    private fun JSONObject.toUser(): UserModel = UserModel(
        id = optInt("id"),
        username = optString("username"),
        fullName = optString("fullName"),
        role = optString("role"),
    )

    private fun JSONObject.toCategory(): CategoryModel = CategoryModel(
        id = optInt("id"),
        name = optString("name"),
        productCount = optInt("productCount"),
    )

    private fun JSONObject.toProduct(): ProductModel = ProductModel(
        id = optInt("id"),
        name = optString("name"),
        categoryId = optInt("categoryId"),
        categoryName = optString("categoryName"),
        purchasePrice = optFiniteDouble("purchasePrice"),
        salePrice = optFiniteDouble("salePrice"),
        modelNumber = if (isNull("modelNumber")) null else optString("modelNumber"),
        quantity = optInt("quantity"),
    )

    private fun JSONObject.toSaleRecord(): SaleRecord {
        val itemsArr = optJSONArray("items")
        val items = if (itemsArr == null) emptyList() else List(itemsArr.length()) { i ->
            val itObj = itemsArr.getJSONObject(i)
            SaleItemDetail(
                productId = itObj.optInt("productId"),
                productName = itObj.optString("productName"),
                quantity = itObj.optInt("quantity"),
                unitPrice = itObj.optFiniteDouble("unitPrice"),
                totalPrice = itObj.optFiniteDouble("totalPrice"),
                discountAmount = itObj.optFiniteDouble("discountAmount", 0.0),
                originalSypUnitPrice = itObj.optNullableFiniteDouble("originalSYPUnitPrice"),
                originalSypTotalPrice = itObj.optNullableFiniteDouble("originalSYPTotalPrice"),
                originalSypDiscountAmount = itObj.optNullableFiniteDouble("originalSYPDiscountAmount"),
            )
        }
        return SaleRecord(
            id = optInt("id"),
            invoiceNumber = optString("invoiceNumber"),
            date = PosFormatters.parseIsoDate(optString("date")),
            totalAmount = optFiniteDouble("totalAmount"),
            discount = optFiniteDouble("discount"),
            profit = optFiniteDouble("profit"),
            currency = optString("invoiceCurrency", "USD"),
            exchangeRateAtSale = optNullableFiniteDouble("exchangeRateAtSale"),
            originalSypTotal = optNullableFiniteDouble("originalSYPTotal"),
            customerName = if (isNull("customerName")) null else optString("customerName"),
            customerPhone = if (isNull("customerPhone")) null else optString("customerPhone"),
            itemsCount = optInt("itemsCount", items.size),
            items = items,
        )
    }

    private fun JSONObject.toPurchase(): PurchaseRecord {
        val itemsArr = optJSONArray("items")
        val items = if (itemsArr == null) emptyList() else List(itemsArr.length()) { i ->
            val o = itemsArr.getJSONObject(i)
            PurchaseItemModel(
                productId = o.optInt("productId"),
                productName = o.optString("productName"),
                quantity = o.optInt("quantity"),
                unitPrice = o.optFiniteDouble("unitPrice"),
                totalPrice = o.optFiniteDouble("totalPrice"),
            )
        }
        return PurchaseRecord(
            id = optInt("id"),
            date = PosFormatters.parseIsoDate(optString("date")),
            supplierId = optInt("supplierId"),
            supplierName = optString("supplierName"),
            totalAmount = optFiniteDouble("totalAmount"),
            paidAmount = optFiniteDouble("paidAmount"),
            debt = optFiniteDouble("debt"),
            isPaid = optBoolean("isPaid", false),
            itemsCount = optInt("itemsCount", items.size),
            items = items,
        )
    }

    private fun JSONObject.toPartner(): PartnerModel = PartnerModel(
        id = optInt("id"),
        name = optString("name"),
        contactInfo = optString("contactInfo"),
        totalDebt = optFiniteDouble("totalDebt"),
    )

    private fun JSONObject.toCashTx(): CashTransactionModel = CashTransactionModel(
        id = optInt("id"),
        date = PosFormatters.parseIsoDate(optString("date")),
        type = optString("type", "Income"),
        amountUsd = optFiniteDouble("amount"),
        currency = optString("currency", "USD"),
        originalAmount = optFiniteDouble("originalAmount"),
        description = optString("description"),
        expenseCategory = if (isNull("expenseCategory")) null else optString("expenseCategory").takeIf { it.isNotBlank() },
        paidTo = if (isNull("paidTo")) null else optString("paidTo").takeIf { it.isNotBlank() },
        referenceNumber = if (isNull("referenceNumber")) null else optString("referenceNumber").takeIf { it.isNotBlank() },
        recordedByName = if (isNull("recordedByName")) null else optString("recordedByName").takeIf { it.isNotBlank() },
        exchangeRateAtTransaction = optNullableFiniteDouble("exchangeRateAtTransaction"),
    )

    private fun JSONObject.toShopExpense(): ShopExpenseModel = ShopExpenseModel(
        id = optInt("id"),
        date = PosFormatters.parseIsoDate(optString("date")),
        amountUsd = optFiniteDouble("amountUsd"),
        originalAmount = optFiniteDouble("originalAmount"),
        currency = optString("currency", "USD"),
        exchangeRateAtTransaction = optNullableFiniteDouble("exchangeRateAtTransaction"),
        category = optString("expenseCategory", "أخرى"),
        description = optString("description"),
        paidTo = if (isNull("paidTo")) null else optString("paidTo").takeIf { it.isNotBlank() },
        referenceNumber = if (isNull("referenceNumber")) null else optString("referenceNumber").takeIf { it.isNotBlank() },
        recordedByName = if (isNull("recordedByName")) null else optString("recordedByName").takeIf { it.isNotBlank() },
    )

    private fun JSONObject.toBackup(): BackupRecord = BackupRecord(
        id = optInt("id"),
        fileName = optString("fileName"),
        filePath = optString("filePath"),
        fileSize = optLong("fileSize"),
        backupType = optString("backupType", "Manual"),
        status = optString("status", "Completed"),
        description = optString("description"),
        createdAt = PosFormatters.parseIsoDate(optString("createdAt")),
        createdBy = optString("createdBy"),
        errorMessage = if (isNull("errorMessage")) null else optString("errorMessage"),
    )

    private fun JSONArray?.toChartPoints(labelKey: String): List<ChartPoint> {
        if (this == null) return emptyList()
        return List(length()) { i ->
            val o = getJSONObject(i)
            ChartPoint(o.optString(labelKey), o.optFiniteDouble("sales"), o.optFiniteDouble("profit"))
        }
    }

    private fun JSONArray?.toNameValuePoints(): List<NameValuePoint> {
        if (this == null) return emptyList()
        return List(length()) { i ->
            val o = getJSONObject(i)
            NameValuePoint(o.optString("name"), o.optFiniteDouble("value"))
        }
    }

    private fun JSONArray?.toProductQtyPoints(): List<NameValuePoint> {
        if (this == null) return emptyList()
        return List(length()) { i ->
            val o = getJSONObject(i)
            NameValuePoint(o.optString("name"), o.optFiniteDouble("quantity"))
        }
    }

    // ─── Smart Advisor (Strictly Read-Only Bridge) ───────────────────────────

    suspend fun fetchAdvisorStatus(): com.hassani.electricalpos.electrical_pos_mobile.core.AdvisorServerStatus =
        withContext(Dispatchers.IO) {
            val req = requestBuilder("/api/advisor/status").get().build()
            val obj = JSONObject(executeJson(req))
            com.hassani.electricalpos.electrical_pos_mobile.core.AdvisorServerStatus(
                provider = obj.optString("provider", "Local"),
                llmConfigured = obj.optBoolean("llmConfigured", false),
                model = obj.optString("model", "deterministic-sql-engine"),
                privacyMode = obj.optString("privacyMode", "local-only"),
                dailyRequestsUsed = obj.optInt("dailyRequestsUsed", 0),
                dailyLimit = obj.optInt("dailyLimit", 0),
                cacheMinutes = obj.optInt("cacheMinutes", 5),
                readOnly = obj.optBoolean("readOnly", true),
                message = obj.optString("message"),
                reachable = true,
            )
        }

    suspend fun askAdvisor(
        question: String,
        currency: String,
    ): com.hassani.electricalpos.electrical_pos_mobile.core.AdvisorAnswer =
        withContext(Dispatchers.IO) {
            val bodyJson = JSONObject()
                .put("question", question.take(500))
                .put("currency", currency)
                .toString()
            val req = requestBuilder("/api/advisor/ask")
                .post(bodyJson.toRequestBody(jsonMedia))
                .build()
            val obj = JSONObject(executeJson(req))
            val metricsArr = obj.optJSONArray("metrics")
            val metrics = if (metricsArr != null) {
                List(metricsArr.length()) { i ->
                    val m = metricsArr.getJSONObject(i)
                    com.hassani.electricalpos.electrical_pos_mobile.core.AdvisorMetricPill(
                        label = m.optString("label"),
                        value = m.optString("value"),
                        tone = m.optString("tone", "neutral"),
                    )
                }
            } else emptyList()

            val followArr = obj.optJSONArray("suggestedFollowUps")
            val followUps = if (followArr != null) {
                List(followArr.length()) { i -> followArr.optString(i) }.filter { it.isNotBlank() }
            } else emptyList()

            com.hassani.electricalpos.electrical_pos_mobile.core.AdvisorAnswer(
                question = obj.optString("question", question),
                source = obj.optString("source", "local_verified"),
                provider = obj.optString("provider", "محرك SQL Server الحتمي"),
                headline = obj.optString("headline"),
                answer = obj.optString("answer"),
                disclaimer = obj.optString("disclaimer"),
                metrics = metrics,
                suggestedFollowUps = followUps,
                fallbackNote = if (obj.isNull("fallbackNote")) null else obj.optString("fallbackNote").takeIf { it.isNotBlank() },
            )
        }
}
