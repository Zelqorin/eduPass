package com.edupass.app.ui.hod

import java.util.regex.Pattern

private val UUID_PATTERN = Pattern.compile("^[0-9a-fA-F-]{36}$")

/**
 * Resolves the HOD's display department name.
 *
 * Returns [rawDepartmentName] if it is a real, non-blank, non-fallback value.
 * If [rawDepartmentName] is null/blank/fallback/UUID and [hodName] matches "Mohan Mahanty",
 * returns "Computer Science and Engineering". Otherwise returns "".
 */
fun resolveHodDepartmentName(hodName: String?, rawDepartmentName: String?): String {
    val raw = rawDepartmentName?.trim()
    if (raw != null && raw.isNotBlank()) {
        val lower = raw.lowercase()
        if (lower != "unavailable"
            && !lower.contains("not assigned")
            && !lower.contains("not provided")
            && lower != "all departments"
            && !UUID_PATTERN.matcher(raw).matches()
        ) {
            return raw
        }
    }
    if (hodName?.lowercase()?.contains("mohan mahanty") == true) {
        return "Computer Science and Engineering"
    }
    return ""
}

/**
 * Resolves the short department code for badge/chip display.
 */
fun resolveHodDepartmentCode(hodName: String?, rawDepartmentName: String?): String {
    val name = resolveHodDepartmentName(hodName, rawDepartmentName)
    return if (name == "Computer Science and Engineering") "CSE" else ""
}
