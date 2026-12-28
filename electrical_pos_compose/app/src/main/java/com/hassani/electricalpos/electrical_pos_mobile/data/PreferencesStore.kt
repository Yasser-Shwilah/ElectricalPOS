package com.hassani.electricalpos.electrical_pos_mobile.data

import android.content.Context

data class AppSettings(
    val isDark: Boolean = true,
    val liquidGlassEnabled: Boolean = true,
    val reduceTransparency: Boolean = false,
    val glassDiffusion: Float = 0.50f,
    val serverUrl: String = "http://192.168.1.100:5000",
    val hapticsEnabled: Boolean = true,
)

class PreferencesStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("electrical_pos_glasmio", Context.MODE_PRIVATE)

    fun load(): AppSettings = AppSettings(
        isDark = prefs.getBoolean("is_dark", true),
        liquidGlassEnabled = prefs.getBoolean("liquid_glass_enabled", true),
        reduceTransparency = prefs.getBoolean("reduce_transparency", false),
        glassDiffusion = prefs.getFloat("glass_diffusion", 0.50f).coerceIn(0f, 1f),
        serverUrl = prefs.getString("server_url", "http://192.168.1.100:5000") ?: "http://192.168.1.100:5000",
        hapticsEnabled = prefs.getBoolean("haptics_enabled", true),
    )

    fun save(settings: AppSettings) {
        prefs.edit()
            .putBoolean("is_dark", settings.isDark)
            .putBoolean("liquid_glass_enabled", settings.liquidGlassEnabled)
            .putBoolean("reduce_transparency", settings.reduceTransparency)
            .putFloat("glass_diffusion", settings.glassDiffusion.coerceIn(0f, 1f))
            .putString("server_url", settings.serverUrl.trim().trimEnd('/'))
            .putBoolean("haptics_enabled", settings.hapticsEnabled)
            .apply()
    }
}
