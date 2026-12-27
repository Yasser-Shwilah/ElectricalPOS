package com.hassani.electricalpos.electrical_pos_mobile.ui.screens

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.dp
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

    val navBarBottomInset = WindowInsets.navigationBars
        .union(WindowInsets.displayCutout.only(WindowInsetsSides.Bottom))
        .asPaddingValues()
        .calculateBottomPadding()
    val pageBottomPadding = navBarBottomInset + 96.dp

    val cartBadge = if (state.cartItemsCount > 0) {
        GlasmioBarButtonItemBadge.badgeWithCount(
            count = state.cartItemsCount,
            contentDescription = "${state.cartItemsCount} منتج في السلة",
        )
    } else null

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
        Crossfade(
            targetState = state.activeTab,
            animationSpec = spring(dampingRatio = 0.88f, stiffness = Spring.StiffnessMediumLow),
            label = "tab_crossfade",
        ) { tab ->
            when (tab) {
                AppTab.Dashboard -> DashboardScreen(
                    state = state,
                    listState = dashScroll,
                    bottomPadding = pageBottomPadding,
                    onOpenExchangeSheet = { showExchangeSheet = true },
                    onOpenInvoicesSheet = { showInvoicesSheet = true },
                )
                AppTab.Catalog -> CatalogScreen(
                    state = state,
                    listState = catalogScroll,
                    bottomPadding = pageBottomPadding,
                    initialSearchActive = triggerCatalogSearch,
                    onSearchConsumed = { triggerCatalogSearch = false },
                )
                AppTab.Pos -> PosScreen(
                    state = state,
                    listState = posScroll,
                    bottomPadding = pageBottomPadding,
                )
                AppTab.More -> MoreScreen(
                    state = state,
                    listState = moreScroll,
                    bottomPadding = pageBottomPadding,
                    onOpenExchangeSheet = { showExchangeSheet = true },
                    onOpenInvoicesSheet = { showInvoicesSheet = true },
                )
            }
        }

        // Authentic Glasmio floating Liquid Glass capsule bar with detached CASDF-morphed Search button
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .glasmioNavigationScrollHint(navScrollState.scrollHintProgress)
                .navigationBarsPadding(),
        ) {
            GlasmioNavigationBarWithTrailingItem(
                items = mainTabs,
                trailingItem = searchItem,
                selectedKey = selectedSlot,
                onSelected = { slot ->
                    when (slot) {
                        NavSlot.Dashboard -> state.activeTab = AppTab.Dashboard
                        NavSlot.Catalog -> state.activeTab = AppTab.Catalog
                        NavSlot.Pos -> state.activeTab = AppTab.Pos
                        NavSlot.More -> state.activeTab = AppTab.More
                        NavSlot.Search -> {
                            triggerCatalogSearch = true
                            state.activeTab = AppTab.Catalog
                        }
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
