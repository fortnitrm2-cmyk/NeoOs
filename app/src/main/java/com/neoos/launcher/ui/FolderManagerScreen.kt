package com.neoos.launcher.ui

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.neoos.launcher.LauncherApp
import com.neoos.launcher.home.HomeFolder
import com.neoos.launcher.home.HomeFolderRepository

private val FolderBackground = Color(0xFF101116)
private val FolderSurface = Color(0xFF20232E)

@Composable
fun FolderManagerScreen(
    apps: List<LauncherApp>,
    onBack: () -> Unit,
    onLaunch: (LauncherApp) -> Unit
) {
    val context = LocalContext.current
    val repository = remember(context) {
        HomeFolderRepository(context)
    }

    var folders by remember {
        mutableStateOf(repository.loadFolders())
    }
    var selectedFolderId by remember {
        mutableStateOf<String?>(null)
    }
    var showCreateDialog by remember { mutableStateOf(false) }
    var showRenameDialog by remember { mutableStateOf(false) }
    var showAddAppsDialog by remember { mutableStateOf(false) }
    var folderName by remember { mutableStateOf("") }

    val selectedFolder = folders.firstOrNull {
        it.id == selectedFolderId
    }

    fun save(updated: List<HomeFolder>) {
        folders = updated
        repository.saveFolders(updated)
    }

    fun createFolder() {
        val name = folderName.trim()
        if (name.isNotEmpty()) {
            val folder = HomeFolder(name = name)
            save(folders + folder)
            selectedFolderId = folder.id
        }
        folderName = ""
        showCreateDialog = false
    }

    fun renameFolder() {
        val name = folderName.trim()
        if (name.isNotEmpty() && selectedFolder != null) {
            save(
                folders.map {
                    if (it.id == selectedFolder.id) {
                        it.copy(name = name)
                    } else {
                        it
                    }
                }
            )
        }
        folderName = ""
        showRenameDialog = false
    }

    fun addApp(packageName: String) {
        val folderId = selectedFolderId ?: return

        // Одно приложение не будет одновременно находиться
        // в нескольких папках.
        val updated = folders.map { folder ->
            when {
                folder.id == folderId ->
                    folder.copy(
                        packageNames = (
                            folder.packageNames + packageName
                        ).distinct()
                    )

                else ->
                    folder.copy(
                        packageNames =
                            folder.packageNames.filterNot {
                                it == packageName
                            }
                    )
            }
        }

        save(updated)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(FolderBackground)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp)
        ) {
            Spacer(Modifier.height(18.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = {
                        if (selectedFolderId != null) {
                            selectedFolderId = null
                        } else {
                            onBack()
                        }
                    }
                ) {
                    Icon(
                        Icons.Default.ArrowBack,
                        contentDescription = "Назад",
                        tint = Color.White
                    )
                }

                Column(
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = selectedFolder?.name ?: "Папки",
                        color = Color.White,
                        fontSize = 23.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = if (selectedFolder == null) {
                            "${folders.size} папок"
                        } else {
                            "${selectedFolder.packageNames.size} приложений"
                        },
                        color = Color.White.copy(alpha = 0.55f),
                        fontSize = 12.sp
                    )
                }

                if (selectedFolder == null) {
                    IconButton(
                        onClick = {
                            folderName = ""
                            showCreateDialog = true
                        }
                    ) {
                        Icon(
                            Icons.Default.Add,
                            contentDescription = "Создать папку",
                            tint = Color.White
                        )
                    }
                } else {
                    IconButton(
                        onClick = {
                            folderName = selectedFolder.name
                            showRenameDialog = true
                        }
                    ) {
                        Icon(
                            Icons.Default.Edit,
                            contentDescription = "Переименовать",
                            tint = Color.White
                        )
                    }
                }
            }

            Spacer(Modifier.height(20.dp))

            if (selectedFolder == null) {
                if (folders.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                Icons.Default.Folder,
                                contentDescription = null,
                                tint = Color.White.copy(alpha = 0.5f),
                                modifier = Modifier.size(54.dp)
                            )
                            Spacer(Modifier.height(12.dp))
                            Text(
                                "Папок пока нет",
                                color = Color.White.copy(alpha = 0.7f)
                            )
                            TextButton(
                                onClick = {
                                    folderName = ""
                                    showCreateDialog = true
                                }
                            ) {
                                Text("Создать первую папку")
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 24.dp)
                    ) {
                        items(
                            items = folders,
                            key = { it.id }
                        ) { folder ->
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        selectedFolderId = folder.id
                                    },
                                color = FolderSurface,
                                shape = RoundedCornerShape(20.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(18.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Default.Folder,
                                        contentDescription = null,
                                        tint = Color(0xFFB9AEFF),
                                        modifier = Modifier.size(30.dp)
                                    )
                                    Spacer(Modifier.width(14.dp))
                                    Column(
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(
                                            folder.name,
                                            color = Color.White,
                                            fontWeight = FontWeight.Medium
                                        )
                                        Text(
                                            "${folder.packageNames.size} приложений",
                                            color = Color.White.copy(alpha = 0.55f),
                                            fontSize = 12.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = { showAddAppsDialog = true },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Добавить приложения")
                    }

                    OutlinedButton(
                        onClick = {
                            save(folders.filterNot {
                                it.id == selectedFolder.id
                            })
                            selectedFolderId = null
                        }
                    ) {
                        Icon(
                            Icons.Default.Delete,
                            contentDescription = "Удалить папку"
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))

                val folderApps = apps.filter {
                    it.packageName in selectedFolder.packageNames
                }

                if (folderApps.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "В этой папке пока нет приложений",
                            color = Color.White.copy(alpha = 0.6f)
                        )
                    }
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(bottom = 24.dp)
                    ) {
                        items(
                            items = folderApps,
                            key = { it.packageName }
                        ) { app ->
                            Surface(
                                color = FolderSurface,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(
                                        start = 16.dp,
                                        top = 8.dp,
                                        bottom = 8.dp,
                                        end = 4.dp
                                    ),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        app.label,
                                        color = Color.White,
                                        modifier = Modifier
                                            .weight(1f)
                                            .clickable {
                                                onLaunch(app)
                                            }
                                            .padding(vertical = 10.dp)
                                    )
                                    IconButton(
                                        onClick = {
                                            save(
                                                folders.map { folder ->
                                                    if (folder.id == selectedFolder.id) {
                                                        folder.copy(
                                                            packageNames =
                                                                folder.packageNames.filterNot {
                                                                    it == app.packageName
                                                                }
                                                        )
                                                    } else {
                                                        folder
                                                    }
                                                }
                                            )
                                        }
                                    ) {
                                        Icon(
                                            Icons.Default.Close,
                                            contentDescription = "Убрать из папки",
                                            tint = Color.White.copy(alpha = 0.7f)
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

    if (showCreateDialog) {
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text("Новая папка") },
            text = {
                OutlinedTextField(
                    value = folderName,
                    onValueChange = { folderName = it },
                    singleLine = true,
                    label = { Text("Название") }
                )
            },
            confirmButton = {
                TextButton(onClick = { createFolder() }) {
                    Text("Создать")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) {
                    Text("Отмена")
                }
            }
        )
    }

    if (showRenameDialog) {
        AlertDialog(
            onDismissRequest = { showRenameDialog = false },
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
                TextButton(onClick = { renameFolder() }) {
                    Text("Сохранить")
                }
            },
            dismissButton = {
                TextButton(onClick = { showRenameDialog = false }) {
                    Text("Отмена")
                }
            }
        )
    }

    if (showAddAppsDialog && selectedFolder != null) {
        val availableApps = apps.filter {
            it.packageName !in selectedFolder.packageNames
        }

        AlertDialog(
            onDismissRequest = { showAddAppsDialog = false },
            title = { Text("Добавить приложение") },
            text = {
                if (availableApps.isEmpty()) {
                    Text("Нет доступных приложений")
                } else {
                    LazyColumn(
                        modifier = Modifier.heightIn(max = 380.dp)
                    ) {
                        items(
                            items = availableApps,
                            key = { it.packageName }
                        ) { app ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        addApp(app.packageName)
                                        showAddAppsDialog = false
                                    }
                                    .padding(vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    app.label,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f)
                                )
                                Icon(
                                    Icons.Default.Add,
                                    contentDescription = "Добавить"
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { showAddAppsDialog = false }
                ) {
                    Text("Готово")
                }
            }
        )
    }
}