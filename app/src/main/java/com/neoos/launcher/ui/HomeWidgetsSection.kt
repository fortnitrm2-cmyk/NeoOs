package com.neoos.launcher.ui

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.weight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layoutId
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.neoos.launcher.MainActivity
import com.neoos.launcher.widgets.HomeWidgetHost
import com.neoos.launcher.widgets.HomeWidgetPlacement

private const val WIDGET_GRID_COLUMNS = 4
private val WIDGET_GRID_ROW_HEIGHT = 170.dp

private tailrec fun Context.findActivity(): Activity? {
    return when (this) {
        is Activity -> this
        is ContextWrapper -> baseContext.findActivity()
        else -> null
    }
}

private fun widgetsOverlap(
    first: HomeWidgetPlacement,
    second: HomeWidgetPlacement
): Boolean {
    if (first.page != second.page) return false

    val firstRight = first.column + first.spanX
    val secondRight = second.column + second.spanX
    val firstBottom = first.row + first.spanY
    val secondBottom = second.row + second.spanY

    return first.column < secondRight &&
        firstRight > second.column &&
        first.row < secondBottom &&
        firstBottom > second.row
}

private fun findFreeWidgetPlacement(
    preferred: HomeWidgetPlacement,
    existing: List<HomeWidgetPlacement>,
    columns: Int = WIDGET_GRID_COLUMNS
): HomeWidgetPlacement? {
    val safeSpanX = preferred.spanX.coerceIn(1, columns)
    val safeSpanY = preferred.spanY.coerceIn(1, 6)

    val candidates = buildList {
        val preferredRow = preferred.row.coerceAtLeast(0)

        for (rowOffset in 0..100) {
            val row = preferredRow + rowOffset

            for (column in 0..(columns - safeSpanX)) {
                add(
                    preferred.copy(
                        column = column,
                        row = row,
                        spanX = safeSpanX,
                        spanY = safeSpanY
                    )
                )
            }
        }
    }

    return candidates.firstOrNull { candidate ->
        existing.none { other ->
            other.appWidgetId != candidate.appWidgetId &&
                widgetsOverlap(candidate, other)
        }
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

    fun placeNewWidget(id: Int) {
        val current = widgetHost.loadWidgetPlacements()
        val original = current.firstOrNull {
            it.appWidgetId == id
        } ?: HomeWidgetPlacement(
            appWidgetId = id,
            page = currentPage
        )

        val preferred = original.copy(
            page = currentPage,
            column = 0,
            row = 0,
            spanX = 2,
            spanY = 2
        )

        val free = findFreeWidgetPlacement(
            preferred = preferred,
            existing = current
        )

        if (free != null) {
            widgetHost.updateWidgetPlacement(free)
        }

        refreshWidgets()
    }

    fun updatePlacement(
        requested: HomeWidgetPlacement,
        updateSize: Boolean = true
    ) {
        val existing = widgetHost.loadWidgetPlacements()

        val safe = requested.copy(
            page = requested.page.coerceIn(0, pageCount - 1),
            spanX = requested.spanX.coerceIn(1, WIDGET_GRID_COLUMNS),
            spanY = requested.spanY.coerceIn(1, 6)
        )

        val free = findFreeWidgetPlacement(
            preferred = safe,
            existing = existing
        ) ?: return

        widgetHost.updateWidgetPlacement(free)

        if (updateSize) {
            val density = context.resources.displayMetrics.density

            val availableWidthDp =
                context.resources.displayMetrics.widthPixels /
                    density - 44f

            val cellWidthDp =
                availableWidthDp / WIDGET_GRID_COLUMNS

            val options = Bundle().apply {
                putInt(
                    AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH,
                    (cellWidthDp * free.spanX).toInt()
                )
                putInt(
                    AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH,
                    (cellWidthDp * free.spanX).toInt()
                )
                putInt(
                    AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT,
                    (WIDGET_GRID_ROW_HEIGHT.value * free.spanY).toInt()
                )
                putInt(
                    AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT,
                    (WIDGET_GRID_ROW_HEIGHT.value * free.spanY).toInt()
                )
            }

            runCatching {
                widgetHost.manager.updateAppWidgetOptions(
                    free.appWidgetId,
                    options
                )
            }
        }

        refreshWidgets()
    }

    fun completeWidgetAddition(id: Int) {
        widgetHost.addWidgetId(id)
        placeNewWidget(id)
    }

    val configureLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val id = pendingWidgetId
        pendingWidgetId = null

        if (id != null) {
            if (result.resultCode == Activity.RESULT_OK) {
                completeWidgetAddition(id)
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
                putExtra(
                    AppWidgetManager.EXTRA_APPWIDGET_ID,
                    id
                )
            }

            configureLauncher.launch(configureIntent)
        } else {
            completeWidgetAddition(id)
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
            refreshWidgets()
            pendingWidgetId = null
            showWidgetPickerError = true
        }
    }

    val visibleWidgets = placements
        .filter {
            it.page == currentPage &&
                it.appWidgetId in widgetIds &&
                widgetHost.manager.getAppWidgetInfo(it.appWidgetId) != null
        }
        .sortedWith(
            compareBy<HomeWidgetPlacement> { it.row }
                .thenBy { it.column }
        )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 540.dp)
            .verticalScroll(rememberScrollState())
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

            Button(onClick = { openWidgetPicker() }) {
                Icon(
                    Icons.Default.Add,
                    contentDescription = null
                )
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
                    val moved = placements.map { placement ->
                        if (placement.page >= newCount) {
                            placement.copy(page = newCount - 1)
                        } else {
                            placement
                        }
                    }

                    pageCount = newCount
                    currentPage = currentPage.coerceAtMost(newCount - 1)

                    widgetHost.savePageCount(newCount)
                    widgetHost.saveCurrentPage(currentPage)
                    widgetHost.saveWidgetPlacements(moved)

                    placements = widgetHost.loadWidgetPlacements()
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
            val density = LocalDensity.current

            val rowHeightPx = with(density) {
                WIDGET_GRID_ROW_HEIGHT.roundToPx()
            }

            Layout(
                modifier = Modifier.fillMaxWidth(),
                content = {
                    visibleWidgets.forEach { placement ->
                        val id = placement.appWidgetId
                        val providerInfo =
                            widgetHost.manager.getAppWidgetInfo(id)

                        if (providerInfo != null) {
                            key(id) {
                                Surface(
                                    modifier = Modifier
                                        .layoutId(id)
                                        .fillMaxSize(),
                                    color = Color.White.copy(alpha = 0.08f),
                                    shape = androidx.compose.foundation.shape.RoundedCornerShape(
                                        16.dp
                                    )
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(8.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = providerInfo.loadLabel(
                                                    context.packageManager
                                                ).toString(),
                                                color = Color.White,
                                                fontSize = 12.sp,
                                                maxLines = 1,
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
                                                .weight(1f)
                                                .heightIn(min = 80.dp),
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

                                                view.applyNeoWidgetSize(placement)
                                            }
                                        )

                                        Text(
                                            text = "Позиция: ${placement.column + 1}, ${placement.row + 1}",
                                            color = Color.White.copy(alpha = 0.7f),
                                            fontSize = 10.sp
                                        )

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceEvenly,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            TextButton(
                                                enabled = placement.column > 0,
                                                onClick = {
                                                    updatePlacement(
                                                        placement.copy(
                                                            column = placement.column - 1
                                                        )
                                                    )
                                                }
                                            ) {
                                                Text("←")
                                            }

                                            TextButton(
                                                onClick = {
                                                    updatePlacement(
                                                        placement.copy(
                                                            row = placement.row - 1
                                                        )
                                                    )
                                                }
                                            ) {
                                                Text("↑")
                                            }

                                            TextButton(
                                                onClick = {
                                                    updatePlacement(
                                                        placement.copy(
                                                            row = placement.row + 1
                                                        )
                                                    )
                                                }
                                            ) {
                                                Text("↓")
                                            }

                                            TextButton(
                                                enabled = placement.column + placement.spanX < WIDGET_GRID_COLUMNS,
                                                onClick = {
                                                    updatePlacement(
                                                        placement.copy(
                                                            column = placement.column + 1
                                                        )
                                                    )
                                                }
                                            ) {
                                                Text("→")
                                            }
                                        }

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            TextButton(
                                                enabled = placement.spanX > 1,
                                                onClick = {
                                                    updatePlacement(
                                                        placement.copy(
                                                            spanX = placement.spanX - 1
                                                        )
                                                    )
                                                }
                                            ) {
                                                Text("− ширина")
                                            }

                                            TextButton(
                                                enabled = placement.spanX < WIDGET_GRID_COLUMNS,
                                                onClick = {
                                                    updatePlacement(
                                                        placement.copy(
                                                            spanX = placement.spanX + 1
                                                        )
                                                    )
                                                }
                                            ) {
                                                Text("+ ширина")
                                            }
                                        }

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            TextButton(
                                                enabled = placement.spanY > 1,
                                                onClick = {
                                                    updatePlacement(
                                                        placement.copy(
                                                            spanY = placement.spanY - 1
                                                        )
                                                    )
                                                }
                                            ) {
                                                Text("− высота")
                                            }

                                            TextButton(
                                                enabled = placement.spanY < 6,
                                                onClick = {
                                                    updatePlacement(
                                                        placement.copy(
                                                            spanY = placement.spanY + 1
                                                        )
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
                                                        placement.copy(
                                                            page = currentPage - 1,
                                                            column = 0,
                                                            row = 0
                                                        )
                                                    )
                                                }
                                            ) {
                                                Text("← Страница")
                                            }

                                            TextButton(
                                                enabled = currentPage < pageCount - 1,
                                                onClick = {
                                                    updatePlacement(
                                                        placement.copy(
                                                            page = currentPage + 1,
                                                            column = 0,
                                                            row = 0
                                                        )
                                                    )
                                                }
                                            ) {
                                                Text("Страница →")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            ) { measurables, constraints ->
                val width = constraints.maxWidth
                val cellWidth = width / WIDGET_GRID_COLUMNS

                val rowCount = visibleWidgets.maxOfOrNull {
                    it.row + it.spanY
                } ?: 1

                val totalHeight = rowCount * rowHeightPx

                val placeables = measurables.map { measurable ->
                    val id = measurable.layoutId as Int
                    val placement = visibleWidgets.first {
                        it.appWidgetId == id
                    }

                    val childWidth = (
                        cellWidth * placement.spanX
                    ).coerceAtMost(width)

                    val childHeight = (
                        rowHeightPx * placement.spanY
                    )

                    measurable.measure(
                        Constraints.fixed(
                            width = childWidth,
                            height = childHeight
                        )
                    )
                }

                layout(
                    width = width,
                    height = constraints.constrainHeight(totalHeight)
                ) {
                    placeables.forEachIndexed { index, placeable ->
                        val placement = visibleWidgets.first {
                            it.appWidgetId == measurables[index].layoutId as Int
                        }

                        placeable.place(
                            x = cellWidth * placement.column,
                            y = rowHeightPx * placement.row
                        )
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