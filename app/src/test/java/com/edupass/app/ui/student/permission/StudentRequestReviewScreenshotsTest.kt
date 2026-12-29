package com.edupass.app.ui.student.permission

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.edupass.app.data.remote.dto.WorkflowStepDto
import com.edupass.app.ui.theme.EduPassTheme
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate
import java.time.LocalTime

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w390dp-h920dp-xxhdpi")
class StudentRequestReviewScreenshotsTest {

    init {
        System.setProperty("roborazzi.test.record", "true")
    }

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun captureCompletedActiveUpcomingStages() {
        composeRule.setContent {
            EduPassTheme(darkTheme = false) {
                RequestReviewScreen(
                    isDocumentRetry = true,
                    reviewData = RequestReviewData(
                        studentName = "Chandrasekhar",
                        studentId = "25L35A0511",
                        departmentCode = "CSE",
                        academicYear = "3rd Year",
                        section = "G",
                        permissionType = "Internship",
                        startDate = LocalDate.of(2027, 1, 5),
                        endDate = LocalDate.of(2027, 1, 8),
                        startTime = LocalTime.of(9, 0),
                        endTime = LocalTime.of(17, 0),
                        destination = "Nexora Technologies, Hyderabad",
                        reason = "Attending onboarding and orientation for winter engineering internship.",
                        contactDetails = "Mr. Rao · 9876543210",
                        documentName = "Nexora_Internship_Letter.pdf",
                        requiresPrincipalApproval = true,
                        workflowSteps = listOf(
                            WorkflowStepDto(1, "faculty"),
                            WorkflowStepDto(2, "hod"),
                            WorkflowStepDto(3, "principal")
                        ),
                        completedStageCount = 1
                    )
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onRoot().captureRoboImage("build/screenshots/batch1d_review_stages_mixed.png")
    }

    @Test
    fun captureSameDaySchedule() {
        composeRule.setContent {
            EduPassTheme(darkTheme = false) {
                RequestReviewScreen(
                    reviewData = RequestReviewData(
                        studentName = "Chandrasekhar",
                        studentId = "25L35A0511",
                        departmentCode = "CSE",
                        academicYear = "3rd Year",
                        section = "G",
                        permissionType = "Hackathon",
                        startDate = LocalDate.of(2026, 12, 29),
                        endDate = LocalDate.of(2026, 12, 29),
                        startTime = LocalTime.of(10, 0),
                        endTime = LocalTime.of(14, 0),
                        destination = "Innovation Hub, Block C",
                        reason = "Participating in the inter-college hackathon finals.",
                        documentName = "Hackathon_Invite.pdf",
                        workflowSteps = listOf(
                            WorkflowStepDto(1, "faculty"),
                            WorkflowStepDto(2, "hod")
                        ),
                        completedStageCount = 0
                    )
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onRoot().captureRoboImage("build/screenshots/batch1d_review_same_day.png")
    }

    @Test
    fun captureMultiDaySchedule() {
        composeRule.setContent {
            EduPassTheme(darkTheme = false) {
                RequestReviewScreen(
                    reviewData = RequestReviewData(
                        studentName = "Chandrasekhar",
                        studentId = "25L35A0511",
                        departmentCode = "IT",
                        academicYear = "2nd Year",
                        section = "A",
                        permissionType = "Internship",
                        startDate = LocalDate.of(2027, 1, 5),
                        endDate = LocalDate.of(2027, 1, 8),
                        startTime = LocalTime.of(9, 30),
                        endTime = LocalTime.of(16, 30),
                        destination = "TechCorp Campus, Visakhapatnam",
                        reason = "Four-day industrial training and project assessment.",
                        contactDetails = "HR Desk · 9000012345",
                        documentName = "Training_Offer_Letter.pdf",
                        requiresPrincipalApproval = true,
                        workflowSteps = listOf(
                            WorkflowStepDto(1, "faculty"),
                            WorkflowStepDto(2, "hod"),
                            WorkflowStepDto(3, "principal")
                        ),
                        completedStageCount = 0
                    )
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onRoot().captureRoboImage("build/screenshots/batch1d_review_multi_day.png")
    }

    @Test
    fun captureLongRequestSummary() {
        composeRule.setContent {
            EduPassTheme(darkTheme = false) {
                RequestReviewScreen(
                    reviewData = RequestReviewData(
                        studentName = "Chandrasekhar Reddy",
                        studentId = "25L35A0511",
                        departmentCode = "CSE",
                        academicYear = "3rd Year",
                        section = "G",
                        permissionType = "Workshop / Seminar",
                        startDate = LocalDate.of(2027, 1, 14),
                        endDate = LocalDate.of(2027, 1, 16),
                        startTime = LocalTime.of(9, 0),
                        endTime = LocalTime.of(17, 30),
                        destination = "National Research Convention Center, Auditorium Hall B, Hyderabad",
                        reason = "Selected to present a student paper and participate in three hands-on laboratory sessions on distributed cloud systems, embedded security, and mobile application reliability.",
                        contactDetails = "Prof. Sharma · +91 98480 12345",
                        documentName = "Vignan_Institute_National_Workshop_Invitation_and_Faculty_Endorsement_Final_Signed.pdf",
                        workflowSteps = listOf(
                            WorkflowStepDto(1, "faculty"),
                            WorkflowStepDto(2, "hod")
                        ),
                        completedStageCount = 0
                    )
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onRoot().captureRoboImage("build/screenshots/batch1d_review_long_summary.png")
    }
}
