package com.charlietaff.mytalkingtaff.quiz

import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * "Beat the Taff" rules, free of Android so they can be unit-tested.
 *
 * 1. Cash Builder: answer as many as you can before the clock runs out. Each correct answer
 *    adds [CashBuilder.PER_CORRECT] Fox Coins to the pot (streaks add a bonus).
 * 2. Offers: pick a deal. Bigger pots come with less time on your clock.
 * 3. Clock Duel: you and The Taff take turns. Only the side whose turn it is has its clock
 *    running. Answer right and the turn passes; answer wrong and you get another question
 *    while your clock keeps running. Whoever hits zero first loses.
 */
class CashBuilder(val durationMs: Long = 45_000) {
    var remainingMs = durationMs; private set
    var correct = 0; private set
    var wrong = 0; private set
    var streak = 0; private set
    var pot = 0; private set
    val finished: Boolean get() = remainingMs <= 0

    fun tick(dtMs: Long) {
        remainingMs = max(0, remainingMs - dtMs)
    }

    /** Returns the coins this answer added. */
    fun answer(isCorrect: Boolean): Int {
        if (finished) return 0
        return if (isCorrect) {
            correct++
            streak++
            val add = PER_CORRECT + if (streak >= 3) STREAK_BONUS else 0
            pot += add
            add
        } else {
            wrong++
            streak = 0
            0
        }
    }

    companion object {
        const val PER_CORRECT = 10
        const val STREAK_BONUS = 5
        const val MIN_POT = 10
    }
}

enum class OfferTier { SAFE, FAIR, VARDY_RUN, ROOT }

data class Offer(
    val tier: OfferTier,
    val title: String,
    val blurb: String,
    val prize: Int,
    val playerClockMs: Long,
    val taffClockMs: Long,
)

object Offers {
    const val TAFF_CLOCK_MS = 40_000L

    fun forPot(pot: Int): List<Offer> {
        val base = max(pot, CashBuilder.MIN_POT)
        fun scaled(mult: Float) = (base * mult).roundToInt()
        return listOf(
            Offer(OfferTier.SAFE, "Safe Seat", "Half the pot, but you start with a big time lead.", max(5, scaled(0.5f)), 55_000, TAFF_CLOCK_MS),
            Offer(OfferTier.FAIR, "Fair Play", "Keep your pot. Level clocks. May the best fox win.", scaled(1f), 40_000, TAFF_CLOCK_MS),
            Offer(OfferTier.VARDY_RUN, "Vardy Run", "Triple the pot. You're running in behind with less time.", scaled(3f), 30_000, TAFF_CLOCK_MS),
            Offer(OfferTier.ROOT, "sudo all-in", "Five times the pot. Twenty seconds. Root or reboot.", scaled(5f), 20_000, TAFF_CLOCK_MS),
        )
    }
}

enum class Duelist { PLAYER, TAFF }

class ClockDuel(playerClockMs: Long, taffClockMs: Long, firstTurn: Duelist = Duelist.PLAYER) {
    var playerMs = playerClockMs; private set
    var taffMs = taffClockMs; private set
    var turn = firstTurn; private set
    var winner: Duelist? = null; private set
    var playerCorrect = 0; private set
    var taffCorrect = 0; private set

    val isOver: Boolean get() = winner != null

    fun remaining(who: Duelist) = if (who == Duelist.PLAYER) playerMs else taffMs

    /** Advance the clock of whoever's turn it is. */
    fun tick(dtMs: Long) {
        if (isOver) return
        if (turn == Duelist.PLAYER) {
            playerMs = max(0, playerMs - dtMs)
            if (playerMs == 0L) winner = Duelist.TAFF
        } else {
            taffMs = max(0, taffMs - dtMs)
            if (taffMs == 0L) winner = Duelist.PLAYER
        }
    }

    /** The side whose turn it is answers. Right answers pass the turn. */
    fun answer(isCorrect: Boolean) {
        if (isOver) return
        if (isCorrect) {
            if (turn == Duelist.PLAYER) playerCorrect++ else taffCorrect++
            turn = if (turn == Duelist.PLAYER) Duelist.TAFF else Duelist.PLAYER
        }
    }
}

/** How The Taff answers in the duel: speed and accuracy, tuned by the offer the player took. */
data class TaffBrain(val minThinkMs: Long, val maxThinkMs: Long, val accuracy: Float) {
    fun thinkTime(difficulty: Int, random: Random): Long {
        val span = maxThinkMs - minThinkMs
        val base = minThinkMs + (span * random.nextFloat()).toLong()
        return base + (difficulty - 1) * 450L
    }

    fun answersCorrectly(difficulty: Int, random: Random): Boolean =
        random.nextFloat() < (accuracy - (difficulty - 1) * 0.07f).coerceIn(0.4f, 0.97f)

    companion object {
        fun forOffer(tier: OfferTier): TaffBrain = when (tier) {
            OfferTier.SAFE -> TaffBrain(1800, 4200, 0.78f)
            OfferTier.FAIR -> TaffBrain(1500, 3800, 0.82f)
            OfferTier.VARDY_RUN -> TaffBrain(1300, 3400, 0.85f)
            OfferTier.ROOT -> TaffBrain(1100, 3000, 0.88f)
        }
    }
}
