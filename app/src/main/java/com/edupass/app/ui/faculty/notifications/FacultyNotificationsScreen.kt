package com.edupass.app.ui.faculty.notifications

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.edupass.app.data.remote.dto.NotificationDto
import com.edupass.app.ui.components.EduPassEmptyState
import com.edupass.app.ui.components.EduPassErrorState
import com.edupass.app.ui.components.EduPassTopHeader
import com.edupass.app.ui.faculty.FacultyColors
import com.edupass.app.ui.faculty.FacultyDimens
import com.edupass.app.ui.faculty.FacultyIcons
import com.edupass.app.ui.notifications.NotificationNavigator
import com.edupass.app.ui.theme.EduPassBlue
import com.edupass.app.ui.theme.EduPassCardBorder
import com.edupass.app.ui.theme.EduPassDimens
import com.edupass.app.ui.theme.EduPassInfoBg
import com.edupass.app.ui.theme.EduPassInfoBorder
import com.edupass.app.ui.theme.EduPassNeutralSoft
import com.edupass.app.ui.theme.EduPassRed
import com.edupass.app.ui.theme.EduPassSuccess
import com.edupass.app.ui.theme.EduPassSuccessSoft
import com.edupass.app.ui.theme.EduPassTheme
import com.edupass.app.ui.theme.EduPassWarning
import com.edupass.app.ui.theme.EduPassWarningSoft
import com.edupass.app.ui.theme.EduPassWhite
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

private val notificationTimeFormatter = DateTimeFormatter.ofPattern("HH:mm", Locale.getDefault())
private val notificationDateTimeFormatter = DateTimeFormatter.ofPattern("dd MMM yyyy · HH:mm", Locale.getDefault())

private fun parseNotificationZoned(iso: String): ZonedDateTime? {
    return try {
        OffsetDateTime.parse(iso).atZoneSameInstant(ZoneId.systemDefault())
    } catch (_: Exception) {
        null
    }
}

internal fun formatNotificationTimestamp(
    iso: String,
    today: LocalDate = LocalDate.now(ZoneId.systemDefault())
): String {
    val zoned = parseNotificationZoned(iso) ?: return iso
    val date = zoned.toLocalDate()
    return when (date) {
        today -> zoned.format(notificationTimeFormatter)
        today.minusDays(1) -> "Yesterday \u00B7 ${zoned.format(notificationTimeFormatter)}"
        else -> zoned.format(notificationDateTimeFormatter)
    }
}

internal fun groupNotificationsByDay(
    notifications: List<NotificationDto>,
    today: LocalDate = LocalDate.now(ZoneId.systemDefault())
): List<Pair<String, List<NotificationDto>>> {
    val todayItems = mutableListOf<NotificationDto>()
    val yesterdayItems = mutableListOf<NotificationDto>()
    val earlierItems = mutableListOf<NotificationDto>()

    notifications.forEach { dto ->
        val date = parseNotificationZoned(dto.created_at)?.toLocalDate()
        when (date) {
            today -> todayItems.add(dto)
            today.minusDays(1) -> yesterdayItems.add(dto)
            else -> earlierItems.add(dto)
        }
    }

    return buildList {
        if (todayItems.isNotEmpty()) add("Today" to todayItems)
        if (yesterdayItems.isNotEmpty()) add("Yesterday" to yesterdayItems)
        if (earlierItems.isNotEmpty()) add("Earlier" to earlierItems)
    }
}

private fun extractContextLine(dto: NotificationDto): String? {
    val map = dto.data ?: return null
    val studentName = (map["student_name"] as? String)?.trim().orEmpty()
    val rollNumber = (map["roll_number"] as? String)?.trim().orEmpty()
    val typeName = ((map["permission_type_name"] ?: map["permission_type"]) as? String)?.trim().orEmpty()
    return listOf(studentName, rollNumber, typeName)
        .filter { it.isNotBlank() }
        .joinToString(" \u00B7 ")
        .ifBlank { null }
}

private fun isNavigableForRole(dto: NotificationDto, userRole: String): Boolean {
    val dest = NotificationNavigator.destinationKey(
        eventType = dto.event_type,
        requestId = dto.request_id,
        userRole = userRole
    )
    return dest != null && dest != NotificationNavigator.DEST_NOTIFICATIONS
}

@Composable
fun FacultyNotificationsScreen(
    modifier: Modifier = Modifier,
    notifications: List<NotificationDto> = emptyList(),
    isLoading: Boolean = false,
    isClearingAll: Boolean = false,
    errorMessage: String? = null,
    userRole: String = "faculty",
    todayOverride: LocalDate = LocalDate.now(ZoneId.systemDefault()),
    onBackClick: () -> Unit = {},
    onRetryClick: () -> Unit = {},
    onClearAllClick: () -> Unit = {},
    onNotificationClick: (NotificationDto) -> Unit = {}
) {
    val isStudent = userRole.equals("student", ignoreCase = true)
    val listState = rememberLazyListState()
    val showStickyDivider by remember {
        derivedStateOf { listState.canScrollBackward }
    }
    val unreadCount = remember(notifications) {
        notifications.count { !it.is_read }
    }
    val grouped = remember(notifications, todayOverride) {
        groupNotificationsByDay(notifications, todayOverride)
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = FacultyColors.Background,
        topBar = {
            EduPassTopHeader(
                showBackButton = true,
                onBackClick = onBackClick,
                showNotificationBell = false
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Sticky Header: Compact title + unread count + Clear all
            Surface(
                color = FacultyColors.Background,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                start = FacultyDimens.ScreenPadding,
                                end = FacultyDimens.ScreenPadding,
                                top = 12.dp,
                                bottom = 10.dp
                            ),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(EduPassInfoBg),
                                contentAlignment = Alignment.Center
                            ) {
                                Image(
                                    imageVector = FacultyIcons.Bell(EduPassBlue),
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            if (!isLoading && errorMessage == null && unreadCount > 0) {
                                val badgeText = if (unreadCount > 99) "99+" else unreadCount.toString()
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .offset(x = 5.dp, y = (-5).dp)
                                        .defaultMinSize(minWidth = 17.dp, minHeight = 17.dp)
                                        .clip(CircleShape)
                                        .background(EduPassRed)
                                        .padding(horizontal = 4.dp)
                                ) {
                                    Text(
                                        text = badgeText,
                                        color = EduPassWhite,
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Notifications",
                                color = FacultyColors.Navy,
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = (-0.3).sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (!isLoading && errorMessage == null && unreadCount > 0) {
                                    "$unreadCount unread update${if (unreadCount == 1) "" else "s"}"
                                } else {
                                    "Permission updates and reminders"
                                },
                                color = FacultyColors.Slate,
                                fontSize = 12.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        if (!isLoading && errorMessage == null && notifications.isNotEmpty()) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (isClearingAll) "Clearing..." else "Clear all",
                                color = Color(0xFFB91C1C),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(FacultyColors.RedSoft)
                                    .alpha(if (isClearingAll) 0.6f else 1f)
                                    .clickable(
                                        enabled = !isClearingAll,
                                        role = Role.Button,
                                        onClickLabel = "Clear all notifications",
                                        onClick = onClearAllClick
                                    )
                                    .padding(horizontal = 11.dp, vertical = 6.dp)
                            )
                        }
                    }

                    if (showStickyDivider) {
                        HorizontalDivider(
                            thickness = EduPassDimens.DividerThickness,
                            color = EduPassCardBorder
                        )
                    }
                }
            }

            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(
                    start = FacultyDimens.ScreenPadding,
                    end = FacultyDimens.ScreenPadding,
                    top = 6.dp,
                    bottom = 24.dp
                ),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                when {
                    // Always hide stale rows while loading
                    isLoading -> {
                        items(count = 4, key = { "notif-skeleton-$it" }) {
                            NotificationSkeletonCard()
                        }
                    }
                    errorMessage != null && notifications.isEmpty() -> {
                        item(key = "notif-error") {
                            EduPassErrorState(
                                message = errorMessage,
                                onRetryClick = onRetryClick
                            )
                        }
                    }
                    notifications.isEmpty() -> {
                        item(key = "notif-empty") {
                            EduPassEmptyState(
                                title = "No notifications yet",
                                message = if (isStudent) {
                                    "You will see new permission updates here."
                                } else {
                                    "You will see new permission requests and reminders here."
                                }
                            )
                        }
                    }
                    else -> {
                        grouped.forEach { (sectionLabel, itemsInSection) ->
                            item(key = "notif-section-$sectionLabel") {
                                Text(
                                    text = sectionLabel,
                                    color = FacultyColors.Slate,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(top = 6.dp, bottom = 2.dp)
                                )
                            }
                            items(
                                items = itemsInSection,
                                key = { it.id }
                            ) { dto ->
                                FacultyNotificationCard(
                                    notification = dto,
                                    userRole = userRole,
                                    today = todayOverride,
                                    onClick = { onNotificationClick(dto) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Notification Card
// ---------------------------------------------------------------------------

private data class EventIconStyle(
    val icon: ImageVector,
    val background: Color
)

private fun eventIconStyle(eventType: String?, isRead: Boolean): EventIconStyle {
    val bgOverride = if (isRead) EduPassNeutralSoft else null
    return when (eventType?.trim()?.lowercase()) {
        "permission_submitted" -> EventIconStyle(
            icon = FacultyIcons.Inbox(if (isRead) FacultyColors.Slate else EduPassBlue),
            background = bgOverride ?: EduPassInfoBg
        )
        "pending_approval_reminder" -> EventIconStyle(
            icon = FacultyIcons.Clock(if (isRead) FacultyColors.Slate else EduPassWarning),
            background = bgOverride ?: EduPassWarningSoft
        )
        "permission_approved" -> EventIconStyle(
            icon = FacultyIcons.CheckCircle(if (isRead) FacultyColors.Slate else EduPassSuccess),
            background = bgOverride ?: EduPassSuccessSoft
        )
        "permission_rejected", "permission_expired", "permission_expiry_warning" -> EventIconStyle(
            icon = FacultyIcons.Alert(if (isRead) FacultyColors.Slate else Color(0xFFB91C1C)),
            background = bgOverride ?: FacultyColors.RedSoft
        )
        else -> EventIconStyle(
            icon = FacultyIcons.Bell(if (isRead) FacultyColors.Slate else EduPassBlue),
            background = bgOverride ?: EduPassInfoBg
        )
    }
}

@Composable
private fun FacultyNotificationCard(
    notification: NotificationDto,
    userRole: String,
    today: LocalDate,
    onClick: () -> Unit
) {
    val isUnread = !notification.is_read
    val isStudent = userRole.equals("student", ignoreCase = true)
    val iconStyle = eventIconStyle(notification.event_type, notification.is_read)
    val contextLine = remember(notification.data) { extractContextLine(notification) }
    val timestampText = remember(notification.created_at, today) {
        formatNotificationTimestamp(notification.created_at, today)
    }
    val hasDeepLink = remember(notification.event_type, notification.request_id, userRole) {
        isNavigableForRole(notification, userRole)
    }

    val cardShape = RoundedCornerShape(16.dp)
    val containerColor = if (isUnread) FacultyColors.White else FacultyColors.Panel
    val borderColor = if (isUnread) EduPassInfoBorder else FacultyColors.BorderSoft

    Card(
        shape = cardShape,
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = BorderStroke(1.dp, borderColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(cardShape)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.Top
        ) {
            Box(
                modifier = Modifier
                    .padding(top = 1.dp)
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(iconStyle.background),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    imageVector = iconStyle.icon,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
            }

            Spacer(modifier = Modifier.width(11.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = notification.title,
                        color = if (isUnread) FacultyColors.Navy else FacultyColors.Slate,
                        fontSize = 14.5.sp,
                        fontWeight = if (isUnread) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (isUnread) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(EduPassBlue)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(3.dp))

                Text(
                    text = notification.message,
                    color = if (isUnread) FacultyColors.Navy.copy(alpha = 0.8f) else FacultyColors.Slate,
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )

                if (contextLine != null) {
                    Spacer(modifier = Modifier.height(5.dp))
                    Text(
                        text = contextLine,
                        color = EduPassBlue.copy(alpha = if (isUnread) 0.95f else 0.7f),
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = timestampText,
                        color = FacultyColors.Muted,
                        fontSize = 11.5.sp,
                        maxLines = 1
                    )
                    if (hasDeepLink) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = if (isStudent) "View" else "Review",
                                color = if (isUnread) EduPassBlue else FacultyColors.Slate,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(modifier = Modifier.width(2.dp))
                            Image(
                                imageVector = FacultyIcons.ChevronRight(
                                    color = if (isUnread) EduPassBlue else FacultyColors.Slate,
                                    stroke = 2.2f
                                ),
                                contentDescription = null,
                                modifier = Modifier.size(11.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Skeleton Loading Card
// ---------------------------------------------------------------------------

@Composable
private fun NotificationSkeletonCard() {
    val transition = rememberInfiniteTransition(label = "NotifSkeletonPulse")
    val alpha by transition.animateFloat(
        initialValue = 0.45f,
        targetValue = 0.9f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 700),
            repeatMode = RepeatMode.Reverse
        ),
        label = "NotifSkeletonAlpha"
    )
    val shimmerColor = Color(0xFFE2E8F0)

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = FacultyColors.White),
        border = BorderStroke(1.dp, FacultyColors.Border),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .alpha(alpha)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.Top
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(shimmerColor)
            )
            Spacer(modifier = Modifier.width(11.dp))
            Column(modifier = Modifier.weight(1f)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.6f)
                        .height(14.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(shimmerColor)
                )
                Spacer(modifier = Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.92f)
                        .height(11.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(shimmerColor)
                )
                Spacer(modifier = Modifier.height(5.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.32f)
                        .height(10.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(shimmerColor)
                )
            }
        }
    }
}

@Preview(showBackground = true, showSystemUi = true, device = "spec:width=390dp,height=844dp,dpi=420")
@Composable
fun FacultyNotificationsPreview() {
    EduPassTheme { FacultyNotificationsScreen() }
}
