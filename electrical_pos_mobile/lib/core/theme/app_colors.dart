import 'package:material_ui/material_ui.dart';

/// Executive FinTech color system matched 1:1 with the Windows 10 WPF app and ECharts dashboard.
abstract final class AppColors {
  // Brand & Semantic Accents
  static const indigo = Color(0xFF4F46E5);
  static const indigoLight = Color(0xFF6366F1);
  static const indigoGlow = Color(0xFF818CF8);
  static const violet = Color(0xFF7C3AED);
  static const emerald = Color(0xFF059669);
  static const emeraldLight = Color(0xFF10B981);
  static const amber = Color(0xFFD97706);
  static const amberLight = Color(0xFFF59E0B);
  static const sky = Color(0xFF0284C7);
  static const skyLight = Color(0xFF0EA5E9);
  static const crimson = Color(0xFFDC2626);
  static const roseLight = Color(0xFFFB7185);

  // Light Mode Surfaces
  static const lightBg = Color(0xFFF4F6FA);
  static const lightSurface = Color(0xFFFFFFFF);
  static const lightSurfaceAlt = Color(0xFFF8FAFC);
  static const lightBorder = Color(0xFFE2E8F0);
  static const lightText = Color(0xFF0F172A);
  static const lightTextSecondary = Color(0xFF64748B);

  // Dark Mode Surfaces
  static const darkBg = Color(0xFF090E1A);
  static const darkSurface = Color(0xFF111827);
  static const darkSurfaceAlt = Color(0xFF172033);
  static const darkBorder = Color(0xFF1F2A44);
  static const darkText = Color(0xFFF8FAFC);
  static const darkTextSecondary = Color(0xFF94A3B8);

  // Gradients
  static const brandGradient = LinearGradient(
    begin: Alignment.topRight,
    end: Alignment.bottomLeft,
    colors: [Color(0xFF4F46E5), Color(0xFF6366F1), Color(0xFF7C3AED)],
  );

  static const heroGradient = LinearGradient(
    begin: Alignment.topRight,
    end: Alignment.bottomLeft,
    colors: [Color(0xFF0B1120), Color(0xFF17203D), Color(0xFF312E81)],
  );

  static const emeraldGradient = LinearGradient(
    begin: Alignment.topRight,
    end: Alignment.bottomLeft,
    colors: [Color(0xFF059669), Color(0xFF10B981)],
  );

  static const dangerGradient = LinearGradient(
    begin: Alignment.topRight,
    end: Alignment.bottomLeft,
    colors: [Color(0xFFDC2626), Color(0xFFEF4444)],
  );
}

extension ThemeContextX on BuildContext {
  bool get isDark => Theme.of(this).brightness == Brightness.dark;
  Color get bgColor => isDark ? AppColors.darkBg : AppColors.lightBg;
  Color get surfaceColor => isDark ? AppColors.darkSurface : AppColors.lightSurface;
  Color get surfaceAltColor => isDark ? AppColors.darkSurfaceAlt : AppColors.lightSurfaceAlt;
  Color get borderColor => isDark ? AppColors.darkBorder : AppColors.lightBorder;
  Color get textColor => isDark ? AppColors.darkText : AppColors.lightText;
  Color get mutedColor => isDark ? AppColors.darkTextSecondary : AppColors.lightTextSecondary;
}
