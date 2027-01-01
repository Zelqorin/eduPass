package com.edupass.app.ui.faculty.dashboard

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.edupass.app.data.remote.dto.FacultyDashboardDto
import com.edupass.app.data.remote.dto.FacultyRequestSummaryDto
import com.edupass.app.ui.components.EduPassBanner
import com.edupass.app.ui.components.EduPassBannerTone
import com.edupass.app.ui.components.EduPassLoadingState
import com.edupass.app.ui.components.EduPassTopHeader
import com.edupass.app.ui.components.timeBasedGreeting
import com.edupass.app.ui.faculty.FacultyBottomNavBar
import com.edupass.app.ui.faculty.FacultyColors
import com.edupass.app.ui.faculty.FacultyDimens
import com.edupass.app.ui.faculty.FacultyFormatters
import com.edupass.app.ui.faculty.FacultyIconChip
import com.edupass.app.ui.faculty.FacultyIcons
import com.edupass.app.ui.theme.EduPassBlue
import com.edupass.app.ui.theme.EduPassError
import com.edupass.app.ui.theme.EduPassInfoBg
import com.edupass.app.ui.theme.EduPassNeutralSoft
import com.edupass.app.ui.theme.EduPassSuccess
import com.edupass.app.ui.theme.EduPassSuccessSoft
import com.edupass.app.ui.theme.EduPassTheme
import com.edupass.app.ui.theme.EduPassWarning
import com.edupass.app.ui.theme.EduPassWarningSoft

private data class FacultyStat(
    val label: String,
    val value: String,
    val badge: String,
    val accent: Color,
    val chipBg: Color,
    val badgeBg: Color,
    val badgeText: Color,
    val icon: ImageVector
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
            label = "Pending",
            value = pendingCount.toString(),
            badge = "Pending",
            accent = EduPassWarning,
            chipBg = EduPassWarningSoft,
            badgeBg = EduPassWarningSoft,
            badgeText = EduPassWarning,
            icon = FacultyIcons.Clock(EduPassWarning)
        ),
        FacultyStat(
            label = "Approved",
            value = approvedCount.toString(),
            badge = "Approved",
            accent = EduPassSuccess,
            chipBg = EduPassSuccessSoft,
            badgeBg = EduPassSuccessSoft,
            badgeText = EduPassSuccess,
            icon = FacultyIcons.CheckCircle(EduPassSuccess)
        ),
        FacultyStat(
            label = "Outside",
            value = outsideCount.toString(),
            badge = "Live",
            accent = EduPassBlue,
            chipBg = EduPassInfoBg,
            badgeBg = EduPassInfoBg,
            badgeText = EduPassBlue,
            icon = FacultyIcons.People(EduPassBlue)
        ),
        FacultyStat(
            label = "Expired",
            value = expiredCount.toString(),
            badge = "Expired",
            accent = Color(0xFF475569),
            chipBg = Color(0xFFE2E8F0),
            badgeBg = Color(0xFFE2E8F0),
            badgeText = Color(0xFF334155),
            icon = FacultyIcons.Alert(Color(0xFF475569))
        )
    )

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = FacultyColors.Background,
        topBar = {
            EduPassTopHeader(onNotificationClick = onNotificationClick)
        },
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
                .padding(horizontal = FacultyDimens.ScreenPadding)
        ) {
            Spacer(modifier = Modifier.height(12.dp))

            // 1. Compact Workspace Banner (no duplicate pending count)
            WorkspaceHero(
                facultyName = facultyName,
                departmentName = dashboard?.department_name?.takeIf { it.isNotBlank() }
                    ?: "Assigned Department"
            )

            if (errorMessage != null) {
                Spacer(modifier = Modifier.height(12.dp))
                EduPassBanner(
                    message = errorMessage,
                    tone = EduPassBannerTone.ERROR,
                    actionLabel = "Retry",
                    onActionClick = onRetryClick
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // 2. Today at a Glance
            DashboardSectionHeader(
                title = "Today at a glance",
                icon = FacultyIcons.Chart(EduPassBlue),
                iconBackground = EduPassInfoBg
            )

            Spacer(modifier = Modifier.height(10.dp))

            if (isLoading && dashboard == null) {
                EduPassLoadingState(verticalPadding = 24.dp)
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatCard(stats[0], Modifier.weight(1f), onPendingRequestsClick)
                    StatCard(stats[1], Modifier.weight(1f), onApprovedRequestsClick)
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatCard(stats[2], Modifier.weight(1f), onOutsideClick)
                    StatCard(stats[3], Modifier.weight(1f), onExpiredClick)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // 3. Needs your attention (single grouped card + See all action)
            DashboardSectionHeader(
                title = "Needs your attention",
                icon = FacultyIcons.Alert(EduPassWarning),
                iconBackground = EduPassWarningSoft,
                actionLabel = "See all",
                onActionClick = onQueueClick
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "Requests awaiting faculty approval",
                color = FacultyColors.Slate,
                fontSize = 12.5.sp
            )
            Spacer(modifier = Modifier.height(10.dp))

            AttentionCard(
                requests = dashboard?.attention_requests.orEmpty(),
                isLoading = isLoading && dashboard == null,
                onItemClick = onAttentionClick
            )

            Spacer(modifier = Modifier.height(16.dp))

            // 4. Request Status Visualization
            RequestStatusCard(
                approvedCount = approvedCount,
                pendingCount = pendingCount,
                rejectedCount = rejectedCount,
                expiredCount = expiredCount,
                onSnapshotClick = onReportsClick
            )

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

// ---------------------------------------------------------------------------
// Workspace Banner (compact, no duplicate statistics)
// ---------------------------------------------------------------------------

@Composable
private fun WorkspaceHero(
    facultyName: String,
    departmentName: String
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(EduPassBlue)
            .padding(horizontal = 18.dp, vertical = 16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Image(
                imageVector = FacultyIcons.Grid(FacultyColors.White),
                contentDescription = null,
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(7.dp))
            Text(
                text = "FACULTY WORKSPACE",
                color = Color.White.copy(alpha = 0.85f),
                fontSize = 10.5.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.8.sp
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "${timeBasedGreeting()}, $facultyName",
            color = Color.White,
            fontSize = 22.sp,
            lineHeight = 27.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.3).sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = departmentName,
            color = Color.White.copy(alpha = 0.86f),
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

// ---------------------------------------------------------------------------
// Section Header Helper
// ---------------------------------------------------------------------------

@Composable
private fun DashboardSectionHeader(
    title: String,
    icon: ImageVector,
    iconBackground: Color,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            FacultyIconChip(
                icon = icon,
                background = iconBackground,
                size = 26,
                iconSize = 15
            )
            Spacer(modifier = Modifier.width(9.dp))
            Text(
                text = title,
                color = FacultyColors.Navy,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.2).sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (!actionLabel.isNullOrBlank() && onActionClick != null) {
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = actionLabel,
                color = EduPassBlue,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onActionClick)
                    .padding(horizontal = 6.dp, vertical = 4.dp)
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Today at a Glance Stat Card
// ---------------------------------------------------------------------------

@Composable
private fun StatCard(
    stat: FacultyStat,
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {}
) {
    val cardShape = RoundedCornerShape(14.dp)
    Card(
        shape = cardShape,
        colors = CardDefaults.cardColors(containerColor = FacultyColors.White),
        border = BorderStroke(1.dp, FacultyColors.Border),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = modifier
            .clip(cardShape)
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 11.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                FacultyIconChip(
                    icon = stat.icon,
                    background = stat.chipBg,
                    size = 24,
                    iconSize = 14
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stat.label,
                    color = FacultyColors.Slate,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stat.value,
                    color = stat.accent,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.5).sp
                )
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(stat.badgeBg)
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stat.badge,
                        color = stat.badgeText,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Needs your attention (single grouped card)
// ---------------------------------------------------------------------------

private fun formatStudentMeta(item: FacultyRequestSummaryDto): String {
    val yearLabel = item.academic_year.trim().ifBlank {
        FacultyFormatters.yearLabelFromSemester(item.semester)
            .takeUnless { it == "Unknown Year" }.orEmpty()
    }
    val sectionLabel = item.section_name.trim()
        .takeIf { it.isNotBlank() }
        ?.let { if (it.startsWith("Section", ignoreCase = true) || it.startsWith("Sec ", ignoreCase = true)) it else "Sec $it" }
        .orEmpty()

    return listOf(
        item.roll_number.trim(),
        yearLabel,
        sectionLabel
    ).filter { it.isNotBlank() }.joinToString(" \u00B7 ")
}

@Composable
private fun AttentionCard(
    requests: List<FacultyRequestSummaryDto>,
    isLoading: Boolean,
    onItemClick: (String) -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = FacultyColors.White),
        border = BorderStroke(1.dp, FacultyColors.Border),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        when {
            isLoading -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 22.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        strokeWidth = 2.dp,
                        color = EduPassBlue
                    )
                }
            }
            requests.isEmpty() -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FacultyIconChip(
                        icon = FacultyIcons.CheckCircle(EduPassSuccess),
                        background = EduPassSuccessSoft,
                        size = 28,
                        iconSize = 16
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "No requests are currently awaiting your approval.",
                        color = FacultyColors.Slate,
                        fontSize = 13.sp,
                        lineHeight = 18.sp
                    )
                }
            }
            else -> {
                Column(modifier = Modifier.fillMaxWidth()) {
                    requests.forEachIndexed { index, item ->
                        AttentionRow(
                            item = item,
                            onClick = { onItemClick(item.id) }
                        )
                        if (index != requests.lastIndex) {
                            HorizontalDivider(
                                thickness = 1.dp,
                                color = FacultyColors.BorderSoft,
                                modifier = Modifier.padding(horizontal = 14.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AttentionRow(
    item: FacultyRequestSummaryDto,
    onClick: () -> Unit
) {
    val metaLine = formatStudentMeta(item)
    val dateText = FacultyFormatters.formatShortDate(item.start_at)
    val timeText = FacultyFormatters.formatTimeRange12h(item.start_at, item.end_at)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        // Row 1: Student name + simple Pending badge
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = item.student_name,
                color = FacultyColors.Navy,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(EduPassWarningSoft)
                    .padding(horizontal = 9.dp, vertical = 3.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Pending",
                    color = EduPassWarning,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }

        Spacer(modifier = Modifier.height(3.dp))

        // Row 2: Permission type
        Text(
            text = item.permission_type_name,
            color = FacultyColors.Navy.copy(alpha = 0.85f),
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        // Row 3: Secondary academic info (roll number · year · section)
        if (metaLine.isNotBlank()) {
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = metaLine,
                color = FacultyColors.Slate,
                fontSize = 11.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Row 4: Date and time
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(
                    imageVector = FacultyIcons.Calendar(FacultyColors.Slate),
                    contentDescription = null,
                    modifier = Modifier.size(13.dp)
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = dateText,
                    color = FacultyColors.Slate,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium
                )
            }
            if (timeText.isNotBlank()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Image(
                        imageVector = FacultyIcons.Clock(FacultyColors.Slate),
                        contentDescription = null,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = timeText,
                        color = FacultyColors.Slate,
                        fontSize = 11.5.sp
                    )
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Request Status Visualization (proportional bar + 2x2 / aligned legend)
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
    expiredCount: Int,
    onSnapshotClick: () -> Unit
) {
    val slices = listOf(
        StatusSlice("Approved", approvedCount, EduPassSuccess),
        StatusSlice("Pending", pendingCount, EduPassWarning),
        StatusSlice("Rejected", rejectedCount, EduPassError),
        StatusSlice("Expired", expiredCount, Color(0xFF64748B))
    )
    val nonZeroSlices = slices.filter { it.value > 0 }
    val total = nonZeroSlices.sumOf { it.value }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = FacultyColors.White),
        border = BorderStroke(1.dp, FacultyColors.Border),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    FacultyIconChip(
                        icon = FacultyIcons.Chart(EduPassBlue),
                        background = EduPassInfoBg,
                        size = 24,
                        iconSize = 14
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
                    text = if (total > 0) "$total total" else "Snapshot",
                    color = EduPassBlue,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onSnapshotClick)
                        .padding(horizontal = 6.dp, vertical = 3.dp)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Proportional status bar (zero-value statuses render no segment)
            if (total > 0) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(12.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(EduPassNeutralSoft),
                    horizontalArrangement = Arrangement.spacedBy(if (nonZeroSlices.size > 1) 2.dp else 0.dp)
                ) {
                    nonZeroSlices.forEach { slice ->
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .weight(slice.value.toFloat())
                                .clip(RoundedCornerShape(6.dp))
                                .background(slice.color)
                        )
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(12.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(EduPassNeutralSoft)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Clean 2-column legend with consistent count alignment
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    LegendItem(slices[0], Modifier.weight(1f))
                    LegendItem(slices[1], Modifier.weight(1f))
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    LegendItem(slices[2], Modifier.weight(1f))
                    LegendItem(slices[3], Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun LegendItem(
    slice: StatusSlice,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(slice.color)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = slice.label,
            color = FacultyColors.Slate,
            fontSize = 12.5.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = slice.value.toString(),
            color = if (slice.value > 0) FacultyColors.Navy else FacultyColors.Muted,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Preview(showBackground = true, showSystemUi = true, device = "spec:width=412dp,height=915dp,dpi=420")
@Composable
fun FacultyDashboardPreview() {
    EduPassTheme { FacultyDashboardScreen() }
}
