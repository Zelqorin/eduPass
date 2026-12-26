package com.edupass.app.ui.faculty.requests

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.edupass.app.data.remote.dto.FacultyRequestSummaryDto
import com.edupass.app.ui.faculty.FacultyBadge
import com.edupass.app.ui.faculty.FacultyBottomNavBar
import com.edupass.app.ui.faculty.FacultyColors
import com.edupass.app.ui.faculty.FacultyDimens
import com.edupass.app.ui.faculty.FacultyFormatters
import com.edupass.app.ui.faculty.FacultyIconChip
import com.edupass.app.ui.faculty.FacultyIcons
import com.edupass.app.ui.components.EduPassTopHeader
import com.edupass.app.ui.theme.EduPassTheme

enum class FacultyRequestFilter(val apiStatus: String?, val label: String) {
    PENDING("pending", "Pending"),
    APPROVED("approved", "Approved"),
    REJECTED("rejected", "Rejected"),
    EXPIRED("expired", "Expired"),
    ALL(null, "All")
}

@Composable
fun PermissionRequestsScreen(
    modifier: Modifier = Modifier,
    requests: List<FacultyRequestSummaryDto> = emptyList(),
    isLoading: Boolean = false,
    errorMessage: String? = null,
    sectionLabel: String? = null,
    sectionStudentCount: Int? = null,
    searchQuery: String = "",
    onSearchQueryChange: (String) -> Unit = {},
    selectedFilter: FacultyRequestFilter = FacultyRequestFilter.PENDING,
    onFilterSelected: (FacultyRequestFilter) -> Unit = {},
    onClearSectionFilter: (() -> Unit)? = null,
    onRetryClick: () -> Unit = {},
    onNotificationClick: () -> Unit = {},
    onRequestClick: (String) -> Unit = {},
    onHomeTabClick: () -> Unit = {},
    onSectionsTabClick: () -> Unit = {},
    onLiveTabClick: () -> Unit = {},
    onProfileTabClick: () -> Unit = {},
    showBottomBar: Boolean = true,
) {
    val actionableCount = requests.count { it.can_faculty_act }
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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = FacultyDimens.ScreenPadding)
        ) {
            Spacer(modifier = Modifier.height(16.dp))

            Spacer(modifier = Modifier.height(25.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(FacultyColors.Blue)
                    .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 16.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Image(
                        imageVector = FacultyIcons.Clipboard(Color.White.copy(alpha = 0.8f)),
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(9.dp))
                    Text(
                        text = "APPROVAL QUEUE",
                        color = Color.White.copy(alpha = 0.8f),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = 0.8.sp
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "Permission requests",
                    color = Color.White,
                    fontSize = 30.sp,
                    lineHeight = 38.sp,
                    fontWeight = FontWeight.Normal,
                    letterSpacing = (-0.4).sp
                )

                Spacer(modifier = Modifier.height(10.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (sectionStudentCount != null) {
                        HeroChip(
                            text = "$sectionStudentCount students",
                            icon = FacultyIcons.People(Color.White.copy(alpha = 0.8f))
                        )
                    }
                    HeroChip(
                        text = sectionLabel ?: "All assigned sections",
                        icon = FacultyIcons.Book(Color.White.copy(alpha = 0.8f))
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = if (sectionLabel != null) {
                        "Review decisions and permission history for $sectionLabel"
                    } else {
                        "Review decisions and permission history across your assigned sections"
                    },
                    color = Color.White.copy(alpha = 0.78f),
                    fontSize = 14.sp,
                    lineHeight = 20.sp
                )

                Spacer(modifier = Modifier.height(14.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Row(
                        modifier = Modifier
                            .height(44.dp)
                            .background(Color.White.copy(alpha = 0.07f), CircleShape)
                            .border(1.dp, Color.White.copy(alpha = 0.32f), CircleShape)
                            .padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Image(
                            imageVector = FacultyIcons.Clock(Color.White.copy(alpha = 0.8f)),
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = actionableCount.toString().padStart(2, '0'),
                            color = Color.White,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Normal
                        )
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Text(
                        text = "awaiting your decision",
                        color = Color.White.copy(alpha = 0.78f),
                        fontSize = 14.sp
                    )
                    if (onClearSectionFilter != null && sectionLabel != null) {
                        Spacer(modifier = Modifier.weight(1f))
                        Text(
                            text = "All sections",
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.clickable { onClearSectionFilter() }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .background(FacultyColors.White, RoundedCornerShape(14.dp))
                    .border(1.dp, FacultyColors.Border, RoundedCornerShape(14.dp))
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Image(
                    imageVector = FacultyIcons.Search(FacultyColors.Slate),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Box(modifier = Modifier.weight(1f)) {
                    if (searchQuery.isEmpty()) {
                        Text(
                            text = "Search by student, roll no, or type",
                            color = FacultyColors.Slate,
                            fontSize = 14.5.sp
                        )
                    }
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = onSearchQueryChange,
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        textStyle = TextStyle(color = FacultyColors.Navy, fontSize = 14.5.sp),
                        cursorBrush = SolidColor(FacultyColors.Blue)
                    )
                }
                if (searchQuery.isNotEmpty()) {
                    Text(
                        text = "✕",
                        color = FacultyColors.Slate,
                        fontSize = 13.sp,
                        modifier = Modifier
                            .clickable { onSearchQueryChange("") }
                            .padding(start = 6.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                FacultyIconChip(
                    icon = FacultyIcons.Clipboard(FacultyColors.Blue),
                    background = Color.Transparent,
                    size = 24,
                    iconSize = 20
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Decision queue & history",
                    color = FacultyColors.Navy,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.3).sp
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "${requests.size} ${if (requests.size == 1) "request" else "requests"} shown",
                color = FacultyColors.Slate,
                fontSize = 14.sp
            )

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FacultyRequestFilter.entries.forEach { filter ->
                    val isSelected = selectedFilter == filter
                    val (bg, fg, border) = when (filter) {
                        FacultyRequestFilter.PENDING -> Triple(
                            if (isSelected) FacultyColors.AmberSoft else FacultyColors.White,
                            FacultyColors.Amber,
                            if (isSelected) FacultyColors.Amber else FacultyColors.Border
                        )
                        FacultyRequestFilter.APPROVED -> Triple(
                            if (isSelected) FacultyColors.TealSoft else FacultyColors.White,
                            FacultyColors.Teal,
                            if (isSelected) FacultyColors.Teal else FacultyColors.Border
                        )
                        FacultyRequestFilter.REJECTED -> Triple(
                            if (isSelected) FacultyColors.RedSoft else FacultyColors.White,
                            FacultyColors.Red,
                            if (isSelected) FacultyColors.Red else FacultyColors.Border
                        )
                        FacultyRequestFilter.EXPIRED, FacultyRequestFilter.ALL -> Triple(
                            if (isSelected) FacultyColors.BlueSoft else FacultyColors.White,
                            if (isSelected) FacultyColors.Blue else FacultyColors.Slate,
                            if (isSelected) FacultyColors.Blue else FacultyColors.Border
                        )
                    }
                    FilterChip(
                        text = filter.label,
                        background = bg,
                        foreground = fg,
                        borderColor = border,
                        onClick = { onFilterSelected(filter) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            when {
                isLoading && requests.isEmpty() -> {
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
                errorMessage != null && requests.isEmpty() -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(FacultyColors.White, RoundedCornerShape(16.dp))
                            .border(1.dp, FacultyColors.Border, RoundedCornerShape(16.dp))
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(text = errorMessage, color = FacultyColors.Slate, fontSize = 14.sp)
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
                requests.isEmpty() -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(FacultyColors.White, RoundedCornerShape(16.dp))
                            .border(1.dp, FacultyColors.Border, RoundedCornerShape(16.dp))
                            .padding(20.dp)
                    ) {
                        Text(
                            text = "No requests found",
                            color = FacultyColors.Navy,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Try adjusting the status filter or search query.",
                            color = FacultyColors.Slate,
                            fontSize = 13.5.sp
                        )
                    }
                }
                else -> {
                    requests.forEachIndexed { index, req ->
                        RequestQueueCard(
                            request = req,
                            onClick = { onRequestClick(req.id) }
                        )
                        if (index != requests.lastIndex) {
                            Spacer(modifier = Modifier.height(14.dp))
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun HeroChip(text: String, icon: androidx.compose.ui.graphics.vector.ImageVector) {
    Row(
        modifier = Modifier
            .height(31.dp)
            .background(Color.White.copy(alpha = 0.06f), CircleShape)
            .border(1.dp, Color.White.copy(alpha = 0.3f), CircleShape)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Image(imageVector = icon, contentDescription = null, modifier = Modifier.size(14.dp))
        Spacer(modifier = Modifier.width(7.dp))
        Text(
            text = text,
            color = Color.White.copy(alpha = 0.8f),
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun FilterChip(
    text: String,
    background: Color,
    foreground: Color,
    borderColor: Color?,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .height(31.dp)
            .clip(CircleShape)
            .background(background, CircleShape)
            .then(
                if (borderColor != null) Modifier.border(1.dp, borderColor, CircleShape)
                else Modifier
            )
            .clickable { onClick() }
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = foreground,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun RequestQueueCard(
    request: FacultyRequestSummaryDto,
    onClick: () -> Unit
) {
    val (badgeText, badgeBg, badgeFg) = when {
        request.can_faculty_act -> Triple("Needs your approval", FacultyColors.AmberSoft, FacultyColors.Amber)
        request.status == "pending" && request.current_approver_role == "hod" ->
            Triple("Pending HOD", FacultyColors.BlueSoft, FacultyColors.Blue)
        request.status == "pending" && request.current_approver_role == "principal" ->
            Triple("Pending Principal", FacultyColors.BlueSoft, FacultyColors.Blue)
        request.status == "approved" -> Triple("Approved", FacultyColors.TealSoft, FacultyColors.Teal)
        request.status == "rejected" -> Triple("Rejected", FacultyColors.RedSoft, FacultyColors.Red)
        else -> Triple(request.status.replaceFirstChar { it.uppercase() }, FacultyColors.NeutralSoft, FacultyColors.Slate)
    }

    val yearLabel = FacultyFormatters.yearLabelFromSemester(request.semester)
    val dateRange = FacultyFormatters.formatCompactDateTime(request.start_at, request.end_at)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(FacultyColors.White, RoundedCornerShape(16.dp))
            .border(1.dp, FacultyColors.Border, RoundedCornerShape(16.dp))
            .clickable { onClick() }
            .padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Image(
                imageVector = if (request.status == "approved") {
                    FacultyIcons.CheckCircle(FacultyColors.Teal)
                } else {
                    FacultyIcons.Clock(badgeFg)
                },
                contentDescription = null,
                modifier = Modifier.size(26.dp)
            )
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = request.student_name,
                    color = FacultyColors.Navy,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${request.roll_number} · $yearLabel · Sec ${request.section_name}",
                    color = FacultyColors.Slate,
                    fontSize = 12.5.sp
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(text = request.permission_type_name, color = FacultyColors.Navy, fontSize = 14.sp)
            }
            FacultyBadge(
                text = badgeText,
                background = badgeBg,
                foreground = badgeFg,
                fontSize = 11.5f,
                horizontalPadding = 12,
                verticalPadding = 6
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            InfoPill(
                text = dateRange,
                icon = FacultyIcons.Clock(FacultyColors.Slate)
            )
            InfoPill(
                text = if (request.requires_principal) "Faculty → HOD → Principal" else "Faculty → HOD",
                icon = FacultyIcons.CheckCircle(FacultyColors.Slate)
            )
        }
    }
}

@Composable
private fun InfoPill(text: String, icon: androidx.compose.ui.graphics.vector.ImageVector) {
    Row(
        modifier = Modifier
            .height(31.dp)
            .background(FacultyColors.White, CircleShape)
            .border(1.dp, FacultyColors.Border, CircleShape)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Image(imageVector = icon, contentDescription = null, modifier = Modifier.size(14.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = text,
            color = FacultyColors.Navy,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Preview(showBackground = true, showSystemUi = true, device = "spec:width=412dp,height=915dp,dpi=420")
@Composable
fun PermissionRequestsPreview() {
    EduPassTheme { PermissionRequestsScreen() }
}
