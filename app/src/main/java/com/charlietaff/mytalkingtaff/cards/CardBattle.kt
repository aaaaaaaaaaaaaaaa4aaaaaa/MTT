package com.charlietaff.mytalkingtaff.cards

import kotlin.math.roundToInt
import kotlin.random.Random

/** A card in play. Foil copies get +8% on every stat. */
data class Fighter(val card: Card, val foil: Boolean = false) {
    fun stat(s: CardStat): Int = (card.stats[s] * if (foil) 1.08 else 1.0).roundToInt()
    val power: Int get() = CardStat.entries.sumOf { stat(it) }
}

enum class Rival(val label: String, val emoji: String) {
    CHARLIE("Charlie", "🦊"),
    STEVE("Big Steve", "⭐"),
}

enum class Difficulty(val label: String, val reward: Int, val statSkill: Double, val cardSkill: Double) {
    EASY("Easy", 30, 0.55, 0.0),
    NORMAL("Normal", 55, 0.85, 0.5),
    HARD("Hard", 90, 1.0, 0.85),
}

enum class BattleSide { PLAYER, RIVAL }
enum class BattlePhase { PICK_CARD, PICK_STAT, RESOLVED, DONE }
enum class BattleOutcome { WIN, DRAW, LOSE }

data class RoundResult(
    val round: Int,
    val chooser: BattleSide,
    val stat: CardStat,
    val playerCard: Fighter,
    val rivalCard: Fighter,
    val playerValue: Int,
    val rivalValue: Int,
    /** null = tie: nobody scores. */
    val winner: BattleSide?,
)

/**
 * "Top Taff": five rounds. Each round both sides play a card from their hand, then one side
 * (you on rounds 1, 3 and 5; your rival on 2 and 4) names the stat, blind to the other card.
 * Higher stat takes the round. Pure Kotlin so the rules are unit-tested.
 */
class CardBattle(
    player: List<Fighter>,
    rival: List<Fighter>,
    val difficulty: Difficulty,
    private val random: Random = Random.Default,
) {
    val playerHand = player.toMutableList()
    val rivalHand = rival.toMutableList()
    val totalRounds = player.size
    val results = ArrayList<RoundResult>()

    var round = 0; private set
    var playerScore = 0; private set
    var rivalScore = 0; private set
    var phase = BattlePhase.PICK_CARD; private set
    var playerCard: Fighter? = null; private set
    var rivalCard: Fighter? = null; private set
    var chooser = BattleSide.PLAYER; private set
    /** The stat your rival has already named when it's his pick (revealed before the result). */
    var rivalStat: CardStat? = null; private set

    fun playCard(index: Int): Boolean {
        if (phase != BattlePhase.PICK_CARD || index !in playerHand.indices || rivalHand.isEmpty()) return false
        playerCard = playerHand.removeAt(index)
        val rc = pickRivalCard()
        rivalCard = rc
        chooser = if (round % 2 == 0) BattleSide.PLAYER else BattleSide.RIVAL
        rivalStat = if (chooser == BattleSide.RIVAL) pickRivalStat(rc) else null
        phase = BattlePhase.PICK_STAT
        return true
    }

    /** Resolve the round. When it's your pick, pass the stat you chose. */
    fun resolve(playerStat: CardStat? = null): RoundResult? {
        if (phase != BattlePhase.PICK_STAT) return null
        val stat = if (chooser == BattleSide.PLAYER) playerStat ?: return null else rivalStat ?: return null
        val pc = playerCard ?: return null
        val rc = rivalCard ?: return null
        val pv = pc.stat(stat)
        val rv = rc.stat(stat)
        val winner = when {
            pv > rv -> BattleSide.PLAYER
            rv > pv -> BattleSide.RIVAL
            else -> null
        }
        if (winner == BattleSide.PLAYER) playerScore++
        if (winner == BattleSide.RIVAL) rivalScore++
        val r = RoundResult(round, chooser, stat, pc, rc, pv, rv, winner)
        results.add(r)
        phase = BattlePhase.RESOLVED
        return r
    }

    fun nextRound() {
        if (phase != BattlePhase.RESOLVED) return
        round++
        playerCard = null
        rivalCard = null
        rivalStat = null
        phase = if (round >= totalRounds) BattlePhase.DONE else BattlePhase.PICK_CARD
    }

    val outcome: BattleOutcome?
        get() = if (phase != BattlePhase.DONE) null else when {
            playerScore > rivalScore -> BattleOutcome.WIN
            rivalScore > playerScore -> BattleOutcome.LOSE
            else -> BattleOutcome.DRAW
        }

    private fun pickRivalCard(): Fighter {
        val f = if (random.nextDouble() < difficulty.cardSkill) rivalHand.maxBy { it.power } else rivalHand[random.nextInt(rivalHand.size)]
        rivalHand.remove(f)
        return f
    }

    private fun pickRivalStat(f: Fighter): CardStat =
        if (random.nextDouble() < difficulty.statSkill) CardStat.entries.maxBy { f.stat(it) } else CardStat.entries[random.nextInt(4)]

    companion object {
        /** Your strongest five different cards. */
        fun autoDeck(owned: List<Fighter>, size: Int = 5): List<Fighter> = owned.sortedByDescending { it.power }.take(size)
    }
}

/** Builds the rival's five-card deck from his own corner of the catalog. */
object RivalDecks {
    fun build(rival: Rival, difficulty: Difficulty, random: Random = Random.Default): List<Fighter> {
        val theme = when (rival) {
            Rival.CHARLIE -> setOf(CardSet.CHARLIE, CardSet.KALI, CardSet.MATCHDAY, CardSet.PRINTS)
            Rival.STEVE -> setOf(CardSet.STEVE, CardSet.CINEMA, CardSet.ARCADE, CardSet.MOMENTS)
        }
        val plan = when (difficulty) {
            Difficulty.EASY -> listOf(Rarity.BLUE, Rarity.BLUE, Rarity.BLUE, Rarity.SILVER, Rarity.SILVER)
            Difficulty.NORMAL -> listOf(Rarity.BLUE, Rarity.SILVER, Rarity.SILVER, Rarity.PURPLE, Rarity.PURPLE)
            Difficulty.HARD -> listOf(Rarity.SILVER, Rarity.PURPLE, Rarity.PURPLE, Rarity.ORANGE, Rarity.ORANGE)
        }
        val used = HashSet<String>()
        val deck = plan.map { r ->
            val all = CardCatalog.byRarity.getValue(r)
            val themed = all.filter { it.set in theme && it.id !in used }
            val pool = themed.ifEmpty { all.filter { it.id !in used } }.ifEmpty { all }
            val card = pool[random.nextInt(pool.size)]
            used += card.id
            Fighter(card, foil = difficulty == Difficulty.HARD && random.nextFloat() < 0.2f)
        }
        return deck.shuffled(random)
    }
}
