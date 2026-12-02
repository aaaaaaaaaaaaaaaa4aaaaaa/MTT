package com.charlietaff.mytalkingtaff.dash

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DashTest {
    private fun level(
        length: Float = 60f, speed: Float = 10f,
        gaps: List<Gap> = emptyList(), blocks: List<Block> = emptyList(), spikes: List<Spike> = emptyList(),
        orbs: List<Orb> = emptyList(), coins: List<Coin> = emptyList(), speedPortals: List<SpeedPortal> = emptyList(),
        modePortals: List<ModePortal> = emptyList(), movers: List<Mover> = emptyList(), ceilings: List<Gap> = emptyList(),
    ) = DashLevel(
        99, "t", "t", DashTheme(0, 0, 0, 0, 0, 0, 0, "x"), 120, speed, length, gaps, blocks, spikes,
        orbs, coins, speedPortals, modePortals, movers, ceilings,
    )

    @Test fun fiveLevelsThatGetHarder() {
        assertEquals(5, DashLevels.all.size)
        assertEquals((1..5).toList(), DashLevels.all.map { it.id })
        val speeds = DashLevels.all.map { it.baseSpeed }
        assertTrue(speeds.zipWithNext().all { (a, b) -> a <= b })
        val density = DashLevels.all.map { l -> (l.spikes.size + l.gaps.size + l.blocks.size) / l.length }
        assertTrue("density $density", density.last() > density.first())
        DashLevels.all.forEach { assertTrue(it.name, it.seconds in 12f..60f) }
    }

    @Test fun everyLevelIsBeatableWithFourFrameTiming() {
        DashLevels.all.forEach { l ->
            val r = DashSolver.solve(l)
            assertTrue("${l.name}: stuck at x=${r.bestX} of ${l.length} (frames ${r.frames}, peak ${r.peak})", r.won)
        }
    }

    @Test fun jumpHeightAboutTwoTiles() {
        val e = DashEngine(level())
        var top = 0f
        repeat(60) { e.frame(true); top = maxOf(top, e.y) }
        assertTrue("jump top $top", top in 1.7f..2.2f)
    }

    @Test fun spikeKillsAndRespawnsInstantlyWithAttemptCount() {
        val e = DashEngine(level(spikes = listOf(Spike(8f, 0f))))
        var death: DashEvent.Death? = null
        var frames = 0
        while (death == null && frames++ < 200) for (ev in e.frame(false)) if (ev is DashEvent.Death) death = ev
        assertTrue(death != null)
        assertEquals(1, death!!.attempt)
        assertEquals(2, e.attempt)
        // Respawn is in the same step: back at the start, on the floor.
        assertEquals(0f, e.x, 0f)
        assertEquals(0f, e.y, 0f)
    }

    @Test fun jumpingClearsASpike() {
        val e = DashEngine(level(spikes = listOf(Spike(8f, 0f))))
        // Hold only around the right moment (x = 8 - 2.5).
        var frames = 0
        while (!e.won && frames++ < 400) e.frame(e.x in 5.4f..5.9f)
        assertTrue(e.won); assertEquals(1, e.attempt)
    }

    @Test fun pitKills() {
        val e = DashEngine(level(gaps = listOf(Gap(8f, 14f))))
        var frames = 0
        while (e.attempt == 1 && frames++ < 400) e.frame(false)
        assertEquals(2, e.attempt)
    }

    @Test fun blocksLandOnTopButKillFromTheSide() {
        val hit = DashEngine(level(blocks = listOf(Block(8f, 0f, 1f, 2f))))
        var frames = 0
        while (hit.attempt == 1 && frames++ < 300) hit.frame(false)
        assertEquals(2, hit.attempt)
        // A low block can be hopped and landed on.
        val ok = DashEngine(level(blocks = listOf(Block(8f, 0f, 3f, 1f))))
        frames = 0
        while (!ok.won && frames++ < 400) ok.frame(ok.x in 6.0f..6.5f)
        assertTrue(ok.won); assertEquals(1, ok.attempt)
    }

    @Test fun orbGivesAMidAirBoost() {
        val e = DashEngine(level(orbs = listOf(Orb(8f, 2f))))
        var frames = 0
        var top = 0f
        var held = false
        while (e.x < 12f && frames++ < 300) {
            // Jump first, release, then tap again near the orb.
            held = (e.x in 5.2f..5.6f) || (e.x in 7.2f..7.5f)
            e.frame(held); top = maxOf(top, e.y)
        }
        assertTrue("top $top", top > 3.0f)
    }

    @Test fun shipRisesWhenHeldAndFallsWhenReleased() {
        val e = DashEngine(level(modePortals = listOf(ModePortal(2f, DashMode.SHIP))))
        repeat(60) { e.frame(false) }
        assertEquals(DashMode.SHIP, e.mode)
        val low = e.y
        repeat(20) { e.frame(true) }
        assertTrue(e.y > low + 0.8f)
        val high = e.y
        repeat(45) { e.frame(false) }
        assertTrue(e.y < high)
    }

    @Test fun speedPortalChangesSpeed() {
        val e = DashEngine(level(speedPortals = listOf(SpeedPortal(5f, 1.5f))))
        repeat(60) { e.frame(false) }
        assertEquals(15f, e.speed, 0.001f)
    }

    @Test fun movingPlatformCarriesYouAcrossAPit() {
        val l = level(
            gaps = listOf(Gap(6f, 14f)),
            movers = listOf(Mover(8f, 0f, 3f, 0.6f, 3f, 0f)),
        )
        val e = DashEngine(l)
        // Jump from the edge to the platform, then across to the far side.
        var frames = 0
        while (!e.won && frames++ < 600) e.frame((e.x in 5.4f..5.8f) || (e.x in 10.4f..10.8f))
        assertTrue("won=${e.won} attempt=${e.attempt} x=${e.x}", e.attempt == 1 || e.won)
    }

    @Test fun coinsCountOnlyWhenYouWin() {
        val e = DashEngine(level(coins = listOf(Coin(6f, 0f))))
        while (!e.won) e.frame(false)
        assertEquals(1, e.takeCoinsOnWin())
    }

    @Test fun progressPercent() {
        val e = DashEngine(level(length = 100f))
        repeat(60) { e.frame(false) }
        assertTrue(e.percent in 9f..11f)
        assertFalse(e.won)
    }
}
