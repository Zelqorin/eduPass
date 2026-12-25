package com.edupass.app.data.remote.dto

data class DeviceTokenRequest(
    val fcm_token: String,
    val device_type: String = "android"
)

data class DeviceTokenResponse(
    val message: String
)

data class DeviceTokenUnregisterRequest(
    val fcm_token: String
)

data class DeviceTokenUnregisterResponse(
    val message: String
)
