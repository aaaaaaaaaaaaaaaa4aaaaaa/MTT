package com.charlietaff.mytalkingtaff.essay

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class EssayRunTest {

    private fun topic(id: String = "leicester") = EssayContent.topics.first { it.id == id }

    /** Plays a run perfectly: dismisses every distraction, always picks the right word. */
    private fun speedrun(run: EssayRun, tapMs: Long = 120): Int {
        var taps = 0
        while (!run.finished && taps < 10_000) {
            run.tick(tapMs)
            run.distraction?.let { run.dismiss(peek = false) }
            run.choice?.let { run.answer(it.correct) }
            run.tap()
            taps++
        }
        return taps
    }

    @Test fun contentIsWellFormed() {
        assertEquals(EssayContent.topics.size, EssayContent.topics.map { it.id }.toSet().size)
        EssayContent.topics.forEach { t -> t.sections.forEach { assertTrue(t.id, it.isNotEmpty()) } }
        EssayContent.wordChoices.forEach { assertEquals(3, it.options.toSet().size) }
        assertTrue(EssayContent.distractions.size >= 6)
    }

    @Test fun essayMeetsWordTargetAndSectionsAreOrdered() {
        EssayContent.topics.forEach { t ->
            val run = EssayRun(t, Random(3))
            assertTrue(t.id, run.totalWords >= t.targetWords - 10)
            assertTrue(run.sectionEnds.toList() == run.sectionEnds.sorted())
            assertEquals(run.text.length, run.sectionEnds.last())
        }
    }

    @Test fun perfectRunFinishesWithAllSplitsAndTopGrade() {
        val run = EssayRun(topic(), Random(1))
        val taps = speedrun(run, tapMs = 100) // 10 taps a second: fast fingers
        assertTrue(run.finished)
        assertTrue("taps=$taps", taps in run.tapsTarget / 2..run.tapsTarget * 2)
        assertTrue(run.splits.all { it > 0 })
        assertTrue(run.splits.toList() == run.splits.sorted())
        assertEquals(run.text, run.typedText)
        assertTrue(run.distractionsIgnored > 0)
        assertEquals(Grade.A_STAR, run.grade())
    }

    @Test fun distractionsBlockTypingUntilDismissed() {
        val run = EssayRun(topic(), Random(2))
        while (run.distraction == null) run.tick(100)
        val before = run.typed
        assertEquals(TapResult.BLOCKED, run.tap())
        assertEquals(before, run.typed)
        val penalty = run.distraction!!.lookPenaltyMs
        run.dismiss(peek = true)
        assertNull(run.distraction)
        assertEquals(penalty, run.penaltyMs)
        assertEquals(TapResult.TYPED, run.tap())
    }

    @Test fun sectionEndOffersAWordChoiceAndWrongAnswersHurt() {
        val run = EssayRun(topic("vardy"), Random(4))
        var r: TapResult
        do {
            run.distraction?.let { run.dismiss(false) }
            r = run.tap()
        } while (r != TapResult.SECTION_DONE)
        assertNotNull(run.choice)
        assertEquals(TapResult.BLOCKED, run.tap())
        val wrong = run.choiceOptions.first { it != run.choice!!.correct }
        assertFalse(run.answer(wrong))
        assertEquals(88, run.quality)
        assertEquals(2000, run.penaltyMs)
        assertNull(run.choice)
    }

    @Test fun slowAndSloppyRunGradesLow() {
        val run = EssayRun(topic("matrix"), Random(5))
        var taps = 0
        while (!run.finished && taps < 10_000) {
            run.tick(600) // under two taps a second
            run.distraction?.let { run.dismiss(peek = true) }
            run.choice?.let { c -> run.answer(run.choiceOptions.first { it != c.correct }) }
            run.tap(); taps++
        }
        assertTrue(run.finished)
        assertTrue(run.grade() <= Grade.D)
    }

    @Test fun timeFormatting() {
        assertEquals("1:05.43", EssayRun.formatTime(65_432))
        assertEquals("-1.20", EssayRun.formatDelta(-1_204))
        assertEquals("+0.05", EssayRun.formatDelta(51))
    }
}
