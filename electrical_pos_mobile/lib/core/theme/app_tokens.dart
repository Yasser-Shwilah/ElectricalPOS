import 'package:material_ui/material_ui.dart';

/// Centralized Liquid Glass spacing, radii, blur, and motion tokens.
abstract final class AppTokens {
  // Spacing scale (4pt base grid)
  static const double s2 = 2;
  static const double s4 = 4;
  static const double s6 = 6;
  static const double s8 = 8;
  static const double s10 = 10;
  static const double s12 = 12;
  static const double s14 = 14;
  static const double s16 = 16;
  static const double s18 = 18;
  static const double s20 = 20;
  static const double s24 = 24;
  static const double s28 = 28;
  static const double s32 = 32;

  // Unified corner radius system
  static const double rXs = 8;
  static const double rSm = 12;
  static const double rMd = 16;
  static const double rLg = 20;
  static const double rXl = 24;
  static const double rSheet = 28;
  static const double rPill = 999;

  // Calibrated real-time blur intensities (reserved for floating chrome/dialogs only)
  static const double blurFloating = 18;
  static const double blurChrome = 24;

  // Motion durations (purposeful, fast, never interrupts productivity)
  static const Duration fast = Duration(milliseconds: 140);
  static const Duration standard = Duration(milliseconds: 240);
  static const Duration medium = Duration(milliseconds: 320);
  static const Duration slow = Duration(milliseconds: 480);

  // Apple-calibrated curves
  static const Curve easeOut = Cubic(0.22, 1.0, 0.36, 1.0);
  static const Curve easeInOut = Cubic(0.45, 0.0, 0.55, 1.0);
  static const Curve spring = Cubic(0.18, 0.9, 0.25, 1.0);

  // Tabular numerals helper for crisp financial alignment
  static const List<FontFeature> tabular = [FontFeature.tabularFigures()];
}
