package com.example.widgets

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent

class FullScheduleWidgetProvider : AppWidgetProvider() {
    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == WidgetUpdateCoordinator.ACTION_WIDGET_REFRESH) {
            refresh(context, intArrayOf(), this.javaClass)
        }
    }

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        refresh(context, appWidgetIds, this.javaClass)
    }

    override fun onEnabled(context: Context) {
        refresh(context, intArrayOf(), this.javaClass)
    }

    private fun refresh(context: Context, ids: IntArray, providerClass: Class<*>) {
        WidgetUpdateCoordinator.dispatchWidgetRefresh(
            context = context,
            providerClass = providerClass,
            ids = ids,
            pendingResult = goAsync(),
            tag = "FullScheduleWidget"
        )
    }
}
