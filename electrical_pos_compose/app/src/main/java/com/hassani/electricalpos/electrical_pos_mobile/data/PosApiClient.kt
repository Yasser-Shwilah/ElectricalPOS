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
        .readTimeout(12, TimeUnit.SECONDS)
        .writeTimeout(12, TimeUnit.SECONDS)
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

    suspend fun checkHealth(): Boolean = withContext(Dispatchers.IO) {
        try {
            val req = requestBuilder("/api/health").get().build()
            client.newCall(req).execute().use { it.isSuccessful }
        } catch (_: Exception) {
            false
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
        val u = obj.getJSONObject("user")
        val user = UserModel(
            id = u.optInt("id"),
            username = u.optString("username"),
            fullName = u.optString("fullName"),
            role = u.optString("role"),
        )
        jwt to user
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

    suspend fun fetchCategories(): List<CategoryModel> = withContext(Dispatchers.IO) {
        val arr = JSONArray(executeJson(requestBuilder("/api/categories").get().build()))
        List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            CategoryModel(o.optInt("id"), o.optString("name"), o.optInt("productCount"))
        }
    }

    suspend fun fetchProducts(): List<ProductModel> = withContext(Dispatchers.IO) {
        val arr = JSONArray(executeJson(requestBuilder("/api/products").get().build()))
        List(arr.length()) { i -> arr.getJSONObject(i).toProduct() }
    }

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

    suspend fun adjustStock(productId: Int, newQuantity: Int): ProductModel = withContext(Dispatchers.IO) {
        val payload = JSONObject()
            .put("productId", productId)
            .put("newQuantity", newQuantity)
            .put("reason", "جرد عبر تطبيق الأندرويد (Glasmio)")
        val body = executeJson(
            requestBuilder("/api/inventory/adjust")
                .post(payload.toString().toRequestBody(jsonMedia))
                .build(),
        )
        JSONObject(body).toProduct()
    }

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
            // SalesController expects unitPrice in the invoice's currency!
            val unitPriceForApi = if (isSyp && rate > 0) line.unitPriceUsd * rate else line.unitPriceUsd
            itemsArr.put(
                JSONObject()
                    .put("productId", line.product.id)
                    .put("quantity", line.quantity)
                    .put("unitPrice", unitPriceForApi),
            )
        }
        val payload = JSONObject()
            .put("items", itemsArr)
            .put("discount", discount)
            .put("invoiceCurrency", currency)
            .put("customerName", customerName?.trim()?.takeIf { it.isNotEmpty() })
            .put("customerPhone", customerPhone?.trim()?.takeIf { it.isNotEmpty() })
        val body = executeJson(
            requestBuilder("/api/sales")
                .post(payload.toString().toRequestBody(jsonMedia))
                .build(),
        )
        JSONObject(body).toSaleRecord()
    }

    suspend fun fetchSales(take: Int = 50): List<SaleRecord> = withContext(Dispatchers.IO) {
        val arr = JSONArray(executeJson(requestBuilder("/api/sales?take=$take").get().build()))
        List(arr.length()) { i -> arr.getJSONObject(i).toSaleRecord() }
    }

    suspend fun fetchCustomers(): List<PartnerModel> = withContext(Dispatchers.IO) {
        val arr = JSONArray(executeJson(requestBuilder("/api/customers").get().build()))
        List(arr.length()) { i -> arr.getJSONObject(i).toPartner() }
    }

    suspend fun fetchSuppliers(): List<PartnerModel> = withContext(Dispatchers.IO) {
        val arr = JSONArray(executeJson(requestBuilder("/api/suppliers").get().build()))
        List(arr.length()) { i -> arr.getJSONObject(i).toPartner() }
    }

    suspend fun fetchCashTransactions(take: Int = 60): List<CashTransactionModel> = withContext(Dispatchers.IO) {
        val arr = JSONArray(executeJson(requestBuilder("/api/cash?take=$take").get().build()))
        List(arr.length()) { i -> arr.getJSONObject(i).toCashTx() }
    }

    suspend fun addCashTransaction(
        type: String,
        amount: Double,
        currency: String,
        description: String,
    ): CashTransactionModel = withContext(Dispatchers.IO) {
        val payload = JSONObject()
            .put("type", type)
            .put("amount", amount)
            .put("currency", currency)
            .put("description", description.trim())
        val body = executeJson(
            requestBuilder("/api/cash")
                .post(payload.toString().toRequestBody(jsonMedia))
                .build(),
        )
        JSONObject(body).toCashTx()
    }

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
}
