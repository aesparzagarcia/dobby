package com.ares.ewe.presentation.ui.main

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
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
import androidx.compose.ui.layout.layout
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.ares.ewe.core.theme.DobbyColors
import com.ares.ewe.domain.model.FeaturedPlace
import com.ares.ewe.presentation.components.FloatingBottomNavBar
import com.ares.ewe.presentation.components.MainTab
import com.ares.ewe.presentation.components.photoGlassSource
import com.ares.ewe.presentation.components.rememberPhotoGlassState
import com.ares.ewe.presentation.ui.components.ServiceNoticeDialog
import com.ares.ewe.presentation.ui.components.UpdateReadyDialog
import com.ares.ewe.presentation.ui.main.favorites.FavoritesTabScreen
import com.ares.ewe.presentation.ui.main.home.HomeTabScreen
import com.ares.ewe.presentation.ui.main.profile.JoinTeamOption
import com.ares.ewe.presentation.ui.main.profile.ProfileTabScreen
import com.ares.ewe.presentation.ui.main.promotions.PromotionsTabScreen
import com.ares.ewe.presentation.viewmodel.main.MainViewModel
import com.google.android.play.core.appupdate.AppUpdateOptions
import com.google.android.play.core.install.model.AppUpdateType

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
    onJoinTeamClick: (JoinTeamOption) -> Unit = {},
    viewModel: MainViewModel = hiltViewModel()
) {
    var currentTab by remember { mutableStateOf(MainTab.Home) }
    val barGlass = rememberPhotoGlassState()
    val serviceNotice by viewModel.serviceNotice.collectAsState()
    val updateToOffer by viewModel.updateToOffer.collectAsState()
    val updateReady by viewModel.updateReadyToInstall.collectAsState()
    val updateLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult(),
    ) { }

    LifecycleResumeEffect(Unit) {
        viewModel.checkNotices()
        viewModel.refreshFavorites()
        onPauseOrDispose { }
    }

    serviceNotice?.let { notice ->
        ServiceNoticeDialog(notice = notice, onDismiss = viewModel::dismissServiceNotice)
    }

    // Google Play muestra su propio aviso y descarga la versión nueva mientras el cliente sigue en la app.
    LaunchedEffect(updateToOffer) {
        val info = updateToOffer ?: return@LaunchedEffect
        viewModel.onUpdateOffered()
        viewModel.updateManager.startUpdateFlowForResult(
            info,
            updateLauncher,
            AppUpdateOptions.newBuilder(AppUpdateType.FLEXIBLE).build(),
        )
    }

    if (updateReady && serviceNotice == null) {
        UpdateReadyDialog(
            onInstall = viewModel::installUpdate,
            onDismiss = viewModel::postponeUpdate,
        )
    }

    Surface(
        color = DobbyColors.CardSurface,
        modifier = Modifier
            .fillMaxSize()
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .photoGlassSource(barGlass)
                    // Fondo opaco dentro de lo capturado: sin él, el texto nítido se vería tras el vidrio.
                    .background(DobbyColors.CardSurface)
                    .statusBarsPadding()
            ) {
                // Inicio queda armado al cambiar de pestaña: reconstruirlo congelaba la animación de la barra.
                HomeTabScreen(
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
                    modifier = Modifier.placedWhen(currentTab == MainTab.Home),
                    isActive = currentTab == MainTab.Home,
                )
                when (currentTab) {
                    MainTab.Home -> Unit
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
                        onJoinTeamClick = onJoinTeamClick,
                        onGoHome = { currentTab = MainTab.Home },
                    )
                }
            }
            FloatingBottomNavBar(
                currentTab = currentTab,
                onTabSelected = { currentTab = it },
                glass = barGlass,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
            )
        }
    }

}

/** Mide siempre el contenido, pero sin colocarlo no se dibuja ni recibe toques. */
private fun Modifier.placedWhen(visible: Boolean): Modifier = layout { measurable, constraints ->
    val placeable = measurable.measure(constraints)
    layout(placeable.width, placeable.height) {
        if (visible) placeable.place(0, 0)
    }
}
