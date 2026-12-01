package com.charlietaff.mytalkingtaff.night

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NightTest {
    /** Runs a night with a policy that is called every 0.1 s. */
    private fun run(cfg: NightConfig, seed: Long, policy: (NightEngine) -> Unit): NightEngine {
        val e = NightEngine(cfg, seed)
        var guard = 0
        while (e.state == NightState.PLAYING && guard++ < 100_000) {
            policy(e)
            e.step(0.1f)
        }
        return e
    }

    private val idle: (NightEngine) -> Unit = {}
    private val sealed: (NightEngine) -> Unit = { it.setShutter(true) }

    /** Watches with the monitor a quarter of the time, flashes at him when he's in the hall, and seals only if the flash fails. */
    private var flashFailed = false
    private fun smart(): (NightEngine) -> Unit {
        var reactIn = 0f
        var lastCharlie = Room.DEN
        flashFailed = false
        return { e ->
            e.setMonitor((e.t % 4f) < 1f)
            if (e.charlie == Room.HALL && lastCharlie != Room.HALL) reactIn = 0.3f
            lastCharlie = e.charlie
            if (e.charlie == Room.HALL) {
                reactIn -= 0.1f
                if (reactIn <= 0f) {
                    if (e.flashOn.not() && e.t >= 0f && !e.shutterClosed) e.setFlash(true)
                }
                // If he is still here after the flash should have worked, shut the door.
                if (e.flashOn && e.visibleInHall && reactIn < -1.15f) e.setShutter(true)
            } else {
                e.setFlash(false)
                e.setShutter(false)
            }
        }
    }

    @Test fun nightsGetHarder() {
        val ai = (1..5).map { NightConfig(it).ai }
        assertTrue(ai.zipWithNext().all { (a, b) -> a < b })
        val delay = (1..5).map { NightConfig(it).attackDelay }
        assertTrue(delay.zipWithNext().all { (a, b) -> a > b })
        assertEquals(240f, NightConfig(1).nightSeconds, 0.01f)
        assertEquals(120f, NightConfig(1, NightLength.QUICK).nightSeconds, 0.01f)
    }

    @Test fun clockShowsHours() {
        val e = NightEngine(NightConfig(1), 1)
        assertEquals("12 AM", e.clockLabel)
        var hours = 0
        e.setShutter(true)
        repeat(2000) { for (ev in e.step(0.1f)) if (ev is NightEvent.Hour) hours++ }
        assertTrue("hours $hours", hours >= 4)
    }

    @Test fun doingNothingLosesOnLaterNights() {
        var dead = 0
        for (seed in 1L..20L) if (run(NightConfig(4), seed, idle).state == NightState.DEAD) dead++
        assertTrue("dead $dead/20", dead >= 18)
        dead = 0
        for (seed in 1L..20L) if (run(NightConfig(5), seed, idle).state == NightState.DEAD) dead++
        assertEquals(20, dead)
    }

    @Test fun keepingTheShutterShutAllNightRunsOutOfPower() {
        for (len in NightLength.entries) for (seed in 1L..10L) {
            val e = run(NightConfig(2, len), seed, sealed)
            assertEquals("$len seed $seed", NightState.DEAD, e.state)
            assertTrue(e.blackout && e.power == 0f)
        }
    }

    @Test fun smartPlayBeatsTheEarlyNights() {
        for (night in 1..3) {
            var wins = 0
            for (seed in 1L..20L) { if (run(NightConfig(night), seed, smart()).state == NightState.WON) wins++ }
            assertTrue("night $night wins $wins/20", wins >= 18)
        }
    }

    @Test fun nightFiveIsHardButBeatable() {
        var wins = 0
        for (seed in 1L..40L) if (run(NightConfig(5), seed, smart()).state == NightState.WON) wins++
        assertTrue("night 5 wins $wins/40", wins >= 20)
        // ...but he gets to you much faster if you do nothing.
        fun meanDeath(night: Int) = (1L..20L).map { run(NightConfig(night), it, idle).t }.average()
        assertTrue(meanDeath(5) < meanDeath(1))
    }

    @Test fun smartPlayIsAlsoFineOnTheOtherLengths() {
        for (len in listOf(NightLength.QUICK, NightLength.LONG)) {
            var wins = 0
            for (seed in 1L..15L) if (run(NightConfig(2, len), seed, smart()).state == NightState.WON) wins++
            assertTrue("$len wins $wins/15", wins >= 12)
        }
    }

    @Test fun shutterBlocksAttackAndCharlieRetreats() {
        var checked = false
        for (seed in 1L..40L) {
            val e = NightEngine(NightConfig(5), seed)
            var arrived = false
            var steps = 0
            while (e.state == NightState.PLAYING && steps++ < 4000) {
                if (e.charlie == Room.TUNNEL) e.setShutter(true) // closed before he can arrive
                val ev = e.step(0.1f)
                if (ev.any { it is NightEvent.Moved && it.to == Room.HALL }) arrived = true
                if (arrived && e.charlie == Room.TUNNEL && ev.any { it is NightEvent.Moved && it.from == Room.HALL }) {
                    assertEquals(NightState.PLAYING, e.state); checked = true; break
                }
            }
            if (checked) break
        }
        assertTrue(checked)
    }

    @Test fun openDoorMeansAJumpScareAfterTheAttackDelay() {
        for (seed in 1L..60L) {
            val e = NightEngine(NightConfig(5), seed)
            var scared: NightEvent.JumpScare? = null
            var guard = 0
            while (e.state == NightState.PLAYING && guard++ < 20_000 && e.hour < 6) for (ev in e.step(0.1f)) if (ev is NightEvent.JumpScare) scared = ev
            if (scared != null) { assertEquals("door", scared.cause); assertEquals(NightState.DEAD, e.state); assertEquals(Room.DOOR, e.charlie); return }
        }
        throw AssertionError("expected a jump scare")
    }

    @Test fun powerDrainsFasterWithMoreSystemsOn() {
        val e = NightEngine(NightConfig(1), 1)
        val base = e.drainRate
        e.setShutter(true); val a = e.drainRate
        e.setFlash(true); val b = e.drainRate
        e.setMonitor(true); val c = e.drainRate
        assertTrue(base < a && a < b && b < c)
        // Quick nights drain slower per second so a full night costs the same.
        val q = NightEngine(NightConfig(1, NightLength.QUICK), 1)
        assertEquals(base * 2f, q.drainRate, 0.0001f)
    }

    @Test fun powerOutKillsAfterADelayAndOpensTheDoor() {
        val e = NightEngine(NightConfig(1), 3)
        e.setShutter(true); e.setFlash(true); e.setMonitor(true)
        var out = false
        var guard = 0
        while (e.state == NightState.PLAYING && guard++ < 10_000) { for (ev in e.step(0.1f)) if (ev is NightEvent.PowerOut) { out = true; assertFalse(e.shutterClosed) } }
        assertTrue(out)
        assertEquals("blackout", e.deathCause)
    }

    @Test fun pingLuresCharlieTowardsACameraAndCostsPower() {
        val e = NightEngine(NightConfig(5), 7)
        val before = e.power
        assertTrue(e.ping(2))
        assertEquals(before - NightEngine.PING_COST, e.power, 0.001f)
        assertFalse(e.ping(1)) // on cooldown
        var guard = 0
        while (e.charlie != Room.SERVER && guard++ < 400 && e.state == NightState.PLAYING) e.step(0.1f)
        assertEquals(Room.SERVER, e.charlie)
    }

    @Test fun lureStallsHimOnTheTarget() {
        val e = NightEngine(NightConfig(5), 5)
        e.ping(1) // he starts in the Den
        repeat(70) { e.step(0.1f) }
        assertEquals(Room.DEN, e.charlie)
    }

    @Test fun flashRevealsHimInTheHall() {
        var seen = false
        for (seed in 1L..30L) {
            val e = NightEngine(NightConfig(5), seed)
            var g = 0
            while (e.state == NightState.PLAYING && g++ < 4000) {
                e.setFlash(e.charlie == Room.HALL)
                e.step(0.1f)
                if (e.charlie == Room.HALL && e.visibleInHall) { seen = true; break }
            }
            if (seen) break
        }
        assertTrue(seen)
        assertNotNull(Room.forCam(3))
    }

    @Test fun coinsRewardSurvivingMoreThanDying() {
        val win = run(NightConfig(3), 1, smart())
        val lose = run(NightConfig(5), 1, idle)
        assertTrue(win.coins() > lose.coins())
    }
}
