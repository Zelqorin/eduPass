package com.edupass.app.ui.principal.notifications

import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import com.edupass.app.data.remote.dto.NotificationDto
import com.edupass.app.data.repository.NotificationRepository
import com.edupass.app.ui.faculty.FacultyTypography
import com.edupass.app.ui.faculty.notifications.FacultyNotificationsScreen
import com.edupass.app.ui.theme.EduPassTheme
import kotlinx.coroutines.launch

// ---------------------------------------------------------------------------
// Data Models (kept for source compatibility)
// ---------------------------------------------------------------------------

data class PrincipalNotification(
    val id: String,
    val title: String,
    val message: String,
    val timestamp: String,
    val clockColor: Color? = null,
    val isToday: Boolean = true,
    val isRead: Boolean = false
)

enum class PrincipalNavDestination(val label: String) {
    HOME("Home"),
    MY_SECTIONS("My sections"),
    LIVE("Live"),
    PROFILE("Profile")
}

// ---------------------------------------------------------------------------
// Unified Principal Notifications Screen (reuses the Faculty Notifications UI)
// ---------------------------------------------------------------------------

@Composable
fun PrincipalNotificationsScreen(
    modifier: Modifier = Modifier,
    accessToken: String?,
    onBackClick: () -> Unit = {},
    onHomeNavClick: () -> Unit = {},
    onMySectionsNavClick: () -> Unit = {},
    onLiveNavClick: () -> Unit = {},
    onProfileNavClick: () -> Unit = {},
    onUnreadCountChanged: (Int) -> Unit = {},
    onNotificationItemClick: (String, String?) -> Unit = { _, _ -> },
    onNotificationDtoClick: ((NotificationDto) -> Unit)? = null
) {
    val context = LocalContext.current
    val notificationRepository = remember { NotificationRepository() }
    val coroutineScope = rememberCoroutineScope()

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
            notificationRepository.getNotifications(accessToken = token, page = 1, pageSize = 50)
                .onSuccess { dtos ->
                    notifications = dtos
                    onUnreadCountChanged(dtos.count { !it.is_read })
                }
                .onFailure { err ->
                    errorMessage = err.message ?: "Unable to load notifications."
                }
            isLoading = false
        }
    }

    fun markAsRead(notificationId: String) {
        val token = accessToken ?: return
        coroutineScope.launch {
            notificationRepository.markAsRead(token, notificationId)
                .onSuccess {
                    val updated = notifications.map { item ->
                        if (item.id == notificationId) item.copy(is_read = true) else item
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
            notificationRepository.clearAll(token)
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
            userRole = "principal",
            onBackClick = onBackClick,
            onRetryClick = { loadNotifications() },
            onClearAllClick = { clearAllNotifications() },
            onNotificationClick = { dto ->
                if (!dto.is_read) {
                    markAsRead(dto.id)
                }
                if (onNotificationDtoClick != null) {
                    onNotificationDtoClick(dto)
                } else {
                    onNotificationItemClick(dto.id, dto.request_id)
                }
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
fun PrincipalNotificationsScreenPreview() {
    EduPassTheme {
        PrincipalNotificationsScreen(
            accessToken = null
        )
    }
}
