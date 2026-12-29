package com.edupass.app.ui.student.permission

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.edupass.app.data.remote.dto.WorkflowStepDto
import com.edupass.app.ui.components.EduPassBanner
import com.edupass.app.ui.components.EduPassBannerTone
import com.edupass.app.ui.components.EduPassTopHeader
import com.edupass.app.ui.components.formatApprovalRoleLabel
import com.edupass.app.ui.theme.EduPassBlue
import com.edupass.app.ui.theme.EduPassCardBorder
import com.edupass.app.ui.theme.EduPassDimens
import com.edupass.app.ui.theme.EduPassFieldBg
import com.edupass.app.ui.theme.EduPassInfoBg
import com.edupass.app.ui.theme.EduPassInfoBorder
import com.edupass.app.ui.theme.EduPassNavy
import com.edupass.app.ui.theme.EduPassNeutralSoft
import com.edupass.app.ui.theme.EduPassScreenBg
import com.edupass.app.ui.theme.EduPassSuccess
import com.edupass.app.ui.theme.EduPassTeal
import com.edupass.app.ui.theme.EduPassTealSoft
import com.edupass.app.ui.theme.EduPassTextSecondary
import com.edupass.app.ui.theme.EduPassTheme
import com.edupass.app.ui.theme.EduPassWhite
import java.time.LocalDate
import java.time.LocalTime

// ---------------------------------------------------------------------------
// Request Review Data Models
// ---------------------------------------------------------------------------

data class RequestReviewData(
    val studentNameWithId: String = "",
    val permissionType: String = "",
    val schedule: String = "",
    val destination: String = "",
    val reason: String = "",
    val documentName: String? = null,
    val requiresPrincipalApproval: Boolean = false,
    val studentName: String = "",
    val studentId: String = "",
    val departmentCode: String = "",
    val academicYear: String = "",
    val section: String = "",
    val startDate: LocalDate? = null,
    val endDate: LocalDate? = null,
    val startTime: LocalTime? = null,
    val endTime: LocalTime? = null,
    val contactDetails: String? = null,
    val workflowSteps: List<WorkflowStepDto> = emptyList(),
    val completedStageCount: Int = 0
)

private enum class ReviewStageState {
    COMPLETED,
    ACTIVE,
    UPCOMING
}

private data class ReviewStageItem(
    val label: String,
    val state: ReviewStageState
)

private fun buildReviewStages(
    workflowSteps: List<WorkflowStepDto>,
    requiresPrincipalApproval: Boolean,
    completedStageCount: Int
): List<ReviewStageItem> {
    val approverLabels = if (workflowSteps.isNotEmpty()) {
        workflowSteps
            .sortedBy { it.step_order }
            .map { "${formatApprovalRoleLabel(it.approver_role)}\nreview" }
    } else if (requiresPrincipalApproval) {
        listOf("Faculty\nreview", "HOD\nreview", "Principal\nreview")
    } else {
        listOf("Faculty\nreview", "HOD\nreview")
    }

    val allLabels = buildList {
        add("Request\nsubmitted")
        addAll(approverLabels)
        add("Pass\nissued")
    }

    val safeCompleted = completedStageCount.coerceIn(0, allLabels.size)
    return allLabels.mapIndexed { index, label ->
        val state = when {
            index < safeCompleted -> ReviewStageState.COMPLETED
            index == safeCompleted -> ReviewStageState.ACTIVE
            else -> ReviewStageState.UPCOMING
        }
        ReviewStageItem(label = label, state = state)
    }
}

// ---------------------------------------------------------------------------
// Main Review Screen Composable
// ---------------------------------------------------------------------------

@Composable
fun RequestReviewScreen(
    modifier: Modifier = Modifier,
    reviewData: RequestReviewData = RequestReviewData(),
    isSubmitting: Boolean = false,
    errorMessage: String? = null,
    isDocumentRetry: Boolean = false,
    onNotificationClick: () -> Unit = {},
    onBackClick: () -> Unit = {},
    onEditDetailsClick: () -> Unit = {},
    onSubmitRequestClick: () -> Unit = {}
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
                .background(EduPassScreenBg)
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(
                    start = EduPassDimens.ScreenPadding,
                    end = EduPassDimens.ScreenPadding,
                    top = 12.dp,
                    bottom = 20.dp
                ),
            horizontalAlignment = Alignment.Start
        ) {
            // 1. Tight header-to-title block matching Batches 1A-1C
            Text(
                text = "NEW PERMISSION",
                color = EduPassTextSecondary,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.8.sp
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Review your request",
                color = EduPassNavy,
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.4).sp
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Check the details below before submitting.",
                color = EduPassTextSecondary,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Normal
            )

            Spacer(modifier = Modifier.height(10.dp))

            // 2. Three-Segment Progress Indicator (step 3 of 3)
            ThreeStepProgressIndicator(completedSteps = 3)

            Spacer(modifier = Modifier.height(14.dp))

            // 3. Approval Progress Timeline Card
            CurrentStageCard(
                workflowSteps = reviewData.workflowSteps,
                requiresPrincipalApproval = reviewData.requiresPrincipalApproval,
                completedStageCount = reviewData.completedStageCount,
                isDocumentRetry = isDocumentRetry
            )

            Spacer(modifier = Modifier.height(12.dp))

            // 4. Grouped Request Summary Card
            RequestDetailsSummaryCard(data = reviewData)

            if (errorMessage != null) {
                Spacer(modifier = Modifier.height(12.dp))
                EduPassBanner(
                    message = errorMessage,
                    tone = EduPassBannerTone.ERROR
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 5. Notice text
            Text(
                text = "You will be notified once faculty reviews this request.",
                color = EduPassTextSecondary,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Normal,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(14.dp))

            // 6. Action Buttons (Primary submit prominent, secondary Edit details)
            Button(
                onClick = { if (!isSubmitting) onSubmitRequestClick() },
                enabled = !isSubmitting,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(EduPassDimens.ButtonHeight),
                shape = RoundedCornerShape(EduPassDimens.ControlCornerRadius),
                colors = ButtonDefaults.buttonColors(
                    containerColor = EduPassBlue,
                    contentColor = EduPassWhite
                ),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp)
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = EduPassWhite
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = if (isDocumentRetry) "Uploading document..." else "Submitting...",
                        color = EduPassWhite,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                } else {
                    Text(
                        text = if (isDocumentRetry) "Retry document upload" else "Submit request",
                        color = EduPassWhite,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedButton(
                onClick = onEditDetailsClick,
                enabled = !isSubmitting && !isDocumentRetry,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(EduPassDimens.ButtonHeightCompact),
                shape = RoundedCornerShape(EduPassDimens.ControlCornerRadius),
                border = BorderStroke(1.dp, EduPassCardBorder),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = EduPassWhite,
                    contentColor = EduPassBlue
                )
            ) {
                Text(
                    text = "Edit details",
                    color = if (!isSubmitting && !isDocumentRetry) EduPassBlue else EduPassTextSecondary,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------
// 3-Segment Progress Indicator
// ---------------------------------------------------------------------------

@Composable
private fun ThreeStepProgressIndicator(completedSteps: Int) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        for (step in 1..3) {
            val isCompleted = step <= completedSteps
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(5.dp)
                    .clip(RoundedCornerShape(50))
                    .background(if (isCompleted) EduPassBlue else Color(0xFFDCE4EE))
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Card: Approval Progress Timeline
// ---------------------------------------------------------------------------

@Composable
private fun CurrentStageCard(
    workflowSteps: List<WorkflowStepDto>,
    requiresPrincipalApproval: Boolean,
    completedStageCount: Int,
    isDocumentRetry: Boolean
) {
    val stages = buildReviewStages(
        workflowSteps = workflowSteps,
        requiresPrincipalApproval = requiresPrincipalApproval,
        completedStageCount = completedStageCount
    )
    val activeIndex = stages.indexOfFirst { it.state == ReviewStageState.ACTIVE }
        .takeIf { it >= 0 } ?: (stages.lastIndex).coerceAtLeast(0)
    val stageTitle = when {
        completedStageCount >= stages.size -> "Completed"
        isDocumentRetry -> "Document upload pending"
        completedStageCount > 0 -> "Request submitted"
        else -> "Ready to submit"
    }
    val nextLabel = stages.getOrNull(activeIndex)?.label?.replace("\n", " ")

    Card(
        shape = RoundedCornerShape(EduPassDimens.CardCornerRadius),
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
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "APPROVAL FLOW",
                        color = EduPassTextSecondary,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.8.sp
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = stageTitle,
                        color = EduPassNavy,
                        fontSize = 16.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!nextLabel.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(1.dp))
                        Text(
                            text = if (completedStageCount == 0) "Step 1: $nextLabel" else "Current: $nextLabel",
                            color = EduPassTextSecondary,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(EduPassTealSoft)
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "${(activeIndex + 1).coerceAtMost(stages.size)} / ${stages.size}",
                        color = EduPassTeal,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            ApprovalStageTimeline(stages = stages)
        }
    }
}

/**
 * Horizontally aligned multi-stage timeline where each stage occupies an equal-width
 * column containing its own left/right connector segments, state indicator, and label:
 * - COMPLETED: green checkmark circle
 * - ACTIVE: brand-blue ring with inner dot (not a checkmark)
 * - UPCOMING: neutral grey outline circle
 */
@Composable
private fun ApprovalStageTimeline(stages: List<ReviewStageItem>) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top
    ) {
        stages.forEachIndexed { index, stage ->
            val isFirst = index == 0
            val isLast = index == stages.lastIndex
            val leftLineCompleted = !isFirst && stages[index - 1].state == ReviewStageState.COMPLETED
            val rightLineCompleted = !isLast && stage.state == ReviewStageState.COMPLETED

            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(24.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(2.dp)
                            .background(
                                when {
                                    isFirst -> Color.Transparent
                                    leftLineCompleted -> EduPassSuccess
                                    else -> EduPassCardBorder
                                }
                            )
                    )

                    ReviewStageIndicator(state = stage.state)

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(2.dp)
                            .background(
                                when {
                                    isLast -> Color.Transparent
                                    rightLineCompleted -> EduPassSuccess
                                    else -> EduPassCardBorder
                                }
                            )
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = stage.label,
                    color = when (stage.state) {
                        ReviewStageState.COMPLETED -> EduPassNavy
                        ReviewStageState.ACTIVE -> EduPassBlue
                        ReviewStageState.UPCOMING -> EduPassTextSecondary
                    },
                    fontSize = 10.5.sp,
                    lineHeight = 13.sp,
                    fontWeight = when (stage.state) {
                        ReviewStageState.COMPLETED, ReviewStageState.ACTIVE -> FontWeight.SemiBold
                        ReviewStageState.UPCOMING -> FontWeight.Normal
                    },
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 2.dp)
                )
            }
        }
    }
}

@Composable
private fun ReviewStageIndicator(state: ReviewStageState) {
    when (state) {
        ReviewStageState.COMPLETED -> {
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(EduPassSuccess),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    imageVector = ReviewScreenIcons.CheckWhite,
                    contentDescription = "Completed",
                    modifier = Modifier.size(12.dp)
                )
            }
        }
        ReviewStageState.ACTIVE -> {
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(EduPassInfoBg)
                    .border(2.dp, EduPassBlue, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(EduPassBlue)
                )
            }
        }
        ReviewStageState.UPCOMING -> {
            Box(
                modifier = Modifier
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(EduPassWhite)
                    .border(1.5.dp, EduPassCardBorder, CircleShape)
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Card: Grouped Request Summary Details
// ---------------------------------------------------------------------------

@Composable
private fun RequestDetailsSummaryCard(data: RequestReviewData) {
    val hasStructuredStudent = data.studentName.isNotBlank() || data.studentId.isNotBlank()
    val academicLine = listOf(
        data.departmentCode.trim(),
        data.academicYear.trim(),
        data.section.trim().takeIf { it.isNotBlank() }?.let { "Section $it" }.orEmpty()
    ).filter { it.isNotBlank() }.joinToString(" \u00B7 ")

    Card(
        shape = RoundedCornerShape(EduPassDimens.CardCornerRadius),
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
            Text(
                text = "REQUEST SUMMARY",
                color = EduPassTextSecondary,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.8.sp
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Group 1: Student & Permission Type
            if (hasStructuredStudent) {
                Text(
                    text = data.studentName.ifBlank { data.studentNameWithId },
                    color = EduPassNavy,
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (data.studentId.isNotBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = data.studentId,
                        color = EduPassTextSecondary,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
                if (academicLine.isNotBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = academicLine,
                        color = EduPassTextSecondary,
                        fontSize = 12.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            } else if (data.studentNameWithId.isNotBlank()) {
                SummaryItemRow(label = "Student", value = data.studentNameWithId)
            }

            if (data.permissionType.isNotBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(EduPassInfoBg)
                        .border(1.dp, EduPassInfoBorder, RoundedCornerShape(8.dp))
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = data.permissionType,
                        color = EduPassBlue,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = EduPassNeutralSoft, thickness = 1.dp)
            Spacer(modifier = Modifier.height(12.dp))

            // Group 2: Schedule (date on its own line, time underneath)
            Text(
                text = "Schedule",
                color = EduPassNavy,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(6.dp))
            ScheduleSummaryBlock(data = data)

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = EduPassNeutralSoft, thickness = 1.dp)
            Spacer(modifier = Modifier.height(10.dp))

            // Group 3: Destination, Reason, Contact & Document
            if (data.destination.isNotBlank()) {
                SummaryItemRow(label = "Destination", value = data.destination)
            }
            if (data.reason.isNotBlank()) {
                SummaryItemRow(label = "Reason", value = data.reason)
            }
            if (!data.contactDetails.isNullOrBlank()) {
                SummaryItemRow(label = "Contact", value = data.contactDetails)
            }
            if (!data.documentName.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Document",
                    color = EduPassTextSecondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(EduPassFieldBg)
                        .border(1.dp, EduPassCardBorder, RoundedCornerShape(10.dp))
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Image(
                        imageVector = ReviewScreenIcons.DocumentSmall,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = data.documentName,
                        color = EduPassNavy,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Medium,
                        lineHeight = 16.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun ScheduleSummaryBlock(data: RequestReviewData) {
    val startDate = data.startDate
    val endDate = data.endDate
    val startTime = data.startTime
    val endTime = data.endTime

    if (startDate != null && endDate != null) {
        if (startDate == endDate) {
            // Same-day schedule: date once, time range underneath
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(EduPassFieldBg)
                    .border(1.dp, EduPassCardBorder, RoundedCornerShape(10.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Text(
                    text = PermissionDateTimeFormatter.formatDate(startDate),
                    color = EduPassNavy,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (startTime != null && endTime != null) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "${PermissionDateTimeFormatter.formatTime12h(startTime)} \u2013 ${PermissionDateTimeFormatter.formatTime12h(endTime)}",
                        color = EduPassTextSecondary,
                        fontSize = 12.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        } else {
            // Multi-day schedule: distinct start & end dates with times underneath
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(EduPassFieldBg)
                    .border(1.dp, EduPassCardBorder, RoundedCornerShape(10.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "FROM",
                        color = EduPassTextSecondary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.6.sp
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = PermissionDateTimeFormatter.formatDate(startDate),
                        color = EduPassNavy,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (startTime != null) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = PermissionDateTimeFormatter.formatTime12h(startTime),
                            color = EduPassTextSecondary,
                            fontSize = 12.sp,
                            maxLines = 1
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .padding(horizontal = 10.dp)
                        .width(1.dp)
                        .height(40.dp)
                        .background(EduPassCardBorder)
                )

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "TO",
                        color = EduPassTextSecondary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.6.sp
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = PermissionDateTimeFormatter.formatDate(endDate),
                        color = EduPassNavy,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (endTime != null) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = PermissionDateTimeFormatter.formatTime12h(endTime),
                            color = EduPassTextSecondary,
                            fontSize = 12.sp,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    } else if (data.schedule.isNotBlank()) {
        // Fallback for callers supplying only a pre-formatted string
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(EduPassFieldBg)
                .border(1.dp, EduPassCardBorder, RoundedCornerShape(10.dp))
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Text(
                text = data.schedule,
                color = EduPassNavy,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
private fun SummaryItemRow(label: String, value: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp)
    ) {
        Text(
            text = label,
            color = EduPassTextSecondary,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            color = EduPassNavy,
            fontSize = 13.5.sp,
            lineHeight = 19.sp,
            fontWeight = FontWeight.Normal
        )
    }
}

// ---------------------------------------------------------------------------
// Standalone Vector Icons
// ---------------------------------------------------------------------------

private object ReviewScreenIcons {
    val CheckWhite: ImageVector = ImageVector.Builder(
        name = "ReviewCheckWhite",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).path(
        stroke = SolidColor(EduPassWhite),
        strokeLineWidth = 2.8f
    ) {
        moveTo(5f, 12.5f)
        lineTo(10f, 17.5f)
        lineTo(19f, 7.5f)
    }.build()

    val DocumentSmall: ImageVector = ImageVector.Builder(
        name = "ReviewDocumentSmall",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).path(
        stroke = SolidColor(EduPassBlue),
        strokeLineWidth = 1.9f
    ) {
        moveTo(6f, 4f)
        lineTo(14f, 4f)
        lineTo(19f, 9f)
        lineTo(19f, 20f)
        curveTo(19f, 20.6f, 18.6f, 21f, 18f, 21f)
        lineTo(6f, 21f)
        curveTo(5.4f, 21f, 5f, 20.6f, 5f, 20f)
        lineTo(5f, 5f)
        curveTo(5f, 4.4f, 5.4f, 4f, 6f, 4f)
        close()
        moveTo(14f, 4f)
        lineTo(14f, 9f)
        lineTo(19f, 9f)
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
fun RequestReviewScreenPreview() {
    EduPassTheme {
        RequestReviewScreen(
            reviewData = RequestReviewData(
                studentName = "Chandrasekhar",
                studentId = "25L35A0511",
                departmentCode = "CSE",
                academicYear = "3rd Year",
                section = "G",
                permissionType = "Hackathon",
                startDate = LocalDate.of(2026, 12, 29),
                endDate = LocalDate.of(2026, 12, 29),
                startTime = LocalTime.of(10, 0),
                endTime = LocalTime.of(14, 0),
                destination = "Main Auditorium, Vignan Institute",
                reason = "Participating in Smart India Hackathon preliminary round.",
                documentName = "SIH_Invitation_Letter.pdf",
                workflowSteps = listOf(
                    WorkflowStepDto(1, "faculty"),
                    WorkflowStepDto(2, "hod")
                ),
                completedStageCount = 0
            )
        )
    }
}
