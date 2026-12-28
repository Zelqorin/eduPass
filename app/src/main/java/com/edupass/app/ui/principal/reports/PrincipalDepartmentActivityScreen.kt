package com.edupass.app.ui.principal.reports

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.edupass.app.R
import com.edupass.app.data.remote.dto.DepartmentDto
import com.edupass.app.data.remote.dto.PrincipalDepartmentActivityDto
import com.edupass.app.ui.components.EduPassTopHeader
import com.edupass.app.ui.theme.EduPassBlue
import com.edupass.app.ui.theme.EduPassCardBorder
import com.edupass.app.ui.theme.EduPassNavy
import com.edupass.app.ui.theme.EduPassRed
import com.edupass.app.ui.theme.EduPassScreenBg
import com.edupass.app.ui.theme.EduPassTextSecondary
import com.edupass.app.ui.theme.EduPassTheme
import com.edupass.app.ui.theme.EduPassWhite

// ---------------------------------------------------------------------------
// Main Screen Composable
// ---------------------------------------------------------------------------

@Composable
fun PrincipalDepartmentActivityScreen(
    modifier: Modifier = Modifier,
    activity: PrincipalDepartmentActivityDto? = null,
    selectedDepartmentId: String? = null,
    selectedMonth: String? = null,
    isLoading: Boolean = false,
    errorMessage: String? = null,
    onRetryClick: () -> Unit = {},
    onBackClick: () -> Unit = {},
    onMonthSelected: (String?) -> Unit = {},
    onDepartmentSelected: (String?) -> Unit = {},
    onLiveSnapshotClick: () -> Unit = {},
    onPermissionHistoryClick: () -> Unit = {}
) {
    val departments = activity?.departments.orEmpty()
    val selectedDeptLabel = departments.firstOrNull { it.id == selectedDepartmentId }?.name
        ?: "All Departments"
    val selectedMonthLabel = when (selectedMonth) {
        null -> "All time"
        else -> selectedMonth
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = EduPassScreenBg,
        topBar = {
            EduPassTopHeader(showNotificationBell = false)
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.Start
        ) {

            Spacer(modifier = Modifier.height(20.dp))

        // 2. Eyebrow, Title & Subtitle
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "REPORTS",
                color = EduPassTextSecondary,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.8.sp
            )
            Text(
                text = "← Dashboard",
                color = EduPassBlue,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.clickable { onBackClick() }
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Department activity",
            color = EduPassNavy,
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.5).sp
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Approval flow and permission volume across departments",
            color = EduPassTextSecondary,
            fontSize = 14.sp,
            fontWeight = FontWeight.Normal
        )

        Spacer(modifier = Modifier.height(20.dp))

        // 3. Report Filters Section
        Text(
            text = "Report filters",
            color = EduPassNavy,
            fontSize = 14.5.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Month Dropdown
            MonthFilterDropdown(
                selectedMonthLabel = selectedMonthLabel,
                onMonthChange = onMonthSelected
            )

            // Department Dropdown
            DepartmentFilterDropdown(
                selectedDepartmentLabel = selectedDeptLabel,
                departments = departments,
                onDepartmentChange = onDepartmentSelected
            )
        }

        if (errorMessage != null) {
            Spacer(modifier = Modifier.height(14.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFFFEF2F2), RoundedCornerShape(12.dp))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = errorMessage,
                    color = EduPassRed,
                    fontSize = 13.sp,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Retry",
                    color = EduPassBlue,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.clickable { onRetryClick() }
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        if (isLoading && activity == null) {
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
        } else {
            val totalSubmitted = activity?.total_submitted ?: 0
            val passesIssued = activity?.passes_issued ?: 0
            val percentage = activity?.issuance_rate_percent ?: 0

            // 4. Pass Issuance Rate Card (Blue Card)
            PassIssuanceRateCard(
                periodLabel = selectedMonthLabel,
                totalSubmitted = totalSubmitted,
                totalIssued = passesIssued,
                percentage = percentage
            )

            Spacer(modifier = Modifier.height(24.dp))

            // 5. Workflow Overview Section
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Workflow overview",
                    color = EduPassNavy,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    text = "View history ›",
                    color = EduPassBlue,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.clickable { onPermissionHistoryClick() }
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            WorkflowOverviewCard(
                totalSubmitted = totalSubmitted,
                facultyReview = activity?.faculty_review_count ?: 0,
                hodReview = activity?.hod_review_count ?: 0,
                principalReview = activity?.principal_review_count ?: 0,
                passesIssued = passesIssued,
                issuancePercent = percentage
            )

            Spacer(modifier = Modifier.height(24.dp))

            // 6. Live Snapshot Section
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Live snapshot",
                    color = EduPassNavy,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Color(0xFFEBF3FE))
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "• Live · ${activity?.currently_outside_count ?: 0} outside",
                        color = EduPassBlue,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            LiveSnapshotCard(onClick = onLiveSnapshotClick)
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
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
// Filter Dropdowns
// ---------------------------------------------------------------------------

@Composable
private fun MonthFilterDropdown(
    selectedMonthLabel: String,
    onMonthChange: (String?) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val nowYm = remember { java.time.YearMonth.now() }
    val months = remember(nowYm) {
        listOf<Pair<String, String?>>(
            "All time" to null,
            nowYm.toString() to nowYm.toString(),
            nowYm.minusMonths(1).toString() to nowYm.minusMonths(1).toString(),
            nowYm.minusMonths(2).toString() to nowYm.minusMonths(2).toString()
        )
    }

    Box {
        Box(
            modifier = Modifier
                .height(44.dp)
                .background(EduPassWhite, RoundedCornerShape(12.dp))
                .border(1.dp, EduPassCardBorder, RoundedCornerShape(12.dp))
                .clickable { expanded = true }
                .padding(horizontal = 14.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = selectedMonthLabel,
                    color = EduPassNavy,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "v",
                    color = EduPassTextSecondary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.background(EduPassWhite)
        ) {
            months.forEach { (label, value) ->
                DropdownMenuItem(
                    text = { Text(text = label, color = EduPassNavy, fontSize = 14.sp) },
                    onClick = {
                        onMonthChange(value)
                        expanded = false
                    }
                )
            }
        }
    }
}

@Composable
private fun DepartmentFilterDropdown(
    selectedDepartmentLabel: String,
    departments: List<DepartmentDto>,
    onDepartmentChange: (String?) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    Box {
        Box(
            modifier = Modifier
                .height(44.dp)
                .background(EduPassWhite, RoundedCornerShape(12.dp))
                .border(1.dp, EduPassCardBorder, RoundedCornerShape(12.dp))
                .clickable { expanded = true }
                .padding(horizontal = 14.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(
                    imageVector = ReportsIcons.PersonBadge,
                    contentDescription = null,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = selectedDepartmentLabel,
                    color = EduPassNavy,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.background(EduPassWhite)
        ) {
            DropdownMenuItem(
                text = { Text(text = "All Departments", color = EduPassNavy, fontSize = 14.sp) },
                onClick = {
                    onDepartmentChange(null)
                    expanded = false
                }
            )
            departments.forEach { dept ->
                DropdownMenuItem(
                    text = { Text(text = dept.name, color = EduPassNavy, fontSize = 14.sp) },
                    onClick = {
                        onDepartmentChange(dept.id)
                        expanded = false
                    }
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Pass Issuance Rate Card (Blue Card)
// ---------------------------------------------------------------------------

@Composable
private fun PassIssuanceRateCard(
    periodLabel: String,
    totalSubmitted: Int,
    totalIssued: Int,
    percentage: Int
) {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF3882F6),
                            Color(0xFF2563EB)
                        )
                    )
                )
                .padding(20.dp)
        ) {
            Column {
                // Header row: Title + "Monthly" badge
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Pass issuance rate · $periodLabel",
                        color = Color.White.copy(alpha = 0.9f),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Color(0xFF1E3A8A).copy(alpha = 0.7f))
                            .padding(horizontal = 10.dp, vertical = 3.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Monthly",
                            color = Color.White,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Stats row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "$percentage%",
                            color = Color.White,
                            fontSize = 44.sp,
                            fontWeight = FontWeight.Bold,
                            lineHeight = 44.sp
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "$totalIssued of $totalSubmitted requests",
                            color = Color.White.copy(alpha = 0.85f),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Normal
                        )
                    }

                    // Progress indicators column
                    Column(
                        modifier = Modifier.width(185.dp)
                    ) {
                        // Submitted
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Submitted",
                                color = Color.White.copy(alpha = 0.8f),
                                fontSize = 12.sp
                            )
                            Text(
                                text = "$totalSubmitted",
                                color = Color.White,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(5.dp)
                                .clip(RoundedCornerShape(50))
                                .background(Color.White.copy(alpha = 0.2f))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(5.dp)
                                    .background(Color.White.copy(alpha = 0.9f))
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Passes issued
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Passes issued",
                                color = Color.White.copy(alpha = 0.8f),
                                fontSize = 12.sp
                            )
                            Text(
                                text = "$totalIssued",
                                color = Color(0xFF4ADE80),
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(5.dp)
                                .clip(RoundedCornerShape(50))
                                .background(Color.White.copy(alpha = 0.2f))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(
                                        if (totalSubmitted > 0) (totalIssued.toFloat() / totalSubmitted).coerceIn(0f, 1f) else 0f
                                    )
                                    .height(5.dp)
                                    .background(Color(0xFF22C55E))
                            )
                        }
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Workflow Overview Card
// ---------------------------------------------------------------------------

@Composable
private fun WorkflowOverviewCard(
    totalSubmitted: Int,
    facultyReview: Int,
    hodReview: Int,
    principalReview: Int,
    passesIssued: Int,
    issuancePercent: Int
) {
    val denom = totalSubmitted.coerceAtLeast(1)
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
                .padding(18.dp)
        ) {
            StageProgressRow(
                icon = ReportsIcons.Document,
                iconTint = EduPassTextSecondary,
                title = "Submitted",
                currentCount = totalSubmitted,
                totalCount = denom,
                barColor = EduPassBlue,
                countColor = EduPassBlue
            )

            Spacer(modifier = Modifier.height(16.dp))

            StageProgressRow(
                icon = ReportsIcons.FacultyGroup,
                iconTint = Color(0xFFD97706),
                title = "Faculty review",
                currentCount = facultyReview,
                totalCount = denom,
                barColor = Color(0xFFD97706),
                countColor = Color(0xFFD97706)
            )

            Spacer(modifier = Modifier.height(16.dp))

            StageProgressRow(
                icon = ReportsIcons.Shield,
                iconTint = EduPassBlue,
                title = "HOD review",
                currentCount = hodReview,
                totalCount = denom,
                barColor = EduPassBlue,
                countColor = EduPassBlue
            )

            Spacer(modifier = Modifier.height(16.dp))

            StageProgressRow(
                icon = ReportsIcons.MedalRibbon,
                iconTint = Color(0xFFD97706),
                title = "Principal review",
                currentCount = principalReview,
                totalCount = denom,
                barColor = Color(0xFFD97706),
                countColor = Color(0xFFD97706)
            )

            Spacer(modifier = Modifier.height(16.dp))

            StageProgressRow(
                icon = ReportsIcons.CheckmarkCircle,
                iconTint = Color(0xFF16A34A),
                title = "Passes issued",
                currentCount = passesIssued,
                totalCount = denom,
                barColor = Color(0xFF16A34A),
                countColor = Color(0xFF16A34A)
            )

            Spacer(modifier = Modifier.height(18.dp))
            HorizontalDivider(thickness = 1.dp, color = Color(0xFFF1F5F9))
            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Bars scaled to $totalSubmitted submitted requests.",
                    color = EduPassTextSecondary,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Normal,
                    modifier = Modifier.weight(1f)
                )

                Spacer(modifier = Modifier.width(10.dp))

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Color(0xFFDCFCE7))
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "$issuancePercent%",
                        color = Color(0xFF15803D),
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun StageProgressRow(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    currentCount: Int,
    totalCount: Int,
    barColor: Color,
    countColor: Color
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = title,
                    color = EduPassNavy,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Medium
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "of $totalCount ",
                    color = EduPassTextSecondary,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Normal
                )
                Text(
                    text = "$currentCount",
                    color = countColor,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Progress bar scaled to totalCount
        val progressFraction = (currentCount.toFloat() / totalCount).coerceIn(0.025f, 1f)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(50))
                .background(Color(0xFFF1F5F9))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(progressFraction)
                    .height(6.dp)
                    .clip(RoundedCornerShape(50))
                    .background(barColor)
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Live Snapshot Card
// ---------------------------------------------------------------------------

private data class SnapshotSectionSlice(
    val label: String,
    val count: Int,
    val color: Color
)

@Composable
private fun LiveSnapshotCard(onClick: () -> Unit) {
    // Counts feed both the stacked bar and the legend rows.
    // Replace with real per-section data when wired up.
    val slices = listOf(
        SnapshotSectionSlice("Sec A", 1, Color(0xFF2F76F6)),
        SnapshotSectionSlice("Sec B", 1, Color(0xFF00A6B2)),
        SnapshotSectionSlice("Sec C", 1, Color(0xFFE9A000))
    )
    val sliceTotal = slices.sumOf { it.count }.coerceAtLeast(1)

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = EduPassWhite),
        border = BorderStroke(1.dp, EduPassCardBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp)
        ) {
            // Row 1: Location icon + 18 students outside campus
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .background(Color(0xFFEBF3FE), RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        imageVector = ReportsIcons.LocationPin,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Spacer(modifier = Modifier.width(14.dp))

                Text(
                    text = "18",
                    color = EduPassNavy,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.width(10.dp))

                Text(
                    text = "students outside campus",
                    color = EduPassTextSecondary,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Normal
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Row 2: Single stacked bar reflecting per-section counts
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(12.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color(0xFFF1F5F9))
            ) {
                slices.forEach { slice ->
                    if (slice.count > 0) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(slice.count.toFloat() / sliceTotal)
                                .height(12.dp)
                                .background(slice.color)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Row 3: Legend rows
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
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Footer
            Text(
                text = "3 of 18 shown · all departments · visible list only",
                color = EduPassTextSecondary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Normal
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Standalone Vector Icons
// ---------------------------------------------------------------------------

private object ReportsIcons {
    val PersonBadge: ImageVector = ImageVector.Builder(
        name = "PersonBadge",
        defaultWidth = 16.dp,
        defaultHeight = 16.dp,
        viewportWidth = 16f,
        viewportHeight = 16f
    ).path(
        stroke = SolidColor(EduPassNavy),
        strokeLineWidth = 1.5f
    ) {
        moveTo(8f, 7f)
        curveTo(9.1f, 7f, 10f, 6.1f, 10f, 5f)
        curveTo(10f, 3.9f, 9.1f, 3f, 8f, 3f)
        curveTo(6.9f, 3f, 6f, 3.9f, 6f, 5f)
        curveTo(6f, 6.1f, 6.9f, 7f, 8f, 7f)
        close()
        moveTo(4f, 13f)
        curveTo(4f, 10.8f, 5.8f, 9f, 8f, 9f)
        curveTo(10.2f, 9f, 12f, 10.8f, 12f, 13f)
    }.build()

    val Document: ImageVector = ImageVector.Builder(
        name = "Document",
        defaultWidth = 16.dp,
        defaultHeight = 16.dp,
        viewportWidth = 16f,
        viewportHeight = 16f
    ).path(
        stroke = SolidColor(EduPassTextSecondary),
        strokeLineWidth = 1.6f
    ) {
        moveTo(4f, 2f)
        lineTo(9f, 2f)
        lineTo(13f, 6f)
        lineTo(13f, 14f)
        lineTo(4f, 14f)
        close()
        moveTo(9f, 2f)
        lineTo(9f, 6f)
        lineTo(13f, 6f)
    }.build()

    val FacultyGroup: ImageVector = ImageVector.Builder(
        name = "FacultyGroup",
        defaultWidth = 16.dp,
        defaultHeight = 16.dp,
        viewportWidth = 16f,
        viewportHeight = 16f
    ).path(
        stroke = SolidColor(Color(0xFFD97706)),
        strokeLineWidth = 1.6f
    ) {
        moveTo(6f, 6f)
        curveTo(7.1f, 6f, 8f, 5.1f, 8f, 4f)
        curveTo(8f, 2.9f, 7.1f, 2f, 6f, 2f)
        curveTo(4.9f, 2f, 4f, 2.9f, 4f, 4f)
        curveTo(4f, 5.1f, 4.9f, 6f, 6f, 6f)
        close()
        moveTo(2f, 12f)
        curveTo(2f, 10f, 3.8f, 8.5f, 6f, 8.5f)
        curveTo(8.2f, 8.5f, 10f, 10f, 10f, 12f)
        moveTo(11f, 5f)
        curveTo(11.8f, 5f, 12.5f, 4.3f, 12.5f, 3.5f)
        curveTo(12.5f, 2.7f, 11.8f, 2f, 11f, 2f)
        moveTo(10.5f, 8.6f)
        curveTo(12.2f, 8.8f, 14f, 10.2f, 14f, 12f)
    }.build()

    val Shield: ImageVector = ImageVector.Builder(
        name = "Shield",
        defaultWidth = 16.dp,
        defaultHeight = 16.dp,
        viewportWidth = 16f,
        viewportHeight = 16f
    ).path(
        stroke = SolidColor(EduPassBlue),
        strokeLineWidth = 1.6f
    ) {
        moveTo(8f, 2f)
        lineTo(3f, 4f)
        lineTo(3f, 8f)
        curveTo(3f, 11.5f, 5.5f, 13.8f, 8f, 14.5f)
        curveTo(10.5f, 13.8f, 13f, 11.5f, 13f, 8f)
        lineTo(13f, 4f)
        close()
    }.build()

    val MedalRibbon: ImageVector = ImageVector.Builder(
        name = "MedalRibbon",
        defaultWidth = 16.dp,
        defaultHeight = 16.dp,
        viewportWidth = 16f,
        viewportHeight = 16f
    ).path(
        stroke = SolidColor(Color(0xFFD97706)),
        strokeLineWidth = 1.6f
    ) {
        moveTo(8f, 8f)
        curveTo(9.65f, 8f, 11f, 6.65f, 11f, 5f)
        curveTo(11f, 3.35f, 9.65f, 2f, 8f, 2f)
        curveTo(6.35f, 2f, 5f, 3.35f, 5f, 5f)
        curveTo(5f, 6.65f, 6.35f, 8f, 8f, 8f)
        close()
        moveTo(6f, 7.5f)
        lineTo(4f, 14f)
        lineTo(8f, 12f)
        lineTo(12f, 14f)
        lineTo(10f, 7.5f)
    }.build()

    val CheckmarkCircle: ImageVector = ImageVector.Builder(
        name = "CheckmarkCircle",
        defaultWidth = 16.dp,
        defaultHeight = 16.dp,
        viewportWidth = 16f,
        viewportHeight = 16f
    ).path(
        stroke = SolidColor(Color(0xFF16A34A)),
        strokeLineWidth = 1.6f
    ) {
        moveTo(8f, 14.5f)
        curveTo(11.59f, 14.5f, 14.5f, 11.59f, 14.5f, 8f)
        curveTo(14.5f, 4.41f, 11.59f, 1.5f, 8f, 1.5f)
        curveTo(4.41f, 1.5f, 1.5f, 4.41f, 1.5f, 8f)
        curveTo(1.5f, 11.59f, 4.41f, 14.5f, 8f, 14.5f)
        close()
        moveTo(5f, 8f)
        lineTo(7f, 10f)
        lineTo(11f, 6f)
    }.build()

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
fun PrincipalDepartmentActivityScreenPreview() {
    EduPassTheme {
        PrincipalDepartmentActivityScreen()
    }
}