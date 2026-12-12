
package com.neoos.launcher.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.neoos.launcher.LauncherApp
import com.neoos.launcher.home.HomeFolder

private val FolderTileBackground = Color(0xFF252A3A)
private val FolderAccent = Color(0xFFB9AEFF)

@Composable
fun HomeFoldersSection(
    folders: List<HomeFolder>,
    apps: List<LauncherApp>,
    onFoldersChange: (List<HomeFolder>) -> Unit,
    onLaunch: (LauncherApp) -> Unit,
    glassEnabled: Boolean = true
) {
    var selectedFolderId by rememberSaveable {
        mutableStateOf<String?>(null)
    }
    var menuFolderId by remember {
        mutableStateOf<String?>(null)
    }
    var showCreateDialog by remember {
        mutableStateOf(false)
    }
    var showRenameDialog by remember {
        mutableStateOf(false)
    }
    var showResizeDialog by remember {
        mutableStateOf(false)
    }
    var showAddAppsDialog by remember {
        mutableStateOf(false)
    }
    var folderName by remember {
        mutableStateOf("")
    }
    var resizeWidth by remember {
        mutableStateOf(1f)
    }
    var resizeHeight by remember {
        mutableStateOf(1f)
    }

    val selectedFolder = folders.firstOrNull {
        it.id == selectedFolderId
    }

    fun save(updated: List<HomeFolder>) {
        onFoldersChange(updated)
    }

    Column(
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Папки",
                color = Color.White.copy(alpha = 0.8f),
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f)
            )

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
        }

        if (folders.isEmpty()) {
            Text(
                text = "Нажми +, чтобы создать папку",
                color = Color.White.copy(alpha = 0.5f),
                fontSize = 12.sp,
                modifier = Modifier.padding(vertical = 8.dp)
            )
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                folders.forEach { folder ->
                    val folderApps = apps.filter {
                        it.packageName in folder.packageNames
                    }

                    Column(
                        modifier = Modifier
                            .width((88 * folder.widthCells.coerceIn(1, 4)).dp)
                            .height((104 * folder.heightCells.coerceIn(1, 4)).dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(
                                if (glassEnabled) Color.White.copy(alpha = 0.18f)
                                else FolderTileBackground
                            )
                            .then(
                                if (glassEnabled) Modifier.border(
                                    BorderStroke(1.dp, Color.White.copy(alpha = 0.30f)),
                                    RoundedCornerShape(20.dp)
                                ) else Modifier
                            )
                            .combinedClickable(
                                onClick = {
                                    selectedFolderId = folder.id
                                },
                                onLongClick = {
                                    menuFolderId = folder.id
                                }
                            )
                            .padding(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            Icons.Default.Folder,
                            contentDescription = null,
                            tint = FolderAccent,
                            modifier = Modifier.size(
                                (30 + folder.widthCells * 3).dp
                            )
                        )

                        Spacer(Modifier.height(6.dp))

                        Text(
                            text = folder.name,
                            color = Color.White,
                            fontSize = 11.sp,
                            maxLines = 2
                        )

                        Text(
                            text = "${folderApps.size}",
                            color = Color.White.copy(alpha = 0.55f),
                            fontSize = 10.sp
                        )
                    }

                    DropdownMenu(
                        expanded = menuFolderId == folder.id,
                        onDismissRequest = {
                            menuFolderId = null
                        }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Открыть") },
                            onClick = {
                                menuFolderId = null
                                selectedFolderId = folder.id
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Переименовать") },
                            onClick = {
                                menuFolderId = null
                                folderName = folder.name
                                selectedFolderId = folder.id
                                showRenameDialog = true
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Изменить размер") },
                            onClick = {
                                menuFolderId = null
                                selectedFolderId = folder.id
                                resizeWidth = folder.widthCells.toFloat()
                                resizeHeight = folder.heightCells.toFloat()
                                showResizeDialog = true
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Удалить папку") },
                            onClick = {
                                menuFolderId = null
                                save(folders.filterNot {
                                    it.id == folder.id
                                })
                            }
                        )
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        AlertDialog(
            onDismissRequest = {
                showCreateDialog = false
            },
            title = { Text("Новая папка") },
            text = {
                OutlinedTextField(
                    value = folderName,
                    onValueChange = { folderName = it },
                    singleLine = true,
                    label = { Text("Название папки") }
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val name = folderName.trim()
                        if (name.isNotEmpty()) {
                            save(
                                folders + HomeFolder(name = name)
                            )
                        }
                        showCreateDialog = false
                    }
                ) {
                    Text("Создать")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showCreateDialog = false }
                ) {
                    Text("Отмена")
                }
            }
        )
    }

    if (showRenameDialog && selectedFolder != null) {
        AlertDialog(
            onDismissRequest = {
                showRenameDialog = false
            },
            title = { Text("Переименовать папку") },
            text = {
                OutlinedTextField(
                    value = folderName,
                    onValueChange = { folderName = it },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val name = folderName.trim()
                        if (name.isNotEmpty()) {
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
                        showRenameDialog = false
                    }
                ) {
                    Text("Сохранить")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showRenameDialog = false }
                ) {
                    Text("Отмена")
                }
            }
        )
    }

    if (showResizeDialog && selectedFolder != null) {
        AlertDialog(
            onDismissRequest = {
                showResizeDialog = false
            },
            title = { Text("Размер: ${selectedFolder.name}") },
            text = {
                Column {
                    Text("Выбери размер папки", fontWeight = FontWeight.Medium)
                    Spacer(Modifier.height(12.dp))
                    listOf(1 to 1, 2 to 1, 2 to 2, 3 to 2, 3 to 3).forEach { (width, height) ->
                        TextButton(
                            onClick = {
                                resizeWidth = width.toFloat()
                                resizeHeight = height.toFloat()
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "${width} × ${height}" +
                                    if (resizeWidth.toInt() == width && resizeHeight.toInt() == height) "  ✓" else ""
                            )
                        }
                    }
                }
            }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        save(
                            folders.map {
                                if (it.id == selectedFolder.id) {
                                    it.copy(
                                        widthCells = resizeWidth.toInt(),
                                        heightCells = resizeHeight.toInt()
                                    )
                                } else {
                                    it
                                }
                            }
                        )
                        showResizeDialog = false
                    }
                ) {
                    Text("Применить")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showResizeDialog = false }
                ) {
                    Text("Отмена")
                }
            }
        )
    }

    if (selectedFolder != null && !showRenameDialog && !showResizeDialog &&
        !showAddAppsDialog
    ) {
        AlertDialog(
            onDismissRequest = {
                selectedFolderId = null
            },
            title = { Text(selectedFolder.name) },
            text = {
                val folderApps = apps.filter {
                    it.packageName in selectedFolder.packageNames
                }

                Column {
                    if (folderApps.isEmpty()) {
                        Text("Папка пока пустая")
                    } else {
                        androidx.compose.foundation.lazy.LazyColumn(
                            modifier = Modifier.heightIn(max = 300.dp)
                        ) {
                            items(
                                count = folderApps.size,
                                key = { index ->
                                    folderApps[index].packageName
                                }
                            ) { index ->
                                val app = folderApps[index]

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    TextButton(
                                        onClick = {
                                            selectedFolderId = null
                                            onLaunch(app)
                                        },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(app.label)
                                    }

                                    IconButton(
                                        onClick = {
                                            val updated = folders.map { current ->
                                                if (current.id == selectedFolder.id) {
                                                    current.copy(
                                                        packageNames =
                                                            current.packageNames.filterNot {
                                                                it == app.packageName
                                                            }
                                                    )
                                                } else {
                                                    current
                                                }
                                            }
                                            val remaining = updated.filterNot {
                                                it.id == selectedFolder.id &&
                                                    it.packageNames.isEmpty()
                                            }
                                            save(remaining)
                                            if (remaining.none { it.id == selectedFolder.id }) {
                                                selectedFolderId = null
                                            }
                                        }
                                    ) {
                                        Icon(
                                            Icons.Default.Close,
                                            contentDescription = "Убрать"
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showAddAppsDialog = true
                    }
                ) {
                    Text("Добавить приложения")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        selectedFolderId = null
                    }
                ) {
                    Text("Закрыть")
                }
            }
        )
    }

    if (showAddAppsDialog && selectedFolder != null) {
        val availableApps = apps.filter {
            it.packageName !in selectedFolder.packageNames
        }

        AlertDialog(
            onDismissRequest = {
                showAddAppsDialog = false
            },
            title = { Text("Добавить приложение") },
            text = {
                if (availableApps.isEmpty()) {
                    Text("Нет доступных приложений")
                } else {
                    androidx.compose.foundation.lazy.LazyColumn(
                        modifier = Modifier.heightIn(max = 360.dp)
                    ) {
                        items(
                            count = availableApps.size,
                            key = { index ->
                                availableApps[index].packageName
                            }
                        ) { index ->
                            val app = availableApps[index]

                            TextButton(
                                onClick = {
                                    val updated = folders.map { folder ->
                                        when {
                                            folder.id == selectedFolder.id ->
                                                folder.copy(
                                                    packageNames = (
                                                        folder.packageNames + app.packageName
                                                    ).distinct()
                                                )

                                            else ->
                                                folder.copy(
                                                    packageNames =
                                                        folder.packageNames.filterNot {
                                                            it == app.packageName
                                                        }
                                                )
                                        }
                                    }.filter { folder ->
                                        folder.id == selectedFolder.id ||
                                            folder.packageNames.isNotEmpty()
                                    }
                                    save(updated)
                                    showAddAppsDialog = false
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
                TextButton(
                    onClick = {
                        showAddAppsDialog = false
                    }
                ) {
                    Text("Готово")
                }
            }
        )
    }
}
