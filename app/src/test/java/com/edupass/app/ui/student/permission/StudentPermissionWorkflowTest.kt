package com.edupass.app.ui.student.permission

import com.edupass.app.ui.student.passes.QrCodeGenerator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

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
        val emptyDraft = StudentPermissionDraft()
        assertNotNull(validatePermissionDraft(emptyDraft))

        val invalidTimeDraft = StudentPermissionDraft(
            permissionTypeId = "type-1",
            startDate = LocalDate.of(2026, 12, 22),
            endDate = LocalDate.of(2026, 12, 22),
            startTime = LocalTime.of(14, 0),
            endTime = LocalTime.of(10, 0),
            reason = "Attending workshop",
            organization = "TechHub"
        )
        assertEquals(
            "End date & time must be after start date & time.",
            validatePermissionDraft(invalidTimeDraft)
        )

        val validDraft = invalidTimeDraft.copy(endTime = LocalTime.of(16, 0))
        assertNull(validatePermissionDraft(validDraft))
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
