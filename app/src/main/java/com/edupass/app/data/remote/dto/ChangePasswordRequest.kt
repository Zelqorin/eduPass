package com.edupass.app.data.remote.dto

data class ChangePasswordRequest(
    val current_password: String,
    val new_password: String
)