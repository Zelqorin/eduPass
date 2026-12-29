package com.edupass.app.ui.faculty

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import com.edupass.app.data.remote.dto.NotificationDto
import com.edupass.app.ui.faculty.dashboard.FacultyDashboardScreen
import com.edupass.app.ui.faculty.notifications.FacultyNotificationsScreen
import com.edupass.app.ui.faculty.notifications.formatNotificationTimestamp
import com.edupass.app.ui.faculty.notifications.groupNotificationsByDay
import com.edupass.app.ui.notifications.NotificationNavigator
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
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w390dp-h920dp-xxhdpi")
class FacultyNotificationsBatch2EScreenshotsTest {

    init {
        System.setProperty("roborazzi.test.record", "true")
    }

    @get:Rule
    val composeRule = createComposeRule()

    private val zone = ZoneId.systemDefault()
    private val fixedToday = LocalDate.of(2026, 12, 29)

    private fun iso(year: Int, month: Int, day: Int, hour: Int, minute: Int): String =
        ZonedDateTime.of(year, month, day, hour, minute, 0, 0, zone).toOffsetDateTime().toString()

    private val sampleNotifications = listOf(
        NotificationDto(
            id = "n-1",
            user_id = "fac-1",
            title = "New permission request",
            message = "Arjun Kumar submitted a Hackathon request awaiting your approval.",
            is_read = false,
            created_at = iso(2026, 12, 29, 10, 15),
            event_type = "permission_submitted",
            request_id = "req-101",
            data = mapOf(
                "student_name" to "Arjun Kumar",
                "roll_number" to "23L31A0512",
                "permission_type_name" to "Hackathon"
            )
        ),
        NotificationDto(
            id = "n-2",
            user_id = "fac-1",
            title = "Pending approval reminder",
            message = "Sneha Reddy's Internship request has been waiting for over 24 hours.",
            is_read = false,
            created_at = iso(2026, 12, 29, 9, 0),
            event_type = "pending_approval_reminder",
            request_id = "req-102"
        ),
        NotificationDto(
            id = "n-3",
            user_id = "fac-1",
            title = "Request approved by HOD",
            message = "Priya Nair's Workshop permission received final approval.",
            is_read = true,
            created_at = iso(2026, 12, 28, 16, 40),
            event_type = "permission_approved",
            request_id = "req-103"
        ),
        NotificationDto(
            id = "n-4",
            user_id = "fac-1",
            title = "Campus announcement",
            message = "Winter semester permission guidelines have been updated.",
            is_read = true,
            created_at = iso(2026, 12, 24, 11, 20),
            event_type = "general_announcement",
            request_id = null
        )
    )

    @Test
    fun capturePopulatedGroupedNotificationsAndVerifyInteractions() {
        var clickedNotification: NotificationDto? = null
        var markAllClicked = false
        var backClicked = false

        // Unit verification of grouping and timestamp formatting
        val groups = groupNotificationsByDay(sampleNotifications, fixedToday)
        assertEquals(listOf("Today", "Yesterday", "Earlier"), groups.map { it.first })
        assertEquals(2, groups[0].second.size)
        assertEquals(1, groups[1].second.size)
        assertEquals(1, groups[2].second.size)
        assertEquals("10:15", formatNotificationTimestamp(sampleNotifications[0].created_at, fixedToday))
        assertEquals("Yesterday · 16:40", formatNotificationTimestamp(sampleNotifications[2].created_at, fixedToday))

        // Unit verification of faculty notification routing
        assertEquals(
            NotificationNavigator.DEST_FACULTY_REVIEW_REQUEST,
            NotificationNavigator.destinationKey("permission_submitted", "req-101", "faculty")
        )
        assertEquals(
            NotificationNavigator.DEST_FACULTY_REQUESTS,
            NotificationNavigator.destinationKey("pending_approval_reminder", null, "faculty")
        )
        assertEquals(
            NotificationNavigator.DEST_NOTIFICATIONS,
            NotificationNavigator.destinationKey("general_announcement", null, "faculty")
        )

        composeRule.setContent {
            EduPassTheme(darkTheme = false) {
                FacultyTypography {
                    FacultyNotificationsScreen(
                        notifications = sampleNotifications,
                        todayOverride = fixedToday,
                        onBackClick = { backClicked = true },
                        onMarkAllReadClick = { markAllClicked = true },
                        onNotificationClick = { clickedNotification = it }
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("2 unread updates").assertExists()
        composeRule.onNodeWithText("Today").assertExists()
        composeRule.onNodeWithText("Yesterday").assertExists()
        composeRule.onNodeWithText("Earlier").assertExists()
        composeRule.onNodeWithText("Arjun Kumar · 23L31A0512 · Hackathon").assertExists()
        composeRule.onRoot().captureRoboImage("build/screenshots/batch2e_faculty_notifications_populated.png")

        composeRule.onNodeWithText("New permission request").performClick()
        assertEquals("n-1", clickedNotification?.id)

        composeRule.onNodeWithText("Mark all read").performClick()
        assertTrue(markAllClicked)

        composeRule.onNodeWithContentDescription("Back").performClick()
        assertTrue(backClicked)
    }

    @Test
    fun captureUnreadAndReadOnlyComparison() {
        val pair = listOf(sampleNotifications[0], sampleNotifications[2])
        composeRule.setContent {
            EduPassTheme(darkTheme = false) {
                FacultyTypography {
                    FacultyNotificationsScreen(
                        notifications = pair,
                        todayOverride = fixedToday
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("1 unread update").assertExists()
        composeRule.onRoot().captureRoboImage("build/screenshots/batch2e_faculty_notifications_unread_read.png")
    }

    @Test
    fun captureNotificationsEmptyState() {
        composeRule.setContent {
            EduPassTheme(darkTheme = false) {
                FacultyTypography {
                    FacultyNotificationsScreen(
                        notifications = emptyList(),
                        isLoading = false,
                        todayOverride = fixedToday
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("No notifications yet").assertExists()
        composeRule.onRoot().captureRoboImage("build/screenshots/batch2e_faculty_notifications_empty.png")
    }

    @Test
    fun captureNotificationsSkeletonHidesStaleRows() {
        composeRule.setContent {
            EduPassTheme(darkTheme = false) {
                FacultyTypography {
                    FacultyNotificationsScreen(
                        notifications = sampleNotifications, // Must NOT show stale rows while loading
                        isLoading = true,
                        todayOverride = fixedToday
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("New permission request").assertDoesNotExist()
        composeRule.onRoot().captureRoboImage("build/screenshots/batch2e_faculty_notifications_skeleton.png")
    }

    @Test
    fun captureNotificationsErrorAndRetryState() {
        var retried = false
        composeRule.setContent {
            EduPassTheme(darkTheme = false) {
                FacultyTypography {
                    FacultyNotificationsScreen(
                        notifications = emptyList(),
                        isLoading = false,
                        errorMessage = "Unable to load notifications.",
                        todayOverride = fixedToday,
                        onRetryClick = { retried = true }
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Unable to load notifications.").assertExists()
        composeRule.onRoot().captureRoboImage("build/screenshots/batch2e_faculty_notifications_error.png")

        composeRule.onNodeWithText("Retry").performClick()
        assertTrue(retried)
    }

    @Test
    fun dashboardBellIconInvokesNotificationCallback() {
        var bellClicked = false
        composeRule.setContent {
            EduPassTheme(darkTheme = false) {
                FacultyTypography {
                    FacultyDashboardScreen(
                        facultyName = "Dr. Meera Rao",
                        onNotificationClick = { bellClicked = true }
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithContentDescription("Notifications").performClick()
        assertTrue(bellClicked)
    }
}
