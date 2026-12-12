package com.neoos.launcher.ui

import android.appwidget.AppWidgetHostView
import android.os.Build
import android.os.Bundle
import android.util.SizeF
import com.neoos.launcher.widgets.HomeWidgetPlacement

private const val WIDGET_COLUMNS = 4
private const val WIDGET_ROW_HEIGHT_DP = 170f
private const val WIDGET_HORIZONTAL_PADDING_DP = 16f
private const val WIDGET_VERTICAL_CONTROLS_DP = 190f

internal fun AppWidgetHostView.applyNeoWidgetSize(
    placement: HomeWidgetPlacement
) {
    val density = resources.displayMetrics.density
        .takeIf { it > 0f } ?: 1f

    val screenWidthDp =
        resources.displayMetrics.widthPixels / density

    // Отступы рабочего стола слева и справа.
    val workspaceWidthDp =
        (screenWidthDp - 44f).coerceAtLeast(1f)

    val cellWidthDp = workspaceWidthDp / WIDGET_COLUMNS

    val widgetWidthDp = (
        cellWidthDp * placement.spanX -
            WIDGET_HORIZONTAL_PADDING_DP
        ).coerceAtLeast(80f)

    // Высота карточки включает заголовок и элементы управления.
    val widgetHeightDp = (
        WIDGET_ROW_HEIGHT_DP * placement.spanY -
            WIDGET_VERTICAL_CONTROLS_DP
        ).coerceAtLeast(80f)

    val safeWidth = widgetWidthDp.toInt()
    val safeHeight = widgetHeightDp.toInt()

    val options = Bundle()

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        updateAppWidgetSize(
            options,
            listOf(
                SizeF(
                    safeWidth.toFloat(),
                    safeHeight.toFloat()
                )
            )
        )
    } else {
        @Suppress("DEPRECATION")
        updateAppWidgetSize(
            options,
            safeWidth,
            safeHeight,
            safeWidth,
            safeHeight
        )
    }

    requestLayout()
}