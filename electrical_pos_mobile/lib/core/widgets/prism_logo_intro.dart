import 'dart:math' as math;
import 'dart:ui' as ui;

import 'package:material_ui/material_ui.dart';

/// Logo-only cinematic brand reveal for AL-HAJ HASSNI TRADING ("Apex Prism").
///
/// Renders strictly the official 4-part architectural vector brandmark from
/// `electrical_pos_compose/branding/al_haj_hassni_brandmark.svg` (viewBox 240×240)
/// with ZERO text, captions, buttons, or additional UI elements.
///
/// Performance design:
/// - Single [AnimationController] driving a pure [CustomPainter] inside [RepaintBoundary]
/// - Zero external dependencies and 100% offline operation
/// - Pre-built [Path] geometry and deterministic particle field (zero per-frame allocations)
/// - No expensive live [BackdropFilter] or [MaskFilter.blur] passes (feathered gradients instead)
/// - Adapts automatically to system reduced-motion preferences
class PrismLogoIntro extends StatefulWidget {
  /// Called once the intro finishes dissolving into the underlying screen.
  final VoidCallback onFinished;

  /// Total choreography duration for normal cold-start motion.
  static const Duration totalDuration = Duration(milliseconds: 2450);

  /// Simplified duration when system reduced-motion is enabled.
  static const Duration reducedDuration = Duration(milliseconds: 360);

  const PrismLogoIntro({
    super.key,
    required this.onFinished,
  });

  @override
  State<PrismLogoIntro> createState() => _PrismLogoIntroState();
}

class _PrismLogoIntroState extends State<PrismLogoIntro>
    with SingleTickerProviderStateMixin {
  late final AnimationController _controller;
  late final List<_PrismParticle> _particles;
  bool _configured = false;
  bool _reducedMotion = false;
  bool _completed = false;

  @override
  void initState() {
    super.initState();
    _particles = _generateParticles(count: 28);
    _controller = AnimationController(
      vsync: this,
      duration: PrismLogoIntro.totalDuration,
    )..addStatusListener(_handleStatus);
  }

  @override
  void didChangeDependencies() {
    super.didChangeDependencies();
    if (_configured) return;
    _configured = true;

    final mq = MediaQuery.maybeOf(context);
    _reducedMotion = mq?.disableAnimations ?? false;
    _controller.duration = _reducedMotion
        ? PrismLogoIntro.reducedDuration
        : PrismLogoIntro.totalDuration;
    _controller.forward(from: 0.0);
  }

  void _handleStatus(AnimationStatus status) {
    if (status == AnimationStatus.completed && !_completed) {
      _completed = true;
      if (mounted) {
        widget.onFinished();
      }
    }
  }

  @override
  void dispose() {
    _controller.removeStatusListener(_handleStatus);
    _controller.dispose();
    super.dispose();
  }

  static List<_PrismParticle> _generateParticles({required int count}) {
    final rng = math.Random(1990);
    return List<_PrismParticle>.generate(count, (i) {
      // Cluster slightly near central diagonal prism corridor while staying sparse & airy.
      final depth = i % 3 == 0 ? 1.0 : (i % 2 == 0 ? 0.65 : 0.38);
      final angle = rng.nextDouble() * math.pi * 2.0;
      final radius = 0.14 + math.pow(rng.nextDouble(), 0.72) * 0.44;
      return _PrismParticle(
        nx: 0.5 + math.cos(angle) * radius * 0.92,
        ny: 0.5 + math.sin(angle) * radius * 0.72,
        size: 0.9 + depth * 1.45,
        depth: depth,
        phase: rng.nextDouble() * math.pi * 2.0,
        driftX: (rng.nextDouble() - 0.5) * 0.032 * depth,
        driftY: -(0.018 + rng.nextDouble() * 0.030) * depth,
        isBlue: i % 3 != 0,
      );
    }, growable: false);
  }

  @override
  Widget build(BuildContext context) {
    return RepaintBoundary(
      child: Semantics(
        label: 'AL-HAJ HASSNI TRADING Logo',
        image: true,
        excludeSemantics: false,
        child: IgnorePointer(
          child: SizedBox.expand(
            child: CustomPaint(
              painter: _PrismLogoPainter(
                progress: _controller,
                particles: _particles,
                reducedMotion: _reducedMotion,
              ),
              isComplex: true,
              willChange: true,
            ),
          ),
        ),
      ),
    );
  }
}

final class _PrismParticle {
  final double nx;
  final double ny;
  final double size;
  final double depth;
  final double phase;
  final double driftX;
  final double driftY;
  final bool isBlue;

  const _PrismParticle({
    required this.nx,
    required this.ny,
    required this.size,
    required this.depth,
    required this.phase,
    required this.driftX,
    required this.driftY,
    required this.isBlue,
  });
}

/// Exact mathematical geometry from `al_haj_hassni_brandmark.svg` (240×240 viewBox).
final class _OfficialBrandPaths {
  _OfficialBrandPaths() {
    leftWing = Path()
      ..moveTo(112, 38)
      ..lineTo(40, 110)
      ..lineTo(40, 202)
      ..lineTo(76, 202)
      ..lineTo(76, 125)
      ..lineTo(112, 89)
      ..close();

    rightWing = Path()
      ..moveTo(128, 38)
      ..lineTo(200, 110)
      ..lineTo(200, 150)
      ..lineTo(164, 150)
      ..lineTo(164, 125)
      ..lineTo(128, 89)
      ..close();

    foundationBar = Path()..addRect(const Rect.fromLTWH(92, 166, 108, 36));

    energyCore = Path()
      ..moveTo(120, 104)
      ..lineTo(143, 127)
      ..lineTo(120, 150)
      ..lineTo(97, 127)
      ..close();

    fullSilhouette = Path()
      ..addPath(leftWing, Offset.zero)
      ..addPath(rightWing, Offset.zero)
      ..addPath(foundationBar, Offset.zero)
      ..addPath(energyCore, Offset.zero);
  }

  late final Path leftWing;
  late final Path rightWing;
  late final Path foundationBar;
  late final Path energyCore;
  late final Path fullSilhouette;
}

class _PrismLogoPainter extends CustomPainter {
  final Animation<double> progress;
  final List<_PrismParticle> particles;
  final bool reducedMotion;

  static final _OfficialBrandPaths _paths = _OfficialBrandPaths();

  static const _midnightTop = Color(0xFF030712);
  static const _midnightMid = Color(0xFF071226);
  static const _midnightBottom = Color(0xFF040914);

  static const _pearlLight = Color(0xFFF5F8FD);
  static const _pearlShade = Color(0xFFD5E1F2);
  static const _crystalBlue = Color(0xFF93C5FD);
  static const _royalBlue = Color(0xFF2563EB);
  static const _electricCore = Color(0xFF2575FC);
  static const _electricHighlight = Color(0xFF7CC0FF);
  static const _silverSpec = Color(0xFFEAF3FF);

  static const Curve _archEase = Cubic(0.20, 1.0, 0.34, 1.0);
  static const Curve _opticalEase = Cubic(0.16, 1.0, 0.30, 1.0);
  static const Curve _dissolveEase = Cubic(0.42, 0.0, 0.58, 1.0);

  // Reusable Paint objects (zero per-frame heap churn).
  final Paint _fillPaint = Paint()..isAntiAlias = true;
  final Paint _strokePaint = Paint()
    ..isAntiAlias = true
    ..style = PaintingStyle.stroke;

  _PrismLogoPainter({
    required this.progress,
    required this.particles,
    required this.reducedMotion,
  }) : super(repaint: progress);

  double _seg(double t, double start, double end, [Curve curve = Curves.linear]) {
    if (t <= start) return 0.0;
    if (t >= end) return 1.0;
    return curve.transform((t - start) / (end - start));
  }

  @override
  void paint(Canvas canvas, Size size) {
    final t = progress.value.clamp(0.0, 1.0);
    if (size.isEmpty) return;

    if (reducedMotion) {
      _paintReduced(canvas, size, t);
      return;
    }

    // ─── Global Phase Curves ───────────────────────────────────────────────
    // Phase 01: Atmospheric Opening (0.00 -> 0.24)
    final atmosphereIn = _seg(t, 0.00, 0.24, _opticalEase);
    // Phase 02: Logo Formation (0.16 -> 0.62)
    final leftP = _seg(t, 0.16, 0.46, _archEase);
    final rightP = _seg(t, 0.24, 0.52, _archEase);
    final baseP = _seg(t, 0.31, 0.56, _archEase);
    final coreP = _seg(t, 0.38, 0.62, _archEase);
    final coreRot = (1.0 - _seg(t, 0.38, 0.66, _archEase)) * (-math.pi / 4.0);
    final depthSettle = _seg(t, 0.16, 0.68, _archEase);
    final guideDraw = _seg(t, 0.04, 0.34, _opticalEase);
    final guideFade = 1.0 - _seg(t, 0.56, 0.78, Curves.easeOut);
    final rippleP = _seg(t, 0.52, 0.80, _opticalEase);

    // Phase 03: Signature Reveal & Surface Light Sweep (0.54 -> 0.80)
    final sweepP = _seg(t, 0.56, 0.81, const Cubic(0.30, 0.0, 0.20, 1.0));
    final crestKiss = math.sin(_seg(t, 0.62, 0.84) * math.pi);

    // Phase 04: Final Hold (0.80 -> 0.86) & Seamless Dissolve (0.86 -> 1.00)
    final fxDim = 1.0 - _seg(t, 0.76, 0.94, Curves.easeOut);
    final exitP = _seg(t, 0.86, 1.00, _dissolveEase);
    final globalOpacity = (1.0 - exitP).clamp(0.0, 1.0);
    final exitScale = 1.0 + exitP * 0.032;

    if (globalOpacity <= 0.002) return;

    final needsGlobalLayer = exitP > 0.002;
    if (needsGlobalLayer) {
      canvas.saveLayer(
        Offset.zero & size,
        Paint()..color = Color.fromRGBO(255, 255, 255, globalOpacity),
      );
    }

    final rect = Offset.zero & size;
    final center = Offset(size.width * 0.5, size.height * 0.5);
    final minDim = math.min(size.width, size.height);
    final logoSize = (minDim * 0.36).clamp(124.0, 196.0);
    final scale = logoSize / 240.0;

    // ─── 1. Deep Midnight Navy Atmospheric Background ──────────────────────
    _fillPaint.shader = ui.Gradient.linear(
      Offset(size.width * 0.5, 0),
      Offset(size.width * 0.5, size.height),
      const [_midnightTop, _midnightMid, _midnightBottom],
      const [0.0, 0.48, 1.0],
    );
    canvas.drawRect(rect, _fillPaint);
    _fillPaint.shader = null;

    // Subtle volumetric crystal-blue ambient illumination (zero neon)
    final bloomIntensity = (0.14 + 0.16 * atmosphereIn + 0.08 * crestKiss) * (0.35 + 0.65 * fxDim);
    final bloomRadius = minDim * 0.72;
    _fillPaint.shader = ui.Gradient.radial(
      Offset(center.dx, center.dy - minDim * 0.05),
      bloomRadius,
      [
        Color.fromRGBO(37, 117, 252, bloomIntensity * 0.62),
        Color.fromRGBO(21, 75, 158, bloomIntensity * 0.28),
        const Color.fromRGBO(7, 18, 38, 0.0),
      ],
      const [0.0, 0.45, 1.0],
    );
    canvas.drawRect(rect, _fillPaint);
    _fillPaint.shader = null;

    // Restrained vignette for cinematic depth framing
    _fillPaint.shader = ui.Gradient.radial(
      center,
      math.max(size.width, size.height) * 0.74,
      const [
        Color.fromRGBO(0, 0, 0, 0.0),
        Color.fromRGBO(2, 5, 12, 0.58),
      ],
      const [0.42, 1.0],
    );
    canvas.drawRect(rect, _fillPaint);
    _fillPaint.shader = null;

    // ─── 2. Fine Architectural 45° Prism Guide Hairlines ───────────────────
    final guideAlpha = guideDraw * guideFade;
    if (guideAlpha > 0.005) {
      _paintArchitecturalGuides(canvas, size, center, logoSize, guideDraw, guideAlpha);
    }

    // ─── 3. Fine Restrained Atmospheric Depth Particles ────────────────────
    final particleAlpha = atmosphereIn * fxDim;
    if (particleAlpha > 0.005) {
      _paintParticles(canvas, size, t, particleAlpha);
    }

    // ─── 4. Optical Logo Assembly with Subtle 3D Perspective Depth ─────────
    canvas.save();
    canvas.translate(center.dx, center.dy);

    // Subtle 3D perspective pitch settling smoothly to flat architectural symmetry
    final tiltY = (1.0 - depthSettle) * 0.16;
    final tiltX = (1.0 - depthSettle) * -0.09;
    final logoEntryScale = (0.91 + 0.09 * depthSettle) * exitScale;

    final matrix = Matrix4.identity()
      ..setEntry(3, 2, 0.0014)
      ..rotateY(tiltY)
      ..rotateX(tiltX)
      ..scaleByDouble(logoEntryScale, logoEntryScale, 1.0, 1.0);
    canvas.transform(matrix.storage);
    canvas.translate(-120.0 * scale, -120.0 * scale);
    canvas.scale(scale, scale);

    // Subtle optical aura anchored precisely behind the logo core
    if (coreP > 0.01) {
      final haloAlpha = (0.20 * coreP + 0.14 * crestKiss) * (0.45 + 0.55 * fxDim);
      _fillPaint.shader = ui.Gradient.radial(
        const Offset(120, 127),
        118,
        [
          Color.fromRGBO(59, 130, 246, haloAlpha),
          Color.fromRGBO(37, 117, 252, haloAlpha * 0.28),
          const Color.fromRGBO(37, 117, 252, 0.0),
        ],
        const [0.0, 0.5, 1.0],
      );
      canvas.drawCircle(const Offset(120, 127), 118, _fillPaint);
      _fillPaint.shader = null;
    }

    // Subtle glass-prism chromatic refraction glint behind wings during formation
    final refractionStrength = (1.0 - _seg(t, 0.55, 0.78, Curves.easeOut)) * math.max(leftP, rightP);
    if (refractionStrength > 0.01) {
      _paintPrismGhost(canvas, _paths.leftWing, leftP, Offset(-2.6 * refractionStrength, 1.6 * refractionStrength), 0.18 * refractionStrength);
      _paintPrismGhost(canvas, _paths.rightWing, rightP, Offset(2.6 * refractionStrength, -1.6 * refractionStrength), 0.22 * refractionStrength);
    }

    // Piece 1: Left Architectural Wing (slides along exact 45° axis)
    if (leftP > 0.005) {
      canvas.save();
      canvas.translate(-(1.0 - leftP) * 26.0, (1.0 - leftP) * 26.0);
      _paintMetallicWing(
        canvas: canvas,
        path: _paths.leftWing,
        alpha: leftP,
        startColor: _pearlLight,
        endColor: _pearlShade,
        gradStart: const Offset(40, 38),
        gradEnd: const Offset(112, 202),
        rimColor: _silverSpec,
        formation: leftP,
      );
      canvas.restore();
    }

    // Piece 2: Right Architectural Wing (locks cleanly across the 16u channel)
    if (rightP > 0.005) {
      canvas.save();
      canvas.translate((1.0 - rightP) * 26.0, -(1.0 - rightP) * 22.0);
      _paintMetallicWing(
        canvas: canvas,
        path: _paths.rightWing,
        alpha: rightP,
        startColor: const Color(0xFFB3D7FF),
        endColor: const Color(0xFF4F94F0),
        gradStart: const Offset(128, 38),
        gradEnd: const Offset(200, 150),
        rimColor: const Color(0xFFE0F0FF),
        formation: rightP,
      );
      canvas.restore();
    }

    // Piece 3: Foundation Commerce Bar (anchors smoothly from below)
    if (baseP > 0.005) {
      canvas.save();
      canvas.translate((1.0 - baseP) * 18.0, (1.0 - baseP) * 20.0);
      _paintMetallicWing(
        canvas: canvas,
        path: _paths.foundationBar,
        alpha: baseP,
        startColor: _pearlLight,
        endColor: const Color(0xFFCCD9EC),
        gradStart: const Offset(92, 166),
        gradEnd: const Offset(200, 202),
        rimColor: _silverSpec,
        formation: baseP,
      );
      canvas.restore();
    }

    // Single refined concentric diamond refraction ring around core
    if (rippleP > 0.01 && rippleP < 0.99 && coreP >= 0.72) {
      final ringScale = 1.0 + rippleP * 2.15;
      final ringAlpha = (1.0 - rippleP) * 0.34 * fxDim;
      canvas.save();
      canvas.translate(120, 127);
      canvas.scale(ringScale, ringScale);
      canvas.translate(-120, -127);
      _strokePaint
        ..color = _crystalBlue.withValues(alpha: ringAlpha)
        ..strokeWidth = 2.4 / ringScale;
      canvas.drawPath(_paths.energyCore, _strokePaint);
      canvas.restore();
    }

    // Piece 4: Centered Electric Blue Diamond Energy Core
    if (coreP > 0.005) {
      final coreScale = 0.56 + 0.44 * coreP + 0.03 * crestKiss;
      canvas.save();
      canvas.translate(120, 127);
      canvas.rotate(coreRot);
      canvas.scale(coreScale, coreScale);
      canvas.translate(-120, -127);

      _fillPaint.shader = ui.Gradient.linear(
        const Offset(97, 104),
        const Offset(143, 150),
        [
          _electricHighlight.withValues(alpha: coreP),
          _electricCore.withValues(alpha: coreP),
          _royalBlue.withValues(alpha: coreP),
        ],
        const [0.0, 0.48, 1.0],
      );
      canvas.drawPath(_paths.energyCore, _fillPaint);
      _fillPaint.shader = null;

      _strokePaint
        ..color = Color.fromRGBO(224, 242, 254, (0.35 + 0.35 * crestKiss) * coreP)
        ..strokeWidth = 1.1;
      canvas.drawPath(_paths.energyCore, _strokePaint);
      canvas.restore();
    }

    // ─── 5. Clipped Surface Light Sweep Across Original Logo Only ──────────
    if (sweepP > 0.005 && sweepP < 0.995) {
      canvas.save();
      canvas.clipPath(_paths.fullSilhouette);

      // Beam sweeps smoothly from top-left (-90) to bottom-right (+330) along 32° angle
      final sweepX = -95.0 + sweepP * 430.0;
      canvas.translate(sweepX, 120.0);
      canvas.rotate(0.56); // ~32 deg specular reflection angle

      final beamOpacity = math.sin(sweepP * math.pi) * 0.72;
      _fillPaint.shader = ui.Gradient.linear(
        const Offset(-52, 0),
        const Offset(52, 0),
        [
          const Color.fromRGBO(255, 255, 255, 0.0),
          Color.fromRGBO(186, 224, 255, beamOpacity * 0.45),
          Color.fromRGBO(255, 255, 255, beamOpacity),
          Color.fromRGBO(147, 197, 253, beamOpacity * 0.35),
          const Color.fromRGBO(255, 255, 255, 0.0),
        ],
        const [0.0, 0.30, 0.50, 0.72, 1.0],
      );
      canvas.drawRect(const Rect.fromLTWH(-52, -220, 104, 440), _fillPaint);
      _fillPaint.shader = null;
      canvas.restore();
    }

    canvas.restore();

    if (needsGlobalLayer) {
      canvas.restore();
    }
  }

  void _paintReduced(Canvas canvas, Size size, double t) {
    final fadeIn = _seg(t, 0.0, 0.42, Curves.easeOut);
    final fadeOut = 1.0 - _seg(t, 0.68, 1.0, Curves.easeIn);
    final alpha = (fadeIn * fadeOut).clamp(0.0, 1.0);
    if (alpha <= 0.002) return;

    final rect = Offset.zero & size;
    _fillPaint.shader = null;
    _fillPaint.color = _midnightMid.withValues(alpha: fadeOut.clamp(0.0, 1.0));
    canvas.drawRect(rect, _fillPaint);

    final minDim = math.min(size.width, size.height);
    final logoSize = (minDim * 0.36).clamp(124.0, 196.0);
    final scale = logoSize / 240.0;

    canvas.save();
    canvas.translate(size.width * 0.5 - 120.0 * scale, size.height * 0.5 - 120.0 * scale);
    canvas.scale(scale, scale);

    _fillPaint.color = _pearlLight.withValues(alpha: alpha);
    canvas.drawPath(_paths.leftWing, _fillPaint);
    canvas.drawPath(_paths.foundationBar, _fillPaint);

    _fillPaint.color = _crystalBlue.withValues(alpha: alpha);
    canvas.drawPath(_paths.rightWing, _fillPaint);

    _fillPaint.color = _electricCore.withValues(alpha: alpha);
    canvas.drawPath(_paths.energyCore, _fillPaint);
    canvas.restore();
  }

  void _paintArchitecturalGuides(
    Canvas canvas,
    Size size,
    Offset center,
    double logoSize,
    double drawP,
    double alpha,
  ) {
    final span = logoSize * 1.48 * drawP;
    _strokePaint.strokeWidth = 0.85;

    // Two delicate 45° diagonal prism guides intersecting cleanly through the apex corridor
    final p1Start = Offset(center.dx - span, center.dy + span * 0.62);
    final p1End = Offset(center.dx + span, center.dy - span * 0.62);
    _strokePaint.shader = ui.Gradient.linear(
      p1Start,
      p1End,
      [
        const Color.fromRGBO(147, 197, 253, 0.0),
        Color.fromRGBO(147, 197, 253, 0.14 * alpha),
        const Color.fromRGBO(147, 197, 253, 0.0),
      ],
      const [0.0, 0.5, 1.0],
    );
    canvas.drawLine(p1Start, p1End, _strokePaint);

    final p2Start = Offset(center.dx - span * 0.85, center.dy - span * 0.54);
    final p2End = Offset(center.dx + span * 0.85, center.dy + span * 0.54);
    _strokePaint.shader = ui.Gradient.linear(
      p2Start,
      p2End,
      [
        const Color.fromRGBO(226, 232, 240, 0.0),
        Color.fromRGBO(226, 232, 240, 0.10 * alpha),
        const Color.fromRGBO(226, 232, 240, 0.0),
      ],
      const [0.0, 0.5, 1.0],
    );
    canvas.drawLine(p2Start, p2End, _strokePaint);
    _strokePaint.shader = null;
  }

  void _paintParticles(Canvas canvas, Size size, double t, double alpha) {
    _fillPaint.shader = null;
    for (var i = 0; i < particles.length; i++) {
      final p = particles[i];
      final twinkle = 0.58 + 0.42 * math.sin(t * math.pi * 2.2 + p.phase);
      final px = (p.nx + p.driftX * t) * size.width;
      final py = (p.ny + p.driftY * t) * size.height;
      final a = alpha * twinkle * (0.14 + 0.24 * p.depth);

      _fillPaint.color = p.isBlue
          ? Color.fromRGBO(147, 197, 253, a)
          : Color.fromRGBO(226, 236, 252, a);
      canvas.drawCircle(Offset(px, py), p.size, _fillPaint);
    }
  }

  void _paintPrismGhost(Canvas canvas, Path path, double partAlpha, Offset offset, double ghostAlpha) {
    if (partAlpha <= 0.01) return;
    canvas.save();
    canvas.translate(offset.dx, offset.dy);
    _strokePaint
      ..color = Color.fromRGBO(125, 190, 255, ghostAlpha * partAlpha)
      ..strokeWidth = 1.6;
    canvas.drawPath(path, _strokePaint);
    canvas.restore();
  }

  void _paintMetallicWing({
    required Canvas canvas,
    required Path path,
    required double alpha,
    required Color startColor,
    required Color endColor,
    required Offset gradStart,
    required Offset gradEnd,
    required Color rimColor,
    required double formation,
  }) {
    _fillPaint.shader = ui.Gradient.linear(
      gradStart,
      gradEnd,
      [
        startColor.withValues(alpha: alpha),
        endColor.withValues(alpha: alpha),
      ],
    );
    canvas.drawPath(path, _fillPaint);
    _fillPaint.shader = null;

    // Fine optical glass specular rim that settles subtly once locked
    final rimAlpha = (0.16 + (1.0 - formation) * 0.42) * alpha;
    _strokePaint
      ..color = rimColor.withValues(alpha: rimAlpha)
      ..strokeWidth = 0.95;
    canvas.drawPath(path, _strokePaint);
  }

  @override
  bool shouldRepaint(covariant _PrismLogoPainter oldDelegate) =>
      oldDelegate.progress != progress ||
      oldDelegate.reducedMotion != reducedMotion;
}
