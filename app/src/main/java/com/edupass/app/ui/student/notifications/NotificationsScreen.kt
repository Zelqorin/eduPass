package com.edupass.app.ui.student.notifications

import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import com.edupass.app.data.remote.dto.NotificationDto
import com.edupass.app.data.repository.NotificationRepository
import com.edupass.app.ui.faculty.FacultyTypography
import com.edupass.app.ui.faculty.notifications.FacultyNotificationsScreen
import com.edupass.app.ui.theme.EduPassTheme
import kotlinx.coroutines.launch

// ---------------------------------------------------------------------------
// Notification Data Model (UI compatibility for callers such as HOD/Student)
// ---------------------------------------------------------------------------

data class NotificationItem(
    val id: String,
    val title: String,
    val message: String,
    val timestamp: String,
    val hasClockIcon: Boolean = false,
    val isRead: Boolean = false,
    val isToday: Boolean = true,
    val eventType: String? = null,
    val requestId: String? = null
)

// ---------------------------------------------------------------------------
// Unified Notifications Screen (reuses the Faculty Notifications UI)
// ---------------------------------------------------------------------------

@Composable
fun NotificationsScreen(
    accessToken: String?,
    modifier: Modifier = Modifier,
    userRole: String = "student",
    onBackClick: () -> Unit = {},
    onNotificationHeaderClick: () -> Unit = {},
    onUnreadCountChanged: (Int) -> Unit = {},
    onNotificationItemClick: (NotificationItem) -> Unit = {}
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val repository = remember { NotificationRepository() }

    var notifications by remember { mutableStateOf<List<NotificationDto>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var isClearingAll by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    fun loadNotifications() {
        val token = accessToken ?: run {
            isLoading = false
            notifications = emptyList()
            onUnreadCountChanged(0)
            return
        }
        coroutineScope.launch {
            isLoading = true
            errorMessage = null
            repository.getNotifications(accessToken = token, page = 1, pageSize = 50)
                .onSuccess { list ->
                    notifications = list
                    onUnreadCountChanged(list.count { !it.is_read })
                }
                .onFailure { err ->
                    errorMessage = err.message?.takeIf { it.isNotBlank() }
                        ?: "Unable to load notifications."
                }
            isLoading = false
        }
    }

    fun markAsRead(notificationId: String) {
        val token = accessToken ?: return
        coroutineScope.launch {
            repository.markAsRead(accessToken = token, notificationId = notificationId)
                .onSuccess {
                    val updated = notifications.map {
                        if (it.id == notificationId) it.copy(is_read = true) else it
                    }
                    notifications = updated
                    onUnreadCountChanged(updated.count { !it.is_read })
                }
        }
    }

    fun clearAllNotifications() {
        val token = accessToken ?: return
        if (isClearingAll) return
        coroutineScope.launch {
            isClearingAll = true
            repository.clearAll(accessToken = token)
                .onSuccess {
                    notifications = emptyList()
                    onUnreadCountChanged(0)
                }
                .onFailure { err ->
                    Toast.makeText(
                        context,
                        err.message ?: "Unable to clear notifications.",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            isClearingAll = false
        }
    }

    LaunchedEffect(accessToken) {
        loadNotifications()
    }

    FacultyTypography {
        FacultyNotificationsScreen(
            modifier = modifier,
            notifications = notifications,
            isLoading = isLoading,
            isClearingAll = isClearingAll,
            errorMessage = errorMessage,
            userRole = userRole,
            onBackClick = onBackClick,
            onRetryClick = { loadNotifications() },
            onClearAllClick = { clearAllNotifications() },
            onNotificationClick = { dto ->
                if (!dto.is_read) {
                    markAsRead(dto.id)
                }
                onNotificationItemClick(
                    NotificationItem(
                        id = dto.id,
                        title = dto.title,
                        message = dto.message,
                        timestamp = dto.created_at,
                        hasClockIcon = true,
                        isRead = true,
                        isToday = true,
                        eventType = dto.event_type,
                        requestId = dto.request_id
                    )
                )
            }
        )
    }
}

@Preview(
    showBackground = true,
    showSystemUi = true,
    device = "spec:width=390dp,height=844dp,dpi=420"
)
@Composable
fun NotificationsScreenPreview() {
    EduPassTheme {
        NotificationsScreen(
            accessToken = null,
            onBackClick = {}
        )
    }
}
