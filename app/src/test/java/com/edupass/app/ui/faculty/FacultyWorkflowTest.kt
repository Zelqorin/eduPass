package com.edupass.app.ui.faculty

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

class FacultyWorkflowTest {

    @Test
    fun `yearLabelFromSemester maps semesters to expected year labels`() {
        assertEquals("1st Year", FacultyFormatters.yearLabelFromSemester(1))
        assertEquals("2nd Year", FacultyFormatters.yearLabelFromSemester(4))
        assertEquals("3rd Year", FacultyFormatters.yearLabelFromSemester(5))
        assertEquals("4th Year", FacultyFormatters.yearLabelFromSemester(8))
        assertEquals("3rd", FacultyFormatters.yearLabelFromSemester(5, short = true))
        assertEquals("Unknown Year", FacultyFormatters.yearLabelFromSemester(null))
    }

    @Test
    fun `initials extracts up to two uppercase initials`() {
        assertEquals("DM", FacultyFormatters.initials("Dr. Meera Rao"))
        assertEquals("AK", FacultyFormatters.initials("Arjun Kumar"))
        assertEquals("FA", FacultyFormatters.initials("   "))
    }

    @Test
    fun `formatTime24h and isSameLocalDate respect local timezone`() {
        val zone = ZoneId.systemDefault()
        val sameDayStart = ZonedDateTime.of(2026, 12, 29, 10, 0, 0, 0, zone).toOffsetDateTime().toString()
        val sameDayEnd = ZonedDateTime.of(2026, 12, 29, 14, 30, 0, 0, zone).toOffsetDateTime().toString()
        val nextDayEnd = ZonedDateTime.of(2027, 1, 2, 17, 15, 0, 0, zone).toOffsetDateTime().toString()

        assertTrue(FacultyFormatters.isSameLocalDate(sameDayStart, sameDayEnd))
        assertFalse(FacultyFormatters.isSameLocalDate(sameDayStart, nextDayEnd))
        assertEquals("10:00", FacultyFormatters.formatTime24h(sameDayStart))
        assertEquals("14:30", FacultyFormatters.formatTime24h(sameDayEnd))
        assertEquals("10:00–14:30", FacultyFormatters.formatTimeRange24h(sameDayStart, sameDayEnd))
        assertEquals(
            DateTimeFormatter.ofPattern("dd MMM yyyy").format(ZonedDateTime.of(2026, 12, 29, 10, 0, 0, 0, zone)),
            FacultyFormatters.formatFullDate(sameDayStart)
        )
    }
}
