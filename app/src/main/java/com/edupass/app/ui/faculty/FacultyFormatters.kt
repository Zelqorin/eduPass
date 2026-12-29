package com.edupass.app.ui.faculty

import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

object FacultyFormatters {
    private val dateFormatter = DateTimeFormatter.ofPattern("dd MMM", Locale.getDefault())
    private val fullDateFormatter = DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.getDefault())
    private val time24Formatter = DateTimeFormatter.ofPattern("HH:mm", Locale.getDefault())
    private val time12Formatter = DateTimeFormatter.ofPattern("hh:mm a", Locale.getDefault())

    fun yearNumberFromSemester(semester: Int?): Int? = when (semester) {
        1, 2 -> 1
        3, 4 -> 2
        5, 6 -> 3
        7, 8 -> 4
        else -> null
    }

    fun yearLabelFromSemester(semester: Int?, short: Boolean = false): String {
        return when (yearNumberFromSemester(semester)) {
            1 -> if (short) "1st" else "1st Year"
            2 -> if (short) "2nd" else "2nd Year"
            3 -> if (short) "3rd" else "3rd Year"
            4 -> if (short) "4th" else "4th Year"
            else -> if (short) "—" else "Unknown Year"
        }
    }

    fun initials(name: String): String {
        return name.split(" ")
            .filter { it.isNotBlank() }
            .take(2)
            .joinToString("") { it.take(1).uppercase() }
            .ifEmpty { "FA" }
    }

    private fun parseZoned(iso: String): ZonedDateTime? {
        return try {
            OffsetDateTime.parse(iso).atZoneSameInstant(ZoneId.systemDefault())
        } catch (_: Exception) {
            null
        }
    }

    fun formatShortDate(iso: String): String = parseZoned(iso)?.format(dateFormatter) ?: iso

    fun formatFullDate(iso: String): String = parseZoned(iso)?.format(fullDateFormatter) ?: iso

    fun formatTime24h(iso: String): String = parseZoned(iso)?.format(time24Formatter) ?: ""

    fun isSameLocalDate(startIso: String, endIso: String): Boolean {
        val start = parseZoned(startIso) ?: return true
        val end = parseZoned(endIso) ?: return true
        return start.toLocalDate() == end.toLocalDate()
    }

    fun formatTimeRange24h(startIso: String, endIso: String): String {
        val start = parseZoned(startIso) ?: return ""
        val end = parseZoned(endIso) ?: return ""
        return "${start.format(time24Formatter)}–${end.format(time24Formatter)}"
    }

    fun formatTimeRange12h(startIso: String, endIso: String): String {
        val start = parseZoned(startIso) ?: return ""
        val end = parseZoned(endIso) ?: return ""
        return "${start.format(time12Formatter)}–${end.format(time12Formatter)}"
    }

    fun formatCompactDateTime(startIso: String, endIso: String): String {
        val date = formatShortDate(startIso)
        val time = formatTimeRange24h(startIso, endIso)
        return if (time.isNotBlank()) "$date · $time" else date
    }
}
