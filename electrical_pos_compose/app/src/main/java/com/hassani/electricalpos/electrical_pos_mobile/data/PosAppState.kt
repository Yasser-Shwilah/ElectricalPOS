package com.hassani.electricalpos.electrical_pos_mobile.data

import android.content.Context
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.hassani.electricalpos.electrical_pos_mobile.core.PosHaptics
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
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
    var productsRevision by mutableIntStateOf(0)
        private set
    val categories = mutableStateListOf<CategoryModel>()
    val products = mutableStateListOf<ProductModel>()
    val invoices = mutableStateListOf<SaleRecord>()
    val purchases = mutableStateListOf<PurchaseRecord>()
    val stockMovements = mutableStateListOf<StockMovementModel>()
    val customers = mutableStateListOf<PartnerModel>()
    val suppliers = mutableStateListOf<PartnerModel>()
    val cashTransactions = mutableStateListOf<CashTransactionModel>()
    val shopExpenses = mutableStateListOf<ShopExpenseModel>()
    var shopExpensesSummary by mutableStateOf<ShopExpensesSummaryModel?>(null)
        private set
    val users = mutableStateListOf<UserModel>()
    val backups = mutableStateListOf<BackupRecord>()
    val cart = mutableStateListOf<CartLine>()

    var lastHealthCheck by mutableStateOf<HealthCheckResult?>(null)
        private set

    // Duplicate-submission protection for financial and state-mutating operations.
    private val inFlightKeys = mutableSetOf<String>()

    fun isActionInFlight(key: String): Boolean = inFlightKeys.contains(key)

    private inline fun <T> withSubmissionGuard(key: String, defaultOnDuplicate: T, block: () -> T): T {
        if (!inFlightKeys.add(key)) return defaultOnDuplicate
        return try {
            block()
        } finally {
            inFlightKeys.remove(key)
        }
    }

    val isAdmin: Boolean
        get() = currentUser?.role.equals("Admin", ignoreCase = true)

    val cartItemsCount: Int
        get() = cart.sumOf { it.quantity }

    val cartSubtotalUsd: Double
        get() = cart.sumOf { it.lineTotalUsd }

    val cartItemsDiscountUsd: Double
        get() = cart.sumOf { it.lineDiscountUsd(invoiceCurrency, exchangeRate) }

    val cartHasPerItemDiscounts: Boolean
        get() = cart.any { it.discountInCurrency > 0.0 }

    val lowStockProductsCount: Int
        get() = products.count { it.isLowStock || it.isOutOfStock }

    val cashBalanceUsd: Double
        get() = cashTransactions.sumOf { if (it.isIncome) it.amountUsd else -it.amountUsd }

    val totalCustomerDebtUsd: Double
        get() = customers.sumOf { it.totalDebt }

    val totalSupplierDebtUsd: Double
        get() = suppliers.sumOf { it.totalDebt }

    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        val raw = transform(settings)
        val activeUrl = raw.activeServerUrl
        val next = raw.copy(serverUrl = activeUrl)
        settings = next
        haptics.enabled = next.hapticsEnabled
        prefs.save(next)
        api.updateBaseUrl(activeUrl)
    }

    fun switchConnectionMode(mode: ConnectionMode) {
        updateSettings { it.copy(connectionMode = mode) }
        haptics.selection()
        lastHealthCheck = null
        showToast("تم التحويل إلى وضع ${mode.label}")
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
            delay(delayMs)
            toastMessage = message
        }
    }

    fun clearToast() {
        toastMessage = null
    }

    fun clearError() {
        errorMessage = null
    }

    suspend fun testConnection(url: String): Boolean = testConnectionDetailed(url).ok

    suspend fun testConnectionDetailed(url: String): HealthCheckResult {
        val prev = api.baseUrl
        api.updateBaseUrl(url)
        val result = api.checkHealthDetailed()
        lastHealthCheck = result
        if (!result.ok) api.updateBaseUrl(prev)
        return result
    }

    fun enterDemoMode() {
        isDemoMode = true
        isAuthenticated = true
        currentUser = DemoData.demoAdmin
        exchangeRate = DemoData.DEFAULT_EXCHANGE_RATE
        categories.clear(); categories.addAll(DemoData.categories)
        products.clear(); products.addAll(DemoData.createProducts())
        productsRevision++
        invoices.clear(); invoices.addAll(DemoData.createInvoices())
        purchases.clear(); purchases.addAll(DemoData.createPurchases())
        stockMovements.clear(); stockMovements.addAll(DemoData.createStockMovements())
        customers.clear(); customers.addAll(DemoData.customers)
        suppliers.clear(); suppliers.addAll(DemoData.suppliers)
        cashTransactions.clear(); cashTransactions.addAll(DemoData.createCashTransactions())
        shopExpenses.clear(); shopExpenses.addAll(DemoData.createShopExpenses())
        recomputeDemoShopExpensesSummary()
        users.clear(); users.addAll(DemoData.createUsers())
        backups.clear(); backups.addAll(DemoData.createBackups())
        dashboard = DemoData.createDashboard(exchangeRate)
        cart.clear()
        activeTab = AppTab.Dashboard
        errorMessage = null
        haptics.success()
        showToast("تم الدخول إلى وضع التجربة (كافة الوظائف مفعّلة)")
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
        purchases.clear()
        stockMovements.clear()
        customers.clear()
        suppliers.clear()
        cashTransactions.clear()
        shopExpenses.clear()
        shopExpensesSummary = null
        users.clear()
        backups.clear()
        errorMessage = null
        activeTab = AppTab.Dashboard
    }

    fun refreshAllAsync() {
        scope.launch { refreshAll() }
    }

    private fun refreshDemoDashboard() {
        dashboard = (dashboard ?: DemoData.createDashboard(exchangeRate)).copy(
            totalProducts = products.size,
            totalCustomers = customers.size,
            lowStockCount = products.count { it.isLowStock },
            outOfStockCount = products.count { it.isOutOfStock },
            activeExchangeRate = exchangeRate,
        )
    }

    private fun syncDemoCategoryCounts() {
        val updated = categories.map { c -> c.copy(productCount = products.count { it.categoryId == c.id }) }
        categories.clear()
        categories.addAll(updated)
    }

    suspend fun refreshAll() {
        if (isDemoMode) {
            isRefreshing = true
            syncDemoCategoryCounts()
            recomputeDemoShopExpensesSummary()
            refreshDemoDashboard()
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
            val sales = api.fetchSales(60)

            dashboard = dash
            categories.clear(); categories.addAll(cats)
            products.clear(); products.addAll(prods)
            productsRevision++
            if (rate > 0) exchangeRate = rate
            invoices.clear(); invoices.addAll(sales)
            runCatching { api.fetchStockMovements(take = 100) }.getOrNull()?.let {
                stockMovements.clear(); stockMovements.addAll(it)
            }

            if (isAdmin) {
                runCatching { api.fetchCustomers() }.getOrNull()?.let {
                    customers.clear(); customers.addAll(it)
                }
                runCatching { api.fetchSuppliers() }.getOrNull()?.let {
                    suppliers.clear(); suppliers.addAll(it)
                }
                runCatching { api.fetchCashTransactions(80) }.getOrNull()?.let {
                    cashTransactions.clear(); cashTransactions.addAll(it)
                }
                runCatching { api.fetchShopExpenses(take = 150) }.getOrNull()?.let {
                    shopExpenses.clear(); shopExpenses.addAll(it)
                }
                runCatching { api.fetchShopExpensesSummary() }.getOrNull()?.let {
                    shopExpensesSummary = it
                }
                runCatching { api.fetchPurchases(80) }.getOrNull()?.let {
                    purchases.clear(); purchases.addAll(it)
                }
                runCatching { api.fetchUsers() }.getOrNull()?.let {
                    users.clear(); users.addAll(it)
                }
                runCatching { api.fetchBackups() }.getOrNull()?.let {
                    backups.clear(); backups.addAll(it)
                }
            }
        } catch (e: Exception) {
            errorMessage = e.message ?: "تعذر تحديث البيانات من السيرفر"
        } finally {
            isRefreshing = false
        }
    }

    // ─── Cart & Sales ─────────────────────────────────────────────────────────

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

    fun updateCartItemDiscount(productId: Int, discountInCurrency: Double) {
        val idx = cart.indexOfFirst { it.product.id == productId }
        if (idx < 0) return
        val line = cart[idx]
        val isSyp = invoiceCurrency.equals("SYP", ignoreCase = true)
        val lineTotalInCurrency = if (isSyp && exchangeRate > 0) line.lineTotalUsd * exchangeRate else line.lineTotalUsd
        val clamped = discountInCurrency.coerceIn(0.0, lineTotalInCurrency)
        cart[idx] = line.copy(discountInCurrency = clamped)
    }

    fun clearCart() {
        cart.clear()
        haptics.destructive()
    }

    suspend fun completeSale(
        discountInput: Double,
        customerName: String?,
        customerPhone: String?,
    ): SaleRecord? = withSubmissionGuard("complete_sale", null) {
        if (cart.isEmpty()) return@withSubmissionGuard null
        val isSyp = invoiceCurrency.equals("SYP", ignoreCase = true)
        if (isSyp && exchangeRate <= 0) {
            haptics.warning()
            showToast("يرجى ضبط سعر الصرف أولاً قبل البيع بالليرة السورية")
            return@withSubmissionGuard null
        }

        // Validate per-item discounts never exceed their line total.
        for (line in cart) {
            val lineTotalDisplay = if (isSyp) line.lineTotalUsd * exchangeRate else line.lineTotalUsd
            if (line.discountInCurrency < 0.0 || line.discountInCurrency > lineTotalDisplay + 0.01) {
                haptics.warning()
                showToast("خصم ${line.product.name} يجب ألا يتجاوز إجمالي سعره.")
                return@withSubmissionGuard null
            }
        }

        isSubmitting = true
        try {
            val hasPerItemDiscounts = cartHasPerItemDiscounts
            val effectiveDiscountDisplay = if (hasPerItemDiscounts) {
                cart.sumOf { it.discountInCurrency.coerceAtLeast(0.0) }
            } else {
                discountInput.coerceAtLeast(0.0)
            }
            if (isDemoMode) {
                val discountUsd = if (hasPerItemDiscounts) {
                    cartItemsDiscountUsd
                } else {
                    if (isSyp) effectiveDiscountDisplay / exchangeRate else effectiveDiscountDisplay
                }
                val subtotalUsd = cartSubtotalUsd
                val finalUsd = max(0.0, subtotalUsd - discountUsd)
                val costUsd = cart.sumOf { it.product.purchasePrice * it.quantity }
                val profitUsd = max(0.0, round((finalUsd - costUsd) * 100.0) / 100.0)
                val dayStamp = SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())
                val invNumber = "INV-$dayStamp-${(1000 + invoices.size + 1)}"

                val soldDetails = cart.map { line ->
                    val itemDiscUsd = line.lineDiscountUsd(invoiceCurrency, exchangeRate)
                    val sypUnit = if (isSyp) line.unitPriceUsd * exchangeRate else null
                    val sypTotal = if (isSyp) line.lineTotalUsd * exchangeRate else null
                    val sypDisc = if (isSyp) line.discountInCurrency.coerceAtLeast(0.0) else null
                    SaleItemDetail(
                        productId = line.product.id,
                        productName = line.product.name,
                        quantity = line.quantity,
                        unitPrice = line.unitPriceUsd,
                        totalPrice = line.lineTotalUsd,
                        discountAmount = itemDiscUsd,
                        originalSypUnitPrice = sypUnit,
                        originalSypTotalPrice = sypTotal,
                        originalSypDiscountAmount = sypDisc,
                    )
                }

                cart.forEach { line ->
                    val pIdx = products.indexOfFirst { it.id == line.product.id }
                    if (pIdx >= 0) {
                        val p = products[pIdx]
                        products[pIdx] = p.copy(quantity = max(0, p.quantity - line.quantity))
                    }
                    stockMovements.add(
                        0,
                        StockMovementModel(
                            id = (stockMovements.maxOfOrNull { it.id } ?: 0) + 1,
                            productId = line.product.id,
                            productName = line.product.name,
                            movementType = "Sale",
                            quantity = -line.quantity,
                            date = Date(),
                            relatedDocument = invNumber,
                        ),
                    )
                }
                productsRevision++

                val record = SaleRecord(
                    id = (invoices.maxOfOrNull { it.id } ?: 0) + 1,
                    invoiceNumber = invNumber,
                    date = Date(),
                    totalAmount = finalUsd,
                    discount = discountUsd,
                    profit = profitUsd,
                    currency = invoiceCurrency,
                    exchangeRateAtSale = exchangeRate,
                    originalSypTotal = if (isSyp) max(0.0, subtotalUsd * exchangeRate - effectiveDiscountDisplay) else null,
                    customerName = customerName?.trim()?.takeIf { it.isNotEmpty() } ?: "زبون نقدي",
                    customerPhone = customerPhone?.trim()?.takeIf { it.isNotEmpty() },
                    itemsCount = cart.size,
                    items = soldDetails,
                )
                invoices.add(0, record)
                cashTransactions.add(
                    0,
                    CashTransactionModel(
                        id = (cashTransactions.maxOfOrNull { it.id } ?: 0) + 1,
                        date = Date(),
                        type = "Income",
                        amountUsd = finalUsd,
                        currency = invoiceCurrency,
                        originalAmount = if (isSyp) finalUsd * exchangeRate else finalUsd,
                        description = "مبيعات فاتورة $invNumber",
                    ),
                )
                recomputeDemoShopExpensesSummary()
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
                record
            } else {
                val record = api.createSale(
                    items = cart.toList(),
                    discount = effectiveDiscountDisplay,
                    currency = invoiceCurrency,
                    rate = exchangeRate,
                    customerName = customerName,
                    customerPhone = customerPhone,
                )
                cart.clear()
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

    suspend fun deleteInvoice(invoice: SaleRecord): Boolean = try {
        if (isDemoMode) {
            invoice.items.forEach { item ->
                val idx = products.indexOfFirst { it.id == item.productId }
                if (idx >= 0) products[idx] = products[idx].copy(quantity = products[idx].quantity + item.quantity)
                stockMovements.add(
                    0,
                    StockMovementModel(
                        id = (stockMovements.maxOfOrNull { it.id } ?: 0) + 1,
                        productId = item.productId,
                        productName = item.productName,
                        movementType = "Return",
                        quantity = item.quantity,
                        date = Date(),
                        relatedDocument = "حذف ${invoice.invoiceNumber}",
                    ),
                )
            }
            productsRevision++
            cashTransactions.removeAll { it.description.contains(invoice.invoiceNumber) }
            invoices.removeAll { it.id == invoice.id }
            refreshDemoDashboard()
        } else {
            api.deleteSale(invoice.id)
            refreshAll()
        }
        haptics.success()
        showToast("تم حذف الفاتورة وإرجاع المخزون")
        true
    } catch (e: Exception) {
        haptics.warning()
        showToast(e.message ?: "تعذر حذف الفاتورة")
        false
    }

    suspend fun recordSalePayment(sale: SaleRecord, amount: Double, currency: String, method: String = "نقدي"): Boolean {
        if (amount <= 0) {
            haptics.warning()
            showToast("مبلغ الدفعة يجب أن يكون أكبر من صفر")
            return false
        }
        return try {
            val isSyp = currency.equals("SYP", true)
            val usd = if (isSyp && exchangeRate > 0) amount / exchangeRate else amount
            if (isDemoMode) {
                cashTransactions.add(
                    0,
                    CashTransactionModel(
                        id = (cashTransactions.maxOfOrNull { it.id } ?: 0) + 1,
                        date = Date(),
                        type = "Income",
                        amountUsd = usd,
                        currency = currency,
                        originalAmount = amount,
                        description = "دفعة على فاتورة ${sale.invoiceNumber} ($method)",
                    ),
                )
            } else {
                api.recordSalePayment(sale.id, amount, currency, method)
                runCatching { api.fetchCashTransactions(80) }.getOrNull()?.let {
                    cashTransactions.clear(); cashTransactions.addAll(it)
                }
            }
            haptics.success()
            showToast("تم تسجيل الدفعة على الفاتورة")
            true
        } catch (e: Exception) {
            haptics.warning()
            showToast(e.message ?: "تعذر تسجيل الدفعة")
            false
        }
    }

    // ─── Categories CRUD ──────────────────────────────────────────────────────

    suspend fun saveCategory(editingId: Int?, name: String): Boolean =
        withSubmissionGuard("save_category_${editingId ?: "new"}", false) {
            val clean = name.trim()
            if (clean.isEmpty()) {
                haptics.warning()
                showToast("يرجى إدخال اسم التصنيف")
                return@withSubmissionGuard false
            }

            // Snapshot for safe Optimistic UI rollback on reversible category renames.
            val prevCategories = if (editingId != null) categories.toList() else emptyList()
            val prevProducts = if (editingId != null) products.toList() else emptyList()
            var appliedOptimistically = false

            if (editingId != null) {
                val idx = categories.indexOfFirst { it.id == editingId }
                if (idx >= 0) {
                    categories[idx] = categories[idx].copy(name = clean)
                    for (i in products.indices) {
                        if (products[i].categoryId == editingId) {
                            products[i] = products[i].copy(categoryName = clean)
                        }
                    }
                    productsRevision++
                    appliedOptimistically = true
                }
            }

            try {
                if (isDemoMode) {
                    if (editingId == null) {
                        val nextId = (categories.maxOfOrNull { it.id } ?: 0) + 1
                        categories.add(CategoryModel(nextId, clean, 0))
                    }
                } else {
                    if (editingId == null) api.createCategory(clean) else api.updateCategory(editingId, clean)
                    refreshAll()
                }
                haptics.success()
                showToast(if (editingId == null) "تمت إضافة التصنيف" else "تم تحديث التصنيف")
                true
            } catch (e: Exception) {
                if (appliedOptimistically) {
                    categories.clear(); categories.addAll(prevCategories)
                    products.clear(); products.addAll(prevProducts)
                    productsRevision++
                }
                haptics.warning()
                showToast(e.message ?: "تعذر حفظ التصنيف — تمت استعادة الاسم السابق")
                false
            }
        }

    suspend fun deleteCategory(cat: CategoryModel): Boolean {
        if (cat.productCount > 0) {
            haptics.warning()
            showToast("لا يمكن حذف تصنيف مرتبط بمنتجات (${cat.productCount})")
            return false
        }
        return try {
            if (isDemoMode) {
                categories.removeAll { it.id == cat.id }
            } else {
                api.deleteCategory(cat.id)
                refreshAll()
            }
            haptics.success()
            showToast("تم حذف التصنيف")
            true
        } catch (e: Exception) {
            haptics.warning()
            showToast(e.message ?: "تعذر حذف التصنيف")
            false
        }
    }

    // ─── Products CRUD & Stock Audit ──────────────────────────────────────────

    suspend fun saveProduct(
        editingId: Int?,
        name: String,
        categoryId: Int,
        purchasePrice: Double,
        salePrice: Double,
        modelNumber: String?,
        quantity: Int,
    ): Boolean {
        val cleanName = name.trim()
        if (cleanName.isEmpty() || salePrice <= 0 || purchasePrice < 0 || quantity < 0) {
            haptics.warning()
            showToast("تحقق من اسم المنتج والأسعار والكمية")
            return false
        }
        val cat = categories.firstOrNull { it.id == categoryId }
        if (cat == null) {
            haptics.warning()
            showToast("اختر تصنيفاً صحيحاً")
            return false
        }
        return try {
            if (isDemoMode) {
                if (editingId == null) {
                    val nextId = (products.maxOfOrNull { it.id } ?: 100) + 1
                    products.add(0, ProductModel(nextId, cleanName, cat.id, cat.name, purchasePrice, salePrice, modelNumber?.trim()?.takeIf { it.isNotEmpty() }, quantity))
                    if (quantity > 0) {
                        stockMovements.add(0, StockMovementModel((stockMovements.maxOfOrNull { it.id } ?: 0) + 1, nextId, cleanName, "Initial", quantity, Date(), "إضافة منتج جديد"))
                    }
                } else {
                    val idx = products.indexOfFirst { it.id == editingId }
                    if (idx >= 0) {
                        val delta = quantity - products[idx].quantity
                        products[idx] = ProductModel(editingId, cleanName, cat.id, cat.name, purchasePrice, salePrice, modelNumber?.trim()?.takeIf { it.isNotEmpty() }, quantity)
                        if (delta != 0) {
                            stockMovements.add(0, StockMovementModel((stockMovements.maxOfOrNull { it.id } ?: 0) + 1, editingId, cleanName, "Adjustment", delta, Date(), "تعديل بيانات المنتج"))
                        }
                    }
                }
                productsRevision++
                syncDemoCategoryCounts()
                refreshDemoDashboard()
            } else {
                if (editingId == null) {
                    api.createProduct(cleanName, cat.id, purchasePrice, salePrice, modelNumber, quantity)
                } else {
                    api.updateProduct(editingId, cleanName, cat.id, purchasePrice, salePrice, modelNumber, quantity)
                }
                refreshAll()
            }
            haptics.success()
            showToast(if (editingId == null) "تمت إضافة المنتج بنجاح" else "تم حفظ تعديلات المنتج")
            true
        } catch (e: Exception) {
            haptics.warning()
            showToast(e.message ?: "تعذر حفظ المنتج")
            false
        }
    }

    suspend fun deleteProduct(product: ProductModel): Boolean = try {
        if (isDemoMode) {
            products.removeAll { it.id == product.id }
            cart.removeAll { it.product.id == product.id }
            productsRevision++
            syncDemoCategoryCounts()
            refreshDemoDashboard()
        } else {
            api.deleteProduct(product.id)
            cart.removeAll { it.product.id == product.id }
            refreshAll()
        }
        haptics.success()
        showToast("تم حذف المنتج")
        true
    } catch (e: Exception) {
        haptics.warning()
        showToast(e.message ?: "تعذر حذف المنتج")
        false
    }

    suspend fun adjustProductStock(productId: Int, newQuantity: Int, reason: String? = null, toastDelayMs: Long = 0L): Boolean {
        val safeQty = newQuantity.coerceAtLeast(0)
        return try {
            if (isDemoMode) {
                val idx = products.indexOfFirst { it.id == productId }
                if (idx >= 0) {
                    val prev = products[idx]
                    val delta = safeQty - prev.quantity
                    products[idx] = prev.copy(quantity = safeQty)
                    productsRevision++
                    if (delta != 0) {
                        stockMovements.add(
                            0,
                            StockMovementModel(
                                id = (stockMovements.maxOfOrNull { it.id } ?: 0) + 1,
                                productId = productId,
                                productName = prev.name,
                                movementType = "Adjustment",
                                quantity = delta,
                                date = Date(),
                                relatedDocument = reason?.ifBlank { "جرد مستودع" } ?: "جرد مستودع",
                            ),
                        )
                    }
                    refreshDemoDashboard()
                }
                haptics.success()
                showToastAfter("تم تحديث الكمية بنجاح", toastDelayMs)
                true
            } else {
                val updated = api.adjustStock(productId, safeQty, reason)
                val idx = products.indexOfFirst { it.id == productId }
                if (idx >= 0) {
                    products[idx] = updated
                    productsRevision++
                }
                runCatching { api.fetchStockMovements(take = 100) }.getOrNull()?.let {
                    stockMovements.clear(); stockMovements.addAll(it)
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

    // ─── Purchases & Supplier Debt ────────────────────────────────────────────

    suspend fun createPurchase(supplierId: Int, items: List<PurchaseItemModel>, paidAmountUsd: Double): Boolean {
        if (items.isEmpty()) {
            haptics.warning()
            showToast("أضف صنفاً واحداً على الأقل")
            return false
        }
        val supplier = suppliers.firstOrNull { it.id == supplierId } ?: run {
            haptics.warning()
            showToast("اختر مورداً صحيحاً")
            return false
        }
        return try {
            if (isDemoMode) {
                val total = items.sumOf { it.totalPrice }
                val paid = paidAmountUsd.coerceIn(0.0, total)
                val debt = (total - paid).coerceAtLeast(0.0)
                val nextId = (purchases.maxOfOrNull { it.id } ?: 0) + 1
                val rec = PurchaseRecord(nextId, Date(), supplier.id, supplier.name, total, paid, debt, debt <= 0.0, items.size, items)
                purchases.add(0, rec)
                items.forEach { itLine ->
                    val pIdx = products.indexOfFirst { it.id == itLine.productId }
                    if (pIdx >= 0) {
                        val p = products[pIdx]
                        products[pIdx] = p.copy(
                            quantity = p.quantity + itLine.quantity,
                            purchasePrice = if (itLine.unitPrice > 0) itLine.unitPrice else p.purchasePrice,
                        )
                    }
                    stockMovements.add(0, StockMovementModel((stockMovements.maxOfOrNull { it.id } ?: 0) + 1, itLine.productId, itLine.productName, "Purchase", itLine.quantity, Date(), "PUR-$nextId"))
                }
                productsRevision++
                val sIdx = suppliers.indexOfFirst { it.id == supplier.id }
                if (sIdx >= 0) suppliers[sIdx] = suppliers[sIdx].copy(totalDebt = suppliers[sIdx].totalDebt + debt)
                if (paid > 0) {
                    cashTransactions.add(0, CashTransactionModel((cashTransactions.maxOfOrNull { it.id } ?: 0) + 1, Date(), "Expense", paid, "USD", paid, "دفعة فاتورة شراء PUR-$nextId (${supplier.name})"))
                }
                refreshDemoDashboard()
            } else {
                api.createPurchase(supplierId, items, paidAmountUsd)
                refreshAll()
            }
            haptics.success()
            showToast("تم حفظ فاتورة الشراء وتوريد المخزون")
            true
        } catch (e: Exception) {
            haptics.warning()
            showToast(e.message ?: "تعذر حفظ فاتورة الشراء")
            false
        }
    }

    suspend fun payPurchaseDebt(purchase: PurchaseRecord, amount: Double, currency: String, notes: String?): Boolean {
        if (amount <= 0) {
            haptics.warning()
            showToast("المبلغ يجب أن يكون أكبر من صفر")
            return false
        }
        return try {
            if (isDemoMode) {
                val isSyp = currency.equals("SYP", true)
                val usd = (if (isSyp && exchangeRate > 0) amount / exchangeRate else amount).coerceAtMost(purchase.debt)
                val idx = purchases.indexOfFirst { it.id == purchase.id }
                if (idx >= 0) {
                    val nextDebt = (purchase.debt - usd).coerceAtLeast(0.0)
                    purchases[idx] = purchase.copy(paidAmount = purchase.paidAmount + usd, debt = nextDebt, isPaid = nextDebt <= 0.0)
                }
                val sIdx = suppliers.indexOfFirst { it.id == purchase.supplierId }
                if (sIdx >= 0) suppliers[sIdx] = suppliers[sIdx].copy(totalDebt = (suppliers[sIdx].totalDebt - usd).coerceAtLeast(0.0))
                cashTransactions.add(0, CashTransactionModel((cashTransactions.maxOfOrNull { it.id } ?: 0) + 1, Date(), "Expense", usd, currency, amount, notes?.ifBlank { "سداد PUR-${purchase.id}" } ?: "سداد PUR-${purchase.id}"))
            } else {
                api.payPurchaseDebt(purchase.id, amount, currency, notes)
                refreshAll()
            }
            haptics.success()
            showToast("تم تسجيل سداد فاتورة الشراء")
            true
        } catch (e: Exception) {
            haptics.warning()
            showToast(e.message ?: "تعذر تسجيل السداد")
            false
        }
    }

    suspend fun deletePurchase(purchase: PurchaseRecord): Boolean = try {
        if (isDemoMode) {
            purchase.items.forEach { line ->
                val pIdx = products.indexOfFirst { it.id == line.productId }
                if (pIdx >= 0) products[pIdx] = products[pIdx].copy(quantity = max(0, products[pIdx].quantity - line.quantity))
            }
            productsRevision++
            val sIdx = suppliers.indexOfFirst { it.id == purchase.supplierId }
            if (sIdx >= 0) suppliers[sIdx] = suppliers[sIdx].copy(totalDebt = (suppliers[sIdx].totalDebt - purchase.debt).coerceAtLeast(0.0))
            cashTransactions.removeAll { it.description.contains("PUR-${purchase.id}") }
            purchases.removeAll { it.id == purchase.id }
            refreshDemoDashboard()
        } else {
            api.deletePurchase(purchase.id)
            refreshAll()
        }
        haptics.success()
        showToast("تم حذف فاتورة الشراء")
        true
    } catch (e: Exception) {
        haptics.warning()
        showToast(e.message ?: "تعذر حذف فاتورة الشراء")
        false
    }

    // ─── Customers & Suppliers CRUD + Debt ────────────────────────────────────

    suspend fun savePartner(isCustomer: Boolean, editingId: Int?, name: String, contactInfo: String, totalDebt: Double): Boolean {
        val clean = name.trim()
        if (clean.isEmpty()) {
            haptics.warning()
            showToast("الاسم مطلوب")
            return false
        }
        return try {
            val targetList = if (isCustomer) customers else suppliers
            if (isDemoMode) {
                if (editingId == null) {
                    val nextId = (targetList.maxOfOrNull { it.id } ?: 0) + 1
                    targetList.add(0, PartnerModel(nextId, clean, contactInfo.trim(), totalDebt.coerceAtLeast(0.0)))
                } else {
                    val idx = targetList.indexOfFirst { it.id == editingId }
                    if (idx >= 0) targetList[idx] = PartnerModel(editingId, clean, contactInfo.trim(), totalDebt.coerceAtLeast(0.0))
                }
                refreshDemoDashboard()
            } else {
                val res = when {
                    isCustomer && editingId == null -> api.createCustomer(clean, contactInfo, totalDebt)
                    isCustomer -> api.updateCustomer(editingId!!, clean, contactInfo, totalDebt)
                    editingId == null -> api.createSupplier(clean, contactInfo, totalDebt)
                    else -> api.updateSupplier(editingId, clean, contactInfo, totalDebt)
                }
                if (editingId == null) targetList.add(0, res) else {
                    val idx = targetList.indexOfFirst { it.id == editingId }
                    if (idx >= 0) targetList[idx] = res
                }
            }
            haptics.success()
            showToast(if (editingId == null) "تمت الإضافة بنجاح" else "تم حفظ التعديلات")
            true
        } catch (e: Exception) {
            haptics.warning()
            showToast(e.message ?: "تعذر حفظ السجل")
            false
        }
    }

    suspend fun deletePartner(isCustomer: Boolean, partner: PartnerModel): Boolean = try {
        val targetList = if (isCustomer) customers else suppliers
        if (!isDemoMode) {
            if (isCustomer) api.deleteCustomer(partner.id) else api.deleteSupplier(partner.id)
        }
        targetList.removeAll { it.id == partner.id }
        if (isDemoMode) refreshDemoDashboard()
        haptics.success()
        showToast("تم الحذف بنجاح")
        true
    } catch (e: Exception) {
        haptics.warning()
        showToast(e.message ?: "تعذر الحذف")
        false
    }

    suspend fun payPartnerDebt(isCustomer: Boolean, partner: PartnerModel, amount: Double, currency: String, notes: String?): Boolean {
        if (amount <= 0) {
            haptics.warning()
            showToast("مبلغ الدفعة يجب أن يكون أكبر من صفر")
            return false
        }
        return try {
            val targetList = if (isCustomer) customers else suppliers
            val isSyp = currency.equals("SYP", true)
            val usd = if (isSyp && exchangeRate > 0) amount / exchangeRate else amount
            if (isDemoMode) {
                val idx = targetList.indexOfFirst { it.id == partner.id }
                if (idx >= 0) targetList[idx] = partner.copy(totalDebt = (partner.totalDebt - usd).coerceAtLeast(0.0))
                cashTransactions.add(
                    0,
                    CashTransactionModel(
                        id = (cashTransactions.maxOfOrNull { it.id } ?: 0) + 1,
                        date = Date(),
                        type = if (isCustomer) "Income" else "Expense",
                        amountUsd = usd,
                        currency = currency,
                        originalAmount = amount,
                        description = notes?.takeIf { it.isNotBlank() }
                            ?: if (isCustomer) "تسديد ذمة عميل: ${partner.name}" else "سداد ذمة مورد: ${partner.name}",
                    ),
                )
            } else {
                val updated = if (isCustomer) api.payCustomerDebt(partner.id, amount, currency, notes)
                else api.paySupplierDebt(partner.id, amount, currency, notes)
                val idx = targetList.indexOfFirst { it.id == partner.id }
                if (idx >= 0) targetList[idx] = updated
                runCatching { api.fetchCashTransactions(80) }.getOrNull()?.let {
                    cashTransactions.clear(); cashTransactions.addAll(it)
                }
            }
            haptics.success()
            showToast("تم تسجيل الدفعة وتحديث الرصيد")
            true
        } catch (e: Exception) {
            haptics.warning()
            showToast(e.message ?: "تعذر تسجيل الدفعة")
            false
        }
    }

    // ─── Exchange Rate & Cashbook CRUD ────────────────────────────────────────

    suspend fun saveExchangeRate(newRate: Double, toastDelayMs: Long = 0L): Boolean {
        if (newRate <= 0) {
            haptics.warning()
            showToast("سعر الصرف يجب أن يكون أكبر من صفر")
            return false
        }
        return try {
            if (!isDemoMode) api.updateExchangeRate(newRate)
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

    suspend fun saveCashEntry(editingId: Int?, type: String, amount: Double, currency: String, description: String): Boolean {
        if (amount <= 0) {
            haptics.warning()
            showToast("المبلغ يجب أن يكون أكبر من صفر")
            return false
        }
        return try {
            val isSyp = currency.equals("SYP", ignoreCase = true)
            if (isDemoMode) {
                val amountUsd = if (isSyp && exchangeRate > 0) amount / exchangeRate else amount
                val desc = description.ifBlank { if (type == "Income") "إيراد نقدي" else "مصروف عام" }
                if (editingId == null) {
                    val entry = CashTransactionModel((cashTransactions.maxOfOrNull { it.id } ?: 0) + 1, Date(), type, amountUsd, currency, amount, desc)
                    cashTransactions.add(0, entry)
                    if (type == "Expense") dashboard = dashboard?.copy(monthExpenses = (dashboard?.monthExpenses ?: 0.0) + amountUsd)
                } else {
                    val idx = cashTransactions.indexOfFirst { it.id == editingId }
                    if (idx >= 0) cashTransactions[idx] = cashTransactions[idx].copy(type = type, amountUsd = amountUsd, currency = currency, originalAmount = amount, description = desc)
                }
            } else {
                val entry = if (editingId == null) {
                    api.addCashTransaction(type, amount, currency, description)
                } else {
                    api.updateCashTransaction(editingId, type, amount, currency, description)
                }
                if (editingId == null) cashTransactions.add(0, entry) else {
                    val idx = cashTransactions.indexOfFirst { it.id == editingId }
                    if (idx >= 0) cashTransactions[idx] = entry
                }
            }
            haptics.success()
            showToast(if (editingId == null) "تم تسجيل الحركة المالية" else "تم تعديل الحركة المالية")
            true
        } catch (e: Exception) {
            haptics.warning()
            showToast(e.message ?: "تعذر حفظ الحركة المالية")
            false
        }
    }

    suspend fun deleteCashEntry(tx: CashTransactionModel): Boolean =
        withSubmissionGuard("delete_cash_${tx.id}", false) {
            try {
                if (!isDemoMode) api.deleteCashTransaction(tx.id)
                cashTransactions.removeAll { it.id == tx.id }
                shopExpenses.removeAll { it.id == tx.id }
                if (isDemoMode) recomputeDemoShopExpensesSummary()
                haptics.success()
                showToast("تم حذف الحركة المالية")
                true
            } catch (e: Exception) {
                haptics.warning()
                showToast(e.message ?: "تعذر حذف الحركة")
                false
            }
        }

    // ─── Shop Expenses Management (Admin, matching Desktop 8975210) ───────────

    private fun recomputeDemoShopExpensesSummary(categoryFilter: String? = null) {
        val nowCal = java.util.Calendar.getInstance()
        val todayYear = nowCal.get(java.util.Calendar.YEAR)
        val todayDay = nowCal.get(java.util.Calendar.DAY_OF_YEAR)
        val todayMonth = nowCal.get(java.util.Calendar.MONTH)

        fun sameDay(d: Date): Boolean {
            val c = java.util.Calendar.getInstance().apply { time = d }
            return c.get(java.util.Calendar.YEAR) == todayYear && c.get(java.util.Calendar.DAY_OF_YEAR) == todayDay
        }

        fun sameMonth(d: Date): Boolean {
            val c = java.util.Calendar.getInstance().apply { time = d }
            return c.get(java.util.Calendar.YEAR) == todayYear && c.get(java.util.Calendar.MONTH) == todayMonth
        }

        fun toSyp(e: ShopExpenseModel): Double =
            if (e.currency.equals("SYP", true) && e.originalAmount > 0) e.originalAmount
            else e.amountUsd * exchangeRate

        val todayRows = shopExpenses.filter { sameDay(it.date) }
        val monthRows = shopExpenses.filter { sameMonth(it.date) }
        val filteredRows = if (categoryFilter.isNullOrBlank()) shopExpenses else shopExpenses.filter { it.category == categoryFilter }

        shopExpensesSummary = ShopExpensesSummaryModel(
            currentBalanceUsd = cashBalanceUsd,
            todayExpensesUsd = todayRows.sumOf { it.amountUsd },
            todayExpensesSyp = todayRows.sumOf(::toSyp),
            monthExpensesUsd = monthRows.sumOf { it.amountUsd },
            monthExpensesSyp = monthRows.sumOf(::toSyp),
            filteredExpensesUsd = filteredRows.sumOf { it.amountUsd },
            filteredExpensesSyp = filteredRows.sumOf(::toSyp),
            activeExchangeRate = exchangeRate,
            filteredCount = filteredRows.size,
        )
    }

    suspend fun refreshShopExpenses(category: String? = null) {
        if (!isAdmin) return
        if (isDemoMode) {
            recomputeDemoShopExpensesSummary(category)
            return
        }
        runCatching { api.fetchShopExpenses(category = category, take = 150) }.getOrNull()?.let {
            shopExpenses.clear(); shopExpenses.addAll(it)
        }
        runCatching { api.fetchShopExpensesSummary() }.getOrNull()?.let {
            shopExpensesSummary = it
        }
    }

    suspend fun createShopExpense(
        amount: Double,
        currency: String,
        category: String,
        description: String,
        paidTo: String?,
        referenceNumber: String?,
    ): Boolean = withSubmissionGuard("create_shop_expense", false) {
        if (!isAdmin) {
            haptics.warning()
            showToast("تسجيل مصروفات المحل متاح لمدير النظام فقط.")
            return@withSubmissionGuard false
        }
        if (amount <= 0.0) {
            haptics.warning()
            showToast("أدخل مبلغ مصروف صحيحاً أكبر من صفر.")
            return@withSubmissionGuard false
        }
        if (category.isBlank()) {
            haptics.warning()
            showToast("اختر تصنيف المصروف.")
            return@withSubmissionGuard false
        }
        if (description.isBlank()) {
            haptics.warning()
            showToast("أدخل وصفاً واضحاً للمصروف.")
            return@withSubmissionGuard false
        }
        val isSyp = currency.equals("SYP", ignoreCase = true)
        if (isSyp && exchangeRate <= 0.0) {
            haptics.warning()
            showToast("لا يوجد سعر صرف نشط. حدّث سعر الصرف أولاً.")
            return@withSubmissionGuard false
        }
        val amountUsd = if (isSyp) amount / exchangeRate else amount
        val availableBalance = shopExpensesSummary?.currentBalanceUsd ?: cashBalanceUsd
        if (isDemoMode && amountUsd > availableBalance) {
            haptics.warning()
            showToast("رصيد الصندوق غير كافٍ لتغطية هذا المصروف.")
            return@withSubmissionGuard false
        }

        try {
            if (isDemoMode) {
                val nextId = ((shopExpenses.maxOfOrNull { it.id } ?: 0) + 1)
                    .coerceAtLeast((cashTransactions.maxOfOrNull { it.id } ?: 0) + 1)
                val now = Date()
                val rec = ShopExpenseModel(
                    id = nextId,
                    date = now,
                    amountUsd = amountUsd,
                    originalAmount = amount,
                    currency = if (isSyp) "SYP" else "USD",
                    exchangeRateAtTransaction = if (isSyp) exchangeRate else null,
                    category = category.trim(),
                    description = description.trim(),
                    paidTo = paidTo?.trim()?.takeIf { it.isNotEmpty() },
                    referenceNumber = referenceNumber?.trim()?.takeIf { it.isNotEmpty() },
                    recordedByName = currentUser?.fullName ?: "Admin",
                )
                shopExpenses.add(0, rec)
                cashTransactions.add(
                    0,
                    CashTransactionModel(
                        id = nextId,
                        date = now,
                        type = "مصروف",
                        amountUsd = amountUsd,
                        currency = rec.currency,
                        originalAmount = amount,
                        description = rec.description,
                        expenseCategory = rec.category,
                        paidTo = rec.paidTo,
                        referenceNumber = rec.referenceNumber,
                        recordedByName = rec.recordedByName,
                        exchangeRateAtTransaction = rec.exchangeRateAtTransaction,
                    ),
                )
                dashboard = dashboard?.copy(monthExpenses = (dashboard?.monthExpenses ?: 0.0) + amountUsd)
                recomputeDemoShopExpensesSummary()
            } else {
                val todayIso = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
                val created = api.createShopExpense(
                    amount = amount,
                    currency = if (isSyp) "SYP" else "USD",
                    category = category,
                    description = description,
                    paidTo = paidTo,
                    referenceNumber = referenceNumber,
                    expenseDateIso = todayIso,
                )
                shopExpenses.add(0, created)
                refreshAll()
            }
            haptics.success()
            showToast("تم تسجيل المصروف وخصمه من رصيد الصندوق.")
            true
        } catch (e: Exception) {
            haptics.warning()
            showToast(e.message ?: "تعذر تسجيل المصروف")
            false
        }
    }

    suspend fun deleteShopExpense(expense: ShopExpenseModel): Boolean =
        withSubmissionGuard("delete_expense_${expense.id}", false) {
            if (!isAdmin) {
                haptics.warning()
                showToast("حذف مصروفات المحل متاح لمدير النظام فقط.")
                return@withSubmissionGuard false
            }
            try {
                if (!isDemoMode) {
                    api.deleteShopExpense(expense.id)
                    refreshAll()
                } else {
                    shopExpenses.removeAll { it.id == expense.id }
                    cashTransactions.removeAll { it.id == expense.id }
                    recomputeDemoShopExpensesSummary()
                }
                haptics.success()
                showToast("تم حذف المصروف وإعادة قيمته إلى رصيد الصندوق.")
                true
            } catch (e: Exception) {
                haptics.warning()
                showToast(e.message ?: "تعذر حذف المصروف")
                false
            }
        }

    // ─── Users & Backups ──────────────────────────────────────────────────────

    suspend fun saveUser(editingId: Int?, username: String, password: String, fullName: String, role: String): Boolean {
        if (editingId == null && (username.trim().length < 3 || password.length < 4)) {
            haptics.warning()
            showToast("اسم المستخدم (3+ أحرف) وكلمة المرور (4+ أحرف) مطلوبة")
            return false
        }
        return try {
            if (isDemoMode) {
                if (editingId == null) {
                    val nextId = (users.maxOfOrNull { it.id } ?: 0) + 1
                    users.add(UserModel(nextId, username.trim(), fullName.ifBlank { username.trim() }, role))
                } else {
                    val idx = users.indexOfFirst { it.id == editingId }
                    if (idx >= 0) users[idx] = users[idx].copy(fullName = fullName.ifBlank { users[idx].username }, role = role)
                }
            } else {
                val res = if (editingId == null) {
                    api.createUser(username, password, fullName, role)
                } else {
                    api.updateUser(editingId, fullName, role)
                }
                if (editingId == null) users.add(res) else {
                    val idx = users.indexOfFirst { it.id == editingId }
                    if (idx >= 0) users[idx] = res
                }
            }
            haptics.success()
            showToast(if (editingId == null) "تمت إضافة المستخدم" else "تم تحديث صلاحيات المستخدم")
            true
        } catch (e: Exception) {
            haptics.warning()
            showToast(e.message ?: "تعذر حفظ المستخدم")
            false
        }
    }

    suspend fun resetUserPassword(userId: Int, newPassword: String): Boolean {
        if (newPassword.length < 4) {
            haptics.warning()
            showToast("كلمة المرور يجب أن تكون 4 أحرف على الأقل")
            return false
        }
        return try {
            if (!isDemoMode) api.resetUserPassword(userId, newPassword)
            haptics.success()
            showToast("تم تغيير كلمة المرور بنجاح")
            true
        } catch (e: Exception) {
            haptics.warning()
            showToast(e.message ?: "تعذر تغيير كلمة المرور")
            false
        }
    }

    suspend fun deleteUser(user: UserModel): Boolean {
        if (user.id == currentUser?.id) {
            haptics.warning()
            showToast("لا يمكنك حذف حسابك الحالي")
            return false
        }
        return try {
            if (!isDemoMode) api.deleteUser(user.id)
            users.removeAll { it.id == user.id }
            haptics.success()
            showToast("تم حذف المستخدم")
            true
        } catch (e: Exception) {
            haptics.warning()
            showToast(e.message ?: "تعذر حذف المستخدم")
            false
        }
    }

    suspend fun createBackup(description: String): Boolean = try {
        if (isDemoMode) {
            val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
            val rec = BackupRecord(
                id = (backups.maxOfOrNull { it.id } ?: 0) + 1,
                fileName = "ElectricalPOSDB_$stamp.bak",
                filePath = "C:\\SQLBackups\\ElectricalPOSDB_$stamp.bak",
                fileSize = 15_120_384L,
                backupType = "Manual",
                status = "Completed",
                description = description.ifBlank { "نسخة احتياطية يدوية" },
                createdAt = Date(),
                createdBy = currentUser?.fullName ?: "Admin",
            )
            backups.add(0, rec)
        } else {
            val rec = api.createBackup(description)
            backups.add(0, rec)
        }
        haptics.success()
        showToast("تم إنشاء النسخة الاحتياطية بنجاح")
        true
    } catch (e: Exception) {
        haptics.warning()
        showToast(e.message ?: "فشل إنشاء النسخة الاحتياطية")
        false
    }

    suspend fun deleteBackup(record: BackupRecord): Boolean = try {
        if (!isDemoMode) api.deleteBackup(record.id)
        backups.removeAll { it.id == record.id }
        haptics.success()
        showToast("تم حذف سجل النسخة الاحتياطية")
        true
    } catch (e: Exception) {
        haptics.warning()
        showToast(e.message ?: "تعذر حذف النسخة")
        false
    }

    // ─── Reports ──────────────────────────────────────────────────────────────

    suspend fun buildReportSummary(fromDate: Date, toDate: Date): ReportSummaryModel {
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        if (!isDemoMode && isAdmin) {
            runCatching { api.fetchReportSummary(fmt.format(fromDate), fmt.format(toDate)) }.getOrNull()?.let {
                return it
            }
        }
        val filteredSales = invoices.filter { it.date in fromDate..toDate }
        val filteredPurchases = purchases.filter { it.date in fromDate..toDate }
        val filteredCash = cashTransactions.filter { it.date in fromDate..toDate }
        val totalSales = filteredSales.sumOf { it.totalAmount }
        val totalProfit = filteredSales.sumOf { it.profit }
        val totalExpenses = filteredCash.filter { it.isExpense }.sumOf { it.amountUsd }
        val totalIncome = filteredCash.filter { it.isIncome }.sumOf { it.amountUsd }
        val prodMap = mutableMapOf<String, Double>()
        val catMap = mutableMapOf<String, Double>()
        filteredSales.flatMap { it.items }.forEach { item ->
            prodMap[item.productName] = (prodMap[item.productName] ?: 0.0) + item.quantity
            val catName = products.firstOrNull { it.id == item.productId }?.categoryName ?: "أخرى"
            catMap[catName] = (catMap[catName] ?: 0.0) + item.netTotalUsd
        }
        return ReportSummaryModel(
            fromDate = fromDate,
            toDate = toDate,
            invoicesCount = filteredSales.size,
            purchasesCount = filteredPurchases.size,
            totalSales = totalSales,
            totalDiscount = filteredSales.sumOf { it.discount },
            totalProfit = totalProfit,
            totalPurchases = filteredPurchases.sumOf { it.totalAmount },
            totalExpenses = totalExpenses,
            totalIncome = totalIncome,
            netCashFlow = totalIncome - totalExpenses,
            marginPercent = if (totalSales > 0) (totalProfit / totalSales) * 100.0 else 0.0,
            totalCustomerDebt = customers.sumOf { it.totalDebt },
            totalSupplierDebt = suppliers.sumOf { it.totalDebt },
            topProducts = prodMap.entries.sortedByDescending { it.value }.take(8).map { NameValuePoint(it.key, it.value) },
            categorySales = catMap.entries.sortedByDescending { it.value }.map { NameValuePoint(it.key, it.value) },
        )
    }
}
