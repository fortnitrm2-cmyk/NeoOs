package com.neoos.launcher.home

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

data class HomeFolder(
    val id: String = UUID.randomUUID().toString(),
    val name: String = "Новая папка",
    val packageNames: List<String> = emptyList(),
    val widthCells: Int = 1,
    val heightCells: Int = 1,
    val pageIndex: Int = 0
)

class HomeFolderRepository(context: Context) {

    private val preferences = context.getSharedPreferences(
        "neoos_folders",
        Context.MODE_PRIVATE
    )

    fun loadFolders(): List<HomeFolder> {
        val raw = preferences.getString("folders", null)
            ?: return emptyList()

        return runCatching {
            val array = JSONArray(raw)

            buildList {
                for (index in 0 until array.length()) {
                    val item = array.getJSONObject(index)
                    val packages = item.optJSONArray("packages")
                        ?: JSONArray()

                    val packageNames = buildList {
                        for (packageIndex in 0 until packages.length()) {
                            val packageName =
                                packages.optString(packageIndex)

                            if (packageName.isNotBlank()) {
                                add(packageName)
                            }
                        }
                    }

                    add(
                        HomeFolder(
                            id = item.optString("id")
                                .takeIf { it.isNotBlank() }
                                ?: UUID.randomUUID().toString(),
                            name = item.optString(
                                "name",
                                "Новая папка"
                            ).ifBlank { "Новая папка" },
                            packageNames = packageNames.distinct(),
                            widthCells = item.optInt(
                                "width",
                                1
                            ).coerceIn(1, 4),
                            heightCells = item.optInt(
                                "height",
                                1
                            ).coerceIn(1, 4),
                            pageIndex = item.optInt("page", 0).coerceIn(0, 8)
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun saveFolders(folders: List<HomeFolder>) {
        val array = JSONArray()

        folders.forEach { folder ->
            val packages = JSONArray()

            folder.packageNames.forEach { packageName ->
                packages.put(packageName)
            }

            val item = JSONObject().apply {
                put("id", folder.id)
                put("name", folder.name)
                put("packages", packages)
                put("width", folder.widthCells.coerceIn(1, 4))
                put("height", folder.heightCells.coerceIn(1, 4))
                put("page", folder.pageIndex.coerceIn(0, 8))
            }

            array.put(item)
        }

        preferences.edit()
            .putString("folders", array.toString())
            .apply()
    }
}