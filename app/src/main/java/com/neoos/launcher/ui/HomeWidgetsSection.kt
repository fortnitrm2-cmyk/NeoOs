package com.neoos.launcher.ui

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.neoos.launcher.MainActivity
import com.neoos.launcher.widgets.HomeWidgetHost
import com.neoos.launcher.widgets.HomeWidgetPlacement

private tailrec fun Context.findActivity(): Activity? {
    return when (this) {
        is Activity -> this
        is ContextWrapper -> baseContext.findActivity()
        else -> null
    }
}

@Composable
fun HomeWidgetsSection() {
    val context = LocalContext.current
    val activity = context.findActivity() ?: return

    val widgetHost = remember(activity) {
        (activity as? MainActivity)?.neoWidgetHost
    } ?: return

    var widgetIds by remember(widgetHost) {
        mutableStateOf(widgetHost.loadWidgetIds())
    }

    var placements by remember(widgetHost) {
        mutableStateOf(widgetHost.loadWidgetPlacements())
    }

    var currentPage by remember(widgetHost) {
        mutableStateOf(
            widgetHost.loadCurrentPage()
                .coerceAtMost(widgetHost.loadPageCount() - 1)
        )
    }

    var pageCount by remember(widgetHost) {
        mutableStateOf(widgetHost.loadPageCount())
    }

    var pendingWidgetId by remember {
        mutableStateOf<Int?>(null)
    }

    var showWidgetPickerError by remember {
        mutableStateOf(false)
    }

    fun refreshWidgets() {
        widgetIds = widgetHost.loadWidgetIds()
        placements = widgetHost.loadWidgetPlacements()
    }

    fun updatePlacement(placement: HomeWidgetPlacement) {
        widgetHost.updateWidgetPlacement(placement)
        placements = widgetHost.loadWidgetPlacements()
    }

    val configureLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val id = pendingWidgetId
        pendingWidgetId = null

        if (id != null) {
            if (result.resultCode == Activity.RESULT_OK) {
                widgetHost.addWidgetId(id)
                refreshWidgets()
            } else {
                widgetHost.removeWidgetId(id)
                refreshWidgets()
            }
        }
    }

    val pickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val id = pendingWidgetId

        if (result.resultCode != Activity.RESULT_OK || id == null) {
            if (id != null) {
                widgetHost.removeWidgetId(id)
                refreshWidgets()
            }
            pendingWidgetId = null
            return@rememberLauncherForActivityResult
        }

        val providerInfo = widgetHost.manager.getAppWidgetInfo(id)

        if (providerInfo == null) {
            widgetHost.removeWidgetId(id)
            refreshWidgets()
            pendingWidgetId = null
            showWidgetPickerError = true
            return@rememberLauncherForActivityResult
        }

        val configureClass = providerInfo.configure

        if (configureClass != null) {
            val configureIntent = Intent(
                AppWidgetManager.ACTION_APPWIDGET_CONFIGURE
            ).apply {
                component = ComponentName(
                    providerInfo.provider.packageName,
                    configureClass.className
                )
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
            }

            configureLauncher.launch(configureIntent)
        } else {
            widgetHost.addWidgetId(id)
            refreshWidgets()
            pendingWidgetId = null
        }
    }

    fun openWidgetPicker() {
        val id = widgetHost.host.allocateAppWidgetId()
        pendingWidgetId = id

        val pickerIntent = Intent(
            AppWidgetManager.ACTION_APPWIDGET_PICK
        ).apply {
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
        }

        runCatching {
            pickerLauncher.launch(pickerIntent)
        }.onFailure {
            widgetHost.removeWidgetId(id)
            refreshWidgets()
            pendingWidgetId = null
            showWidgetPickerError = true
        }
    }

    val visibleWidgets = placements
        .filter { it.page == currentPage && it.appWidgetId in widgetIds }
        .sortedWith(compareBy<HomeWidgetPlacement> { it.row }.thenBy { it.column })

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Виджеты",
                color = Color.White,
                fontSize = 16.sp,
                modifier = Modifier.weight(1f)
            )

            Button(onClick = { openWidgetPicker() }) {
                Icon(Icons.Default.Add, contentDescription = null)
                Text("Добавить")
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            IconButton(
                enabled = currentPage > 0,
                onClick = {
                    currentPage--
                    widgetHost.saveCurrentPage(currentPage)
                }
            ) {
                Icon(
                    Icons.Default.KeyboardArrowLeft,
                    contentDescription = "Предыдущая страница",
                    tint = Color.White
                )
            }

            Text(
                text = "Страница ${currentPage + 1} из $pageCount",
                color = Color.White,
                modifier = Modifier.padding(horizontal = 12.dp)
            )

            IconButton(
                enabled = currentPage < pageCount - 1,
                onClick = {
                    currentPage++
                    widgetHost.saveCurrentPage(currentPage)
                }
            ) {
                Icon(
                    Icons.Default.KeyboardArrowRight,
                    contentDescription = "Следующая страница",
                    tint = Color.White
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center
        ) {
            TextButton(
                enabled = pageCount < 9,
                onClick = {
                    pageCount = (pageCount + 1).coerceAtMost(9)
                    widgetHost.savePageCount(pageCount)
                }
            ) {
                Text("＋ Добавить страницу")
            }

            TextButton(
                enabled = pageCount > 1,
                onClick = {
                    val newCount = pageCount - 1
                    pageCount = newCount
                    currentPage = currentPage.coerceAtMost(newCount - 1)

                    val moved = placements.map { placement ->
                        if (placement.page >= newCount) {
                            placement.copy(page = newCount - 1)
                        } else {
                            placement
                        }
                    }

                    widgetHost.savePageCount(newCount)
                    widgetHost.saveCurrentPage(currentPage)
                    widgetHost.saveWidgetPlacements(moved)
                    placements = moved
                }
            ) {
                Text("Удалить последнюю")
            }
        }

        if (visibleWidgets.isEmpty()) {
            Text(
                text = "На этой странице пока нет виджетов.",
                color = Color.White.copy(alpha = 0.6f),
                fontSize = 12.sp,
                modifier = Modifier.padding(vertical = 10.dp)
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 520.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(
                    items = visibleWidgets,
                    key = { it.appWidgetId }
                ) { placement ->
                    val id = placement.appWidgetId
                    val providerInfo = widgetHost.manager.getAppWidgetInfo(id)

                    if (providerInfo != null) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            color = Color.White.copy(alpha = 0.07f),
                            shape = androidx.compose.foundation.shape.RoundedCornerShape(20.dp)
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = providerInfo.loadLabel(
                                            context.packageManager
                                        ).toString(),
                                        color = Color.White,
                                        modifier = Modifier.weight(1f)
                                    )

                                    IconButton(
                                        onClick = {
                                            widgetHost.removeWidgetId(id)
                                            refreshWidgets()
                                        }
                                    ) {
                                        Icon(
                                            Icons.Default.Close,
                                            contentDescription = "Удалить виджет",
                                            tint = Color.White
                                        )
                                    }
                                }

                                AndroidView(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(
                                            min = (80 + placement.spanY * 55).dp,
                                            max = (120 + placement.spanY * 75).dp
                                        ),
                                    factory = { viewContext ->
                                        widgetHost.host.createView(
                                            viewContext,
                                            id,
                                            providerInfo
                                        )
                                    },
                                    update = { view ->
                                        view.setAppWidget(id, providerInfo)
                                    }
                                )

                                Spacer(Modifier.height(8.dp))

                                Text(
                                    text = "Размер: ${placement.spanX} × ${placement.spanY}",
                                    color = Color.White.copy(alpha = 0.8f),
                                    fontSize = 12.sp
                                )

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    TextButton(
                                        enabled = placement.spanX > 1,
                                        onClick = {
                                            updatePlacement(
                                                placement.copy(spanX = placement.spanX - 1)
                                            )
                                        }
                                    ) {
                                        Text("− ширина")
                                    }

                                    TextButton(
                                        enabled = placement.spanX < 8,
                                        onClick = {
                                            updatePlacement(
                                                placement.copy(spanX = placement.spanX + 1)
                                            )
                                        }
                                    ) {
                                        Text("+ ширина")
                                    }
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    TextButton(
                                        enabled = placement.spanY > 1,
                                        onClick = {
                                            updatePlacement(
                                                placement.copy(spanY = placement.spanY - 1)
                                            )
                                        }
                                    ) {
                                        Text("− высота")
                                    }

                                    TextButton(
                                        enabled = placement.spanY < 10,
                                        onClick = {
                                            updatePlacement(
                                                placement.copy(spanY = placement.spanY + 1)
                                            )
                                        }
                                    ) {
                                        Text("+ высота")
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    TextButton(
                                        enabled = currentPage > 0,
                                        onClick = {
                                            updatePlacement(
                                                placement.copy(page = currentPage - 1)
                                            )
                                        }
                                    ) {
                                        Text("← На предыдущую")
                                    }

                                    TextButton(
                                        enabled = currentPage < pageCount - 1,
                                        onClick = {
                                            updatePlacement(
                                                placement.copy(page = currentPage + 1)
                                            )
                                        }
                                    ) {
                                        Text("На следующую →")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showWidgetPickerError) {
        AlertDialog(
            onDismissRequest = { showWidgetPickerError = false },
            title = { Text("Не удалось открыть виджеты") },
            text = {
                Text(
                    "Системный каталог виджетов недоступен " +
                        "или выбранный виджет не удалось добавить."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = { showWidgetPickerError = false }
                ) {
                    Text("Понятно")
                }
            }
        )
    }
}