package com.neoos.launcher.home

import android.content.Context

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
            wallpaperUri = preferences.getString("wallpaper_uri", null),
            themeMode = theme,
            accentColor = preferences.getLong("accent_color", 0xFFB9AEFF),
            liquidGlassEnabled = preferences.getBoolean("liquid_glass_enabled", true),

            gridColumns = preferences.getInt("grid_columns", 4).coerceIn(3, 8),
            gridRows = preferences.getInt("grid_rows", 5).coerceIn(3, 10),

            iconSizeDp = preferences.getInt("icon_size", 56).coerceIn(40, 96),

            folderIconSizeDp = preferences.getInt("folder_icon_size", 56)
                .coerceIn(40, 120),
            folderColumns = preferences.getInt("folder_columns", 3)
                .coerceIn(1, 6),
            folderRows = preferences.getInt("folder_rows", 3)
                .coerceIn(1, 6),

            dockEnabled = preferences.getBoolean("dock_enabled", true),
            dockIconCount = preferences.getInt("dock_icon_count", 5)
                .coerceIn(3, 8),

            pageCount = pageCount,
            currentPage = preferences.getInt("current_page", 0)
                .coerceIn(0, pageCount - 1),

            clockVisible = preferences.getBoolean("clock_visible", true),
            clockSizeSp = preferences.getInt("clock_size", 62)
                .coerceIn(24, 120),
            showIconLabels = preferences.getBoolean("show_icon_labels", true),
            homeSearchBarVisible = preferences.getBoolean("home_search_bar_visible", true),
            appDrawerColumns = preferences.getInt("app_drawer_columns", 4).coerceIn(3, 7),
            setupCompleted = preferences.getBoolean("setup_completed", false) &&
                preferences.getInt("setup_version", 0) >= 2,
            iconPackVersion = preferences.getInt("icon_pack_version", 0)
        )
    }

    fun save(settings: HomeSettings) {
        val safePageCount = settings.pageCount.coerceAtLeast(1)

        preferences.edit()
            .putString("wallpaper_uri", settings.wallpaperUri)
            .putString("theme_mode", settings.themeMode.name)
            .putLong("accent_color", settings.accentColor)
            .putBoolean("liquid_glass_enabled", settings.liquidGlassEnabled)

            .putInt("grid_columns", settings.gridColumns.coerceIn(3, 8))
            .putInt("grid_rows", settings.gridRows.coerceIn(3, 10))
            .putInt("icon_size", settings.iconSizeDp.coerceIn(40, 96))

            .putInt("folder_icon_size", settings.folderIconSizeDp.coerceIn(40, 120))
            .putInt("folder_columns", settings.folderColumns.coerceIn(1, 6))
            .putInt("folder_rows", settings.folderRows.coerceIn(1, 6))

            .putBoolean("dock_enabled", settings.dockEnabled)
            .putInt("dock_icon_count", settings.dockIconCount.coerceIn(3, 8))

            .putInt("page_count", safePageCount)
            .putInt(
                "current_page",
                settings.currentPage.coerceIn(0, safePageCount - 1)
            )

            .putBoolean("clock_visible", settings.clockVisible)
            .putInt("clock_size", settings.clockSizeSp.coerceIn(24, 120))
            .putBoolean("show_icon_labels", settings.showIconLabels)
            .putBoolean("home_search_bar_visible", settings.homeSearchBarVisible)
            .putInt("app_drawer_columns", settings.appDrawerColumns.coerceIn(3, 7))
            .putBoolean("setup_completed", settings.setupCompleted)
            .putInt("setup_version", 2)
            .putInt("icon_pack_version", settings.iconPackVersion.coerceAtLeast(0))
            .apply()
    }
}