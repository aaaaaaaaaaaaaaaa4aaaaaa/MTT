package com.charlietaff.mytalkingtaff.phone

import org.json.JSONObject
import java.time.LocalDateTime
import java.time.ZoneOffset

enum class MatchState { UPCOMING, LIVE, FINISHED }

data class Match(
    val league: String,
    val kickoffUtc: Long,
    val home: String,
    val away: String,
    val homeScore: Int?,
    val awayScore: Int?,
    val state: MatchState,
    /** "FT", "45'", "Sat 15:00" and so on, as the feed words it. */
    val detail: String,
) {
    fun involves(team: String) = home.contains(team, ignoreCase = true) || away.contains(team, ignoreCase = true)

    val scoreLine: String get() = "$home ${homeScore ?: "-"} - ${awayScore ?: "-"} $away"

    /** W, D, L from [team]'s side for a finished match; null otherwise. */
    fun outcome(team: String): Char? {
        if (state != MatchState.FINISHED || homeScore == null || awayScore == null || !involves(team)) return null
        val mine = if (home.contains(team, ignoreCase = true)) homeScore else awayScore
        val theirs = if (home.contains(team, ignoreCase = true)) awayScore else homeScore
        return when {
            mine > theirs -> 'W'
            mine < theirs -> 'L'
            else -> 'D'
        }
    }
}

/**
 * Parses a public scoreboard feed (the "events" array with competitors, scores and a status).
 * Missing or odd fields are tolerated; events that can't be read are skipped.
 */
object ScoresParser {
    fun parse(json: String, league: String): List<Match> {
        val root = JSONObject(json)
        val events = root.optJSONArray("events") ?: return emptyList()
        val out = ArrayList<Match>()
        for (i in 0 until events.length()) {
            val ev = events.optJSONObject(i) ?: continue
            val comp = ev.optJSONArray("competitions")?.optJSONObject(0) ?: continue
            val teams = comp.optJSONArray("competitors") ?: continue
            var home: String? = null
            var away: String? = null
            var hs: Int? = null
            var `as`: Int? = null
            for (k in 0 until teams.length()) {
                val c = teams.optJSONObject(k) ?: continue
                val name = c.optJSONObject("team")?.let { it.optString("displayName").ifBlank { it.optString("name") } }.orEmpty()
                val score = c.optString("score").toIntOrNull()
                if (c.optString("homeAway") == "home") { home = name; hs = score } else { away = name; `as` = score }
            }
            if (home.isNullOrBlank() || away.isNullOrBlank()) continue
            val type = (ev.optJSONObject("status") ?: comp.optJSONObject("status"))?.optJSONObject("type")
            val state = when (type?.optString("state")) {
                "in" -> MatchState.LIVE
                "post" -> MatchState.FINISHED
                else -> MatchState.UPCOMING
            }
            val detail = type?.optString("shortDetail").orEmpty().ifBlank { type?.optString("description").orEmpty() }
            val kickoff = parseUtc(ev.optString("date")) ?: continue
            out.add(
                Match(
                    league, kickoff, home, away,
                    if (state == MatchState.UPCOMING) null else hs, if (state == MatchState.UPCOMING) null else `as`,
                    state, detail,
                ),
            )
        }
        return out
    }

    /** "2026-11-29T15:00Z" or with seconds; returns epoch millis. */
    fun parseUtc(s: String): Long? {
        val m = Regex("""(\d{4})-(\d{2})-(\d{2})T(\d{2}):(\d{2})""").find(s) ?: return null
        val (y, mo, d, h, mi) = m.destructured
        return runCatching { LocalDateTime.of(y.toInt(), mo.toInt(), d.toInt(), h.toInt(), mi.toInt()).toInstant(ZoneOffset.UTC).toEpochMilli() }.getOrNull()
    }
}

/** Helpers over a list of matches. */
object Scores {
    const val TEAM = "Leicester"

    fun forTeam(all: List<Match>, team: String = TEAM) = all.filter { it.involves(team) }.sortedBy { it.kickoffUtc }

    fun lastResults(all: List<Match>, n: Int, team: String = TEAM): List<Match> =
        forTeam(all, team).filter { it.state == MatchState.FINISHED }.takeLast(n).reversed()

    fun live(all: List<Match>, team: String = TEAM): Match? = forTeam(all, team).firstOrNull { it.state == MatchState.LIVE }

    fun nextFixtures(all: List<Match>, n: Int, team: String = TEAM): List<Match> =
        forTeam(all, team).filter { it.state == MatchState.UPCOMING }.take(n)

    /** Other matches within [windowMs] either side of [nowMs], newest first, excluding [team]'s own. */
    fun around(all: List<Match>, nowMs: Long, windowMs: Long = 36L * 3_600_000L, team: String = TEAM): List<Match> =
        all.filter { !it.involves(team) && kotlin.math.abs(it.kickoffUtc - nowMs) <= windowMs }.sortedByDescending { it.kickoffUtc }

    /** Form guide like "W D L W W" from the last results, oldest first. */
    fun form(all: List<Match>, n: Int = 5, team: String = TEAM): String =
        lastResults(all, n, team).reversed().mapNotNull { it.outcome(team) }.joinToString(" ")
}
