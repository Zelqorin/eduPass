package com.edupass.app.data.repository

import com.edupass.app.data.remote.dto.UserProfile

data class AuthResult(
    val accessToken: String,
    val refreshToken: String,
    val tokenType: String,
    val mustChangePassword: Boolean,
    val profile: UserProfile
)