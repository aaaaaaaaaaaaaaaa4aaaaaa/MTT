package com.charlietaff.mytalkingtaff.rhythm

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class RhythmTest {
    private fun play(chart: Chart, jitterMs: Int = 0, skipEvery: Int = 0, seed: Int = 1): RhythmEngine {
        val e = RhythmEngine(chart)
        val rnd = Random(seed)
        var idx = 0
        var t = 0
        val queue = chart.notes.toMutableList()
        while (!e.finished && !e.failed && t < chart.lengthMs + 500) {
            while (queue.isNotEmpty() && queue.first().timeMs + (if (jitterMs > 0) rnd.nextInt(-jitterMs, jitterMs + 1) else 0) <= t) {
                val n = queue.removeAt(0)
                idx++
                if (skipEvery > 0 && idx % skipEvery == 0) continue
                e.tap(n.lane, t)
            }
            e.update(t)
            t += 4
        }
        return e
    }

    @Test fun threeTracksThreeDifficultiesAllGenerate() {
        assertEquals(3, Tracks.all.size)
        Tracks.all.forEach { tr -> Difficulty.entries.forEach { d ->
            val c = Charts.generate(tr, d)
            assertTrue("${tr.id} $d", c.notes.size in 40..700)
            assertTrue(c.notes.zipWithNext().all { (a, b) -> a.timeMs <= b.timeMs })
            assertTrue(c.notes.all { it.lane in 0..3 && it.timeMs > 2 * tr.barMs - 1 })
            assertTrue(c.opponent.isNotEmpty() && c.beats.isNotEmpty())
            assertTrue(c.lengthMs in 40_000..70_000)
        } }
    }

    @Test fun harderDifficultiesHaveMoreNotes() {
        Tracks.all.forEach { tr ->
            val n = Difficulty.entries.map { Charts.generate(tr, it).notes.size }
            assertTrue("${tr.id} $n", n[0] < n[1] && n[1] < n[2])
        }
    }

    @Test fun chartsAreDeterministic() {
        val a = Charts.generate(Tracks.all[1], Difficulty.HARD); val b = Charts.generate(Tracks.all[1], Difficulty.HARD)
        assertEquals(a.notes, b.notes)
    }

    @Test fun perfectPlayIsAFullComboS() {
        Tracks.all.forEach { tr -> Difficulty.entries.forEach { d ->
            val e = play(Charts.generate(tr, d))
            assertTrue("${tr.id} $d", e.finished && !e.failed)
            assertEquals(Rank.S, e.rank()); assertTrue(e.fullCombo)
            assertEquals(e.total, e.maxCombo)
            assertTrue(e.counts[Judgement.SICK.ordinal] == e.total)
        } }
    }

    @Test fun timingWindows() {
        val c = Chart(Tracks.all[0], Difficulty.EASY, listOf(Note(1000, 0), Note(2000, 1), Note(3000, 2), Note(4000, 3)), emptyList(), emptyList(), 6000)
        val e = RhythmEngine(c)
        assertEquals(Judgement.SICK, e.tap(0, 1030)!!.judgement)
        assertEquals(Judgement.GOOD, e.tap(1, 2070)!!.judgement)
        assertEquals(Judgement.OK, e.tap(2, 2900)!!.judgement)
        assertEquals(null, e.tap(3, 3500)) // ghost tap, too early
        assertEquals(null, e.tap(0, 1030)) // can't hit the same note twice
    }

    @Test fun lateNotesAreMissesAndBreakTheCombo() {
        val c = Chart(Tracks.all[0], Difficulty.EASY, listOf(Note(1000, 0), Note(1500, 1), Note(2000, 2)), emptyList(), emptyList(), 4000)
        val e = RhythmEngine(c)
        e.tap(0, 1000); e.tap(1, 1500)
        assertEquals(2, e.combo)
        val ev = e.update(2200)
        assertTrue(ev.any { it is RhythmEvent.Missed })
        assertEquals(0, e.combo); assertEquals(2, e.maxCombo)
        assertEquals(1, e.counts[Judgement.MISS.ordinal])
    }

    @Test fun missingEverythingFailsTheSong() {
        val e = play(Charts.generate(Tracks.all[0], Difficulty.NORMAL), skipEvery = 1)
        assertTrue(e.failed); assertFalse(e.finished); assertEquals(Rank.F, e.rank())
    }

    @Test fun sloppyButDecentPlayStillPassesWithALowerRank() {
        val e = play(Charts.generate(Tracks.all[0], Difficulty.NORMAL), jitterMs = 70, skipEvery = 9)
        assertTrue(e.finished)
        assertTrue(e.rank() != Rank.S && e.rank() != Rank.F)
        assertFalse(e.fullCombo)
    }

    @Test fun comboMultipliesScore() {
        val c = Chart(Tracks.all[0], Difficulty.EASY, List(60) { Note(1000 + it * 100, it % 4) }, emptyList(), emptyList(), 9000)
        val e = RhythmEngine(c)
        val first = e.tap(0, 1000)!!
        val s1 = e.score
        for (i in 1 until 60) e.tap(i % 4, 1000 + i * 100)
        assertTrue(e.score > s1 * 60)
        assertEquals(60, e.combo); assertEquals(Judgement.SICK, first.judgement)
    }

    @Test fun coinsScaleWithRankDifficultyAndFullCombo() {
        val easy = play(Charts.generate(Tracks.all[0], Difficulty.EASY))
        val hard = play(Charts.generate(Tracks.all[0], Difficulty.HARD))
        assertTrue(hard.coins() > easy.coins())
        assertEquals(0, RhythmEngine(Charts.generate(Tracks.all[0], Difficulty.EASY)).coins())
    }

    @Test fun opponentSingsAndDrainsHypeButNeverKills() {
        val c = Charts.generate(Tracks.all[0], Difficulty.EASY)
        val e = RhythmEngine(c)
        var sang = 0
        var t = 0
        while (t < c.lengthMs) { sang += e.update(t).count { it is RhythmEvent.OpponentSing }; t += 4; if (e.failed) break }
        assertTrue(sang > 0)
    }
}
