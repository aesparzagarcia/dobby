package com.ares.ewe.data.remote.model

import com.google.gson.annotations.SerializedName

data class ServiceNoticeResponse(
    @SerializedName("notice") val notice: ServiceNoticeDto?,
)

data class ServiceNoticeDto(
    @SerializedName("title") val title: String?,
    @SerializedName("message") val message: String?,
)
