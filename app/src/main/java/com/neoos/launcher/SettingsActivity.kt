package com.neoos.launcher

import android.content.Intent
import android.net.Uri
import android.app.role.RoleManager
import android.os.Build
import android.provider.Settings
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.setContent
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewmodel.compose.viewModel
import com.neoos.launcher.home.HomeSettingsViewModel
import com.neoos.launcher.icons.IconPackRepository
import com.neoos.launcher.ui.CustomizationScreen
import com.neoos.launcher.ui.theme.NeoOSTheme
import com.neoos.launcher.themes.MtzThemeRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class SettingsActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            val settingsViewModel: HomeSettingsViewModel = viewModel()
            val settings by settingsViewModel.settings
            val context = this@SettingsActivity
            val roleManager = remember(context) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    context.getSystemService(RoleManager::class.java)
                } else {
                    null
                }
            }
            var isDefaultLauncher by remember { mutableStateOf(false) }
            val roleRequestLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.StartActivityForResult()
            ) {
                isDefaultLauncher = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    roleManager?.isRoleHeld(RoleManager.ROLE_HOME) == true
                } else {
                    false
                }
            }
            LaunchedEffect(roleManager) {
                isDefaultLauncher = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    roleManager?.isRoleHeld(RoleManager.ROLE_HOME) == true
                } else {
                    false
                }
            }

            val iconPackRepository = remember(context) {
                IconPackRepository(context)
            }
            val mtzThemeRepository = remember(context) {
                MtzThemeRepository(context)
            }
            val scope = rememberCoroutineScope()
            var refreshKey by remember { mutableStateOf(0) }
            var status by remember { mutableStateOf<String?>(null) }
            val installedPacks = remember(refreshKey) {
                iconPackRepository.installedPacks()
            }
            val activePack = remember(refreshKey) {
                iconPackRepository.activePackLabel()
            }

            val wallpaperPicker = rememberLauncherForActivityResult(
                ActivityResultContracts.OpenDocument()
            ) { uri ->
                if (uri != null) {
                    runCatching {
                        contentResolver.takePersistableUriPermission(
                            uri,
                            Intent.FLAG_GRANT_READ_URI_PERMISSION
                        )
                    }
                    settingsViewModel.updateSettings {
                        it.copy(wallpaperUri = uri.toString())
                    }
                }
            }

            val mtzPicker = rememberLauncherForActivityResult(
                ActivityResultContracts.OpenDocument()
            ) { uri ->
                if (uri != null) {
                    scope.launch {
                        val importedResult = withContext(Dispatchers.IO) {
                            mtzThemeRepository.importTheme(uri)
                        }
                        if (importedResult.isSuccess) {
                            val imported = importedResult.getOrThrow()
                            settingsViewModel.updateSettings { current ->
                                current.copy(
                                    wallpaperUri = imported.wallpaperUri ?: current.wallpaperUri,
                                    accentColor = imported.accentColor ?: current.accentColor
                                )
                            }
                            val iconResult = withContext(Dispatchers.IO) {
                                iconPackRepository.importArchiveFile(imported.archiveFile)
                            }
                            status = if (iconResult.isSuccess) {
                                "Применена тема «${imported.name}». Иконок: ${iconResult.getOrThrow()}."
                            } else {
                                "Применена тема «${imported.name}». Иконки не найдены или формат не поддержан."
                            }
                            settingsViewModel.updateSettings {
                                it.copy(iconPackVersion = it.iconPackVersion + 1)
                            }
                            refreshKey++
                        } else {
                            status = "Не удалось импортировать MTZ: ${importedResult.exceptionOrNull()?.message ?: "неизвестная ошибка"}"
                        }
                    }
                }
            }

            NeoOSTheme(
                themeMode = settings.themeMode,
                accentColor = settings.accentColor
            ) {
                CustomizationScreen(
                    settings = settings,
                    onSettingsChange = { updated ->
                        settingsViewModel.updateSettings { updated }
                    },
                    onSelectWallpaper = {
                        wallpaperPicker.launch(arrayOf("image/*"))
                    },
                    onClearWallpaper = {
                        settingsViewModel.updateSettings {
                            it.copy(wallpaperUri = null)
                        }
                    },
                    installedIconPacks = installedPacks,
                    activeIconPackLabel = activePack,
                    onRefreshInstalledPacks = { refreshKey++ },
                    iconPackStatus = status,
                    onSelectInstalledIconPack = { packageName ->
                        scope.launch {
                            val result = withContext(Dispatchers.IO) {
                                iconPackRepository.activateInstalledPack(packageName)
                            }
                            status = result.fold(
                                { "Подключено иконок: $it" },
                                { "Не удалось открыть набор: ${it.message ?: "ошибка"}" }
                            )
                            if (result.isSuccess) {
                                settingsViewModel.updateSettings {
                                    it.copy(iconPackVersion = it.iconPackVersion + 1)
                                }
                            }
                            refreshKey++
                        }
                    },
                    onImportZip = { url ->
                        scope.launch {
                            val result = withContext(Dispatchers.IO) {
                                iconPackRepository.importZipFromUrl(url)
                            }
                            status = result.fold(
                                { "Импортировано иконок: $it" },
                                { "Ошибка ZIP: ${it.message ?: "неизвестная ошибка"}" }
                            )
                            if (result.isSuccess) {
                                settingsViewModel.updateSettings {
                                    it.copy(iconPackVersion = it.iconPackVersion + 1)
                                }
                            }
                            refreshKey++
                        }
                    },
                    onOpenApkUrl = { url ->
                        runCatching {
                            val parsed = Uri.parse(url.trim())
                            require(parsed.scheme.equals("https", ignoreCase = true))
                            startActivity(Intent(Intent.ACTION_VIEW, parsed))
                            status = "Установи APK через Android, затем обнови список наборов."
                        }.onFailure {
                            status = "Для APK нужна корректная HTTPS-ссылка."
                        }
                    },
                    onResetIconPack = {
                        iconPackRepository.clear()
                        settingsViewModel.updateSettings {
                            it.copy(iconPackVersion = it.iconPackVersion + 1)
                        }
                        refreshKey++
                        status = "Используются стандартные иконки."
                    },
                    onChooseMtzTheme = {
                        mtzPicker.launch(arrayOf("*/*"))
                    },
                    mtzThemeStatus = status,
                    isDefaultLauncher = isDefaultLauncher,
                    onChooseDefaultLauncher = {
                        val request = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                            roleManager
                                ?.takeIf { it.isRoleAvailable(RoleManager.ROLE_HOME) }
                                ?.createRequestRoleIntent(RoleManager.ROLE_HOME)
                                ?: Intent(Settings.ACTION_HOME_SETTINGS)
                        } else {
                            Intent(Settings.ACTION_HOME_SETTINGS)
                        }
                        runCatching {
                            roleRequestLauncher.launch(request)
                        }
                    },
                    onBack = { finish() }
                )
            }
        }
    }
}
