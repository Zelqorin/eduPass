package com.edupass.app.ui.faculty.live

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.edupass.app.data.remote.dto.FacultyOutsideStudentDto
import com.edupass.app.ui.components.EduPassEmptyState
import com.edupass.app.ui.components.EduPassErrorState
import com.edupass.app.ui.components.EduPassTopHeader
import com.edupass.app.ui.faculty.FacultyAvatar
import com.edupass.app.ui.faculty.FacultyBottomNavBar
import com.edupass.app.ui.faculty.FacultyColors
import com.edupass.app.ui.faculty.FacultyDimens
import com.edupass.app.ui.faculty.FacultyFormatters
import com.edupass.app.ui.faculty.FacultyIcons
import com.edupass.app.ui.faculty.requests.cleanSectionDisplayName
import com.edupass.app.ui.theme.EduPassBlue
import com.edupass.app.ui.theme.EduPassCardBorder
import com.edupass.app.ui.theme.EduPassDimens
import com.edupass.app.ui.theme.EduPassInfoBg
import com.edupass.app.ui.theme.EduPassSuccess
import com.edupass.app.ui.theme.EduPassSuccessSoft
import com.edupass.app.ui.theme.EduPassTheme

@Composable
fun CurrentlyOutsideScreen(
    modifier: Modifier = Modifier,
    students: List<FacultyOutsideStudentDto> = emptyList(),
    isLoading: Boolean = false,
    errorMessage: String? = null,
    showTopBar: Boolean = true,
    showBottomBar: Boolean = true,
    onRetryClick: () -> Unit = {},
    onNotificationClick: () -> Unit = {},
    onViewPassClick: (String) -> Unit = {},
    onHomeTabClick: () -> Unit = {},
    onSectionsTabClick: () -> Unit = {},
    onLiveTabClick: () -> Unit = {},
    onProfileTabClick: () -> Unit = {}
) {
    var selectedYear by remember { mutableStateOf<Int?>(null) }

    val filteredStudents = remember(students, selectedYear) {
        if (selectedYear == null) students
        else students.filter { FacultyFormatters.yearNumberFromSemester(it.semester) == selectedYear }
    }

    val groupedByYear = remember(filteredStudents) {
        filteredStudents.groupBy { FacultyFormatters.yearLabelFromSemester(it.semester) }
    }

    if (showTopBar || showBottomBar) {
        Scaffold(
            modifier = modifier.fillMaxSize(),
            containerColor = FacultyColors.Background,
            topBar = {
                if (showTopBar) {
                    EduPassTopHeader(onNotificationClick = onNotificationClick)
                }
            },
            bottomBar = {
                if (showBottomBar) {
                    FacultyBottomNavBar(
                        selectedTabIndex = 2,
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
            CurrentlyOutsideContent(
                modifier = Modifier.padding(innerPadding),
                students = students,
                filteredStudents = filteredStudents,
                groupedByYear = groupedByYear,
                selectedYear = selectedYear,
                onSelectYear = { selectedYear = it },
                isLoading = isLoading,
                errorMessage = errorMessage,
                onRetryClick = onRetryClick,
                onViewPassClick = onViewPassClick
            )
        }
    } else {
        CurrentlyOutsideContent(
            modifier = modifier,
            students = students,
            filteredStudents = filteredStudents,
            groupedByYear = groupedByYear,
            selectedYear = selectedYear,
            onSelectYear = { selectedYear = it },
            isLoading = isLoading,
            errorMessage = errorMessage,
            onRetryClick = onRetryClick,
            onViewPassClick = onViewPassClick
        )
    }
}

@Composable
private fun CurrentlyOutsideContent(
    modifier: Modifier = Modifier,
    students: List<FacultyOutsideStudentDto>,
    filteredStudents: List<FacultyOutsideStudentDto>,
    groupedByYear: Map<String, List<FacultyOutsideStudentDto>>,
    selectedYear: Int?,
    onSelectYear: (Int?) -> Unit,
    isLoading: Boolean,
    errorMessage: String?,
    onRetryClick: () -> Unit,
    onViewPassClick: (String) -> Unit
) {
    val listState = rememberLazyListState()
    val showStickyDivider by remember {
        derivedStateOf { listState.canScrollBackward }
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Sticky Header: Compact Live Banner + Year Filters
        Surface(
            color = FacultyColors.Background,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            start = FacultyDimens.ScreenPadding,
                            end = FacultyDimens.ScreenPadding,
                            top = 12.dp,
                            bottom = 10.dp
                        )
                ) {
                    LiveCampusBanner(
                        outsideCount = if (isLoading || (errorMessage != null && students.isEmpty())) null else students.size,
                        isLoading = isLoading,
                        onRefreshClick = onRetryClick
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Currently outside",
                            color = FacultyColors.Navy,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                        if (!isLoading && errorMessage == null && selectedYear != null) {
                            Text(
                                text = "${filteredStudents.size} shown",
                                color = FacultyColors.Slate,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        YearFilterChip("All", selectedYear == null) { onSelectYear(null) }
                        YearFilterChip("1st", selectedYear == 1) { onSelectYear(1) }
                        YearFilterChip("2nd", selectedYear == 2) { onSelectYear(2) }
                        YearFilterChip("3rd", selectedYear == 3) { onSelectYear(3) }
                        YearFilterChip("4th", selectedYear == 4) { onSelectYear(4) }
                    }
                }

                if (showStickyDivider) {
                    HorizontalDivider(
                        thickness = EduPassDimens.DividerThickness,
                        color = EduPassCardBorder
                    )
                }
            }
        }

        // Independently Scrolling Live List / Skeletons / States
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentPadding = PaddingValues(
                start = FacultyDimens.ScreenPadding,
                end = FacultyDimens.ScreenPadding,
                top = 8.dp,
                bottom = 16.dp
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            when {
                // Always show skeletons while loading so stale rows are never visible during refresh
                isLoading -> {
                    items(count = 3, key = { "live-skeleton-$it" }) {
                        LiveStudentSkeletonCard()
                    }
                }
                errorMessage != null && students.isEmpty() -> {
                    item(key = "live-error") {
                        EduPassErrorState(
                            message = errorMessage,
                            onRetryClick = onRetryClick
                        )
                    }
                }
                filteredStudents.isEmpty() -> {
                    item(key = "live-empty") {
                        EduPassEmptyState(
                            title = if (selectedYear == null) {
                                "No students currently outside"
                            } else {
                                "No students outside for this year"
                            },
                            message = if (selectedYear == null) {
                                "No active permissions are currently in progress."
                            } else {
                                "There are no active permissions in the selected academic year."
                            }
                        )
                    }
                }
                selectedYear == null -> {
                    groupedByYear.forEach { (yearTitle, yearStudents) ->
                        item(key = "year-header-$yearTitle") {
                            Text(
                                text = "$yearTitle \u00B7 ${yearStudents.size} ${if (yearStudents.size == 1) "student" else "students"}",
                                color = FacultyColors.Slate,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(top = 4.dp, bottom = 2.dp)
                            )
                        }
                        items(
                            items = yearStudents,
                            key = { it.request_id }
                        ) { student ->
                            LiveStudentCard(
                                student = student,
                                onClick = { onViewPassClick(student.request_id) }
                            )
                        }
                    }
                }
                else -> {
                    items(
                        items = filteredStudents,
                        key = { it.request_id }
                    ) { student ->
                        LiveStudentCard(
                            student = student,
                            onClick = { onViewPassClick(student.request_id) }
                        )
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Compact Live Campus Monitoring Banner
// ---------------------------------------------------------------------------

@Composable
private fun LiveCampusBanner(
    outsideCount: Int?,
    isLoading: Boolean,
    onRefreshClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(EduPassBlue)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF4ADE80))
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "LIVE",
                    color = Color.White.copy(alpha = 0.9f),
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.9.sp
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = if (isLoading) "Refreshing..." else "Refresh",
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.16f))
                        .clickable(
                            enabled = !isLoading,
                            role = Role.Button,
                            onClickLabel = "Refresh live list",
                            onClick = onRefreshClick
                        )
                        .padding(horizontal = 9.dp, vertical = 2.dp)
                )
            }

            Spacer(modifier = Modifier.height(7.dp))

            Text(
                text = "Live campus monitoring",
                color = Color.White,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.3).sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(3.dp))

            Text(
                text = "Active approved permissions right now.",
                color = Color.White.copy(alpha = 0.86f),
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        // Single prominent live count tile (no duplicate stat tiles)
        Column(
            modifier = Modifier
                .clip(RoundedCornerShape(14.dp))
                .background(Color.White.copy(alpha = 0.16f))
                .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(14.dp))
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = outsideCount?.toString() ?: "\u2014",
                color = Color.White,
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
                lineHeight = 28.sp
            )
            Text(
                text = "Outside",
                color = Color.White.copy(alpha = 0.88f),
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Compact Year Filter Chip
// ---------------------------------------------------------------------------

@Composable
private fun YearFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .height(34.dp)
            .clip(CircleShape)
            .background(if (selected) EduPassInfoBg else FacultyColors.White)
            .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) EduPassBlue else FacultyColors.Border,
                shape = CircleShape
            )
            .clickable(
                role = Role.Button,
                onClickLabel = "Filter by $label",
                onClick = onClick
            )
            .padding(horizontal = 13.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (selected) EduPassBlue else FacultyColors.Navy,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            softWrap = false
        )
    }
}

// ---------------------------------------------------------------------------
// Compact Currently Outside Student Card
// ---------------------------------------------------------------------------

@Composable
private fun LiveStudentCard(
    student: FacultyOutsideStudentDto,
    onClick: () -> Unit
) {
    val yearLabel = FacultyFormatters.yearLabelFromSemester(student.semester)
        .takeUnless { it == "Unknown Year" }.orEmpty()
    val sectionDisplay = cleanSectionDisplayName(student.section_name)
    val metaLine = listOf(
        student.roll_number.trim(),
        yearLabel,
        sectionDisplay
    ).filter { it.isNotBlank() }.joinToString(" \u00B7 ")

    val isSameDay = FacultyFormatters.isSameLocalDate(student.start_at, student.end_at)
    val timeWindowText = if (isSameDay) {
        FacultyFormatters.formatTimeRange24h(student.start_at, student.end_at)
            .ifBlank { FacultyFormatters.formatShortDate(student.start_at) }
    } else {
        "${FacultyFormatters.formatShortDate(student.start_at)} \u2013 ${FacultyFormatters.formatShortDate(student.end_at)}"
    }

    val cardShape = RoundedCornerShape(16.dp)

    Card(
        shape = cardShape,
        colors = CardDefaults.cardColors(containerColor = FacultyColors.White),
        border = BorderStroke(1.dp, FacultyColors.Border),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(cardShape)
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top
            ) {
                FacultyAvatar(
                    initials = FacultyFormatters.initials(student.student_name),
                    size = 40
                )
                Spacer(modifier = Modifier.width(11.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = student.student_name,
                        color = FacultyColors.Navy,
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.Bold,
                        lineHeight = 20.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (metaLine.isNotBlank()) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = metaLine,
                            color = FacultyColors.Slate,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(EduPassSuccessSoft)
                        .padding(horizontal = 9.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(EduPassSuccess)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = "Active",
                        color = EduPassSuccess,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(thickness = 1.dp, color = FacultyColors.BorderSoft)
            Spacer(modifier = Modifier.height(9.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = student.permission_type,
                        color = FacultyColors.Navy,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!student.destination.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(3.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Image(
                                imageVector = FacultyIcons.Pin(FacultyColors.Slate),
                                contentDescription = null,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = student.destination,
                                color = FacultyColors.Slate,
                                fontSize = 12.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(10.dp))

                Column(horizontalAlignment = Alignment.End) {
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(FacultyColors.Panel)
                            .border(1.dp, FacultyColors.BorderSoft, CircleShape)
                            .padding(horizontal = 9.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Image(
                            imageVector = FacultyIcons.Clock(FacultyColors.Slate),
                            contentDescription = null,
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = timeWindowText,
                            color = FacultyColors.Navy,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(EduPassInfoBg),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        imageVector = FacultyIcons.ChevronRight(EduPassBlue, stroke = 2.2f),
                        contentDescription = "View details",
                        modifier = Modifier.size(13.dp)
                    )
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Skeleton Loading Card (matches compact LiveStudentCard)
// ---------------------------------------------------------------------------

@Composable
private fun LiveStudentSkeletonCard() {
    val transition = rememberInfiniteTransition(label = "LiveSkeletonPulse")
    val alpha by transition.animateFloat(
        initialValue = 0.45f,
        targetValue = 0.9f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 700),
            repeatMode = RepeatMode.Reverse
        ),
        label = "LiveSkeletonAlpha"
    )
    val shimmerColor = Color(0xFFE2E8F0)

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
                .alpha(alpha)
                .padding(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(shimmerColor)
                )
                Spacer(modifier = Modifier.width(11.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.55f)
                            .height(15.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(shimmerColor)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.68f)
                            .height(11.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(shimmerColor)
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .width(56.dp)
                        .height(22.dp)
                        .clip(CircleShape)
                        .background(shimmerColor)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(thickness = 1.dp, color = FacultyColors.BorderSoft)
            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.45f)
                            .height(13.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(shimmerColor)
                    )
                    Spacer(modifier = Modifier.height(5.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.62f)
                            .height(11.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(shimmerColor)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Box(
                    modifier = Modifier
                        .width(92.dp)
                        .height(24.dp)
                        .clip(CircleShape)
                        .background(shimmerColor)
                )
            }
        }
    }
}

@Preview(showBackground = true, showSystemUi = true, device = "spec:width=412dp,height=915dp,dpi=420")
@Composable
fun CurrentlyOutsidePreview() {
    EduPassTheme { CurrentlyOutsideScreen() }
}
