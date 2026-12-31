package com.ares.ewe.domain.model

data class ShopHourWindow(
    val days: List<String>,
    val open: String,
    val close: String,
)

data class FeaturedPlace(
    val id: String,
    val name: String,
    val imageUrl: String?,
    val typeLabel: String,
    val isService: Boolean = false,
    val shopType: String? = null,
    val serviceCategory: String? = null,
    val rate: Float = 0f,
    val ratingCount: Int = 0,
    val openingHour: String? = null,
    val closingHour: String? = null,
    val openingDays: List<String> = emptyList(),
    val openingSchedules: List<ShopHourWindow> = emptyList(),
    val latitude: Double? = null,
    val longitude: Double? = null,
    val shopStatus: String? = null,
)

data class BestSellerProduct(
    val id: String,
    val name: String,
    val description: String? = null,
    val imageUrl: String?,
    val price: Double,
    val rate: Float = 0f,
    val ratingCount: Int = 0,
    val hasPromotion: Boolean = false,
    val discount: Int = 0,
    val shopId: String? = null,
)

data class HomeData(
    val featuredPlaces: List<FeaturedPlace>,
    val bestSellerProducts: List<BestSellerProduct>
)

data class ProductVariant(
    val id: String,
    val name: String,
    val price: Double,
)

data class ProductOption(
    val id: String,
    val name: String,
    val imageUrl: String? = null,
    val price: Double = 0.0,
)

data class ProductOptionGroup(
    val id: String,
    val name: String,
    val minSelect: Int,
    val maxSelect: Int,
    val imageUrl: String? = null,
    val options: List<ProductOption>,
)

data class ShopProduct(
    val id: String,
    val name: String,
    val description: String?,
    val price: Double,
    val imageUrl: String?,
    val rate: Float = 0f,
    val ratingCount: Int = 0,
    val hasPromotion: Boolean = false,
    val discount: Int = 0,
    val shopId: String? = null,
    val category: String? = null,
    val variants: List<ProductVariant> = emptyList(),
    val optionGroups: List<ProductOptionGroup> = emptyList(),
) {
    val hasMultiplePresentations: Boolean
        get() = variants.size > 1

    val hasComboChoices: Boolean
        get() = optionGroups.isNotEmpty()

    val displayListPrice: Double
        get() = if (hasMultiplePresentations) variants.minOf { it.price } else price
}

data class ShopProductsPage(
    val shopStatus: String,
    val openingHour: String?,
    val closingHour: String?,
    val openingDays: List<String> = emptyList(),
    val openingSchedules: List<ShopHourWindow> = emptyList(),
    val products: List<ShopProduct>,
    val shopName: String? = null,
    val shopType: String? = null,
    val logoUrl: String? = null,
    val rate: Float = 0f,
    val ratingCount: Int = 0,
    val jobsDone: Int = 0,
)

data class ProductDetail(
    val id: String,
    val name: String,
    val description: String,
    val price: Double,
    val imageUrls: List<String>,
    val rate: Float = 0f,
    val ratingCount: Int = 0,
    val hasPromotion: Boolean = false,
    val discount: Int = 0,
    val shopId: String? = null,
    val shopType: String? = null,
    val shopName: String? = null,
    val shopLogoUrl: String? = null,
    val shopRate: Float = 0f,
    val shopRatingCount: Int = 0,
    val variants: List<ProductVariant> = emptyList(),
    val optionGroups: List<ProductOptionGroup> = emptyList(),
) {
    val hasMultiplePresentations: Boolean
        get() = variants.size > 1

    val hasComboChoices: Boolean
        get() = optionGroups.isNotEmpty()
}

data class ServiceDetail(
    val id: String,
    val name: String,
    val description: String?,
    val imageUrl: String?,
    val category: String?,
    val rate: Float = 0f,
    val address: String? = null,
    val lat: Double? = null,
    val lng: Double? = null,
)

data class Ad(
    val id: String,
    val imageUrl: String?,
    val name: String,
    val description: String?,
    val address: String?,
    val contactPhone: String?,
    val whatsapp: String?,
    val email: String?,
    val facebookUrl: String?,
    val instagramUrl: String?,
    val logoUrl: String? = null,
    val category: String? = null,
    val websiteUrl: String? = null,
    val linkedStoreId: String? = null,
    val couponCode: String? = null,
    val discountPercent: Int? = null,
    val buttonText: String? = null,
    /** NONE, OPEN_URL, CALL, WHATSAPP, OPEN_STORE, APPLY_COUPON. */
    val buttonAction: String? = null,
    /** 0 = normal … 3 = premium (más apariciones en carrusel). */
    val priority: Int = 0,
)

data class AdCarouselSlide(
    val key: String,
    val ad: Ad,
)

/** Un anuncio → un slide fijo. Varios → más slides según prioridad (3 premium = 4 apariciones). */
fun buildWeightedAdCarouselSlides(ads: List<Ad>): List<AdCarouselSlide> {
    if (ads.size <= 1) {
        return ads.map { AdCarouselSlide(key = it.id, ad = it) }
    }
    return ads.sortedWith(compareByDescending<Ad> { it.priority }.thenByDescending { it.id })
        .flatMap { ad ->
            val weight = ad.priority.coerceIn(0, 3) + 1
            (0 until weight).map { index ->
                AdCarouselSlide(key = "${ad.id}-$index", ad = ad)
            }
        }
}
