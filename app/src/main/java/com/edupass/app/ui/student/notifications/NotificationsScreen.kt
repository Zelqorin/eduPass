package com.edupass.app.ui.student.notifications

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.edupass.app.ui.theme.EduPassBlue
import com.edupass.app.ui.theme.EduPassCardBorder
import com.edupass.app.ui.theme.EduPassNavy
import com.edupass.app.ui.theme.EduPassScreenBg
import com.edupass.app.ui.theme.EduPassTextMuted
import com.edupass.app.ui.theme.EduPassTextSecondary
import com.edupass.app.ui.theme.EduPassTheme
import com.edupass.app.ui.theme.EduPassWhite
import com.edupass.app.ui.components.EduPassTopHeader
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

// ---------------------------------------------------------------------------
// Notification Data Model (UI)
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
// Main Screen Composable
// ---------------------------------------------------------------------------

@Composable
fun NotificationsScreen(
    accessToken: String?,
    modifier: Modifier = Modifier,
    onBackClick: () -> Unit = {},
    onNotificationHeaderClick: () -> Unit = {},
    onNotificationItemClick: (NotificationItem) -> Unit = {}
) {
    val coroutineScope = rememberCoroutineScope()

    var notifications by remember {
        mutableStateOf<List<NotificationItem>>(emptyList())
    }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var page by remember { mutableStateOf(1) }
    var isRefreshing by remember { mutableStateOf(false) }

    val unreadCount = notifications.count { !it.isRead }
    val allRead = notifications.isNotEmpty() && notifications.all { it.isRead }

    fun loadNotifications() {
        coroutineScope.launch {
            val token = accessToken ?: run {
                isLoading = false
                return@launch
            }
            isLoading = true
            errorMessage = null
            val result = com.edupass.app.data.repository.NotificationRepository()
                .getNotifications(accessToken = token, page = page, pageSize = 20)
            result.onSuccess { list ->
                notifications = list.map { dto ->
                    NotificationItem(
                        id = dto.id,
                        title = dto.title,
                        message = dto.message,
                        timestamp = dto.created_at,
                        hasClockIcon = true,
                        isRead = dto.is_read,
                        isToday = true,
                        eventType = dto.event_type,
                        requestId = dto.request_id
                    )
                }
                isLoading = false
                isRefreshing = false
            }.onFailure { err ->
                isLoading = false
                isRefreshing = false
                if (err.message?.isNotBlank() == true) {
                    errorMessage = err.message
                } else {
                    errorMessage = "Unable to load notifications."
                }
            }
        }
    }

    fun markAsRead(notificationId: String) {
        coroutineScope.launch {
            val token = accessToken ?: return@launch
            val result = com.edupass.app.data.repository.NotificationRepository()
                .markAsRead(accessToken = token, notificationId = notificationId)
            result.onSuccess {
                notifications = notifications.map {
                    if (it.id == notificationId) it.copy(isRead = true) else it
                }
            }.onFailure {
                // Silent failure - read status will sync on next refresh
            }
        }
    }

    fun markAllAsRead() {
        coroutineScope.launch {
            val token = accessToken ?: return@launch
            val result = com.edupass.app.data.repository.NotificationRepository()
                .markAllAsRead(accessToken = token)
            result.onSuccess {
                notifications = notifications.map { it.copy(isRead = true) }
            }.onFailure {
                // Silent failure - read status will sync on next refresh
            }
        }
    }

    fun onItemClick(item: NotificationItem) {
        if (!item.isRead) {
            markAsRead(item.id)
        }
        onNotificationItemClick(item)
    }

    // Initial load
    var initialized by remember { mutableStateOf(false) }
    if (!initialized) {
        initialized = true
        loadNotifications()
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = EduPassScreenBg,
        topBar = {
            EduPassTopHeader(onNotificationClick = onNotificationHeaderClick)
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.Start
        ) {
            // 1. Blue Notifications Banner Card with inline back arrow next to "Notifications"
            NotificationsBannerCard(onBackClick = onBackClick)

            Spacer(modifier = Modifier.height(18.dp))

            // 2. Unread count badge
            if (unreadCount > 0) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "$unreadCount unread",
                        color = EduPassNavy,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = EduPassBlue.copy(alpha = 0.12f),
                        border = BorderStroke(
                            1.dp,
                            EduPassBlue.copy(alpha = 0.35f)
                        ),
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable(enabled = !allRead) {
                                markAllAsRead()
                            }
                    ) {
                        Text(
                            text = if (allRead) "All read" else "Mark all as read",
                            color = EduPassBlue,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
            }

            // 3. Loading / Empty / Error / Content
            if (isLoading && notifications.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = 48.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Loading notifications…",
                        color = EduPassTextSecondary,
                        fontSize = 14.sp
                    )
                }
            } else if (notifications.isEmpty() && errorMessage == null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = 48.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Image(
                            imageVector = NotificationIcons.Empty,
                            contentDescription = "No notifications",
                            modifier = Modifier.size(64.dp)
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "No notifications yet",
                            color = EduPassTextMuted,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "You’ll see new permission updates here.",
                            color = EduPassTextMuted,
                            fontSize = 13.sp
                        )
                    }
                }
            } else if (errorMessage != null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = 48.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = errorMessage ?: "Unable to load notifications.",
                            color = EduPassTextSecondary,
                            fontSize = 14.sp
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = EduPassBlue.copy(alpha = 0.1f),
                            modifier = Modifier.clickable { loadNotifications() }
                        ) {
                            Text(
                                text = "Retry",
                                color = EduPassBlue,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            } else {
                // Content - notifications list with pull-to-refresh simulated
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    notifications.forEach { item ->
                        NotificationCard(
                            item = item,
                            onClick = { onItemClick(item) }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

// ---------------------------------------------------------------------------
// Blue Notification Banner
// ---------------------------------------------------------------------------

@Composable
private fun NotificationsBannerCard(
    onBackClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF3882F6),
                        Color(0xFF2563EB)
                    )
                )
            )
            .padding(22.dp)
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color.White.copy(alpha = 0.18f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.30f)),
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onBackClick() }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Image(
                            imageVector = NotificationIcons.BackArrowWhite,
                            contentDescription = "Back",
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Text(
                    text = "Notifications",
                    color = Color.White,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.5).sp
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Your latest EduPass updates",
                color = Color.White.copy(alpha = 0.85f),
                fontSize = 14.5.sp,
                fontWeight = FontWeight.Normal
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Reusable Notification Card
// ---------------------------------------------------------------------------

@Composable
private fun NotificationCard(
    item: NotificationItem,
    onClick: () -> Unit
) {
    val cardBg = if (item.isRead) Color(0xFFF1F5F9) else EduPassWhite
    val cardBorder = if (item.isRead) EduPassCardBorder.copy(alpha = 0.7f) else EduPassCardBorder
    val contentAlpha = if (item.isRead) 0.58f else 1f
    val titleColor = if (item.isRead) EduPassTextSecondary else EduPassNavy
    val titleWeight = if (item.isRead) FontWeight.Medium else FontWeight.Bold

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = cardBg),
        border = BorderStroke(1.dp, cardBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .alpha(contentAlpha)
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalAlignment = Alignment.Top
        ) {
            if (item.hasClockIcon) {
                Image(
                    imageVector = NotificationIcons.Clock,
                    contentDescription = null,
                    modifier = Modifier
                        .padding(top = 2.dp)
                        .size(20.dp)
                )
                Spacer(modifier = Modifier.width(14.dp))
            }

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = item.title,
                        color = titleColor,
                        fontSize = 15.sp,
                        fontWeight = titleWeight,
                        modifier = Modifier.weight(1f)
                    )
                    if (!item.isRead) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .background(EduPassBlue, CircleShape)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = item.message,
                    color = EduPassTextSecondary,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Normal,
                    lineHeight = 18.sp
                )

                if (item.timestamp.isNotBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = item.timestamp,
                        color = if (item.isRead) EduPassTextMuted else EduPassTextSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Normal
                    )
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Standalone Vector Icons
// ---------------------------------------------------------------------------

private object NotificationIcons {

    val BackArrowWhite: ImageVector = ImageVector.Builder(
        name = "BackArrowWhite",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).path(
        stroke = SolidColor(EduPassWhite),
        strokeLineWidth = 2f
    ) {
        moveTo(19f, 12f)
        lineTo(5f, 12f)
        moveTo(12f, 19f)
        lineTo(5f, 12f)
        lineTo(12f, 5f)
    }.build()

    val Clock: ImageVector = ImageVector.Builder(
        name = "ClockOutline",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).path(
        stroke = SolidColor(EduPassNavy),
        strokeLineWidth = 1.8f
    ) {
        moveTo(12f, 21f)
        curveTo(16.97f, 21f, 21f, 16.97f, 21f, 12f)
        curveTo(21f, 7.03f, 16.97f, 3f, 12f, 3f)
        curveTo(7.03f, 3f, 3f, 7.03f, 3f, 12f)
        curveTo(3f, 16.97f, 7.03f, 21f, 12f, 21f)
        close()
        moveTo(12f, 7f)
        lineTo(12f, 12f)
        lineTo(15.5f, 14.5f)
    }.build()

    val Empty: ImageVector = ImageVector.Builder(
        name = "Empty",
        defaultWidth = 64.dp,
        defaultHeight = 64.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).path(
        stroke = SolidColor(EduPassCardBorder.copy(alpha = 0.3f)),
        strokeLineWidth = 1.5f
    ) {
        moveTo(2f, 12f)
        curveTo(2f, 6.48f, 6.48f, 2f, 12f, 2f)
        curveTo(17.52f, 2f, 22f, 6.48f, 22f, 12f)
        curveTo(22f, 17.52f, 17.52f, 22f, 12f, 22f)
        curveTo(6.48f, 22f, 2f, 17.52f, 2f, 12f)
        close()
        moveTo(12f, 7f)
        lineTo(12f, 12f)
        lineTo(15.5f, 14.5f)
    }.build()
}

// ---------------------------------------------------------------------------
// Preview
// ---------------------------------------------------------------------------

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
