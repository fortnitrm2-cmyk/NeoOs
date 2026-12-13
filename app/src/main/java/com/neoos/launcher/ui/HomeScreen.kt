package com.neoos.launcher.ui

import android.app.WallpaperManager
import android.app.role.RoleManager
import android.os.Build
import android.content.ComponentName
import android.content.Intent
import android.graphics.BitmapFactory
import android.graphics.drawable.Drawable
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items as lazyItems
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import com.neoos.launcher.LauncherApp
import com.neoos.launcher.LauncherAppRepository
import com.neoos.launcher.SettingsActivity
import com.neoos.launcher.home.HomeFolder
import com.neoos.launcher.home.HomeFolderRepository
import com.neoos.launcher.home.HomeSettings
import com.neoos.launcher.home.HomeSettingsViewModel
import com.neoos.launcher.icons.IconPackRepository
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val NeoBackground = Color(0xFF101116)
private val NeoSurface = Color(0xFF20232E)

@Composable
fun HomeScreen(
    appRepository: LauncherAppRepository,
    settingsViewModel: HomeSettingsViewModel
) {
    val settings by settingsViewModel.settings
    val context = LocalContext.current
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
    val folderRepository = remember(context) { HomeFolderRepository(context) }
    val appOrderRepository = remember(context) { com.neoos.launcher.home.HomeAppOrderRepository(context) }
    val iconPackRepository = remember(context) { IconPackRepository(context) }
    val scope = rememberCoroutineScope()
    var iconPackRevision by remember { mutableStateOf(0) }
    var iconPackStatus by remember { mutableStateOf<String?>(null) }
    val installedIconPacks = remember(iconPackRevision) { iconPackRepository.installedPacks() }
    val activeIconPackLabel = remember(iconPackRevision) { iconPackRepository.activePackLabel() }

    var folders by remember(folderRepository) {
        mutableStateOf(folderRepository.loadFolders())
    }

    var showCustomization by rememberSaveable { mutableStateOf(false) }
    var showAppDrawer by rememberSaveable { mutableStateOf(false) }
    var apps by remember { mutableStateOf<List<LauncherApp>>(emptyList()) }
    var savedAppOrder by remember { mutableStateOf<List<String>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }

    val wallpaperPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            settingsViewModel.updateSettings {
                it.copy(wallpaperUri = uri.toString())
            }
        }
    }

    LaunchedEffect(appRepository) {
        isLoading = true
        apps = runCatching {
            appRepository.loadApps()
        }.getOrDefault(emptyList())
        savedAppOrder = appOrderRepository.order(apps.map { it.packageName })
        isLoading = false
    }

    val orderedApps = remember(apps, savedAppOrder) {
        val byPackage = apps.associateBy { it.packageName }
        savedAppOrder.mapNotNull { byPackage[it] } + apps.filterNot { it.packageName in savedAppOrder }
    }

    if (!settings.setupCompleted) {
        FirstRunSetupScreen(
            isDefaultLauncher = isDefaultLauncher,
            onOpenSettings = {
                context.startActivity(Intent(context, SettingsActivity::class.java))
            },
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
            onComplete = {
                settingsViewModel.updateSettings {
                    it.copy(setupCompleted = true)
                }
            }
        )
        return
    }

    if (showCustomization) {
        CustomizationScreen(
            settings = settings,
            onSettingsChange = { updated ->
                settingsViewModel.updateSettings { updated }
            },
            onSelectWallpaper = {
                wallpaperPicker.launch(arrayOf("image/*"))
            },
            onClearWallpaper = {
                settingsViewModel.updateSettings { it.copy(wallpaperUri = null) }
            },
            installedIconPacks = installedIconPacks,
            activeIconPackLabel = activeIconPackLabel,
            onRefreshInstalledPacks = { iconPackRevision++ },
            iconPackStatus = iconPackStatus,
            onSelectInstalledIconPack = { packageName ->
                scope.launch {
                    val result = withContext(Dispatchers.IO) {
                        iconPackRepository.activateInstalledPack(packageName)
                    }
                    iconPackStatus = result.fold(
                        { "Подключено иконок: $it" },
                        { "Не удалось открыть набор: ${it.message ?: "ошибка"}" }
                    )
                    iconPackRevision++
                }
            },
            onImportZip = { url ->
                scope.launch {
                    val result = withContext(Dispatchers.IO) {
                        iconPackRepository.importZipFromUrl(url)
                    }
                    iconPackStatus = result.fold(
                        { "Импортировано иконок: $it" },
                        { "Ошибка ZIP: ${it.message ?: "неизвестная ошибка"}" }
                    )
                    iconPackRevision++
                }
            },
            onOpenApkUrl = { url ->
                runCatching {
                    val parsed = Uri.parse(url.trim())
                    require(parsed.scheme.equals("https", ignoreCase = true))
                    context.startActivity(Intent(Intent.ACTION_VIEW, parsed))
                    iconPackStatus = "Установи APK через Android, затем выбери его в списке наборов."
                }.onFailure {
                    iconPackStatus = "Для APK нужна корректная HTTPS-ссылка."
                }
            },
            onResetIconPack = {
                iconPackRepository.clear()
                iconPackRevision++
                iconPackStatus = "Используются стандартные иконки приложений."
            },
            onBack = { showCustomization = false }
        )
        return
    }

    val dockApps = remember(apps, settings.dockIconCount) {
        val preferredWords = listOf(
            listOf("phone", "телефон", "dialer"),
            listOf("message", "сообщ", "sms"),
            listOf("chrome", "browser", "браузер", "интернет"),
            listOf("camera", "камера")
        )

        val preferred = preferredWords.mapNotNull { words ->
            apps.firstOrNull { app ->
                words.any { word ->
                    app.label.contains(word, ignoreCase = true)
                }
            }
        }

        (preferred + apps)
            .distinctBy { it.packageName }
            .take(settings.dockIconCount.coerceIn(3, 8))
    }

    val pageCount = settings.pageCount.coerceIn(1, 9)
    val currentPage = settings.currentPage.coerceIn(0, pageCount - 1)

    val appsInsideFolders = remember(folders) {
        folders.flatMap { it.packageNames }.toSet()
    }
    val screenWidthDp = LocalConfiguration.current.screenWidthDp
    val adaptiveGridColumns = when {
        screenWidthDp >= 900 -> 9
        screenWidthDp >= 720 -> 7
        screenWidthDp >= 600 -> 6
        else -> settings.gridColumns.coerceIn(3, 5)
    }
    val adaptiveGridRows = if (screenWidthDp >= 900) 6 else settings.gridRows.coerceIn(3, 10)
    val appsPerPage = adaptiveGridColumns * adaptiveGridRows

    val desktopApps = remember(
        orderedApps,
        adaptiveGridColumns,
        appsInsideFolders,
        currentPage
    ) {
        orderedApps.filterNot {
            it.packageName in appsInsideFolders
        }.drop(currentPage * appsPerPage).take(appsPerPage)
    }

    LaunchedEffect(settings.currentPage, settings.pageCount) {
        if (settings.currentPage != currentPage || settings.pageCount != pageCount) {
            settingsViewModel.updateSettings {
                it.copy(
                    pageCount = pageCount,
                    currentPage = currentPage
                )
            }
        }
    }

    if (showAppDrawer) {
        AppDrawer(
            apps = apps,
            settings = settings,
            isLoading = isLoading,
            onBack = { showAppDrawer = false },
            onLaunch = { app ->
                appRepository.launch(app, context)
            },
            iconPackRevision = iconPackRevision + settings.iconPackVersion
        )
    } else {
        HomeWorkspace(
            settings = settings,
            gridColumns = adaptiveGridColumns,
            gridRows = adaptiveGridRows,
            desktopApps = desktopApps,
            allApps = apps,
            folders = folders,
            onFoldersChange = { updated ->
                folders = updated
                folderRepository.saveFolders(updated)
            },
            dockApps = dockApps,
            onOpenSettings = {
                context.startActivity(Intent(context, SettingsActivity::class.java))
            },
            onOpenDrawer = { showAppDrawer = true },
            onOpenCustomization = { showCustomization = true },
            onReorderApps = { draggedApp, targetApp ->
                val fromIndex = savedAppOrder.indexOf(draggedApp.packageName)
                val targetIndex = savedAppOrder.indexOf(targetApp.packageName)
                if (fromIndex >= 0 && targetIndex >= 0 && fromIndex != targetIndex) {
                    savedAppOrder = appOrderRepository.move(
                        savedAppOrder,
                        fromIndex,
                        targetIndex
                    )
                    appOrderRepository.save(savedAppOrder)
                }
            },
            onLaunch = { app ->
                appRepository.launch(app, context)
            },
            iconPackRevision = iconPackRevision + settings.iconPackVersion,
            onPageChange = { page ->
                settingsViewModel.updateSettings {
                    it.copy(currentPage = page.coerceIn(0, pageCount - 1))
                }
            },
            modifier = Modifier
        )
    }
}


@Composable
private fun rememberWallpaperImage(uriString: String?): ImageBitmap? {
    val context = LocalContext.current
    val wallpaper by produceState<ImageBitmap?>(
        initialValue = null,
        key1 = uriString
    ) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                if (uriString.isNullOrBlank()) {
                    WallpaperManager.getInstance(context).drawable
                        ?.toBitmap(width = 1080, height = 1920)
                        ?.asImageBitmap()
                } else {
                    val uri = Uri.parse(uriString)
                    val bounds = BitmapFactory.Options().apply {
                        inJustDecodeBounds = true
                    }
                    context.contentResolver.openInputStream(uri)?.use {
                        BitmapFactory.decodeStream(it, null, bounds)
                    }
                    val largest = maxOf(bounds.outWidth, bounds.outHeight)
                    val sample = if (largest > 2048) {
                        (largest / 2048).coerceAtLeast(1)
                    } else {
                        1
                    }
                    val options = BitmapFactory.Options().apply {
                        inSampleSize = sample
                    }
                    context.contentResolver.openInputStream(uri)?.use {
                        BitmapFactory.decodeStream(it, null, options)?.asImageBitmap()
                    }
                }
            }.getOrNull()
        }
    }
    return wallpaper
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun HomeWorkspace(
    settings: HomeSettings,
    gridColumns: Int,
    gridRows: Int,
    desktopApps: List<LauncherApp>,
    allApps: List<LauncherApp>,
    folders: List<HomeFolder>,
    onFoldersChange: (List<HomeFolder>) -> Unit,
    dockApps: List<LauncherApp>,
    onOpenSettings: () -> Unit,
    onOpenDrawer: () -> Unit,
    onOpenCustomization: () -> Unit,
    onReorderApps: (LauncherApp, LauncherApp) -> Unit,
    onLaunch: (LauncherApp) -> Unit,
    iconPackRevision: Int,
    onPageChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = Color(settings.accentColor)
    val currentPage = settings.currentPage.coerceIn(0, settings.pageCount.coerceIn(1, 9) - 1)
    val pageFolders = remember(folders, currentPage) {
        folders.filter { it.pageIndex == currentPage }
    }
    val wallpaper = rememberWallpaperImage(settings.wallpaperUri)
    var showHomeActions by remember { mutableStateOf(false) }
    var editMode by remember { mutableStateOf(false) }
    var appTileBounds by remember { mutableStateOf<Map<String, Rect>>(emptyMap()) }
    var dropTargetPackage by remember { mutableStateOf<String?>(null) }
    var folderTileBounds by remember { mutableStateOf<Map<String, Rect>>(emptyMap()) }
    var dropTargetFolderId by remember { mutableStateOf<String?>(null) }
    var selectedFolderId by remember { mutableStateOf<String?>(null) }
    var addingAppsToFolderId by remember { mutableStateOf<String?>(null) }
    var folderMenuId by remember { mutableStateOf<String?>(null) }
    var renameFolderId by remember { mutableStateOf<String?>(null) }
    var resizeFolderId by remember { mutableStateOf<String?>(null) }
    var resizeWidth by remember { mutableStateOf(1) }
    var resizeHeight by remember { mutableStateOf(1) }
    var folderName by remember { mutableStateOf("") }

    Box(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(editMode, settings.currentPage, settings.pageCount) {
                if (!editMode) {
                    var dragDistance = 0f
                    detectVerticalDragGestures(
                        onVerticalDrag = { change, amount ->
                            change.consume()
                            dragDistance += amount
                        },
                        onDragEnd = {
                            if (dragDistance < -85f) onOpenDrawer()
                            dragDistance = 0f
                        },
                        onDragCancel = { dragDistance = 0f }
                    )
                }
            }
            .pointerInput(editMode, settings.currentPage, settings.pageCount) {
                if (!editMode) {
                    var dragDistance = 0f
                    detectHorizontalDragGestures(
                        onHorizontalDrag = { change, amount ->
                            change.consume()
                            dragDistance += amount
                        },
                        onDragEnd = {
                            val page = settings.currentPage.coerceIn(0, settings.pageCount.coerceIn(1, 9) - 1)
                            val count = settings.pageCount.coerceIn(1, 9)
                            when {
                                dragDistance < -70f && page < count - 1 -> onPageChange(page + 1)
                                dragDistance > 70f && page > 0 -> onPageChange(page - 1)
                            }
                            dragDistance = 0f
                        },
                        onDragCancel = { dragDistance = 0f }
                    )
                }
            }
    ) {
        if (wallpaper != null) {
            Image(
                bitmap = wallpaper,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        } else {
            Box(
                modifier = Modifier.fillMaxSize().background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF46566F), Color(0xFF26364C), Color(0xFF172333))
                    )
                )
            )
        }

        // A restrained scrim keeps labels legible without turning the wallpaper into a card UI.
        Box(
            modifier = Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    listOf(Color.Black.copy(alpha = 0.10f), Color.Transparent, Color.Black.copy(alpha = 0.18f))
                )
            )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 18.dp)
                .padding(top = 10.dp, bottom = 8.dp)
        ) {
            if (editMode) {
                Surface(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
                    color = Color.Black.copy(alpha = 0.48f),
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f))
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Редактирование", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                            Text("Удерживай значок и перетащи для перемещения", color = Color.White.copy(alpha = 0.72f), fontSize = 11.sp)
                        }
                        TextButton(onClick = { editMode = false }) {
                            Text("Готово", color = Color.White)
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = LocalDateTime.now().format(DateTimeFormatter.ofPattern("EEE, d MMM", Locale.getDefault())),
                    color = Color.White.copy(alpha = 0.92f),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = { showHomeActions = true }) {
                    Icon(Icons.Default.MoreVert, contentDescription = "Действия рабочего стола", tint = Color.White)
                }
                IconButton(onClick = onOpenSettings) {
                    Icon(Icons.Default.Settings, contentDescription = "Настройки", tint = Color.White)
                }
            }

            if (settings.clockVisible) {
                ClockHeader(settings)
            } else {
                Spacer(Modifier.height(14.dp))
            }

            Spacer(Modifier.height(14.dp))

            if (settings.homeSearchBarVisible) {
            Surface(
                onClick = onOpenDrawer,
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(28.dp),
                color = if (settings.liquidGlassEnabled) {
                    Color.White.copy(alpha = 0.62f)
                } else {
                    Color.White.copy(alpha = 0.94f)
                },
                border = if (settings.liquidGlassEnabled) {
                    BorderStroke(1.dp, Color.White.copy(alpha = 0.42f))
                } else null,
                shadowElevation = if (settings.liquidGlassEnabled) 5.dp else 2.dp
            ) {
                Row(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Search, contentDescription = null, tint = Color(0xFF46515F))
                    Spacer(Modifier.size(12.dp))
                    Text("Поиск приложений", color = Color(0xFF46515F), fontSize = 15.sp)
                }
            }
            Spacer(Modifier.height(18.dp))
            }

            LazyVerticalGrid(
                columns = GridCells.Fixed(gridColumns),
                modifier = Modifier.weight(1f).fillMaxWidth(),
                userScrollEnabled = true,
                contentPadding = PaddingValues(top = 4.dp, bottom = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                items(
                    items = desktopApps,
                    key = { "${it.packageName}/${it.activityName}" }
                ) { app ->
                    AppTile(
                        app = app,
                        iconSizeDp = settings.iconSizeDp,
                        compact = false,
                        dragEnabled = true,
                        onClick = { if (!editMode) onLaunch(app) },
                        iconPackRevision = iconPackRevision,
                        editMode = editMode,
                        showLabel = settings.showIconLabels,
                        isDropTarget = dropTargetPackage == app.packageName,
                        onDragPosition = { dragPoint ->
                            dropTargetPackage = if (dragPoint == null) null else {
                                desktopApps.firstOrNull { candidate ->
                                    candidate.packageName != app.packageName &&
                                        appTileBounds[candidate.packageName]?.contains(dragPoint) == true
                                }?.packageName
                            }
                            dropTargetFolderId = if (dragPoint == null) null else {
                                pageFolders.firstOrNull { folder ->
                                    folderTileBounds[folder.id]?.contains(dragPoint) == true
                                }?.id
                            }
                        },
                        onDropTo = { dropPoint ->
                            val targetFolder = pageFolders.firstOrNull { folder ->
                                folderTileBounds[folder.id]?.contains(dropPoint) == true
                            }
                            if (targetFolder != null) {
                                onFoldersChange(
                                    folders.map { folder ->
                                        if (folder.id == targetFolder.id) {
                                            folder.copy(
                                                packageNames = (folder.packageNames + app.packageName).distinct()
                                            )
                                        } else {
                                            folder.copy(
                                                packageNames = folder.packageNames.filterNot {
                                                    it == app.packageName
                                                }
                                            )
                                        }
                                    }.filter { it.packageNames.isNotEmpty() }
                                )
                            } else {
                                val target = desktopApps.firstOrNull { candidate ->
                                    candidate.packageName != app.packageName &&
                                        appTileBounds[candidate.packageName]?.contains(dropPoint) == true
                                }
                                if (target != null) {
                                    if (editMode) {
                                        onReorderApps(app, target)
                                    } else {
                                        onFoldersChange(
                                            folders + HomeFolder(
                                                name = target.label,
                                                packageNames = listOf(target.packageName, app.packageName),
                                                pageIndex = currentPage
                                            )
                                        )
                                    }
                                }
                            }
                        },
                        onPositioned = { bounds ->
                            if (appTileBounds[app.packageName] != bounds) {
                                appTileBounds = appTileBounds + (app.packageName to bounds)
                            }
                        },
                    )
                }

                items(
                    items = pageFolders,
                    key = { "folder/${it.id}" },
                    span = { folder -> GridItemSpan(folder.widthCells.coerceIn(1, gridColumns)) }
                ) { folder ->
                    val folderApps = allApps.filter { it.packageName in folder.packageNames }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height((96 * folder.heightCells.coerceIn(1, 4)).dp)
                            .onGloballyPositioned { coordinates ->
                                val bounds = coordinates.boundsInRoot()
                                if (folderTileBounds[folder.id] != bounds) {
                                    folderTileBounds = folderTileBounds + (folder.id to bounds)
                                }
                            }
                            .clip(RoundedCornerShape(18.dp))
                            .background(
                                if (dropTargetFolderId == folder.id) {
                                    Color(0xFF9CCBFF).copy(alpha = 0.26f)
                                } else Color.Transparent
                            )
                            .combinedClickable(
                                onClick = { selectedFolderId = folder.id },
                                onLongClick = { folderMenuId = folder.id }
                            )
                            .padding(horizontal = 2.dp, vertical = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier.size(settings.iconSizeDp.coerceIn(40, 96).dp),
                            contentAlignment = Alignment.Center
                        ) {
                            if (folderApps.isEmpty()) {
                                Icon(
                                    Icons.Default.Folder,
                                    contentDescription = null,
                                    tint = Color(0xFFD6CBFF),
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    folderApps.take(4).chunked(2).forEach { iconRow ->
                                        Row(horizontalArrangement = Arrangement.Center) {
                                            iconRow.forEach { folderApp ->
                                                AppTile(
                                                    app = folderApp,
                                                    iconSizeDp = 16,
                                                    compact = true,
                                                    onClick = { selectedFolderId = folder.id },
                                                    iconPackRevision = iconPackRevision
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            Text(
                                text = folderApps.size.toString(),
                                color = Color.White,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .clip(CircleShape)
                                    .background(Color(0xFF514A78))
                                    .padding(horizontal = 5.dp, vertical = 2.dp)
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = folder.name,
                            color = Color.White,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                    }
                    DropdownMenu(
                        expanded = folderMenuId == folder.id,
                        onDismissRequest = { folderMenuId = null }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Открыть") },
                            onClick = {
                                folderMenuId = null
                                selectedFolderId = folder.id
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Переименовать") },
                            onClick = {
                                folderMenuId = null
                                folderName = folder.name
                                renameFolderId = folder.id
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Изменить размер") },
                            onClick = {
                                folderMenuId = null
                                resizeFolderId = folder.id
                                resizeWidth = folder.widthCells.coerceIn(1, 4)
                                resizeHeight = folder.heightCells.coerceIn(1, 4)
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Удалить папку") },
                            onClick = {
                                folderMenuId = null
                                onFoldersChange(folders.filterNot { it.id == folder.id })
                            }
                        )
                    }
                }
            }

            HomeWidgetsSection(
                currentPage = settings.currentPage.coerceIn(0, settings.pageCount.coerceIn(1, 9) - 1),
                pageCount = settings.pageCount.coerceIn(1, 9),
                glassEnabled = settings.liquidGlassEnabled
            )

            Spacer(Modifier.height(6.dp))


            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 8.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(settings.pageCount.coerceIn(1, 9)) { index ->
                    val selected = index == settings.currentPage.coerceIn(0, settings.pageCount.coerceIn(1, 9) - 1)
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 4.dp)
                            .size(if (selected) 7.dp else 5.dp)
                            .clip(CircleShape)
                            .background(if (selected) Color.White else Color.White.copy(alpha = 0.48f))
                            .clickable { onPageChange(index) }
                    )
                }
            }

            val selectedFolder = folders.firstOrNull { it.id == selectedFolderId }
            if (selectedFolder != null) {
                val folderApps = allApps.filter { it.packageName in selectedFolder.packageNames }
                Dialog(onDismissRequest = { selectedFolderId = null }) {
                    Surface(
                        modifier = Modifier.fillMaxWidth().padding(8.dp),
                        shape = RoundedCornerShape(28.dp),
                        color = if (settings.liquidGlassEnabled) {
                            Color(0xE62A2E3A)
                        } else {
                            Color(0xFF20232E)
                        },
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f)),
                        shadowElevation = 18.dp
                    ) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    selectedFolder.name,
                                    color = Color.White,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(onClick = { addingAppsToFolderId = selectedFolder.id }) {
                                    Text("Добавить", color = Color(0xFFD6CBFF))
                                }
                                IconButton(onClick = { selectedFolderId = null }) {
                                    Icon(Icons.Default.Close, contentDescription = "Закрыть", tint = Color.White)
                                }
                            }
                            if (folderApps.isEmpty()) {
                                Text(
                                    "Папка пока пуста",
                                    color = Color.White.copy(alpha = 0.68f),
                                    modifier = Modifier.padding(vertical = 20.dp)
                                )
                            } else {
                                LazyVerticalGrid(
                                    columns = GridCells.Fixed(3),
                                    modifier = Modifier.fillMaxWidth().heightIn(max = 360.dp),
                                    contentPadding = PaddingValues(vertical = 8.dp),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    items(folderApps, key = { it.packageName }) { app ->
                                        Box {
                                            AppTile(
                                                app = app,
                                                iconSizeDp = 44,
                                                compact = false,
                                                onClick = {
                                                    selectedFolderId = null
                                                    onLaunch(app)
                                                },
                                                iconPackRevision = iconPackRevision
                                            )
                                            IconButton(
                                                onClick = {
                                                    onFoldersChange(
                                                        folders.map { folder ->
                                                            if (folder.id == selectedFolder.id) {
                                                                folder.copy(
                                                                    packageNames = folder.packageNames.filterNot {
                                                                        it == app.packageName
                                                                    }
                                                                )
                                                            } else folder
                                                        }.filter { it.packageNames.isNotEmpty() }
                                                    )
                                                },
                                                modifier = Modifier.align(Alignment.TopEnd).size(24.dp)
                                            ) {
                                                Icon(
                                                    Icons.Default.Close,
                                                    contentDescription = "Убрать из папки",
                                                    tint = Color.White,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            val folderToAddApps = folders.firstOrNull { it.id == addingAppsToFolderId }
            if (folderToAddApps != null) {
                val availableApps = allApps.filter {
                    it.packageName !in folderToAddApps.packageNames
                }
                AlertDialog(
                    onDismissRequest = { addingAppsToFolderId = null },
                    title = { Text("Добавить приложения") },
                    text = {
                        if (availableApps.isEmpty()) {
                            Text("Все приложения уже находятся в этой папке")
                        } else {
                            androidx.compose.foundation.lazy.LazyColumn(
                                modifier = Modifier.heightIn(max = 360.dp)
                            ) {
                                lazyItems(availableApps, key = { it.packageName }) { app ->
                                    TextButton(
                                        onClick = {
                                            onFoldersChange(
                                                folders.map { folder ->
                                                    if (folder.id == folderToAddApps.id) {
                                                        folder.copy(
                                                            packageNames = (folder.packageNames + app.packageName).distinct()
                                                        )
                                                    } else folder
                                                }
                                            )
                                            addingAppsToFolderId = null
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(app.label)
                                    }
                                }
                            }
                        }
                    },
                    confirmButton = {
                        TextButton(onClick = { addingAppsToFolderId = null }) {
                            Text("Готово")
                        }
                    }
                )
            }

            val folderToRename = folders.firstOrNull { it.id == renameFolderId }
            if (folderToRename != null) {
                AlertDialog(
                    onDismissRequest = { renameFolderId = null },
                    title = { Text("Переименовать папку") },
                    text = {
                        OutlinedTextField(
                            value = folderName,
                            onValueChange = { folderName = it },
                            singleLine = true,
                            label = { Text("Название") }
                        )
                    },
                    confirmButton = {
                        TextButton(
                            onClick = {
                                val name = folderName.trim()
                                if (name.isNotEmpty()) {
                                    onFoldersChange(
                                        folders.map { folder ->
                                            if (folder.id == folderToRename.id) folder.copy(name = name)
                                            else folder
                                        }
                                    )
                                }
                                renameFolderId = null
                            }
                        ) { Text("Сохранить") }
                    },
                    dismissButton = {
                        TextButton(onClick = { renameFolderId = null }) { Text("Отмена") }
                    }
                )
            }

            val folderToResize = folders.firstOrNull { it.id == resizeFolderId }
            if (folderToResize != null) {
                AlertDialog(
                    onDismissRequest = { resizeFolderId = null },
                    title = { Text("Размер папки") },
                    text = {
                        Column {
                            listOf(1 to 1, 2 to 1, 2 to 2, 3 to 2, 3 to 3).forEach { (width, height) ->
                                TextButton(
                                    onClick = {
                                        resizeWidth = width
                                        resizeHeight = height
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        "${width} × ${height}" +
                                            if (resizeWidth == width && resizeHeight == height) "  ✓" else ""
                                    )
                                }
                            }
                        }
                    },
                    confirmButton = {
                        TextButton(
                            onClick = {
                                onFoldersChange(
                                    folders.map { folder ->
                                        if (folder.id == folderToResize.id) {
                                            folder.copy(widthCells = resizeWidth, heightCells = resizeHeight)
                                        } else folder
                                    }
                                )
                                resizeFolderId = null
                            }
                        ) { Text("Применить") }
                    },
                    dismissButton = {
                        TextButton(onClick = { resizeFolderId = null }) { Text("Отмена") }
                    }
                )
            }

            if (settings.dockEnabled && dockApps.isNotEmpty()) {
                Surface(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp),
                    color = if (settings.liquidGlassEnabled) {
                        Color.White.copy(alpha = 0.58f)
                    } else {
                        Color.White.copy(alpha = 0.92f)
                    },
                    shape = RoundedCornerShape(30.dp),
                    border = if (settings.liquidGlassEnabled) {
                        BorderStroke(1.dp, Color.White.copy(alpha = 0.46f))
                    } else null,
                    shadowElevation = if (settings.liquidGlassEnabled) 7.dp else 2.dp
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        dockApps.forEach { app ->
                            AppTile(
                                app = app,
                                iconSizeDp = 44,
                                compact = true,
                                onClick = { onLaunch(app) },
                                iconPackRevision = iconPackRevision,
                                showLabel = settings.showIconLabels
                            )
                        }
                    }
                }
            }
        }

        if (showHomeActions) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.30f))
                    .clickable { showHomeActions = false },
                contentAlignment = Alignment.BottomCenter
            ) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 18.dp)
                        .clickable(enabled = false) {},
                    shape = RoundedCornerShape(28.dp),
                    color = Color(0xFFF4F1FA),
                    shadowElevation = 12.dp
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text(
                            if (editMode) "Режим редактирования" else "Настройки рабочего стола",
                            color = Color(0xFF20212A),
                            fontSize = 18.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            HomeAction(Modifier.weight(1f), "Обои и стиль", "Изменить внешний вид") {
                                showHomeActions = false
                                onOpenCustomization()
                            }
                            HomeAction(Modifier.weight(1f), if (editMode) "Готово" else "Изменить экран", if (editMode) "Завершить" else "Переместить значки") {
                                editMode = !editMode
                                showHomeActions = false
                            }
                            HomeAction(Modifier.weight(1f), "Приложения", "Открыть список") {
                                showHomeActions = false
                                onOpenDrawer()
                            }
                            HomeAction(Modifier.weight(1f), "Настройки", "Рабочий стол") {
                                showHomeActions = false
                                onOpenSettings()
                            }
                        }
                        TextButton(onClick = { showHomeActions = false }) {
                            Text("Готово", color = Color(0xFF4656A8))
                        }
                    }
                }
            }
        }

    }
}


@Composable
private fun HomeAction(
    modifier: Modifier,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = Color.White
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Text(title, color = Color(0xFF252631), fontSize = 13.sp, fontWeight = FontWeight.Medium)
            Spacer(Modifier.height(4.dp))
            Text(subtitle, color = Color(0xFF686A76), fontSize = 10.sp)
        }
    }
}

@Composable
private fun AppDrawer(
    apps: List<LauncherApp>,
    settings: HomeSettings,
    isLoading: Boolean,
    onBack: () -> Unit,
    onLaunch: (LauncherApp) -> Unit,
    iconPackRevision: Int
) {
    var searchText by rememberSaveable {
        mutableStateOf("")
    }

    val sortedApps = remember(apps) { apps.sortedBy { it.label.lowercase(Locale.getDefault()) } }
    val filteredApps = remember(sortedApps, searchText) {
        if (searchText.isBlank()) {
            sortedApps
        } else {
            sortedApps.filter {
                it.label.contains(
                    searchText.trim(),
                    ignoreCase = true
                )
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        val wallpaper = rememberWallpaperImage(settings.wallpaperUri)
        if (wallpaper != null) {
            Image(
                bitmap = wallpaper,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(NeoBackground)
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.30f))
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 20.dp)
        ) {
            Spacer(Modifier.height(18.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.Default.ArrowBack,
                        contentDescription = "На рабочий стол",
                        tint = Color.White
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Приложения",
                        color = Color.White,
                        fontSize = 23.sp,
                        fontWeight = FontWeight.Normal
                    )

                    Text(
                        text = "${filteredApps.size} из ${apps.size}",
                        color = Color.White.copy(alpha = 0.55f),
                        fontSize = 12.sp
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(28.dp),
                color = if (settings.liquidGlassEnabled) {
                    Color.White.copy(alpha = 0.72f)
                } else {
                    Color.White.copy(alpha = 0.94f)
                },
                border = if (settings.liquidGlassEnabled) {
                    BorderStroke(1.dp, Color.White.copy(alpha = 0.38f))
                } else null,
                shadowElevation = if (settings.liquidGlassEnabled) 5.dp else 3.dp
            ) {
                OutlinedTextField(
                    value = searchText,
                    onValueChange = { searchText = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    placeholder = { Text("Поиск приложений", color = Color(0xFF687080)) },
                    leadingIcon = {
                        Icon(Icons.Default.Search, contentDescription = "Поиск", tint = Color(0xFF46515F))
                    },
                    shape = RoundedCornerShape(28.dp),
                    colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color(0xFF20232E),
                        unfocusedTextColor = Color(0xFF20232E),
                        focusedBorderColor = Color.Transparent,
                        unfocusedBorderColor = Color.Transparent,
                        cursorColor = Color(0xFF4656A8)
                    )
                )
            }

            Spacer(Modifier.height(18.dp))

            when {
                isLoading -> {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "Загрузка приложений…",
                            color = Color.White.copy(alpha = 0.7f)
                        )
                    }
                }

                filteredApps.isEmpty() -> {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "Ничего не найдено",
                            color = Color.White.copy(alpha = 0.65f)
                        )
                    }
                }

                else -> {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(settings.appDrawerColumns.coerceIn(3, 7)),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentPadding = PaddingValues(
                            top = 4.dp,
                            bottom = 24.dp
                        ),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(18.dp)
                    ) {
                        items(
                            items = filteredApps,
                            key = {
                                "${it.packageName}/${it.activityName}"
                            }
                        ) { app ->
                            AppTile(
                                app = app,
                                iconSizeDp = 48,
                                compact = false,
                                onClick = { onLaunch(app) },
                            iconPackRevision = iconPackRevision
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ClockHeader(settings: HomeSettings) {
    var now by remember {
        mutableStateOf(LocalDateTime.now())
    }

    LaunchedEffect(Unit) {
        while (true) {
            now = LocalDateTime.now()
            delay(1000)
        }
    }

    val time = remember(now) {
        now.format(
            DateTimeFormatter.ofPattern("HH:mm")
        )
    }

    val date = remember(now) {
        now.format(
            DateTimeFormatter.ofPattern(
                "EEEE, d MMMM",
                Locale("ru")
            )
        ).replaceFirstChar {
            it.uppercase()
        }
    }

    Column {
        Text(
            text = time,
            color = Color.White,
            fontSize = settings.clockSizeSp.coerceIn(24, 100).sp,
            fontWeight = FontWeight.ExtraLight,
            letterSpacing = (-2).sp
        )

        Text(
            text = date,
            color = Color.White.copy(alpha = 0.72f),
            fontSize = 15.sp
        )
    }
}

@Composable
private fun AppTile(
    app: LauncherApp,
    iconSizeDp: Int,
    compact: Boolean,
    dragEnabled: Boolean = false,
    onClick: () -> Unit,
    iconPackRevision: Int = 0,
    editMode: Boolean = false,
    showLabel: Boolean = true,
    onDropTo: (Offset) -> Unit = {},
    onDragPosition: (Offset?) -> Unit = {},
    isDropTarget: Boolean = false,
    onPositioned: (Rect) -> Unit = {},
) {
    val context = LocalContext.current
    val iconPackRepository = remember(context) { IconPackRepository(context) }
    val activeIconPack = iconPackRepository.activePackLabel()

    val icon by produceState<ImageBitmap?>(
        initialValue = null,
        key1 = "${app.packageName}/${app.activityName}/$activeIconPack/$iconPackRevision"
    ) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                iconPackRepository.loadIconBitmap(
                    app.packageName,
                    app.activityName
                )?.let { return@runCatching it.asImageBitmap() }

                val drawable: Drawable =
                    context.packageManager.getActivityIcon(
                        ComponentName(
                            app.packageName,
                            app.activityName
                        )
                    )

                drawable.toBitmap(
                    width = 128,
                    height = 128
                ).asImageBitmap()
            }.getOrNull()
        }
    }

    var layoutCoordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }
    var isDragging by remember { mutableStateOf(false) }
    var dragOffset by remember { mutableStateOf(Offset.Zero) }
    var dropPoint by remember { mutableStateOf(Offset.Unspecified) }

    Column(
        modifier = Modifier
            .onGloballyPositioned { coordinates ->
                layoutCoordinates = coordinates
                onPositioned(coordinates.boundsInRoot())
            }
            .graphicsLayer {
                translationX = dragOffset.x
                translationY = dragOffset.y
                scaleX = if (isDragging) 1.06f else 1f
                scaleY = if (isDragging) 1.06f else 1f
            }
            .clip(RoundedCornerShape(18.dp))
            .then(
                if (isDropTarget) {
                    Modifier.border(
                        BorderStroke(2.dp, Color(0xFF9CCBFF)),
                        RoundedCornerShape(18.dp)
                    ).background(Color(0xFF9CCBFF).copy(alpha = 0.16f), RoundedCornerShape(18.dp))
                } else Modifier
            )
            .pointerInput(app.packageName, compact, dragEnabled) {
                if (dragEnabled && !compact) {
                    detectDragGesturesAfterLongPress(
                        onDragStart = { start ->
                            isDragging = true
                            dragOffset = Offset.Zero
                            dropPoint = layoutCoordinates?.localToRoot(start) ?: Offset.Unspecified
                            onDragPosition(dropPoint.takeIf { it.isSpecified })
                        },
                        onDrag = { change, amount ->
                            change.consume()
                            dragOffset += amount
                            dropPoint = layoutCoordinates?.localToRoot(change.position) ?: dropPoint
                            onDragPosition(dropPoint.takeIf { it.isSpecified })
                        },
                        onDragEnd = {
                            isDragging = false
                            dragOffset = Offset.Zero
                            if (dropPoint.isSpecified) onDropTo(dropPoint)
                            onDragPosition(null)
                            dropPoint = Offset.Unspecified
                        },
                        onDragCancel = {
                            isDragging = false
                            dragOffset = Offset.Zero
                            onDragPosition(null)
                            dropPoint = Offset.Unspecified
                        }
                    )
                }
            }
            .clickable(onClick = onClick)
            .padding(
                horizontal = 2.dp,
                vertical = 4.dp
            ),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier.size(
                iconSizeDp.coerceIn(if (compact) 16 else 40, 96).dp
            ),
            contentAlignment = Alignment.Center
        ) {
            if (icon != null) {
                Image(
                    bitmap = icon!!,
                    contentDescription = app.label,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(15.dp)),
                    contentScale = ContentScale.Fit
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                        .background(NeoSurface),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = app.label.take(1).uppercase(),
                        color = Color.White,
                        fontSize = 23.sp
                    )
                }
            }
        }

        if (editMode) {
            Text("✥", color = Color.White, fontSize = 12.sp)
        }

        if (!compact && showLabel) {
            Spacer(Modifier.height(6.dp))

            Text(
                text = app.label,
                color = Color.White,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }


}