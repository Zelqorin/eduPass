package com.edupass.app.ui.faculty

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.edupass.app.data.remote.dto.FacultyDashboardDto
import com.edupass.app.data.remote.dto.FacultyRequestSummaryDto
import com.edupass.app.ui.faculty.dashboard.FacultyDashboardScreen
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
class FacultyDashboardBatch2AScreenshotsTest {

    init {
        System.setProperty("roborazzi.test.record", "true")
    }

    @get:Rule
    val composeRule = createComposeRule()

    private val samplePendingRequests = listOf(
        FacultyRequestSummaryDto(
            id = "req-101",
            student_id = "stu-1",
            student_name = "Arjun Kumar",
            roll_number = "23L31A0512",
            semester = 6,
            section_id = "sec-g",
            section_name = "G",
            academic_year = "3rd Year",
            permission_type_name = "Hackathon",
            start_at = "2026-12-29T10:00:00+05:30",
            end_at = "2026-12-29T14:00:00+05:30",
            status = "pending"
        ),
        FacultyRequestSummaryDto(
            id = "req-102",
            student_id = "stu-2",
            student_name = "Sneha Reddy",
            roll_number = "23L31A0544",
            semester = 6,
            section_id = "sec-g",
            section_name = "G",
            academic_year = "3rd Year",
            permission_type_name = "Internship",
            start_at = "2027-01-05T09:00:00+05:30",
            end_at = "2027-01-08T17:00:00+05:30",
            status = "pending"
        ),
        FacultyRequestSummaryDto(
            id = "req-103",
            student_id = "stu-3",
            student_name = "Kiran Varma",
            roll_number = "24L31A0520",
            semester = 4,
            section_id = "sec-a",
            section_name = "A",
            permission_type_name = "Workshop / Seminar",
            start_at = "2026-12-30T09:30:00+05:30",
            end_at = "2026-12-30T16:30:00+05:30",
            status = "pending"
        )
    )

    @Test
    fun capturePopulatedDashboardAndVerifyNavigation() {
        var seeAllClicked = false
        var openedRequestId: String? = null

        val dashboard = FacultyDashboardDto(
            department_name = "Computer Science and Engineering",
            assigned_sections = 2,
            pending_requests = 3,
            approved_requests = 12,
            rejected_requests = 2,
            currently_outside = 4,
            expired_requests = 1,
            attention_requests = samplePendingRequests
        )

        composeRule.setContent {
            EduPassTheme(darkTheme = false) {
                FacultyTypography {
                    FacultyDashboardScreen(
                        facultyName = "Dr. Meera Rao",
                        dashboard = dashboard,
                        onQueueClick = { seeAllClicked = true },
                        onAttentionClick = { openedRequestId = it }
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onRoot().captureRoboImage("build/screenshots/batch2a_faculty_home_populated.png")

        composeRule.onNodeWithText("See all").performClick()
        assertTrue(seeAllClicked)

        composeRule.onNodeWithText("Sneha Reddy").performClick()
        assertEquals("req-102", openedRequestId)
    }

    @Test
    fun captureGroupedAttentionCardScrolledToStatus() {
        val dashboard = FacultyDashboardDto(
            department_name = "Computer Science and Engineering",
            pending_requests = 3,
            approved_requests = 12,
            rejected_requests = 2,
            currently_outside = 4,
            expired_requests = 1,
            attention_requests = samplePendingRequests
        )

        composeRule.setContent {
            EduPassTheme(darkTheme = false) {
                FacultyTypography {
                    FacultyDashboardScreen(
                        facultyName = "Dr. Meera Rao",
                        dashboard = dashboard
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Request status").performScrollTo()
        composeRule.waitForIdle()
        composeRule.onRoot().captureRoboImage("build/screenshots/batch2a_faculty_attention_and_status.png")
    }

    @Test
    fun captureEmptyPendingRequestsAndZeroValues() {
        val dashboard = FacultyDashboardDto(
            department_name = "Information Technology",
            pending_requests = 0,
            approved_requests = 8,
            rejected_requests = 0,
            currently_outside = 0,
            expired_requests = 2,
            attention_requests = emptyList()
        )

        composeRule.setContent {
            EduPassTheme(darkTheme = false) {
                FacultyTypography {
                    FacultyDashboardScreen(
                        facultyName = "Prof. N. Raman",
                        dashboard = dashboard
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onRoot().captureRoboImage("build/screenshots/batch2a_faculty_empty_and_zeros.png")
    }

    @Test
    fun captureAllZeroRequestStatusVisualization() {
        val dashboard = FacultyDashboardDto(
            department_name = "ECE Department",
            pending_requests = 0,
            approved_requests = 0,
            rejected_requests = 0,
            currently_outside = 0,
            expired_requests = 0,
            attention_requests = emptyList()
        )

        composeRule.setContent {
            EduPassTheme(darkTheme = false) {
                FacultyTypography {
                    FacultyDashboardScreen(
                        facultyName = "Prof. S. Rao",
                        dashboard = dashboard
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onRoot().captureRoboImage("build/screenshots/batch2a_faculty_status_all_zero.png")
    }
}
