package com.hassani.electricalpos.electrical_pos_mobile.theme

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hassani.electricalpos.electrical_pos_mobile.R
import com.kyant.capsule.ContinuousRoundedRectangle
import io.github.neoruaa.glasmio.core.GlassAppearance
import io.github.neoruaa.glasmio.core.GlasmioTheme
import io.github.neoruaa.glasmio.core.defaultGlassColors
import io.github.neoruaa.glasmio.core.glasmioColorScheme
import io.github.neoruaa.glasmio.glass.GlassEmphasis
import io.github.neoruaa.glasmio.glass.GlassSurface

val CairoFontFamily = FontFamily(
    Font(R.font.cairo_regular, FontWeight.Normal),
    Font(R.font.cairo_medium, FontWeight.Medium),
    Font(R.font.cairo_semibold, FontWeight.SemiBold),
    Font(R.font.cairo_bold, FontWeight.Bold),
)

@Immutable
data class PosSemanticColors(
    val isDark: Boolean,
    val accent: Color,
    val accentSoft: Color,
    val success: Color,
    val successSoft: Color,
    val warning: Color,
    val warningSoft: Color,
    val danger: Color,
    val dangerSoft: Color,
    val canvasTop: Color,
    val canvasMid: Color,
    val canvasBottom: Color,
    val chartPalette: List<Color>,
    val tabularStyle: TextStyle,
)

val LocalPosSemanticColors = staticCompositionLocalOf {
    posSemanticColors(isDark = true)
}

fun posSemanticColors(isDark: Boolean): PosSemanticColors = if (isDark) {
    PosSemanticColors(
        isDark = true,
        accent = Color(0xFF4EA1FF),
        accentSoft = Color(0x284EA1FF),
        success = Color(0xFF34D399),
        successSoft = Color(0x2434D399),
        warning = Color(0xFFFBBF24),
        warningSoft = Color(0x24FBBF24),
        danger = Color(0xFFFF6B6B),
        dangerSoft = Color(0x26FF6B6B),
        canvasTop = Color(0xFF0A0D12),
        canvasMid = Color(0xFF0F141C),
        canvasBottom = Color(0xFF090B0F),
        chartPalette = listOf(
            Color(0xFF4EA1FF),
            Color(0xFF34D399),
            Color(0xFF8FB8E8),
            Color(0xFFFBBF24),
            Color(0xFFA3B1C6),
        ),
        tabularStyle = TextStyle(
            fontFamily = CairoFontFamily,
            fontFeatureSettings = "tnum",
        ),
    )
} else {
    PosSemanticColors(
        isDark = false,
        accent = Color(0xFF0066D6),
        accentSoft = Color(0x180066D6),
        success = Color(0xFF059669),
        successSoft = Color(0x18059669),
        warning = Color(0xFFD97706),
        warningSoft = Color(0x1CD97706),
        danger = Color(0xFFDC2626),
        dangerSoft = Color(0x18DC2626),
        canvasTop = Color(0xFFF2F5FA),
        canvasMid = Color(0xFFE9EEF5),
        canvasBottom = Color(0xFFF4F6F9),
        chartPalette = listOf(
            Color(0xFF0066D6),
            Color(0xFF059669),
            Color(0xFF3B82F6),
            Color(0xFFD97706),
            Color(0xFF64748B),
        ),
        tabularStyle = TextStyle(
            fontFamily = CairoFontFamily,
            fontFeatureSettings = "tnum",
        ),
    )
}

fun electricalPosTypography(): Typography = Typography(
    displayLarge = TextStyle(fontFamily = CairoFontFamily, fontWeight = FontWeight.Bold, fontSize = 34.sp, lineHeight = 42.sp),
    displayMedium = TextStyle(fontFamily = CairoFontFamily, fontWeight = FontWeight.Bold, fontSize = 28.sp, lineHeight = 36.sp),
    displaySmall = TextStyle(fontFamily = CairoFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 24.sp, lineHeight = 32.sp),
    headlineLarge = TextStyle(fontFamily = CairoFontFamily, fontWeight = FontWeight.Bold, fontSize = 26.sp, lineHeight = 34.sp),
    headlineMedium = TextStyle(fontFamily = CairoFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 22.sp, lineHeight = 29.sp),
    headlineSmall = TextStyle(fontFamily = CairoFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 19.sp, lineHeight = 26.sp),
    titleLarge = TextStyle(fontFamily = CairoFontFamily, fontWeight = FontWeight.Bold, fontSize = 18.sp, lineHeight = 25.sp),
    titleMedium = TextStyle(fontFamily = CairoFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 23.sp),
    titleSmall = TextStyle(fontFamily = CairoFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 20.sp),
    bodyLarge = TextStyle(fontFamily = CairoFontFamily, fontWeight = FontWeight.Medium, fontSize = 16.sp, lineHeight = 24.sp),
    bodyMedium = TextStyle(fontFamily = CairoFontFamily, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 21.sp),
    bodySmall = TextStyle(fontFamily = CairoFontFamily, fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 18.sp),
    labelLarge = TextStyle(fontFamily = CairoFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 20.sp),
    labelMedium = TextStyle(fontFamily = CairoFontFamily, fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 17.sp),
    labelSmall = TextStyle(fontFamily = CairoFontFamily, fontWeight = FontWeight.Medium, fontSize = 11.sp, lineHeight = 15.sp),
)

@Composable
fun ElectricalPosGlasmioTheme(
    isDark: Boolean,
    liquidGlassEnabled: Boolean,
    reduceTransparency: Boolean,
    glassDiffusion: Float,
    content: @Composable () -> Unit,
) {
    val semantic = remember(isDark) { posSemanticColors(isDark) }
    val colorScheme = remember(isDark, semantic.accent) {
        glasmioColorScheme(isDark).copy(
            primary = semantic.accent,
            secondary = semantic.accent,
            background = if (isDark) semantic.canvasTop else semantic.canvasTop,
            surface = if (isDark) Color(0xFF141820) else Color.White,
        )
    }
    val glassColors = remember(isDark, semantic.accent) {
        defaultGlassColors(isDark, semantic.accent).copy(
            groupedBackground = if (isDark) Color(0xFF0A0D12) else Color(0xFFF1F4F8),
            elevatedBackground = if (isDark) Color(0xFF171B22) else Color.White,
        )
    }
    val typography = remember { electricalPosTypography() }
    val appearance = remember(liquidGlassEnabled, reduceTransparency, glassDiffusion) {
        GlassAppearance(
            liquidGlassEnabled = liquidGlassEnabled,
            reduceTransparency = reduceTransparency,
            glassDiffusion = glassDiffusion,
        )
    }

    CompositionLocalProvider(
        LocalLayoutDirection provides LayoutDirection.Rtl,
        LocalPosSemanticColors provides semantic,
    ) {
        GlasmioTheme(
            isDark = isDark,
            colorScheme = colorScheme,
            typography = typography,
            colors = glassColors,
            appearance = appearance,
            content = content,
        )
    }
}

/**
 * Refined monochrome ambient backdrop inspired by Glasmio's Liquid Glass demos.
 * Gives GlassSurface, NavigationBar, Sheets, and Control Lenses real optical depth
 * to refract without loud neon or cliché purple gradients.
 */
@Composable
fun LiquidGlassAmbientBackdrop(modifier: Modifier = Modifier) {
    val semantic = LocalPosSemanticColors.current
    val isDark = semantic.isDark
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(semantic.canvasTop, semantic.canvasMid, semantic.canvasBottom),
                ),
            ),
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Soft cool-blue atmospheric light (upper-right optical source)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = if (isDark) {
                        listOf(Color(0x382864A8), Color(0x14183A63), Color.Transparent)
                    } else {
                        listOf(Color(0x3360A5FA), Color(0x1493C5FD), Color.Transparent)
                    },
                    center = Offset(w * 0.85f, h * 0.10f),
                    radius = w * 0.95f,
                ),
                radius = w * 0.95f,
                center = Offset(w * 0.85f, h * 0.10f),
            )

            // Secondary neutral silver/slate sheen (mid-left depth plane)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = if (isDark) {
                        listOf(Color(0x28455266), Color(0x0E242D3A), Color.Transparent)
                    } else {
                        listOf(Color(0x55FFFFFF), Color(0x1ECBD5E1), Color.Transparent)
                    },
                    center = Offset(w * 0.12f, h * 0.44f),
                    radius = w * 0.85f,
                ),
                radius = w * 0.85f,
                center = Offset(w * 0.12f, h * 0.44f),
            )

            // Subtle lower ambient reflection plane (underneath floating navigation bar)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = if (isDark) {
                        listOf(Color(0x2A1F4B7A), Color(0x0A10243C), Color.Transparent)
                    } else {
                        listOf(Color(0x280066D6), Color(0x0D60A5FA), Color.Transparent)
                    },
                    center = Offset(w * 0.50f, h * 0.93f),
                    radius = w * 0.78f,
                ),
                radius = w * 0.78f,
                center = Offset(w * 0.50f, h * 0.93f),
            )
        }
    }
}

/**
 * Official Al-Hajj Hassani logo framed inside a Glasmio GlassSurface or clean badge.
 * Uses crisp frosted-white ink on dark glass and original deep-navy ink on light surfaces.
 */
@Composable
fun HassaniLogoEmblem(
    size: Dp = 76.dp,
    cornerRadius: Dp = 22.dp,
    useGlassFrame: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val isDark = LocalPosSemanticColors.current.isDark
    val logoRes = if (isDark) R.drawable.brand_logo_light else R.drawable.brand_logo
    val shape = remember(cornerRadius) { ContinuousRoundedRectangle(cornerRadius) }

    if (useGlassFrame) {
        GlassSurface(
            modifier = modifier.size(size),
            shape = shape,
            emphasis = GlassEmphasis.Regular,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(size * 0.16f),
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    painter = painterResource(logoRes),
                    contentDescription = "شعار مركز الحاج حساني",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    } else {
        Image(
            painter = painterResource(logoRes),
            contentDescription = "شعار مركز الحاج حساني",
            contentScale = ContentScale.Fit,
            modifier = modifier.size(size),
        )
    }
}
