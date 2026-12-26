package com.edupass.app.data.remote.dto

data class StudentProfile(
    val roll_number: String,
    val semester: Int?,
    val section: String,
    val section_id: String,
    val department: String,
    val department_code: String,
    val academic_year: String,
    val is_cr: Boolean
)