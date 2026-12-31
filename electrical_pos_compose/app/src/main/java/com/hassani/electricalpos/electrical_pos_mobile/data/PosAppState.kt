package com.hassani.electricalpos.electrical_pos_mobile.data

import android.content.Context
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import com.hassani.electricalpos.electrical_pos_mobile.core.MoneyMath
import com.hassani.electricalpos.electrical_pos_mobile.core.PosHaptics
import com.hassani.electricalpos.electrical_pos_mobile.core.PosLogger
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.max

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
    var lastSyncedAt by mutableStateOf<Date?>(null)
        private set
    var partialSyncWarning by mutableStateOf<String?>(null)
        private set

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

    val connectivityObserver = com.hassani.electricalpos.electrical_pos_mobile.core.ConnectivityObserver(context)
    var isOnline by mutableStateOf(connectivityObserver.isOnline.value)
        private set

    // Thread-safe duplicate-submission protection for financial and state-mutating operations.
    private val inFlightKeys: MutableSet<String> = ConcurrentHashMap.newKeySet()

    // Monotonic counter preventing older overlapping refreshes from overwriting newer state.
    private val syncGeneration = AtomicLong(0L)

    // Lightweight in-memory caches invalidated on refreshAll() / logout() / mutations (never stale across syncs).
    private val reportCache = ConcurrentHashMap<String, Pair<Long, ReportSummaryModel>>()
    private val inFlightReports = ConcurrentHashMap<String, CompletableDeferred<ReportSummaryModel>>()
    private val yearDashboardCache = ConcurrentHashMap<Int, DashboardData>()

    private fun clearAnalyticsCaches() {
        reportCache.clear()
        yearDashboardCache.clear()
    }

    init {
        connectivityObserver.start()
        scope.launch {
            connectivityObserver.isOnline.collect { online ->
                isOnline = online
            }
        }
        api.onUnauthorized = {
            scope.launch(Dispatchers.Main) {
                if (isAuthenticated && !isDemoMode) {
                    PosLogger.warn("Auth", "Session expired (HTTP 401); clearing state and returning to login.")
                    logout()
                    errorMessage = "انتهت صلاحية الجلسة — يرجى تسجيل الدخول مرة أخرى"
                    haptics.warning()
                }
            }
        }
    }

    fun isActionInFlight(key: String): Boolean = inFlightKeys.contains(key)

    private inline fun <T> withSubmissionGuard(key: String, defaultOnDuplicate: T, block: () -> T): T {
        if (!inFlightKeys.add(key)) return defaultOnDuplicate
        return try {
            block()
        } finally {
            inFlightKeys.remove(key)
        }
    }

    private suspend fun refreshAfterMutation(actionLabel: String) {
        try {
            refreshAll()
        } catch (e: Exception) {
            PosLogger.warn("Sync", "Post-commit refresh failed after $actionLabel: ${e.message}")
            partialSyncWarning = "تم حفظ العملية بنجاح، لكن تعذر تحديث العرض — اسحب للتحديث"
        }
    }

    val isAdmin: Boolean
        get() = currentUser?.role.equals("Admin", ignoreCase = true)

    val cartItemsCount: Int
        get() = cart.sumOf { it.quantity }

    val cartSubtotalUsd: Double
        get() = MoneyMath.sumUsd(cart.map { it.lineTotalUsd })

    val cartItemsDiscountUsd: Double
        get() = MoneyMath.sumUsd(cart.map { it.lineDiscountUsd(invoiceCurrency, exchangeRate) })

    val cartHasPerItemDiscounts: Boolean
        get() = cart.any { it.discountInCurrency > 0.0 }

    val lowStockProductsCount: Int
        get() = products.count { it.isLowStock || it.isOutOfStock }

    val cashBalanceUsd: Double
        get() = MoneyMath.sumUsd(cashTransactions.map { if (it.isIncome) it.amountUsd else -it.amountUsd })

    val totalCustomerDebtUsd: Double
        get() = MoneyMath.sumUsd(customers.map { it.totalDebt })

    val totalSupplierDebtUsd: Double
        get() = MoneyMath.sumUsd(suppliers.map { it.totalDebt })

    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        val raw = transform(settings)
        val activeUrl = raw.activeServerUrl
        val next = raw.copy(serverUrl = activeUrl)
        settings = next
        haptics.enabled = next.hapticsEnabled
        prefs.save(next)
        api.updateBaseUrl(activeUrl)
    }

    var systemIsDark by mutableStateOf(false)

    val effectiveIsDark: Boolean
        get() = settings.themeMode.resolveIsDark(systemIsDark)

    var onThemeChangeRequest: ((nextMode: AppThemeMode, origin: androidx.compose.ui.geometry.Offset?) -> Unit)? = null

    fun persistThemeMode(mode: AppThemeMode) {
        val resolvedDark = mode.resolveIsDark(systemIsDark)
        updateSettings { it.copy(themeMode = mode, isDark = resolvedDark) }
    }

    fun requestThemeMode(mode: AppThemeMode, origin: androidx.compose.ui.geometry.Offset? = null) {
        haptics.toggle(mode.resolveIsDark(systemIsDark))
        val handler = onThemeChangeRequest
        if (handler != null) {
            handler(mode, origin)
        } else {
            persistThemeMode(mode)
        }
    }

    fun toggleTheme(origin: androidx.compose.ui.geometry.Offset? = null) {
        val nextMode = if (effectiveIsDark) AppThemeMode.LIGHT else AppThemeMode.DARK
        requestThemeMode(nextMode, origin)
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
        partialSyncWarning = null
        lastSyncedAt = null
        clearAnalyticsCaches()
        syncGeneration.incrementAndGet()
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
        val gen = syncGeneration.incrementAndGet()
        if (isDemoMode) {
            isRefreshing = true
            syncDemoCategoryCounts()
            recomputeDemoShopExpensesSummary()
            refreshDemoDashboard()
            lastSyncedAt = Date()
            partialSyncWarning = null
            isRefreshing = false
            return
        }
        isRefreshing = true
        errorMessage = null
        partialSyncWarning = null
        val failedSlices = mutableListOf<String>()
        try {
            coroutineScope {
                val dashDef = async { api.fetchDashboard() }
                val catsDef = async { api.fetchCategories() }
                val prodsDef = async { api.fetchProducts() }
                val rateDef = async { api.fetchActiveExchangeRate() }
                val salesDef = async { api.fetchSales(60) }
                val movDef = async { runCatching { api.fetchStockMovements(take = 100) } }

                val adminCust = if (isAdmin) async { runCatching { api.fetchCustomers() } } else null
                val adminSup = if (isAdmin) async { runCatching { api.fetchSuppliers() } } else null
                val adminCash = if (isAdmin) async { runCatching { api.fetchCashTransactions(80) } } else null
                val adminExp = if (isAdmin) async { runCatching { api.fetchShopExpenses(take = 150) } } else null
                val adminExpSum = if (isAdmin) async { runCatching { api.fetchShopExpensesSummary() } } else null
                val adminPur = if (isAdmin) async { runCatching { api.fetchPurchases(80) } } else null
                val adminUsers = if (isAdmin) async { runCatching { api.fetchUsers() } } else null
                val adminBackups = if (isAdmin) async { runCatching { api.fetchBackups() } } else null

                val dash = dashDef.await()
                val cats = catsDef.await()
                val prods = prodsDef.await()
                val rate = rateDef.await()
                val sales = salesDef.await()

                // Discard results if a newer refresh or logout superseded this generation.
                if (syncGeneration.get() != gen || !isAuthenticated || isDemoMode) return@coroutineScope

                val movRes = movDef.await()
                val custRes = adminCust?.await()
                val supRes = adminSup?.await()
                val cashRes = adminCash?.await()
                val expRes = adminExp?.await()
                val expSumRes = adminExpSum?.await()
                val purRes = adminPur?.await()
                val usersRes = adminUsers?.await()
                val backupsRes = adminBackups?.await()

                // Batch all observable list/state replacements into one atomic snapshot frame (zero cascading recompositions).
                Snapshot.withMutableSnapshot {
                    clearAnalyticsCaches()
                    dashboard = dash
                    yearDashboardCache[dash.selectedYear] = dash
                    categories.clear(); categories.addAll(cats)
                    products.clear(); products.addAll(prods)
                    productsRevision++
                    if (MoneyMath.isPositiveFinite(rate)) exchangeRate = rate
                    invoices.clear(); invoices.addAll(sales)

                    movRes.onSuccess { stockMovements.clear(); stockMovements.addAll(it) }
                        .onFailure { failedSlices.add("حركة المخزون") }

                    custRes?.onSuccess { customers.clear(); customers.addAll(it) }
                        ?.onFailure { failedSlices.add("العملاء") }
                    supRes?.onSuccess { suppliers.clear(); suppliers.addAll(it) }
                        ?.onFailure { failedSlices.add("الموردين") }
                    cashRes?.onSuccess { cashTransactions.clear(); cashTransactions.addAll(it) }
                        ?.onFailure { failedSlices.add("الصندوق") }
                    expRes?.onSuccess { shopExpenses.clear(); shopExpenses.addAll(it) }
                        ?.onFailure { failedSlices.add("مصاريف المحل") }
                    expSumRes?.onSuccess { shopExpensesSummary = it }
                        ?.onFailure { failedSlices.add("ملخص المصاريف") }
                    purRes?.onSuccess { purchases.clear(); purchases.addAll(it) }
                        ?.onFailure { failedSlices.add("المشتريات") }
                    usersRes?.onSuccess { users.clear(); users.addAll(it) }
                        ?.onFailure { failedSlices.add("المستخدمين") }
                    backupsRes?.onSuccess { backups.clear(); backups.addAll(it) }
                        ?.onFailure { failedSlices.add("النسخ الاحتياطية") }

                    lastSyncedAt = Date()
                    if (failedSlices.isNotEmpty()) {
                        partialSyncWarning = "تعذر تحديث: ${failedSlices.joinToString("، ")}"
                    }
                }
                if (failedSlices.isNotEmpty()) {
                    PosLogger.warn("Sync", "Partial refresh failure (gen=$gen): $failedSlices")
                }
            }
        } catch (e: Exception) {
            if (syncGeneration.get() == gen) {
                errorMessage = e.message ?: "تعذر تحديث البيانات من السيرفر"
                PosLogger.warn("Sync", "Full refresh failed (gen=$gen): ${e.message}")
            }
        } finally {
            if (syncGeneration.get() == gen) {
                isRefreshing = false
            }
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
        val clamped = MoneyMath.lineDiscountDisplay(
            discountInCurrency = discountInCurrency,
            currency = invoiceCurrency,
            exchangeRate = exchangeRate,
            lineTotalUsd = line.lineTotalUsd,
        )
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
        if (!isDemoMode && !isOnline) {
            haptics.warning()
            showToast("لا يوجد اتصال بالشبكة — لا يمكن إتمام البيع دون التحقق من الخادم")
            return@withSubmissionGuard null
        }
        val isSyp = invoiceCurrency.equals("SYP", ignoreCase = true)
        if (isSyp && !MoneyMath.isPositiveFinite(exchangeRate)) {
            haptics.warning()
            showToast("يرجى ضبط سعر الصرف أولاً قبل البيع بالليرة السورية")
            return@withSubmissionGuard null
        }

        // Strictly validate per-item discounts never exceed their exact line total.
        for (line in cart) {
            val lineTotalDisplay = if (isSyp) MoneyMath.usdToSyp(line.lineTotalUsd, exchangeRate) else line.lineTotalUsd
            val safeDisc = MoneyMath.finiteOr(line.discountInCurrency, -1.0)
            if (safeDisc < 0.0 || safeDisc > lineTotalDisplay) {
                haptics.warning()
                showToast("خصم ${line.product.name} يجب ألا يتجاوز إجمالي سعره.")
                return@withSubmissionGuard null
            }
        }

        isSubmitting = true
        val committedSale: SaleRecord? = try {
            val hasPerItemDiscounts = cartHasPerItemDiscounts
            val effectiveDiscountDisplay = if (hasPerItemDiscounts) {
                if (isSyp) MoneyMath.roundSyp(cart.sumOf { it.discountInCurrency.coerceAtLeast(0.0) })
                else MoneyMath.sumUsd(cart.map { it.discountInCurrency.coerceAtLeast(0.0) })
            } else {
                MoneyMath.finiteOr(discountInput).coerceAtLeast(0.0)
            }
            if (isDemoMode) {
                val discountUsd = if (hasPerItemDiscounts) {
                    cartItemsDiscountUsd
                } else {
                    if (isSyp) MoneyMath.sypToUsd(effectiveDiscountDisplay, exchangeRate)
                    else MoneyMath.roundUsd(effectiveDiscountDisplay)
                }
                val subtotalUsd = cartSubtotalUsd
                val finalUsd = MoneyMath.lineNetUsd(subtotalUsd, discountUsd)
                val costUsd = MoneyMath.sumUsd(cart.map { MoneyMath.multiplyUsd(it.product.purchasePrice, it.quantity) })
                val profitUsd = MoneyMath.lineNetUsd(finalUsd, costUsd)
                val dayStamp = SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())
                val invNumber = "INV-$dayStamp-${(1000 + invoices.size + 1)}"

                val soldDetails = cart.map { line ->
                    val itemDiscUsd = line.lineDiscountUsd(invoiceCurrency, exchangeRate)
                    val sypUnit = if (isSyp) MoneyMath.usdToSyp(line.unitPriceUsd, exchangeRate) else null
                    val sypTotal = if (isSyp) MoneyMath.usdToSyp(line.lineTotalUsd, exchangeRate) else null
                    val sypDisc = if (isSyp) MoneyMath.roundSyp(line.discountInCurrency.coerceAtLeast(0.0)) else null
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

                val sypSubtotal = MoneyMath.roundSypWhole(MoneyMath.usdToSyp(subtotalUsd, exchangeRate))
                val exactOriginalSypTotal = if (isSyp) max(0.0, sypSubtotal - MoneyMath.roundSypWhole(effectiveDiscountDisplay)) else null
                val record = SaleRecord(
                    id = (invoices.maxOfOrNull { it.id } ?: 0) + 1,
                    invoiceNumber = invNumber,
                    date = Date(),
                    totalAmount = finalUsd,
                    discount = discountUsd,
                    profit = profitUsd,
                    currency = invoiceCurrency,
                    exchangeRateAtSale = exchangeRate,
                    originalSypTotal = exactOriginalSypTotal,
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
                        originalAmount = exactOriginalSypTotal ?: finalUsd,
                        description = "مبيعات فاتورة $invNumber",
                        referenceNumber = invNumber,
                    ),
                )
                recomputeDemoShopExpensesSummary()
                dashboard?.let { d ->
                    dashboard = d.copy(
                        todaySales = MoneyMath.addUsd(d.todaySales, finalUsd),
                        todayProfit = MoneyMath.addUsd(d.todayProfit, profitUsd),
                        todaySalesCount = d.todaySalesCount + 1,
                        monthSales = MoneyMath.addUsd(d.monthSales, finalUsd),
                        monthProfit = MoneyMath.addUsd(d.monthProfit, profitUsd),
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
                record
            }
        } catch (e: Exception) {
            haptics.warning()
            showToast(e.message ?: "فشل حفظ الفاتورة")
            null
        } finally {
            isSubmitting = false
        }

        // Refresh OUTSIDE the commit try/catch so a committed sale never reports as failed!
        if (committedSale != null && !isDemoMode) {
            refreshAfterMutation("createSale")
        }
        committedSale
    }

    suspend fun deleteInvoice(invoice: SaleRecord): Boolean =
        withSubmissionGuard("delete_invoice_${invoice.id}", false) {
            if (!isAdmin) {
                haptics.warning()
                showToast("حذف الفواتير متاح لمدير النظام فقط.")
                return@withSubmissionGuard false
            }
            val deleted = try {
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
                    // Exact token matching prevents INV-100 from deleting INV-1001 cash entries.
                    val exactDesc = "مبيعات فاتورة ${invoice.invoiceNumber}"
                    val exactPayPrefix = "دفعة على فاتورة ${invoice.invoiceNumber} ("
                    cashTransactions.removeAll {
                        it.referenceNumber == invoice.invoiceNumber ||
                            it.description == exactDesc ||
                            it.description.startsWith(exactPayPrefix)
                    }
                    invoices.removeAll { it.id == invoice.id }
                    refreshDemoDashboard()
                } else {
                    api.deleteSale(invoice.id)
                }
                true
            } catch (e: Exception) {
                haptics.warning()
                showToast(e.message ?: "تعذر حذف الفاتورة")
                false
            }
            if (deleted) {
                if (!isDemoMode) refreshAfterMutation("deleteInvoice")
                haptics.success()
                showToast("تم حذف الفاتورة وإرجاع المخزون")
            }
            deleted
        }

    suspend fun recordSalePayment(sale: SaleRecord, amount: Double, currency: String, method: String = "نقدي"): Boolean =
        withSubmissionGuard("pay_sale_${sale.id}", false) {
            if (!MoneyMath.isPositiveFinite(amount)) {
                haptics.warning()
                showToast("مبلغ الدفعة يجب أن يكون أكبر من صفر")
                return@withSubmissionGuard false
            }
            val ok = try {
                val isSyp = currency.equals("SYP", true)
                if (isSyp && !MoneyMath.isPositiveFinite(exchangeRate)) {
                    haptics.warning()
                    showToast("يرجى ضبط سعر الصرف أولاً قبل الدفع بالليرة السورية")
                    return@withSubmissionGuard false
                }
                val usd = if (isSyp) MoneyMath.sypToUsd(amount, exchangeRate) else MoneyMath.roundUsd(amount)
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
                            referenceNumber = sale.invoiceNumber,
                        ),
                    )
                } else {
                    api.recordSalePayment(sale.id, amount, currency, method)
                }
                true
            } catch (e: Exception) {
                haptics.warning()
                showToast(e.message ?: "تعذر تسجيل الدفعة")
                false
            }
            if (ok) {
                if (!isDemoMode) {
                    runCatching { api.fetchCashTransactions(80) }.getOrNull()?.let {
                        cashTransactions.clear(); cashTransactions.addAll(it)
                    }
                }
                haptics.success()
                showToast("تم تسجيل الدفعة على الفاتورة")
            }
            ok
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

    suspend fun createPurchase(supplierId: Int, items: List<PurchaseItemModel>, paidAmountUsd: Double): Boolean =
        withSubmissionGuard("create_purchase_$supplierId", false) {
            if (!isAdmin) {
                haptics.warning()
                showToast("تسجيل المشتريات متاح لمدير النظام فقط.")
                return@withSubmissionGuard false
            }
            if (items.isEmpty()) {
                haptics.warning()
                showToast("أضف صنفاً واحداً على الأقل")
                return@withSubmissionGuard false
            }
            val supplier = suppliers.firstOrNull { it.id == supplierId } ?: run {
                haptics.warning()
                showToast("اختر مورداً صحيحاً")
                return@withSubmissionGuard false
            }
            val ok = try {
                if (isDemoMode) {
                    val total = MoneyMath.sumUsd(items.map { it.totalPrice })
                    val paid = MoneyMath.finiteOr(paidAmountUsd).coerceIn(0.0, total)
                    val debt = MoneyMath.lineNetUsd(total, paid)
                    val nextId = (purchases.maxOfOrNull { it.id } ?: 0) + 1
                    val ref = "PUR-$nextId"
                    val rec = PurchaseRecord(nextId, Date(), supplier.id, supplier.name, total, paid, debt, debt <= 0.0, items.size, items)
                    purchases.add(0, rec)
                    items.forEach { itLine ->
                        val pIdx = products.indexOfFirst { it.id == itLine.productId }
                        if (pIdx >= 0) {
                            val p = products[pIdx]
                            products[pIdx] = p.copy(
                                quantity = p.quantity + itLine.quantity,
                                purchasePrice = if (itLine.unitPrice > 0) MoneyMath.roundUsd(itLine.unitPrice) else p.purchasePrice,
                            )
                        }
                        stockMovements.add(0, StockMovementModel((stockMovements.maxOfOrNull { it.id } ?: 0) + 1, itLine.productId, itLine.productName, "Purchase", itLine.quantity, Date(), ref))
                    }
                    productsRevision++
                    val sIdx = suppliers.indexOfFirst { it.id == supplier.id }
                    if (sIdx >= 0) suppliers[sIdx] = suppliers[sIdx].copy(totalDebt = MoneyMath.addUsd(suppliers[sIdx].totalDebt, debt))
                    if (paid > 0) {
                        cashTransactions.add(0, CashTransactionModel((cashTransactions.maxOfOrNull { it.id } ?: 0) + 1, Date(), "Expense", paid, "USD", paid, "دفعة فاتورة شراء $ref (${supplier.name})", referenceNumber = ref))
                    }
                    refreshDemoDashboard()
                } else {
                    api.createPurchase(supplierId, items, paidAmountUsd)
                }
                true
            } catch (e: Exception) {
                haptics.warning()
                showToast(e.message ?: "تعذر حفظ فاتورة الشراء")
                false
            }
            if (ok) {
                if (!isDemoMode) refreshAfterMutation("createPurchase")
                haptics.success()
                showToast("تم حفظ فاتورة الشراء وتوريد المخزون")
            }
            ok
        }

    suspend fun payPurchaseDebt(purchase: PurchaseRecord, amount: Double, currency: String, notes: String?): Boolean =
        withSubmissionGuard("pay_purchase_${purchase.id}", false) {
            if (!isAdmin) {
                haptics.warning()
                showToast("سداد فواتير الشراء متاح لمدير النظام فقط.")
                return@withSubmissionGuard false
            }
            if (!MoneyMath.isPositiveFinite(amount)) {
                haptics.warning()
                showToast("المبلغ يجب أن يكون أكبر من صفر")
                return@withSubmissionGuard false
            }
            val ok = try {
                if (isDemoMode) {
                    val isSyp = currency.equals("SYP", true)
                    if (isSyp && !MoneyMath.isPositiveFinite(exchangeRate)) {
                        haptics.warning()
                        showToast("يرجى ضبط سعر الصرف أولاً")
                        return@withSubmissionGuard false
                    }
                    val idx = purchases.indexOfFirst { it.id == purchase.id }
                    val current = if (idx >= 0) purchases[idx] else purchase
                    val rawUsd = if (isSyp) MoneyMath.sypToUsd(amount, exchangeRate) else MoneyMath.roundUsd(amount)
                    val usd = rawUsd.coerceAtMost(current.debt)
                    if (idx >= 0) {
                        val nextDebt = MoneyMath.lineNetUsd(current.debt, usd)
                        purchases[idx] = current.copy(paidAmount = MoneyMath.addUsd(current.paidAmount, usd), debt = nextDebt, isPaid = nextDebt <= 0.0)
                    }
                    val sIdx = suppliers.indexOfFirst { it.id == current.supplierId }
                    if (sIdx >= 0) suppliers[sIdx] = suppliers[sIdx].copy(totalDebt = MoneyMath.lineNetUsd(suppliers[sIdx].totalDebt, usd))
                    val ref = "PUR-${current.id}"
                    cashTransactions.add(0, CashTransactionModel((cashTransactions.maxOfOrNull { it.id } ?: 0) + 1, Date(), "Expense", usd, currency, amount, notes?.ifBlank { "سداد $ref" } ?: "سداد $ref", referenceNumber = ref))
                } else {
                    api.payPurchaseDebt(purchase.id, amount, currency, notes)
                }
                true
            } catch (e: Exception) {
                haptics.warning()
                showToast(e.message ?: "تعذر تسجيل السداد")
                false
            }
            if (ok) {
                if (!isDemoMode) refreshAfterMutation("payPurchaseDebt")
                haptics.success()
                showToast("تم تسجيل سداد فاتورة الشراء")
            }
            ok
        }

    suspend fun deletePurchase(purchase: PurchaseRecord): Boolean =
        withSubmissionGuard("delete_purchase_${purchase.id}", false) {
            if (!isAdmin) {
                haptics.warning()
                showToast("حذف فواتير الشراء متاح لمدير النظام فقط.")
                return@withSubmissionGuard false
            }
            val ok = try {
                if (isDemoMode) {
                    purchase.items.forEach { line ->
                        val pIdx = products.indexOfFirst { it.id == line.productId }
                        if (pIdx >= 0) products[pIdx] = products[pIdx].copy(quantity = max(0, products[pIdx].quantity - line.quantity))
                    }
                    productsRevision++
                    val sIdx = suppliers.indexOfFirst { it.id == purchase.supplierId }
                    if (sIdx >= 0) suppliers[sIdx] = suppliers[sIdx].copy(totalDebt = MoneyMath.lineNetUsd(suppliers[sIdx].totalDebt, purchase.debt))
                    val ref = "PUR-${purchase.id}"
                    cashTransactions.removeAll {
                        it.referenceNumber == ref ||
                            it.description == "سداد $ref" ||
                            it.description.startsWith("دفعة فاتورة شراء $ref (")
                    }
                    purchases.removeAll { it.id == purchase.id }
                    refreshDemoDashboard()
                } else {
                    api.deletePurchase(purchase.id)
                }
                true
            } catch (e: Exception) {
                haptics.warning()
                showToast(e.message ?: "تعذر حذف فاتورة الشراء")
                false
            }
            if (ok) {
                if (!isDemoMode) refreshAfterMutation("deletePurchase")
                haptics.success()
                showToast("تم حذف فاتورة الشراء")
            }
            ok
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
                    targetList.add(0, PartnerModel(nextId, clean, contactInfo.trim(), MoneyMath.roundUsd(totalDebt.coerceAtLeast(0.0))))
                } else {
                    val idx = targetList.indexOfFirst { it.id == editingId }
                    if (idx >= 0) targetList[idx] = PartnerModel(editingId, clean, contactInfo.trim(), MoneyMath.roundUsd(totalDebt.coerceAtLeast(0.0)))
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

    suspend fun payPartnerDebt(isCustomer: Boolean, partner: PartnerModel, amount: Double, currency: String, notes: String?): Boolean =
        withSubmissionGuard("pay_partner_${if (isCustomer) "c" else "s"}_${partner.id}", false) {
            if (!isAdmin) {
                haptics.warning()
                showToast("تسديد الذمم متاح لمدير النظام فقط.")
                return@withSubmissionGuard false
            }
            if (!MoneyMath.isPositiveFinite(amount)) {
                haptics.warning()
                showToast("مبلغ الدفعة يجب أن يكون أكبر من صفر")
                return@withSubmissionGuard false
            }
            val ok = try {
                val targetList = if (isCustomer) customers else suppliers
                val isSyp = currency.equals("SYP", true)
                if (isSyp && !MoneyMath.isPositiveFinite(exchangeRate)) {
                    haptics.warning()
                    showToast("يرجى ضبط سعر الصرف أولاً")
                    return@withSubmissionGuard false
                }
                val usd = if (isSyp) MoneyMath.sypToUsd(amount, exchangeRate) else MoneyMath.roundUsd(amount)
                if (isDemoMode) {
                    val idx = targetList.indexOfFirst { it.id == partner.id }
                    val current = if (idx >= 0) targetList[idx] else partner
                    if (idx >= 0) targetList[idx] = current.copy(totalDebt = MoneyMath.lineNetUsd(current.totalDebt, usd))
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
                                ?: if (isCustomer) "تسديد ذمة عميل: ${current.name}" else "سداد ذمة مورد: ${current.name}",
                        ),
                    )
                } else {
                    val updated = if (isCustomer) api.payCustomerDebt(partner.id, amount, currency, notes)
                    else api.paySupplierDebt(partner.id, amount, currency, notes)
                    val idx = targetList.indexOfFirst { it.id == partner.id }
                    if (idx >= 0) targetList[idx] = updated
                }
                true
            } catch (e: Exception) {
                haptics.warning()
                showToast(e.message ?: "تعذر تسجيل الدفعة")
                false
            }
            if (ok) {
                if (!isDemoMode) {
                    runCatching { api.fetchCashTransactions(80) }.getOrNull()?.let {
                        cashTransactions.clear(); cashTransactions.addAll(it)
                    }
                }
                haptics.success()
                showToast("تم تسجيل الدفعة وتحديث الرصيد")
            }
            ok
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
            if (!isAdmin) {
                haptics.warning()
                showToast("حذف الحركات المالية متاح لمدير النظام فقط.")
                return@withSubmissionGuard false
            }
            try {
                if (!isDemoMode) api.deleteCashTransaction(tx.id)
                cashTransactions.removeAll { it.id == tx.id }
                shopExpenses.removeAll { it.id == tx.id }
                if (isDemoMode) {
                    if (tx.isExpense) {
                        dashboard = dashboard?.let { d ->
                            d.copy(monthExpenses = MoneyMath.lineNetUsd(d.monthExpenses, tx.amountUsd))
                        }
                    }
                    recomputeDemoShopExpensesSummary()
                }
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
            else MoneyMath.usdToSyp(e.amountUsd, exchangeRate)

        val todayRows = shopExpenses.filter { sameDay(it.date) }
        val monthRows = shopExpenses.filter { sameMonth(it.date) }
        val filteredRows = if (categoryFilter.isNullOrBlank()) shopExpenses else shopExpenses.filter { it.category == categoryFilter }

        shopExpensesSummary = ShopExpensesSummaryModel(
            currentBalanceUsd = cashBalanceUsd,
            todayExpensesUsd = MoneyMath.sumUsd(todayRows.map { it.amountUsd }),
            todayExpensesSyp = todayRows.sumOf(::toSyp),
            monthExpensesUsd = MoneyMath.sumUsd(monthRows.map { it.amountUsd }),
            monthExpensesSyp = monthRows.sumOf(::toSyp),
            filteredExpensesUsd = MoneyMath.sumUsd(filteredRows.map { it.amountUsd }),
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
        if (!MoneyMath.isPositiveFinite(amount)) {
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
        if (isSyp && !MoneyMath.isPositiveFinite(exchangeRate)) {
            haptics.warning()
            showToast("لا يوجد سعر صرف نشط. حدّث سعر الصرف أولاً.")
            return@withSubmissionGuard false
        }
        val amountUsd = if (isSyp) MoneyMath.sypToUsd(amount, exchangeRate) else MoneyMath.roundUsd(amount)
        val availableBalance = shopExpensesSummary?.currentBalanceUsd ?: cashBalanceUsd
        if (isDemoMode && amountUsd > availableBalance) {
            haptics.warning()
            showToast("رصيد الصندوق غير كافٍ لتغطية هذا المصروف.")
            return@withSubmissionGuard false
        }

        val ok = try {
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
                dashboard = dashboard?.copy(monthExpenses = MoneyMath.addUsd(dashboard?.monthExpenses ?: 0.0, amountUsd))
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
            }
            true
        } catch (e: Exception) {
            haptics.warning()
            showToast(e.message ?: "تعذر تسجيل المصروف")
            false
        }
        if (ok) {
            if (!isDemoMode) refreshAfterMutation("createShopExpense")
            haptics.success()
            showToast("تم تسجيل المصروف وخصمه من رصيد الصندوق.")
        }
        ok
    }

    suspend fun deleteShopExpense(expense: ShopExpenseModel): Boolean =
        withSubmissionGuard("delete_expense_${expense.id}", false) {
            if (!isAdmin) {
                haptics.warning()
                showToast("حذف مصروفات المحل متاح لمدير النظام فقط.")
                return@withSubmissionGuard false
            }
            val ok = try {
                if (!isDemoMode) {
                    api.deleteShopExpense(expense.id)
                } else {
                    shopExpenses.removeAll { it.id == expense.id }
                    cashTransactions.removeAll { it.id == expense.id }
                    dashboard = dashboard?.let { d ->
                        d.copy(monthExpenses = MoneyMath.lineNetUsd(d.monthExpenses, expense.amountUsd))
                    }
                    recomputeDemoShopExpensesSummary()
                }
                true
            } catch (e: Exception) {
                haptics.warning()
                showToast(e.message ?: "تعذر حذف المصروف")
                false
            }
            if (ok) {
                if (!isDemoMode) refreshAfterMutation("deleteShopExpense")
                haptics.success()
                showToast("تم حذف المصروف وإعادة قيمته إلى رصيد الصندوق.")
            }
            ok
        }

    // ─── Users & Backups ──────────────────────────────────────────────────────

    suspend fun saveUser(editingId: Int?, username: String, password: String, fullName: String, role: String): Boolean =
        withSubmissionGuard("save_user_${editingId ?: "new"}", false) {
            if (!isAdmin) {
                haptics.warning()
                showToast("إدارة المستخدمين متاحة لمدير النظام فقط.")
                return@withSubmissionGuard false
            }
            if (editingId == null && (username.trim().length < 3 || password.length < 4)) {
                haptics.warning()
                showToast("اسم المستخدم (3+ أحرف) وكلمة المرور (4+ أحرف) مطلوبة")
                return@withSubmissionGuard false
            }
            try {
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

    suspend fun resetUserPassword(userId: Int, newPassword: String): Boolean =
        withSubmissionGuard("reset_pwd_$userId", false) {
            if (!isAdmin) {
                haptics.warning()
                showToast("تغيير كلمات المرور متاح لمدير النظام فقط.")
                return@withSubmissionGuard false
            }
            if (newPassword.length < 4) {
                haptics.warning()
                showToast("كلمة المرور يجب أن تكون 4 أحرف على الأقل")
                return@withSubmissionGuard false
            }
            try {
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

    suspend fun deleteUser(user: UserModel): Boolean =
        withSubmissionGuard("delete_user_${user.id}", false) {
            if (!isAdmin) {
                haptics.warning()
                showToast("حذف المستخدمين متاح لمدير النظام فقط.")
                return@withSubmissionGuard false
            }
            if (user.id == currentUser?.id) {
                haptics.warning()
                showToast("لا يمكنك حذف حسابك الحالي")
                return@withSubmissionGuard false
            }
            try {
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

    suspend fun createBackup(description: String): Boolean =
        withSubmissionGuard("create_backup", false) {
            if (!isAdmin) {
                haptics.warning()
                showToast("النسخ الاحتياطي متاح لمدير النظام فقط.")
                return@withSubmissionGuard false
            }
            try {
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
        }

    suspend fun deleteBackup(record: BackupRecord): Boolean =
        withSubmissionGuard("delete_backup_${record.id}", false) {
            if (!isAdmin) {
                haptics.warning()
                showToast("حذف النسخ الاحتياطية متاح لمدير النظام فقط.")
                return@withSubmissionGuard false
            }
            try {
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
        }

    // ─── Reports ──────────────────────────────────────────────────────────────

    suspend fun buildReportSummary(fromDate: Date, toDate: Date): ReportSummaryModel {
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val fromStr = fmt.format(fromDate)
        val toStr = fmt.format(toDate)
        val cacheKey = "${if (isDemoMode) "demo" else "srv"}:$fromStr:$toStr"
        val nowMs = System.currentTimeMillis()
        reportCache[cacheKey]?.let { (ts, cached) ->
            if (nowMs - ts <= 60_000L) return cached
        }

        if (!isDemoMode) {
            if (!isAdmin) {
                throw PosApiException("التقارير المالية متاحة لمدير النظام فقط.", statusCode = 403)
            }
            // Deduplicate identical concurrent HTTP report requests (e.g. rapid filter switching).
            val existing = inFlightReports[cacheKey]
            if (existing != null) return existing.await()

            val deferred = CompletableDeferred<ReportSummaryModel>()
            val raced = inFlightReports.putIfAbsent(cacheKey, deferred)
            if (raced != null) return raced.await()

            return try {
                // Authoritative financial reports must NEVER silently fall back to partial 60-invoice memory slices.
                val fresh = api.fetchReportSummary(fromStr, toStr)
                reportCache[cacheKey] = System.currentTimeMillis() to fresh
                deferred.complete(fresh)
                fresh
            } catch (e: Exception) {
                deferred.completeExceptionally(e)
                throw e
            } finally {
                inFlightReports.remove(cacheKey, deferred)
            }
        }

        val salesSnap = invoices.toList()
        val purchasesSnap = purchases.toList()
        val cashSnap = cashTransactions.toList()
        val productsById = products.associateBy { it.id }
        val custDebt = totalCustomerDebtUsd
        val suppDebt = totalSupplierDebtUsd

        val summary = withContext(Dispatchers.Default) {
            val filteredSales = salesSnap.filter { it.date in fromDate..toDate }
            val filteredPurchases = purchasesSnap.filter { it.date in fromDate..toDate }
            val filteredCash = cashSnap.filter { it.date in fromDate..toDate }
            val totalSales = MoneyMath.sumUsd(filteredSales.map { it.totalAmount })
            val totalProfit = MoneyMath.sumUsd(filteredSales.map { it.profit })
            val totalExpenses = MoneyMath.sumUsd(filteredCash.filter { it.isExpense }.map { it.amountUsd })
            val totalIncome = MoneyMath.sumUsd(filteredCash.filter { it.isIncome }.map { it.amountUsd })
            val prodMap = HashMap<String, Double>()
            val catMap = HashMap<String, Double>()
            filteredSales.forEach { sale ->
                sale.items.forEach { item ->
                    prodMap[item.productName] = (prodMap[item.productName] ?: 0.0) + item.quantity
                    val catName = productsById[item.productId]?.categoryName ?: "أخرى"
                    catMap[catName] = MoneyMath.addUsd(catMap[catName] ?: 0.0, item.netTotalUsd)
                }
            }
            ReportSummaryModel(
                fromDate = fromDate,
                toDate = toDate,
                invoicesCount = filteredSales.size,
                purchasesCount = filteredPurchases.size,
                totalSales = totalSales,
                totalDiscount = MoneyMath.sumUsd(filteredSales.map { it.discount }),
                totalProfit = totalProfit,
                totalPurchases = MoneyMath.sumUsd(filteredPurchases.map { it.totalAmount }),
                totalExpenses = totalExpenses,
                totalIncome = totalIncome,
                netCashFlow = MoneyMath.subtractUsd(totalIncome, totalExpenses),
                marginPercent = MoneyMath.marginPercent(totalProfit, totalSales),
                totalCustomerDebt = custDebt,
                totalSupplierDebt = suppDebt,
                topProducts = prodMap.entries.sortedByDescending { it.value }.take(8).map { NameValuePoint(it.key, it.value) },
                categorySales = catMap.entries.sortedByDescending { it.value }.map { NameValuePoint(it.key, it.value) },
            )
        }
        reportCache[cacheKey] = System.currentTimeMillis() to summary
        return summary
    }

    suspend fun fetchDashboardForYear(year: Int): Boolean {
        yearDashboardCache[year]?.let { cached ->
            dashboard = cached
            return true
        }
        if (isDemoMode) {
            val demo = DemoData.createDashboard(exchangeRate)
            val base = dashboard ?: demo
            val nowYear = java.util.Calendar.getInstance().get(java.util.Calendar.YEAR)
            val ratio = if (year == nowYear) 1.0 else 0.84
            val updated = base.copy(
                selectedYear = year,
                monthlySales = demo.monthlySales.map { p ->
                    p.copy(
                        sales = MoneyMath.roundUsd(p.sales * ratio),
                        profit = MoneyMath.roundUsd(p.profit * ratio),
                    )
                },
            )
            yearDashboardCache[year] = updated
            dashboard = updated
            return true
        }
        return try {
            val fetched = api.fetchDashboard(year)
            yearDashboardCache[year] = fetched
            dashboard = fetched
            true
        } catch (e: Exception) {
            PosLogger.warn("Dashboard", "Failed loading dashboard for year=$year: ${e.message}")
            showToast(e.message ?: "تعذر تحميل بيانات عام $year")
            false
        }
    }
}
