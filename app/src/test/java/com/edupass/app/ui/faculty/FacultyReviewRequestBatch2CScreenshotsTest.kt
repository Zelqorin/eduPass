package com.edupass.app.ui.faculty

import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.edupass.app.data.remote.dto.FacultyApprovalItemDto
import com.edupass.app.data.remote.dto.FacultyDocumentDto
import com.edupass.app.data.remote.dto.FacultyRequestDetailDto
import com.edupass.app.ui.faculty.requests.ReviewRequestScreen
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
@Config(sdk = [35], qualifiers = "w390dp-h1100dp-xxhdpi")
class FacultyReviewRequestBatch2CScreenshotsTest {

    init {
        System.setProperty("roborazzi.test.record", "true")
    }

    @get:Rule
    val composeRule = createComposeRule()

    private val typicalSameDayDetail = FacultyRequestDetailDto(
        id = "req-101",
        student_id = "stu-101",
        student_name = "Arjun Kumar",
        roll_number = "23L31A0512",
        semester = 6,
        section_id = "sec-g",
        section_name = "Section CSE-G",
        academic_year = "3rd Year",
        permission_type_name = "Hackathon",
        reason = "Participating in the Smart Campus Hackathon finals with my four-member team.",
        destination = "T-Hub Innovation Center, Hyderabad",
        contact_number = "+91 98765 43210",
        start_at = "2026-12-29T10:00:00+05:30",
        end_at = "2026-12-29T14:00:00+05:30",
        status = "pending",
        current_approver_role = "faculty",
        can_faculty_act = true,
        submitted_at = "2026-12-28T09:15:00+05:30",
        documents = listOf(
            FacultyDocumentDto(
                id = "doc-1",
                file_name = "hackathon_invitation_letter_2026.pdf",
                uploaded_at = "2026-12-28T09:14:00+05:30",
                signed_url = "https://example.com/doc.pdf"
            )
        )
    )

    private val longNameDetail = typicalSameDayDetail.copy(
        id = "req-102",
        student_name = "Venkata Subramanyam Chandrasekhar Rao",
        roll_number = "23L31A0599",
        section_name = "Sec CSE-G",
        permission_type_name = "Industrial Visit & Technical Workshop",
        destination = "Vignan Institute Research & Innovation Park, Block C, Visakhapatnam"
    )

    private val multiDayDetail = typicalSameDayDetail.copy(
        id = "req-103",
        student_name = "Sneha Reddy",
        roll_number = "23L31A0544",
        section_name = "CSE-G",
        permission_type_name = "Internship",
        reason = "Attending onsite onboarding and technical orientation for winter internship.",
        destination = "Infosys Development Center, Vizag",
        start_at = "2027-01-05T09:00:00+05:30",
        end_at = "2027-01-08T17:30:00+05:30",
        requires_principal = true,
        approvals = listOf(
            FacultyApprovalItemDto(
                step_order = 1,
                decision = "approved",
                remarks = "Verified offer letter",
                approver_name = "Dr. Meera Rao",
                approver_role = "faculty"
            )
        ),
        status = "pending",
        current_approver_role = "hod",
        can_faculty_act = false
    )

    @Test
    fun capturePendingReviewTypicalStudentAndVerifyBackNavigation() {
        var backClicked = false

        composeRule.setContent {
            EduPassTheme(darkTheme = false) {
                FacultyTypography {
                    ReviewRequestScreen(
                        detail = typicalSameDayDetail,
                        onBackClick = { backClicked = true }
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("FACULTY      REVIEW").assertDoesNotExist()
        composeRule.onNodeWithText("Pending faculty approval").assertDoesNotExist()
        composeRule.onNodeWithText("Student · Hackathon").assertDoesNotExist()
        composeRule.onNodeWithText("23L31A0512 · 3rd Year · CSE-G").assertExists()
        composeRule.onNodeWithText("10:00–14:00").assertExists()
        composeRule.onRoot().captureRoboImage("build/screenshots/batch2c_faculty_review_typical.png")

        composeRule.onNodeWithContentDescription("Back").performClick()
        assertTrue(backClicked)
    }

    @Test
    fun captureLongStudentNameAndAcademicDetails() {
        composeRule.setContent {
            EduPassTheme(darkTheme = false) {
                FacultyTypography {
                    ReviewRequestScreen(detail = longNameDetail)
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Venkata Subramanyam Chandrasekhar Rao").assertExists()
        composeRule.onNodeWithText("23L31A0599 · 3rd Year · CSE-G").assertExists()
        composeRule.onRoot().captureRoboImage("build/screenshots/batch2c_faculty_review_long_name.png")
    }

    @Test
    fun captureMultiDayPermissionSchedule() {
        composeRule.setContent {
            EduPassTheme(darkTheme = false) {
                FacultyTypography {
                    ReviewRequestScreen(detail = multiDayDetail)
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Start").assertExists()
        composeRule.onNodeWithText("End").assertExists()
        composeRule.onNodeWithText("09:00").assertExists()
        composeRule.onNodeWithText("17:30").assertExists()
        composeRule.onRoot().captureRoboImage("build/screenshots/batch2c_faculty_review_multiday.png")
    }

    @Test
    fun captureDecisionCardWithRemarksAndVerifyActions() {
        var submittedRejection: String? = null

        composeRule.setContent {
            EduPassTheme(darkTheme = false) {
                FacultyTypography {
                    ReviewRequestScreen(
                        detail = typicalSameDayDetail,
                        onRejectClick = { submittedRejection = it }
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNode(hasSetTextAction())
            .performScrollTo()
            .performTextInput("Missing parent consent letter")
        composeRule.waitForIdle()
        composeRule.onRoot().captureRoboImage("build/screenshots/batch2c_faculty_review_decision_remarks.png")

        composeRule.onNodeWithText("Reject").performScrollTo().performClick()
        assertEquals("Missing parent consent letter", submittedRejection)
    }

    @Test
    fun captureValidationErrorWhenRejectingWithoutRemarks() {
        composeRule.setContent {
            EduPassTheme(darkTheme = false) {
                FacultyTypography {
                    ReviewRequestScreen(detail = typicalSameDayDetail)
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Reject").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Please provide a rejection reason.").assertExists()
        composeRule.onRoot().captureRoboImage("build/screenshots/batch2c_faculty_review_validation_error.png")
    }
}
