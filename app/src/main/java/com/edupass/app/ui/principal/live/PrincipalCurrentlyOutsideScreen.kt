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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.edupass.app.R
import com.edupass.app.ui.theme.EduPassBlue
import com.edupass.app.ui.theme.EduPassCardBorder
import com.edupass.app.ui.theme.EduPassNavy
import com.edupass.app.ui.theme.EduPassScreenBg
import com.edupass.app.ui.theme.EduPassTextSecondary
import com.edupass.app.ui.theme.EduPassTheme
import com.edupass.app.ui.theme.EduPassWhite

// ---------------------------------------------------------------------------
// Data Models
// ---------------------------------------------------------------------------

enum class DepartmentFilter(val label: String) {
    ALL_DEPARTMENTS("All departments"),
    CSE("CSE"),
    ECE("ECE")
}

enum class YearFilter(val label: String) {
    ALL("All"),
    FIRST("1st"),
    SECOND("2nd"),
    THIRD("3rd"),
    FOURTH("4th")
}

data class OutsideStudentCardData(
    val id: String,
    val name: String,
    val year: String,
    val section: String,
    val permissionType: String,
    val timeSlot: String,
    val department: DepartmentFilter = DepartmentFilter.CSE
)

// ---------------------------------------------------------------------------
// Main Screen Composable
// ---------------------------------------------------------------------------

@Composable
fun PrincipalCurrentlyOutsideScreen(
    modifier: Modifier = Modifier,
    onViewPassClick: (String) -> Unit = {}
) {
    // Independent filter states
    var selectedDepartment by rememberSaveable { mutableStateOf(DepartmentFilter.ALL_DEPARTMENTS) }
    var selectedYear by rememberSaveable { mutableStateOf(YearFilter.ALL) }

    // Reference sample student records
    val sampleStudents = remember {
        listOf(
            OutsideStudentCardData(
                id = "PASS-RAVI-001",
                name = "Ravi Kumar",
                year = "3rd",
                section = "Section B",
                permissionType = "Internship",
                timeSlot = "10:00–14:00"
            ),
            OutsideStudentCardData(
                id = "PASS-KIRAN-002",
                name = "Kiran Nair",
                year = "3rd",
                section = "Section C",
                permissionType = "Workshop",
                timeSlot = "11:00–13:00"
            ),
            OutsideStudentCardData(
                id = "PASS-ARUN-003",
                name = "Arun Das",
                year = "4th",
                section = "Section A",
                permissionType = "Company visit",
                timeSlot = "09:30–16:00"
            )
        )
    }

    // Filter dynamic list based on selected state
    val visibleStudents = remember(selectedDepartment, selectedYear) {
        sampleStudents.filter { student ->
            val matchesDept = selectedDepartment == DepartmentFilter.ALL_DEPARTMENTS || student.department == selectedDepartment
            val matchesYear = when (selectedYear) {
                YearFilter.ALL -> true
                YearFilter.FIRST -> student.year.startsWith("1")
                YearFilter.SECOND -> student.year.startsWith("2")
                YearFilter.THIRD -> student.year.startsWith("3")
                YearFilter.FOURTH -> student.year.startsWith("4")
            }
            matchesDept && matchesYear
        }
    }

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
        // 1. Header: Logo, App Name, Principal Role
        PrincipalHeader()

        Spacer(modifier = Modifier.height(24.dp))

        // 2. Eyebrow, Title & Subtitle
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
            text = "18 students have Active permissions right now",
            color = EduPassTextSecondary,
            fontSize = 14.sp,
            fontWeight = FontWeight.Normal
        )

        Spacer(modifier = Modifier.height(18.dp))

        // 3. Department Filters Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            DepartmentFilter.entries.forEach { dept ->
                FilterChip(
                    label = dept.label,
                    isSelected = selectedDepartment == dept,
                    onClick = { selectedDepartment = dept }
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // 4. Year Filters Row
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

        Spacer(modifier = Modifier.height(18.dp))

        // 5. Statistics Card (Currently outside 18 & Visible list 3)
        StatisticsOverviewCard(
            totalOutsideCount = 18,
            visibleListCount = visibleStudents.size
        )

        Spacer(modifier = Modifier.height(14.dp))

        // 6. Section Distribution Card
        SectionDistributionCard(
            totalStudents = 18,
            shownStudents = visibleStudents.size
        )

        Spacer(modifier = Modifier.height(18.dp))

        // 7. Student Cards List
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            visibleStudents.forEach { student ->
                StudentOutsideCard(
                    data = student,
                    onViewPassClick = { onViewPassClick(student.id) }
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // 8. Footer Note
        Text(
            text = "Last updated just now",
            color = EduPassTextSecondary,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Normal,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(16.dp))
    }
}

// ---------------------------------------------------------------------------
// Header Component
// ---------------------------------------------------------------------------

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

// ---------------------------------------------------------------------------
// Reusable Filter Chip
// ---------------------------------------------------------------------------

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

// ---------------------------------------------------------------------------
// Statistics Card
// ---------------------------------------------------------------------------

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
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Stat 1: Currently outside
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .background(Color(0xFFEBF3FE), RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        imageVector = LiveMonitoringIcons.LocationPin,
                        contentDescription = null,
                        modifier = Modifier.size(17.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "Currently outside",
                    color = EduPassTextSecondary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Normal
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "$totalOutsideCount",
                    color = EduPassBlue,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            // Stat 2: Visible list
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .background(Color(0xFFEBF3FE), RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        imageVector = LiveMonitoringIcons.VisibilityUser,
                        contentDescription = null,
                        modifier = Modifier.size(17.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "Visible list",
                    color = EduPassTextSecondary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Normal
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "$visibleListCount",
                    color = EduPassBlue,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Section Distribution Card
// ---------------------------------------------------------------------------

@Composable
private fun SectionDistributionCard(
    totalStudents: Int,
    shownStudents: Int
) {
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
            // Header Row: Bar chart icon + Title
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
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 3 Progress Bars (Section A, Section B, Section C)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                SectionProgressBar(
                    sectionLabel = "Section A",
                    count = 1,
                    modifier = Modifier.weight(1f)
                )
                SectionProgressBar(
                    sectionLabel = "Section B",
                    count = 1,
                    modifier = Modifier.weight(1f)
                )
                SectionProgressBar(
                    sectionLabel = "Section C",
                    count = 1,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Footer tally
            Text(
                text = "$shownStudents of $totalStudents students shown · A: 1 · B: 1 · C: 1",
                color = EduPassTextSecondary,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Normal
            )
        }
    }
}

@Composable
private fun SectionProgressBar(
    sectionLabel: String,
    count: Int,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = sectionLabel,
                color = EduPassTextSecondary,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Normal
            )
            Text(
                text = "$count",
                color = EduPassNavy,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.height(4.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(RoundedCornerShape(50))
                .background(Color(0xFFE2E8F0))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.35f)
                    .height(4.dp)
                    .clip(RoundedCornerShape(50))
                    .background(EduPassBlue)
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Student Outside Card
// ---------------------------------------------------------------------------

@Composable
private fun StudentOutsideCard(
    data: OutsideStudentCardData,
    onViewPassClick: () -> Unit
) {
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
            // Year and Section
            Text(
                text = "${data.year} · ${data.section}",
                color = EduPassTextSecondary,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Normal
            )

            Spacer(modifier = Modifier.height(4.dp))

            // Name & "Permission active" Badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = data.name,
                    color = EduPassNavy,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(EduPassBlue)
                        .padding(horizontal = 12.dp, vertical = 5.dp),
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

            Spacer(modifier = Modifier.height(4.dp))

            // Permission type & Time Slot
            Text(
                text = "${data.permissionType} · ${data.timeSlot}",
                color = EduPassTextSecondary,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Normal
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Full-width Outlined "View pass" Button
            OutlinedButton(
                onClick = onViewPassClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, EduPassCardBorder),
                colors = androidx.compose.material3.ButtonDefaults.outlinedButtonColors(
                    containerColor = EduPassWhite,
                    contentColor = EduPassBlue
                )
            ) {
                Text(
                    text = "View pass",
                    color = EduPassBlue,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Standalone Vector Icons
// ---------------------------------------------------------------------------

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

    val VisibilityUser: ImageVector = ImageVector.Builder(
        name = "VisibilityUser",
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

// ---------------------------------------------------------------------------
// Preview
// ---------------------------------------------------------------------------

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