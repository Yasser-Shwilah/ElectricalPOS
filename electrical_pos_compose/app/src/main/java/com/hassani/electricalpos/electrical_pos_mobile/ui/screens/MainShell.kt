package com.hassani.electricalpos.electrical_pos_mobile.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.hassani.electricalpos.electrical_pos_mobile.data.AppTab
import com.hassani.electricalpos.electrical_pos_mobile.data.PosAppState
import com.hassani.electricalpos.electrical_pos_mobile.theme.LiquidGlassAmbientBackdrop
import com.hassani.electricalpos.electrical_pos_mobile.ui.components.GlassFloatingToast
import io.github.neoruaa.glasmio.glass.LocalBlurBackdrop
import io.github.neoruaa.glasmio.glass.LocalGlassBackdrop
import io.github.neoruaa.glasmio.glass.glassBackdropSource
import io.github.neoruaa.glasmio.glass.rememberDetachedSharedGlassBackdrop
import io.github.neoruaa.glasmio.glass.rememberSharedGlassBackdrop
import io.github.neoruaa.glasmio.glass.render.backdrops.rememberLayerBackdrop
import io.github.neoruaa.glasmio.glass.trackBackdropPosition
import io.github.neoruaa.glasmio.icons.SfSymbol
import io.github.neoruaa.glasmio.scaffold.GlasmioNavigationBarWithTrailingItem
import io.github.neoruaa.glasmio.scaffold.glasmioNavigationScrollHint
import io.github.neoruaa.glasmio.scaffold.rememberGlasmioNavigationScrollState
import io.github.neoruaa.glasmio.ui.GlasmioBarButtonItemBadge
import io.github.neoruaa.glasmio.ui.GlasmioTabItem
import io.github.neoruaa.glasmio.ui.GlasmioTextSelectionHost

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
    var triggerCatalogSearch by remember { mutableStateOf(false) }
    var showExchangeSheet by remember { mutableStateOf(false) }
    var showInvoicesSheet by remember { mutableStateOf(false) }

    // Official Glasmio multi-layer backdrop pipeline (zero self-sampling feedback loops!):
    // 1. wallpaperBackdrop records ONLY the sculpted satin wallpaper -> used by in-page GlassSurface/Buttons.
    // 2. navigationBackdrop records BOTH wallpaper AND scrolling page content -> used by floating bottom bar & modals.
    // 3. bottomBackdrop shares navigationBackdrop with the floating nav bar & Search capsule.
    // 4. modalBackdrop shares it across window boundaries for GlasmioMenu, Sheets, and Alerts.
    val wallpaperBackdrop = rememberLayerBackdrop()
    val navigationBackdrop = rememberLayerBackdrop()
    val bottomBackdrop = rememberSharedGlassBackdrop(navigationBackdrop, navigationBackdrop)
    val modalBackdrop = rememberDetachedSharedGlassBackdrop(bottomBackdrop) { true }

    // Keep visited tabs mounted in memory for instant 120fps switching.
    val visitedTabs = remember { mutableStateMapOf(AppTab.Dashboard to true) }
    if (visitedTabs[state.activeTab] != true) {
        visitedTabs[state.activeTab] = true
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

    CompositionLocalProvider(
        LocalGlassBackdrop provides wallpaperBackdrop,
        LocalBlurBackdrop provides modalBackdrop,
    ) {
        GlasmioTextSelectionHost(backdrop = wallpaperBackdrop) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .nestedScroll(navScrollState.nestedScrollConnection),
            ) {
            // Recorded layer: sculpted satin wallpaper + scrolling tab pages (NEVER the bottom bar!)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .glassBackdropSource(navigationBackdrop)
                    .trackBackdropPosition(navigationBackdrop),
            ) {
                LiquidGlassAmbientBackdrop(
                    modifier = Modifier
                        .glassBackdropSource(wallpaperBackdrop)
                        .trackBackdropPosition(wallpaperBackdrop),
                )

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

            // Authentic Glasmio floating Liquid Glass capsule bar with REAL live page refraction
            // + detached CASDF-morphed Search capsule.
            // Slightly adjust fontScale for Arabic descenders so dots/tails inside Glasmio's 58dp
            // capsule never clip on any device font size.
            val currentDensity = LocalDensity.current
            val barDensity = remember(currentDensity) {
                Density(
                    density = currentDensity.density,
                    fontScale = (currentDensity.fontScale * 0.85f).coerceIn(0.75f, 0.88f),
                )
            }
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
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
                            if (nextTab != state.activeTab) {
                                navScrollState.expand()
                                state.activeTab = nextTab
                            }
                        },
                        onExpand = { navScrollState.expand() },
                        compactProgress = navScrollState.compactProgress,
                        detachTrailingItem = true,
                        backdrop = bottomBackdrop,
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
}

@Composable
private fun RetainedTabSlot(
    mounted: Boolean,
    active: Boolean,
    content: @Composable () -> Unit,
) {
    if (!mounted) return

    val alpha by animateFloatAsState(
        targetValue = if (active) 1f else 0f,
        animationSpec = tween(durationMillis = 155, easing = FastOutSlowInEasing),
        label = "tab_alpha",
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .zIndex(if (active) 2f else 1f)
            .layout { measurable, constraints ->
                val placeable = measurable.measure(constraints)
                layout(placeable.width, placeable.height) {
                    if (active || alpha > 0.01f) {
                        placeable.place(0, 0)
                    } else {
                        placeable.place(-placeable.width * 2, 0)
                    }
                }
            }
            .graphicsLayer {
                this.alpha = alpha
                translationY = (1f - alpha) * 14f
            }
            .drawWithContent {
                if (active || alpha > 0.01f) drawContent()
            },
    ) {
        content()
    }
}
