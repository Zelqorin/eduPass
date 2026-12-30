package com.edupass.app.data.repository

import com.edupass.app.data.remote.dto.UserProfile
import com.edupass.app.data.remote.dto.StudentProfile

data class AuthResult(
    val accessToken: String,
    val refreshToken: String,
    val tokenType: String,
    val mustChangePassword: Boolean,
    val profile: UserProfile,
    val studentProfile: StudentProfile? = null,
    val expiresAtEpochSeconds: Long? = null
)