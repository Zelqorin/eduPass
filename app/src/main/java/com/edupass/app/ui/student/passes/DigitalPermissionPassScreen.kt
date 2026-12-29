package com.edupass.app.ui.student.passes

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.edupass.app.data.remote.dto.ActivePassDto
import com.edupass.app.ui.components.EduPassBottomNavBar
import com.edupass.app.ui.components.EduPassEmptyState
import com.edupass.app.ui.components.EduPassErrorState
import com.edupass.app.ui.components.EduPassLoadingState
import com.edupass.app.ui.components.EduPassTopHeader
import com.edupass.app.ui.student.permission.PermissionDateTimeFormatter
import com.edupass.app.ui.theme.EduPassBlue
import com.edupass.app.ui.theme.EduPassCardBorder
import com.edupass.app.ui.theme.EduPassDimens
import com.edupass.app.ui.theme.EduPassInfoBg
import com.edupass.app.ui.theme.EduPassNavy
import com.edupass.app.ui.theme.EduPassNeutralSoft
import com.edupass.app.ui.theme.EduPassScreenBg
import com.edupass.app.ui.theme.EduPassSuccess
import com.edupass.app.ui.theme.EduPassSuccessSoft
import com.edupass.app.ui.theme.EduPassTextSecondary
import com.edupass.app.ui.theme.EduPassTheme
import com.edupass.app.ui.theme.EduPassWhite
import java.time.Instant
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

// ---------------------------------------------------------------------------
// Data Models & Eligibility Helpers
// ---------------------------------------------------------------------------

data class DigitalPassData(
    val requestId: String = "",
    val permissionTitle: String = "",
    val statusText: String = "Approved",
    val authorizationId: String = "",
    val studentName: String = "",
    val studentId: String = "",
    val permissionType: String = "",
    val destination: String = "",
    val date: String = "",
    val validTime: String = ""
)

fun selectExactActivePass(
    passes: List<ActivePassDto>,
    selectedPassRequestId: String?
): ActivePassDto? {
    val requestedId = selectedPassRequestId?.trim()?.takeIf { it.isNotEmpty() }
    return if (requestedId != null) {
        passes.firstOrNull { it.request_id == requestedId }
    } else {
        passes.firstOrNull()
    }
}

/**
 * Returns whether [pass] is currently eligible to appear in the Active Passes tab:
 * - Has non-blank `request_id` and `pass_code`.
 * - Has not already completed both exit and re-entry scans.
 * - Has not passed its `valid_until` timestamp (when parseable).
 */
fun isPassCurrentlyActive(
    pass: ActivePassDto,
    now: Instant = Instant.now()
): Boolean {
    if (pass.request_id.isBlank() || pass.pass_code.isBlank()) return false
    if (!pass.entry_scanned_at.isNullOrBlank()) return false
    val validUntilInstant = parseInstantOrNull(pass.valid_until)
    if (validUntilInstant != null && validUntilInstant.isBefore(now)) return false
    return true
}

fun filterActivePasses(
    passes: List<ActivePassDto>,
    now: Instant = Instant.now()
): List<ActivePassDto> = passes.filter { isPassCurrentlyActive(it, now) }

fun activePassStatusLabel(pass: ActivePassDto): String = when {
    pass.exit_scanned_at.isNullOrBlank() -> "Active"
    pass.entry_scanned_at.isNullOrBlank() -> "Ongoing"
    else -> "Completed"
}

/**
 * Formats pass validity dates preserving start and end dates for multi-day passes.
 */
fun formatPassValidityDate(
    validFromIso: String,
    validUntilIso: String,
    zoneId: ZoneId = ZoneId.systemDefault()
): String {
    val start = parseOffsetOrNull(validFromIso)?.atZoneSameInstant(zoneId)?.toLocalDate()
        ?: return PermissionDateTimeFormatter.formatIsoDate(validFromIso)
    val end = parseOffsetOrNull(validUntilIso)?.atZoneSameInstant(zoneId)?.toLocalDate()
        ?: return PermissionDateTimeFormatter.formatDate(start)

    val fullDate = DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.getDefault())
    val dayMonth = DateTimeFormatter.ofPattern("dd MMM", Locale.getDefault())

    return when {
        start == end -> start.format(fullDate)
        start.year == end.year -> "${start.format(dayMonth)} \u2013 ${end.format(fullDate)}"
        else -> "${start.format(fullDate)} \u2013 ${end.format(fullDate)}"
    }
}

private fun parseOffsetOrNull(iso: String?): OffsetDateTime? {
    if (iso.isNullOrBlank()) return null
    return try {
        OffsetDateTime.parse(iso)
    } catch (_: Exception) {
        null
    }
}

private fun parseInstantOrNull(iso: String?): Instant? {
    if (iso.isNullOrBlank()) return null
    return try {
        OffsetDateTime.parse(iso).toInstant()
    } catch (_: Exception) {
        try {
            Instant.parse(iso)
        } catch (_: Exception) {
            null
        }
    }
}

// ---------------------------------------------------------------------------
// Active Passes Tab Screen (Direct Request List -> Digital Authorization)
// ---------------------------------------------------------------------------

@Composable
fun DigitalPermissionPassScreen(
    modifier: Modifier = Modifier,
    passes: List<ActivePassDto> = emptyList(),
    selectedPassRequestId: String? = null,
    onPassSelected: (String) -> Unit = {},
    isLoading: Boolean = false,
    errorMessage: String? = null,
    onRetryClick: () -> Unit = {},
    onBackClick: () -> Unit = {},
    onNotificationClick: () -> Unit = {},
    onViewDigitalPassClick: (String) -> Unit = {},
    onBottomNavTabSelected: (Int) -> Unit = {}
) {
    val eligiblePasses = remember(passes) { filterActivePasses(passes) }
    val listState = rememberLazyListState()
    val showStickyDivider by remember {
        derivedStateOf { listState.canScrollBackward }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = EduPassScreenBg,
        topBar = {
            EduPassTopHeader(
                onNotificationClick = onNotificationClick
            )
        },
        bottomBar = {
            EduPassBottomNavBar(
                selectedTabIndex = 2,
                onTabSelected = { index -> onBottomNavTabSelected(index) }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(EduPassScreenBg)
        ) {
            // Sticky Header Section consistent with MyRequestsScreen (Batch 1E)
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
                            text = "DIGITAL PASSES",
                            color = EduPassTextSecondary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.8.sp
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = "Active passes",
                            color = EduPassNavy,
                            fontSize = 26.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.4).sp
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Tap an active pass to open its QR authorization.",
                            color = EduPassTextSecondary,
                            fontSize = 13.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (showStickyDivider) {
                        HorizontalDivider(
                            thickness = EduPassDimens.DividerThickness,
                            color = EduPassCardBorder
                        )
                    }
                }
            }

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
                    isLoading && eligiblePasses.isEmpty() -> {
                        item(key = "loading") {
                            EduPassLoadingState(verticalPadding = 56.dp)
                        }
                    }
                    errorMessage != null && eligiblePasses.isEmpty() -> {
                        item(key = "error") {
                            EduPassErrorState(
                                message = errorMessage,
                                onRetryClick = onRetryClick
                            )
                        }
                    }
                    eligiblePasses.isEmpty() -> {
                        item(key = "empty") {
                            EduPassEmptyState(
                                title = "No active digital passes",
                                message = "You don't have any active digital passes right now. Approved and currently valid passes will appear here."
                            )
                        }
                    }
                    else -> {
                        items(
                            items = eligiblePasses,
                            key = { it.request_id }
                        ) { pass ->
                            ActivePassListCard(
                                pass = pass,
                                onClick = {
                                    onPassSelected(pass.request_id)
                                    onViewDigitalPassClick(pass.request_id)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ActivePassListCard(
    pass: ActivePassDto,
    onClick: () -> Unit
) {
    val destinationText = pass.destination?.trim()?.takeIf { it.isNotEmpty() }
        ?: pass.organization_name?.trim()?.takeIf { it.isNotEmpty() }
        ?: "Approved Destination"
    val statusLabel = activePassStatusLabel(pass)
    val isOngoing = statusLabel.equals("Ongoing", ignoreCase = true)
    val badgeBg = if (isOngoing) EduPassInfoBg else EduPassSuccessSoft
    val badgeText = if (isOngoing) EduPassBlue else EduPassSuccess

    val dateLine = remember(pass.valid_from, pass.valid_until) {
        formatPassValidityDate(pass.valid_from, pass.valid_until)
    }
    val timeLine = remember(pass.valid_from, pass.valid_until) {
        PermissionDateTimeFormatter.formatIsoTimeRange12h(pass.valid_from, pass.valid_until)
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
            // Top Row: Permission type + destination on left, circular arrow on right
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = pass.permission_type,
                        color = EduPassNavy,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Image(
                            imageVector = PassIcons.SmallPin,
                            contentDescription = null,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = destinationText,
                            color = EduPassTextSecondary,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.width(10.dp))

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(EduPassScreenBg)
                ) {
                    Image(
                        imageVector = PassIcons.ChevronRight,
                        contentDescription = null,
                        modifier = Modifier.size(13.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(9.dp))
            HorizontalDivider(thickness = 1.dp, color = EduPassNeutralSoft)
            Spacer(modifier = Modifier.height(9.dp))

            // Bottom Row: Validity date/time on left, Active/Ongoing badge on right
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
                        imageVector = PassIcons.SmallCalendar,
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
                        if (timeLine.isNotBlank()) {
                            Spacer(modifier = Modifier.height(1.dp))
                            Text(
                                text = timeLine,
                                color = EduPassTextSecondary,
                                fontSize = 11.5.sp,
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
                        .background(badgeBg)
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = statusLabel,
                        color = badgeText,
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

private object PassIcons {
    val ChevronRight: ImageVector = ImageVector.Builder(
        name = "PassChevronRight",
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

    val SmallPin: ImageVector = ImageVector.Builder(
        name = "PassSmallPin",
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

    val SmallCalendar: ImageVector = ImageVector.Builder(
        name = "PassSmallCalendar",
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
fun DigitalPermissionPassScreenPreview() {
    EduPassTheme {
        DigitalPermissionPassScreen()
    }
}
