package com.hassani.electricalpos.electrical_pos_mobile.ui.screens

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
    val scope = rememberCoroutineScope()

    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var showServerSheet by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .imePadding(),
    ) {
        // Top action bar: Server config & Light/Dark toggle
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            GlasmioIconButton(onClick = { showServerSheet = true }) {
                SfIcon(
                    systemName = "server.rack",
                    contentDescription = "إعدادات السيرفر",
                    tint = colors.content,
                    size = 19.dp,
                )
            }
            GlassStatusPill(
                text = "Glasmio Liquid Glass",
                tint = semantic.accent,
                background = semantic.accentSoft,
                systemName = "sparkles",
            )
            GlasmioIconButton(
                onClick = { state.updateSettings { it.copy(isDark = !it.isDark) } },
            ) {
                SfIcon(
                    systemName = if (semantic.isDark) "sun.max.fill" else "moon.fill",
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
                .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            // Official Al-Hajj Hassani Logo inside a Glasmio GlassSurface emblem
            HassaniLogoEmblem(
                size = 104.dp,
                cornerRadius = 30.dp,
                useGlassFrame = true,
            )

            Spacer(Modifier.height(20.dp))

            Text(
                text = "الحاج حساني للتجارة",
                style = GlasmioTheme.typography.displaySmall.copy(
                    color = colors.content,
                    fontWeight = FontWeight.Bold,
                ),
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "نظام إدارة نقاط البيع والأدوات المنزلية الكهربائية",
                style = GlasmioTheme.typography.bodyMedium.copy(
                    color = colors.secondaryContent,
                ),
                textAlign = TextAlign.Center,
            )

            Spacer(Modifier.height(28.dp))

            GlassSurface(
                modifier = Modifier.fillMaxWidth(),
                shape = ContinuousRoundedRectangle(30.dp),
                emphasis = GlassEmphasis.Regular,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(22.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Text(
                        text = "تسجيل الدخول",
                        style = GlasmioTheme.typography.titleLarge.copy(color = colors.content),
                    )

                    GlasmioTextField(
                        value = username,
                        onValueChange = {
                            username = it
                            state.clearError()
                        },
                        placeholder = "اسم المستخدم",
                    )

                    GlasmioTextField(
                        value = password,
                        onValueChange = {
                            password = it
                            state.clearError()
                        },
                        placeholder = "كلمة المرور",
                        visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        trailing = {
                            Box(
                                modifier = Modifier
                                    .clickable { showPassword = !showPassword }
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

                    if (!state.errorMessage.isNullOrBlank()) {
                        GlassStatusPill(
                            text = state.errorMessage.orEmpty(),
                            tint = semantic.danger,
                            background = semantic.dangerSoft,
                            systemName = "exclamationmark.triangle.fill",
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }

                    Spacer(Modifier.height(2.dp))

                    GlasmioButton(
                        onClick = { scope.launch { state.login(username, password) } },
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

                    GlasmioButton(
                        onClick = { state.enterDemoMode() },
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

            Spacer(Modifier.height(18.dp))
            Text(
                text = "السيرفر: ${state.settings.serverUrl}",
                style = semantic.tabularStyle.copy(
                    fontSize = 11.sp,
                    color = colors.tertiaryContent,
                ),
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = PosFormatters.ltr("USD / SYP  •  ElectricalPOS v3.7"),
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
                        scope.launch {
                            testing = true
                            val ok = state.testConnection(draftUrl)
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
