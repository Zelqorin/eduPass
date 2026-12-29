package com.edupass.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.edupass.app.R
import com.edupass.app.ui.theme.EduPassBlue
import com.edupass.app.ui.theme.EduPassCardBorder
import com.edupass.app.ui.theme.EduPassInfoBg
import com.edupass.app.ui.theme.EduPassNavy
import com.edupass.app.ui.theme.EduPassRed
import com.edupass.app.ui.theme.EduPassScreenBg
import com.edupass.app.ui.theme.EduPassTextMuted
import com.edupass.app.ui.theme.EduPassTextSecondary
import com.edupass.app.ui.theme.EduPassWhite

data class EduPassNavItem(
    val label: String,
    val icon: ImageVector,
    val isSelected: Boolean,
    val onClick: () -> Unit
)

/**
 * Shared sticky top header component used across VignanPass screens.
 *
 * Features:
 * - Explicit opaque background ([containerColor]) with consistent status bar inset handling.
 * - Standardized brand title (defaults to "VignanPass"), optional subtitle, and logo.
 * - Optional back button and notification bell with minimum 48dp accessible touch targets
 *   while preserving compact 36dp visual button chips.
 * - Optional unread notification count badge ([unreadNotificationCount]).
 * - Supports custom trailing labels or composables ([trailingLabel], [trailingContent]).
 */
@Composable
fun EduPassTopHeader(
    modifier: Modifier = Modifier,
    title: String = "VignanPass",
    subtitle: String? = null,
    containerColor: Color = EduPassScreenBg,
    showBackButton: Boolean = false,
    onBackClick: () -> Unit = {},
    showNotificationBell: Boolean = true,
    unreadNotificationCount: Int = 0,
    trailingLabel: String? = null,
    trailingContent: (@Composable () -> Unit)? = null,
    onNotificationClick: () -> Unit = {}
) {
    val hasTrailingBell = trailingContent == null && trailingLabel.isNullOrBlank() && showNotificationBell
    val startPadding = if (showBackButton) 14.dp else 20.dp
    val endPadding = if (hasTrailingBell) 14.dp else 20.dp

    Surface(
        color = containerColor,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(start = startPadding, end = endPadding)
                .height(60.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                if (showBackButton) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(
                                role = Role.Button,
                                onClickLabel = "Navigate back",
                                onClick = onBackClick
                            )
                    ) {
                        Surface(
                            shape = RoundedCornerShape(11.dp),
                            color = EduPassWhite,
                            border = BorderStroke(1.dp, EduPassCardBorder),
                            modifier = Modifier.size(36.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Image(
                                    imageVector = SharedIcons.BackArrow,
                                    contentDescription = "Back",
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                }

                Image(
                    painter = painterResource(id = R.drawable.ic_edupass_logo),
                    contentDescription = "$title Logo",
                    modifier = Modifier.size(36.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = title,
                        color = EduPassNavy,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.2).sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!subtitle.isNullOrBlank()) {
                        Text(
                            text = subtitle,
                            color = EduPassTextSecondary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            when {
                trailingContent != null -> trailingContent()
                !trailingLabel.isNullOrBlank() -> Text(
                    text = trailingLabel,
                    color = EduPassNavy,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1
                )
                showNotificationBell -> {
                    val bellDescription = if (unreadNotificationCount > 0) {
                        "Notifications, $unreadNotificationCount unread"
                    } else {
                        "Notifications"
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(
                                role = Role.Button,
                                onClickLabel = "Open notifications",
                                onClick = onNotificationClick
                            )
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Surface(
                                shape = RoundedCornerShape(11.dp),
                                color = EduPassWhite,
                                border = BorderStroke(1.dp, EduPassCardBorder),
                                modifier = Modifier.size(36.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Image(
                                        imageVector = SharedIcons.NotificationBell,
                                        contentDescription = bellDescription,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            if (unreadNotificationCount > 0) {
                                val badgeText = if (unreadNotificationCount > 99) "99+" else unreadNotificationCount.toString()
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .offset(x = 4.dp, y = (-4).dp)
                                        .defaultMinSize(minWidth = 18.dp, minHeight = 18.dp)
                                        .clip(CircleShape)
                                        .background(EduPassRed)
                                        .padding(horizontal = 4.dp)
                                ) {
                                    Text(
                                        text = badgeText,
                                        color = EduPassWhite,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Shared configurable bottom navigation bar used across Student, CR, Faculty, HOD,
 * and Principal roles. Provides consistent icon sizing, typography, selected pill
 * indicator, subtle ripple feedback, minimum 48dp touch targets, and tab accessibility
 * semantics.
 */
@Composable
fun EduPassBottomNavBar(
    items: List<EduPassNavItem>,
    modifier: Modifier = Modifier
) {
    Surface(
        color = EduPassWhite,
        border = BorderStroke(1.dp, EduPassCardBorder),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .selectableGroup()
                .padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            items.forEach { item ->
                val color = if (item.isSelected) EduPassBlue else EduPassTextMuted
                val interactionSource = remember { MutableInteractionSource() }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 52.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .selectable(
                            selected = item.isSelected,
                            onClick = item.onClick,
                            role = Role.Tab,
                            interactionSource = interactionSource,
                            indication = ripple(
                                bounded = true,
                                color = EduPassBlue.copy(alpha = 0.2f)
                            )
                        )
                        .padding(horizontal = 4.dp, vertical = 6.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(if (item.isSelected) EduPassInfoBg else Color.Transparent)
                            .padding(horizontal = 14.dp, vertical = 4.dp)
                    ) {
                        Image(
                            imageVector = item.icon,
                            contentDescription = null,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = item.label,
                        color = color,
                        fontSize = 11.sp,
                        fontWeight = if (item.isSelected) FontWeight.SemiBold else FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/**
 * Convenience wrapper for the Student bottom navigation tabs.
 */
@Composable
fun EduPassBottomNavBar(
    selectedTabIndex: Int,
    onTabSelected: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    EduPassBottomNavBar(
        items = listOf(
            EduPassNavItem(
                label = "Home",
                icon = SharedNavIcons.NavHome(if (selectedTabIndex == 0) EduPassBlue else EduPassTextMuted),
                isSelected = selectedTabIndex == 0,
                onClick = { onTabSelected(0) }
            ),
            EduPassNavItem(
                label = "Requests",
                icon = SharedNavIcons.NavRequests(if (selectedTabIndex == 1) EduPassBlue else EduPassTextMuted),
                isSelected = selectedTabIndex == 1,
                onClick = { onTabSelected(1) }
            ),
            EduPassNavItem(
                label = "Passes",
                icon = SharedNavIcons.NavPasses(if (selectedTabIndex == 2) EduPassBlue else EduPassTextMuted),
                isSelected = selectedTabIndex == 2,
                onClick = { onTabSelected(2) }
            ),
            EduPassNavItem(
                label = "Profile",
                icon = SharedNavIcons.NavProfile(if (selectedTabIndex == 3) EduPassBlue else EduPassTextMuted),
                isSelected = selectedTabIndex == 3,
                onClick = { onTabSelected(3) }
            )
        ),
        modifier = modifier
    )
}

/**
 * Convenience wrapper for the 4 Principal navigation tabs.
 */
@Composable
fun PrincipalBottomNavBar(
    selectedTab: Int, // 0: Home, 1: My sections, 2: Live, 3: Profile
    onHomeClick: () -> Unit,
    onSectionsClick: () -> Unit,
    onLiveClick: () -> Unit,
    onProfileClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    EduPassBottomNavBar(
        items = listOf(
            EduPassNavItem(
                label = "Home",
                icon = SharedNavIcons.NavHome(if (selectedTab == 0) EduPassBlue else EduPassTextMuted),
                isSelected = selectedTab == 0,
                onClick = onHomeClick
            ),
            EduPassNavItem(
                label = "My sections",
                icon = SharedNavIcons.NavSections(if (selectedTab == 1) EduPassBlue else EduPassTextMuted),
                isSelected = selectedTab == 1,
                onClick = onSectionsClick
            ),
            EduPassNavItem(
                label = "Live",
                icon = SharedNavIcons.NavLive(if (selectedTab == 2) EduPassBlue else EduPassTextMuted),
                isSelected = selectedTab == 2,
                onClick = onLiveClick
            ),
            EduPassNavItem(
                label = "Profile",
                icon = SharedNavIcons.NavProfile(if (selectedTab == 3) EduPassBlue else EduPassTextMuted),
                isSelected = selectedTab == 3,
                onClick = onProfileClick
            )
        ),
        modifier = modifier
    )
}

object SharedIcons {
    val NotificationBell: ImageVector = ImageVector.Builder(
        name = "NotificationBell",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).path(
        stroke = SolidColor(EduPassNavy),
        strokeLineWidth = 1.8f
    ) {
        moveTo(18f, 8f)
        curveTo(18f, 5.79f, 16.21f, 4f, 14f, 4f)
        lineTo(10f, 4f)
        curveTo(7.79f, 4f, 6f, 5.79f, 6f, 8f)
        curveTo(6f, 13f, 4f, 15f, 4f, 17f)
        lineTo(20f, 17f)
        curveTo(20f, 15f, 18f, 13f, 18f, 8f)
        close()
        moveTo(10f, 19f)
        curveTo(10f, 20.1f, 10.9f, 21f, 12f, 21f)
        curveTo(13.1f, 21f, 14f, 20.1f, 14f, 19f)
    }.build()

    val BackArrow: ImageVector = ImageVector.Builder(
        name = "BackArrow",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).path(
        stroke = SolidColor(EduPassNavy),
        strokeLineWidth = 1.8f
    ) {
        moveTo(19f, 12f)
        lineTo(5f, 12f)
        moveTo(12f, 19f)
        lineTo(5f, 12f)
        lineTo(12f, 5f)
    }.build()
}

object SharedNavIcons {
    fun NavHome(color: Color): ImageVector = ImageVector.Builder(
        name = "NavHome",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).path(
        stroke = SolidColor(color),
        strokeLineWidth = 1.8f
    ) {
        moveTo(4f, 11f)
        lineTo(12f, 4f)
        lineTo(20f, 11f)
        lineTo(20f, 19f)
        curveTo(20f, 19.6f, 19.6f, 20f, 19f, 20f)
        lineTo(5f, 20f)
        curveTo(4.4f, 20f, 4f, 19.6f, 4f, 19f)
        close()
    }.build()

    fun NavRequests(color: Color): ImageVector = ImageVector.Builder(
        name = "NavRequests",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).path(
        stroke = SolidColor(color),
        strokeLineWidth = 1.8f
    ) {
        moveTo(8f, 4f)
        lineTo(16f, 4f)
        curveTo(17.1f, 4f, 18f, 4.9f, 18f, 6f)
        lineTo(18f, 18f)
        curveTo(18f, 19.1f, 17.1f, 20f, 16f, 20f)
        lineTo(8f, 20f)
        curveTo(6.9f, 20f, 6f, 19.1f, 6f, 18f)
        lineTo(6f, 6f)
        curveTo(6f, 4.9f, 6.9f, 4f, 8f, 4f)
        close()
        moveTo(9f, 9f)
        lineTo(15f, 9f)
        moveTo(9f, 13f)
        lineTo(15f, 13f)
    }.build()

    fun NavPasses(color: Color): ImageVector = ImageVector.Builder(
        name = "NavPasses",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).path(
        stroke = SolidColor(color),
        strokeLineWidth = 1.8f
    ) {
        moveTo(4f, 7f)
        curveTo(4f, 5.9f, 4.9f, 5f, 6f, 5f)
        lineTo(18f, 5f)
        curveTo(19.1f, 5f, 20f, 5.9f, 20f, 7f)
        lineTo(20f, 10f)
        curveTo(19f, 10f, 18f, 11f, 18f, 12f)
        curveTo(18f, 13f, 19f, 14f, 20f, 14f)
        lineTo(20f, 17f)
        curveTo(20f, 18.1f, 19.1f, 19f, 18f, 19f)
        lineTo(6f, 19f)
        curveTo(4.9f, 19f, 4f, 18.1f, 4f, 17f)
        lineTo(4f, 14f)
        curveTo(5f, 14f, 6f, 13f, 6f, 12f)
        curveTo(6f, 11f, 5f, 10f, 4f, 10f)
        close()
    }.build()

    fun NavSections(color: Color): ImageVector = ImageVector.Builder(
        name = "NavSections",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).path(
        stroke = SolidColor(color),
        strokeLineWidth = 1.8f
    ) {
        moveTo(7f, 4f)
        lineTo(17f, 4f)
        lineTo(17f, 19f)
        lineTo(7f, 19f)
        close()
        moveTo(10f, 8f)
        lineTo(14f, 8f)
        moveTo(10f, 12f)
        lineTo(14f, 12f)
    }.build()

    fun NavLive(color: Color): ImageVector = ImageVector.Builder(
        name = "NavLive",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).path(
        stroke = SolidColor(color),
        strokeLineWidth = 1.8f
    ) {
        moveTo(4f, 4f)
        lineTo(10f, 4f)
        lineTo(10f, 10f)
        lineTo(4f, 10f)
        close()
        moveTo(14f, 4f)
        lineTo(20f, 4f)
        lineTo(20f, 10f)
        lineTo(14f, 10f)
        close()
        moveTo(4f, 14f)
        lineTo(10f, 14f)
        lineTo(10f, 20f)
        lineTo(4f, 20f)
        close()
        moveTo(14f, 14f)
        lineTo(20f, 14f)
        lineTo(20f, 20f)
        lineTo(14f, 20f)
        close()
    }.build()

    fun NavProfile(color: Color): ImageVector = ImageVector.Builder(
        name = "NavProfile",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).path(
        stroke = SolidColor(color),
        strokeLineWidth = 1.8f
    ) {
        moveTo(12f, 11f)
        curveTo(13.65f, 11f, 15f, 9.65f, 15f, 8f)
        curveTo(15f, 6.35f, 13.65f, 5f, 12f, 5f)
        curveTo(10.35f, 5f, 9f, 6.35f, 9f, 8f)
        curveTo(9f, 9.65f, 10.35f, 11f, 12f, 11f)
        close()
        moveTo(5f, 19f)
        curveTo(5f, 15.7f, 8.1f, 14f, 12f, 14f)
        curveTo(15.9f, 14f, 19f, 15.7f, 19f, 19f)
    }.build()
}