package com.hassani.electricalpos.electrical_pos_mobile

import android.os.Build
import android.os.Bundle
import android.view.Display
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.core.view.WindowCompat
import com.hassani.electricalpos.electrical_pos_mobile.data.PosAppState
import com.hassani.electricalpos.electrical_pos_mobile.theme.ElectricalPosGlasmioTheme
import com.hassani.electricalpos.electrical_pos_mobile.theme.LiquidGlassAmbientBackdrop
import com.hassani.electricalpos.electrical_pos_mobile.ui.components.CinematicStartupOverlay
import com.hassani.electricalpos.electrical_pos_mobile.ui.components.GlassFloatingToast
import com.hassani.electricalpos.electrical_pos_mobile.ui.screens.LoginScreen
import com.hassani.electricalpos.electrical_pos_mobile.ui.screens.MainShell
import io.github.neoruaa.glasmio.glass.GlasmioBackdropHost

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        installCrashLogger()
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.auto(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT),
        )
        requestHighestRefreshRate()
        setContent {
            val scope = rememberCoroutineScope()
            val appState = remember { PosAppState(applicationContext, scope) }
            androidx.compose.runtime.DisposableEffect(appState) {
                onDispose { appState.connectivityObserver.stop() }
            }
            val s = appState.settings
            val reducedMotion = com.hassani.electricalpos.electrical_pos_mobile.core.rememberSystemReducedMotion()
            var showStartup by rememberSaveable { mutableStateOf(true) }

            SideEffect {
                val useDarkSurface = showStartup || s.isDark
                WindowCompat.getInsetsController(window, window.decorView).apply {
                    isAppearanceLightStatusBars = !useDarkSurface
                    isAppearanceLightNavigationBars = !useDarkSurface
                }
            }

            androidx.compose.runtime.CompositionLocalProvider(
                com.hassani.electricalpos.electrical_pos_mobile.core.LocalReducedMotion provides reducedMotion,
            ) {
            ElectricalPosGlasmioTheme(
                isDark = s.isDark,
                liquidGlassEnabled = s.liquidGlassEnabled,
                reduceTransparency = s.reduceTransparency,
                glassDiffusion = s.glassDiffusion,
            ) {
                Box(Modifier.fillMaxSize()) {
                    Crossfade(
                        targetState = appState.isAuthenticated,
                        animationSpec = com.hassani.electricalpos.electrical_pos_mobile.core.PosMotion.fadeSpec(190, reducedMotion),
                        label = "auth_switch",
                    ) { authenticated ->
                        if (authenticated) {
                            MainShell(state = appState)
                        } else {
                            GlasmioBackdropHost(
                                modifier = Modifier.fillMaxSize(),
                                sampledContent = { LiquidGlassAmbientBackdrop() },
                                overlayContent = {
                                    Box(Modifier.fillMaxSize()) {
                                        LoginScreen(state = appState)
                                        GlassFloatingToast(
                                            message = appState.toastMessage,
                                            onDismiss = { appState.clearToast() },
                                            modifier = Modifier.align(Alignment.TopCenter),
                                        )
                                    }
                                },
                            )
                        }
                    }

                    if (showStartup) {
                        CinematicStartupOverlay(onFinished = { showStartup = false })
                    }
                }
            }
            }
        }
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        requestHighestRefreshRate()
    }

    override fun onResume() {
        super.onResume()
        requestHighestRefreshRate()
    }

    private fun installCrashLogger() {
        val previousHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            com.hassani.electricalpos.electrical_pos_mobile.core.PosLogger.error(
                "Crash",
                "Uncaught exception on thread ${thread.name}: ${throwable.message}",
                throwable,
            )
            previousHandler?.uncaughtException(thread, throwable)
        }
    }

    /**
     * Requests the highest native display refresh rate (120Hz / 144Hz) matching the
     * current resolution unless battery saver mode is active.
     */
    private fun requestHighestRefreshRate() {
        try {
            val powerManager = getSystemService(android.content.Context.POWER_SERVICE) as? android.os.PowerManager
            if (powerManager?.isPowerSaveMode == true) return

            val activeDisplay: Display = (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                display
            } else {
                null
            }) ?: @Suppress("DEPRECATION") windowManager.defaultDisplay ?: return

            val currentMode = activeDisplay.mode ?: return
            val bestMode = activeDisplay.supportedModes
                .filter { it.physicalWidth == currentMode.physicalWidth && it.physicalHeight == currentMode.physicalHeight }
                .maxByOrNull { it.refreshRate }
                ?: return

            val attrs = window.attributes
            if (attrs.preferredDisplayModeId != bestMode.modeId || attrs.preferredRefreshRate != bestMode.refreshRate) {
                attrs.preferredDisplayModeId = bestMode.modeId
                attrs.preferredRefreshRate = bestMode.refreshRate
                window.attributes = attrs
            }
        } catch (_: Exception) {
            // Leave system default refresh rate if device restricts mode switching.
        }
    }
}
