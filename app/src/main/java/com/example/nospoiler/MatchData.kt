package com.example.nospoiler

import android.content.Context
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.time.OffsetDateTime

/**
 * Data layer.
 *
 * SPOILER-FREE RULE: the JSON schema deliberately has no fields for
 * scores, results, scorers or standings. Never add any.
 */
object MatchData {

    /**
     * ============================================================
     * TODO(setup): after creating the GitHub repository, replace
     * EXAMPLE with the GitHub account name (and the repo name if it
     * differs). Keep this in sync with @string/data_url in
     * res/values/strings.xml. This is the ONLY place the URL lives
     * in code.
     * ============================================================
     */
    const val DATA_URL = "https://g-devi.github.io/soccer-no-spoiler/data/matches.json"

    private const val CACHE_FILE = "matches_cache.json"
    private const val ASSET_FILE = "matches.json"

    data class Match(
        val id: String,
        val kickoff: OffsetDateTime,
        val competition: String,
        val home: String,
        val away: String,
        val japanesePlayers: List<String>,
        val broadcastJp: List<String>,
        val broadcastConfirmed: Boolean,
        val note: String?
    ) {
        val fixture: String get() = "$home vs $away"
        val broadcastText: String
            get() = broadcastJp.joinToString(" / ") +
                if (broadcastConfirmed) "" else "（配信未確認）"
    }

    data class Schedule(val generatedAt: String, val matches: List<Match>)

    fun parse(json: String): Schedule {
        val root = JSONObject(json)
        val arr = root.getJSONArray("matches")
        val list = ArrayList<Match>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            val players = o.optJSONArray("japanese_players")
            val broadcast = o.optJSONArray("broadcast_jp")
            list.add(
                Match(
                    id = o.getString("id"),
                    kickoff = OffsetDateTime.parse(o.getString("kickoff_jst")),
                    competition = o.getString("competition"),
                    home = o.getString("home"),
                    away = o.getString("away"),
                    japanesePlayers = List(players?.length() ?: 0) { players!!.getString(it) },
                    broadcastJp = List(broadcast?.length() ?: 0) { broadcast!!.getString(it) },
                    broadcastConfirmed = o.optBoolean("broadcast_confirmed", false),
                    note = if (o.isNull("note")) null else o.optString("note").ifEmpty { null }
                )
            )
        }
        list.sortBy { it.kickoff }
        return Schedule(root.optString("generated_at"), list)
    }

    /**
     * Fetch from the network and update the cache.
     * On any failure, fall back to the cache, then to the bundled asset.
     * Must be called from a background thread.
     */
    fun load(context: Context): Schedule {
        try {
            val conn = URL(DATA_URL).openConnection() as HttpURLConnection
            conn.connectTimeout = 10_000
            conn.readTimeout = 10_000
            conn.setRequestProperty("Accept", "application/json")
            conn.inputStream.use { input ->
                val text = input.readBytes().toString(Charsets.UTF_8)
                val schedule = parse(text) // validate before caching
                File(context.filesDir, CACHE_FILE).writeText(text, Charsets.UTF_8)
                return schedule
            }
        } catch (e: Exception) {
            // fall through to cache / asset
        }
        val cache = File(context.filesDir, CACHE_FILE)
        if (cache.exists()) {
            try {
                return parse(cache.readText(Charsets.UTF_8))
            } catch (e: Exception) {
                // fall through to asset
            }
        }
        val asset = context.assets.open(ASSET_FILE).use {
            it.readBytes().toString(Charsets.UTF_8)
        }
        return parse(asset)
    }
}
