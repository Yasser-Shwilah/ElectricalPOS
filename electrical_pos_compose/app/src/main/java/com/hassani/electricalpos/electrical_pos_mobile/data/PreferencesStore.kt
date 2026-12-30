package com.hassani.electricalpos.electrical_pos_mobile.data

import android.content.Context

enum class AppThemeMode(val label: String) {
    SYSTEM("النظام"),
    LIGHT("فاتح"),
    DARK("داكن");

    fun resolveIsDark(systemIsDark: Boolean): Boolean = when (this) {
        SYSTEM -> systemIsDark
        LIGHT -> false
        DARK -> true
    }

    companion object {
        fun fromStored(hasModeKey: Boolean, rawMode: String?, legacyIsDark: Boolean, hasLegacyKey: Boolean): AppThemeMode {
            if (hasModeKey && !rawMode.isNullOrBlank()) {
                return runCatching { valueOf(rawMode) }.getOrDefault(SYSTEM)
            }
            if (hasLegacyKey) {
                return if (legacyIsDark) DARK else LIGHT
            }
            return SYSTEM
        }
    }
}

data class AppSettings(
    val isDark: Boolean = true,
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val liquidGlassEnabled: Boolean = true,
    val reduceTransparency: Boolean = false,
    val glassDiffusion: Float = 0.50f,
    val serverUrl: String = "http://192.168.1.100:5000",
    val lanUrl: String = "http://192.168.1.100:5000",
    val tailscaleUrl: String = "http://100.64.0.1:5000",
    val connectionMode: ConnectionMode = ConnectionMode.LAN,
    val hapticsEnabled: Boolean = true,
) {
    val activeServerUrl: String
        get() = when (connectionMode) {
            ConnectionMode.TAILSCALE -> tailscaleUrl.ifBlank { serverUrl }
            ConnectionMode.LAN -> lanUrl.ifBlank { serverUrl }
        }.trim().trimEnd('/')
}

class PreferencesStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("electrical_pos_glasmio", Context.MODE_PRIVATE)

    fun load(): AppSettings {
        val legacyUrl = prefs.getString("server_url", "http://192.168.1.100:5000") ?: "http://192.168.1.100:5000"
        val modeName = prefs.getString("connection_mode", ConnectionMode.LAN.name) ?: ConnectionMode.LAN.name
        val mode = runCatching { ConnectionMode.valueOf(modeName) }.getOrDefault(ConnectionMode.LAN)
        val lan = prefs.getString("lan_url", legacyUrl) ?: legacyUrl
        val tailscale = prefs.getString("tailscale_url", if (legacyUrl.contains("100.") || legacyUrl.contains(".ts.net")) legacyUrl else "http://100.64.0.1:5000")
            ?: "http://100.64.0.1:5000"
        val resolved = if (mode == ConnectionMode.TAILSCALE) tailscale else lan

        val hasThemeModeKey = prefs.contains("theme_mode")
        val hasLegacyDarkKey = prefs.contains("is_dark")
        val legacyIsDark = prefs.getBoolean("is_dark", true)
        val themeMode = AppThemeMode.fromStored(
            hasModeKey = hasThemeModeKey,
            rawMode = prefs.getString("theme_mode", null),
            legacyIsDark = legacyIsDark,
            hasLegacyKey = hasLegacyDarkKey,
        )

        return AppSettings(
            isDark = legacyIsDark,
            themeMode = themeMode,
            liquidGlassEnabled = prefs.getBoolean("liquid_glass_enabled", true),
            reduceTransparency = prefs.getBoolean("reduce_transparency", false),
            glassDiffusion = prefs.getFloat("glass_diffusion", 0.50f).coerceIn(0f, 1f),
            serverUrl = resolved,
            lanUrl = lan,
            tailscaleUrl = tailscale,
            connectionMode = mode,
            hapticsEnabled = prefs.getBoolean("haptics_enabled", true),
        )
    }

    fun save(settings: AppSettings) {
        val cleanLan = settings.lanUrl.trim().trimEnd('/')
        val cleanTail = settings.tailscaleUrl.trim().trimEnd('/')
        val active = if (settings.connectionMode == ConnectionMode.TAILSCALE) cleanTail else cleanLan
        prefs.edit()
            .putBoolean("is_dark", settings.isDark)
            .putString("theme_mode", settings.themeMode.name)
            .putBoolean("liquid_glass_enabled", settings.liquidGlassEnabled)
            .putBoolean("reduce_transparency", settings.reduceTransparency)
            .putFloat("glass_diffusion", settings.glassDiffusion.coerceIn(0f, 1f))
            .putString("server_url", active.ifBlank { settings.serverUrl.trim().trimEnd('/') })
            .putString("lan_url", cleanLan)
            .putString("tailscale_url", cleanTail)
            .putString("connection_mode", settings.connectionMode.name)
            .putBoolean("haptics_enabled", settings.hapticsEnabled)
            .apply()
    }
}
