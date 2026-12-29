package com.edupass.app.ui.student.passes

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.edupass.app.data.remote.dto.ActivePassDto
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
class StudentPassesAndAuthScreenshotsTest {

    init {
        System.setProperty("roborazzi.test.record", "true")
    }

    @get:Rule
    val composeRule = createComposeRule()

    private val sampleToken = "a1b2c3d4e5f60718293a4b5c6d7e8f90a1b2c3d4e5f60718293a4b5c6d7e8f90"

    @Test
    fun captureActivePassesList() {
        val passes = listOf(
            ActivePassDto(
                request_id = "req-1",
                permission_type = "Hackathon",
                destination = "Innovation Hub, Block C",
                organization_name = "Vignan Innovation Cell",
                pass_code = "EDU-4F21-9A0C",
                valid_from = "2027-12-29T10:00:00+05:30",
                valid_until = "2027-12-29T16:00:00+05:30"
            ),
            ActivePassDto(
                request_id = "req-2",
                permission_type = "Internship",
                destination = "Nexora Technologies, Hyderabad",
                organization_name = "Nexora Technologies",
                pass_code = "EDU-78C2-1D4E",
                valid_from = "2027-01-05T09:00:00+05:30",
                valid_until = "2027-01-08T17:00:00+05:30",
                exit_scanned_at = "2027-01-05T09:10:00+05:30"
            ),
            // Expired pass must be filtered out automatically
            ActivePassDto(
                request_id = "req-expired",
                permission_type = "Workshop / Seminar",
                destination = "Old Hall",
                pass_code = "EDU-0000-0000",
                valid_from = "2024-01-01T09:00:00+05:30",
                valid_until = "2024-01-01T17:00:00+05:30"
            )
        )

        composeRule.setContent {
            EduPassTheme(darkTheme = false) {
                DigitalPermissionPassScreen(passes = passes)
            }
        }
        composeRule.waitForIdle()
        composeRule.onRoot().captureRoboImage("build/screenshots/batch1f_active_passes_list.png")
    }

    @Test
    fun captureActivePassesEmptyState() {
        composeRule.setContent {
            EduPassTheme(darkTheme = false) {
                DigitalPermissionPassScreen(passes = emptyList())
            }
        }
        composeRule.waitForIdle()
        composeRule.onRoot().captureRoboImage("build/screenshots/batch1f_active_passes_empty.png")
    }

    @Test
    fun captureDigitalAuthorizationValidQr() {
        composeRule.setContent {
            EduPassTheme(darkTheme = false) {
                PermissionDetailsScreen(
                    passDetails = PermissionPassDetails(
                        requestId = "req-1",
                        passCode = "EDU-4F21-9A0C",
                        studentName = "Chandrasekhar",
                        studentId = "25L35A0511",
                        permissionType = "Hackathon",
                        date = "29 Dec 2026",
                        validTime = "10:00 AM–04:00 PM",
                        destination = "Innovation Hub, Block C",
                        verifierNotice = "Verified by Prof. N. Raman · HOD",
                        statusLabel = "VALID",
                        isValid = true
                    ),
                    qrToken = sampleToken
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onRoot().captureRoboImage("build/screenshots/batch1f_digital_auth_valid.png")
    }

    @Test
    fun captureDigitalAuthorizationLongValues() {
        composeRule.setContent {
            EduPassTheme(darkTheme = false) {
                PermissionDetailsScreen(
                    passDetails = PermissionPassDetails(
                        requestId = "req-2",
                        passCode = "EDU-78C2-1D4E",
                        studentName = "Chandrasekhar Reddy",
                        studentId = "25L35A0511",
                        permissionType = "Workshop / Seminar",
                        date = "30 Dec 2026 – 02 Jan 2027",
                        validTime = "09:30 AM–05:30 PM",
                        destination = "National Research Convention Center, Auditorium Hall B, Hyderabad",
                        verifierNotice = "Verified by Dr. K. Srinivas Rao · PRINCIPAL",
                        statusLabel = "ONGOING",
                        isValid = true
                    ),
                    qrToken = sampleToken
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onRoot().captureRoboImage("build/screenshots/batch1f_digital_auth_long.png")
    }
}
