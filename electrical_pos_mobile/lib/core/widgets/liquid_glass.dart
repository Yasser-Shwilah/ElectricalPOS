import 'dart:ui';
import 'package:material_ui/material_ui.dart';
import '../motion/motion_widgets.dart';
import '../theme/app_colors.dart';
import '../theme/app_tokens.dart';

/// Material depth tiers inspired by Apple's iOS 26 Liquid Glass system.
///
/// Only [floating] and [chrome] enable live [BackdropFilter] blur by default so
/// scrolling lists and dense financial grids stay locked at smooth 60–120fps on
/// mid-range Android devices.
enum GlassTier {
  /// Standard translucent card for lists & content groups (fast, zero live blur).
  regular,

  /// Higher-contrast glass card for primary financial KPIs & hero surfaces.
  elevated,

  /// Floating navigation bar / cart capsule with real background refraction blur.
  floating,

  /// Modal sheets, dialogs, and overlays with strong frosted blur & high legibility.
  chrome,

  /// Recessed translucent well for inputs, segmented tracks, and pill containers.
  inset,
}

/// Atmospheric pearlescent light/dark canvas that gives Liquid Glass surfaces
/// subtle, realistic light to refract without distracting saturated blobs.
class LiquidGlassCanvas extends StatelessWidget {
  final Widget child;
  const LiquidGlassCanvas({super.key, required this.child});

  @override
  Widget build(BuildContext context) {
    final dark = context.isDark;
    return DecoratedBox(
      decoration: BoxDecoration(
        gradient: LinearGradient(
          begin: Alignment.topRight,
          end: Alignment.bottomLeft,
          colors: dark
              ? const [AppColors.darkCanvasTop, AppColors.darkCanvasMid, AppColors.darkCanvasBottom]
              : const [AppColors.lightCanvasTop, AppColors.lightCanvasMid, AppColors.lightCanvasBottom],
        ),
      ),
      child: Stack(
        fit: StackFit.expand,
        children: [
          // Very restrained optical cool-blue light wash (upper-right)
          Positioned(
            top: -120,
            right: -90,
            child: IgnorePointer(
              child: Container(
                width: 340,
                height: 340,
                decoration: BoxDecoration(
                  shape: BoxShape.circle,
                  gradient: RadialGradient(
                    colors: [
                      dark ? const Color(0x1C0A84FF) : const Color(0x160A84FF),
                      Colors.transparent,
                    ],
                  ),
                ),
              ),
            ),
          ),
          // Soft neutral slate counter-reflection (lower-left)
          Positioned(
            bottom: -140,
            left: -100,
            child: IgnorePointer(
              child: Container(
                width: 360,
                height: 360,
                decoration: BoxDecoration(
                  shape: BoxShape.circle,
                  gradient: RadialGradient(
                    colors: [
                      dark ? const Color(0x1464D2FF) : const Color(0x18CBD5E1),
                      Colors.transparent,
                    ],
                  ),
                ),
              ),
            ),
          ),
          child,
        ],
      ),
    );
  }
}

/// Core Liquid Glass physical material container with specular highlight edge,
/// delicate inner rim, balanced ambient shadow, and optional live backdrop blur.
class LiquidGlassSurface extends StatelessWidget {
  final Widget child;
  final GlassTier tier;
  final double borderRadius;
  final EdgeInsetsGeometry? padding;
  final EdgeInsetsGeometry? margin;
  final bool? useBlur;
  final Color? tintColor;
  final Color? borderHighlight;
  final double? width;
  final double? height;

  const LiquidGlassSurface({
    super.key,
    required this.child,
    this.tier = GlassTier.regular,
    this.borderRadius = AppTokens.rLg,
    this.padding,
    this.margin,
    this.useBlur,
    this.tintColor,
    this.borderHighlight,
    this.width,
    this.height,
  });

  @override
  Widget build(BuildContext context) {
    final dark = context.isDark;
    final radius = BorderRadius.circular(borderRadius);
    final shouldBlur = useBlur ?? (tier == GlassTier.floating || tier == GlassTier.chrome);
    final sigma = tier == GlassTier.chrome ? AppTokens.blurChrome : AppTokens.blurFloating;

    // Calibrated translucency per tier
    final (Color topFill, Color bottomFill, Color rimColor, List<BoxShadow> shadows) = switch (tier) {
      GlassTier.regular => dark
          ? (const Color(0xB8182030), const Color(0x9E121927), const Color(0x1EFFFFFF), const [
              BoxShadow(color: Color(0x36000000), blurRadius: 14, offset: Offset(0, 6)),
            ])
          : (const Color(0xD6FFFFFF), const Color(0xBAFFFFFF), const Color(0xFFFFFFFF), const [
              BoxShadow(color: Color(0x0A0F172A), blurRadius: 2, offset: Offset(0, 1)),
              BoxShadow(color: Color(0x0D0F172A), blurRadius: 16, offset: Offset(0, 8)),
            ]),
      GlassTier.elevated => dark
          ? (const Color(0xD41B2436), const Color(0xB8131A28), const Color(0x2EFFFFFF), const [
              BoxShadow(color: Color(0x4D000000), blurRadius: 26, offset: Offset(0, 12)),
            ])
          : (const Color(0xEBFFFFFF), const Color(0xD1FFFFFF), const Color(0xFFFFFFFF), const [
              BoxShadow(color: Color(0x0C0F172A), blurRadius: 3, offset: Offset(0, 1)),
              BoxShadow(color: Color(0x140F172A), blurRadius: 26, offset: Offset(0, 12)),
            ]),
      GlassTier.floating => dark
          ? (const Color(0xBA1A2333), const Color(0xA6121926), const Color(0x36FFFFFF), const [
              BoxShadow(color: Color(0x66000000), blurRadius: 28, offset: Offset(0, 12)),
            ])
          : (const Color(0xC9FFFFFF), const Color(0xB0FFFFFF), const Color(0xFFFFFFFF), const [
              BoxShadow(color: Color(0x100F172A), blurRadius: 4, offset: Offset(0, 2)),
              BoxShadow(color: Color(0x180F172A), blurRadius: 28, offset: Offset(0, 12)),
            ]),
      GlassTier.chrome => dark
          ? (const Color(0xE8161E2E), const Color(0xDD111724), const Color(0x2EFFFFFF), const [
              BoxShadow(color: Color(0x70000000), blurRadius: 34, offset: Offset(0, 14)),
            ])
          : (const Color(0xEFFFFFFF), const Color(0xE0F8FAFC), const Color(0xFFFFFFFF), const [
              BoxShadow(color: Color(0x1C0F172A), blurRadius: 32, offset: Offset(0, 12)),
            ]),
      GlassTier.inset => dark
          ? (const Color(0x18FFFFFF), const Color(0x10FFFFFF), const Color(0x18FFFFFF), const <BoxShadow>[])
          : (const Color(0x0B0F172A), const Color(0x070F172A), const Color(0x120F172A), const <BoxShadow>[]),
    };

    final effectiveBorder = borderHighlight ??
        (dark
            ? (tier == GlassTier.inset ? const Color(0x1CFFFFFF) : const Color(0x24FFFFFF))
            : (tier == GlassTier.inset ? const Color(0x120F172A) : const Color(0x140F172A)));

    Widget surface = Container(
      width: width,
      height: height,
      padding: padding,
      decoration: BoxDecoration(
        borderRadius: radius,
        gradient: tintColor != null
            ? LinearGradient(
                begin: Alignment.topCenter,
                end: Alignment.bottomCenter,
                colors: [
                  tintColor!.withValues(alpha: dark ? 0.24 : 0.14),
                  tintColor!.withValues(alpha: dark ? 0.14 : 0.08),
                ],
              )
            : LinearGradient(
                begin: Alignment.topCenter,
                end: Alignment.bottomCenter,
                colors: [topFill, bottomFill],
              ),
        border: Border.all(color: effectiveBorder, width: 0.9),
      ),
      child: child,
    );

    // Add subtle top specular edge highlight (simulates light catching curved glass rim)
    if (tier != GlassTier.inset) {
      surface = Stack(
        children: [
          surface,
          Positioned(
            top: 0,
            left: borderRadius * 0.55,
            right: borderRadius * 0.55,
            child: IgnorePointer(
              child: Container(
                height: 1.1,
                decoration: BoxDecoration(
                  gradient: LinearGradient(
                    colors: [
                      Colors.transparent,
                      rimColor.withValues(alpha: dark ? 0.55 : 0.95),
                      Colors.transparent,
                    ],
                  ),
                ),
              ),
            ),
          ),
        ],
      );
    }

    if (shouldBlur) {
      surface = ClipRRect(
        borderRadius: radius,
        child: BackdropFilter(
          filter: ImageFilter.blur(sigmaX: sigma, sigmaY: sigma),
          child: surface,
        ),
      );
    } else {
      surface = ClipRRect(
        borderRadius: radius,
        child: surface,
      );
    }

    return Container(
      margin: margin,
      decoration: BoxDecoration(
        borderRadius: radius,
        boxShadow: shadows,
      ),
      child: surface,
    );
  }
}

enum LiquidButtonVariant { primary, success, secondary, danger }

/// Refined Liquid Glass action button with specular top rim and spring press response.
class LiquidGlassButton extends StatelessWidget {
  final String label;
  final IconData? icon;
  final VoidCallback? onTap;
  final LiquidButtonVariant variant;
  final bool isLoading;
  final double height;
  final double borderRadius;

  const LiquidGlassButton({
    super.key,
    required this.label,
    this.icon,
    this.onTap,
    this.variant = LiquidButtonVariant.primary,
    this.isLoading = false,
    this.height = 50,
    this.borderRadius = AppTokens.rMd,
  });

  @override
  Widget build(BuildContext context) {
    final dark = context.isDark;
    final disabled = onTap == null || isLoading;

    final (Gradient? grad, Color? bg, Color fg, Color border, List<BoxShadow> shadow) = switch (variant) {
      LiquidButtonVariant.primary => (
          dark ? AppColors.primaryButtonDarkGradient : AppColors.primaryButtonGradient,
          null,
          Colors.white,
          Colors.white.withValues(alpha: 0.24),
          [BoxShadow(color: AppColors.accent.withValues(alpha: dark ? 0.35 : 0.22), blurRadius: 14, offset: const Offset(0, 6))],
        ),
      LiquidButtonVariant.success => (
          AppColors.successButtonGradient,
          null,
          Colors.white,
          Colors.white.withValues(alpha: 0.24),
          [BoxShadow(color: AppColors.success.withValues(alpha: dark ? 0.35 : 0.20), blurRadius: 14, offset: const Offset(0, 6))],
        ),
      LiquidButtonVariant.secondary => (
          null,
          dark ? const Color(0x22FFFFFF) : const Color(0xCCFFFFFF),
          context.textColor,
          dark ? const Color(0x28FFFFFF) : const Color(0x180F172A),
          [BoxShadow(color: Colors.black.withValues(alpha: dark ? 0.22 : 0.05), blurRadius: 10, offset: const Offset(0, 4))],
        ),
      LiquidButtonVariant.danger => (
          null,
          (dark ? AppColors.dangerDark : AppColors.danger).withValues(alpha: dark ? 0.16 : 0.09),
          dark ? AppColors.dangerDark : AppColors.danger,
          (dark ? AppColors.dangerDark : AppColors.danger).withValues(alpha: 0.26),
          const <BoxShadow>[],
        ),
    };

    return PressBounce(
      onTap: disabled ? null : onTap,
      child: Opacity(
        opacity: onTap == null ? 0.5 : 1.0,
        child: Container(
          height: height,
          decoration: BoxDecoration(
            borderRadius: BorderRadius.circular(borderRadius),
            gradient: grad,
            color: bg,
            border: Border.all(color: border, width: 0.9),
            boxShadow: disabled ? const [] : shadow,
          ),
          child: Stack(
            children: [
              // Subtle top specular gleam
              Positioned(
                top: 0,
                left: 16,
                right: 16,
                child: Container(
                  height: 1,
                  decoration: BoxDecoration(
                    gradient: LinearGradient(
                      colors: [
                        Colors.transparent,
                        Colors.white.withValues(alpha: variant == LiquidButtonVariant.secondary ? 0.65 : 0.45),
                        Colors.transparent,
                      ],
                    ),
                  ),
                ),
              ),
              Center(
                child: isLoading
                    ? SizedBox(
                        width: 20,
                        height: 20,
                        child: CircularProgressIndicator(color: fg, strokeWidth: 2.2),
                      )
                    : Padding(
                        padding: const EdgeInsets.symmetric(horizontal: 12),
                        child: Row(
                          mainAxisSize: MainAxisSize.min,
                          children: [
                            if (icon != null) ...[
                              Icon(icon, color: fg, size: 19),
                              const SizedBox(width: 7),
                            ],
                            Flexible(
                              child: Text(
                                label,
                                maxLines: 1,
                                overflow: TextOverflow.ellipsis,
                                style: TextStyle(
                                  fontFamily: 'Cairo',
                                  fontSize: 14,
                                  fontWeight: FontWeight.w700,
                                  color: fg,
                                ),
                              ),
                            ),
                          ],
                        ),
                      ),
              ),
            ],
          ),
        ),
      ),
    );
  }
}

/// Compact circular/squircle glass control button for top chrome and toolbars.
class LiquidGlassIconButton extends StatelessWidget {
  final IconData icon;
  final VoidCallback onTap;
  final String? tooltip;
  final Color? iconColor;
  final double size;

  const LiquidGlassIconButton({
    super.key,
    required this.icon,
    required this.onTap,
    this.tooltip,
    this.iconColor,
    this.size = 42,
  });

  @override
  Widget build(BuildContext context) {
    final btn = PressBounce(
      onTap: onTap,
      child: LiquidGlassSurface(
        tier: GlassTier.regular,
        width: size,
        height: size,
        borderRadius: 14,
        child: Center(
          child: Icon(icon, size: 20, color: iconColor ?? context.textColor),
        ),
      ),
    );
    return tooltip == null ? btn : Tooltip(message: tooltip!, child: btn);
  }
}

/// Semantic pill badge with crisp contrast in both Light and Dark glass.
class LiquidGlassBadge extends StatelessWidget {
  final String label;
  final Color color;
  final IconData? icon;

  const LiquidGlassBadge({
    super.key,
    required this.label,
    required this.color,
    this.icon,
  });

  @override
  Widget build(BuildContext context) {
    return Container(
      padding: const EdgeInsets.symmetric(horizontal: 9, vertical: 3),
      decoration: BoxDecoration(
        color: color.withValues(alpha: context.isDark ? 0.18 : 0.11),
        borderRadius: BorderRadius.circular(AppTokens.rPill),
        border: Border.all(color: color.withValues(alpha: context.isDark ? 0.30 : 0.20), width: 0.7),
      ),
      child: Row(
        mainAxisSize: MainAxisSize.min,
        children: [
          if (icon != null) ...[
            Icon(icon, size: 12, color: color),
            const SizedBox(width: 4),
          ],
          Text(
            label,
            style: TextStyle(
              fontSize: 11,
              fontWeight: FontWeight.w700,
              color: color,
              fontFeatures: AppTokens.tabular,
            ),
          ),
        ],
      ),
    );
  }
}

/// Clean empty state shown inside glass containers when lists/charts have no data.
class LiquidGlassEmptyState extends StatelessWidget {
  final IconData icon;
  final String title;
  final String subtitle;

  const LiquidGlassEmptyState({
    super.key,
    required this.icon,
    required this.title,
    required this.subtitle,
  });

  @override
  Widget build(BuildContext context) {
    return Center(
      child: Padding(
        padding: const EdgeInsets.all(28),
        child: Column(
          mainAxisSize: MainAxisSize.min,
          children: [
            LiquidGlassSurface(
              tier: GlassTier.elevated,
              width: 64,
              height: 64,
              borderRadius: 20,
              child: Center(child: Icon(icon, size: 28, color: context.mutedColor)),
            ),
            const SizedBox(height: 14),
            Text(title, style: Theme.of(context).textTheme.titleMedium, textAlign: TextAlign.center),
            const SizedBox(height: 4),
            Text(subtitle, style: Theme.of(context).textTheme.bodySmall, textAlign: TextAlign.center),
          ],
        ),
      ),
    );
  }
}

/// Opens a floating Liquid Glass modal sheet with backdrop blur and RTL support.
Future<T?> showLiquidGlassSheet<T>({
  required BuildContext context,
  required WidgetBuilder builder,
  bool isScrollControlled = true,
}) {
  return showModalBottomSheet<T>(
    context: context,
    isScrollControlled: isScrollControlled,
    backgroundColor: Colors.transparent,
    barrierColor: Colors.black.withValues(alpha: context.isDark ? 0.52 : 0.28),
    builder: (ctx) => Padding(
      padding: EdgeInsets.only(bottom: MediaQuery.of(ctx).viewInsets.bottom),
      child: SafeArea(
        top: false,
        child: Padding(
          padding: const EdgeInsets.fromLTRB(12, 0, 12, 12),
          child: LiquidGlassSurface(
            tier: GlassTier.chrome,
            borderRadius: AppTokens.rSheet,
            padding: const EdgeInsets.fromLTRB(20, 12, 20, 20),
            child: Column(
              mainAxisSize: MainAxisSize.min,
              crossAxisAlignment: CrossAxisAlignment.stretch,
              children: [
                Center(
                  child: Container(
                    width: 38,
                    height: 4,
                    margin: const EdgeInsets.only(bottom: 14),
                    decoration: BoxDecoration(
                      color: ctx.mutedColor.withValues(alpha: 0.35),
                      borderRadius: BorderRadius.circular(AppTokens.rPill),
                    ),
                  ),
                ),
                Flexible(child: builder(ctx)),
              ],
            ),
          ),
        ),
      ),
    ),
  );
}

/// Floating frosted Liquid Glass confirmation dialog (used for Logout, Clear Cart, etc.).
Future<bool> showLiquidGlassDialog({
  required BuildContext context,
  required String title,
  required String message,
  required String confirmLabel,
  String cancelLabel = 'إلغاء',
  bool destructive = false,
  IconData icon = Icons.help_outline_rounded,
}) async {
  final result = await showGeneralDialog<bool>(
    context: context,
    barrierDismissible: true,
    barrierLabel: 'dismiss',
    barrierColor: Colors.black.withValues(alpha: context.isDark ? 0.52 : 0.26),
    transitionDuration: AppTokens.standard,
    transitionBuilder: (_, anim, _, child) {
      final curved = CurvedAnimation(parent: anim, curve: AppTokens.easeOut);
      return FadeTransition(
        opacity: curved,
        child: ScaleTransition(
          scale: Tween(begin: 0.94, end: 1.0).animate(curved),
          child: child,
        ),
      );
    },
    pageBuilder: (ctx, _, _) => Center(
      child: Padding(
        padding: const EdgeInsets.symmetric(horizontal: 24),
        child: Material(
          color: Colors.transparent,
          child: LiquidGlassSurface(
            tier: GlassTier.chrome,
            borderRadius: AppTokens.rXl,
            padding: const EdgeInsets.all(22),
            child: Column(
              mainAxisSize: MainAxisSize.min,
              children: [
                Container(
                  width: 50,
                  height: 50,
                  decoration: BoxDecoration(
                    color: (destructive ? ctx.dangerColor : ctx.accentColor).withValues(alpha: 0.12),
                    borderRadius: BorderRadius.circular(16),
                  ),
                  child: Icon(
                    icon,
                    color: destructive ? ctx.dangerColor : ctx.accentColor,
                    size: 25,
                  ),
                ),
                const SizedBox(height: 14),
                Text(title, style: Theme.of(ctx).textTheme.titleLarge, textAlign: TextAlign.center),
                const SizedBox(height: 6),
                Text(message, style: Theme.of(ctx).textTheme.bodyMedium, textAlign: TextAlign.center),
                const SizedBox(height: 20),
                Row(
                  children: [
                    Expanded(
                      child: LiquidGlassButton(
                        label: confirmLabel,
                        height: 46,
                        variant: destructive ? LiquidButtonVariant.danger : LiquidButtonVariant.primary,
                        onTap: () => Navigator.of(ctx).pop(true),
                      ),
                    ),
                    const SizedBox(width: 10),
                    Expanded(
                      child: LiquidGlassButton(
                        label: cancelLabel,
                        height: 46,
                        variant: LiquidButtonVariant.secondary,
                        onTap: () => Navigator.of(ctx).pop(false),
                      ),
                    ),
                  ],
                ),
              ],
            ),
          ),
        ),
      ),
    ),
  );
  return result == true;
}

/// Clean translucent segmented control matching iOS 26 Liquid Glass pills.
class LiquidGlassSegmented<T> extends StatelessWidget {
  final List<(T value, String label)> items;
  final T selected;
  final ValueChanged<T> onChanged;

  const LiquidGlassSegmented({
    super.key,
    required this.items,
    required this.selected,
    required this.onChanged,
  });

  @override
  Widget build(BuildContext context) {
    final dark = context.isDark;
    return LiquidGlassSurface(
      tier: GlassTier.inset,
      borderRadius: 14,
      padding: const EdgeInsets.all(3),
      child: Row(
        mainAxisSize: MainAxisSize.min,
        children: items.map((entry) {
          final isSelected = entry.$1 == selected;
          return PressBounce(
            onTap: () => onChanged(entry.$1),
            scaleDown: 0.96,
            child: AnimatedContainer(
              duration: AppTokens.standard,
              curve: AppTokens.easeOut,
              padding: const EdgeInsets.symmetric(horizontal: 14, vertical: 6),
              decoration: BoxDecoration(
                color: isSelected
                    ? (dark ? const Color(0xFF28344B) : Colors.white)
                    : Colors.transparent,
                borderRadius: BorderRadius.circular(11),
                boxShadow: isSelected
                    ? [
                        BoxShadow(
                          color: Colors.black.withValues(alpha: dark ? 0.30 : 0.08),
                          blurRadius: 8,
                          offset: const Offset(0, 2),
                        ),
                      ]
                    : const [],
              ),
              child: Text(
                entry.$2,
                style: TextStyle(
                  fontSize: 12.5,
                  fontWeight: isSelected ? FontWeight.w700 : FontWeight.w600,
                  color: isSelected ? context.accentColor : context.mutedColor,
                ),
              ),
            ),
          );
        }).toList(),
      ),
    );
  }
}

/// Refined Liquid Glass snackbar feedback helper.
void showGlassSnackBar(
  BuildContext context,
  String message, {
  bool isError = false,
  IconData? icon,
}) {
  final color = isError ? context.dangerColor : context.successColor;
  ScaffoldMessenger.of(context)
    ..hideCurrentSnackBar()
    ..showSnackBar(
      SnackBar(
        backgroundColor: context.isDark ? const Color(0xF01C2536) : const Color(0xF50F172A),
        margin: const EdgeInsets.fromLTRB(16, 0, 16, 92),
        content: Row(
          children: [
            Icon(icon ?? (isError ? Icons.error_outline_rounded : Icons.check_circle_outline_rounded),
                color: isError ? AppColors.dangerDark : AppColors.successDark, size: 20),
            const SizedBox(width: 10),
            Expanded(
              child: Text(
                message,
                style: const TextStyle(fontFamily: 'Cairo', color: Colors.white, fontSize: 13, fontWeight: FontWeight.w600),
              ),
            ),
          ],
        ),
        duration: Duration(milliseconds: color == context.dangerColor ? 3200 : 2200),
      ),
    );
}
