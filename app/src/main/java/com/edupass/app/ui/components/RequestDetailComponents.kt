package com.edupass.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.edupass.app.data.remote.dto.WorkflowStepDto
import com.edupass.app.ui.theme.EduPassBlue
import com.edupass.app.ui.theme.EduPassCardBorder
import com.edupass.app.ui.theme.EduPassDimens
import com.edupass.app.ui.theme.EduPassError
import com.edupass.app.ui.theme.EduPassErrorSoft
import com.edupass.app.ui.theme.EduPassInfoBg
import com.edupass.app.ui.theme.EduPassInfoBorder
import com.edupass.app.ui.theme.EduPassNavy
import com.edupass.app.ui.theme.EduPassNeutralSoft
import com.edupass.app.ui.theme.EduPassSuccess
import com.edupass.app.ui.theme.EduPassTextMuted
import com.edupass.app.ui.theme.EduPassTextSecondary
import com.edupass.app.ui.theme.EduPassWarning
import com.edupass.app.ui.theme.EduPassWhite

// ---------------------------------------------------------------------------
// Shared Approval Timeline Models & Builder (Batch 2B)
// ---------------------------------------------------------------------------

/**
 * Stage state used across dynamic permission approval timelines.
 */
enum class ApprovalStepState {
    APPROVED,
    REJECTED,
    AWAITING_CURRENT,
    UPCOMING,
    NOT_REACHED
}

/**
 * Role-agnostic input entry representing a recorded decision at one workflow step.
 */
data class ApprovalDecisionEntry(
    val stepOrder: Int,
    val decision: String,
    val approverName: String? = null,
    val approverRole: String? = null,
    val remarks: String? = null,
    val decidedAtText: String? = null
)

/**
 * Display model for a single row in [ApprovalTimeline].
 */
data class ApprovalTimelineItem(
    val stepOrder: Int,
    val title: String,
    val roleLabel: String,
    val approverName: String? = null,
    val state: ApprovalStepState,
    val decisionLabel: String,
    val remarks: String? = null,
    val decidedAtText: String? = null
)

/**
 * Display model for a supporting document row in [RequestDocumentsCard].
 */
data class RequestDocumentItem(
    val id: String,
    val fileName: String,
    val uploadedAtText: String? = null,
    val signedUrl: String? = null
)

/**
 * Formats a backend approver role identifier for display.
 */
fun formatApprovalRoleLabel(role: String?): String = when (role?.trim()?.lowercase()) {
    "faculty", "class_coordinator", "coordinator" -> "Faculty"
    "hod" -> "HOD"
    "principal" -> "Principal"
    "admin" -> "Admin"
    null, "" -> "Approver"
    else -> role.replace("_", " ").replaceFirstChar { it.uppercase() }
}

/**
 * Builds dynamic approval-stage timeline rows from configured [workflowSteps] and
 * recorded [approvals]. Never assumes a fixed approver chain (e.g. Principal is
 * included only when present in workflow steps or recorded approvals) and never
 * invents timestamps for unreached or pending steps.
 */
fun buildApprovalTimelineItems(
    workflowSteps: List<WorkflowStepDto>,
    approvals: List<ApprovalDecisionEntry>,
    requestStatus: String,
    currentStepOrder: Int,
    displayStepOffset: Int = 1
): List<ApprovalTimelineItem> {
    val normalizedStatus = requestStatus.trim().lowercase()
    val sortedSteps = workflowSteps.sortedBy { it.step_order }
    val approvalsByStep = approvals.associateBy { it.stepOrder }
    val allStepOrders = (sortedSteps.map { it.step_order } + approvalsByStep.keys)
        .distinct()
        .sorted()
    val workflowRoleByStep = sortedSteps.associate { it.step_order to it.approver_role }

    return allStepOrders.mapIndexed { idx, stepOrder ->
        val displayOrder = idx + 1 + displayStepOffset
        val approval = approvalsByStep[stepOrder]
        val workflowRole = workflowRoleByStep[stepOrder]
        if (approval != null) {
            val isApproved = approval.decision.equals("approved", ignoreCase = true)
            val isRejected = approval.decision.equals("rejected", ignoreCase = true)
            val roleLabel = formatApprovalRoleLabel(approval.approverRole ?: workflowRole)
            val approverName = approval.approverName?.takeIf { it.isNotBlank() }
            ApprovalTimelineItem(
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
                decidedAtText = approval.decidedAtText?.takeIf { it.isNotBlank() }
            )
        } else {
            val roleLabel = formatApprovalRoleLabel(workflowRole)
            val state = when {
                normalizedStatus == "pending" && stepOrder == currentStepOrder ->
                    ApprovalStepState.AWAITING_CURRENT
                normalizedStatus == "pending" ->
                    ApprovalStepState.UPCOMING
                else ->
                    ApprovalStepState.NOT_REACHED
            }
            ApprovalTimelineItem(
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
                },
                remarks = null,
                decidedAtText = null
            )
        }
    }
}

private fun approvalStepAccentColor(state: ApprovalStepState): Color = when (state) {
    ApprovalStepState.APPROVED -> EduPassSuccess
    ApprovalStepState.REJECTED -> EduPassError
    ApprovalStepState.AWAITING_CURRENT -> EduPassWarning
    ApprovalStepState.UPCOMING -> EduPassTextSecondary
    ApprovalStepState.NOT_REACHED -> Color(0xFF94A3B8)
}

private fun approvalStepIndicatorText(state: ApprovalStepState, stepOrder: Int): String = when (state) {
    ApprovalStepState.APPROVED -> "✓"
    ApprovalStepState.REJECTED -> "✕"
    else -> stepOrder.toString()
}

// ---------------------------------------------------------------------------
// Shared Read-Only Request Detail Components (Batch 2B)
// ---------------------------------------------------------------------------

/**
 * Reusable vertical approval timeline card driven by [items].
 */
@Composable
fun ApprovalTimeline(
    items: List<ApprovalTimelineItem>,
    modifier: Modifier = Modifier,
    title: String = "Approval Timeline"
) {
    EduPassCard(
        modifier = modifier,
        shape = RoundedCornerShape(EduPassDimens.CardCornerRadius),
        contentPadding = PaddingValues(EduPassDimens.CardPadding)
    ) {
        EduPassSectionHeading(title = title)
        Spacer(modifier = Modifier.height(EduPassDimens.ComponentSpacing))

        items.forEachIndexed { index, item ->
            ApprovalTimelineRow(
                item = item,
                isLast = index == items.lastIndex
            )
        }
    }
}

@Composable
private fun ApprovalTimelineRow(
    item: ApprovalTimelineItem,
    isLast: Boolean
) {
    val accent = approvalStepAccentColor(item.state)
    val isFilled = item.state == ApprovalStepState.APPROVED ||
        item.state == ApprovalStepState.REJECTED
    val isActive = item.state == ApprovalStepState.AWAITING_CURRENT

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min),
        verticalAlignment = Alignment.Top
    ) {
        Column(
            modifier = Modifier.fillMaxHeight(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(
                        when {
                            isFilled -> accent
                            isActive -> Color(0xFFFEF3C7)
                            else -> EduPassWhite
                        }
                    )
                    .then(
                        if (!isFilled) {
                            Modifier.border(
                                width = if (isActive) 2.dp else 1.5.dp,
                                color = accent,
                                shape = CircleShape
                            )
                        } else {
                            Modifier
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = approvalStepIndicatorText(item.state, item.stepOrder),
                    color = if (isFilled) EduPassWhite else accent,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            if (!isLast) {
                Box(
                    modifier = Modifier
                        .width(2.dp)
                        .weight(1f)
                        .padding(vertical = 3.dp)
                        .background(
                            if (item.state == ApprovalStepState.APPROVED) EduPassSuccess.copy(alpha = 0.45f)
                            else EduPassCardBorder
                        )
                )
            }
        }

        Spacer(modifier = Modifier.width(EduPassDimens.ComponentSpacing))

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(bottom = if (isLast) 0.dp else 14.dp)
        ) {
            Text(
                text = item.title,
                color = if (item.state == ApprovalStepState.NOT_REACHED) EduPassTextSecondary else EduPassNavy,
                fontSize = 14.sp,
                fontWeight = if (isActive || isFilled) FontWeight.SemiBold else FontWeight.Medium
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = listOfNotNull(item.decisionLabel, item.decidedAtText).joinToString(" · "),
                color = if (item.state == ApprovalStepState.NOT_REACHED) EduPassTextMuted else accent,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )
            if (!item.remarks.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(EduPassDimens.TightSpacing))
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

/**
 * Shared read-only permission request details card with consistent field ordering.
 * Optional blank or null fields are omitted automatically without empty placeholders.
 */
@Composable
fun RequestDetailInfoCard(
    permissionTypeName: String,
    modifier: Modifier = Modifier,
    categoryLabel: String? = null,
    dateText: String? = null,
    timeText: String? = null,
    destination: String? = null,
    organizationName: String? = null,
    contactNumber: String? = null,
    reason: String? = null,
    submittedLabel: String = "Submitted On",
    submittedAtText: String? = null
) {
    val cleanDestination = destination?.trim()?.takeIf { it.isNotEmpty() }
    val cleanOrganization = organizationName?.trim()?.takeIf { it.isNotEmpty() }
        ?.takeUnless { cleanDestination != null && it.equals(cleanDestination, ignoreCase = true) }

    val fields = buildList {
        dateText?.takeIf { it.isNotBlank() }?.let { add("Date" to it) }
        timeText?.takeIf { it.isNotBlank() }?.let { add("Time" to it) }
        cleanDestination?.let { add("Destination" to it) }
        cleanOrganization?.let { add("Organization" to it) }
        contactNumber?.trim()?.takeIf { it.isNotEmpty() }?.let { add("Contact Number" to it) }
        if (reason != null) {
            add("Reason" to reason.trim().ifEmpty { "No reason provided" })
        }
        submittedAtText?.takeIf { it.isNotBlank() }?.let { add(submittedLabel to it) }
    }

    EduPassCard(
        modifier = modifier,
        shape = RoundedCornerShape(EduPassDimens.CardCornerRadius),
        contentPadding = PaddingValues(EduPassDimens.CardPadding)
    ) {
        Text(
            text = "PURPOSE / TYPE",
            color = EduPassTextSecondary,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.8.sp
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = permissionTypeName,
            color = EduPassNavy,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )

        if (fields.isNotEmpty()) {
            Spacer(modifier = Modifier.height(12.dp))
            EduPassDivider()

            fields.forEachIndexed { index, (label, value) ->
                RequestDetailFieldRow(label = label, value = value)
                if (index < fields.lastIndex) {
                    EduPassDivider(color = EduPassNeutralSoft)
                }
            }
        }
    }
}

@Composable
private fun RequestDetailFieldRow(label: String, value: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 9.dp)
    ) {
        Text(
            text = label,
            color = EduPassTextSecondary,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Medium
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            color = EduPassNavy,
            fontSize = 14.sp,
            lineHeight = 19.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

/**
 * Shared read-only supporting documents card. Shows a View action only when
 * [onDocumentClick] is provided and the document has a non-blank signed URL.
 */
@Composable
fun RequestDocumentsCard(
    documents: List<RequestDocumentItem>,
    modifier: Modifier = Modifier,
    title: String = "Supporting Documents",
    onDocumentClick: ((RequestDocumentItem) -> Unit)? = null
) {
    EduPassCard(
        modifier = modifier,
        shape = RoundedCornerShape(EduPassDimens.CardCornerRadius),
        contentPadding = PaddingValues(EduPassDimens.CardPadding)
    ) {
        EduPassSectionHeading(title = title)
        Spacer(modifier = Modifier.height(10.dp))

        documents.forEachIndexed { index, doc ->
            val canView = onDocumentClick != null && !doc.signedUrl.isNullOrBlank()
            val isPdf = doc.fileName.endsWith(".pdf", ignoreCase = true)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = if (canView) EduPassDimens.MinTouchTarget else 0.dp)
                    .clip(RoundedCornerShape(EduPassDimens.ControlCornerRadius))
                    .background(EduPassInfoBg)
                    .border(1.dp, EduPassInfoBorder, RoundedCornerShape(EduPassDimens.ControlCornerRadius))
                    .then(
                        if (canView) Modifier.clickable { onDocumentClick?.invoke(doc) }
                        else Modifier
                    )
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isPdf) EduPassErrorSoft else EduPassWhite)
                ) {
                    Text(
                        text = if (isPdf) "PDF" else "DOC",
                        color = if (isPdf) EduPassError else EduPassBlue,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = doc.fileName,
                        color = EduPassNavy,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        lineHeight = 17.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!doc.uploadedAtText.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Uploaded ${doc.uploadedAtText}",
                            color = EduPassTextSecondary,
                            fontSize = 11.5.sp
                        )
                    }
                }
                if (onDocumentClick != null) {
                    Spacer(modifier = Modifier.width(EduPassDimens.CompactSpacing))
                    Text(
                        text = if (canView) "View" else "Unavailable",
                        color = if (canView) EduPassBlue else EduPassTextSecondary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            if (index < documents.lastIndex) {
                Spacer(modifier = Modifier.height(EduPassDimens.CompactSpacing))
            }
        }
    }
}
