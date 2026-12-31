package com.hassani.electricalpos.electrical_pos_mobile.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hassani.electricalpos.electrical_pos_mobile.BuildConfig
import com.hassani.electricalpos.electrical_pos_mobile.core.PosFormatters
import com.hassani.electricalpos.electrical_pos_mobile.data.PosAppState
import com.hassani.electricalpos.electrical_pos_mobile.theme.HassaniLogoEmblem
import com.hassani.electricalpos.electrical_pos_mobile.theme.LocalPosSemanticColors
import com.hassani.electricalpos.electrical_pos_mobile.ui.components.GlassStatusPill
import com.hassani.electricalpos.electrical_pos_mobile.ui.components.PosGlassInputField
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
    val passwordFocus = remember { FocusRequester() }

    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var errorShakeCount by remember { mutableIntStateOf(0) }
    var userFieldError by remember { mutableStateOf(false) }
    var passFieldError by remember { mutableStateOf(false) }
    var showServerSheet by remember { mutableStateOf(false) }

    val submitLogin: () -> Unit = {
        focusManager.clearFocus()
        keyboard?.hide()
        userFieldError = username.isBlank()
        passFieldError = password.isBlank()
        scope.launch {
            val ok = state.login(username, password)
            if (!ok) {
                errorShakeCount++
            } else {
                userFieldError = false
                passFieldError = false
            }
        }
    }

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
                    state.haptics.sheetOpen()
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

            var themeBtnCenter by remember { mutableStateOf<androidx.compose.ui.geometry.Offset?>(null) }
            GlasmioIconButton(
                onClick = { state.toggleTheme(themeBtnCenter) },
                modifier = Modifier.onGloballyPositioned { coords ->
                    themeBtnCenter = coords.boundsInWindow().center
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
                .padding(horizontal = 24.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            // Living interactive Apex Prism inside a luminous frosted glass squircle medallion
            Box(contentAlignment = Alignment.Center) {
                HassaniLogoEmblem(
                    size = 98.dp,
                    cornerRadius = 28.dp,
                    useGlassFrame = true,
                    ambientPulse = true,
                    onTap = { state.haptics.logoPulse() },
                )
            }

            Spacer(Modifier.height(16.dp))

            Text(
                text = "الحاج حساني للتجارة",
                style = GlasmioTheme.typography.displaySmall.copy(
                    color = if (isDark) Color(0xFFF5F8FD) else Color(0xFF0B1F3A),
                    fontWeight = FontWeight.Bold,
                    fontSize = 25.sp,
                    lineHeight = 33.sp,
                ),
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = "منظومة إدارة المبيعات والمستودع الذكية",
                style = GlasmioTheme.typography.bodyMedium.copy(
                    color = colors.secondaryContent,
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                ),
                textAlign = TextAlign.Center,
            )

            Spacer(Modifier.height(20.dp))

            // Elevated Liquid Glass Auth Card (preserves all official Glasmio glass buttons!)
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

                    PosGlassInputField(
                        value = username,
                        onValueChange = {
                            username = it
                            userFieldError = false
                            state.clearError()
                        },
                        placeholder = "admin",
                        label = "اسم المستخدم",
                        leadingSystemName = "person.fill",
                        isLtr = true,
                        isError = userFieldError,
                        errorTrigger = if (userFieldError) errorShakeCount else 0,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Ascii,
                            imeAction = ImeAction.Next,
                        ),
                        keyboardActions = KeyboardActions(
                            onNext = {
                                state.haptics.selection()
                                passwordFocus.requestFocus()
                            },
                        ),
                        onFocusTick = { state.haptics.focus() },
                        onClearClick = { state.haptics.tap() },
                    )

                    PosGlassInputField(
                        value = password,
                        onValueChange = {
                            password = it
                            passFieldError = false
                            state.clearError()
                        },
                        placeholder = "••••••••",
                        label = "كلمة المرور",
                        leadingSystemName = "key.fill",
                        isLtr = true,
                        isPassword = true,
                        isError = passFieldError,
                        errorTrigger = if (passFieldError) errorShakeCount else 0,
                        focusRequester = passwordFocus,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            imeAction = ImeAction.Done,
                        ),
                        keyboardActions = KeyboardActions(onDone = { submitLogin() }),
                        onFocusTick = { state.haptics.focus() },
                        onClearClick = { state.haptics.tap() },
                        onPasswordToggleClick = { state.haptics.selection() },
                    )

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

                    // Unified Glasmio Liquid Glass primary CTA button (matches Demo refractive style)
                    GlasmioButton(
                        onClick = submitLogin,
                        modifier = Modifier.fillMaxWidth(),
                        size = GlasmioButtonSize.Large,
                        emphasis = GlassEmphasis.Regular,
                        enabled = !state.isLoading,
                    ) {
                        SfIcon(
                            systemName = "arrow.left.circle.fill",
                            contentDescription = null,
                            tint = semantic.accent,
                            size = 18.dp,
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (state.isLoading) "جارٍ تسجيل الدخول..." else "دخول إلى النظام",
                            style = GlasmioTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.Bold,
                                color = semantic.accent,
                            ),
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
                            systemName = "arrow.left.circle.fill",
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
                text = PosFormatters.ltr("USD / SYP  •  ElectricalPOS v${BuildConfig.VERSION_NAME}"),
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

    var draftMode by remember(visible, state.settings.connectionMode) { mutableStateOf(state.settings.connectionMode) }
    var draftLanUrl by remember(visible, state.settings.lanUrl) { mutableStateOf(state.settings.lanUrl) }
    var draftTailscaleUrl by remember(visible, state.settings.tailscaleUrl) { mutableStateOf(state.settings.tailscaleUrl) }
    var testing by remember { mutableStateOf(false) }
    var urlError by remember { mutableStateOf(false) }
    var errorShakeCount by remember { mutableIntStateOf(0) }
    var testResult by remember { mutableStateOf<com.hassani.electricalpos.electrical_pos_mobile.data.HealthCheckResult?>(null) }

    val activeDraftUrl = if (draftMode == com.hassani.electricalpos.electrical_pos_mobile.data.ConnectionMode.TAILSCALE) {
        draftTailscaleUrl
    } else {
        draftLanUrl
    }

    val saveUrl: () -> Unit = {
        val cleaned = activeDraftUrl.trim().trimEnd('/')
        if (cleaned.isEmpty() || (!cleaned.startsWith("http://") && !cleaned.startsWith("https://"))) {
            urlError = true
            errorShakeCount++
            state.haptics.warning()
            state.showToast("أدخل رابطاً يبدأ بـ http:// أو https://")
        } else {
            focusManager.clearFocus()
            keyboard?.hide()
            state.updateSettings {
                it.copy(
                    connectionMode = draftMode,
                    lanUrl = draftLanUrl.trim().trimEnd('/'),
                    tailscaleUrl = draftTailscaleUrl.trim().trimEnd('/'),
                )
            }
            state.haptics.success()
            state.showToastAfter("تم حفظ إعدادات الاتصال (${draftMode.label})", 200L)
            onDismiss()
        }
    }

    val listState = androidx.compose.foundation.lazy.rememberLazyListState()
    GlasmioBottomSheet(
        visible = visible,
        onDismissRequest = {
            state.haptics.sheetDismiss()
            onDismiss()
        },
        skipPartiallyExpanded = true,
        topBar = { GlasmioSheetTopToolbar(title = "الاتصال بالكمبيوتر (LAN / Tailscale)") },
        topBarBlurProgress = io.github.neoruaa.glasmio.scaffold.rememberGlasmioHeaderScrollEdge(listState),
    ) {
        val safePadding = LocalGlasmioSheetContentPadding.current
        io.github.neoruaa.glasmio.ui.GlasmioSheetCardList(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            state = listState,
            contentPadding = androidx.compose.foundation.layout.PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = safePadding.calculateTopPadding() + 12.dp,
                bottom = safePadding.calculateBottomPadding() + 24.dp,
            ),
        ) {
            item(key = "server_form") {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
            io.github.neoruaa.glasmio.ui.GlasmioSegmentedControl(
                items = listOf(
                    com.hassani.electricalpos.electrical_pos_mobile.data.ConnectionMode.LAN to "داخل المحل (LAN)",
                    com.hassani.electricalpos.electrical_pos_mobile.data.ConnectionMode.TAILSCALE to "عن بُعد (Tailscale)",
                ),
                selected = draftMode,
                onSelected = {
                    if (it != draftMode) {
                        state.haptics.selection()
                        draftMode = it
                        urlError = false
                        testResult = null
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            )

            Text(
                text = if (draftMode == com.hassani.electricalpos.electrical_pos_mobile.data.ConnectionMode.TAILSCALE) {
                    "اربط الجوال باللابتوب عبر شبكة Tailscale المشفّرة من أي مكان باستخدام عنوان 100.x.y.z أو اسم MagicDNS."
                } else {
                    "الاتصال السريع مباشرة داخل المحل عبر شبكة Wi-Fi المحلية دون الحاجة إلى إنترنت."
                },
                style = GlasmioTheme.typography.bodySmall.copy(color = colors.secondaryContent, lineHeight = 20.sp),
            )

            PosGlassInputField(
                value = activeDraftUrl,
                onValueChange = { next ->
                    if (draftMode == com.hassani.electricalpos.electrical_pos_mobile.data.ConnectionMode.TAILSCALE) {
                        draftTailscaleUrl = next
                    } else {
                        draftLanUrl = next
                    }
                    urlError = false
                    testResult = null
                },
                placeholder = if (draftMode == com.hassani.electricalpos.electrical_pos_mobile.data.ConnectionMode.TAILSCALE) {
                    "http://100.64.0.1:5000"
                } else {
                    "http://192.168.1.100:5000"
                },
                label = if (draftMode == com.hassani.electricalpos.electrical_pos_mobile.data.ConnectionMode.TAILSCALE) {
                    "عنوان Tailscale أو MagicDNS"
                } else {
                    "عنوان الشبكة المحلية (LAN)"
                },
                leadingSystemName = if (draftMode == com.hassani.electricalpos.electrical_pos_mobile.data.ConnectionMode.TAILSCALE) {
                    "lock.shield.fill"
                } else {
                    "wifi"
                },
                isLtr = true,
                isError = urlError,
                errorTrigger = if (urlError) errorShakeCount else 0,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Uri,
                    imeAction = ImeAction.Done,
                ),
                keyboardActions = KeyboardActions(onDone = { saveUrl() }),
                onFocusTick = { state.haptics.focus() },
                onClearClick = { state.haptics.tap() },
            )

            if (draftMode == com.hassani.electricalpos.electrical_pos_mobile.data.ConnectionMode.TAILSCALE) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    com.hassani.electricalpos.electrical_pos_mobile.ui.components.GlassCategoryChip(
                        label = PosFormatters.ltr("100.x.y.z:5000"),
                        selected = false,
                        onClick = {
                            state.haptics.selection()
                            draftTailscaleUrl = "http://100.64.0.1:5000"
                            testResult = null
                        },
                        modifier = Modifier.weight(1f),
                    )
                    com.hassani.electricalpos.electrical_pos_mobile.ui.components.GlassCategoryChip(
                        label = PosFormatters.ltr("shop-pc.ts.net"),
                        selected = false,
                        onClick = {
                            state.haptics.selection()
                            draftTailscaleUrl = "http://shop-pc.tailnet.ts.net:5000"
                            testResult = null
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            testResult?.let { res ->
                GlassStatusPill(
                    text = res.message,
                    tint = if (res.ok) semantic.success else semantic.danger,
                    background = if (res.ok) semantic.successSoft else semantic.dangerSoft,
                    systemName = if (res.ok) "checkmark.circle.fill" else "xmark.circle.fill",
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
                            val res = state.testConnectionDetailed(activeDraftUrl)
                            if (res.ok) state.haptics.success() else state.haptics.warning()
                            testResult = res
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
                    onClick = saveUrl,
                    modifier = Modifier.weight(1f),
                    size = GlasmioButtonSize.Medium,
                    emphasis = GlassEmphasis.Regular,
                ) {
                    Text("حفظ وتفعيل", color = semantic.accent, fontWeight = FontWeight.SemiBold)
                }
            }
                }
            }
        }
    }
}
