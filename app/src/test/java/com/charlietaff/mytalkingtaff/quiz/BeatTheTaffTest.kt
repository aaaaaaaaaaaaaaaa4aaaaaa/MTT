package com.charlietaff.mytalkingtaff.quiz

import com.charlietaff.mytalkingtaff.film.FilmTakes
import com.charlietaff.mytalkingtaff.film.PitchGenerator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class BeatTheTaffTest {

    @Test fun bankIsWellFormed() {
        assertEquals(QuizBank.all.size, QuizBank.all.map { it.id }.toSet().size)
        QuizBank.all.forEach { q ->
            assertEquals(q.id, 3, q.answers.size)
            assertEquals(q.id, 3, q.answers.toSet().size)
            assertTrue(q.id, q.difficulty in 1..3)
        }
        QuizCategory.entries.forEach { assertTrue(QuizBank.byCategory(it).size >= 20) }
    }

    @Test fun deckDealsWithoutRepeatsThenReshuffles() {
        val deck = QuestionDeck(Random(1), setOf(QuizCategory.CINEMA))
        val size = QuizBank.byCategory(QuizCategory.CINEMA).size
        val seen = (0 until size).map { deck.next(3).question.id }
        assertEquals(size, seen.toSet().size)
        val asked = deck.next(3) // reshuffled pool still works
        assertEquals(asked.question.correct, asked.options[asked.correctIndex])
    }

    @Test fun deckRespectsDifficultyCap() {
        val deck = QuestionDeck(Random(2))
        repeat(30) { assertTrue(deck.next(1).question.difficulty <= 1) }
    }

    @Test fun cashBuilderPotAndStreakBonus() {
        val cb = CashBuilder(10_000)
        cb.answer(true); cb.answer(true); cb.answer(true) // 10 + 10 + 15
        cb.answer(false)
        cb.answer(true) // streak reset: 10
        assertEquals(45, cb.pot)
        assertEquals(4, cb.correct)
        cb.tick(10_000)
        assertTrue(cb.finished)
        assertEquals(0, cb.answer(true))
    }

    @Test fun offersScaleWithPot() {
        val offers = Offers.forPot(40)
        assertEquals(listOf(20, 40, 120, 200), offers.map { it.prize })
        assertTrue(offers.zipWithNext().all { (a, b) -> a.playerClockMs > b.playerClockMs })
        assertEquals(CashBuilder.MIN_POT, Offers.forPot(0)[1].prize)
    }

    @Test fun duelOnlyRunsActiveClock() {
        val d = ClockDuel(10_000, 8_000)
        d.tick(3_000)
        assertEquals(7_000, d.playerMs)
        assertEquals(8_000, d.taffMs)
        d.answer(false) // wrong: still player's turn
        assertEquals(Duelist.PLAYER, d.turn)
        d.answer(true)
        assertEquals(Duelist.TAFF, d.turn)
        d.tick(8_000)
        assertEquals(Duelist.PLAYER, d.winner)
        d.tick(5_000) // no change after it's over
        assertEquals(7_000, d.playerMs)
    }

    @Test fun duelPlayerTimesOut() {
        val d = ClockDuel(1_000, 50_000)
        assertNull(d.winner)
        d.tick(1_500)
        assertEquals(Duelist.TAFF, d.winner)
        assertFalse(d.playerMs < 0)
    }

    @Test fun filmContentIsUsable() {
        assertTrue(FilmTakes.films.size >= 30)
        FilmTakes.films.forEach { assertTrue(it.rating in 1..10) }
        val p = PitchGenerator.generate(Random(7))
        assertTrue(p.voiceover.startsWith("In a world"))
        assertTrue(p.voiceover.contains(p.title))
    }
}
