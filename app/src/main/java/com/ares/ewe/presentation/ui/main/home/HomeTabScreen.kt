package com.ares.ewe.presentation.ui.main.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.ares.ewe.presentation.components.LoadingAsyncImage
import com.ares.ewe.domain.model.Ad
import com.ares.ewe.domain.model.AdCarouselSlide
import com.ares.ewe.domain.model.buildWeightedAdCarouselSlides
import com.ares.ewe.core.theme.DobbyColors
import com.ares.ewe.core.theme.DobbyPureScale
import com.ares.ewe.domain.model.FeaturedPlace
import com.ares.ewe.presentation.components.DeliveryAddressCallout
import com.ares.ewe.presentation.components.MainTabContentBottomInset
import com.ares.ewe.presentation.components.ClearFocusOnDrag
import com.ares.ewe.presentation.components.TopEdgeFade
import com.ares.ewe.presentation.components.collapsingHeader
import com.ares.ewe.presentation.components.collapsingHeaderItem
import com.ares.ewe.presentation.components.rememberCollapsingHeaderState
import com.ares.ewe.presentation.viewmodel.main.home.HomeTabViewModel
import kotlinx.coroutines.delay

private val HomeScreenBackground = DobbyPureScale.Pure
private const val DESTACADOS_PREVIEW_LIMIT = 4
private const val BEST_SELLERS_PREVIEW_LIMIT = 4

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeTabScreen(
    onPlaceClick: (FeaturedPlace) -> Unit = {},
    onAdClick: (String) -> Unit = {},
    onAddressLabelClick: () -> Unit = {},
    onProductClick: (productId: String, shopId: String?, shopAvailable: Boolean) -> Unit = { _, _, _ -> },
    onCartClick: () -> Unit = {},
    onTrackOrderClick: (String) -> Unit = {},
    onActiveOrdersClick: () -> Unit = {},
    onBestSellersClick: () -> Unit = {},
    onFeaturedPlacesClick: () -> Unit = {},
    onPromotionsTabClick: () -> Unit = {},
    modifier: Modifier = Modifier,
    /** `false` while another tab is on screen: Home stays composed but hidden and idle. */
    isActive: Boolean = true,
    viewModel: HomeTabViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val cartItemCount by viewModel.cartItemCount.collectAsState(0)
    val lifecycleOwner = LocalLifecycleOwner.current
    var wasStopped by remember { mutableStateOf(false) }
    val currentIsActive by rememberUpdatedState(isActive)
    val focusManager = LocalFocusManager.current
    LaunchedEffect(isActive, viewModel) {
        if (!isActive) {
            focusManager.clearFocus()
            return@LaunchedEffect
        }
        // Re-entering Home tab (still resumed): one silent refresh if we already have data.
        val hasCatalog =
            viewModel.uiState.value.featuredPlaces.isNotEmpty() ||
                viewModel.uiState.value.bestSellerProducts.isNotEmpty()
        if (
            lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED) &&
            hasCatalog
        ) {
            viewModel.refreshOnForeground()
        }
    }
    DisposableEffect(lifecycleOwner, viewModel) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_STOP -> wasStopped = true
                Lifecycle.Event.ON_RESUME -> {
                    if (wasStopped) {
                        wasStopped = false
                        if (currentIsActive) viewModel.refreshOnForeground()
                    }
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val screenWidthDp = LocalConfiguration.current.screenWidthDp
    var quickCategory by remember { mutableStateOf(HomeQuickCategory.All) }

    LaunchedEffect(uiState.addressFetchCompleted) {
        if (!uiState.addressFetchCompleted) {
            viewModel.loadAddresses()
        }
    }

    val query = uiState.searchQuery.trim()
    val categoryPlaces = filterPlacesByCategory(uiState.featuredPlaces, quickCategory)
    val filteredPlaces = categoryPlaces.filter {
        query.isBlank() || it.name.contains(query, ignoreCase = true)
    }
    val categoryProducts = filterProductsByCategory(
        uiState.bestSellerProducts,
        uiState.featuredPlaces,
        quickCategory,
    )
    val filteredProducts = categoryProducts.filter {
        query.isBlank() || it.name.contains(query, ignoreCase = true)
    }
    // Card restaurante/tienda: 20% más compacto que el tamaño base
    val featuredCardWidthPx = (screenWidthDp * 0.56f * 0.8f).toInt().coerceIn(160, 198)
    val featuredCardWidth = featuredCardWidthPx.dp
    val destacadosPreview = filteredPlaces.take(DESTACADOS_PREVIEW_LIMIT)
    val bestSellersPreview = filteredProducts.take(BEST_SELLERS_PREVIEW_LIMIT)
    // Ancho del producto: 10% menos que restaurante + 15% más compacto
    val productCardWidth = (featuredCardWidthPx * 0.9f * 0.85f).toInt().dp

    val catalogEmpty =
        uiState.featuredPlaces.isEmpty() && uiState.bestSellerProducts.isEmpty()
    Column(modifier = modifier.fillMaxSize().background(HomeScreenBackground)) {
        when {
            uiState.errorMessage != null && catalogEmpty -> {
                val (title, body) = splitHomeErrorMessage(uiState.errorMessage!!)
                HomeConnectionErrorState(
                    onRetry = { viewModel.loadHome() },
                    title = title,
                    message = body,
                )
            }
            uiState.isLoading && catalogEmpty -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }
            else -> {
                val scrollState = rememberScrollState()
                val headerState = rememberCollapsingHeaderState(scrollState)
                // «Ver todo» cambia la categoría con los filtros ocultos: se muestran para que se note.
                LaunchedEffect(quickCategory) { headerState.expand() }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(HomeScreenBackground),
                ) {
                    uiState.warningMessage?.let { msg ->
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = DobbyColors.Warning.copy(alpha = 0.15f),
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                        ) {
                            Row(
                                Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = msg,
                                    color = DobbyColors.Dark,
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.weight(1f),
                                )
                                TextButton(onClick = { viewModel.clearWarningMessage() }) {
                                    Text("Cerrar")
                                }
                            }
                        }
                    }
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Column {
                            HomeAddressHeader(
                                addressLabel = uiState.addressLabel,
                                address = uiState.address,
                                onAddressClick = onAddressLabelClick,
                                addressCallout = {
                                    if (uiState.addressFetchCompleted &&
                                        uiState.needsDeliveryAddressCallout &&
                                        uiState.warningMessage == null
                                    ) {
                                        DeliveryAddressCallout(
                                            title = "Añade tu dirección de entrega",
                                            subtitle = "Toca aquí para agregar una dirección y descubrir qué restaurantes pueden entregarte",
                                            onClick = onAddressLabelClick,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 13.dp)
                                                .padding(top = 0.dp, bottom = 4.dp),
                                        )
                                    }
                                },
                            )
                            Column(modifier = Modifier.collapsingHeader(headerState)) {
                                HomeSearchBar(
                                    searchQuery = uiState.searchQuery,
                                    onSearchQueryChange = { viewModel.onSearchQueryChange(it) },
                                    modifier = Modifier.collapsingHeaderItem(headerState, from = 0f, to = 0.55f),
                                )
                                HomeCategoryRow(
                                    selected = quickCategory,
                                    onCategorySelected = { cat ->
                                        quickCategory = cat
                                    },
                                    modifier = Modifier
                                        .collapsingHeaderItem(headerState, from = 0.35f, to = 0.95f)
                                        .padding(top = 4.dp, bottom = 8.dp),
                                )
                            }
                            // Fuera de la parte que se oculta: el progreso del pedido sigue a la vista al bajar.
                            if (uiState.activeOrders.isNotEmpty()) {
                                ActiveOrdersHomeSection(
                                    activeOrders = uiState.activeOrders,
                                    onTrackOrderClick = onTrackOrderClick,
                                    onMultipleOrdersClick = onActiveOrdersClick,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 8.dp),
                                )
                            }
                        }
                        CartIconBadge(
                            itemCount = cartItemCount,
                            onClick = onCartClick,
                            modifier = Modifier.align(Alignment.TopEnd),
                        )
                    }
                    PullToRefreshBox(
                        isRefreshing = uiState.isRefreshing,
                        onRefresh = { viewModel.refresh() },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .nestedScroll(headerState.nestedScrollConnection),
                    ) {
                        val restaurantsOnly = filteredPlaces.filter {
                            !it.isService && (it.shopType == "RESTAURANT" || it.shopType == null)
                        }
                        val servicesOnly = filteredPlaces.filter { it.isService }

                        ClearFocusOnDrag(scrollState.interactionSource)
                        // `Column` y no `LazyColumn`: son pocas secciones y cada una trae varias tarjetas.
                        // Crearlas de nuevo cada vez que entraban a la pantalla trababa el scroll.
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(HomeScreenBackground)
                                .verticalScroll(scrollState),
                        ) {
                            if (destacadosPreview.isNotEmpty()) {
                                key("featured") {
                                    HomeSectionHeader(
                                        title = "Destacados",
                                        onSeeAllClick = onFeaturedPlacesClick,
                                    )
                                    LazyRow(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(DobbyPureScale.Pure),
                                        contentPadding = PaddingValues(horizontal = 16.dp),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        items(destacadosPreview, key = { it.id }) { place ->
                                            HomeFeaturedPlaceCard(
                                                place = place,
                                                modifier = Modifier.width(featuredCardWidth),
                                                onClick = { onPlaceClick(place) },
                                            )
                                        }
                                        item(key = "featured_see_more") {
                                            HomeFeaturedSeeMoreCard(
                                                modifier = Modifier.width(featuredCardWidth),
                                                onClick = onFeaturedPlacesClick,
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(16.dp))
                                }
                            }
                            if (bestSellersPreview.isNotEmpty()) {
                                key("best_sellers") {
                                    HomeSectionHeader(
                                        title = "Más vendidos",
                                        onSeeAllClick = onBestSellersClick,
                                    )
                                    LazyRow(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(DobbyPureScale.Pure),
                                        contentPadding = PaddingValues(horizontal = 16.dp),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        items(bestSellersPreview, key = { it.id }) { product ->
                                            HomeProductCarouselCard(
                                                product = product,
                                                modifier = Modifier.width(productCardWidth),
                                                onClick = {
                                                    onProductClick(
                                                        product.id,
                                                        product.shopId,
                                                        isProductShopAvailableForOrders(
                                                            product.shopId,
                                                            uiState.featuredPlaces,
                                                        ),
                                                    )
                                                },
                                            )
                                        }
                                        item(key = "best_sellers_see_more") {
                                            HomeProductSeeMoreCard(
                                                modifier = Modifier.width(productCardWidth),
                                                onClick = onBestSellersClick,
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(16.dp))
                                }
                            }
                            if (query.isNotBlank() && filteredPlaces.isEmpty() && filteredProducts.isEmpty()) {
                                key("no_results") {
                                    Spacer(modifier = Modifier.height(24.dp))
                                    Text(
                                        text = "Sin resultados para «$query»",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 20.dp)
                                    )
                                    Spacer(modifier = Modifier.height(20.dp))
                                }
                            }
                            if (uiState.ads.isEmpty()) {
                                key("promo_banner") {
                                    HomePromoBanner(
                                        title = "Envío gratis en tu primer pedido",
                                        subtitle = "Pide ahora y recibe tu pedido sin costo de envío",
                                        modifier = Modifier.padding(vertical = 8.dp),
                                    )
                                    Spacer(modifier = Modifier.height(16.dp))
                                }
                            }
                            if (uiState.ads.isNotEmpty()) {
                                key("ads") {
                                    AdsCarousel(
                                        slides = remember(uiState.ads) { buildWeightedAdCarouselSlides(uiState.ads) },
                                        isActive = isActive,
                                        isPaused = { scrollState.isScrollInProgress },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(160.dp)
                                            .padding(vertical = 8.dp),
                                        onAdClick = { adId ->
                                            viewModel.recordAdClick(adId)
                                            onAdClick(adId)
                                        },
                                    )
                                    Spacer(modifier = Modifier.height(16.dp))
                                }
                            }
                            if (restaurantsOnly.isNotEmpty()) {
                                key("restaurants") {
                                    HomeSectionHeader(
                                        title = "Restaurantes populares",
                                        onSeeAllClick = {
                                            quickCategory = HomeQuickCategory.Restaurants
                                        },
                                    )
                                    LazyRow(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(DobbyPureScale.Pure),
                                        contentPadding = PaddingValues(horizontal = 16.dp),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        items(restaurantsOnly, key = { it.id }) { place ->
                                            HomeFeaturedPlaceCard(
                                                place = place,
                                                modifier = Modifier.width(featuredCardWidth),
                                                onClick = { onPlaceClick(place) },
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(16.dp))
                                }
                            }
                            if (servicesOnly.isNotEmpty()) {
                                key("services") {
                                    HomeSectionHeader(
                                        title = "Servicios destacados",
                                        onSeeAllClick = {
                                            quickCategory = HomeQuickCategory.Services
                                        },
                                    )
                                    LazyRow(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(DobbyPureScale.Pure),
                                        contentPadding = PaddingValues(horizontal = 16.dp),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        items(servicesOnly, key = { it.id }) { place ->
                                            HomeServicePlaceRow(
                                                place = place,
                                                onClick = { onPlaceClick(place) },
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(16.dp))
                                }
                            }
                            key("bottom_spacer") {
                                Spacer(
                                    modifier = Modifier.height(16.dp + MainTabContentBottomInset),
                                )
                            }
                        }
                        TopEdgeFade(scrollState = scrollState, color = HomeScreenBackground)
                    }
                }
            }
        }
    }
}

/** Approximate width / height of the ad card. Same value as iOS `adCardAspect`. */
private const val AdCardAspect = 2.6f

@Composable
private fun AdsCarousel(
    slides: List<AdCarouselSlide>,
    isActive: Boolean,
    /** El carrusel no avanza mientras el cliente desliza Inicio. */
    isPaused: () -> Boolean,
    modifier: Modifier = Modifier,
    onAdClick: (String) -> Unit
) {
    val listState = rememberLazyListState()
    var isOnScreen by remember { mutableStateOf(true) }
    val currentIsPaused by rememberUpdatedState(isPaused)
    LaunchedEffect(slides.size, isActive, isOnScreen) {
        if (!isActive || !isOnScreen || slides.size <= 1) return@LaunchedEffect
        while (true) {
            delay(2000L)
            if (currentIsPaused()) continue
            val next = (listState.firstVisibleItemIndex + 1) % slides.size
            listState.animateScrollToItem(next)
        }
    }
    BoxWithConstraints(
        modifier = modifier.onGloballyPositioned { isOnScreen = it.boundsInWindow().height > 0f },
    ) {
        val itemWidth = maxWidth - 32.dp
        LazyRow(
            state = listState,
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(slides, key = { it.key }) { slide ->
                val ad = slide.ad
                Card(
                    modifier = Modifier
                        .width(itemWidth)
                        .fillMaxWidth()
                        .height(160.dp)
                        .clickable { onAdClick(ad.id) },
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        LoadingAsyncImage(
                            model = ad.imageUrl,
                            contentDescription = ad.name,
                            modifier = Modifier.fillMaxSize(),
                            // Full width always visible: wide banners are not cut on the sides.
                            contentScale = ContentScale.FillWidth,
                            placeholderBackground = Color.White,
                            backdropAspect = AdCardAspect,
                            error = {
                                Text(
                                    text = ad.name.take(1).uppercase(),
                                    style = MaterialTheme.typography.displaySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            },
                        )
                    }
                }
            }
        }
    }
}