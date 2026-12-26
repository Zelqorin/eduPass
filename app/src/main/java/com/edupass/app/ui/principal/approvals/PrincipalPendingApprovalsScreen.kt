package com.edupass.app.ui.principal.approvals

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.edupass.app.R
import com.edupass.app.ui.theme.EduPassBlue
import com.edupass.app.ui.theme.EduPassCardBorder
import com.edupass.app.ui.theme.EduPassNavy
import com.edupass.app.ui.theme.EduPassScreenBg
import com.edupass.app.ui.theme.EduPassTextSecondary
import com.edupass.app.ui.theme.EduPassTheme
import com.edupass.app.ui.theme.EduPassWhite

// ---------------------------------------------------------------------------
// Data Models
// ---------------------------------------------------------------------------

enum class ApprovalCategoryFilter(val label: String) {
    ALL("All"),
    NORMAL("Normal"),
    INTERNSHIP("Internship"),
    MEDICAL("Medical")
}

data class PendingApprovalItem(
    val id: String,
    val studentName: String,
    val initials: String,
    val subtitle: String,
    val category: ApprovalCategoryFilter,
    val note: String
)

// ---------------------------------------------------------------------------
// Main Screen Composable
// ---------------------------------------------------------------------------

@Composable
fun PrincipalPendingApprovalsScreen(
    modifier: Modifier = Modifier,
    onRequestClick: (String) -> Unit = {}
) {
    var selectedFilter by rememberSaveable { mutableStateOf(ApprovalCategoryFilter.ALL) }

    // Sample request cards matching the reference design
    val sampleRequests = remember {
        listOf(
            PendingApprovalItem(
                id = "REQ-001",
                studentName = "Riya Shah",
                initials = "RS",
                subtitle = "Workshop · 19 Jun",
                category = ApprovalCategoryFilter.NORMAL,
                note = "Normal permission goes to digital pass after HOD approval."
            ),
            PendingApprovalItem(
                id = "REQ-002",
                studentName = "Arjun Kumar",
                initials = "AK",
                subtitle = "Internship · 18 Jun",
                category = ApprovalCategoryFilter.INTERNSHIP,
                note = "Internship continues to Principal after HOD approval."
            ),
            PendingApprovalItem(
                id = "REQ-003",
                studentName = "Meera Iyer",
                initials = "MI",
                subtitle = "Medical · 18 Jun",
                category = ApprovalCategoryFilter.MEDICAL,
                note = "Normal permission goes to digital pass after HOD approval."
            )
        )
    }

    // Filter requests according to user selection
    val displayedRequests = remember(selectedFilter) {
        if (selectedFilter == ApprovalCategoryFilter.ALL) {
            sampleRequests
        } else {
            sampleRequests.filter { it.category == selectedFilter }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(EduPassScreenBg)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.Start
    ) {
        // 1. Top Header: Logo, App Name, Principal Role
        PrincipalHeader()

        Spacer(modifier = Modifier.height(24.dp))

        // 2. Eyebrow, Title & Subtitle
        Text(
            text = "PRINCIPAL WORKSPACE",
            color = EduPassTextSecondary,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.8.sp
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Pending approvals",
            color = EduPassNavy,
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.5).sp
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Requests waiting for HOD decision",
            color = EduPassTextSecondary,
            fontSize = 14.sp,
            fontWeight = FontWeight.Normal
        )

        Spacer(modifier = Modifier.height(20.dp))

        // 3. Category Filter Chips (All, Normal, Internship, Medical)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ApprovalCategoryFilter.entries.forEach { filter ->
                FilterChip(
                    filter = filter,
                    isSelected = selectedFilter == filter,
                    onClick = { selectedFilter = filter }
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // 4. Approval Queue Header Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(
                    imageVector = ApprovalIcons.ListIcon,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Approval queue",
                    color = EduPassNavy,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            // Count Badge: "6 requests"
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Color(0xFFEBF3FE))
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "6 requests",
                    color = EduPassBlue,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // 5. Request Cards List
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            displayedRequests.forEach { request ->
                PendingApprovalCard(
                    request = request,
                    onClick = { onRequestClick(request.id) }
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}

// ---------------------------------------------------------------------------
// Header Component
// ---------------------------------------------------------------------------

@Composable
private fun PrincipalHeader() {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Image(
                painter = painterResource(id = R.drawable.ic_edupass_logo),
                contentDescription = "VIIT Crest",
                modifier = Modifier.size(36.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = "EduPass",
                color = EduPassNavy,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Text(
            text = "Principal",
            color = EduPassTextSecondary,
            fontSize = 14.5.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

// ---------------------------------------------------------------------------
// Filter Chip Component
// ---------------------------------------------------------------------------

@Composable
private fun FilterChip(
    filter: ApprovalCategoryFilter,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val bgColor = if (isSelected) EduPassWhite else Color(0xFFF1F5F9)
    val borderModifier = if (isSelected) {
        Modifier.border(1.5.dp, EduPassBlue, RoundedCornerShape(12.dp))
    } else {
        Modifier.border(1.dp, EduPassCardBorder, RoundedCornerShape(12.dp))
    }

    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(bgColor)
            .then(borderModifier)
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = filter.label,
            color = if (isSelected) EduPassNavy else EduPassNavy.copy(alpha = 0.85f),
            fontSize = 13.5.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
        )
    }
}

// ---------------------------------------------------------------------------
// Pending Approval Card
// ---------------------------------------------------------------------------

@Composable
private fun PendingApprovalCard(
    request: PendingApprovalItem,
    onClick: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = EduPassWhite),
        border = BorderStroke(1.dp, EduPassCardBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp)
        ) {
            // Student Initials, Name & Permission Info
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFEBF3FE)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = request.initials,
                        color = EduPassBlue,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.width(14.dp))

                Column {
                    Text(
                        text = request.studentName,
                        color = EduPassNavy,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = request.subtitle,
                        color = EduPassTextSecondary,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Normal
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Yellow Status Banner: "Needs your approval" with Chevron
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFFFEF3C7))
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Image(
                            imageVector = ApprovalIcons.CheckCircleAmber,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Needs your approval",
                            color = Color(0xFFB45309),
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Image(
                        imageVector = ApprovalIcons.ChevronRightAmber,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Mint Status Badge: "Faculty approved"
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Color(0xFFDCFCE7))
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Image(
                        imageVector = ApprovalIcons.CheckmarkTeal,
                        contentDescription = null,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Faculty approved",
                        color = Color(0xFF0F766E),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Explanatory Note
            Text(
                text = request.note,
                color = EduPassTextSecondary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Normal,
                lineHeight = 18.sp
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Standalone Vector Icons
// ---------------------------------------------------------------------------

private object ApprovalIcons {
    val ListIcon: ImageVector = ImageVector.Builder(
        name = "ListIcon",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).path(
        stroke = SolidColor(EduPassBlue),
        strokeLineWidth = 2f
    ) {
        moveTo(4f, 6f)
        lineTo(6f, 6f)
        moveTo(9f, 6f)
        lineTo(20f, 6f)
        moveTo(4f, 12f)
        lineTo(6f, 12f)
        moveTo(9f, 12f)
        lineTo(20f, 12f)
        moveTo(4f, 18f)
        lineTo(6f, 18f)
        moveTo(9f, 18f)
        lineTo(20f, 18f)
    }.build()

    val CheckCircleAmber: ImageVector = ImageVector.Builder(
        name = "CheckCircleAmber",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).path(
        stroke = SolidColor(Color(0xFFB45309)),
        strokeLineWidth = 2f
    ) {
        moveTo(12f, 21f)
        curveTo(16.97f, 21f, 21f, 16.97f, 21f, 12f)
        curveTo(21f, 7.03f, 16.97f, 3f, 12f, 3f)
        curveTo(7.03f, 3f, 3f, 7.03f, 3f, 12f)
        curveTo(3f, 16.97f, 7.03f, 21f, 12f, 21f)
        close()
        moveTo(8f, 12f)
        lineTo(11f, 15f)
        lineTo(16f, 9f)
    }.build()

    val ChevronRightAmber: ImageVector = ImageVector.Builder(
        name = "ChevronRightAmber",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).path(
        stroke = SolidColor(Color(0xFFB45309)),
        strokeLineWidth = 2.2f
    ) {
        moveTo(9f, 6f)
        lineTo(15f, 12f)
        lineTo(9f, 18f)
    }.build()

    val CheckmarkTeal: ImageVector = ImageVector.Builder(
        name = "CheckmarkTeal",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).path(
        stroke = SolidColor(Color(0xFF0F766E)),
        strokeLineWidth = 2.4f
    ) {
        moveTo(4f, 12f)
        lineTo(9f, 17f)
        lineTo(20f, 6f)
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
fun PrincipalPendingApprovalsScreenPreview() {
    EduPassTheme {
        PrincipalPendingApprovalsScreen()
    }
}