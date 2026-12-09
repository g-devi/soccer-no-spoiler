package com.example.nospoiler

import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import android.widget.RemoteViewsService
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Scrollable widget list: all future matches, nearest first. */
class MatchWidgetService : RemoteViewsService() {
    override fun onGetViewFactory(intent: Intent): RemoteViewsFactory =
        Factory(applicationContext)

    private class Factory(private val context: Context) : RemoteViewsFactory {
        private var matches: List<MatchData.Match> = emptyList()

        override fun onCreate() {}
        override fun onDestroy() { matches = emptyList() }

        override fun onDataSetChanged() {
            // Runs on a binder thread: blocking load is fine here.
            val schedule = try { MatchData.load(context) } catch (e: Exception) { null }
            if (schedule != null) FilterStore.rememberPlayers(context, schedule)
            val now = OffsetDateTime.now(ZoneId.of("Asia/Tokyo"))
            matches = schedule?.matches
                ?.filter { it.kickoff.isAfter(now) && FilterStore.isVisible(context, it) }
                ?: emptyList()
        }

        override fun getCount(): Int = matches.size
        override fun getItemId(position: Int): Long = position.toLong()
        override fun hasStableIds(): Boolean = false
        override fun getViewTypeCount(): Int = 1
        override fun getLoadingView(): RemoteViews? = null

        override fun getViewAt(position: Int): RemoteViews {
            val m = matches[position]
            val now = OffsetDateTime.now(ZoneId.of("Asia/Tokyo"))
            val fmt = DateTimeFormatter.ofPattern("M/d（E）HH:mm", Locale.JAPANESE)
            val dateFmt = DateTimeFormatter.ofPattern("M/d（E）", Locale.JAPANESE)
            val whenText = if (m.timeTbd) "${m.kickoff.format(dateFmt)} 時刻未定"
                else m.kickoff.format(fmt)
            val players = m.japanesePlayers.joinToString("・")
            val detail = if (players.isEmpty()) m.broadcastText
            else "$players｜${m.broadcastText}"
            val rowLayout = if (ThemeStore.isDark(context)) R.layout.widget_row_dark
                else R.layout.widget_row
            return RemoteViews(context.packageName, rowLayout).apply {
                val soon = !m.timeTbd && m.kickoff.isBefore(now.plusHours(24))
                setTextViewText(R.id.widget_row_title,
                    (if (soon) "⚡" else "") + "$whenText  ${m.fixture}")
                setTextViewText(R.id.widget_row_detail, detail)
                setTextViewText(R.id.widget_badge_home, TeamBadge.labelFor(m.home))
                setInt(R.id.widget_badge_home, "setBackgroundColor", TeamBadge.colorFor(m.home))
                setTextViewText(R.id.widget_badge_away, TeamBadge.labelFor(m.away))
                setInt(R.id.widget_badge_away, "setBackgroundColor", TeamBadge.colorFor(m.away))
                setTextViewText(R.id.widget_competition, m.competitionShort)
                setInt(R.id.widget_competition, "setBackgroundColor",
                    TeamBadge.competitionColorFor(m.competitionShort))
                setOnClickFillInIntent(R.id.widget_row_title, Intent())
            }
        }
    }
}
