package com.hassani.electricalpos.electrical_pos_mobile.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Centralized design tokens preserving ElectricalPOS's signature Glasmio Liquid Glass identity.
 * Single source of truth for spacing, radii, elevation, icon sizing, opacity, and glass surfaces.
 */
object PosSpacing {
    val xxs: Dp = 4.dp
    val xs: Dp = 6.dp
    val sm: Dp = 8.dp
    val md: Dp = 12.dp
    val lg: Dp = 16.dp
    val xl: Dp = 20.dp
    val xxl: Dp = 24.dp

    val screenHorizontal: Dp = 16.dp
    val sectionGap: Dp = 14.dp
    val cardPaddingCompact: Dp = 14.dp
    val cardPadding: Dp = 16.dp
    val cardPaddingLarge: Dp = 18.dp
    val heroPadding: Dp = 20.dp
}

object PosRadii {
    val xs: Dp = 10.dp
    val sm: Dp = 12.dp
    val md: Dp = 14.dp
    val lg: Dp = 16.dp
    val xl: Dp = 18.dp
    val cardCompact: Dp = 22.dp
    val card: Dp = 24.dp
    val cardLarge: Dp = 26.dp
    val hero: Dp = 28.dp
    val sheet: Dp = 32.dp
}

object PosElevation {
    val none: Dp = 0.dp
    val subtle: Dp = 2.dp
    val raised: Dp = 6.dp
    val floating: Dp = 10.dp
    val toast: Dp = 14.dp
}

object PosIconSizes {
    val xs: Dp = 11.dp
    val sm: Dp = 14.dp
    val md: Dp = 16.dp
    val lg: Dp = 18.dp
    val xl: Dp = 22.dp
    val badgeSm: Int = 28
    val badgeMd: Int = 32
    val badgeLg: Int = 38
}

object PosTouchTarget {
    val minimum: Dp = 44.dp
    val controlHeight: Dp = 46.dp
    val searchHeight: Dp = 48.dp
}

object PosOpacity {
    val disabled: Float = 0.42f
    val dimmed: Float = 0.36f
    val hairline: Float = 0.45f
    val tintSoft: Float = 0.14f
    val tintMedium: Float = 0.24f
    val borderSubtle: Float = 0.16f
    val borderSpecular: Float = 0.28f
}

/**
 * Theme-aware translucent glassmorphism tokens shared across cards, chips, tracks, and borders.
 * Ensures every screen speaks the exact same Light & Dark Liquid Glass dialect.
 */
@Immutable
data class PosGlassSurfaceTokens(
    val chipSurface: Color,
    val chipSurfaceSubtle: Color,
    val chipBorder: Color,
    val trackSurface: Color,
    val trackBorder: Color,
    val thumbSurface: Color,
    val cardFillTop: Color,
    val cardFillBottom: Color,
    val cardFillSolid: Color,
    val cardBorderTop: Color,
    val cardBorderMid: Color,
    val cardBorderBottom: Color,
    val subtleOverlay: Color,
    val borderSubtle: Color,
    val hairlineSeparator: Color,
    val barTrack: Color,
    val modalGlassTop: Color,
    val modalGlassBottom: Color,
    val secondaryPillBg: Color,
    val chartPurple: Color,
)

fun posGlassSurfaceTokens(isDark: Boolean): PosGlassSurfaceTokens = if (isDark) {
    PosGlassSurfaceTokens(
        chipSurface = Color(0x26FFFFFF),
        chipSurfaceSubtle = Color(0x1CFFFFFF),
        chipBorder = Color(0x24FFFFFF),
        trackSurface = Color(0x300B1018),
        trackBorder = Color(0x20FFFFFF),
        thumbSurface = Color(0x454EA1FF),
        cardFillTop = Color(0xBA1A202B),
        cardFillBottom = Color(0xA3121720),
        cardFillSolid = Color(0xFF171C24),
        cardBorderTop = Color(0x2AFFFFFF),
        cardBorderMid = Color(0x0EFFFFFF),
        cardBorderBottom = Color(0x14FFFFFF),
        subtleOverlay = Color(0x0DFFFFFF),
        borderSubtle = Color(0x22FFFFFF),
        hairlineSeparator = Color(0x1EFFFFFF),
        barTrack = Color(0x14FFFFFF),
        modalGlassTop = Color(0xF21B212C),
        modalGlassBottom = Color(0xEC131821),
        secondaryPillBg = Color(0x14FFFFFF),
        chartPurple = Color(0xFFA78BFA),
    )
} else {
    PosGlassSurfaceTokens(
        chipSurface = Color(0x120B1F3A),
        chipSurfaceSubtle = Color(0x0C0B1F3A),
        chipBorder = Color(0x180B1F3A),
        trackSurface = Color(0x100B1F3A),
        trackBorder = Color(0x140B1F3A),
        thumbSurface = Color(0xFFFFFFFF),
        cardFillTop = Color(0xE8FFFFFF),
        cardFillBottom = Color(0xCEF7F9FC),
        cardFillSolid = Color(0xFFFFFFFF),
        cardBorderTop = Color(0xFFFFFFFF),
        cardBorderMid = Color(0x140B1F3A),
        cardBorderBottom = Color(0x220B1F3A),
        subtleOverlay = Color(0x0A0B1F3A),
        borderSubtle = Color(0x160B1F3A),
        hairlineSeparator = Color(0x140B1F3A),
        barTrack = Color(0x120B1F3A),
        modalGlassTop = Color(0xFAFFFFFF),
        modalGlassBottom = Color(0xF5F6F8FB),
        secondaryPillBg = Color(0x14747480),
        chartPurple = Color(0xFF7C3AED),
    )
}
