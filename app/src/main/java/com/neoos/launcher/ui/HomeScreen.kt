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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun HomeScreen(appRepository: LauncherAppRepository) {
    val context = LocalContext.current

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

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF191B22),
                        Color(0xFF101116),
                        Color(0xFF0B0C10)
                    )
                )
            )
            .padding(horizontal = 18.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize()
        ) {
            Spacer(Modifier.height(34.dp))

            Text(
                text = "NeoOS",
                color = Color.White,
                fontSize = 34.sp,
                fontWeight = FontWeight.Light
            )

            Text(
                text = "Твой экран. Твои правила.",
                color = Color(0xFFB8BBC8),
                fontSize = 13.sp,
                fontWeight = FontWeight.Light
            )

            Spacer(Modifier.height(24.dp))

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

            Spacer(Modifier.height(22.dp))

            when {
                isLoading -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(
                            color = Color(0xFF1A73E8)
                        )
                    }
                }

                filteredApps.isEmpty() -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (apps.isEmpty()) {
                                "Приложения не найдены"
                            } else {
                                "Ничего не найдено"
                            },
                            color = Color(0xFFB8BBC8),
                            textAlign = TextAlign.Center
                        )
                    }
                }

                else -> {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(4),
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            top = 4.dp,
                            bottom = 28.dp
                        ),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(22.dp)
                    ) {
                        items(
                            items = filteredApps,
                            key = {
                                "${it.packageName}/${it.activityName}"
                            }
                        ) { app ->
                            AppTile(
                                app = app,
                                onClick = {
                                    appRepository.launch(app, context)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AppTile(
    app: LauncherApp,
    onClick: () -> Unit
) {
    val context = LocalContext.current

    val icon by produceState<androidx.compose.ui.graphics.ImageBitmap?>(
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

    var pressed by remember {
        mutableStateOf(false)
    }

    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .padding(
                horizontal = 2.dp,
                vertical = 4.dp
            ),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp),
            contentAlignment = Alignment.Center
        ) {
            if (icon != null) {
                Image(
                    bitmap = icon!!,
                    contentDescription = app.label,
                    modifier = Modifier
                        .height(56.dp)
                        .clip(RoundedCornerShape(17.dp)),
                    contentScale = ContentScale.Fit
                )
            } else {
                Box(
                    modifier = Modifier
                        .height(56.dp)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(17.dp))
                        .background(Color(0xFF303440)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = app.label.take(1).uppercase(),
                        color = Color.White,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Light
                    )
                }
            }
        }

        Spacer(Modifier.height(5.dp))

        Text(
            text = app.label,
            color = Color.White,
            fontSize = 11.sp,
            fontWeight = FontWeight.Light,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}
