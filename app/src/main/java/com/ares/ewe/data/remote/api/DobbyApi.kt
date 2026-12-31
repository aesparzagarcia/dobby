package com.ares.ewe.data.remote.api

import com.ares.ewe.data.remote.model.ActiveOrderDto
import com.ares.ewe.data.remote.model.AdDto
import com.ares.ewe.data.remote.model.AddressDto
import com.ares.ewe.data.remote.model.AppRefreshRequest
import com.ares.ewe.data.remote.model.OrderHistoryDto
import com.ares.ewe.data.remote.model.CreateOrderRequest
import com.ares.ewe.data.remote.model.CreateOrderResponse
import com.ares.ewe.data.remote.model.OrderTrackingDto
import com.ares.ewe.data.remote.model.RateDeliveryRequest
import com.ares.ewe.data.remote.model.RateDeliveryResponse
import com.ares.ewe.data.remote.model.CompleteRegistrationRequest
import com.ares.ewe.data.remote.model.CreateAddressRequest
import com.ares.ewe.data.remote.model.DeliveryPricingConfigDto
import com.ares.ewe.data.remote.model.CompleteRegistrationResponse
import com.ares.ewe.data.remote.model.FavoriteProductDto
import com.ares.ewe.data.remote.model.FavoritesSyncRequest
import com.ares.ewe.data.remote.model.FeaturedPlaceDto
import com.ares.ewe.data.remote.model.HomeResponse
import com.ares.ewe.data.remote.model.PlacesResponse
import com.ares.ewe.data.remote.model.RequestOtpRequest
import com.ares.ewe.data.remote.model.RequestOtpResponse
import com.ares.ewe.data.remote.model.VerifyOtpRequest
import com.ares.ewe.data.remote.model.VerifyOtpResponse
import com.ares.ewe.data.remote.model.ServiceDetailDto
import com.ares.ewe.data.remote.model.ProductDetailDto
import com.ares.ewe.data.remote.model.GamificationDto
import com.ares.ewe.data.remote.model.PromotionProductDto
import com.ares.ewe.data.remote.model.RateProductsRequest
import com.ares.ewe.data.remote.model.RegisterPushDeviceRequest
import com.ares.ewe.data.remote.model.RegisterPushDeviceResponse
import com.ares.ewe.data.remote.model.ShopProductDto
import com.ares.ewe.data.remote.model.ShopProductsResponseDto
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.Response

interface DobbyApi {

    @POST("auth/request-otp")
    suspend fun requestOtp(@Body request: RequestOtpRequest): RequestOtpResponse

    @POST("auth/verify-otp")
    suspend fun verifyOtp(@Body request: VerifyOtpRequest): VerifyOtpResponse

    @POST("auth/complete-registration")
    suspend fun completeRegistration(@Body request: CompleteRegistrationRequest): CompleteRegistrationResponse

    /** Server-side revoke of refresh_sessions (best-effort before local clear). */
    @POST("auth/session/logout")
    suspend fun logoutSession(@Body request: AppRefreshRequest): Unit

    @GET("app/places")
    suspend fun getPlaces(): PlacesResponse

    @GET("app/home")
    suspend fun getHome(): HomeResponse

    @GET("app/service-notice")
    suspend fun getServiceNotice(): com.ares.ewe.data.remote.model.ServiceNoticeResponse

    @GET("app/min-version/android")
    suspend fun getMinVersion(): com.ares.ewe.data.remote.model.MinVersionResponse

    @GET("app/delivery-pricing-config")
    suspend fun getDeliveryPricingConfig(): DeliveryPricingConfigDto

    @GET("app/me/gamification")
    suspend fun getGamification(): GamificationDto

    @GET("app/me/favorites")
    suspend fun getFavorites(): List<FavoriteProductDto>

    @POST("app/me/favorites/sync")
    suspend fun syncFavorites(@Body body: FavoritesSyncRequest): List<FavoriteProductDto>

    @POST("app/me/favorites/{productId}")
    suspend fun addFavorite(@Path("productId") productId: String): Response<Unit>

    @DELETE("app/me/favorites/{productId}")
    suspend fun removeFavorite(@Path("productId") productId: String): Response<Unit>

    @GET("app/promotions")
    suspend fun getPromotions(): List<PromotionProductDto>

    @GET("app/best-sellers")
    suspend fun getBestSellers(): List<ShopProductDto>

    @GET("app/featured-places")
    suspend fun getFeaturedPlaces(): List<FeaturedPlaceDto>

    @GET("app/shops/{id}/products")
    suspend fun getShopProducts(@Path("id") shopId: String): ShopProductsResponseDto

    @GET("app/products/{id}")
    suspend fun getProduct(@Path("id") productId: String): ProductDetailDto

    @GET("app/services/{id}")
    suspend fun getService(@Path("id") serviceId: String): ServiceDetailDto

    @GET("app/ads")
    suspend fun getAds(): List<AdDto>

    @GET("app/ads/{id}")
    suspend fun getAd(@Path("id") id: String): AdDto

    @POST("app/ads/{id}/click")
    suspend fun recordAdClick(@Path("id") id: String)

    @GET("addresses")
    suspend fun getAddresses(): List<AddressDto>

    @POST("addresses")
    suspend fun createAddress(@Body body: CreateAddressRequest): AddressDto

    @PATCH("addresses/{id}/default")
    suspend fun setDefaultAddress(@Path("id") id: String): Unit

    @GET("orders/active")
    suspend fun getActiveOrders(): Response<List<ActiveOrderDto>>

    @GET("orders/history")
    suspend fun getOrderHistory(): Response<List<OrderHistoryDto>>

    @GET("orders/{id}/tracking")
    suspend fun getOrderTracking(@Path("id") orderId: String): Response<OrderTrackingDto>

    @POST("orders/{id}/rate-delivery")
    suspend fun rateDelivery(
        @Path("id") orderId: String,
        @Body body: RateDeliveryRequest,
    ): Response<RateDeliveryResponse>

    @POST("orders/{id}/rate-shop")
    suspend fun rateShop(
        @Path("id") orderId: String,
        @Body body: RateDeliveryRequest,
    ): Response<RateDeliveryResponse>

    @POST("orders/{id}/rate-products")
    suspend fun rateProducts(
        @Path("id") orderId: String,
        @Body body: RateProductsRequest,
    ): Response<RateDeliveryResponse>

    @POST("orders")
    suspend fun createOrder(@Body body: CreateOrderRequest): CreateOrderResponse

    @DELETE("addresses/{id}")
    suspend fun deleteAddress(@Path("id") id: String): Unit

    @POST("app/push-device")
    suspend fun registerPushDevice(@Body body: RegisterPushDeviceRequest): RegisterPushDeviceResponse

    @DELETE("app/push-device")
    suspend fun unregisterPushDevice(): Unit

    @DELETE("app/me")
    suspend fun deleteAccount(): Response<Unit>

    @POST("app/firebase-token")
    suspend fun getFirebaseCustomToken(): com.ares.ewe.data.remote.model.FirebaseTokenResponse
}