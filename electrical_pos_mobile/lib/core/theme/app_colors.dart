import 'package:material_ui/material_ui.dart';

/// Apple iOS 26 Liquid Glass inspired color system.
///
/// Primary direction: calm pearlescent light surfaces, refined sapphire-blue accent,
/// neutral cool-gray depth, and strictly semantic financial colors.
/// Zero neon, zero rainbow/purple/pink gradients.
abstract final class AppColors {
  // Primary Accent — Refined Apple Sapphire Blue
  static const accent = Color(0xFF0066D6);
  static const accentLight = Color(0xFF0A84FF);
  static const accentSoft = Color(0xFF2F88FF);
  static const accentDeep = Color(0xFF004EA8);

  // Semantic Financial & Status Colors (sunlight-legible contrast)
  static const success = Color(0xFF15803D);
  static const successLight = Color(0xFF22A954);
  static const successDark = Color(0xFF34C759);

  static const warning = Color(0xFFB45309);
  static const warningLight = Color(0xFFD97706);
  static const warningDark = Color(0xFFFFB340);

  static const danger = Color(0xFFC81E1E);
  static const dangerLight = Color(0xFFDC2626);
  static const dangerDark = Color(0xFFFF5E54);

  static const info = Color(0xFF0369A1);
  static const infoDark = Color(0xFF5AC8FA);

  // Light Mode Canvas & Surfaces
  static const lightCanvasTop = Color(0xFFF3F6FA);
  static const lightCanvasMid = Color(0xFFEEF2F7);
  static const lightCanvasBottom = Color(0xFFE7EDF5);
  static const lightTextPrimary = Color(0xFF0F172A);
  static const lightTextSecondary = Color(0xFF475569);
  static const lightTextTertiary = Color(0xFF64748B);
  static const lightDivider = Color(0x180F172A);
  static const lightGlassBorder = Color(0xB8FFFFFF);
  static const lightGlassOuterBorder = Color(0x140F172A);
  static const lightInsetFill = Color(0x0D0F172A);
  static const lightSurfaceSolid = Color(0xFFFFFFFF);

  // Dark Mode Canvas & Surfaces (Refined Graphite-Obsidian, zero neon)
  static const darkCanvasTop = Color(0xFF0B0F17);
  static const darkCanvasMid = Color(0xFF0F1522);
  static const darkCanvasBottom = Color(0xFF0D121D);
  static const darkTextPrimary = Color(0xFFF8FAFC);
  static const darkTextSecondary = Color(0xFFCBD5E1);
  static const darkTextTertiary = Color(0xFF8B9AB0);
  static const darkDivider = Color(0x1FFFFFFF);
  static const darkGlassBorder = Color(0x26FFFFFF);
  static const darkGlassOuterBorder = Color(0x14000000);
  static const darkInsetFill = Color(0x14FFFFFF);
  static const darkSurfaceSolid = Color(0xFF151C29);

  // Restrained, refined gradients (accent buttons & subtle glass specular highlights)
  static const primaryButtonGradient = LinearGradient(
    begin: Alignment.topCenter,
    end: Alignment.bottomCenter,
    colors: [Color(0xFF1A7DF0), Color(0xFF0062CC)],
  );

  static const primaryButtonDarkGradient = LinearGradient(
    begin: Alignment.topCenter,
    end: Alignment.bottomCenter,
    colors: [Color(0xFF2190FF), Color(0xFF0A74E6)],
  );

  static const successButtonGradient = LinearGradient(
    begin: Alignment.topCenter,
    end: Alignment.bottomCenter,
    colors: [Color(0xFF1E9E4E), Color(0xFF147D3C)],
  );

  static const dangerButtonGradient = LinearGradient(
    begin: Alignment.topCenter,
    end: Alignment.bottomCenter,
    colors: [Color(0xFFE03131), Color(0xFFC22121)],
  );

  // Subtle chart series palette (refined corporate blues & neutral slate + emerald profit)
  static const chartPalette = <Color>[
    Color(0xFF0066D6),
    Color(0xFF15803D),
    Color(0xFF3B82F6),
    Color(0xFF0E7490),
    Color(0xFFB45309),
    Color(0xFF64748B),
  ];

  static const chartPaletteDark = <Color>[
    Color(0xFF409CFF),
    Color(0xFF34C759),
    Color(0xFF64D2FF),
    Color(0xFF5E9BFF),
    Color(0xFFFFB340),
    Color(0xFF94A3B8),
  ];
}

/// Convenient semantic color lookups that automatically adapt to Light / Dark Liquid Glass.
extension GlassColorsX on BuildContext {
  bool get isDark => Theme.of(this).brightness == Brightness.dark;

  Color get accentColor => isDark ? AppColors.accentLight : AppColors.accent;
  Color get successColor => isDark ? AppColors.successDark : AppColors.success;
  Color get warningColor => isDark ? AppColors.warningDark : AppColors.warning;
  Color get dangerColor => isDark ? AppColors.dangerDark : AppColors.danger;
  Color get infoColor => isDark ? AppColors.infoDark : AppColors.info;

  Color get textColor => isDark ? AppColors.darkTextPrimary : AppColors.lightTextPrimary;
  Color get secondaryTextColor => isDark ? AppColors.darkTextSecondary : AppColors.lightTextSecondary;
  Color get mutedColor => isDark ? AppColors.darkTextTertiary : AppColors.lightTextTertiary;

  Color get dividerColor => isDark ? AppColors.darkDivider : AppColors.lightDivider;
  Color get surfaceColor => isDark ? AppColors.darkSurfaceSolid : AppColors.lightSurfaceSolid;
  Color get surfaceAltColor => isDark ? const Color(0xFF1C2536) : const Color(0xFFF1F5F9);
  Color get insetFill => isDark ? AppColors.darkInsetFill : AppColors.lightInsetFill;
  Color get borderColor => isDark ? AppColors.darkGlassBorder : AppColors.lightGlassOuterBorder;

  List<Color> get chartColors => isDark ? AppColors.chartPaletteDark : AppColors.chartPalette;
}
