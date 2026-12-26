package com.edupass.app.ui.faculty

import org.junit.Assert.assertEquals
import org.junit.Test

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
}
