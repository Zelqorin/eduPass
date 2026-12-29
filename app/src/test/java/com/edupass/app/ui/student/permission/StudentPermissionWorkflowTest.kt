package com.edupass.app.ui.student.permission

import com.edupass.app.ui.student.passes.QrCodeGenerator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

class StudentPermissionWorkflowTest {

    @Test
    fun `qr generator encodes 64-char server token into valid version 4 matrix`() {
        val token = "a1b2c3d4e5f60718293a4b5c6d7e8f90a1b2c3d4e5f60718293a4b5c6d7e8f90"
        val matrix = QrCodeGenerator.encode(token)

        assertEquals(33, matrix.size)
        assertEquals(33, matrix[0].size)
        // Top-left finder pattern center (3,3) and border (0,0) must be dark
        assertTrue(matrix[0][0])
        assertTrue(matrix[3][3])
        // Dark module at (size - 8, 8)
        assertTrue(matrix[matrix.size - 8][8])
    }

    @Test
    fun `validatePermissionDraft rejects missing fields and invalid time range`() {
        val futureDate = LocalDate.now().plusDays(1)
        val emptyDraft = StudentPermissionDraft(startDate = futureDate, endDate = futureDate)
        assertEquals("Please select a permission type.", validatePermissionDraft(emptyDraft))

        val invalidTimeDraft = StudentPermissionDraft(
            permissionTypeId = "type-1",
            startDate = futureDate,
            endDate = futureDate,
            startTime = LocalTime.of(14, 0),
            endTime = LocalTime.of(10, 0),
            reason = "Attending workshop",
            organization = "TechHub"
        )
        assertEquals(
            "End date & time must be after start date & time.",
            validatePermissionDraft(invalidTimeDraft)
        )

        val shortReasonDraft = invalidTimeDraft.copy(endTime = LocalTime.of(16, 0), reason = "Hi")
        assertEquals(
            "Please enter a reason of at least 5 characters.",
            validatePermissionDraft(shortReasonDraft)
        )

        val missingOrgDraft = invalidTimeDraft.copy(endTime = LocalTime.of(16, 0), organization = "   ")
        assertEquals(
            "Please enter the organization or destination.",
            validatePermissionDraft(missingOrgDraft)
        )

        val validDraft = invalidTimeDraft.copy(endTime = LocalTime.of(16, 0))
        assertNull(validatePermissionDraft(validDraft))
    }

    @Test
    fun `date restrictions reject past dates and allow today`() {
        val today = LocalDate.of(2026, 12, 29)
        val yesterday = today.minusDays(1)
        val tomorrow = today.plusDays(1)

        assertFalse(isStartDateSelectable(yesterday, today))
        assertTrue(isStartDateSelectable(today, today))
        assertTrue(isStartDateSelectable(tomorrow, today))

        val pastDraft = StudentPermissionDraft(
            permissionTypeId = "type-1",
            startDate = yesterday,
            endDate = tomorrow,
            startTime = LocalTime.of(10, 0),
            endTime = LocalTime.of(14, 0),
            reason = "Attending hackathon",
            organization = "Vignan"
        )
        assertEquals(
            "Start date cannot be in the past.",
            validatePermissionDraft(pastDraft, today)
        )

        val todayDraft = pastDraft.copy(startDate = today, endDate = today)
        assertNull(validatePermissionDraft(todayDraft, today))
    }

    @Test
    fun `end date minimum tracks start date and today`() {
        val today = LocalDate.of(2026, 12, 29)
        val pastStart = today.minusDays(2)
        val futureStart = today.plusDays(5)

        assertEquals(today, minEndDate(pastStart, today))
        assertEquals(today, minEndDate(today, today))
        assertEquals(futureStart, minEndDate(futureStart, today))

        assertFalse(isEndDateSelectable(futureStart.minusDays(1), futureStart, today))
        assertTrue(isEndDateSelectable(futureStart, futureStart, today))
        assertTrue(isEndDateSelectable(today, today, today))
        assertFalse(isEndDateSelectable(today.minusDays(1), today, today))
    }

    @Test
    fun `changing start date past end date safely updates end date with notice`() {
        val today = LocalDate.of(2026, 12, 29)
        val initialDraft = StudentPermissionDraft(
            permissionTypeId = "type-1",
            startDate = today,
            endDate = today.plusDays(2)
        )

        // Past start rejected without mutating draft
        val pastResult = applyStartDateChange(initialDraft, today.minusDays(1), today)
        assertTrue(pastResult.isError)
        assertEquals("Start date cannot be in the past.", pastResult.message)
        assertEquals(initialDraft, pastResult.draft)

        // Start moved after previous end date safely bumps end date with clear notice
        val newStart = today.plusDays(5)
        val movedResult = applyStartDateChange(initialDraft, newStart, today)
        assertFalse(movedResult.isError)
        assertEquals(newStart, movedResult.draft.startDate)
        assertEquals(newStart, movedResult.draft.endDate)
        assertNotNull(movedResult.message)

        // End date before start date is rejected
        val invalidEnd = applyEndDateChange(movedResult.draft, newStart.minusDays(1), today)
        assertTrue(invalidEnd.isError)
        assertEquals("End date cannot be before start date.", invalidEnd.message)
        assertEquals(movedResult.draft, invalidEnd.draft)
    }

    @Test
    fun `midnight rollover normalization and local zone minDate millis`() {
        val ist = ZoneId.of("Asia/Kolkata")
        val beforeMidnight = LocalDate.of(2026, 12, 29)
        val afterMidnight = LocalDate.of(2026, 12, 30)

        val staleDraft = StudentPermissionDraft(startDate = beforeMidnight, endDate = beforeMidnight)
        val normalized = normalizeDraftDatesForToday(staleDraft, afterMidnight)
        assertEquals(afterMidnight, normalized.startDate)
        assertEquals(afterMidnight, normalized.endDate)

        val millis = localDateToPickerMinDateMillis(afterMidnight, ist)
        val roundTripped = Instant.ofEpochMilli(millis).atZone(ist).toLocalDate()
        assertEquals(afterMidnight, roundTripped)
        assertEquals(0, Instant.ofEpochMilli(millis).atZone(ist).hour)
        assertEquals(0, Instant.ofEpochMilli(millis).atZone(ist).minute)
    }

    @Test
    fun `iso offset string includes timezone offset`() {
        val iso = PermissionDateTimeFormatter.toIsoOffsetString(
            LocalDate.of(2026, 12, 22),
            LocalTime.of(10, 30)
        )
        assertTrue(iso.contains("T10:30"))
        assertTrue(iso.endsWith("Z") || iso.contains("+") || iso.substringAfter("T").contains("-"))
    }
}
