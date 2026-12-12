package com.neoos.launcher

import android.content.pm.PackageManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * A small immutable model for an app that can be launched from the home screen.
 */
data class LauncherApp(
    val packageName: String,
    val activityName: String,
    val label: String
)

/**
 * Reads launchable activities through Android's public PackageManager API.
 *
 * The manifest declares a matching <queries> intent, avoiding broad package visibility.
 */
class LauncherAppRepository(
    private val packageManager: PackageManager
) {
    suspend fun loadApps(): List<LauncherApp> = withContext(Dispatchers.IO) {
        val launcherIntent = android.content.Intent(android.content.Intent.ACTION_MAIN).apply {
            addCategory(android.content.Intent.CATEGORY_LAUNCHER)
        }

        return packageManager.queryIntentActivities(launcherIntent, 0)
            .mapNotNull { resolveInfo ->
                val activityInfo = resolveInfo.activityInfo ?: return@mapNotNull null
                LauncherApp(
                    packageName = activityInfo.packageName,
                    activityName = activityInfo.name,
                    label = resolveInfo.loadLabel(packageManager)?.toString()
                        ?.takeIf(String::isNotBlank)
                        ?: activityInfo.packageName
                )
            }
            .distinctBy { it.packageName to it.activityName }
            .sortedBy { it.label.lowercase() }
    }

    fun launch(app: LauncherApp, context: android.content.Context): Boolean {
        val intent = packageManager.getLaunchIntentForPackage(app.packageName)
            ?: android.content.Intent(android.content.Intent.ACTION_MAIN).apply {
                addCategory(android.content.Intent.CATEGORY_LAUNCHER)
                setClassName(app.packageName, app.activityName)
            }

        return runCatching {
            intent.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }
}
