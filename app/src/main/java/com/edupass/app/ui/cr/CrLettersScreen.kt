package com.edupass.app.ui.cr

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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.edupass.app.ui.faculty.FacultyFormatters
import com.edupass.app.ui.shared.CrAssignmentStore
import com.edupass.app.ui.shared.CrPermissionRecord
import com.edupass.app.ui.shared.CrPermissionStatus
import com.edupass.app.ui.components.EduPassTopHeader
import com.edupass.app.ui.theme.EduPassTheme

/**
 * Real-data read-only permission letters backed by GET /api/v1/cr/requests.
 * Displays strictly the 5 privacy-scoped fields permitted for CRs.
 */
fun LazyListScope.crRealLettersItems(
    sectionLabel: String,
    requests: List<CrRequestDto>,
    selectedStatus: String?,
    onStatusSelected: (String?) -> Unit
) {
    val filters = listOf(
        null to Triple("All", if (selectedStatus == null) CrColors.Blue else CrColors.White, if (selectedStatus == null) CrColors.White else CrColors.Navy),
        "pending" to Triple("Pending", CrColors.PendingBg, CrColors.PendingText),
        "approved" to Triple("Approved", CrColors.ApprovedBg, CrColors.ApprovedText),
        "rejected" to Triple("Rejected", CrColors.RejectedBg, CrColors.RejectedText),
        "expired" to Triple("Expired", Color(0xFFE2E8F0), Color(0xFF334155))
    )
    val filtered = if (selectedStatus == null) {
        requests
    } else {
        requests.filter { it.current_status.equals(selectedStatus, ignoreCase = true) }
    }

    item(key = "real_letters_filters_$sectionLabel") {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                filters.forEach { (statusKey, triple) ->
                    val (label, bg, fg) = triple
                    val isSelected = selectedStatus == statusKey
                    val borderColor = when {
                        isSelected && statusKey == null -> CrColors.Blue
                        isSelected -> fg
                        statusKey == null -> CrColors.Border
                        else -> bg
                    }
                    CrLetterFilterPill(
                        label = label,
                        bg = bg,
                        fg = fg,
                        borderColor = borderColor,
                        onClick = { onStatusSelected(if (isSelected && statusKey != null) null else statusKey) }
                    )
                }
            }
            Spacer(modifier = Modifier.height(2.dp))
        }
    }

    if (filtered.isEmpty()) {
        item(key = "real_letters_empty_$sectionLabel") {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = CrColors.White),
                border = BorderStroke(1.dp, CrColors.Border),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 28.dp, horizontal = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (requests.isEmpty()) {
                            "No permission letters in $sectionLabel."
                        } else {
                            "No permission letters match this filter."
                        },
                        color = CrColors.Slate,
                        fontSize = 14.sp
                    )
                }
            }
        }
    } else {
        items(
            items = filtered,
            key = { req -> "real_letter_${req.roll_number}_${req.permission_date}_${req.permission_type}" }
        ) { req ->
            CrRealLetterCard(request = req)
        }
    }

    item(key = "real_letters_footer_$sectionLabel") {
        Spacer(modifier = Modifier.height(2.dp))
        CrInfoNoteBanner(
            text = "View only \u00B7 Permission actions are restricted to faculty and HOD."
        )
    }
}

@Composable
private fun CrRealLetterCard(request: CrRequestDto) {
    val (statusLabel, badgeBg, badgeFg) = when (request.current_status.lowercase()) {
        "approved" -> Triple("Approved", CrColors.ApprovedBg, CrColors.ApprovedText)
        "pending" -> Triple("Pending", CrColors.PendingBg, CrColors.PendingText)
        "rejected" -> Triple("Rejected", CrColors.RejectedBg, CrColors.RejectedText)
        "expired" -> Triple("Expired", Color(0xFFE2E8F0), Color(0xFF334155))
        else -> Triple(request.current_status.replaceFirstChar { it.uppercase() }, CrColors.NeutralSoft, CrColors.Slate)
    }
    val dateText = FacultyFormatters.formatFullDate(request.permission_date)
    val timeText = FacultyFormatters.formatTime24h(request.permission_date)
    val displaySchedule = if (timeText.isNotBlank()) "$dateText \u00B7 $timeText" else dateText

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
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = request.permission_type.uppercase(),
                    color = CrColors.Slate,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.8.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                CrBadge(
                    text = statusLabel,
                    background = badgeBg,
                    foreground = badgeFg
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = request.student_name.ifBlank { "Student" },
                color = CrColors.Navy,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = request.roll_number,
                color = CrColors.Slate,
                fontSize = 12.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(
                    imageVector = CrIcons.Clock(CrColors.Slate),
                    contentDescription = null,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = displaySchedule,
                    color = CrColors.Slate,
                    fontSize = 12.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

/**
 * Reusable read-only permission letter items for embedding inside [CrPanelScreen]
 * or standalone previews. Strictly view-only — zero mutation actions.
 */
fun LazyListScope.crLettersItems(
    sectionLetter: String,
    selectedStatusName: String?,
    onStatusSelected: (String?) -> Unit
) {
    val allLetters = CrAssignmentStore.getPermissionsForSection(sectionLetter)
    val selectedStatus = selectedStatusName?.let { name ->
        CrPermissionStatus.entries.firstOrNull { it.name == name }
    }
    val filteredLetters = if (selectedStatus == null) {
        allLetters
    } else {
        allLetters.filter { it.status == selectedStatus }
    }

    item(key = "letters_filters_$sectionLetter") {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CrLetterFilterPill(
                    label = "All",
                    bg = if (selectedStatus == null) CrColors.Blue else CrColors.White,
                    fg = if (selectedStatus == null) CrColors.White else CrColors.Navy,
                    borderColor = if (selectedStatus == null) CrColors.Blue else CrColors.Border,
                    onClick = { onStatusSelected(null) }
                )
                CrPermissionStatus.entries.forEach { status ->
                    val isSelected = selectedStatus == status
                    CrLetterFilterPill(
                        label = status.label,
                        bg = status.badgeBg,
                        fg = status.badgeText,
                        borderColor = if (isSelected) status.badgeText else status.badgeBg,
                        onClick = {
                            onStatusSelected(if (isSelected) null else status.name)
                        }
                    )
                }
            }
            Spacer(modifier = Modifier.height(2.dp))
        }
    }

    if (filteredLetters.isEmpty()) {
        item(key = "letters_empty_$sectionLetter") {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = CrColors.White),
                border = BorderStroke(1.dp, CrColors.Border),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 28.dp, horizontal = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (allLetters.isEmpty()) {
                            "No permission letters in Section $sectionLetter."
                        } else {
                            "No permission letters match this filter."
                        },
                        color = CrColors.Slate,
                        fontSize = 14.sp
                    )
                }
            }
        }
    } else {
        items(
            items = filteredLetters,
            key = { letter -> "letter_${sectionLetter}_${letter.id}" }
        ) { letter ->
            CrLetterCard(record = letter)
        }
    }

    item(key = "letters_footer_$sectionLetter") {
        Spacer(modifier = Modifier.height(2.dp))
        CrInfoNoteBanner(
            text = "View only \u00B7 Permission actions are restricted to faculty and HOD."
        )
    }
}

/**
 * Standalone wrapper retained for previews and reuse.
 */
@Composable
fun CrLettersScreen(
    modifier: Modifier = Modifier,
    sectionLetter: String = CrAssignmentStore.DEFAULT_SECTION,
    onHomeTabClick: () -> Unit = {},
    onSectionsTabClick: () -> Unit = {},
    onLettersTabClick: () -> Unit = {}
) {
    val allLetters = CrAssignmentStore.getPermissionsForSection(sectionLetter)
    var selectedStatusName by rememberSaveable { mutableStateOf<String?>(null) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = CrColors.Background,
        topBar = {
            EduPassTopHeader(
                showNotificationBell = false,
                trailingContent = { CrViewOnlyPill() }
            )
        },
        bottomBar = {
            CrBottomNavBar(
                selectedTabIndex = 2,
                onTabSelected = { index ->
                    when (index) {
                        0 -> onHomeTabClick()
                        1 -> onSectionsTabClick()
                        2 -> onLettersTabClick()
                    }
                }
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
                bottom = 88.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "letters_header") {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Spacer(modifier = Modifier.height(22.dp))
                    Text(
                        text = "PERMISSION LETTERS",
                        color = CrColors.Slate,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.8.sp
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Letters",
                        color = CrColors.Navy,
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.5).sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${allLetters.size} student permission${if (allLetters.size != 1) "s" else ""} in ${CrAssignmentStore.DEFAULT_DEPARTMENT} \u00B7 Section $sectionLetter",
                        color = CrColors.Slate,
                        fontSize = 14.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                }
            }

            crLettersItems(
                sectionLetter = sectionLetter,
                selectedStatusName = selectedStatusName,
                onStatusSelected = { selectedStatusName = it }
            )
        }
    }
}

@Composable
private fun CrLetterFilterPill(
    label: String,
    bg: Color,
    fg: Color,
    borderColor: Color,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(bg)
            .border(1.5.dp, borderColor, CircleShape)
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = fg,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}

/**
 * Mirrors MyRequestsScreen's RequestCard layout while remaining strictly read-only.
 */
@Composable
private fun CrLetterCard(record: CrPermissionRecord) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = CrColors.White),
        border = BorderStroke(1.dp, CrColors.Border),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = record.category,
                    color = CrColors.Slate,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.8.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                CrBadge(
                    text = record.status.label,
                    background = record.status.badgeBg,
                    foreground = record.status.badgeText
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "${record.studentName} \u00B7 ${record.rollNumber}",
                color = CrColors.Navy,
                fontSize = 16.5.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = record.title,
                color = CrColors.Slate,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(
                    imageVector = CrIcons.Pin(CrColors.Slate),
                    contentDescription = null,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = record.destination,
                    color = CrColors.Slate,
                    fontSize = 12.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(
                    imageVector = CrIcons.Clock(CrColors.Slate),
                    contentDescription = null,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = record.dateTime,
                    color = CrColors.Slate,
                    fontSize = 12.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Preview(showBackground = true, showSystemUi = true, device = "spec:width=390dp,height=844dp,dpi=420")
@Composable
fun CrLettersPreview() {
    EduPassTheme { CrLettersScreen() }
}
