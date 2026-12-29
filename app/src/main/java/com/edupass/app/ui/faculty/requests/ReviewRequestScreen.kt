package com.edupass.app.ui.faculty.requests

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
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.edupass.app.data.remote.dto.FacultyDocumentDto
import com.edupass.app.data.remote.dto.FacultyRequestDetailDto
import com.edupass.app.ui.components.EduPassErrorState
import com.edupass.app.ui.components.EduPassLoadingState
import com.edupass.app.ui.components.EduPassPrimaryButton
import com.edupass.app.ui.components.EduPassSecondaryButton
import com.edupass.app.ui.components.EduPassTopHeader
import com.edupass.app.ui.faculty.FacultyColors
import com.edupass.app.ui.faculty.FacultyDimens
import com.edupass.app.ui.faculty.FacultyFormatters
import com.edupass.app.ui.faculty.FacultyIcons
import com.edupass.app.ui.theme.EduPassBlue
import com.edupass.app.ui.theme.EduPassInfoBg
import com.edupass.app.ui.theme.EduPassNeutralSoft
import com.edupass.app.ui.theme.EduPassSuccess
import com.edupass.app.ui.theme.EduPassSuccessSoft
import com.edupass.app.ui.theme.EduPassTheme
import com.edupass.app.ui.theme.EduPassWarning
import com.edupass.app.ui.theme.EduPassWarningSoft
import kotlinx.coroutines.launch

@Composable
fun ReviewRequestScreen(
    modifier: Modifier = Modifier,
    detail: FacultyRequestDetailDto? = null,
    isLoading: Boolean = false,
    errorMessage: String? = null,
    isSubmitting: Boolean = false,
    decisionError: String? = null,
    canAct: Boolean? = null,
    decisionTitle: String = "Faculty decision",
    onRetryClick: () -> Unit = {},
    onApproveClick: (String?) -> Unit = {},
    onRejectClick: (String) -> Unit = {},
    onOpenDocumentClick: (FacultyDocumentDto) -> Unit = {},
    onNotificationClick: () -> Unit = {},
    onBackClick: () -> Unit = {}
) {
    var remarksText by remember(detail?.id) { mutableStateOf("") }
    var localValidationError by remember(detail?.id) { mutableStateOf<String?>(null) }
    var isRemarksFocused by remember(detail?.id) { mutableStateOf(false) }
    val decisionCardBringIntoView = remember { BringIntoViewRequester() }
    val coroutineScope = rememberCoroutineScope()

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = FacultyColors.Background,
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
                .consumeWindowInsets(innerPadding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = FacultyDimens.ScreenPadding)
        ) {
            Spacer(modifier = Modifier.height(14.dp))

            // Clean Page Title (no redundant "FACULTY REVIEW" eyebrow or duplicate status pill)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(EduPassInfoBg),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        imageVector = FacultyIcons.Report(EduPassBlue),
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Review request",
                        color = FacultyColors.Navy,
                        fontSize = 23.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.3).sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Permission request details",
                        color = FacultyColors.Slate,
                        fontSize = 12.5.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            when {
                isLoading && detail == null -> {
                    EduPassLoadingState(verticalPadding = 48.dp)
                }
                errorMessage != null && detail == null -> {
                    EduPassErrorState(
                        message = errorMessage,
                        onRetryClick = onRetryClick
                    )
                }
                detail != null -> {
                    val isActionable = canAct ?: detail.can_faculty_act
                    val (statusLabel, statusBg, statusFg, isApprovedStatus) = resolveReviewStatus(
                        detail = detail,
                        isActionable = isActionable
                    )

                    // 1. Student Identity Card
                    StudentIdentityCard(
                        detail = detail,
                        statusLabel = statusLabel,
                        statusBg = statusBg,
                        statusFg = statusFg,
                        isApprovedStatus = isApprovedStatus
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    // 2. Permission Details Card (+ Contact, Reason, Supporting Docs, Approval History)
                    PermissionDetailsCard(
                        detail = detail,
                        onOpenDocumentClick = onOpenDocumentClick
                    )

                    // 3. Faculty Decision Card (when actionable)
                    if (isActionable) {
                        Spacer(modifier = Modifier.height(12.dp))

                        DecisionActionCard(
                            decisionTitle = decisionTitle,
                            remarksText = remarksText,
                            isFocused = isRemarksFocused,
                            shownError = localValidationError ?: decisionError,
                            isSubmitting = isSubmitting,
                            bringIntoViewRequester = decisionCardBringIntoView,
                            onRemarksChange = {
                                remarksText = it
                                localValidationError = null
                            },
                            onFocusChanged = { focused ->
                                isRemarksFocused = focused
                                if (focused) {
                                    coroutineScope.launch {
                                        decisionCardBringIntoView.bringIntoView()
                                    }
                                }
                            },
                            onRejectClick = {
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
                            onApproveClick = {
                                if (!isSubmitting) {
                                    localValidationError = null
                                    onApproveClick(remarksText.trim().ifBlank { null })
                                }
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

private data class ReviewStatusStyle(
    val label: String,
    val background: Color,
    val foreground: Color,
    val isApproved: Boolean = false
)

private fun resolveReviewStatus(
    detail: FacultyRequestDetailDto,
    isActionable: Boolean
): ReviewStatusStyle {
    return when {
        detail.can_faculty_act -> ReviewStatusStyle(
            label = "Pending",
            background = EduPassWarningSoft,
            foreground = EduPassWarning
        )
        detail.status == "pending" && detail.current_approver_role == "hod" -> ReviewStatusStyle(
            label = if (isActionable) "Pending" else "Pending HOD",
            background = if (isActionable) EduPassWarningSoft else EduPassInfoBg,
            foreground = if (isActionable) EduPassWarning else EduPassBlue
        )
        detail.status == "pending" && detail.current_approver_role == "principal" -> ReviewStatusStyle(
            label = "Pending Principal",
            background = EduPassInfoBg,
            foreground = EduPassBlue
        )
        detail.status == "approved" -> ReviewStatusStyle(
            label = "Approved",
            background = EduPassSuccessSoft,
            foreground = EduPassSuccess,
            isApproved = true
        )
        detail.status == "rejected" -> ReviewStatusStyle(
            label = "Rejected",
            background = FacultyColors.RedSoft,
            foreground = Color(0xFFB91C1C)
        )
        detail.status == "expired" -> ReviewStatusStyle(
            label = "Expired",
            background = Color(0xFFE2E8F0),
            foreground = Color(0xFF334155)
        )
        else -> ReviewStatusStyle(
            label = detail.status.replaceFirstChar { it.uppercase() },
            background = EduPassNeutralSoft,
            foreground = FacultyColors.Slate
        )
    }
}

// ---------------------------------------------------------------------------
// Student Identity Card
// ---------------------------------------------------------------------------

@Composable
private fun StudentIdentityCard(
    detail: FacultyRequestDetailDto,
    statusLabel: String,
    statusBg: Color,
    statusFg: Color,
    isApprovedStatus: Boolean
) {
    val yearLabel = detail.academic_year.trim().ifBlank {
        FacultyFormatters.yearLabelFromSemester(detail.semester)
            .takeUnless { it == "Unknown Year" }.orEmpty()
    }
    val sectionDisplay = cleanSectionDisplayName(detail.section_name)
    val academicLine = listOf(
        detail.roll_number.trim(),
        yearLabel,
        sectionDisplay
    ).filter { it.isNotBlank() }.joinToString(" \u00B7 ")
    val submittedText = detail.submitted_at?.let { FacultyFormatters.formatFullDate(it) } ?: "Recently"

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
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(EduPassInfoBg),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = FacultyFormatters.initials(detail.student_name),
                        color = EduPassBlue,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = detail.student_name,
                        color = FacultyColors.Navy,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        lineHeight = 23.sp,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(5.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Submitted on $submittedText",
                            color = FacultyColors.Slate,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        CompactStatusPill(
                            text = statusLabel,
                            background = statusBg,
                            foreground = statusFg,
                            isApproved = isApprovedStatus
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Academic info panel (no "Student ·" prefix, no "Section" word prefix)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(FacultyColors.Panel)
                    .border(1.dp, FacultyColors.BorderSoft, RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Image(
                        imageVector = FacultyIcons.IdCard(EduPassBlue),
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = academicLine.ifBlank { "Academic details unavailable" },
                        color = FacultyColors.Navy,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Image(
                        imageVector = FacultyIcons.Briefcase(EduPassBlue),
                        contentDescription = null,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = detail.permission_type_name,
                        color = EduPassBlue,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Permission Details Card
// ---------------------------------------------------------------------------

@Composable
private fun PermissionDetailsCard(
    detail: FacultyRequestDetailDto,
    onOpenDocumentClick: (FacultyDocumentDto) -> Unit
) {
    val isSameDay = FacultyFormatters.isSameLocalDate(detail.start_at, detail.end_at)
    val destinationText = detail.destination?.takeIf { it.isNotBlank() }
        ?: detail.organization_name?.takeIf { it.isNotBlank() }
        ?: "Not specified"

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
                .padding(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(EduPassInfoBg),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        imageVector = FacultyIcons.Clipboard(EduPassBlue),
                        contentDescription = null,
                        modifier = Modifier.size(15.dp)
                    )
                }
                Spacer(modifier = Modifier.width(9.dp))
                Text(
                    text = "Permission details",
                    color = FacultyColors.Navy,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Type & Destination row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                DetailCell(
                    icon = FacultyIcons.Building(FacultyColors.Slate),
                    label = "Type",
                    value = detail.permission_type_name,
                    modifier = Modifier.weight(1f)
                )
                DetailCell(
                    icon = FacultyIcons.Pin(FacultyColors.Slate),
                    label = "Destination",
                    value = destinationText,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(thickness = 1.dp, color = FacultyColors.BorderSoft)
            Spacer(modifier = Modifier.height(12.dp))

            // Schedule (24-hour time; same-day shows date once, multi-day shows distinct Start/End)
            if (isSameDay) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    DetailCell(
                        icon = FacultyIcons.Calendar(FacultyColors.Slate),
                        label = "Date",
                        value = FacultyFormatters.formatFullDate(detail.start_at),
                        modifier = Modifier.weight(1f)
                    )
                    DetailCell(
                        icon = FacultyIcons.Clock(FacultyColors.Slate),
                        label = "Time",
                        value = FacultyFormatters.formatTimeRange24h(detail.start_at, detail.end_at),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ScheduleEndpointCell(
                        label = "Start",
                        date = FacultyFormatters.formatFullDate(detail.start_at),
                        time24 = FacultyFormatters.formatTime24h(detail.start_at),
                        modifier = Modifier.weight(1f)
                    )
                    ScheduleEndpointCell(
                        label = "End",
                        date = FacultyFormatters.formatFullDate(detail.end_at),
                        time24 = FacultyFormatters.formatTime24h(detail.end_at),
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            if (!detail.contact_number.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(thickness = 1.dp, color = FacultyColors.BorderSoft)
                Spacer(modifier = Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Image(
                        imageVector = FacultyIcons.Phone(EduPassBlue),
                        contentDescription = null,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(7.dp))
                    Text(
                        text = "Contact",
                        color = FacultyColors.Slate,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = detail.contact_number,
                        color = FacultyColors.Navy,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(thickness = 1.dp, color = FacultyColors.BorderSoft)
            Spacer(modifier = Modifier.height(12.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(
                    imageVector = FacultyIcons.Message(EduPassBlue),
                    contentDescription = null,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(7.dp))
                Text(
                    text = "Reason",
                    color = FacultyColors.Navy,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = detail.reason,
                color = FacultyColors.Slate,
                fontSize = 13.5.sp,
                lineHeight = 20.sp
            )

            if (detail.documents.isNotEmpty()) {
                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(thickness = 1.dp, color = FacultyColors.BorderSoft)
                Spacer(modifier = Modifier.height(12.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Image(
                        imageVector = FacultyIcons.Document(EduPassBlue),
                        contentDescription = null,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(7.dp))
                    Text(
                        text = "Supporting documents",
                        color = FacultyColors.Navy,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    detail.documents.forEach { doc ->
                        val hasUrl = !doc.signed_url.isNullOrBlank()
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(FacultyColors.Panel)
                                .border(1.dp, FacultyColors.Border, RoundedCornerShape(12.dp))
                                .clickable(
                                    enabled = hasUrl,
                                    role = Role.Button,
                                    onClickLabel = "View ${doc.file_name}",
                                    onClick = { onOpenDocumentClick(doc) }
                                )
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(EduPassInfoBg),
                                contentAlignment = Alignment.Center
                            ) {
                                Image(
                                    imageVector = FacultyIcons.Document(EduPassBlue),
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = doc.file_name,
                                    color = FacultyColors.Navy,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                doc.uploaded_at?.takeIf { it.isNotBlank() }?.let { uploaded ->
                                    Text(
                                        text = "Uploaded ${FacultyFormatters.formatFullDate(uploaded)}",
                                        color = FacultyColors.Slate,
                                        fontSize = 11.5.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(if (hasUrl) EduPassInfoBg else EduPassNeutralSoft)
                                    .padding(horizontal = 11.dp, vertical = 5.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (hasUrl) "View" else "Unavailable",
                                    color = if (hasUrl) EduPassBlue else FacultyColors.Slate,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
            }

            if (detail.approvals.isNotEmpty()) {
                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(thickness = 1.dp, color = FacultyColors.BorderSoft)
                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "Approval history",
                    color = FacultyColors.Navy,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    detail.approvals.forEach { app ->
                        val roleTitle = app.approver_role?.uppercase() ?: "APPROVER"
                        val actorName = app.approver_name ?: roleTitle
                        val decisionText = app.decision.replaceFirstChar { it.uppercase() }
                        val decisionColor = when (app.decision.lowercase()) {
                            "approved" -> EduPassSuccess
                            "rejected" -> Color(0xFFB91C1C)
                            else -> FacultyColors.Slate
                        }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(FacultyColors.Panel)
                                .padding(horizontal = 11.dp, vertical = 8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "$roleTitle ($actorName)",
                                    color = FacultyColors.Navy,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = decisionText,
                                    color = decisionColor,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                            app.remarks?.takeIf { it.isNotBlank() }?.let { note ->
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "\"$note\"",
                                    color = FacultyColors.Slate,
                                    fontSize = 12.sp,
                                    lineHeight = 17.sp
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Faculty Decision Card
// ---------------------------------------------------------------------------

@Composable
private fun DecisionActionCard(
    decisionTitle: String,
    remarksText: String,
    isFocused: Boolean,
    shownError: String?,
    isSubmitting: Boolean,
    bringIntoViewRequester: BringIntoViewRequester,
    onRemarksChange: (String) -> Unit,
    onFocusChanged: (Boolean) -> Unit,
    onRejectClick: () -> Unit,
    onApproveClick: () -> Unit
) {
    val borderColor = when {
        shownError != null -> FacultyColors.Red
        isFocused -> EduPassBlue
        else -> FacultyColors.Border
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = FacultyColors.White),
        border = BorderStroke(1.dp, FacultyColors.Border),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier
            .fillMaxWidth()
            .bringIntoViewRequester(bringIntoViewRequester)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Text(
                text = decisionTitle,
                color = FacultyColors.Navy,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Remarks are optional when approving, and mandatory when rejecting.",
                color = FacultyColors.Slate,
                fontSize = 12.5.sp,
                lineHeight = 18.sp
            )
            Spacer(modifier = Modifier.height(12.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 92.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(FacultyColors.Panel)
                    .border(
                        width = if (isFocused || shownError != null) 1.5.dp else 1.dp,
                        color = borderColor,
                        shape = RoundedCornerShape(12.dp)
                    )
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                contentAlignment = Alignment.TopStart
            ) {
                if (remarksText.isEmpty()) {
                    Text(
                        text = "Add remarks or rejection reason...",
                        color = FacultyColors.Muted,
                        fontSize = 13.5.sp
                    )
                }
                BasicTextField(
                    value = remarksText,
                    onValueChange = onRemarksChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 68.dp)
                        .onFocusChanged { onFocusChanged(it.isFocused) },
                    textStyle = TextStyle(
                        color = FacultyColors.Navy,
                        fontSize = 13.5.sp,
                        lineHeight = 20.sp
                    ),
                    cursorBrush = SolidColor(EduPassBlue),
                    maxLines = 4
                )
            }

            if (shownError != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(FacultyColors.RedSoft)
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                ) {
                    Image(
                        imageVector = FacultyIcons.Alert(Color(0xFFB91C1C)),
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = shownError,
                        color = Color(0xFFB91C1C),
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                EduPassSecondaryButton(
                    text = "Reject",
                    onClick = onRejectClick,
                    enabled = !isSubmitting,
                    height = 48.dp,
                    borderColor = FacultyColors.Red,
                    contentColor = Color(0xFFB91C1C),
                    modifier = Modifier.weight(1f)
                )

                EduPassPrimaryButton(
                    text = "Approve",
                    onClick = onApproveClick,
                    enabled = !isSubmitting,
                    isLoading = isSubmitting,
                    height = 48.dp,
                    containerColor = EduPassBlue,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Local Building Blocks
// ---------------------------------------------------------------------------

@Composable
private fun CompactStatusPill(
    text: String,
    background: Color,
    foreground: Color,
    isApproved: Boolean = false
) {
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(background)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Image(
            imageVector = if (isApproved) {
                FacultyIcons.CheckCircle(foreground)
            } else {
                FacultyIcons.Clock(foreground)
            },
            contentDescription = null,
            modifier = Modifier.size(13.dp)
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = text,
            color = foreground,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
private fun DetailCell(
    icon: ImageVector,
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    singleLine: Boolean = false
) {
    Column(modifier = modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Image(imageVector = icon, contentDescription = null, modifier = Modifier.size(13.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                color = FacultyColors.Slate,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = value,
            color = FacultyColors.Navy,
            fontSize = 14.5.sp,
            fontWeight = FontWeight.SemiBold,
            lineHeight = 20.sp,
            maxLines = if (singleLine) 1 else 4,
            softWrap = !singleLine,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ScheduleEndpointCell(
    label: String,
    date: String,
    time24: String,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Image(
                imageVector = FacultyIcons.Calendar(FacultyColors.Slate),
                contentDescription = null,
                modifier = Modifier.size(13.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                color = FacultyColors.Slate,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = date,
            color = FacultyColors.Navy,
            fontSize = 14.5.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
        if (time24.isNotBlank()) {
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = time24,
                color = FacultyColors.Slate,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Preview(showBackground = true, showSystemUi = true, device = "spec:width=412dp,height=1000dp,dpi=420")
@Composable
fun ReviewRequestPreview() {
    EduPassTheme { ReviewRequestScreen() }
}
