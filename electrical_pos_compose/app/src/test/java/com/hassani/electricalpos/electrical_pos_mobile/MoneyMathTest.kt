package com.hassani.electricalpos.electrical_pos_mobile

import com.hassani.electricalpos.electrical_pos_mobile.core.MoneyMath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MoneyMathTest {
    @Test
    fun roundUsdMatchesWpfAwayFromZeroRule() {
        assertEquals(1.01, MoneyMath.roundUsd(1.005), 0.0)
        assertEquals(2.35, MoneyMath.roundUsd(2.345), 0.0)
        assertEquals(10.13, MoneyMath.roundUsd(10.125), 0.0)
        assertEquals(0.0, MoneyMath.roundUsd(Double.NaN), 0.0)
        assertEquals(0.0, MoneyMath.roundUsd(Double.POSITIVE_INFINITY), 0.0)
    }

    @Test
    fun additionAndSubtractionAvoidBinaryFloatDrift() {
        assertEquals(0.30, MoneyMath.addUsd(0.1, 0.2), 0.0)
        assertEquals(0.10, MoneyMath.subtractUsd(0.3, 0.2), 0.0)
        assertEquals(30.00, MoneyMath.sumUsd(List(300) { 0.1 }), 0.0)
    }

    @Test
    fun multiplyAndLineNetHandleEdgeCases() {
        assertEquals(1280.00, MoneyMath.multiplyUsd(640.0, 2), 0.0)
        assertEquals(59.97, MoneyMath.multiplyUsd(19.99, 3), 0.0)
        assertEquals(0.0, MoneyMath.lineNetUsd(50.0, 99.0), 0.0)
        assertEquals(40.0, MoneyMath.lineNetUsd(50.0, 10.0), 0.0)
    }

    @Test
    fun usdAndSypConversionsAreExactAndFinite() {
        val rate = 11500.0
        assertEquals(1_443_250.0, MoneyMath.usdToSyp(125.50, rate), 0.0)
        assertEquals(125.50, MoneyMath.sypToUsd(1_443_250.0, rate), 0.0)
        assertEquals(0.0, MoneyMath.sypToUsd(100_000.0, 0.0), 0.0)
        assertEquals(0.0, MoneyMath.usdToSyp(-5.0, rate), 0.0)
        assertEquals(0.0, MoneyMath.sypToUsd(Double.NaN, rate), 0.0)
    }

    @Test
    fun lineDiscountStrictlyClampsToGrossTotal() {
        assertEquals(10.0, MoneyMath.lineDiscountUsd(115_000.0, "SYP", 11500.0, 640.0), 0.0)
        assertEquals(640.0, MoneyMath.lineDiscountUsd(999_999_999.0, "SYP", 11500.0, 640.0), 0.0)
        assertEquals(0.0, MoneyMath.lineDiscountUsd(-50.0, "USD", 11500.0, 640.0), 0.0)
        assertEquals(640.0, MoneyMath.lineDiscountUsd(640.01, "USD", 11500.0, 640.0), 0.0)
        assertEquals(0.0, MoneyMath.lineDiscountUsd(100.0, "SYP", 0.0, 640.0), 0.0)
    }

    @Test
    fun marginPercentAvoidsDivisionByZeroAndNaN() {
        assertEquals(25.0, MoneyMath.marginPercent(25.0, 100.0), 0.0)
        assertEquals(0.0, MoneyMath.marginPercent(25.0, 0.0), 0.0)
        assertEquals(0.0, MoneyMath.marginPercent(Double.NaN, 100.0), 0.0)
        assertFalse(MoneyMath.isPositiveFinite(Double.NaN))
        assertFalse(MoneyMath.isPositiveFinite(0.0))
        assertTrue(MoneyMath.isPositiveFinite(0.01))
    }

    @Test
    fun sumUsdIgnoresNaNAndInfinity() {
        assertEquals(15.50, MoneyMath.sumUsd(listOf(10.0, Double.NaN, 5.50, Double.POSITIVE_INFINITY)), 0.0)
    }

    @Test
    fun sypPerItemDiscountDoesNotRoundTripThroughTwoDecimalUsd() {
        // Reproduces exact reported scenario:
        // $640.00 × 11,500 = 7,360,000 SYP; discount 100 SYP => must equal 7,359,900 SYP (NOT 7,359,885!)
        val lineTotalUsd = 640.0
        val rate = 11_500.0
        assertEquals(7_360_000.0, MoneyMath.lineGrossDisplay(lineTotalUsd, "SYP", rate), 0.0)
        assertEquals(100.0, MoneyMath.lineDiscountDisplay(100.0, "SYP", rate, lineTotalUsd), 0.0)
        assertEquals(7_359_900.0, MoneyMath.lineNetDisplay(lineTotalUsd, 100.0, "SYP", rate), 0.0)

        // Clamping checks
        assertEquals(7_360_000.0, MoneyMath.lineDiscountDisplay(9_999_999.0, "SYP", rate, lineTotalUsd), 0.0)
        assertEquals(0.0, MoneyMath.lineNetDisplay(lineTotalUsd, 9_999_999.0, "SYP", rate), 0.0)
        assertEquals(7_360_000.0, MoneyMath.lineNetDisplay(lineTotalUsd, -50.0, "SYP", rate), 0.0)

        // USD display stays exact to 2 decimals
        assertEquals(614.50, MoneyMath.lineNetDisplay(640.0, 25.50, "USD", rate), 0.0)
    }

    @Test
    fun parseLocalizedDoubleHandlesArabicDigitsAndSeparators() {
        assertEquals(100.0, MoneyMath.parseLocalizedDouble("100")!!, 0.0)
        assertEquals(100.0, MoneyMath.parseLocalizedDouble("١٠٠")!!, 0.0)
        assertEquals(12.5, MoneyMath.parseLocalizedDouble("12,5")!!, 0.0)
        assertEquals(12.5, MoneyMath.parseLocalizedDouble("١٢٫٥")!!, 0.0)
        assertEquals(1000.0, MoneyMath.parseLocalizedDouble("1,000")!!, 0.0)
        assertEquals(7359900.0, MoneyMath.parseLocalizedDouble("7,359,900")!!, 0.0)
        assertEquals(1250.5, MoneyMath.parseLocalizedDouble("1,250.50")!!, 0.0)
        assertEquals(null, MoneyMath.parseLocalizedDouble(""))
        assertEquals(null, MoneyMath.parseLocalizedDouble("   "))
        assertEquals(null, MoneyMath.parseLocalizedDouble("abc"))
    }

    @Test
    fun formatEditableAmountOmitsTrailingZeroNoise() {
        assertEquals("", MoneyMath.formatEditableAmount(0.0, true))
        assertEquals("100", MoneyMath.formatEditableAmount(100.0, true))
        assertEquals("100", MoneyMath.formatEditableAmount(100.0, false))
        assertEquals("12.5", MoneyMath.formatEditableAmount(12.50, false))
        assertEquals("12.75", MoneyMath.formatEditableAmount(12.75, false))
    }
}

