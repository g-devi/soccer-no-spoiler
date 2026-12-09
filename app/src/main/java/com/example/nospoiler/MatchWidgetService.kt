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
            val players = m.japanesePlayers
                .filter { it != m.home && it != m.away }.joinToString("・")
            val detail = if (players.isEmpty()) m.broadcastText
            else "$players｜${m.broadcastText}"
            val rowLayout = if (ThemeStore.isDark(context)) R.layout.widget_row_dark
                else R.layout.widget_row
            return RemoteViews(context.packageName, rowLayout).apply {
                val soon = !m.timeTbd && m.kickoff.isBefore(now.plusHours(24))
                val title = android.text.SpannableStringBuilder()
                title.append((if (soon) "⚡" else "") + "$whenText  ")
                fun teamName(team: String) {
                    val start = title.length
                    title.append(team)
                    if (TeamBadge.isTracked(team, m.playerTeams)) {
                        title.setSpan(
                            android.text.style.StyleSpan(android.graphics.Typeface.BOLD),
                            start, title.length,
                            android.text.Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
                    }
                }
                teamName(m.home); title.append(" vs "); teamName(m.away)
                setTextViewText(R.id.widget_row_title, title)
                setTextViewText(R.id.widget_row_detail, detail)
                setImageViewBitmap(R.id.widget_badge_home,
                    TeamBadge.badgeBitmap(context, m.home))
                setImageViewBitmap(R.id.widget_badge_away,
                    TeamBadge.badgeBitmap(context, m.away))
                setImageViewBitmap(R.id.widget_competition,
                    TeamBadge.competitionBitmap(context, m.competitionShort))
                setOnClickFillInIntent(R.id.widget_row_title, Intent())
            }
        }
    }
}
