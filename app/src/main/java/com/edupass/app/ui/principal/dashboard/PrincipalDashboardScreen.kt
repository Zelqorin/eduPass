package com.edupass.app.ui.principal.dashboard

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
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.edupass.app.R
import com.edupass.app.ui.theme.EduPassBlue
import com.edupass.app.ui.theme.EduPassCardBorder
import com.edupass.app.ui.theme.EduPassNavy
import com.edupass.app.ui.theme.EduPassScreenBg
import com.edupass.app.ui.theme.EduPassTextMuted
import com.edupass.app.ui.theme.EduPassTextSecondary
import com.edupass.app.ui.theme.EduPassTheme
import com.edupass.app.ui.theme.EduPassWhite

// ---------------------------------------------------------------------------
// Navigation Enum
// ---------------------------------------------------------------------------

enum class PrincipalDashboardTab(val label: String) {
    HOME("Home"),
    MY_SECTIONS("My sections"),
    LIVE("Live"),
    PROFILE("Profile")
}

// ---------------------------------------------------------------------------
// Main Dashboard Screen Composable
// ---------------------------------------------------------------------------

@Composable
fun PrincipalDashboardScreen(
    modifier: Modifier = Modifier,
    onReviewApprovalsClick: () -> Unit = {},
    onViewLiveClick: () -> Unit = {},
    onDepartmentReportsClick: () -> Unit = {},
    onApprovalRulesClick: () -> Unit = {},
    onHomeTabClick: () -> Unit = {},
    onSectionsTabClick: () -> Unit = {},
    onLiveTabClick: () -> Unit = {},
    onProfileTabClick: () -> Unit = {}
) {
    var selectedTabIndex by remember { mutableIntStateOf(PrincipalDashboardTab.HOME.ordinal) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = EduPassScreenBg,
        bottomBar = {
            PrincipalDashboardBottomNavBar(
                selectedIndex = selectedTabIndex,
                onTabSelected = { index ->
                    selectedTabIndex = index
                    when (PrincipalDashboardTab.entries[index]) {
                        PrincipalDashboardTab.HOME -> onHomeTabClick()
                        PrincipalDashboardTab.MY_SECTIONS -> onSectionsTabClick()
                        PrincipalDashboardTab.LIVE -> onLiveTabClick()
                        PrincipalDashboardTab.PROFILE -> onProfileTabClick()
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.Start
        ) {
            // 1. Header: Logo, App Name, Principal Role
            PrincipalTopHeader()

            Spacer(modifier = Modifier.height(24.dp))

            // 2. Eyebrow, Title & Subtitles
            Text(
                text = "PRINCIPAL WORKSPACE",
                color = EduPassTextSecondary,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.8.sp
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Principal dashboard",
                color = EduPassNavy,
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.5).sp
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Prof. N. Raman · HOD CSE",
                color = EduPassTextSecondary,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.Normal
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Sub-context Row: Left = "CSE · June 2025", Right = "Department-wide"
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "CSE · June 2025",
                    color = EduPassNavy,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Department-wide",
                    color = EduPassTextSecondary,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Normal
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // 3. Two Statistics Cards (Submitted 87, Passes issued 62)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                StatOverviewCard(
                    icon = DashboardIcons.DocumentOutline,
                    label = "Submitted requests",
                    count = "87",
                    modifier = Modifier.weight(1f)
                )

                StatOverviewCard(
                    icon = DashboardIcons.CheckCircleOutline,
                    label = "Passes issued",
                    count = "62",
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            // 4. Request Analytics Card
            RequestAnalyticsCard()

            Spacer(modifier = Modifier.height(18.dp))

            // 5. Pending Approvals Card (6 pending approvals)
            PendingApprovalsQueueCard(
                pendingCount = 6,
                onReviewClick = onReviewApprovalsClick
            )

            Spacer(modifier = Modifier.height(18.dp))

            // 6. Live Monitoring Card (18 currently outside)
            LiveMonitoringSummaryCard(
                outsideCount = 18,
                onViewAllClick = onViewLiveClick
            )

            Spacer(modifier = Modifier.height(24.dp))

            // 7. Quick Actions Section
            Text(
                text = "Quick actions",
                color = EduPassNavy,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                OutlinedButton(
                    onClick = onDepartmentReportsClick,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, EduPassCardBorder),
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
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Department reports",
                            color = EduPassBlue,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold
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
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Approval rules",
                            color = EduPassBlue,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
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
// Statistics Card (Submitted & Issued)
// ---------------------------------------------------------------------------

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
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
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
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Normal
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = count,
                color = EduPassBlue,
                fontSize = 36.sp,
                fontWeight = FontWeight.Bold,
                lineHeight = 36.sp
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Request Analytics Card
// ---------------------------------------------------------------------------

@Composable
private fun RequestAnalyticsCard() {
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
                .padding(18.dp)
        ) {
            // Header Row: Analytics icon + Title + June 2025
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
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
                        fontSize = 16.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Text(
                    text = "June 2025",
                    color = EduPassTextSecondary,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Normal
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Pass issuance rate summary
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Pass issuance · 62 of 87 requests",
                    color = EduPassTextSecondary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Normal
                )
                Text(
                    text = "71%",
                    color = EduPassBlue,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            // 71% Progress Bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color(0xFFF1F5F9))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.71f)
                        .height(6.dp)
                        .clip(RoundedCornerShape(50))
                        .background(EduPassBlue)
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Review activity by role
            Text(
                text = "Review activity by role",
                color = EduPassNavy,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                RoleProgressColumn(
                    icon = DashboardIcons.FacultyGroup,
                    role = "Faculty",
                    count = "19",
                    progressFraction = 0.65f,
                    modifier = Modifier.weight(1f)
                )

                RoleProgressColumn(
                    icon = DashboardIcons.ShieldCheck,
                    role = "HOD",
                    count = "6",
                    progressFraction = 0.35f,
                    modifier = Modifier.weight(1f)
                )

                RoleProgressColumn(
                    icon = DashboardIcons.MedalRibbon,
                    role = "Principal",
                    count = "2",
                    progressFraction = 0.15f,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Footnote
            Text(
                text = "Role counts may overlap; not a breakdown of 87.",
                color = EduPassTextSecondary,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Normal
            )
        }
    }
}

@Composable
private fun RoleProgressColumn(
    icon: ImageVector,
    role: String,
    count: String,
    progressFraction: Float,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(13.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = role,
                    color = EduPassTextSecondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Normal
                )
            }

            Text(
                text = count,
                color = EduPassBlue,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.height(4.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(5.dp)
                .clip(RoundedCornerShape(50))
                .background(Color(0xFFF1F5F9))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(progressFraction)
                    .height(5.dp)
                    .clip(RoundedCornerShape(50))
                    .background(EduPassBlue)
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Pending Approvals Card
// ---------------------------------------------------------------------------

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
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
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

                Spacer(modifier = Modifier.width(14.dp))

                Column {
                    Text(
                        text = "$pendingCount pending approvals",
                        color = EduPassNavy,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Your HOD queue · live",
                        color = EduPassTextSecondary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Normal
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

// ---------------------------------------------------------------------------
// Live Monitoring Summary Card
// ---------------------------------------------------------------------------

@Composable
private fun LiveMonitoringSummaryCard(
    outsideCount: Int,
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
                .padding(18.dp)
        ) {
            // Header Row: Pin icon + "18 currently outside" + "• Live"
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .background(Color(0xFFEBF3FE), RoundedCornerShape(10.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            imageVector = DashboardIcons.LocationPin,
                            contentDescription = null,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "$outsideCount currently outside",
                        color = EduPassNavy,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Text(
                    text = "• Live",
                    color = EduPassBlue,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 3 Section progress bars
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                SectionStatBar(
                    section = "Section A",
                    count = 1,
                    modifier = Modifier.weight(1f)
                )
                SectionStatBar(
                    section = "Section B",
                    count = 1,
                    modifier = Modifier.weight(1f)
                )
                SectionStatBar(
                    section = "Section C",
                    count = 1,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Footer note on left + "View all ›" action link on right
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Column {
                    Text(
                        text = "All departments · visible list only",
                        color = EduPassTextSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Normal
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "3 of 18 students shown",
                        color = EduPassTextSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Normal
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

// ---------------------------------------------------------------------------
// Principal Bottom Navigation Bar
// ---------------------------------------------------------------------------

@Composable
private fun PrincipalDashboardBottomNavBar(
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
            val tabs = PrincipalDashboardTab.entries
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
                        PrincipalDashboardTab.HOME -> DashboardIcons.NavHome(color)
                        PrincipalDashboardTab.MY_SECTIONS -> DashboardIcons.NavMySections(color)
                        PrincipalDashboardTab.LIVE -> DashboardIcons.NavLive(color)
                        PrincipalDashboardTab.PROFILE -> DashboardIcons.NavProfile(color)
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
fun PrincipalDashboardScreenPreview() {
    EduPassTheme {
        PrincipalDashboardScreen()
    }
}