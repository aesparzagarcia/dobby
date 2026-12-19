package com.ares.ewe.data.remote.model

import com.google.gson.annotations.SerializedName

data class FavoriteProductDto(
    @SerializedName("id") val id: String,
    @SerializedName("name") val name: String,
    @SerializedName("price") val price: Double,
    @SerializedName("imageUrl") val imageUrl: String? = null,
    @SerializedName("rate") val rate: Float = 0f,
    @SerializedName("has_promotion") val hasPromotion: Boolean = false,
    @SerializedName("discount") val discount: Int = 0,
)

data class FavoritesSyncRequest(
    @SerializedName("product_ids") val productIds: List<String>,
)
