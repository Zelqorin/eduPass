package com.edupass.app.ui.hod

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.edupass.app.data.remote.dto.FacultyRequestSummaryDto
import com.edupass.app.ui.components.EduPassTopHeader
import com.edupass.app.ui.faculty.FacultyColors
import com.edupass.app.ui.faculty.FacultyIcons

enum class HodRequestFilter(val label: String) {
    PENDING("Pending"),
    APPROVED("Approved"),
    REJECTED("Rejected"),
    ALL("All")
}

private object HodQueueColors {
    val PageBg = Color(0xFFF4F7FB)
    val CardBg = Color(0xFFFFFFFF)
    val HeroBlue = Color(0xFF3478F6)
    val HeroChipBg = Color(0xFF538FF7)
    val TextPrimary = Color(0xFF14213D)
    val TextSecondary = Color(0xFF64748B)
    val BorderLight = Color(0xFFE2E8F0)

    val PendingBg = Color(0xFFFEF3C7)
    val PendingText = Color(0xFFD97706)

    val ApprovedBg = Color(0xFFD1FAE5)
    val ApprovedText = Color(0xFF059669)

    val RejectedBg = Color(0xFFFDE8E8)
    val RejectedText = Color(0xFFDC2626)

    val MetaChipBg = Color(0xFFF1F5F9)
}

private data class QueueBadgeStyle(
    val containerColor: Color,
    val contentColor: Color,
    val label: String,
    val icon: ImageVector
)

private fun FacultyRequestSummaryDto.displayStudentName(): String =
    student_name.ifBlank { student_id }

private fun FacultyRequestSummaryDto.displayType(): String =
    runCatching { permission_type_name }.getOrNull()?.takeIf { it.isNotBlank() } ?: "Permission request"

private fun FacultyRequestSummaryDto.displayYearSection(): String =
    listOfNotNull(
        runCatching { academic_year }.getOrNull()?.takeIf { it.isNotBlank() },
        runCatching { section_name }.getOrNull()?.takeIf { it.isNotBlank() }?.let { "Sec $it" }
    ).joinToString(" · ")

private fun FacultyRequestSummaryDto.displayFacultyReview(): String =
    runCatching { status }.getOrNull()?.takeIf { it.isNotBlank() } ?: "Faculty review"

private fun FacultyRequestSummaryDto.searchableText(): String =
    listOfNotNull(
        student_name,
        student_id,
        status,
        runCatching { permission_type_name }.getOrNull(),
        runCatching { section_name }.getOrNull(),
        runCatching { academic_year }.getOrNull(),
        runCatching { reason }.getOrNull()
    ).joinToString(" ")

@Composable
fun HodPermissionRequestsScreen(
    requests: List<FacultyRequestSummaryDto>,
    isLoading: Boolean,
    errorMessage: String?,
    departmentName: String?,
    pendingCount: Int,
    studentCount: Int?,
    onRetryClick: () -> Unit,
    onNotificationClick: () -> Unit,
    onRequestClick: (String) -> Unit,
    bottomBar: @Composable () -> Unit,
    initialFilter: HodRequestFilter = HodRequestFilter.PENDING,
    extraBottomPadding: Dp = 24.dp,
    modifier: Modifier = Modifier
) {
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedFilter by rememberSaveable(initialFilter) { mutableStateOf(initialFilter) }
    var selectedRequestId by rememberSaveable { mutableStateOf<String?>(null) }

    val resolvedDeptLabel = remember(departmentName) {
        departmentName?.takeIf { it.isNotBlank() } ?: "Department"
    }

    val filteredRequests = remember(requests, selectedFilter, searchQuery) {
        val query = searchQuery.trim()
        requests.filter { item ->
            val statusMatch = when (selectedFilter) {
                HodRequestFilter.ALL -> true
                HodRequestFilter.PENDING -> item.hod_decision_status?.equals("pending", ignoreCase = true)
                    ?: (item.can_hod_act ||
                        (item.status.equals("pending", ignoreCase = true) &&
                            item.current_approver_role.equals("hod", ignoreCase = true)))
                HodRequestFilter.APPROVED -> item.hod_decision_status?.equals("approved", ignoreCase = true)
                    ?: item.status.equals("approved", ignoreCase = true)
                HodRequestFilter.REJECTED -> item.hod_decision_status?.equals("rejected", ignoreCase = true)
                    ?: item.status.equals("rejected", ignoreCase = true)
            }
            val queryMatch = query.isEmpty() || item.searchableText().contains(query, ignoreCase = true)
            statusMatch && queryMatch
        }
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .imePadding(),
        containerColor = HodQueueColors.PageBg,
        topBar = {
            Surface(
                color = HodQueueColors.PageBg,
                shadowElevation = 0.dp
            ) {
                EduPassTopHeader(onNotificationClick = onNotificationClick)
            }
        },
        bottomBar = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(HodQueueColors.CardBg)
                    .windowInsetsPadding(WindowInsets.navigationBars)
            ) {
                bottomBar()
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = innerPadding.calculateTopPadding()),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 12.dp,
                bottom = innerPadding.calculateBottomPadding() + 96.dp + extraBottomPadding
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                HodQueueHeroCard(
                    departmentName = resolvedDeptLabel,
                    pendingCount = pendingCount,
                    studentCount = studentCount
                )
            }

            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(18.dp),
                    placeholder = {
                        Text(
                            text = "Search by student, roll no, year, section or type",
                            color = HodQueueColors.TextSecondary,
                            fontSize = 14.sp
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = FacultyIcons.Search(FacultyColors.Slate),
                            contentDescription = "Search requests",
                            tint = HodQueueColors.TextSecondary
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Text(
                                    text = "×",
                                    fontSize = 18.sp,
                                    color = HodQueueColors.TextSecondary
                                )
                            }
                        }
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = HodQueueColors.CardBg,
                        unfocusedContainerColor = HodQueueColors.CardBg,
                        focusedBorderColor = HodQueueColors.HeroBlue,
                        unfocusedBorderColor = HodQueueColors.BorderLight,
                        focusedTextColor = HodQueueColors.TextPrimary,
                        unfocusedTextColor = HodQueueColors.TextPrimary
                    )
                )
            }

            item {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "HOD decision queue",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = HodQueueColors.TextPrimary
                    )
                    Text(
                        text = buildString {
                            append("Department-scoped requests · $resolvedDeptLabel")
                            if (studentCount != null && studentCount > 0) {
                                append(" · $studentCount students")
                            }
                        },
                        fontSize = 13.sp,
                        color = HodQueueColors.TextSecondary
                    )
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(HodRequestFilter.entries) { filter ->
                            val isSelected = selectedFilter == filter
                            val (statusBg, statusFg) = when (filter) {
                                HodRequestFilter.PENDING -> HodQueueColors.PendingBg to HodQueueColors.PendingText
                                HodRequestFilter.APPROVED -> HodQueueColors.ApprovedBg to HodQueueColors.ApprovedText
                                HodRequestFilter.REJECTED -> HodQueueColors.RejectedBg to HodQueueColors.RejectedText
                                HodRequestFilter.ALL -> HodQueueColors.MetaChipBg to HodQueueColors.TextPrimary
                            }
                            FilterChip(
                                selected = isSelected,
                                onClick = { selectedFilter = filter },
                                label = {
                                    Text(
                                        text = filter.label,
                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                                    )
                                },
                                shape = RoundedCornerShape(999.dp),
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = if (isSelected) statusBg else HodQueueColors.CardBg,
                                    labelColor = if (isSelected) statusFg else HodQueueColors.TextSecondary,
                                    selectedContainerColor = statusBg,
                                    selectedLabelColor = statusFg
                                ),
                                border = BorderStroke(
                                    width = if (isSelected) 1.5.dp else 1.dp,
                                    color = if (isSelected) statusFg else HodQueueColors.BorderLight
                                )
                            )
                        }
                    }
                }
            }

            when {
                isLoading -> {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 40.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = HodQueueColors.HeroBlue)
                        }
                    }
                }

                errorMessage != null -> {
                    item {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(20.dp),
                            color = HodQueueColors.CardBg
                        ) {
                            Column(
                                modifier = Modifier.padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = errorMessage,
                                    color = HodQueueColors.RejectedText,
                                    fontSize = 13.sp
                                )
                                Button(
                                    onClick = onRetryClick,
                                    colors = ButtonDefaults.buttonColors(containerColor = HodQueueColors.HeroBlue)
                                ) {
                                    Text("Retry")
                                }
                            }
                        }
                    }
                }

                filteredRequests.isEmpty() -> {
                    item {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(20.dp),
                            color = HodQueueColors.CardBg
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "No ${selectedFilter.label.lowercase()} permission requests",
                                    fontWeight = FontWeight.SemiBold,
                                    color = HodQueueColors.TextPrimary
                                )
                                Text(
                                    text = "Try switching filters or clearing your search.",
                                    fontSize = 13.sp,
                                    color = HodQueueColors.TextSecondary
                                )
                            }
                        }
                    }
                }

                else -> {
                    items(items = filteredRequests, key = { it.id }) { item ->
                        HodRequestQueueCard(
                            item = item,
                            isSelected = item.id == selectedRequestId,
                            onClick = {
                                selectedRequestId = item.id
                                onRequestClick(item.id)
                            }
                        )
                    }
                }
            }
            item(key = "bottom_scroll_spacer") {
                Spacer(modifier = Modifier.height(96.dp))
            }
        }
    }
}

@Composable
private fun HodQueueHeroCard(
    departmentName: String,
    pendingCount: Int,
    studentCount: Int?
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = HodQueueColors.HeroBlue
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "DEPARTMENT APPROVAL QUEUE",
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.8.sp,
                color = Color.White.copy(alpha = 0.9f)
            )
            Text(
                text = "Permission requests",
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (studentCount != null && studentCount > 0) {
                    HeroPill(text = "$studentCount students")
                }
                HeroPill(text = departmentName)
            }
            Text(
                text = "Review escalated and department-wide requests for $departmentName.",
                fontSize = 14.sp,
                color = Color.White.copy(alpha = 0.9f)
            )
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = HodQueueColors.HeroChipBg
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = pendingCount.toString().padStart(2, '0'),
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        text = "pending HOD approvals",
                        fontSize = 14.sp,
                        color = Color.White.copy(alpha = 0.92f)
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroPill(text: String) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = HodQueueColors.HeroChipBg,
        modifier = Modifier.height(30.dp)
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = text,
                fontSize = 12.sp,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun HodRequestQueueCard(
    item: FacultyRequestSummaryDto,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val badge = when {
        item.hod_decision_status.equals("approved", ignoreCase = true) -> QueueBadgeStyle(
            HodQueueColors.ApprovedBg,
            HodQueueColors.ApprovedText,
            if (item.status.equals("pending", ignoreCase = true)) "HOD Approved" else "Approved",
            FacultyIcons.Check(FacultyColors.Slate)
        )
        item.hod_decision_status.equals("rejected", ignoreCase = true) -> QueueBadgeStyle(
            HodQueueColors.RejectedBg,
            HodQueueColors.RejectedText,
            "Rejected",
            FacultyIcons.Check(FacultyColors.Slate)
        )
        item.hod_decision_status.equals("pending", ignoreCase = true) -> QueueBadgeStyle(
            HodQueueColors.PendingBg,
            HodQueueColors.PendingText,
            "Needs HOD approval",
            FacultyIcons.Bell(FacultyColors.Slate)
        )
        item.status.equals("approved", ignoreCase = true) -> QueueBadgeStyle(
            HodQueueColors.ApprovedBg, HodQueueColors.ApprovedText, "Approved", FacultyIcons.Check(FacultyColors.Slate)
        )
        item.status.equals("rejected", ignoreCase = true) -> QueueBadgeStyle(
            HodQueueColors.RejectedBg, HodQueueColors.RejectedText, "Rejected", FacultyIcons.Check(FacultyColors.Slate)
        )
        item.can_hod_act || item.current_approver_role.equals("hod", ignoreCase = true) -> QueueBadgeStyle(
            HodQueueColors.PendingBg, HodQueueColors.PendingText, "Needs HOD approval", FacultyIcons.Bell(FacultyColors.Slate)
        )
        else -> QueueBadgeStyle(
            HodQueueColors.MetaChipBg,
            HodQueueColors.TextSecondary,
            item.current_approver_role?.replaceFirstChar { it.uppercase() }?.let { "At $it" }
                ?: item.status.replaceFirstChar { it.uppercase() },
            FacultyIcons.Bell(FacultyColors.Slate)
        )
    }

    val yearSection = item.displayYearSection()

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        color = HodQueueColors.CardBg,
        border = if (isSelected) BorderStroke(1.5.dp, HodQueueColors.HeroBlue) else null
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(badge.containerColor),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = badge.icon,
                        contentDescription = null,
                        tint = badge.contentColor,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.displayStudentName(),
                        color = HodQueueColors.TextPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = item.displayType(),
                        color = HodQueueColors.TextSecondary,
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Surface(shape = RoundedCornerShape(999.dp), color = badge.containerColor) {
                    Text(
                        text = badge.label,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = badge.contentColor
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (yearSection.isNotBlank()) {
                    MetaPill(text = yearSection)
                }
                MetaPill(text = item.displayFacultyReview())
            }
        }
    }
}

@Composable
private fun MetaPill(text: String) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = HodQueueColors.MetaChipBg
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            color = HodQueueColors.TextPrimary,
            fontSize = 12.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}