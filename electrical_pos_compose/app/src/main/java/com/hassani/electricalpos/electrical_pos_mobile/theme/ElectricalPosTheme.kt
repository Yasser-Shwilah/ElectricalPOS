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
    val glass: PosGlassSurfaceTokens = posGlassSurfaceTokens(isDark),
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
        canvasTop = Color(0xFF07090D),
        canvasMid = Color(0xFF0D1118),
        canvasBottom = Color(0xFF080B10),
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
        glass = posGlassSurfaceTokens(isDark = true),
    )
} else {
    PosSemanticColors(
        isDark = false,
        accent = Color(0xFF0B5CD6),
        accentSoft = Color(0x160B5CD6),
        success = Color(0xFF059669),
        successSoft = Color(0x16059669),
        warning = Color(0xFFD97706),
        warningSoft = Color(0x1AD97706),
        danger = Color(0xFFDC2626),
        dangerSoft = Color(0x16DC2626),
        canvasTop = Color(0xFFF6F8FB),
        canvasMid = Color(0xFFEDF1F6),
        canvasBottom = Color(0xFFF4F6FA),
        chartPalette = listOf(
            Color(0xFF0B5CD6),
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
        glass = posGlassSurfaceTokens(isDark = false),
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
            surface = if (isDark) Color(0xFF11161F) else Color.White,
        )
    }
    val glassColors = remember(isDark, semantic.accent) {
        defaultGlassColors(isDark, semantic.accent).copy(
            groupedBackground = if (isDark) Color(0xFF07090D) else Color(0xFFF6F8FB),
            elevatedBackground = if (isDark) Color(0xFF151B25) else Color.White,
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
 * Executive architectural backdrop — "Obsidian Precision" (Dark) & "Alabaster Silk" (Light).
 * Replaces noisy blue ribbons/glows with serene matte-graphite / pearl-alabaster depth,
 * restrained overhead studio lighting, and ultra-fine 45° Apex Prism geometric facets
 * so Liquid Glass surfaces refract crisp high-end structure at locked 120fps.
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

                val baseBrush = Brush.verticalGradient(
                    colors = if (isDark) {
                        listOf(Color(0xFF080A0E), Color(0xFF0E131B), Color(0xFF090C12))
                    } else {
                        listOf(Color(0xFFF7F9FC), Color(0xFFECEFF5), Color(0xFFF3F6FA))
                    },
                )

                // Soft overhead diffused studio wash (neutral titanium / daylight)
                val topLightCenter = Offset(w * 0.50f, -h * 0.04f)
                val topLightRadius = w * 1.15f
                val topLight = Brush.radialGradient(
                    colors = if (isDark) {
                        listOf(Color(0x1EE2E8F0), Color(0x0B94A3B8), Color.Transparent)
                    } else {
                        listOf(Color(0xE6FFFFFF), Color(0x66FFFFFF), Color.Transparent)
                    },
                    center = topLightCenter,
                    radius = topLightRadius,
                )

                // Whisper-deep brand anchor (Apex Prism Deep Navy, never loud neon!)
                val anchorCenter = Offset(w * 0.16f, h * 0.88f)
                val anchorRadius = w * 0.92f
                val anchorGlow = Brush.radialGradient(
                    colors = if (isDark) {
                        listOf(Color(0x22154B9E), Color(0x0E0B1F3A), Color.Transparent)
                    } else {
                        listOf(Color(0x120B1F3A), Color(0x06154B9E), Color.Transparent)
                    },
                    center = anchorCenter,
                    radius = anchorRadius,
                )

                // Subtle architectural 45-degree prism planes (matches AL-HAJ HASSNI Apex Prism DNA)
                val plane1 = Path().apply {
                    moveTo(w * 0.30f, 0f)
                    lineTo(w, 0f)
                    lineTo(w, h * 0.42f)
                    lineTo(w * 0.18f, h * 0.42f)
                    close()
                }
                val plane1Brush = Brush.linearGradient(
                    colors = if (isDark) {
                        listOf(Color(0x0BFFFFFF), Color(0x00FFFFFF))
                    } else {
                        listOf(Color(0x4DFFFFFF), Color(0x00FFFFFF))
                    },
                    start = Offset(w * 0.65f, 0f),
                    end = Offset(w * 0.25f, h * 0.42f),
                )

                val plane2 = Path().apply {
                    moveTo(0f, h * 0.56f)
                    lineTo(w * 0.78f, h * 0.32f)
                    lineTo(w * 0.92f, h * 1.0f)
                    lineTo(0f, h * 1.0f)
                    close()
                }
                val plane2Brush = Brush.linearGradient(
                    colors = if (isDark) {
                        listOf(Color(0x07CBD5E1), Color(0x00000000))
                    } else {
                        listOf(Color(0x36FFFFFF), Color(0x00DCE4F0))
                    },
                    start = Offset(0f, h * 0.50f),
                    end = Offset(w * 0.85f, h * 0.92f),
                )

                // Crisp architectural hairline guides (very delicate, high-precision feel)
                val line1 = Path().apply {
                    moveTo(-w * 0.08f, h * 0.38f)
                    lineTo(w * 0.52f, -h * 0.02f)
                }
                val line2 = Path().apply {
                    moveTo(w * 0.32f, h * 1.02f)
                    lineTo(w * 1.08f, h * 0.54f)
                }
                val hairlineColor = if (isDark) Color(0x14E2E8F0) else Color(0x140B1F3A)
                val hairlineStroke = Stroke(width = 0.8.dp.toPx(), cap = StrokeCap.Round)

                // Edge sheen vignette for deep monitor-grade framing
                val vignette = Brush.radialGradient(
                    colors = if (isDark) {
                        listOf(Color.Transparent, Color(0x48000000))
                    } else {
                        listOf(Color.Transparent, Color(0x0C0B1F3A))
                    },
                    center = Offset(w * 0.5f, h * 0.45f),
                    radius = maxOf(w, h) * 0.80f,
                )

                onDrawBehind {
                    drawRect(baseBrush)
                    drawPath(plane1, plane1Brush)
                    drawPath(plane2, plane2Brush)
                    drawCircle(topLight, radius = topLightRadius, center = topLightCenter)
                    drawCircle(anchorGlow, radius = anchorRadius, center = anchorCenter)
                    drawPath(line1, hairlineColor, style = hairlineStroke)
                    drawPath(line2, hairlineColor, style = hairlineStroke)
                    drawRect(vignette)
                }
            },
    )
}

/**
 * Official AL-HAJ HASSNI TRADING living geometric emblem ("Apex Prism").
 * Renders directly as native Compose vector paths with crisp Light/Dark palette
 * adaptation, optional subtle ambient pulse, and interactive spring tap feedback.
 */
@Composable
fun HassaniLogoEmblem(
    size: Dp = 76.dp,
    cornerRadius: Dp = 22.dp,
    useGlassFrame: Boolean = true,
    ambientPulse: Boolean = false,
    onTap: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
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
                com.hassani.electricalpos.electrical_pos_mobile.ui.components.ApexPrismMark(
                    size = size * 0.68f,
                    ambientPulse = ambientPulse,
                    onTap = onTap,
                )
            }
        }
    } else {
        com.hassani.electricalpos.electrical_pos_mobile.ui.components.ApexPrismMark(
            size = size,
            ambientPulse = ambientPulse,
            onTap = onTap,
            modifier = modifier,
        )
    }
}
