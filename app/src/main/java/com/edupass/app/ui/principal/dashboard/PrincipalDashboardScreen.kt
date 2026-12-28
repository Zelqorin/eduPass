package com.edupass.app.ui.principal.dashboard

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.edupass.app.R
import com.edupass.app.data.remote.dto.PrincipalDashboardDto
import com.edupass.app.data.remote.dto.PrincipalRequestSummaryDto
import com.edupass.app.ui.components.EduPassTopHeader
import com.edupass.app.ui.components.PrincipalBottomNavBar
import com.edupass.app.ui.faculty.FacultyFormatters
import com.edupass.app.ui.theme.EduPassBlue
import com.edupass.app.ui.theme.EduPassCardBorder
import com.edupass.app.ui.theme.EduPassNavy
import com.edupass.app.ui.theme.EduPassRed
import com.edupass.app.ui.theme.EduPassScreenBg
import com.edupass.app.ui.theme.EduPassTextSecondary
import com.edupass.app.ui.theme.EduPassTheme
import com.edupass.app.ui.theme.EduPassWhite

@Composable
fun PrincipalDashboardScreen(
    modifier: Modifier = Modifier,
    principalName: String = "Principal",
    dashboard: PrincipalDashboardDto? = null,
    isLoading: Boolean = false,
    errorMessage: String? = null,
    onRetryClick: () -> Unit = {},
    onAttentionRequestClick: (String) -> Unit = {},
    onReviewApprovalsClick: () -> Unit = {},
    onViewLiveClick: () -> Unit = {},
    onDepartmentReportsClick: () -> Unit = {},
    onApprovalRulesClick: () -> Unit = {},
    onHomeTabClick: () -> Unit = {},
    onSectionsTabClick: () -> Unit = {},
    onLiveTabClick: () -> Unit = {},
    onProfileTabClick: () -> Unit = {}
) {
    val pendingCount = dashboard?.pending_principal_approvals ?: 0
    val approvedCount = dashboard?.total_approved ?: 0
    val rejectedCount = dashboard?.total_rejected ?: 0
    val outsideCount = dashboard?.currently_outside ?: 0
    val submittedCount = dashboard?.total_submitted ?: 0
    val passesIssued = dashboard?.passes_issued ?: 0
    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = EduPassScreenBg,
        topBar = {
            EduPassTopHeader(showNotificationBell = false)
        },
        bottomBar = {
            PrincipalBottomNavBar(
                selectedTab = 0, // Home selected
                onHomeClick = onHomeTabClick,
                onSectionsClick = onSectionsTabClick,
                onLiveClick = onLiveTabClick,
                onProfileClick = onProfileTabClick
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

            Spacer(modifier = Modifier.height(20.dp))

            // Eyebrow, Title & Subtitles
            Text(
                text = "PRINCIPAL WORKSPACE",
                color = EduPassTextSecondary,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.8.sp
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Principal dashboard",
                color = EduPassNavy,
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.5).sp
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "$principalName · Institution-wide",
                color = EduPassTextSecondary,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.Normal
            )

            if (errorMessage != null) {
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFFFEF2F2), RoundedCornerShape(12.dp))
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = errorMessage,
                        color = EduPassRed,
                        fontSize = 13.sp,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Retry",
                        color = EduPassBlue,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.clickable { onRetryClick() }
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            if (isLoading && dashboard == null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 28.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(28.dp),
                        strokeWidth = 2.5.dp,
                        color = EduPassBlue
                    )
                }
            } else {
                // Statistics Cards: Approved & Rejected + Submitted / Passes issued
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    StatOverviewCard(
                        icon = DashboardIcons.CheckCircleOutline,
                        label = "Approved requests",
                        count = approvedCount.toString(),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )

                    StatOverviewCard(
                        icon = DashboardIcons.DocumentOutline,
                        label = "Rejected requests",
                        count = rejectedCount.toString(),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // 1. Pending Approvals Card (most urgent)
                PendingApprovalsQueueCard(
                    pendingCount = pendingCount,
                    onReviewClick = onReviewApprovalsClick
                )

                val attention = dashboard?.attention_requests.orEmpty()
                if (attention.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(14.dp))
                    PrincipalAttentionCard(
                        requests = attention,
                        onRequestClick = onAttentionRequestClick
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // 2. Live Monitoring Card
                LiveMonitoringSummaryCard(
                    outsideCount = outsideCount,
                    sectionCounts = dashboard?.outside_by_section.orEmpty(),
                    onViewAllClick = onViewLiveClick
                )

                Spacer(modifier = Modifier.height(16.dp))

                // 3. Request Analytics Card
                RequestAnalyticsCard(
                    totalSubmitted = submittedCount,
                    passesIssued = passesIssued,
                    issuancePercent = dashboard?.issuance_rate_percent ?: 0,
                    facultyCount = dashboard?.faculty_stage_count ?: 0,
                    hodCount = dashboard?.hod_stage_count ?: 0,
                    principalCount = dashboard?.principal_stage_count ?: 0
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            // 4. Quick Actions Section (footer)
            Text(
                text = "Quick actions",
                color = EduPassNavy,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onDepartmentReportsClick,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, EduPassCardBorder),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = EduPassWhite,
                        contentColor = EduPassBlue
                    )
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Image(
                            imageVector = DashboardIcons.BarChart,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Department reports",
                            color = EduPassBlue,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                OutlinedButton(
                    onClick = onApprovalRulesClick,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, EduPassCardBorder),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = EduPassWhite,
                        contentColor = EduPassBlue
                    )
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Image(
                            imageVector = DashboardIcons.ShieldCheck,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Approval rules",
                            color = EduPassBlue,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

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

@Composable
private fun StatOverviewCard(
    icon: ImageVector,
    label: String,
    count: String,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = EduPassWhite),
        border = BorderStroke(1.dp, EduPassCardBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .background(Color(0xFFEBF3FE), RoundedCornerShape(8.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        imageVector = icon,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp)
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = label,
                    color = EduPassTextSecondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Normal,
                    maxLines = 2,
                    lineHeight = 15.sp,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = count,
                color = EduPassBlue,
                fontSize = 34.sp,
                fontWeight = FontWeight.Bold,
                lineHeight = 36.sp
            )
        }
    }
}

@Composable
private fun RequestAnalyticsCard(
    totalSubmitted: Int,
    passesIssued: Int,
    issuancePercent: Int,
    facultyCount: Int,
    hodCount: Int,
    principalCount: Int
) {
    val maxStage = maxOf(facultyCount, hodCount, principalCount, 1).toFloat()
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = EduPassWhite),
        border = BorderStroke(1.dp, EduPassCardBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f, fill = false)
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .background(Color(0xFFEBF3FE), RoundedCornerShape(8.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            imageVector = DashboardIcons.BarChart,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Request analytics",
                        color = EduPassNavy,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Text(
                    text = "Live status",
                    color = EduPassTextSecondary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Normal
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Pass issuance · $passesIssued of $totalSubmitted requests",
                    color = EduPassTextSecondary,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Normal,
                    modifier = Modifier.weight(1f, fill = false),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "$issuancePercent%",
                    color = EduPassBlue,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color(0xFFF1F5F9))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth((issuancePercent / 100f).coerceIn(0f, 1f))
                        .height(6.dp)
                        .clip(RoundedCornerShape(50))
                        .background(EduPassBlue)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "Pending requests by stage",
                color = EduPassNavy,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(8.dp))

            Column {
                RoleProgressRow(
                    icon = DashboardIcons.FacultyGroup,
                    role = "Faculty",
                    count = facultyCount.toString(),
                    fraction = facultyCount / maxStage
                )
                Spacer(modifier = Modifier.height(10.dp))
                RoleProgressRow(
                    icon = DashboardIcons.ShieldCheck,
                    role = "HOD",
                    count = hodCount.toString(),
                    fraction = hodCount / maxStage
                )
                Spacer(modifier = Modifier.height(10.dp))
                RoleProgressRow(
                    icon = DashboardIcons.MedalRibbon,
                    role = "Principal",
                    count = principalCount.toString(),
                    fraction = principalCount / maxStage
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = "Counts reflect pending requests currently awaiting each role.",
                color = EduPassTextSecondary,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Normal
            )
        }
    }
}

@Composable
private fun RoleProgressRow(
    icon: ImageVector,
    role: String,
    count: String,
    fraction: Float
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier.width(96.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Image(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(13.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = role,
                color = EduPassTextSecondary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Normal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .height(8.dp)
                .clip(RoundedCornerShape(50))
                .background(Color(0xFFF1F5F9))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction.coerceIn(0f, 1f))
                    .height(8.dp)
                    .clip(RoundedCornerShape(50))
                    .background(EduPassBlue)
            )
        }

        Spacer(modifier = Modifier.width(10.dp))

        Text(
            text = count,
            color = EduPassNavy,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun PendingApprovalsQueueCard(
    pendingCount: Int,
    onReviewClick: () -> Unit
) {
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
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFFFEF3C7)),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        imageVector = DashboardIcons.ClipboardCheck,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "$pendingCount pending approvals",
                        color = EduPassNavy,
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Your Principal queue · live",
                        color = EduPassTextSecondary,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Normal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Button(
                onClick = onReviewClick,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = EduPassBlue,
                    contentColor = EduPassWhite
                ),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                modifier = Modifier.height(38.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "Review",
                        color = EduPassWhite,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "›",
                        color = EduPassWhite,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun PrincipalAttentionCard(
    requests: List<PrincipalRequestSummaryDto>,
    onRequestClick: (String) -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = EduPassWhite),
        border = BorderStroke(1.dp, EduPassCardBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Recent requests requiring Principal attention",
                color = EduPassNavy,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
            requests.take(3).forEach { req ->
                val orgOrType = req.organization_name?.takeIf { it.isNotBlank() }
                    ?: req.permission_type_name
                val dateText = FacultyFormatters.formatCompactDateTime(req.start_at, req.end_at)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onRequestClick(req.id) },
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${req.student_name} · ${req.roll_number}",
                            color = EduPassNavy,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "$orgOrType · $dateText",
                            color = EduPassTextSecondary,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Review ›",
                        color = EduPassBlue,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
private fun LiveMonitoringSummaryCard(
    outsideCount: Int,
    sectionCounts: List<com.edupass.app.data.remote.dto.PrincipalSectionCountDto>,
    onViewAllClick: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = EduPassWhite),
        border = BorderStroke(1.dp, EduPassCardBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f, fill = false)
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .background(Color(0xFFEBF3FE), RoundedCornerShape(10.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            imageVector = DashboardIcons.LocationPin,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "$outsideCount currently outside",
                        color = EduPassNavy,
                        fontSize = 16.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Text(
                    text = "• Live",
                    color = EduPassBlue,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            if (sectionCounts.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    sectionCounts.take(3).forEach { item ->
                        SectionStatBar(
                            section = "Section ${item.section}",
                            count = item.count,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(
                        text = "All departments · live active passes",
                        color = EduPassTextSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Normal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Text(
                    text = "View all ›",
                    color = EduPassBlue,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.clickable { onViewAllClick() }
                )
            }
        }
    }
}

@Composable
private fun SectionStatBar(
    section: String,
    count: Int,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = section,
                color = EduPassTextSecondary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Normal
            )
            Text(
                text = "$count",
                color = EduPassNavy,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.height(4.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(RoundedCornerShape(50))
                .background(Color(0xFFE2E8F0))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.35f)
                    .height(4.dp)
                    .clip(RoundedCornerShape(50))
                    .background(EduPassBlue)
            )
        }
    }
}

private object DashboardIcons {
    val DocumentOutline: ImageVector = ImageVector.Builder(
        name = "DocumentOutline",
        defaultWidth = 16.dp,
        defaultHeight = 16.dp,
        viewportWidth = 16f,
        viewportHeight = 16f
    ).path(
        stroke = SolidColor(EduPassBlue),
        strokeLineWidth = 1.6f
    ) {
        moveTo(4f, 2f)
        lineTo(9f, 2f)
        lineTo(13f, 6f)
        lineTo(13f, 14f)
        lineTo(4f, 14f)
        close()
        moveTo(9f, 2f)
        lineTo(9f, 6f)
        lineTo(13f, 6f)
    }.build()

    val CheckCircleOutline: ImageVector = ImageVector.Builder(
        name = "CheckCircleOutline",
        defaultWidth = 16.dp,
        defaultHeight = 16.dp,
        viewportWidth = 16f,
        viewportHeight = 16f
    ).path(
        stroke = SolidColor(EduPassBlue),
        strokeLineWidth = 1.6f
    ) {
        moveTo(8f, 14.5f)
        curveTo(11.59f, 14.5f, 14.5f, 11.59f, 14.5f, 8f)
        curveTo(14.5f, 4.41f, 11.59f, 1.5f, 8f, 1.5f)
        curveTo(4.41f, 1.5f, 1.5f, 4.41f, 1.5f, 8f)
        curveTo(1.5f, 11.59f, 4.41f, 14.5f, 8f, 14.5f)
        close()
        moveTo(5f, 8f)
        lineTo(7f, 10f)
        lineTo(11f, 6f)
    }.build()

    val BarChart: ImageVector = ImageVector.Builder(
        name = "BarChart",
        defaultWidth = 16.dp,
        defaultHeight = 16.dp,
        viewportWidth = 16f,
        viewportHeight = 16f
    ).path(
        stroke = SolidColor(EduPassBlue),
        strokeLineWidth = 1.8f
    ) {
        moveTo(3f, 13f)
        lineTo(3f, 7f)
        moveTo(8f, 13f)
        lineTo(8f, 3f)
        moveTo(13f, 13f)
        lineTo(13f, 9f)
    }.build()

    val FacultyGroup: ImageVector = ImageVector.Builder(
        name = "FacultyGroup",
        defaultWidth = 14.dp,
        defaultHeight = 14.dp,
        viewportWidth = 14f,
        viewportHeight = 14f
    ).path(
        stroke = SolidColor(EduPassTextSecondary),
        strokeLineWidth = 1.4f
    ) {
        moveTo(5f, 5f)
        curveTo(6.1f, 5f, 7f, 4.1f, 7f, 3f)
        curveTo(7f, 1.9f, 6.1f, 1f, 5f, 1f)
        curveTo(3.9f, 1f, 3f, 1.9f, 3f, 3f)
        curveTo(3f, 4.1f, 3.9f, 5f, 5f, 5f)
        close()
        moveTo(1.5f, 11f)
        curveTo(1.5f, 8.8f, 3.1f, 7.5f, 5f, 7.5f)
        curveTo(6.9f, 7.5f, 8.5f, 8.8f, 8.5f, 11f)
        moveTo(9.5f, 4f)
        curveTo(10.3f, 4f, 11f, 3.3f, 11f, 2.5f)
        moveTo(9f, 7.8f)
        curveTo(10.5f, 8f, 12f, 9.2f, 12f, 11f)
    }.build()

    val ShieldCheck: ImageVector = ImageVector.Builder(
        name = "ShieldCheck",
        defaultWidth = 14.dp,
        defaultHeight = 14.dp,
        viewportWidth = 14f,
        viewportHeight = 14f
    ).path(
        stroke = SolidColor(EduPassTextSecondary),
        strokeLineWidth = 1.4f
    ) {
        moveTo(7f, 1.5f)
        lineTo(2f, 3.5f)
        lineTo(2f, 7.5f)
        curveTo(2f, 10.8f, 4.5f, 12.8f, 7f, 13.5f)
        curveTo(9.5f, 12.8f, 12f, 10.8f, 12f, 7.5f)
        lineTo(12f, 3.5f)
        close()
        moveTo(5f, 7f)
        lineTo(6.5f, 8.5f)
        lineTo(9f, 5.5f)
    }.build()

    val MedalRibbon: ImageVector = ImageVector.Builder(
        name = "MedalRibbon",
        defaultWidth = 14.dp,
        defaultHeight = 14.dp,
        viewportWidth = 14f,
        viewportHeight = 14f
    ).path(
        stroke = SolidColor(EduPassTextSecondary),
        strokeLineWidth = 1.4f
    ) {
        moveTo(7f, 7f)
        curveTo(8.65f, 7f, 10f, 5.65f, 10f, 4f)
        curveTo(10f, 2.35f, 8.65f, 1f, 7f, 1f)
        curveTo(5.35f, 1f, 4f, 2.35f, 4f, 4f)
        curveTo(4f, 5.65f, 5.35f, 7f, 7f, 7f)
        close()
        moveTo(5f, 6.5f)
        lineTo(3.5f, 12.5f)
        lineTo(7f, 10.5f)
        lineTo(10.5f, 12.5f)
        lineTo(9f, 6.5f)
    }.build()

    val ClipboardCheck: ImageVector = ImageVector.Builder(
        name = "ClipboardCheck",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).path(
        stroke = SolidColor(Color(0xFFD97706)),
        strokeLineWidth = 1.8f
    ) {
        moveTo(9f, 4f)
        lineTo(15f, 4f)
        curveTo(16.1f, 4f, 17f, 4.9f, 17f, 6f)
        lineTo(17f, 19f)
        curveTo(17f, 20.1f, 16.1f, 21f, 15f, 21f)
        lineTo(9f, 21f)
        curveTo(7.9f, 21f, 7f, 20.1f, 7f, 19f)
        lineTo(7f, 6f)
        curveTo(7f, 4.9f, 7.9f, 4f, 9f, 4f)
        close()
        moveTo(9f, 4f)
        curveTo(9f, 2.9f, 9.9f, 2f, 11f, 2f)
        lineTo(13f, 2f)
        curveTo(14.1f, 2f, 15f, 2.9f, 15f, 4f)
        moveTo(10f, 12f)
        lineTo(12f, 14f)
        lineTo(15f, 10f)
    }.build()

    val LocationPin: ImageVector = ImageVector.Builder(
        name = "LocationPin",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).path(
        stroke = SolidColor(EduPassBlue),
        strokeLineWidth = 1.8f
    ) {
        moveTo(12f, 2f)
        curveTo(8.13f, 2f, 5f, 5.13f, 5f, 9f)
        curveTo(5f, 14.25f, 12f, 22f, 12f, 22f)
        curveTo(12f, 22f, 19f, 14.25f, 19f, 9f)
        curveTo(19f, 5.13f, 15.87f, 2f, 12f, 2f)
        close()
        moveTo(12f, 11.5f)
        curveTo(10.62f, 11.5f, 9.5f, 10.38f, 9.5f, 9f)
        curveTo(9.5f, 7.62f, 10.62f, 6.5f, 12f, 6.5f)
        curveTo(13.38f, 6.5f, 14.5f, 7.62f, 14.5f, 9f)
        curveTo(14.5f, 10.38f, 13.38f, 11.5f, 12f, 11.5f)
        close()
    }.build()
}

@Preview(
    showBackground = true,
    showSystemUi = true,
    device = "spec:width=390dp,height=844dp,dpi=420"
)
@Composable
fun PrincipalDashboardScreenPreview() {
    EduPassTheme {
        PrincipalDashboardScreen()
    }
}