package com.charlietaff.mytalkingtaff.film

/**
 * Charlie's Letterboxd account. The display name is "big steve" and the handle is [USERNAME];
 * if the handle ever changes, edit it here and the profile link and diary feed follow.
 * The favourites and recent logs below are the offline defaults (from his profile page);
 * the live diary is read from the public feed.
 */
object CharlieBoxd {
    const val DISPLAY_NAME = "big steve"
    const val DEFAULT_USERNAME = "bigsteve"

    /** The Letterboxd handle (the part after letterboxd.com/). Editable in the app: only the display name is "big steve". */
    @Volatile var username: String = DEFAULT_USERNAME

    fun cleanHandle(raw: String): String =
        raw.trim().removePrefix("@").substringAfter("letterboxd.com/").trim('/').substringBefore('/').lowercase()
    const val BIO = "i have no enemies."
    const val LOCATION = "Earth 616"
    const val FOLLOWERS_LABEL = "~10k followers"
    val profileUrl: String get() = "https://letterboxd.com/$username/"
    val rssUrl: String get() = "https://letterboxd.com/$username/rss/"

    data class Fave(val title: String, val year: Int)
    data class Log(val title: String, val halfStars: Int, val rewatch: Boolean = false)

    val favourites = listOf(
        Fave("Everything Everywhere All at Once", 2022),
        Fave("Spider-Man: Across the Spider-Verse", 2023),
        Fave("Whiplash", 2014),
        Fave("Interstellar", 2014),
    )

    val recent = listOf(
        Log("You Can See Everything", 10),
        Log("Shang-Chi and the Legend of the Ten Rings", 8, rewatch = true),
        Log("Good Will Hunting", 8),
        Log("Obsession", 8),
    )

    /** Letterboxd half-stars (1..10) as ★★★½. */
    fun starString(halfStars: Int): String {
        val full = halfStars / 2
        val half = halfStars % 2 == 1
        return "★".repeat(full) + if (half) "½" else ""
    }
}
