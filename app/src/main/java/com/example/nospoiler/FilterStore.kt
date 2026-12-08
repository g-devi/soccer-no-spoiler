package com.example.nospoiler

import android.content.Context

/**
 * Display filters, stored on-device only.
 *
 * The filter key is the PLAYER NAME, not the team: a player keeps
 * their on/off state across transfers, and the team name in the
 * settings screen is only a grouping label (current club).
 * A match is shown when at least one of its Japanese players is on.
 * National-team matches use category switches instead.
 * Players never seen before default to ON.
 */
object FilterStore {
    private const val PREFS = "filters"
    private const val KEY_DISABLED_PLAYERS = "disabled_players"
    private const val KEY_DISABLED_CATEGORIES = "disabled_categories"
    private const val KEY_KNOWN = "known_players" // "name\tteam" lines

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun isVisible(context: Context, match: MatchData.Match): Boolean {
        val p = prefs(context)
        return when (match.category) {
            "japan", "japan_u" ->
                match.category !in (p.getStringSet(KEY_DISABLED_CATEGORIES, emptySet()) ?: emptySet())
            else -> {
                if (match.japanesePlayers.isEmpty()) true
                else {
                    val disabled = p.getStringSet(KEY_DISABLED_PLAYERS, emptySet()) ?: emptySet()
                    match.japanesePlayers.any { it !in disabled }
                }
            }
        }
    }

    fun isPlayerEnabled(context: Context, name: String): Boolean =
        name !in (prefs(context).getStringSet(KEY_DISABLED_PLAYERS, emptySet()) ?: emptySet())

    fun setPlayerEnabled(context: Context, name: String, enabled: Boolean) {
        val p = prefs(context)
        val set = HashSet(p.getStringSet(KEY_DISABLED_PLAYERS, emptySet()) ?: emptySet())
        if (enabled) set.remove(name) else set.add(name)
        p.edit().putStringSet(KEY_DISABLED_PLAYERS, set).apply()
    }

    fun isCategoryEnabled(context: Context, category: String): Boolean =
        category !in (prefs(context).getStringSet(KEY_DISABLED_CATEGORIES, emptySet()) ?: emptySet())

    fun setCategoryEnabled(context: Context, category: String, enabled: Boolean) {
        val p = prefs(context)
        val set = HashSet(p.getStringSet(KEY_DISABLED_CATEGORIES, emptySet()) ?: emptySet())
        if (enabled) set.remove(category) else set.add(category)
        p.edit().putStringSet(KEY_DISABLED_CATEGORIES, set).apply()
    }

    data class KnownPlayer(val team: String, val league: String)

    /** Remember every player/team/league seen in the data, for the settings list. */
    fun rememberPlayers(context: Context, schedule: MatchData.Schedule) {
        val known = knownPlayers(context).toMutableMap()
        for (m in schedule.matches) {
            m.japanesePlayers.forEachIndexed { i, name ->
                val team = m.playerTeams.getOrNull(i) ?: ""
                val league = m.playerLeagues.getOrNull(i) ?: ""
                if (team.isNotEmpty() || name !in known) {
                    known[name] = KnownPlayer(team, league)
                }
            }
        }
        val text = known.entries.joinToString("\n") {
            "${it.key}\t${it.value.team}\t${it.value.league}"
        }
        prefs(context).edit().putString(KEY_KNOWN, text).apply()
    }

    /** name -> current team/league ("" if unknown). */
    fun knownPlayers(context: Context): Map<String, KnownPlayer> {
        val text = prefs(context).getString(KEY_KNOWN, "") ?: ""
        if (text.isEmpty()) return emptyMap()
        return text.lines().filter { it.isNotEmpty() }.associate {
            val parts = it.split("\t")
            parts[0] to KnownPlayer(parts.getOrNull(1) ?: "", parts.getOrNull(2) ?: "")
        }
    }
}
