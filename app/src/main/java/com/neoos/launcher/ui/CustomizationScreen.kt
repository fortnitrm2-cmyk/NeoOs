
package com.neoos.launcher.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.neoos.launcher.home.HomeSettings
import com.neoos.launcher.home.ThemeMode
import com.neoos.launcher.icons.InstalledIconPack
import kotlin.math.roundToInt

private val accentPresets = listOf(
    0xFFB9AEFF,
    0xFF8AB4F8,
    0xFF80CBC4,
    0xFFFFB86C,
    0xFFFF8FA3,
    0xFFB8E986,
    0xFFE6A8FF,
    0xFFFFFFFF
)

@Composable
fun CustomizationScreen(
    settings: HomeSettings,
    onSettingsChange: (HomeSettings) -> Unit,
    onSelectWallpaper: () -> Unit,
    onClearWallpaper: () -> Unit,
    installedIconPacks: List<InstalledIconPack>,
    activeIconPackLabel: String?,
    onRefreshInstalledPacks: () -> Unit,
    iconPackStatus: String?,
    onSelectInstalledIconPack: (String) -> Unit,
    onImportZip: (String) -> Unit,
    onOpenApkUrl: (String) -> Unit,
    onResetIconPack: () -> Unit,
    onChooseMtzTheme: () -> Unit = {},
    mtzThemeStatus: String? = null,
    isDefaultLauncher: Boolean = false,
    onChooseDefaultLauncher: () -> Unit = {},
    onBack: () -> Unit
 ) {
    var zipUrl by rememberSaveable { mutableStateOf("") }
    var apkUrl by rememberSaveable { mutableStateOf("") }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .verticalScroll(rememberScrollState())
                .padding(20.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.Default.ArrowBack,
                        contentDescription = "Назад"
                    )
                }

                Text(
                    text = "Настройки NeoOS",
                    fontSize = 23.sp,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            Spacer(Modifier.height(22.dp))

            SettingsSection(title = "Текущий профиль", glassEnabled = settings.liquidGlassEnabled) {
                Text(
                    text = if (isDefaultLauncher) "NeoOS используется как главный экран" else "NeoOS готова к настройке",
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = androidx.compose.ui.text.font.FontWeight.Medium
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Сетка: ${settings.gridColumns} × ${settings.gridRows}  •  Страниц: ${settings.pageCount}",
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f),
                    fontSize = 13.sp
                )
                Text(
                    text = "Оформление: ${if (settings.liquidGlassEnabled) "Neo Glass" else "Стандартное"}  •  Тема: ${when (settings.themeMode) { ThemeMode.SYSTEM -> "Системная"; ThemeMode.DARK -> "Тёмная"; ThemeMode.LIGHT -> "Светлая" }}",
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f),
                    fontSize = 13.sp
                )
                Text(
                    text = if (settings.wallpaperUri.isNullOrBlank()) "Обои: системные" else "Обои: пользовательские",
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f),
                    fontSize = 13.sp
                )
            }

            SettingsSection(title = "Приложение главного экрана", glassEnabled = settings.liquidGlassEnabled) {
                Text(
                    text = if (isDefaultLauncher) {
                        "NeoOS выбрана приложением главного экрана."
                    } else {
                        "Назначь NeoOS главным экраном, чтобы кнопка «Домой» открывала этот лаунчер."
                    },
                    color = MaterialTheme.colorScheme.onSurface
                )
                androidx.compose.material3.Button(
                    onClick = onChooseDefaultLauncher,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        if (isDefaultLauncher) {
                            "Открыть настройки приложения по умолчанию"
                        } else {
                            "Выбрать NeoOS по умолчанию"
                        }
                    )
                }
            }

            SettingsSection(title = "Внешний вид", glassEnabled = settings.liquidGlassEnabled) {
                Text(
                    text = "Тема интерфейса",
                    color = MaterialTheme.colorScheme.onSurface
                )

                Spacer(Modifier.height(10.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ThemeMode.entries.forEach { mode ->
                        FilterChip(
                            selected = settings.themeMode == mode,
                            onClick = {
                                onSettingsChange(
                                    settings.copy(themeMode = mode)
                                )
                            },
                            label = {
                                Text(
                                    when (mode) {
                                        ThemeMode.SYSTEM -> "Система"
                                        ThemeMode.DARK -> "Тёмная"
                                        ThemeMode.LIGHT -> "Светлая"
                                    }
                                )
                            }
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))

                SettingSwitch(
                    title = "Liquid Glass",
                    checked = settings.liquidGlassEnabled,
                    onCheckedChange = { enabled ->
                        onSettingsChange(settings.copy(liquidGlassEnabled = enabled))
                    }
                )
                Text(
                    text = if (settings.liquidGlassEnabled) {
                        "Стеклянные полупрозрачные поверхности включены. Отключи эффект, если важнее максимальная простота и производительность."
                    } else {
                        "Используется обычное оформление без стеклянных поверхностей."
                    },
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.68f),
                    fontSize = 13.sp
                )

                Spacer(Modifier.height(18.dp))

                Text(
                    text = "Акцентный цвет",
                    color = MaterialTheme.colorScheme.onSurface
                )

                Spacer(Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    accentPresets.forEach { colorValue ->
                        val selected = settings.accentColor == colorValue

                        Surface(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(Color(colorValue))
                                .border(
                                    width = if (selected) 3.dp else 1.dp,
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.onSurface
                                    } else {
                                        MaterialTheme.colorScheme.outline
                                    },
                                    shape = CircleShape
                                )
                                .clickable {
                                    onSettingsChange(
                                        settings.copy(accentColor = colorValue)
                                    )
                                },
                            color = Color(colorValue),
                            shape = CircleShape
                        ) {}
                    }
                }
            }

            SettingsSection(title = "Обои", glassEnabled = settings.liquidGlassEnabled) {
                Text(
                    text = if (settings.wallpaperUri.isNullOrBlank()) {
                        "Сейчас используются стандартные обои NeoOS"
                    } else {
                        "Пользовательские обои выбраны"
                    },
                    color = MaterialTheme.colorScheme.onSurface
                )

                androidx.compose.material3.Button(
                    onClick = onSelectWallpaper,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Выбрать изображение")
                }

                if (!settings.wallpaperUri.isNullOrBlank()) {
                    androidx.compose.material3.OutlinedButton(
                        onClick = onClearWallpaper,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Вернуть стандартные обои")
                    }
                }
            }

            SettingsSection(title = "Иконки приложений", glassEnabled = settings.liquidGlassEnabled) {
                Text(
                    text = "Активный набор: ${activeIconPackLabel ?: "Стандартные иконки"}",
                    color = MaterialTheme.colorScheme.onSurface
                )

                androidx.compose.material3.TextButton(
                    onClick = onRefreshInstalledPacks,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Обновить список установленных APK")
                }

                if (installedIconPacks.isEmpty()) {
                    Text(
                        text = "Установленные APK-наборы пока не найдены. Сначала установи APK через Android.",
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                    )
                } else {
                    installedIconPacks.forEach { pack ->
                        androidx.compose.material3.TextButton(
                            onClick = { onSelectInstalledIconPack(pack.packageName) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Применить: ${pack.label}")
                        }
                    }
                }

                androidx.compose.material3.OutlinedTextField(
                    value = zipUrl,
                    onValueChange = { zipUrl = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text("HTTPS-ссылка на ZIP") }
                )
                androidx.compose.material3.Button(
                    onClick = { onImportZip(zipUrl.trim()) },
                    enabled = zipUrl.trim().startsWith("https://"),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Загрузить ZIP-набор")
                }

                androidx.compose.material3.OutlinedTextField(
                    value = apkUrl,
                    onValueChange = { apkUrl = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text("HTTPS-ссылка на APK") }
                )
                androidx.compose.material3.Button(
                    onClick = { onOpenApkUrl(apkUrl.trim()) },
                    enabled = apkUrl.trim().startsWith("https://"),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Открыть APK для установки")
                }
                Text(
                    text = "APK устанавливается только системным установщиком Android. После установки набор появится в списке выше.",
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                )

                if (!iconPackStatus.isNullOrBlank()) {
                    Text(
                        text = iconPackStatus,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                androidx.compose.material3.OutlinedButton(
                    onClick = onResetIconPack,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Сбросить набор иконок")
                }
            }

            SettingsSection(title = "Темы MTZ", glassEnabled = settings.liquidGlassEnabled) {
                Text(
                    text = "Импортируй тему Xiaomi в формате .mtz. NeoOS применит совместимые обои, акцентный цвет и иконки, если архив содержит подходящие ресурсы.",
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f)
                )
                androidx.compose.material3.Button(
                    onClick = onChooseMtzTheme,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Выбрать MTZ-файл")
                }
                if (!mtzThemeStatus.isNullOrBlank()) {
                    Text(
                        text = mtzThemeStatus,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Text(
                    text = "Системные панели, экран блокировки и оформление других приложений не меняются: для этого нужны системные привилегии.",
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f)
                )
            }

            SettingsSection(title = "Рабочий стол", glassEnabled = settings.liquidGlassEnabled) {
                SettingSwitch(
                    title = "Подписи под значками",
                    checked = settings.showIconLabels,
                    onCheckedChange = { onSettingsChange(settings.copy(showIconLabels = it)) }
                )
                SettingSwitch(
                    title = "Строка поиска на рабочем столе",
                    checked = settings.homeSearchBarVisible,
                    onCheckedChange = { onSettingsChange(settings.copy(homeSearchBarVisible = it)) }
                )

                SettingSlider(
                    title = "Столбцы в меню приложений",
                    value = settings.appDrawerColumns.coerceIn(3, 7),
                    range = 3..7,
                    onValueChange = { onSettingsChange(settings.copy(appDrawerColumns = it)) }
                )
                SettingSlider(
                    title = "Количество столбцов",
                    value = settings.gridColumns.coerceIn(3, 5),
                    range = 3..5,
                    onValueChange = {
                        onSettingsChange(
                            settings.copy(gridColumns = it)
                        )
                    }
                )

                SettingSlider(
                    title = "Количество рядов",
                    value = settings.gridRows.coerceIn(3, 10),
                    range = 3..10,
                    onValueChange = {
                        onSettingsChange(settings.copy(gridRows = it))
                    }
                )

                SettingSlider(
                    title = "Количество страниц",
                    value = settings.pageCount.coerceIn(1, 9),
                    range = 1..9,
                    onValueChange = { count ->
                        onSettingsChange(
                            settings.copy(
                                pageCount = count,
                                currentPage = settings.currentPage.coerceAtMost(count - 1)
                            )
                        )
                    }
                )

                SettingSlider(
                    title = "Размер иконок",
                    value = settings.iconSizeDp,
                    range = 40..96,
                    onValueChange = {
                        onSettingsChange(
                            settings.copy(iconSizeDp = it)
                        )
                    }
                )
            }

            SettingsSection(title = "Док-панель", glassEnabled = settings.liquidGlassEnabled) {
                SettingSwitch(
                    title = "Показывать док-панель",
                    checked = settings.dockEnabled,
                    onCheckedChange = {
                        onSettingsChange(
                            settings.copy(dockEnabled = it)
                        )
                    }
                )

                SettingSlider(
                    title = "Количество значков",
                    value = settings.dockIconCount,
                    range = 3..8,
                    onValueChange = {
                        onSettingsChange(
                            settings.copy(dockIconCount = it)
                        )
                    }
                )
            }

            SettingsSection(title = "Часы", glassEnabled = settings.liquidGlassEnabled) {
                SettingSwitch(
                    title = "Показывать часы",
                    checked = settings.clockVisible,
                    onCheckedChange = {
                        onSettingsChange(
                            settings.copy(clockVisible = it)
                        )
                    }
                )

                SettingSlider(
                    title = "Размер часов",
                    value = settings.clockSizeSp,
                    range = 24..100,
                    onValueChange = {
                        onSettingsChange(
                            settings.copy(clockSizeSp = it)
                        )
                    }
                )
            }

            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun SettingsSection(
    title: String,
    glassEnabled: Boolean,
    content: @Composable () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
            .clip(RoundedCornerShape(26.dp))
            .background(
                if (glassEnabled) {
                    MaterialTheme.colorScheme.surface.copy(alpha = 0.72f)
                } else {
                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f)
                }
            )
            .then(
                if (glassEnabled) {
                    Modifier.border(
                        BorderStroke(
                            1.dp,
                            MaterialTheme.colorScheme.outline.copy(alpha = 0.24f)
                        ),
                        RoundedCornerShape(26.dp)
                    )
                } else Modifier
            )
            .padding(horizontal = 18.dp, vertical = 18.dp)
    ) {
        Text(
            text = title,
            fontSize = 17.sp,
            fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )

        Spacer(Modifier.height(14.dp))
        content()
    }
}

@Composable
private fun SettingSwitch(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            color = MaterialTheme.colorScheme.onSurface
        )

        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
}

@Composable
private fun SettingSlider(
    title: String,
    value: Int,
    range: IntRange,
    onValueChange: (Int) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = title,
                color = MaterialTheme.colorScheme.onSurface
            )

            Text(
                text = value.toString(),
                color = MaterialTheme.colorScheme.primary
            )
        }

        Slider(
            value = value.toFloat(),
            onValueChange = {
                onValueChange(it.roundToInt().coerceIn(range))
            },
            valueRange = range.first.toFloat()..range.last.toFloat(),
            steps = (range.last - range.first - 1).coerceAtLeast(0)
        )
    }
}
