package com.hassani.electricalpos.electrical_pos_mobile

import com.hassani.electricalpos.electrical_pos_mobile.core.AdvisorConfidence
import com.hassani.electricalpos.electrical_pos_mobile.core.DashboardCurrency
import com.hassani.electricalpos.electrical_pos_mobile.core.SmartAdvisorEngine
import com.hassani.electricalpos.electrical_pos_mobile.data.BackupRecord
import com.hassani.electricalpos.electrical_pos_mobile.data.PartnerModel
import com.hassani.electricalpos.electrical_pos_mobile.data.ProductModel
import com.hassani.electricalpos.electrical_pos_mobile.data.PurchaseRecord
import com.hassani.electricalpos.electrical_pos_mobile.data.SaleItemDetail
import com.hassani.electricalpos.electrical_pos_mobile.data.SaleRecord
import com.hassani.electricalpos.electrical_pos_mobile.data.ShopExpenseModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.Date

class SmartAdvisorEngineTest {

    private fun daysAgo(days: Int, hour: Int = 14): Date {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, -days)
        cal.set(Calendar.HOUR_OF_DAY, hour)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.time
    }

    private fun sampleProducts() = listOf(
        ProductModel(1, "كابل نحاس 2.5مم", 1, "كابلات", purchasePrice = 10.0, salePrice = 15.0, modelNumber = "CB-25", quantity = 3),
        ProductModel(2, "قاطع كهربائي 32A", 2, "قواطع", purchasePrice = 4.0, salePrice = 6.0, modelNumber = "BR-32", quantity = 0),
        ProductModel(3, "كشاف طاقة شمسية قديم", 3, "إنارة", purchasePrice = 20.0, salePrice = 28.0, modelNumber = null, quantity = 10),
        ProductModel(4, "مفتاح مفرد اقتصادي", 4, "مفاتيح", purchasePrice = 9.5, salePrice = 10.0, modelNumber = null, quantity = 20),
    )

    @Test
    fun `forecast stays insufficient_data when history has fewer than 5 active days`() {
        val invoices = listOf(
            SaleRecord(1, "INV-1", daysAgo(0), 100.0, 0.0, 25.0, "USD", itemsCount = 1),
            SaleRecord(2, "INV-2", daysAgo(1), 120.0, 0.0, 30.0, "USD", itemsCount = 1),
            SaleRecord(3, "INV-3", daysAgo(2), 90.0, 0.0, 20.0, "USD", itemsCount = 1),
        )
        val brief = SmartAdvisorEngine.buildBrief(
            dashboard = null,
            products = sampleProducts(),
            invoices = invoices,
            purchases = emptyList(),
            customers = emptyList(),
            suppliers = emptyList(),
            cashTransactions = emptyList(),
            shopExpenses = emptyList(),
            backups = emptyList(),
            currency = DashboardCurrency.USD,
            exchangeRate = 12000.0,
        )
        val f7 = brief.forecasts.first { it.horizonDays == 7 }
        assertFalse(f7.available)
        assertEquals(AdvisorConfidence.INSUFFICIENT_DATA, f7.confidence)
        assertEquals(0.0, f7.projectedSalesUsd, 0.001)
    }

    @Test
    fun `dead stock is not flagged when invoice history is shorter than 30 days`() {
        val shortHistory = (0..10).map { d ->
            SaleRecord(
                id = d + 1,
                invoiceNumber = "INV-$d",
                date = daysAgo(d),
                totalAmount = 50.0,
                discount = 0.0,
                profit = 15.0,
                currency = "USD",
                itemsCount = 1,
                items = listOf(SaleItemDetail(1, "كابل نحاس 2.5مم", 2, 15.0, 30.0)),
            )
        }
        val brief = SmartAdvisorEngine.buildBrief(
            dashboard = null,
            products = sampleProducts(),
            invoices = shortHistory,
            purchases = emptyList(),
            customers = emptyList(),
            suppliers = emptyList(),
            cashTransactions = emptyList(),
            shopExpenses = emptyList(),
            backups = emptyList(),
            currency = DashboardCurrency.USD,
            exchangeRate = 12000.0,
        )
        assertTrue(brief.deadStockCandidates.isEmpty())
        val deadAnswer = SmartAdvisorEngine.answerLocally("أين الأصناف الراكدة؟", brief, DashboardCurrency.USD, 12000.0)
        assertTrue(deadAnswer.answer.contains("أقل من 30"))
    }

    @Test
    fun `computes reorder velocity, dead stock, cross-sell pairs, and forecast with 35-day history`() {
        val invoices = (0..34).map { d ->
            SaleRecord(
                id = d + 1,
                invoiceNumber = "INV-$d",
                date = daysAgo(d, hour = 17),
                totalAmount = 100.0,
                discount = 0.0,
                profit = 30.0,
                currency = if (d % 2 == 0) "SYP" else "USD",
                itemsCount = 2,
                items = listOf(
                    SaleItemDetail(1, "كابل نحاس 2.5مم", 3, 15.0, 45.0),
                    SaleItemDetail(2, "قاطع كهربائي 32A", 2, 6.0, 12.0),
                ),
            )
        }
        val fixedNow = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.time
        val brief = SmartAdvisorEngine.buildBrief(
            dashboard = null,
            products = sampleProducts(),
            invoices = invoices,
            purchases = listOf(PurchaseRecord(1, daysAgo(5), 1, "مورد 1", 200.0, 100.0, 100.0, false, 1)),
            customers = listOf(PartnerModel(1, "عميل", "", 350.0)),
            suppliers = listOf(PartnerModel(1, "مورد", "", 100.0)),
            cashTransactions = emptyList(),
            shopExpenses = listOf(
                ShopExpenseModel(1, daysAgo(5), 120.0, 120.0, "USD", null, "إيجار", "إيجار المحل"),
                ShopExpenseModel(2, daysAgo(40), 50.0, 50.0, "USD", null, "كهرباء", "مولدة"),
            ),
            backups = listOf(BackupRecord(1, "old.bak", "/old.bak", 1024L, "Manual", "Completed", "", daysAgo(12), "Admin")),
            currency = DashboardCurrency.USD,
            exchangeRate = 12000.0,
            now = fixedNow,
        )

        // Forecasts available & estimated
        val f7 = brief.forecasts.first { it.horizonDays == 7 }
        assertTrue(f7.available)
        assertEquals(AdvisorConfidence.ESTIMATED, f7.confidence)
        assertTrue(f7.projectedSalesUsd > 0.0)

        // Reorder flags out-of-stock & low-stock fast movers
        assertTrue(brief.reorderCandidates.any { it.productId == 2 })
        assertTrue(brief.reorderCandidates.any { it.productId == 1 })

        // Dead stock flags product 3 (10 * $20 = $200) and product 4 (20 * $9.5 = $190)
        assertTrue(brief.deadStockCandidates.any { it.productId == 3 })
        assertEquals(390.0, brief.deadStockCapitalUsd, 0.01)

        // Cross-sell detects cable + breaker pair
        assertTrue(brief.crossSellPairs.isNotEmpty())
        assertEquals(35, brief.crossSellPairs.first().coPurchaseCount)

        // Backup older than 7 days creates organizational decision
        assertTrue(brief.decisions.any { it.id == "backup_hygiene" })

        // Peak hour detected accurately
        assertEquals(17, brief.peakHour)
    }

    @Test
    fun `colloquial Arabic question routing returns verified local answers`() {
        val brief = SmartAdvisorEngine.buildBrief(
            dashboard = null,
            products = sampleProducts(),
            invoices = emptyList(),
            purchases = emptyList(),
            customers = listOf(PartnerModel(1, "عميل", "", 500.0)),
            suppliers = listOf(PartnerModel(1, "مورد", "", 200.0)),
            cashTransactions = emptyList(),
            shopExpenses = emptyList(),
            backups = emptyList(),
            currency = DashboardCurrency.USD,
            exchangeRate = 12000.0,
        )

        val reorderAns = SmartAdvisorEngine.answerLocally("شو لازم أطلب بضاعة؟", brief, DashboardCurrency.USD, 12000.0)
        assertEquals("local_verified", reorderAns.source)
        assertTrue(reorderAns.headline.contains("المخزون"))

        val debtAns = SmartAdvisorEngine.answerLocally("قديش النا ديون؟", brief, DashboardCurrency.USD, 12000.0)
        assertTrue(debtAns.headline.contains("الذمم"))
        assertTrue(debtAns.metrics.any { it.label == "الصافي" })

        val expAns = SmartAdvisorEngine.answerLocally("وين رايحة المصاريف", brief, DashboardCurrency.USD, 12000.0)
        assertTrue(expAns.headline.contains("المصاريف"))

        val orgAns = SmartAdvisorEngine.answerLocally("بدي نصائح تنظيمية للمحل", brief, DashboardCurrency.USD, 12000.0)
        assertTrue(orgAns.headline.contains("تنظيمية"))
    }
}
