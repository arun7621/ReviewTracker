package com.reviewtracker.ui.theme

import android.app.Activity
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val DarkColorScheme = darkColorScheme(
    primary = Amber500,
    onPrimary = Color(0xFF1A1A1A),
    primaryContainer = Amber700,
    onPrimaryContainer = Color(0xFFFFFFFF),
    secondary = Color(0xFF81C784),
    onSecondary = Color(0xFF1A1A1A),
    secondaryContainer = Color(0xFF2E7D32),
    onSecondaryContainer = Color(0xFFFFFFFF),
    tertiary = Color(0xFF64B5F6),
    onTertiary = Color(0xFF1A1A1A),
    background = DarkSurface,
    onBackground = TextPrimary,
    surface = DarkSurfaceVariant,
    onSurface = TextPrimary,
    surfaceVariant = DarkSurfaceElevated,
    onSurfaceVariant = TextSecondary,
    outline = Color(0xFF444444),
    outlineVariant = Color(0xFF333333),
    error = UrgentRed,
    onError = Color.White
)

@Composable
fun ReviewTrackerTheme(content: @Composable () -> Unit) {
    val colorScheme = DarkColorScheme
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = DarkSurface.toArgb()
            window.navigationBarColor = DarkSurface.toArgb()
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = false
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
