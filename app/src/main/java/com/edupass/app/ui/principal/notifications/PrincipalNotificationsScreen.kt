package com.edupass.app.ui.principal.notifications

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.statusBarsPadding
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.edupass.app.R
import com.edupass.app.data.repository.NotificationRepository
import com.edupass.app.ui.theme.EduPassBlue
import com.edupass.app.ui.theme.EduPassCardBorder
import com.edupass.app.ui.theme.EduPassNavy
import com.edupass.app.ui.theme.EduPassScreenBg
import com.edupass.app.ui.theme.EduPassTextMuted
import com.edupass.app.ui.components.EduPassTopHeader
import com.edupass.app.ui.theme.EduPassTextSecondary
import com.edupass.app.ui.theme.EduPassTheme
import com.edupass.app.ui.theme.EduPassWhite

// ---------------------------------------------------------------------------
// Data Models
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
// Main Screen Composable
// ---------------------------------------------------------------------------

@Composable
fun PrincipalNotificationsScreen(
    modifier: Modifier = Modifier,
    accessToken: String?,
    onHomeNavClick: () -> Unit = {},
    onMySectionsNavClick: () -> Unit = {},
    onLiveNavClick: () -> Unit = {},
    onProfileNavClick: () -> Unit = {}
) {
    val notificationRepository = remember { NotificationRepository() }
    val coroutineScope = rememberCoroutineScope()

    var notifications by remember { mutableStateOf<List<PrincipalNotification>>(emptyList()) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    var selectedNavIndex by remember { mutableIntStateOf(0) }

    var tokenKey by remember { mutableStateOf<String?>(null) }
    if (accessToken != null && tokenKey != accessToken) {
        tokenKey = accessToken
        coroutineScope.launch {
            isLoading = true
            errorMessage = null
            val result = notificationRepository.getNotifications(accessToken)
            result.onSuccess { dtos ->
                notifications = dtos.map { dto ->
                    PrincipalNotification(
                        id = dto.id,
                        title = dto.title,
                        message = dto.message,
                        timestamp = dto.created_at,
                        clockColor = EduPassBlue,
                        isToday = true,
                        isRead = dto.is_read
                    )
                }
            }.onFailure { err ->
                errorMessage = err.message ?: "Unable to load notifications."
            }
            isLoading = false
        }
    }

    // Mark a notification as read when tapped
    fun markAsRead(notificationId: String) {
        coroutineScope.launch {
            notificationRepository.markAsRead(accessToken ?: "", notificationId)
                .onSuccess {
                    // Update local state optimistically
                    notifications = notifications.map { item ->
                        if (item.id == notificationId) item.copy(isRead = true) else item
                    }
                }.onFailure { err ->
                    // Ignore mark-as-read failures; UI already shows the item
                }
        }
    }

    val todayItems = remember(notifications) { notifications.filter { it.isToday } }
    val earlierItems = remember(notifications) { notifications.filter { !it.isToday } }
    val allRead = remember(notifications) { notifications.all { it.isRead } }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = EduPassScreenBg,
        topBar = {
            EduPassTopHeader(showNotificationBell = false)
        },
        bottomBar = {
            PrincipalBottomNavBar(
                selectedIndex = selectedNavIndex,
                onTabSelected = { index ->
                    selectedNavIndex = index
                    when (PrincipalNavDestination.entries[index]) {
                        PrincipalNavDestination.HOME -> onHomeNavClick()
                        PrincipalNavDestination.MY_SECTIONS -> onMySectionsNavClick()
                        PrincipalNavDestination.LIVE -> onLiveNavClick()
                        PrincipalNavDestination.PROFILE -> onProfileNavClick()
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.Start
        ) {

            Spacer(modifier = Modifier.height(24.dp))

            // 2. Notifications Heading Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFEBF3FE)),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            imageVector = PrincipalNotificationIcons.Bell,
                            contentDescription = null,
                            modifier = Modifier.size(19.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Text(
                        text = "Notifications",
                        color = EduPassNavy,
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.5).sp
                    )
                }

                Text(
                    text = "Mark all as read",
                    color = if (allRead) EduPassTextSecondary.copy(alpha = 0.6f) else EduPassBlue,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        notifications = notifications.map { it.copy(isRead = true) }
                    }
                )
            }

            Spacer(modifier = Modifier.height(22.dp))

            // 3. Loading / Error state
            if (isLoading && notifications.isEmpty()) {
                Text(
                    text = "Loading notifications…",
                    color = EduPassTextSecondary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Normal
                )
                Spacer(modifier = Modifier.height(24.dp))
            }

            if (errorMessage != null && notifications.isEmpty()) {
                Text(
                    text = errorMessage ?: "Unable to load notifications.",
                    color = Color(0xFFDC2626),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Normal
                )
                Spacer(modifier = Modifier.height(24.dp))
            }

            // 4. "Today" Section
            if (notifications.isNotEmpty()) {
                Text(
                    text = "Today",
                    color = EduPassNavy,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(14.dp))

                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    todayItems.forEach { item ->
                        PrincipalNotificationCard(
                            item = item,
                            onClick = {
                                markAsRead(item.id)
                                notifications = notifications.map {
                                    if (it.id == item.id) it.copy(isRead = !it.isRead) else it
                                }
                            }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                // 5. "Earlier" Section
                Text(
                    text = "Earlier",
                    color = EduPassNavy,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(14.dp))

                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    earlierItems.forEach { item ->
                        PrincipalNotificationCard(
                            item = item,
                            onClick = {
                                markAsRead(item.id)
                                notifications = notifications.map {
                                    if (it.id == item.id) it.copy(isRead = !it.isRead) else it
                                }
                            }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }

}
// ---------------------------------------------------------------------------
// Header Component
    // ---------------------------------------------------------------------------

    @Composable
    private fun PrincipalTopHeader() {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(
                    painter = painterResource(id = R.drawable.ic_edupass_logo),
                    contentDescription = "VIIT Crest",
                    modifier = Modifier.size(36.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "EduPass",
                    color = EduPassNavy,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Text(
                text = "Principal",
                color = EduPassTextSecondary,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }

    // ---------------------------------------------------------------------------
    // Notification Card Component
    // ---------------------------------------------------------------------------

    @Composable
    private fun PrincipalNotificationCard(
        item: PrincipalNotification,
        onClick: () -> Unit
    ) {
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = EduPassWhite),
            border = BorderStroke(1.dp, EduPassCardBorder),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onClick() }
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.Top
            ) {
                // Optional Clock Icon on the left
                if (item.clockColor != null) {
                    Image(
                        imageVector = PrincipalNotificationIcons.clockWithColor(item.clockColor),
                        contentDescription = null,
                        modifier = Modifier
                            .padding(top = 1.dp)
                            .size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                }

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = item.title,
                            color = EduPassNavy,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )

                        Text(
                            text = item.timestamp,
                            color = EduPassTextSecondary,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Normal
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = item.message,
                        color = EduPassTextSecondary,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Normal,
                        lineHeight = 18.sp
                    )
                }
            }
        }
    }

    // ---------------------------------------------------------------------------
    // Principal Bottom Navigation Bar
    // ---------------------------------------------------------------------------

    @Composable
    private fun PrincipalBottomNavBar(
        selectedIndex: Int,
        onTabSelected: (Int) -> Unit
    ) {
        Surface(
            color = EduPassWhite,
            border = BorderStroke(1.dp, EduPassCardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceAround,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val tabs = PrincipalNavDestination.entries
                tabs.forEachIndexed { index, destination ->
                    val isSelected = index == selectedIndex
                    val color = if (isSelected) EduPassBlue else EduPassTextMuted

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) { onTabSelected(index) }
                            .padding(horizontal = 14.dp, vertical = 4.dp)
                    ) {
                        val icon = when (destination) {
                            PrincipalNavDestination.HOME -> PrincipalNotificationIcons.NavHome(color)
                            PrincipalNavDestination.MY_SECTIONS -> PrincipalNotificationIcons.NavMySections(color)
                            PrincipalNavDestination.LIVE -> PrincipalNotificationIcons.NavLive(color)
                            PrincipalNavDestination.PROFILE -> PrincipalNotificationIcons.NavProfile(color)
                        }

                        Image(
                            imageVector = icon,
                            contentDescription = destination.label,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = destination.label,
                            color = color,
                            fontSize = 11.sp,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                        )
                    }
                }
            }
        }
    }

    // ---------------------------------------------------------------------------
    // Standalone Vector Icons
    // ---------------------------------------------------------------------------

    private object PrincipalNotificationIcons {
        val Bell: ImageVector = ImageVector.Builder(
            name = "Bell",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).path(
            stroke = SolidColor(EduPassBlue),
            strokeLineWidth = 1.8f
        ) {
            moveTo(18f, 8f)
            curveTo(18f, 5.79f, 16.21f, 4f, 14f, 4f)
            lineTo(10f, 4f)
            curveTo(7.79f, 4f, 6f, 5.79f, 6f, 8f)
            curveTo(6f, 13f, 4f, 15f, 4f, 17f)
            lineTo(20f, 17f)
            curveTo(20f, 15f, 18f, 13f, 18f, 8f)
            close()
            moveTo(10f, 19f)
            curveTo(10f, 20.1f, 10.9f, 21f, 12f, 21f)
            curveTo(13.1f, 21f, 14f, 20.1f, 14f, 19f)
        }.build()

        fun clockWithColor(color: Color): ImageVector = ImageVector.Builder(
            name = "ClockWithColor",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).path(
            stroke = SolidColor(color),
            strokeLineWidth = 2f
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

        fun NavHome(color: Color): ImageVector = ImageVector.Builder(
            name = "NavHome",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).path(
            stroke = SolidColor(color),
            strokeLineWidth = 1.8f
        ) {
            moveTo(4f, 11f)
            lineTo(12f, 4f)
            lineTo(20f, 11f)
            lineTo(20f, 19f)
            curveTo(20f, 19.6f, 19.6f, 20f, 19f, 20f)
            lineTo(5f, 20f)
            curveTo(4.4f, 20f, 4f, 19.6f, 4f, 19f)
            close()
        }.build()

        fun NavMySections(color: Color): ImageVector = ImageVector.Builder(
            name = "NavMySections",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).path(
            stroke = SolidColor(color),
            strokeLineWidth = 1.8f
        ) {
            moveTo(7f, 4f)
            lineTo(17f, 4f)
            lineTo(17f, 19f)
            lineTo(7f, 19f)
            close()
            moveTo(10f, 8f)
            lineTo(14f, 8f)
            moveTo(10f, 12f)
            lineTo(14f, 12f)
        }.build()

        fun NavLive(color: Color): ImageVector = ImageVector.Builder(
            name = "NavLive",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).path(
            stroke = SolidColor(color),
            strokeLineWidth = 1.8f
        ) {
            moveTo(4f, 4f)
            lineTo(10f, 4f)
            lineTo(10f, 10f)
            lineTo(4f, 10f)
            close()
            moveTo(14f, 4f)
            lineTo(20f, 4f)
            lineTo(20f, 10f)
            lineTo(14f, 10f)
            close()
            moveTo(4f, 14f)
            lineTo(10f, 14f)
            lineTo(10f, 20f)
            lineTo(4f, 20f)
            close()
            moveTo(14f, 14f)
            lineTo(20f, 14f)
            lineTo(20f, 20f)
            lineTo(14f, 20f)
            close()
        }.build()

        fun NavProfile(color: Color): ImageVector = ImageVector.Builder(
            name = "NavProfile",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).path(
            stroke = SolidColor(color),
            strokeLineWidth = 1.8f
        ) {
            moveTo(12f, 11f)
            curveTo(13.65f, 11f, 15f, 9.65f, 15f, 8f)
            curveTo(15f, 6.35f, 13.65f, 5f, 12f, 5f)
            curveTo(10.35f, 5f, 9f, 6.35f, 9f, 8f)
            curveTo(9f, 9.65f, 10.35f, 11f, 12f, 11f)
            close()
            moveTo(5f, 19f)
            curveTo(5f, 15.7f, 8.1f, 14f, 12f, 14f)
            curveTo(15.9f, 14f, 19f, 15.7f, 19f, 19f)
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
    fun PrincipalNotificationsScreenPreview() {
        EduPassTheme {
            PrincipalNotificationsScreen(
                accessToken = null
            )
        }
    }
