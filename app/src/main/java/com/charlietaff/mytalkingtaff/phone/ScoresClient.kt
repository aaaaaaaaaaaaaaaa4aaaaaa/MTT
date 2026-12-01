package com.charlietaff.mytalkingtaff.phone

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

data class ScoresResult(val matches: List<Match>, val fromCache: Boolean, val savedAt: Long, val error: String?)

/**
 * Pulls real fixtures and results from a public scoreboard feed, for the English top two tiers,
 * a few days either side of today. The last good copy is cached so the phone still shows scores offline.
 */
class ScoresClient(private val context: Context) {
    private val leagues = listOf("eng.1" to "Premier League", "eng.2" to "Championship")

    suspend fun load(): ScoresResult = withContext(Dispatchers.IO) {
        val today = LocalDate.now(ZoneOffset.UTC)
        val fmt = DateTimeFormatter.BASIC_ISO_DATE
        val range = "${today.minusDays(10).format(fmt)}-${today.plusDays(10).format(fmt)}"
        val all = ArrayList<Match>()
        var failure: String? = null
        for ((code, name) in leagues) {
            val cache = File(context.filesDir, "scores_$code.json")
            try {
                val json = fetch("https://site.api.espn.com/apis/site/v2/sports/soccer/$code/scoreboard?dates=$range&limit=300")
                all.addAll(ScoresParser.parse(json, name))
                cache.writeText(json)
            } catch (e: Exception) {
                failure = "Couldn't reach the scores feed (${e.javaClass.simpleName})."
                if (cache.exists()) runCatching { all.addAll(ScoresParser.parse(cache.readText(), name)) }
            }
        }
        val newest = leagues.maxOfOrNull { File(context.filesDir, "scores_${it.first}.json").let { f -> if (f.exists()) f.lastModified() else 0L } } ?: 0L
        ScoresResult(all.sortedBy { it.kickoffUtc }, fromCache = failure != null, savedAt = if (failure != null) newest else System.currentTimeMillis(), error = failure)
    }

    private fun fetch(url: String): String {
        val conn = URL(url).openConnection() as HttpURLConnection
        conn.connectTimeout = 8000
        conn.readTimeout = 8000
        conn.setRequestProperty("User-Agent", "MyTalkingTaff/1.8 (Android)")
        try {
            val code = conn.responseCode
            if (code !in 200..299) throw java.io.IOException("HTTP $code")
            return conn.inputStream.bufferedReader().use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }
}
