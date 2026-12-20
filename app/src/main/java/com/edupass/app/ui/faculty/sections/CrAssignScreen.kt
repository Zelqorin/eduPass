package com.edupass.app.ui.faculty.sections

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.edupass.app.ui.cr.CrStudent
import com.edupass.app.ui.faculty.FacultyColors
import com.edupass.app.ui.faculty.FacultyDimens
import com.edupass.app.ui.faculty.FacultyIcons
import com.edupass.app.ui.shared.CrAssignResult
import com.edupass.app.ui.shared.CrAssignmentStore
import com.edupass.app.ui.theme.EduPassTheme

/**
 * Isolated "Assign CR" tab items rendered inside the parent's single LazyColumn
 * so there is never a nested vertical scroll container or duplicate Scaffold.
 * Supports 2–4 CRs per section (hard max 4).
 */
fun LazyListScope.crAssignItems(
    selectedSection: String,
    feedbackMessage: String?,
    feedbackIsWarning: Boolean,
    onSectionSelected: (String) -> Unit,
    onAssignCr: (section: String, student: CrStudent) -> Unit,
    onRemoveCr: (section: String, student: CrStudent) -> Unit,
    onLimitHit: () -> Unit
) {
    val allSections = CrAssignmentStore.allSections
    val sectionStudents = CrAssignmentStore.getStudentsForSection(selectedSection)
    val assignedCrs = CrAssignmentStore.getCrsForSection(selectedSection)
    val assignedRolls = CrAssignmentStore.getCrRollsForSection(selectedSection)
    val isSectionFull = assignedCrs.size >= CrAssignmentStore.MAX_CRS_PER_SECTION

    item(key = "cr_assign_selector") {
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "Select section",
                color = FacultyColors.Slate,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium
            )
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                allSections.forEach { section ->
                    val isSelected = selectedSection == section
                    val count = CrAssignmentStore.getCrRollsForSection(section).size
                    Box(
                        modifier = Modifier
                            .height(36.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(
                                if (isSelected) FacultyColors.Blue else FacultyColors.White
                            )
                            .border(
                                1.dp,
                                if (isSelected) FacultyColors.Blue else FacultyColors.Border,
                                RoundedCornerShape(20.dp)
                            )
                            .clickable { onSectionSelected(section) }
                            .padding(horizontal = 14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (count > 0) "Section $section \u00B7 $count" else "Section $section",
                            color = if (isSelected) FacultyColors.White else FacultyColors.Navy,
                            fontSize = 13.sp,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                            maxLines = 1
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    item(key = "cr_assign_summary") {
        Column(modifier = Modifier.fillMaxWidth()) {
            AssignedCrsSummaryCard(
                section = selectedSection,
                assignedCrs = assignedCrs,
                onRemoveClick = { student -> onRemoveCr(selectedSection, student) }
            )

            if (!feedbackMessage.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                val bannerBg = if (feedbackIsWarning) FacultyColors.AmberSoft else FacultyColors.TealSoft
                val bannerFg = if (feedbackIsWarning) FacultyColors.Amber else FacultyColors.TealDeep
                val bannerBorder = if (feedbackIsWarning) {
                    FacultyColors.Amber.copy(alpha = 0.3f)
                } else {
                    FacultyColors.Teal.copy(alpha = 0.25f)
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(bannerBg, RoundedCornerShape(10.dp))
                        .border(1.dp, bannerBorder, RoundedCornerShape(10.dp))
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Image(
                            imageVector = if (feedbackIsWarning) {
                                FacultyIcons.Alert(bannerFg)
                            } else {
                                FacultyIcons.CheckCircle(bannerFg)
                            },
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = feedbackMessage,
                            color = bannerFg,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Students \u00B7 Section $selectedSection",
                    color = FacultyColors.Navy,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "${sectionStudents.size} listed",
                    color = FacultyColors.Slate,
                    fontSize = 12.sp,
                    maxLines = 1
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
        }
    }

    if (sectionStudents.isEmpty()) {
        item(key = "cr_assign_empty") {
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = FacultyColors.White),
                border = BorderStroke(1.dp, FacultyColors.Border),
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
                        text = "No students found in Section $selectedSection.",
                        color = FacultyColors.Slate,
                        fontSize = 14.sp
                    )
                }
            }
        }
    } else {
        items(
            items = sectionStudents,
            key = { student -> "sec_${selectedSection}_${student.rollNumber}" }
        ) { student ->
            val isAssignedCr = assignedRolls.any { it.equals(student.rollNumber, ignoreCase = true) }
            CrAssignStudentRow(
                student = student,
                isAssignedCr = isAssignedCr,
                isSectionFull = isSectionFull,
                onAssignClick = { onAssignCr(selectedSection, student) },
                onFullClick = onLimitHit
            )
            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

@Composable
private fun AssignedCrsSummaryCard(
    section: String,
    assignedCrs: List<CrStudent>,
    onRemoveClick: (CrStudent) -> Unit
) {
    val count = assignedCrs.size
    val maxCount = CrAssignmentStore.MAX_CRS_PER_SECTION
    val guidanceText = when {
        count < CrAssignmentStore.MIN_TARGET_CRS_PER_SECTION -> {
            val remaining = CrAssignmentStore.MIN_TARGET_CRS_PER_SECTION - count
            "Target: 2\u20134 CRs (add $remaining more)"
        }
        count < maxCount -> "2\u20134 CRs target met"
        else -> "Maximum 4 CRs reached"
    }
    val guidanceColor = when {
        count < CrAssignmentStore.MIN_TARGET_CRS_PER_SECTION -> FacultyColors.Amber
        count < maxCount -> FacultyColors.TealDeep
        else -> FacultyColors.Slate
    }
    val counterBg = when {
        count < CrAssignmentStore.MIN_TARGET_CRS_PER_SECTION -> FacultyColors.AmberSoft
        count < maxCount -> FacultyColors.TealSoft
        else -> FacultyColors.BlueSoft
    }
    val counterFg = when {
        count < CrAssignmentStore.MIN_TARGET_CRS_PER_SECTION -> FacultyColors.Amber
        count < maxCount -> FacultyColors.TealDeep
        else -> FacultyColors.Blue
    }

    Card(
        shape = RoundedCornerShape(14.dp),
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
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Section $section CRs",
                        color = FacultyColors.Navy,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = guidanceText,
                        color = guidanceColor,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .background(counterBg, CircleShape)
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "CRs assigned: $count / $maxCount",
                        color = counterFg,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (assignedCrs.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(FacultyColors.NeutralSoft, RoundedCornerShape(10.dp))
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = "No CRs assigned yet",
                        color = FacultyColors.Slate,
                        fontSize = 13.5.sp,
                        maxLines = 1
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    assignedCrs.forEach { cr ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(FacultyColors.Panel, RoundedCornerShape(10.dp))
                                .border(1.dp, FacultyColors.BorderSoft, RoundedCornerShape(10.dp))
                                .padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .background(FacultyColors.TealSoft, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Image(
                                    imageVector = FacultyIcons.User(FacultyColors.TealDeep),
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = cr.name,
                                    color = FacultyColors.Navy,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = cr.rollNumber,
                                    color = FacultyColors.Slate,
                                    fontSize = 11.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            TextButton(
                                onClick = { onRemoveClick(cr) },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                colors = ButtonDefaults.textButtonColors(contentColor = FacultyColors.Red),
                                modifier = Modifier.height(36.dp)
                            ) {
                                Text(
                                    text = "Remove",
                                    color = FacultyColors.Red,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CrAssignStudentRow(
    student: CrStudent,
    isAssignedCr: Boolean,
    isSectionFull: Boolean,
    onAssignClick: () -> Unit,
    onFullClick: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = FacultyColors.White),
        border = BorderStroke(
            1.dp,
            if (isAssignedCr) FacultyColors.Teal.copy(alpha = 0.4f) else FacultyColors.Border
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .background(FacultyColors.NeutralSoft, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    imageVector = FacultyIcons.User(FacultyColors.Slate),
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = student.name,
                    color = FacultyColors.Navy,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = student.rollNumber,
                    color = FacultyColors.Slate,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(10.dp))

            when {
                isAssignedCr -> {
                    Box(
                        modifier = Modifier
                            .height(36.dp)
                            .background(FacultyColors.TealSoft, CircleShape)
                            .padding(horizontal = 14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "CR",
                            color = FacultyColors.TealDeep,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }
                }
                isSectionFull -> {
                    Box(
                        modifier = Modifier
                            .height(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(FacultyColors.NeutralSoft)
                            .border(1.dp, FacultyColors.Border, RoundedCornerShape(10.dp))
                            .clickable { onFullClick() }
                            .padding(horizontal = 14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Full",
                            color = FacultyColors.Muted,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }
                }
                else -> {
                    Box(
                        modifier = Modifier
                            .height(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(FacultyColors.BlueSoft)
                            .border(1.dp, FacultyColors.BlueMuted, RoundedCornerShape(10.dp))
                            .clickable { onAssignClick() }
                            .padding(horizontal = 14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Assign",
                            color = FacultyColors.Blue,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

/**
 * Standalone wrapper retained for previews or isolated display.
 * Uses a single LazyColumn (never nested inside another verticalScroll).
 */
@Composable
fun CrAssignScreen(
    modifier: Modifier = Modifier
) {
    var selectedSection by remember {
        mutableStateOf(CrAssignmentStore.allSections.firstOrNull() ?: CrAssignmentStore.DEFAULT_SECTION)
    }
    var feedbackMessage by remember { mutableStateOf<String?>(null) }
    var feedbackIsWarning by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(FacultyColors.Background),
        contentPadding = PaddingValues(
            start = FacultyDimens.ScreenPadding,
            end = FacultyDimens.ScreenPadding,
            top = 16.dp,
            bottom = 88.dp
        )
    ) {
        crAssignItems(
            selectedSection = selectedSection,
            feedbackMessage = feedbackMessage,
            feedbackIsWarning = feedbackIsWarning,
            onSectionSelected = { section ->
                selectedSection = section
                feedbackMessage = null
                feedbackIsWarning = false
            },
            onAssignCr = { section, student ->
                when (CrAssignmentStore.assignCr(section, student.rollNumber)) {
                    CrAssignResult.ASSIGNED -> {
                        val count = CrAssignmentStore.getCrRollsForSection(section).size
                        feedbackMessage = "${student.name} assigned as CR ($count/${CrAssignmentStore.MAX_CRS_PER_SECTION})"
                        feedbackIsWarning = false
                    }
                    CrAssignResult.ALREADY_ASSIGNED -> {
                        feedbackMessage = "${student.name} is already a CR for Section $section"
                        feedbackIsWarning = false
                    }
                    CrAssignResult.LIMIT_REACHED -> {
                        feedbackMessage = "Maximum 4 CRs allowed per section. Remove one first."
                        feedbackIsWarning = true
                    }
                }
            },
            onRemoveCr = { section, student ->
                CrAssignmentStore.removeCr(section, student.rollNumber)
                feedbackMessage = "${student.name} removed from CRs"
                feedbackIsWarning = false
            },
            onLimitHit = {
                feedbackMessage = "Maximum 4 CRs allowed per section. Remove one first."
                feedbackIsWarning = true
            }
        )
    }
}

@Preview(showBackground = true, showSystemUi = true, device = "spec:width=412dp,height=915dp,dpi=420")
@Composable
fun CrAssignScreenPreview() {
    EduPassTheme {
        CrAssignScreen()
    }
}
