package com.edupass.app.ui.student.dashboard

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.edupass.app.ui.student.passes.PermissionDetailsScreen
import com.edupass.app.ui.student.profile.StudentProfileData
import com.edupass.app.ui.student.profile.StudentProfileScreen
import com.edupass.app.ui.theme.EduPassTheme
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w390dp-h844dp-xxhdpi")
class StudentDashboardScreenshotsTest {

    init {
        System.setProperty("roborazzi.test.record", "true")
    }

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun captureStudentDashboardBatch1A() {
        val sampleRequests = listOf(
            RecentRequest(
                id = "1",
                title = "Hackathon",
                timeSlot = "29 Dec 2026 · 10:00 AM – 02:00 PM",
                status = RequestStatus.PENDING,
                iconType = RequestIconType.HACKATHON
            ),
            RecentRequest(
                id = "2",
                title = "Internship",
                timeSlot = "05 Jan – 08 Jan 2027",
                status = RequestStatus.APPROVED,
                iconType = RequestIconType.INTERNSHIP
            ),
            RecentRequest(
                id = "3",
                title = "Workshop / Seminar & Long Title Check",
                timeSlot = "12 Jan 2027 · 09:30 AM – 04:00 PM",
                status = RequestStatus.REJECTED,
                iconType = RequestIconType.WORKSHOP
            )
        )

        composeRule.setContent {
            EduPassTheme(darkTheme = false) {
                StudentDashboardScreen(
                    studentName = "Chandrasekhar",
                    studentDetails = "3rd Year · CSE · Section A",
                    recentRequests = sampleRequests
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onRoot().captureRoboImage("build/screenshots/batch1a_student_dashboard.png")
    }

    @Test
    fun captureHeaderWithBackButton() {
        composeRule.setContent {
            EduPassTheme(darkTheme = false) {
                PermissionDetailsScreen()
            }
        }
        composeRule.waitForIdle()
        composeRule.onRoot().captureRoboImage("build/screenshots/batch1a_header_with_back.png")
    }

    @Test
    fun captureHeaderWithoutBackButton() {
        composeRule.setContent {
            EduPassTheme(darkTheme = false) {
                StudentProfileScreen(
                    profileData = StudentProfileData(
                        name = "Chandrasekhar",
                        initials = "CS",
                        course = "B.Tech · CSE",
                        rollNumber = "23L31A0501",
                        year = "3rd Year",
                        section = "A",
                        semester = "Semester 6"
                    )
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onRoot().captureRoboImage("build/screenshots/batch1a_header_without_back.png")
    }
}
