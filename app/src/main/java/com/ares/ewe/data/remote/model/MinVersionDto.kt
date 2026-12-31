package com.ares.ewe.data.remote.model

import com.google.gson.annotations.SerializedName

data class MinVersionResponse(
    @SerializedName("minVersion") val minVersion: String?,
)
