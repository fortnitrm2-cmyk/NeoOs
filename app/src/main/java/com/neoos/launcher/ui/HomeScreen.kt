package com.neoos.launcher.ui

import android.content.ComponentName
import android.graphics.drawable.Drawable
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import com.neoos.launcher.LauncherApp
import com.neoos.launcher.LauncherAppRepository
import com.neoos.launcher.home.HomeSettings
import com.neoos.launcher.home.HomeSettingsViewModel
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

private val NeoBackground = Color(0xFF101116)

@Composable
fun HomeScreen(
    appRepository: LauncherAppRepository,
    settingsViewModel: HomeSettingsViewModel
) {
    val settings by settingsViewModel.settings
    val context = LocalContext.current

    var showCustomization by rememberSaveable {
        mutableStateOf(false)
    }

    if (showCustomization) {
        CustomizationScreen(
            settings = settings,
            onSettingsChange = { updated ->
                settingsViewModel.updateSettings { updated }
            },
            onBack = {
                showCustomization = false
            }
        )
        return
    }

    var apps by remember {
        mutableStateOf<List<LauncherApp>>(emptyList())
    }

    var searchText by rememberSaveable {
        mutableStateOf("")
    }

    var isLoading by remember {
        mutableStateOf(true)
    }

    LaunchedEffect(appRepository) {
        isLoading = true
        apps = runCatching {
            appRepository.loadApps()
        }.getOrDefault(emptyList())
        isLoading = false
    }

    val filteredApps = remember(apps, searchText) {
        if (searchText.isBlank()) {
            apps
        } else {
            apps.filter {
                it.label.contains(searchText.trim(), ignoreCase = true)
            }
        }
    }

    val dockApps = remember(apps, settings.dockIconCount) {
        val preferred = listOf(
            listOf("phone", "телефон", "dialer"),
            listOf("message", "сообщ", "sms"),
            listOf("chrome", "browser", "браузер", "интернет"),
            listOf("camera", "камера")
        )

        preferred.mapNotNull { words ->
            apps.firstOrNull { app ->
                words.any { word ->
                    app.label.contains(word, ignoreCase = true)
                }
            }
        }.distinctBy { it.packageName }
            .let { selected ->
                (selected + apps.filterNot { it in selected })
                    .distinctBy { it.packageName }
                    .take(settings.dockIconCount.coerceIn(3, 8))
            }
    }

    val accent = Color(settings.accentColor)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(0xFF25283A),
                        Color(0xFF151722),
                        NeoBackground
                    )
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 18.dp)
        ) {
            Spacer(Modifier.height(24.dp))

            if (settings.clockVisible) {
                ClockHeader(
                    settings = settings,
                    accent = accent
                )
            }

            Spacer(Modifier.height(22.dp))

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
                        imageVector = Icons.Default.Search,
                        contentDescription = "Поиск"
                    )
                },
                shape = RoundedCornerShape(24.dp)
            )

            Spacer(Modifier.height(18.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Приложения",
                    modifier = Modifier.weight(1f),
                    color = Color.White.copy(alpha = 0.85f),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium
                )

                IconButton(
                    onClick = {
                        showCustomization = true
                    }
                ) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = "Персонализация",
                        tint = accent
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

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
                            color = Color.LightGray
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
                            text = "Приложения не найдены",
                            color = Color.LightGray
                        )
                    }
                }

                else -> {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(
                            settings.gridColumns.coerceIn(3, 8)
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentPadding = PaddingValues(
                            top = 4.dp,
                            bottom = 16.dp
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
                                compact = false,
                                iconSizeDp = settings.iconSizeDp,
                                onClick = {
                                    appRepository.launch(app, context)
                                }
                            )
                        }
                    }
                }
            }

            if (settings.dockEnabled) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp),
                    color = Color.White.copy(alpha = 0.10f),
                    shape = RoundedCornerShape(28.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                horizontal = 8.dp,
                                vertical = 10.dp
                            ),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        dockApps.forEach { app ->
                            AppTile(
                                app = app,
                                compact = true,
                                iconSizeDp = 48,
                                onClick = {
                                    appRepository.launch(app, context)
                                }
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
private fun ClockHeader(
    settings: HomeSettings,
    accent: Color
) {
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
        now.format(DateTimeFormatter.ofPattern("HH:mm"))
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

        Spacer(Modifier.height(12.dp))

        Text(
            text = "NEOOS",
            color = accent,
            fontSize = 11.sp,
            letterSpacing = 4.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun AppTile(
    app: LauncherApp,
    compact: Boolean,
    iconSizeDp: Int,
    onClick: () -> Unit
) {
    val context = LocalContext.current

    val icon by produceState<ImageBitmap?>(
        initialValue = null,
        key1 = app.packageName,
        key2 = app.activityName
    ) {
        value = withContext(Dispatchers.IO) {
            runCatching {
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
            .clickable(onClick = onClick)
            .padding(
                horizontal = 2.dp,
                vertical = 4.dp
            ),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier.size(
                if (compact) 48.dp else iconSizeDp.coerceIn(40, 96).dp
            ),
            contentAlignment = Alignment.Center
        ) {
            if (icon != null) {
                Image(
                    bitmap = icon!!,
                    contentDescription = app.label,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(16.dp)),
                    contentScale = ContentScale.Fit
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                        .background(Color(0xFF343747)),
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
            Spacer(Modifier.height(5.dp))

            Text(
                text = app.label,
                color = Color.White,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}