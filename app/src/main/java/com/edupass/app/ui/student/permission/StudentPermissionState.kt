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

    fun formatIsoDate(iso: String): String {
        return parseLocalDateTime(iso)?.format(displayDateFormatter) ?: iso
    }

    fun formatIsoTimeRange12h(startIso: String, endIso: String): String {
        val start = parseLocalDateTime(startIso) ?: return ""
        val end = parseLocalDateTime(endIso) ?: return ""
        return "${start.format(displayTime12Formatter)}–${end.format(displayTime12Formatter)}"
    }
}

fun validatePermissionDraft(draft: StudentPermissionDraft): String? {
    if (draft.permissionTypeId.isBlank()) {
        return "Please select a permission type."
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
