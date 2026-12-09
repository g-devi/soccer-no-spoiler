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

    // Schedule data lives in a spreadsheet published as CSV
    // (anyone-with-the-link, view only). Row 1: generated_at.
    // Row 2: header. Row 3+: one match per row.
    const val DATA_URL =
        "https://docs.google.com/spreadsheets/d/1luB8x4l-d5mOvguTHJDHDPYWNURlicm72Hl4RmbDG9A/export?format=csv&gid=0"

    private const val CACHE_FILE = "matches_cache.csv"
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
        val note: String?,
        val category: String = "club", // club | japan | japan_u
        val timeTbd: Boolean = false,
        val playerTeams: List<String> = emptyList(),
        val playerLeagues: List<String> = emptyList(),
        val venue: String? = null,
        val commentary: String? = null
    ) {
        val fixture: String get() = "$home vs $away"

        val competitionShort: String get() = when (competition) {
            "UEFAチャンピオンズリーグ" -> "CL"
            "UEFAヨーロッパリーグ" -> "EL"
            "UEFAカンファレンスリーグ" -> "ECL"
            "プレミアリーグ" -> "プレミア"
            "ブンデスリーガ" -> "ブンデス"
            "ベルギー・ジュピラー・プロ・リーグ" -> "ベルギー"
            "キリンチャレンジカップ2027" -> "キリンチャレンジカップ"
            "イングランド・チャンピオンシップ" -> "チャンピオンシップ"
            "スコティッシュ・プレミアシップ" -> "スコットランド"
            "プリメイラ・リーガ" -> "ポルトガル"
            "2.ブンデスリーガ" -> "ドイツ2部"
            "J1リーグ" -> "J1"
            else -> competition
        }
        val broadcastText: String
            get() = broadcastJp.map { abbreviate(it) }.distinct().joinToString(" / ") +
                if (broadcastConfirmed) "" else "（配信未確認）"

        private fun abbreviate(name: String): String = when (name) {
            "WOWOWオンデマンド" -> "WOWOW"
            "Leminoプレミアム" -> "Lemino"
            "U-NEXTサッカーパック" -> "U-NEXT"
            else -> name
        }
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
                    note = if (o.isNull("note")) null else o.optString("note").ifEmpty { null },
                    category = o.optString("category", "club"),
                    timeTbd = o.optBoolean("time_tbd", false),
                    playerTeams = o.optJSONArray("player_teams")?.let { a ->
                        List(a.length()) { a.getString(it) }
                    } ?: emptyList(),
                    playerLeagues = o.optJSONArray("player_leagues")?.let { a ->
                        List(a.length()) { a.getString(it) }
                    } ?: emptyList(),
                    venue = o.optString("venue").ifEmpty { null },
                    commentary = o.optString("commentary").ifEmpty { null }
                )
            )
        }
        list.sortBy { it.kickoff }
        return Schedule(root.optString("generated_at"), list)
    }

    /** Parse either the CSV feed or the bundled JSON asset. */
    fun parseAny(text: String): Schedule =
        if (text.trimStart().startsWith("{")) parse(text) else parseCsv(text)

    fun parseCsv(csv: String): Schedule {
        val rows = csvRows(csv)
        require(rows.size >= 2 && rows[0].firstOrNull() == "generated_at") { "bad csv" }
        val generatedAt = rows[0].getOrNull(1) ?: ""
        val list = ArrayList<Match>()
        for (r in rows.drop(2)) {
            if (r.size < 8 || r[0].isEmpty()) continue
            list.add(
                Match(
                    id = r[0],
                    kickoff = OffsetDateTime.parse(r[1]),
                    competition = r[2],
                    home = r[3],
                    away = r[4],
                    japanesePlayers = r[5].split("|").filter { it.isNotEmpty() },
                    broadcastJp = r[6].split("|").filter { it.isNotEmpty() },
                    broadcastConfirmed = r[7] == "true",
                    note = r.getOrNull(8)?.ifEmpty { null },
                    category = r.getOrNull(9)?.ifEmpty { "club" } ?: "club",
                    timeTbd = r.getOrNull(10) == "true",
                    playerTeams = r.getOrNull(11)?.split("|") ?: emptyList(),
                    playerLeagues = r.getOrNull(12)?.split("|") ?: emptyList(),
                    venue = r.getOrNull(13)?.ifEmpty { null },
                    commentary = r.getOrNull(14)?.ifEmpty { null }
                )
            )
        }
        list.sortBy { it.kickoff }
        return Schedule(generatedAt, list)
    }

    /** Minimal RFC 4180 CSV reader (quoted fields, embedded commas/newlines). */
    private fun csvRows(csv: String): List<List<String>> {
        val rows = ArrayList<List<String>>()
        var row = ArrayList<String>()
        val field = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < csv.length) {
            val c = csv[i]
            when {
                inQuotes && c == '"' && i + 1 < csv.length && csv[i + 1] == '"' -> {
                    field.append('"'); i++
                }
                c == '"' -> inQuotes = !inQuotes
                !inQuotes && c == ',' -> { row.add(field.toString()); field.clear() }
                !inQuotes && (c == '\n' || c == '\r') -> {
                    if (c == '\r' && i + 1 < csv.length && csv[i + 1] == '\n') i++
                    row.add(field.toString()); field.clear()
                    rows.add(row); row = ArrayList()
                }
                else -> field.append(c)
            }
            i++
        }
        if (field.isNotEmpty() || row.isNotEmpty()) {
            row.add(field.toString()); rows.add(row)
        }
        return rows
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
            conn.setRequestProperty("Accept", "text/csv")
            conn.inputStream.use { input ->
                val text = input.readBytes().toString(Charsets.UTF_8)
                val schedule = parseAny(text) // validate before caching
                File(context.filesDir, CACHE_FILE).writeText(text, Charsets.UTF_8)
                return schedule
            }
        } catch (e: Exception) {
            // fall through to cache / asset
        }
        val cache = File(context.filesDir, CACHE_FILE)
        if (cache.exists()) {
            try {
                return parseAny(cache.readText(Charsets.UTF_8))
            } catch (e: Exception) {
                // fall through to asset
            }
        }
        val asset = context.assets.open(ASSET_FILE).use {
            it.readBytes().toString(Charsets.UTF_8)
        }
        return parseAny(asset)
    }
}
