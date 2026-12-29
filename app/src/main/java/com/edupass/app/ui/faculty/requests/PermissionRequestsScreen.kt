package com.edupass.app.ui.faculty.requests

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
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.edupass.app.data.remote.dto.FacultyRequestSummaryDto
import com.edupass.app.ui.components.EduPassEmptyState
import com.edupass.app.ui.components.EduPassErrorState
import com.edupass.app.ui.components.EduPassTopHeader
import com.edupass.app.ui.faculty.FacultyBottomNavBar
import com.edupass.app.ui.faculty.FacultyColors
import com.edupass.app.ui.faculty.FacultyDimens
import com.edupass.app.ui.faculty.FacultyFormatters
import com.edupass.app.ui.faculty.FacultyIcons
import com.edupass.app.ui.theme.EduPassBlue
import com.edupass.app.ui.theme.EduPassCardBorder
import com.edupass.app.ui.theme.EduPassDimens
import com.edupass.app.ui.theme.EduPassErrorSoft
import com.edupass.app.ui.theme.EduPassInfoBg
import com.edupass.app.ui.theme.EduPassNeutralSoft
import com.edupass.app.ui.theme.EduPassSuccess
import com.edupass.app.ui.theme.EduPassSuccessSoft
import com.edupass.app.ui.theme.EduPassTheme
import com.edupass.app.ui.theme.EduPassWarning
import com.edupass.app.ui.theme.EduPassWarningSoft

enum class FacultyRequestFilter(
    val apiStatus: String?,
    val label: String,
    val chipBg: Color,
    val chipFg: Color
) {
    PENDING("pending", "Pending", EduPassWarningSoft, EduPassWarning),
    APPROVED("approved", "Approved", EduPassSuccessSoft, EduPassSuccess),
    REJECTED("rejected", "Rejected", EduPassErrorSoft, Color(0xFFB91C1C)),
    EXPIRED("expired", "Expired", Color(0xFFE2E8F0), Color(0xFF334155))
}

internal fun cleanSectionDisplayName(rawSectionName: String): String {
    return rawSectionName.trim()
        .replace(Regex("^(section|sec)\\s+", RegexOption.IGNORE_CASE), "")
        .trim()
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
    selectedFilter: FacultyRequestFilter? = FacultyRequestFilter.PENDING,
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
    selectedBottomTabIndex: Int = 0
) {
    val listState = rememberLazyListState()
    val showStickyDivider by remember {
        derivedStateOf { listState.canScrollBackward }
    }
    val focusManager = LocalFocusManager.current

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = FacultyColors.Background,
        topBar = {
            EduPassTopHeader(onNotificationClick = onNotificationClick)
        },
        bottomBar = {
            if (showBottomBar) {
                FacultyBottomNavBar(
                    selectedTabIndex = selectedBottomTabIndex,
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
                .consumeWindowInsets(innerPadding)
                .imePadding()
        ) {
            // Sticky Header: Compact Banner + Search + Status Filters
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
                        // Compact Batch 2A-style Banner (no duplicate awaiting counter)
                        PermissionRequestsBanner(
                            sectionLabel = sectionLabel,
                            onClearSectionFilter = onClearSectionFilter
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        // Search Bar
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(44.dp)
                                .background(FacultyColors.White, RoundedCornerShape(EduPassDimens.ControlCornerRadius))
                                .border(1.dp, FacultyColors.Border, RoundedCornerShape(EduPassDimens.ControlCornerRadius))
                                .padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Image(
                                imageVector = FacultyIcons.Search(FacultyColors.Slate),
                                contentDescription = null,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Box(modifier = Modifier.weight(1f)) {
                                if (searchQuery.isEmpty()) {
                                    Text(
                                        text = "Search by student, roll no, or type",
                                        color = FacultyColors.Muted,
                                        fontSize = 13.5.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                BasicTextField(
                                    value = searchQuery,
                                    onValueChange = onSearchQueryChange,
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                    textStyle = TextStyle(color = FacultyColors.Navy, fontSize = 13.5.sp),
                                    cursorBrush = SolidColor(EduPassBlue),
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                    keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() })
                                )
                            }
                            if (searchQuery.isNotEmpty()) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .clickable(
                                            role = Role.Button,
                                            onClickLabel = "Clear search",
                                            onClick = { onSearchQueryChange("") }
                                        )
                                ) {
                                    Text(
                                        text = "\u2715",
                                        color = FacultyColors.Slate,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Filter Row (Pending, Approved, Rejected, Expired — no "All")
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FacultyRequestFilter.entries.forEach { filter ->
                                val isSelected = selectedFilter == filter
                                StatusFilterChip(
                                    filter = filter,
                                    isSelected = isSelected,
                                    onClick = { onFilterSelected(filter) }
                                )
                            }
                        }

                        if (!isLoading && errorMessage == null) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = when {
                                    selectedFilter != null -> "${requests.size} ${if (requests.size == 1) "request" else "requests"} in ${selectedFilter.label}"
                                    sectionLabel != null -> "${requests.size} ${if (requests.size == 1) "request" else "requests"}"
                                    else -> "${requests.size} ${if (requests.size == 1) "request" else "requests"} across sections"
                                },
                                color = FacultyColors.Slate,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            )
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

            // Independently Scrolling Request List / Skeletons / States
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
                    isLoading -> {
                        items(count = 3, key = { "skeleton-$it" }) {
                            RequestQueueSkeletonCard()
                        }
                    }
                    errorMessage != null && requests.isEmpty() -> {
                        item(key = "error") {
                            EduPassErrorState(
                                message = errorMessage,
                                onRetryClick = onRetryClick
                            )
                        }
                    }
                    requests.isEmpty() -> {
                        item(key = "empty") {
                            EduPassEmptyState(
                                title = if (selectedFilter != null) {
                                    "No ${selectedFilter.label.lowercase()} requests"
                                } else {
                                    "No requests found"
                                },
                                message = if (searchQuery.isNotBlank()) {
                                    "No requests match your current search and filter."
                                } else if (selectedFilter != null) {
                                    "There are no requests under ${selectedFilter.label} right now."
                                } else {
                                    "There are no requests to show right now."
                                }
                            )
                        }
                    }
                    else -> {
                        items(
                            items = requests,
                            key = { it.id }
                        ) { req ->
                            RequestQueueCard(
                                request = req,
                                selectedFilter = selectedFilter,
                                onClick = { onRequestClick(req.id) }
                            )
                        }
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Compact Banner
// ---------------------------------------------------------------------------

@Composable
private fun PermissionRequestsBanner(
    sectionLabel: String?,
    onClearSectionFilter: (() -> Unit)?
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(EduPassBlue)
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(
                    imageVector = FacultyIcons.Clipboard(Color.White.copy(alpha = 0.85f)),
                    contentDescription = null,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(7.dp))
                Text(
                    text = "APPROVAL QUEUE",
                    color = Color.White.copy(alpha = 0.85f),
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.8.sp
                )
            }
            if (onClearSectionFilter != null && sectionLabel != null) {
                Text(
                    text = "All sections",
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.16f))
                        .clickable(onClick = onClearSectionFilter)
                        .padding(horizontal = 10.dp, vertical = 3.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = "Permission requests",
            color = Color.White,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.3).sp
        )

        Spacer(modifier = Modifier.height(3.dp))

        Text(
            text = if (sectionLabel != null) {
                "Showing requests for $sectionLabel"
            } else {
                "Review requests across assigned sections."
            },
            color = Color.White.copy(alpha = 0.86f),
            fontSize = 12.5.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

// ---------------------------------------------------------------------------
// Semantic Status Filter Chip (matches Student Batch 1E)
// ---------------------------------------------------------------------------

@Composable
private fun StatusFilterChip(
    filter: FacultyRequestFilter,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val borderColor = if (isSelected) {
        filter.chipFg
    } else if (filter == FacultyRequestFilter.EXPIRED) {
        Color(0xFFCBD5E1)
    } else {
        filter.chipFg.copy(alpha = 0.2f)
    }

    Box(
        modifier = Modifier
            .height(34.dp)
            .clip(CircleShape)
            .background(filter.chipBg)
            .border(
                width = if (isSelected) 1.5.dp else 1.dp,
                color = borderColor,
                shape = CircleShape
            )
            .clickable(
                role = Role.Button,
                onClickLabel = "Filter by ${filter.label}",
                onClick = onClick
            )
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = filter.label,
            color = filter.chipFg,
            fontSize = 12.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
            maxLines = 1,
            softWrap = false
        )
    }
}

// ---------------------------------------------------------------------------
// Request Card (preserves structure, concise status, no "Sec" prefix)
// ---------------------------------------------------------------------------

@Composable
private fun RequestQueueCard(
    request: FacultyRequestSummaryDto,
    selectedFilter: FacultyRequestFilter?,
    onClick: () -> Unit
) {
    val (badgeText, badgeBg, badgeFg) = when {
        selectedFilter == FacultyRequestFilter.PENDING || request.can_faculty_act ->
            Triple("Pending", EduPassWarningSoft, EduPassWarning)
        request.status == "pending" && request.current_approver_role == "hod" ->
            Triple("Pending HOD", EduPassInfoBg, EduPassBlue)
        request.status == "pending" && request.current_approver_role == "principal" ->
            Triple("Pending Principal", EduPassInfoBg, EduPassBlue)
        request.status == "approved" ->
            Triple("Approved", EduPassSuccessSoft, EduPassSuccess)
        request.status == "rejected" ->
            Triple("Rejected", EduPassErrorSoft, Color(0xFFB91C1C))
        request.status == "expired" ->
            Triple("Expired", Color(0xFFE2E8F0), Color(0xFF334155))
        else ->
            Triple(request.status.replaceFirstChar { it.uppercase() }, EduPassNeutralSoft, FacultyColors.Slate)
    }

    val yearLabel = request.academic_year.trim().ifBlank {
        FacultyFormatters.yearLabelFromSemester(request.semester)
            .takeUnless { it == "Unknown Year" }.orEmpty()
    }
    val sectionDisplay = cleanSectionDisplayName(request.section_name)
    val metaLine = listOf(
        request.roll_number.trim(),
        yearLabel,
        sectionDisplay
    ).filter { it.isNotBlank() }.joinToString(" \u00B7 ")

    val dateRange = FacultyFormatters.formatCompactDateTime(request.start_at, request.end_at)
    val stageText = if (request.requires_principal) "Faculty \u2192 HOD \u2192 Principal" else "Faculty \u2192 HOD"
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
                Image(
                    imageVector = if (request.status == "approved") {
                        FacultyIcons.CheckCircle(EduPassSuccess)
                    } else {
                        FacultyIcons.Clock(badgeFg)
                    },
                    contentDescription = null,
                    modifier = Modifier
                        .padding(top = 2.dp)
                        .size(22.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = request.student_name,
                        color = FacultyColors.Navy,
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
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
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = request.permission_type_name,
                        color = FacultyColors.Navy,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(badgeBg)
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = badgeText,
                        color = badgeFg,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(thickness = 1.dp, color = FacultyColors.BorderSoft)
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                InfoPill(
                    text = dateRange,
                    icon = FacultyIcons.Clock(FacultyColors.Slate)
                )
                InfoPill(
                    text = stageText,
                    icon = FacultyIcons.CheckCircle(FacultyColors.Slate)
                )
            }
        }
    }
}

@Composable
private fun InfoPill(text: String, icon: ImageVector) {
    Row(
        modifier = Modifier
            .height(28.dp)
            .background(FacultyColors.Background, CircleShape)
            .border(1.dp, FacultyColors.BorderSoft, CircleShape)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Image(imageVector = icon, contentDescription = null, modifier = Modifier.size(13.dp))
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = text,
            color = FacultyColors.Navy,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1
        )
    }
}

// ---------------------------------------------------------------------------
// Skeleton Loading Card (shown immediately while switching filters)
// ---------------------------------------------------------------------------

@Composable
private fun RequestQueueSkeletonCard() {
    val transition = rememberInfiniteTransition(label = "SkeletonPulse")
    val alpha by transition.animateFloat(
        initialValue = 0.45f,
        targetValue = 0.9f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 700),
            repeatMode = RepeatMode.Reverse
        ),
        label = "SkeletonAlpha"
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
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(shimmerColor)
                )
                Spacer(modifier = Modifier.width(10.dp))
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
                            .fillMaxWidth(0.7f)
                            .height(11.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(shimmerColor)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.38f)
                            .height(12.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(shimmerColor)
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .width(62.dp)
                        .height(22.dp)
                        .clip(CircleShape)
                        .background(shimmerColor)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(thickness = 1.dp, color = FacultyColors.BorderSoft)
            Spacer(modifier = Modifier.height(10.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier
                        .width(136.dp)
                        .height(26.dp)
                        .clip(CircleShape)
                        .background(shimmerColor)
                )
                Box(
                    modifier = Modifier
                        .width(116.dp)
                        .height(26.dp)
                        .clip(CircleShape)
                        .background(shimmerColor)
                )
            }
        }
    }
}

@Preview(showBackground = true, showSystemUi = true, device = "spec:width=412dp,height=915dp,dpi=420")
@Composable
fun PermissionRequestsPreview() {
    EduPassTheme { PermissionRequestsScreen() }
}
