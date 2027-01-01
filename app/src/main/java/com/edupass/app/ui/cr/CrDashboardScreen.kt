package com.edupass.app.ui.cr

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.edupass.app.ui.shared.CrAssignmentStore
import com.edupass.app.ui.shared.CrPermissionRecord
import com.edupass.app.ui.shared.CrPermissionStatus
import com.edupass.app.ui.components.EduPassTopHeader
import com.edupass.app.ui.components.timeBasedGreeting
import com.edupass.app.ui.theme.EduPassTheme

/**
 * CR Home screen aligned directly with StudentDashboardScreen's visual layout,
 * spacing, card shapes, typography hierarchy, and bottom navigation bar.
 * Strictly view-only for student permissions.
 */
@Composable
fun CrDashboardScreen(
    modifier: Modifier = Modifier,
    sectionLetter: String = CrAssignmentStore.DEFAULT_SECTION,
    onNotificationClick: () -> Unit = {},
    onHomeTabClick: () -> Unit = {},
    onSectionsTabClick: () -> Unit = {},
    onLettersClick: () -> Unit = {},
    onSignOutClick: () -> Unit = {}
) {
    val sectionStudents = CrAssignmentStore.getStudentsForSection(sectionLetter)
    val sectionPermissions = CrAssignmentStore.getPermissionsForSection(sectionLetter)
    val crFirstName = CrAssignmentStore.getCrsForSection(sectionLetter)
        .firstOrNull()
        ?.name
        ?.substringBefore(" ")
        ?: sectionStudents.firstOrNull()?.name?.substringBefore(" ")
        ?: "CR"
    val approvedCount = sectionPermissions.count { it.status == CrPermissionStatus.APPROVED }
    val pendingCount = sectionPermissions.count { it.status == CrPermissionStatus.PENDING }
    val studentsWithPermissionsCount = sectionPermissions
        .map { it.rollNumber }
        .distinct()
        .size

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = CrColors.Background,
        topBar = {
            EduPassTopHeader(
                showNotificationBell = false,
                trailingContent = { CrSignOutPill(onClick = onSignOutClick) }
            )
        },
        bottomBar = {
            CrBottomNavBar(
                selectedTabIndex = 0,
                onTabSelected = { index ->
                    when (index) {
                        0 -> onHomeTabClick()
                        1 -> onSectionsTabClick()
                        2 -> onLettersClick()
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = CrDimens.ScreenPadding, vertical = 12.dp)
        ) {
            Spacer(modifier = Modifier.height(20.dp))

            // 2. Greeting Section (mirrors StudentDashboardScreen)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "CR HOME",
                    color = CrColors.Slate,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.8.sp
                )
                CrViewOnlyPill()
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "${timeBasedGreeting()}, $crFirstName",
                color = CrColors.Navy,
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.5).sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "${CrAssignmentStore.DEFAULT_DEPARTMENT} \u00B7 Section $sectionLetter \u00B7 ${sectionStudents.size} students",
                color = CrColors.Slate,
                fontSize = 14.sp,
                fontWeight = FontWeight.Normal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(18.dp))

            // 3. Summary / Quick-Access Grid (mirrors Student's 3-tile 2-col grid)
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CrSummaryTile(
                        modifier = Modifier.weight(1f),
                        icon = CrIcons.People(CrColors.White),
                        title = "My section",
                        subtitle = "${CrAssignmentStore.DEFAULT_DEPARTMENT} \u00B7 $sectionLetter (${sectionStudents.size})",
                        containerColor = CrColors.Blue,
                        contentColor = CrColors.White,
                        onClick = onSectionsTabClick
                    )
                    CrSummaryTile(
                        modifier = Modifier.weight(1f),
                        icon = CrIcons.CheckBadge(CrColors.ApprovedText),
                        title = "Approved",
                        subtitle = "$approvedCount student${if (approvedCount != 1) "s" else ""}",
                        containerColor = CrColors.ApprovedBg,
                        contentColor = CrColors.ApprovedText,
                        onClick = onLettersClick
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CrSummaryTile(
                        modifier = Modifier.weight(1f),
                        icon = CrIcons.Clock(CrColors.PendingText),
                        title = "Pending",
                        subtitle = "$pendingCount request${if (pendingCount != 1) "s" else ""}",
                        containerColor = CrColors.PendingBg,
                        contentColor = CrColors.PendingText,
                        onClick = onLettersClick
                    )
                    CrSummaryTile(
                        modifier = Modifier.weight(1f),
                        icon = CrIcons.Document(Color(0xFF7B1FA2)),
                        title = "With passes",
                        subtitle = "$studentsWithPermissionsCount of ${sectionStudents.size} students",
                        containerColor = Color(0xFFF3E8FF),
                        contentColor = Color(0xFF7B1FA2),
                        onClick = onSectionsTabClick
                    )
                }
            }

            Spacer(modifier = Modifier.height(26.dp))

            // 4. Activity Section (mirrors Student's Recent requests)
            Text(
                text = "ACTIVITY",
                color = CrColors.Blue,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.8.sp
            )
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Student permissions",
                    color = CrColors.Navy,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "View all",
                    color = CrColors.Blue,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.clickable { onLettersClick() }
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (sectionPermissions.isEmpty()) {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = CrColors.White),
                    border = BorderStroke(1.dp, CrColors.Border),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp, horizontal = 16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No student permissions in Section $sectionLetter.",
                            color = CrColors.Slate,
                            fontSize = 13.5.sp
                        )
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    sectionPermissions.take(3).forEach { record ->
                        CrPermissionPreviewCard(record = record)
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // 5. Read-only info banner (mirrors Student's InfoNoteBanner)
            CrInfoNoteBanner(
                text = "View only \u00B7 Only faculty can approve, reject, or modify student permissions."
            )

            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

@Composable
private fun CrSummaryTile(
    modifier: Modifier = Modifier,
    icon: ImageVector,
    title: String,
    subtitle: String,
    containerColor: Color,
    contentColor: Color,
    onClick: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = modifier
            .height(108.dp)
            .clickable { onClick() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .background(contentColor.copy(alpha = 0.14f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
            }
            Column {
                Text(
                    text = title,
                    color = contentColor,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    color = contentColor.copy(alpha = 0.85f),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Normal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun CrPermissionPreviewCard(record: CrPermissionRecord) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = CrColors.White),
        border = BorderStroke(1.dp, CrColors.Border),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .background(record.status.badgeBg, RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    imageVector = CrIcons.Document(record.status.badgeText),
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = record.studentName,
                    color = CrColors.Navy,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${record.rollNumber} \u00B7 ${record.category}",
                    color = CrColors.Slate,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            CrBadge(
                text = record.status.label,
                background = record.status.badgeBg,
                foreground = record.status.badgeText
            )
        }
    }
}

@Preview(showBackground = true, showSystemUi = true, device = "spec:width=390dp,height=844dp,dpi=420")
@Composable
fun CrDashboardPreview() {
    EduPassTheme { CrDashboardScreen() }
}
