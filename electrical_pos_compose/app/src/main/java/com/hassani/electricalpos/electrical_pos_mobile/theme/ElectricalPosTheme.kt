package com.hassani.electricalpos.electrical_pos_mobile.theme

import androidx.compose.foundation.Image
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
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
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
        canvasTop = Color(0xFF0A0D14),
        canvasMid = Color(0xFF101521),
        canvasBottom = Color(0xFF090C12),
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
            platformStyle = PlatformTextStyle(includeFontPadding = false),
        ),
    )
} else {
    PosSemanticColors(
        isDark = false,
        accent = Color(0xFF0066D6),
        accentSoft = Color(0x1A0066D6),
        success = Color(0xFF059669),
        successSoft = Color(0x1A059669),
        warning = Color(0xFFD97706),
        warningSoft = Color(0x1ED97706),
        danger = Color(0xFFDC2626),
        dangerSoft = Color(0x1ADC2626),
        canvasTop = Color(0xFFEEF2F8),
        canvasMid = Color(0xFFE3EAF4),
        canvasBottom = Color(0xFFEDF1F7),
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
            platformStyle = PlatformTextStyle(includeFontPadding = false),
        ),
    )
}

private val arabicLineHeightStyle = LineHeightStyle(
    alignment = LineHeightStyle.Alignment.Center,
    trim = LineHeightStyle.Trim.None,
)

private fun cairoStyle(weight: FontWeight, sizeSp: Int, lineSp: Int): TextStyle = TextStyle(
    fontFamily = CairoFontFamily,
    fontWeight = weight,
    fontSize = sizeSp.sp,
    lineHeight = lineSp.sp,
    lineHeightStyle = arabicLineHeightStyle,
    platformStyle = PlatformTextStyle(includeFontPadding = false),
)

fun electricalPosTypography(): Typography = Typography(
    displayLarge = cairoStyle(FontWeight.Bold, 34, 44),
    displayMedium = cairoStyle(FontWeight.Bold, 28, 38),
    displaySmall = cairoStyle(FontWeight.SemiBold, 24, 34),
    headlineLarge = cairoStyle(FontWeight.Bold, 26, 36),
    headlineMedium = cairoStyle(FontWeight.SemiBold, 22, 31),
    headlineSmall = cairoStyle(FontWeight.SemiBold, 19, 28),
    titleLarge = cairoStyle(FontWeight.Bold, 18, 26),
    titleMedium = cairoStyle(FontWeight.SemiBold, 16, 24),
    titleSmall = cairoStyle(FontWeight.SemiBold, 14, 21),
    bodyLarge = cairoStyle(FontWeight.Medium, 16, 24),
    bodyMedium = cairoStyle(FontWeight.Normal, 14, 22),
    bodySmall = cairoStyle(FontWeight.Normal, 12, 19),
    labelLarge = cairoStyle(FontWeight.SemiBold, 14, 20),
    labelMedium = cairoStyle(FontWeight.Medium, 12, 18),
    labelSmall = cairoStyle(FontWeight.Medium, 11, 16),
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
            background = semantic.canvasTop,
            surface = if (isDark) Color(0xFF141820) else Color.White,
        )
    }
    val glassColors = remember(isDark, semantic.accent) {
        defaultGlassColors(isDark, semantic.accent).copy(
            groupedBackground = if (isDark) Color(0xFF0A0D14) else Color(0xFFEEF2F8),
            elevatedBackground = if (isDark) Color(0xFF171C26) else Color.White,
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
 * Sculpted satin-ribbon monochrome wallpaper inspired by Glasmio's official iOS 27 demo.
 * Provides crisp luminous contours and soft cool-slate curves so real AGSL Liquid Glass
 * surfaces (navigation bar, search button, top toolbar circles, hero card, menus, sheets)
 * display authentic optical refraction and specular edge bends.
 * Cached once per screen size via drawWithCache for locked 120fps performance.
 */
@Composable
fun LiquidGlassAmbientBackdrop(modifier: Modifier = Modifier) {
    val semantic = LocalPosSemanticColors.current
    val isDark = semantic.isDark
    Box(
        modifier = modifier
            .fillMaxSize()
            .drawWithCache {
                val w = size.width
                val h = size.height

                val baseBrush = Brush.linearGradient(
                    colors = if (isDark) {
                        listOf(Color(0xFF070A10), Color(0xFF101829), Color(0xFF0A101B))
                    } else {
                        listOf(Color(0xFFF3F6FB), Color(0xFFDDE7F5), Color(0xFFEAF0F8))
                    },
                    start = Offset(0f, 0f),
                    end = Offset(w, h),
                )

                val glow1Center = Offset(w * 0.88f, h * 0.14f)
                val glow1Radius = w * 0.85f
                val glow1 = Brush.radialGradient(
                    colors = if (isDark) {
                        listOf(Color(0x663B82F6), Color(0x281D4ED8), Color.Transparent)
                    } else {
                        listOf(Color(0x7060A5FA), Color(0x2693C5FD), Color.Transparent)
                    },
                    center = glow1Center,
                    radius = glow1Radius,
                )

                val glow2Center = Offset(w * 0.14f, h * 0.56f)
                val glow2Radius = w * 0.78f
                val glow2 = Brush.radialGradient(
                    colors = if (isDark) {
                        listOf(Color(0x5264748B), Color(0x22334155), Color.Transparent)
                    } else {
                        listOf(Color(0x90FFFFFF), Color(0x30BFDBFE), Color.Transparent)
                    },
                    center = glow2Center,
                    radius = glow2Radius,
                )

                val glow3Center = Offset(w * 0.62f, h * 0.90f)
                val glow3Radius = w * 0.72f
                val glow3 = Brush.radialGradient(
                    colors = if (isDark) {
                        listOf(Color(0x552563EB), Color(0x1C1E3A5F), Color.Transparent)
                    } else {
                        listOf(Color(0x503B82F6), Color(0x1A60A5FA), Color.Transparent)
                    },
                    center = glow3Center,
                    radius = glow3Radius,
                )

                // Sculpted curved satin ribbons (refract dramatically along Liquid Glass edges!)
                val ribbon1 = Path().apply {
                    moveTo(-w * 0.15f, h * 0.24f)
                    cubicTo(w * 0.25f, h * 0.08f, w * 0.72f, h * 0.36f, w * 1.18f, h * 0.16f)
                    lineTo(w * 1.18f, h * 0.36f)
                    cubicTo(w * 0.70f, h * 0.54f, w * 0.22f, h * 0.24f, -w * 0.15f, h * 0.44f)
                    close()
                }
                val ribbon1Brush = Brush.linearGradient(
                    colors = if (isDark) {
                        listOf(Color(0x0AFFFFFF), Color(0x3893C5FD), Color(0x14E2E8F0), Color(0x04FFFFFF))
                    } else {
                        listOf(Color(0x15FFFFFF), Color(0x88FFFFFF), Color(0x4593C5FD), Color(0x10FFFFFF))
                    },
                    start = Offset(0f, h * 0.12f),
                    end = Offset(w, h * 0.48f),
                )
                val ribbon1Edge = Path().apply {
                    moveTo(-w * 0.15f, h * 0.24f)
                    cubicTo(w * 0.25f, h * 0.08f, w * 0.72f, h * 0.36f, w * 1.18f, h * 0.16f)
                }

                val ribbon2 = Path().apply {
                    moveTo(-w * 0.18f, h * 0.68f)
                    cubicTo(w * 0.28f, h * 0.48f, w * 0.70f, h * 0.80f, w * 1.20f, h * 0.58f)
                    lineTo(w * 1.20f, h * 0.78f)
                    cubicTo(w * 0.72f, h * 0.96f, w * 0.26f, h * 0.64f, -w * 0.18f, h * 0.86f)
                    close()
                }
                val ribbon2Brush = Brush.linearGradient(
                    colors = if (isDark) {
                        listOf(Color(0x08FFFFFF), Color(0x2ECBD5E1), Color(0x2C60A5FA), Color(0x06FFFFFF))
                    } else {
                        listOf(Color(0x10FFFFFF), Color(0x78FFFFFF), Color(0x4060A5FA), Color(0x10FFFFFF))
                    },
                    start = Offset(0f, h * 0.55f),
                    end = Offset(w, h * 0.90f),
                )
                val ribbon2Edge = Path().apply {
                    moveTo(-w * 0.18f, h * 0.68f)
                    cubicTo(w * 0.28f, h * 0.48f, w * 0.70f, h * 0.80f, w * 1.20f, h * 0.58f)
                }

                val edgeColor = if (isDark) Color(0x48DBEAFE) else Color(0xB8FFFFFF)
                val edgeStroke = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round)
                val softEdgeColor = if (isDark) Color(0x2493C5FD) else Color(0x663B82F6)
                val softEdgeStroke = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round)

                onDrawBehind {
                    drawRect(baseBrush)
                    drawCircle(glow1, radius = glow1Radius, center = glow1Center)
                    drawCircle(glow2, radius = glow2Radius, center = glow2Center)
                    drawCircle(glow3, radius = glow3Radius, center = glow3Center)
                    drawPath(ribbon1, ribbon1Brush)
                    drawPath(ribbon1Edge, softEdgeColor, style = softEdgeStroke)
                    drawPath(ribbon1Edge, edgeColor, style = edgeStroke)
                    drawPath(ribbon2, ribbon2Brush)
                    drawPath(ribbon2Edge, softEdgeColor, style = softEdgeStroke)
                    drawPath(ribbon2Edge, edgeColor, style = edgeStroke)
                }
            },
    )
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
                    contentDescription = "شعار الحاج حساني للتجارة",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    } else {
        Image(
            painter = painterResource(logoRes),
            contentDescription = "شعار الحاج حساني للتجارة",
            contentScale = ContentScale.Fit,
            modifier = modifier.size(size),
        )
    }
}
