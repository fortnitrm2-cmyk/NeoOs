package com.neoos.launcher.icons

import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.drawable.Drawable
import android.util.Xml
import androidx.core.graphics.drawable.toBitmap
import org.json.JSONObject
import org.xmlpull.v1.XmlPullParser
import java.io.ByteArrayInputStream
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.zip.ZipFile

data class InstalledIconPack(
    val packageName: String,
    val label: String
)

class IconPackRepository(context: Context) {

    private val appContext = context.applicationContext
    private val preferences = appContext.getSharedPreferences(
        "neoos_icon_pack",
        Context.MODE_PRIVATE
    )

    private val iconDirectory = File(appContext.filesDir, "icon-pack").apply {
        mkdirs()
    }

    fun installedPacks(): List<InstalledIconPack> {
        val actions = listOf(
            "org.adw.launcher.THEMES",
            "com.novalauncher.THEME",
            "com.teslacoilsw.launcher.THEME",
            "com.anddoes.launcher.THEME",
            "com.dlto.atom.launcher.THEME",
            "com.gau.go.launcherex.theme"
        )

        return actions.flatMap { action ->
            val intent = android.content.Intent(action)
            @Suppress("DEPRECATION")
            appContext.packageManager.queryIntentActivities(
                intent,
                PackageManager.MATCH_ALL
            ).mapNotNull { resolve ->
                val info = resolve.activityInfo ?: return@mapNotNull null
                val label = runCatching {
                    resolve.loadLabel(appContext.packageManager).toString()
                }.getOrDefault(info.packageName)

                InstalledIconPack(info.packageName, label)
            }
        }.distinctBy { it.packageName }
    }

    fun activateInstalledPack(packageName: String): Result<Int> = runCatching {
        val packContext = appContext.createPackageContext(
            packageName,
            Context.CONTEXT_IGNORE_SECURITY
        )
        val xml = runCatching {
            packContext.assets.open("appfilter.xml").use { it.readBytes() }
        }.getOrElse {
            val resourceId = packContext.resources.getIdentifier(
                "appfilter",
                "xml",
                packageName
            )
            require(resourceId != 0) { "В наборе нет appfilter.xml" }
            packContext.resources.openRawResource(resourceId).use { it.readBytes() }
        }
        require(xml.isNotEmpty()) { "В наборе нет appfilter.xml" }

        val mappings = parseAppFilter(xml)
        require(mappings.isNotEmpty()) { "В наборе не найдены сопоставления иконок" }

        val packLabel = runCatching {
            packContext.applicationInfo.loadLabel(packContext.packageManager).toString()
        }.getOrDefault(packageName)
        saveState(
            type = "apk",
            source = packageName,
            label = packLabel,
            mappings = mappings
        )
        mappings.size
    }

    fun importZipFromUrl(rawUrl: String): Result<Int> = runCatching {
        val parsed = URL(rawUrl.trim())
        require(parsed.protocol.equals("https", ignoreCase = true)) {
            "Разрешены только HTTPS-ссылки"
        }

        val connection = parsed.openConnection() as HttpURLConnection
        connection.connectTimeout = 15000
        connection.readTimeout = 20000
        connection.instanceFollowRedirects = false
        connection.requestMethod = "GET"

        try {
            connection.connect()
            require(connection.responseCode in 200..299) {
                "Ссылка вернула HTTP ${connection.responseCode}"
            }
            val finalUrl = connection.url
            require(finalUrl.protocol.equals("https", ignoreCase = true)) {
                "Загрузка по небезопасному соединению запрещена"
            }

            val archive = File(appContext.cacheDir, "icon-pack-import.zip")
            connection.inputStream.use { input ->
                archive.outputStream().use { output ->
                    val buffer = ByteArray(8192)
                    var total = 0L
                    while (true) {
                        val count = input.read(buffer)
                        if (count < 0) break
                        total += count
                        require(total <= MAX_ARCHIVE_BYTES) {
                            "Архив слишком большой (лимит 40 МБ)"
                        }
                        output.write(buffer, 0, count)
                    }
                }
            }

            importArchive(archive)
        } finally {
            connection.disconnect()
        }
    }

    fun importArchiveFile(archive: File): Result<Int> = runCatching {
        require(archive.isFile) { "Файл темы не найден" }
        importArchive(archive)
    }

    private fun importArchive(archive: File): Int {
        val mappings = LinkedHashMap<String, String>()
        val destination = File(iconDirectory, "imported").apply {
            deleteRecursively()
            mkdirs()
        }

        ZipFile(archive).use { zip ->
            val filterEntry = zip.entries().asSequence().firstOrNull {
                !it.isDirectory && it.name.substringAfterLast('/') == "appfilter.xml"
            } ?: error("В ZIP не найден appfilter.xml")

            val xml = zip.getInputStream(filterEntry).use { input ->
                val output = java.io.ByteArrayOutputStream()
                val buffer = ByteArray(8192)
                var total = 0
                while (true) {
                    val count = input.read(buffer)
                    if (count < 0) break
                    total += count
                    require(total <= MAX_XML_BYTES) {
                        "appfilter.xml слишком большой"
                    }
                    output.write(buffer, 0, count)
                }
                output.toByteArray()
            }

            val resourceNames = parseAppFilter(xml)
            require(resourceNames.isNotEmpty()) {
                "В appfilter.xml нет сопоставлений приложений"
            }

            val wantedNames = resourceNames.values.toSet()
            val entries = zip.entries()
            var extractedBytes = 0L

            while (entries.hasMoreElements()) {
                val entry = entries.nextElement()
                if (entry.isDirectory) continue

                val fileName = entry.name.substringAfterLast('/')
                val extension = fileName.substringAfterLast('.', "").lowercase()
                if (extension !in IMAGE_EXTENSIONS) continue

                val resourceName = fileName.substringBeforeLast('.')
                if (resourceName !in wantedNames) continue

                val safeName = resourceName.replace(Regex("[^A-Za-z0-9_.-]"), "_")
                val outputFile = File(destination, "$safeName.$extension")
                zip.getInputStream(entry).use { input ->
                    outputFile.outputStream().use { output ->
                        val buffer = ByteArray(8192)
                        while (true) {
                            val count = input.read(buffer)
                            if (count < 0) break
                            extractedBytes += count
                            require(extractedBytes <= MAX_EXTRACTED_BYTES) {
                                "Распакованные изображения превышают лимит 40 МБ"
                            }
                            output.write(buffer, 0, count)
                        }
                    }
                }
                mappings[resourceName] = outputFile.absolutePath
            }

            val resolved = resourceNames.filterValues { it in mappings }
            require(resolved.isNotEmpty()) {
                "В ZIP не найдены изображения из appfilter.xml"
            }

            saveState(
                type = "zip",
                source = destination.absolutePath,
                label = "ZIP: импортированный набор",
                mappings = resolved.mapValues { mappings.getValue(it.value) }
            )
            return resolved.size
        }
    }

    fun loadIconBitmap(packageName: String, activityName: String): Bitmap? {
        val mappings = loadMappings()
        val drawableName = mappings[componentKey(packageName, activityName)] ?: return null
        val type = preferences.getString(KEY_TYPE, null) ?: return null
        val source = preferences.getString(KEY_SOURCE, null) ?: return null

        return runCatching {
            val drawable: Drawable = if (type == "zip") {
                val file = File(drawableName)
                require(file.isFile)
                android.graphics.BitmapFactory.decodeFile(file.absolutePath)
                    ?.let { return it }
                    ?: return null
            } else {
                val packContext = appContext.createPackageContext(
                    source,
                    Context.CONTEXT_IGNORE_SECURITY
                )
                val resourceId = packContext.resources.getIdentifier(
                    drawableName,
                    "drawable",
                    source
                )
                if (resourceId == 0) return null
                @Suppress("DEPRECATION")
                packContext.resources.getDrawable(resourceId)
            }

            drawable.toBitmap(width = 192, height = 192)
        }.getOrNull()
    }

    fun activePackLabel(): String? {
        val type = preferences.getString(KEY_TYPE, null) ?: return null
        val source = preferences.getString(KEY_SOURCE, null) ?: return null
        return preferences.getString(KEY_LABEL, null)
            ?: if (type == "zip") "ZIP: импортированный набор" else source
    }

    fun clear() {
        preferences.edit().clear().apply()
        File(iconDirectory, "imported").deleteRecursively()
    }

    private fun parseAppFilter(xml: ByteArray): Map<String, String> {
        val parser = Xml.newPullParser()
        parser.setInput(ByteArrayInputStream(xml), "UTF-8")
        val result = LinkedHashMap<String, String>()
        var event = parser.eventType

        while (event != XmlPullParser.END_DOCUMENT) {
            if (event == XmlPullParser.START_TAG && parser.name == "item") {
                val component = parser.getAttributeValue(null, "component")
                val drawable = parser.getAttributeValue(null, "drawable")
                if (!component.isNullOrBlank() && !drawable.isNullOrBlank()) {
                    val parsed = component
                        .removePrefix("ComponentInfo{")
                        .removeSuffix("}")
                    val separator = parsed.indexOf('/')
                    if (separator > 0) {
                        val pkg = parsed.substring(0, separator)
                        var activity = parsed.substring(separator + 1)
                        if (activity.startsWith(".")) activity = pkg + activity
                        result["$pkg/$activity"] = drawable
                    }
                }
            }
            event = parser.next()
        }
        return result
    }

    private fun saveState(
        type: String,
        source: String,
        label: String,
        mappings: Map<String, String>
    ) {
        val json = JSONObject()
        mappings.forEach { (component, drawable) ->
            json.put(component, drawable)
        }
        preferences.edit()
            .putString(KEY_TYPE, type)
            .putString(KEY_SOURCE, source)
            .putString(KEY_LABEL, label)
            .putString(KEY_MAPPINGS, json.toString())
            .apply()
    }

    private fun loadMappings(): Map<String, String> {
        val raw = preferences.getString(KEY_MAPPINGS, null) ?: return emptyMap()
        return runCatching {
            val json = JSONObject(raw)
            buildMap {
                val keys = json.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    put(key, json.getString(key))
                }
            }
        }.getOrDefault(emptyMap())
    }

    private fun componentKey(packageName: String, activityName: String) =
        "$packageName/$activityName"

    companion object {
        private const val KEY_TYPE = "type"
        private const val KEY_SOURCE = "source"
        private const val KEY_LABEL = "label"
        private const val KEY_MAPPINGS = "mappings"
        private const val MAX_ARCHIVE_BYTES = 40L * 1024L * 1024L
        private const val MAX_EXTRACTED_BYTES = 40L * 1024L * 1024L
        private const val MAX_XML_BYTES = 5 * 1024 * 1024
        private val IMAGE_EXTENSIONS = setOf("png", "webp", "jpg", "jpeg")
    }
}
