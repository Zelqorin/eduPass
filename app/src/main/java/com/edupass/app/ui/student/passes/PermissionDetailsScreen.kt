package com.edupass.app.ui.student.passes

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.edupass.app.ui.components.EduPassTopHeader
import com.edupass.app.ui.theme.EduPassBlue
import com.edupass.app.ui.theme.EduPassCardBorder
import com.edupass.app.ui.theme.EduPassDimens
import com.edupass.app.ui.theme.EduPassError
import com.edupass.app.ui.theme.EduPassErrorSoft
import com.edupass.app.ui.theme.EduPassFieldBg
import com.edupass.app.ui.theme.EduPassInfoBg
import com.edupass.app.ui.theme.EduPassInfoBorder
import com.edupass.app.ui.theme.EduPassNavy
import com.edupass.app.ui.theme.EduPassNeutralSoft
import com.edupass.app.ui.theme.EduPassScreenBg
import com.edupass.app.ui.theme.EduPassTextSecondary
import com.edupass.app.ui.theme.EduPassTheme
import com.edupass.app.ui.theme.EduPassWhite

// ---------------------------------------------------------------------------
// Data Model
// ---------------------------------------------------------------------------

data class PermissionPassDetails(
    val requestId: String = "",
    val passCode: String = "",
    val studentName: String = "",
    val studentId: String = "",
    val permissionType: String = "",
    val date: String = "",
    val validTime: String = "",
    val destination: String = "",
    val verifierNotice: String = "",
    val statusLabel: String = "VALID",
    val isValid: Boolean = true
)

// ---------------------------------------------------------------------------
// Main Screen Composable
// ---------------------------------------------------------------------------

@Composable
fun PermissionDetailsScreen(
    modifier: Modifier = Modifier,
    passDetails: PermissionPassDetails? = null,
    qrToken: String? = null,
    isLoadingQr: Boolean = false,
    qrErrorMessage: String? = null,
    onRetryQrClick: () -> Unit = {},
    onNotificationClick: () -> Unit = {},
    onBackClick: () -> Unit = {}
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = EduPassScreenBg,
        topBar = {
            EduPassTopHeader(
                showBackButton = true,
                onBackClick = onBackClick,
                onNotificationClick = onNotificationClick
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(
                    start = EduPassDimens.ScreenPadding,
                    end = EduPassDimens.ScreenPadding,
                    top = 12.dp,
                    bottom = 20.dp
                ),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (passDetails != null) {
                ActiveAuthorizationCard(
                    passDetails = passDetails,
                    qrToken = qrToken,
                    isLoadingQr = isLoadingQr,
                    qrErrorMessage = qrErrorMessage,
                    onRetryQrClick = onRetryQrClick
                )
            } else {
                Card(
                    shape = RoundedCornerShape(EduPassDimens.CardCornerRadius),
                    colors = CardDefaults.cardColors(containerColor = EduPassWhite),
                    border = BorderStroke(1.dp, EduPassCardBorder),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Pass details are unavailable.",
                        color = EduPassTextSecondary,
                        fontSize = 14.sp,
                        modifier = Modifier.padding(20.dp)
                    )
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Main Card: Active Authorization
// ---------------------------------------------------------------------------

@Composable
private fun ActiveAuthorizationCard(
    passDetails: PermissionPassDetails,
    qrToken: String?,
    isLoadingQr: Boolean,
    qrErrorMessage: String?,
    onRetryQrClick: () -> Unit
) {
    val badgeBg = if (passDetails.isValid) EduPassBlue else EduPassErrorSoft
    val badgeContent = if (passDetails.isValid) EduPassWhite else EduPassError
    val noticeBg = if (passDetails.isValid) EduPassInfoBg else EduPassErrorSoft
    val noticeBorder = if (passDetails.isValid) EduPassInfoBorder else EduPassError.copy(alpha = 0.35f)
    val noticeTextColor = if (passDetails.isValid) Color(0xFF334155) else Color(0xFF991B1B)
    val noticeAccent = if (passDetails.isValid) EduPassBlue else EduPassError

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
                .padding(16.dp)
        ) {
            // Card header: "ACTIVE AUTHORIZATION" + semantic status badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = if (passDetails.isValid) "Active " else "",
                        color = EduPassNavy,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Normal
                    )
                    Text(
                        text = "AUTHORIZATION",
                        color = EduPassNavy,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.6.sp
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(badgeBg)
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = passDetails.statusLabel,
                        color = badgeContent,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.5.sp,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Student Name & ID
            Text(
                text = passDetails.studentName,
                color = EduPassNavy,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.3).sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (passDetails.studentId.isNotBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = passDetails.studentId,
                    color = EduPassTextSecondary,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Medium
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Authorization Status Banner
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(noticeBg, RoundedCornerShape(10.dp))
                    .border(1.dp, noticeBorder, RoundedCornerShape(10.dp))
                    .padding(horizontal = 12.dp, vertical = 9.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    InfoCircleBadge(color = noticeAccent)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (passDetails.isValid) {
                            "AUTHORIZED TO BE OUTSIDE CAMPUS"
                        } else {
                            "THIS AUTHORIZATION IS NO LONGER ACTIVE"
                        },
                        color = noticeTextColor,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.4.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Compact Metadata Grid: Permission type & Pass code (when available)
            Row(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.weight(1f)) {
                    DetailLabel("Permission type")
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = passDetails.permissionType,
                        color = EduPassNavy,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (passDetails.passCode.isNotBlank()) {
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(horizontalAlignment = Alignment.End) {
                        DetailLabel("Pass code")
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = passDetails.passCode,
                            color = EduPassNavy,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.5.sp,
                            maxLines = 1
                        )
                    }
                }
            }

            // Compact Schedule Block (date + time together without empty rows)
            if (passDetails.date.isNotBlank() || passDetails.validTime.isNotBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(EduPassFieldBg)
                        .border(1.dp, EduPassCardBorder, RoundedCornerShape(10.dp))
                        .padding(horizontal = 12.dp, vertical = 9.dp)
                ) {
                    if (passDetails.date.isNotBlank() && passDetails.validTime.isNotBlank()) {
                        DetailLabel("Date & valid time")
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = passDetails.date,
                            color = EduPassNavy,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(1.dp))
                        Text(
                            text = passDetails.validTime,
                            color = EduPassTextSecondary,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    } else if (passDetails.date.isNotBlank()) {
                        DetailLabel("Date")
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = passDetails.date,
                            color = EduPassNavy,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    } else {
                        DetailLabel("Valid time")
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = passDetails.validTime,
                            color = EduPassNavy,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            if (passDetails.destination.isNotBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                DetailLabel("Destination")
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = passDetails.destination,
                    color = EduPassNavy,
                    fontSize = 14.sp,
                    lineHeight = 19.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(thickness = 1.dp, color = EduPassNeutralSoft)
            Spacer(modifier = Modifier.height(14.dp))

            // Prominent Square QR Code Container (exact QrCodeGenerator payload untouched)
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(228.dp)
                        .background(EduPassWhite, RoundedCornerShape(14.dp))
                        .border(1.dp, EduPassCardBorder, RoundedCornerShape(14.dp))
                        .padding(14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    when {
                        isLoadingQr -> {
                            CircularProgressIndicator(
                                modifier = Modifier.size(32.dp),
                                strokeWidth = 2.5.dp,
                                color = EduPassBlue
                            )
                        }
                        qrErrorMessage != null -> {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = qrErrorMessage,
                                    color = EduPassTextSecondary,
                                    fontSize = 12.5.sp,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = "Retry",
                                    color = EduPassBlue,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.clickable { onRetryQrClick() }
                                )
                            }
                        }
                        !qrToken.isNullOrBlank() -> {
                            QrCodeRenderer(
                                payload = qrToken,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        else -> {
                            Text(
                                text = "QR token unavailable",
                                color = EduPassTextSecondary,
                                fontSize = 12.5.sp
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = "Scan to verify pass and valid time",
                color = EduPassTextSecondary,
                fontSize = 12.5.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )

            if (passDetails.verifierNotice.isNotBlank()) {
                Spacer(modifier = Modifier.height(12.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(EduPassInfoBg, RoundedCornerShape(12.dp))
                        .border(1.dp, EduPassInfoBorder, RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 9.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        InfoCircleBadge(color = EduPassBlue)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = passDetails.verifierNotice,
                            color = Color(0xFF334155),
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Medium,
                            lineHeight = 17.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DetailLabel(text: String) {
    Text(
        text = text,
        color = EduPassTextSecondary,
        fontSize = 11.5.sp,
        fontWeight = FontWeight.Medium
    )
}

@Composable
private fun InfoCircleBadge(color: Color = EduPassBlue) {
    Box(
        modifier = Modifier
            .size(18.dp)
            .border(1.3.dp, color, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "i",
            color = color,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

// ---------------------------------------------------------------------------
// Deterministic Canvas QR Code Renderer (UNMODIFIED payload/algorithm)
// ---------------------------------------------------------------------------

@Composable
private fun QrCodeRenderer(
    payload: String,
    modifier: Modifier = Modifier
) {
    val matrix = remember(payload) {
        QrCodeGenerator.encode(payload)
    }

    Canvas(modifier = modifier.aspectRatio(1f)) {
        val moduleCount = matrix.size
        val quietZone = 2
        val totalModules = moduleCount + quietZone * 2
        val moduleSize = size.width / totalModules

        drawRect(color = Color.White, size = size)

        for (r in 0 until moduleCount) {
            for (c in 0 until moduleCount) {
                if (matrix[r][c]) {
                    drawRect(
                        color = Color.Black,
                        topLeft = Offset((c + quietZone) * moduleSize, (r + quietZone) * moduleSize),
                        size = Size(moduleSize + 0.5f, moduleSize + 0.5f)
                    )
                }
            }
        }
    }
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
fun PermissionDetailsScreenPreview() {
    EduPassTheme {
        PermissionDetailsScreen()
    }
}
