package com.example.widgets

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context

class CompactWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        refresh(context, appWidgetIds)
    }

    override fun onEnabled(context: Context) {
        refresh(context, intArrayOf())
    }

    private fun refresh(context: Context, ids: IntArray) {
        WidgetUpdateCoordinator.dispatchWidgetRefresh(
            context = context,
            providerClass = this.javaClass,
            ids = ids,
            pendingResult = goAsync(),
            tag = "CompactWidget"
        )
    }
}
