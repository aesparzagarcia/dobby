package com.ares.ewe.data.repository

import com.ares.ewe.core.DevServerStore
import com.ares.ewe.data.remote.api.DobbyApi
import com.ares.ewe.domain.model.BestSellerProduct
import com.ares.ewe.domain.model.FeaturedPlace
import com.ares.ewe.domain.model.HomeData
import com.ares.ewe.domain.model.PlaceItem
import com.ares.ewe.domain.model.ProductDetail
import com.ares.ewe.domain.model.ServiceDetail
import com.ares.ewe.domain.model.ShopHourWindow
import com.ares.ewe.data.remote.model.ProductOptionGroupDto
import com.ares.ewe.data.remote.model.ProductVariantDto
import com.ares.ewe.data.remote.model.ShopProductDto
import com.ares.ewe.domain.model.ProductOption
import com.ares.ewe.domain.model.ProductOptionGroup
import com.ares.ewe.domain.model.ProductVariant
import com.ares.ewe.domain.model.ShopProduct
import com.ares.ewe.domain.model.ShopProductsPage
import com.ares.ewe.domain.repository.PlacesRepository
import com.ares.ewe.domain.repository.ShopDeliveryLookup
import com.ares.ewe.core.pricing.GeoDistance
import com.ares.ewe.core.util.serviceCategoryLabelEs
import com.ares.ewe.core.util.shopTypeLabelEs
import com.ares.ewe.core.util.toFullImageUrl
import javax.inject.Inject

class PlacesRepositoryImpl @Inject constructor(
    private val api: DobbyApi
) : PlacesRepository {

    private val imageBaseUrl: String
        get() = DevServerStore.baseUrl().removeSuffix("api/").trimEnd('/')

    private fun String.toFullImageUrl(): String =
        if (this.startsWith("http")) this else "$imageBaseUrl$this"

    override suspend fun getPlaces(): List<PlaceItem> {
        val response = api.getPlaces()
        val shops = response.shops.map { shop ->
            PlaceItem(
                id = shop.id,
                name = shop.name,
                imageUrl = shop.logoUrl?.toFullImageUrl(),
                typeLabel = when (shop.type) {
                    "RESTAURANT" -> "Restaurant"
                    "SHOP" -> "Shop"
                    "SERVICE_PROVIDER" -> "Service"
                    "CAR_WASH" -> "Car wash"
                    else -> shop.type
                },
                latitude = shop.lat,
                longitude = shop.lng,
                shopType = shop.type,
                isService = false,
            )
        }
        val services = response.services.map { service ->
            PlaceItem(
                id = service.id,
                name = service.name,
                imageUrl = service.logoUrl?.toFullImageUrl(),
                typeLabel = "Service",
                latitude = null,
                longitude = null,
                shopType = null,
                isService = true,
            )
        }
        return shops + services
    }

    override suspend fun getShopCoordinatesByShopId(): Map<String, Pair<Double, Double>> =
        getShopDeliveryLookup().coordinatesByShopId

    override suspend fun getShopDeliveryLookup(): ShopDeliveryLookup {
        val places = getPlaces()
        val coordinates = linkedMapOf<String, Pair<Double, Double>>()
        val types = linkedMapOf<String, String>()
        for (place in places) {
            if (!place.isService) {
                place.shopType?.trim()?.takeIf { it.isNotEmpty() }?.let { types[place.id] = it }
            }
            val lat = place.latitude ?: continue
            val lng = place.longitude ?: continue
            if (!GeoDistance.isUsableWgs84Point(lat, lng)) continue
            coordinates[place.id] = Pair(lat, lng)
        }
        return ShopDeliveryLookup(
            coordinatesByShopId = coordinates,
            typeByShopId = types,
        )
    }

    private fun mapHourWindows(
        schedules: List<com.ares.ewe.data.remote.model.ShopHourWindowDto>?,
    ): List<ShopHourWindow> =
        schedules.orEmpty().mapNotNull { w ->
            val open = w.open?.trim().orEmpty()
            val close = w.close?.trim().orEmpty()
            if (open.isEmpty() || close.isEmpty()) null
            else ShopHourWindow(days = w.days, open = open, close = close)
        }

    private fun mapFeaturedPlace(p: com.ares.ewe.data.remote.model.FeaturedPlaceDto): FeaturedPlace {
        val isService = p.kind == "service"
        val shopType = if (isService) null else p.type
        val serviceCategory = if (isService) p.category else null
        val typeLabel = when {
            isService -> serviceCategoryLabelEs(p.category) ?: "Servicio"
            else -> shopTypeLabelEs(p.type)
        }
        return FeaturedPlace(
            id = p.id,
            name = p.name,
            imageUrl = p.logoUrl?.toFullImageUrl(),
            typeLabel = typeLabel,
            isService = isService,
            shopType = shopType,
            serviceCategory = serviceCategory,
            rate = p.rate,
            ratingCount = p.ratingCount,
            openingHour = p.openingHour,
            closingHour = p.closingHour,
            openingDays = p.openingDays ?: emptyList(),
            openingSchedules = mapHourWindows(p.openingSchedules),
            latitude = p.lat,
            longitude = p.lng,
            shopStatus = if (isService) null else p.status,
        )
    }

    override suspend fun getHome(): HomeData {
        val response = api.getHome()
        val featuredPlaces = response.featuredPlaces.map(::mapFeaturedPlace)
        val bestSellerProducts = response.bestSellerProducts.map { p ->
            BestSellerProduct(
                id = p.id,
                name = p.name,
                description = p.description?.trim()?.takeIf { it.isNotEmpty() },
                imageUrl = p.imageUrl?.toFullImageUrl(),
                price = p.price,
                rate = p.rate,
                ratingCount = p.ratingCount,
                hasPromotion = p.hasPromotion,
                discount = p.discount,
                shopId = p.shopId,
            )
        }
        return HomeData(featuredPlaces = featuredPlaces, bestSellerProducts = bestSellerProducts)
    }

    override suspend fun getPromotions(): List<BestSellerProduct> {
        return api.getPromotions().map { p ->
            BestSellerProduct(
                id = p.id,
                name = p.name,
                description = p.description?.trim()?.takeIf { it.isNotEmpty() },
                imageUrl = p.imageUrl?.toFullImageUrl(),
                price = p.price,
                rate = p.rate,
                ratingCount = p.ratingCount,
                hasPromotion = p.hasPromotion,
                discount = p.discount,
                shopId = p.shopId,
            )
        }
    }

    override suspend fun getBestSellers(): List<ShopProduct> {
        return api.getBestSellers().map { p ->
            p.toDomain(fallbackShopId = p.shopId)
        }
    }

    override suspend fun getFeaturedPlaces(): List<FeaturedPlace> {
        return api.getFeaturedPlaces().map(::mapFeaturedPlace)
    }

    override suspend fun getShopProducts(shopId: String): ShopProductsPage {
        val response = api.getShopProducts(shopId)
        val products = response.products.map { p ->
            p.toDomain(fallbackShopId = shopId)
        }
        return ShopProductsPage(
            shopStatus = response.shop.status,
            openingHour = response.shop.openingHour,
            closingHour = response.shop.closingHour,
            openingDays = response.shop.openingDays ?: emptyList(),
            openingSchedules = mapHourWindows(response.shop.openingSchedules),
            products = products,
            shopName = response.shop.name,
            shopType = response.shop.type,
            logoUrl = response.shop.logoUrl?.toFullImageUrl(),
            rate = response.shop.rate,
            ratingCount = response.shop.ratingCount,
            jobsDone = response.shop.jobsDone,
        )
    }

    override suspend fun getProduct(productId: String): ProductDetail {
        val dto = api.getProduct(productId)
        val urls = (dto.imageUrls ?: emptyList()).map { it.toFullImageUrl() }
        return ProductDetail(
            id = dto.id,
            name = dto.name,
            description = dto.description ?: "",
            price = dto.price,
            imageUrls = urls,
            rate = dto.rate,
            ratingCount = dto.ratingCount,
            hasPromotion = dto.hasPromotion,
            discount = dto.discount,
            shopId = dto.shopId,
            shopType = dto.shopType,
            shopName = dto.shopName?.trim()?.takeIf { it.isNotEmpty() },
            shopLogoUrl = dto.shopLogoUrl?.toFullImageUrl(),
            shopRate = dto.shopRate,
            shopRatingCount = dto.shopRatingCount,
            variants = dto.variants.toProductVariants(),
            optionGroups = dto.optionGroups.toOptionGroups(),
        )
    }

    override suspend fun getService(serviceId: String): ServiceDetail {
        val s = api.getService(serviceId)
        return ServiceDetail(
            id = s.id,
            name = s.name,
            description = s.description,
            imageUrl = s.logoUrl?.toFullImageUrl(),
            category = s.category,
            rate = s.rate,
            address = s.address,
            lat = s.lat,
            lng = s.lng,
        )
    }

    private fun ShopProductDto.toDomain(fallbackShopId: String?): ShopProduct {
        return ShopProduct(
            id = id,
            name = name,
            description = description,
            price = price,
            imageUrl = imageUrl?.toFullImageUrl(),
            rate = rate,
            ratingCount = ratingCount,
            hasPromotion = hasPromotion,
            discount = discount,
            shopId = shopId ?: fallbackShopId,
            category = category,
            variants = variants.toProductVariants(),
            optionGroups = optionGroups.toOptionGroups(),
        )
    }
}

private fun List<ProductOptionGroupDto>?.toOptionGroups(): List<ProductOptionGroup> =
    orEmpty().mapNotNull { group ->
        val id = group.id?.trim().orEmpty()
        val name = group.name.trim()
        val options = group.options.mapNotNull { option ->
            val optionId = option.id?.trim().orEmpty()
            val optionName = option.name.trim()
            if (optionId.isEmpty() || optionName.isEmpty()) null
            else ProductOption(optionId, optionName, option.imageUrl?.toFullImageUrl(), option.price)
        }
        if (id.isEmpty() || name.isEmpty() || options.isEmpty()) null
        else ProductOptionGroup(
            id,
            name,
            group.minSelect,
            group.maxSelect,
            group.imageUrl?.toFullImageUrl(),
            options,
        )
    }

private fun List<ProductVariantDto>?.toProductVariants(): List<ProductVariant> =
    orEmpty().mapNotNull { v ->
        val id = v.id?.trim().orEmpty()
        val name = v.name.trim()
        if (id.isEmpty() || name.isEmpty()) null
        else ProductVariant(id = id, name = name, price = v.price)
    }
