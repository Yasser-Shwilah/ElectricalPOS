package com.hassani.electricalpos.electrical_pos_mobile.data

import java.util.Date

@androidx.compose.runtime.Immutable
data class UserModel(
    val id: Int,
    val username: String,
    val fullName: String,
    val role: String,
)

@androidx.compose.runtime.Immutable
data class CategoryModel(
    val id: Int,
    val name: String,
    val productCount: Int,
)

@androidx.compose.runtime.Immutable
data class ProductModel(
    val id: Int,
    val name: String,
    val categoryId: Int,
    val categoryName: String,
    val purchasePrice: Double,
    val salePrice: Double,
    val modelNumber: String? = null,
    val quantity: Int,
) {
    val profitMarginUsd: Double get() = salePrice - purchasePrice
    val isLowStock: Boolean get() = quantity in 1..4
    val isOutOfStock: Boolean get() = quantity <= 0
}

enum class ConnectionMode(val label: String) {
    LAN("شبكة محلية (LAN)"),
    TAILSCALE("عن بُعد (Tailscale)"),
}

@androidx.compose.runtime.Immutable
data class HealthCheckResult(
    val ok: Boolean,
    val latencyMs: Long = 0L,
    val databaseConnected: Boolean? = null,
    val version: String? = null,
    val message: String = "",
)

@androidx.compose.runtime.Immutable
data class CartLine(
    val product: ProductModel,
    val quantity: Int,
    val unitPriceUsd: Double,
    val discountInCurrency: Double = 0.0,
) {
    val lineTotalUsd: Double
        get() = com.hassani.electricalpos.electrical_pos_mobile.core.MoneyMath.multiplyUsd(unitPriceUsd, quantity)

    fun lineDiscountUsd(currency: String, exchangeRate: Double): Double =
        com.hassani.electricalpos.electrical_pos_mobile.core.MoneyMath.lineDiscountUsd(
            discountInCurrency = discountInCurrency,
            currency = currency,
            exchangeRate = exchangeRate,
            lineTotalUsd = lineTotalUsd,
        )

    fun lineNetUsd(currency: String, exchangeRate: Double): Double =
        com.hassani.electricalpos.electrical_pos_mobile.core.MoneyMath.lineNetUsd(
            grossUsd = lineTotalUsd,
            discountUsd = lineDiscountUsd(currency, exchangeRate),
        )
}

data class SaleItemDetail(
    val productId: Int,
    val productName: String,
    val quantity: Int,
    val unitPrice: Double,
    val totalPrice: Double,
    val discountAmount: Double = 0.0,
    val originalSypUnitPrice: Double? = null,
    val originalSypTotalPrice: Double? = null,
    val originalSypDiscountAmount: Double? = null,
) {
    val netTotalUsd: Double
        get() = com.hassani.electricalpos.electrical_pos_mobile.core.MoneyMath.lineNetUsd(totalPrice, discountAmount)
}

data class SaleRecord(
    val id: Int,
    val invoiceNumber: String,
    val date: Date,
    val totalAmount: Double,
    val discount: Double,
    val profit: Double,
    val currency: String,
    val exchangeRateAtSale: Double? = null,
    val originalSypTotal: Double? = null,
    val customerName: String? = null,
    val customerPhone: String? = null,
    val itemsCount: Int,
    val items: List<SaleItemDetail> = emptyList(),
)

data class CustomerPaymentModel(
    val id: Int,
    val saleId: Int,
    val originalAmount: Double,
    val currency: String,
    val exchangeRateAtPayment: Double,
    val amountInUsd: Double,
    val paymentDate: Date,
    val paymentMethod: String,
    val accountantName: String,
)

data class PurchaseItemModel(
    val productId: Int,
    val productName: String,
    val quantity: Int,
    val unitPrice: Double,
    val totalPrice: Double,
)

data class PurchaseRecord(
    val id: Int,
    val date: Date,
    val supplierId: Int,
    val supplierName: String,
    val totalAmount: Double,
    val paidAmount: Double,
    val debt: Double,
    val isPaid: Boolean,
    val itemsCount: Int,
    val items: List<PurchaseItemModel> = emptyList(),
)

data class StockMovementModel(
    val id: Int,
    val productId: Int,
    val productName: String,
    val movementType: String, // Sale, Purchase, Adjustment, Initial, Return
    val quantity: Int,
    val date: Date,
    val relatedDocument: String,
)

data class PartnerModel(
    val id: Int,
    val name: String,
    val contactInfo: String,
    val totalDebt: Double,
)

data class CashTransactionModel(
    val id: Int,
    val date: Date,
    val type: String, // "Income"/"إيراد" or "Expense"/"مصروف"
    val amountUsd: Double,
    val currency: String,
    val originalAmount: Double,
    val description: String,
    val expenseCategory: String? = null,
    val paidTo: String? = null,
    val referenceNumber: String? = null,
    val recordedByName: String? = null,
    val exchangeRateAtTransaction: Double? = null,
) {
    val isIncome: Boolean
        get() = type.equals("Income", ignoreCase = true) || type == "إيراد"
    val isExpense: Boolean
        get() = type.equals("Expense", ignoreCase = true) || type == "مصروف"
}

data class ShopExpenseModel(
    val id: Int,
    val date: Date,
    val amountUsd: Double,
    val originalAmount: Double,
    val currency: String,
    val exchangeRateAtTransaction: Double? = null,
    val category: String,
    val description: String,
    val paidTo: String? = null,
    val referenceNumber: String? = null,
    val recordedByName: String? = null,
)

data class ShopExpensesSummaryModel(
    val currentBalanceUsd: Double,
    val todayExpensesUsd: Double,
    val todayExpensesSyp: Double,
    val monthExpensesUsd: Double,
    val monthExpensesSyp: Double,
    val filteredExpensesUsd: Double,
    val filteredExpensesSyp: Double,
    val activeExchangeRate: Double,
    val filteredCount: Int,
)

data class BackupRecord(
    val id: Int,
    val fileName: String,
    val filePath: String,
    val fileSize: Long,
    val backupType: String,
    val status: String,
    val description: String,
    val createdAt: Date,
    val createdBy: String,
    val errorMessage: String? = null,
)

data class ReportSummaryModel(
    val fromDate: Date,
    val toDate: Date,
    val invoicesCount: Int,
    val purchasesCount: Int,
    val totalSales: Double,
    val totalDiscount: Double,
    val totalProfit: Double,
    val totalPurchases: Double,
    val totalExpenses: Double,
    val totalIncome: Double,
    val netCashFlow: Double,
    val marginPercent: Double,
    val totalCustomerDebt: Double,
    val totalSupplierDebt: Double,
    val topProducts: List<NameValuePoint>,
    val categorySales: List<NameValuePoint>,
)

@androidx.compose.runtime.Immutable
data class ChartPoint(
    val label: String,
    val sales: Double,
    val profit: Double,
)

@androidx.compose.runtime.Immutable
data class NameValuePoint(
    val name: String,
    val value: Double,
)

@androidx.compose.runtime.Immutable
data class DashboardData(
    val selectedYear: Int,
    val todaySales: Double,
    val todayProfit: Double,
    val todaySalesCount: Int,
    val weekSales: Double,
    val weekProfit: Double,
    val monthSales: Double,
    val monthProfit: Double,
    val monthExpenses: Double,
    val totalProducts: Int,
    val totalCustomers: Int,
    val lowStockCount: Int,
    val outOfStockCount: Int,
    val activeExchangeRate: Double,
    val last7Days: List<ChartPoint>,
    val monthlySales: List<ChartPoint>,
    val categorySales: List<NameValuePoint>,
    val availableYears: List<Int> = emptyList(),
    val profitByCategory: List<NameValuePoint> = emptyList(),
    val topSellingProducts: List<NameValuePoint> = emptyList(),
    val topProfitableProducts: List<NameValuePoint> = emptyList(),
    val inventoryByCategory: List<NameValuePoint> = emptyList(),
) {
    val monthMarginPercent: Double
        get() = com.hassani.electricalpos.electrical_pos_mobile.core.MoneyMath.marginPercent(monthProfit, monthSales)
}
