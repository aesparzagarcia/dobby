package com.ares.ewe.data.remote.model

import com.google.gson.annotations.SerializedName

data class AdDto(
    @SerializedName("id") val id: String,
    @SerializedName("imageUrl") val imageUrl: String? = null,
    @SerializedName("advertiserName") val advertiserName: String,
    @SerializedName("description") val description: String? = null,
    @SerializedName("address") val address: String? = null,
    @SerializedName("contactPhone") val contactPhone: String? = null,
    @SerializedName("whatsapp") val whatsapp: String? = null,
    @SerializedName("email") val email: String? = null,
    @SerializedName("facebookUrl") val facebookUrl: String? = null,
    @SerializedName("instagramUrl") val instagramUrl: String? = null,
    @SerializedName("logoUrl") val logoUrl: String? = null,
    @SerializedName("category") val category: String? = null,
    @SerializedName("websiteUrl") val websiteUrl: String? = null,
    @SerializedName("linkedStoreId") val linkedStoreId: String? = null,
    @SerializedName("couponCode") val couponCode: String? = null,
    @SerializedName("discountPercent") val discountPercent: Int? = null,
    @SerializedName("buttonText") val buttonText: String? = null,
    @SerializedName("buttonAction") val buttonAction: String? = null,
    @SerializedName("priority") val priority: Int? = null,
)
