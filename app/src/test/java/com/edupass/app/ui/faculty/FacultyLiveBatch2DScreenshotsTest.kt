package com.edupass.app.ui.faculty

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import com.edupass.app.data.remote.dto.FacultyOutsideStudentDto
import com.edupass.app.ui.faculty.live.CurrentlyOutsideScreen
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
class FacultyLiveBatch2DScreenshotsTest {

    init {
        System.setProperty("roborazzi.test.record", "true")
    }

    @get:Rule
    val composeRule = createComposeRule()

    private val outsideSamples = listOf(
        FacultyOutsideStudentDto(
            request_id = "out-1",
            student_name = "Arjun Kumar",
            roll_number = "23L31A0512",
            semester = 6,
            section_id = "sec-g",
            section_name = "Section CSE-G",
            permission_type = "Hackathon",
            destination = "T-Hub, Hyderabad",
            start_at = "2026-12-29T10:00:00+05:30",
            end_at = "2026-12-29T14:00:00+05:30"
        ),
        FacultyOutsideStudentDto(
            request_id = "out-2",
            student_name = "Sneha Reddy",
            roll_number = "23L31A0544",
            semester = 6,
            section_id = "sec-g",
            section_name = "Sec CSE-G",
            permission_type = "Internship",
            destination = "Infosys Campus, Vizag",
            start_at = "2026-12-28T09:00:00+05:30",
            end_at = "2026-12-30T17:30:00+05:30"
        ),
        FacultyOutsideStudentDto(
            request_id = "out-3",
            student_name = "Rohan Verma",
            roll_number = "24L31A0521",
            semester = 4,
            section_id = "sec-b",
            section_name = "CSE-B",
            permission_type = "Workshop",
            destination = "Innovation Lab",
            start_at = "2026-12-29T11:30:00+05:30",
            end_at = "2026-12-29T15:00:00+05:30"
        )
    )

    @Test
    fun captureLiveScreenWithMultipleStudentsAndVerifyInteractions() {
        var clickedRequestId: String? = null

        composeRule.setContent {
            EduPassTheme(darkTheme = false) {
                FacultyTypography {
                    CurrentlyOutsideScreen(
                        students = outsideSamples,
                        onViewPassClick = { clickedRequestId = it }
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Live campus monitoring").assertExists()
        composeRule.onNodeWithText("3").assertExists()
        composeRule.onNodeWithText("23L31A0512 · 3rd Year · CSE-G").assertExists()
        composeRule.onNodeWithText("10:00–14:00").assertExists()
        composeRule.onRoot().captureRoboImage("build/screenshots/batch2d_faculty_live_populated.png")

        composeRule.onNodeWithText("Sneha Reddy").performClick()
        assertEquals("out-2", clickedRequestId)

        composeRule.onNodeWithText("2nd").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("1 shown").assertExists()
        composeRule.onNodeWithText("Arjun Kumar").assertDoesNotExist()
        composeRule.onNodeWithText("Rohan Verma").assertExists()
    }

    @Test
    fun captureLiveEmptyState() {
        composeRule.setContent {
            EduPassTheme(darkTheme = false) {
                FacultyTypography {
                    CurrentlyOutsideScreen(
                        students = emptyList(),
                        isLoading = false
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("No students currently outside").assertExists()
        composeRule.onNodeWithText("No active permissions are currently in progress.").assertExists()
        composeRule.onRoot().captureRoboImage("build/screenshots/batch2d_faculty_live_empty.png")
    }

    @Test
    fun captureLiveSkeletonHidesStaleRecords() {
        composeRule.setContent {
            EduPassTheme(darkTheme = false) {
                FacultyTypography {
                    CurrentlyOutsideScreen(
                        students = outsideSamples, // Must NOT render stale rows while isLoading = true
                        isLoading = true
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Arjun Kumar").assertDoesNotExist()
        composeRule.onNodeWithText("—").assertExists()
        composeRule.onRoot().captureRoboImage("build/screenshots/batch2d_faculty_live_skeleton.png")
    }

    @Test
    fun captureLiveLongStudentNameAndDestination() {
        val longSample = listOf(
            FacultyOutsideStudentDto(
                request_id = "out-long",
                student_name = "Venkata Subramanyam Chandrasekhar Rao",
                roll_number = "23L31A0599",
                semester = 6,
                section_id = "sec-g",
                section_name = "Sec CSE-G",
                permission_type = "Industrial Visit & Technical Seminar",
                destination = "Vignan Institute Research & Innovation Park, Block C, Visakhapatnam",
                start_at = "2026-12-29T09:30:00+05:30",
                end_at = "2026-12-29T16:45:00+05:30"
            )
        )

        composeRule.setContent {
            EduPassTheme(darkTheme = false) {
                FacultyTypography {
                    CurrentlyOutsideScreen(students = longSample)
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Venkata Subramanyam Chandrasekhar Rao").assertExists()
        composeRule.onNodeWithText("23L31A0599 · 3rd Year · CSE-G").assertExists()
        composeRule.onRoot().captureRoboImage("build/screenshots/batch2d_faculty_live_long_name.png")
    }

    @Test
    fun captureLiveErrorAndRetryState() {
        var retried = false

        composeRule.setContent {
            EduPassTheme(darkTheme = false) {
                FacultyTypography {
                    CurrentlyOutsideScreen(
                        students = emptyList(),
                        isLoading = false,
                        errorMessage = "Unable to load live outside students.",
                        onRetryClick = { retried = true }
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Unable to load live outside students.").assertExists()
        composeRule.onNodeWithText("—").assertExists()
        composeRule.onRoot().captureRoboImage("build/screenshots/batch2d_faculty_live_error.png")

        composeRule.onNodeWithText("Retry").performClick()
        assertTrue(retried)
    }
}
