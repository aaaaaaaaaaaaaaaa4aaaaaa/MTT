package com.charlietaff.mytalkingtaff.film

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/** Result of loading the diary: entries, whether they came from the offline cache, and when. */
data class LetterboxdResult(val entries: List<LetterboxdEntry>, val fromCache: Boolean, val savedAt: Long, val error: String?)

/**
 * Reads Big Steve's public Letterboxd RSS feed. The last good copy is cached on the phone,
 * so the list still shows (marked as cached) when there's no signal.
 */
class LetterboxdClient(context: Context) {
    private val cache = File(context.filesDir, "letterboxd_${CharlieBoxd.USERNAME}.xml")

    suspend fun load(): LetterboxdResult = withContext(Dispatchers.IO) {
        try {
            val xml = fetch(CharlieBoxd.RSS_URL)
            val entries = LetterboxdFeed.parse(xml)
            if (entries.isNotEmpty()) cache.writeText(xml)
            LetterboxdResult(entries, fromCache = false, savedAt = System.currentTimeMillis(), error = if (entries.isEmpty()) "No public diary entries found for @${CharlieBoxd.USERNAME}." else null)
        } catch (e: Exception) {
            val cached = if (cache.exists()) LetterboxdFeed.parse(cache.readText()) else emptyList()
            LetterboxdResult(cached, fromCache = true, savedAt = if (cache.exists()) cache.lastModified() else 0L, error = "Couldn't reach Letterboxd (${e.javaClass.simpleName}).")
        }
    }

    private fun fetch(url: String): String {
        val conn = URL(url).openConnection() as HttpURLConnection
        conn.connectTimeout = 8000
        conn.readTimeout = 8000
        conn.setRequestProperty("User-Agent", "MyTalkingTaff/1.3 (Android)")
        conn.instanceFollowRedirects = true
        try {
            val code = conn.responseCode
            if (code !in 200..299) throw java.io.IOException("HTTP $code")
            return conn.inputStream.bufferedReader().use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }
}
