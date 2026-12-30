package com.hassani.electricalpos.electrical_pos_mobile.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.hassani.electricalpos.electrical_pos_mobile.core.LocalReducedMotion
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

@Immutable
private data class PrismParticle(
    val nx: Float,
    val ny: Float,
    val radiusDp: Float,
    val depth: Float,
    val phase: Float,
    val driftX: Float,
    val driftY: Float,
    val isBlue: Boolean,
)

private class OfficialBrandPaths {
    val leftWing = Path().apply {
        moveTo(112f, 38f)
        lineTo(40f, 110f)
        lineTo(40f, 202f)
        lineTo(76f, 202f)
        lineTo(76f, 125f)
        lineTo(112f, 89f)
        close()
    }
    val rightWing = Path().apply {
        moveTo(128f, 38f)
        lineTo(200f, 110f)
        lineTo(200f, 150f)
        lineTo(164f, 150f)
        lineTo(164f, 125f)
        lineTo(128f, 89f)
        close()
    }
    val foundationBar = Path().apply {
        addRect(Rect(92f, 166f, 200f, 202f))
    }
    val energyCore = Path().apply {
        moveTo(120f, 104f)
        lineTo(143f, 127f)
        lineTo(120f, 150f)
        lineTo(97f, 127f)
        close()
    }
    val fullSilhouette = Path().apply {
        addPath(leftWing)
        addPath(rightWing)
        addPath(foundationBar)
        addPath(energyCore)
    }
}

private val MidnightTop = Color(0xFF030712)
private val MidnightMid = Color(0xFF071226)
private val MidnightBottom = Color(0xFF040914)

private val PearlLight = Color(0xFFF5F8FD)
private val PearlShade = Color(0xFFD5E1F2)
private val BaseShade = Color(0xFFCCD9EC)
private val RightWingLight = Color(0xFFB3D7FF)
private val RightWingEnd = Color(0xFF4F94F0)
private val CrystalBlue = Color(0xFF93C5FD)
private val RoyalBlue = Color(0xFF2563EB)
private val ElectricCore = Color(0xFF2575FC)
private val ElectricHighlight = Color(0xFF7CC0FF)
private val SilverSpec = Color(0xFFEAF3FF)

private val ArchEase = CubicBezierEasing(0.20f, 1.0f, 0.34f, 1.0f)
private val OpticalEase = CubicBezierEasing(0.16f, 1.0f, 0.30f, 1.0f)
private val SweepEase = CubicBezierEasing(0.30f, 0.0f, 0.20f, 1.0f)
private val DissolveEase = CubicBezierEasing(0.42f, 0.0f, 0.58f, 1.0f)

private fun seg(t: Float, start: Float, end: Float, easing: CubicBezierEasing? = null): Float {
    if (t <= start) return 0f
    if (t >= end) return 1f
    val raw = (t - start) / (end - start)
    return easing?.transform(raw) ?: raw
}

private fun generatePrismParticles(count: Int = 28): List<PrismParticle> {
    val rng = Random(1990)
    return List(count) { i ->
        val depth = if (i % 3 == 0) 1.0f else if (i % 2 == 0) 0.65f else 0.38f
        val angle = rng.nextDouble() * PI * 2.0
        val radius = 0.14 + rng.nextDouble().pow(0.72) * 0.44
        PrismParticle(
            nx = (0.5 + cos(angle) * radius * 0.92).toFloat(),
            ny = (0.5 + sin(angle) * radius * 0.72).toFloat(),
            radiusDp = 0.85f + depth * 1.15f,
            depth = depth,
            phase = (rng.nextDouble() * PI * 2.0).toFloat(),
            driftX = ((rng.nextDouble() - 0.5) * 0.032 * depth).toFloat(),
            driftY = (-(0.018 + rng.nextDouble() * 0.030) * depth).toFloat(),
            isBlue = i % 3 != 0,
        )
    }
}

/**
 * Logo-only cinematic brand reveal for AL-HAJ HASSNI TRADING ("Apex Prism").
 *
 * Uses strictly the official 4-part architectural vector geometry from
 * `branding/al_haj_hassni_brandmark.svg` (viewBox 240×240) with ZERO text,
 * captions, slogans, buttons, or additional UI elements.
 *
 * Performance & lifecycle:
 * - Single linear [Animatable] driving a pure Compose [Canvas] (60/90/120Hz capable)
 * - No blur shaders or live backdrop capture; feathered radial gradients only
 * - Fully offline, zero external dependencies
 * - Respects Android reduced-motion settings (`360ms` simplified reveal)
 * - Plays once on cold start (caller uses `rememberSaveable`)
 */
@Composable
fun CinematicStartupOverlay(
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val reducedMotion = LocalReducedMotion.current
    val density = LocalDensity.current.density
    val progress = remember { Animatable(0f) }
    val paths = remember { OfficialBrandPaths() }
    val particles = remember { generatePrismParticles(28) }

    LaunchedEffect(reducedMotion) {
        val durationMs = if (reducedMotion) 360 else 2450
        progress.snapTo(0f)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = durationMs, easing = LinearEasing),
        )
        onFinished()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .semantics { contentDescription = "شعار الحاج حساني للتجارة" }
            .graphicsLayer {
                val t = progress.value
                val exitP = if (reducedMotion) {
                    seg(t, 0.68f, 1.0f, DissolveEase)
                } else {
                    seg(t, 0.86f, 1.0f, DissolveEase)
                }
                alpha = (1f - exitP).coerceIn(0f, 1f)
                val s = 1f + if (reducedMotion) 0f else exitP * 0.032f
                scaleX = s
                scaleY = s
            },
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val t = progress.value.coerceIn(0f, 1f)
            if (reducedMotion) {
                drawReducedReveal(paths = paths, t = t)
            } else {
                drawCinematicPrismReveal(
                    paths = paths,
                    particles = particles,
                    density = density,
                    t = t,
                )
            }
        }
    }
}

private fun DrawScope.drawReducedReveal(paths: OfficialBrandPaths, t: Float) {
    drawRect(color = MidnightMid)
    val fadeIn = seg(t, 0.0f, 0.42f, OpticalEase)
    val minDim = min(size.width, size.height)
    val logoSize = (minDim * 0.36f).coerceIn(124f * density, 196f * density)
    val scale = logoSize / 240f

    withTransform({
        translate(left = size.width * 0.5f - 120f * scale, top = size.height * 0.5f - 120f * scale)
        scale(scaleX = scale, scaleY = scale, pivot = Offset.Zero)
    }) {
        drawPath(paths.leftWing, color = PearlLight.copy(alpha = fadeIn))
        drawPath(paths.foundationBar, color = PearlLight.copy(alpha = fadeIn))
        drawPath(paths.rightWing, color = CrystalBlue.copy(alpha = fadeIn))
        drawPath(paths.energyCore, color = ElectricCore.copy(alpha = fadeIn))
    }
}

private fun DrawScope.drawCinematicPrismReveal(
    paths: OfficialBrandPaths,
    particles: List<PrismParticle>,
    density: Float,
    t: Float,
) {
    // Phase 01: Atmospheric Opening (0.00 -> 0.24)
    val atmosphereIn = seg(t, 0.00f, 0.24f, OpticalEase)
    // Phase 02: Logo Formation (0.16 -> 0.62)
    val leftP = seg(t, 0.16f, 0.46f, ArchEase)
    val rightP = seg(t, 0.24f, 0.52f, ArchEase)
    val baseP = seg(t, 0.31f, 0.56f, ArchEase)
    val coreP = seg(t, 0.38f, 0.62f, ArchEase)
    val coreRotDeg = (1f - seg(t, 0.38f, 0.66f, ArchEase)) * -45f
    val depthSettle = seg(t, 0.16f, 0.68f, ArchEase)
    val guideDraw = seg(t, 0.04f, 0.34f, OpticalEase)
    val guideFade = 1f - seg(t, 0.56f, 0.78f, OpticalEase)
    val rippleP = seg(t, 0.52f, 0.80f, OpticalEase)

    // Phase 03: Signature Reveal & Surface Light Sweep (0.56 -> 0.84)
    val sweepP = seg(t, 0.56f, 0.81f, SweepEase)
    val crestKiss = sin(seg(t, 0.62f, 0.84f) * PI).toFloat()

    // Phase 04: Surrounding effects gently dim before seamless hold & dissolve
    val fxDim = 1f - seg(t, 0.76f, 0.94f, OpticalEase)

    val center = Offset(size.width * 0.5f, size.height * 0.5f)
    val minDim = min(size.width, size.height)
    val maxDim = maxOf(size.width, size.height)
    val logoSize = (minDim * 0.36f).coerceIn(124f * density, 196f * density)
    val logoScale = logoSize / 240f

    // 1. Deep Midnight Navy canvas
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(MidnightTop, MidnightMid, MidnightBottom),
        ),
    )

    // Subtle volumetric crystal-blue ambient bloom
    val bloomIntensity = (0.14f + 0.16f * atmosphereIn + 0.08f * crestKiss) * (0.35f + 0.65f * fxDim)
    val bloomRadius = minDim * 0.72f
    drawRect(
        brush = Brush.radialGradient(
            colorStops = arrayOf(
                0.0f to Color(0xFF2575FC).copy(alpha = bloomIntensity * 0.62f),
                0.45f to Color(0xFF154B9E).copy(alpha = bloomIntensity * 0.28f),
                1.0f to Color.Transparent,
            ),
            center = Offset(center.x, center.y - minDim * 0.05f),
            radius = bloomRadius,
        ),
    )

    // Restrained vignette for cinematic depth
    drawRect(
        brush = Brush.radialGradient(
            colorStops = arrayOf(
                0.42f to Color.Transparent,
                1.0f to Color(0x9402050C),
            ),
            center = center,
            radius = maxDim * 0.74f,
        ),
    )

    // 2. Fine architectural 45° prism guide hairlines
    val guideAlpha = guideDraw * guideFade
    if (guideAlpha > 0.005f) {
        val span = logoSize * 1.48f * guideDraw
        val p1Start = Offset(center.x - span, center.y + span * 0.62f)
        val p1End = Offset(center.x + span, center.y - span * 0.62f)
        drawLine(
            brush = Brush.linearGradient(
                colorStops = arrayOf(
                    0.0f to Color.Transparent,
                    0.5f to CrystalBlue.copy(alpha = 0.14f * guideAlpha),
                    1.0f to Color.Transparent,
                ),
                start = p1Start,
                end = p1End,
            ),
            start = p1Start,
            end = p1End,
            strokeWidth = 0.85f * density,
            cap = StrokeCap.Round,
        )

        val p2Start = Offset(center.x - span * 0.85f, center.y - span * 0.54f)
        val p2End = Offset(center.x + span * 0.85f, center.y + span * 0.54f)
        drawLine(
            brush = Brush.linearGradient(
                colorStops = arrayOf(
                    0.0f to Color.Transparent,
                    0.5f to Color(0xFFE2E8F0).copy(alpha = 0.10f * guideAlpha),
                    1.0f to Color.Transparent,
                ),
                start = p2Start,
                end = p2End,
            ),
            start = p2Start,
            end = p2End,
            strokeWidth = 0.85f * density,
            cap = StrokeCap.Round,
        )
    }

    // 3. Fine restrained atmospheric depth particles
    val particleAlpha = atmosphereIn * fxDim
    if (particleAlpha > 0.005f) {
        for (i in particles.indices) {
            val p = particles[i]
            val twinkle = 0.58f + 0.42f * sin(t * PI * 2.2 + p.phase).toFloat()
            val px = (p.nx + p.driftX * t) * size.width
            val py = (p.ny + p.driftY * t) * size.height
            val a = particleAlpha * twinkle * (0.14f + 0.24f * p.depth)
            drawCircle(
                color = if (p.isBlue) CrystalBlue.copy(alpha = a) else Color(0xFFE2ECFC).copy(alpha = a),
                radius = p.radiusDp * density,
                center = Offset(px, py),
            )
        }
    }

    // 4. Official logo formation with subtle depth convergence
    val entryScale = 0.91f + 0.09f * depthSettle
    val shearX = (1f - depthSettle) * -0.045f
    val verticalLift = (1f - depthSettle) * (10f * density)

    withTransform({
        translate(left = center.x, top = center.y + verticalLift)
        scale(scaleX = entryScale, scaleY = entryScale, pivot = Offset.Zero)
        // Subtle architectural slant settling cleanly into dead-flat symmetry
        scale(scaleX = 1f - (1f - depthSettle) * 0.04f, scaleY = 1f, pivot = Offset.Zero)
        rotate(degrees = shearX * 18f, pivot = Offset.Zero)
        translate(left = -120f * logoScale, top = -120f * logoScale)
        scale(scaleX = logoScale, scaleY = logoScale, pivot = Offset.Zero)
    }) {
        // Subtle optical aura anchored behind center core
        if (coreP > 0.01f) {
            val haloAlpha = (0.20f * coreP + 0.14f * crestKiss) * (0.45f + 0.55f * fxDim)
            drawCircle(
                brush = Brush.radialGradient(
                    colorStops = arrayOf(
                        0.0f to Color(0xFF3B82F6).copy(alpha = haloAlpha),
                        0.5f to Color(0xFF2575FC).copy(alpha = haloAlpha * 0.28f),
                        1.0f to Color.Transparent,
                    ),
                    center = Offset(120f, 127f),
                    radius = 118f,
                ),
                radius = 118f,
                center = Offset(120f, 127f),
            )
        }

        // Glass-prism chromatic edge dispersion behind wings during formation
        val refraction = (1f - seg(t, 0.55f, 0.78f, OpticalEase)) * maxOf(leftP, rightP)
        if (refraction > 0.01f) {
            if (leftP > 0.01f) {
                withTransform({ translate(-2.6f * refraction, 1.6f * refraction) }) {
                    drawPath(
                        paths.leftWing,
                        color = Color(0xFF7DBEFA).copy(alpha = 0.18f * refraction * leftP),
                        style = Stroke(width = 1.6f),
                    )
                }
            }
            if (rightP > 0.01f) {
                withTransform({ translate(2.6f * refraction, -1.6f * refraction) }) {
                    drawPath(
                        paths.rightWing,
                        color = Color(0xFF7DBEFA).copy(alpha = 0.22f * refraction * rightP),
                        style = Stroke(width = 1.6f),
                    )
                }
            }
        }

        // Piece 1: Left architectural wing
        if (leftP > 0.005f) {
            withTransform({ translate(-(1f - leftP) * 26f, (1f - leftP) * 26f) }) {
                drawMetallicSegment(
                    path = paths.leftWing,
                    alpha = leftP,
                    startColor = PearlLight,
                    endColor = PearlShade,
                    gradStart = Offset(40f, 38f),
                    gradEnd = Offset(112f, 202f),
                    rimColor = SilverSpec,
                    formation = leftP,
                )
            }
        }

        // Piece 2: Right architectural wing
        if (rightP > 0.005f) {
            withTransform({ translate((1f - rightP) * 26f, -(1f - rightP) * 22f) }) {
                drawMetallicSegment(
                    path = paths.rightWing,
                    alpha = rightP,
                    startColor = RightWingLight,
                    endColor = RightWingEnd,
                    gradStart = Offset(128f, 38f),
                    gradEnd = Offset(200f, 150f),
                    rimColor = Color(0xFFE0F0FF),
                    formation = rightP,
                )
            }
        }

        // Piece 3: Foundation commerce bar
        if (baseP > 0.005f) {
            withTransform({ translate((1f - baseP) * 18f, (1f - baseP) * 20f) }) {
                drawMetallicSegment(
                    path = paths.foundationBar,
                    alpha = baseP,
                    startColor = PearlLight,
                    endColor = BaseShade,
                    gradStart = Offset(92f, 166f),
                    gradEnd = Offset(200f, 202f),
                    rimColor = SilverSpec,
                    formation = baseP,
                )
            }
        }

        // Single concentric diamond refraction ring
        if (rippleP > 0.01f && rippleP < 0.99f && coreP >= 0.72f) {
            val ringScale = 1f + rippleP * 2.15f
            val ringAlpha = (1f - rippleP) * 0.34f * fxDim
            withTransform({
                scale(scaleX = ringScale, scaleY = ringScale, pivot = Offset(120f, 127f))
            }) {
                drawPath(
                    path = paths.energyCore,
                    color = CrystalBlue.copy(alpha = ringAlpha),
                    style = Stroke(width = 2.4f / ringScale),
                )
            }
        }

        // Piece 4: Centered Electric Blue diamond energy core
        if (coreP > 0.005f) {
            val coreScale = 0.56f + 0.44f * coreP + 0.03f * crestKiss
            withTransform({
                rotate(degrees = coreRotDeg, pivot = Offset(120f, 127f))
                scale(scaleX = coreScale, scaleY = coreScale, pivot = Offset(120f, 127f))
            }) {
                drawPath(
                    path = paths.energyCore,
                    brush = Brush.linearGradient(
                        colorStops = arrayOf(
                            0.0f to ElectricHighlight.copy(alpha = coreP),
                            0.48f to ElectricCore.copy(alpha = coreP),
                            1.0f to RoyalBlue.copy(alpha = coreP),
                        ),
                        start = Offset(97f, 104f),
                        end = Offset(143f, 150f),
                    ),
                )
                drawPath(
                    path = paths.energyCore,
                    color = Color(0xFFE0F2FE).copy(alpha = (0.35f + 0.35f * crestKiss) * coreP),
                    style = Stroke(width = 1.1f),
                )
            }
        }

        // 5. Clipped diagonal optical light sweep strictly across the official logo
        if (sweepP > 0.005f && sweepP < 0.995f) {
            val sweepX = -95f + sweepP * 430f
            val beamOpacity = (sin(sweepP * PI) * 0.72).toFloat()
            clipPath(paths.fullSilhouette) {
                withTransform({
                    translate(left = sweepX, top = 120f)
                    rotate(degrees = 32f, pivot = Offset.Zero)
                }) {
                    drawRect(
                        brush = Brush.horizontalGradient(
                            colorStops = arrayOf(
                                0.0f to Color.Transparent,
                                0.30f to Color(0xFFBAE0FF).copy(alpha = beamOpacity * 0.45f),
                                0.50f to Color.White.copy(alpha = beamOpacity),
                                0.72f to CrystalBlue.copy(alpha = beamOpacity * 0.35f),
                                1.0f to Color.Transparent,
                            ),
                            startX = -52f,
                            endX = 52f,
                        ),
                        topLeft = Offset(-52f, -220f),
                        size = Size(104f, 440f),
                    )
                }
            }
        }
    }
}

private fun DrawScope.drawMetallicSegment(
    path: Path,
    alpha: Float,
    startColor: Color,
    endColor: Color,
    gradStart: Offset,
    gradEnd: Offset,
    rimColor: Color,
    formation: Float,
) {
    drawPath(
        path = path,
        brush = Brush.linearGradient(
            colors = listOf(
                startColor.copy(alpha = alpha),
                endColor.copy(alpha = alpha),
            ),
            start = gradStart,
            end = gradEnd,
        ),
    )
    drawPath(
        path = path,
        color = rimColor.copy(alpha = (0.16f + (1f - formation) * 0.42f) * alpha),
        style = Stroke(width = 0.95f),
    )
}
