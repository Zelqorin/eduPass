package com.edupass.app.ui.student.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.Image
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
import com.edupass.app.ui.components.EduPassBottomNavBar
import com.edupass.app.ui.components.EduPassTopHeader
import com.edupass.app.ui.theme.EduPassBlue
import com.edupass.app.ui.theme.EduPassCardBorder
import com.edupass.app.ui.theme.EduPassNavy
import com.edupass.app.ui.theme.EduPassRed
import com.edupass.app.ui.theme.EduPassScreenBg
import com.edupass.app.ui.theme.EduPassTextSecondary
import com.edupass.app.ui.theme.EduPassTheme
import com.edupass.app.ui.theme.EduPassWhite

data class StudentProfileData(
    val name: String = "",
    val initials: String = "",
    val course: String = "",
    val rollNumber: String = "",
    val year: String = "",
    val section: String = "",
    val semester: String = ""
)

@Composable
fun StudentProfileScreen(
    modifier: Modifier = Modifier,
    profileData: StudentProfileData = remember { StudentProfileData() },
    onNotificationPreferencesClick: () -> Unit = {},
    onPrivacySecurityClick: () -> Unit = {},
    onHelpSupportClick: () -> Unit = {},
    onSignOutClick: () -> Unit = {},
    onHomeTabClick: () -> Unit = {},
    onRequestsTabClick: () -> Unit = {},
    onPassesTabClick: () -> Unit = {},
    onProfileTabClick: () -> Unit = {}
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = EduPassScreenBg,
        topBar = {
            EduPassTopHeader(
                showNotificationBell = false,
                trailingLabel = "Student"
            )
        },
        bottomBar = {
            // Shared student bottom bar: Home / Requests / Passes / Profile
            EduPassBottomNavBar(
                selectedTabIndex = 3, // Profile selected
                onTabSelected = { index ->
                    when (index) {
                        0 -> onHomeTabClick()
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
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.Start
        ) {
            // Eyebrow + title
            Text(
                text = "STUDENT WORKSPACE",
                color = EduPassTextSecondary,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.sp
            )
            Spacer(modifier = Modifier.height(5.dp))
            Text(
                text = "Student profile",
                color = EduPassNavy,
                fontSize = 30.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.5).sp
            )

            Spacer(modifier = Modifier.height(17.dp))

            // Identity card
            IdentityCard(profileData = profileData)

            Spacer(modifier = Modifier.height(22.dp))

            // Academic details
            Text(
                text = "Academic details",
                color = EduPassNavy,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(11.dp))
            WorkProfileCard(profileData = profileData)

            Spacer(modifier = Modifier.height(22.dp))

            // Settings
            Text(
                text = "Settings",
                color = EduPassNavy,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(11.dp))
            SettingsCard(
                onNotificationPreferencesClick = onNotificationPreferencesClick,
                onPrivacySecurityClick = onPrivacySecurityClick,
                onHelpSupportClick = onHelpSupportClick
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Sign out
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .background(EduPassWhite, RoundedCornerShape(16.dp))
                    .border(1.dp, EduPassCardBorder, RoundedCornerShape(16.dp))
                    .clickable { onSignOutClick() },
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Image(
                    imageVector = StudentIcons.Logout,
                    contentDescription = null,
                    modifier = Modifier.size(17.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Sign out",
                    color = EduPassRed,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium
                )
            }

            Spacer(modifier = Modifier.height(26.dp))
        }
    }
}

// ---------------------------------------------------------------------------
// Header
// ---------------------------------------------------------------------------

@Composable
private fun StudentProfileHeader() {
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
            text = "Student",
            color = EduPassTextSecondary,
            fontSize = 14.5.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

// ---------------------------------------------------------------------------
// Identity card
// ---------------------------------------------------------------------------

@Composable
private fun IdentityCard(profileData: StudentProfileData) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(EduPassWhite, RoundedCornerShape(16.dp))
            .border(1.dp, EduPassCardBorder, RoundedCornerShape(16.dp))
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
                fontSize = 19.sp,
                fontWeight = FontWeight.Normal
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
                text = profileData.course,
                color = EduPassTextSecondary,
                fontSize = 14.sp,
                lineHeight = 19.sp
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Academic details
// ---------------------------------------------------------------------------

@Composable
private fun WorkProfileCard(profileData: StudentProfileData) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(EduPassWhite, RoundedCornerShape(16.dp))
            .border(1.dp, EduPassCardBorder, RoundedCornerShape(16.dp))
            .padding(vertical = 2.dp)
    ) {
        WorkProfileRow(
            icon = StudentIcons.IdCard,
            label = "Roll number",
            value = profileData.rollNumber
        )
        ProfileDivider()
        WorkProfileRow(
            icon = StudentIcons.Calendar,
            label = "Year",
            value = profileData.year
        )
        ProfileDivider()
        WorkProfileRow(
            icon = StudentIcons.Layers,
            label = "Section",
            value = profileData.section
        )
        ProfileDivider()
        WorkProfileRow(
            icon = StudentIcons.Book,
            label = "Semester",
            value = profileData.semester
        )
    }
}

@Composable
private fun WorkProfileRow(icon: ImageVector, label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconChip(icon = icon)
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = label,
            color = EduPassNavy,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.width(120.dp)
        )
        Text(
            text = value,
            color = EduPassTextSecondary,
            fontSize = 15.sp,
            lineHeight = 20.sp,
            modifier = Modifier.weight(1f),
            textAlign = TextAlign.End
        )
    }
}

// ---------------------------------------------------------------------------
// Settings
// ---------------------------------------------------------------------------

@Composable
private fun SettingsCard(
    onNotificationPreferencesClick: () -> Unit,
    onPrivacySecurityClick: () -> Unit,
    onHelpSupportClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(EduPassWhite, RoundedCornerShape(16.dp))
            .border(1.dp, EduPassCardBorder, RoundedCornerShape(16.dp))
            .padding(vertical = 2.dp)
    ) {
        SettingRow(
            icon = StudentIcons.Bell,
            label = "Notification preferences",
            onClick = onNotificationPreferencesClick
        )
        ProfileDivider()
        SettingRow(
            icon = StudentIcons.Shield,
            label = "Privacy and security",
            onClick = onPrivacySecurityClick
        )
        ProfileDivider()
        SettingRow(
            icon = StudentIcons.Help,
            label = "Help & support",
            subtitle = "viitsmartpass@gmail.com",
            onClick = onHelpSupportClick
        )
    }
}

@Composable
private fun SettingRow(
    icon: ImageVector,
    label: String,
    subtitle: String? = null,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconChip(icon = icon)
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                color = EduPassNavy,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    color = EduPassBlue,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
        Image(
            imageVector = StudentIcons.ChevronRight,
            contentDescription = null,
            modifier = Modifier.size(17.dp)
        )
    }
}

// ---------------------------------------------------------------------------
// Small shared bits
// ---------------------------------------------------------------------------

@Composable
private fun IconChip(icon: ImageVector) {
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
}

@Composable
private fun ProfileDivider() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp)
            .height(1.dp)
            .background(Color(0xFFF1F5F9))
    )
}

// ---------------------------------------------------------------------------
// Icons
// ---------------------------------------------------------------------------

private object StudentIcons {
    val IdCard: ImageVector = ImageVector.Builder(
        name = "IdCard",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).path(
        stroke = SolidColor(EduPassBlue),
        strokeLineWidth = 1.8f
    ) {
        moveTo(3f, 5f)
        lineTo(21f, 5f)
        lineTo(21f, 19f)
        lineTo(3f, 19f)
        close()
        moveTo(9f, 9f)
        lineTo(9.01f, 9f)
        moveTo(15f, 9f)
        lineTo(19f, 9f)
        moveTo(15f, 12f)
        lineTo(19f, 12f)
        moveTo(15f, 15f)
        lineTo(19f, 15f)
        moveTo(6f, 9f)
        curveTo(6f, 10.66f, 7.34f, 12f, 9f, 12f)
        curveTo(10.66f, 12f, 12f, 10.66f, 12f, 9f)
        moveTo(5f, 16f)
        curveTo(5f, 14.34f, 6.79f, 13f, 9f, 13f)
        curveTo(11.21f, 13f, 13f, 14.34f, 13f, 16f)
    }.build()

    val Calendar: ImageVector = ImageVector.Builder(
        name = "Calendar",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).path(
        stroke = SolidColor(EduPassBlue),
        strokeLineWidth = 1.8f
    ) {
        moveTo(3f, 5f)
        lineTo(21f, 5f)
        lineTo(21f, 21f)
        lineTo(3f, 21f)
        close()
        moveTo(3f, 9f)
        lineTo(21f, 9f)
        moveTo(8f, 3f)
        lineTo(8f, 7f)
        moveTo(16f, 3f)
        lineTo(16f, 7f)
    }.build()

    val Layers: ImageVector = ImageVector.Builder(
        name = "Layers",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).path(
        stroke = SolidColor(EduPassBlue),
        strokeLineWidth = 1.8f
    ) {
        moveTo(12f, 3f)
        lineTo(3f, 8f)
        lineTo(12f, 13f)
        lineTo(21f, 8f)
        close()
        moveTo(3f, 13f)
        lineTo(12f, 18f)
        lineTo(21f, 13f)
        moveTo(3f, 18f)
        lineTo(12f, 23f)
        lineTo(21f, 18f)
    }.build()

    val Book: ImageVector = ImageVector.Builder(
        name = "Book",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).path(
        stroke = SolidColor(EduPassBlue),
        strokeLineWidth = 1.8f
    ) {
        moveTo(4f, 4f)
        lineTo(4f, 20f)
        lineTo(11f, 20f)
        curveTo(12.66f, 20f, 14f, 18.66f, 14f, 17f)
        lineTo(14f, 4f)
        lineTo(4f, 4f)
        close()
        moveTo(14f, 4f)
        lineTo(20f, 4f)
        lineTo(20f, 17f)
        curveTo(20f, 18.66f, 18.66f, 20f, 17f, 20f)
        lineTo(14f, 20f)
    }.build()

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

    val Shield: ImageVector = ImageVector.Builder(
        name = "Shield",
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

    val Help: ImageVector = ImageVector.Builder(
        name = "Help",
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

@Preview(showBackground = true, showSystemUi = true, device = "spec:width=412dp,height=915dp,dpi=420")
@Composable
fun StudentProfilePreview() {
    EduPassTheme { StudentProfileScreen() }
}