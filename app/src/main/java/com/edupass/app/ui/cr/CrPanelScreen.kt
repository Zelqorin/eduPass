package com.edupass.app.ui.cr

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.edupass.app.R
import com.edupass.app.ui.components.SharedIcons
import com.edupass.app.ui.faculty.FacultyColors
import com.edupass.app.ui.shared.CrAssignmentStore
import com.edupass.app.ui.shared.CrPermissionStatus
import com.edupass.app.ui.theme.EduPassTheme

/**
 * Embedded, strictly view-only CR Panel launched from Student Home when the logged-in
 * student is assigned as a CR in [CrAssignmentStore].
 *
 * Uses a single LazyColumn hosting an internal 2-tab switcher ("My section" | "Letters")
 * so it never clashes with the Student bottom navigation bar and never nests vertical scrolls.
 */
@Composable
fun CrPanelScreen(
    sectionLetter: String?,
    onBackClick: () -> Unit,
    onCrRevoked: () -> Unit = onBackClick,
    modifier: Modifier = Modifier
) {
    // Reactive safety: if CR status is revoked while this panel is open, return gracefully.
    if (sectionLetter == null) {
        LaunchedEffect(Unit) { onCrRevoked() }
        return
    }

    val students = CrAssignmentStore.getStudentsForSection(sectionLetter)
    val permissions = CrAssignmentStore.getPermissionsForSection(sectionLetter)
    val assignedCrsCount = CrAssignmentStore.getCrRollsForSection(sectionLetter).size
    val approvedCount = permissions.count { it.status == CrPermissionStatus.APPROVED }
    val pendingCount = permissions.count { it.status == CrPermissionStatus.PENDING }

    var selectedSubTab by rememberSaveable { mutableIntStateOf(0) } // 0 = My section, 1 = Letters
    var showOnlyWithPermissions by rememberSaveable { mutableStateOf(false) }
    var selectedStatusName by rememberSaveable { mutableStateOf<String?>(null) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = CrColors.Background
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .statusBarsPadding(),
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
                    // Clean top bar: Back button + EduPass logo + View-only badge (no Sign Out clutter)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(11.dp),
                                color = CrColors.White,
                                border = BorderStroke(1.dp, CrColors.Border),
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(11.dp))
                                    .clickable { onBackClick() }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Image(
                                        imageVector = SharedIcons.BackArrow,
                                        contentDescription = "Back to Student Home",
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Image(
                                painter = painterResource(id = R.drawable.ic_edupass_logo),
                                contentDescription = "EduPass Logo",
                                modifier = Modifier.size(32.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "CR Panel",
                                color = CrColors.Navy,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Spacer(modifier = Modifier.width(8.dp))
                        CrViewOnlyPill()
                    }

                    Spacer(modifier = Modifier.height(18.dp))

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
                                        text = "SECTION EXTENSION",
                                        color = CrColors.Slate,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        letterSpacing = 0.8.sp
                                    )
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Text(
                                        text = "${CrAssignmentStore.DEFAULT_DEPARTMENT} \u00B7 Section $sectionLetter",
                                        color = CrColors.Navy,
                                        fontSize = 22.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .background(FacultyColors.TealSoft, CircleShape)
                                        .padding(horizontal = 10.dp, vertical = 5.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "CR $assignedCrsCount/${CrAssignmentStore.MAX_CRS_PER_SECTION}",
                                        color = FacultyColors.TealDeep,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "${students.size} students \u00B7 $approvedCount approved \u00B7 $pendingCount pending",
                                color = CrColors.Slate,
                                fontSize = 13.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Contained 2-tab switcher (never clashes with Student bottom bar)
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

            if (selectedSubTab == 0) {
                crSectionRosterItems(
                    sectionLetter = sectionLetter,
                    showOnlyWithPermissions = showOnlyWithPermissions,
                    onFilterChange = { showOnlyWithPermissions = it }
                )
            } else {
                crLettersItems(
                    sectionLetter = sectionLetter,
                    selectedStatusName = selectedStatusName,
                    onStatusSelected = { selectedStatusName = it }
                )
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
        CrPanelScreen(sectionLetter = "B", onBackClick = {})
    }
}
