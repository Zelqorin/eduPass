package com.edupass.app.ui.cr

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.edupass.app.data.remote.dto.CrSectionStudentDto
import com.edupass.app.data.remote.dto.CrSectionSummaryDto
import com.edupass.app.ui.faculty.requests.cleanSectionDisplayName
import com.edupass.app.ui.shared.CrAssignmentStore
import com.edupass.app.ui.shared.CrPermissionRecord
import com.edupass.app.ui.shared.CrPermissionStatus
import com.edupass.app.ui.components.EduPassTopHeader
import com.edupass.app.ui.theme.EduPassTheme

/**
 * Real-data read-only section roster items backed by GET /api/v1/cr/section.
 * Strictly view-only — zero mutation controls.
 */
fun LazyListScope.crSectionRosterItems(
    sectionSummary: CrSectionSummaryDto,
    showOnlyWithPermissions: Boolean,
    onFilterChange: (Boolean) -> Unit
) {
    val allStudents = sectionSummary.students
    val sectionLabel = cleanSectionDisplayName(sectionSummary.section_name).ifBlank { sectionSummary.section_name }
    val displayedStudents = if (showOnlyWithPermissions) {
        allStudents.filter { it.total_requests > 0 }
    } else {
        allStudents
    }

    item(key = "roster_controls_real_${sectionSummary.section_id}") {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CrSectionStatPill(
                    label = "${sectionSummary.total_students} Total",
                    bg = CrColors.White,
                    fg = CrColors.Navy,
                    hasBorder = true
                )
                CrSectionStatPill(
                    label = "${sectionSummary.approved_count} Approved",
                    bg = CrColors.ApprovedBg,
                    fg = CrColors.ApprovedText,
                    hasBorder = false
                )
                CrSectionStatPill(
                    label = "${sectionSummary.pending_count} Pending",
                    bg = CrColors.PendingBg,
                    fg = CrColors.PendingText,
                    hasBorder = false
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                CrFilterChip(
                    label = "All",
                    selected = !showOnlyWithPermissions,
                    onClick = { onFilterChange(false) }
                )
                CrFilterChip(
                    label = "With permissions",
                    selected = showOnlyWithPermissions,
                    onClick = { onFilterChange(true) }
                )
            }

            Spacer(modifier = Modifier.height(4.dp))
        }
    }

    if (displayedStudents.isEmpty()) {
        item(key = "roster_empty_real_${sectionSummary.section_id}") {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = CrColors.White),
                border = BorderStroke(1.dp, CrColors.Border),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 28.dp, horizontal = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (allStudents.isEmpty()) {
                            "No students found in $sectionLabel."
                        } else {
                            "No students match this filter."
                        },
                        color = CrColors.Slate,
                        fontSize = 14.sp
                    )
                }
            }
        }
    } else {
        items(
            items = displayedStudents,
            key = { student -> "real_roster_${sectionSummary.section_id}_${student.roll_number}" }
        ) { student ->
            CrRealStudentRosterRow(student = student)
        }
    }

    item(key = "roster_footer_real_${sectionSummary.section_id}") {
        Spacer(modifier = Modifier.height(4.dp))
        CrInfoNoteBanner(
            text = "View only \u00B7 Showing real-time section roster for $sectionLabel."
        )
    }
}

@Composable
private fun CrRealStudentRosterRow(student: CrSectionStudentDto) {
    val (badgeLabel, badgeBg, badgeFg) = when (student.latest_status?.lowercase()) {
        "approved" -> Triple("Approved", CrColors.ApprovedBg, CrColors.ApprovedText)
        "pending" -> Triple("Pending", CrColors.PendingBg, CrColors.PendingText)
        "rejected" -> Triple("Rejected", CrColors.RejectedBg, CrColors.RejectedText)
        "expired" -> Triple("Expired", Color(0xFFE2E8F0), Color(0xFF334155))
        else -> Triple("No pass", CrColors.NeutralSoft, CrColors.Slate)
    }
    val subLine = listOfNotNull(
        student.roll_number.takeIf { it.isNotBlank() },
        student.latest_permission_type?.takeIf { it.isNotBlank() }
    ).joinToString(" \u00B7 ")

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = CrColors.White),
        border = BorderStroke(1.dp, CrColors.Border),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(if (student.is_cr) Color(0xFFE6F5F0) else CrColors.InfoBg, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    imageVector = CrIcons.User(if (student.is_cr) Color(0xFF008692) else CrColors.Blue),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = student.full_name.ifBlank { "Student" },
                        color = CrColors.Navy,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (student.is_cr) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Box(
                            modifier = Modifier
                                .background(Color(0xFFE6F5F0), CircleShape)
                                .padding(horizontal = 7.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "CR",
                                color = Color(0xFF008692),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subLine.ifBlank { "Student" },
                    color = CrColors.Slate,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            CrBadge(
                text = badgeLabel,
                background = badgeBg,
                foreground = badgeFg
            )
        }
    }
}

/**
 * Reusable read-only section roster items for embedding inside [CrPanelScreen]
 * or standalone previews. Strictly view-only — zero mutation controls.
 */
fun LazyListScope.crSectionRosterItems(
    sectionLetter: String,
    showOnlyWithPermissions: Boolean,
    onFilterChange: (Boolean) -> Unit
) {
    val allStudents = CrAssignmentStore.getStudentsForSection(sectionLetter)
    val permissions = CrAssignmentStore.getPermissionsForSection(sectionLetter)
    val displayedStudents = if (showOnlyWithPermissions) {
        allStudents.filter { student ->
            permissions.any { it.rollNumber.equals(student.rollNumber, ignoreCase = true) }
        }
    } else {
        allStudents
    }

    val approvedCount = permissions.count { it.status == CrPermissionStatus.APPROVED }
    val pendingCount = permissions.count { it.status == CrPermissionStatus.PENDING }

    item(key = "roster_controls_$sectionLetter") {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Compact summary strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CrSectionStatPill(
                    label = "${allStudents.size} Total",
                    bg = CrColors.White,
                    fg = CrColors.Navy,
                    hasBorder = true
                )
                CrSectionStatPill(
                    label = "$approvedCount Approved",
                    bg = CrColors.ApprovedBg,
                    fg = CrColors.ApprovedText,
                    hasBorder = false
                )
                CrSectionStatPill(
                    label = "$pendingCount Pending",
                    bg = CrColors.PendingBg,
                    fg = CrColors.PendingText,
                    hasBorder = false
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Read-only filter chips
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                CrFilterChip(
                    label = "All",
                    selected = !showOnlyWithPermissions,
                    onClick = { onFilterChange(false) }
                )
                CrFilterChip(
                    label = "With permissions",
                    selected = showOnlyWithPermissions,
                    onClick = { onFilterChange(true) }
                )
            }

            Spacer(modifier = Modifier.height(4.dp))
        }
    }

    if (displayedStudents.isEmpty()) {
        item(key = "roster_empty_$sectionLetter") {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = CrColors.White),
                border = BorderStroke(1.dp, CrColors.Border),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 28.dp, horizontal = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (allStudents.isEmpty()) {
                            "No students found in Section $sectionLetter."
                        } else {
                            "No students match this filter."
                        },
                        color = CrColors.Slate,
                        fontSize = 14.sp
                    )
                }
            }
        }
    } else {
        items(
            items = displayedStudents,
            key = { student -> "roster_${sectionLetter}_${student.rollNumber}" }
        ) { student ->
            val permission = CrAssignmentStore.getPermissionForStudent(
                section = sectionLetter,
                rollNumber = student.rollNumber
            )
            CrStudentPermissionRow(
                student = student,
                permission = permission
            )
        }
    }

    item(key = "roster_footer_$sectionLetter") {
        Spacer(modifier = Modifier.height(4.dp))
        CrInfoNoteBanner(
            text = "View only \u00B7 Showing student permission status for Section $sectionLetter."
        )
    }
}

/**
 * Standalone wrapper retained for previews and reuse.
 */
@Composable
fun CrMySectionScreen(
    modifier: Modifier = Modifier,
    sectionLetter: String = CrAssignmentStore.DEFAULT_SECTION,
    onHomeTabClick: () -> Unit = {},
    onSectionsTabClick: () -> Unit = {},
    onLettersTabClick: () -> Unit = {}
) {
    val allStudents = CrAssignmentStore.getStudentsForSection(sectionLetter)
    var showOnlyWithPermissions by rememberSaveable { mutableStateOf(false) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = CrColors.Background,
        topBar = {
            EduPassTopHeader(
                showNotificationBell = false,
                trailingContent = { CrViewOnlyPill() }
            )
        },
        bottomBar = {
            CrBottomNavBar(
                selectedTabIndex = 1,
                onTabSelected = { index ->
                    when (index) {
                        0 -> onHomeTabClick()
                        1 -> onSectionsTabClick()
                        2 -> onLettersTabClick()
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(
                start = CrDimens.ScreenPadding,
                end = CrDimens.ScreenPadding,
                top = 12.dp,
                bottom = 88.dp
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item(key = "section_header") {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Spacer(modifier = Modifier.height(22.dp))
                    Text(
                        text = "SECTION ROSTER",
                        color = CrColors.Slate,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.8.sp
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "My section",
                        color = CrColors.Navy,
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.5).sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${CrAssignmentStore.DEFAULT_DEPARTMENT} \u00B7 Section $sectionLetter \u00B7 ${allStudents.size} students",
                        color = CrColors.Slate,
                        fontSize = 14.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                }
            }

            crSectionRosterItems(
                sectionLetter = sectionLetter,
                showOnlyWithPermissions = showOnlyWithPermissions,
                onFilterChange = { showOnlyWithPermissions = it }
            )
        }
    }
}

@Composable
private fun CrSectionStatPill(
    label: String,
    bg: Color,
    fg: Color,
    hasBorder: Boolean
) {
    Box(
        modifier = Modifier
            .background(bg, CircleShape)
            .then(
                if (hasBorder) Modifier.border(1.dp, CrColors.Border, CircleShape) else Modifier
            )
            .padding(horizontal = 12.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = fg,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}

@Composable
private fun CrFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .height(34.dp)
            .clip(CircleShape)
            .background(if (selected) CrColors.Blue else CrColors.White)
            .border(
                1.dp,
                if (selected) CrColors.Blue else CrColors.Border,
                CircleShape
            )
            .clickable { onClick() }
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (selected) CrColors.White else CrColors.Navy,
            fontSize = 12.5.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            maxLines = 1
        )
    }
}

@Composable
private fun CrStudentPermissionRow(
    student: CrStudent,
    permission: CrPermissionRecord?
) {
    val badgeBg = permission?.status?.badgeBg ?: CrColors.NeutralSoft
    val badgeFg = permission?.status?.badgeText ?: CrColors.Slate
    val badgeLabel = permission?.status?.label ?: "No active pass"

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = CrColors.White),
        border = BorderStroke(1.dp, CrColors.Border),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(CrColors.InfoBg, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    imageVector = CrIcons.User(CrColors.Blue),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = student.name,
                    color = CrColors.Navy,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = if (permission != null) {
                        "${student.rollNumber} \u00B7 ${permission.category}"
                    } else {
                        student.rollNumber
                    },
                    color = CrColors.Slate,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            CrBadge(
                text = badgeLabel,
                background = badgeBg,
                foreground = badgeFg
            )
        }
    }
}

@Preview(showBackground = true, showSystemUi = true, device = "spec:width=390dp,height=844dp,dpi=420")
@Composable
fun CrMySectionPreview() {
    EduPassTheme { CrMySectionScreen() }
}
