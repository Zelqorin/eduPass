package com.edupass.app.ui.faculty.requests

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.edupass.app.data.remote.dto.FacultyDocumentDto
import com.edupass.app.data.remote.dto.FacultyRequestDetailDto
import com.edupass.app.ui.faculty.FacultyColors
import com.edupass.app.ui.faculty.FacultyDimens
import com.edupass.app.ui.faculty.FacultyFormatters
import com.edupass.app.ui.faculty.FacultyIcons
import com.edupass.app.ui.faculty.FacultyTopHeader
import com.edupass.app.ui.theme.EduPassTheme

@Composable
fun ReviewRequestScreen(
    modifier: Modifier = Modifier,
    detail: FacultyRequestDetailDto? = null,
    isLoading: Boolean = false,
    errorMessage: String? = null,
    isSubmitting: Boolean = false,
    decisionError: String? = null,
    onRetryClick: () -> Unit = {},
    onApproveClick: (String?) -> Unit = {},
    onRejectClick: (String) -> Unit = {},
    onOpenDocumentClick: (FacultyDocumentDto) -> Unit = {},
    onNotificationClick: () -> Unit = {},
    onBackClick: () -> Unit = {}
) {
    var remarksText by remember(detail?.id) { mutableStateOf("") }
    var localValidationError by remember(detail?.id) { mutableStateOf<String?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(FacultyColors.Background)
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = FacultyDimens.ScreenPadding)
    ) {
        Spacer(modifier = Modifier.height(16.dp))
        FacultyTopHeader(spacedSubtitle = true, onNotificationClick = onNotificationClick)

        Spacer(modifier = Modifier.height(24.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "FACULTY      REVIEW",
                color = FacultyColors.Slate,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.6.sp
            )
            Text(
                text = "← Back",
                color = FacultyColors.Blue,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.clickable { onBackClick() }
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Image(
                imageVector = FacultyIcons.Report(FacultyColors.Blue),
                contentDescription = null,
                modifier = Modifier.size(26.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = "Review request",
                color = FacultyColors.Navy,
                fontSize = 30.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.5).sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        when {
            isLoading && detail == null -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 48.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(28.dp),
                        strokeWidth = 2.5.dp,
                        color = FacultyColors.Blue
                    )
                }
            }
            errorMessage != null && detail == null -> {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(FacultyColors.White, RoundedCornerShape(16.dp))
                        .border(1.dp, FacultyColors.Border, RoundedCornerShape(16.dp))
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(text = errorMessage, color = FacultyColors.Slate, fontSize = 14.sp)
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Retry",
                        color = FacultyColors.Blue,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.clickable { onRetryClick() }
                    )
                }
            }
            detail != null -> {
                val (statusLabel, statusBg, statusFg) = when {
                    detail.can_faculty_act -> Triple("Pending faculty approval", FacultyColors.AmberSoft, FacultyColors.Amber)
                    detail.status == "pending" && detail.current_approver_role == "hod" ->
                        Triple("Pending HOD approval", FacultyColors.BlueSoft, FacultyColors.Blue)
                    detail.status == "pending" && detail.current_approver_role == "principal" ->
                        Triple("Pending Principal approval", FacultyColors.BlueSoft, FacultyColors.Blue)
                    detail.status == "approved" -> Triple("Approved", FacultyColors.TealSoft, FacultyColors.Teal)
                    detail.status == "rejected" -> Triple("Rejected", FacultyColors.RedSoft, FacultyColors.Red)
                    else -> Triple(detail.status.replaceFirstChar { it.uppercase() }, FacultyColors.NeutralSoft, FacultyColors.Slate)
                }

                PendingPill(
                    text = statusLabel,
                    background = statusBg,
                    foreground = statusFg
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "Permission request details",
                    color = FacultyColors.Slate,
                    fontSize = 15.sp
                )

                Spacer(modifier = Modifier.height(18.dp))

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(FacultyColors.White, RoundedCornerShape(16.dp))
                        .border(1.dp, FacultyColors.Border, RoundedCornerShape(16.dp))
                        .padding(18.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Image(
                            imageVector = FacultyIcons.User(FacultyColors.Blue),
                            contentDescription = null,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = detail.student_name,
                            color = FacultyColors.Navy,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                        Row(
                            modifier = Modifier
                                .height(34.dp)
                                .background(FacultyColors.BlueSoft, CircleShape)
                                .padding(horizontal = 13.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Image(
                                imageVector = FacultyIcons.Briefcase(FacultyColors.Blue),
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(7.dp))
                            Text(
                                text = detail.permission_type_name,
                                color = FacultyColors.Blue,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(7.dp))

                    val submittedText = detail.submitted_at?.let { FacultyFormatters.formatFullDate(it) } ?: "Recently"
                    Text(
                        text = "Submitted on $submittedText",
                        color = FacultyColors.Slate,
                        fontSize = 14.sp
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(FacultyColors.BlueSoft, RoundedCornerShape(14.dp))
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Image(
                            imageVector = FacultyIcons.Info(FacultyColors.Blue),
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Column {
                            Text(
                                text = "Student · ${detail.permission_type_name}",
                                color = FacultyColors.Slate,
                                fontSize = 14.sp
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            val yearLabel = FacultyFormatters.yearLabelFromSemester(detail.semester)
                            Text(
                                text = "${detail.roll_number} · $yearLabel · Section ${detail.section_name}",
                                color = FacultyColors.Slate,
                                fontSize = 14.sp
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Image(
                            imageVector = FacultyIcons.CheckCircle(FacultyColors.Blue),
                            contentDescription = null,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(9.dp))
                        Text(
                            text = "Authorization timeline",
                            color = FacultyColors.Navy,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    AuthorizationTimeline(detail = detail)

                    Spacer(modifier = Modifier.height(16.dp))

                    PendingPill(
                        text = statusLabel,
                        background = statusBg,
                        foreground = statusFg
                    )

                    Spacer(modifier = Modifier.height(18.dp))

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(FacultyColors.BorderSoft)
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Image(
                            imageVector = FacultyIcons.Clipboard(FacultyColors.Blue),
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(9.dp))
                        Text(
                            text = "Permission details",
                            color = FacultyColors.Navy,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Row(modifier = Modifier.fillMaxWidth()) {
                        DetailCell(
                            icon = FacultyIcons.Building(FacultyColors.Slate),
                            label = "Type",
                            value = detail.permission_type_name,
                            modifier = Modifier.weight(1f)
                        )
                        DetailCell(
                            icon = FacultyIcons.Calendar(FacultyColors.Slate),
                            label = "Date",
                            value = FacultyFormatters.formatFullDate(detail.start_at),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(modifier = Modifier.fillMaxWidth()) {
                        DetailCell(
                            icon = FacultyIcons.Clock(FacultyColors.Slate),
                            label = "Time",
                            value = FacultyFormatters.formatTimeRange12h(detail.start_at, detail.end_at),
                            modifier = Modifier.weight(1f)
                        )
                        DetailCell(
                            icon = FacultyIcons.Pin(FacultyColors.Slate),
                            label = "Destination",
                            value = detail.destination?.takeIf { it.isNotBlank() }
                                ?: detail.organization_name?.takeIf { it.isNotBlank() }
                                ?: "Not specified",
                            modifier = Modifier.weight(1f)
                        )
                    }

                    if (!detail.contact_number.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(16.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(FacultyColors.BorderSoft)
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Image(
                                imageVector = FacultyIcons.Phone(FacultyColors.Blue),
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(9.dp))
                            Text(
                                text = "Contact details",
                                color = FacultyColors.Slate,
                                fontSize = 12.5.sp
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = detail.contact_number,
                            color = FacultyColors.Slate,
                            fontSize = 15.sp
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Image(
                            imageVector = FacultyIcons.Message(FacultyColors.Blue),
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(9.dp))
                        Text(
                            text = "Reason",
                            color = FacultyColors.Navy,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = detail.reason,
                        color = FacultyColors.Slate,
                        fontSize = 14.sp,
                        lineHeight = 21.sp
                    )

                    if (detail.documents.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(16.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(FacultyColors.BorderSoft)
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = "Supporting documents",
                            color = FacultyColors.Navy,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        detail.documents.forEach { doc ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(FacultyColors.Panel, RoundedCornerShape(12.dp))
                                    .border(1.dp, FacultyColors.Border, RoundedCornerShape(12.dp))
                                    .clickable(enabled = !doc.signed_url.isNullOrBlank()) {
                                        onOpenDocumentClick(doc)
                                    }
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = doc.file_name,
                                    color = FacultyColors.Navy,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (!doc.signed_url.isNullOrBlank()) "View" else "Unavailable",
                                    color = if (!doc.signed_url.isNullOrBlank()) FacultyColors.Blue else FacultyColors.Slate,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                        }
                    }

                    if (detail.approvals.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(16.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(FacultyColors.BorderSoft)
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = "Approval history",
                            color = FacultyColors.Navy,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        detail.approvals.forEach { app ->
                            val roleTitle = app.approver_role?.uppercase() ?: "APPROVER"
                            val actorName = app.approver_name ?: roleTitle
                            val decisionText = app.decision.replaceFirstChar { it.uppercase() }
                            Text(
                                text = "$roleTitle ($actorName): $decisionText" +
                                    (app.remarks?.takeIf { it.isNotBlank() }?.let { " · \"$it\"" } ?: ""),
                                color = FacultyColors.Slate,
                                fontSize = 13.sp,
                                lineHeight = 18.sp
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                        }
                    }
                }

                if (detail.can_faculty_act) {
                    Spacer(modifier = Modifier.height(18.dp))

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(FacultyColors.White, RoundedCornerShape(16.dp))
                            .border(1.dp, FacultyColors.Border, RoundedCornerShape(16.dp))
                            .padding(18.dp)
                    ) {
                        Text(
                            text = "Faculty decision",
                            color = FacultyColors.Navy,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Remarks are optional when approving, and mandatory when rejecting.",
                            color = FacultyColors.Slate,
                            fontSize = 12.5.sp
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(88.dp)
                                .background(FacultyColors.Panel, RoundedCornerShape(12.dp))
                                .border(1.dp, FacultyColors.Border, RoundedCornerShape(12.dp))
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            contentAlignment = Alignment.TopStart
                        ) {
                            if (remarksText.isEmpty()) {
                                Text(
                                    text = "Add remarks or rejection reason...",
                                    color = FacultyColors.Muted,
                                    fontSize = 14.sp
                                )
                            }
                            BasicTextField(
                                value = remarksText,
                                onValueChange = {
                                    remarksText = it
                                    localValidationError = null
                                },
                                modifier = Modifier.fillMaxSize(),
                                textStyle = TextStyle(color = FacultyColors.Navy, fontSize = 14.sp),
                                cursorBrush = SolidColor(FacultyColors.Blue),
                                maxLines = 4
                            )
                        }

                        val shownError = localValidationError ?: decisionError
                        if (shownError != null) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = shownError,
                                color = FacultyColors.Red,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    if (!isSubmitting) {
                                        val trimmed = remarksText.trim()
                                        if (trimmed.isEmpty()) {
                                            localValidationError = "Please provide a rejection reason."
                                        } else {
                                            localValidationError = null
                                            onRejectClick(trimmed)
                                        }
                                    }
                                },
                                enabled = !isSubmitting,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp),
                                shape = RoundedCornerShape(12.dp),
                                border = androidx.compose.foundation.BorderStroke(1.dp, FacultyColors.Red),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = FacultyColors.White,
                                    contentColor = FacultyColors.Red
                                )
                            ) {
                                Text(
                                    text = "Reject",
                                    fontSize = 14.5.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }

                            Button(
                                onClick = {
                                    if (!isSubmitting) {
                                        localValidationError = null
                                        onApproveClick(remarksText.trim().ifBlank { null })
                                    }
                                },
                                enabled = !isSubmitting,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = FacultyColors.Blue,
                                    contentColor = FacultyColors.White
                                ),
                                elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp)
                            ) {
                                if (isSubmitting) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = FacultyColors.White
                                    )
                                } else {
                                    Text(
                                        text = "Approve",
                                        fontSize = 14.5.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(28.dp))
    }
}

@Composable
private fun PendingPill(text: String, background: Color, foreground: Color) {
    Row(
        modifier = Modifier
            .height(34.dp)
            .background(background, CircleShape)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Image(
            imageVector = FacultyIcons.Clock(foreground),
            contentDescription = null,
            modifier = Modifier.size(15.dp)
        )
        Spacer(modifier = Modifier.width(7.dp))
        Text(
            text = text,
            color = foreground,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}

@Composable
private fun DetailCell(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Image(imageVector = icon, contentDescription = null, modifier = Modifier.size(14.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(text = label, color = FacultyColors.Slate, fontSize = 13.sp)
        }
        Spacer(modifier = Modifier.height(5.dp))
        Text(text = value, color = FacultyColors.Navy, fontSize = 16.sp, lineHeight = 22.sp)
    }
}

@Composable
private fun AuthorizationTimeline(detail: FacultyRequestDetailDto) {
    val steps = detail.workflow_steps.sortedBy { it.step_order }
    val stepItems = buildList {
        add("Request\nsubmitted" to "done")
        steps.forEach { step ->
            val roleLabel = when (step.approver_role.lowercase()) {
                "faculty" -> "Faculty\napproved"
                "hod" -> "HOD\napproved"
                "principal" -> "Principal\nreview"
                else -> "${step.approver_role}\nreview"
            }
            val approval = detail.approvals.firstOrNull { it.step_order == step.step_order }
            val state = when {
                approval?.decision == "approved" -> "done"
                approval?.decision == "rejected" -> "rejected"
                detail.status == "pending" && detail.current_step_order == step.step_order -> "current"
                else -> "pending"
            }
            add(roleLabel to state)
        }
        add("Digital\npass issued" to if (detail.status == "approved") "done" else "pending")
    }

    Column {
        Box(modifier = Modifier.fillMaxWidth()) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(30.dp)
            ) {
                drawLine(
                    color = Color(0xFFC9DAEE),
                    start = Offset(size.width * 0.1f, size.height / 2),
                    end = Offset(size.width * 0.9f, size.height / 2),
                    strokeWidth = 1.2.dp.toPx()
                )
            }
            Row(modifier = Modifier.fillMaxWidth()) {
                stepItems.forEachIndexed { index, (label, state) ->
                    TimelineStep(
                        index = index,
                        label = label,
                        state = state,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun TimelineStep(
    index: Int,
    label: String,
    state: String,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        when (state) {
            "done" -> Box(
                modifier = Modifier
                    .size(30.dp)
                    .background(FacultyColors.TealSoft, CircleShape)
                    .border(1.6.dp, FacultyColors.Blue, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    imageVector = FacultyIcons.Check(FacultyColors.TealDeep),
                    contentDescription = null,
                    modifier = Modifier.size(15.dp)
                )
            }
            "rejected" -> Box(
                modifier = Modifier
                    .size(30.dp)
                    .background(FacultyColors.RedSoft, CircleShape)
                    .border(1.6.dp, FacultyColors.Red, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "✕",
                    color = FacultyColors.Red,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            "current" -> Box(
                modifier = Modifier
                    .size(30.dp)
                    .background(FacultyColors.White, CircleShape)
                    .border(1.8.dp, FacultyColors.Blue, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = (index + 1).toString(),
                    color = FacultyColors.Blue,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            else -> Box(
                modifier = Modifier
                    .size(30.dp)
                    .background(FacultyColors.NeutralSoft, CircleShape)
            )
        }
        Spacer(modifier = Modifier.height(7.dp))
        Text(
            text = label,
            color = FacultyColors.Navy,
            fontSize = 11.sp,
            lineHeight = 15.sp,
            textAlign = TextAlign.Center
        )
    }
}

@Preview(showBackground = true, showSystemUi = true, device = "spec:width=412dp,height=1000dp,dpi=420")
@Composable
fun ReviewRequestPreview() {
    EduPassTheme { ReviewRequestScreen() }
}
