package com.neoos.launcher.themes

import android.content.Context
import android.net.Uri
import java.io.File
import java.util.zip.ZipFile

data class MtzThemeImport(
    val name: String,
    val wallpaperUri: String?,
    val accentColor: Long?,
    val archiveFile: File
)

class MtzThemeRepository(context: Context) {

    private val appContext = context.applicationContext
    private val themeDirectory = File(appContext.filesDir, "mtz-theme").apply {
        mkdirs()
    }

    fun importTheme(uri: Uri): Result<MtzThemeImport> = runCatching {
        val archiveFile = File(themeDirectory, "current-theme.mtz")
        appContext.contentResolver.openInputStream(uri)?.use { input ->
            archiveFile.outputStream().use { output ->
                val buffer = ByteArray(8192)
                var total = 0L
                while (true) {
                    val count = input.read(buffer)
                    if (count < 0) break
                    total += count
                    require(total <= MAX_ARCHIVE_BYTES) {
                        "MTZ-файл больше 80 МБ"
                    }
                    output.write(buffer, 0, count)
                }
            }
        } ?: error("Не удалось открыть выбранный файл")

        require(archiveFile.length() > 0L) { "Файл темы пустой" }

        ZipFile(archiveFile).use { zip ->
            val entries = zip.entries().asSequence().filterNot { it.isDirectory }.toList()
            require(entries.isNotEmpty()) { "В MTZ нет файлов" }

            val description = entries.firstOrNull {
                it.name.substringAfterLast('/').equals("description.xml", true)
            }?.let { readText(zip, it.name, MAX_XML_BYTES) }.orEmpty()

            val themeValues = entries.firstOrNull {
                it.name.substringAfterLast('/').equals("theme_values.xml", true)
            }?.let { readText(zip, it.name, MAX_XML_BYTES) }.orEmpty()

            val wallpaperEntry = entries
                .filter { entry ->
                    val lower = entry.name.lowercase()
                    val extension = lower.substringAfterLast('.', "")
                    lower.contains("wallpaper") &&
                        !lower.contains("lock") &&
                        extension in IMAGE_EXTENSIONS &&
                        entry.size in 1..MAX_WALLPAPER_BYTES
                }
                .sortedBy { entry ->
                    val lower = entry.name.lowercase()
                    when {
                        lower.contains("default_wallpaper") -> 0
                        lower.contains("home_wallpaper") -> 1
                        lower.contains("wallpaper") -> 2
                        else -> 3
                    }
                }
                .firstOrNull()

            var wallpaperUri: String? = null
            if (wallpaperEntry != null) {
                val extension = wallpaperEntry.name.substringAfterLast('.', "jpg")
                    .lowercase()
                    .let { if (it in IMAGE_EXTENSIONS) it else "jpg" }
                val wallpaperFile = File(themeDirectory, "wallpaper.$extension")
                zip.getInputStream(wallpaperEntry).use { input ->
                    wallpaperFile.outputStream().use { output ->
                        val buffer = ByteArray(8192)
                        var total = 0L
                        while (true) {
                            val count = input.read(buffer)
                            if (count < 0) break
                            total += count
                            require(total <= MAX_WALLPAPER_BYTES) {
                                "Обои в MTZ слишком большие"
                            }
                            output.write(buffer, 0, count)
                        }
                    }
                }
                wallpaperUri = Uri.fromFile(wallpaperFile).toString()
            }

            val accentColor = parseAccentColor(themeValues)
            val hasIconFilter = entries.any {
                it.name.substringAfterLast('/').equals("appfilter.xml", true)
            }
            require(
                wallpaperUri != null ||
                    accentColor != null ||
                    hasIconFilter ||
                    entries.any { it.name.startsWith("icons/") }
            ) {
                "Не нашёл в MTZ поддерживаемые обои, цвета или набор иконок"
            }

            val name = parseThemeName(description)
            MtzThemeImport(
                name = name,
                wallpaperUri = wallpaperUri,
                accentColor = accentColor,
                archiveFile = archiveFile
            )
        }
    }

    private fun readText(zip: ZipFile, name: String, maxBytes: Int): String {
        val entry = zip.getEntry(name) ?: return ""
        require(entry.size <= maxBytes) { "XML-файл темы слишком большой" }
        return zip.getInputStream(entry).use { input ->
            val output = java.io.ByteArrayOutputStream()
            val buffer = ByteArray(4096)
            var total = 0
            while (true) {
                val count = input.read(buffer)
                if (count < 0) break
                total += count
                require(total <= maxBytes) { "XML-файл темы слишком большой" }
                output.write(buffer, 0, count)
            }
            output.toString(Charsets.UTF_8.name())
        }
    }

    private fun parseThemeName(xml: String): String {
        val value = Regex(
            "<(?:title|name)[^>]*>([^<]{1,100})</(?:title|name)>",
            RegexOption.IGNORE_CASE
        ).find(xml)?.groupValues?.getOrNull(1)?.trim()
        return value?.takeIf { it.isNotBlank() } ?: "Импортированная MTZ-тема"
    }

    private fun parseAccentColor(xml: String): Long? {
        if (xml.isBlank()) return null
        val match = Regex(
            "(?is)(?:colorPrimary|colorAccent|accentColor|themeColor)[^#]{0,100}(#[0-9a-f]{6,8})"
        ).find(xml)?.groupValues?.getOrNull(1) ?: return null

        return runCatching {
            val hex = match.removePrefix("#")
            val value = hex.toLong(16)
            when (hex.length) {
                6 -> 0xFF000000L or value
                8 -> value
                else -> null
            }
        }.getOrNull()
    }

    companion object {
        private const val MAX_ARCHIVE_BYTES = 80L * 1024L * 1024L
        private const val MAX_XML_BYTES = 2 * 1024 * 1024
        private const val MAX_WALLPAPER_BYTES = 30L * 1024L * 1024L
        private val IMAGE_EXTENSIONS = setOf("png", "webp", "jpg", "jpeg")
    }
}
