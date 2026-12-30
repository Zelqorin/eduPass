package com.edupass.app.data.remote.dto

data class LoginResponse(
    val access_token: String,
    val refresh_token: String,
    val token_type: String,
    val must_change_password: Boolean,
    val expires_at: Long? = null,
    val expires_in: Long? = null
)