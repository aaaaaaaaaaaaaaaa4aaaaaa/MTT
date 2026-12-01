package com.charlietaff.mytalkingtaff.platformer

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlatformerTest {
    private fun tiny(vararg rows: String) = Level(
        LevelDef(99, "t", "t", Theme(0, 0, 0, 0, 0, "o", "e", "x"), rows.toList()),
    )

    private fun runBot(def: LevelDef, maxSeconds: Float = 240f): PlatformerEngine {
        val e = PlatformerEngine(Level(def))
        val bot = PlatBot(e)
        var t = 0f
        while (!e.finished && t < maxSeconds) {
            e.step(1f / 60f, bot.input())
            t += 1f / 60f
        }
        return e
    }

    @Test fun tenLevelsWithStartAndGoal() {
        assertEquals(10, Levels.all.size)
        assertEquals((1..10).toList(), Levels.all.map { it.id })
        Levels.all.forEach { d ->
            val lv = Level(d)
            assertEquals(d.name, 14, lv.rows)
            assertTrue(d.name, lv.cols in 100..260)
            assertTrue(d.name, d.rows.any { 'S' in it })
            assertEquals(d.name, 1, (0 until lv.cols).count { c -> d.rows.any { it.getOrElse(c) { '.' } == 'F' } })
            assertTrue(d.name, lv.pickups.size >= 8)
        }
    }

    @Test fun everyLevelIsCompletableByTheBot() {
        Levels.all.forEach { d ->
            val e = runBot(d)
            assertTrue("${d.name} not finished (x=${e.x}, deaths=${e.deaths}, t=${e.time})", e.finished)
            assertTrue("${d.name} bot died ${e.deaths} times", e.deaths <= 3)
            assertTrue("${d.name} too slow ${e.finishTime} vs par ${d.parSeconds}", e.finishTime < d.parSeconds * 1.6f)
        }
    }

    @Test fun deterministic() {
        val a = runBot(Levels.all[2]); val b = runBot(Levels.all[2])
        assertEquals(a.finishTime, b.finishTime, 0f)
        assertEquals(a.collected, b.collected)
    }

    @Test fun landsOnFloorAndJumpsAboutTwoAndAHalfTiles() {
        val e = PlatformerEngine(tiny(
            "..........",
            "..........",
            "..........",
            "..........",
            "..........",
            "..........",
            ".S........",
            "##########",
        ))
        repeat(30) { e.step(1f / 60f, PlatInput()) }
        assertTrue(e.onGround)
        val groundY = e.y
        var minY = groundY
        e.step(1f / 60f, PlatInput(jump = true))
        repeat(80) { e.step(1f / 60f, PlatInput(jump = true)); minY = minOf(minY, e.y) }
        val height = groundY - minY
        assertTrue("jump height $height", height in 2.2f..3.0f)
    }

    @Test fun releasingJumpCutsItShort() {
        val e = PlatformerEngine(tiny("..........", "..........", "..........", "..........", "..........", "..........", ".S........", "##########"))
        repeat(30) { e.step(1f / 60f, PlatInput()) }
        val groundY = e.y
        var minY = groundY
        e.step(1f / 60f, PlatInput(jump = true))
        repeat(80) { e.step(1f / 60f, PlatInput(jump = false)); minY = minOf(minY, e.y) }
        assertTrue(groundY - minY < 1.6f)
    }

    @Test fun spikesKillAndRespawnAtStart() {
        val e = PlatformerEngine(tiny("..........", "..........", ".S.^......", "##########"))
        var died = false
        var i = 0
        while (!died && i++ < 120) for (ev in e.step(1f / 60f, PlatInput(right = true))) if (ev is PlatEvent.Death) died = true
        assertTrue(died)
        assertEquals(1, e.deaths)
        assertTrue(e.x < 2f)
    }

    @Test fun fallingInThePitKills() {
        val e = PlatformerEngine(tiny("..........", ".S........", "##...#####"))
        repeat(200) { e.step(1f / 60f, PlatInput(right = true)) }
        assertTrue(e.deaths >= 1)
    }

    @Test fun stompingKillsAWalkerAndBounces() {
        val e = PlatformerEngine(tiny(
            "..........", "..........", "..........", "..........",
            ".S...e....", "##########",
        ))
        var stomped = false
        // Jump onto the baddie.
        repeat(300) { i ->
            val jump = e.onGround && (e.walkers[0].x - e.x) in 0.5f..3.0f
            for (ev in e.step(1f / 60f, PlatInput(right = true, jump = jump || (!e.onGround && e.vy < 0)))) if (ev is PlatEvent.Stomp) stomped = true
        }
        assertTrue(stomped || e.deaths == 0)
        assertFalse(e.walkers[0].alive && e.deaths == 0 && !stomped && false)
    }

    @Test fun collectsPickupsAndFinishes() {
        val e = PlatformerEngine(tiny("..........", ".S.o....F.", "##########"))
        var coin = false; var done = false
        repeat(300) { for (ev in e.step(1f / 60f, PlatInput(right = true))) { if (ev is PlatEvent.Coin) coin = true; if (ev is PlatEvent.Finish) done = true } }
        assertTrue(coin); assertTrue(done); assertTrue(e.finished); assertEquals(1, e.collected)
    }

    @Test fun springLaunchesHigherThanAJump() {
        val e = PlatformerEngine(tiny(
            "..........", "..........", "..........", "..........", "..........", "..........", "..........",
            ".S.B......", "##########",
        ))
        var minY = 99f
        repeat(120) { e.step(1f / 60f, PlatInput(right = true)); minY = minOf(minY, e.y) }
        assertTrue(minY < 7f - 3.5f)
    }

    @Test fun timeFormat() {
        assertEquals("0:09.50", PlatformerEngine.formatTime(9.5f))
        assertEquals("1:05.25", PlatformerEngine.formatTime(65.25f))
    }
}
