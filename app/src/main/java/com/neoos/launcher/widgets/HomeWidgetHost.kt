package com.neoos.launcher.widgets

import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetManager
import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class HomeWidgetPlacement(
    val appWidgetId: Int,
    val page: Int = 0,
    val column: Int = 0,
    val row: Int = 0,
    val spanX: Int = 2,
    val spanY: Int = 2
)

class HomeWidgetHost(context: Context) {

    companion object {
        private const val HOST_ID = 2048
        private const val PREFS_NAME = "neoos_widgets"
        private const val WIDGET_IDS_KEY = "widget_ids"
        private const val WIDGET_PLACEMENTS_KEY = "widget_placements"
        private const val CURRENT_PAGE_KEY = "widget_current_page"
        private const val PAGE_COUNT_KEY = "widget_page_count"
    }

    private val appContext = context.applicationContext

    val manager: AppWidgetManager =
        AppWidgetManager.getInstance(appContext)

    val host = AppWidgetHost(context, HOST_ID)

    private val preferences = appContext.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE
    )

    fun loadWidgetIds(): List<Int> {
        val raw = preferences.getString(WIDGET_IDS_KEY, null)
            ?: return emptyList()

        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (index in 0 until array.length()) {
                    val id = array.optInt(index, -1)
                    if (id > 0) add(id)
                }
            }.distinct()
        }.getOrDefault(emptyList())
    }

    fun saveWidgetIds(ids: List<Int>) {
        val array = JSONArray()
        ids.distinct().forEach { id ->
            if (id > 0) array.put(id)
        }

        preferences.edit()
            .putString(WIDGET_IDS_KEY, array.toString())
            .apply()
    }

    fun addWidgetId(id: Int) {
        if (id <= 0) return

        saveWidgetIds(loadWidgetIds() + id)

        val placements = loadWidgetPlacements().toMutableList()
        if (placements.none { it.appWidgetId == id }) {
            placements.add(
                HomeWidgetPlacement(
                    appWidgetId = id,
                    page = loadCurrentPage()
                )
            )
            saveWidgetPlacements(placements)
        }
    }

    fun removeWidgetId(id: Int) {
        saveWidgetIds(loadWidgetIds().filterNot { it == id })

        saveWidgetPlacements(
            loadWidgetPlacements().filterNot {
                it.appWidgetId == id
            }
        )

        host.deleteAppWidgetId(id)
    }

    fun loadWidgetPlacements(): List<HomeWidgetPlacement> {
        val raw = preferences.getString(
            WIDGET_PLACEMENTS_KEY,
            null
        )

        val savedPlacements = if (raw.isNullOrBlank()) {
            emptyList()
        } else {
            runCatching {
                val array = JSONArray(raw)

                buildList {
                    for (index in 0 until array.length()) {
                        val item = array.optJSONObject(index) ?: continue
                        val id = item.optInt("id", -1)

                        if (id > 0) {
                            add(
                                HomeWidgetPlacement(
                                    appWidgetId = id,
                                    page = item.optInt("page", 0).coerceAtLeast(0),
                                    column = item.optInt("column", 0).coerceAtLeast(0),
                                    row = item.optInt("row", 0).coerceAtLeast(0),
                                    spanX = item.optInt("spanX", 2).coerceIn(1, 8),
                                    spanY = item.optInt("spanY", 2).coerceIn(1, 10)
                                )
                            )
                        }
                    }
                }.distinctBy { it.appWidgetId }
            }.getOrDefault(emptyList())
        }

        // Переносим виджеты из старых версий, где сохранялись только ID.
        val savedIds = savedPlacements.mapTo(mutableSetOf()) {
            it.appWidgetId
        }

        val missingPlacements = loadWidgetIds()
            .filterNot { it in savedIds }
            .map { id ->
                HomeWidgetPlacement(
                    appWidgetId = id,
                    page = 0
                )
            }

        if (missingPlacements.isNotEmpty()) {
            val migrated = savedPlacements + missingPlacements
            saveWidgetPlacements(migrated)
            return migrated
        }

        return savedPlacements
    }

    fun saveWidgetPlacements(
        placements: List<HomeWidgetPlacement>
    ) {
        val array = JSONArray()

        placements.distinctBy { it.appWidgetId }.forEach { placement ->
            if (placement.appWidgetId <= 0) return@forEach

            array.put(
                JSONObject().apply {
                    put("id", placement.appWidgetId)
                    put("page", placement.page.coerceAtLeast(0))
                    put("column", placement.column.coerceAtLeast(0))
                    put("row", placement.row.coerceAtLeast(0))
                    put("spanX", placement.spanX.coerceIn(1, 8))
                    put("spanY", placement.spanY.coerceIn(1, 10))
                }
            )
        }

        preferences.edit()
            .putString(WIDGET_PLACEMENTS_KEY, array.toString())
            .apply()
    }

    fun updateWidgetPlacement(placement: HomeWidgetPlacement) {
        val updated = loadWidgetPlacements()
            .filterNot { it.appWidgetId == placement.appWidgetId } +
            placement

        saveWidgetPlacements(updated)
    }

    fun loadCurrentPage(): Int {
        return preferences.getInt(CURRENT_PAGE_KEY, 0).coerceAtLeast(0)
    }

    fun saveCurrentPage(page: Int) {
        preferences.edit()
            .putInt(CURRENT_PAGE_KEY, page.coerceAtLeast(0))
            .apply()
    }

    fun loadPageCount(): Int {
        return preferences.getInt(PAGE_COUNT_KEY, 1).coerceIn(1, 9)
    }

    fun savePageCount(count: Int) {
        val safeCount = count.coerceIn(1, 9)
        val safeCurrent = loadCurrentPage().coerceAtMost(safeCount - 1)

        preferences.edit()
            .putInt(PAGE_COUNT_KEY, safeCount)
            .putInt(CURRENT_PAGE_KEY, safeCurrent)
            .apply()
    }

    fun startListening() {
        runCatching { host.startListening() }
    }

    fun stopListening() {
        runCatching { host.stopListening() }
    }
}