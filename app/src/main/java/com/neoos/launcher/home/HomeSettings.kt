package com.neoos.launcher.home

import android.content.Context

enum class ThemeMode {
    SYSTEM,
    DARK,
    LIGHT
}

data class HomeSettings(
    val wallpaperUri: String? = null,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val accentColor: Long = 0xFFB9AEFF,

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
    val clockSizeSp: Int = 62
)

class HomeSettingsRepository(context: Context) {

    private val preferences = context.getSharedPreferences(
        "neoos_home_settings",
        Context.MODE_PRIVATE
    )

    fun load(): HomeSettings {
        val theme = runCatching {
            ThemeMode.valueOf(
                preferences.getString("theme_mode", "SYSTEM")
                    ?: "SYSTEM"
            )
        }.getOrDefault(ThemeMode.SYSTEM)

        val pageCount = preferences
            .getInt("page_count", 1)
            .coerceAtLeast(1)

        return HomeSettings(
            wallpaperUri = preferences.getString(
                "wallpaper_uri",
                null
            ),

            themeMode = theme,

            accentColor = preferences.getLong(
                "accent_color",
                0xFFB9AEFF
            ),

            gridColumns = preferences
                .getInt("grid_columns", 4)
                .coerceIn(3, 8),

            gridRows = preferences
                .getInt("grid_rows", 5)
                .coerceIn(3, 10),

            iconSizeDp = preferences
                .getInt("icon_size", 56)
                .coerceIn(40, 96),

            folderIconSizeDp = preferences
                .getInt("folder_icon_size", 56)
                .coerceIn(40, 120),

            folderColumns = preferences
                .getInt("folder_columns", 3)
                .coerceIn(1, 6),

            folderRows = preferences
                .getInt("folder_rows", 3)
                .coerceIn(1, 6),

            dockEnabled = preferences
                .getBoolean("dock_enabled", true),

            dockIconCount = preferences
                .getInt("dock_icon_count", 5)
                .coerceIn(3, 8),

            pageCount = pageCount,

            currentPage = preferences
                .getInt("current_page", 0)
                .coerceIn(0, pageCount - 1),

            clockVisible = preferences
                .getBoolean("clock_visible", true),

            clockSizeSp = preferences
                .getInt("clock_size", 62)
                .coerceIn(24, 120)
        )
    }

    fun save(settings: HomeSettings) {
        preferences.edit()
            .putString("wallpaper_uri", settings.wallpaperUri)
            .putString("theme_mode", settings.themeMode.name)
            .putLong("accent_color", settings.accentColor)

            .putInt("grid_columns", settings.gridColumns)
            .putInt("grid_rows", settings.gridRows)

            .putInt("icon_size", settings.iconSizeDp)

            .putInt("folder_icon_size", settings.folderIconSizeDp)
            .putInt("folder_columns", settings.folderColumns)
            .putInt("folder_rows", settings.folderRows)

            .putBoolean("dock_enabled", settings.dockEnabled)
            .putInt("dock_icon_count", settings.dockIconCount)

            .putInt("page_count", settings.pageCount.coerceAtLeast(1))
            .putInt(
                "current_page",
                settings.currentPage.coerceIn(
                    0,
                    settings.pageCount.coerceAtLeast(1) - 1
                )
            )

            .putBoolean("clock_visible", settings.clockVisible)
            .putInt("clock_size", settings.clockSizeSp)

            .apply()
    }
}