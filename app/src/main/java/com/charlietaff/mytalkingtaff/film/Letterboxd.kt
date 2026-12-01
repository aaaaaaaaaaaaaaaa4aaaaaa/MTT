package com.charlietaff.mytalkingtaff.film

/** One diary entry from a public Letterboxd RSS feed. */
data class LetterboxdEntry(
    val filmTitle: String,
    val filmYear: String?,
    /** Rating in stars (0.5..5.0), or null if the entry wasn't rated. */
    val rating: Float?,
    val watchedDate: String?,
    val rewatch: Boolean,
    val link: String,
    /** Review text with HTML removed (may be empty). */
    val review: String,
) {
    val stars: String get() = rating?.let { CharlieBoxd.starString((it * 2).toInt()) } ?: ""
}

/**
 * Minimal parser for Letterboxd's public profile feed (letterboxd.com/USER/rss/).
 * Uses plain string matching, so it has no Android dependency and is unit-tested on the JVM.
 * Unknown or missing fields are tolerated; malformed items are skipped.
 */
object LetterboxdFeed {
    private val itemRe = Regex("<item>(.*?)</item>", RegexOption.DOT_MATCHES_ALL)

    fun parse(xml: String, limit: Int = 20): List<LetterboxdEntry> =
        itemRe.findAll(xml).mapNotNull { m ->
            val body = m.groupValues[1]
            val title = tag(body, "letterboxd:filmTitle") ?: tag(body, "title")?.substringBefore(", ") ?: return@mapNotNull null
            val link = tag(body, "link") ?: return@mapNotNull null
            LetterboxdEntry(
                filmTitle = title,
                filmYear = tag(body, "letterboxd:filmYear"),
                rating = tag(body, "letterboxd:memberRating")?.toFloatOrNull(),
                watchedDate = tag(body, "letterboxd:watchedDate"),
                rewatch = tag(body, "letterboxd:rewatch").equals("Yes", ignoreCase = true),
                link = link,
                review = reviewText(tag(body, "description").orEmpty()),
            )
        }.take(limit).toList()

    private fun tag(body: String, name: String): String? {
        val re = Regex("<${Regex.escape(name)}(?:\\s[^>]*)?>(.*?)</${Regex.escape(name)}>", RegexOption.DOT_MATCHES_ALL)
        val raw = re.find(body)?.groupValues?.get(1) ?: return null
        return unescape(raw.trim().removePrefix("<![CDATA[").removeSuffix("]]>").trim()).ifBlank { null }
    }

    /** Letterboxd descriptions start with a poster <img>; keep only the review paragraphs. */
    private fun reviewText(html: String): String {
        val text = html
            .replace(Regex("<img[^>]*>", RegexOption.IGNORE_CASE), "")
            .replace(Regex("</p>\\s*<p>", RegexOption.IGNORE_CASE), "\n")
            .replace(Regex("<br\\s*/?>", RegexOption.IGNORE_CASE), "\n")
            .replace(Regex("<[^>]+>"), "")
        val clean = unescape(text).trim()
        // Unreviewed diary entries just say "Watched on …"; that's not a review.
        return if (clean.startsWith("Watched on ")) "" else clean
    }

    private fun unescape(s: String): String = s
        .replace("&lt;", "<").replace("&gt;", ">").replace("&quot;", "\"")
        .replace("&#039;", "'").replace("&#39;", "'").replace("&apos;", "'")
        .replace("&amp;", "&")
}
