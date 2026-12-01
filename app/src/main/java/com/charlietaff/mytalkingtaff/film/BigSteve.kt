package com.charlietaff.mytalkingtaff.film

import kotlin.random.Random

/**
 * Big Steve: Charlie's film-critic rival, linked to the Letterboxd account below.
 * Change [USERNAME] here if the handle is different: the profile link and the diary feed
 * both follow it.
 */
object BigSteve {
    const val NAME = "Big Steve"
    const val USERNAME = "bigsteve"
    const val FOLLOWERS_LABEL = "~10k followers"
    const val PROFILE_URL = "https://letterboxd.com/$USERNAME/"
    const val RSS_URL = "https://letterboxd.com/$USERNAME/rss/"

    /** Steve's counter-rating to one of Charlie's takes, in Letterboxd half-stars (1..10). */
    data class CounterTake(val halfStars: Int, val line: String) {
        val stars: String get() = starString(halfStars)
    }

    fun counterTake(film: Film, random: Random = Random.Default): CounterTake {
        // Charlie rates out of ten; Steve rates in stars and rarely agrees exactly.
        val drift = listOf(-3, -2, -1, -1, 0, 1, 1, 2)[random.nextInt(8)]
        val half = (film.rating + drift).coerceIn(1, 10)
        val line = when {
            half >= film.rating + 2 -> listOf(
                "Big Steve here. ${starString(half)}. Charlie's underrating it again, as usual.",
                "Steve's verdict: ${starString(half)}. Ten thousand followers can't be wrong, Charlie.",
            )
            half <= film.rating - 2 -> listOf(
                "Big Steve logs it at ${starString(half)}. Overrated, and I'll say it on Letterboxd.",
                "${starString(half)} from me. Charlie, mate, you've been watching it with fox-tinted glasses.",
            )
            else -> listOf(
                "Big Steve agrees, for once. ${starString(half)}. Don't get used to it.",
                "${starString(half)}. Fine. Charlie's right. Screenshot it, it won't happen again.",
            )
        }
        return CounterTake(half, line[random.nextInt(line.size)])
    }

    fun starString(halfStars: Int): String {
        val full = halfStars / 2
        val half = halfStars % 2 == 1
        return "★".repeat(full) + if (half) "½" else ""
    }

    // ---------- Racing banter ----------
    val raceStart = listOf(
        "Big Steve on the grid. Charlie, I've reviewed your driving: half a star.",
        "Lights out and away we go. Try to keep up, ginger.",
        "This is my Rush moment. You're the comedy sidekick.",
    )
    val steveOvertakes = listOf(
        "See ya! Logging this as a rewatch of me winning.",
        "Overtaken! That's going in my diary.",
        "Too slow, Taff. My followers are watching.",
    )
    val playerOvertakes = listOf(
        "Oi! That's a dirty move! One star!",
        "Fine, take the lead. Plot twist incoming.",
        "Enjoy it while it lasts, Charlie.",
    )
    val steveHit = listOf("My kart! That cone wasn't in the script!", "Oil?! Who directed this track?!", "Continuity error! That puddle wasn't there before!")
    val playerHit = listOf("Ha! Straight into a cone. Very Fast and Furious. The bad ones.", "Spun out! Reminds me of your film takes.")
    val steveWins = listOf(
        "Big Steve wins! Five stars, a masterpiece. Charlie, consider this your review.",
        "And that's a wrap. Steve takes the chequered flag. Rate my driving, I'll wait.",
    )
    val playerWins = listOf(
        "You beat me?! I'm logging this race as a horror film.",
        "Rematch. Immediately. This review is unpublished.",
    )
}
