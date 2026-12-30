package com.hassani.electricalpos.electrical_pos_mobile

import com.hassani.electricalpos.electrical_pos_mobile.core.PosFormatters
import com.hassani.electricalpos.electrical_pos_mobile.data.DemoData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FormattersAndMathTest {
    @Test
    fun dualCurrencyConversionIsAccurate() {
        val usd = 125.50
        val rate = 11500.0
        assertEquals(PosFormatters.ltr("$125.50"), PosFormatters.currency(usd, "USD", rate))
        assertEquals("${PosFormatters.ltr("1,443,250")} ل.س", PosFormatters.currency(usd, "SYP", rate))
        assertEquals("${PosFormatters.ltr("1$ = 11,500")} ل.س", PosFormatters.exchangeRateLabel(rate))
        assertEquals(PosFormatters.ltr("2 × $640.00"), PosFormatters.qtyTimesPrice(2, PosFormatters.usd(640.0)))
        assertEquals("${PosFormatters.ltr("1 × 7,360,000")} ل.س", PosFormatters.qtyTimesPrice(1, PosFormatters.syp(7_360_000.0)))
        assertEquals("${PosFormatters.ltr("-100")} ل.س", PosFormatters.negativeSyp(100.0))
        assertEquals(PosFormatters.ltr("-$12.50"), PosFormatters.negativeUsd(12.5))
        assertEquals("${PosFormatters.ltr("-100")} ل.س", PosFormatters.negativeCurrency(100.0, isSyp = true))
        assertEquals(PosFormatters.ltr("-$100.00"), PosFormatters.negativeCurrency(100.0, isSyp = false))
    }

    @Test
    fun demoDashboardTotalsAndMarginAreConsistent() {
        val dash = DemoData.createDashboard(11500.0)
        assertTrue(dash.monthSales > 0)
        assertTrue(dash.monthMarginPercent > 15.0 && dash.monthMarginPercent < 30.0)
        assertEquals(7, dash.last7Days.size)
        assertEquals(12, dash.monthlySales.size)
        assertTrue(dash.categorySales.isNotEmpty())
    }

    @Test
    fun demoCatalogContainsValidPricesAndStockStates() {
        val products = DemoData.createProducts()
        assertTrue(products.isNotEmpty())
        assertTrue(products.all { it.salePrice > it.purchasePrice })
        assertTrue(products.any { it.isLowStock })
        assertTrue(products.any { it.isOutOfStock })
    }

    @Test
    fun perItemDiscountCalculatesAndClampsCorrectly() {
        val prod = DemoData.createProducts().first() // salePrice = 640.0
        val usdLine = com.hassani.electricalpos.electrical_pos_mobile.data.CartLine(
            product = prod,
            quantity = 2,
            unitPriceUsd = 640.0,
            discountInCurrency = 80.0,
        )
        assertEquals(1280.0, usdLine.lineTotalUsd, 0.001)
        assertEquals(80.0, usdLine.lineDiscountUsd("USD", 11500.0), 0.001)
        assertEquals(1200.0, usdLine.lineNetUsd("USD", 11500.0), 0.001)

        val sypOverLine = usdLine.copy(quantity = 1, discountInCurrency = 99_999_999.0)
        assertEquals(640.0, sypOverLine.lineDiscountUsd("SYP", 11500.0), 0.001)
        assertEquals(0.0, sypOverLine.lineNetUsd("SYP", 11500.0), 0.001)

        val sypValidLine = usdLine.copy(quantity = 1, discountInCurrency = 115_000.0)
        assertEquals(10.0, sypValidLine.lineDiscountUsd("SYP", 11500.0), 0.001)
        assertEquals(630.0, sypValidLine.lineNetUsd("SYP", 11500.0), 0.001)
    }

    @Test
    fun cashTransactionTypesRecognizeArabicAndEnglish() {
        val incomeEn = com.hassani.electricalpos.electrical_pos_mobile.data.CashTransactionModel(1, java.util.Date(), "Income", 10.0, "USD", 10.0, "")
        val incomeAr = incomeEn.copy(type = "إيراد")
        val expenseEn = incomeEn.copy(type = "Expense")
        val expenseAr = incomeEn.copy(type = "مصروف")

        assertTrue(incomeEn.isIncome && !incomeEn.isExpense)
        assertTrue(incomeAr.isIncome && !incomeAr.isExpense)
        assertTrue(expenseEn.isExpense && !expenseEn.isIncome)
        assertTrue(expenseAr.isExpense && !expenseAr.isIncome)
    }

    @Test
    fun connectionModeResolvesCorrectActiveServerUrl() {
        val base = com.hassani.electricalpos.electrical_pos_mobile.data.AppSettings(
            lanUrl = "http://192.168.1.50:5000/",
            tailscaleUrl = "http://100.77.88.99:5000/",
            connectionMode = com.hassani.electricalpos.electrical_pos_mobile.data.ConnectionMode.LAN,
        )
        assertEquals("http://192.168.1.50:5000", base.activeServerUrl)
        val remote = base.copy(connectionMode = com.hassani.electricalpos.electrical_pos_mobile.data.ConnectionMode.TAILSCALE)
        assertEquals("http://100.77.88.99:5000", remote.activeServerUrl)
    }

    @Test
    fun shopExpenseCategoriesMatchDesktopList() {
        assertEquals(10, DemoData.SHOP_EXPENSE_CATEGORIES.size)
        assertTrue(DemoData.SHOP_EXPENSE_CATEGORIES.contains("إيجار المحل"))
        assertTrue(DemoData.SHOP_EXPENSE_CATEGORIES.contains("رواتب وأجور"))
        assertTrue(DemoData.createShopExpenses().isNotEmpty())
    }
}
