package com.example.nospoiler

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.TextView
import java.time.OffsetDateTime
import java.time.ZoneId

/** In-app search: future matches for a team or player name.
 *  Deliberately no web search (results would be spoilers). */
class SearchActivity : Activity() {
    override fun attachBaseContext(newBase: android.content.Context) {
        super.attachBaseContext(ThemeStore.wrap(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        ThemeStore.apply(this)
        super.onCreate(savedInstanceState)
        val query = intent.getStringExtra("query") ?: run { finish(); return }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(56, 36, 56, 56)
            setBackgroundColor(getColor(R.color.bg))
        }
        setContentView(root)
        root.setOnApplyWindowInsetsListener { v, insets ->
            val top = insets.getInsets(android.view.WindowInsets.Type.statusBars()).top
            v.setPadding(v.paddingLeft, top + 36, v.paddingRight, v.paddingBottom)
            insets
        }
        root.addView(LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = android.view.Gravity.CENTER_VERTICAL
            addView(Button(this@SearchActivity).apply {
                text = "←"; textSize = 22f; minWidth = 0; minHeight = 0
                background = null
                setTextColor(getColor(R.color.accent))
                setPadding(8, 0, 24, 0)
                setOnClickListener { finish() }
            })
            addView(TextView(this@SearchActivity).apply {
                text = "「$query」の今後の試合"; textSize = 17f
                setTextColor(getColor(R.color.text_primary))
                setTypeface(typeface, android.graphics.Typeface.BOLD)
                setPadding(24, 0, 0, 0)
            })
        })
        val listView = ListView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f
            ).apply { topMargin = 24 }
        }
        root.addView(listView)

        Thread {
            val schedule = try { MatchData.load(this) } catch (e: Exception) { null }
            val now = OffsetDateTime.now(ZoneId.of("Asia/Tokyo"))
            val hits = schedule?.matches?.filter { m ->
                m.kickoff.isAfter(now) && (m.home == query || m.away == query ||
                    query in m.japanesePlayers || query in m.playerTeams)
            } ?: emptyList()
            runOnUiThread {
                listView.adapter = MatchRowAdapter(MatchRows.build(hits))
                listView.setOnItemClickListener { _, _, position, _ ->
                    val adapter = listView.adapter as? MatchRowAdapter
                        ?: return@setOnItemClickListener
                    val row = adapter.getItem(position)
                    if (row is MatchRow.Item) {
                        startActivity(Intent(this, MatchDetailActivity::class.java)
                            .putExtra("match_id", row.match.id))
                    }
                }
            }
        }.start()
    }
}
