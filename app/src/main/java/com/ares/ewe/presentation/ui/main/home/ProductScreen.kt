package com.ares.ewe.presentation.ui.main.home

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.ares.ewe.core.delivery.DeliveryEtaEstimator
import com.ares.ewe.presentation.ui.components.CarWashSingleProductDialog
import com.ares.ewe.presentation.ui.components.ShopSwitchConfirmDialog
import com.ares.ewe.presentation.viewmodel.main.home.ProductViewModel

@Composable
fun ProductScreen(
    onBack: () -> Unit,
    onAddToCartClick: () -> Unit = {},
    onCartClick: () -> Unit = {},
    onShopClick: (shopId: String, shopName: String) -> Unit = { _, _ -> },
    userLatitude: Double? = null,
    userLongitude: Double? = null,
    viewModel: ProductViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()
    val cartItemCount by viewModel.cartItemCount.collectAsState(0)
    var closedBannerVisible by remember { mutableStateOf(false) }
    var closedBannerDismissed by remember { mutableStateOf(false) }

    val context = LocalContext.current
    LaunchedEffect(viewModel) {
        viewModel.favoriteSaveErrors.collect { message ->
            Toast.makeText(context, message, Toast.LENGTH_LONG).show()
        }
    }
    LaunchedEffect(uiState.product?.id) {
        closedBannerDismissed = false
    }
    LaunchedEffect(uiState.showShopClosedBanner, closedBannerDismissed) {
        closedBannerVisible = uiState.showShopClosedBanner && !closedBannerDismissed
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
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
                        Button(onClick = { viewModel.loadProduct() }) {
                            Text("Reintentar")
                        }
                    }
                }
            }
            uiState.product != null -> {
                val product = uiState.product!!
                val deliveryEtaLabel = DeliveryEtaEstimator.estimateLabelForPickup(
                    userLat = userLatitude,
                    userLng = userLongitude,
                    pickupLat = viewModel.pickupLatitude,
                    pickupLng = viewModel.pickupLongitude,
                )

                Column(modifier = Modifier.fillMaxSize()) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState()),
                    ) {
                        ProductDetailHero(
                            imageUrls = product.imageUrls,
                            cartItemCount = cartItemCount,
                            isFavorite = uiState.isFavorite,
                            onBack = onBack,
                            onCartClick = onCartClick,
                            onFavoriteClick = { viewModel.toggleFavorite() },
                        )
                        ProductDetailInfoCard(
                            product = product,
                            ratingCount = uiState.ratingCount,
                            deliveryEtaLabel = deliveryEtaLabel,
                            isProductAvailable = uiState.isProductAvailable,
                            selectedVariantId = uiState.selectedVariantId,
                            onSelectVariant = viewModel::selectVariant,
                            selectedOptionIds = uiState.selectedOptionIds,
                            onToggleOption = viewModel::toggleComboOption,
                            shopName = uiState.shopName,
                            shopLogoUrl = uiState.shopLogoUrl,
                            shopType = uiState.shopType,
                            shopRate = uiState.shopRate,
                            shopRatingCount = uiState.shopRatingCount,
                            onShopClick = uiState.shopId?.takeIf { it.isNotBlank() }?.let { shopId ->
                                uiState.shopName?.takeIf { it.isNotBlank() }?.let { shopName ->
                                    { onShopClick(shopId, shopName) }
                                }
                            },
                        )
                    }

                    ProductDetailBottomBar(
                        quantity = uiState.quantity,
                        lineTotal = uiState.total,
                        isProductAvailable = uiState.isProductAvailable,
                        canAddCombo = uiState.comboReady,
                        onDecrement = { viewModel.decrementQuantity() },
                        onIncrement = { viewModel.incrementQuantity() },
                        onAddToCart = {
                            viewModel.addToCart(onAdded = onAddToCartClick)
                        },
                    )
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
                .fillMaxWidth()
                .statusBarsPadding(),
        )
    }

    if (uiState.showCarWashSingleProductDialog) {
        CarWashSingleProductDialog(
            onDismiss = { viewModel.dismissCarWashSingleProductDialog() },
        )
    }

    if (uiState.showShopSwitchDialog) {
        ShopSwitchConfirmDialog(
            onConfirm = { viewModel.confirmShopSwitchAndAdd(onAdded = onAddToCartClick) },
            onDismiss = { viewModel.dismissShopSwitchDialog() },
        )
    }
}
