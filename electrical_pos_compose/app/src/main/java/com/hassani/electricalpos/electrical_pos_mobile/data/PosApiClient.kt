package com.hassani.electricalpos.electrical_pos_mobile.data

import com.hassani.electricalpos.electrical_pos_mobile.core.PosFormatters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

class PosApiException(message: String) : IOException(message)

class PosApiClient(initialBaseUrl: String) {
    private val jsonMedia = "application/json; charset=utf-8".toMediaType()
    private val client = OkHttpClient.Builder()
        .connectTimeout(7, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .build()

    @Volatile
    var baseUrl: String = normalize(initialBaseUrl)
        private set

    @Volatile
    var token: String? = null

    fun updateBaseUrl(url: String) {
        baseUrl = normalize(url)
    }

    private fun normalize(url: String): String = url.trim().trimEnd('/')

    private fun requestBuilder(path: String): Request.Builder {
        val builder = Request.Builder().url("$baseUrl$path")
        token?.takeIf { it.isNotBlank() }?.let {
            builder.addHeader("Authorization", "Bearer $it")
        }
        return builder
    }

    private fun executeJson(request: Request): String {
        client.newCall(request).execute().use { response ->
            val body = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                val msg = try {
                    JSONObject(body).optString("message").ifBlank { "خطأ من السيرفر (${response.code})" }
                } catch (_: Exception) {
                    "خطأ من السيرفر (${response.code})"
                }
                throw PosApiException(msg)
            }
            return body
        }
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
            val hint = if (baseUrl.contains("100.") || baseUrl.contains(".ts.net")) {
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
        val obj = JSONObject(executeJson(req))
        val jwt = obj.optString("token")
        token = jwt
        jwt to obj.getJSONObject("user").toUser()
    }

    suspend fun fetchDashboard(year: Int? = null): DashboardData = withContext(Dispatchers.IO) {
        val path = if (year != null) "/api/dashboard?year=$year" else "/api/dashboard"
        val obj = JSONObject(executeJson(requestBuilder(path).get().build()))
        val sum = obj.getJSONObject("summary")
        DashboardData(
            selectedYear = obj.optInt("selectedYear"),
            todaySales = sum.optDouble("todaySales"),
            todayProfit = sum.optDouble("todayProfit"),
            todaySalesCount = sum.optInt("todaySalesCount"),
            weekSales = sum.optDouble("weekSales"),
            weekProfit = sum.optDouble("weekProfit"),
            monthSales = sum.optDouble("monthSales"),
            monthProfit = sum.optDouble("monthProfit"),
            monthExpenses = sum.optDouble("monthExpenses"),
            totalProducts = sum.optInt("totalProducts"),
            totalCustomers = sum.optInt("totalCustomers"),
            lowStockCount = sum.optInt("lowStockCount"),
            outOfStockCount = sum.optInt("outOfStockCount"),
            activeExchangeRate = sum.optDouble("activeExchangeRate"),
            last7Days = obj.optJSONArray("last7DaysSales").toChartPoints("dayName"),
            monthlySales = obj.optJSONArray("monthlySales").toChartPoints("monthName"),
            categorySales = obj.optJSONArray("categorySales").toNameValuePoints(),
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
        if (obj.has("usdToSYP")) obj.optDouble("usdToSYP") else obj.optDouble("USDToSYP")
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
    ): SaleRecord = withContext(Dispatchers.IO) {
        val isSyp = currency.equals("SYP", ignoreCase = true)
        val itemsArr = JSONArray()
        items.forEach { line ->
            val unitPriceForApi = if (isSyp && rate > 0) line.unitPriceUsd * rate else line.unitPriceUsd
            itemsArr.put(
                JSONObject()
                    .put("productId", line.product.id)
                    .put("quantity", line.quantity)
                    .put("unitPrice", unitPriceForApi)
                    .put("discountAmount", line.discountInCurrency.coerceAtLeast(0.0)),
            )
        }
        val payload = JSONObject()
            .put("items", itemsArr)
            .put("discount", discount)
            .put("invoiceCurrency", currency)
            .put("customerName", customerName?.trim()?.takeIf { it.isNotEmpty() })
            .put("customerPhone", customerPhone?.trim()?.takeIf { it.isNotEmpty() })
        val body = executeJson(requestBuilder("/api/sales").post(payload.toString().toRequestBody(jsonMedia)).build())
        JSONObject(body).toSaleRecord()
    }

    suspend fun fetchSales(take: Int = 60): List<SaleRecord> = withContext(Dispatchers.IO) {
        val arr = JSONArray(executeJson(requestBuilder("/api/sales?take=$take").get().build()))
        List(arr.length()) { i -> arr.getJSONObject(i).toSaleRecord() }
    }

    suspend fun deleteSale(id: Int): Unit = withContext(Dispatchers.IO) {
        executeJson(requestBuilder("/api/sales/$id").delete().build())
    }

    suspend fun recordSalePayment(saleId: Int, amount: Double, currency: String, method: String): CustomerPaymentModel = withContext(Dispatchers.IO) {
        val payload = JSONObject()
            .put("amount", amount)
            .put("currency", currency)
            .put("paymentMethod", method)
        val o = JSONObject(executeJson(requestBuilder("/api/sales/$saleId/payments").post(payload.toString().toRequestBody(jsonMedia)).build()))
        CustomerPaymentModel(
            id = o.optInt("id"),
            saleId = o.optInt("saleId"),
            originalAmount = o.optDouble("originalAmount"),
            currency = o.optString("paymentCurrency", currency),
            exchangeRateAtPayment = o.optDouble("exchangeRateAtPayment"),
            amountInUsd = o.optDouble("amountInUSD"),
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
    ): PurchaseRecord = withContext(Dispatchers.IO) {
        val arr = JSONArray()
        items.forEach {
            arr.put(JSONObject().put("productId", it.productId).put("quantity", it.quantity).put("unitPrice", it.unitPrice))
        }
        val payload = JSONObject()
            .put("supplierId", supplierId)
            .put("items", arr)
            .put("paidAmount", paidAmount)
        JSONObject(executeJson(requestBuilder("/api/purchases").post(payload.toString().toRequestBody(jsonMedia)).build())).toPurchase()
    }

    suspend fun payPurchaseDebt(purchaseId: Int, amount: Double, currency: String, notes: String?): PurchaseRecord = withContext(Dispatchers.IO) {
        val payload = JSONObject()
            .put("amount", amount)
            .put("currency", currency)
            .put("notes", notes?.trim()?.takeIf { it.isNotEmpty() })
        JSONObject(executeJson(requestBuilder("/api/purchases/$purchaseId/pay").post(payload.toString().toRequestBody(jsonMedia)).build())).toPurchase()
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
        val payload = JSONObject().put("name", name.trim()).put("contactInfo", contactInfo.trim()).put("totalDebt", totalDebt)
        JSONObject(executeJson(requestBuilder("/api/customers").post(payload.toString().toRequestBody(jsonMedia)).build())).toPartner()
    }

    suspend fun updateCustomer(id: Int, name: String, contactInfo: String, totalDebt: Double): PartnerModel = withContext(Dispatchers.IO) {
        val payload = JSONObject().put("name", name.trim()).put("contactInfo", contactInfo.trim()).put("totalDebt", totalDebt)
        JSONObject(executeJson(requestBuilder("/api/customers/$id").put(payload.toString().toRequestBody(jsonMedia)).build())).toPartner()
    }

    suspend fun deleteCustomer(id: Int): Unit = withContext(Dispatchers.IO) {
        executeJson(requestBuilder("/api/customers/$id").delete().build())
    }

    suspend fun payCustomerDebt(id: Int, amount: Double, currency: String, notes: String?): PartnerModel = withContext(Dispatchers.IO) {
        val payload = JSONObject().put("amount", amount).put("currency", currency).put("notes", notes)
        JSONObject(executeJson(requestBuilder("/api/customers/$id/pay-debt").post(payload.toString().toRequestBody(jsonMedia)).build())).toPartner()
    }

    suspend fun fetchSuppliers(): List<PartnerModel> = withContext(Dispatchers.IO) {
        val arr = JSONArray(executeJson(requestBuilder("/api/suppliers").get().build()))
        List(arr.length()) { i -> arr.getJSONObject(i).toPartner() }
    }

    suspend fun createSupplier(name: String, contactInfo: String, totalDebt: Double): PartnerModel = withContext(Dispatchers.IO) {
        val payload = JSONObject().put("name", name.trim()).put("contactInfo", contactInfo.trim()).put("totalDebt", totalDebt)
        JSONObject(executeJson(requestBuilder("/api/suppliers").post(payload.toString().toRequestBody(jsonMedia)).build())).toPartner()
    }

    suspend fun updateSupplier(id: Int, name: String, contactInfo: String, totalDebt: Double): PartnerModel = withContext(Dispatchers.IO) {
        val payload = JSONObject().put("name", name.trim()).put("contactInfo", contactInfo.trim()).put("totalDebt", totalDebt)
        JSONObject(executeJson(requestBuilder("/api/suppliers/$id").put(payload.toString().toRequestBody(jsonMedia)).build())).toPartner()
    }

    suspend fun deleteSupplier(id: Int): Unit = withContext(Dispatchers.IO) {
        executeJson(requestBuilder("/api/suppliers/$id").delete().build())
    }

    suspend fun paySupplierDebt(id: Int, amount: Double, currency: String, notes: String?): PartnerModel = withContext(Dispatchers.IO) {
        val payload = JSONObject().put("amount", amount).put("currency", currency).put("notes", notes)
        JSONObject(executeJson(requestBuilder("/api/suppliers/$id/pay-debt").post(payload.toString().toRequestBody(jsonMedia)).build())).toPartner()
    }

    // ─── Cashbook CRUD ────────────────────────────────────────────────────────

    suspend fun fetchCashTransactions(take: Int = 80): List<CashTransactionModel> = withContext(Dispatchers.IO) {
        val arr = JSONArray(executeJson(requestBuilder("/api/cash?take=$take").get().build()))
        List(arr.length()) { i -> arr.getJSONObject(i).toCashTx() }
    }

    suspend fun addCashTransaction(type: String, amount: Double, currency: String, description: String): CashTransactionModel = withContext(Dispatchers.IO) {
        val payload = JSONObject()
            .put("type", type)
            .put("amount", amount)
            .put("currency", currency)
            .put("description", description.trim())
        JSONObject(executeJson(requestBuilder("/api/cash").post(payload.toString().toRequestBody(jsonMedia)).build())).toCashTx()
    }

    suspend fun updateCashTransaction(id: Int, type: String, amount: Double, currency: String, description: String): CashTransactionModel = withContext(Dispatchers.IO) {
        val payload = JSONObject()
            .put("type", type)
            .put("amount", amount)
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
        startDateIso?.takeIf { it.isNotBlank() }?.let { params.add("startDate=$it") }
        endDateIso?.takeIf { it.isNotBlank() }?.let { params.add("endDate=$it") }
        category?.takeIf { it.isNotBlank() }?.let {
            params.add("category=${java.net.URLEncoder.encode(it, "UTF-8")}")
        }
        val arr = JSONArray(executeJson(requestBuilder("/api/expenses?${params.joinToString("&")}").get().build()))
        List(arr.length()) { i -> arr.getJSONObject(i).toShopExpense() }
    }

    suspend fun fetchShopExpensesSummary(
        startDateIso: String? = null,
        endDateIso: String? = null,
    ): ShopExpensesSummaryModel = withContext(Dispatchers.IO) {
        val params = mutableListOf<String>()
        startDateIso?.takeIf { it.isNotBlank() }?.let { params.add("startDate=$it") }
        endDateIso?.takeIf { it.isNotBlank() }?.let { params.add("endDate=$it") }
        val suffix = if (params.isEmpty()) "" else "?${params.joinToString("&")}"
        val o = JSONObject(executeJson(requestBuilder("/api/expenses/summary$suffix").get().build()))
        ShopExpensesSummaryModel(
            currentBalanceUsd = o.optDouble("currentBalanceUsd"),
            todayExpensesUsd = o.optDouble("todayExpensesUsd"),
            todayExpensesSyp = o.optDouble("todayExpensesSyp"),
            monthExpensesUsd = o.optDouble("monthExpensesUsd"),
            monthExpensesSyp = o.optDouble("monthExpensesSyp"),
            filteredExpensesUsd = o.optDouble("filteredExpensesUsd"),
            filteredExpensesSyp = o.optDouble("filteredExpensesSyp"),
            activeExchangeRate = o.optDouble("activeExchangeRate"),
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
    ): ShopExpenseModel = withContext(Dispatchers.IO) {
        val payload = JSONObject()
            .put("amount", amount)
            .put("currency", currency)
            .put("category", category.trim())
            .put("description", description.trim())
            .put("paidTo", paidTo?.trim()?.takeIf { it.isNotEmpty() })
            .put("referenceNumber", referenceNumber?.trim()?.takeIf { it.isNotEmpty() })
            .put("expenseDate", expenseDateIso?.takeIf { it.isNotBlank() })
        JSONObject(executeJson(requestBuilder("/api/expenses").post(payload.toString().toRequestBody(jsonMedia)).build())).toShopExpense()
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
        val o = JSONObject(executeJson(requestBuilder("/api/reports/summary?from=$fromIso&to=$toIso").get().build()))
        ReportSummaryModel(
            fromDate = PosFormatters.parseIsoDate(o.optString("fromDate")),
            toDate = PosFormatters.parseIsoDate(o.optString("toDate")),
            invoicesCount = o.optInt("invoicesCount"),
            purchasesCount = o.optInt("purchasesCount"),
            totalSales = o.optDouble("totalSales"),
            totalDiscount = o.optDouble("totalDiscount"),
            totalProfit = o.optDouble("totalProfit"),
            totalPurchases = o.optDouble("totalPurchases"),
            totalExpenses = o.optDouble("totalExpenses"),
            totalIncome = o.optDouble("totalOtherIncome"),
            netCashFlow = o.optDouble("netCashFlow"),
            marginPercent = o.optDouble("marginPercent"),
            totalCustomerDebt = o.optDouble("totalCustomerDebt"),
            totalSupplierDebt = o.optDouble("totalSupplierDebt"),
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
        purchasePrice = optDouble("purchasePrice"),
        salePrice = optDouble("salePrice"),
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
                unitPrice = itObj.optDouble("unitPrice"),
                totalPrice = itObj.optDouble("totalPrice"),
                discountAmount = itObj.optDouble("discountAmount", 0.0),
                originalSypUnitPrice = if (itObj.isNull("originalSYPUnitPrice")) null else itObj.optDouble("originalSYPUnitPrice"),
                originalSypTotalPrice = if (itObj.isNull("originalSYPTotalPrice")) null else itObj.optDouble("originalSYPTotalPrice"),
                originalSypDiscountAmount = if (itObj.isNull("originalSYPDiscountAmount")) null else itObj.optDouble("originalSYPDiscountAmount"),
            )
        }
        return SaleRecord(
            id = optInt("id"),
            invoiceNumber = optString("invoiceNumber"),
            date = PosFormatters.parseIsoDate(optString("date")),
            totalAmount = optDouble("totalAmount"),
            discount = optDouble("discount"),
            profit = optDouble("profit"),
            currency = optString("invoiceCurrency", "USD"),
            exchangeRateAtSale = if (isNull("exchangeRateAtSale")) null else optDouble("exchangeRateAtSale"),
            originalSypTotal = if (isNull("originalSYPTotal")) null else optDouble("originalSYPTotal"),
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
                unitPrice = o.optDouble("unitPrice"),
                totalPrice = o.optDouble("totalPrice"),
            )
        }
        return PurchaseRecord(
            id = optInt("id"),
            date = PosFormatters.parseIsoDate(optString("date")),
            supplierId = optInt("supplierId"),
            supplierName = optString("supplierName"),
            totalAmount = optDouble("totalAmount"),
            paidAmount = optDouble("paidAmount"),
            debt = optDouble("debt"),
            isPaid = optBoolean("isPaid", false),
            itemsCount = optInt("itemsCount", items.size),
            items = items,
        )
    }

    private fun JSONObject.toPartner(): PartnerModel = PartnerModel(
        id = optInt("id"),
        name = optString("name"),
        contactInfo = optString("contactInfo"),
        totalDebt = optDouble("totalDebt"),
    )

    private fun JSONObject.toCashTx(): CashTransactionModel = CashTransactionModel(
        id = optInt("id"),
        date = PosFormatters.parseIsoDate(optString("date")),
        type = optString("type", "Income"),
        amountUsd = optDouble("amount"),
        currency = optString("currency", "USD"),
        originalAmount = optDouble("originalAmount"),
        description = optString("description"),
        expenseCategory = if (isNull("expenseCategory")) null else optString("expenseCategory").takeIf { it.isNotBlank() },
        paidTo = if (isNull("paidTo")) null else optString("paidTo").takeIf { it.isNotBlank() },
        referenceNumber = if (isNull("referenceNumber")) null else optString("referenceNumber").takeIf { it.isNotBlank() },
        recordedByName = if (isNull("recordedByName")) null else optString("recordedByName").takeIf { it.isNotBlank() },
        exchangeRateAtTransaction = if (isNull("exchangeRateAtTransaction")) null else optDouble("exchangeRateAtTransaction"),
    )

    private fun JSONObject.toShopExpense(): ShopExpenseModel = ShopExpenseModel(
        id = optInt("id"),
        date = PosFormatters.parseIsoDate(optString("date")),
        amountUsd = optDouble("amountUsd"),
        originalAmount = optDouble("originalAmount"),
        currency = optString("currency", "USD"),
        exchangeRateAtTransaction = if (isNull("exchangeRateAtTransaction")) null else optDouble("exchangeRateAtTransaction"),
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
            ChartPoint(o.optString(labelKey), o.optDouble("sales"), o.optDouble("profit"))
        }
    }

    private fun JSONArray?.toNameValuePoints(): List<NameValuePoint> {
        if (this == null) return emptyList()
        return List(length()) { i ->
            val o = getJSONObject(i)
            NameValuePoint(o.optString("name"), o.optDouble("value"))
        }
    }

    private fun JSONArray?.toProductQtyPoints(): List<NameValuePoint> {
        if (this == null) return emptyList()
        return List(length()) { i ->
            val o = getJSONObject(i)
            NameValuePoint(o.optString("name"), o.optDouble("quantity"))
        }
    }
}
