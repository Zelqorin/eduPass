package com.edupass.app.ui.student.dashboard

import com.edupass.app.ui.student.permission.PermissionDateTimeFormatter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.TimeZone

class StudentDashboardBatch1ATest {

    @Test
    fun `formatIsoRecentRequestSchedule handles single day and multi day ranges`() {
        val originalTz = TimeZone.getDefault()
        try {
            TimeZone.setDefault(TimeZone.getTimeZone("UTC"))

            val singleDay = PermissionDateTimeFormatter.formatIsoRecentRequestSchedule(
                "2026-12-29T10:00:00Z",
                "2026-12-29T14:00:00Z"
            )
            assertTrue("Expected date once and 12h time range, got: $singleDay", singleDay.startsWith("29 Dec 2026 · "))
            assertTrue("Expected 10:00 in: $singleDay", singleDay.contains("10:00"))
            assertTrue("Expected 02:00 in: $singleDay", singleDay.contains("02:00"))

            val sameYearMultiDay = PermissionDateTimeFormatter.formatIsoRecentRequestSchedule(
                "2027-01-05T09:00:00Z",
                "2027-01-08T17:00:00Z"
            )
            assertEquals("05 Jan – 08 Jan 2027", sameYearMultiDay)

            val crossYearMultiDay = PermissionDateTimeFormatter.formatIsoRecentRequestSchedule(
                "2026-12-30T09:00:00Z",
                "2027-01-02T17:00:00Z"
            )
            assertEquals("30 Dec 2026 – 02 Jan 2027", crossYearMultiDay)
            assertFalse(crossYearMultiDay.contains("·"))

            val invalidFallback = PermissionDateTimeFormatter.formatIsoRecentRequestSchedule(
                "invalid-iso",
                "invalid-iso"
            )
            assertEquals("invalid-iso", invalidFallback)
        } finally {
            TimeZone.setDefault(originalTz)
        }
    }
}
