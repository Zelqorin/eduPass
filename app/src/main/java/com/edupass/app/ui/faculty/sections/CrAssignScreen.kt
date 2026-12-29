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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.edupass.app.data.remote.dto.FacultySectionDto
import com.edupass.app.data.remote.dto.FacultySectionStudentDto
import com.edupass.app.ui.components.EduPassErrorState
import com.edupass.app.ui.faculty.FacultyColors
import com.edupass.app.ui.faculty.FacultyDimens
import com.edupass.app.ui.faculty.FacultyIcons
import com.edupass.app.ui.faculty.requests.cleanSectionDisplayName
import com.edupass.app.ui.theme.EduPassTheme

const val MAX_CRS_PER_SECTION = 4

/**
 * Real-data "Assign CR" tab items rendered inside SectionOverviewScreen's single LazyColumn.
 * Strictly lists ONLY the faculty member's assigned sections and real students fetched
 * from GET /api/v1/faculty/sections/{section_id}/students.
 * Supports up to [MAX_CRS_PER_SECTION] (4) CRs per section.
 */
fun LazyListScope.crAssignItems(
    assignedSections: List<FacultySectionDto>,
    selectedSectionId: String?,
    students: List<FacultySectionStudentDto>,
    isLoadingStudents: Boolean,
    studentsError: String?,
    isMutatingCr: Boolean,
    mutatingStudentId: String?,
    feedbackMessage: String?,
    feedbackIsWarning: Boolean,
    maxCrs: Int = MAX_CRS_PER_SECTION,
    onSectionSelected: (FacultySectionDto) -> Unit,
    onRetryStudentsClick: () -> Unit,
    onAssignCr: (section: FacultySectionDto, student: FacultySectionStudentDto) -> Unit,
    onRemoveCr: (section: FacultySectionDto, student: FacultySectionStudentDto) -> Unit,
    onLimitHit: () -> Unit
) {
    if (assignedSections.isEmpty()) {
        item(key = "cr_assign_no_sections") {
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
                        .padding(20.dp)
                ) {
                    Text(
                        text = "No sections assigned yet.",
                        color = FacultyColors.Navy,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "You can assign CRs once an administrator assigns sections to your faculty profile.",
                        color = FacultyColors.Slate,
                        fontSize = 13.5.sp
                    )
                }
            }
        }
        return
    }

    val selectedSection = assignedSections.firstOrNull { it.id == selectedSectionId }
        ?: assignedSections.first()
    val selectedDisplayName = cleanSectionDisplayName(selectedSection.name).ifBlank { selectedSection.name }
    val assignedCrs = students.filter { it.is_cr }
    val isSectionFull = assignedCrs.size >= maxCrs

    item(key = "cr_assign_selector") {
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "Assigned sections",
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
                assignedSections.forEach { section ->
                    val isSelected = section.id == selectedSection.id
                    val label = cleanSectionDisplayName(section.name).ifBlank { section.name }
                    val crCountText = if (isSelected && !isLoadingStudents && studentsError == null) {
                        " \u00B7 ${assignedCrs.size}/$maxCrs"
                    } else {
                        ""
                    }
                    Box(
                        modifier = Modifier
                            .height(36.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(if (isSelected) FacultyColors.Blue else FacultyColors.White)
                            .border(
                                1.dp,
                                if (isSelected) FacultyColors.Blue else FacultyColors.Border,
                                RoundedCornerShape(20.dp)
                            )
                            .clickable(enabled = !isMutatingCr) { onSectionSelected(section) }
                            .padding(horizontal = 14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "$label$crCountText",
                            color = if (isSelected) FacultyColors.White else FacultyColors.Navy,
                            fontSize = 13.sp,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                            maxLines = 1
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
        }
    }

    item(key = "cr_assign_summary") {
        Column(modifier = Modifier.fillMaxWidth()) {
            AssignedCrsSummaryCard(
                sectionLabel = selectedDisplayName,
                assignedCrs = assignedCrs,
                maxCrs = maxCrs,
                isMutatingCr = isMutatingCr,
                mutatingStudentId = mutatingStudentId,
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

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Students \u00B7 $selectedDisplayName",
                    color = FacultyColors.Navy,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (!isLoadingStudents && studentsError == null) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "${students.size} ${if (students.size == 1) "student" else "students"}",
                        color = FacultyColors.Slate,
                        fontSize = 12.sp,
                        maxLines = 1
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
        }
    }

    when {
        isLoadingStudents -> {
            item(key = "cr_assign_loading") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 36.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(26.dp),
                        strokeWidth = 2.5.dp,
                        color = FacultyColors.Blue
                    )
                }
            }
        }
        studentsError != null && students.isEmpty() -> {
            item(key = "cr_assign_error") {
                EduPassErrorState(
                    message = studentsError,
                    onRetryClick = onRetryStudentsClick
                )
            }
        }
        students.isEmpty() -> {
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
                            text = "No students found in $selectedDisplayName.",
                            color = FacultyColors.Slate,
                            fontSize = 14.sp
                        )
                    }
                }
            }
        }
        else -> {
            items(
                items = students,
                key = { student -> "sec_${selectedSection.id}_${student.student_id}" }
            ) { student ->
                CrAssignStudentRow(
                    student = student,
                    isSectionFull = isSectionFull,
                    isMutatingThisRow = isMutatingCr && mutatingStudentId == student.student_id,
                    controlsEnabled = !isMutatingCr,
                    onAssignClick = { onAssignCr(selectedSection, student) },
                    onFullClick = onLimitHit
                )
                Spacer(modifier = Modifier.height(10.dp))
            }
        }
    }
}

@Composable
private fun AssignedCrsSummaryCard(
    sectionLabel: String,
    assignedCrs: List<FacultySectionStudentDto>,
    maxCrs: Int,
    isMutatingCr: Boolean,
    mutatingStudentId: String?,
    onRemoveClick: (FacultySectionStudentDto) -> Unit
) {
    val count = assignedCrs.size
    val remaining = (maxCrs - count).coerceAtLeast(0)
    val guidanceText = when {
        count == 0 -> "Assign up to $maxCrs CRs for this section"
        remaining == 1 -> "1 CR slot remaining"
        remaining > 1 -> "$remaining CR slots remaining"
        else -> "Maximum $maxCrs CRs reached"
    }
    val guidanceColor = when {
        count == 0 -> FacultyColors.Amber
        remaining > 0 -> FacultyColors.TealDeep
        else -> FacultyColors.Slate
    }
    val counterBg = when {
        count == 0 -> FacultyColors.AmberSoft
        remaining > 0 -> FacultyColors.TealSoft
        else -> FacultyColors.BlueSoft
    }
    val counterFg = when {
        count == 0 -> FacultyColors.Amber
        remaining > 0 -> FacultyColors.TealDeep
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
                        text = "$sectionLabel CRs",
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
                        text = "$count / $maxCrs",
                        color = counterFg,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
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
                        val isRemovingThis = isMutatingCr && mutatingStudentId == cr.student_id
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
                                    text = cr.full_name.ifBlank { "Student" },
                                    color = FacultyColors.Navy,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = cr.roll_number,
                                    color = FacultyColors.Slate,
                                    fontSize = 11.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            TextButton(
                                onClick = { onRemoveClick(cr) },
                                enabled = !isMutatingCr,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                colors = ButtonDefaults.textButtonColors(contentColor = FacultyColors.Red),
                                modifier = Modifier.height(36.dp)
                            ) {
                                if (isRemovingThis) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(14.dp),
                                        strokeWidth = 2.dp,
                                        color = FacultyColors.Red
                                    )
                                } else {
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
}

@Composable
private fun CrAssignStudentRow(
    student: FacultySectionStudentDto,
    isSectionFull: Boolean,
    isMutatingThisRow: Boolean,
    controlsEnabled: Boolean,
    onAssignClick: () -> Unit,
    onFullClick: () -> Unit
) {
    val isAssignedCr = student.is_cr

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
                    .background(
                        if (isAssignedCr) FacultyColors.TealSoft else FacultyColors.NeutralSoft,
                        CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    imageVector = FacultyIcons.User(
                        if (isAssignedCr) FacultyColors.TealDeep else FacultyColors.Slate
                    ),
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = student.full_name.ifBlank { "Student" },
                    color = FacultyColors.Navy,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = student.roll_number,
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
                            .height(34.dp)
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
                isMutatingThisRow -> {
                    Box(
                        modifier = Modifier
                            .height(34.dp)
                            .width(68.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(FacultyColors.BlueSoft),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(15.dp),
                            strokeWidth = 2.dp,
                            color = FacultyColors.Blue
                        )
                    }
                }
                isSectionFull -> {
                    Box(
                        modifier = Modifier
                            .height(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(FacultyColors.NeutralSoft)
                            .border(1.dp, FacultyColors.Border, RoundedCornerShape(10.dp))
                            .clickable(enabled = controlsEnabled) { onFullClick() }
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
                            .height(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(FacultyColors.BlueSoft)
                            .border(1.dp, FacultyColors.BlueMuted, RoundedCornerShape(10.dp))
                            .clickable(enabled = controlsEnabled) { onAssignClick() }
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

@Composable
fun CrAssignScreen(
    modifier: Modifier = Modifier,
    assignedSections: List<FacultySectionDto> = emptyList(),
    selectedSectionId: String? = assignedSections.firstOrNull()?.id,
    students: List<FacultySectionStudentDto> = emptyList(),
    isLoadingStudents: Boolean = false,
    studentsError: String? = null,
    isMutatingCr: Boolean = false,
    mutatingStudentId: String? = null,
    feedbackMessage: String? = null,
    feedbackIsWarning: Boolean = false,
    onSectionSelected: (FacultySectionDto) -> Unit = {},
    onRetryStudentsClick: () -> Unit = {},
    onAssignCr: (section: FacultySectionDto, student: FacultySectionStudentDto) -> Unit = { _, _ -> },
    onRemoveCr: (section: FacultySectionDto, student: FacultySectionStudentDto) -> Unit = { _, _ -> },
    onLimitHit: () -> Unit = {}
) {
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
            assignedSections = assignedSections,
            selectedSectionId = selectedSectionId,
            students = students,
            isLoadingStudents = isLoadingStudents,
            studentsError = studentsError,
            isMutatingCr = isMutatingCr,
            mutatingStudentId = mutatingStudentId,
            feedbackMessage = feedbackMessage,
            feedbackIsWarning = feedbackIsWarning,
            onSectionSelected = onSectionSelected,
            onRetryStudentsClick = onRetryStudentsClick,
            onAssignCr = onAssignCr,
            onRemoveCr = onRemoveCr,
            onLimitHit = onLimitHit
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
