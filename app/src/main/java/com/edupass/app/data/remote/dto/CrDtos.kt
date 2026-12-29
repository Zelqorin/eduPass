package com.edupass.app.data.remote.dto

data class CrStatusDto(
    val is_cr: Boolean = false,
    val section_id: String? = null,
    val section_name: String = "",
    val department_code: String = "",
    val academic_year: String = "",
    val cr_count: Int = 0,
    val max_crs: Int = 4
)

data class CrSectionStudentDto(
    val roll_number: String = "",
    val full_name: String = "",
    val semester: Int? = null,
    val is_cr: Boolean = false,
    val latest_status: String? = null,
    val latest_permission_type: String? = null,
    val total_requests: Int = 0,
    val approved_requests: Int = 0,
    val pending_requests: Int = 0
)

data class CrSectionSummaryDto(
    val section_id: String = "",
    val section_name: String = "",
    val department_code: String = "",
    val academic_year: String = "",
    val cr_count: Int = 0,
    val max_crs: Int = 4,
    val total_students: Int = 0,
    val approved_count: Int = 0,
    val pending_count: Int = 0,
    val rejected_count: Int = 0,
    val students: List<CrSectionStudentDto> = emptyList()
)

data class CrRequestDto(
    val student_name: String = "",
    val roll_number: String = "",
    val permission_type: String = "",
    val permission_date: String = "",
    val current_status: String = ""
)
