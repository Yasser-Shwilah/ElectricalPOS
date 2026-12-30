package com.hassani.electricalpos.electrical_pos_mobile

import com.hassani.electricalpos.electrical_pos_mobile.core.AnalyticsPeriod
import com.hassani.electricalpos.electrical_pos_mobile.core.DashboardAnalyticsEngine
import com.hassani.electricalpos.electrical_pos_mobile.core.DashboardCurrency
import com.hassani.electricalpos.electrical_pos_mobile.core.RankingSort
import com.hassani.electricalpos.electrical_pos_mobile.core.TrendGranularity
import com.hassani.electricalpos.electrical_pos_mobile.data.CashTransactionModel
import com.hassani.electricalpos.electrical_pos_mobile.data.DemoData
import com.hassani.electricalpos.electrical_pos_mobile.data.ProductModel
import com.hassani.electricalpos.electrical_pos_mobile.data.PurchaseRecord
import com.hassani.electricalpos.electrical_pos_mobile.data.SaleItemDetail
import com.hassani.electricalpos.electrical_pos_mobile.data.SaleRecord
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.Date

class DashboardAnalyticsTest {

    @Test
    fun computeDeltaHandlesZeroAndMissingPreviousWithoutFabricatingPercent() {
        val noPrev = DashboardAnalyticsEngine.computeDelta(500.0, null)
        assertFalse(noPrev.hasComparison)
        assertNull(noPrev.percentChange)

        val zeroPrev = DashboardAnalyticsEngine.computeDelta(500.0, 0.0)
        assertTrue(zeroPrev.hasComparison)
        assertEquals(500.0, zeroPrev.absoluteDiff!!, 0.0)
        assertNull(zeroPrev.percentChange) // Never fabricate 0% or Infinity%

        val growth = DashboardAnalyticsEngine.computeDelta(1200.0, 1000.0)
        assertTrue(growth.isUp)
        assertEquals(200.0, growth.absoluteDiff!!, 0.0)
        assertEquals(20.0, growth.percentChange!!, 0.01)

        val decline = DashboardAnalyticsEngine.computeDelta(750.0, 1000.0)
        assertTrue(decline.isDown)
        assertEquals(-250.0, decline.absoluteDiff!!, 0.0)
        assertEquals(-25.0, decline.percentChange!!, 0.01)
    }

    @Test
    fun emptyDatasetProducesZeroMetricsAndZeroFakeInsights() {
        val now = Date()
        val window = DashboardAnalyticsEngine.resolveWindow(AnalyticsPeriod.TODAY, now = now)
        val kpi = DashboardAnalyticsEngine.buildKpiSnapshot(
            period = AnalyticsPeriod.TODAY,
            window = window,
            dashboard = null,
            serverReport = null,
            prevServerReport = null,
            invoices = emptyList(),
            purchases = emptyList(),
            cashTransactions = emptyList(),
            shopExpenses = emptyList(),
        )
        assertEquals(0.0, kpi.revenueUsd, 0.0)
        assertEquals(0.0, kpi.grossProfitUsd, 0.0)
        assertEquals(0.0, kpi.operatingExpensesUsd, 0.0)
        assertEquals(0.0, kpi.purchaseCostsUsd, 0.0)
        assertFalse(kpi.revenueDelta.hasComparison)

        val insights = DashboardAnalyticsEngine.generateInsights(
            kpi = kpi,
            period = AnalyticsPeriod.TODAY,
            dashboard = null,
            products = emptyList(),
            invoices = emptyList(),
            currency = DashboardCurrency.USD,
            exchangeRate = 11_500.0,
        )
        assertTrue(insights.isEmpty())
    }

    @Test
    fun kpiSnapshotStrictlySeparatesRevenueGrossProfitExpensesAndPurchases() {
        val now = Date()
        val window = DashboardAnalyticsEngine.resolveWindow(AnalyticsPeriod.TODAY, now = now)
        val sale = SaleRecord(
            id = 1,
            invoiceNumber = "INV-1",
            date = now,
            totalAmount = 1000.0,
            discount = 50.0,
            profit = 220.0,
            currency = "USD",
            itemsCount = 1,
            items = listOf(SaleItemDetail(101, "براد", 1, 1050.0, 1050.0, 50.0)),
        )
        val purchase = PurchaseRecord(
            id = 1,
            date = now,
            supplierId = 1,
            supplierName = "مورد",
            totalAmount = 780.0,
            paidAmount = 400.0,
            debt = 380.0,
            isPaid = false,
            itemsCount = 1,
        )
        val expense = CashTransactionModel(
            id = 1,
            date = now,
            type = "Expense",
            amountUsd = 70.0,
            currency = "USD",
            originalAmount = 70.0,
            description = "كهرباء",
        )

        val kpi = DashboardAnalyticsEngine.buildKpiSnapshot(
            period = AnalyticsPeriod.TODAY,
            window = window,
            dashboard = null,
            serverReport = null,
            prevServerReport = null,
            invoices = listOf(sale),
            purchases = listOf(purchase),
            cashTransactions = listOf(expense),
            shopExpenses = emptyList(),
        )

        assertEquals(1000.0, kpi.revenueUsd, 0.0)
        assertEquals(220.0, kpi.grossProfitUsd, 0.0)
        assertEquals(50.0, kpi.discountUsd, 0.0)
        assertEquals(70.0, kpi.operatingExpensesUsd, 0.0)
        assertEquals(780.0, kpi.purchaseCostsUsd, 0.0)
        assertEquals(150.0, kpi.netOperatingUsd, 0.0) // 220 - 70 (NOT minus purchase costs!)
        assertEquals(22.0, kpi.grossMarginPercent, 0.01)
    }

    @Test
    fun allPeriodWindowsProduceValidNonOverlappingComparisonRanges() {
        val now = Calendar.getInstance().apply { set(2026, Calendar.DECEMBER, 15, 14, 0, 0) }.time
        AnalyticsPeriod.entries.forEach { period ->
            val w = DashboardAnalyticsEngine.resolveWindow(
                period = period,
                now = now,
                customFrom = Calendar.getInstance().apply { set(2026, Calendar.DECEMBER, 10) }.time,
                customTo = now,
            )
            assertFalse("${period.name} from must not be after to", w.from.after(w.to))
            assertFalse("${period.name} prevFrom must not be after prevTo", w.prevFrom.after(w.prevTo))
            assertTrue("${period.name} prevTo must precede current from", w.prevTo.before(w.from))
        }
    }

    @Test
    fun dualCurrencyConversionAndAbbreviationRespectExchangeRate() {
        val rate = 11_500.0
        assertEquals(100.0, DashboardAnalyticsEngine.toDisplayAmount(100.0, DashboardCurrency.USD, rate), 0.0)
        assertEquals(1_150_000.0, DashboardAnalyticsEngine.toDisplayAmount(100.0, DashboardCurrency.SYP, rate), 0.0)
        assertTrue(DashboardAnalyticsEngine.formatAbbreviated(2_500.0, DashboardCurrency.USD, rate).contains("2.5k"))
        assertTrue(DashboardAnalyticsEngine.formatAbbreviated(100.0, DashboardCurrency.SYP, rate).contains("1.2M"))
    }

    @Test
    fun rankingAndInsightsProduceAccurateEvidenceBackedResults() {
        val products = listOf(
            ProductModel(1, "غسالة LG", 2, "غسالات", 400.0, 500.0, quantity = 0),
            ProductModel(2, "براد سامسونج", 1, "برادات", 500.0, 640.0, quantity = 3),
            ProductModel(3, "خلاط براون", 5, "مطبخ", 50.0, 80.0, quantity = 15),
        )
        val dash = DemoData.createDashboard(11_500.0)
        val now = Date()
        val invoices = listOf(
            SaleRecord(
                id = 1,
                invoiceNumber = "INV-1",
                date = now,
                totalAmount = 640.0,
                discount = 0.0,
                profit = 140.0,
                currency = "USD",
                itemsCount = 1,
                items = listOf(SaleItemDetail(2, "براد سامسونج", 1, 640.0, 640.0)),
            ),
        )

        val desc = DashboardAnalyticsEngine.buildProductPerformance(products, invoices, dash, RankingSort.VALUE_DESC)
        assertEquals("براد سامسونج", desc.first().name)

        val alpha = DashboardAnalyticsEngine.buildProductPerformance(products, invoices, dash, RankingSort.ALPHA_ASC)
        assertEquals("براد سامسونج", alpha.first().name)

        val trendDaily = DashboardAnalyticsEngine.buildTrendSeries(TrendGranularity.DAILY, dash, invoices, emptyList(), emptyList(), emptyList(), now)
        assertEquals(7, trendDaily.size)

        val kpi = DashboardAnalyticsEngine.buildKpiSnapshot(
            period = AnalyticsPeriod.THIS_MONTH,
            window = DashboardAnalyticsEngine.resolveWindow(AnalyticsPeriod.THIS_MONTH, now),
            dashboard = dash,
            serverReport = null,
            prevServerReport = null,
            invoices = invoices,
            purchases = emptyList(),
            cashTransactions = emptyList(),
            shopExpenses = emptyList(),
        )
        val insights = DashboardAnalyticsEngine.generateInsights(kpi, AnalyticsPeriod.THIS_MONTH, dash, products, invoices, DashboardCurrency.USD, 11_500.0)
        assertNotNull(insights.firstOrNull { it.id == "stock_out" })
        assertNotNull(insights.firstOrNull { it.id == "stock_low" })
        assertNotNull(insights.firstOrNull { it.id == "top_category" })
        assertNotNull(insights.firstOrNull { it.id == "slow_movers" })
    }
}
