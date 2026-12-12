package com.neoos.launcher.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.neoos.launcher.home.ThemeMode

@Composable
fun NeoOSTheme(
    themeMode: ThemeMode,
    accentColor: Long,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
    }

    val accent = Color(accentColor)
    val onAccent = if (accent.luminance() > 0.5f) {
        Color(0xFF17151F)
    } else {
        Color.White
    }

    val colors = if (isDark) {
        darkColorScheme(
            primary = accent,
            onPrimary = onAccent,
            secondary = accent,
            background = Color(0xFF101116),
            surface = Color(0xFF191A22),
            onBackground = Color(0xFFE6E1E9),
            onSurface = Color(0xFFE6E1E9)
        )
    } else {
        lightColorScheme(
            primary = accent,
            onPrimary = onAccent,
            secondary = accent,
            background = Color(0xFFF5F3FA),
            surface = Color.White,
            onBackground = Color(0xFF19171F),
            onSurface = Color(0xFF19171F)
        )
    }

    MaterialTheme(
        colorScheme = colors,
        typography = MaterialTheme.typography,
        content = content
    )
}