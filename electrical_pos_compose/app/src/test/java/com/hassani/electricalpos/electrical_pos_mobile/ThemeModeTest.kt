package com.hassani.electricalpos.electrical_pos_mobile

import com.hassani.electricalpos.electrical_pos_mobile.data.AppSettings
import com.hassani.electricalpos.electrical_pos_mobile.data.AppThemeMode
import com.hassani.electricalpos.electrical_pos_mobile.data.ConnectionMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemeModeTest {
    @Test
    fun allThemeModeAndSystemCombinationsResolveCorrectly() {
        // 1. System Default + Android Light Mode
        assertFalse(AppThemeMode.SYSTEM.resolveIsDark(systemIsDark = false))
        // 2. System Default + Android Dark Mode
        assertTrue(AppThemeMode.SYSTEM.resolveIsDark(systemIsDark = true))
        // 3 & 4. Live switching while in System Default follows OS appearance immediately
        var osDark = false
        assertFalse(AppThemeMode.SYSTEM.resolveIsDark(osDark))
        osDark = true
        assertTrue(AppThemeMode.SYSTEM.resolveIsDark(osDark))
        osDark = false
        assertFalse(AppThemeMode.SYSTEM.resolveIsDark(osDark))
        // 5. Manual Light Mode ignores Android Dark Mode
        assertFalse(AppThemeMode.LIGHT.resolveIsDark(systemIsDark = true))
        assertFalse(AppThemeMode.LIGHT.resolveIsDark(systemIsDark = false))
        // 6. Manual Dark Mode ignores Android Light Mode
        assertTrue(AppThemeMode.DARK.resolveIsDark(systemIsDark = false))
        assertTrue(AppThemeMode.DARK.resolveIsDark(systemIsDark = true))
    }

    @Test
    fun storedThemeModeMigrationPreservesLegacyChoiceAndDefaultsNewInstallsToSystem() {
        // Fresh install (no theme_mode, no legacy is_dark) => SYSTEM
        assertEquals(
            AppThemeMode.SYSTEM,
            AppThemeMode.fromStored(hasModeKey = false, rawMode = null, legacyIsDark = true, hasLegacyKey = false),
        )
        // Legacy user who had Dark Mode => DARK
        assertEquals(
            AppThemeMode.DARK,
            AppThemeMode.fromStored(hasModeKey = false, rawMode = null, legacyIsDark = true, hasLegacyKey = true),
        )
        // Legacy user who had Light Mode => LIGHT
        assertEquals(
            AppThemeMode.LIGHT,
            AppThemeMode.fromStored(hasModeKey = false, rawMode = null, legacyIsDark = false, hasLegacyKey = true),
        )
        // Explicit saved mode overrides legacy boolean
        assertEquals(
            AppThemeMode.SYSTEM,
            AppThemeMode.fromStored(hasModeKey = true, rawMode = "SYSTEM", legacyIsDark = true, hasLegacyKey = true),
        )
        assertEquals(
            AppThemeMode.LIGHT,
            AppThemeMode.fromStored(hasModeKey = true, rawMode = "LIGHT", legacyIsDark = true, hasLegacyKey = true),
        )
        assertEquals(
            AppThemeMode.DARK,
            AppThemeMode.fromStored(hasModeKey = true, rawMode = "DARK", legacyIsDark = false, hasLegacyKey = true),
        )
        // Corrupted value safely falls back to SYSTEM
        assertEquals(
            AppThemeMode.SYSTEM,
            AppThemeMode.fromStored(hasModeKey = true, rawMode = "UNKNOWN", legacyIsDark = true, hasLegacyKey = true),
        )
    }

    @Test
    fun changingThemeModeDoesNotResetOtherSettings() {
        val initial = AppSettings(
            themeMode = AppThemeMode.SYSTEM,
            liquidGlassEnabled = false,
            reduceTransparency = true,
            glassDiffusion = 0.72f,
            lanUrl = "http://192.168.1.44:5000",
            tailscaleUrl = "http://100.77.88.99:5000",
            connectionMode = ConnectionMode.TAILSCALE,
            hapticsEnabled = false,
        )
        val updated = initial.copy(themeMode = AppThemeMode.LIGHT, isDark = false)
        assertEquals(AppThemeMode.LIGHT, updated.themeMode)
        assertFalse(updated.liquidGlassEnabled)
        assertTrue(updated.reduceTransparency)
        assertEquals(0.72f, updated.glassDiffusion, 0.0f)
        assertEquals(ConnectionMode.TAILSCALE, updated.connectionMode)
        assertEquals("http://100.77.88.99:5000", updated.activeServerUrl)
        assertFalse(updated.hapticsEnabled)
    }
}
