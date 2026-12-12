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
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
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
        isLoading = false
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

    val appsInsideFolders = remember(folders) {
        folders.flatMap { it.packageNames }.toSet()
    }

    val pageCount = settings.pageCount.coerceIn(1, 9)
    val currentPage = settings.currentPage.coerceIn(0, pageCount - 1)
    val screenWidthDp = LocalConfiguration.current.screenWidthDp
    val adaptiveGridColumns = when {
        screenWidthDp >= 900 -> 9
        screenWidthDp >= 720 -> 7
        screenWidthDp >= 600 -> 6
        else -> settings.gridColumns.coerceIn(3, 5)
    }
    val appsPerPage = adaptiveGridColumns * 2

    val desktopApps = remember(
        apps,
        adaptiveGridColumns,
        appsInsideFolders,
        currentPage
    ) {
        apps.filterNot {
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
                .pointerInput(showAppDrawer) {
                    var dragDistance = 0f

                    detectVerticalDragGestures(
                        onVerticalDrag = { change, amount ->
                            change.consume()
                            dragDistance += amount
                        },
                        onDragEnd = {
                            if (dragDistance < -85f) {
                                showAppDrawer = true
                            }
                            dragDistance = 0f
                        },
                        onDragCancel = {
                            dragDistance = 0f
                        }
                    )
                }
                .pointerInput(currentPage, pageCount) {
                    var dragDistance = 0f

                    detectHorizontalDragGestures(
                        onHorizontalDrag = { change, amount ->
                            change.consume()
                            dragDistance += amount
                        },
                        onDragEnd = {
                            when {
                                dragDistance < -70f && currentPage < pageCount - 1 ->
                                    settingsViewModel.updateSettings {
                                        it.copy(currentPage = currentPage + 1)
                                    }
                                dragDistance > 70f && currentPage > 0 ->
                                    settingsViewModel.updateSettings {
                                        it.copy(currentPage = currentPage - 1)
                                    }
                            }
                            dragDistance = 0f
                        },
                        onDragCancel = { dragDistance = 0f }
                    )
                }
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
    desktopApps: List<LauncherApp>,
    allApps: List<LauncherApp>,
    folders: List<HomeFolder>,
    onFoldersChange: (List<HomeFolder>) -> Unit,
    dockApps: List<LauncherApp>,
    onOpenSettings: () -> Unit,
    onLaunch: (LauncherApp) -> Unit,
    iconPackRevision: Int,
    onPageChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = Color(settings.accentColor)
    var showWorkspaceMenu by remember { mutableStateOf(false) }
    val context = LocalContext.current

    val wallpaper = rememberWallpaperImage(settings.wallpaperUri)

    Box(
        modifier = modifier
            .fillMaxSize()
    ) {
        if (wallpaper != null) {
            Image(
                bitmap = wallpaper!!,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0xFF292D40),
                                Color(0xFF191C28),
                                NeoBackground
                            )
                        )
                    )
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = if (wallpaper != null) 0.14f else 0f))
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 22.dp)
        ) {
            Spacer(Modifier.height(18.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Spacer(Modifier.weight(1f))
                IconButton(onClick = onOpenSettings) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = "Настройки",
                        tint = Color.White.copy(alpha = 0.85f)
                    )
                }
            }

            Spacer(Modifier.height(30.dp))

            if (settings.clockVisible) {
                ClockHeader(settings)
            }

            Spacer(Modifier.height(28.dp))

            Spacer(Modifier.height(12.dp))
            if (desktopApps.isNotEmpty()) {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(gridColumns),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(210.dp),
                    userScrollEnabled = false,
                    contentPadding = PaddingValues(vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    items(
                        items = desktopApps,
                        key = {
                            "${it.packageName}/${it.activityName}"
                        }
                    ) { app ->
                        AppTile(
                            app = app,
                            iconSizeDp = settings.iconSizeDp,
                            compact = false,
                            onClick = { onLaunch(app) },
                            iconPackRevision = iconPackRevision
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            HomeWidgetsSection(
                currentPage = settings.currentPage.coerceIn(0, settings.pageCount.coerceIn(1, 9) - 1),
                pageCount = settings.pageCount.coerceIn(1, 9)
            )

            Spacer(Modifier.height(12.dp))

            HomeFoldersSection(
                folders = folders,
                apps = allApps,
                onFoldersChange = onFoldersChange,
                onLaunch = onLaunch
            )

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .combinedClickable(
                        onClick = {},
                        onLongClick = {
                            showWorkspaceMenu = true
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                DropdownMenu(
                    expanded = showWorkspaceMenu,
                    onDismissRequest = {
                        showWorkspaceMenu = false
                    }
                ) {
                    DropdownMenuItem(
                        text = {
                            Text("Настройки рабочего стола")
                        },
                        leadingIcon = {
                            Icon(
                                Icons.Default.Settings,
                                contentDescription = null
                            )
                        },
                        onClick = {
                            showWorkspaceMenu = false
                            onOpenSettings()
                        }
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 14.dp),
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
                            .background(
                                if (selected) accent
                                else Color.White.copy(alpha = 0.35f)
                            )
                            .clickable { onPageChange(index) }
                    )
                }
            }

            if (settings.dockEnabled && dockApps.isNotEmpty()) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp),
                    color = Color.White.copy(alpha = 0.11f),
                    shape = RoundedCornerShape(30.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                horizontal = 8.dp,
                                vertical = 12.dp
                            ),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        dockApps.forEach { app ->
                            AppTile(
                                app = app,
                                iconSizeDp = 46,
                                compact = true,
                                onClick = { onLaunch(app) },
                            iconPackRevision = iconPackRevision
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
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

    val filteredApps = remember(apps, searchText) {
        if (searchText.isBlank()) {
            apps
        } else {
            apps.filter {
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
                        text = "Все приложения",
                        color = Color.White,
                        fontSize = 23.sp,
                        fontWeight = FontWeight.Normal
                    )

                    Text(
                        text = "${apps.size} приложений",
                        color = Color.White.copy(alpha = 0.55f),
                        fontSize = 12.sp
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            OutlinedTextField(
                value = searchText,
                onValueChange = { searchText = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                placeholder = {
                    Text("Поиск приложений")
                },
                leadingIcon = {
                    Icon(
                        Icons.Default.Search,
                        contentDescription = "Поиск"
                    )
                },
                shape = RoundedCornerShape(22.dp)
            )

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
                        columns = GridCells.Adaptive(minSize = 76.dp),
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
    onClick: () -> Unit,
    iconPackRevision: Int = 0
) {
    val context = LocalContext.current
    val iconPackRepository = remember(context) { IconPackRepository(context) }
    val activeIconPack = iconPackRepository.activePackLabel()
    var showAppMenu by remember {
        mutableStateOf(false)
    }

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

    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(18.dp))
            .combinedClickable(
                onClick = onClick,
                onLongClick = {
                    showAppMenu = true
                }
            )
            .padding(
                horizontal = 2.dp,
                vertical = 4.dp
            ),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier.size(
                iconSizeDp.coerceIn(40, 96).dp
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

        if (!compact) {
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

    DropdownMenu(
        expanded = showAppMenu,
        onDismissRequest = {
            showAppMenu = false
        }
    ) {
        DropdownMenuItem(
            text = { Text("Открыть") },
            onClick = {
                showAppMenu = false
                onClick()
            }
        )

        DropdownMenuItem(
            text = {
                Text("Сведения о приложении")
            },
            onClick = {
                showAppMenu = false

                runCatching {
                    context.startActivity(
                        Intent(
                            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                            Uri.parse("package:${app.packageName}")
                        )
                    )
                }
            }
        )
    }
}