package com.example.facenavi.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// ============================================
// iOS-style Dark Color Scheme
// ============================================
private val FaceNaviDarkColorScheme = darkColorScheme(
    primary = IOSColors.Blue,
    onPrimary = Color.White,
    secondary = IOSColors.Green,
    onSecondary = Color.White,
    tertiary = IOSColors.Orange,
    onTertiary = Color.White,
    background = DarkTheme.Background,
    onBackground = DarkTheme.OnSurface,
    surface = DarkTheme.Surface,
    onSurface = DarkTheme.OnSurface,
    surfaceVariant = DarkTheme.SurfaceVariant,
    onSurfaceVariant = DarkTheme.OnSurfaceVariant,
    error = IOSColors.Red,
    onError = Color.White
)

// ============================================
// iOS-style Light Color Scheme
// ============================================
private val FaceNaviLightColorScheme = lightColorScheme(
    primary = IOSColors.Blue,
    onPrimary = Color.White,
    secondary = IOSColors.Green,
    onSecondary = Color.White,
    tertiary = IOSColors.Orange,
    onTertiary = Color.White,
    background = LightTheme.Background,
    onBackground = LightTheme.OnSurface,
    surface = LightTheme.Surface,
    onSurface = LightTheme.OnSurface,
    surfaceVariant = LightTheme.SurfaceVariant,
    onSurfaceVariant = LightTheme.OnSurfaceVariant,
    error = IOSColors.Red,
    onError = Color.White
)

// ============================================
// Extended Colors for iOS-specific UI elements
// ============================================
data class ExtendedColors(
    val accent: Color,
    val success: Color,
    val warning: Color,
    val divider: Color,
    val cardBackground: Color
)

val LocalExtendedColors = staticCompositionLocalOf {
    ExtendedColors(
        accent = IOSColors.Blue,
        success = IOSColors.Green,
        warning = IOSColors.Orange,
        divider = Color.Gray.copy(alpha = 0.2f),
        cardBackground = DarkTheme.Surface
    )
}

private val DarkExtendedColors = ExtendedColors(
    accent = IOSColors.Blue,
    success = IOSColors.Green,
    warning = IOSColors.Orange,
    divider = Color.Black.copy(alpha = 0.2f),
    cardBackground = DarkTheme.Surface
)

private val LightExtendedColors = ExtendedColors(
    accent = IOSColors.Blue,
    success = IOSColors.Green,
    warning = IOSColors.Orange,
    divider = Color(0xFFE5E5EA),
    cardBackground = LightTheme.Surface
)

// ============================================
// FaceNavi Theme Composable
// ============================================
@Composable
fun FaceNaviTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) {
        FaceNaviDarkColorScheme
    } else {
        FaceNaviLightColorScheme
    }

    val extendedColors = if (darkTheme) {
        DarkExtendedColors
    } else {
        LightExtendedColors
    }

    CompositionLocalProvider(LocalExtendedColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content
        )
    }
}

// Extension for accessing extended colors
object FaceNaviTheme {
    val extendedColors: ExtendedColors
        @Composable
        get() = LocalExtendedColors.current
}