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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.hassani.electricalpos.electrical_pos_mobile.data.AppTab
import com.hassani.electricalpos.electrical_pos_mobile.data.PosAppState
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
    var triggerCatalogSearch by remember { mutableStateOf(false) }
    var showExchangeSheet by remember { mutableStateOf(false) }
    var showInvoicesSheet by remember { mutableStateOf(false) }

    // Keep visited tabs mounted in memory so switching never tears down GlasmioBackdropHost,
    // LazyListStates, charts, or AGSL shader caches. Inactive tabs are parked offscreen with 0 draw cost!
    val visitedTabs = remember { mutableStateMapOf(AppTab.Dashboard to true) }
    if (visitedTabs[state.activeTab] != true) {
        visitedTabs[state.activeTab] = true
    }

    val navBarBottomInset = WindowInsets.navigationBars
        .union(WindowInsets.displayCutout.only(WindowInsetsSides.Bottom))
        .asPaddingValues()
        .calculateBottomPadding()
    val pageBottomPadding = navBarBottomInset + 96.dp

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

    Box(
        modifier = Modifier
            .fillMaxSize()
            .nestedScroll(navScrollState.nestedScrollConnection),
    ) {
        // Ultra-smooth GPU-only retained tabs: 160ms fade, zero recomposition teardown, 0 idle GPU cost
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

        // Authentic Glasmio floating Liquid Glass capsule bar with detached CASDF-morphed Search button
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .glasmioNavigationScrollHint(navScrollState.scrollHintProgress)
                .navigationBarsPadding()
                .zIndex(10f),
        ) {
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
            )
        }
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

/**
 * Keeps a tab's composition and scroll state alive in memory while rendering it
 * only when active or during the short 160ms GPU fade transition.
 * Inactive tabs are parked off-screen so they never intercept touches or burn GPU time.
 */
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
                        // Park completely offscreen — zero hit-testing, zero visible overdraw!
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
