package com.edupass.app.ui.student.permission

import com.edupass.app.data.remote.dto.PermissionTypeDto
import com.edupass.app.data.remote.dto.WorkflowStepDto
import java.time.LocalDate
import java.time.LocalTime
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

data class StudentPermissionDraft(
    val permissionTypeId: String = "",
    val permissionTypeCode: String = "",
    val permissionTypeName: String = "",
    val requiresDocument: Boolean = false,
    val workflowSteps: List<WorkflowStepDto> = emptyList(),
    val startDate: LocalDate = LocalDate.now(),
    val endDate: LocalDate = LocalDate.now(),
    val startTime: LocalTime = LocalTime.of(10, 0),
    val endTime: LocalTime = LocalTime.of(14, 0),
    val reason: String = "",
    val organization: String = "",
    val contactDetails: String = "",
    val selectedDocument: SelectedDocument? = null,
    val createdRequestId: String? = null,
    val documentUploaded: Boolean = false
) {
    fun withPermissionType(type: PermissionTypeDto): StudentPermissionDraft = copy(
        permissionTypeId = type.id,
        permissionTypeCode = type.code,
        permissionTypeName = type.name,
        requiresDocument = type.requires_document,
        workflowSteps = type.workflow_steps.sortedBy { it.step_order }
    )
}

object PermissionDateTimeFormatter {
    private val displayDateFormatter = DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.getDefault())
    private val displayDayMonthFormatter = DateTimeFormatter.ofPattern("dd MMM", Locale.getDefault())
    private val displayTime12Formatter = DateTimeFormatter.ofPattern("hh:mm a", Locale.getDefault())
    private val displayTime24Formatter = DateTimeFormatter.ofPattern("HH:mm", Locale.getDefault())

    fun formatDate(date: LocalDate): String = date.format(displayDateFormatter)

    fun formatTime12h(time: LocalTime): String = time.format(displayTime12Formatter)

    fun toIsoOffsetString(date: LocalDate, time: LocalTime): String {
        val zdt = ZonedDateTime.of(date, time, ZoneId.systemDefault())
        return zdt.toOffsetDateTime().toString()
    }

    fun parseLocalDateTime(iso: String): ZonedDateTime? {
        return try {
            OffsetDateTime.parse(iso).atZoneSameInstant(ZoneId.systemDefault())
        } catch (_: Exception) {
            null
        }
    }

    fun formatScheduleSummary(
        startDate: LocalDate,
        endDate: LocalDate,
        startTime: LocalTime,
        endTime: LocalTime
    ): String {
        val datePart = if (startDate == endDate) {
            formatDate(startDate)
        } else {
            "${formatDate(startDate)} – ${formatDate(endDate)}"
        }
        return "$datePart · ${formatTime12h(startTime)}–${formatTime12h(endTime)}"
    }

    fun formatIsoRangeCompact(startIso: String, endIso: String): String {
        val start = parseLocalDateTime(startIso) ?: return startIso
        val end = parseLocalDateTime(endIso) ?: return startIso
        val datePart = if (start.toLocalDate() == end.toLocalDate()) {
            start.format(displayDateFormatter)
        } else {
            "${start.format(displayDateFormatter)} – ${end.format(displayDateFormatter)}"
        }
        return "$datePart · ${start.format(displayTime24Formatter)}–${end.format(displayTime24Formatter)}"
    }

    /**
     * Compact schedule format for dashboard Recent Requests cards:
     * - Same day: "29 Dec 2026 · 10:00 AM – 02:00 PM"
     * - Multi-day (same year): "05 Jan – 08 Jan 2027"
     * - Multi-day (cross year): "30 Dec 2026 – 02 Jan 2027"
     */
    fun formatIsoRecentRequestSchedule(startIso: String, endIso: String): String {
        val start = parseLocalDateTime(startIso) ?: return startIso
        val end = parseLocalDateTime(endIso) ?: return startIso
        val startDate = start.toLocalDate()
        val endDate = end.toLocalDate()
        return if (startDate == endDate) {
            "${start.format(displayDateFormatter)} · ${start.format(displayTime12Formatter)} – ${end.format(displayTime12Formatter)}"
        } else if (startDate.year == endDate.year) {
            "${start.format(displayDayMonthFormatter)} – ${end.format(displayDateFormatter)}"
        } else {
            "${start.format(displayDateFormatter)} – ${end.format(displayDateFormatter)}"
        }
    }

    fun formatIsoDate(iso: String): String {
        return parseLocalDateTime(iso)?.format(displayDateFormatter) ?: iso
    }

    fun formatIsoTimeRange12h(startIso: String, endIso: String): String {
        val start = parseLocalDateTime(startIso) ?: return ""
        val end = parseLocalDateTime(endIso) ?: return ""
        return "${start.format(displayTime12Formatter)}–${end.format(displayTime12Formatter)}"
    }
}

/**
 * Result of applying a date picker selection to [StudentPermissionDraft].
 */
data class DateSelectionResult(
    val draft: StudentPermissionDraft,
    val message: String? = null,
    val isError: Boolean = false
)

/**
 * Returns the minimum epoch milliseconds representing start-of-day in [zoneId]
 * for Android's [android.app.DatePicker.setMinDate].
 */
fun localDateToPickerMinDateMillis(
    date: LocalDate,
    zoneId: ZoneId = ZoneId.systemDefault()
): Long = date.atStartOfDay(zoneId).toInstant().toEpochMilli()

fun isStartDateSelectable(
    candidate: LocalDate,
    today: LocalDate = LocalDate.now()
): Boolean = !candidate.isBefore(today)

fun minEndDate(
    startDate: LocalDate,
    today: LocalDate = LocalDate.now()
): LocalDate = if (startDate.isBefore(today)) today else startDate

fun isEndDateSelectable(
    candidate: LocalDate,
    startDate: LocalDate,
    today: LocalDate = LocalDate.now()
): Boolean = !candidate.isBefore(minEndDate(startDate, today))

/**
 * Ensures draft dates do not sit in the past (e.g. if opened across midnight).
 */
fun normalizeDraftDatesForToday(
    draft: StudentPermissionDraft,
    today: LocalDate = LocalDate.now()
): StudentPermissionDraft {
    val safeStart = if (draft.startDate.isBefore(today)) today else draft.startDate
    val safeEnd = if (draft.endDate.isBefore(safeStart)) safeStart else draft.endDate
    return if (safeStart == draft.startDate && safeEnd == draft.endDate) {
        draft
    } else {
        draft.copy(startDate = safeStart, endDate = safeEnd)
    }
}

/**
 * Safely applies a new start date selection:
 * - Rejects past dates relative to [today].
 * - Updates [StudentPermissionDraft.endDate] to match [selectedStart] if the
 *   previously selected end date is now invalid, returning a clear notice.
 */
fun applyStartDateChange(
    draft: StudentPermissionDraft,
    selectedStart: LocalDate,
    today: LocalDate = LocalDate.now()
): DateSelectionResult {
    if (!isStartDateSelectable(selectedStart, today)) {
        return DateSelectionResult(
            draft = draft,
            message = "Start date cannot be in the past.",
            isError = true
        )
    }
    return if (draft.endDate.isBefore(selectedStart)) {
        DateSelectionResult(
            draft = draft.copy(startDate = selectedStart, endDate = selectedStart),
            message = "End date updated to ${PermissionDateTimeFormatter.formatDate(selectedStart)} to match the start date.",
            isError = false
        )
    } else {
        DateSelectionResult(
            draft = draft.copy(startDate = selectedStart)
        )
    }
}

/**
 * Safely applies a new end date selection, preventing dates before [minEndDate].
 */
fun applyEndDateChange(
    draft: StudentPermissionDraft,
    selectedEnd: LocalDate,
    today: LocalDate = LocalDate.now()
): DateSelectionResult {
    val minimum = minEndDate(draft.startDate, today)
    if (selectedEnd.isBefore(minimum)) {
        val message = if (draft.startDate.isBefore(today)) {
            "End date cannot be in the past."
        } else {
            "End date cannot be before start date."
        }
        return DateSelectionResult(
            draft = draft,
            message = message,
            isError = true
        )
    }
    return DateSelectionResult(
        draft = draft.copy(endDate = selectedEnd)
    )
}

fun validatePermissionDraft(
    draft: StudentPermissionDraft,
    today: LocalDate = LocalDate.now()
): String? {
    if (draft.permissionTypeId.isBlank()) {
        return "Please select a permission type."
    }
    if (draft.startDate.isBefore(today)) {
        return "Start date cannot be in the past."
    }
    if (draft.endDate.isBefore(draft.startDate)) {
        return "End date cannot be before start date."
    }
    val startDateTime = ZonedDateTime.of(draft.startDate, draft.startTime, ZoneId.systemDefault())
    val endDateTime = ZonedDateTime.of(draft.endDate, draft.endTime, ZoneId.systemDefault())
    if (!endDateTime.isAfter(startDateTime)) {
        return "End date & time must be after start date & time."
    }
    if (draft.reason.trim().length < 5) {
        return "Please enter a reason of at least 5 characters."
    }
    if (draft.organization.trim().isEmpty()) {
        return "Please enter the organization or destination."
    }
    return null
}
