package com.edupass.app.data.remote.dto

data class UserProfile(
    val id: String,
    val college_id: String,
    val full_name: String,
    val role: String,
    val department_id: String?,
    val must_change_password: Boolean,
    val is_active: Boolean
)