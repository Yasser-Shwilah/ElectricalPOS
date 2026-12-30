package com.hassani.electricalpos.electrical_pos_mobile.ui.components

import android.graphics.Bitmap
import android.os.Handler
import android.os.Looper
import android.view.PixelCopy
import android.view.Window
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.hassani.electricalpos.electrical_pos_mobile.core.LocalReducedMotion
import com.hassani.electricalpos.electrical_pos_mobile.core.PosMotion
import com.hassani.electricalpos.electrical_pos_mobile.data.AppThemeMode
import com.hassani.electricalpos.electrical_pos_mobile.theme.LocalPosSemanticColors
import com.kyant.capsule.ContinuousRoundedRectangle
import io.github.neoruaa.glasmio.core.GlasmioTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.sin

private val CircularRevealEasing = CubicBezierEasing(0.22f, 1.0f, 0.36f, 1.0f)

/**
 * Telegram-inspired circular reveal theme transition controller.
 * Captures the exact outgoing hardware-accelerated window pixels via [PixelCopy]
 * (API 31+ guaranteed by `minSdk`), mounts the snapshot on top while the new theme
 * renders underneath, and expands a razor-smooth circular cutout outward from the
 * pressed toggle button (or top-center on automatic system theme changes).
 */
@Stable
class ThemeCircularRevealController {
    var snapshot by mutableStateOf<ImageBitmap?>(null)
        private set

    var revealOrigin by mutableStateOf<Offset?>(null)
        private set

    var isRevealing by mutableStateOf(false)
        private set

    val progress = Animatable(0f)

    private var activeBitmap: Bitmap? = null
    private var activeJob: Job? = null
    private var requestSeq = 0

    fun reveal(
        window: Window,
        origin: Offset?,
        reducedMotion: Boolean,
        scope: CoroutineScope,
        onCommitTheme: () -> Unit,
    ) {
        val decor = window.decorView
        val width = decor.width
        val height = decor.height

        if (reducedMotion || width <= 0 || height <= 0 || !decor.isAttachedToWindow) {
            cancelActive()
            onCommitTheme()
            return
        }

        val mySeq = ++requestSeq
        activeJob?.cancel()

        val targetBitmap = runCatching {
            Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        }.getOrNull()

        if (targetBitmap == null) {
            cancelActive()
            onCommitTheme()
            return
        }

        val handler = Handler(Looper.getMainLooper())
        val copyStarted = runCatching {
            PixelCopy.request(
                window,
                targetBitmap,
                { result ->
                    if (mySeq != requestSeq) {
                        targetBitmap.recycle()
                        return@request
                    }
                    if (result != PixelCopy.SUCCESS) {
                        targetBitmap.recycle()
                        cancelActive()
                        onCommitTheme()
                        return@request
                    }

                    val oldBitmap = activeBitmap
                    activeBitmap = targetBitmap
                    revealOrigin = origin
                    snapshot = targetBitmap.asImageBitmap()
                    isRevealing = true

                    if (oldBitmap != null && oldBitmap !== targetBitmap && !oldBitmap.isRecycled) {
                        oldBitmap.recycle()
                    }

                    activeJob = scope.launch {
                        progress.snapTo(0f)
                        // Guarantee outgoing snapshot is composited before flipping the live tree.
                        withFrameNanos { }
                        onCommitTheme()
                        // Allow the new theme frame to compose underneath before expanding the iris.
                        withFrameNanos { }
                        progress.animateTo(
                            targetValue = 1f,
                            animationSpec = tween(
                                durationMillis = com.hassani.electricalpos.electrical_pos_mobile.core.PosMotionDurations.REVEAL,
                                easing = com.hassani.electricalpos.electrical_pos_mobile.core.PosMotionEasings.Decelerate,
                            ),
                        )
                        if (mySeq == requestSeq) {
                            clearSnapshot()
                        }
                    }
                },
                handler,
            )
            true
        }.getOrDefault(false)

        if (!copyStarted) {
            targetBitmap.recycle()
            cancelActive()
            onCommitTheme()
        }
    }

    fun cancelActive() {
        requestSeq++
        activeJob?.cancel()
        activeJob = null
        clearSnapshot()
    }

    private fun clearSnapshot() {
        isRevealing = false
        snapshot = null
        revealOrigin = null
        activeBitmap?.let { bmp ->
            if (!bmp.isRecycled) bmp.recycle()
        }
        activeBitmap = null
    }
}

@Composable
fun ThemeCircularRevealOverlay(
    controller: ThemeCircularRevealController,
    modifier: Modifier = Modifier,
) {
    val frame = controller.snapshot
    if (!controller.isRevealing || frame == null) return

    val p = controller.progress.value
    val path = remember { Path() }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .zIndex(900f),
    ) {
        val w = size.width
        val h = size.height
        val center = controller.revealOrigin?.let {
            Offset(it.x.coerceIn(0f, w), it.y.coerceIn(0f, h))
        } ?: Offset(w * 0.5f, h * 0.14f)

        val maxRadius = max(
            max(hypot(center.x, center.y), hypot(w - center.x, center.y)),
            max(hypot(center.x, h - center.y), hypot(w - center.x, h - center.y)),
        ) + 2f
        val radius = maxRadius * p

        path.reset()
        path.addOval(
            Rect(
                left = center.x - radius,
                top = center.y - radius,
                right = center.x + radius,
                bottom = center.y + radius,
            ),
        )

        clipPath(path = path, clipOp = ClipOp.Difference) {
            drawImage(
                image = frame,
                dstSize = IntSize(w.toInt().coerceAtLeast(1), h.toInt().coerceAtLeast(1)),
            )
        }

        // Ultra-subtle luminous edge sheen along the expanding iris.
        if (radius > 4f && p < 0.985f) {
            val sheenAlpha = (1f - p).coerceIn(0f, 1f) * 0.28f
            drawCircle(
                color = Color.White.copy(alpha = sheenAlpha),
                radius = radius,
                center = center,
                style = Stroke(width = 2.dp.toPx()),
            )
        }
    }
}

/**
 * Compact 3-mode theme selector row designed for GlasmioGroupedList in Settings (`MoreScreen`).
 * Provides System Default (Monitor/Smartphone icon), Light Mode (Sun icon), and Dark Mode (Moon icon),
 * with spring-animated selection capsule and exact button-origin tracking for Circular Reveal.
 */
@Composable
fun ThemeModeSelectorRow(
    selectedMode: AppThemeMode,
    effectiveIsDark: Boolean,
    onSelectMode: (mode: AppThemeMode, origin: Offset?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = GlasmioTheme.colors
    val semantic = LocalPosSemanticColors.current
    val isDark = semantic.isDark
    val reducedMotion = LocalReducedMotion.current

    val subtitleText = when (selectedMode) {
        AppThemeMode.SYSTEM -> "يتبع إعدادات الجهاز تلقائياً (حالياً: ${if (effectiveIsDark) "داكن" else "فاتح"})"
        AppThemeMode.LIGHT -> "ثابت على الوضع الفاتح — يتجاهل إعدادات الجهاز"
        AppThemeMode.DARK -> "ثابت على الوضع الداكن — يتجاهل إعدادات الجهاز"
    }

    val modes = remember {
        listOf(AppThemeMode.SYSTEM, AppThemeMode.LIGHT, AppThemeMode.DARK)
    }
    val selectedIndex = modes.indexOf(selectedMode).coerceAtLeast(0)

    val trackShape = remember { ContinuousRoundedRectangle(16.dp) }
    val thumbShape = remember { ContinuousRoundedRectangle(12.5.dp) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(ContinuousRoundedRectangle(9.dp))
                    .background(semantic.accentSoft),
                contentAlignment = Alignment.Center,
            ) {
                ThemeModeVectorIcon(
                    mode = selectedMode,
                    tint = semantic.accent,
                    modifier = Modifier.size(16.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "مظهر التطبيق",
                    style = GlasmioTheme.typography.titleSmall.copy(
                        color = colors.content,
                        fontWeight = FontWeight.SemiBold,
                        lineHeight = 20.sp,
                    ),
                )
                Text(
                    text = subtitleText,
                    style = GlasmioTheme.typography.bodySmall.copy(
                        color = colors.secondaryContent,
                        lineHeight = 17.sp,
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(46.dp)
                .clip(trackShape)
                .background(if (isDark) Color(0x38080C12) else Color(0x120B1F3A))
                .border(
                    width = 0.75.dp,
                    color = if (isDark) Color(0x22FFFFFF) else Color(0x160B1F3A),
                    shape = trackShape,
                )
                .padding(4.dp),
        ) {
            val segmentWidth = maxWidth / modes.size
            val indicatorOffset by animateDpAsState(
                targetValue = segmentWidth * selectedIndex,
                animationSpec = PosMotion.snappy(reducedMotion),
                label = "theme_segment_offset",
            )

            Box(
                modifier = Modifier
                    .offset(x = indicatorOffset)
                    .width(segmentWidth)
                    .fillMaxHeight()
                    .clip(thumbShape)
                    .background(
                        Brush.verticalGradient(
                            if (isDark) {
                                listOf(Color(0x524EA1FF), Color(0x332A6AC8))
                            } else {
                                listOf(Color.White, Color(0xFFF0F5FF))
                            },
                        ),
                    )
                    .border(
                        width = 0.8.dp,
                        color = if (isDark) Color(0x5593C5FD) else Color(0x220B5CD6),
                        shape = thumbShape,
                    ),
            )

            Row(modifier = Modifier.fillMaxSize()) {
                modes.forEach { mode ->
                    val isSelected = mode == selectedMode
                    val contentColor by animateColorAsState(
                        targetValue = when {
                            isSelected && isDark -> Color.White
                            isSelected -> semantic.accent
                            else -> colors.secondaryContent
                        },
                        animationSpec = tween(160),
                        label = "theme_segment_tint",
                    )
                    var itemCenter by remember { mutableStateOf<Offset?>(null) }

                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(thumbShape)
                            .onGloballyPositioned { coords ->
                                itemCenter = coords.boundsInWindow().center
                            }
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                            ) {
                                onSelectMode(mode, itemCenter)
                            },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                    ) {
                        ThemeModeVectorIcon(
                            mode = mode,
                            tint = contentColor,
                            modifier = Modifier.size(15.dp),
                        )
                        Text(
                            text = mode.label,
                            style = GlasmioTheme.typography.labelMedium.copy(
                                color = contentColor,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                lineHeight = 18.sp,
                            ),
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ThemeModeVectorIcon(
    mode: AppThemeMode,
    tint: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = 1.6.dp.toPx()
        when (mode) {
            AppThemeMode.SYSTEM -> {
                // Clean smartphone / device bezel outline + subtle bottom bar
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(w * 0.22f, h * 0.08f),
                    size = Size(w * 0.56f, h * 0.84f),
                    cornerRadius = CornerRadius(w * 0.14f, w * 0.14f),
                    style = Stroke(width = stroke),
                )
                drawLine(
                    color = tint,
                    start = Offset(w * 0.40f, h * 0.78f),
                    end = Offset(w * 0.60f, h * 0.78f),
                    strokeWidth = stroke * 0.9f,
                    cap = StrokeCap.Round,
                )
            }
            AppThemeMode.LIGHT -> {
                val c = Offset(w * 0.5f, h * 0.5f)
                drawCircle(
                    color = tint,
                    radius = w * 0.22f,
                    center = c,
                    style = Stroke(width = stroke),
                )
                for (i in 0 until 8) {
                    val angle = i * (PI / 4.0)
                    val inner = w * 0.34f
                    val outer = w * 0.46f
                    drawLine(
                        color = tint,
                        start = Offset(c.x + (cos(angle) * inner).toFloat(), c.y + (sin(angle) * inner).toFloat()),
                        end = Offset(c.x + (cos(angle) * outer).toFloat(), c.y + (sin(angle) * outer).toFloat()),
                        strokeWidth = stroke * 0.9f,
                        cap = StrokeCap.Round,
                    )
                }
            }
            AppThemeMode.DARK -> {
                // Crisp crescent moon using two overlapping circles in path difference
                val full = Path().apply {
                    addOval(Rect(w * 0.14f, h * 0.14f, w * 0.86f, h * 0.86f))
                }
                val cutout = Path().apply {
                    addOval(Rect(w * 0.38f, h * 0.04f, w * 0.98f, h * 0.64f))
                }
                val crescent = Path.combine(
                    androidx.compose.ui.graphics.PathOperation.Difference,
                    full,
                    cutout,
                )
                drawPath(path = crescent, color = tint)
            }
        }
    }
}
