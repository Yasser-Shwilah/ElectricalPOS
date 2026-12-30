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
}
