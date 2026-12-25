package com.edupass.app.ui.principal.live

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.edupass.app.R
import com.edupass.app.data.remote.dto.DepartmentDto
import com.edupass.app.data.remote.dto.PrincipalOutsideStudentDto
import com.edupass.app.ui.components.EduPassTopHeader
import com.edupass.app.ui.components.PrincipalBottomNavBar
import com.edupass.app.ui.faculty.FacultyFormatters
import com.edupass.app.ui.theme.EduPassBlue
import com.edupass.app.ui.theme.EduPassCardBorder
import com.edupass.app.ui.theme.EduPassNavy
import com.edupass.app.ui.theme.EduPassScreenBg
import com.edupass.app.ui.theme.EduPassTextSecondary
import com.edupass.app.ui.theme.EduPassTheme
import com.edupass.app.ui.theme.EduPassWhite

enum class YearFilter(val yearNumber: Int?, val label: String) {
    ALL(null, "All"),
    FIRST(1, "1st"),
    SECOND(2, "2nd"),
    THIRD(3, "3rd"),
    FOURTH(4, "4th")
}

@Composable
fun PrincipalCurrentlyOutsideScreen(
    modifier: Modifier = Modifier,
    students: List<PrincipalOutsideStudentDto> = emptyList(),
    departments: List<DepartmentDto> = emptyList(),
    isLoading: Boolean = false,
    errorMessage: String? = null,
    onRetryClick: () -> Unit = {},
    onViewPassClick: (String) -> Unit = {},
    onHomeTabClick: () -> Unit = {},
    onSectionsTabClick: () -> Unit = {},
    onLiveTabClick: () -> Unit = {},
    onProfileTabClick: () -> Unit = {}
) {
    var selectedDepartmentId by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedYear by rememberSaveable { mutableStateOf(YearFilter.ALL) }

    val visibleStudents = remember(students, selectedDepartmentId, selectedYear) {
        students.filter { student ->
            val matchesDept = selectedDepartmentId == null || student.department_id == selectedDepartmentId
            val matchesYear = selectedYear.yearNumber == null ||
                FacultyFormatters.yearNumberFromSemester(student.semester) == selectedYear.yearNumber
            matchesDept && matchesYear
        }
    }

    val sectionSlices = remember(visibleStudents) {
        val palette = listOf(Color(0xFF2F76F6), Color(0xFF00A6B2), Color(0xFFE9A000), Color(0xFF8B5CF6))
        visibleStudents
            .groupBy { it.section_name.ifBlank { "?" } }
            .entries
            .sortedBy { it.key }
            .mapIndexed { idx, entry ->
                SectionSlice(
                    label = "Section ${entry.key}",
                    count = entry.value.size,
                    color = palette[idx % palette.size]
                )
            }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = EduPassScreenBg,
        topBar = {
            EduPassTopHeader(showNotificationBell = false)
        },
        bottomBar = {
            PrincipalBottomNavBar(
                selectedTab = 2, // Live selected
                onHomeClick = onHomeTabClick,
                onSectionsClick = onSectionsTabClick,
                onLiveClick = onLiveTabClick,
                onProfileClick = onProfileTabClick
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.Start
        ) {

            Spacer(modifier = Modifier.height(20.dp))

            // Eyebrow, Title & Subtitle
            Text(
                text = "• LIVE MONITORING",
                color = EduPassTextSecondary,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.8.sp
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Currently outside",
                color = EduPassNavy,
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.5).sp
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "${students.size} students currently outside · showing ${visibleStudents.size}",
                color = EduPassTextSecondary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Normal
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Department Filters Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FilterChip(
                    label = "All departments",
                    isSelected = selectedDepartmentId == null,
                    onClick = { selectedDepartmentId = null }
                )
                departments.forEach { dept ->
                    FilterChip(
                        label = dept.code.ifBlank { dept.name },
                        isSelected = selectedDepartmentId == dept.id,
                        onClick = { selectedDepartmentId = dept.id }
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Year Filters Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                YearFilter.entries.forEach { year ->
                    FilterChip(
                        label = year.label,
                        isSelected = selectedYear == year,
                        onClick = { selectedYear = year }
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Statistics Card
            StatisticsOverviewCard(
                totalOutsideCount = students.size,
                visibleListCount = visibleStudents.size
            )

            if (sectionSlices.isNotEmpty()) {
                Spacer(modifier = Modifier.height(14.dp))
                SectionDistributionCard(
                    slices = sectionSlices,
                    totalStudents = students.size,
                    shownStudents = visibleStudents.size
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Student Cards List / Loading / Error / Empty state
            when {
                isLoading && students.isEmpty() -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 40.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(28.dp),
                            strokeWidth = 2.5.dp,
                            color = EduPassBlue
                        )
                    }
                }
                errorMessage != null && students.isEmpty() -> {
                    Card(
                        shape = RoundedCornerShape(18.dp),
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
                visibleStudents.isEmpty() -> {
                    EmptyStateCard()
                }
                else -> {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        visibleStudents.forEach { student ->
                            StudentOutsideCard(
                                student = student,
                                onViewPassClick = { onViewPassClick(student.request_id) }
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "Last updated just now",
                color = EduPassTextSecondary,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Normal,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
private fun PrincipalHeader() {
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

@Composable
private fun FilterChip(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val bgColor = if (isSelected) EduPassWhite else Color(0xFFF1F5F9)
    val borderModifier = if (isSelected) {
        Modifier.border(1.5.dp, EduPassBlue, RoundedCornerShape(12.dp))
    } else {
        Modifier.border(1.dp, EduPassCardBorder, RoundedCornerShape(12.dp))
    }

    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(bgColor)
            .then(borderModifier)
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (isSelected) EduPassNavy else EduPassNavy.copy(alpha = 0.85f),
            fontSize = 13.5.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
        )
    }
}

/**
 * Two-line primary stat card:
 *  - "Currently outside" label + big 18
 *  - "Showing 3 of 18 · filtered list" subtitle beneath
 */
@Composable
private fun StatisticsOverviewCard(
    totalOutsideCount: Int,
    visibleListCount: Int
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = EduPassWhite),
        border = BorderStroke(1.dp, EduPassCardBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .background(Color(0xFFEBF3FE), RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    imageVector = LiveMonitoringIcons.LocationPin,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Currently outside",
                    color = EduPassTextSecondary,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Normal
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "$totalOutsideCount",
                    color = EduPassBlue,
                    fontSize = 30.sp,
                    fontWeight = FontWeight.Bold,
                    lineHeight = 32.sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Showing $visibleListCount of $totalOutsideCount · filtered list",
                    color = EduPassTextSecondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Normal
                )
            }
        }
    }
}

/**
 * Section distribution is a real proportion (A/B/C counts against the visible list),
 * so it uses a single horizontal stacked bar + legend rows.
 */
private data class SectionSlice(
    val label: String,
    val count: Int,
    val color: Color
)

@Composable
private fun SectionDistributionCard(
    slices: List<SectionSlice>,
    totalStudents: Int,
    shownStudents: Int
) {
    val sliceTotal = slices.sumOf { it.count }.coerceAtLeast(1)

    Card(
        shape = RoundedCornerShape(18.dp),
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
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .background(Color(0xFFEBF3FE), RoundedCornerShape(8.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        imageVector = LiveMonitoringIcons.BarChart,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp)
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Section distribution · visible list",
                    color = EduPassNavy,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Single stacked bar reflecting per-section counts
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(14.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .background(Color(0xFFF1F5F9))
            ) {
                slices.forEach { slice ->
                    if (slice.count > 0) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(slice.count.toFloat() / sliceTotal)
                                .height(14.dp)
                                .background(slice.color)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Legend rows
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                slices.forEach { slice ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .background(slice.color, RoundedCornerShape(3.dp))
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = slice.label,
                            color = EduPassTextSecondary,
                            fontSize = 12.5.sp,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "${slice.count}",
                            color = EduPassNavy,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = "Showing $shownStudents of $totalStudents · visible list only",
                color = EduPassTextSecondary,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Normal
            )
        }
    }
}

@Composable
private fun EmptyStateCard() {
    Card(
        shape = RoundedCornerShape(18.dp),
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
                text = "No students match these filters.",
                color = EduPassTextSecondary,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Normal,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun StudentOutsideCard(
    student: PrincipalOutsideStudentDto,
    onViewPassClick: () -> Unit
) {
    val yearLabel = FacultyFormatters.yearLabelFromSemester(student.semester, short = true)
    val deptCode = student.department_code.ifBlank { student.department_name }
    val timeSlot = FacultyFormatters.formatTimeRange24h(student.start_at, student.end_at)
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = EduPassWhite),
        border = BorderStroke(1.dp, EduPassCardBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onViewPassClick() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Text(
                text = "${student.roll_number} · $deptCode · $yearLabel · Section ${student.section_name}",
                color = EduPassTextSecondary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Normal
            )

            Spacer(modifier = Modifier.height(3.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = student.student_name,
                    color = EduPassNavy,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f, fill = false),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.width(8.dp))

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(EduPassBlue)
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Permission active",
                        color = EduPassWhite,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(3.dp))

            Text(
                text = "${student.permission_type} · $timeSlot",
                color = EduPassTextSecondary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Normal
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "View pass ›",
                    color = EduPassBlue,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

private object LiveMonitoringIcons {
    val LocationPin: ImageVector = ImageVector.Builder(
        name = "LocationPin",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).path(
        stroke = SolidColor(EduPassBlue),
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

    val BarChart: ImageVector = ImageVector.Builder(
        name = "BarChart",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).path(
        stroke = SolidColor(EduPassBlue),
        strokeLineWidth = 2.2f
    ) {
        moveTo(6f, 20f)
        lineTo(6f, 10f)
        moveTo(12f, 20f)
        lineTo(12f, 4f)
        moveTo(18f, 20f)
        lineTo(18f, 14f)
    }.build()
}

@Preview(
    showBackground = true,
    showSystemUi = true,
    device = "spec:width=390dp,height=844dp,dpi=420"
)
@Composable
fun PrincipalCurrentlyOutsideScreenPreview() {
    EduPassTheme {
        PrincipalCurrentlyOutsideScreen()
    }
}