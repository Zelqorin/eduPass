package com.edupass.app.ui.principal.profile

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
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
import com.edupass.app.ui.components.EduPassTopHeader
import com.edupass.app.ui.components.PrincipalBottomNavBar
import com.edupass.app.ui.theme.EduPassBlue
import com.edupass.app.ui.theme.EduPassCardBorder
import com.edupass.app.ui.theme.EduPassNavy
import com.edupass.app.ui.theme.EduPassRed
import com.edupass.app.ui.theme.EduPassScreenBg
import com.edupass.app.ui.theme.EduPassTextSecondary
import com.edupass.app.ui.theme.EduPassTheme
import com.edupass.app.ui.theme.EduPassWhite

data class PrincipalProfileData(
    val name: String = "Prof. N. Raman",
    val initials: String = "NR",
    val designation: String = "HOD · Computer Science & Engineering",
    val employeeId: String = "HOD-CSE-001",
    val department: String = "Computer Science & Engineering",
    val approvalScope: String = "Department-wide"
)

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
    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = EduPassScreenBg,
        topBar = {
            EduPassTopHeader(showNotificationBell = false)
        },
        bottomBar = {
            PrincipalBottomNavBar(
                selectedTab = 3, // Profile selected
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
                .padding(horizontal = 20.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.Start
        ) {

            Spacer(modifier = Modifier.height(16.dp))

            // Eyebrow & Title
            Text(
                text = "PRINCIPAL WORKSPACE",
                color = EduPassTextSecondary,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.8.sp
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Principal profile",
                color = EduPassNavy,
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.5).sp
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Identity Card
            IdentityCard(profileData = profileData)

            Spacer(modifier = Modifier.height(16.dp))

            // Work profile section
            Text(
                text = "Work profile",
                color = EduPassNavy,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(10.dp))

            WorkProfileCard(profileData = profileData)

            Spacer(modifier = Modifier.height(16.dp))

            // Settings section
            Text(
                text = "Settings",
                color = EduPassNavy,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(10.dp))

            SettingsCard(
                onNotificationPreferencesClick = onNotificationPreferencesClick,
                onApprovalRulesClick = onApprovalRulesClick,
                onDelegationClick = onDelegationClick,
                onHelpSupportClick = onHelpSupportClick
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Sign out button
            OutlinedButton(
                onClick = onSignOutClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp),
                shape = RoundedCornerShape(12.dp),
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
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Sign out",
                        color = EduPassRed,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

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

@Composable
private fun IdentityCard(profileData: PrincipalProfileData) {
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
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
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

            Spacer(modifier = Modifier.width(14.dp))

            Column {
                Text(
                    text = profileData.name,
                    color = EduPassNavy,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = profileData.designation,
                    color = EduPassTextSecondary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Normal
                )
            }
        }
    }
}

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
                .padding(horizontal = 16.dp, vertical = 4.dp)
        ) {
            // Row 1: Employee ID
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 11.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Employee ID",
                    color = EduPassNavy,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = profileData.employeeId,
                    color = EduPassTextSecondary,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Normal
                )
            }

            ProfileDivider()

            // Row 2: Department
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 11.dp),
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
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Text(
                    text = profileData.department,
                    color = EduPassTextSecondary,
                    fontSize = 13.sp,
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
                    .padding(vertical = 11.dp),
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
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Text(
                    text = profileData.approvalScope,
                    color = EduPassTextSecondary,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Normal
                )
            }
        }
    }
}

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
            SettingRow(
                icon = ProfileIcons.NotificationBell,
                title = "Notification preferences",
                onClick = onNotificationPreferencesClick
            )

            ProfileDivider(modifier = Modifier.padding(horizontal = 16.dp))

            SettingRow(
                icon = ProfileIcons.ApprovalRules,
                title = "Approval rules",
                onClick = onApprovalRulesClick
            )

            ProfileDivider(modifier = Modifier.padding(horizontal = 16.dp))

            SettingRow(
                icon = ProfileIcons.Delegation,
                title = "Delegation",
                onClick = onDelegationClick
            )

            ProfileDivider(modifier = Modifier.padding(horizontal = 16.dp))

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
            .padding(horizontal = 16.dp, vertical = 11.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .background(Color(0xFFEBF3FE), RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = title,
                color = EduPassNavy,
                fontSize = 14.5.sp,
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
}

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