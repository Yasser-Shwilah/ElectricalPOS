package com.hassani.electricalpos.electrical_pos_mobile.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.contextmenu.data.TextContextMenuItem
import androidx.compose.foundation.text.contextmenu.data.TextContextMenuKeys
import androidx.compose.foundation.text.contextmenu.data.TextContextMenuSession
import androidx.compose.foundation.text.contextmenu.provider.LocalTextContextMenuToolbarProvider
import androidx.compose.foundation.text.contextmenu.provider.TextContextMenuDataProvider
import androidx.compose.foundation.text.contextmenu.provider.TextContextMenuProvider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalTextToolbar
import androidx.compose.ui.platform.TextToolbar
import androidx.compose.ui.platform.TextToolbarStatus
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import com.hassani.electricalpos.electrical_pos_mobile.theme.LocalPosSemanticColors
import io.github.neoruaa.glasmio.core.GlasmioTheme
import io.github.neoruaa.glasmio.icons.SfIcon
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.math.roundToInt

private data class WaterDropAction(
    val id: String,
    val label: String,
    val icon: String,
    val onClick: () -> Unit,
)

private class ActiveWaterDropMenu(
    val anchorBoundsInRoot: Rect,
    val actions: List<WaterDropAction>,
    val onDismiss: () -> Unit,
)

/**
 * Provides a liquid-glass "Water-Drop" floating text selection toolbar to BOTH modern
 * Compose (`LocalTextContextMenuToolbarProvider`) and legacy (`LocalTextToolbar`) text fields.
 *
 * Uses a real Compose [Popup] in window coordinates with explicit horizontal clamping so it
 * NEVER overflows or clips off either edge of the screen — even inside RTL layouts,
 * GlasmioBottomSheet dialogs, or non-Arabic system locales.
 */
@Composable
fun ProvideWaterDropTextSelection(
    onActionHaptic: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    var rootCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    var activeMenu by remember { mutableStateOf<ActiveWaterDropMenu?>(null) }

    val modernProvider = remember(onActionHaptic) {
        object : TextContextMenuProvider {
            override suspend fun showTextContextMenu(dataProvider: TextContextMenuDataProvider) {
                val coords = rootCoords
                val bounds = if (coords != null && coords.isAttached) {
                    runCatching { dataProvider.contentBounds(coords) }.getOrElse { Rect.Zero }
                } else {
                    Rect.Zero
                }

                suspendCancellableCoroutine<Unit> { cont ->
                    var closed = false
                    val session = object : TextContextMenuSession {
                        override fun close() {
                            if (closed) return
                            closed = true
                            activeMenu = null
                            if (cont.isActive) cont.resume(Unit)
                        }
                    }

                    val mappedActions = dataProvider.data().components
                        .filterIsInstance<TextContextMenuItem>()
                        .mapNotNull { item ->
                            val (label, icon) = mapContextItemLabelAndIcon(item.key, item.label)
                            if (label.isBlank()) null
                            else WaterDropAction(
                                id = item.key.toString(),
                                label = label,
                                icon = icon,
                                onClick = {
                                    onActionHaptic?.invoke()
                                    item.onClick(session)
                                },
                            )
                        }

                    if (mappedActions.isEmpty()) {
                        if (cont.isActive) cont.resume(Unit)
                        return@suspendCancellableCoroutine
                    }

                    activeMenu = ActiveWaterDropMenu(
                        anchorBoundsInRoot = bounds,
                        actions = mappedActions,
                        onDismiss = { session.close() },
                    )

                    cont.invokeOnCancellation {
                        activeMenu = null
                    }
                }
            }
        }
    }

    val legacyToolbar = remember(onActionHaptic) {
        object : TextToolbar {
            override var status: TextToolbarStatus = TextToolbarStatus.Hidden
                private set

            override fun showMenu(
                rect: Rect,
                onCopyRequested: (() -> Unit)?,
                onPasteRequested: (() -> Unit)?,
                onCutRequested: (() -> Unit)?,
                onSelectAllRequested: (() -> Unit)?,
            ) {
                val items = buildList {
                    onCutRequested?.let { fn ->
                        add(WaterDropAction("cut", "قص", "scissors") { onActionHaptic?.invoke(); fn(); hide() })
                    }
                    onCopyRequested?.let { fn ->
                        add(WaterDropAction("copy", "نسخ", "doc.on.doc") { onActionHaptic?.invoke(); fn(); hide() })
                    }
                    onPasteRequested?.let { fn ->
                        add(WaterDropAction("paste", "لصق", "doc.on.clipboard") { onActionHaptic?.invoke(); fn(); hide() })
                    }
                    onSelectAllRequested?.let { fn ->
                        add(WaterDropAction("all", "الكل", "selection.pin.in.out") { onActionHaptic?.invoke(); fn(); hide() })
                    }
                }
                if (items.isEmpty()) {
                    hide()
                    return
                }
                status = TextToolbarStatus.Shown
                activeMenu = ActiveWaterDropMenu(
                    anchorBoundsInRoot = rect,
                    actions = items,
                    onDismiss = { hide() },
                )
            }

            override fun hide() {
                status = TextToolbarStatus.Hidden
                activeMenu = null
            }
        }
    }

    Box(
        modifier = Modifier.onGloballyPositioned { rootCoords = it },
    ) {
        CompositionLocalProvider(
            LocalTextContextMenuToolbarProvider provides modernProvider,
            LocalTextToolbar provides legacyToolbar,
        ) {
            content()
        }

        activeMenu?.let { menu ->
            WaterDropSelectionPopup(menu = menu)
        }
    }
}

private fun mapContextItemLabelAndIcon(key: Any, fallbackLabel: String): Pair<String, String> {
    val keys = TextContextMenuKeys
    return when (key) {
        keys.CutKey -> "قص" to "scissors"
        keys.CopyKey -> "نسخ" to "doc.on.doc"
        keys.PasteKey -> "لصق" to "doc.on.clipboard"
        keys.SelectAllKey -> "الكل" to "selection.pin.in.out"
        keys.AutofillKey -> "تلقائي" to "textformat"
        else -> fallbackLabel.trim().take(10) to "ellipsis"
    }
}

@Composable
private fun WaterDropSelectionPopup(menu: ActiveWaterDropMenu) {
    val density = LocalDensity.current
    val marginPx = with(density) { 14.dp.roundToPx() }
    val gapPx = with(density) { 10.dp.roundToPx() }
    val tailHeightPx = with(density) { 9.dp.toPx() }
    val tailHalfWidthPx = with(density) { 11.dp.toPx() }

    var pointerFractionX by remember(menu) { mutableStateOf(0.5f) }
    var placedBelow by remember(menu) { mutableStateOf(false) }

    val positionProvider = remember(menu, marginPx, gapPx) {
        object : PopupPositionProvider {
            override fun calculatePosition(
                anchorBounds: IntRect,
                windowSize: IntSize,
                layoutDirection: LayoutDirection,
                popupContentSize: IntSize,
            ): IntOffset {
                val rect = menu.anchorBoundsInRoot
                val hasValidRect = rect.width >= 0f && rect.height >= 0f && (rect.left != 0f || rect.top != 0f || rect.right != 0f)
                val selLeft = if (hasValidRect) anchorBounds.left + rect.left else anchorBounds.left + anchorBounds.width * 0.5f
                val selRight = if (hasValidRect) anchorBounds.left + rect.right else selLeft
                val selTop = if (hasValidRect) anchorBounds.top + rect.top else anchorBounds.top.toFloat()
                val selBottom = if (hasValidRect) anchorBounds.top + rect.bottom else anchorBounds.bottom.toFloat()
                val selCenterX = (selLeft + selRight) / 2f

                val maxX = (windowSize.width - popupContentSize.width - marginPx).coerceAtLeast(marginPx)
                val rawX = (selCenterX - popupContentSize.width / 2f).roundToInt()
                val clampedX = rawX.coerceIn(marginPx, maxX)

                // Track exact horizontal offset so the curved water-drop tail points directly at selected text
                val localCenter = selCenterX - clampedX
                val minEdge = with(density) { 26.dp.toPx() }
                val safeCenter = localCenter.coerceIn(minEdge, (popupContentSize.width - minEdge).coerceAtLeast(minEdge))
                pointerFractionX = if (popupContentSize.width > 0) (safeCenter / popupContentSize.width).coerceIn(0.16f, 0.84f) else 0.5f

                val preferredTop = (selTop - popupContentSize.height - gapPx).roundToInt()
                val topSafe = with(density) { 36.dp.roundToPx() }
                val useBelow = preferredTop < topSafe
                placedBelow = useBelow

                val y = if (useBelow) {
                    (selBottom + gapPx).roundToInt().coerceAtMost((windowSize.height - popupContentSize.height - marginPx).coerceAtLeast(topSafe))
                } else {
                    preferredTop.coerceAtLeast(topSafe)
                }

                return IntOffset(clampedX, y)
            }
        }
    }

    val popScale = remember(menu) { Animatable(0.76f) }
    val popAlpha = remember(menu) { Animatable(0f) }

    LaunchedEffect(menu) {
        popScale.animateTo(
            targetValue = 1f,
            animationSpec = spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessMedium),
        )
    }
    LaunchedEffect(menu) {
        popAlpha.animateTo(1f, animationSpec = tween(durationMillis = 135))
    }

    val semantic = LocalPosSemanticColors.current
    val isDark = semantic.isDark
    val colors = GlasmioTheme.colors

    Popup(
        popupPositionProvider = positionProvider,
        onDismissRequest = menu.onDismiss,
        properties = PopupProperties(
            focusable = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = true,
            clippingEnabled = true,
        ),
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Box(
                modifier = Modifier
                    .graphicsLayer {
                        scaleX = 0.86f + 0.14f * popScale.value
                        scaleY = popScale.value
                        alpha = popAlpha.value
                        transformOrigin = androidx.compose.ui.graphics.TransformOrigin(
                            pivotFractionX = pointerFractionX,
                            pivotFractionY = if (placedBelow) 0f else 1f,
                        )
                    }
                    .padding(horizontal = 4.dp, vertical = 4.dp)
                    .widthIn(min = 120.dp),
            ) {
                val fillTop = if (isDark) Color(0xF01E293B) else Color(0xF8FFFFFF)
                val fillBottom = if (isDark) Color(0xEA111827) else Color(0xEEEDF4FC)
                val rimTop = if (isDark) Color(0x5AFFFFFF) else Color(0xFFFFFFFF)
                val rimBottom = if (isDark) Color(0x384EA1FF) else Color(0x330B5CD6)
                val ambientGlow = if (isDark) Color(0x354EA1FF) else Color(0x1E0B5CD6)

                Box(
                    modifier = Modifier.shadow(
                        elevation = if (isDark) 18.dp else 14.dp,
                        shape = CircleShape,
                        ambientColor = ambientGlow,
                        spotColor = Color.Black.copy(alpha = if (isDark) 0.55f else 0.22f),
                    ),
                ) {
                    // Sculpted Liquid-Glass Water-Drop background with smooth meniscus beak
                    Canvas(modifier = Modifier.matchParentSize()) {
                        val w = size.width
                        val h = size.height
                        val bodyTop = if (placedBelow) tailHeightPx else 0f
                        val bodyBottom = if (placedBelow) h else (h - tailHeightPx)
                        val bodyH = (bodyBottom - bodyTop).coerceAtLeast(1f)
                        val r = bodyH / 2f
                        val cx = (w * pointerFractionX).coerceIn(r * 0.72f, (w - r * 0.72f).coerceAtLeast(r * 0.72f))

                        val path = Path().apply {
                            if (!placedBelow) {
                                addRoundRect(
                                    RoundRect(
                                        left = 0f,
                                        top = bodyTop,
                                        right = w,
                                        bottom = bodyBottom,
                                        cornerRadius = CornerRadius(r, r),
                                    ),
                                )
                                moveTo(cx - tailHalfWidthPx, bodyBottom - 1.5f)
                                cubicTo(
                                    cx - tailHalfWidthPx * 0.38f, bodyBottom + tailHeightPx * 0.16f,
                                    cx - tailHalfWidthPx * 0.22f, bodyBottom + tailHeightPx,
                                    cx, bodyBottom + tailHeightPx,
                                )
                                cubicTo(
                                    cx + tailHalfWidthPx * 0.22f, bodyBottom + tailHeightPx,
                                    cx + tailHalfWidthPx * 0.38f, bodyBottom + tailHeightPx * 0.16f,
                                    cx + tailHalfWidthPx, bodyBottom - 1.5f,
                                )
                                close()
                            } else {
                                addRoundRect(
                                    RoundRect(
                                        left = 0f,
                                        top = bodyTop,
                                        right = w,
                                        bottom = bodyBottom,
                                        cornerRadius = CornerRadius(r, r),
                                    ),
                                )
                                moveTo(cx - tailHalfWidthPx, bodyTop + 1.5f)
                                cubicTo(
                                    cx - tailHalfWidthPx * 0.38f, bodyTop - tailHeightPx * 0.16f,
                                    cx - tailHalfWidthPx * 0.22f, bodyTop - tailHeightPx,
                                    cx, bodyTop - tailHeightPx,
                                )
                                cubicTo(
                                    cx + tailHalfWidthPx * 0.22f, bodyTop - tailHeightPx,
                                    cx + tailHalfWidthPx * 0.38f, bodyTop - tailHeightPx * 0.16f,
                                    cx + tailHalfWidthPx, bodyTop + 1.5f,
                                )
                                close()
                            }
                        }

                        // Frosted glass body fill
                        drawPath(
                            path = path,
                            brush = Brush.verticalGradient(
                                colors = listOf(fillTop, fillBottom),
                                startY = 0f,
                                endY = h,
                            ),
                        )

                        // Soft optical specular highlight across upper meniscus
                        drawRoundRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = if (isDark) 0.18f else 0.72f),
                                    Color.Transparent,
                                ),
                                startY = bodyTop + 1.dp.toPx(),
                                endY = bodyTop + bodyH * 0.48f,
                            ),
                            topLeft = Offset(r * 0.35f, bodyTop + 1.5.dp.toPx()),
                            size = androidx.compose.ui.geometry.Size(
                                width = (w - r * 0.70f).coerceAtLeast(1f),
                                height = bodyH * 0.42f,
                            ),
                            cornerRadius = CornerRadius(r * 0.65f, r * 0.65f),
                        )

                        // Outer crystal refraction rim
                        drawPath(
                            path = path,
                            brush = Brush.verticalGradient(
                                colors = listOf(rimTop, rimBottom),
                                startY = 0f,
                                endY = h,
                            ),
                            style = Stroke(
                                width = 1.1.dp.toPx(),
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round,
                            ),
                        )
                    }

                    Row(
                        modifier = Modifier
                            .padding(
                                top = if (placedBelow) 9.dp else 0.dp,
                                bottom = if (placedBelow) 0.dp else 9.dp,
                            )
                            .height(44.dp)
                            .padding(horizontal = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        menu.actions.forEachIndexed { idx, action ->
                            if (idx > 0) {
                                Canvas(
                                    modifier = Modifier
                                        .padding(vertical = 11.dp)
                                        .size(width = 1.dp, height = 22.dp),
                                ) {
                                    drawLine(
                                        color = if (isDark) Color(0x28FFFFFF) else Color(0x180B1F3A),
                                        start = Offset(0.5f, 0f),
                                        end = Offset(0.5f, size.height),
                                        strokeWidth = 0.8.dp.toPx(),
                                    )
                                }
                            }
                            WaterDropActionPill(
                                label = action.label,
                                icon = action.icon,
                                textColor = colors.content,
                                accent = semantic.accent,
                                isDark = isDark,
                                onClick = action.onClick,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WaterDropActionPill(
    label: String,
    icon: String,
    textColor: Color,
    accent: Color,
    isDark: Boolean,
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    Row(
        modifier = Modifier
            .clip(CircleShape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            )
            .graphicsLayer {
                scaleX = if (pressed) 0.92f else 1f
                scaleY = if (pressed) 0.92f else 1f
            }
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        SfIcon(
            systemName = icon,
            contentDescription = null,
            tint = if (pressed) accent else if (isDark) Color(0xFFD6E6FA) else Color(0xFF0B5CD6),
            size = 13.5.dp,
        )
        Text(
            text = label,
            style = GlasmioTheme.typography.labelMedium.copy(
                color = if (pressed) accent else textColor,
                fontWeight = FontWeight.SemiBold,
                fontSize = 12.5.sp,
                lineHeight = 16.sp,
            ),
            maxLines = 1,
            softWrap = false,
        )
    }
}
