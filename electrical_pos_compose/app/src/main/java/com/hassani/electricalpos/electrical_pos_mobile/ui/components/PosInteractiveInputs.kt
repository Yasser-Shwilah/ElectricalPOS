package com.hassani.electricalpos.electrical_pos_mobile.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hassani.electricalpos.electrical_pos_mobile.theme.LocalPosSemanticColors
import com.kyant.capsule.ContinuousRoundedRectangle
import io.github.neoruaa.glasmio.core.GlasmioTheme
import io.github.neoruaa.glasmio.icons.SfIcon
import kotlin.math.roundToInt

/**
 * 2026 Flagship Liquid-Glass capsule input field matching the sleek pill geometry of
 * CatalogScreen's search bar.
 *
 * Key upgrades:
 * - Sculpted [CircleShape] pill silhouette (single-line) with layered frosted sheen & crisp specular rim.
 * - Zero layout shift on focus: optical glow ring is painted via [drawBehind].
 * - Always renders the sleek inline circular leading icon badge when [leadingSystemName] is set.
 * - Clear button (`×`) only appears when focused & non-empty to keep resting forms spotless.
 * - Direction-aware cursor & BiDi alignment (`isLtr = true` for URLs, usernames, passwords, numbers).
 * - Built-in [ProvideWaterDropTextSelection] so selecting text inside any sheet or dialog opens
 *   the translucent Liquid-Glass Water-Drop menu clamped cleanly inside screen bounds.
 */
@Composable
fun PosGlassInputField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    label: String? = null,
    leadingSystemName: String? = null,
    isLtr: Boolean = false,
    isPassword: Boolean = false,
    singleLine: Boolean = true,
    enabled: Boolean = true,
    isError: Boolean = false,
    errorTrigger: Int = 0,
    cornerRadius: Dp = 26.dp,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    focusRequester: FocusRequester? = null,
    showClearButton: Boolean = true,
    onFocusTick: (() -> Unit)? = null,
    onClearClick: (() -> Unit)? = null,
    onPasswordToggleClick: (() -> Unit)? = null,
) {
    val colors = GlasmioTheme.colors
    val semantic = LocalPosSemanticColors.current
    val isDark = semantic.isDark

    var isFocused by remember { mutableStateOf(false) }
    var passwordVisible by remember { mutableStateOf(false) }
    val shakeOffset = remember { Animatable(0f) }

    LaunchedEffect(errorTrigger) {
        if (errorTrigger > 0) {
            val sequence = listOf(-12f, 12f, -9f, 9f, -5f, 5f, -2f, 0f)
            for (target in sequence) {
                shakeOffset.animateTo(
                    targetValue = target,
                    animationSpec = tween(durationMillis = 34),
                )
            }
        }
    }

    val shape = remember(singleLine, cornerRadius) {
        if (singleLine) CircleShape else ContinuousRoundedRectangle(cornerRadius)
    }

    val borderColor by animateColorAsState(
        targetValue = when {
            isError -> semantic.danger
            isFocused -> semantic.accent
            isDark -> Color(0x30FFFFFF)
            else -> Color(0x1E0B1F3A)
        },
        animationSpec = tween(durationMillis = 170),
        label = "input_border_color",
    )

    val borderWidth by animateDpAsState(
        targetValue = if (isFocused || isError) 1.45.dp else 0.9.dp,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium),
        label = "input_border_width",
    )

    val haloAlpha by animateFloatAsState(
        targetValue = if (isFocused || isError) 1f else 0f,
        animationSpec = tween(durationMillis = 190),
        label = "input_halo_alpha",
    )

    val bgBrush = remember(isDark, isFocused, isError) {
        when {
            isDark && isFocused -> Brush.verticalGradient(listOf(Color(0xE0212B3B), Color(0xD2161E2B)))
            isDark -> Brush.verticalGradient(listOf(Color(0xC219212E), Color(0xB4121822)))
            isFocused -> Brush.verticalGradient(listOf(Color(0xFFFFFFFF), Color(0xF6F4F8FE)))
            else -> Brush.verticalGradient(listOf(Color(0xF5FFFFFF), Color(0xE8F3F6FB)))
        }
    }

    val topRimHighlight = remember(isDark, isFocused) {
        if (isDark) {
            Color.White.copy(alpha = if (isFocused) 0.22f else 0.12f)
        } else {
            Color.White.copy(alpha = 0.95f)
        }
    }

    val iconTint by animateColorAsState(
        targetValue = when {
            isError -> semantic.danger
            isFocused -> semantic.accent
            else -> colors.secondaryContent
        },
        animationSpec = tween(durationMillis = 170),
        label = "input_icon_tint",
    )

    val iconBg by animateColorAsState(
        targetValue = when {
            isError -> semantic.dangerSoft
            isFocused -> semantic.accentSoft
            isDark -> Color(0x18FFFFFF)
            else -> Color(0x0D0B1F3A)
        },
        animationSpec = tween(durationMillis = 170),
        label = "input_icon_bg",
    )

    val iconScale by animateFloatAsState(
        targetValue = if (isFocused) 1.07f else 1f,
        animationSpec = spring(dampingRatio = 0.58f, stiffness = Spring.StiffnessMedium),
        label = "input_icon_scale",
    )

    val labelColor by animateColorAsState(
        targetValue = when {
            isError -> semantic.danger
            isFocused -> semantic.accent
            else -> colors.secondaryContent
        },
        animationSpec = tween(durationMillis = 170),
        label = "input_label_color",
    )

    val effectiveKeyboardOptions = remember(keyboardOptions, isLtr, isPassword) {
        if (isPassword && keyboardOptions.keyboardType == KeyboardType.Text) {
            keyboardOptions.copy(keyboardType = KeyboardType.Password, autoCorrectEnabled = false)
        } else if (isLtr) {
            keyboardOptions.copy(autoCorrectEnabled = false)
        } else {
            keyboardOptions
        }
    }

    val textStyle = semantic.tabularStyle.copy(
        fontSize = 14.5.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.Medium,
        color = colors.content,
        textDirection = if (isLtr) TextDirection.Ltr else TextDirection.Rtl,
        textAlign = TextAlign.Start,
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .offset { IntOffset(shakeOffset.value.roundToInt(), 0) },
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        if (label != null) {
            Text(
                text = label,
                style = GlasmioTheme.typography.labelMedium.copy(
                    color = labelColor,
                    fontWeight = if (isFocused) FontWeight.Bold else FontWeight.SemiBold,
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                ),
                modifier = Modifier.padding(horizontal = 10.dp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        val inputLayoutDir = if (isLtr) LayoutDirection.Ltr else LayoutDirection.Rtl
        val haloColor = if (isError) semantic.danger else semantic.accent

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .drawBehind {
                    if (haloAlpha > 0.01f) {
                        val spread = 3.2.dp.toPx()
                        val r = if (singleLine) (size.height / 2f + spread) else (cornerRadius.toPx() + spread)
                        drawRoundRect(
                            color = haloColor.copy(alpha = (if (isDark) 0.24f else 0.16f) * haloAlpha),
                            topLeft = Offset(-spread, -spread),
                            size = Size(size.width + spread * 2f, size.height + spread * 2f),
                            cornerRadius = CornerRadius(r, r),
                            style = Stroke(width = spread * 1.45f),
                        )
                    }
                }
                .shadow(
                    elevation = if (isFocused) (if (isDark) 10.dp else 8.dp) else (if (isDark) 0.dp else 3.dp),
                    shape = shape,
                    ambientColor = if (isFocused) haloColor.copy(alpha = 0.24f) else Color.Black.copy(alpha = 0.08f),
                    spotColor = if (isFocused) haloColor.copy(alpha = 0.18f) else Color.Black.copy(alpha = 0.08f),
                )
                .clip(shape)
                .background(bgBrush)
                .border(borderWidth, borderColor, shape)
                .drawBehind {
                    // Subtle top optical specular highlight inside the glass capsule
                    val insetX = if (singleLine) size.height * 0.42f else cornerRadius.toPx() * 0.7f
                    if (size.width > insetX * 2f) {
                        drawLine(
                            brush = Brush.horizontalGradient(
                                listOf(Color.Transparent, topRimHighlight, Color.Transparent),
                            ),
                            start = Offset(insetX, 1.dp.toPx()),
                            end = Offset(size.width - insetX, 1.dp.toPx()),
                            strokeWidth = 0.9.dp.toPx(),
                        )
                    }
                },
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (singleLine) Modifier.height(50.dp) else Modifier)
                    .padding(horizontal = 10.dp, vertical = if (singleLine) 0.dp else 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (leadingSystemName != null) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(iconBg)
                            .graphicsLayer {
                                scaleX = iconScale
                                scaleY = iconScale
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        SfIcon(
                            systemName = leadingSystemName,
                            contentDescription = null,
                            tint = iconTint,
                            size = 15.dp,
                        )
                    }
                } else {
                    Box(Modifier.size(width = 4.dp, height = 1.dp))
                }

                // Wrapped with WaterDropTextSelection so dialogs & bottom sheets get the exact same glass droplet menu!
                Box(modifier = Modifier.weight(1f)) {
                    ProvideWaterDropTextSelection(onActionHaptic = onFocusTick) {
                        CompositionLocalProvider(LocalLayoutDirection provides inputLayoutDir) {
                            val fieldModifier = Modifier
                                .fillMaxWidth()
                                .let { if (focusRequester != null) it.focusRequester(focusRequester) else it }
                                .onFocusChanged { state ->
                                    if (state.isFocused && !isFocused) {
                                        onFocusTick?.invoke()
                                    }
                                    isFocused = state.isFocused
                                }

                            BasicTextField(
                                value = value,
                                onValueChange = onValueChange,
                                modifier = fieldModifier,
                                enabled = enabled,
                                singleLine = singleLine,
                                textStyle = textStyle,
                                cursorBrush = SolidColor(if (isError) semantic.danger else semantic.accent),
                                visualTransformation = if (isPassword && !passwordVisible) {
                                    PasswordVisualTransformation()
                                } else {
                                    VisualTransformation.None
                                },
                                keyboardOptions = effectiveKeyboardOptions,
                                keyboardActions = keyboardActions,
                                decorationBox = { innerTextField ->
                                    Box(
                                        modifier = Modifier.fillMaxWidth(),
                                        contentAlignment = Alignment.CenterStart,
                                    ) {
                                        if (value.isEmpty()) {
                                            Text(
                                                text = placeholder,
                                                style = textStyle.copy(
                                                    color = colors.tertiaryContent,
                                                    fontWeight = FontWeight.Normal,
                                                ),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                        innerTextField()
                                    }
                                },
                            )
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    // Only show Clear button while actively focused so resting forms stay pristine
                    AnimatedVisibility(
                        visible = showClearButton && isFocused && value.isNotEmpty() && enabled,
                        enter = fadeIn(tween(120)) + scaleIn(initialScale = 0.72f),
                        exit = fadeOut(tween(90)) + scaleOut(targetScale = 0.72f),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(if (isDark) Color(0x26FFFFFF) else Color(0x140B1F3A))
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                ) {
                                    onClearClick?.invoke()
                                    onValueChange("")
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            SfIcon(
                                systemName = "xmark",
                                contentDescription = "مسح",
                                tint = colors.secondaryContent,
                                size = 10.5.dp,
                            )
                        }
                    }

                    if (isPassword) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(
                                    if (passwordVisible) semantic.accentSoft
                                    else if (isDark) Color(0x12FFFFFF)
                                    else Color(0x080B1F3A),
                                )
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                ) {
                                    onPasswordToggleClick?.invoke()
                                    passwordVisible = !passwordVisible
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            AnimatedContent(
                                targetState = passwordVisible,
                                transitionSpec = {
                                    (fadeIn(tween(130)) + scaleIn(initialScale = 0.8f)) togetherWith
                                        (fadeOut(tween(100)) + scaleOut(targetScale = 0.8f))
                                },
                                label = "pw_eye_swap",
                            ) { visible ->
                                SfIcon(
                                    systemName = if (visible) "eye.slash.fill" else "eye.fill",
                                    contentDescription = if (visible) "إخفاء كلمة المرور" else "إظهار كلمة المرور",
                                    tint = if (visible) semantic.accent else colors.secondaryContent,
                                    size = 15.dp,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Refined 2026 Liquid-Glass pill search bar backed by native Compose [BasicTextField]
 * and paired with [ProvideWaterDropTextSelection].
 */
@Composable
fun PosGlassSearchBar(
    query: TextFieldValue,
    onQueryChange: (TextFieldValue) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    focusRequester: FocusRequester? = null,
    onFocusTick: (() -> Unit)? = null,
    onClearClick: (() -> Unit)? = null,
    onSearchAction: (() -> Unit)? = null,
) {
    val colors = GlasmioTheme.colors
    val semantic = LocalPosSemanticColors.current
    val isDark = semantic.isDark

    var isFocused by remember { mutableStateOf(false) }

    val borderColor by animateColorAsState(
        targetValue = when {
            isFocused -> semantic.accent
            isDark -> Color(0x2EFFFFFF)
            else -> Color(0x1B0B1F3A)
        },
        animationSpec = tween(durationMillis = 170),
        label = "search_border_color",
    )

    val borderWidth by animateDpAsState(
        targetValue = if (isFocused) 1.4.dp else 0.9.dp,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium),
        label = "search_border_width",
    )

    val haloAlpha by animateFloatAsState(
        targetValue = if (isFocused) 1f else 0f,
        animationSpec = tween(durationMillis = 180),
        label = "search_halo_alpha",
    )

    val iconTint by animateColorAsState(
        targetValue = if (isFocused) semantic.accent else colors.secondaryContent,
        animationSpec = tween(durationMillis = 160),
        label = "search_icon_tint",
    )

    val bgBrush = remember(isDark, isFocused) {
        when {
            isDark && isFocused -> Brush.verticalGradient(listOf(Color(0xE0212B3B), Color(0xD2161E2B)))
            isDark -> Brush.verticalGradient(listOf(Color(0xC219212E), Color(0xB4121822)))
            isFocused -> Brush.verticalGradient(listOf(Color(0xFFFFFFFF), Color(0xF6F4F8FE)))
            else -> Brush.verticalGradient(listOf(Color(0xF2FFFFFF), Color(0xE2F3F6FB)))
        }
    }

    val textStyle = semantic.tabularStyle.copy(
        fontSize = 14.5.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.Medium,
        color = colors.content,
        textDirection = TextDirection.Rtl,
        textAlign = TextAlign.Start,
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .drawBehind {
                if (haloAlpha > 0.01f) {
                    val spread = 3.dp.toPx()
                    val r = size.height / 2f + spread
                    drawRoundRect(
                        color = semantic.accent.copy(alpha = (if (isDark) 0.22f else 0.14f) * haloAlpha),
                        topLeft = Offset(-spread, -spread),
                        size = Size(size.width + spread * 2f, size.height + spread * 2f),
                        cornerRadius = CornerRadius(r, r),
                        style = Stroke(width = spread * 1.4f),
                    )
                }
            }
            .shadow(
                elevation = if (isFocused) (if (isDark) 8.dp else 6.dp) else (if (isDark) 0.dp else 2.dp),
                shape = CircleShape,
                ambientColor = if (isFocused) semantic.accent.copy(alpha = 0.20f) else Color.Black.copy(alpha = 0.06f),
                spotColor = Color.Black.copy(alpha = 0.06f),
            )
            .clip(CircleShape)
            .background(bgBrush)
            .border(borderWidth, borderColor, CircleShape)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        SfIcon(
            systemName = "magnifyingglass",
            contentDescription = null,
            tint = iconTint,
            size = 16.dp,
        )

        Box(modifier = Modifier.weight(1f)) {
            ProvideWaterDropTextSelection(onActionHaptic = onFocusTick) {
                val fieldMod = Modifier
                    .fillMaxWidth()
                    .let { if (focusRequester != null) it.focusRequester(focusRequester) else it }
                    .onFocusChanged { st ->
                        if (st.isFocused && !isFocused) onFocusTick?.invoke()
                        isFocused = st.isFocused
                    }

                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    modifier = fieldMod,
                    singleLine = true,
                    textStyle = textStyle,
                    cursorBrush = SolidColor(semantic.accent),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { onSearchAction?.invoke() }),
                    decorationBox = { innerTextField ->
                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = Alignment.CenterStart,
                        ) {
                            if (query.text.isEmpty()) {
                                Text(
                                    text = placeholder,
                                    style = textStyle.copy(
                                        color = colors.tertiaryContent,
                                        fontWeight = FontWeight.Normal,
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            innerTextField()
                        }
                    },
                )
            }
        }

        AnimatedVisibility(
            visible = query.text.isNotEmpty(),
            enter = fadeIn(tween(120)) + scaleIn(initialScale = 0.72f),
            exit = fadeOut(tween(90)) + scaleOut(targetScale = 0.72f),
        ) {
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(if (isDark) Color(0x28FFFFFF) else Color(0x140B1F3A))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) {
                        onClearClick?.invoke()
                        onQueryChange(TextFieldValue())
                    },
                contentAlignment = Alignment.Center,
            ) {
                SfIcon(
                    systemName = "xmark",
                    contentDescription = "مسح البحث",
                    tint = colors.secondaryContent,
                    size = 11.dp,
                )
            }
        }
    }
}
