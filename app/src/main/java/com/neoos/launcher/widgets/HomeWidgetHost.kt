package com.neoos.launcher.widgets

import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetManager
import android.content.Context
import org.json.JSONArray

class HomeWidgetHost(context: Context) {

    companion object {
        private const val HOST_ID = 2048
        private const val PREFS_NAME = "neoos_widgets"
        private const val WIDGET_IDS_KEY = "widget_ids"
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
            }
        }.getOrDefault(emptyList())
    }

    fun saveWidgetIds(ids: List<Int>) {
        val array = JSONArray()

        ids.distinct().forEach { id ->
            array.put(id)
        }

        preferences.edit()
            .putString(WIDGET_IDS_KEY, array.toString())
            .apply()
    }

    fun addWidgetId(id: Int) {
        saveWidgetIds(loadWidgetIds() + id)
    }

    fun removeWidgetId(id: Int) {
        saveWidgetIds(loadWidgetIds().filterNot { it == id })
        host.deleteAppWidgetId(id)
    }

    fun startListening() {
        runCatching {
            host.startListening()
        }
    }

    fun stopListening() {
        runCatching {
            host.stopListening()
        }
    }
}