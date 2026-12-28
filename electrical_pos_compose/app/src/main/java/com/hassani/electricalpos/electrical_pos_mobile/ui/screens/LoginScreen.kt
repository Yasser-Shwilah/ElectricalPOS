package com.hassani.electricalpos.electrical_pos_mobile.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hassani.electricalpos.electrical_pos_mobile.core.PosFormatters
import com.hassani.electricalpos.electrical_pos_mobile.data.PosAppState
import com.hassani.electricalpos.electrical_pos_mobile.theme.HassaniLogoEmblem
import com.hassani.electricalpos.electrical_pos_mobile.theme.LocalPosSemanticColors
import com.hassani.electricalpos.electrical_pos_mobile.ui.components.GlassStatusPill
import com.kyant.capsule.ContinuousRoundedRectangle
import io.github.neoruaa.glasmio.core.GlasmioTheme
import io.github.neoruaa.glasmio.glass.GlassEmphasis
import io.github.neoruaa.glasmio.glass.GlassSurface
import io.github.neoruaa.glasmio.icons.SfIcon
import io.github.neoruaa.glasmio.ui.GlasmioBottomSheet
import io.github.neoruaa.glasmio.ui.GlasmioButton
import io.github.neoruaa.glasmio.ui.GlasmioButtonSize
import io.github.neoruaa.glasmio.ui.GlasmioIconButton
import io.github.neoruaa.glasmio.ui.GlasmioSheetTopToolbar
import io.github.neoruaa.glasmio.ui.GlasmioTextField
import io.github.neoruaa.glasmio.ui.LocalGlasmioSheetContentPadding
import kotlinx.coroutines.launch

@Composable
fun LoginScreen(state: PosAppState) {
    val colors = GlasmioTheme.colors
    val semantic = LocalPosSemanticColors.current
    val isDark = semantic.isDark
    val scope = rememberCoroutineScope()
    val keyboard = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current

    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var showServerSheet by remember { mutableStateOf(false) }

    val badgeBorder = remember(isDark) {
        if (isDark) Color(0x3893C5FD) else Color(0x38154B9E)
    }
    val badgeBg = remember(isDark) {
        if (isDark) Color(0x281E3A5F) else Color(0x99FFFFFF)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .imePadding(),
    ) {
        // Refined top floating glass bar: Server Settings • Heritage Est. 1990 • Theme Toggle
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            GlasmioIconButton(
                onClick = {
                    state.haptics.tap()
                    showServerSheet = true
                },
            ) {
                SfIcon(
                    systemName = "server.rack",
                    contentDescription = "إعدادات السيرفر",
                    tint = colors.content,
                    size = 19.dp,
                )
            }

            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(badgeBg)
                    .border(0.75.dp, badgeBorder, CircleShape)
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(
                    modifier = Modifier
                        .width(6.dp)
                        .height(6.dp)
                        .clip(CircleShape)
                        .background(semantic.accent),
                )
                Text(
                    text = "منذ 1990",
                    style = semantic.tabularStyle.copy(
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isDark) Color(0xFFD6E4FA) else Color(0xFF0B1F3A),
                        lineHeight = 16.sp,
                    ),
                )
            }

            GlasmioIconButton(
                onClick = {
                    val nextDark = !state.settings.isDark
                    state.haptics.toggle(nextDark)
                    state.updateSettings { it.copy(isDark = nextDark) }
                },
            ) {
                SfIcon(
                    systemName = if (isDark) "sun.max.fill" else "moon.fill",
                    contentDescription = "تبديل المظهر",
                    tint = colors.content,
                    size = 19.dp,
                )
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            // Living interactive Apex Prism inside a luminous frosted glass squircle medallion
            Box(contentAlignment = Alignment.Center) {
                HassaniLogoEmblem(
                    size = 112.dp,
                    cornerRadius = 32.dp,
                    useGlassFrame = true,
                    ambientPulse = true,
                    onTap = { state.haptics.logoPulse() },
                )
            }

            Spacer(Modifier.height(22.dp))

            Text(
                text = "الحاج حساني للتجارة",
                style = GlasmioTheme.typography.displaySmall.copy(
                    color = if (isDark) Color(0xFFF5F8FD) else Color(0xFF0B1F3A),
                    fontWeight = FontWeight.Bold,
                    fontSize = 26.sp,
                    lineHeight = 35.sp,
                ),
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "منظومة إدارة المبيعات والمستودع الذكية",
                style = GlasmioTheme.typography.bodyMedium.copy(
                    color = colors.secondaryContent,
                    fontSize = 13.5.sp,
                    lineHeight = 20.sp,
                ),
                textAlign = TextAlign.Center,
            )

            Spacer(Modifier.height(28.dp))

            // Elevated Liquid Glass Auth Card (preserves all official Glasmio glass buttons & fields!)
            GlassSurface(
                modifier = Modifier.fillMaxWidth(),
                shape = ContinuousRoundedRectangle(30.dp),
                emphasis = GlassEmphasis.Regular,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 22.dp, vertical = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text(
                                text = "تسجيل الدخول",
                                style = GlasmioTheme.typography.titleLarge.copy(
                                    color = colors.content,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 20.sp,
                                    lineHeight = 26.sp,
                                ),
                            )
                            Text(
                                text = "أدخل بيانات الحساب للمتابعة",
                                style = GlasmioTheme.typography.bodySmall.copy(
                                    color = colors.secondaryContent,
                                    fontSize = 12.sp,
                                    lineHeight = 17.sp,
                                ),
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(ContinuousRoundedRectangle(12.dp))
                                .background(semantic.accentSoft)
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            SfIcon(
                                systemName = "lock.shield.fill",
                                contentDescription = null,
                                tint = semantic.accent,
                                size = 18.dp,
                            )
                        }
                    }

                    // Hairline specular divider inside the glass card
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(0.8.dp)
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        Color.Transparent,
                                        colors.separator.copy(alpha = if (isDark) 0.65f else 0.50f),
                                        Color.Transparent,
                                    ),
                                ),
                            ),
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(horizontal = 4.dp),
                        ) {
                            SfIcon(
                                systemName = "person.fill",
                                contentDescription = null,
                                tint = semantic.accent,
                                size = 13.dp,
                            )
                            Text(
                                text = "اسم المستخدم",
                                style = GlasmioTheme.typography.labelMedium.copy(
                                    color = colors.secondaryContent,
                                    fontWeight = FontWeight.SemiBold,
                                ),
                            )
                        }
                        GlasmioTextField(
                            value = username,
                            onValueChange = {
                                username = it
                                state.clearError()
                            },
                            placeholder = "مثال: admin",
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(horizontal = 4.dp),
                        ) {
                            SfIcon(
                                systemName = "key.fill",
                                contentDescription = null,
                                tint = semantic.accent,
                                size = 13.dp,
                            )
                            Text(
                                text = "كلمة المرور",
                                style = GlasmioTheme.typography.labelMedium.copy(
                                    color = colors.secondaryContent,
                                    fontWeight = FontWeight.SemiBold,
                                ),
                            )
                        }
                        GlasmioTextField(
                            value = password,
                            onValueChange = {
                                password = it
                                state.clearError()
                            },
                            placeholder = "••••••••",
                            visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                            trailing = {
                                Box(
                                    modifier = Modifier
                                        .clickable {
                                            state.haptics.tap()
                                            showPassword = !showPassword
                                        }
                                        .padding(horizontal = 8.dp, vertical = 4.dp),
                                ) {
                                    SfIcon(
                                        systemName = if (showPassword) "eye.slash" else "eye",
                                        contentDescription = "إظهار كلمة المرور",
                                        tint = colors.secondaryContent,
                                        size = 18.dp,
                                    )
                                }
                            },
                        )
                    }

                    AnimatedVisibility(
                        visible = !state.errorMessage.isNullOrBlank(),
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut(),
                    ) {
                        GlassStatusPill(
                            text = state.errorMessage.orEmpty(),
                            tint = semantic.danger,
                            background = semantic.dangerSoft,
                            systemName = "exclamationmark.triangle.fill",
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }

                    Spacer(Modifier.height(4.dp))

                    // Preserved Glasmio Liquid Glass primary CTA button
                    GlasmioButton(
                        onClick = {
                            focusManager.clearFocus()
                            keyboard?.hide()
                            scope.launch { state.login(username, password) }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        size = GlasmioButtonSize.Large,
                        emphasis = GlassEmphasis.Prominent,
                        enabled = !state.isLoading,
                    ) {
                        SfIcon(
                            systemName = "arrow.left.circle.fill",
                            contentDescription = null,
                            tint = colors.content,
                            size = 18.dp,
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (state.isLoading) "جارٍ تسجيل الدخول..." else "دخول إلى النظام",
                            style = GlasmioTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        )
                    }

                    // Preserved Glasmio Liquid Glass secondary Demo button
                    GlasmioButton(
                        onClick = {
                            focusManager.clearFocus()
                            keyboard?.hide()
                            state.enterDemoMode()
                        },
                        modifier = Modifier.fillMaxWidth(),
                        size = GlasmioButtonSize.Medium,
                        emphasis = GlassEmphasis.Regular,
                    ) {
                        SfIcon(
                            systemName = "sparkles",
                            contentDescription = null,
                            tint = semantic.accent,
                            size = 17.dp,
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "دخول فوري بوضع التجربة (Demo)",
                            style = GlasmioTheme.typography.labelLarge.copy(
                                color = semantic.accent,
                                fontWeight = FontWeight.SemiBold,
                            ),
                        )
                    }
                }
            }

            Spacer(Modifier.height(22.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SfIcon(
                    systemName = "wifi",
                    contentDescription = null,
                    tint = colors.tertiaryContent,
                    size = 12.dp,
                )
                Text(
                    text = PosFormatters.ltr(state.settings.serverUrl),
                    style = semantic.tabularStyle.copy(
                        fontSize = 11.sp,
                        color = colors.tertiaryContent,
                    ),
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = PosFormatters.ltr("USD / SYP  •  ElectricalPOS v3.8"),
                style = semantic.tabularStyle.copy(
                    fontSize = 11.sp,
                    color = colors.tertiaryContent,
                ),
            )
        }
    }

    ServerConfigSheet(
        visible = showServerSheet,
        state = state,
        onDismiss = { showServerSheet = false },
    )
}

@Composable
fun ServerConfigSheet(
    visible: Boolean,
    state: PosAppState,
    onDismiss: () -> Unit,
) {
    val colors = GlasmioTheme.colors
    val semantic = LocalPosSemanticColors.current
    val scope = rememberCoroutineScope()
    val keyboard = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current

    var draftUrl by remember(visible, state.settings.serverUrl) { mutableStateOf(state.settings.serverUrl) }
    var testing by remember { mutableStateOf(false) }
    var testResult by remember { mutableStateOf<Pair<Boolean, String>?>(null) }

    GlasmioBottomSheet(
        visible = visible,
        onDismissRequest = onDismiss,
        fitContent = true,
        topBar = { GlasmioSheetTopToolbar(title = "عنوان السيرفر المحلي") },
    ) {
        val safePadding = LocalGlasmioSheetContentPadding.current
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = 20.dp,
                    end = 20.dp,
                    top = safePadding.calculateTopPadding() + 10.dp,
                    bottom = safePadding.calculateBottomPadding() + 16.dp,
                ),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = "أدخل عنوان خادم ElectricalPOS.Api على الشبكة المحلية (Wi-Fi) أو عبر Tailscale.",
                style = GlasmioTheme.typography.bodyMedium.copy(color = colors.secondaryContent, lineHeight = 22.sp),
            )

            GlasmioTextField(
                value = draftUrl,
                onValueChange = {
                    draftUrl = it
                    testResult = null
                },
                placeholder = "http://192.168.1.100:5000",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
            )

            testResult?.let { (ok, msg) ->
                GlassStatusPill(
                    text = msg,
                    tint = if (ok) semantic.success else semantic.danger,
                    background = if (ok) semantic.successSoft else semantic.dangerSoft,
                    systemName = if (ok) "checkmark.circle.fill" else "xmark.circle.fill",
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                GlasmioButton(
                    onClick = {
                        state.haptics.tap()
                        scope.launch {
                            testing = true
                            val ok = state.testConnection(draftUrl)
                            if (ok) state.haptics.success() else state.haptics.warning()
                            testResult = ok to if (ok) "الاتصال بالسيرفر ناجح" else "تعذر الوصول إلى السيرفر"
                            testing = false
                        }
                    },
                    modifier = Modifier.weight(1f),
                    size = GlasmioButtonSize.Medium,
                    enabled = !testing,
                ) {
                    Text(if (testing) "جارٍ الاختبار..." else "اختبار الاتصال")
                }

                GlasmioButton(
                    onClick = {
                        focusManager.clearFocus()
                        keyboard?.hide()
                        state.updateSettings { it.copy(serverUrl = draftUrl.trim().trimEnd('/')) }
                        state.haptics.success()
                        state.showToastAfter("تم حفظ عنوان السيرفر", 200L)
                        onDismiss()
                    },
                    modifier = Modifier.weight(1f),
                    size = GlasmioButtonSize.Medium,
                    emphasis = GlassEmphasis.Prominent,
                ) {
                    Text("حفظ العنوان")
                }
            }
        }
    }
}
