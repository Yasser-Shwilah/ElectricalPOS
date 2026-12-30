package com.hassani.electricalpos.electrical_pos_mobile

import com.hassani.electricalpos.electrical_pos_mobile.core.PosMotion
import com.hassani.electricalpos.electrical_pos_mobile.core.PosMotionDurations
import com.hassani.electricalpos.electrical_pos_mobile.theme.PosElevation
import com.hassani.electricalpos.electrical_pos_mobile.theme.PosIconSizes
import com.hassani.electricalpos.electrical_pos_mobile.theme.PosOpacity
import com.hassani.electricalpos.electrical_pos_mobile.theme.PosRadii
import com.hassani.electricalpos.electrical_pos_mobile.theme.PosSpacing
import com.hassani.electricalpos.electrical_pos_mobile.theme.PosTouchTarget
import com.hassani.electricalpos.electrical_pos_mobile.theme.posGlassSurfaceTokens
import com.hassani.electricalpos.electrical_pos_mobile.theme.posSemanticColors
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DesignSystemTokensTest {
    @Test
    fun spacingAndRadiiScalesAreStrictlyOrdered() {
        assertTrue(PosSpacing.xxs < PosSpacing.xs)
        assertTrue(PosSpacing.xs < PosSpacing.sm)
        assertTrue(PosSpacing.sm < PosSpacing.md)
        assertTrue(PosSpacing.md < PosSpacing.lg)
        assertTrue(PosSpacing.lg < PosSpacing.xl)
        assertTrue(PosSpacing.xl < PosSpacing.xxl)

        assertTrue(PosRadii.xs < PosRadii.sm)
        assertTrue(PosRadii.sm < PosRadii.md)
        assertTrue(PosRadii.md < PosRadii.lg)
        assertTrue(PosRadii.lg < PosRadii.cardCompact)
        assertTrue(PosRadii.cardCompact < PosRadii.card)
        assertTrue(PosRadii.card < PosRadii.cardLarge)
        assertTrue(PosRadii.cardLarge < PosRadii.hero)
        assertTrue(PosRadii.hero < PosRadii.sheet)
    }

    @Test
    fun touchTargetsIconsAndMotionDurationsStayWithinSafeBounds() {
        assertTrue(PosTouchTarget.minimum.value >= 44f)
        assertTrue(PosElevation.none.value == 0f)
        assertTrue(PosElevation.toast > PosElevation.floating)
        assertTrue(PosIconSizes.badgeSm < PosIconSizes.badgeMd)
        assertTrue(PosIconSizes.badgeMd < PosIconSizes.badgeLg)

        assertTrue(PosOpacity.disabled in 0f..1f)
        assertTrue(PosOpacity.tintSoft < PosOpacity.tintMedium)

        assertTrue(PosMotionDurations.MICRO < PosMotionDurations.SMALL)
        assertTrue(PosMotionDurations.SMALL < PosMotionDurations.STANDARD)
        assertTrue(PosMotionDurations.STANDARD < PosMotionDurations.EMPHASIS)
        assertTrue(PosMotionDurations.EMPHASIS < PosMotionDurations.REVEAL)
        assertTrue(PosMotionDurations.REVEAL <= PosMotionDurations.COUNTER)
    }

    @Test
    fun lightAndDarkGlassSurfaceTokensAreDistinctAndConsistent() {
        val dark = posGlassSurfaceTokens(isDark = true)
        val light = posGlassSurfaceTokens(isDark = false)
        assertNotEquals(dark.cardFillTop, light.cardFillTop)
        assertNotEquals(dark.cardFillSolid, light.cardFillSolid)
        assertNotEquals(dark.chipSurface, light.chipSurface)
        assertNotEquals(dark.trackSurface, light.trackSurface)
        assertNotEquals(dark.thumbSurface, light.thumbSurface)

        val darkSemantic = posSemanticColors(isDark = true)
        val lightSemantic = posSemanticColors(isDark = false)
        assertTrue(darkSemantic.isDark)
        assertTrue(!lightSemantic.isDark)
        assertNotEquals(darkSemantic.accent, lightSemantic.accent)
        assertTrue(darkSemantic.chartPalette.size >= 5)
        assertTrue(lightSemantic.chartPalette.size >= 5)
    }

    @Test
    fun motionFactoryReturnsSpecsWithoutError() {
        // Ensures centralized specs instantiate cleanly for both standard and reduced motion modes.
        val snapStandard = PosMotion.standard<Float>(reducedMotion = true)
        val springStandard = PosMotion.standard<Float>(reducedMotion = false)
        assertNotEquals(snapStandard, springStandard)
        assertNotEquals(PosMotion.snappy<Float>(true), PosMotion.snappy<Float>(false))
        assertNotEquals(PosMotion.colorSpec(reducedMotion = true), PosMotion.colorSpec(reducedMotion = false))
    }
}
