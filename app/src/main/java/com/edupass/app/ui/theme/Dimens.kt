package com.edupass.app.ui.theme

import androidx.compose.ui.unit.dp

/**
 * Shared spacing, sizing, and corner-radius design tokens for VignanPass.
 *
 * Centralizes layout metrics alongside [Color.kt], [Type.kt], and [Theme.kt]
 * without altering the existing brand palette or role-specific styling.
 */
object EduPassDimens {
    // Screen margins
    val ScreenPadding = 20.dp
    val ScreenPaddingCompact = 16.dp

    // Vertical & horizontal rhythm
    val SectionSpacing = 20.dp
    val SectionSpacingLarge = 24.dp
    val ItemSpacing = 14.dp
    val ComponentSpacing = 12.dp
    val CompactSpacing = 8.dp
    val TightSpacing = 4.dp

    // Cards & containers
    val CardPadding = 16.dp
    val CardPaddingLarge = 20.dp
    val CardCornerRadius = 18.dp
    val CardCornerRadiusLarge = 20.dp
    val BannerCornerRadius = 12.dp
    val ControlCornerRadius = 12.dp

    // Chrome & controls
    val DividerThickness = 1.dp
    val ButtonHeight = 50.dp
    val ButtonHeightCompact = 48.dp
    val MinTouchTarget = 48.dp

    // State indicators
    val LoadingIndicatorSize = 28.dp
    val LoadingStrokeWidth = 2.5.dp
    val StateVerticalPadding = 40.dp
}
