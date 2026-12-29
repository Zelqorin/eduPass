package com.edupass.app.ui.student.permission

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.edupass.app.data.remote.dto.PermissionTypeDto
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
@Config(sdk = [35], qualifiers = "w390dp-h1080dp-xxhdpi")
class StudentApplyPermissionScreenshotsTest {

    init {
        System.setProperty("roborazzi.test.record", "true")
    }

    @get:Rule
    val composeRule = createComposeRule()

    private val sampleTypes = listOf(
        PermissionTypeDto(id = "1", code = "HACKATHON", name = "Hackathon"),
        PermissionTypeDto(id = "2", code = "INTERNSHIP", name = "Internship"),
        PermissionTypeDto(id = "3", code = "OD", name = "On-Duty (OD)"),
        PermissionTypeDto(id = "4", code = "WORKSHOP_SEMINAR", name = "Workshop / Seminar")
    )

    @Test
    fun captureRequestPermissionFullScreen() {
        composeRule.setContent {
            EduPassTheme(darkTheme = false) {
                ApplyPermissionScreen(
                    applicant = ApplicantIdentity(
                        studentName = "Chandrasekhar",
                        studentId = "25L35A0511",
                        department = "CSE",
                        year = "3rd Year",
                        section = "G"
                    ),
                    permissionTypes = sampleTypes,
                    draft = StudentPermissionDraft(
                        permissionTypeId = "1",
                        permissionTypeCode = "HACKATHON",
                        permissionTypeName = "Hackathon",
                        startDate = LocalDate.of(2026, 12, 29),
                        endDate = LocalDate.of(2026, 12, 29),
                        startTime = LocalTime.of(10, 0),
                        endTime = LocalTime.of(14, 0)
                    )
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onRoot().captureRoboImage("build/screenshots/batch1b_apply_permission.png")
    }

    @Test
    fun captureRequestPermissionDropdownOpen() {
        composeRule.setContent {
            EduPassTheme(darkTheme = false) {
                ApplyPermissionScreen(
                    applicant = ApplicantIdentity(
                        studentName = "Chandrasekhar",
                        studentId = "25L35A0511",
                        department = "CSE",
                        year = "3rd Year",
                        section = "G"
                    ),
                    permissionTypes = sampleTypes,
                    draft = StudentPermissionDraft(
                        permissionTypeId = "2",
                        permissionTypeCode = "INTERNSHIP",
                        permissionTypeName = "Internship",
                        startDate = LocalDate.of(2026, 12, 29),
                        endDate = LocalDate.of(2026, 12, 29),
                        startTime = LocalTime.of(10, 0),
                        endTime = LocalTime.of(14, 0)
                    )
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Internship").performClick()
        composeRule.waitForIdle()
        composeRule.onRoot().captureRoboImage("build/screenshots/batch1b_apply_permission_dropdown.png")
    }

    @Test
    fun captureRequestPermissionValidationSnackbar() {
        composeRule.setContent {
            EduPassTheme(darkTheme = false) {
                ApplyPermissionScreen(
                    applicant = ApplicantIdentity(
                        studentName = "Chandrasekhar",
                        studentId = "25L35A0511",
                        department = "CSE",
                        year = "3rd Year",
                        section = "G"
                    ),
                    permissionTypes = sampleTypes,
                    draft = StudentPermissionDraft(
                        startDate = LocalDate.of(2026, 12, 29),
                        endDate = LocalDate.of(2026, 12, 29),
                        startTime = LocalTime.of(10, 0),
                        endTime = LocalTime.of(14, 0)
                    )
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Next step").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onRoot().captureRoboImage("build/screenshots/batch1b_apply_permission_snackbar.png")
    }
}
