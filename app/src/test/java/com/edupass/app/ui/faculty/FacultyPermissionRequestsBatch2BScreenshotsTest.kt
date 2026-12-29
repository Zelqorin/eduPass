package com.edupass.app.ui.faculty

import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import com.edupass.app.data.remote.dto.FacultyRequestSummaryDto
import com.edupass.app.ui.faculty.requests.FacultyRequestFilter
import com.edupass.app.ui.faculty.requests.PermissionRequestsScreen
import com.edupass.app.ui.faculty.requests.cleanSectionDisplayName
import com.edupass.app.ui.theme.EduPassTheme
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w390dp-h920dp-xxhdpi")
class FacultyPermissionRequestsBatch2BScreenshotsTest {

    init {
        System.setProperty("roborazzi.test.record", "true")
    }

    @get:Rule
    val composeRule = createComposeRule()

    private val pendingSamples = listOf(
        FacultyRequestSummaryDto(
            id = "req-1",
            student_id = "stu-1",
            student_name = "Arjun Kumar",
            roll_number = "23L31A0512",
            semester = 6,
            section_id = "sec-g",
            section_name = "Sec CSE-G",
            academic_year = "3rd Year",
            permission_type_name = "Hackathon",
            start_at = "2026-12-29T10:00:00+05:30",
            end_at = "2026-12-29T14:00:00+05:30",
            status = "pending",
            current_approver_role = "faculty",
            can_faculty_act = true
        ),
        FacultyRequestSummaryDto(
            id = "req-2",
            student_id = "stu-2",
            student_name = "Sneha Reddy",
            roll_number = "23L31A0544",
            semester = 6,
            section_id = "sec-g",
            section_name = "CSE-G",
            academic_year = "3rd Year",
            permission_type_name = "Internship",
            requires_principal = true,
            start_at = "2027-01-05T09:00:00+05:30",
            end_at = "2027-01-08T17:00:00+05:30",
            status = "pending",
            current_approver_role = "faculty",
            can_faculty_act = true
        )
    )

    @Test
    fun capturePendingQueueAndVerifyInteractions() {
        var clickedRequestId: String? = null
        var selectedFilter: FacultyRequestFilter? = null

        assertEquals("CSE-G", cleanSectionDisplayName("Sec CSE-G"))
        assertEquals("CSE-G", cleanSectionDisplayName("Section CSE-G"))
        assertEquals("CSE-G", cleanSectionDisplayName("CSE-G"))

        composeRule.setContent {
            EduPassTheme(darkTheme = false) {
                FacultyTypography {
                    PermissionRequestsScreen(
                        requests = pendingSamples,
                        selectedFilter = FacultyRequestFilter.PENDING,
                        selectedBottomTabIndex = 0,
                        onRequestClick = { clickedRequestId = it },
                        onFilterSelected = { selectedFilter = it }
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onRoot().captureRoboImage("build/screenshots/batch2b_faculty_requests_pending.png")

        composeRule.onNodeWithText("Sneha Reddy").performClick()
        assertEquals("req-2", clickedRequestId)

        composeRule.onNodeWithText("Approved").performClick()
        assertEquals(FacultyRequestFilter.APPROVED, selectedFilter)
    }

    @Test
    fun captureApprovedFilterWithPendingHodCardPresentation() {
        val approvedSamples = listOf(
            FacultyRequestSummaryDto(
                id = "req-a1",
                student_id = "stu-1",
                student_name = "Arjun Kumar",
                roll_number = "23L31A0512",
                semester = 6,
                section_id = "sec-g",
                section_name = "CSE-G",
                academic_year = "3rd Year",
                permission_type_name = "Internship",
                requires_principal = true,
                start_at = "2027-01-05T09:00:00+05:30",
                end_at = "2027-01-08T17:00:00+05:30",
                status = "pending",
                current_step_order = 2,
                current_approver_role = "hod",
                can_faculty_act = false
            ),
            FacultyRequestSummaryDto(
                id = "req-a2",
                student_id = "stu-4",
                student_name = "Priya Nair",
                roll_number = "23L31A0528",
                semester = 6,
                section_id = "sec-g",
                section_name = "CSE-G",
                academic_year = "3rd Year",
                permission_type_name = "Workshop / Seminar",
                start_at = "2026-12-30T09:30:00+05:30",
                end_at = "2026-12-30T16:30:00+05:30",
                status = "approved",
                can_faculty_act = false
            )
        )

        composeRule.setContent {
            EduPassTheme(darkTheme = false) {
                FacultyTypography {
                    PermissionRequestsScreen(
                        requests = approvedSamples,
                        selectedFilter = FacultyRequestFilter.APPROVED,
                        selectedBottomTabIndex = 0
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onRoot().captureRoboImage("build/screenshots/batch2b_faculty_requests_approved.png")
    }

    @Test
    fun captureSkeletonLoadingState() {
        composeRule.setContent {
            EduPassTheme(darkTheme = false) {
                FacultyTypography {
                    PermissionRequestsScreen(
                        requests = pendingSamples, // Must NOT render stale rows while isLoading = true
                        isLoading = true,
                        selectedFilter = FacultyRequestFilter.REJECTED,
                        selectedBottomTabIndex = 0
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onRoot().captureRoboImage("build/screenshots/batch2b_faculty_requests_skeleton.png")
    }

    @Test
    fun captureEmptyFilterState() {
        composeRule.setContent {
            EduPassTheme(darkTheme = false) {
                FacultyTypography {
                    PermissionRequestsScreen(
                        requests = emptyList(),
                        isLoading = false,
                        selectedFilter = FacultyRequestFilter.EXPIRED,
                        selectedBottomTabIndex = 0
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onRoot().captureRoboImage("build/screenshots/batch2b_faculty_requests_empty.png")
    }

    @Test
    fun unfilteredSnapshotModeShowsAllRequestsWithoutAllChip() {
        var selectedFilter: FacultyRequestFilter? = null

        composeRule.setContent {
            EduPassTheme(darkTheme = false) {
                FacultyTypography {
                    PermissionRequestsScreen(
                        requests = pendingSamples,
                        isLoading = false,
                        selectedFilter = null,
                        selectedBottomTabIndex = 0,
                        onFilterSelected = { selectedFilter = it }
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("2 requests across sections").assertExists()
        composeRule.onNodeWithText("All").assertDoesNotExist()
        assertEquals(false, FacultyRequestFilter.entries.any { it.label.equals("All", ignoreCase = true) })
        composeRule.onNode(
            hasText("Pending") and SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button)
        ).performClick()
        assertEquals(FacultyRequestFilter.PENDING, selectedFilter)
    }
}
