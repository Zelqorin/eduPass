package com.edupass.app.ui.faculty.sections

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import com.edupass.app.data.remote.dto.FacultySectionDto
import com.edupass.app.ui.faculty.FacultyBottomNavBar
import com.edupass.app.ui.faculty.FacultyColors
import com.edupass.app.ui.faculty.FacultyDimens
import com.edupass.app.ui.faculty.FacultyIcons
import com.edupass.app.ui.components.EduPassTopHeader
import com.edupass.app.ui.shared.CrAssignResult
import com.edupass.app.ui.shared.CrAssignmentStore
import com.edupass.app.ui.theme.EduPassTheme

@Composable
fun SectionOverviewScreen(
    modifier: Modifier = Modifier,
    sections: List<FacultySectionDto> = emptyList(),
    isLoading: Boolean = false,
    errorMessage: String? = null,
    showBottomBar: Boolean = true,
    onRetryClick: () -> Unit = {},
    onNotificationClick: () -> Unit = {},
    onSectionClick: (FacultySectionDto) -> Unit = {},
    onHomeTabClick: () -> Unit = {},
    onSectionsTabClick: () -> Unit = {},
    onLiveTabClick: () -> Unit = {},
    onProfileTabClick: () -> Unit = {}
) {
    val totalPending = sections.sumOf { it.pending_count }

    // Tab switcher: 0 = My sections (default), 1 = Assign CR
    var assignTab by remember { mutableIntStateOf(0) }
    var selectedCrSection by remember {
        mutableStateOf(CrAssignmentStore.allSections.firstOrNull() ?: CrAssignmentStore.DEFAULT_SECTION)
    }
    var crFeedbackMessage by remember { mutableStateOf<String?>(null) }
    var crFeedbackIsWarning by remember { mutableStateOf(false) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = FacultyColors.Background,
        topBar = {
            EduPassTopHeader(onNotificationClick = onNotificationClick)
        },
        bottomBar = {
            if (showBottomBar) {
                FacultyBottomNavBar(
                    selectedTabIndex = 1,
                    onTabSelected = { index ->
                        when (index) {
                            0 -> onHomeTabClick()
                            1 -> onSectionsTabClick()
                            2 -> onLiveTabClick()
                            3 -> onProfileTabClick()
                        }
                    }
                )
            }
        }
    ) { innerPadding ->
        // Single vertical scroll container for the entire screen (no nested verticalScroll).
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(
                start = FacultyDimens.ScreenPadding,
                end = FacultyDimens.ScreenPadding,
                top = 16.dp,
                bottom = 88.dp
            )
        ) {
            item(key = "header") {

                Spacer(modifier = Modifier.height(25.dp))

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(FacultyColors.Blue)
                        .padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Faculty",
                            color = Color.White.copy(alpha = 0.78f),
                            fontSize = 14.sp
                        )
                        Spacer(modifier = Modifier.width(16.dp))
                        Text(
                            text = "workspace",
                            color = Color.White.copy(alpha = 0.78f),
                            fontSize = 14.sp
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Section overview",
                        color = Color.White,
                        fontSize = 30.sp,
                        lineHeight = 38.sp,
                        fontWeight = FontWeight.Normal,
                        letterSpacing = (-0.4).sp
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Choose a section",
                        color = FacultyColors.Navy,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.2).sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .background(FacultyColors.BluePale, RoundedCornerShape(50))
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "${sections.size} ${if (sections.size == 1) "section" else "sections"}",
                            color = FacultyColors.Navy,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1
                        )
                    }
                }
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = "$totalPending pending across ${sections.size} ${if (sections.size == 1) "section" else "sections"}",
                    color = FacultyColors.Slate,
                    fontSize = 14.sp
                )

                Spacer(modifier = Modifier.height(16.dp))

                // 2-tab switcher: My sections (default) | Assign CR
                SectionTabSwitcher(
                    selectedTab = assignTab,
                    onTabSelected = { newTab ->
                        assignTab = newTab
                        if (newTab == 0) {
                            crFeedbackMessage = null
                            crFeedbackIsWarning = false
                        }
                    }
                )

                Spacer(modifier = Modifier.height(16.dp))
            }

            if (assignTab == 0) {
                item(key = "sections_list") {
                    when {
                        isLoading && sections.isEmpty() -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 40.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(28.dp),
                                    strokeWidth = 2.5.dp,
                                    color = FacultyColors.Blue
                                )
                            }
                        }
                        errorMessage != null && sections.isEmpty() -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(FacultyColors.White, RoundedCornerShape(16.dp))
                                    .border(1.dp, FacultyColors.Border, RoundedCornerShape(16.dp))
                                    .padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = errorMessage,
                                    color = FacultyColors.Slate,
                                    fontSize = 14.sp
                                )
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
                        sections.isEmpty() -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(FacultyColors.White, RoundedCornerShape(16.dp))
                                    .border(1.dp, FacultyColors.Border, RoundedCornerShape(16.dp))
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
                                    text = "Contact your administrator to assign sections to your faculty profile.",
                                    color = FacultyColors.Slate,
                                    fontSize = 13.5.sp
                                )
                            }
                        }
                        else -> {
                            sections.forEachIndexed { index, section ->
                                SectionCard(
                                    section = section,
                                    totalPendingAcrossSections = totalPending.coerceAtLeast(1),
                                    onClick = { onSectionClick(section) }
                                )
                                if (index != sections.lastIndex) {
                                    Spacer(modifier = Modifier.height(12.dp))
                                }
                            }
                        }
                    }
                }
            } else {
                crAssignItems(
                    selectedSection = selectedCrSection,
                    feedbackMessage = crFeedbackMessage,
                    feedbackIsWarning = crFeedbackIsWarning,
                    onSectionSelected = { section ->
                        selectedCrSection = section
                        crFeedbackMessage = null
                        crFeedbackIsWarning = false
                    },
                    onAssignCr = { section, student ->
                        when (CrAssignmentStore.assignCr(section, student.rollNumber)) {
                            CrAssignResult.ASSIGNED -> {
                                val count = CrAssignmentStore.getCrRollsForSection(section).size
                                crFeedbackMessage = "${student.name} assigned as CR ($count/${CrAssignmentStore.MAX_CRS_PER_SECTION})"
                                crFeedbackIsWarning = false
                            }
                            CrAssignResult.ALREADY_ASSIGNED -> {
                                crFeedbackMessage = "${student.name} is already a CR for Section $section"
                                crFeedbackIsWarning = false
                            }
                            CrAssignResult.LIMIT_REACHED -> {
                                crFeedbackMessage = "Maximum ${CrAssignmentStore.MAX_CRS_PER_SECTION} CRs allowed per section. Remove one first."
                                crFeedbackIsWarning = true
                            }
                        }
                    },
                    onRemoveCr = { section, student ->
                        CrAssignmentStore.removeCr(section, student.rollNumber)
                        crFeedbackMessage = "${student.name} removed from CRs"
                        crFeedbackIsWarning = false
                    },
                    onLimitHit = {
                        crFeedbackMessage = "Maximum ${CrAssignmentStore.MAX_CRS_PER_SECTION} CRs allowed per section. Remove one first."
                        crFeedbackIsWarning = true
                    }
                )
            }
        }
    }
}

@Composable
private fun SectionTabSwitcher(
    selectedTab: Int,
    onTabSelected: (Int) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(42.dp)
            .background(FacultyColors.BlueSoft, RoundedCornerShape(12.dp))
            .padding(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SectionTabItem(
            label = "My sections",
            selected = selectedTab == 0,
            onClick = { onTabSelected(0) },
            modifier = Modifier.weight(1f)
        )
        Spacer(modifier = Modifier.width(4.dp))
        SectionTabItem(
            label = "Assign CR",
            selected = selectedTab == 1,
            onClick = { onTabSelected(1) },
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun SectionTabItem(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .height(34.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(if (selected) FacultyColors.White else Color.Transparent)
            .clickable { onClick() }
            .padding(horizontal = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (selected) FacultyColors.Navy else FacultyColors.Slate,
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun SectionCard(
    section: FacultySectionDto,
    totalPendingAcrossSections: Int,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(FacultyColors.White, RoundedCornerShape(16.dp))
            .border(1.dp, FacultyColors.Border, RoundedCornerShape(16.dp))
            .clickable { onClick() }
            .padding(horizontal = 17.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(47.dp)
                .background(FacultyColors.BlueSoft, RoundedCornerShape(13.dp)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = section.name.take(2),
                color = FacultyColors.Navy,
                fontSize = 21.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.width(16.dp))

        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Section ${section.name}",
                    color = FacultyColors.Navy,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
                if (section.academic_year.isNotBlank()) {
                    Text(
                        text = section.academic_year,
                        color = FacultyColors.Slate,
                        fontSize = 12.sp
                    )
                }
            }
            Spacer(modifier = Modifier.height(2.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(
                    imageVector = FacultyIcons.People(FacultyColors.Slate),
                    contentDescription = null,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(7.dp))
                Text(
                    text = "${section.student_count} students · ${section.approved_count} approved",
                    color = FacultyColors.Slate,
                    fontSize = 13.sp
                )
            }
            Spacer(modifier = Modifier.height(2.dp))

            if (section.pending_count > 0) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Image(
                        imageVector = FacultyIcons.Clock(FacultyColors.Amber),
                        contentDescription = null,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(7.dp))
                    Text(
                        text = "${section.pending_count} Pending",
                        color = FacultyColors.Amber,
                        fontSize = 13.sp
                    )
                }
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Image(
                        imageVector = FacultyIcons.CheckCircle(FacultyColors.Teal),
                        contentDescription = null,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(7.dp))
                    Text(
                        text = "No pending requests",
                        color = FacultyColors.Teal,
                        fontSize = 13.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(
                    imageVector = FacultyIcons.Chart(FacultyColors.Slate),
                    contentDescription = null,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(9.dp))
                Box(
                    modifier = Modifier
                        .width(62.dp)
                        .height(5.dp)
                        .background(FacultyColors.BlueSoft, RoundedCornerShape(50))
                ) {
                    if (section.pending_count > 0) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(
                                    (section.pending_count.toFloat() / totalPendingAcrossSections).coerceIn(0.1f, 1f)
                                )
                                .height(5.dp)
                                .background(FacultyColors.Blue, RoundedCornerShape(50))
                        )
                    }
                }
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = if (section.pending_count > 0) "${section.pending_count} awaiting decision" else "Queue clear",
                    color = if (section.pending_count > 0) FacultyColors.Slate else FacultyColors.Teal,
                    fontSize = 12.sp
                )
            }
        }

        Spacer(modifier = Modifier.width(8.dp))

        Image(
            imageVector = FacultyIcons.ChevronRight(FacultyColors.Navy),
            contentDescription = null,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Preview(showBackground = true, showSystemUi = true, device = "spec:width=412dp,height=915dp,dpi=420")
@Composable
fun SectionOverviewPreview() {
    EduPassTheme { SectionOverviewScreen() }
}
