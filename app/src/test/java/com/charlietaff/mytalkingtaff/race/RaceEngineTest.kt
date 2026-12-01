package com.charlietaff.mytalkingtaff.race

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class RaceEngineTest {

    /**
     * A good human-like player: re-decides only every ~0.3 s (reaction time) and only reads
     * ~32 m of road ahead, dodging hazards and taking boosts when convenient.
     */
    private class HumanBot {
        private var target = -0.33f
        private var cooldown = 0f
        fun target(e: RaceEngine): Float {
            cooldown -= 1f / 60f
            if (cooldown <= 0f) {
                cooldown = 0.3f
                val p = e.player
                val lanes = floatArrayOf(-0.62f, 0f, 0.62f)
                val ahead = e.obstacles.filter { it.distance > p.distance + 6f && it.distance < p.distance + 32f }
                target = lanes.minBy { lane ->
                    ahead.filter { abs(it.x - lane) < 0.34f }.sumOf { if (it.type.bad) 10.0 else -1.0 } + abs(lane - p.x) * 2
                }
            }
            return target
        }
    }

    private fun smartTarget(e: RaceEngine): Float = bots.getOrPut(e) { HumanBot() }.target(e)
    private val bots = HashMap<RaceEngine, HumanBot>()

    private fun race(e: RaceEngine, target: (RaceEngine) -> Float?): List<RaceEvent> {
        val all = ArrayList<RaceEvent>()
        var guard = 0
        while (!e.over && guard++ < 20_000) all += e.step(1f / 60f, target(e))
        return all
    }

    @Test fun trackIsPopulatedAndOrdered() {
        val e = RaceEngine(seed = 1)
        assertTrue(e.obstacles.size > 30)
        assertTrue(e.obstacles.all { it.distance in 100f..e.trackLength })
        assertTrue(e.obstacles.any { it.type == ObstacleType.BOOST })
        assertEquals(e.obstacles.size, e.obstacles.map { it.id }.toSet().size)
    }

    @Test fun raceFinishesWithBothTimesAndEvents() {
        val e = RaceEngine(seed = 2)
        val events = race(e) { smartTarget(it) }
        assertTrue(e.over)
        assertNotNull(e.player.finishTime)
        assertTrue(e.player.finishTime!! in 40f..120f)
        assertTrue(events.any { it is RaceEvent.Finished && it.who == Driver.PLAYER })
    }

    @Test fun skilledDrivingBeatsSteveMostOfTheTime() {
        val wins = (1..20).count { seed ->
            val e = RaceEngine(seed = seed)
            race(e) { smartTarget(it) }
            e.playerWon
        }
        assertTrue("wins=$wins", wins in 9..18) // beatable, but not a walkover
    }

    @Test fun holdingOneLaneHitsHazardsAndUsuallyLoses() {
        val wins = (1..20).count { seed ->
            val e = RaceEngine(seed = seed)
            race(e) { 0f }
            assertTrue(e.player.hits > 0)
            e.playerWon
        }
        assertTrue("wins=$wins", wins <= 6)
    }

    @Test fun coneSlowsDown() {
        val e = RaceEngine(seed = 3)
        val cone = e.obstacles.first { it.type == ObstacleType.CONE }
        // Drive straight at the cone and compare speed just before and after the hit.
        var hit = false
        var before = 0f
        var guard = 0
        while (!hit && guard++ < 10_000) {
            before = e.player.speed
            val ev = e.step(1f / 60f, cone.x)
            hit = ev.any { it is RaceEvent.Hit && it.who == Driver.PLAYER && it.type == ObstacleType.CONE }
        }
        assertTrue(hit)
        assertTrue(e.player.speed < before * 0.6f)
        assertTrue(e.player.hits >= 1)
        assertFalse(e.over)
    }

    @Test fun boostRaisesTopSpeed() {
        val e = RaceEngine(seed = 4)
        val pad = e.obstacles.first { it.type == ObstacleType.BOOST }
        var boosted = false
        var guard = 0
        while (!boosted && guard++ < 10_000) boosted = e.step(1f / 60f, pad.x).any { it is RaceEvent.Boost && it.who == Driver.PLAYER }
        assertTrue(boosted)
        assertEquals(RaceEngine.PLAYER_TOP * RaceEngine.BOOST_MULT, e.topSpeed(e.player), 0.01f)
    }

    @Test fun timeFormat() {
        assertEquals("1:05.25", RaceEngine.formatTime(65.25f))
    }
}
