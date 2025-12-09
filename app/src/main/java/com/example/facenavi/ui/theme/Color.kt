package com.example.facenavi.ui.theme

import androidx.compose.ui.graphics.Color

val Purple80 = Color(0xFFD0BCFF)
val PurpleGrey80 = Color(0xFFCCC2DC)
val Pink80 = Color(0xFFEFB8C8)

val Purple40 = Color(0xFF6650a4)
val PurpleGrey40 = Color(0xFF625b71)
val Pink40 = Color(0xFF7D5260)

// ============================================
// iOS-style Shared Accent Colors
// ============================================
object IOSColors {
    val Blue = Color(0xFF007AFF)            // iOS Blue - primary actions
    val Green = Color(0xFF34C759)           // iOS Green - success/enabled
    val Red = Color(0xFFFF3B30)             // iOS Red - destructive/error
    val Orange = Color(0xFFFF9F0A)          // iOS Orange - warning/experimental
    val Yellow = Color(0xFFFFD60A)          // iOS Yellow
    val Cyan = Color(0xFF64D2FF)            // iOS Cyan
    val Gray = Color(0xFF8E8E93)            // iOS Gray - secondary text
}

// ============================================
// Light Theme Colors (iOS Style)
// ============================================
object LightTheme {
    val Background = Color(0xFFF2F2F7)      // iOS light gray background
    val Surface = Color(0xFFFFFFFF)         // White cards/surfaces
    val SurfaceVariant = Color(0xFFE5E5EA)  // Separator/divider color
    val OnSurface = Color(0xFF1C1C1E)       // Primary text on light
    val OnSurfaceVariant = Color(0xFF8E8E93) // Secondary text on light
}

// ============================================
// Dark Theme Colors (iOS Style) - Original TechTheme
// ============================================
object DarkTheme {
    val Background = Color(0xFF0F0F13)      // Deep gray (almost black)
    val Surface = Color(0xFF1C1C1E)         // iOS settings page background
    val SurfaceVariant = Color(0xFF2C2C2E)  // Elevated surface
    val OnSurface = Color(0xFFFFFFFF)       // White text
    val OnSurfaceVariant = Color(0xFF8E8E93) // Gray text
}

// ============================================
// TechTheme - Legacy support (maps to DarkTheme)
// ============================================
object TechTheme {
    val Background = DarkTheme.Background
    val SurfaceCard = DarkTheme.Surface
    val CardBackground = DarkTheme.Surface
    val AccentBlue = IOSColors.Blue
    val AccentGreen = IOSColors.Green
    val AccentRed = IOSColors.Red
    val AccentOrange = IOSColors.Orange
    val AccentYellow = IOSColors.Yellow
    val AccentCyan = IOSColors.Cyan
    val TextPrimary = DarkTheme.OnSurface
    val TextSecondary = DarkTheme.OnSurfaceVariant
}