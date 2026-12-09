package com.example.nospoiler

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.widget.RemoteViews

/**
 * Home-screen widget: scrollable list of all future matches,
 * nearest first. The refresh button reloads the data and scrolls
 * back to the top (the nearest match). Past matches simply
 * disappear; nothing about results is ever shown.
 */
class MatchWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        for (id in appWidgetIds) {
            appWidgetManager.updateAppWidget(id, buildViews(context, id))
        }
        appWidgetManager.notifyAppWidgetViewDataChanged(appWidgetIds, R.id.widget_list)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_REFRESH) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(
                ComponentName(context, MatchWidgetProvider::class.java)
            )
            for (id in ids) {
                val views = buildViews(context, id)
                if (Build.VERSION.SDK_INT >= 31) {
                    views.setScrollPosition(R.id.widget_list, 0)
                }
                manager.updateAppWidget(id, views)
            }
            manager.notifyAppWidgetViewDataChanged(ids, R.id.widget_list)
        }
    }

    private fun buildViews(context: Context, appWidgetId: Int): RemoteViews {
        val layout = if (ThemeStore.isDark(context)) R.layout.widget_layout_dark else R.layout.widget_layout
        val views = RemoteViews(context.packageName, layout)

        val serviceIntent = Intent(context, MatchWidgetService::class.java).apply {
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
            data = Uri.parse(toUri(Intent.URI_INTENT_SCHEME))
        }
        views.setRemoteAdapter(R.id.widget_list, serviceIntent)
        views.setEmptyView(R.id.widget_list, R.id.widget_empty)

        val openIntent = PendingIntent.getActivity(
            context, 0, Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        views.setPendingIntentTemplate(R.id.widget_list, openIntent)
        views.setOnClickPendingIntent(R.id.widget_header, openIntent)

        val refreshIntent = PendingIntent.getBroadcast(
            context, 1,
            Intent(context, MatchWidgetProvider::class.java).setAction(ACTION_REFRESH),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        views.setOnClickPendingIntent(R.id.widget_refresh, refreshIntent)
        return views
    }

    companion object {
        const val ACTION_REFRESH = "com.example.nospoiler.WIDGET_REFRESH"
    }
}
