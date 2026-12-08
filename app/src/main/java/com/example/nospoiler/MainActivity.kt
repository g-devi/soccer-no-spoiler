package com.example.nospoiler

import android.app.Activity
import android.content.Context
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.Button
import android.widget.CheckBox
import android.widget.ListView
import android.widget.TextView
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Two tabs:
 *  - 今後の試合: kickoff is in the future
 *  - 未視聴: kickoff has passed and the match is not marked 観た
 * Results are never shown (they do not exist in the data).
 */
class MainActivity : Activity() {

    private enum class Tab { UPCOMING, UNWATCHED }

    private var tab = Tab.UPCOMING
    private var schedule: MatchData.Schedule? = null
    private var loading = true

    private lateinit var listView: ListView
    private lateinit var statusView: TextView
    private lateinit var upcomingButton: Button
    private lateinit var unwatchedButton: Button

    private val prefs by lazy { getSharedPreferences("watched", Context.MODE_PRIVATE) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        listView = findViewById(R.id.match_list)
        statusView = findViewById(R.id.status)
        upcomingButton = findViewById(R.id.tab_upcoming)
        unwatchedButton = findViewById(R.id.tab_unwatched)

        upcomingButton.setOnClickListener { tab = Tab.UPCOMING; render() }
        unwatchedButton.setOnClickListener { tab = Tab.UNWATCHED; render() }
        findViewById<Button>(R.id.refresh).setOnClickListener { loadData() }

        loadData()
    }

    override fun onResume() {
        super.onResume()
        render() // re-evaluate 今日/明日 and tab membership
    }

    private fun loadData() {
        loading = true
        statusView.text = "読み込み中…"
        Thread {
            val result = try {
                MatchData.load(this)
            } catch (e: Exception) {
                null
            }
            runOnUiThread {
                schedule = result
                loading = false
                render()
            }
        }.start()
    }

    private fun isWatched(id: String): Boolean = prefs.getBoolean(id, false)

    private fun setWatched(id: String, watched: Boolean) {
        prefs.edit().putBoolean(id, watched).apply()
    }

    private sealed class Row {
        data class Header(val text: String) : Row()
        data class Item(val match: MatchData.Match) : Row()
    }

    private fun render() {
        upcomingButton.isEnabled = tab != Tab.UPCOMING
        unwatchedButton.isEnabled = tab != Tab.UNWATCHED

        val s = schedule
        if (s == null && loading) {
            statusView.text = "読み込み中…"
            return
        }
        if (s == null) {
            statusView.text = "データを読み込めませんでした。通信環境を確認して更新してください。"
            listView.adapter = null
            return
        }

        val now = OffsetDateTime.now(ZoneId.of("Asia/Tokyo"))
        val filtered = when (tab) {
            Tab.UPCOMING -> s.matches.filter { it.kickoff.isAfter(now) }
            Tab.UNWATCHED -> s.matches.filter { !it.kickoff.isAfter(now) && !isWatched(it.id) }
        }

        statusView.text = when {
            filtered.isEmpty() && tab == Tab.UPCOMING -> "今後の試合はありません（データ更新日: ${s.generatedAt}）"
            filtered.isEmpty() -> "未視聴の試合はありません"
            else -> "データ更新日: ${s.generatedAt}"
        }

        val rows = ArrayList<Row>()
        var currentDate: LocalDate? = null
        for (m in filtered) {
            val date = m.kickoff.toLocalDate()
            if (date != currentDate) {
                currentDate = date
                rows.add(Row.Header(dateHeader(date, now.toLocalDate())))
            }
            rows.add(Row.Item(m))
        }
        listView.adapter = RowAdapter(rows)
    }

    private fun dateHeader(date: LocalDate, today: LocalDate): String {
        val fmt = DateTimeFormatter.ofPattern("M月d日（E）", Locale.JAPANESE)
        val base = date.format(fmt)
        return when (date) {
            today -> "今日 $base"
            today.plusDays(1) -> "明日 $base"
            today.minusDays(1) -> "昨日 $base"
            else -> base
        }
    }

    private inner class RowAdapter(private val rows: List<Row>) : BaseAdapter() {
        override fun getCount(): Int = rows.size
        override fun getItem(position: Int): Row = rows[position]
        override fun getItemId(position: Int): Long = position.toLong()
        override fun getViewTypeCount(): Int = 2
        override fun getItemViewType(position: Int): Int =
            if (rows[position] is Row.Header) 0 else 1
        override fun isEnabled(position: Int): Boolean = rows[position] is Row.Item

        override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
            val inflater = LayoutInflater.from(parent.context)
            return when (val row = rows[position]) {
                is Row.Header -> {
                    val v = convertView ?: inflater.inflate(R.layout.row_header, parent, false)
                    v.findViewById<TextView>(R.id.header_text).text = row.text
                    v
                }
                is Row.Item -> {
                    val v = convertView ?: inflater.inflate(R.layout.row_match, parent, false)
                    val m = row.match
                    val timeFmt = DateTimeFormatter.ofPattern("HH:mm")
                    v.findViewById<TextView>(R.id.match_time).text = m.kickoff.format(timeFmt)
                    v.findViewById<TextView>(R.id.match_fixture).text = m.fixture
                    v.findViewById<TextView>(R.id.match_competition).text = m.competition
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
                    val check = v.findViewById<CheckBox>(R.id.match_watched)
                    check.setOnCheckedChangeListener(null)
                    check.isChecked = isWatched(m.id)
                    check.setOnCheckedChangeListener { _, checked ->
                        setWatched(m.id, checked)
                        if (tab == Tab.UNWATCHED && checked) render()
                    }
                    v
                }
            }
        }
    }
}
