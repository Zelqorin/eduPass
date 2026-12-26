package com.edupass.app.data.remote.dto

data class HodDashboardDto(
    val department_sections: Int = 0,
    val pending_requests: Int = 0,
    val approved_requests: Int = 0,
    val rejected_requests: Int = 0,
    val department_name: String? = null
)
