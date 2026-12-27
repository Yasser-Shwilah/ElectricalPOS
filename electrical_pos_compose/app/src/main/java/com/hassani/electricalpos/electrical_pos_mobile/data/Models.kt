package com.hassani.electricalpos.electrical_pos_mobile.data

import java.util.Date

data class UserModel(
    val id: Int,
    val username: String,
    val fullName: String,
    val role: String,
)

data class CategoryModel(
    val id: Int,
    val name: String,
    val productCount: Int,
)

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

data class CartLine(
    val product: ProductModel,
    val quantity: Int,
    val unitPriceUsd: Double,
) {
    val lineTotalUsd: Double get() = quantity * unitPriceUsd
}

data class SaleItemDetail(
    val productId: Int,
    val productName: String,
    val quantity: Int,
    val unitPrice: Double,
    val totalPrice: Double,
)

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

data class PartnerModel(
    val id: Int,
    val name: String,
    val contactInfo: String,
    val totalDebt: Double,
)

data class CashTransactionModel(
    val id: Int,
    val date: Date,
    val type: String, // "Income" or "Expense"
    val amountUsd: Double,
    val currency: String,
    val originalAmount: Double,
    val description: String,
)

data class ChartPoint(
    val label: String,
    val sales: Double,
    val profit: Double,
)

data class NameValuePoint(
    val name: String,
    val value: Double,
)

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
) {
    val monthMarginPercent: Double
        get() = if (monthSales > 0) (monthProfit / monthSales) * 100.0 else 0.0
}
