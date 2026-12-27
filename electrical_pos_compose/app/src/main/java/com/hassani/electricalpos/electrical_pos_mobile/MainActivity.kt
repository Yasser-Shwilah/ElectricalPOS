package com.hassani.electricalpos.electrical_pos_mobile

import android.os.Bundle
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.core.view.WindowCompat
import com.hassani.electricalpos.electrical_pos_mobile.data.PosAppState
import com.hassani.electricalpos.electrical_pos_mobile.theme.ElectricalPosGlasmioTheme
import com.hassani.electricalpos.electrical_pos_mobile.theme.LiquidGlassAmbientBackdrop
import com.hassani.electricalpos.electrical_pos_mobile.ui.components.GlassFloatingToast
import com.hassani.electricalpos.electrical_pos_mobile.ui.screens.LoginScreen
import com.hassani.electricalpos.electrical_pos_mobile.ui.screens.MainShell
import io.github.neoruaa.glasmio.glass.GlasmioBackdropHost
import io.github.neoruaa.glasmio.ui.GlasmioTextSelectionHost

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.auto(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT),
        )
        setContent {
            val scope = rememberCoroutineScope()
            val appState = remember { PosAppState(applicationContext, scope) }
            val s = appState.settings

            SideEffect {
                WindowCompat.getInsetsController(window, window.decorView).apply {
                    isAppearanceLightStatusBars = !s.isDark
                    isAppearanceLightNavigationBars = !s.isDark
                }
            }

            ElectricalPosGlasmioTheme(
                isDark = s.isDark,
                liquidGlassEnabled = s.liquidGlassEnabled,
                reduceTransparency = s.reduceTransparency,
                glassDiffusion = s.glassDiffusion,
            ) {
                Crossfade(
                    targetState = appState.isAuthenticated,
                    animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
                    label = "auth_switch",
                ) { authenticated ->
                    if (authenticated) {
                        // MainShell provides LocalGlassBackdrop, LocalBlurBackdrop, AND GlasmioTextSelectionHost
                        MainShell(state = appState)
                    } else {
                        GlasmioBackdropHost(
                            modifier = Modifier.fillMaxSize(),
                            sampledContent = { LiquidGlassAmbientBackdrop() },
                            overlayContent = {
                                GlasmioTextSelectionHost {
                                    Box(Modifier.fillMaxSize()) {
                                        LoginScreen(state = appState)
                                        GlassFloatingToast(
                                            message = appState.toastMessage,
                                            onDismiss = { appState.clearToast() },
                                            modifier = Modifier.align(Alignment.TopCenter),
                                        )
                                    }
                                }
                            },
                        )
                    }
                }
            }
        }
    }
}
