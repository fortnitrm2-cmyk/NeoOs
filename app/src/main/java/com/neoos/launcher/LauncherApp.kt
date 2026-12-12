package com.neoos.launcher

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class LauncherApp(
    val packageName: String,
    val activityName: String,
    val label: String
)

class LauncherAppRepository(
    private val packageManager: PackageManager
) {

    /**
     * Загружает приложения, у которых есть Launcher Activity.
     * Выполняет запрос к PackageManager на Dispatchers.IO.
     */
    suspend fun loadApps(): List<LauncherApp> = withContext(Dispatchers.IO) {
        val launcherIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }

        packageManager
            .queryIntentActivities(launcherIntent, PackageManager.MATCH_ALL)
            .mapNotNull { resolveInfo: ResolveInfo ->
                val activityInfo = resolveInfo.activityInfo
                    ?: return@mapNotNull null

                val packageName = activityInfo.packageName
                val activityName = activityInfo.name

                val label = runCatching {
                    resolveInfo.loadLabel(packageManager)
                        ?.toString()
                        ?.takeIf { it.isNotBlank() }
                }.getOrNull() ?: packageName

                LauncherApp(
                    packageName = packageName,
                    activityName = activityName,
                    label = label
                )
            }
            .distinctBy { it.packageName to it.activityName }
            .sortedBy { it.label.lowercase() }
    }

    /**
     * Запускает выбранную Activity приложения.
     */
    fun launch(
        app: LauncherApp,
        context: Context
    ): Boolean {
        val intent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
            setClassName(app.packageName, app.activityName)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        return runCatching {
            context.startActivity(intent)
            true
        }.getOrElse {
            val fallbackIntent = packageManager
                .getLaunchIntentForPackage(app.packageName)
                ?: return false

            runCatching {
                fallbackIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(fallbackIntent)
                true
            }.getOrDefault(false)
        }
    }
}