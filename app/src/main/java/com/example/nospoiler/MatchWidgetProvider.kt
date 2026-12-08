package com.example.nospoiler

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Home-screen widget: next 3 future matches only.
 * Past matches simply disappear; nothing about results is ever shown.
 */
class MatchWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val pending = goAsync()
        Thread {
            try {
                val schedule = try {
                    MatchData.load(context)
                } catch (e: Exception) {
                    null
                }
                val now = OffsetDateTime.now(ZoneId.of("Asia/Tokyo"))
                val next = schedule?.matches
                    ?.filter { it.kickoff.isAfter(now) }
                    ?.take(3)
                    ?: emptyList()

                val fmt = DateTimeFormatter.ofPattern("M/d（E）HH:mm", Locale.JAPANESE)
                val lines = next.map { m ->
                    val players = m.japanesePlayers.joinToString("・")
                    val detail = if (players.isEmpty()) m.broadcastText
                        else "$players｜${m.broadcastText}"
                    "${m.kickoff.format(fmt)}  ${m.fixture}\n$detail"
                }

                for (id in appWidgetIds) {
                    val views = RemoteViews(context.packageName, R.layout.widget_layout)
                    views.setTextViewText(R.id.widget_match_1, lines.getOrElse(0) { "今後の試合はありません" })
                    views.setTextViewText(R.id.widget_match_2, lines.getOrElse(1) { "" })
                    views.setTextViewText(R.id.widget_match_3, lines.getOrElse(2) { "" })

                    val intent = Intent(context, MainActivity::class.java)
                    val pendingIntent = PendingIntent.getActivity(
                        context, 0, intent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                    views.setOnClickPendingIntent(R.id.widget_root, pendingIntent)
                    appWidgetManager.updateAppWidget(id, views)
                }
            } finally {
                pending.finish()
            }
        }.start()
    }
}
