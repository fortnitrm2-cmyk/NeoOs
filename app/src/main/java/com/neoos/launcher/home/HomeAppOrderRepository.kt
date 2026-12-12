package com.neoos.launcher.home

import android.content.Context
import org.json.JSONArray

class HomeAppOrderRepository(context: Context) {
    private val preferences = context.getSharedPreferences(
        "neoos_app_order",
        Context.MODE_PRIVATE
    )

    fun order(packageNames: List<String>): List<String> {
        val saved = runCatching {
            val array = JSONArray(preferences.getString("order", "[]"))
            buildList {
                for (index in 0 until array.length()) {
                    array.optString(index).takeIf { it.isNotBlank() }?.let(::add)
                }
            }
        }.getOrDefault(emptyList())
        val available = packageNames.toSet()
        return saved.filter { it in available } + packageNames.filterNot { it in saved }
    }

    fun move(packageNames: List<String>, from: Int, to: Int): List<String> {
        if (from !in packageNames.indices || to !in packageNames.indices || from == to) {
            return packageNames
        }
        val updated = packageNames.toMutableList()
        val item = updated.removeAt(from)
        updated.add(to.coerceIn(0, updated.size), item)
        preferences.edit().putString("order", JSONArray(updated).toString()).apply()
        return updated
    }

    fun save(packageNames: List<String>) {
        preferences.edit().putString("order", JSONArray(packageNames).toString()).apply()
    }
}
