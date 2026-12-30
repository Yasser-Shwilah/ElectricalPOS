package com.hassani.electricalpos.electrical_pos_mobile.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.hassani.electricalpos.electrical_pos_mobile.core.InvoicePrinter
import com.hassani.electricalpos.electrical_pos_mobile.data.AppTab
import com.hassani.electricalpos.electrical_pos_mobile.data.PosAppState
import com.hassani.electricalpos.electrical_pos_mobile.data.SaleRecord
import com.hassani.electricalpos.electrical_pos_mobile.theme.LiquidGlassAmbientBackdrop
import com.hassani.electricalpos.electrical_pos_mobile.ui.components.GlassFloatingToast
import com.hassani.electricalpos.electrical_pos_mobile.ui.components.SaleSuccessOverlay
import io.github.neoruaa.glasmio.glass.LocalBlurBackdrop
import io.github.neoruaa.glasmio.glass.LocalGlassBackdrop
import io.github.neoruaa.glasmio.glass.glassBackdropSource
import io.github.neoruaa.glasmio.glass.render.backdrops.rememberLayerBackdrop
import io.github.neoruaa.glasmio.glass.trackBackdropPosition
import io.github.neoruaa.glasmio.icons.SfSymbol
import io.github.neoruaa.glasmio.scaffold.GlasmioNavigationBarWithTrailingItem
import io.github.neoruaa.glasmio.scaffold.glasmioNavigationScrollHint
import io.github.neoruaa.glasmio.scaffold.rememberGlasmioNavigationScrollState
import io.github.neoruaa.glasmio.ui.GlasmioBarButtonItemBadge
import io.github.neoruaa.glasmio.ui.GlasmioTabItem

private enum class NavSlot {
    Dashboard,
    Catalog,
    Pos,
    More,
    Search,
}

@Composable
fun MainShell(state: PosAppState) {
    val dashScroll = rememberLazyListState()
    val catalogScroll = rememberLazyListState()
    val posScroll = rememberLazyListState()
    val moreScroll = rememberLazyListState()

    val activeScroll = when (state.activeTab) {
        AppTab.Dashboard -> dashScroll
        AppTab.Catalog -> catalogScroll
        AppTab.Pos -> posScroll
        AppTab.More -> moreScroll
    }

    val navScrollState = rememberGlasmioNavigationScrollState(activeScroll)
    val context = LocalContext.current
    val focusManager = androidx.compose.ui.platform.LocalFocusManager.current
    val keyboard = androidx.compose.ui.platform.LocalSoftwareKeyboardController.current
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    var triggerCatalogSearch by remember { mutableStateOf(false) }
    var showExchangeSheet by remember { mutableStateOf(false) }
    var showInvoicesSheet by remember { mutableStateOf(false) }
    var completedSale by remember { mutableStateOf<SaleRecord?>(null) }

    // Always clear stale focus & hide IME when leaving a tab or backgrounding/resuming the app
    // so retained hidden tab TextFields (e.g. Catalog search) never leak a keyboard onto Dashboard.
    LaunchedEffect(state.activeTab) {
        if (!(state.activeTab == AppTab.Catalog && triggerCatalogSearch)) {
            focusManager.clearFocus(force = true)
            keyboard?.hide()
        }
    }
    androidx.compose.runtime.DisposableEffect(lifecycleOwner, focusManager, keyboard) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            when (event) {
                androidx.lifecycle.Lifecycle.Event.ON_PAUSE,
                androidx.lifecycle.Lifecycle.Event.ON_STOP,
                androidx.lifecycle.Lifecycle.Event.ON_RESUME,
                -> {
                    triggerCatalogSearch = false
                    focusManager.clearFocus(force = true)
                    keyboard?.hide()
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Streamlined 120fps Glasmio backdrop architecture:
    // - wallpaperBackdrop records ONLY the static sculpted satin ribbons -> ZERO per-frame
    //   capture cost when tapping GlasmioMenu, opening Sheets/Alerts, or rendering Hero glass!
    // - navigationBackdrop records the live scrolling tab pages -> feeds the floating bottom
    //   bar directly without double-wrapped DeferredDetachedCapture stalls.
    val wallpaperBackdrop = rememberLayerBackdrop()
    val navigationBackdrop = rememberLayerBackdrop()

    val visitedTabs = remember { mutableStateMapOf(AppTab.Dashboard to true) }
    if (visitedTabs[state.activeTab] != true) {
        visitedTabs[state.activeTab] = true
    }
    // Pre-mount & warm inactive tabs staggered right after launch so the very first tap
    // on any bottom-bar tab glides at locked 120fps without inflating a screen mid-animation.
    LaunchedEffect(Unit) {
        delay(220L)
        val preloadOrder = listOf(AppTab.Catalog, AppTab.Pos, AppTab.More)
        for (tab in preloadOrder) {
            if (visitedTabs[tab] != true) {
                visitedTabs[tab] = true
            }
            delay(110L)
        }
    }

    val navBarBottomInset = WindowInsets.navigationBars
        .union(WindowInsets.displayCutout.only(WindowInsetsSides.Bottom))
        .asPaddingValues()
        .calculateBottomPadding()
    val pageBottomPadding = navBarBottomInset + 98.dp

    val cartCount by remember { derivedStateOf { state.cartItemsCount } }
    val cartBadge = remember(cartCount) {
        if (cartCount > 0) {
            GlasmioBarButtonItemBadge.badgeWithCount(
                count = cartCount,
                contentDescription = "$cartCount منتج في السلة",
            )
        } else null
    }

    val mainTabs = remember(state.activeTab, cartBadge) {
        listOf(
            GlasmioTabItem(
                key = NavSlot.Dashboard,
                label = "الرئيسية",
                symbol = if (state.activeTab == AppTab.Dashboard) SfSymbol.HouseFilled else SfSymbol.House,
            ),
            GlasmioTabItem(
                key = NavSlot.Catalog,
                label = "المنتجات",
                symbol = if (state.activeTab == AppTab.Catalog) SfSymbol.SquareStackFilled else SfSymbol.SquareStack,
            ),
            GlasmioTabItem(
                key = NavSlot.Pos,
                label = "المبيعات",
                symbol = SfSymbol.Layers,
                contentDescription = "نقطة البيع",
                badge = cartBadge,
            ),
            GlasmioTabItem(
                key = NavSlot.More,
                label = "المزيد",
                symbol = if (state.activeTab == AppTab.More) SfSymbol.Settings else SfSymbol.Gearshape,
            ),
        )
    }

    val searchItem = remember {
        GlasmioTabItem(
            key = NavSlot.Search,
            label = "بحث",
            symbol = SfSymbol.Search,
            contentDescription = "بحث في المنتجات",
        )
    }

    val selectedSlot = when (state.activeTab) {
        AppTab.Dashboard -> NavSlot.Dashboard
        AppTab.Catalog -> NavSlot.Catalog
        AppTab.Pos -> NavSlot.Pos
        AppTab.More -> NavSlot.More
    }

    // Use wallpaperBackdrop for BOTH LocalGlassBackdrop & LocalBlurBackdrop so
    // GlasmioMenu, BottomSheets, AlertDialogs, and Hero GlassSurface open instantaneously at 120fps!
    CompositionLocalProvider(
        LocalGlassBackdrop provides wallpaperBackdrop,
        LocalBlurBackdrop provides wallpaperBackdrop,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .nestedScroll(navScrollState.nestedScrollConnection),
        ) {
            // Static sculpted ribbon source for zero-lag in-page glass & modal menus
            LiquidGlassAmbientBackdrop(
                modifier = Modifier
                    .glassBackdropSource(wallpaperBackdrop)
                    .trackBackdropPosition(wallpaperBackdrop),
            )

            // Recorded live tab layer feeding ONLY the floating bottom nav bar & Search capsule
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .glassBackdropSource(navigationBackdrop)
                    .trackBackdropPosition(navigationBackdrop),
            ) {
                RetainedTabSlot(
                    mounted = visitedTabs[AppTab.Dashboard] == true,
                    active = state.activeTab == AppTab.Dashboard,
                ) {
                    DashboardScreen(
                        state = state,
                        listState = dashScroll,
                        bottomPadding = pageBottomPadding,
                        onOpenExchangeSheet = { showExchangeSheet = true },
                        onOpenInvoicesSheet = { showInvoicesSheet = true },
                    )
                }
                RetainedTabSlot(
                    mounted = visitedTabs[AppTab.Catalog] == true,
                    active = state.activeTab == AppTab.Catalog,
                ) {
                    CatalogScreen(
                        state = state,
                        listState = catalogScroll,
                        bottomPadding = pageBottomPadding,
                        initialSearchActive = triggerCatalogSearch,
                        onSearchConsumed = { triggerCatalogSearch = false },
                        isActive = state.activeTab == AppTab.Catalog,
                    )
                }
                RetainedTabSlot(
                    mounted = visitedTabs[AppTab.Pos] == true,
                    active = state.activeTab == AppTab.Pos,
                ) {
                    PosScreen(
                        state = state,
                        listState = posScroll,
                        bottomPadding = pageBottomPadding,
                        onSaleCompleted = { completedSale = it },
                    )
                }
                RetainedTabSlot(
                    mounted = visitedTabs[AppTab.More] == true,
                    active = state.activeTab == AppTab.More,
                ) {
                    MoreScreen(
                        state = state,
                        listState = moreScroll,
                        bottomPadding = pageBottomPadding,
                        onOpenExchangeSheet = { showExchangeSheet = true },
                        onOpenInvoicesSheet = { showInvoicesSheet = true },
                    )
                }
            }

            // Floating Glasmio Liquid Glass capsule bar with live page refraction
            val currentDensity = LocalDensity.current
            val barDensity = remember(currentDensity) {
                Density(
                    density = currentDensity.density,
                    fontScale = (currentDensity.fontScale * 0.85f).coerceIn(0.75f, 0.88f),
                )
            }
            val horizontalSafePadding = WindowInsets.navigationBars
                .union(WindowInsets.displayCutout)
                .only(WindowInsetsSides.Horizontal)
                .asPaddingValues()
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontalSafePadding)
                    .padding(horizontal = 16.dp, vertical = 10.dp)
                    .glasmioNavigationScrollHint(navScrollState.scrollHintProgress)
                    .navigationBarsPadding()
                    .zIndex(10f),
            ) {
                CompositionLocalProvider(LocalDensity provides barDensity) {
                    GlasmioNavigationBarWithTrailingItem(
                        items = mainTabs,
                        trailingItem = searchItem,
                        selectedKey = selectedSlot,
                        onSelected = { slot ->
                            val nextTab = when (slot) {
                                NavSlot.Dashboard -> AppTab.Dashboard
                                NavSlot.Catalog -> AppTab.Catalog
                                NavSlot.Pos -> AppTab.Pos
                                NavSlot.More -> AppTab.More
                                NavSlot.Search -> {
                                    triggerCatalogSearch = true
                                    AppTab.Catalog
                                }
                            }
                            if (slot != NavSlot.Search) {
                                triggerCatalogSearch = false
                                focusManager.clearFocus(force = true)
                                keyboard?.hide()
                            }
                            if (nextTab != state.activeTab) {
                                state.haptics.tabSwitch()
                                navScrollState.expand()
                                state.activeTab = nextTab
                            }
                        },
                        onExpand = { navScrollState.expand() },
                        compactProgress = navScrollState.compactProgress,
                        detachTrailingItem = true,
                        backdrop = navigationBackdrop,
                    )
                }
            }

            val statusBannerText = when {
                !state.isDemoMode && !state.isOnline -> "لا يوجد اتصال بالشبكة — البيع المباشر متوقف"
                !state.isDemoMode && !state.partialSyncWarning.isNullOrBlank() -> state.partialSyncWarning
                else -> null
            }
            val bannerTopInset = WindowInsets.statusBars
                .union(WindowInsets.displayCutout)
                .only(WindowInsetsSides.Top)
                .asPaddingValues()
                .calculateTopPadding()
            androidx.compose.animation.AnimatedVisibility(
                visible = statusBannerText != null,
                enter = androidx.compose.animation.fadeIn() + androidx.compose.animation.slideInVertically { -it / 2 },
                exit = androidx.compose.animation.fadeOut() + androidx.compose.animation.slideOutVertically { -it / 2 },
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = bannerTopInset + 56.dp, start = 16.dp, end = 16.dp)
                    .zIndex(21f),
            ) {
                if (statusBannerText != null) {
                    val semantic = com.hassani.electricalpos.electrical_pos_mobile.theme.LocalPosSemanticColors.current
                    com.hassani.electricalpos.electrical_pos_mobile.ui.components.GlassStatusPill(
                        text = statusBannerText,
                        tint = if (!state.isOnline) semantic.danger else semantic.warning,
                        background = if (!state.isOnline) semantic.dangerSoft else semantic.warningSoft,
                        systemName = if (!state.isOnline) "wifi.slash" else "exclamationmark.triangle",
                        modifier = Modifier.clickable {
                            if (state.isOnline) {
                                state.refreshAllAsync()
                            } else {
                                state.showToast("تحقق من اتصال Wi-Fi أو Tailscale")
                            }
                        },
                    )
                }
            }

            GlassFloatingToast(
                message = state.toastMessage,
                onDismiss = { state.clearToast() },
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .zIndex(20f),
            )

            SaleSuccessOverlay(
                sale = completedSale,
                activeExchangeRate = state.exchangeRate,
                onCelebrationTick = { state.haptics.saleCelebration() },
                onPrint = { rec ->
                    state.haptics.success()
                    InvoicePrinter.printSaleInvoice(context, rec, state.exchangeRate)
                },
                onShare = { rec ->
                    state.haptics.tap()
                    InvoicePrinter.shareSaleText(context, rec, state.exchangeRate)
                },
                onDismiss = {
                    state.haptics.tap()
                    completedSale = null
                },
                modifier = Modifier.zIndex(30f),
            )
        }

        ExchangeRateSheet(
            visible = showExchangeSheet,
            state = state,
            onDismiss = { showExchangeSheet = false },
        )

        InvoicesSheet(
            visible = showInvoicesSheet,
            state = state,
            onDismiss = { showInvoicesSheet = false },
        )
    }
}

@Composable
private fun RetainedTabSlot(
    mounted: Boolean,
    active: Boolean,
    content: @Composable () -> Unit,
) {
    if (!mounted) return

    // Pre-draw newly mounted hidden tabs behind the opaque active tab for 2 frames so their
    // glyphs, SF symbols, and Glasmio RenderNodes compile before the user taps them, then park
    // offscreen with zero ongoing overdraw!
    var warmDraw by remember { mutableStateOf(!active) }
    LaunchedEffect(Unit) {
        if (warmDraw) {
            withFrameNanos { }
            withFrameNanos { }
            warmDraw = false
        }
    }

    // Keep the outgoing tab opaque underneath (NO offscreen alpha saveLayer!) until the
    // incoming tab finishes fading in on top at zIndex = 2f -> zero blank dip, half GPU cost.
    var keepBehind by remember { mutableStateOf(active) }
    LaunchedEffect(active) {
        if (active) {
            keepBehind = true
        } else {
            delay(110L)
            keepBehind = false
        }
    }

    val reducedMotion = com.hassani.electricalpos.electrical_pos_mobile.core.LocalReducedMotion.current
    val alpha by animateFloatAsState(
        targetValue = if (active) 1f else 0f,
        animationSpec = com.hassani.electricalpos.electrical_pos_mobile.core.PosMotion.fadeSpec(
            durationMs = if (active) 115 else 1,
            reducedMotion = reducedMotion,
        ),
        label = "tab_alpha",
    )
    val liftY by animateFloatAsState(
        targetValue = if (active) 0f else 10f,
        animationSpec = com.hassani.electricalpos.electrical_pos_mobile.core.PosMotion.snappy(reducedMotion),
        label = "tab_lift_y",
    )
    val isVisible = active || keepBehind || warmDraw
    val slotZ = when {
        active -> 2f
        keepBehind -> 1f
        else -> 0f
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .zIndex(slotZ)
            .layout { measurable, constraints ->
                val placeable = measurable.measure(constraints)
                layout(placeable.width, placeable.height) {
                    if (isVisible) {
                        placeable.place(0, 0)
                    } else {
                        placeable.place(-placeable.width * 2, 0)
                    }
                }
            }
            .graphicsLayer {
                this.alpha = if (active && alpha < 0.999f) alpha else 1f
                translationY = if (active && !reducedMotion && liftY > 0.1f) liftY else 0f
            }
            .drawWithContent {
                if (isVisible) drawContent()
            },
    ) {
        content()
    }
}
