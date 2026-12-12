package com.neoos.launcher.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val NeoDarkColors = darkColorScheme(
    primary = Color(0xFFB9AEFF),
    onPrimary = Color(0xFF21105F),
    secondary = Color(0xFFC6C2DC),
    background = Color(0xFF101116),
    surface = Color(0xFF191A22),
    onBackground = Color(0xFFE6E1E9),
    onSurface = Color(0xFFE6E1E9)
)

@Composable
fun NeoOSTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = NeoDarkColors,
        typography = MaterialTheme.typography,
        content = content
    )
}
