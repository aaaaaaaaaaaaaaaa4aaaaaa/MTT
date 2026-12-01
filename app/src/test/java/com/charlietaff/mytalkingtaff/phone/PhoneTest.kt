package com.charlietaff.mytalkingtaff.phone

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PhoneTest {
    private val feed = """
    {"events":[
      {"id":"1","date":"2026-11-29T15:00Z","status":{"type":{"state":"post","shortDetail":"FT"}},
       "competitions":[{"competitors":[
         {"homeAway":"home","score":"1","team":{"displayName":"Hull City"}},
         {"homeAway":"away","score":"2","team":{"displayName":"Leicester City"}}]}]},
      {"id":"2","date":"2026-12-02T19:45Z","status":{"type":{"state":"pre","shortDetail":"Tue 19:45"}},
       "competitions":[{"competitors":[
         {"homeAway":"home","score":"0","team":{"displayName":"Leicester City"}},
         {"homeAway":"away","score":"0","team":{"displayName":"Derby County"}}]}]},
      {"id":"3","date":"2026-11-28T15:00:30Z","status":{"type":{"state":"post","shortDetail":"FT"}},
       "competitions":[{"competitors":[
         {"homeAway":"home","score":"3","team":{"displayName":"Leicester City"}},
         {"homeAway":"away","score":"3","team":{"displayName":"Oxford"}}]}]},
      {"id":"4","date":"2026-11-29T12:30Z","status":{"type":{"state":"in","shortDetail":"67'"}},
       "competitions":[{"competitors":[
         {"homeAway":"home","score":"1","team":{"displayName":"Brighton"}},
         {"homeAway":"away","score":"0","team":{"displayName":"Fulham"}}]}]},
      {"id":"bad","date":"nonsense","competitions":[]}
    ]}
    """.trimIndent()

    private val matches get() = ScoresParser.parse(feed, "Championship")

    @Test fun parsesEventsAndSkipsBadOnes() {
        assertEquals(4, matches.size)
        val hull = matches.first { it.home == "Hull City" }
        assertEquals(1, hull.homeScore); assertEquals(2, hull.awayScore)
        assertEquals(MatchState.FINISHED, hull.state)
        assertEquals("FT", hull.detail)
    }

    @Test fun upcomingMatchesHaveNoScore() {
        val m = matches.first { it.away == "Derby County" }
        assertEquals(MatchState.UPCOMING, m.state)
        assertNull(m.homeScore)
    }

    @Test fun liveAndOutcome() {
        assertEquals(MatchState.LIVE, matches.first { it.home == "Brighton" }.state)
        val hull = matches.first { it.home == "Hull City" }
        assertEquals('W', hull.outcome("Leicester"))
        assertEquals('D', matches.first { it.away == "Oxford" }.outcome("Leicester"))
        assertNull(matches.first { it.away == "Derby County" }.outcome("Leicester"))
    }

    @Test fun leicesterHelpers() {
        assertEquals(3, Scores.forTeam(matches).size)
        assertEquals("Hull City", Scores.lastResults(matches, 1).first().home)
        assertEquals("Derby County", Scores.nextFixtures(matches, 1).first().away)
        assertNull(Scores.live(matches))
        assertEquals("D W", Scores.form(matches))
        val now = ScoresParser.parseUtc("2026-11-29T13:00Z")!!
        assertEquals(listOf("Brighton"), Scores.around(matches, now).map { it.home })
    }

    @Test fun parsesTimes() {
        assertNotNull(ScoresParser.parseUtc("2026-11-29T15:00Z"))
        assertEquals(ScoresParser.parseUtc("2026-11-29T15:00Z"), ScoresParser.parseUtc("2026-11-29T15:00:59Z"))
        assertNull(ScoresParser.parseUtc("tomorrow"))
    }

    @Test fun emptyOrOddFeedGivesNothing() {
        assertTrue(ScoresParser.parse("{}", "x").isEmpty())
        assertTrue(ScoresParser.parse("""{"events":[]}""", "x").isEmpty())
    }

    @Test fun inboxMentionsRealScoresAndFilms() {
        val now = ScoresParser.parseUtc("2026-11-30T09:00Z")!!
        val inbox = Emails.inbox(EmailContext(now, matches, listOf(FilmLog("Whiplash", "★★★★★")), penaltyGoals = 7, coins = 123))
        assertTrue(inbox.any { it.subject.contains("Hull City 1 - 2 Leicester City") })
        assertTrue(inbox.any { it.subject.contains("Up next: Leicester City v Derby County") })
        assertTrue(inbox.any { it.subject.contains("Whiplash") })
        assertTrue(inbox.any { it.body.contains("7") && it.id == "vr" })
        assertTrue(inbox.any { it.preview.contains("123") })
        assertEquals(inbox.size, inbox.map { it.id }.toSet().size)
        assertTrue(inbox.all { it.from.isNotBlank() && it.body.isNotBlank() })
    }

    @Test fun inboxStillWorksOffline() {
        val inbox = Emails.inbox(EmailContext(0L, emptyList(), emptyList(), 0, 100))
        assertTrue(inbox.size >= 8)
        assertEquals(inbox.size, inbox.map { it.id }.toSet().size)
    }

    @Test fun ageLabels() {
        assertEquals("1m", Emails.ageLabel(0))
        assertEquals("5m", Emails.ageLabel(5))
        assertEquals("3h", Emails.ageLabel(190))
        assertEquals("Yesterday", Emails.ageLabel(60 * 30))
        assertEquals("3d", Emails.ageLabel(60 * 24 * 3))
    }
}
