package com.edupass.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarVisuals
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.edupass.app.R
import com.edupass.app.ui.theme.EduPassBlue
import com.edupass.app.ui.theme.EduPassCardBorder
import com.edupass.app.ui.theme.EduPassDimens
import com.edupass.app.ui.theme.EduPassError
import com.edupass.app.ui.theme.EduPassErrorSoft
import com.edupass.app.ui.theme.EduPassInfoBg
import com.edupass.app.ui.theme.EduPassInfoBorder
import com.edupass.app.ui.theme.EduPassNavy
import com.edupass.app.ui.theme.EduPassNeutralSoft
import com.edupass.app.ui.theme.EduPassRed
import com.edupass.app.ui.theme.EduPassScreenBg
import com.edupass.app.ui.theme.EduPassSuccess
import com.edupass.app.ui.theme.EduPassSuccessSoft
import com.edupass.app.ui.theme.EduPassTeal
import com.edupass.app.ui.theme.EduPassTealSoft
import com.edupass.app.ui.theme.EduPassTextMuted
import com.edupass.app.ui.theme.EduPassTextSecondary
import com.edupass.app.ui.theme.EduPassWarning
import com.edupass.app.ui.theme.EduPassWarningSoft
import com.edupass.app.ui.theme.EduPassWhite

data class EduPassNavItem(
    val label: String,
    val icon: ImageVector,
    val isSelected: Boolean,
    val onClick: () -> Unit
)

/**
 * Provides the authenticated user's current unread notification count to every
 * [EduPassTopHeader] bell icon without manually threading props through each screen.
 */
val LocalUnreadNotificationCount = compositionLocalOf { 0 }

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
    containerColor: Color = EduPassInfoBg,
    showBackButton: Boolean = false,
    onBackClick: () -> Unit = {},
    showNotificationBell: Boolean = true,
    unreadNotificationCount: Int = LocalUnreadNotificationCount.current,
    trailingLabel: String? = null,
    trailingContent: (@Composable () -> Unit)? = null,
    onNotificationClick: () -> Unit = {}
) {
    val hasTrailingBell = trailingContent == null && trailingLabel.isNullOrBlank() && showNotificationBell
    val startPadding = if (showBackButton) 14.dp else EduPassDimens.ScreenPadding
    val endPadding = if (hasTrailingBell) 14.dp else EduPassDimens.ScreenPadding

    Surface(
        color = containerColor,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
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
                                border = BorderStroke(1.dp, EduPassInfoBorder),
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
                                    border = BorderStroke(1.dp, EduPassInfoBorder),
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
            HorizontalDivider(
                thickness = EduPassDimens.DividerThickness,
                color = EduPassInfoBorder
            )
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
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            HorizontalDivider(
                thickness = EduPassDimens.DividerThickness,
                color = EduPassCardBorder
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .selectableGroup()
                    .padding(horizontal = 6.dp),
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
                            .heightIn(min = 48.dp)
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
                            .padding(horizontal = 4.dp, vertical = 4.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(if (item.isSelected) EduPassInfoBg else Color.Transparent)
                                .padding(horizontal = 14.dp, vertical = 3.dp)
                        ) {
                            Image(
                                imageVector = item.icon,
                                contentDescription = null,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(2.dp))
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

// ---------------------------------------------------------------------------
// Shared Layout & State Primitives (Batch 1E)
// ---------------------------------------------------------------------------

/**
 * Semantic tone presets for [EduPassStatusBadge].
 *
 * Distinct tones preserve workflow status semantics without collapsing
 * `cancelled` into `rejected`/`expired` or `completed` into `approved`.
 */
enum class EduPassStatusTone(
    val background: Color,
    val content: Color
) {
    PENDING(EduPassWarningSoft, EduPassWarning),
    APPROVED(EduPassSuccessSoft, EduPassSuccess),
    COMPLETED(EduPassTealSoft, EduPassTeal),
    REJECTED(EduPassErrorSoft, EduPassError),
    CANCELLED(EduPassNeutralSoft, EduPassTextSecondary),
    EXPIRED(EduPassCardBorder, EduPassTextSecondary),
    INFO(EduPassInfoBg, EduPassBlue),
    NEUTRAL(EduPassNeutralSoft, EduPassTextSecondary);

    companion object {
        fun fromStatus(status: String): EduPassStatusTone = when (status.trim().lowercase()) {
            "pending", "awaiting", "in_review" -> PENDING
            "approved", "active", "issued" -> APPROVED
            "completed" -> COMPLETED
            "rejected", "denied" -> REJECTED
            "cancelled", "canceled" -> CANCELLED
            "expired" -> EXPIRED
            "info", "forwarded" -> INFO
            else -> NEUTRAL
        }
    }
}

/**
 * Consistent display label for backend permission request statuses.
 */
fun normalizedRequestStatusLabel(status: String): String = when (status.trim().lowercase()) {
    "pending", "awaiting", "in_review" -> "Pending"
    "approved" -> "Approved"
    "completed" -> "Completed"
    "rejected", "denied" -> "Rejected"
    "cancelled", "canceled" -> "Cancelled"
    "expired" -> "Expired"
    "active" -> "Active"
    "issued" -> "Issued"
    "forwarded" -> "Forwarded"
    else -> status.trim().replace("_", " ").replaceFirstChar { it.uppercase() }
}

/**
 * Semantic tone presets for [EduPassBanner].
 */
enum class EduPassBannerTone(
    val background: Color,
    val border: Color,
    val content: Color
) {
    INFO(EduPassInfoBg, EduPassInfoBorder, EduPassBlue),
    SUCCESS(EduPassSuccessSoft, EduPassSuccess.copy(alpha = 0.25f), EduPassSuccess),
    WARNING(EduPassWarningSoft, EduPassWarning.copy(alpha = 0.25f), EduPassWarning),
    ERROR(EduPassErrorSoft, EduPassError.copy(alpha = 0.25f), EduPassError)
}

/**
 * Standard horizontal divider aligned to the VignanPass card border token.
 */
@Composable
fun EduPassDivider(
    modifier: Modifier = Modifier,
    color: Color = EduPassCardBorder
) {
    HorizontalDivider(
        modifier = modifier,
        thickness = EduPassDimens.DividerThickness,
        color = color
    )
}

/**
 * Standard flat bordered content container used across VignanPass screens.
 */
@Composable
fun EduPassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(EduPassDimens.CardCornerRadius),
    containerColor: Color = EduPassWhite,
    borderColor: Color? = EduPassCardBorder,
    contentPadding: PaddingValues = PaddingValues(EduPassDimens.CardPadding),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val border = borderColor?.let { BorderStroke(EduPassDimens.DividerThickness, it) }
    val surfaceModifier = if (onClick != null) {
        modifier
            .fillMaxWidth()
            .clip(shape)
            .clickable(onClick = onClick)
    } else {
        modifier.fillMaxWidth()
    }
    Surface(
        modifier = surfaceModifier,
        shape = shape,
        color = containerColor,
        border = border,
        shadowElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(contentPadding),
            content = content
        )
    }
}

/**
 * Reusable section heading with optional eyebrow label, subtitle, leading content,
 * and trailing text action.
 */
@Composable
fun EduPassSectionHeading(
    title: String,
    modifier: Modifier = Modifier,
    eyebrow: String? = null,
    subtitle: String? = null,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null,
    leadingContent: (@Composable () -> Unit)? = null
) {
    Column(modifier = modifier.fillMaxWidth()) {
        if (!eyebrow.isNullOrBlank()) {
            Text(
                text = eyebrow.uppercase(),
                color = EduPassTextSecondary,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.8.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(EduPassDimens.TightSpacing))
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                if (leadingContent != null) {
                    leadingContent()
                    Spacer(modifier = Modifier.width(EduPassDimens.CompactSpacing))
                }
                Text(
                    text = title,
                    color = EduPassNavy,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.2).sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (!actionLabel.isNullOrBlank() && onActionClick != null) {
                TextButton(
                    onClick = onActionClick,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    modifier = Modifier.heightIn(min = EduPassDimens.MinTouchTarget)
                ) {
                    Text(
                        text = actionLabel,
                        color = EduPassBlue,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                }
            }
        }
        if (!subtitle.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                color = EduPassTextSecondary,
                fontSize = 13.sp,
                lineHeight = 18.sp
            )
        }
    }
}

/**
 * Consistent pill status badge supporting existing permission request statuses.
 */
@Composable
fun EduPassStatusBadge(
    label: String,
    tone: EduPassStatusTone,
    modifier: Modifier = Modifier
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .clip(CircleShape)
            .background(tone.background)
            .padding(horizontal = 12.dp, vertical = 5.dp)
    ) {
        Text(
            text = label,
            color = tone.content,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun EduPassStatusBadge(
    status: String,
    modifier: Modifier = Modifier,
    displayLabel: String = normalizedRequestStatusLabel(status)
) {
    EduPassStatusBadge(
        label = displayLabel,
        tone = EduPassStatusTone.fromStatus(status),
        modifier = modifier
    )
}

/**
 * Inline semantic banner for info, success, warning, and error messages with an
 * optional accessible trailing action (e.g. "Retry").
 */
@Composable
fun EduPassBanner(
    message: String,
    modifier: Modifier = Modifier,
    tone: EduPassBannerTone = EduPassBannerTone.INFO,
    title: String? = null,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(EduPassDimens.BannerCornerRadius),
        color = tone.background,
        border = BorderStroke(EduPassDimens.DividerThickness, tone.border)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                if (!title.isNullOrBlank()) {
                    Text(
                        text = title,
                        color = EduPassNavy,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                }
                Text(
                    text = message,
                    color = if (tone == EduPassBannerTone.INFO) EduPassNavy else tone.content,
                    fontSize = 13.sp,
                    lineHeight = 18.sp
                )
            }
            if (!actionLabel.isNullOrBlank() && onActionClick != null) {
                Spacer(modifier = Modifier.width(EduPassDimens.CompactSpacing))
                TextButton(
                    onClick = onActionClick,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier.heightIn(min = EduPassDimens.MinTouchTarget)
                ) {
                    Text(
                        text = actionLabel,
                        color = EduPassBlue,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

/**
 * Standard primary filled action button with optional inline loading spinner.
 */
@Composable
fun EduPassPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isLoading: Boolean = false,
    height: Dp = EduPassDimens.ButtonHeight,
    containerColor: Color = EduPassBlue,
    contentColor: Color = EduPassWhite
) {
    Button(
        onClick = onClick,
        enabled = enabled && !isLoading,
        modifier = modifier
            .fillMaxWidth()
            .height(height),
        shape = RoundedCornerShape(EduPassDimens.ControlCornerRadius),
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = contentColor
        ),
        elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp)
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                strokeWidth = 2.dp,
                color = contentColor
            )
        } else {
            Text(
                text = text,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Standard secondary outlined action button with configurable border and text colors.
 */
@Composable
fun EduPassSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    height: Dp = EduPassDimens.ButtonHeight,
    borderColor: Color = EduPassCardBorder,
    contentColor: Color = EduPassNavy
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .fillMaxWidth()
            .height(height),
        shape = RoundedCornerShape(EduPassDimens.ControlCornerRadius),
        border = BorderStroke(EduPassDimens.DividerThickness, borderColor),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = EduPassWhite,
            contentColor = contentColor
        )
    ) {
        Text(
            text = text,
            fontSize = 14.5.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Standard centered loading indicator with optional supporting message.
 */
@Composable
fun EduPassLoadingState(
    modifier: Modifier = Modifier,
    message: String? = null,
    verticalPadding: Dp = EduPassDimens.StateVerticalPadding
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = verticalPadding, horizontal = EduPassDimens.CardPaddingLarge),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        CircularProgressIndicator(
            modifier = Modifier.size(EduPassDimens.LoadingIndicatorSize),
            strokeWidth = EduPassDimens.LoadingStrokeWidth,
            color = EduPassBlue
        )
        if (!message.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(EduPassDimens.ComponentSpacing))
            Text(
                text = message,
                color = EduPassTextSecondary,
                fontSize = 13.5.sp,
                textAlign = TextAlign.Center
            )
        }
    }
}

/**
 * Standard bordered empty-state card with optional supporting message and action.
 */
@Composable
fun EduPassEmptyState(
    title: String,
    modifier: Modifier = Modifier,
    message: String? = null,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null
) {
    EduPassCard(
        modifier = modifier,
        contentPadding = PaddingValues(EduPassDimens.CardPaddingLarge)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = title,
                color = EduPassNavy,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            if (!message.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = message,
                    color = EduPassTextSecondary,
                    fontSize = 13.5.sp,
                    lineHeight = 19.sp,
                    textAlign = TextAlign.Center
                )
            }
            if (!actionLabel.isNullOrBlank() && onActionClick != null) {
                Spacer(modifier = Modifier.height(EduPassDimens.ItemSpacing))
                TextButton(
                    onClick = onActionClick,
                    modifier = Modifier.heightIn(min = EduPassDimens.MinTouchTarget)
                ) {
                    Text(
                        text = actionLabel,
                        color = EduPassBlue,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

/**
 * Standard error-state card with optional title and accessible retry button.
 */
@Composable
fun EduPassErrorState(
    message: String,
    modifier: Modifier = Modifier,
    title: String? = null,
    retryLabel: String = "Retry",
    onRetryClick: (() -> Unit)? = null
) {
    EduPassCard(
        modifier = modifier,
        contentPadding = PaddingValues(EduPassDimens.CardPaddingLarge)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (!title.isNullOrBlank()) {
                Text(
                    text = title,
                    color = EduPassNavy,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(6.dp))
            }
            Text(
                text = message,
                color = EduPassTextSecondary,
                fontSize = 14.sp,
                lineHeight = 20.sp,
                textAlign = TextAlign.Center
            )
            if (onRetryClick != null) {
                Spacer(modifier = Modifier.height(EduPassDimens.ComponentSpacing))
                TextButton(
                    onClick = onRetryClick,
                    modifier = Modifier.heightIn(min = EduPassDimens.MinTouchTarget)
                ) {
                    Text(
                        text = retryLabel,
                        color = EduPassBlue,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Shared Snackbar Feedback (Batch 1B)
// ---------------------------------------------------------------------------

/**
 * Semantic feedback tone for [EduPassSnackbarHost].
 */
enum class EduPassSnackbarTone(
    val containerColor: Color,
    val borderColor: Color,
    val iconColor: Color,
    val textColor: Color
) {
    SUCCESS(
        containerColor = EduPassSuccessSoft,
        borderColor = EduPassSuccess.copy(alpha = 0.35f),
        iconColor = EduPassSuccess,
        textColor = EduPassNavy
    ),
    ERROR(
        containerColor = EduPassErrorSoft,
        borderColor = EduPassError.copy(alpha = 0.35f),
        iconColor = EduPassError,
        textColor = EduPassNavy
    )
}

/**
 * Custom [SnackbarVisuals] carrying an [EduPassSnackbarTone].
 */
data class EduPassSnackbarVisuals(
    override val message: String,
    val tone: EduPassSnackbarTone = EduPassSnackbarTone.ERROR,
    override val actionLabel: String? = null,
    override val withDismissAction: Boolean = false,
    override val duration: SnackbarDuration = SnackbarDuration.Short
) : SnackbarVisuals

/**
 * Dismisses any active snackbar before showing the next one so rapid taps
 * never queue multiple snackbars for one validation attempt.
 */
suspend fun SnackbarHostState.showEduPassSnackbar(
    message: String,
    tone: EduPassSnackbarTone = EduPassSnackbarTone.ERROR,
    duration: SnackbarDuration = SnackbarDuration.Short
) {
    currentSnackbarData?.dismiss()
    showSnackbar(
        EduPassSnackbarVisuals(
            message = message,
            tone = tone,
            duration = duration
        )
    )
}

/**
 * Shared styled snackbar host matching VignanPass semantic feedback tokens:
 * - Success: green checkmark icon
 * - Error: red exclamation icon
 */
@Composable
fun EduPassSnackbarHost(
    hostState: SnackbarHostState,
    modifier: Modifier = Modifier
) {
    SnackbarHost(
        hostState = hostState,
        modifier = modifier
    ) { data ->
        val customVisuals = data.visuals as? EduPassSnackbarVisuals
        val tone = customVisuals?.tone ?: EduPassSnackbarTone.ERROR
        Surface(
            shape = RoundedCornerShape(EduPassDimens.ControlCornerRadius),
            color = tone.containerColor,
            border = BorderStroke(EduPassDimens.DividerThickness, tone.borderColor),
            shadowElevation = 2.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = EduPassDimens.ScreenPaddingCompact, vertical = 10.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(tone.iconColor.copy(alpha = 0.14f))
                ) {
                    Image(
                        imageVector = if (tone == EduPassSnackbarTone.SUCCESS) {
                            SnackbarIcons.check(tone.iconColor)
                        } else {
                            SnackbarIcons.exclamation(tone.iconColor)
                        },
                        contentDescription = null,
                        modifier = Modifier.size(14.dp)
                    )
                }
                Text(
                    text = data.visuals.message,
                    color = tone.textColor,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Medium,
                    lineHeight = 18.sp,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

private object SnackbarIcons {
    fun check(color: Color): ImageVector = ImageVector.Builder(
        name = "SnackbarCheck",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).path(
        stroke = SolidColor(color),
        strokeLineWidth = 2.6f
    ) {
        moveTo(5f, 12.5f)
        lineTo(10f, 17.5f)
        lineTo(19f, 7.5f)
    }.build()

    fun exclamation(color: Color): ImageVector = ImageVector.Builder(
        name = "SnackbarExclamation",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).path(
        stroke = SolidColor(color),
        strokeLineWidth = 2.6f
    ) {
        moveTo(12f, 5f)
        lineTo(12f, 13.5f)
        moveTo(12f, 18f)
        lineTo(12f, 18.6f)
    }.build()
}

/**
 * Returns a time-of-day greeting based on the device's local hour (0..23).
 * Uses "Greetings" at night instead of "Good night".
 */
fun timeBasedGreeting(hour: Int = java.time.LocalTime.now().hour): String = when (hour) {
    in 5..11 -> "Good morning"
    in 12..16 -> "Good afternoon"
    in 17..20 -> "Good evening"
    else -> "Greetings"
}