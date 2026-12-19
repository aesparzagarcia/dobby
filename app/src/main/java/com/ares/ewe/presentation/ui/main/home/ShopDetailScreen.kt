package com.ares.ewe.presentation.ui.main.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.ares.ewe.presentation.ui.components.CarWashSingleProductDialog
import com.ares.ewe.presentation.ui.components.ShopSwitchConfirmDialog
import com.ares.ewe.presentation.viewmodel.main.home.ShopDetailViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShopDetailScreen(
    onBack: () -> Unit,
    onProductClick: (productId: String, pickupLat: Double?, pickupLng: Double?, shopId: String, shopAvailable: Boolean) -> Unit = { _, _, _, _, _ -> },
    onCartClick: () -> Unit = {},
    viewModel: ShopDetailViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()
    val cartItemCount by viewModel.cartItemCount.collectAsState(0)
    val filteredProducts = uiState.filteredProducts
    // Al cambiar de categoría la lista empieza desde arriba.
    val productListState = key(uiState.selectedCategoryId) { rememberLazyListState() }
    LaunchedEffect(uiState.searchQuery) {
        productListState.scrollToItem(0)
    }
    var closedBannerVisible by remember { mutableStateOf(false) }
    var closedBannerDismissed by remember { mutableStateOf(false) }

    LaunchedEffect(uiState.showShopClosedBanner) {
        if (uiState.showShopClosedBanner) {
            if (!closedBannerDismissed) {
                closedBannerVisible = true
            }
        } else {
            closedBannerVisible = false
            closedBannerDismissed = false
        }
    }

    Scaffold(
        containerColor = Color.White,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = uiState.shopName.ifEmpty { "Productos" },
                        fontWeight = FontWeight.Bold,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                    }
                },
                actions = {
                    CartIconBadge(itemCount = cartItemCount, onClick = onCartClick)
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.White,
                ),
            )
        },
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .background(Color.White),
        ) {
            when {
                uiState.isLoading -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator()
                    }
                }
                uiState.errorMessage != null -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = uiState.errorMessage!!,
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodyMedium,
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Button(onClick = { viewModel.loadProducts() }) {
                                Text("Reintentar")
                            }
                        }
                    }
                }
                else -> {
                    Column(modifier = Modifier.fillMaxSize()) {
                        ShopDetailSearchBar(
                            query = uiState.searchQuery,
                            onQueryChange = viewModel::onSearchQueryChange,
                            placeholder = if (uiState.isCarWash) "Buscar servicios..." else "Buscar productos...",
                            modifier = if (uiState.isCarWash) {
                                Modifier.padding(bottom = 12.dp)
                            } else {
                                Modifier
                            },
                        )
                        if (!uiState.isCarWash) {
                            ShopDetailCategoryRow(
                                selectedCategoryId = uiState.selectedCategoryId,
                                onCategorySelected = viewModel::onCategorySelected,
                                shopType = uiState.shopType,
                            )
                        }

                        if (filteredProducts.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth(),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = when {
                                        uiState.searchQuery.isNotBlank() ->
                                            if (uiState.isCarWash) {
                                                "Ningún servicio coincide con la búsqueda"
                                            } else {
                                                "Ningún producto coincide con la búsqueda"
                                            }
                                        uiState.selectedCategoryId != null ->
                                            "No hay productos en esta categoría"
                                        uiState.isCarWash -> "Este carwash aún no tiene servicios"
                                        else -> "Este restaurante aún no tiene productos"
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 24.dp),
                                )
                            }
                        } else {
                            LazyColumn(
                                state = productListState,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth(),
                                contentPadding = PaddingValues(
                                    start = 16.dp,
                                    end = 16.dp,
                                    bottom = 24.dp,
                                ),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                items(
                                    filteredProducts,
                                    key = { "${uiState.searchQuery.trim()}:${it.id}" },
                                ) { product ->
                                    ShopDetailProductCard(
                                        product = product,
                                        isProductAvailable = uiState.isShopAvailableForOrders,
                                        isCarWash = uiState.isCarWash,
                                        onClick = {
                                            onProductClick(
                                                product.id,
                                                viewModel.pickupLatitude,
                                                viewModel.pickupLongitude,
                                                viewModel.openedShopId,
                                                uiState.isShopAvailableForOrders,
                                            )
                                        },
                                        onAddClick = { viewModel.addToCart(product) },
                                    )
                                }
                            }
                        }
                    }
                }
            }

            ShopClosedTopBanner(
                reopensLabel = uiState.shopReopensLabel,
                shopStatus = uiState.shopStatus,
                visible = closedBannerVisible,
                onDismiss = {
                    closedBannerVisible = false
                    closedBannerDismissed = true
                },
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth(),
            )
        }
    }

    if (uiState.showCarWashSingleProductDialog) {
        CarWashSingleProductDialog(
            onDismiss = { viewModel.dismissCarWashSingleProductDialog() },
        )
    }

    if (uiState.showShopSwitchDialog) {
        ShopSwitchConfirmDialog(
            onConfirm = { viewModel.confirmShopSwitchAndAdd() },
            onDismiss = { viewModel.dismissShopSwitchDialog() },
        )
    }
}
