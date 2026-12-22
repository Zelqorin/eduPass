package com.edupass.app.data.remote.dto

import com.edupass.app.ui.student.profile.StudentProfileData

fun StudentProfile.toProfileData(
    fullName: String
): StudentProfileData {

    val initials = fullName
        .trim()
        .split("\\s+".toRegex())
        .filter { it.isNotEmpty() }
        .take(2)
        .joinToString("") { it.first().uppercase() }

    val year = semester?.let {
        when (it) {
            1, 2 -> "1st Year"
            3, 4 -> "2nd Year"
            5, 6 -> "3rd Year"
            7, 8 -> "4th Year"
            else -> "Unknown"
        }
    } ?: "Unknown"

    return StudentProfileData(
        name = fullName,
        initials = initials,
        course = "B.Tech · $department",
        rollNumber = roll_number,
        year = year,
        section = section,
        semester = semester?.let { "Semester $it" } ?: "Not available"
    )
}