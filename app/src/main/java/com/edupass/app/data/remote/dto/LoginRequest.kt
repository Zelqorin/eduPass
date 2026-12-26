package com.edupass.app.data.remote.dto

data class LoginRequest(
    val college_id: String,
    val password: String
)