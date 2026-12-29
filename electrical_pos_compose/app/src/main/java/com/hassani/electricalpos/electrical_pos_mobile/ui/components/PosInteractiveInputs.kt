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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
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
 * Interactive Liquid Glass input field built directly on Compose [BasicTextField].
 *
 * Permanently eliminates two bugs observed on RTL devices with GlasmioTextField:
 * 1. Detached cursor on the far-left edge of LTR values (URLs, usernames, passwords, numbers)
 *    by enforcing matching [LayoutDirection] + [TextDirection] + [TextAlign.Start].
 * 2. Clipped right-edge floating text-selection toolbars (since it uses Android's native,
 *    screen-clamped selection toolbar when GlasmioTextSelectionHost is removed).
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
    cornerRadius: Dp = 18.dp,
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
    var hasEverFocused by remember { mutableStateOf(false) }
    var passwordVisible by remember { mutableStateOf(false) }
    val shakeOffset = remember { Animatable(0f) }

    LaunchedEffect(errorTrigger) {
        if (errorTrigger > 0) {
            val sequence = listOf(-14f, 14f, -10f, 10f, -6f, 6f, -3f, 0f)
            for (target in sequence) {
                shakeOffset.animateTo(
                    targetValue = target,
                    animationSpec = tween(durationMillis = 36),
                )
            }
        }
    }

    val shape = remember(cornerRadius) { ContinuousRoundedRectangle(cornerRadius) }

    val borderColor by animateColorAsState(
        targetValue = when {
            isError -> semantic.danger
            isFocused -> semantic.accent
            isDark -> Color(0x28FFFFFF)
            else -> Color(0x1C0B1F3A)
        },
        animationSpec = tween(durationMillis = 180),
        label = "input_border_color",
    )

    val borderWidth by animateDpAsState(
        targetValue = if (isFocused || isError) 1.5.dp else 0.85.dp,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium),
        label = "input_border_width",
    )

    val haloColor by animateColorAsState(
        targetValue = when {
            isError -> semantic.danger.copy(alpha = if (isDark) 0.24f else 0.16f)
            isFocused -> semantic.accent.copy(alpha = if (isDark) 0.22f else 0.14f)
            else -> Color.Transparent
        },
        animationSpec = tween(durationMillis = 200),
        label = "input_halo_color",
    )

    val bgBrush = remember(isDark, isFocused, isError) {
        when {
            isDark && isFocused -> Brush.verticalGradient(listOf(Color(0xD8202836), Color(0xCA171E29)))
            isDark -> Brush.verticalGradient(listOf(Color(0xB8181F2A), Color(0xAA121720)))
            isFocused -> Brush.verticalGradient(listOf(Color(0xFAFFFFFF), Color(0xF0F4F7FC)))
            else -> Brush.verticalGradient(listOf(Color(0xE8FFFFFF), Color(0xD6F1F5FA)))
        }
    }

    val iconTint by animateColorAsState(
        targetValue = when {
            isError -> semantic.danger
            isFocused -> semantic.accent
            else -> colors.secondaryContent
        },
        animationSpec = tween(durationMillis = 180),
        label = "input_icon_tint",
    )

    val iconScale by animateFloatAsState(
        targetValue = if (isFocused) 1.10f else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium),
        label = "input_icon_scale",
    )

    val labelColor by animateColorAsState(
        targetValue = when {
            isError -> semantic.danger
            isFocused -> semantic.accent
            else -> colors.secondaryContent
        },
        animationSpec = tween(durationMillis = 180),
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
        fontSize = 15.sp,
        lineHeight = 22.sp,
        fontWeight = FontWeight.Medium,
        color = colors.content,
        textDirection = if (isLtr) TextDirection.Ltr else TextDirection.Rtl,
        textAlign = TextAlign.Start,
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .offset { IntOffset(shakeOffset.value.roundToInt(), 0) },
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (label != null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(horizontal = 4.dp),
            ) {
                if (leadingSystemName != null) {
                    SfIcon(
                        systemName = leadingSystemName,
                        contentDescription = null,
                        tint = labelColor,
                        size = 13.dp,
                        modifier = Modifier.graphicsLayer {
                            scaleX = iconScale
                            scaleY = iconScale
                        },
                    )
                }
                Text(
                    text = label,
                    style = GlasmioTheme.typography.labelMedium.copy(
                        color = labelColor,
                        fontWeight = if (isFocused) FontWeight.Bold else FontWeight.SemiBold,
                    ),
                )
            }
        }

        val outerShape = remember(cornerRadius) { ContinuousRoundedRectangle(cornerRadius + 3.dp) }
        val inputLayoutDir = if (isLtr) LayoutDirection.Ltr else LayoutDirection.Rtl

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(outerShape)
                .background(haloColor)
                .padding(if (isFocused || isError) 2.5.dp else 0.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .background(bgBrush)
                    .border(borderWidth, borderColor, shape)
                    .padding(horizontal = 14.dp, vertical = 13.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // Inline leading icon inside capsule when no header label is used (or on login hero fields)
                if (label == null && leadingSystemName != null) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(ContinuousRoundedRectangle(9.dp))
                            .background(
                                when {
                                    isError -> semantic.dangerSoft
                                    isFocused -> semantic.accentSoft
                                    isDark -> Color(0x16FFFFFF)
                                    else -> Color(0x0E0B1F3A)
                                },
                            )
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
                }

                // Input field with strictly matched LayoutDirection & TextDirection
                CompositionLocalProvider(LocalLayoutDirection provides inputLayoutDir) {
                    val fieldModifier = Modifier
                        .weight(1f)
                        .let { if (focusRequester != null) it.focusRequester(focusRequester) else it }
                        .onFocusChanged { state ->
                            val nowFocused = state.isFocused
                            if (nowFocused && !isFocused && hasEverFocused) {
                                onFocusTick?.invoke()
                            } else if (nowFocused && !isFocused) {
                                hasEverFocused = true
                                onFocusTick?.invoke()
                            }
                            isFocused = nowFocused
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

                // Trailing interactive controls (Clear & Password visibility toggle)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    AnimatedVisibility(
                        visible = showClearButton && value.isNotEmpty() && enabled,
                        enter = fadeIn(tween(130)) + scaleIn(initialScale = 0.72f),
                        exit = fadeOut(tween(100)) + scaleOut(targetScale = 0.72f),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(if (isDark) Color(0x24FFFFFF) else Color(0x140B1F3A))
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
                                size = 11.dp,
                            )
                        }
                    }

                    if (isPassword) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(
                                    if (passwordVisible) semantic.accentSoft else Color.Transparent,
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
                                    size = 16.dp,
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
 * Refined RTL Liquid Glass capsule search bar backed by native Compose [BasicTextField].
 * Eliminates the clipped right-edge Glasmio selection toolbar seen in CatalogScreen while
 * delivering crisp cursor placement, smooth focus ring illumination, and tactile clear button.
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
            isDark -> Color(0x26FFFFFF)
            else -> Color(0x180B1F3A)
        },
        animationSpec = tween(durationMillis = 180),
        label = "search_border_color",
    )

    val borderWidth by animateDpAsState(
        targetValue = if (isFocused) 1.4.dp else 0.85.dp,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium),
        label = "search_border_width",
    )

    val iconTint by animateColorAsState(
        targetValue = if (isFocused) semantic.accent else colors.secondaryContent,
        animationSpec = tween(durationMillis = 160),
        label = "search_icon_tint",
    )

    val bgBrush = remember(isDark, isFocused) {
        when {
            isDark && isFocused -> Brush.verticalGradient(listOf(Color(0xD8202836), Color(0xCA171E29)))
            isDark -> Brush.verticalGradient(listOf(Color(0xB8181F2A), Color(0xAA121720)))
            isFocused -> Brush.verticalGradient(listOf(Color(0xFAFFFFFF), Color(0xF0F4F7FC)))
            else -> Brush.verticalGradient(listOf(Color(0xE8FFFFFF), Color(0xD6F1F5FA)))
        }
    }

    val textStyle = semantic.tabularStyle.copy(
        fontSize = 14.5.sp,
        lineHeight = 21.sp,
        fontWeight = FontWeight.Medium,
        color = colors.content,
        textDirection = TextDirection.Rtl,
        textAlign = TextAlign.Start,
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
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

        val fieldMod = Modifier
            .weight(1f)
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

        AnimatedVisibility(
            visible = query.text.isNotEmpty(),
            enter = fadeIn(tween(120)) + scaleIn(initialScale = 0.72f),
            exit = fadeOut(tween(90)) + scaleOut(targetScale = 0.72f),
        ) {
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(if (isDark) Color(0x28FFFFFF) else Color(0x160B1F3A))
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
