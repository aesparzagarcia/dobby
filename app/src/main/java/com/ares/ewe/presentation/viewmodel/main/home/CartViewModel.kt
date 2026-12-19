package com.ares.ewe.presentation.viewmodel.main.home

import android.os.SystemClock
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ares.ewe.core.delivery.DeliveryEtaEstimator
import com.ares.ewe.core.network.isAuthorizationError
import com.ares.ewe.core.network.toServiceNotice
import com.ares.ewe.core.network.toUserFacingMessage
import com.ares.ewe.core.pricing.DeliveryPricingCalculator
import com.ares.ewe.core.pricing.DeliveryPricingInput
import com.ares.ewe.core.pricing.GeoDistance
import com.ares.ewe.core.pricing.OrderPricing
import com.ares.ewe.core.pricing.roundMoney
import com.ares.ewe.data.local.datastore.SessionManager
import com.ares.ewe.domain.model.CartItem
import com.ares.ewe.domain.model.ServiceNotice
import com.ares.ewe.domain.model.toAddressWithColonyOnly
import com.ares.ewe.domain.repository.CartRepository
import com.ares.ewe.domain.repository.DeliveryPricingConfigRepository
import com.ares.ewe.domain.repository.OrderRepository
import com.ares.ewe.domain.repository.PlacesRepository
import com.ares.ewe.domain.repository.ShopDeliveryLookup
import com.ares.ewe.domain.repository.UserAddressRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import javax.inject.Inject

private const val MIN_CHECKOUT_LOADING_MS = 1_500L

data class CartUiState(
    val items: List<CartItem> = emptyList(),
    val productsSubtotal: Double = 0.0,
    /** Desglose de envío; `null` si no hay coords de entrega o pickups. */
    val pricing: OrderPricing? = null,
    val grandTotal: Double = 0.0,
    val addressId: String? = null,
    val addressLabel: String = "Casa",
    val addressText: String = "",
    val addressDetails: String? = null,
    val userLatitude: Double? = null,
    val userLongitude: Double? = null,
    /** Valor por defecto del data class; en UI el `combine` asigna el resultado de [DeliveryEtaEstimator]. */
    val estimatedDeliveryTime: String = "30–45 min",
    val paymentMethod: String = "Efectivo contra entrega",
    val isPlacingOrder: Boolean = false,
    val orderPlaced: Boolean = false,
    val placeOrderError: String? = null,
    /** Dirección guardada con id y coordenadas (necesarias para envío y checkout). */
    val hasValidDeliveryAddress: Boolean = false,
    val isLoggedIn: Boolean = false,
    /** Carrito solo de autolavado (no mostrar línea de envío). */
    val isCarWashCart: Boolean = false,
)

@HiltViewModel
class CartViewModel @Inject constructor(
    private val cartRepository: CartRepository,
    private val userAddressRepository: UserAddressRepository,
    private val orderRepository: OrderRepository,
    private val placesRepository: PlacesRepository,
    private val deliveryPricingConfigRepository: DeliveryPricingConfigRepository,
    private val sessionManager: SessionManager,
) : ViewModel() {

    init {
        viewModelScope.launch { deliveryPricingConfigRepository.refresh() }
    }

    private val _deliveryState = MutableStateFlow(
        CartUiState(
            addressLabel = "Casa",
            addressText = "",
            addressDetails = null,
            userLatitude = null,
            userLongitude = null,
            estimatedDeliveryTime = "30–45 min",
            paymentMethod = "Efectivo contra entrega"
        )
    )
    private val deliveryState: StateFlow<CartUiState> = _deliveryState.asStateFlow()

    private val shopDeliveryLookup: StateFlow<ShopDeliveryLookup> = cartRepository.items
        .map { items -> items.mapNotNull { it.shopId }.toSet() }
        .distinctUntilChanged()
        .flatMapLatest { shopIds ->
            flow {
                if (shopIds.isEmpty()) {
                    emit(ShopDeliveryLookup(emptyMap(), emptyMap()))
                } else {
                    emit(
                        try {
                            placesRepository.getShopDeliveryLookup()
                        } catch (_: Exception) {
                            ShopDeliveryLookup(emptyMap(), emptyMap())
                        }
                    )
                }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = ShopDeliveryLookup(emptyMap(), emptyMap())
        )

    val uiState: StateFlow<CartUiState> = combine(
        cartRepository.items.map { list ->
            CartUiState(
                items = list,
                productsSubtotal = roundMoney(list.sumOf { it.lineTotal }),
            )
        },
        deliveryState,
        shopDeliveryLookup,
        deliveryPricingConfigRepository.settings,
        sessionManager.isLoggedIn,
    ) { cart, delivery, shopLookup, pricingSettings, isLoggedIn ->
        val shopCoords = shopLookup.coordinatesByShopId
        val shopTypes = shopLookup.typeByShopId
        val eta = DeliveryEtaEstimator.estimateLabel(
            userLat = delivery.userLatitude,
            userLng = delivery.userLongitude,
            items = cart.items,
            shopCoordsByShopId = shopCoords,
        )
        val productsSubtotal = cart.productsSubtotal
        val distanceKm = GeoDistance.maxRoadKmFromPickups(
            userLat = delivery.userLatitude,
            userLng = delivery.userLongitude,
            items = cart.items,
            shopCoordsByShopId = shopCoords,
        )
        val productShopIds = cart.items
            .filter { !it.isServicePayment }
            .mapNotNull { it.shopId?.trim()?.takeIf { id -> id.isNotEmpty() } }
            .toSet()
        val isCarWashCart = productShopIds.isNotEmpty() &&
            productShopIds.all { id ->
                shopTypes[id]?.trim()?.equals("CAR_WASH", ignoreCase = true) == true
            }
        val orderPricing = when {
            isCarWashCart && cart.items.isNotEmpty() -> {
                OrderPricing(
                    productsSubtotal = productsSubtotal,
                    delivery = DeliveryPricingCalculator.waived(distanceKm ?: 0.0),
                    ivaRate = pricingSettings.ivaRate,
                    serviceFeeRate = pricingSettings.serviceFeeRate,
                )
            }
            else -> distanceKm?.let { km ->
                val deliveryBreakdown = DeliveryPricingCalculator.calculate(
                    DeliveryPricingInput(
                        distanceKm = km,
                        demandMultiplier = pricingSettings.defaultDemandMultiplier,
                        isRaining = pricingSettings.defaultIsRaining,
                    ),
                    config = pricingSettings,
                )
                OrderPricing(
                    productsSubtotal = productsSubtotal,
                    delivery = deliveryBreakdown,
                    ivaRate = pricingSettings.ivaRate,
                    serviceFeeRate = pricingSettings.serviceFeeRate,
                )
            }
        }
        val grandTotal = orderPricing?.grandTotal ?: productsSubtotal
        val hasValidDeliveryAddress =
            !delivery.addressId.isNullOrBlank() &&
                delivery.userLatitude != null &&
                delivery.userLongitude != null
        cart.copy(
            productsSubtotal = productsSubtotal,
            pricing = orderPricing,
            grandTotal = grandTotal,
            addressId = delivery.addressId,
            addressLabel = delivery.addressLabel,
            addressText = delivery.addressText,
            addressDetails = delivery.addressDetails,
            userLatitude = delivery.userLatitude,
            userLongitude = delivery.userLongitude,
            estimatedDeliveryTime = eta,
            paymentMethod = delivery.paymentMethod,
            isPlacingOrder = delivery.isPlacingOrder,
            orderPlaced = delivery.orderPlaced,
            placeOrderError = delivery.placeOrderError,
            hasValidDeliveryAddress = hasValidDeliveryAddress,
            isLoggedIn = isLoggedIn,
            isCarWashCart = isCarWashCart,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = CartUiState()
    )

    init {
        viewModelScope.launch {
            if (!sessionManager.isLoggedIn.first()) return@launch
            userAddressRepository.getAddresses().onSuccess { addresses ->
                val addr = addresses.firstOrNull()
                if (addr != null) {
                    _deliveryState.update {
                        it.copy(
                            addressId = addr.id,
                            addressLabel = addr.label,
                            addressText = addr.address.toAddressWithColonyOnly(),
                            addressDetails = addr.description?.takeIf { d -> d.isNotBlank() },
                            userLatitude = addr.lat,
                            userLongitude = addr.lng,
                        )
                    }
                } else {
                    _deliveryState.update {
                        it.copy(
                            addressId = null,
                            addressLabel = "Casa",
                            addressText = "",
                            addressDetails = null,
                            userLatitude = null,
                            userLongitude = null,
                        )
                    }
                }
            }
        }
    }

    /** Rechazo que se muestra como diálogo (p. ej. sin repartidores). El carrito se conserva. */
    private val _orderNotice = MutableStateFlow<ServiceNotice?>(null)
    val orderNotice: StateFlow<ServiceNotice?> = _orderNotice.asStateFlow()

    fun dismissOrderNotice() {
        _orderNotice.value = null
    }

    fun placeOrder(addressId: String?, items: List<CartItem>, deliveryFee: Double) {
        if (addressId == null || items.isEmpty()) {
            _deliveryState.update {
                it.copy(placeOrderError = if (items.isEmpty()) "Carrito vacío: agrega productos para pedir." else "Dirección: selecciona una dirección de entrega.")
            }
            return
        }
        viewModelScope.launch {
            _deliveryState.update {
                it.copy(isPlacingOrder = true, placeOrderError = null)
            }
            val startedAt = SystemClock.elapsedRealtime()
            val isServicePayment = items.all { it.isServicePayment }
            val result = if (isServicePayment) {
                orderRepository.createServicePaymentOrder(addressId, items, deliveryFee)
            } else {
                orderRepository.createOrder(addressId, items, deliveryFee)
            }
            result
                .onSuccess {
                    cartRepository.clear()
                    // Paridad iOS: mantener overlay ~5s tras éxito antes de cerrar carrito.
                    delay(5_000)
                    _deliveryState.update {
                        it.copy(isPlacingOrder = false, orderPlaced = true, placeOrderError = null)
                    }
                }
                .onFailure { e ->
                    // Sin esto, "Creando tu pedido" solo parpadea cuando el servidor rechaza de inmediato.
                    delay(MIN_CHECKOUT_LOADING_MS - (SystemClock.elapsedRealtime() - startedAt))
                    val notice = e.toServiceNotice()
                    _orderNotice.value = notice
                    _deliveryState.update {
                        it.copy(
                            isPlacingOrder = false,
                            placeOrderError = when {
                                notice != null -> null
                                e.isAuthorizationError() -> "Inicia sesión para realizar tu pedido."
                                else -> e.toUserFacingMessage()
                            },
                        )
                    }
                }
        }
    }

    fun clearOrderPlaced() {
        _deliveryState.update { it.copy(orderPlaced = false) }
    }

    fun clearPlaceOrderError() {
        _deliveryState.update { it.copy(placeOrderError = null) }
    }

    fun removeItem(productId: String, variantId: String = "") {
        cartRepository.removeItem(productId, variantId)
    }

    fun updateQuantity(productId: String, quantity: Int, variantId: String = "") {
        cartRepository.updateQuantity(productId, quantity, variantId)
    }

    fun clearCart() {
        cartRepository.clear()
    }
}
