package com.edupass.app.ui.cr

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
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
import com.edupass.app.data.remote.dto.CrRequestDto
import com.edupass.app.data.remote.dto.CrSectionSummaryDto
import com.edupass.app.data.remote.dto.CrStatusDto
import com.edupass.app.ui.components.EduPassErrorState
import com.edupass.app.ui.components.EduPassTopHeader
import com.edupass.app.ui.faculty.FacultyColors
import com.edupass.app.ui.faculty.requests.cleanSectionDisplayName
import com.edupass.app.ui.theme.EduPassTheme

/**
 * Real-data, strictly view-only CR Panel launched from Student Home when the logged-in
 * student is assigned as a CR in the backend (`cr_assignments`).
 *
 * Uses a single LazyColumn hosting an internal 2-tab switcher ("My section" | "Letters")
 * backed by GET /api/v1/cr/status, GET /api/v1/cr/section, and GET /api/v1/cr/requests.
 */
@Composable
fun CrPanelScreen(
    isCr: Boolean,
    crStatus: CrStatusDto? = null,
    sectionSummary: CrSectionSummaryDto? = null,
    requests: List<CrRequestDto> = emptyList(),
    fallbackDepartmentCode: String = "",
    fallbackSectionName: String = "",
    isLoading: Boolean = false,
    errorMessage: String? = null,
    onRetryClick: () -> Unit = {},
    onBackClick: () -> Unit = {},
    onCrRevoked: () -> Unit = onBackClick,
    modifier: Modifier = Modifier
) {
    // Reactive safety: if CR status is revoked, return gracefully to Student Dashboard.
    if (!isCr) {
        LaunchedEffect(Unit) { onCrRevoked() }
        return
    }

    val rawDept = sectionSummary?.department_code?.ifBlank { null }
        ?: crStatus?.department_code?.ifBlank { null }
        ?: fallbackDepartmentCode
    val rawSection = sectionSummary?.section_name?.ifBlank { null }
        ?: crStatus?.section_name?.ifBlank { null }
        ?: fallbackSectionName
    val sectionLabel = cleanSectionDisplayName(rawSection).ifBlank { rawSection.ifBlank { "My Section" } }
    val headingText = listOf(rawDept.trim(), sectionLabel.trim())
        .filter { it.isNotBlank() }
        .joinToString(" \u00B7 ")
        .ifBlank { "Assigned Section" }

    val crCount = sectionSummary?.cr_count ?: crStatus?.cr_count ?: 0
    val maxCrs = sectionSummary?.max_crs ?: crStatus?.max_crs ?: 4
    val studentCount = sectionSummary?.total_students ?: 0
    val approvedCount = sectionSummary?.approved_count ?: requests.count { it.current_status.equals("approved", ignoreCase = true) }
    val pendingCount = sectionSummary?.pending_count ?: requests.count { it.current_status.equals("pending", ignoreCase = true) }

    var selectedSubTab by rememberSaveable { mutableIntStateOf(0) } // 0 = My section, 1 = Letters
    var showOnlyWithPermissions by rememberSaveable { mutableStateOf(false) }
    var selectedStatus by rememberSaveable { mutableStateOf<String?>(null) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = CrColors.Background,
        topBar = {
            EduPassTopHeader(
                showBackButton = true,
                onBackClick = onBackClick,
                showNotificationBell = false,
                trailingContent = { CrViewOnlyPill() }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(
                start = CrDimens.ScreenPadding,
                end = CrDimens.ScreenPadding,
                top = 12.dp,
                bottom = 32.dp
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item(key = "cr_panel_header") {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Compact section summary card
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = CrColors.White),
                        border = BorderStroke(1.dp, CrColors.Border),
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
                                        text = "CR WORKSPACE",
                                        color = CrColors.Slate,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        letterSpacing = 0.8.sp
                                    )
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Text(
                                        text = headingText,
                                        color = CrColors.Navy,
                                        fontSize = 21.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (crCount > 0 || sectionSummary != null) {
                                    Box(
                                        modifier = Modifier
                                            .background(FacultyColors.TealSoft, CircleShape)
                                            .padding(horizontal = 10.dp, vertical = 5.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "CR $crCount/$maxCrs",
                                            color = FacultyColors.TealDeep,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = if (isLoading && sectionSummary == null) {
                                    "Loading section details..."
                                } else {
                                    "$studentCount students \u00B7 $approvedCount approved \u00B7 $pendingCount pending"
                                },
                                color = CrColors.Slate,
                                fontSize = 13.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Contained 2-tab switcher (My section | Letters)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(42.dp)
                            .background(Color(0xFFE8F1FD), RoundedCornerShape(12.dp))
                            .padding(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CrPanelSubTab(
                            label = "My section",
                            selected = selectedSubTab == 0,
                            onClick = { selectedSubTab = 0 },
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        CrPanelSubTab(
                            label = "Letters",
                            selected = selectedSubTab == 1,
                            onClick = { selectedSubTab = 1 },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))
                }
            }

            when {
                isLoading && sectionSummary == null && requests.isEmpty() -> {
                    item(key = "cr_panel_loading") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 40.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(28.dp),
                                strokeWidth = 2.5.dp,
                                color = CrColors.Blue
                            )
                        }
                    }
                }
                errorMessage != null && sectionSummary == null && requests.isEmpty() -> {
                    item(key = "cr_panel_error") {
                        EduPassErrorState(
                            message = errorMessage,
                            onRetryClick = onRetryClick
                        )
                    }
                }
                selectedSubTab == 0 -> {
                    val summary = sectionSummary ?: CrSectionSummaryDto(
                        section_name = sectionLabel,
                        department_code = rawDept,
                        cr_count = crCount,
                        max_crs = maxCrs
                    )
                    crSectionRosterItems(
                        sectionSummary = summary,
                        showOnlyWithPermissions = showOnlyWithPermissions,
                        onFilterChange = { showOnlyWithPermissions = it }
                    )
                }
                else -> {
                    crRealLettersItems(
                        sectionLabel = sectionLabel,
                        requests = requests,
                        selectedStatus = selectedStatus,
                        onStatusSelected = { selectedStatus = it }
                    )
                }
            }
        }
    }
}

@Composable
private fun CrPanelSubTab(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .height(34.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(if (selected) CrColors.White else Color.Transparent)
            .clickable { onClick() }
            .padding(horizontal = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (selected) CrColors.Navy else CrColors.Slate,
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Preview(showBackground = true, showSystemUi = true, device = "spec:width=390dp,height=844dp,dpi=420")
@Composable
fun CrPanelScreenPreview() {
    EduPassTheme {
        CrPanelScreen(
            isCr = true,
            fallbackDepartmentCode = "CSE",
            fallbackSectionName = "CSE-G",
            onBackClick = {}
        )
    }
}
