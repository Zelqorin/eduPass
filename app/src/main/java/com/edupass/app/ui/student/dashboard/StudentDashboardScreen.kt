package com.edupass.app.ui.student.dashboard

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.edupass.app.ui.components.EduPassBottomNavBar
import com.edupass.app.ui.components.EduPassTopHeader
import com.edupass.app.ui.components.timeBasedGreeting
import com.edupass.app.ui.faculty.FacultyColors
import com.edupass.app.ui.theme.EduPassBlue
import com.edupass.app.ui.theme.EduPassCardBorder
import com.edupass.app.ui.theme.EduPassError
import com.edupass.app.ui.theme.EduPassErrorSoft
import com.edupass.app.ui.theme.EduPassInfoBg
import com.edupass.app.ui.theme.EduPassInfoBorder
import com.edupass.app.ui.theme.EduPassNavy
import com.edupass.app.ui.theme.EduPassNeutralSoft
import com.edupass.app.ui.theme.EduPassScreenBg
import com.edupass.app.ui.theme.EduPassSuccess
import com.edupass.app.ui.theme.EduPassSuccessSoft
import com.edupass.app.ui.theme.EduPassTeal
import com.edupass.app.ui.theme.EduPassTealSoft
import com.edupass.app.ui.theme.EduPassTextSecondary
import com.edupass.app.ui.theme.EduPassTheme
import com.edupass.app.ui.theme.EduPassWarning
import com.edupass.app.ui.theme.EduPassWarningSoft
import com.edupass.app.ui.theme.EduPassWhite

// ---------------------------------------------------------------------------
// Sample Data Models
// ---------------------------------------------------------------------------

enum class RequestStatus(val label: String, val badgeBg: Color, val badgeText: Color) {
    APPROVED("Approved", EduPassSuccessSoft, EduPassSuccess),
    PENDING("Pending", EduPassWarningSoft, EduPassWarning),
    REJECTED("Rejected", EduPassErrorSoft, EduPassError)
}

data class RecentRequest(
    val id: String,
    val title: String,
    val timeSlot: String,
    val status: RequestStatus,
    val iconType: RequestIconType
)

enum class RequestIconType { WORKSHOP, INTERNSHIP, HACKATHON, ON_DUTY, MEDICAL, GENERAL }

data class CollegeEvent(
    val id: String,
    val title: String,
    val dateBadge: String,
    val schedule: String,
    val locationAndDetails: String
)

enum class StudentNavTab(val label: String) {
    HOME("Home"),
    REQUESTS("Requests"),
    PASSES("Passes"),
    PROFILE("Profile")
}

// ---------------------------------------------------------------------------
// Main Dashboard Screen Composable
// ---------------------------------------------------------------------------

@Composable
fun StudentDashboardScreen(
    modifier: Modifier = Modifier,
    studentName: String = "Student",
    studentDetails: String = "",
    recentRequests: List<RecentRequest> = emptyList(),
    isLoadingRequests: Boolean = false,
    requestsErrorMessage: String? = null,
    onRetryRequestsClick: () -> Unit = {},
    onNotificationClick: () -> Unit = {},
    onApplyPermissionClick: () -> Unit = {},
    onMyActivePassClick: () -> Unit = {},
    onPermissionHistoryClick: () -> Unit = {},
    onViewAllRequestsClick: () -> Unit = {},
    onViewAllEventsClick: () -> Unit = {},
    onRequestItemClick: (RecentRequest) -> Unit = {},
    onEventItemClick: (CollegeEvent) -> Unit = {},
    onRequestsTabClick: () -> Unit = {},
    onPassesTabClick: () -> Unit = {},
    onProfileTabClick: () -> Unit = {},
    assignedCrSection: String? = null,
    crDepartmentCode: String = "",
    crStudentCount: Int? = null,
    crPermissionCount: Int? = null,
    onOpenCrPanelClick: () -> Unit = {}
) {
    var selectedTab by remember { mutableIntStateOf(StudentNavTab.HOME.ordinal) }

    val collegeEvents = remember {
        listOf(
            CollegeEvent(
                id = "1",
                title = "Tech Fest",
                dateBadge = "14 Jun",
                schedule = "14 Jun 2025 · 14:00–18:00",
                locationAndDetails = "Main Auditorium · Hackathons, demos & ideathons"
            ),
            CollegeEvent(
                id = "2",
                title = "Placement Drive",
                dateBadge = "18 Jun",
                schedule = "18 Jun 2025 · 09:30–16:30",
                locationAndDetails = "Seminar Hall A · Pre-placement talks & interviews"
            )
        )
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = EduPassScreenBg,
        topBar = {
            EduPassTopHeader(onNotificationClick = onNotificationClick)
        },
        bottomBar = {
            EduPassBottomNavBar(
                selectedTabIndex = selectedTab,
                onTabSelected = { index ->
                    when (index) {
                        0 -> selectedTab = 0
                        1 -> onRequestsTabClick()
                        2 -> onPassesTabClick()
                        3 -> onProfileTabClick()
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
                .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 12.dp)
        ) {
            // 1. Greeting Section
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "STUDENT HOME",
                    color = EduPassTextSecondary,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.8.sp
                )
                if (assignedCrSection != null) {
                    Box(
                        modifier = Modifier
                            .background(FacultyColors.TealSoft, CircleShape)
                            .padding(horizontal = 8.dp, vertical = 2.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "CR",
                            color = FacultyColors.TealDeep,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "${timeBasedGreeting()}, $studentName",
                color = EduPassNavy,
                fontSize = 26.sp,
                lineHeight = 32.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.4).sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = studentDetails,
                color = EduPassTextSecondary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Normal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(18.dp))

            // 3. Permission Action Grid (3 tiles)
            PermissionActionGrid(
                onApplyPermissionClick = onApplyPermissionClick,
                onMyActivePassClick = onMyActivePassClick,
                onPermissionHistoryClick = onPermissionHistoryClick
            )

            // 3b. Dynamic CR Extension Entry Card (only shown when student is assigned as CR)
            if (assignedCrSection != null) {
                Spacer(modifier = Modifier.height(14.dp))
                StudentCrPanelEntryCard(
                    sectionLabel = assignedCrSection,
                    departmentCode = crDepartmentCode,
                    studentCount = crStudentCount,
                    permissionCount = crPermissionCount,
                    onClick = onOpenCrPanelClick
                )
            }

            Spacer(modifier = Modifier.height(26.dp))

            // 4. Recent Requests Section
            Text(
                text = "ACTIVITY",
                color = EduPassBlue,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.8.sp
            )
            Spacer(modifier = Modifier.height(4.dp))
            SectionHeader(
                title = "Recent requests",
                onViewAllClick = onViewAllRequestsClick
            )

            Spacer(modifier = Modifier.height(12.dp))

            when {
                isLoadingRequests && recentRequests.isEmpty() -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 20.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(24.dp),
                            strokeWidth = 2.5.dp,
                            color = EduPassBlue
                        )
                    }
                }
                requestsErrorMessage != null && recentRequests.isEmpty() -> {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = EduPassWhite),
                        border = BorderStroke(1.dp, EduPassCardBorder),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = requestsErrorMessage,
                                color = EduPassTextSecondary,
                                fontSize = 13.sp,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Retry",
                                color = EduPassBlue,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.clickable { onRetryRequestsClick() }
                            )
                        }
                    }
                }
                recentRequests.isEmpty() -> {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = EduPassWhite),
                        border = BorderStroke(1.dp, EduPassCardBorder),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "No permission requests yet. Tap Apply Permission to submit your first request.",
                            color = EduPassTextSecondary,
                            fontSize = 13.sp,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
                else -> {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        recentRequests.forEach { request ->
                            RecentRequestItemView(
                                item = request,
                                onClick = { onRequestItemClick(request) }
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // 5. College Events Section
            SectionHeader(
                title = "College Events",
                onViewAllClick = onViewAllEventsClick
            )
            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                collegeEvents.forEach { event ->
                    CollegeEventCard(
                        event = event,
                        onClick = { onEventItemClick(event) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Carousel dots
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .background(EduPassBlue, CircleShape)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .background(EduPassCardBorder, CircleShape)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .background(EduPassCardBorder, CircleShape)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

// ---------------------------------------------------------------------------
// Header Components
// ---------------------------------------------------------------------------

@Composable
private fun StudentCrPanelEntryCard(
    sectionLabel: String,
    departmentCode: String,
    studentCount: Int?,
    permissionCount: Int?,
    onClick: () -> Unit
) {
    val subtitleParts = buildList {
        if (departmentCode.isNotBlank()) add(departmentCode.trim())
        if (sectionLabel.isNotBlank()) add(sectionLabel.trim())
        if (studentCount != null) add("$studentCount students")
        if (permissionCount != null) add("$permissionCount letters")
    }
    val subtitleText = subtitleParts.joinToString(" \u00B7 ")
        .ifBlank { "View your section roster and permissions" }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = EduPassWhite),
        border = BorderStroke(1.dp, FacultyColors.Teal.copy(alpha = 0.4f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(FacultyColors.TealSoft, RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "CR",
                    color = FacultyColors.TealDeep,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "CR Panel \u00B7 View section permissions",
                    color = EduPassNavy,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitleText,
                    color = EduPassTextSecondary,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Box(
                modifier = Modifier
                    .background(EduPassInfoBg, CircleShape)
                    .border(1.dp, EduPassInfoBorder, CircleShape)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "View only",
                    color = EduPassBlue,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
            }

            Spacer(modifier = Modifier.width(6.dp))

            Text(
                text = "\u203A",
                color = EduPassNavy,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun SectionHeader(
    title: String,
    onViewAllClick: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            color = EduPassNavy,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "View all",
            color = EduPassBlue,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.clickable { onViewAllClick() }
        )
    }
}

// ---------------------------------------------------------------------------
// Permission Action Grid (3 tiles)
// ---------------------------------------------------------------------------

@Composable
private fun PermissionActionGrid(
    onApplyPermissionClick: () -> Unit,
    onMyActivePassClick: () -> Unit,
    onPermissionHistoryClick: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            PermissionActionTile(
                modifier = Modifier.weight(1f),
                icon = DashboardIcons.ApplyPlus,
                label = "Apply\nPermission",
                containerColor = EduPassBlue,
                contentColor = EduPassWhite,
                borderColor = EduPassNavy.copy(alpha = 0.22f),
                onClick = onApplyPermissionClick
            )
            PermissionActionTile(
                modifier = Modifier.weight(1f),
                icon = DashboardIcons.ActivePass,
                label = "My Active Pass",
                containerColor = Color(0xFFE8F5E9),
                contentColor = Color(0xFF2E7D32),
                borderColor = Color(0xFF2E7D32).copy(alpha = 0.35f),
                onClick = onMyActivePassClick
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            PermissionActionTile(
                modifier = Modifier.weight(1f),
                icon = DashboardIcons.HistoryClock,
                label = "Permission\nHistory",
                containerColor = Color(0xFFF3E8FF),
                contentColor = Color(0xFF7B1FA2),
                borderColor = Color(0xFF7B1FA2).copy(alpha = 0.30f),
                onClick = onPermissionHistoryClick
            )
            Spacer(modifier = Modifier.weight(1f)) // keeps 2-col alignment
        }
    }
}

@Composable
private fun PermissionActionTile(
    modifier: Modifier = Modifier,
    icon: ImageVector,
    label: String,
    containerColor: Color,
    contentColor: Color,
    borderColor: Color,
    onClick: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = BorderStroke(1.2.dp, borderColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = modifier
            .height(108.dp)
            .clickable { onClick() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .background(contentColor.copy(alpha = 0.14f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                text = label,
                color = contentColor,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                lineHeight = 18.sp
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Recent Requests Components
// ---------------------------------------------------------------------------

@Composable
private fun RecentRequestItemView(
    item: RecentRequest,
    onClick: () -> Unit
) {
    val (iconBg, iconVector) = when (item.iconType) {
        RequestIconType.WORKSHOP -> EduPassTealSoft to DashboardIcons.CalendarOutline
        RequestIconType.INTERNSHIP -> EduPassWarningSoft to DashboardIcons.BriefcaseOutline
        RequestIconType.HACKATHON -> EduPassInfoBg to DashboardIcons.HackathonBolt
        RequestIconType.ON_DUTY -> EduPassSuccessSoft to DashboardIcons.OnDutyBadge
        RequestIconType.MEDICAL -> EduPassErrorSoft to DashboardIcons.MedicalCross
        RequestIconType.GENERAL -> EduPassNeutralSoft to DashboardIcons.DocumentOutline
    }

    val cardShape = RoundedCornerShape(14.dp)

    Card(
        shape = cardShape,
        colors = CardDefaults.cardColors(containerColor = EduPassWhite),
        border = BorderStroke(1.dp, EduPassCardBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(cardShape)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .background(iconBg, RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    imageVector = iconVector,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
            }

            Spacer(modifier = Modifier.width(10.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.title,
                    color = EduPassNavy,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = item.timeSlot,
                    color = EduPassTextSecondary,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Normal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Compact Status Badge
            Box(
                modifier = Modifier
                    .background(item.status.badgeBg, CircleShape)
                    .padding(horizontal = 9.dp, vertical = 3.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = item.status.label,
                    color = item.status.badgeText,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------
// College Events Components
// ---------------------------------------------------------------------------

@Composable
private fun CollegeEventCard(
    event: CollegeEvent,
    onClick: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = EduPassWhite),
        border = BorderStroke(1.dp, EduPassCardBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier
            .width(285.dp)
            .clickable { onClick() }
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            // Visual header box
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(132.dp)
                    .background(Color(0xFFE9F2FE), RoundedCornerShape(14.dp))
            ) {
                // Centered circular flash icon
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .background(EduPassBlue, CircleShape)
                        .align(Alignment.Center),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        imageVector = DashboardIcons.FlashSpark,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                }

                // Date badge on bottom-left
                Text(
                    text = event.dateBadge,
                    color = EduPassBlue,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(10.dp)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = event.title,
                color = EduPassNavy,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = event.schedule,
                color = EduPassTextSecondary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Normal
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = event.locationAndDetails,
                color = EduPassTextSecondary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Normal,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Standalone Vector Icon Definitions (Independent of external icon libraries)
// ---------------------------------------------------------------------------

private object DashboardIcons {

    val CalendarOutline: ImageVector = ImageVector.Builder(
        name = "CalendarOutline",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).path(
        stroke = SolidColor(EduPassTeal),
        strokeLineWidth = 1.8f
    ) {
        moveTo(5f, 6f)
        lineTo(19f, 6f)
        curveTo(20.1f, 6f, 21f, 6.9f, 21f, 8f)
        lineTo(21f, 19f)
        curveTo(21f, 20.1f, 20.1f, 21f, 19f, 21f)
        lineTo(5f, 21f)
        curveTo(3.9f, 21f, 3f, 20.1f, 3f, 19f)
        lineTo(3f, 8f)
        curveTo(3f, 6.9f, 3.9f, 6f, 5f, 6f)
        close()
        moveTo(3f, 10f)
        lineTo(21f, 10f)
        moveTo(8f, 3f)
        lineTo(8f, 7f)
        moveTo(16f, 3f)
        lineTo(16f, 7f)
    }.build()

    val BriefcaseOutline: ImageVector = ImageVector.Builder(
        name = "BriefcaseOutline",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).path(
        stroke = SolidColor(Color(0xFFD97706)),
        strokeLineWidth = 1.8f
    ) {
        moveTo(5f, 8f)
        lineTo(19f, 8f)
        curveTo(20.1f, 8f, 21f, 8.9f, 21f, 10f)
        lineTo(21f, 19f)
        curveTo(21f, 20.1f, 20.1f, 21f, 19f, 21f)
        lineTo(5f, 21f)
        curveTo(3.9f, 21f, 3f, 20.1f, 3f, 19f)
        lineTo(3f, 10f)
        curveTo(3f, 8.9f, 3.9f, 8f, 5f, 8f)
        close()
        moveTo(9f, 8f)
        lineTo(9f, 5f)
        curveTo(9f, 4.4f, 9.4f, 4f, 10f, 4f)
        lineTo(14f, 4f)
        curveTo(14.6f, 4f, 15f, 4.4f, 15f, 5f)
        lineTo(15f, 8f)
    }.build()

    val HackathonBolt: ImageVector = ImageVector.Builder(
        name = "HackathonBolt",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).path(
        stroke = SolidColor(EduPassBlue),
        strokeLineWidth = 1.8f
    ) {
        moveTo(13f, 3f)
        lineTo(5.5f, 13f)
        lineTo(11.5f, 13f)
        lineTo(10.5f, 21f)
        lineTo(18.5f, 11f)
        lineTo(12.5f, 11f)
        close()
    }.build()

    val OnDutyBadge: ImageVector = ImageVector.Builder(
        name = "OnDutyBadge",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).path(
        stroke = SolidColor(EduPassSuccess),
        strokeLineWidth = 1.8f
    ) {
        moveTo(6f, 4f)
        lineTo(18f, 4f)
        curveTo(19.1f, 4f, 20f, 4.9f, 20f, 6f)
        lineTo(20f, 18f)
        curveTo(20f, 19.1f, 19.1f, 20f, 18f, 20f)
        lineTo(6f, 20f)
        curveTo(4.9f, 20f, 4f, 19.1f, 4f, 18f)
        lineTo(4f, 6f)
        curveTo(4f, 4.9f, 4.9f, 4f, 6f, 4f)
        close()
        moveTo(8.5f, 12f)
        lineTo(11f, 14.5f)
        lineTo(15.5f, 9.5f)
    }.build()

    val MedicalCross: ImageVector = ImageVector.Builder(
        name = "MedicalCross",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).path(
        stroke = SolidColor(EduPassError),
        strokeLineWidth = 1.8f
    ) {
        moveTo(9f, 4f)
        lineTo(15f, 4f)
        lineTo(15f, 9f)
        lineTo(20f, 9f)
        lineTo(20f, 15f)
        lineTo(15f, 15f)
        lineTo(15f, 20f)
        lineTo(9f, 20f)
        lineTo(9f, 15f)
        lineTo(4f, 15f)
        lineTo(4f, 9f)
        lineTo(9f, 9f)
        close()
    }.build()

    val DocumentOutline: ImageVector = ImageVector.Builder(
        name = "DocumentOutline",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).path(
        stroke = SolidColor(EduPassTextSecondary),
        strokeLineWidth = 1.8f
    ) {
        moveTo(7f, 4f)
        lineTo(14f, 4f)
        lineTo(18f, 8f)
        lineTo(18f, 20f)
        lineTo(7f, 20f)
        close()
        moveTo(10f, 12f)
        lineTo(15f, 12f)
        moveTo(10f, 16f)
        lineTo(15f, 16f)
    }.build()

    val FlashSpark: ImageVector = ImageVector.Builder(
        name = "FlashSpark",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).path(
        fill = SolidColor(Color.White)
    ) {
        moveTo(13f, 3f)
        lineTo(6f, 13f)
        lineTo(11.5f, 13f)
        lineTo(10.5f, 21f)
        lineTo(18f, 11f)
        lineTo(12.5f, 11f)
        close()
    }.build()

    val ApplyPlus: ImageVector = ImageVector.Builder(
        name = "ApplyPlus",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).path(
        stroke = SolidColor(EduPassWhite),
        strokeLineWidth = 2f
    ) {
        moveTo(12f, 5f)
        lineTo(12f, 19f)
        moveTo(5f, 12f)
        lineTo(19f, 12f)
    }.build()

    val ActivePass: ImageVector = ImageVector.Builder(
        name = "ActivePass",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).path(
        stroke = SolidColor(Color(0xFF2E7D32)),
        strokeLineWidth = 1.8f
    ) {
        moveTo(6f, 4f)
        lineTo(18f, 4f)
        curveTo(19.1f, 4f, 20f, 4.9f, 20f, 6f)
        lineTo(20f, 18f)
        curveTo(20f, 19.1f, 19.1f, 20f, 18f, 20f)
        lineTo(6f, 20f)
        curveTo(4.9f, 20f, 4f, 19.1f, 4f, 18f)
        lineTo(4f, 6f)
        curveTo(4f, 4.9f, 4.9f, 4f, 6f, 4f)
        close()
        moveTo(8f, 12f)
        lineTo(11f, 15f)
        lineTo(16f, 9f)
    }.build()

    val HistoryClock: ImageVector = ImageVector.Builder(
        name = "HistoryClock",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).path(
        stroke = SolidColor(Color(0xFF7B1FA2)),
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
        lineTo(16f, 14f)
    }.build()
}

// ---------------------------------------------------------------------------
// Preview
// ---------------------------------------------------------------------------

@Preview(
    showBackground = true,
    showSystemUi = true,
    device = "spec:width=390dp,height=960dp,dpi=420"
)
@Composable
fun StudentDashboardPreview() {
    EduPassTheme {
        StudentDashboardScreen()
    }
}