package com.edupass.app.ui.student.permission

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.edupass.app.data.remote.dto.ActivePassDto
import com.edupass.app.data.remote.dto.ApproverInfoDto
import com.edupass.app.data.remote.dto.PermissionApprovalDto
import com.edupass.app.data.remote.dto.PermissionDocumentDto
import com.edupass.app.data.remote.dto.PermissionRequestDto
import com.edupass.app.data.remote.dto.PermissionTypeSummaryDto
import com.edupass.app.data.remote.dto.WorkflowStepDto
import com.edupass.app.ui.components.EduPassTopHeader
import com.edupass.app.ui.student.permission.PermissionDateTimeFormatter.formatIsoDate
import com.edupass.app.ui.student.permission.PermissionDateTimeFormatter.formatIsoRangeCompact
import com.edupass.app.ui.student.permission.PermissionDateTimeFormatter.formatIsoTimeRange12h
import com.edupass.app.ui.theme.EduPassBlue
import com.edupass.app.ui.theme.EduPassCardBorder
import com.edupass.app.ui.theme.EduPassInfoBg
import com.edupass.app.ui.theme.EduPassInfoBorder
import com.edupass.app.ui.theme.EduPassNavy
import com.edupass.app.ui.theme.EduPassScreenBg
import com.edupass.app.ui.theme.EduPassTextMuted
import com.edupass.app.ui.theme.EduPassTextSecondary
import com.edupass.app.ui.theme.EduPassTheme
import com.edupass.app.ui.theme.EduPassWhite

// ---------------------------------------------------------------------------
// UI Models & Pure Mapping
// ---------------------------------------------------------------------------

enum class ApprovalStepState {
    APPROVED,
    REJECTED,
    AWAITING_CURRENT,
    UPCOMING,
    NOT_REACHED
}

data class ApprovalHistoryItemUiModel(
    val stepOrder: Int,
    val title: String? = null,
    val roleLabel: String,
    val approverName: String? = null,
    val state: ApprovalStepState,
    val decisionLabel: String,
    val remarks: String? = null,
    val decidedAtText: String? = null
)

data class DocumentUiModel(
    val id: String,
    val fileName: String,
    val uploadedAtText: String? = null
)

data class RequestPassDetailUiModel(
    val requestId: String,
    val passCode: String,
    val validRangeText: String,
    val exitScannedAtText: String? = null,
    val entryScannedAtText: String? = null,
    val scanStatusLabel: String
)

data class StudentRequestDetailUiModel(
    val requestId: String = "",
    val displayId: String = "",
    val permissionTypeName: String = "Permission",
    val categoryLabel: String? = null,
    val reason: String = "",
    val destination: String? = null,
    val organizationName: String? = null,
    val contactNumber: String? = null,
    val scheduleDateText: String = "",
    val scheduleTimeText: String = "",
    val status: String = "pending",
    val statusLabel: String = "Pending",
    val statusBannerTitle: String = "",
    val statusBannerSubtitle: String = "",
    val submittedLabel: String = "Submitted On",
    val submittedAtText: String? = null,
    val rejectionReason: String? = null,
    val rejectedByText: String? = null,
    val rejectedAtText: String? = null,
    val approvalHistory: List<ApprovalHistoryItemUiModel> = emptyList(),
    val documents: List<DocumentUiModel> = emptyList(),
    val passDetails: RequestPassDetailUiModel? = null,
    val canViewDigitalPass: Boolean = false
)

private fun formatRoleLabel(role: String?): String = when (role?.trim()?.lowercase()) {
    "faculty", "class_coordinator", "coordinator" -> "Faculty"
    "hod" -> "HOD"
    "principal" -> "Principal"
    "admin" -> "Admin"
    null, "" -> "Approver"
    else -> role.replace("_", " ").replaceFirstChar { it.uppercase() }
}

private fun formatIsoDateTimeOrRaw(iso: String?): String? {
    if (iso.isNullOrBlank()) return null
    val parsed = PermissionDateTimeFormatter.parseLocalDateTime(iso) ?: return iso
    val date = parsed.toLocalDate()
    val time = parsed.toLocalTime()
    return "${PermissionDateTimeFormatter.formatDate(date)} · ${PermissionDateTimeFormatter.formatTime12h(time)}"
}

private fun formatRequestDatePart(startIso: String, endIso: String): String {
    val start = PermissionDateTimeFormatter.parseLocalDateTime(startIso) ?: return formatIsoDate(startIso)
    val end = PermissionDateTimeFormatter.parseLocalDateTime(endIso) ?: return formatIsoDate(startIso)
    return if (start.toLocalDate() == end.toLocalDate()) {
        PermissionDateTimeFormatter.formatDate(start.toLocalDate())
    } else {
        "${PermissionDateTimeFormatter.formatDate(start.toLocalDate())} – ${PermissionDateTimeFormatter.formatDate(end.toLocalDate())}"
    }
}

private fun normalizeStatus(status: String?): String = when (status?.trim()?.lowercase()) {
    "approved", "completed" -> "approved"
    "rejected" -> "rejected"
    "cancelled" -> "cancelled"
    "expired" -> "expired"
    else -> "pending"
}

private fun statusDisplayLabel(status: String): String = when (status) {
    "approved" -> "Approved"
    "rejected" -> "Rejected"
    "cancelled" -> "Cancelled"
    "expired" -> "Expired"
    else -> "Pending"
}

fun buildStudentRequestDetailUiModel(
    detail: PermissionRequestDto,
    activePass: ActivePassDto? = null
): StudentRequestDetailUiModel {
    val normalizedStatus = normalizeStatus(detail.status)
    val approvalsByStep = (detail.approvals ?: emptyList()).associateBy { it.step_order }
    val workflowSteps = (detail.workflow_steps ?: emptyList()).sortedBy { it.step_order }
    val allStepOrders = (workflowSteps.map { it.step_order } + approvalsByStep.keys)
        .distinct()
        .sorted()

    val workflowRoleByStep = workflowSteps.associate { it.step_order to it.approver_role }

    val approvalSteps = allStepOrders.mapIndexed { idx, stepOrder ->
        val displayOrder = idx + 2
        val approval = approvalsByStep[stepOrder]
        val workflowRole = workflowRoleByStep[stepOrder]
        if (approval != null) {
            val isApproved = approval.decision.equals("approved", ignoreCase = true)
            val isRejected = approval.decision.equals("rejected", ignoreCase = true)
            val roleLabel = formatRoleLabel(approval.approver?.role ?: workflowRole)
            val approverName = approval.approver?.full_name?.takeIf { it.isNotBlank() }
            ApprovalHistoryItemUiModel(
                stepOrder = displayOrder,
                title = if (approverName != null) "$approverName · $roleLabel" else roleLabel,
                roleLabel = roleLabel,
                approverName = approverName,
                state = when {
                    isApproved -> ApprovalStepState.APPROVED
                    isRejected -> ApprovalStepState.REJECTED
                    else -> ApprovalStepState.UPCOMING
                },
                decisionLabel = when {
                    isApproved -> "Approved"
                    isRejected -> "Rejected"
                    else -> approval.decision.replaceFirstChar { it.uppercase() }
                },
                remarks = approval.remarks?.takeIf { it.isNotBlank() },
                decidedAtText = formatIsoDateTimeOrRaw(approval.decided_at)
            )
        } else {
            val roleLabel = formatRoleLabel(workflowRole)
            val state = when {
                normalizedStatus == "pending" && stepOrder == detail.current_step_order ->
                    ApprovalStepState.AWAITING_CURRENT
                normalizedStatus == "pending" ->
                    ApprovalStepState.UPCOMING
                else ->
                    ApprovalStepState.NOT_REACHED
            }
            ApprovalHistoryItemUiModel(
                stepOrder = displayOrder,
                title = roleLabel,
                roleLabel = roleLabel,
                approverName = null,
                state = state,
                decisionLabel = when (state) {
                    ApprovalStepState.AWAITING_CURRENT -> "Awaiting decision"
                    ApprovalStepState.UPCOMING -> "Upcoming"
                    ApprovalStepState.NOT_REACHED -> "Not reached"
                    else -> "Pending"
                }
            )
        }
    }

    val rejectedApproval = (detail.approvals ?: emptyList())
        .sortedByDescending { it.step_order }
        .firstOrNull { it.decision.equals("rejected", ignoreCase = true) }

    val rejectionReason = if (normalizedStatus == "rejected") {
        rejectedApproval?.remarks?.trim()?.takeIf { it.isNotEmpty() }
    } else {
        null
    }

    val rejectedByText = if (normalizedStatus == "rejected" && rejectedApproval != null) {
        val name = rejectedApproval.approver?.full_name?.takeIf { it.isNotBlank() }
        val role = formatRoleLabel(rejectedApproval.approver?.role)
        if (name != null) "$name ($role)" else role
    } else {
        null
    }

    val rejectedAtText = if (normalizedStatus == "rejected") {
        formatIsoDateTimeOrRaw(rejectedApproval?.decided_at)
    } else {
        null
    }

    val currentAwaitingRole = if (normalizedStatus == "pending") {
        workflowRoleByStep[detail.current_step_order]?.let(::formatRoleLabel)
    } else {
        null
    }

    val matchingPass = activePass?.takeIf {
        normalizedStatus == "approved" && it.request_id == detail.id
    }

    val passDetails = matchingPass?.let { pass ->
        val exitText = formatIsoDateTimeOrRaw(pass.exit_scanned_at)
        val entryText = formatIsoDateTimeOrRaw(pass.entry_scanned_at)
        val scanStatus = when {
            exitText != null && entryText != null -> "Exited & returned"
            exitText != null -> "Currently outside"
            else -> "Not scanned yet"
        }
        RequestPassDetailUiModel(
            requestId = pass.request_id,
            passCode = pass.pass_code,
            validRangeText = formatIsoRangeCompact(pass.valid_from, pass.valid_until),
            exitScannedAtText = exitText,
            entryScannedAtText = entryText,
            scanStatusLabel = scanStatus
        )
    }

    val (bannerTitle, bannerSubtitle) = when (normalizedStatus) {
        "approved" -> "Request Approved" to if (passDetails != null) {
            "Your digital pass is active and ready for campus verification."
        } else {
            "This request was approved by all required approvers."
        }
        "rejected" -> "Request Rejected" to (
            rejectionReason ?: "This request was declined. Contact your coordinator if you need clarification."
            )
        "expired" -> "Request Expired" to
            "The validity window for this request has passed and it is no longer active."
        "cancelled" -> "Request Cancelled" to
            "This permission request has been cancelled."
        else -> "Awaiting Approval" to if (currentAwaitingRole != null) {
            "Currently awaiting review by $currentAwaitingRole."
        } else {
            "Your request is in the approval queue."
        }
    }

    val submittedIso = detail.submitted_at?.takeIf { it.isNotBlank() }
    val createdIso = detail.created_at?.takeIf { it.isNotBlank() }
    val submittedAtFormatted = formatIsoDateTimeOrRaw(submittedIso ?: createdIso)

    val allStagesApproved = normalizedStatus == "approved" &&
        approvalSteps.all { it.state == ApprovalStepState.APPROVED }
    val canViewDigitalPass = allStagesApproved && passDetails != null

    val studentSubmittedStage = ApprovalHistoryItemUiModel(
        stepOrder = 1,
        title = "Student Submitted",
        roleLabel = "Student",
        state = ApprovalStepState.APPROVED,
        decisionLabel = "Request sent",
        decidedAtText = submittedAtFormatted
    )

    val digitalPassStage = ApprovalHistoryItemUiModel(
        stepOrder = approvalSteps.size + 2,
        title = "Digital Pass Issued",
        roleLabel = "Digital Pass",
        state = when {
            allStagesApproved && passDetails != null -> ApprovalStepState.APPROVED
            normalizedStatus == "approved" -> ApprovalStepState.UPCOMING
            normalizedStatus == "pending" -> ApprovalStepState.UPCOMING
            else -> ApprovalStepState.NOT_REACHED
        },
        decisionLabel = when {
            allStagesApproved && passDetails != null -> "Issued · ${passDetails.passCode}"
            normalizedStatus == "approved" -> "Pass unavailable or expired"
            normalizedStatus == "pending" -> "Pending approval"
            else -> "Not issued"
        }
    )

    val approvalTimeline = listOf(studentSubmittedStage) + approvalSteps + listOf(digitalPassStage)

    val cleanDestination = detail.destination?.trim()?.takeIf { it.isNotEmpty() }
    val cleanOrganization = detail.organization_name?.trim()?.takeIf { it.isNotEmpty() }
    val resolvedDestination = cleanDestination ?: cleanOrganization
    val resolvedOrganization = cleanOrganization?.takeUnless {
        resolvedDestination != null && it.equals(resolvedDestination, ignoreCase = true)
    }

    return StudentRequestDetailUiModel(
        requestId = detail.id,
        displayId = if (detail.id.isNotBlank()) "#${detail.id.takeLast(8).uppercase()}" else "",
        permissionTypeName = detail.permission_types?.name?.takeIf { it.isNotBlank() } ?: "Permission",
        categoryLabel = detail.permission_types?.code?.replace("_", " ")?.uppercase(),
        reason = detail.reason,
        destination = resolvedDestination,
        organizationName = resolvedOrganization,
        contactNumber = detail.contact_number?.trim()?.takeIf { it.isNotEmpty() },
        scheduleDateText = if (detail.start_at.isNotBlank()) {
            formatRequestDatePart(detail.start_at, detail.end_at.ifBlank { detail.start_at })
        } else {
            ""
        },
        scheduleTimeText = if (detail.start_at.isNotBlank() && detail.end_at.isNotBlank()) {
            formatIsoTimeRange12h(detail.start_at, detail.end_at)
        } else {
            ""
        },
        status = normalizedStatus,
        statusLabel = statusDisplayLabel(normalizedStatus),
        statusBannerTitle = bannerTitle,
        statusBannerSubtitle = bannerSubtitle,
        submittedLabel = if (submittedIso != null) "Submitted On" else "Created On",
        submittedAtText = submittedAtFormatted,
        rejectionReason = rejectionReason,
        rejectedByText = rejectedByText,
        rejectedAtText = rejectedAtText,
        approvalHistory = approvalTimeline,
        documents = (detail.permission_documents ?: emptyList()).map { doc ->
            DocumentUiModel(
                id = doc.id,
                fileName = doc.file_name,
                uploadedAtText = formatIsoDateTimeOrRaw(doc.uploaded_at)
            )
        },
        passDetails = passDetails,
        canViewDigitalPass = canViewDigitalPass
    )
}

// ---------------------------------------------------------------------------
// Status Visual Tokens
// ---------------------------------------------------------------------------

private fun statusTextColor(status: String): Color = when (status.lowercase()) {
    "approved" -> Color(0xFF15803D)
    "rejected", "cancelled" -> Color(0xFFB91C1C)
    "expired" -> Color(0xFF475569)
    else -> Color(0xFFB45309)
}

private fun statusBadgeBg(status: String): Color = when (status.lowercase()) {
    "approved" -> Color(0xFFDCFCE7)
    "rejected", "cancelled" -> Color(0xFFFEE2E2)
    "expired" -> Color(0xFFE2E8F0)
    else -> Color(0xFFFEF3C7)
}

private fun statusBannerBg(status: String): Color = when (status.lowercase()) {
    "approved" -> Color(0xFFF0FDF4)
    "rejected", "cancelled" -> Color(0xFFFEF2F2)
    "expired" -> Color(0xFFF8FAFC)
    else -> Color(0xFFFFFBEB)
}

private fun statusBannerBorder(status: String): Color = when (status.lowercase()) {
    "approved" -> Color(0xFFBBF7D0)
    "rejected", "cancelled" -> Color(0xFFFECACA)
    "expired" -> Color(0xFFCBD5E1)
    else -> Color(0xFFFDE68A)
}

private fun stepIndicatorColor(state: ApprovalStepState): Color = when (state) {
    ApprovalStepState.APPROVED -> Color(0xFF15803D)
    ApprovalStepState.REJECTED -> Color(0xFFB91C1C)
    ApprovalStepState.AWAITING_CURRENT -> Color(0xFFB45309)
    ApprovalStepState.UPCOMING -> Color(0xFF94A3B8)
    ApprovalStepState.NOT_REACHED -> Color(0xFFCBD5E1)
}

private fun stepIndicatorText(state: ApprovalStepState, stepOrder: Int): String = when (state) {
    ApprovalStepState.APPROVED -> "✓"
    ApprovalStepState.REJECTED -> "✕"
    else -> stepOrder.toString()
}

// ---------------------------------------------------------------------------
// Main Screen Composable
// ---------------------------------------------------------------------------

@Composable
fun StudentRequestDetailScreen(
    modifier: Modifier = Modifier,
    requestId: String? = null,
    detail: PermissionRequestDto? = null,
    activePass: ActivePassDto? = null,
    isLoading: Boolean = false,
    isUnavailable: Boolean = false,
    errorMessage: String? = null,
    isLoadingPass: Boolean = false,
    passErrorMessage: String? = null,
    onRetryClick: () -> Unit = {},
    onRetryPassClick: () -> Unit = {},
    onViewDigitalPassClick: (String) -> Unit = {},
    onBackClick: () -> Unit = {},
    onNotificationClick: () -> Unit = {}
) {
    val uiModel = remember(detail, activePass) {
        detail?.let { buildStudentRequestDetailUiModel(it, activePass) }
    }
    val headerDisplayId = uiModel?.displayId?.takeIf { it.isNotBlank() }
        ?: requestId?.takeIf { it.isNotBlank() }?.let { "#${it.takeLast(8).uppercase()}" }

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
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.Start
        ) {
            Text(
                text = "PERMISSION REQUEST",
                color = EduPassTextSecondary,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.8.sp
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Request details",
                color = EduPassNavy,
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.5).sp
            )
            if (!headerDisplayId.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Reference $headerDisplayId",
                    color = EduPassTextSecondary,
                    fontSize = 13.sp
                )
            }
            Spacer(modifier = Modifier.height(18.dp))

            when {
                isLoading && uiModel == null -> {
                    LoadingStateCard()
                }
                isUnavailable && uiModel == null -> {
                    MessageStateCard(
                        title = "Request unavailable",
                        message = errorMessage
                            ?: "This permission request could not be found or you do not have access to it.",
                        primaryLabel = "Back to My Requests",
                        onPrimaryClick = onBackClick,
                        secondaryLabel = if (!requestId.isNullOrBlank()) "Try Again" else null,
                        onSecondaryClick = onRetryClick
                    )
                }
                errorMessage != null && uiModel == null -> {
                    MessageStateCard(
                        title = "Unable to load request",
                        message = errorMessage,
                        primaryLabel = "Retry",
                        onPrimaryClick = onRetryClick,
                        secondaryLabel = "Back",
                        onSecondaryClick = onBackClick
                    )
                }
                uiModel == null -> {
                    MessageStateCard(
                        title = "Request unavailable",
                        message = "No permission request data is available to display.",
                        primaryLabel = "Back to My Requests",
                        onPrimaryClick = onBackClick,
                        secondaryLabel = if (!requestId.isNullOrBlank()) "Retry" else null,
                        onSecondaryClick = onRetryClick
                    )
                }
                else -> {
                    StatusBannerCard(uiModel = uiModel)
                    Spacer(modifier = Modifier.height(14.dp))

                    RequestInfoCard(uiModel = uiModel)
                    Spacer(modifier = Modifier.height(14.dp))

                    if (uiModel.status == "approved") {
                        PassDetailsCard(
                            passDetails = uiModel.passDetails,
                            isLoadingPass = isLoadingPass,
                            passErrorMessage = passErrorMessage,
                            onRetryPassClick = onRetryPassClick
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                    }

                    if (uiModel.approvalHistory.isNotEmpty()) {
                        ApprovalTimelineCard(history = uiModel.approvalHistory)
                        Spacer(modifier = Modifier.height(14.dp))
                    }

                    if (uiModel.documents.isNotEmpty()) {
                        DocumentsCard(documents = uiModel.documents)
                        Spacer(modifier = Modifier.height(14.dp))
                    }

                    if (uiModel.canViewDigitalPass && uiModel.passDetails != null) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Button(
                            onClick = { onViewDigitalPassClick(uiModel.passDetails.requestId) },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = EduPassBlue),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                        ) {
                            Text(
                                text = "View Digital Pass",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = EduPassWhite
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))
        }
    }
}

// ---------------------------------------------------------------------------
// State Cards
// ---------------------------------------------------------------------------

@Composable
private fun LoadingStateCard() {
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
                .padding(vertical = 44.dp, horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            CircularProgressIndicator(
                modifier = Modifier.size(30.dp),
                strokeWidth = 2.5.dp,
                color = EduPassBlue
            )
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "Loading request details...",
                color = EduPassTextSecondary,
                fontSize = 14.sp
            )
        }
    }
}

@Composable
private fun MessageStateCard(
    title: String,
    message: String,
    primaryLabel: String,
    onPrimaryClick: () -> Unit,
    secondaryLabel: String? = null,
    onSecondaryClick: () -> Unit = {}
) {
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
                text = title,
                color = EduPassNavy,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = message,
                color = EduPassTextSecondary,
                fontSize = 14.sp,
                lineHeight = 20.sp,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(18.dp))
            Button(
                onClick = onPrimaryClick,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = EduPassBlue),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = primaryLabel,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = EduPassWhite
                )
            }
            if (!secondaryLabel.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onSecondaryClick,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, EduPassCardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = secondaryLabel,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = EduPassNavy
                    )
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Content Cards
// ---------------------------------------------------------------------------

@Composable
private fun StatusBannerCard(uiModel: StudentRequestDetailUiModel) {
    val accent = statusTextColor(uiModel.status)
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = statusBannerBg(uiModel.status)),
        border = BorderStroke(1.dp, statusBannerBorder(uiModel.status)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = uiModel.statusBannerTitle,
                    color = accent,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(statusBadgeBg(uiModel.status))
                        .padding(horizontal = 12.dp, vertical = 5.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = uiModel.statusLabel,
                        color = accent,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = uiModel.statusBannerSubtitle,
                color = if (uiModel.status == "rejected") Color(0xFF7F1D1D) else EduPassTextSecondary,
                fontSize = 13.5.sp,
                lineHeight = 20.sp
            )
            if (uiModel.status == "rejected" && (!uiModel.rejectedByText.isNullOrBlank() || !uiModel.rejectedAtText.isNullOrBlank())) {
                Spacer(modifier = Modifier.height(8.dp))
                val meta = listOfNotNull(
                    uiModel.rejectedByText?.let { "By $it" },
                    uiModel.rejectedAtText
                ).joinToString(" · ")
                Text(
                    text = meta,
                    color = Color(0xFF991B1B),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

@Composable
private fun RequestInfoCard(uiModel: StudentRequestDetailUiModel) {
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
            if (!uiModel.categoryLabel.isNullOrBlank()) {
                Text(
                    text = uiModel.categoryLabel,
                    color = EduPassTextSecondary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.8.sp
                )
                Spacer(modifier = Modifier.height(4.dp))
            }
            Text(
                text = uiModel.permissionTypeName,
                color = EduPassNavy,
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(color = EduPassCardBorder)
            Spacer(modifier = Modifier.height(14.dp))

            if (uiModel.scheduleDateText.isNotBlank()) {
                DetailField(
                    label = "Date",
                    value = uiModel.scheduleDateText
                )
                Spacer(modifier = Modifier.height(12.dp))
            }

            if (uiModel.scheduleTimeText.isNotBlank()) {
                DetailField(
                    label = "Time",
                    value = uiModel.scheduleTimeText
                )
                Spacer(modifier = Modifier.height(12.dp))
            }

            if (!uiModel.destination.isNullOrBlank()) {
                DetailField(
                    label = "Destination",
                    value = uiModel.destination
                )
                Spacer(modifier = Modifier.height(12.dp))
            }

            if (!uiModel.organizationName.isNullOrBlank()) {
                DetailField(
                    label = "Organization",
                    value = uiModel.organizationName
                )
                Spacer(modifier = Modifier.height(12.dp))
            }

            if (!uiModel.contactNumber.isNullOrBlank()) {
                DetailField(
                    label = "Contact Number",
                    value = uiModel.contactNumber
                )
                Spacer(modifier = Modifier.height(12.dp))
            }

            DetailField(
                label = "Reason",
                value = uiModel.reason.takeIf { it.isNotBlank() } ?: "No reason provided"
            )

            if (!uiModel.submittedAtText.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(12.dp))
                DetailField(
                    label = uiModel.submittedLabel,
                    value = uiModel.submittedAtText
                )
            }
        }
    }
}

@Composable
private fun PassDetailsCard(
    passDetails: RequestPassDetailUiModel?,
    isLoadingPass: Boolean,
    passErrorMessage: String?,
    onRetryPassClick: () -> Unit
) {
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
                text = "Digital Pass",
                color = EduPassNavy,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(12.dp))

            when {
                passDetails != null -> {
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = EduPassInfoBg),
                        border = BorderStroke(1.dp, EduPassInfoBorder),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp)
                        ) {
                            Text(
                                text = "PASS CODE",
                                color = EduPassTextSecondary,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 0.8.sp
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = passDetails.passCode,
                                color = EduPassNavy,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    DetailField(label = "Validity Window", value = passDetails.validRangeText)
                    Spacer(modifier = Modifier.height(10.dp))
                    DetailField(label = "Gate Status", value = passDetails.scanStatusLabel)

                    if (!passDetails.exitScannedAtText.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        DetailField(label = "Exit Scanned", value = passDetails.exitScannedAtText)
                    }
                    if (!passDetails.entryScannedAtText.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        DetailField(label = "Entry Scanned", value = passDetails.entryScannedAtText)
                    }
                }
                isLoadingPass -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = EduPassBlue
                        )
                        Text(
                            text = "Checking digital pass availability...",
                            color = EduPassTextSecondary,
                            fontSize = 13.5.sp
                        )
                    }
                }
                passErrorMessage != null -> {
                    Text(
                        text = passErrorMessage,
                        color = EduPassTextSecondary,
                        fontSize = 13.5.sp
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Retry loading pass",
                        color = EduPassBlue,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.clickable { onRetryPassClick() }
                    )
                }
                else -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(EduPassScreenBg)
                            .padding(14.dp)
                    ) {
                        Text(
                            text = "No active digital pass is currently available for this request. It may have expired or been revoked.",
                            color = EduPassTextSecondary,
                            fontSize = 13.5.sp,
                            lineHeight = 19.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ApprovalTimelineCard(history: List<ApprovalHistoryItemUiModel>) {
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
                text = "Approval Timeline",
                color = EduPassNavy,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(14.dp))

            history.forEachIndexed { index, item ->
                ApprovalHistoryRow(
                    item = item,
                    isLast = index == history.lastIndex
                )
            }
        }
    }
}

@Composable
private fun ApprovalHistoryRow(
    item: ApprovalHistoryItemUiModel,
    isLast: Boolean
) {
    val accent = stepIndicatorColor(item.state)
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .background(accent, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stepIndicatorText(item.state, item.stepOrder),
                    color = EduPassWhite,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            if (!isLast) {
                Box(
                    modifier = Modifier
                        .width(2.dp)
                        .height(34.dp)
                        .background(EduPassCardBorder)
                )
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(bottom = if (isLast) 0.dp else 14.dp)
        ) {
            Text(
                text = item.title ?: if (!item.approverName.isNullOrBlank()) {
                    "${item.approverName} · ${item.roleLabel}"
                } else {
                    item.roleLabel
                },
                color = if (item.state == ApprovalStepState.NOT_REACHED) EduPassTextMuted else EduPassNavy,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = listOfNotNull(item.decisionLabel, item.decidedAtText).joinToString(" · "),
                color = accent,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Medium
            )
            if (!item.remarks.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Remarks: ${item.remarks}",
                    color = EduPassTextSecondary,
                    fontSize = 12.5.sp,
                    lineHeight = 18.sp,
                    fontStyle = FontStyle.Italic
                )
            }
        }
    }
}

@Composable
private fun DocumentsCard(documents: List<DocumentUiModel>) {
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
                text = "Supporting Documents",
                color = EduPassNavy,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(12.dp))

            documents.forEachIndexed { index, doc ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(EduPassInfoBg)
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Column {
                        Text(
                            text = doc.fileName,
                            color = EduPassNavy,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (!doc.uploadedAtText.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Uploaded ${doc.uploadedAtText}",
                                color = EduPassTextSecondary,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
                if (index < documents.lastIndex) {
                    Spacer(modifier = Modifier.height(8.dp))
                }
            }
        }
    }
}

@Composable
private fun DetailField(label: String, value: String) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label,
            color = EduPassTextSecondary,
            fontSize = 12.sp,
            fontWeight = FontWeight.Normal
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = value,
            color = EduPassNavy,
            fontSize = 14.5.sp,
            lineHeight = 20.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

// ---------------------------------------------------------------------------
// Previews (Pending / Approved / Rejected / Expired)
// ---------------------------------------------------------------------------

private fun sampleRequestDto(
    status: String,
    currentStepOrder: Int = 1,
    approvals: List<PermissionApprovalDto> = emptyList()
) = PermissionRequestDto(
    id = "550e8400-e29b-41d4-a716-446655440000",
    permission_type_id = "PT-001",
    reason = "Attending technical workshop on embedded systems.",
    destination = "TechHub Campus",
    organization_name = "TechHub",
    contact_number = "9876543210",
    start_at = "2026-12-29T09:00:00+05:30",
    end_at = "2026-12-29T17:00:00+05:30",
    status = status,
    current_step_order = currentStepOrder,
    submitted_at = "2026-12-28T10:00:00+05:30",
    created_at = "2026-12-28T10:00:00+05:30",
    permission_types = PermissionTypeSummaryDto(
        code = "WORKSHOP",
        name = "Workshop",
        requires_document = true
    ),
    permission_documents = listOf(
        PermissionDocumentDto(
            id = "doc-1",
            file_name = "invitation_letter.pdf",
            uploaded_at = "2026-12-28T10:02:00+05:30"
        )
    ),
    workflow_steps = listOf(
        WorkflowStepDto(step_order = 1, approver_role = "faculty"),
        WorkflowStepDto(step_order = 2, approver_role = "hod")
    ),
    approvals = approvals
)

@Preview(showBackground = true, showSystemUi = true, device = "spec:width=390dp,height=844dp,dpi=420")
@Composable
fun StudentRequestDetailPendingPreview() {
    EduPassTheme {
        StudentRequestDetailScreen(
            requestId = "550e8400-e29b-41d4-a716-446655440000",
            detail = sampleRequestDto(
                status = "pending",
                currentStepOrder = 2,
                approvals = listOf(
                    PermissionApprovalDto(
                        step_order = 1,
                        decision = "approved",
                        remarks = "Verified invitation",
                        decided_at = "2026-12-28T11:15:00+05:30",
                        approver = ApproverInfoDto(full_name = "Dr. Meera Rao", role = "faculty")
                    )
                )
            )
        )
    }
}

@Preview(showBackground = true, showSystemUi = true, device = "spec:width=390dp,height=844dp,dpi=420")
@Composable
fun StudentRequestDetailApprovedPreview() {
    EduPassTheme {
        StudentRequestDetailScreen(
            requestId = "550e8400-e29b-41d4-a716-446655440000",
            detail = sampleRequestDto(
                status = "approved",
                currentStepOrder = 2,
                approvals = listOf(
                    PermissionApprovalDto(
                        step_order = 1,
                        decision = "approved",
                        remarks = "Looks good",
                        decided_at = "2026-12-28T11:00:00+05:30",
                        approver = ApproverInfoDto(full_name = "Dr. Meera Rao", role = "faculty")
                    ),
                    PermissionApprovalDto(
                        step_order = 2,
                        decision = "approved",
                        remarks = "Approved",
                        decided_at = "2026-12-28T14:00:00+05:30",
                        approver = ApproverInfoDto(full_name = "Dr. HOD", role = "hod")
                    )
                )
            ),
            activePass = ActivePassDto(
                request_id = "550e8400-e29b-41d4-a716-446655440000",
                permission_type = "Workshop",
                pass_code = "EDU-84F2-91C0",
                valid_from = "2026-12-29T09:00:00+05:30",
                valid_until = "2026-12-29T17:00:00+05:30"
            )
        )
    }
}

@Preview(showBackground = true, showSystemUi = true, device = "spec:width=390dp,height=844dp,dpi=420")
@Composable
fun StudentRequestDetailRejectedPreview() {
    EduPassTheme {
        StudentRequestDetailScreen(
            requestId = "550e8400-e29b-41d4-a716-446655440000",
            detail = sampleRequestDto(
                status = "rejected",
                currentStepOrder = 1,
                approvals = listOf(
                    PermissionApprovalDto(
                        step_order = 1,
                        decision = "rejected",
                        remarks = "Insufficient supporting documentation attached.",
                        decided_at = "2026-12-28T12:30:00+05:30",
                        approver = ApproverInfoDto(full_name = "Dr. Meera Rao", role = "faculty")
                    )
                )
            )
        )
    }
}

@Preview(showBackground = true, showSystemUi = true, device = "spec:width=390dp,height=844dp,dpi=420")
@Composable
fun StudentRequestDetailExpiredPreview() {
    EduPassTheme {
        StudentRequestDetailScreen(
            requestId = "550e8400-e29b-41d4-a716-446655440000",
            detail = sampleRequestDto(
                status = "expired",
                currentStepOrder = 1
            )
        )
    }
}
