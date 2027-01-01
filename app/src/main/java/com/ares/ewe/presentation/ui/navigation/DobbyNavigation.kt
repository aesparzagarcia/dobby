package com.ares.ewe.presentation.ui.navigation

import android.net.Uri
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.navigation.NavController
import androidx.navigation.NavType
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import androidx.compose.runtime.snapshotFlow
import com.ares.ewe.core.crash.TrackNavDestination
import com.ares.ewe.di.OrderRepositoryEntryPoint
import com.ares.ewe.di.SessionEventBusEntryPoint
import com.ares.ewe.di.CartRepositoryEntryPoint
import com.ares.ewe.di.PendingCartAddGateEntryPoint
import com.ares.ewe.domain.cart.CartShopSwitchPolicy
import com.ares.ewe.domain.model.FeaturedPlace
import com.ares.ewe.push.OrderPushNavigation
import dagger.hilt.android.EntryPointAccessors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.runtime.rememberCoroutineScope
import com.ares.ewe.presentation.ui.auth.register.AddUserInfoScreen
import com.ares.ewe.presentation.ui.auth.otp.OtpScreen
import com.ares.ewe.presentation.ui.auth.phone.PhoneScreen
import com.ares.ewe.presentation.ui.main.HomeScreen
import com.ares.ewe.presentation.ui.main.home.ActiveOrdersScreen
import com.ares.ewe.presentation.ui.main.home.AdDetailScreen
import com.ares.ewe.presentation.ui.main.home.AddressScreen
import com.ares.ewe.presentation.ui.main.home.CartScreen
import com.ares.ewe.presentation.ui.main.home.MapLocationScreen
import com.ares.ewe.presentation.ui.main.home.OrderTrackingScreen
import com.ares.ewe.presentation.ui.main.profile.JoinTeamOption
import com.ares.ewe.presentation.ui.main.profile.JoinTeamScreen
import com.ares.ewe.presentation.ui.main.profile.OrderHistoryScreen
import com.ares.ewe.presentation.ui.main.home.ProductScreen
import com.ares.ewe.presentation.ui.main.home.ServiceDetailScreen
import com.ares.ewe.presentation.ui.main.home.BestSellersScreen
import com.ares.ewe.presentation.ui.main.home.FeaturedPlacesScreen
import com.ares.ewe.presentation.ui.main.home.ShopDetailScreen
import com.ares.ewe.presentation.ui.components.AddressRequiredForCartDialog
import com.ares.ewe.presentation.ui.components.ShopSwitchConfirmDialog
import com.ares.ewe.presentation.ui.splash.SplashScreen
import com.ares.ewe.presentation.viewmodel.main.home.HomeTabViewModel

@Composable
fun DobbyNavigation(
    pendingOrderTrackingId: String? = null,
    onPendingOrderTrackingNavigated: () -> Unit = {},
    pendingProductId: String? = null,
    pendingProductShopId: String? = null,
    pendingProductNonce: Int = 0,
    onPendingProductNavigated: () -> Unit = {},
    pendingShopId: String? = null,
    pendingShopName: String? = null,
    pendingShopNonce: Int = 0,
    onPendingShopNavigated: () -> Unit = {},
) {
    val navController = rememberNavController()
    TrackNavDestination(navController)
    val context = LocalContext.current
    val cartRepository = remember(context) {
        EntryPointAccessors.fromApplication(
            context.applicationContext,
            CartRepositoryEntryPoint::class.java,
        ).cartRepository()
    }
    val cartItems by cartRepository.items.collectAsState(initial = emptyList())
    var pendingShopPlace by remember { mutableStateOf<FeaturedPlace?>(null) }
    var pendingProductNav by remember { mutableStateOf<PendingProductNav?>(null) }
    var showAddressRequiredForCartDialog by remember { mutableStateOf(false) }
    val pendingCartAddGate = remember(context) {
        EntryPointAccessors.fromApplication(
            context.applicationContext,
            PendingCartAddGateEntryPoint::class.java,
        ).pendingCartAddGate()
    }
    val coroutineScope = rememberCoroutineScope()

    fun resumePendingCartAfterAddress(homeTabViewModel: HomeTabViewModel) {
        homeTabViewModel.loadAddresses()
        if (pendingCartAddGate.hasPending()) {
            navController.popBackStack(DobbyScreens.DeliveryAddress, inclusive = true)
            coroutineScope.launch {
                pendingCartAddGate.resumePendingIfReady()
            }
        } else {
            navController.popBackStack(DobbyScreens.Home, false)
        }
    }

    fun openDeliveryAddressForPendingCart() {
        val route = navController.currentDestination?.route
        if (route != DobbyScreens.DeliveryAddress &&
            route != DobbyScreens.CurrentLocationMap &&
            route?.startsWith("current_location_map") != true
        ) {
            navController.navigate(DobbyScreens.DeliveryAddress)
        }
    }

    LaunchedEffect(pendingCartAddGate) {
        pendingCartAddGate.requireAddress.collect {
            showAddressRequiredForCartDialog = true
        }
    }

    if (showAddressRequiredForCartDialog) {
        AddressRequiredForCartDialog(
            onConfirm = {
                showAddressRequiredForCartDialog = false
                openDeliveryAddressForPendingCart()
            },
            onDismiss = {
                showAddressRequiredForCartDialog = false
                pendingCartAddGate.clearPending()
            },
        )
    }

    fun navigateToShop(place: FeaturedPlace) {
        navController.navigate(
            DobbyScreens.shopDetail(place.id, place.name, place.latitude, place.longitude),
        )
    }

    fun navigateToProduct(
        productId: String,
        pickupLat: Double?,
        pickupLng: Double?,
        shopId: String?,
        shopAvailable: Boolean = true,
    ) {
        navController.navigate(
            DobbyScreens.productDetail(productId, pickupLat, pickupLng, shopId, shopAvailable),
        )
    }

    fun handlePlaceClick(place: FeaturedPlace) {
        if (place.isService) {
            navController.navigate(DobbyScreens.serviceDetail(place.id))
            return
        }
        if (CartShopSwitchPolicy.needsConfirmation(cartItems, place.id)) {
            pendingShopPlace = place
        } else {
            navigateToShop(place)
        }
    }

    fun handleProductClick(
        productId: String,
        pickupLat: Double?,
        pickupLng: Double?,
        shopId: String?,
        shopAvailable: Boolean = true,
    ) {
        if (CartShopSwitchPolicy.needsConfirmationIfShopKnown(cartItems, shopId)) {
            pendingProductNav = PendingProductNav(productId, pickupLat, pickupLng, shopId, shopAvailable)
        } else {
            navigateToProduct(productId, pickupLat, pickupLng, shopId, shopAvailable)
        }
    }

    if (pendingShopPlace != null || pendingProductNav != null) {
        ShopSwitchConfirmDialog(
            onConfirm = {
                cartRepository.clear()
                pendingShopPlace?.let { navigateToShop(it) }
                pendingProductNav?.let {
                    navigateToProduct(it.productId, it.pickupLat, it.pickupLng, it.shopId, it.shopAvailable)
                }
                pendingShopPlace = null
                pendingProductNav = null
            },
            onDismiss = {
                pendingShopPlace = null
                pendingProductNav = null
            },
        )
    }

    val sessionEventBus = remember(context) {
        EntryPointAccessors.fromApplication(
            context.applicationContext,
            SessionEventBusEntryPoint::class.java
        ).sessionEventBus()
    }
    val sessionReplaced by sessionEventBus.sessionReplaced.collectAsState()
    if (sessionReplaced) {
        SessionReplacedDialog(onAcknowledge = sessionEventBus::acknowledgeSessionReplaced)
    }
    val sessionExpiredNotice by sessionEventBus.sessionExpiredNotice.collectAsState()
    val visibleEntry by navController.currentBackStackEntryAsState()
    if (sessionExpiredNotice && !sessionReplaced &&
        visibleEntry?.destination?.route == DobbyScreens.Home
    ) {
        SessionExpiredDialog(
            onLogin = {
                sessionEventBus.acknowledgeSessionExpired()
                navController.navigate(DobbyScreens.Phone) { launchSingleTop = true }
            },
            onDismiss = sessionEventBus::acknowledgeSessionExpired,
        )
    }
    LaunchedEffect(sessionEventBus) {
        sessionEventBus.sessionExpired.collect {
            // Lo que la cuenta anterior dejó a medias no debe agregarse al carrito de la siguiente.
            pendingCartAddGate.clearPending()
            showAddressRequiredForCartDialog = false
            // El splash abre Inicio por su cuenta; navegar aquí también lo abriría dos veces.
            if (navController.currentDestination?.route == DobbyScreens.Splash) return@collect
            navController.navigate(DobbyScreens.Home) {
                popUpTo(navController.graph.id) { inclusive = true }
                launchSingleTop = true
            }
        }
    }

    LaunchedEffect(pendingOrderTrackingId) {
        val orderId = pendingOrderTrackingId ?: return@LaunchedEffect
        snapshotFlow { navController.currentBackStackEntry?.destination?.route }
            .filter { route ->
                route != null &&
                    route != DobbyScreens.Splash &&
                    route != DobbyScreens.Phone &&
                    !route.startsWith("otp")
            }
            .first()
        val orderRepository = EntryPointAccessors.fromApplication(
            context.applicationContext,
            OrderRepositoryEntryPoint::class.java,
        ).orderRepository()
        val openTracking = withContext(Dispatchers.IO) {
            orderRepository.getOrderTracking(orderId).getOrNull()?.let { tracking ->
                tracking != null && OrderPushNavigation.canOpenTracking(tracking.status)
            } == true
        }
        if (openTracking) {
            navController.navigate(DobbyScreens.orderTracking(orderId)) {
                launchSingleTop = true
            }
        } else {
            navController.popBackStack(DobbyScreens.Home, false)
        }
        onPendingOrderTrackingNavigated()
    }

    LaunchedEffect(pendingProductNonce) {
        if (pendingProductNonce == 0) return@LaunchedEffect
        val productId = pendingProductId?.trim()?.takeIf { it.isNotEmpty() } ?: return@LaunchedEffect
        val shopId = pendingProductShopId?.trim()?.takeIf { it.isNotEmpty() }
        repeat(40) {
            navController.awaitResumedMainRoute()
            val items = cartRepository.items.first()
            if (CartShopSwitchPolicy.needsConfirmationIfShopKnown(items, shopId)) {
                pendingProductNav = PendingProductNav(productId, null, null, shopId, true)
                onPendingProductNavigated()
                return@LaunchedEffect
            }
            if (navController.showsId(productId)) {
                onPendingProductNavigated()
                return@LaunchedEffect
            }
            navController.navigate(
                DobbyScreens.productDetail(productId, null, null, shopId, true),
            ) { launchSingleTop = true }
            if (navController.showsId(productId)) {
                onPendingProductNavigated()
                return@LaunchedEffect
            }
            delay(100)
        }
    }

    LaunchedEffect(pendingShopNonce) {
        if (pendingShopNonce == 0) return@LaunchedEffect
        val shopId = pendingShopId?.trim()?.takeIf { it.isNotEmpty() } ?: return@LaunchedEffect
        val name = pendingShopName?.trim()?.takeIf { it.isNotEmpty() } ?: "Restaurante"
        val place = FeaturedPlace(
            id = shopId,
            name = name,
            imageUrl = null,
            typeLabel = "Restaurante",
            shopType = "RESTAURANT",
        )
        repeat(40) {
            navController.awaitResumedMainRoute()
            val items = cartRepository.items.first()
            if (CartShopSwitchPolicy.needsConfirmation(items, shopId)) {
                pendingShopPlace = place
                onPendingShopNavigated()
                return@LaunchedEffect
            }
            if (navController.showsId(shopId)) {
                onPendingShopNavigated()
                return@LaunchedEffect
            }
            navController.navigate(
                DobbyScreens.shopDetail(place.id, place.name, place.latitude, place.longitude),
            ) { launchSingleTop = true }
            if (navController.showsId(shopId)) {
                onPendingShopNavigated()
                return@LaunchedEffect
            }
            delay(100)
        }
    }

    NavHost(
        modifier = Modifier.fillMaxSize(),
        navController = navController,
        startDestination = DobbyScreens.Splash,
    ) {
        composable(DobbyScreens.Splash) {
            SplashScreen(
                onOpenAuth = {
                    navController.navigate(DobbyScreens.Phone) {
                        popUpTo(DobbyScreens.Splash) { inclusive = true }
                    }
                },
                onOpenHome = {
                    navController.navigate(DobbyScreens.Home) {
                        popUpTo(DobbyScreens.Splash) { inclusive = true }
                    }
                },
            )
        }
        composable(DobbyScreens.Phone) {
            PhoneScreen(
                onCodeSent = { phone, userExists ->
                    navController.navigate(DobbyScreens.otp(phone, userExists))
                },
                onBack = {
                    if (!navController.popBackStack()) {
                        navController.navigate(DobbyScreens.Home) {
                            popUpTo(navController.graph.id) { inclusive = true }
                            launchSingleTop = true
                        }
                    }
                },
            )
        }
        composable(
            route = DobbyScreens.Otp,
            arguments = listOf(
                navArgument("phone") { type = NavType.StringType },
                navArgument("userExists") { type = NavType.BoolType }
            )
        ) {
            OtpScreen(
                onLoggedIn = {
                    navController.navigate(DobbyScreens.Home) {
                        popUpTo(DobbyScreens.Home) { inclusive = true }
                        launchSingleTop = true
                    }
                },
                onRequiresRegistration = { phone ->
                    navController.navigate(DobbyScreens.addUserInfo(phone)) {
                        popUpTo(DobbyScreens.Phone) { inclusive = true }
                    }
                }
            )
        }
        composable(
            route = DobbyScreens.AddUserInfo,
            arguments = listOf(navArgument("phone") { type = NavType.StringType })
        ) {
            AddUserInfoScreen(
                onComplete = {
                    navController.navigate(DobbyScreens.Home) {
                        popUpTo(DobbyScreens.Home) { inclusive = true }
                        launchSingleTop = true
                    }
                },
                onBack = {
                    navController.navigate(DobbyScreens.Phone) {
                        popUpTo(DobbyScreens.AddUserInfo) { inclusive = true }
                        launchSingleTop = true
                    }
                },
            )
        }
        composable(DobbyScreens.Home) {
            HomeScreen(
                onLogout = {
                    navController.navigate(DobbyScreens.Home) {
                        popUpTo(DobbyScreens.Home) { inclusive = true }
                        launchSingleTop = true
                    }
                },
                onRequireLogin = {
                    navController.navigate(DobbyScreens.Phone)
                },
                onPlaceClick = ::handlePlaceClick,
                onAdClick = { adId ->
                    navController.navigate(DobbyScreens.adDetail(adId))
                },
                onAddressLabelClick = {
                    navController.navigate(DobbyScreens.DeliveryAddress)
                },
                onProductClick = { productId, shopId, shopAvailable ->
                    handleProductClick(productId, null, null, shopId, shopAvailable)
                },
                onCartClick = { navController.navigate(DobbyScreens.Cart) },
                onTrackOrderClick = { orderId ->
                    navController.navigate(DobbyScreens.orderTracking(orderId))
                },
                onActiveOrdersClick = {
                    navController.navigate(DobbyScreens.ActiveOrders)
                },
                onOrderHistoryClick = {
                    navController.navigate(DobbyScreens.OrderHistory)
                },
                onJoinTeamClick = { option ->
                    navController.navigate(DobbyScreens.joinTeam(option.path)) { launchSingleTop = true }
                },
                onBestSellersClick = {
                    navController.navigate(DobbyScreens.BestSellers)
                },
                onFeaturedPlacesClick = {
                    navController.navigate(DobbyScreens.FeaturedPlaces)
                },
            )
        }
        composable(DobbyScreens.FeaturedPlaces) {
            FeaturedPlacesScreen(
                onBack = { navController.popBackStack() },
                onPlaceClick = ::handlePlaceClick,
            )
        }
        composable(DobbyScreens.BestSellers) {
            BestSellersScreen(
                onBack = { navController.popBackStack() },
                onProductClick = { productId, pickupLat, pickupLng, shopId, shopAvailable ->
                    handleProductClick(productId, pickupLat, pickupLng, shopId, shopAvailable)
                },
                onCartClick = { navController.navigate(DobbyScreens.Cart) },
            )
        }
        composable(DobbyScreens.OrderHistory) {
            OrderHistoryScreen(
                onBack = { navController.popBackStack() },
                onOrderClick = { orderId ->
                    navController.navigate(DobbyScreens.orderTracking(orderId, returnToHistory = true))
                },
            )
        }
        composable(
            route = DobbyScreens.JoinTeam,
            arguments = listOf(navArgument("option") { type = NavType.StringType }),
        ) { entry ->
            JoinTeamScreen(
                option = JoinTeamOption.fromPath(entry.arguments?.getString("option"))
                    ?: JoinTeamOption.Restaurant,
                onBack = { navController.popBackStack() },
            )
        }
        composable(DobbyScreens.ActiveOrders) {
            val homeTabViewModel: HomeTabViewModel = hiltViewModel(
                navController.getBackStackEntry(DobbyScreens.Home),
            )
            val homeState by homeTabViewModel.uiState.collectAsState()
            ActiveOrdersScreen(
                activeOrders = homeState.activeOrders,
                onBack = { navController.popBackStack() },
                onTrackOrderClick = { orderId ->
                    navController.navigate(DobbyScreens.orderTracking(orderId))
                },
            )
        }
        composable(DobbyScreens.DeliveryAddress) {
            val homeTabViewModel: HomeTabViewModel = hiltViewModel(
                navController.getBackStackEntry(DobbyScreens.Home),
            )
            AddressScreen(
                onBack = {
                    homeTabViewModel.loadAddresses()
                    coroutineScope.launch {
                        if (pendingCartAddGate.hasPending() &&
                            pendingCartAddGate.hasValidDeliveryAddress()
                        ) {
                            navController.popBackStack()
                            pendingCartAddGate.resumePendingIfReady()
                        } else {
                            pendingCartAddGate.clearPending()
                            navController.popBackStack()
                        }
                    }
                },
                onCurrentLocationClick = { navController.navigate(DobbyScreens.CurrentLocationMap) },
                onNavigateToMapWithLocation = { lat, lng, address ->
                    navController.navigate(DobbyScreens.currentLocationMapWithLocation(lat, lng, address))
                },
                onRequireLogin = {
                    pendingCartAddGate.clearPending()
                    navController.popBackStack()
                    navController.navigate(DobbyScreens.Phone)
                },
            )
        }
        composable(DobbyScreens.CurrentLocationMap) {
            val homeTabViewModel: HomeTabViewModel = hiltViewModel(
                navController.getBackStackEntry(DobbyScreens.Home),
            )
            MapLocationScreen(
                onBack = { navController.popBackStack() },
                onSaveSuccess = {
                    resumePendingCartAfterAddress(homeTabViewModel)
                }
            )
        }
        composable(
            route = DobbyScreens.CurrentLocationMapWithLocation,
            arguments = listOf(
                navArgument("lat") { type = NavType.StringType },
                navArgument("lng") { type = NavType.StringType },
                navArgument("address") { type = NavType.StringType; defaultValue = "" }
            )
        ) {
            val homeTabViewModel: HomeTabViewModel = hiltViewModel(
                navController.getBackStackEntry(DobbyScreens.Home),
            )
            MapLocationScreen(
                onBack = { navController.popBackStack() },
                onSaveSuccess = {
                    resumePendingCartAfterAddress(homeTabViewModel)
                }
            )
        }
        composable(
            route = DobbyScreens.AdDetail,
            arguments = listOf(navArgument("id") { type = NavType.StringType })
        ) {
            AdDetailScreen(
                onBack = { navController.popBackStack() },
                onOpenShop = { shopId, shopName ->
                    handlePlaceClick(
                        FeaturedPlace(
                            id = shopId,
                            name = shopName.ifBlank { "Tienda" },
                            imageUrl = null,
                            typeLabel = "Tienda",
                        ),
                    )
                },
                onCartClick = { navController.navigate(DobbyScreens.Cart) }
            )
        }
        composable(
            route = DobbyScreens.ShopDetail,
            arguments = listOf(
                navArgument("id") { type = NavType.StringType },
                navArgument("name") { type = NavType.StringType },
                navArgument("pickupLat") { type = NavType.StringType; defaultValue = "none" },
                navArgument("pickupLng") { type = NavType.StringType; defaultValue = "none" },
            )
        ) {
            ShopDetailScreen(
                onBack = { navController.popBackStack() },
                onProductClick = { productId, pickupLat, pickupLng, shopId, shopAvailable ->
                    handleProductClick(productId, pickupLat, pickupLng, shopId, shopAvailable)
                },
                onCartClick = { navController.navigate(DobbyScreens.Cart) }
            )
        }
        composable(
            route = DobbyScreens.ProductDetail,
            arguments = listOf(
                navArgument("id") { type = NavType.StringType },
                navArgument("pickupLat") { type = NavType.StringType; defaultValue = "none" },
                navArgument("pickupLng") { type = NavType.StringType; defaultValue = "none" },
                navArgument("shopId") { type = NavType.StringType; defaultValue = "none" },
                navArgument("shopAvailable") { type = NavType.BoolType; defaultValue = true },
            )
        ) { backStackEntry ->
            ProductScreen(
                onBack = { navController.popBackStack() },
                onAddToCartClick = { navController.navigate(DobbyScreens.Cart) },
                onCartClick = { navController.navigate(DobbyScreens.Cart) },
                onShopClick = { shopId, shopName ->
                    val popped = navController.popBackStack(DobbyScreens.ShopDetail, inclusive = false)
                    if (!popped) {
                        val pickupLat = backStackEntry.arguments?.getString("pickupLat")
                            ?.takeIf { value -> value != "none" }
                            ?.toDoubleOrNull()
                        val pickupLng = backStackEntry.arguments?.getString("pickupLng")
                            ?.takeIf { value -> value != "none" }
                            ?.toDoubleOrNull()
                        navController.navigate(
                            DobbyScreens.shopDetail(shopId, shopName, pickupLat, pickupLng),
                        )
                    }
                },
            )
        }
        composable(DobbyScreens.Cart) {
            val homeTabViewModel: HomeTabViewModel = hiltViewModel(
                navController.getBackStackEntry(DobbyScreens.Home)
            )
            CartScreen(
                onBack = { navController.popBackStack() },
                onCheckoutComplete = {
                    homeTabViewModel.refreshActiveOrderAfterCheckout()
                    val wentHome = navController.popBackStack(DobbyScreens.Home, inclusive = false)
                    if (!wentHome) {
                        navController.popBackStack()
                    }
                },
                onRequireLogin = {
                    navController.navigate(DobbyScreens.Phone)
                },
            )
        }
        composable(
            route = DobbyScreens.ServiceDetail,
            arguments = listOf(navArgument("id") { type = NavType.StringType })
        ) {
            ServiceDetailScreen(
                onBack = { navController.popBackStack() },
                onCartClick = { navController.navigate(DobbyScreens.Cart) }
            )
        }
        composable(
            route = DobbyScreens.OrderTracking,
            arguments = listOf(
                navArgument("orderId") { type = NavType.StringType },
                navArgument("returnToHistory") {
                    type = NavType.BoolType
                    defaultValue = false
                },
            ),
        ) {
            val returnToHistory = it.arguments?.getBoolean("returnToHistory") == true
            val homeTabViewModel: HomeTabViewModel = hiltViewModel(
                navController.getBackStackEntry(DobbyScreens.Home),
            )
            OrderTrackingScreen(
                onBack = { navController.popBackStack() },
                onFinish = {
                    if (returnToHistory) {
                        navController.popBackStack()
                    } else {
                        navController.popBackStack(DobbyScreens.Home, inclusive = false)
                        homeTabViewModel.loadActiveOrder()
                    }
                },
            )
        }
    }
}

private data class PendingProductNav(
    val productId: String,
    val pickupLat: Double?,
    val pickupLng: Double?,
    val shopId: String?,
    val shopAvailable: Boolean,
)

/**
 * Splash replaces the back stack a moment after launch. Navigating before the visible
 * screen is resumed is ignored, which left notification taps on Home.
 */
private fun NavController.showsId(id: String): Boolean {
    val raw = currentBackStackEntry?.arguments?.getString("id") ?: return false
    return Uri.decode(raw).trim() == id.trim()
}

private suspend fun NavController.awaitResumedMainRoute() {
    var startedWaits = 0
    while (true) {
        val entry = currentBackStackEntry
        val route = entry?.destination?.route
        val ready = !route.isNullOrEmpty() &&
            route != DobbyScreens.Splash &&
            route != DobbyScreens.Phone &&
            !route.startsWith("otp")
        val state = entry?.lifecycle?.currentState
        if (entry != null && ready && state != null && state.isAtLeast(Lifecycle.State.RESUMED)) {
            return
        }
        if (entry != null && ready && state != null && state.isAtLeast(Lifecycle.State.STARTED)) {
            startedWaits += 1
            if (startedWaits >= 10) return
        } else {
            startedWaits = 0
        }
        delay(50)
    }
}
