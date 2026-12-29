package com.edupass.app.ui.student.passes

import com.edupass.app.data.remote.dto.ActivePassDto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.ZoneOffset

class StudentActivePassesTest {

    private val fixedNow = Instant.parse("2026-12-29T10:00:00Z")

    private fun makePass(
        requestId: String = "req-1",
        passCode: String = "PASS-1001",
        validFrom: String = "2026-12-29T09:00:00Z",
        validUntil: String = "2026-12-29T17:00:00Z",
        exitScannedAt: String? = null,
        entryScannedAt: String? = null
    ) = ActivePassDto(
        request_id = requestId,
        permission_type = "Hackathon",
        pass_code = passCode,
        valid_from = validFrom,
        valid_until = validUntil,
        exit_scanned_at = exitScannedAt,
        entry_scanned_at = entryScannedAt
    )

    @Test
    fun `filterActivePasses keeps only active and ongoing valid passes`() {
        val activePass = makePass(requestId = "req-active")
        val ongoingPass = makePass(
            requestId = "req-ongoing",
            exitScannedAt = "2026-12-29T09:30:00Z"
        )
        val completedPass = makePass(
            requestId = "req-completed",
            exitScannedAt = "2026-12-29T09:15:00Z",
            entryScannedAt = "2026-12-29T09:50:00Z"
        )
        val expiredPass = makePass(
            requestId = "req-expired",
            validFrom = "2026-12-28T09:00:00Z",
            validUntil = "2026-12-28T17:00:00Z"
        )
        val missingCodePass = makePass(requestId = "req-nocode", passCode = "  ")
        val missingIdPass = makePass(requestId = "   ", passCode = "PASS-X")

        val result = filterActivePasses(
            listOf(activePass, ongoingPass, completedPass, expiredPass, missingCodePass, missingIdPass),
            now = fixedNow
        )

        assertEquals(listOf("req-active", "req-ongoing"), result.map { it.request_id })
        assertEquals("Active", activePassStatusLabel(activePass))
        assertEquals("Ongoing", activePassStatusLabel(ongoingPass))
        assertEquals("Completed", activePassStatusLabel(completedPass))
        assertFalse(isPassCurrentlyActive(expiredPass, fixedNow))
        assertFalse(isPassCurrentlyActive(completedPass, fixedNow))
        assertTrue(isPassCurrentlyActive(activePass, fixedNow))
    }

    @Test
    fun `formatPassValidityDate handles single-day, multi-day same year, and cross-year ranges`() {
        assertEquals(
            "29 Dec 2026",
            formatPassValidityDate("2026-12-29T09:00:00Z", "2026-12-29T17:00:00Z", ZoneOffset.UTC)
        )
        assertEquals(
            "05 Jan – 08 Jan 2027",
            formatPassValidityDate("2027-01-05T09:00:00Z", "2027-01-08T17:00:00Z", ZoneOffset.UTC)
        )
        assertEquals(
            "30 Dec 2026 – 02 Jan 2027",
            formatPassValidityDate("2026-12-30T09:00:00Z", "2027-01-02T17:00:00Z", ZoneOffset.UTC)
        )
    }

    @Test
    fun `selectExactActivePass and QrCodeGenerator preserve deterministic behavior`() {
        val p1 = makePass(requestId = "req-1", passCode = "P1")
        val p2 = makePass(requestId = "req-2", passCode = "P2")
        assertEquals("req-2", selectExactActivePass(listOf(p1, p2), "req-2")?.request_id)
        assertNull(selectExactActivePass(listOf(p1, p2), "req-missing"))

        val token = "0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef"
        val first = QrCodeGenerator.encode(token)
        val second = QrCodeGenerator.encode(token)
        assertEquals(first.size, second.size)
        for (r in first.indices) {
            assertTrue(first[r].contentEquals(second[r]))
        }
    }
}
