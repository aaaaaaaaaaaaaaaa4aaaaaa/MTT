package com.charlietaff.mytalkingtaff.film

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class LetterboxdFeedTest {
    private val sample = """
        <?xml version="1.0" encoding="utf-8"?>
        <rss version="2.0" xmlns:letterboxd="https://letterboxd.com"><channel>
        <title>Letterboxd - Big Steve</title>
        <item>
          <title>Heat, 1995 - ★★★★½</title>
          <link>https://letterboxd.com/bigsteve/film/heat-1995/</link>
          <letterboxd:watchedDate>2026-11-28</letterboxd:watchedDate>
          <letterboxd:rewatch>Yes</letterboxd:rewatch>
          <letterboxd:filmTitle>Heat</letterboxd:filmTitle>
          <letterboxd:filmYear>1995</letterboxd:filmYear>
          <letterboxd:memberRating>4.5</letterboxd:memberRating>
          <description><![CDATA[ <p><img src="https://a.ltrbxd.com/x.jpg"/></p> <p>The diner scene. That&#039;s it, that&#039;s the review.</p> ]]></description>
        </item>
        <item>
          <title>Cats, 2019</title>
          <link>https://letterboxd.com/bigsteve/film/cats-2019/</link>
          <letterboxd:filmTitle>Cats</letterboxd:filmTitle>
          <letterboxd:filmYear>2019</letterboxd:filmYear>
          <description><![CDATA[ <p><img src="x.jpg"/></p> <p>Watched on Monday November 24, 2026.</p> ]]></description>
        </item>
        <item><title>broken item with no link</title></item>
        </channel></rss>
    """.trimIndent()

    @Test fun parsesDiaryEntries() {
        val entries = LetterboxdFeed.parse(sample)
        assertEquals(2, entries.size)
        val heat = entries[0]
        assertEquals("Heat", heat.filmTitle)
        assertEquals("1995", heat.filmYear)
        assertEquals(4.5f, heat.rating)
        assertTrue(heat.rewatch)
        assertEquals("★★★★½", heat.stars)
        assertEquals("The diner scene. That's it, that's the review.", heat.review)
        val cats = entries[1]
        assertNull(cats.rating)
        assertEquals("", cats.review)
    }

    @Test fun emptyOrGarbageFeedGivesNothing() {
        assertTrue(LetterboxdFeed.parse("").isEmpty())
        assertTrue(LetterboxdFeed.parse("<html>not a feed</html>").isEmpty())
    }

    @Test fun counterTakesStayInRange() {
        FilmTakes.films.forEach { f ->
            val t = BigSteve.counterTake(f, Random(f.title.hashCode()))
            assertTrue(t.halfStars in 1..10)
            assertTrue(t.line.isNotBlank())
        }
        assertEquals("★★★½", BigSteve.starString(7))
    }
}
