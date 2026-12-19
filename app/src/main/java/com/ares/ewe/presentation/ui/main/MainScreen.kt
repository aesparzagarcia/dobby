package com.ares.ewe.presentation.ui.main

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.ares.ewe.core.theme.DobbyColors
import com.ares.ewe.domain.model.FeaturedPlace
import com.ares.ewe.presentation.components.FloatingBottomNavBar
import com.ares.ewe.presentation.components.MainTab
import com.ares.ewe.presentation.ui.components.ServiceNoticeDialog
import com.ares.ewe.presentation.ui.main.favorites.FavoritesTabScreen
import com.ares.ewe.presentation.ui.main.home.HomeTabScreen
import com.ares.ewe.presentation.ui.main.profile.ProfileTabScreen
import com.ares.ewe.presentation.ui.main.promotions.PromotionsTabScreen
import com.ares.ewe.presentation.viewmodel.main.MainViewModel

@Composable
fun HomeScreen(
    onLogout: () -> Unit,
    onRequireLogin: () -> Unit = {},
    onPlaceClick: (FeaturedPlace) -> Unit = {},
    onAdClick: (String) -> Unit = {},
    onAddressLabelClick: () -> Unit = {},
    onProductClick: (productId: String, shopId: String?, shopAvailable: Boolean) -> Unit = { _, _, _ -> },
    onCartClick: () -> Unit = {},
    onTrackOrderClick: (String) -> Unit = {},
    onActiveOrdersClick: () -> Unit = {},
    onBestSellersClick: () -> Unit = {},
    onFeaturedPlacesClick: () -> Unit = {},
    onOrderHistoryClick: () -> Unit = {},
    viewModel: MainViewModel = hiltViewModel()
) {
    var currentTab by remember { mutableStateOf(MainTab.Home) }
    val serviceNotice by viewModel.serviceNotice.collectAsState()

    LifecycleResumeEffect(Unit) {
        viewModel.checkServiceNotice()
        viewModel.refreshFavorites()
        onPauseOrDispose { }
    }

    serviceNotice?.let { notice ->
        ServiceNoticeDialog(notice = notice, onDismiss = viewModel::dismissServiceNotice)
    }

    Surface(
        color = DobbyColors.CardSurface,
        modifier = Modifier
            .fillMaxSize()
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
            ) {
                when (currentTab) {
                    MainTab.Home -> HomeTabScreen(
                        onPlaceClick = onPlaceClick,
                        onAdClick = onAdClick,
                        onAddressLabelClick = onAddressLabelClick,
                        onProductClick = onProductClick,
                        onCartClick = onCartClick,
                        onTrackOrderClick = onTrackOrderClick,
                        onActiveOrdersClick = onActiveOrdersClick,
                        onBestSellersClick = onBestSellersClick,
                        onFeaturedPlacesClick = onFeaturedPlacesClick,
                        onPromotionsTabClick = { currentTab = MainTab.Promotions },
                    )
                    MainTab.Promotions -> PromotionsTabScreen(
                        onProductClick = onProductClick
                    )
                    MainTab.Favorites -> {
                        LaunchedEffect(Unit) { viewModel.refreshFavorites() }
                        FavoritesTabScreen(
                            onProductClick = onProductClick
                        )
                    }
                    MainTab.Profile -> ProfileTabScreen(
                        onLogout = { viewModel.logout(onLogout) },
                        onRequireLogin = onRequireLogin,
                        onOrdersClick = onOrderHistoryClick,
                        onGoHome = { currentTab = MainTab.Home },
                    )
                }
            }
            FloatingBottomNavBar(
                currentTab = currentTab,
                onTabSelected = { currentTab = it },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
            )
        }
    }

}
