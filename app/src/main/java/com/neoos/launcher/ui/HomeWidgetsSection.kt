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
import com.neoos.launcher.widgets.HomeWidgetHost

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
        (activity as? com.neoos.launcher.MainActivity)?.neoWidgetHost
    } ?: return

    var widgetIds by remember(widgetHost) {
        mutableStateOf(widgetHost.loadWidgetIds())
    }

    var pendingWidgetId by remember {
        mutableStateOf<Int?>(null)
    }

    var showWidgetPickerError by remember {
        mutableStateOf(false)
    }

    val configureLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val id = pendingWidgetId
        pendingWidgetId = null

        if (id != null) {
            if (result.resultCode == Activity.RESULT_OK) {
                widgetHost.addWidgetId(id)
                widgetIds = widgetHost.loadWidgetIds()
            } else {
                widgetHost.removeWidgetId(id)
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
            }
            pendingWidgetId = null
            return@rememberLauncherForActivityResult
        }

        val providerInfo = widgetHost.manager.getAppWidgetInfo(id)

        if (providerInfo == null) {
            widgetHost.removeWidgetId(id)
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
                putExtra(
                    AppWidgetManager.EXTRA_APPWIDGET_ID,
                    id
                )
            }

            configureLauncher.launch(configureIntent)
        } else {
            widgetHost.addWidgetId(id)
            widgetIds = widgetHost.loadWidgetIds()
            pendingWidgetId = null
        }
    }

    fun openWidgetPicker() {
        val id = widgetHost.host.allocateAppWidgetId()
        pendingWidgetId = id

        val pickerIntent = Intent(
            AppWidgetManager.ACTION_APPWIDGET_PICK
        ).apply {
            putExtra(
                AppWidgetManager.EXTRA_APPWIDGET_ID,
                id
            )
        }

        runCatching {
            pickerLauncher.launch(pickerIntent)
        }.onFailure {
            widgetHost.removeWidgetId(id)
            pendingWidgetId = null
            showWidgetPickerError = true
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth()
    ) {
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

            Button(
                onClick = { openWidgetPicker() }
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = null
                )
                Text("Добавить")
            }
        }

        if (widgetIds.isEmpty()) {
            Text(
                text = "Здесь будут виджеты установленных приложений.",
                color = Color.White.copy(alpha = 0.6f),
                fontSize = 12.sp,
                modifier = Modifier.padding(vertical = 10.dp)
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(
                    items = widgetIds,
                    key = { it }
                ) { id ->
                    val providerInfo =
                        widgetHost.manager.getAppWidgetInfo(id)

                    if (providerInfo != null) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            color = Color.White.copy(alpha = 0.07f),
                            shape = androidx.compose.foundation.shape.RoundedCornerShape(
                                20.dp
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp)
                            ) {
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
                                            widgetIds =
                                                widgetHost.loadWidgetIds()
                                        }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = "Удалить виджет",
                                            tint = Color.White
                                        )
                                    }
                                }

                                Spacer(Modifier.height(6.dp))

                                AndroidView(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(
                                            min = 100.dp,
                                            max = 360.dp
                                        ),
                                    factory = { viewContext ->
                                        widgetHost.host.createView(
                                            viewContext,
                                            id,
                                            providerInfo
                                        )
                                    },
                                    update = { view ->
                                        view.setAppWidget(
                                            id,
                                            providerInfo
                                        )
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showWidgetPickerError) {
        AlertDialog(
            onDismissRequest = {
                showWidgetPickerError = false
            },
            title = {
                Text("Не удалось открыть виджеты")
            },
            text = {
                Text(
                    "Системный каталог виджетов недоступен " +
                        "или выбранный виджет не удалось добавить."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showWidgetPickerError = false
                    }
                ) {
                    Text("Понятно")
                }
            }
        )
    }
}