package com.edupass.app.ui.cr

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.edupass.app.R
import com.edupass.app.ui.components.EduPassBottomNavBar
import com.edupass.app.ui.components.EduPassNavItem
import com.edupass.app.ui.components.SharedNavIcons
import com.edupass.app.ui.theme.EduPassBlue
import com.edupass.app.ui.theme.EduPassCardBorder
import com.edupass.app.ui.theme.EduPassInfoBg
import com.edupass.app.ui.theme.EduPassInfoBorder
import com.edupass.app.ui.theme.EduPassNavy
import com.edupass.app.ui.theme.EduPassRed
import com.edupass.app.ui.theme.EduPassScreenBg
import com.edupass.app.ui.theme.EduPassTextMuted
import com.edupass.app.ui.theme.EduPassTextSecondary
import com.edupass.app.ui.theme.EduPassWhite

/**
 * CR palette mirrors the Student dashboard tokens from ui.theme so CR screens
 * share the exact same surface, border, typography, and accent feel.
 */
object CrColors {
    val Background = EduPassScreenBg
    val White = EduPassWhite
    val Navy = EduPassNavy
    val Blue = EduPassBlue
    val Slate = EduPassTextSecondary
    val Muted = EduPassTextMuted
    val Border = EduPassCardBorder
    val InfoBg = EduPassInfoBg
    val InfoBorder = EduPassInfoBorder
    val Red = EduPassRed
    val RedSoft = Color(0xFFFEF2F2)
    val RedBorder = Color(0xFFFECACA)

    val ApprovedBg = Color(0xFFE8F5E9)
    val ApprovedText = Color(0xFF2E7D32)
    val PendingBg = Color(0xFFFEF3C7)
    val PendingText = Color(0xFFB45309)
    val RejectedBg = Color(0xFFFEE2E2)
    val RejectedText = Color(0xFFB91C1C)
    val NeutralSoft = Color(0xFFF1F5F9)
}

object CrDimens {
    val ScreenPadding = 20.dp
}

data class CrStudent(
    val name: String,
    val rollNumber: String,
    val status: String
)

/**
 * Student-style top header for CR screens.
 * When [onSignOutClick] is provided (Home screen), pins a high-contrast "Sign out"
 * pill (icon + label) to the top-right without crowding the logo or title.
 */
@Composable
fun CrTopHeader(
    modifier: Modifier = Modifier,
    onSignOutClick: (() -> Unit)? = null
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Image(
                painter = painterResource(id = R.drawable.ic_edupass_logo),
                contentDescription = "EduPass Logo",
                modifier = Modifier.size(36.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = "EduPass",
                color = CrColors.Navy,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(modifier = Modifier.width(10.dp))

        if (onSignOutClick != null) {
            CrSignOutPill(onClick = onSignOutClick)
        } else {
            CrViewOnlyPill()
        }
    }
}

/**
 * High-contrast "Sign out" button pinned top-right of CR Home header.
 * Shows both exit icon and explicit "Sign out" text with 38dp touch target.
 */
@Composable
fun CrSignOutPill(onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = CrColors.RedSoft,
        border = BorderStroke(1.dp, CrColors.RedBorder),
        modifier = Modifier
            .height(38.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable { onClick() }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Image(
                imageVector = CrIcons.Logout(CrColors.Red),
                contentDescription = "Sign out",
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "Sign out",
                color = CrColors.Red,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
    }
}

@Composable
fun CrViewOnlyPill(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .background(CrColors.InfoBg, CircleShape)
            .border(1.dp, CrColors.InfoBorder, CircleShape)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Image(
                imageVector = CrIcons.Eye(CrColors.Blue),
                contentDescription = null,
                modifier = Modifier.size(13.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = "View only",
                color = CrColors.Blue,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
    }
}

/**
 * Reuses the Student dashboard's shared EduPassBottomNavBar with strictly 3 tabs
 * in exact order: Home, My section, Letters (no Profile tab).
 */
@Composable
fun CrBottomNavBar(
    selectedTabIndex: Int,
    onTabSelected: (Int) -> Unit
) {
    EduPassBottomNavBar(
        items = listOf(
            EduPassNavItem(
                label = "Home",
                icon = SharedNavIcons.NavHome(
                    if (selectedTabIndex == 0) CrColors.Blue else CrColors.Muted
                ),
                isSelected = selectedTabIndex == 0,
                onClick = { onTabSelected(0) }
            ),
            EduPassNavItem(
                label = "My section",
                icon = SharedNavIcons.NavSections(
                    if (selectedTabIndex == 1) CrColors.Blue else CrColors.Muted
                ),
                isSelected = selectedTabIndex == 1,
                onClick = { onTabSelected(1) }
            ),
            EduPassNavItem(
                label = "Letters",
                icon = SharedNavIcons.NavRequests(
                    if (selectedTabIndex == 2) CrColors.Blue else CrColors.Muted
                ),
                isSelected = selectedTabIndex == 2,
                onClick = { onTabSelected(2) }
            )
        )
    )
}

@Composable
fun CrBadge(
    text: String,
    background: Color,
    foreground: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .background(background, CircleShape)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = foreground,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}

/**
 * Matches StudentDashboardScreen's InfoNoteBanner styling.
 */
@Composable
fun CrInfoNoteBanner(
    text: String,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(CrColors.InfoBg, RoundedCornerShape(14.dp))
            .border(1.dp, CrColors.InfoBorder, RoundedCornerShape(14.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(18.dp)
                    .border(1.2.dp, CrColors.Blue, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "i",
                    color = CrColors.Blue,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = text,
                color = CrColors.Slate,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Normal,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

object CrIcons {
    private fun line(
        name: String,
        color: Color,
        stroke: Float = 1.8f,
        builder: androidx.compose.ui.graphics.vector.PathBuilder.() -> Unit
    ): ImageVector {
        val vector = ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        )
        vector.path(
            stroke = SolidColor(color),
            strokeLineWidth = stroke,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
            pathBuilder = builder
        )
        return vector.build()
    }

    fun Logout(color: Color = CrColors.Red) = line("Logout", color) {
        moveTo(10f, 4f); lineTo(4.5f, 4f); lineTo(4.5f, 20f); lineTo(10f, 20f)
        moveTo(9f, 12f); lineTo(20f, 12f)
        moveTo(16f, 8f); lineTo(20f, 12f); lineTo(16f, 16f)
    }

    fun Eye(color: Color = CrColors.Blue) = line("Eye", color) {
        moveTo(2.5f, 12f)
        curveTo(5f, 7.2f, 8.2f, 5f, 12f, 5f)
        curveTo(15.8f, 5f, 19f, 7.2f, 21.5f, 12f)
        curveTo(19f, 16.8f, 15.8f, 19f, 12f, 19f)
        curveTo(8.2f, 19f, 5f, 16.8f, 2.5f, 12f); close()
        moveTo(12f, 14.6f)
        curveTo(13.44f, 14.6f, 14.6f, 13.44f, 14.6f, 12f)
        curveTo(14.6f, 10.56f, 13.44f, 9.4f, 12f, 9.4f)
        curveTo(10.56f, 9.4f, 9.4f, 10.56f, 9.4f, 12f)
        curveTo(9.4f, 13.44f, 10.56f, 14.6f, 12f, 14.6f); close()
    }

    fun People(color: Color = CrColors.White) = line("People", color) {
        moveTo(9f, 11f)
        curveTo(10.66f, 11f, 12f, 9.66f, 12f, 8f)
        curveTo(12f, 6.34f, 10.66f, 5f, 9f, 5f)
        curveTo(7.34f, 5f, 6f, 6.34f, 6f, 8f)
        curveTo(6f, 9.66f, 7.34f, 11f, 9f, 11f); close()
        moveTo(17f, 11f)
        curveTo(18.1f, 11f, 19f, 10.1f, 19f, 9f)
        curveTo(19f, 7.9f, 18.1f, 7f, 17f, 7f)
        moveTo(3.5f, 19f)
        curveTo(3.5f, 15.9f, 6f, 14f, 9f, 14f)
        curveTo(12f, 14f, 14.5f, 15.9f, 14.5f, 19f)
        moveTo(16.5f, 14.3f)
        curveTo(19f, 14.7f, 20.5f, 16.4f, 20.5f, 18.6f)
    }

    fun CheckBadge(color: Color = CrColors.ApprovedText) = line("CheckBadge", color) {
        moveTo(6f, 4f); lineTo(18f, 4f)
        curveTo(19.1f, 4f, 20f, 4.9f, 20f, 6f); lineTo(20f, 18f)
        curveTo(20f, 19.1f, 19.1f, 20f, 18f, 20f); lineTo(6f, 20f)
        curveTo(4.9f, 20f, 4f, 19.1f, 4f, 18f); lineTo(4f, 6f)
        curveTo(4f, 4.9f, 4.9f, 4f, 6f, 4f); close()
        moveTo(8f, 12f); lineTo(11f, 15f); lineTo(16f, 9f)
    }

    fun Clock(color: Color = CrColors.PendingText) = line("Clock", color) {
        moveTo(12f, 21f)
        curveTo(16.97f, 21f, 21f, 16.97f, 21f, 12f)
        curveTo(21f, 7.03f, 16.97f, 3f, 12f, 3f)
        curveTo(7.03f, 3f, 3f, 7.03f, 3f, 12f)
        curveTo(3f, 16.97f, 7.03f, 21f, 12f, 21f); close()
        moveTo(12f, 7f); lineTo(12f, 12f); lineTo(16f, 14f)
    }

    fun User(color: Color = CrColors.Slate) = line("User", color) {
        moveTo(12f, 11f)
        curveTo(13.65f, 11f, 15f, 9.65f, 15f, 8f)
        curveTo(15f, 6.35f, 13.65f, 5f, 12f, 5f)
        curveTo(10.35f, 5f, 9f, 6.35f, 9f, 8f)
        curveTo(9f, 9.65f, 10.35f, 11f, 12f, 11f); close()
        moveTo(5f, 19f)
        curveTo(5f, 15.7f, 8.1f, 14f, 12f, 14f)
        curveTo(15.9f, 14f, 19f, 15.7f, 19f, 19f)
    }

    fun Document(color: Color = CrColors.Blue) = line("Document", color) {
        moveTo(6f, 3.5f); lineTo(14f, 3.5f); lineTo(19f, 8.5f)
        lineTo(19f, 20.5f); lineTo(6f, 20.5f); close()
        moveTo(14f, 3.5f); lineTo(14f, 8.5f); lineTo(19f, 8.5f)
        moveTo(9f, 12f); lineTo(16f, 12f)
        moveTo(9f, 15.5f); lineTo(16f, 15.5f)
    }

    fun Pin(color: Color = CrColors.Slate) = line("Pin", color) {
        moveTo(12f, 21f)
        curveTo(12f, 21f, 19f, 14.6f, 19f, 9.6f)
        curveTo(19f, 5.7f, 15.9f, 3f, 12f, 3f)
        curveTo(8.1f, 3f, 5f, 5.7f, 5f, 9.6f)
        curveTo(5f, 14.6f, 12f, 21f, 12f, 21f); close()
        moveTo(12f, 12f)
        curveTo(13.1f, 12f, 14f, 11.1f, 14f, 10f)
        curveTo(14f, 8.9f, 13.1f, 8f, 12f, 8f)
        curveTo(10.9f, 8f, 10f, 8.9f, 10f, 10f)
        curveTo(10f, 11.1f, 10.9f, 12f, 12f, 12f); close()
    }
}
