package com.hassani.electricalpos.electrical_pos_mobile.data

import android.content.Context
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.hassani.electricalpos.electrical_pos_mobile.core.PosHaptics
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max
import kotlin.math.round

enum class AppTab {
    Dashboard,
    Catalog,
    Pos,
    More,
}

@Stable
class PosAppState(
    context: Context,
    private val scope: CoroutineScope,
) {
    private val prefs = PreferencesStore(context)
    val haptics = PosHaptics(context)
    val api = PosApiClient(prefs.load().serverUrl)

    var settings by mutableStateOf(prefs.load().also { haptics.enabled = it.hapticsEnabled })
        private set

    var isAuthenticated by mutableStateOf(false)
        private set
    var isDemoMode by mutableStateOf(false)
        private set
    var currentUser by mutableStateOf<UserModel?>(null)
        private set

    var activeTab by mutableStateOf(AppTab.Dashboard)

    var isLoading by mutableStateOf(false)
        private set
    var isRefreshing by mutableStateOf(false)
        private set
    var isSubmitting by mutableStateOf(false)
        private set
    var errorMessage by mutableStateOf<String?>(null)
    var toastMessage by mutableStateOf<String?>(null)

    var exchangeRate by mutableDoubleStateOf(DemoData.DEFAULT_EXCHANGE_RATE)
        private set
    var invoiceCurrency by mutableStateOf("USD")

    var dashboard by mutableStateOf<DashboardData?>(null)
        private set
    var productsRevision by androidx.compose.runtime.mutableIntStateOf(0)
        private set
    val categories = mutableStateListOf<CategoryModel>()
    val products = mutableStateListOf<ProductModel>()
    val invoices = mutableStateListOf<SaleRecord>()
    val customers = mutableStateListOf<PartnerModel>()
    val suppliers = mutableStateListOf<PartnerModel>()
    val cashTransactions = mutableStateListOf<CashTransactionModel>()
    val cart = mutableStateListOf<CartLine>()

    val isAdmin: Boolean
        get() = currentUser?.role.equals("Admin", ignoreCase = true)

    val cartItemsCount: Int
        get() = cart.sumOf { it.quantity }

    val cartSubtotalUsd: Double
        get() = cart.sumOf { it.lineTotalUsd }

    val lowStockProductsCount: Int
        get() = products.count { it.isLowStock || it.isOutOfStock }

    val cashBalanceUsd: Double
        get() = cashTransactions.sumOf { if (it.type.equals("Income", true)) it.amountUsd else -it.amountUsd }

    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        val next = transform(settings)
        settings = next
        haptics.enabled = next.hapticsEnabled
        prefs.save(next)
        api.updateBaseUrl(next.serverUrl)
    }

    fun showToast(message: String) {
        toastMessage = message
    }

    fun showToastAfter(message: String, delayMs: Long = 170L) {
        if (delayMs <= 0L) {
            toastMessage = message
            return
        }
        scope.launch {
            kotlinx.coroutines.delay(delayMs)
            toastMessage = message
        }
    }

    fun clearToast() {
        toastMessage = null
    }

    fun clearError() {
        errorMessage = null
    }

    suspend fun testConnection(url: String): Boolean {
        val prev = api.baseUrl
        api.updateBaseUrl(url)
        val ok = api.checkHealth()
        if (!ok) api.updateBaseUrl(prev)
        return ok
    }

    fun enterDemoMode() {
        isDemoMode = true
        isAuthenticated = true
        currentUser = DemoData.demoAdmin
        exchangeRate = DemoData.DEFAULT_EXCHANGE_RATE
        categories.clear()
        categories.addAll(DemoData.categories)
        products.clear()
        products.addAll(DemoData.createProducts())
        productsRevision++
        invoices.clear()
        invoices.addAll(DemoData.createInvoices())
        customers.clear()
        customers.addAll(DemoData.customers)
        suppliers.clear()
        suppliers.addAll(DemoData.suppliers)
        cashTransactions.clear()
        cashTransactions.addAll(DemoData.createCashTransactions())
        dashboard = DemoData.createDashboard(exchangeRate)
        cart.clear()
        activeTab = AppTab.Dashboard
        errorMessage = null
        haptics.success()
        showToast("تم الدخول إلى وضع التجربة (بيانات محاكية كاملة)")
    }

    suspend fun login(username: String, password: String): Boolean {
        if (username.isBlank() || password.isBlank()) {
            errorMessage = "يرجى إدخال اسم المستخدم وكلمة المرور"
            haptics.warning()
            return false
        }
        isLoading = true
        errorMessage = null
        return try {
            val (_, user) = api.login(username, password)
            currentUser = user
            isDemoMode = false
            isAuthenticated = true
            activeTab = AppTab.Dashboard
            haptics.success()
            refreshAll()
            true
        } catch (e: Exception) {
            errorMessage = e.message ?: "تعذر الاتصال بالسيرفر — تحقق من العنوان والشبكة"
            haptics.warning()
            false
        } finally {
            isLoading = false
        }
    }

    fun logout() {
        api.token = null
        isAuthenticated = false
        isDemoMode = false
        currentUser = null
        cart.clear()
        dashboard = null
        products.clear()
        categories.clear()
        invoices.clear()
        customers.clear()
        suppliers.clear()
        cashTransactions.clear()
        errorMessage = null
        activeTab = AppTab.Dashboard
    }

    fun refreshAllAsync() {
        scope.launch { refreshAll() }
    }

    suspend fun refreshAll() {
        if (isDemoMode) {
            isRefreshing = true
            dashboard = DemoData.createDashboard(exchangeRate).copy(
                totalProducts = products.size,
                lowStockCount = products.count { it.isLowStock },
                outOfStockCount = products.count { it.isOutOfStock },
            )
            isRefreshing = false
            return
        }
        isRefreshing = true
        errorMessage = null
        try {
            val dash = api.fetchDashboard()
            val cats = api.fetchCategories()
            val prods = api.fetchProducts()
            val rate = api.fetchActiveExchangeRate()
            val sales = api.fetchSales(50)

            dashboard = dash
            categories.clear(); categories.addAll(cats)
            products.clear(); products.addAll(prods)
            productsRevision++
            if (rate > 0) exchangeRate = rate
            invoices.clear(); invoices.addAll(sales)

            if (isAdmin) {
                runCatching { api.fetchCustomers() }.getOrNull()?.let {
                    customers.clear(); customers.addAll(it)
                }
                runCatching { api.fetchSuppliers() }.getOrNull()?.let {
                    suppliers.clear(); suppliers.addAll(it)
                }
                runCatching { api.fetchCashTransactions(60) }.getOrNull()?.let {
                    cashTransactions.clear(); cashTransactions.addAll(it)
                }
            }
        } catch (e: Exception) {
            errorMessage = e.message ?: "تعذر تحديث البيانات من السيرفر"
        } finally {
            isRefreshing = false
        }
    }

    fun addToCart(product: ProductModel) {
        if (product.quantity <= 0) {
            haptics.warning()
            showToast("المنتج غير متوفر حالياً في المخزون")
            return
        }
        val idx = cart.indexOfFirst { it.product.id == product.id }
        if (idx >= 0) {
            val line = cart[idx]
            if (line.quantity >= product.quantity) {
                haptics.warning()
                showToast("وصلت للحد الأقصى المتوفر (${product.quantity})")
                return
            }
            cart[idx] = line.copy(quantity = line.quantity + 1)
        } else {
            cart.add(CartLine(product = product, quantity = 1, unitPriceUsd = product.salePrice))
        }
        haptics.addItem()
        showToast("أُضيف ${product.name} إلى السلة")
    }

    fun updateCartQuantity(productId: Int, newQty: Int) {
        val idx = cart.indexOfFirst { it.product.id == productId }
        if (idx < 0) return
        if (newQty <= 0) {
            cart.removeAt(idx)
            haptics.tap()
            return
        }
        val line = cart[idx]
        val clamped = newQty.coerceAtMost(max(1, line.product.quantity))
        cart[idx] = line.copy(quantity = clamped)
        haptics.stepper()
    }

    fun clearCart() {
        cart.clear()
        haptics.tap()
    }

    suspend fun completeSale(
        discountInput: Double,
        customerName: String?,
        customerPhone: String?,
    ): SaleRecord? {
        if (cart.isEmpty()) return null
        val isSyp = invoiceCurrency.equals("SYP", ignoreCase = true)
        if (isSyp && exchangeRate <= 0) {
            haptics.warning()
            showToast("يرجى ضبط سعر الصرف أولاً قبل البيع بالليرة السورية")
            return null
        }

        isSubmitting = true
        return try {
            val safeDiscount = discountInput.coerceAtLeast(0.0)
            if (isDemoMode) {
                val discountUsd = if (isSyp) safeDiscount / exchangeRate else safeDiscount
                val subtotalUsd = cartSubtotalUsd
                val finalUsd = max(0.0, subtotalUsd - discountUsd)
                val costUsd = cart.sumOf { it.product.purchasePrice * it.quantity }
                val profitUsd = round((finalUsd - costUsd) * 100.0) / 100.0
                val dayStamp = SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())
                val invNumber = "INV-$dayStamp-${(1000 + invoices.size + 1)}"

                val soldDetails = cart.map {
                    SaleItemDetail(
                        productId = it.product.id,
                        productName = it.product.name,
                        quantity = it.quantity,
                        unitPrice = it.unitPriceUsd,
                        totalPrice = it.lineTotalUsd,
                    )
                }

                // Deduct stock in demo catalog
                cart.forEach { line ->
                    val pIdx = products.indexOfFirst { it.id == line.product.id }
                    if (pIdx >= 0) {
                        val p = products[pIdx]
                        products[pIdx] = p.copy(quantity = max(0, p.quantity - line.quantity))
                    }
                }
                productsRevision++

                val record = SaleRecord(
                    id = invoices.size + 1,
                    invoiceNumber = invNumber,
                    date = Date(),
                    totalAmount = finalUsd,
                    discount = discountUsd,
                    profit = profitUsd,
                    currency = invoiceCurrency,
                    exchangeRateAtSale = exchangeRate,
                    originalSypTotal = if (isSyp) max(0.0, subtotalUsd * exchangeRate - safeDiscount) else null,
                    customerName = customerName?.trim()?.takeIf { it.isNotEmpty() } ?: "زبون نقدي",
                    customerPhone = customerPhone?.trim()?.takeIf { it.isNotEmpty() },
                    itemsCount = cart.size,
                    items = soldDetails,
                )
                invoices.add(0, record)
                cashTransactions.add(
                    0,
                    CashTransactionModel(
                        id = cashTransactions.size + 1,
                        date = Date(),
                        type = "Income",
                        amountUsd = finalUsd,
                        currency = invoiceCurrency,
                        originalAmount = if (isSyp) finalUsd * exchangeRate else finalUsd,
                        description = "مبيعات فاتورة $invNumber",
                    ),
                )
                dashboard?.let { d ->
                    dashboard = d.copy(
                        todaySales = d.todaySales + finalUsd,
                        todayProfit = d.todayProfit + profitUsd,
                        todaySalesCount = d.todaySalesCount + 1,
                        monthSales = d.monthSales + finalUsd,
                        monthProfit = d.monthProfit + profitUsd,
                        lowStockCount = products.count { it.isLowStock },
                        outOfStockCount = products.count { it.isOutOfStock },
                    )
                }
                cart.clear()
                haptics.success()
                record
            } else {
                val record = api.createSale(
                    items = cart.toList(),
                    discount = safeDiscount,
                    currency = invoiceCurrency,
                    rate = exchangeRate,
                    customerName = customerName,
                    customerPhone = customerPhone,
                )
                cart.clear()
                haptics.success()
                refreshAll()
                record
            }
        } catch (e: Exception) {
            haptics.warning()
            showToast(e.message ?: "فشل حفظ الفاتورة")
            null
        } finally {
            isSubmitting = false
        }
    }

    suspend fun adjustProductStock(productId: Int, newQuantity: Int, toastDelayMs: Long = 0L): Boolean {
        val safeQty = newQuantity.coerceAtLeast(0)
        return try {
            if (isDemoMode) {
                val idx = products.indexOfFirst { it.id == productId }
                if (idx >= 0) {
                    products[idx] = products[idx].copy(quantity = safeQty)
                    productsRevision++
                    dashboard = dashboard?.copy(
                        lowStockCount = products.count { it.isLowStock },
                        outOfStockCount = products.count { it.isOutOfStock },
                    )
                }
                haptics.success()
                showToastAfter("تم تحديث الكمية بنجاح", toastDelayMs)
                true
            } else {
                val updated = api.adjustStock(productId, safeQty)
                val idx = products.indexOfFirst { it.id == productId }
                if (idx >= 0) {
                    products[idx] = updated
                    productsRevision++
                }
                haptics.success()
                showToastAfter("تم تحديث المخزون في قاعدة البيانات", toastDelayMs)
                true
            }
        } catch (e: Exception) {
            haptics.warning()
            showToastAfter(e.message ?: "تعذر تحديث المخزون", toastDelayMs)
            false
        }
    }

    suspend fun saveExchangeRate(newRate: Double, toastDelayMs: Long = 0L): Boolean {
        if (newRate <= 0) {
            haptics.warning()
            showToast("سعر الصرف يجب أن يكون أكبر من صفر")
            return false
        }
        return try {
            if (!isDemoMode) {
                api.updateExchangeRate(newRate)
            }
            exchangeRate = newRate
            dashboard = dashboard?.copy(activeExchangeRate = newRate)
            haptics.success()
            showToastAfter("تم تحديث سعر الصرف إلى ${newRate.toLong()} ل.س", toastDelayMs)
            true
        } catch (e: Exception) {
            haptics.warning()
            showToastAfter(e.message ?: "فشل تحديث سعر الصرف", toastDelayMs)
            false
        }
    }

    suspend fun addCashEntry(type: String, amount: Double, currency: String, description: String): Boolean {
        if (amount <= 0) {
            haptics.warning()
            showToast("المبلغ يجب أن يكون أكبر من صفر")
            return false
        }
        return try {
            val isSyp = currency.equals("SYP", ignoreCase = true)
            if (isDemoMode) {
                val amountUsd = if (isSyp && exchangeRate > 0) amount / exchangeRate else amount
                val entry = CashTransactionModel(
                    id = cashTransactions.size + 1,
                    date = Date(),
                    type = type,
                    amountUsd = amountUsd,
                    currency = currency,
                    originalAmount = amount,
                    description = description.ifBlank { if (type == "Income") "إيراد نقدي" else "مصروف عام" },
                )
                cashTransactions.add(0, entry)
                if (type == "Expense") {
                    dashboard = dashboard?.copy(monthExpenses = (dashboard?.monthExpenses ?: 0.0) + amountUsd)
                }
            } else {
                val entry = api.addCashTransaction(type, amount, currency, description)
                cashTransactions.add(0, entry)
            }
            haptics.success()
            showToast("تم تسجيل الحركة المالية")
            true
        } catch (e: Exception) {
            haptics.warning()
            showToast(e.message ?: "تعذر تسجيل الحركة المالية")
            false
        }
    }
}
