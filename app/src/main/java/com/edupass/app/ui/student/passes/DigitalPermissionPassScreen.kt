package com.edupass.app.ui.student.passes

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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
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
import com.edupass.app.ui.theme.EduPassTextSecondary
import com.edupass.app.ui.theme.EduPassTheme
import com.edupass.app.ui.theme.EduPassWhite
import com.edupass.app.data.remote.dto.ActivePassDto
import com.edupass.app.ui.components.EduPassTopHeader
import com.edupass.app.ui.student.permission.PermissionDateTimeFormatter
import com.edupass.app.ui.components.EduPassBottomNavBar
// ---------------------------------------------------------------------------
// Data Models
// ---------------------------------------------------------------------------

data class DigitalPassData(
    val requestId: String = "",
    val permissionTitle: String = "",
    val statusText: String = "Approved",
    val authorizationId: String = "",
    val studentName: String = "",
    val studentId: String = "",
    val permissionType: String = "",
    val destination: String = "",
    val date: String = "",
    val validTime: String = ""
)

fun selectExactActivePass(
    passes: List<ActivePassDto>,
    selectedPassRequestId: String?
): ActivePassDto? {
    val requestedId = selectedPassRequestId?.trim()?.takeIf { it.isNotEmpty() }
    return if (requestedId != null) {
        passes.firstOrNull { it.request_id == requestedId }
    } else {
        passes.firstOrNull()
    }
}

@Composable
fun DigitalPermissionPassScreen(
    modifier: Modifier = Modifier,
    passes: List<ActivePassDto> = emptyList(),
    selectedPassRequestId: String? = null,
    onPassSelected: (String) -> Unit = {},
    isLoading: Boolean = false,
    errorMessage: String? = null,
    onRetryClick: () -> Unit = {},
    onBackClick: () -> Unit = {},
    onNotificationClick: () -> Unit = {},
    onViewDigitalPassClick: (String) -> Unit = {},
    onBottomNavTabSelected: (Int) -> Unit = {}
) {
    val requestedId = selectedPassRequestId?.trim()?.takeIf { it.isNotEmpty() }
    val selectedPass = selectExactActivePass(passes, selectedPassRequestId)
    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = EduPassScreenBg,
        topBar = {
            EduPassTopHeader(
                onNotificationClick = onNotificationClick
            )
        },
        bottomBar = {
            EduPassBottomNavBar(
                selectedTabIndex = 2,
                onTabSelected = { index -> onBottomNavTabSelected(index) }
            )
        }
    ) { innerPadding ->

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(EduPassScreenBg)
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.Start
        ) {
            Spacer(modifier = Modifier.height(16.dp))

            when {
                isLoading && passes.isEmpty() -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 64.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(30.dp),
                            strokeWidth = 2.5.dp,
                            color = EduPassBlue
                        )
                    }
                }
                errorMessage != null && passes.isEmpty() -> {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = EduPassWhite),
                        border = BorderStroke(1.dp, EduPassCardBorder),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = errorMessage,
                                color = EduPassTextSecondary,
                                fontSize = 14.sp
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "Retry",
                                color = EduPassBlue,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.clickable { onRetryClick() }
                            )
                        }
                    }
                }
                passes.isEmpty() -> {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = EduPassWhite),
                        border = BorderStroke(1.dp, EduPassCardBorder),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp)
                        ) {
                            Text(
                                text = "No active digital pass",
                                color = EduPassNavy,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Your approved and currently valid digital passes will appear here once issued.",
                                color = EduPassTextSecondary,
                                fontSize = 13.5.sp,
                                lineHeight = 19.sp
                            )
                        }
                    }
                }
                else -> {
                    Text(
                        text = "Active Passes",
                        color = EduPassNavy,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.Start
                    ) {
                        passes.forEachIndexed { index, pass ->
                            val isSelected = pass.request_id == selectedPassRequestId
                            val status = when {
                                pass.exit_scanned_at == null -> "Active"
                                pass.entry_scanned_at == null -> "Ongoing"
                                else -> "Completed"
                            }
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = EduPassWhite),
                                border = BorderStroke(
                                    if (isSelected) 2.dp else 1.dp,
                                    if (isSelected) EduPassBlue else EduPassCardBorder
                                ),
                                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onPassSelected(pass.request_id) }
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "PERMISSION PASS",
                                            color = EduPassTextSecondary,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            letterSpacing = 0.8.sp
                                        )
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(50))
                                                .background(EduPassBlue.copy(alpha = 0.12f))
                                                .border(
                                                    1.dp,
                                                    EduPassBlue.copy(alpha = 0.35f),
                                                    RoundedCornerShape(50)
                                                )
                                                .padding(horizontal = 10.dp, vertical = 4.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = status,
                                                color = EduPassBlue,
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(8.dp))

                                    Text(
                                        text = pass.permission_type,
                                        color = EduPassNavy,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold
                                    )

                                    Spacer(modifier = Modifier.height(4.dp))

                                    Text(
                                        text = pass.reason?.takeIf { it.isNotBlank() } ?: "No reason provided",
                                        color = EduPassTextSecondary,
                                        fontSize = 14.sp,
                                        lineHeight = 20.sp
                                    )

                                    Spacer(modifier = Modifier.height(10.dp))

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Destination",
                                            color = EduPassTextSecondary,
                                            fontSize = 12.5.sp
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = pass.organization_name?.takeIf { it.isNotBlank() }
                                                ?: pass.destination ?: "Not specified",
                                            color = EduPassNavy,
                                            fontSize = 14.5.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(6.dp))

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Validity",
                                            color = EduPassTextSecondary,
                                            fontSize = 12.5.sp
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "${PermissionDateTimeFormatter.formatIsoDate(pass.valid_from)} · ${PermissionDateTimeFormatter.formatIsoTimeRange12h(pass.valid_from, pass.valid_until)}",
                                            color = EduPassNavy,
                                            fontSize = 14.5.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(6.dp))

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Pass code",
                                            color = EduPassTextSecondary,
                                            fontSize = 12.5.sp
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = pass.pass_code,
                                            color = EduPassNavy,
                                            fontSize = 14.5.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }

                            if (index < passes.size - 1) {
                                Spacer(modifier = Modifier.height(12.dp))
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    if (requestedId != null && selectedPass == null && !isLoading && errorMessage == null) {
                        Card(
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = EduPassWhite),
                            border = BorderStroke(1.dp, EduPassCardBorder),
                            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(20.dp)
                            ) {
                                Text(
                                    text = "Requested pass unavailable",
                                    color = EduPassNavy,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "The digital pass for request #${requestedId.takeLast(8).uppercase()} is no longer active or could not be found. Select another active pass above if needed.",
                                    color = EduPassTextSecondary,
                                    fontSize = 13.5.sp,
                                    lineHeight = 19.sp
                                )
                            }
                        }
                    }

                    if (selectedPass != null) {
                        Card(
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = EduPassWhite),
                            border = BorderStroke(1.dp, EduPassCardBorder),
                            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(20.dp)
                            ) {
                                Text(
                                    text = "Selected pass details",
                                    color = EduPassTextSecondary,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    letterSpacing = 0.8.sp
                                )
                                Spacer(modifier = Modifier.height(6.dp))

                                val status = when {
                                    selectedPass.exit_scanned_at == null -> "Active"
                                    selectedPass.entry_scanned_at == null -> "Ongoing"
                                    else -> "Completed"
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(EduPassBlue.copy(alpha = 0.12f))
                                        .border(
                                            1.dp,
                                            EduPassBlue.copy(alpha = 0.35f),
                                            RoundedCornerShape(50)
                                        )
                                        .padding(horizontal = 10.dp, vertical = 4.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = status,
                                        color = EduPassBlue,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }

                                Spacer(modifier = Modifier.height(12.dp))

                                Text(
                                    text = "Reason",
                                    color = EduPassTextSecondary,
                                    fontSize = 12.5.sp
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = selectedPass.reason?.takeIf { it.isNotBlank() } ?: "No reason provided",
                                    color = EduPassNavy,
                                    fontSize = 14.5.sp,
                                    lineHeight = 20.sp
                                )

                                Spacer(modifier = Modifier.height(12.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Destination / Organization",
                                        color = EduPassTextSecondary,
                                        fontSize = 12.5.sp
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = selectedPass.organization_name?.takeIf { it.isNotBlank() }
                                            ?: selectedPass.destination ?: "Not specified",
                                        color = EduPassNavy,
                                        fontSize = 14.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        lineHeight = 20.sp
                                    )
                                }

                                Spacer(modifier = Modifier.height(12.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Pass code",
                                        color = EduPassTextSecondary,
                                        fontSize = 12.5.sp
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = selectedPass.pass_code,
                                        color = EduPassNavy,
                                        fontSize = 14.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                Spacer(modifier = Modifier.height(12.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Valid until",
                                        color = EduPassTextSecondary,
                                        fontSize = 12.5.sp
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = PermissionDateTimeFormatter.formatIsoDate(selectedPass.valid_until),
                                        color = EduPassNavy,
                                        fontSize = 14.5.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }

                                Spacer(modifier = Modifier.height(16.dp))

                                Button(
                                    onClick = { onViewDigitalPassClick(selectedPass.request_id) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = EduPassBlue,
                                        contentColor = EduPassWhite
                                    ),
                                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        Image(
                                            imageVector = PassIcons.DigitalPassBadge,
                                            contentDescription = null,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "View digital pass",
                                            color = EduPassWhite,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}


// ---------------------------------------------------------------------------
// Permission Summary Banner (Blue Card with Approved Badge)
// ---------------------------------------------------------------------------

@Composable
private fun PermissionSummaryBanner(passData: DigitalPassData) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF3882F6),
                        Color(0xFF2563EB)
                    )
                )
            )
            .padding(22.dp)
    ) {
        Column {
            Text(
                text = "PERMISSION REQUEST",
                color = Color.White.copy(alpha = 0.85f),
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.8.sp
            )

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = passData.permissionTitle,
                color = Color.White,
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                lineHeight = 34.sp
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Approved Badge aligned to the bottom right
            Box(
                modifier = Modifier
                    .align(Alignment.End)
                    .clip(RoundedCornerShape(50))
                    .background(Color(0xFFE0F7F6))
                    .padding(horizontal = 14.dp, vertical = 5.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = passData.statusText,
                    color = Color(0xFF0F766E),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Digital Authorization Card
// ---------------------------------------------------------------------------

@Composable
private fun DigitalAuthorizationCard(passData: DigitalPassData) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = EduPassWhite),
        border = BorderStroke(1.dp, EduPassCardBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
        ) {
            Text(
                text = "DIGITAL AUTHORIZATION",
                color = EduPassTextSecondary,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.8.sp
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = passData.authorizationId,
                color = EduPassNavy,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(18.dp))

            // Two-column layout matching reference
            Row(modifier = Modifier.fillMaxWidth()) {
                // Column 1: Student & Valid Time
                Column(modifier = Modifier.weight(1f)) {
                    // Student
                    FieldLabelWithIcon(
                        icon = PassIcons.SmallPerson,
                        label = "Student"
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${passData.studentName} ·\n${passData.studentId}",
                        color = EduPassNavy,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        lineHeight = 20.sp
                    )

                    Spacer(modifier = Modifier.height(18.dp))

                    // Date and valid time
                    FieldLabelWithIcon(
                        icon = PassIcons.SmallClock,
                        label = "Date and valid time"
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = passData.date,
                        color = EduPassNavy,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = passData.validTime,
                        color = EduPassTextSecondary,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Normal
                    )
                }

                Spacer(modifier = Modifier.width(14.dp))

                // Column 2: Permission type & Destination
                Column(modifier = Modifier.weight(1f)) {
                    // Permission type
                    FieldLabelWithIcon(
                        icon = PassIcons.SmallBadge,
                        label = "Permission type"
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = passData.permissionType,
                        color = EduPassNavy,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )

                    Spacer(modifier = Modifier.height(28.dp))

                    // Destination
                    FieldLabelWithIcon(
                        icon = PassIcons.SmallPin,
                        label = "Destination"
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = passData.destination,
                        color = EduPassNavy,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        lineHeight = 19.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun FieldLabelWithIcon(icon: ImageVector, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Image(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(13.dp)
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = label,
            color = EduPassTextSecondary,
            fontSize = 12.sp,
            fontWeight = FontWeight.Normal
        )
    }
}

// ---------------------------------------------------------------------------
// Standalone Vector Icons
// ---------------------------------------------------------------------------

private object PassIcons {
    val NotificationBell: ImageVector = ImageVector.Builder(
        name = "NotificationBell",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).path(
        stroke = SolidColor(EduPassNavy),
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

    val DigitalPassBadge: ImageVector = ImageVector.Builder(
        name = "DigitalPassBadge",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).path(
        stroke = SolidColor(EduPassWhite),
        strokeLineWidth = 1.8f
    ) {
        moveTo(6f, 6f)
        curveTo(7.1f, 6f, 8f, 6.9f, 8f, 8f)
        lineTo(8f, 10f)
        lineTo(6f, 10f)
        curveTo(4.9f, 10f, 4f, 9.1f, 4f, 8f)
        curveTo(4f, 6.9f, 4.9f, 6f, 6f, 6f)
        close()
        moveTo(18f, 6f)
        curveTo(19.1f, 6f, 20f, 6.9f, 20f, 8f)
        curveTo(20f, 9.1f, 19.1f, 10f, 18f, 10f)
        lineTo(16f, 10f)
        lineTo(16f, 8f)
        curveTo(16f, 6.9f, 16.9f, 6f, 18f, 6f)
        close()
        moveTo(6f, 18f)
        curveTo(4.9f, 18f, 4f, 17.1f, 4f, 16f)
        curveTo(4f, 14.9f, 4.9f, 14f, 6f, 14f)
        lineTo(8f, 14f)
        lineTo(8f, 16f)
        curveTo(8f, 17.1f, 7.1f, 18f, 6f, 18f)
        close()
        moveTo(18f, 18f)
        curveTo(16.9f, 18f, 16f, 17.1f, 16f, 16f)
        lineTo(16f, 14f)
        lineTo(18f, 14f)
        curveTo(19.1f, 14f, 20f, 14.9f, 20f, 16f)
        curveTo(20f, 17.1f, 19.1f, 18f, 18f, 18f)
        close()
        moveTo(8f, 10f)
        lineTo(16f, 10f)
        lineTo(16f, 14f)
        lineTo(8f, 14f)
        close()
    }.build()

    val SmallPerson: ImageVector = ImageVector.Builder(
        name = "SmallPerson",
        defaultWidth = 16.dp,
        defaultHeight = 16.dp,
        viewportWidth = 16f,
        viewportHeight = 16f
    ).path(
        stroke = SolidColor(EduPassTextSecondary),
        strokeLineWidth = 1.5f
    ) {
        moveTo(8f, 7f)
        curveTo(9.1f, 7f, 10f, 6.1f, 10f, 5f)
        curveTo(10f, 3.9f, 9.1f, 3f, 8f, 3f)
        curveTo(6.9f, 3f, 6f, 3.9f, 6f, 5f)
        curveTo(6f, 6.1f, 6.9f, 7f, 8f, 7f)
        close()
        moveTo(4f, 13f)
        curveTo(4f, 10.8f, 5.8f, 9f, 8f, 9f)
        curveTo(10.2f, 9f, 12f, 10.8f, 12f, 13f)
    }.build()

    val SmallClock: ImageVector = ImageVector.Builder(
        name = "SmallClock",
        defaultWidth = 16.dp,
        defaultHeight = 16.dp,
        viewportWidth = 16f,
        viewportHeight = 16f
    ).path(
        stroke = SolidColor(EduPassTextSecondary),
        strokeLineWidth = 1.5f
    ) {
        moveTo(8f, 14f)
        curveTo(11.31f, 14f, 14f, 11.31f, 14f, 8f)
        curveTo(14f, 4.69f, 11.31f, 2f, 8f, 2f)
        curveTo(4.69f, 2f, 2f, 4.69f, 2f, 8f)
        curveTo(2f, 11.31f, 4.69f, 14f, 8f, 14f)
        close()
        moveTo(8f, 5f)
        lineTo(8f, 8f)
        lineTo(10.5f, 9.5f)
    }.build()

    val SmallBadge: ImageVector = ImageVector.Builder(
        name = "SmallBadge",
        defaultWidth = 16.dp,
        defaultHeight = 16.dp,
        viewportWidth = 16f,
        viewportHeight = 16f
    ).path(
        stroke = SolidColor(EduPassTextSecondary),
        strokeLineWidth = 1.5f
    ) {
        moveTo(5f, 3f)
        lineTo(11f, 3f)
        lineTo(13f, 7f)
        lineTo(8f, 13f)
        lineTo(3f, 7f)
        close()
    }.build()

    val SmallPin: ImageVector = ImageVector.Builder(
        name = "SmallPin",
        defaultWidth = 16.dp,
        defaultHeight = 16.dp,
        viewportWidth = 16f,
        viewportHeight = 16f
    ).path(
        stroke = SolidColor(EduPassTextSecondary),
        strokeLineWidth = 1.5f
    ) {
        moveTo(8f, 2f)
        curveTo(5.79f, 2f, 4f, 3.79f, 4f, 6f)
        curveTo(4f, 9.25f, 8f, 14f, 8f, 14f)
        curveTo(8f, 14f, 12f, 9.25f, 12f, 6f)
        curveTo(12f, 3.79f, 10.21f, 2f, 8f, 2f)
        close()
        moveTo(8f, 7.5f)
        curveTo(7.17f, 7.5f, 6.5f, 6.83f, 6.5f, 6f)
        curveTo(6.5f, 5.17f, 7.17f, 4.5f, 8f, 4.5f)
        curveTo(8.83f, 4.5f, 9.5f, 5.17f, 9.5f, 6f)
        curveTo(9.5f, 6.83f, 8.83f, 7.5f, 8f, 7.5f)
        close()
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
fun DigitalPermissionPassScreenPreview() {
    EduPassTheme {
        DigitalPermissionPassScreen()
    }
}