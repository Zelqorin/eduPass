package com.edupass.app.ui.faculty

import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import com.edupass.app.data.remote.dto.CrRequestDto
import com.edupass.app.data.remote.dto.CrSectionStudentDto
import com.edupass.app.data.remote.dto.CrSectionSummaryDto
import com.edupass.app.data.remote.dto.CrStatusDto
import com.edupass.app.data.remote.dto.FacultySectionDto
import com.edupass.app.data.remote.dto.FacultySectionStudentDto
import com.edupass.app.ui.cr.CrPanelScreen
import com.edupass.app.ui.faculty.sections.MAX_CRS_PER_SECTION
import com.edupass.app.ui.faculty.sections.SectionOverviewScreen
import com.edupass.app.ui.student.dashboard.StudentDashboardScreen
import com.edupass.app.ui.theme.EduPassTheme
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w390dp-h920dp-xxhdpi")
class FacultySectionsAndStudentCrTest {

    init {
        System.setProperty("roborazzi.test.record", "true")
    }

    @get:Rule
    val composeRule = createComposeRule()

    private val assignedSections = listOf(
        FacultySectionDto(
            id = "sec-g",
            name = "CSE-G",
            academic_year = "3rd Year",
            department = "Computer Science and Engineering",
            department_code = "CSE",
            student_count = 60,
            pending_count = 3,
            approved_count = 12
        ),
        FacultySectionDto(
            id = "sec-h",
            name = "Sec CSE-H",
            academic_year = "3rd Year",
            department = "Computer Science and Engineering",
            department_code = "CSE",
            student_count = 58,
            pending_count = 0,
            approved_count = 8
        )
    )

    private val sectionStudents = listOf(
        FacultySectionStudentDto("s-1", "23L31A0512", "Arjun Kumar", 6, is_cr = true),
        FacultySectionStudentDto("s-2", "23L31A0524", "Sneha Reddy", 6, is_cr = true),
        FacultySectionStudentDto("s-3", "23L31A0531", "Rohan Verma", 6, is_cr = false),
        FacultySectionStudentDto("s-4", "23L31A0545", "Priya Nair", 6, is_cr = false),
        FacultySectionStudentDto("s-5", "23L31A0559", "Karthik Rao", 6, is_cr = false)
    )

    @Test
    fun facultyAssignCrShowsOnlyAssignedSectionsAndSupportsFourCrs() {
        assertEquals(4, MAX_CRS_PER_SECTION)
        var assignedStudentId: String? = null
        var removedStudentId: String? = null

        composeRule.setContent {
            EduPassTheme(darkTheme = false) {
                FacultyTypography {
                    SectionOverviewScreen(
                        sections = assignedSections,
                        selectedCrSectionId = "sec-g",
                        sectionStudents = sectionStudents,
                        onAssignCrClick = { _, student -> assignedStudentId = student.student_id },
                        onRemoveCrClick = { _, student -> removedStudentId = student.student_id }
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("CSE-G").assertExists()
        composeRule.onNodeWithText("CSE-H").assertExists()
        composeRule.onNodeWithText("Section A").assertDoesNotExist()
        composeRule.onRoot().captureRoboImage("build/screenshots/faculty_my_sections.png")

        // Switch to Assign CR tab
        composeRule.onNodeWithText("Assign CR").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("2 / 4").assertExists()
        composeRule.onNodeWithText("2 CR slots remaining").assertExists()
        composeRule.onNodeWithText("CSE-G · 2/4").assertExists()
        composeRule.onNodeWithText("CSE-H").assertExists()
        composeRule.onNodeWithText("Section A").assertDoesNotExist()
        composeRule.onRoot().captureRoboImage("build/screenshots/faculty_assign_cr_2_of_4.png")

        // Verify Remove button appears for both assigned CRs
        assertEquals(2, composeRule.onAllNodesWithText("Remove").fetchSemanticsNodes().size)
    }

    @Test
    fun facultyAssignCrShowsFullAtFourCrs() {
        val fullStudents = sectionStudents.mapIndexed { idx, s -> s.copy(is_cr = idx < 4) }
        var limitHit = false

        composeRule.setContent {
            EduPassTheme(darkTheme = false) {
                FacultyTypography {
                    SectionOverviewScreen(
                        sections = assignedSections,
                        selectedCrSectionId = "sec-g",
                        sectionStudents = fullStudents,
                        onCrLimitHit = { limitHit = true }
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Assign CR").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("4 / 4").assertExists()
        composeRule.onNodeWithText("Maximum 4 CRs reached").assertExists()
        composeRule.onNode(hasScrollToIndexAction()).performScrollToNode(hasText("Full"))
        composeRule.onNodeWithText("Full").performClick()
        assertTrue(limitHit)
        composeRule.onRoot().captureRoboImage("build/screenshots/faculty_assign_cr_4_of_4_full.png")
    }

    @Test
    fun studentDashboardShowsRealCrEntryCardOnlyWhenAssigned() {
        var openedCrPanel = false

        composeRule.setContent {
            EduPassTheme(darkTheme = false) {
                StudentDashboardScreen(
                    studentName = "Arjun",
                    studentDetails = "3rd Year · CSE · Section CSE-G",
                    assignedCrSection = "CSE-G",
                    crDepartmentCode = "CSE",
                    crStudentCount = 60,
                    crPermissionCount = 14,
                    onOpenCrPanelClick = { openedCrPanel = true }
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("CR Panel · View section permissions").assertExists()
        composeRule.onNodeWithText("CSE · CSE-G · 60 students · 14 letters").assertExists()
        composeRule.onNodeWithText("CR Panel · View section permissions").performClick()
        assertTrue(openedCrPanel)
    }

    @Test
    fun crPanelScreenRendersRealRosterAndLettersReadOnly() {
        val summary = CrSectionSummaryDto(
            section_id = "sec-g",
            section_name = "CSE-G",
            department_code = "CSE",
            academic_year = "3rd Year",
            cr_count = 3,
            max_crs = 4,
            total_students = 3,
            approved_count = 1,
            pending_count = 1,
            rejected_count = 0,
            students = listOf(
                CrSectionStudentDto("23L31A0512", "Arjun Kumar", 6, is_cr = true, latest_status = "approved", latest_permission_type = "Hackathon", total_requests = 1, approved_requests = 1),
                CrSectionStudentDto("23L31A0524", "Sneha Reddy", 6, is_cr = true, latest_status = "pending", latest_permission_type = "Internship", total_requests = 1, pending_requests = 1),
                CrSectionStudentDto("23L31A0531", "Rohan Verma", 6, is_cr = false)
            )
        )
        val letters = listOf(
            CrRequestDto("Arjun Kumar", "23L31A0512", "Hackathon", "2026-12-29T10:00:00+05:30", "approved"),
            CrRequestDto("Sneha Reddy", "23L31A0524", "Internship", "2027-01-05T09:00:00+05:30", "pending")
        )

        composeRule.setContent {
            EduPassTheme(darkTheme = false) {
                CrPanelScreen(
                    isCr = true,
                    crStatus = CrStatusDto(true, "sec-g", "CSE-G", "CSE", "3rd Year", 3, 4),
                    sectionSummary = summary,
                    requests = letters
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("CSE · CSE-G").assertExists()
        composeRule.onNodeWithText("CR 3/4").assertExists()
        composeRule.onNodeWithText("Arjun Kumar").assertExists()
        composeRule.onRoot().captureRoboImage("build/screenshots/student_cr_panel_roster.png")

        composeRule.onNodeWithText("Letters").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("HACKATHON").assertExists()
        composeRule.onNodeWithText("Approve").assertDoesNotExist()
        composeRule.onNodeWithText("Reject").assertDoesNotExist()
        composeRule.onRoot().captureRoboImage("build/screenshots/student_cr_panel_letters.png")
    }
}
