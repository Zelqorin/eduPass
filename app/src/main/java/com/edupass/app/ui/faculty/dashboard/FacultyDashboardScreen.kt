package com.edupass.app.ui.faculty.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.edupass.app.data.remote.dto.FacultyDashboardDto
import com.edupass.app.data.remote.dto.FacultyRequestSummaryDto
import com.edupass.app.ui.faculty.FacultyBadge
import com.edupass.app.ui.faculty.FacultyBottomNavBar
import com.edupass.app.ui.faculty.FacultyColors
import com.edupass.app.ui.faculty.FacultyDimens
import com.edupass.app.ui.faculty.FacultyFormatters
import com.edupass.app.ui.faculty.FacultyIconChip
import com.edupass.app.ui.faculty.FacultyIcons
import com.edupass.app.ui.faculty.FacultySectionHeading
import com.edupass.app.ui.faculty.FacultyTopHeader
import com.edupass.app.ui.theme.EduPassTheme

private data class FacultyStat(
    val label: String,
    val value: String,
    val badge: String,
    val accent: Color,
    val chipBg: Color,
    val badgeBg: Color,
    val badgeText: Color,
    val icon: Int
)

@Composable
fun FacultyDashboardScreen(
    modifier: Modifier = Modifier,
    facultyName: String = "Faculty",
    dashboard: FacultyDashboardDto? = null,
    isLoading: Boolean = false,
    errorMessage: String? = null,
    onRetryClick: () -> Unit = {},
    onNotificationClick: () -> Unit = {},
    onPendingRequestsClick: () -> Unit = {},
    onApprovedRequestsClick: () -> Unit = {},
    onOutsideClick: () -> Unit = {},
    onExpiredClick: () -> Unit = {},
    onReportsClick: () -> Unit = {},
    onAttentionClick: (String) -> Unit = {},
    onQueueClick: () -> Unit = {},
    onHomeTabClick: () -> Unit = {},
    onSectionsTabClick: () -> Unit = {},
    onLiveTabClick: () -> Unit = {},
    onProfileTabClick: () -> Unit = {}
) {
    val pendingCount = dashboard?.pending_requests ?: 0
    val approvedCount = dashboard?.approved_requests ?: 0
    val outsideCount = dashboard?.currently_outside ?: 0
    val expiredCount = dashboard?.expired_requests ?: 0
    val rejectedCount = dashboard?.rejected_requests ?: 0

    val stats = listOf(
        FacultyStat(
            "Pending requests", pendingCount.toString(), "Pending", FacultyColors.Blue,
            FacultyColors.AmberSoft, FacultyColors.AmberSoft, FacultyColors.Amber, 0
        ),
        FacultyStat(
            "Approved", approvedCount.toString(), "Approved", FacultyColors.Teal,
            FacultyColors.AquaSoft, FacultyColors.TealSoft, FacultyColors.Teal, 1
        ),
        FacultyStat(
            "Currently outside", outsideCount.toString(), "Outside", FacultyColors.Blue,
            FacultyColors.BluePale, FacultyColors.BluePale, FacultyColors.Blue, 2
        ),
        FacultyStat(
            "Expired", expiredCount.toString(), "Expired", FacultyColors.Blue,
            FacultyColors.NeutralSoft, FacultyColors.NeutralSoft, FacultyColors.Slate, 3
        )
    )

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = FacultyColors.Background,
        bottomBar = {
            FacultyBottomNavBar(
                selectedTabIndex = 0,
                onTabSelected = { index ->
                    when (index) {
                        0 -> onHomeTabClick()
                        1 -> onSectionsTabClick()
                        2 -> onLiveTabClick()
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
                .statusBarsPadding()
                .padding(horizontal = FacultyDimens.ScreenPadding)
        ) {
            Spacer(modifier = Modifier.height(16.dp))
            FacultyTopHeader(onNotificationClick = onNotificationClick)

            Spacer(modifier = Modifier.height(29.dp))

            WorkspaceHero(
                facultyName = facultyName,
                departmentName = dashboard?.department_name?.ifBlank { "Assigned Department" } ?: "Assigned Department",
                pendingCount = pendingCount,
                onQueueClick = onQueueClick
            )

            if (errorMessage != null) {
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(FacultyColors.RedSoft, RoundedCornerShape(12.dp))
                        .border(1.dp, FacultyColors.Red.copy(alpha = 0.25f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = errorMessage,
                        color = FacultyColors.Red,
                        fontSize = 13.sp,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Retry",
                        color = FacultyColors.Blue,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.clickable { onRetryClick() }
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            FacultySectionHeading(
                title = "Today at a glance",
                icon = FacultyIcons.Chart(FacultyColors.Blue),
                iconBackground = FacultyColors.BluePale
            )

            Spacer(modifier = Modifier.height(11.dp))

            if (isLoading && dashboard == null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(26.dp),
                        strokeWidth = 2.5.dp,
                        color = FacultyColors.Blue
                    )
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    StatCard(stats[0], Modifier.weight(1f)) { onPendingRequestsClick() }
                    StatCard(stats[1], Modifier.weight(1f)) { onApprovedRequestsClick() }
                }
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    StatCard(stats[2], Modifier.weight(1f)) { onOutsideClick() }
                    StatCard(stats[3], Modifier.weight(1f)) { onExpiredClick() }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // 1. Needs your attention
            FacultySectionHeading(
                title = "Needs your attention",
                icon = FacultyIcons.Alert(FacultyColors.Amber),
                iconBackground = FacultyColors.AmberSoft,
                fontSize = 20
            )
            Spacer(modifier = Modifier.height(7.dp))
            Text(
                text = "Requests awaiting faculty approval",
                color = FacultyColors.Slate,
                fontSize = 13.sp
            )
            Spacer(modifier = Modifier.height(10.dp))

            AttentionCard(
                requests = dashboard?.attention_requests.orEmpty(),
                isLoading = isLoading && dashboard == null,
                onItemClick = onAttentionClick
            )

            Spacer(modifier = Modifier.height(13.dp))

            // 2. Request status (stacked-bar viz)
            RequestStatusCard(
                approvedCount = approvedCount,
                pendingCount = pendingCount,
                rejectedCount = rejectedCount,
                onSnapshotClick = onReportsClick
            )

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun WorkspaceHero(
    facultyName: String,
    departmentName: String,
    pendingCount: Int,
    onQueueClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(FacultyColors.Blue)
            .padding(start = 22.dp, end = 22.dp, top = 16.dp, bottom = 15.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            androidx.compose.foundation.Image(
                imageVector = FacultyIcons.Grid(FacultyColors.White),
                contentDescription = null,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(9.dp))
            Text(
                text = "Faculty workspace",
                color = Color.White.copy(alpha = 0.82f),
                fontSize = 13.sp,
                fontWeight = FontWeight.Normal
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = "Good morning, $facultyName",
            color = Color.White,
            fontSize = 24.sp,
            lineHeight = 30.sp,
            fontWeight = FontWeight.Normal,
            letterSpacing = (-0.4).sp
        )

        Spacer(modifier = Modifier.height(7.dp))

        Text(
            text = departmentName,
            color = Color.White.copy(alpha = 0.78f),
            fontSize = 14.sp,
            lineHeight = 19.sp
        )

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(28.dp)
                .background(Color.White.copy(alpha = 0.07f), CircleShape)
                .border(1.dp, Color.White.copy(alpha = 0.32f), CircleShape)
                .clickable { onQueueClick() }
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            androidx.compose.foundation.Image(
                imageVector = FacultyIcons.Alert(Color.White),
                contentDescription = null,
                modifier = Modifier.size(13.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "$pendingCount ${if (pendingCount == 1) "request requires" else "requests require"} your decision",
                color = Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun StatCard(
    stat: FacultyStat,
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {}
) {
    Column(
        modifier = modifier
            .height(81.dp)
            .background(FacultyColors.White, RoundedCornerShape(14.dp))
            .border(1.dp, FacultyColors.Border, RoundedCornerShape(14.dp))
            .clickable { onClick() }
            .padding(start = 14.dp, end = 14.dp, top = 10.dp, bottom = 11.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            val icon = when (stat.icon) {
                0 -> FacultyIcons.Clock(FacultyColors.Amber)
                1 -> FacultyIcons.CheckCircle(FacultyColors.Teal)
                2 -> FacultyIcons.People(FacultyColors.Blue)
                else -> FacultyIcons.Alert(FacultyColors.Slate)
            }
            FacultyIconChip(icon = icon, background = stat.chipBg, size = 22, iconSize = 14)
            Spacer(modifier = Modifier.width(9.dp))
            Text(
                text = stat.label,
                color = FacultyColors.Slate,
                fontSize = 12.sp,
                maxLines = 1
            )
        }
        Spacer(modifier = Modifier.weight(1f))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stat.value,
                color = stat.accent,
                fontSize = 25.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.5).sp
            )
            Spacer(modifier = Modifier.width(11.dp))
            FacultyBadge(
                text = stat.badge,
                background = stat.badgeBg,
                foreground = stat.badgeText,
                fontSize = 11f,
                verticalPadding = 4
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Request Status Card (horizontal stacked bar + legend rows)
// ---------------------------------------------------------------------------

private data class StatusSlice(
    val label: String,
    val value: Int,
    val color: Color
)

@Composable
private fun RequestStatusCard(
    approvedCount: Int,
    pendingCount: Int,
    rejectedCount: Int,
    onSnapshotClick: () -> Unit
) {
    val slices = listOf(
        StatusSlice("Approved", approvedCount, FacultyColors.Teal),
        StatusSlice("Pending", pendingCount, FacultyColors.Amber),
        StatusSlice("Rejected", rejectedCount, FacultyColors.Slate)
    )
    val total = slices.sumOf { it.value }.coerceAtLeast(1)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(FacultyColors.White, RoundedCornerShape(16.dp))
            .border(1.dp, FacultyColors.Border, RoundedCornerShape(16.dp))
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        // Title row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                FacultyIconChip(
                    icon = FacultyIcons.Chart(FacultyColors.Blue),
                    background = FacultyColors.BluePale,
                    size = 22,
                    iconSize = 20
                )
                Spacer(modifier = Modifier.width(9.dp))
                Text(
                    text = "Request status",
                    color = FacultyColors.Navy,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Text(
                text = "Snapshot",
                color = FacultyColors.Slate,
                fontSize = 12.5.sp,
                modifier = Modifier.clickable { onSnapshotClick() }
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Stacked progress bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(14.dp)
                .clip(RoundedCornerShape(7.dp))
                .background(FacultyColors.Panel)
        ) {
            slices.forEach { slice ->
                if (slice.value > 0) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .weight(slice.value.toFloat() / total)
                            .background(slice.color)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Legend rows
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            slices.forEach { slice ->
                LegendRow(
                    label = slice.label,
                    value = if (slice.value > 0) slice.value.toString() else "—",
                    color = slice.color
                )
            }
        }
    }
}

@Composable
private fun LegendRow(label: String, value: String, color: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .background(color, RoundedCornerShape(3.dp))
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = label,
            color = FacultyColors.Slate,
            fontSize = 12.5.sp,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = value,
            color = color,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

// ---------------------------------------------------------------------------
// Needs your attention
// ---------------------------------------------------------------------------

@Composable
private fun AttentionCard(
    requests: List<FacultyRequestSummaryDto>,
    isLoading: Boolean,
    onItemClick: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(FacultyColors.White, RoundedCornerShape(16.dp))
            .border(1.dp, FacultyColors.Border, RoundedCornerShape(16.dp))
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        if (isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(22.dp),
                    strokeWidth = 2.dp,
                    color = FacultyColors.Blue
                )
            }
        } else if (requests.isEmpty()) {
            Text(
                text = "No requests are currently awaiting your approval.",
                color = FacultyColors.Slate,
                fontSize = 13.5.sp
            )
        } else {
            requests.forEachIndexed { index, item ->
                AttentionItem(
                    name = item.student_name,
                    type = item.permission_type_name,
                    date = FacultyFormatters.formatShortDate(item.start_at),
                    time = FacultyFormatters.formatTimeRange24h(item.start_at, item.end_at),
                    onClick = { onItemClick(item.id) }
                )
                if (index != requests.lastIndex) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(FacultyColors.BorderSoft)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                }
            }
        }
    }
}

@Composable
private fun AttentionItem(
    name: String,
    type: String,
    date: String,
    time: String,
    onClick: () -> Unit
) {
    Column(modifier = Modifier.clickable { onClick() }) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FacultyIconChip(
                icon = FacultyIcons.User(FacultyColors.Blue),
                background = FacultyColors.BluePale,
                size = 24,
                iconSize = 14
            )
            Spacer(modifier = Modifier.width(11.dp))
            Text(
                text = name,
                color = FacultyColors.Navy,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            FacultyBadge(
                text = "Pending faculty review",
                background = FacultyColors.AmberSoft,
                foreground = FacultyColors.Amber,
                fontSize = 11.5f,
                horizontalPadding = 12,
                verticalPadding = 6
            )
        }
        Spacer(modifier = Modifier.height(7.dp))
        Text(text = type, color = FacultyColors.Slate, fontSize = 14.sp)
        Spacer(modifier = Modifier.height(7.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                androidx.compose.foundation.Image(
                    imageVector = FacultyIcons.Calendar(FacultyColors.Slate),
                    contentDescription = null,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(7.dp))
                Text(text = date, color = FacultyColors.Slate, fontSize = 12.sp)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                androidx.compose.foundation.Image(
                    imageVector = FacultyIcons.Clock(FacultyColors.Slate),
                    contentDescription = null,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(7.dp))
                Text(text = time, color = FacultyColors.Slate, fontSize = 12.sp)
            }
        }
    }
}

@Preview(showBackground = true, showSystemUi = true, device = "spec:width=412dp,height=915dp,dpi=420")
@Composable
fun FacultyDashboardPreview() {
    EduPassTheme { FacultyDashboardScreen() }
}