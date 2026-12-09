package com.example.nospoiler

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.TextView
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Shared match list rows (date headers + match cards) used by the
 *  top screen and the in-app search screen, so both look identical. */
sealed class MatchRow {
    data class Header(val text: String) : MatchRow()
    data class Item(val match: MatchData.Match) : MatchRow()
}

object MatchRows {
    fun build(matches: List<MatchData.Match>): List<MatchRow> {
        val now = OffsetDateTime.now(ZoneId.of("Asia/Tokyo"))
        val rows = ArrayList<MatchRow>()
        var currentDate: LocalDate? = null
        for (m in matches) {
            val date = m.kickoff.toLocalDate()
            if (date != currentDate) {
                currentDate = date
                rows.add(MatchRow.Header(dateHeader(date, now.toLocalDate())))
            }
            rows.add(MatchRow.Item(m))
        }
        return rows
    }

    private fun dateHeader(date: LocalDate, today: LocalDate): String {
        val fmt = DateTimeFormatter.ofPattern("M月d日（E）", Locale.JAPANESE)
        val base = date.format(fmt)
        return when (date) {
            today -> "今日 $base"
            today.plusDays(1) -> "明日 $base"
            else -> base
        }
    }
}

class MatchRowAdapter(private val rows: List<MatchRow>) : BaseAdapter() {
    override fun getCount(): Int = rows.size
    override fun getItem(position: Int): MatchRow = rows[position]
    override fun getItemId(position: Int): Long = position.toLong()
    override fun getViewTypeCount(): Int = 2
    override fun getItemViewType(position: Int): Int =
        if (rows[position] is MatchRow.Header) 0 else 1
    override fun isEnabled(position: Int): Boolean = rows[position] is MatchRow.Item

    override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
        val inflater = LayoutInflater.from(parent.context)
        return when (val row = rows[position]) {
            is MatchRow.Header -> {
                val v = convertView ?: inflater.inflate(R.layout.row_header, parent, false)
                v.findViewById<TextView>(R.id.header_text).text = row.text
                v
            }
            is MatchRow.Item -> {
                val v = convertView ?: inflater.inflate(R.layout.row_match, parent, false)
                val m = row.match
                val timeFmt = DateTimeFormatter.ofPattern("HH:mm")
                v.findViewById<TextView>(R.id.match_time).text =
                    if (m.timeTbd) "時刻未定" else m.kickoff.format(timeFmt)
                v.findViewById<TextView>(R.id.match_home).text = m.home
                v.findViewById<TextView>(R.id.match_away).text = m.away
                TeamBadge.applyBadge(v.findViewById(R.id.badge_home), m.home)
                TeamBadge.applyBadge(v.findViewById(R.id.badge_away), m.away)
                val soonView = v.findViewById<TextView>(R.id.match_soon)
                val within24h = !m.timeTbd &&
                    m.kickoff.isBefore(OffsetDateTime.now(ZoneId.of("Asia/Tokyo")).plusHours(24))
                soonView.visibility = if (within24h) View.VISIBLE else View.GONE
                val compView = v.findViewById<TextView>(R.id.match_competition)
                compView.text = m.competitionShort
                TeamBadge.applyCompetition(compView, m.competitionShort)
                val playersView = v.findViewById<TextView>(R.id.match_players)
                if (m.japanesePlayers.isEmpty()) {
                    playersView.visibility = View.GONE
                } else {
                    playersView.visibility = View.VISIBLE
                    playersView.text = m.japanesePlayers.joinToString("、")
                }
                v.findViewById<TextView>(R.id.match_broadcast).text = "📺 " + m.broadcastText
                val noteView = v.findViewById<TextView>(R.id.match_note)
                if (m.note.isNullOrEmpty()) {
                    noteView.visibility = View.GONE
                } else {
                    noteView.visibility = View.VISIBLE
                    noteView.text = m.note
                }
                v
            }
        }
    }
}
