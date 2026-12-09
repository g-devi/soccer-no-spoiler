package com.example.nospoiler

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Match detail: venue, broadcast, commentary, in-app search links.
 *  No results, scorers or standings are ever shown. */
class MatchDetailActivity : Activity() {
    override fun attachBaseContext(newBase: android.content.Context) {
        super.attachBaseContext(ThemeStore.wrap(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        ThemeStore.apply(this)
        super.onCreate(savedInstanceState)
        val matchId = intent.getStringExtra("match_id") ?: run { finish(); return }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(36, 36, 36, 56)
            setBackgroundColor(getColor(R.color.bg))
        }
        val scroll = ScrollView(this).apply { addView(root); setBackgroundColor(getColor(R.color.bg)) }
        setContentView(scroll)
        scroll.setOnApplyWindowInsetsListener { v, insets ->
            val top = insets.getInsets(android.view.WindowInsets.Type.statusBars()).top
            root.setPadding(root.paddingLeft, top + 36, root.paddingRight, root.paddingBottom)
            insets
        }

        fun text(t: String, size: Float, bold: Boolean = false, secondary: Boolean = false): TextView =
            TextView(this).apply {
                text = t; textSize = size
                setTextColor(getColor(if (secondary) R.color.text_secondary else R.color.text_primary))
                if (bold) setTypeface(typeface, android.graphics.Typeface.BOLD)
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { topMargin = 18 }
            }

        root.addView(LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = android.view.Gravity.CENTER_VERTICAL
            addView(android.widget.ImageButton(this@MatchDetailActivity).apply {
                setImageResource(R.drawable.ic_arrow_back)
                background = null
                setPadding(12, 12, 24, 12)
                setOnClickListener { finish() }
            })
            addView(TextView(this@MatchDetailActivity).apply {
                text = "試合詳細"; textSize = 17f
                setTextColor(getColor(R.color.text_primary))
                setTypeface(typeface, android.graphics.Typeface.BOLD)
                setPadding(8, 0, 0, 0)
                layoutParams = LinearLayout.LayoutParams(0,
                    LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            })
            addView(android.widget.ImageButton(this@MatchDetailActivity).apply {
                setImageResource(R.drawable.ic_refresh)
                background = null
                setPadding(24, 16, 24, 16)
                setOnClickListener {
                    // Re-read the latest published data (venue/commentary may
                    // have been filled in since the list was loaded).
                    startActivity(Intent(this@MatchDetailActivity, MatchDetailActivity::class.java)
                        .putExtra("match_id", matchId))
                    finish()
                }
            })
        })

        val loading = text("読み込み中…", 15f)
        root.addView(loading)

        Thread {
            val schedule = try { MatchData.load(this) } catch (e: Exception) { null }
            val m = schedule?.matches?.firstOrNull { it.id == matchId }
            runOnUiThread {
                root.removeView(loading)
                if (m == null) {
                    root.addView(text("試合が見つかりませんでした", 15f))
                    return@runOnUiThread
                }
                root.addView(TextView(this).apply {
                    text = TeamBadge.fixtureText(this@MatchDetailActivity, m.home, m.away, m.playerTeams)
                    textSize = 17f
                    setTextColor(getColor(R.color.text_primary))
                    setLineSpacing(0f, 1.25f)
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    ).apply { topMargin = 28 }
                })

                val fmt = DateTimeFormatter.ofPattern("M月d日（E）HH:mm", Locale.JAPANESE)
                val dateFmt = DateTimeFormatter.ofPattern("M月d日（E）", Locale.JAPANESE)
                root.addView(text(
                    if (m.timeTbd) "${m.kickoff.format(dateFmt)} 時刻未定"
                    else "${m.kickoff.format(fmt)} キックオフ", 15f, secondary = true))

                root.addView(TextView(this).apply {
                    text = m.competitionShort; textSize = 12f
                    setTypeface(typeface, android.graphics.Typeface.BOLD)
                    setPadding(20, 4, 20, 4)
                    TeamBadge.applyCompetition(this, m.competitionShort)
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    ).apply { topMargin = 18 }
                })

                root.addView(text("📺 ${m.broadcastText}", 15f))
                if (!m.venue.isNullOrEmpty()) root.addView(text("🏟 ${m.venue}", 15f))
                if (!m.commentary.isNullOrEmpty()) root.addView(text("🎙 ${m.commentary}", 15f))
                val playerNames = m.japanesePlayers.filter { it != m.home && it != m.away }
                if (playerNames.isNotEmpty())
                    root.addView(text(playerNames.joinToString("、"), 15f))
                if (!m.note.isNullOrEmpty()) root.addView(text(m.note, 14f, secondary = true))

                root.addView(text("検索", 15f, bold = true))
                // Only offer searches that exist in the filter
                // (teams with tracked players, and the players themselves).
                val queries = listOf(m.home, m.away)
                    .filter { TeamBadge.isTracked(it, m.playerTeams) }
                for (q in queries.distinct()) {
                    root.addView(LinearLayout(this).apply {
                        orientation = LinearLayout.HORIZONTAL
                        gravity = android.view.Gravity.CENTER_VERTICAL
                        setBackgroundResource(R.drawable.bg_search_row)
                        setPadding(32, 28, 32, 28)
                        layoutParams = LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT,
                            LinearLayout.LayoutParams.WRAP_CONTENT
                        ).apply { topMargin = 14 }
                        addView(android.widget.ImageView(this@MatchDetailActivity).apply {
                            setImageBitmap(TeamBadge.badgeBitmap(this@MatchDetailActivity, q))
                        })
                        addView(TextView(this@MatchDetailActivity).apply {
                            text = q
                            textSize = 15f
                            setTypeface(typeface, android.graphics.Typeface.BOLD)
                            setTextColor(getColor(R.color.text_primary))
                            setPadding(24, 0, 0, 0)
                            layoutParams = LinearLayout.LayoutParams(
                                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                        })
                        addView(TextView(this@MatchDetailActivity).apply {
                            text = "今後の試合  ›"
                            textSize = 13f
                            setTextColor(getColor(R.color.text_secondary))
                        })
                        setOnClickListener {
                            startActivity(Intent(this@MatchDetailActivity, SearchActivity::class.java)
                                .putExtra("query", q))
                        }
                    })
                }
            }
        }.start()
    }
}
