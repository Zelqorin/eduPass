package com.edupass.app.ui.principal.profile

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.edupass.app.R
import com.edupass.app.ui.theme.EduPassBlue
import com.edupass.app.ui.theme.EduPassCardBorder
import com.edupass.app.ui.theme.EduPassNavy
import com.edupass.app.ui.theme.EduPassRed
import com.edupass.app.ui.theme.EduPassScreenBg
import com.edupass.app.ui.theme.EduPassTextMuted
import com.edupass.app.ui.theme.EduPassTextSecondary
import com.edupass.app.ui.theme.EduPassTheme
import com.edupass.app.ui.theme.EduPassWhite

// ---------------------------------------------------------------------------
// Data Model & Navigation Enums
// ---------------------------------------------------------------------------

data class PrincipalProfileData(
    val name: String = "Prof. N. Raman",
    val initials: String = "NR",
    val designation: String = "HOD · Computer Science & Engineering",
    val employeeId: String = "HOD-CSE-001",
    val department: String = "Computer Science & Engineering",
    val approvalScope: String = "Department-wide"
)

enum class PrincipalProfileTab(val label: String) {
    HOME("Home"),
    MY_SECTIONS("My sections"),
    LIVE("Live"),
    PROFILE("Profile")
}

// ---------------------------------------------------------------------------
// Main Screen Composable
// ---------------------------------------------------------------------------

@Composable
fun PrincipalProfileScreen(
    modifier: Modifier = Modifier,
    profileData: PrincipalProfileData = remember { PrincipalProfileData() },
    onNotificationPreferencesClick: () -> Unit = {},
    onApprovalRulesClick: () -> Unit = {},
    onDelegationClick: () -> Unit = {},
    onHelpSupportClick: () -> Unit = {},
    onSignOutClick: () -> Unit = {},
    onHomeTabClick: () -> Unit = {},
    onSectionsTabClick: () -> Unit = {},
    onLiveTabClick: () -> Unit = {},
    onProfileTabClick: () -> Unit = {}
) {
    var selectedTabIndex by remember { mutableIntStateOf(PrincipalProfileTab.PROFILE.ordinal) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = EduPassScreenBg,
        bottomBar = {
            PrincipalProfileBottomNavBar(
                selectedIndex = selectedTabIndex,
                onTabSelected = { index ->
                    selectedTabIndex = index
                    when (PrincipalProfileTab.entries[index]) {
                        PrincipalProfileTab.HOME -> onHomeTabClick()
                        PrincipalProfileTab.MY_SECTIONS -> onSectionsTabClick()
                        PrincipalProfileTab.LIVE -> onLiveTabClick()
                        PrincipalProfileTab.PROFILE -> onProfileTabClick()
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
            PrincipalProfileHeader()

            Spacer(modifier = Modifier.height(24.dp))

            // 2. Eyebrow & Title
            Text(
                text = "PRINCIPAL WORKSPACE",
                color = EduPassTextSecondary,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.8.sp
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Principal profile",
                color = EduPassNavy,
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.5).sp
            )

            Spacer(modifier = Modifier.height(20.dp))

            // 3. Identity Card (Avatar + Name + Designation)
            IdentityCard(profileData = profileData)

            Spacer(modifier = Modifier.height(24.dp))

            // 4. "Work profile" Section
            Text(
                text = "Work profile",
                color = EduPassNavy,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(14.dp))

            WorkProfileCard(profileData = profileData)

            Spacer(modifier = Modifier.height(24.dp))

            // 5. "Settings" Section
            Text(
                text = "Settings",
                color = EduPassNavy,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(14.dp))

            SettingsCard(
                onNotificationPreferencesClick = onNotificationPreferencesClick,
                onApprovalRulesClick = onApprovalRulesClick,
                onDelegationClick = onDelegationClick,
                onHelpSupportClick = onHelpSupportClick
            )

            Spacer(modifier = Modifier.height(20.dp))

            // 6. Sign Out Action
            OutlinedButton(
                onClick = onSignOutClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, Color(0xFFFCA5A5)),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = EduPassWhite,
                    contentColor = EduPassRed
                )
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Image(
                        imageVector = ProfileIcons.Logout,
                        contentDescription = null,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Sign out",
                        color = EduPassRed,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

// ---------------------------------------------------------------------------
// Header Component
// ---------------------------------------------------------------------------

@Composable
private fun PrincipalProfileHeader() {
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
// Identity Card
// ---------------------------------------------------------------------------

@Composable
private fun IdentityCard(profileData: PrincipalProfileData) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = EduPassWhite),
        border = BorderStroke(1.dp, EduPassCardBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Circular Avatar initials
            Box(
                modifier = Modifier
                    .size(58.dp)
                    .clip(CircleShape)
                    .background(EduPassBlue),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = profileData.initials,
                    color = EduPassWhite,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.width(16.dp))

            Column {
                Text(
                    text = profileData.name,
                    color = EduPassNavy,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = profileData.designation,
                    color = EduPassTextSecondary,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Normal
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Work Profile Card
// ---------------------------------------------------------------------------

@Composable
private fun WorkProfileCard(profileData: PrincipalProfileData) {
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
                .padding(horizontal = 18.dp, vertical = 6.dp)
        ) {
            // Row 1: Employee ID
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Employee ID",
                    color = EduPassNavy,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = profileData.employeeId,
                    color = EduPassTextSecondary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Normal
                )
            }

            ProfileDivider()

            // Row 2: Department
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 14.dp),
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
                            imageVector = ProfileIcons.DepartmentBuilding,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Department",
                        color = EduPassNavy,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Text(
                    text = profileData.department,
                    color = EduPassTextSecondary,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Normal,
                    textAlign = TextAlign.End,
                    modifier = Modifier.weight(1f, fill = false)
                )
            }

            ProfileDivider()

            // Row 3: Approval scope
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 14.dp),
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
                            imageVector = ProfileIcons.ApprovalScopeShield,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Approval scope",
                        color = EduPassNavy,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Text(
                    text = profileData.approvalScope,
                    color = EduPassTextSecondary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Normal
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Settings Card
// ---------------------------------------------------------------------------

@Composable
private fun SettingsCard(
    onNotificationPreferencesClick: () -> Unit,
    onApprovalRulesClick: () -> Unit,
    onDelegationClick: () -> Unit,
    onHelpSupportClick: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = EduPassWhite),
        border = BorderStroke(1.dp, EduPassCardBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Row 1: Notification preferences
            SettingRow(
                icon = ProfileIcons.NotificationBell,
                title = "Notification preferences",
                onClick = onNotificationPreferencesClick
            )

            ProfileDivider(modifier = Modifier.padding(horizontal = 18.dp))

            // Row 2: Approval rules
            SettingRow(
                icon = ProfileIcons.ApprovalRules,
                title = "Approval rules",
                onClick = onApprovalRulesClick
            )

            ProfileDivider(modifier = Modifier.padding(horizontal = 18.dp))

            // Row 3: Delegation
            SettingRow(
                icon = ProfileIcons.Delegation,
                title = "Delegation",
                onClick = onDelegationClick
            )

            ProfileDivider(modifier = Modifier.padding(horizontal = 18.dp))

            // Row 4: Help & support
            SettingRow(
                icon = ProfileIcons.HelpSupport,
                title = "Help & support",
                onClick = onHelpSupportClick
            )
        }
    }
}

@Composable
private fun SettingRow(
    icon: ImageVector,
    title: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 18.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .background(Color(0xFFEBF3FE), RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(17.dp)
                )
            }
            Spacer(modifier = Modifier.width(14.dp))
            Text(
                text = title,
                color = EduPassNavy,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold
            )
        }

        Image(
            imageVector = ProfileIcons.ChevronRight,
            contentDescription = null,
            modifier = Modifier.size(16.dp)
        )
    }
}

@Composable
private fun ProfileDivider(modifier: Modifier = Modifier) {
    HorizontalDivider(
        modifier = modifier,
        thickness = 1.dp,
        color = Color(0xFFF1F5F9)
    )
}

// ---------------------------------------------------------------------------
// Principal Bottom Navigation Bar
// ---------------------------------------------------------------------------

@Composable
private fun PrincipalProfileBottomNavBar(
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
            val tabs = PrincipalProfileTab.entries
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
                        PrincipalProfileTab.HOME -> ProfileIcons.NavHome(color)
                        PrincipalProfileTab.MY_SECTIONS -> ProfileIcons.NavMySections(color)
                        PrincipalProfileTab.LIVE -> ProfileIcons.NavLive(color)
                        PrincipalProfileTab.PROFILE -> ProfileIcons.NavProfile(color)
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

private object ProfileIcons {
    val DepartmentBuilding: ImageVector = ImageVector.Builder(
        name = "DepartmentBuilding",
        defaultWidth = 16.dp,
        defaultHeight = 16.dp,
        viewportWidth = 16f,
        viewportHeight = 16f
    ).path(
        stroke = SolidColor(EduPassBlue),
        strokeLineWidth = 1.6f
    ) {
        moveTo(2f, 14f)
        lineTo(14f, 14f)
        moveTo(3f, 14f)
        lineTo(3f, 3f)
        lineTo(13f, 3f)
        lineTo(13f, 14f)
        moveTo(6f, 6f)
        lineTo(7f, 6f)
        moveTo(9f, 6f)
        lineTo(10f, 6f)
        moveTo(6f, 9f)
        lineTo(7f, 9f)
        moveTo(9f, 9f)
        lineTo(10f, 9f)
    }.build()

    val ApprovalScopeShield: ImageVector = ImageVector.Builder(
        name = "ApprovalScopeShield",
        defaultWidth = 16.dp,
        defaultHeight = 16.dp,
        viewportWidth = 16f,
        viewportHeight = 16f
    ).path(
        stroke = SolidColor(EduPassBlue),
        strokeLineWidth = 1.6f
    ) {
        moveTo(8f, 2f)
        lineTo(3f, 4f)
        lineTo(3f, 8f)
        curveTo(3f, 11.5f, 5.5f, 13.8f, 8f, 14.5f)
        curveTo(10.5f, 13.8f, 13f, 11.5f, 13f, 8f)
        lineTo(13f, 4f)
        close()
        moveTo(6f, 8f)
        lineTo(7.5f, 9.5f)
        lineTo(10.5f, 6.5f)
    }.build()

    val NotificationBell: ImageVector = ImageVector.Builder(
        name = "NotificationBell",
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

    val ApprovalRules: ImageVector = ImageVector.Builder(
        name = "ApprovalRules",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).path(
        stroke = SolidColor(EduPassBlue),
        strokeLineWidth = 1.8f
    ) {
        moveTo(12f, 3f)
        lineTo(5f, 6f)
        lineTo(5f, 12f)
        curveTo(5f, 17f, 8.5f, 20.5f, 12f, 21.5f)
        curveTo(15.5f, 20.5f, 19f, 17f, 19f, 12f)
        lineTo(19f, 6f)
        close()
        moveTo(9f, 12f)
        lineTo(11f, 14f)
        lineTo(15f, 10f)
    }.build()

    val Delegation: ImageVector = ImageVector.Builder(
        name = "Delegation",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).path(
        stroke = SolidColor(EduPassBlue),
        strokeLineWidth = 1.8f
    ) {
        moveTo(8f, 11f)
        curveTo(9.65f, 11f, 11f, 9.65f, 11f, 8f)
        curveTo(11f, 6.35f, 9.65f, 5f, 8f, 5f)
        curveTo(6.35f, 5f, 5f, 6.35f, 5f, 8f)
        curveTo(5f, 9.65f, 6.35f, 11f, 8f, 11f)
        close()
        moveTo(3f, 18f)
        curveTo(3f, 15f, 5.5f, 13.5f, 8f, 13.5f)
        curveTo(10.5f, 13.5f, 13f, 15f, 13f, 18f)
        moveTo(15f, 7f)
        curveTo(16.1f, 7f, 17f, 6.1f, 17f, 5f)
        moveTo(14f, 13.2f)
        curveTo(15.5f, 13.5f, 18f, 14.5f, 18f, 17f)
    }.build()

    val HelpSupport: ImageVector = ImageVector.Builder(
        name = "HelpSupport",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).path(
        stroke = SolidColor(EduPassBlue),
        strokeLineWidth = 1.8f
    ) {
        moveTo(12f, 21f)
        curveTo(16.97f, 21f, 21f, 16.97f, 21f, 12f)
        curveTo(21f, 7.03f, 16.97f, 3f, 12f, 3f)
        curveTo(7.03f, 3f, 3f, 7.03f, 3f, 12f)
        curveTo(3f, 16.97f, 7.03f, 21f, 12f, 21f)
        close()
        moveTo(9.5f, 9f)
        curveTo(9.5f, 7.6f, 10.6f, 6.5f, 12f, 6.5f)
        curveTo(13.4f, 6.5f, 14.5f, 7.6f, 14.5f, 9f)
        curveTo(14.5f, 10.4f, 12f, 11f, 12f, 13f)
        moveTo(12f, 16.5f)
        lineTo(12.01f, 16.5f)
    }.build()

    val ChevronRight: ImageVector = ImageVector.Builder(
        name = "ChevronRight",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).path(
        stroke = SolidColor(EduPassTextSecondary),
        strokeLineWidth = 2f
    ) {
        moveTo(9f, 6f)
        lineTo(15f, 12f)
        lineTo(9f, 18f)
    }.build()

    val Logout: ImageVector = ImageVector.Builder(
        name = "Logout",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).path(
        stroke = SolidColor(EduPassRed),
        strokeLineWidth = 1.8f
    ) {
        moveTo(9f, 21f)
        lineTo(5f, 21f)
        curveTo(3.9f, 21f, 3f, 20.1f, 3f, 19f)
        lineTo(3f, 5f)
        curveTo(3f, 3.9f, 3.9f, 3f, 5f, 3f)
        lineTo(9f, 3f)
        moveTo(16f, 17f)
        lineTo(21f, 12f)
        lineTo(16f, 7f)
        moveTo(21f, 12f)
        lineTo(9f, 12f)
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
fun PrincipalProfileScreenPreview() {
    EduPassTheme {
        PrincipalProfileScreen()
    }
}