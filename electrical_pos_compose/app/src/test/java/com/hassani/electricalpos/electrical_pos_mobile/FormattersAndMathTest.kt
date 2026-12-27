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
        assertEquals("$125.50", PosFormatters.currency(usd, "USD", rate))
        assertEquals("1,443,250 ل.س", PosFormatters.currency(usd, "SYP", rate))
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
}
