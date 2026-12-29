package com.edupass.app.ui.student.requests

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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.edupass.app.ui.components.EduPassBottomNavBar
import com.edupass.app.ui.components.EduPassEmptyState
import com.edupass.app.ui.components.EduPassErrorState
import com.edupass.app.ui.components.EduPassLoadingState
import com.edupass.app.ui.components.EduPassTopHeader
import com.edupass.app.ui.theme.EduPassBlue
import com.edupass.app.ui.theme.EduPassCardBorder
import com.edupass.app.ui.theme.EduPassDimens
import com.edupass.app.ui.theme.EduPassErrorSoft
import com.edupass.app.ui.theme.EduPassNavy
import com.edupass.app.ui.theme.EduPassNeutralSoft
import com.edupass.app.ui.theme.EduPassScreenBg
import com.edupass.app.ui.theme.EduPassSuccess
import com.edupass.app.ui.theme.EduPassSuccessSoft
import com.edupass.app.ui.theme.EduPassTextMuted
import com.edupass.app.ui.theme.EduPassTextPrimary
import com.edupass.app.ui.theme.EduPassTextSecondary
import com.edupass.app.ui.theme.EduPassTheme
import com.edupass.app.ui.theme.EduPassWarning
import com.edupass.app.ui.theme.EduPassWarningSoft
import com.edupass.app.ui.theme.EduPassWhite

// ---------------------------------------------------------------------------
// Request Data Models
// ---------------------------------------------------------------------------

enum class RequestFilterStatus(
    val apiValue: String,
    val label: String,
    val badgeBg: Color,
    val badgeText: Color
) {
    PENDING("pending", "Pending", EduPassWarningSoft, EduPassWarning),
    APPROVED("approved", "Approved", EduPassSuccessSoft, EduPassSuccess),
    REJECTED("rejected", "Rejected", EduPassErrorSoft, Color(0xFFB91C1C)),
    EXPIRED("expired", "Expired", Color(0xFFE2E8F0), Color(0xFF334155));

    companion object {
        fun fromApi(status: String?): RequestFilterStatus = when (status?.lowercase()) {
            "approved", "completed" -> APPROVED
            "rejected", "cancelled" -> REJECTED
            "expired" -> EXPIRED
            else -> PENDING
        }
    }
}

data class PermissionRequestItem(
    val id: String,
    val category: String,
    val title: String,
    val destination: String,
    val dateTime: String,
    val status: RequestFilterStatus,
    val stageSubtitle: String? = null
)

// ---------------------------------------------------------------------------
// Main Screen Composable
// ---------------------------------------------------------------------------

@Composable
fun MyRequestsScreen(
    modifier: Modifier = Modifier,
    requests: List<PermissionRequestItem> = emptyList(),
    isLoading: Boolean = false,
    errorMessage: String? = null,
    searchQuery: String = "",
    onSearchQueryChange: (String) -> Unit = {},
    selectedFilter: RequestFilterStatus? = null,
    onSelectedFilterChange: (RequestFilterStatus?) -> Unit = {},
    onRetryClick: () -> Unit = {},
    onNotificationClick: () -> Unit = {},
    onRequestClick: (PermissionRequestItem) -> Unit = {},
    onBottomNavTabSelected: (Int) -> Unit = {}
) {
    // Also apply local filtering for instant responsiveness while backend query runs
    val filteredRequests = remember(requests, searchQuery, selectedFilter) {
        requests.filter { item ->
            val matchesSearch = searchQuery.isBlank() ||
                item.title.contains(searchQuery, ignoreCase = true) ||
                item.category.contains(searchQuery, ignoreCase = true) ||
                item.destination.contains(searchQuery, ignoreCase = true)

            val matchesFilter = selectedFilter == null || item.status == selectedFilter
            matchesSearch && matchesFilter
        }
    }

    val listState = rememberLazyListState()
    val showStickyDivider by remember {
        derivedStateOf { listState.canScrollBackward }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = EduPassScreenBg,
        topBar = {
            EduPassTopHeader(onNotificationClick = onNotificationClick)
        },
        bottomBar = {
            EduPassBottomNavBar(
                selectedTabIndex = 1,
                onTabSelected = { index ->
                    onBottomNavTabSelected(index)
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
                .imePadding()
        ) {
            // Sticky Header, Search & Filters Section
            Surface(
                color = EduPassScreenBg,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                start = EduPassDimens.ScreenPadding,
                                end = EduPassDimens.ScreenPadding,
                                top = 12.dp,
                                bottom = 10.dp
                            ),
                        horizontalAlignment = Alignment.Start
                    ) {
                        Text(
                            text = "PERMISSION HISTORY",
                            color = EduPassTextSecondary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.8.sp
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = "My requests",
                            color = EduPassNavy,
                            fontSize = 26.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.4).sp
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Track every request from submission to pass.",
                            color = EduPassTextSecondary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Normal,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        // Compact Search Field
                        SearchInputField(
                            query = searchQuery,
                            onQueryChange = onSearchQueryChange
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        // Horizontally Scrollable Status Filter Pills
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RequestFilterStatus.entries.forEach { filter ->
                                val isSelected = selectedFilter == filter
                                StatusFilterPill(
                                    filter = filter,
                                    isSelected = isSelected,
                                    onClick = {
                                        // Toggle filter: clicking active filter returns to "all"
                                        onSelectedFilterChange(if (isSelected) null else filter)
                                    }
                                )
                            }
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

            // Independently Scrolling Request List
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(
                    start = EduPassDimens.ScreenPadding,
                    end = EduPassDimens.ScreenPadding,
                    top = 8.dp,
                    bottom = 16.dp
                ),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                when {
                    isLoading && filteredRequests.isEmpty() -> {
                        item(key = "loading") {
                            EduPassLoadingState(verticalPadding = 48.dp)
                        }
                    }
                    errorMessage != null && filteredRequests.isEmpty() -> {
                        item(key = "error") {
                            EduPassErrorState(
                                message = errorMessage,
                                onRetryClick = onRetryClick
                            )
                        }
                    }
                    filteredRequests.isEmpty() -> {
                        item(key = "empty") {
                            EduPassEmptyState(
                                title = if (searchQuery.isNotBlank() || selectedFilter != null) {
                                    "No matching requests"
                                } else {
                                    "No requests yet"
                                },
                                message = if (searchQuery.isNotBlank() || selectedFilter != null) {
                                    "No requests found matching your filter."
                                } else {
                                    "You haven't submitted any permission requests yet."
                                }
                            )
                        }
                    }
                    else -> {
                        items(
                            items = filteredRequests,
                            key = { it.id }
                        ) { request ->
                            RequestCard(
                                request = request,
                                onClick = { onRequestClick(request) }
                            )
                        }
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Search Input Field
// ---------------------------------------------------------------------------

@Composable
private fun SearchInputField(
    query: String,
    onQueryChange: (String) -> Unit
) {
    val focusManager = LocalFocusManager.current

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(44.dp)
            .background(EduPassWhite, RoundedCornerShape(EduPassDimens.ControlCornerRadius))
            .border(1.dp, EduPassCardBorder, RoundedCornerShape(EduPassDimens.ControlCornerRadius))
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Image(
                imageVector = RequestIcons.Search,
                contentDescription = null,
                modifier = Modifier.size(17.dp)
            )

            Spacer(modifier = Modifier.width(8.dp))

            Box(modifier = Modifier.weight(1f)) {
                if (query.isEmpty()) {
                    Text(
                        text = "Search requests",
                        color = EduPassTextMuted,
                        fontSize = 13.5.sp
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    modifier = Modifier.fillMaxWidth(),
                    textStyle = TextStyle(
                        color = EduPassTextPrimary,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Normal
                    ),
                    singleLine = true,
                    cursorBrush = SolidColor(EduPassBlue),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() })
                )
            }

            if (query.isNotEmpty()) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .clickable(
                            role = Role.Button,
                            onClickLabel = "Clear search",
                            onClick = { onQueryChange("") }
                        )
                ) {
                    Text(
                        text = "\u2715",
                        color = EduPassTextSecondary,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Status Filter Pill
// ---------------------------------------------------------------------------

@Composable
private fun StatusFilterPill(
    filter: RequestFilterStatus,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val borderColor = if (isSelected) {
        filter.badgeText
    } else if (filter == RequestFilterStatus.EXPIRED) {
        Color(0xFFCBD5E1)
    } else {
        filter.badgeText.copy(alpha = 0.2f)
    }

    Box(
        modifier = Modifier
            .height(34.dp)
            .clip(CircleShape)
            .background(filter.badgeBg)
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
            color = filter.badgeText,
            fontSize = 12.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
            maxLines = 1,
            softWrap = false
        )
    }
}

// ---------------------------------------------------------------------------
// Compact Request Card
// ---------------------------------------------------------------------------

private fun splitScheduleDateAndTime(dateTime: String): Pair<String, String?> {
    val parts = dateTime.split(" \u00B7 ", limit = 2)
    return if (parts.size == 2) {
        parts[0].trim() to parts[1].trim().takeIf { it.isNotEmpty() }
    } else {
        dateTime.trim() to null
    }
}

@Composable
private fun RequestCard(
    request: PermissionRequestItem,
    onClick: () -> Unit
) {
    val (dateLine, timeLine) = remember(request.dateTime) {
        splitScheduleDateAndTime(request.dateTime)
    }
    val cardShape = RoundedCornerShape(16.dp)

    Card(
        shape = cardShape,
        colors = CardDefaults.cardColors(containerColor = EduPassWhite),
        border = BorderStroke(1.dp, EduPassCardBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(cardShape)
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            // Top Row: Permission type + single org/destination on left, circular arrow on right
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = request.title,
                        color = EduPassNavy,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (request.destination.isNotBlank()) {
                        Spacer(modifier = Modifier.height(3.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Image(
                                imageVector = RequestIcons.LocationPin,
                                contentDescription = null,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = request.destination,
                                color = EduPassTextSecondary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Normal,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(10.dp))

                // Circular chevron container with subtle light background
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(EduPassScreenBg)
                ) {
                    Image(
                        imageVector = RequestIcons.ChevronRight,
                        contentDescription = null,
                        modifier = Modifier.size(13.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(9.dp))
            HorizontalDivider(thickness = 1.dp, color = EduPassNeutralSoft)
            Spacer(modifier = Modifier.height(9.dp))

            // Bottom Row: Date (line 1) + Time (line 2) on left, status badge on far right
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.Top
                ) {
                    Image(
                        imageVector = RequestIcons.CalendarSmall,
                        contentDescription = null,
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = dateLine,
                            color = EduPassNavy,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (!timeLine.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(1.dp))
                            Text(
                                text = timeLine,
                                color = EduPassTextSecondary,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Normal,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(10.dp))

                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(request.status.badgeBg)
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = request.status.label,
                        color = request.status.badgeText,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Standalone Vector Icons
// ---------------------------------------------------------------------------

private object RequestIcons {
    val Search: ImageVector = ImageVector.Builder(
        name = "Search",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).path(
        stroke = SolidColor(EduPassTextSecondary),
        strokeLineWidth = 1.8f
    ) {
        moveTo(10.5f, 18f)
        curveTo(14.64f, 18f, 18f, 14.64f, 18f, 10.5f)
        curveTo(18f, 6.36f, 14.64f, 3f, 10.5f, 3f)
        curveTo(6.36f, 3f, 3f, 6.36f, 3f, 10.5f)
        curveTo(3f, 14.64f, 6.36f, 18f, 10.5f, 18f)
        close()
        moveTo(16f, 16f)
        lineTo(21f, 21f)
    }.build()

    val ChevronRight: ImageVector = ImageVector.Builder(
        name = "ChevronRight",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).path(
        stroke = SolidColor(EduPassNavy),
        strokeLineWidth = 2.2f
    ) {
        moveTo(9f, 6f)
        lineTo(15f, 12f)
        lineTo(9f, 18f)
    }.build()

    val LocationPin: ImageVector = ImageVector.Builder(
        name = "LocationPin",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).path(
        stroke = SolidColor(EduPassTextSecondary),
        strokeLineWidth = 1.8f
    ) {
        moveTo(12f, 21f)
        curveTo(12f, 21f, 6f, 15.2f, 6f, 10f)
        curveTo(6f, 6.69f, 8.69f, 4f, 12f, 4f)
        curveTo(15.31f, 4f, 18f, 6.69f, 18f, 10f)
        curveTo(18f, 15.2f, 12f, 21f, 12f, 21f)
        close()
        moveTo(12f, 12f)
        curveTo(13.1f, 12f, 14f, 11.1f, 14f, 10f)
        curveTo(14f, 8.9f, 13.1f, 8f, 12f, 8f)
        curveTo(10.9f, 8f, 10f, 8.9f, 10f, 10f)
        curveTo(10f, 11.1f, 10.9f, 12f, 12f, 12f)
        close()
    }.build()

    val CalendarSmall: ImageVector = ImageVector.Builder(
        name = "CalendarSmall",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).path(
        stroke = SolidColor(EduPassTextSecondary),
        strokeLineWidth = 1.8f
    ) {
        moveTo(5f, 6f)
        lineTo(19f, 6f)
        curveTo(20.1f, 6f, 21f, 6.9f, 21f, 8f)
        lineTo(21f, 19f)
        curveTo(21f, 20.1f, 20.1f, 21f, 19f, 21f)
        lineTo(5f, 21f)
        curveTo(3.9f, 21f, 3f, 20.1f, 3f, 19f)
        lineTo(3f, 8f)
        curveTo(3f, 6.9f, 3.9f, 6f, 5f, 6f)
        close()
        moveTo(3f, 10f)
        lineTo(21f, 10f)
        moveTo(8f, 3f)
        lineTo(8f, 7f)
        moveTo(16f, 3f)
        lineTo(16f, 7f)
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
fun MyRequestsScreenPreview() {
    EduPassTheme {
        MyRequestsScreen()
    }
}
