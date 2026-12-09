package com.example.nospoiler

import android.app.Activity
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.Button
import android.widget.ListView
import android.widget.TextView
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Future matches only: kickoff after the current time.
 * Results are never shown (they do not exist in the data).
 */
class MainActivity : Activity() {

    private var schedule: MatchData.Schedule? = null
    private var loading = true

    private lateinit var listView: ListView
    private lateinit var statusView: TextView

    override fun attachBaseContext(newBase: android.content.Context) {
        super.attachBaseContext(ThemeStore.wrap(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        ThemeStore.apply(this)
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        listView = findViewById(R.id.match_list)
        statusView = findViewById(R.id.status)
        findViewById<android.widget.ImageButton>(R.id.refresh).setOnClickListener { loadData() }
        findViewById<android.widget.ImageButton>(R.id.settings).setOnClickListener {
            startActivity(android.content.Intent(this, SettingsActivity::class.java))
        }

        listView.setOnItemClickListener { _, _, position, _ ->
            val adapter = listView.adapter as? MatchRowAdapter ?: return@setOnItemClickListener
            val row = adapter.getItem(position)
            if (row is MatchRow.Item) {
                startActivity(android.content.Intent(this, MatchDetailActivity::class.java)
                    .putExtra("match_id", row.match.id))
            }
        }
        loadData()
    }

    override fun onResume() {
        super.onResume()
        render() // re-evaluate 今日/明日 and drop matches that have kicked off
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
                result?.let { FilterStore.rememberPlayers(this, it) }
                loading = false
                render()
            }
        }.start()
    }

    private fun render() {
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
        val filtered = s.matches.filter { it.kickoff.isAfter(now) && FilterStore.isVisible(this, it) }

        val updated = s.generatedAt.replace("T", " ").take(16)
        statusView.text = if (filtered.isEmpty()) {
            "今後の試合はありません（更新: $updated）"
        } else {
            "更新: $updated"
        }

        listView.adapter = MatchRowAdapter(MatchRows.build(filtered))
    }

}
