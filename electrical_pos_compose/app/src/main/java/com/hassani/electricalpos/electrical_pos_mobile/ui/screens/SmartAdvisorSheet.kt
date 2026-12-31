package com.hassani.electricalpos.electrical_pos_mobile.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hassani.electricalpos.electrical_pos_mobile.core.AdvisorAnswer
import com.hassani.electricalpos.electrical_pos_mobile.core.AdvisorConfidence
import com.hassani.electricalpos.electrical_pos_mobile.core.AdvisorDecision
import com.hassani.electricalpos.electrical_pos_mobile.core.AdvisorDrillAction
import com.hassani.electricalpos.electrical_pos_mobile.core.AdvisorForecast
import com.hassani.electricalpos.electrical_pos_mobile.core.AdvisorLevel
import com.hassani.electricalpos.electrical_pos_mobile.core.AdvisorLocalBrief
import com.hassani.electricalpos.electrical_pos_mobile.core.AdvisorMetricPill
import com.hassani.electricalpos.electrical_pos_mobile.core.AdvisorServerStatus
import com.hassani.electricalpos.electrical_pos_mobile.core.AdvisorSeverity
import com.hassani.electricalpos.electrical_pos_mobile.core.DashboardAnalyticsEngine
import com.hassani.electricalpos.electrical_pos_mobile.core.DashboardCurrency
import com.hassani.electricalpos.electrical_pos_mobile.core.PosFormatters
import com.hassani.electricalpos.electrical_pos_mobile.core.SmartAdvisorEngine
import com.hassani.electricalpos.electrical_pos_mobile.data.PosAppState
import com.hassani.electricalpos.electrical_pos_mobile.theme.LocalPosSemanticColors
import com.hassani.electricalpos.electrical_pos_mobile.theme.PosRadii
import com.hassani.electricalpos.electrical_pos_mobile.theme.PosSpacing
import com.hassani.electricalpos.electrical_pos_mobile.ui.components.AdvisorPrismAvatar
import com.hassani.electricalpos.electrical_pos_mobile.ui.components.AdvisorThinkingIndicator
import com.hassani.electricalpos.electrical_pos_mobile.ui.components.GlassIconBadge
import com.hassani.electricalpos.electrical_pos_mobile.ui.components.GlassStatusPill
import com.hassani.electricalpos.electrical_pos_mobile.ui.components.PosFrostedCard
import com.hassani.electricalpos.electrical_pos_mobile.ui.components.PosGlassChip
import com.hassani.electricalpos.electrical_pos_mobile.ui.components.PosGlassSegmentedTabs
import com.hassani.electricalpos.electrical_pos_mobile.ui.components.SummaryMetricRow
import com.kyant.capsule.ContinuousRoundedRectangle
import io.github.neoruaa.glasmio.core.GlasmioTheme
import io.github.neoruaa.glasmio.icons.SfIcon
import io.github.neoruaa.glasmio.scaffold.rememberGlasmioHeaderScrollEdge
import io.github.neoruaa.glasmio.ui.GlasmioBottomSheet
import io.github.neoruaa.glasmio.ui.GlasmioButton
import io.github.neoruaa.glasmio.ui.GlasmioButtonSize
import io.github.neoruaa.glasmio.ui.GlasmioCardTitle
import io.github.neoruaa.glasmio.ui.GlasmioSheetTopToolbar
import io.github.neoruaa.glasmio.ui.LocalGlasmioSheetContentPadding
import kotlinx.coroutines.launch

private enum class AdvisorTab(val label: String) {
    DECISIONS("القرارات"),
    CHAT("المحادثة"),
    STATUS("الحالة"),
}

@Immutable
private data class AdvisorChatEntry(
    val id: Long,
    val isUser: Boolean,
    val userText: String = "",
    val advisorAnswer: AdvisorAnswer? = null,
)

@Composable
fun SmartAdvisorSheet(
    visible: Boolean,
    state: PosAppState,
    brief: AdvisorLocalBrief,
    initialCurrency: DashboardCurrency,
    onDrillAction: (AdvisorDrillAction, Int?) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = GlasmioTheme.colors
    val semantic = LocalPosSemanticColors.current
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current

    var activeTab by rememberSaveable { mutableStateOf(AdvisorTab.DECISIONS) }
    var selectedLevel by rememberSaveable { mutableStateOf(AdvisorLevel.ALL) }
    var currency by remember(initialCurrency) { mutableStateOf(initialCurrency) }
    var serverStatus by remember { mutableStateOf(AdvisorServerStatus()) }
    var statusLoading by remember { mutableStateOf(false) }

    var inputText by remember { mutableStateOf("") }
    var isAsking by remember { mutableStateOf(false) }
    val chatEntries = remember { mutableStateListOf<AdvisorChatEntry>() }

    val decisionsListState = rememberLazyListState()
    val chatListState = rememberLazyListState()
    val statusListState = rememberLazyListState()

    val currentScrollEdge = when (activeTab) {
        AdvisorTab.DECISIONS -> rememberGlasmioHeaderScrollEdge(decisionsListState)
        AdvisorTab.CHAT -> rememberGlasmioHeaderScrollEdge(chatListState)
        AdvisorTab.STATUS -> rememberGlasmioHeaderScrollEdge(statusListState)
    }

    fun refreshServerStatus() {
        if (state.isDemoMode || !state.isOnline) {
            serverStatus = AdvisorServerStatus(
                provider = "Local",
                llmConfigured = false,
                model = "deterministic-local-engine",
                privacyMode = "local-only",
                message = if (state.isDemoMode) {
                    "وضع العرض التجريبي: يعمل المستشار محلياً على بيانات العرض دون اتصال خارجي."
                } else {
                    "لا يوجد اتصال بالسيرفر حالياً — يعمل المستشار بالوضع المحلي الدقيق أوفلاين."
                },
                reachable = false,
            )
            return
        }
        scope.launch {
            statusLoading = true
            try {
                serverStatus = state.api.fetchAdvisorStatus()
            } catch (_: Exception) {
                serverStatus = AdvisorServerStatus(
                    provider = "Local",
                    llmConfigured = false,
                    model = "deterministic-local-engine",
                    privacyMode = "local-only",
                    message = "السيرفر يعمل بإصدار لا يحتوي نقطة /api/advisor بعد — يعمل المستشار بالوضع المحلي الحتمي بالكامل.",
                    reachable = false,
                )
            } finally {
                statusLoading = false
            }
        }
    }

    LaunchedEffect(visible) {
        if (visible) {
            refreshServerStatus()
            if (chatEntries.isEmpty()) {
                val welcome = SmartAdvisorEngine.answerLocally(
                    question = "ما أهم 3 قرارات لليوم؟",
                    brief = brief,
                    currency = currency,
                    exchangeRate = state.exchangeRate,
                )
                chatEntries.add(
                    AdvisorChatEntry(
                        id = System.nanoTime(),
                        isUser = false,
                        advisorAnswer = welcome,
                    ),
                )
            }
        } else {
            focusManager.clearFocus(force = true)
        }
    }

    fun submitQuestion(rawQuestion: String) {
        val q = rawQuestion.trim()
        if (q.isEmpty() || isAsking) return
        state.haptics.tap()
        focusManager.clearFocus(force = true)
        inputText = ""
        activeTab = AdvisorTab.CHAT
        chatEntries.add(AdvisorChatEntry(id = System.nanoTime(), isUser = true, userText = q))

        val useServer = !state.isDemoMode && state.isOnline && serverStatus.reachable && serverStatus.llmConfigured
        if (!useServer) {
            val localAns = SmartAdvisorEngine.answerLocally(q, brief, currency, state.exchangeRate)
            chatEntries.add(AdvisorChatEntry(id = System.nanoTime() + 1, isUser = false, advisorAnswer = localAns))
            scope.launch {
                chatListState.animateScrollToItem((chatEntries.size - 1).coerceAtLeast(0))
            }
            return
        }

        isAsking = true
        scope.launch {
            val answer = try {
                state.api.askAdvisor(q, currency.code)
            } catch (_: Exception) {
                SmartAdvisorEngine.answerLocally(q, brief, currency, state.exchangeRate).copy(
                    fallbackNote = "تعذّر الوصول لجسر الذكاء الاصطناعي مؤقتاً — تم الرد بالمحرك المحلي الموثّق.",
                )
            } finally {
                isAsking = false
            }
            chatEntries.add(AdvisorChatEntry(id = System.nanoTime(), isUser = false, advisorAnswer = answer))
            chatListState.animateScrollToItem((chatEntries.size - 1).coerceAtLeast(0))
        }
    }

    val rate = state.exchangeRate

    GlasmioBottomSheet(
        visible = visible,
        onDismissRequest = onDismiss,
        skipPartiallyExpanded = true,
        topBar = { GlasmioSheetTopToolbar(title = "مستشار حساني الذكي") },
        topBarBlurProgress = currentScrollEdge,
    ) {
        val safe = LocalGlasmioSheetContentPadding.current

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .imePadding()
                .padding(top = safe.calculateTopPadding()),
        ) {
            // Signature Advisor Header Card + Mode/Currency controls
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                AdvisorHeroStrip(
                    animateAvatar = visible,
                    serverStatus = serverStatus,
                    currency = currency,
                    onToggleCurrency = {
                        state.haptics.selection()
                        currency = if (currency == DashboardCurrency.USD) DashboardCurrency.SYP else DashboardCurrency.USD
                    },
                )

                PosGlassSegmentedTabs(
                    items = AdvisorTab.entries,
                    selectedItem = activeTab,
                    labelProvider = { it.label },
                    badgeCountProvider = { tab ->
                        if (tab == AdvisorTab.DECISIONS) {
                            brief.decisions.count { it.severity == AdvisorSeverity.CRITICAL || it.severity == AdvisorSeverity.WARNING }
                        } else 0
                    },
                    onSelected = { tab ->
                        if (tab != activeTab) {
                            state.haptics.tabSwitch()
                            focusManager.clearFocus(force = true)
                            activeTab = tab
                        }
                    },
                )
            }

            when (activeTab) {
                AdvisorTab.DECISIONS -> {
                    val filteredDecisions = remember(brief.decisions, selectedLevel) {
                        if (selectedLevel == AdvisorLevel.ALL) brief.decisions
                        else brief.decisions.filter { it.level == selectedLevel }
                    }
                    LazyColumn(
                        state = decisionsListState,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 4.dp,
                            bottom = safe.calculateBottomPadding() + 24.dp,
                        ),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        // Composite Health Score + Today Summary
                        item(key = "adv_health") {
                            AdvisorHealthCard(
                                brief = brief,
                                currency = currency,
                                exchangeRate = rate,
                                onAskSummary = { submitQuestion("ما أهم 3 قرارات لليوم؟") },
                            )
                        }

                        // Statistical Forecasts Strip (7d & 30d)
                        item(key = "adv_forecasts") {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                GlasmioCardTitle("التوقعات الإحصائية (دون تخمين)")
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    brief.forecasts.forEach { fc ->
                                        ForecastCard(
                                            forecast = fc,
                                            currency = currency,
                                            exchangeRate = rate,
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                }
                            }
                        }

                        // Level Filter Chips
                        item(key = "adv_level_filters") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(7.dp),
                            ) {
                                AdvisorLevel.entries.forEach { lvl ->
                                    PosGlassChip(
                                        label = lvl.label,
                                        selected = selectedLevel == lvl,
                                        onClick = {
                                            state.haptics.selection()
                                            selectedLevel = lvl
                                        },
                                    )
                                }
                            }
                        }

                        if (filteredDecisions.isEmpty()) {
                            item(key = "adv_empty_dec") {
                                PosFrostedCard(modifier = Modifier.fillMaxWidth(), cornerRadius = PosRadii.cardCompact) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(22.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        GlassIconBadge("checkmark.seal.fill", semantic.success, semantic.successSoft, sizeDp = 40)
                                        Text(
                                            text = "لا توجد ملاحظات ضمن هذا المستوى حالياً",
                                            style = GlasmioTheme.typography.titleSmall.copy(color = colors.content, fontWeight = FontWeight.Bold),
                                        )
                                        Text(
                                            text = "المؤشرات مستقرة وفق البيانات المسجّلة.",
                                            style = GlasmioTheme.typography.bodySmall.copy(color = colors.secondaryContent),
                                        )
                                    }
                                }
                            }
                        } else {
                            items(
                                items = filteredDecisions,
                                key = { it.id },
                            ) { dec ->
                                AdvisorDecisionCard(
                                    decision = dec,
                                    onAction = {
                                        state.haptics.tap()
                                        if (dec.drillAction != AdvisorDrillAction.NONE) {
                                            onDrillAction(dec.drillAction, dec.productId)
                                        } else {
                                            submitQuestion("اشرح لي أكثر عن: ${dec.title}")
                                        }
                                    },
                                )
                            }
                        }

                        // Cross-sell opportunities card
                        if (brief.crossSellPairs.isNotEmpty() &&
                            (selectedLevel == AdvisorLevel.ALL || selectedLevel == AdvisorLevel.ORGANIZATIONAL)
                        ) {
                            item(key = "adv_cross_sell") {
                                PosFrostedCard(modifier = Modifier.fillMaxWidth(), cornerRadius = PosRadii.cardCompact) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            GlassIconBadge("square.grid.2x2.fill", semantic.accent, semantic.accentSoft, sizeDp = 30)
                                            Text(
                                                text = "فرص البيع المشترك وترتيب الرفوف",
                                                style = GlasmioTheme.typography.titleSmall.copy(color = colors.content, fontWeight = FontWeight.Bold),
                                            )
                                        }
                                        brief.crossSellPairs.take(4).forEach { pair ->
                                            SummaryMetricRow(
                                                label = "${pair.firstProduct} + ${pair.secondProduct}",
                                                value = "${pair.coPurchaseCount} فواتير",
                                                valueColor = semantic.accent,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                AdvisorTab.CHAT -> {
                    // Quick Prompt Chips
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                    ) {
                        SmartAdvisorEngine.quickQuestions.forEach { q ->
                            PosGlassChip(
                                label = q,
                                selected = false,
                                useSubtleSurface = true,
                                fontSizeSp = 11f,
                                onClick = { submitQuestion(q) },
                            )
                        }
                    }

                    LazyColumn(
                        state = chatListState,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        items(
                            items = chatEntries,
                            key = { it.id },
                        ) { entry ->
                            if (entry.isUser) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .clip(ContinuousRoundedRectangle(18.dp))
                                            .background(semantic.accent)
                                            .padding(horizontal = 14.dp, vertical = 10.dp),
                                    ) {
                                        Text(
                                            text = entry.userText,
                                            style = GlasmioTheme.typography.bodyMedium.copy(
                                                color = Color.White,
                                                fontWeight = FontWeight.Medium,
                                                lineHeight = 20.sp,
                                            ),
                                        )
                                    }
                                }
                            } else {
                                entry.advisorAnswer?.let { ans ->
                                    AdvisorAnswerCard(
                                        answer = ans,
                                        onFollowUp = { submitQuestion(it) },
                                    )
                                }
                            }
                        }

                        if (isAsking) {
                            item(key = "adv_typing") {
                                PosFrostedCard(cornerRadius = 18.dp) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        AdvisorPrismAvatar(size = 24.dp, animate = true)
                                        Text(
                                            text = "جارٍ صياغة التحليل من البيانات الموثّقة",
                                            style = GlasmioTheme.typography.labelSmall.copy(color = colors.secondaryContent),
                                        )
                                        AdvisorThinkingIndicator()
                                    }
                                }
                            }
                        }
                    }

                    // Bottom glass input bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                start = 16.dp,
                                end = 16.dp,
                                top = 6.dp,
                                bottom = safe.calculateBottomPadding() + 12.dp,
                            )
                            .clip(ContinuousRoundedRectangle(24.dp))
                            .background(semantic.glass.cardFillTop)
                            .border(0.9.dp, semantic.glass.cardBorderTop, ContinuousRoundedRectangle(24.dp))
                            .padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        BasicTextField(
                            value = inputText,
                            onValueChange = { if (it.length <= 500) inputText = it },
                            singleLine = true,
                            textStyle = GlasmioTheme.typography.bodyMedium.copy(
                                color = colors.content,
                                lineHeight = 20.sp,
                            ),
                            cursorBrush = SolidColor(semantic.accent),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                            keyboardActions = KeyboardActions(onSend = { submitQuestion(inputText) }),
                            modifier = Modifier.weight(1f),
                            decorationBox = { inner ->
                                Box(contentAlignment = Alignment.CenterStart) {
                                    if (inputText.isEmpty()) {
                                        Text(
                                            text = "اسأل عن المبيعات، المخزون، الديون، التوقعات...",
                                            style = GlasmioTheme.typography.bodySmall.copy(color = colors.tertiaryContent),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    inner()
                                }
                            },
                        )

                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(if (inputText.isNotBlank() && !isAsking) semantic.accent else semantic.glass.chipSurface)
                                .clickable(enabled = inputText.isNotBlank() && !isAsking) {
                                    submitQuestion(inputText)
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            SfIcon(
                                systemName = "arrow.up",
                                contentDescription = "إرسال",
                                tint = if (inputText.isNotBlank() && !isAsking) Color.White else colors.tertiaryContent,
                                size = 16.dp,
                            )
                        }
                    }
                }

                AdvisorTab.STATUS -> {
                    LazyColumn(
                        state = statusListState,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 4.dp,
                            bottom = safe.calculateBottomPadding() + 24.dp,
                        ),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        item(key = "st_server") {
                            PosFrostedCard(modifier = Modifier.fillMaxWidth(), cornerRadius = PosRadii.cardCompact) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = "حالة جسر السيرفر والذكاء",
                                            style = GlasmioTheme.typography.titleSmall.copy(color = colors.content, fontWeight = FontWeight.Bold),
                                        )
                                        GlassStatusPill(
                                            text = if (serverStatus.llmConfigured) "LLM متصل" else "محلي دقيق",
                                            tint = if (serverStatus.llmConfigured) semantic.success else semantic.accent,
                                            background = if (serverStatus.llmConfigured) semantic.successSoft else semantic.accentSoft,
                                            systemName = if (serverStatus.llmConfigured) "bolt.fill" else "shield.checkered",
                                        )
                                    }
                                    Text(
                                        text = serverStatus.message,
                                        style = GlasmioTheme.typography.bodySmall.copy(color = colors.secondaryContent, lineHeight = 19.sp),
                                    )
                                    SummaryMetricRow("المزوّد النشط", serverStatus.provider)
                                    SummaryMetricRow("النموذج", serverStatus.model)
                                    SummaryMetricRow(
                                        "وضع الخصوصية",
                                        when (serverStatus.privacyMode) {
                                            "local-only" -> "محلي بالكامل داخل الجهاز"
                                            "lan-private-no-cloud" -> "شبكة المحل فقط (Ollama)"
                                            else -> "مجاميع مجهولة الهوية فقط"
                                        },
                                        valueColor = semantic.success,
                                    )
                                    if (serverStatus.dailyLimit > 0) {
                                        SummaryMetricRow(
                                            "استخدام اليوم",
                                            "${serverStatus.dailyRequestsUsed} / ${serverStatus.dailyLimit}",
                                        )
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    GlasmioButton(
                                        onClick = { state.haptics.tap(); refreshServerStatus() },
                                        size = GlasmioButtonSize.Medium,
                                        enabled = !statusLoading,
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Text(
                                            text = if (statusLoading) "جارٍ التحقق..." else "تحديث حالة الاتصال",
                                            color = colors.content,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                    }
                                }
                            }
                        }

                        item(key = "st_coverage") {
                            PosFrostedCard(modifier = Modifier.fillMaxWidth(), cornerRadius = PosRadii.cardCompact) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text(
                                        text = "تغطية البيانات الحالية للمحرك المحلي",
                                        style = GlasmioTheme.typography.titleSmall.copy(color = colors.content, fontWeight = FontWeight.Bold),
                                    )
                                    SummaryMetricRow("الأصناف المحلّلة", PosFormatters.intCount(state.products.size))
                                    SummaryMetricRow("الفواتير المتاحة", PosFormatters.intCount(state.invoices.size))
                                    SummaryMetricRow("أيام التاريخ المسجّل", "${brief.historySpanDays} يوم")
                                    SummaryMetricRow("أيام بيع فعلية (آخر 30 يوم)", "${brief.activeSalesDays} يوم")
                                    SummaryMetricRow("فواتير الليرة السورية", PosFormatters.percent(brief.sypInvoiceRatioPercent))
                                }
                            }
                        }

                        item(key = "st_safety") {
                            PosFrostedCard(modifier = Modifier.fillMaxWidth(), cornerRadius = PosRadii.cardCompact) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(7.dp),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        GlassIconBadge("lock.shield.fill", semantic.success, semantic.successSoft, sizeDp = 30)
                                        Text(
                                            text = "ضمانات الدقة والأمان المالي",
                                            style = GlasmioTheme.typography.titleSmall.copy(color = colors.content, fontWeight = FontWeight.Bold),
                                        )
                                    }
                                    SafetyPointRow("وصول قراءة فقط — المستشار لا يُعدّل الأسعار أو الفواتير أو المخزون أبداً.")
                                    SafetyPointRow("جميع الحسابات والربح والديون تُنفّذ بالكود الحتمي من قاعدة البيانات وليس بواسطة LLM.")
                                    SafetyPointRow("لا تُرسل أسماء العملاء أو أرقام هواتفهم أو مفاتيح الدخول إلى أي خدمة خارجية.")
                                    SafetyPointRow("عند نقص التاريخ يعرض (بيانات غير كافية) بدلاً من تخمين أرقام مصطنعة.")
                                    SafetyPointRow("مفاتيح الـ API تُحفظ حصراً على السيرفر ولا تُضمّن داخل تطبيق الهاتف.")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdvisorHeroStrip(
    animateAvatar: Boolean,
    serverStatus: AdvisorServerStatus,
    currency: DashboardCurrency,
    onToggleCurrency: () -> Unit,
) {
    val semantic = LocalPosSemanticColors.current
    val bgBrush = remember(semantic.isDark) {
        Brush.linearGradient(
            if (semantic.isDark) {
                listOf(Color(0xFF0A1B36), Color(0xFF102A4F))
            } else {
                listOf(Color(0xFF0D2548), Color(0xFF154B9E))
            },
        )
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(ContinuousRoundedRectangle(PosRadii.cardCompact))
            .background(bgBrush)
            .border(0.9.dp, Color(0x4093C5FD), ContinuousRoundedRectangle(PosRadii.cardCompact))
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        AdvisorPrismAvatar(size = 48.dp, animate = animateAvatar)
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = "مستشار حساني الذكي",
                style = GlasmioTheme.typography.titleSmall.copy(
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    lineHeight = 20.sp,
                ),
            )
            Text(
                text = if (serverStatus.llmConfigured) {
                    "هجين: حسابات SQL + صياغة ${serverStatus.provider}"
                } else {
                    "محلي حتمي • قراءة فقط • بدون أخطاء حسابية"
                },
                style = GlasmioTheme.typography.labelSmall.copy(
                    color = Color(0xCCDBEAFE),
                    fontSize = 10.5.sp,
                    lineHeight = 15.sp,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Box(
            modifier = Modifier
                .clip(CircleShape)
                .background(Color(0x33FFFFFF))
                .border(0.75.dp, Color(0x55FFFFFF), CircleShape)
                .clickable(onClick = onToggleCurrency)
                .padding(horizontal = 10.dp, vertical = 5.dp),
        ) {
            Text(
                text = currency.label,
                style = semantic.tabularStyle.copy(
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                ),
            )
        }
    }
}

@Composable
private fun AdvisorHealthCard(
    brief: AdvisorLocalBrief,
    currency: DashboardCurrency,
    exchangeRate: Double,
    onAskSummary: () -> Unit,
) {
    val colors = GlasmioTheme.colors
    val semantic = LocalPosSemanticColors.current
    val scoreColor = when {
        brief.healthScore >= 80 -> semantic.success
        brief.healthScore >= 60 -> semantic.warning
        else -> semantic.danger
    }
    val fmt = { v: Double -> DashboardAnalyticsEngine.formatDisplay(v, currency, exchangeRate, compact = true) }

    PosFrostedCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onAskSummary),
        cornerRadius = PosRadii.card,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(modifier = Modifier.size(66.dp), contentAlignment = Alignment.Center) {
                Canvas(
                    modifier = Modifier
                        .size(66.dp)
                        .graphicsLayer {},
                ) {
                    val stroke = 6.dp.toPx()
                    drawCircle(
                        color = scoreColor.copy(alpha = 0.16f),
                        style = Stroke(width = stroke),
                    )
                    drawArc(
                        color = scoreColor,
                        startAngle = -90f,
                        sweepAngle = 360f * (brief.healthScore / 100f),
                        useCenter = false,
                        style = Stroke(width = stroke, cap = StrokeCap.Round),
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "${brief.healthScore}",
                        style = semantic.tabularStyle.copy(
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = scoreColor,
                        ),
                    )
                    Text(
                        text = "/100",
                        style = semantic.tabularStyle.copy(fontSize = 9.sp, color = colors.tertiaryContent),
                    )
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "مؤشر السلامة التشغيلية",
                    style = GlasmioTheme.typography.titleSmall.copy(color = colors.content, fontWeight = FontWeight.Bold),
                )
                Text(
                    text = "اليوم: ${fmt(brief.todaySalesUsd)} • ربح: ${fmt(brief.todayProfitUsd)} (${brief.todayInvoicesCount} فاتورة)",
                    style = semantic.tabularStyle.copy(fontSize = 11.5.sp, color = colors.secondaryContent),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    GlassStatusPill(
                        text = "${brief.decisions.size} قرار",
                        tint = semantic.accent,
                        background = semantic.accentSoft,
                    )
                    if (brief.outOfStockCount > 0) {
                        GlassStatusPill(
                            text = "${brief.outOfStockCount} نافد",
                            tint = semantic.danger,
                            background = semantic.dangerSoft,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ForecastCard(
    forecast: AdvisorForecast,
    currency: DashboardCurrency,
    exchangeRate: Double,
    modifier: Modifier = Modifier,
) {
    val colors = GlasmioTheme.colors
    val semantic = LocalPosSemanticColors.current
    val fmt = { v: Double -> DashboardAnalyticsEngine.formatDisplay(v, currency, exchangeRate, compact = true) }

    PosFrostedCard(modifier = modifier, cornerRadius = PosRadii.cardCompact) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "توقع ${forecast.horizonDays} يوم",
                    style = GlasmioTheme.typography.labelMedium.copy(color = colors.secondaryContent, fontWeight = FontWeight.SemiBold),
                )
                SfIcon(
                    systemName = if (forecast.available) "chart.line.uptrend.xyaxis" else "clock.badge.questionmark",
                    contentDescription = null,
                    tint = if (forecast.available) semantic.accent else colors.tertiaryContent,
                    size = 13.dp,
                )
            }
            if (forecast.available) {
                Text(
                    text = fmt(forecast.projectedSalesUsd),
                    style = semantic.tabularStyle.copy(
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.content,
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "ربح متوقع: ${fmt(forecast.projectedProfitUsd)}",
                    style = semantic.tabularStyle.copy(fontSize = 10.5.sp, color = semantic.success),
                    maxLines = 1,
                )
            } else {
                Text(
                    text = "بيانات غير كافية",
                    style = GlasmioTheme.typography.labelMedium.copy(color = semantic.warning, fontWeight = FontWeight.Bold),
                )
            }
            Text(
                text = if (forecast.available) "${forecast.sampleDays} يوم عيّنة • ${forecast.confidence.label}" else forecast.note,
                style = GlasmioTheme.typography.labelSmall.copy(fontSize = 9.5.sp, color = colors.tertiaryContent, lineHeight = 13.sp),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun AdvisorDecisionCard(
    decision: AdvisorDecision,
    onAction: () -> Unit,
) {
    val colors = GlasmioTheme.colors
    val semantic = LocalPosSemanticColors.current
    val (tint, soft) = when (decision.severity) {
        AdvisorSeverity.CRITICAL -> semantic.danger to semantic.dangerSoft
        AdvisorSeverity.WARNING -> semantic.warning to semantic.warningSoft
        AdvisorSeverity.POSITIVE -> semantic.success to semantic.successSoft
        AdvisorSeverity.INFO -> semantic.accent to semantic.accentSoft
    }

    PosFrostedCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onAction),
        cornerRadius = PosRadii.cardCompact,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(15.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                GlassIconBadge(decision.level.badgeSymbol, tint, soft, sizeDp = 32)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${decision.level.label} • ${decision.confidence.label}",
                        style = GlasmioTheme.typography.labelSmall.copy(color = tint, fontWeight = FontWeight.SemiBold, fontSize = 10.5.sp),
                    )
                    Text(
                        text = decision.title,
                        style = GlasmioTheme.typography.titleSmall.copy(color = colors.content, fontWeight = FontWeight.Bold, lineHeight = 20.sp),
                    )
                }
            }
            Text(
                text = decision.summary,
                style = GlasmioTheme.typography.bodySmall.copy(color = colors.secondaryContent, lineHeight = 19.sp),
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(ContinuousRoundedRectangle(PosRadii.xs))
                    .background(semantic.glass.subtleOverlay)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
            ) {
                Text(
                    text = "الدليل: ${decision.evidence}",
                    style = semantic.tabularStyle.copy(fontSize = 11.sp, color = colors.content, lineHeight = 16.sp),
                )
            }
            Text(
                text = "الأثر المتوقع: ${decision.expectedImpact}",
                style = GlasmioTheme.typography.labelSmall.copy(color = colors.tertiaryContent, lineHeight = 16.sp),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = decision.recommendedAction,
                    style = GlasmioTheme.typography.labelSmall.copy(color = semantic.accent, fontWeight = FontWeight.SemiBold, lineHeight = 16.sp),
                    modifier = Modifier.weight(1f),
                )
                if (decision.actionLabel != null) {
                    Spacer(Modifier.width(8.dp))
                    GlassStatusPill(
                        text = decision.actionLabel,
                        tint = tint,
                        background = soft,
                        systemName = "chevron.left",
                    )
                }
            }
        }
    }
}

@Composable
private fun AdvisorAnswerCard(
    answer: AdvisorAnswer,
    onFollowUp: (String) -> Unit,
) {
    val colors = GlasmioTheme.colors
    val semantic = LocalPosSemanticColors.current
    val isCloud = answer.source == "llm_grounded"
    val badgeBg by animateColorAsState(
        targetValue = if (isCloud) semantic.accentSoft else semantic.successSoft,
        animationSpec = tween(160),
        label = "adv_src_bg",
    )

    PosFrostedCard(modifier = Modifier.fillMaxWidth(), cornerRadius = PosRadii.cardCompact) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                AdvisorPrismAvatar(size = 28.dp, animate = false)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = answer.headline.ifBlank { "إجابة المستشار" },
                        style = GlasmioTheme.typography.titleSmall.copy(color = colors.content, fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = answer.provider,
                        style = GlasmioTheme.typography.labelSmall.copy(color = colors.tertiaryContent, fontSize = 10.sp),
                    )
                }
                GlassStatusPill(
                    text = if (isCloud) "AI + أرقام موثّقة" else "موثّق 100%",
                    tint = if (isCloud) semantic.accent else semantic.success,
                    background = badgeBg,
                )
            }

            if (answer.metrics.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    answer.metrics.forEach { m ->
                        MetricPillBadge(m)
                    }
                }
            }

            Text(
                text = answer.answer,
                style = GlasmioTheme.typography.bodySmall.copy(color = colors.content, lineHeight = 20.sp),
            )

            answer.fallbackNote?.let { note ->
                Text(
                    text = note,
                    style = GlasmioTheme.typography.labelSmall.copy(color = semantic.warning, fontSize = 10.sp, lineHeight = 14.sp),
                )
            }

            Text(
                text = answer.disclaimer,
                style = GlasmioTheme.typography.labelSmall.copy(color = colors.tertiaryContent, fontSize = 9.5.sp, lineHeight = 13.sp),
            )

            if (answer.suggestedFollowUps.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    answer.suggestedFollowUps.forEach { f ->
                        PosGlassChip(
                            label = f,
                            selected = false,
                            useSubtleSurface = true,
                            fontSizeSp = 10.5f,
                            horizontalPadding = 10.dp,
                            verticalPadding = 4.dp,
                            onClick = { onFollowUp(f) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricPillBadge(metric: AdvisorMetricPill) {
    val semantic = LocalPosSemanticColors.current
    val colors = GlasmioTheme.colors
    val (tint, bg) = when (metric.tone) {
        "success" -> semantic.success to semantic.successSoft
        "warning" -> semantic.warning to semantic.warningSoft
        "danger" -> semantic.danger to semantic.dangerSoft
        "accent" -> semantic.accent to semantic.accentSoft
        else -> colors.content to semantic.glass.subtleOverlay
    }
    Column(
        modifier = Modifier
            .clip(ContinuousRoundedRectangle(PosRadii.sm))
            .background(bg)
            .padding(horizontal = 10.dp, vertical = 6.dp),
    ) {
        Text(
            text = metric.label,
            style = GlasmioTheme.typography.labelSmall.copy(color = colors.secondaryContent, fontSize = 9.5.sp),
        )
        Text(
            text = metric.value,
            style = semantic.tabularStyle.copy(color = tint, fontWeight = FontWeight.Bold, fontSize = 12.sp),
        )
    }
}

@Composable
private fun SafetyPointRow(text: String) {
    val semantic = LocalPosSemanticColors.current
    val colors = GlasmioTheme.colors
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Top,
    ) {
        SfIcon("checkmark.circle.fill", null, tint = semantic.success, size = 14.dp, modifier = Modifier.padding(top = 2.dp))
        Text(
            text = text,
            style = GlasmioTheme.typography.bodySmall.copy(color = colors.secondaryContent, lineHeight = 18.sp),
            modifier = Modifier.weight(1f),
        )
    }
}
