package com.edupass.app.ui.principal.approvals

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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.edupass.app.R
import com.edupass.app.data.remote.dto.FacultyDocumentDto
import com.edupass.app.data.remote.dto.PrincipalRequestDetailDto
import com.edupass.app.ui.faculty.FacultyFormatters
import com.edupass.app.ui.theme.EduPassBlue
import com.edupass.app.ui.theme.EduPassCardBorder
import com.edupass.app.ui.theme.EduPassInfoBg
import com.edupass.app.ui.theme.EduPassInfoBorder
import com.edupass.app.ui.theme.EduPassNavy
import com.edupass.app.ui.theme.EduPassRed
import com.edupass.app.ui.theme.EduPassScreenBg
import com.edupass.app.ui.theme.EduPassTextMuted
import com.edupass.app.ui.theme.EduPassTextSecondary
import com.edupass.app.ui.theme.EduPassTheme
import com.edupass.app.ui.theme.EduPassWhite

// ---------------------------------------------------------------------------
// Data Model (kept for preview/compatibility)
// ---------------------------------------------------------------------------

data class PrincipalReviewRequestData(
    val studentName: String = "Arjun Kumar",
    val rollNumber: String = "22CSE1047",
    val academicDetails: String = "3rd Year · Section B",
    val statusText: String = "Awaiting HOD",
    val type: String = "Internship",
    val date: String = "18 Jun 2025",
    val time: String = "10:00 AM–02:00 PM",
    val destination: String = "Nexora Labs,\nKoramangala",
    val contactPerson: String = "Priya Menon",
    val reason: String = "I am requesting permission to attend my internship at Nexora Labs and complete the required workplace orientation during the scheduled time.",
    val documentName: String = "Nexora_Internship_Letter.pdf"
)

// ---------------------------------------------------------------------------
// Main Screen Composable
// ---------------------------------------------------------------------------

@Composable
fun PrincipalReviewRequestScreen(
    modifier: Modifier = Modifier,
    detail: PrincipalRequestDetailDto? = null,
    isLoading: Boolean = false,
    errorMessage: String? = null,
    isSubmitting: Boolean = false,
    decisionError: String? = null,
    onRetryClick: () -> Unit = {},
    onBackClick: () -> Unit = {},
    onApproveClick: (String?) -> Unit = {},
    onRejectClick: (String) -> Unit = {},
    onDocumentClick: (FacultyDocumentDto) -> Unit = {}
) {
    var remarksText by remember(detail?.id) { mutableStateOf("") }
    var localValidationError by remember(detail?.id) { mutableStateOf<String?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(EduPassScreenBg)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.Start
    ) {
        // 1. Top Header: Logo, EduPass title, Principal role
        PrincipalTopHeader()

        Spacer(modifier = Modifier.height(20.dp))

        // 2. Eyebrow: Shield Icon + "PRINCIPAL APPROVAL" + Back
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(
                    imageVector = ReviewRequestIcons.ShieldIcon,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "PRINCIPAL APPROVAL",
                    color = EduPassTextSecondary,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.8.sp
                )
            }
            Text(
                text = "← Back",
                color = EduPassBlue,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.clickable { onBackClick() }
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        // 3. Title: Document Icon + "Review request"
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .background(Color(0xFFEBF3FE), RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    imageVector = ReviewRequestIcons.DocumentIcon,
                    contentDescription = null,
                    modifier = Modifier.size(17.dp)
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = "Review request",
                color = EduPassNavy,
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.5).sp
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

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
                        color = EduPassBlue
                    )
                }
            }
            errorMessage != null && detail == null -> {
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
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(text = errorMessage, color = EduPassTextSecondary, fontSize = 14.sp)
                        Spacer(modifier = Modifier.height(10.dp))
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
            detail != null -> {
                val (statusLabel, statusBg, statusFg) = when {
                    detail.can_principal_act -> Triple("Awaiting Principal", Color(0xFFFEF3C7), Color(0xFFB45309))
                    detail.status == "approved" -> Triple("Approved", Color(0xFFDCFCE7), Color(0xFF15803D))
                    detail.status == "rejected" -> Triple("Rejected", Color(0xFFFEE2E2), Color(0xFFB91C1C))
                    else -> Triple(
                        "Awaiting ${detail.current_approver_role?.uppercase() ?: "review"}",
                        Color(0xFFEBF3FE),
                        EduPassBlue
                    )
                }

                // 4. Main Information Card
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
                        // Section A: Student Identity & status
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFFEBF3FE)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Image(
                                        imageVector = ReviewRequestIcons.PersonIcon,
                                        contentDescription = null,
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = detail.student_name,
                                    color = EduPassNavy,
                                    fontSize = 22.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(statusBg)
                                    .padding(horizontal = 12.dp, vertical = 5.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = statusLabel,
                                    color = statusFg,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        val yearLabel = FacultyFormatters.yearLabelFromSemester(detail.semester)
                        val deptDisplay = detail.department_code.ifBlank { detail.department_name }
                        Text(
                            text = "${detail.roll_number} · $deptDisplay · $yearLabel · Section ${detail.section_name}",
                            color = EduPassTextSecondary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Normal
                        )

                        Spacer(modifier = Modifier.height(20.dp))

                        // Section B: Timeline Header
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Image(
                                imageVector = ReviewRequestIcons.ClockIcon,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Approval timeline",
                                color = EduPassNavy,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        PrincipalDynamicTimeline(detail = detail)

                        Spacer(modifier = Modifier.height(20.dp))
                        HorizontalDivider(color = Color(0xFFF1F5F9), thickness = 1.dp)
                        Spacer(modifier = Modifier.height(18.dp))

                        // Section C: Permission details
                        Text(
                            text = "Permission details",
                            color = EduPassNavy,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        Row(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.weight(1f)) {
                                DetailLabelWithIcon(
                                    icon = ReviewRequestIcons.BriefcaseIcon,
                                    label = "Type"
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = detail.permission_type_name,
                                    color = EduPassNavy,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold
                                )

                                Spacer(modifier = Modifier.height(16.dp))

                                DetailLabelWithIcon(
                                    icon = ReviewRequestIcons.ClockIcon,
                                    label = "Duration"
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = FacultyFormatters.formatTimeRange12h(detail.start_at, detail.end_at),
                                    color = EduPassNavy,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }

                            Spacer(modifier = Modifier.width(16.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                DetailLabelWithIcon(
                                    icon = ReviewRequestIcons.CalendarIcon,
                                    label = "Date"
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = FacultyFormatters.formatFullDate(detail.start_at),
                                    color = EduPassNavy,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold
                                )

                                Spacer(modifier = Modifier.height(16.dp))

                                DetailLabelWithIcon(
                                    icon = ReviewRequestIcons.LocationPinIcon,
                                    label = "Organization / Destination"
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = detail.organization_name?.takeIf { it.isNotBlank() }
                                        ?: detail.destination?.takeIf { it.isNotBlank() }
                                        ?: "Not specified",
                                    color = EduPassNavy,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    lineHeight = 20.sp
                                )
                            }
                        }

                        if (!detail.contact_number.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(18.dp))
                            HorizontalDivider(color = Color(0xFFF1F5F9), thickness = 1.dp)
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = "Contact",
                                color = EduPassTextSecondary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Normal
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = detail.contact_number,
                                color = EduPassNavy,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        // Section E: Reason
                        Text(
                            text = "Reason",
                            color = EduPassNavy,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = detail.reason,
                            color = EduPassTextSecondary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Normal,
                            lineHeight = 20.sp
                        )

                        // Section F: Faculty & HOD Approval Status & Remarks
                        if (detail.approvals.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(18.dp))
                            HorizontalDivider(color = Color(0xFFF1F5F9), thickness = 1.dp)
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = "Previous approvals & remarks",
                                color = EduPassNavy,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            detail.approvals.sortedBy { it.step_order }.forEach { app ->
                                val roleTitle = app.approver_role?.uppercase() ?: "APPROVER"
                                val actorName = app.approver_name ?: roleTitle
                                val decisionText = app.decision.replaceFirstChar { it.uppercase() }
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(bottom = 8.dp)
                                        .background(Color(0xFFF8FAFC), RoundedCornerShape(10.dp))
                                        .padding(horizontal = 12.dp, vertical = 10.dp)
                                ) {
                                    Text(
                                        text = "$roleTitle · $actorName ($decisionText)",
                                        color = EduPassNavy,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    if (!app.remarks.isNullOrBlank()) {
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = "Remarks: ${app.remarks}",
                                            color = EduPassTextSecondary,
                                            fontSize = 12.5.sp
                                        )
                                    }
                                }
                            }
                        }

                        // Section G: Supporting Documents
                        if (detail.documents.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(16.dp))
                            detail.documents.forEach { doc ->
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(bottom = 8.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(EduPassInfoBg)
                                        .border(1.dp, EduPassInfoBorder, RoundedCornerShape(16.dp))
                                        .clickable(enabled = !doc.signed_url.isNullOrBlank()) {
                                            onDocumentClick(doc)
                                        }
                                        .padding(horizontal = 16.dp, vertical = 14.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(24.dp)
                                                .border(1.4.dp, EduPassBlue, CircleShape),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = "i",
                                                color = EduPassBlue,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = doc.file_name,
                                                color = EduPassNavy,
                                                fontSize = 14.5.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(
                                                text = if (!doc.signed_url.isNullOrBlank()) {
                                                    "Tap to open supporting document"
                                                } else {
                                                    "Supporting document unavailable"
                                                },
                                                color = EduPassTextSecondary,
                                                fontSize = 12.5.sp,
                                                fontWeight = FontWeight.Normal
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 5. Principal Decision Controls
                if (detail.can_principal_act) {
                    Spacer(modifier = Modifier.height(16.dp))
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
                                text = "Principal decision",
                                color = EduPassNavy,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Remarks are optional for approval and mandatory for rejection.",
                                color = EduPassTextSecondary,
                                fontSize = 12.5.sp
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(88.dp)
                                    .background(Color(0xFFF8FAFC), RoundedCornerShape(12.dp))
                                    .border(1.dp, EduPassCardBorder, RoundedCornerShape(12.dp))
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                contentAlignment = Alignment.TopStart
                            ) {
                                if (remarksText.isEmpty()) {
                                    Text(
                                        text = "Add remarks or rejection reason...",
                                        color = EduPassTextMuted,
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
                                    textStyle = TextStyle(color = EduPassNavy, fontSize = 14.sp),
                                    cursorBrush = SolidColor(EduPassBlue),
                                    maxLines = 4
                                )
                            }

                            val shownError = localValidationError ?: decisionError
                            if (shownError != null) {
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = shownError,
                                    color = EduPassRed,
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
                                    border = BorderStroke(1.dp, EduPassRed),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = EduPassWhite,
                                        contentColor = EduPassRed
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
                                    } else {
                                        Text(
                                            text = "Approve & Issue Pass",
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}

// ---------------------------------------------------------------------------
// Header Component
// ---------------------------------------------------------------------------

@Composable
private fun PrincipalTopHeader() {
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
// Five-Stage Horizontal Approval Timeline
// ---------------------------------------------------------------------------

@Composable
private fun PrincipalDynamicTimeline(detail: PrincipalRequestDetailDto) {
    val steps = detail.workflow_steps.sortedBy { it.step_order }
    val stages = buildList {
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

    Column(modifier = Modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            HorizontalDivider(
                color = Color(0xFFE2E8F0),
                thickness = 1.5.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                stages.forEach { (_, state) ->
                    when (state) {
                        "done" -> Box(
                            modifier = Modifier
                                .size(22.dp)
                                .background(EduPassWhite, CircleShape)
                                .border(1.5.dp, Color(0xFF0F766E), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "✓",
                                color = Color(0xFF0F766E),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        "rejected" -> Box(
                            modifier = Modifier
                                .size(22.dp)
                                .background(EduPassWhite, CircleShape)
                                .border(1.5.dp, EduPassRed, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "✕",
                                color = EduPassRed,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        "current" -> Box(
                            modifier = Modifier
                                .size(22.dp)
                                .background(EduPassWhite, CircleShape)
                                .border(1.5.dp, Color(0xFFD97706), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "•",
                                color = Color(0xFFD97706),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        else -> Box(
                            modifier = Modifier
                                .size(20.dp)
                                .background(EduPassWhite, CircleShape)
                                .border(1.5.dp, Color(0xFFDCE4EE), CircleShape)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            stages.forEach { (title, state) ->
                val textColor = when (state) {
                    "current" -> Color(0xFFD97706)
                    "done" -> EduPassNavy
                    "rejected" -> EduPassRed
                    else -> EduPassTextSecondary
                }
                val fontWeight = if (state == "current") FontWeight.Bold else FontWeight.Normal

                Text(
                    text = title,
                    color = textColor,
                    fontSize = 10.sp,
                    lineHeight = 13.sp,
                    fontWeight = fontWeight,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.width(60.dp)
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Helper Row Component for Details
// ---------------------------------------------------------------------------

@Composable
private fun DetailLabelWithIcon(
    icon: ImageVector,
    label: String
) {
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

private object ReviewRequestIcons {
    val ShieldIcon: ImageVector = ImageVector.Builder(
        name = "ShieldIcon",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).path(
        stroke = SolidColor(EduPassBlue),
        strokeLineWidth = 2f
    ) {
        moveTo(12f, 3f)
        lineTo(4f, 6f)
        lineTo(4f, 12f)
        curveTo(4f, 17f, 7.5f, 21f, 12f, 22f)
        curveTo(16.5f, 21f, 20f, 17f, 20f, 12f)
        lineTo(20f, 6f)
        close()
    }.build()

    val DocumentIcon: ImageVector = ImageVector.Builder(
        name = "DocumentIcon",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).path(
        stroke = SolidColor(EduPassBlue),
        strokeLineWidth = 1.8f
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
        moveTo(9f, 13f)
        lineTo(15f, 13f)
        moveTo(9f, 17f)
        lineTo(13f, 17f)
    }.build()

    val PersonIcon: ImageVector = ImageVector.Builder(
        name = "PersonIcon",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).path(
        stroke = SolidColor(EduPassBlue),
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

    val ClockIcon: ImageVector = ImageVector.Builder(
        name = "ClockIcon",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).path(
        stroke = SolidColor(EduPassTextSecondary),
        strokeLineWidth = 1.8f
    ) {
        moveTo(12f, 21f)
        curveTo(16.97f, 21f, 21f, 16.97f, 21f, 12f)
        curveTo(21f, 7.03f, 16.97f, 3f, 12f, 3f)
        curveTo(7.03f, 3f, 3f, 7.03f, 3f, 12f)
        curveTo(3f, 16.97f, 7.03f, 21f, 12f, 21f)
        close()
        moveTo(12f, 7f)
        lineTo(12f, 12f)
        lineTo(15.5f, 14.5f)
    }.build()

    val BriefcaseIcon: ImageVector = ImageVector.Builder(
        name = "BriefcaseIcon",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).path(
        stroke = SolidColor(EduPassTextSecondary),
        strokeLineWidth = 1.8f
    ) {
        moveTo(5f, 8f)
        lineTo(19f, 8f)
        curveTo(20.1f, 8f, 21f, 8.9f, 21f, 10f)
        lineTo(21f, 19f)
        curveTo(21f, 20.1f, 20.1f, 21f, 19f, 21f)
        lineTo(5f, 21f)
        curveTo(3.9f, 21f, 3f, 20.1f, 3f, 19f)
        lineTo(3f, 10f)
        curveTo(3f, 8.9f, 3.9f, 8f, 5f, 8f)
        close()
        moveTo(9f, 8f)
        lineTo(9f, 5f)
        curveTo(9f, 4.4f, 9.4f, 4f, 10f, 4f)
        lineTo(14f, 4f)
        curveTo(14.6f, 4f, 15f, 4.4f, 15f, 5f)
        lineTo(15f, 8f)
    }.build()

    val CalendarIcon: ImageVector = ImageVector.Builder(
        name = "CalendarIcon",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).path(
        stroke = SolidColor(EduPassTextSecondary),
        strokeLineWidth = 1.8f
    ) {
        moveTo(5f, 6f)
        lineTo(19f, 6f)
        curveTo(20.1f, 6f, 21f, 6.9f, 21f, 8f)
        lineTo(21f, 19f)
        curveTo(21f, 20.1f, 20.1f, 21f, 19f, 21f)
        lineTo(5f, 21f)
        curveTo(3.9f, 21f, 3f, 20.1f, 3f, 19f)
        lineTo(3f, 8f)
        curveTo(3f, 6.9f, 3.9f, 6f, 5f, 6f)
        close()
        moveTo(3f, 10f)
        lineTo(21f, 10f)
        moveTo(8f, 3f)
        lineTo(8f, 7f)
        moveTo(16f, 3f)
        lineTo(16f, 7f)
    }.build()

    val LocationPinIcon: ImageVector = ImageVector.Builder(
        name = "LocationPinIcon",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).path(
        stroke = SolidColor(EduPassTextSecondary),
        strokeLineWidth = 1.8f
    ) {
        moveTo(12f, 2f)
        curveTo(8.13f, 2f, 5f, 5.13f, 5f, 9f)
        curveTo(5f, 14.25f, 12f, 22f, 12f, 22f)
        curveTo(12f, 22f, 19f, 14.25f, 19f, 9f)
        curveTo(19f, 5.13f, 15.87f, 2f, 12f, 2f)
        close()
        moveTo(12f, 11.5f)
        curveTo(10.62f, 11.5f, 9.5f, 10.38f, 9.5f, 9f)
        curveTo(9.5f, 7.62f, 10.62f, 6.5f, 12f, 6.5f)
        curveTo(13.38f, 6.5f, 14.5f, 7.62f, 14.5f, 9f)
        curveTo(14.5f, 10.38f, 13.38f, 11.5f, 12f, 11.5f)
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
fun PrincipalReviewRequestScreenPreview() {
    EduPassTheme {
        PrincipalReviewRequestScreen()
    }
}