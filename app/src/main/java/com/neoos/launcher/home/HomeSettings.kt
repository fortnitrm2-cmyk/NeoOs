package com.neoos.launcher.home

enum class ThemeMode {
    SYSTEM,
    DARK,
    LIGHT
}

data class HomeSettings(
    val wallpaperUri: String? = null,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val accentColor: Long = 0xFFB9AEFF,
    val liquidGlassEnabled: Boolean = true,

    val gridColumns: Int = 4,
    val gridRows: Int = 5,

    val iconSizeDp: Int = 56,

    val folderIconSizeDp: Int = 56,
    val folderColumns: Int = 3,
    val folderRows: Int = 3,

    val dockEnabled: Boolean = true,
    val dockIconCount: Int = 5,

    val pageCount: Int = 1,
    val currentPage: Int = 0,

    val clockVisible: Boolean = true,
    val clockSizeSp: Int = 62,
    val showIconLabels: Boolean = true,
    val homeSearchBarVisible: Boolean = true,
    val appDrawerColumns: Int = 4,
    val setupCompleted: Boolean = false,
    val iconPackVersion: Int = 0
)