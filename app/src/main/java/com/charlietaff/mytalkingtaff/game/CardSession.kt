package com.charlietaff.mytalkingtaff.game

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import com.charlietaff.mytalkingtaff.TaffViewModel
import com.charlietaff.mytalkingtaff.audio.Sfx
import com.charlietaff.mytalkingtaff.audio.VoicePreset
import com.charlietaff.mytalkingtaff.cards.BattleOutcome
import com.charlietaff.mytalkingtaff.cards.BattleSide
import com.charlietaff.mytalkingtaff.cards.Card
import com.charlietaff.mytalkingtaff.cards.CardCatalog
import com.charlietaff.mytalkingtaff.cards.CardSet
import com.charlietaff.mytalkingtaff.cards.Difficulty
import com.charlietaff.mytalkingtaff.cards.Fighter
import com.charlietaff.mytalkingtaff.cards.PackEngine
import com.charlietaff.mytalkingtaff.cards.PackType
import com.charlietaff.mytalkingtaff.cards.Pity
import com.charlietaff.mytalkingtaff.cards.Pull
import com.charlietaff.mytalkingtaff.cards.Rarity
import com.charlietaff.mytalkingtaff.cards.Rival
import com.charlietaff.mytalkingtaff.cards.RoundResult
import com.charlietaff.mytalkingtaff.character.CharacterState
import com.charlietaff.mytalkingtaff.character.Prop
import com.charlietaff.mytalkingtaff.content.CardLines
import com.charlietaff.mytalkingtaff.content.TaffLines
import com.charlietaff.mytalkingtaff.device.Buzz
import com.charlietaff.mytalkingtaff.ui.fx.FxEvent
import java.time.LocalDate
import kotlin.math.min
import kotlin.random.Random

enum class CardsTab(val label: String) { PACKS("Packs"), ALBUM("Album"), BATTLE("Top Taff") }

/** A pack that has been paid for and rolled; the opening screen plays it back card by card. */
data class PackOpening(
    val type: PackType,
    val pulls: List<Pull>,
    val isNew: List<Boolean>,
    val newSets: List<CardSet>,
    val setBonus: Int,
)

/**
 * Taff Cards: buying and rolling packs, the album, squishing spare copies for Fox Coins and
 * the battle rewards. Rules live in cards/ (pure and tested); this class adds saving, sound,
 * haptics and Charlie's reactions. Ownership is stored as counters in PlayerState.stats.
 */
class CardSession(private val vm: TaffViewModel) {
    var tab by mutableStateOf(CardsTab.PACKS)
    var opening by mutableStateOf<PackOpening?>(null)
        private set

    private val random = Random(System.nanoTime())

    // ------------------------------------------------------------------ inventory

    fun dailyAvailable(p: PlayerState = vm.player.value): Boolean =
        p.loaded && p.stat(Stat.DAILY_PACK_DAY) != LocalDate.now().toEpochDay().toInt()

    /** Copies you could squish and still keep the card (foil copies are always kept). */
    fun spares(p: PlayerState, card: Card): Int {
        val c = p.cardCount(card.id)
        val f = p.foilCount(card.id)
        return (if (f > 0) c - f else c - 1).coerceAtLeast(0)
    }

    fun spareValue(p: PlayerState): Int = CardCatalog.all.sumOf { spares(p, it) * it.rarity.squish }

    fun spareCount(p: PlayerState): Int = CardCatalog.all.sumOf { spares(p, it) }

    fun setBonus(set: CardSet): Int = 50 + 10 * CardCatalog.bySet.getValue(set).size

    /** One fighter per owned card (foil if you hold a foil copy), for deck building. */
    fun ownedFighters(p: PlayerState): List<Fighter> =
        CardCatalog.all.filter { p.cardCount(it.id) > 0 }.map { Fighter(it, p.foilCount(it.id) > 0) }

    // ------------------------------------------------------------------ packs

    fun openPack(type: PackType): Boolean {
        if (opening != null) return false
        val p = vm.player.value
        if (!p.loaded) return false
        val today = LocalDate.now().toEpochDay().toInt()
        if (type.daily) {
            if (!dailyAvailable(p)) return false
        } else if (p.coins < type.price) {
            vm.perform(CharacterState.ANNOYED, TaffLines.pick(TaffLines.notEnoughCoins), Sfx.BUZZER, Buzz.ERROR)
            return false
        }

        val result = PackEngine.open(type, Pity(p.stat(Stat.PITY_PURPLE), p.stat(Stat.PITY_ORANGE)), random)
        val seen = HashSet<String>()
        val isNew = result.pulls.map { p.cardCount(it.card.id) == 0 && seen.add(it.card.id) }

        val gained = result.pulls.groupingBy { it.card.id }.eachCount()
        val before = CardSet.entries.filter { s -> CardCatalog.setComplete(s) { id -> p.cardCount(id) } }.toSet()
        val after = CardSet.entries.filter { s -> CardCatalog.setComplete(s) { id -> p.cardCount(id) + (gained[id] ?: 0) } }.toSet()
        val newSets = (after - before).filter { p.stat(Stat.setDone(it.name)) == 0 }
        val bonus = newSets.sumOf { setBonus(it) }

        vm.mutate { s ->
            var n = s
            n = if (type.daily) n.withStat(Stat.DAILY_PACK_DAY, today) else n.copy(coins = n.coins - type.price)
            for (pull in result.pulls) {
                n = n.inc(Stat.card(pull.card.id))
                if (pull.foil) n = n.inc(Stat.foil(pull.card.id)).inc(Stat.CARD_FOILS)
                if (pull.card.rarity == Rarity.ORANGE) n = n.inc(Stat.CARD_ORANGE_PULLS)
            }
            n = n.inc(Stat.CARD_PACKS)
                .withStat(Stat.PITY_PURPLE, result.pity.purple)
                .withStat(Stat.PITY_ORANGE, result.pity.orange)
            for (set in newSets) n = n.withStat(Stat.setDone(set.name), 1).copy(coins = n.coins + setBonus(set))
            n
        }
        opening = PackOpening(type, result.pulls, isNew, newSets, bonus)
        vm.sfx.play(Sfx.CLAPPER)
        vm.perform(CharacterState.HYPED, TaffLines.pick(CardLines.openPack), null, Buzz.TAP, 2200, VoicePreset.HYPE_VARDY)
        return true
    }

    fun closeOpening() {
        val o = opening ?: return
        opening = null
        if (o.newSets.isNotEmpty()) {
            vm.toast("Set complete: ${o.newSets.joinToString { it.label }}", "+${o.setBonus} Fox Coins", "🏅")
            vm.celebrate(Sfx.CHANT)
            vm.perform(CharacterState.CELEBRATING, TaffLines.pick(CardLines.setComplete), null, Buzz.GOAL, 3000, VoicePreset.HYPE_VARDY)
        }
    }

    /** Fires the sound, haptics, sparks and Charlie's line when a card is turned over. */
    fun onReveal(pull: Pull, isNew: Boolean) {
        val gold = Color(0xFFFFC72C)
        when (pull.card.rarity) {
            Rarity.BLUE -> {
                vm.sfx.play(Sfx.POP)
                vm.haptics.buzz(Buzz.TAP)
                if (!isNew && random.nextFloat() < 0.5f) vm.character.say(TaffLines.pick(CardLines.dupe))
            }
            Rarity.SILVER -> {
                vm.sfx.play(Sfx.CHIME)
                vm.haptics.buzz(Buzz.TAP)
                vm.fx(FxEvent.Sparks(0.5f, 0.42f, Color(0xFFC4CCD8)))
                if (random.nextFloat() < 0.4f) vm.character.say(TaffLines.pick(CardLines.silver))
            }
            Rarity.PURPLE -> {
                vm.sfx.play(Sfx.STING)
                vm.haptics.buzz(Buzz.THUD)
                vm.fx(FxEvent.Sparks(0.5f, 0.42f, Color(0xFF9B5CF0)))
                vm.fx(FxEvent.Flash(Color(0x339B5CF0), 220))
                vm.perform(CharacterState.HYPED, TaffLines.pick(CardLines.purple), null, null, 2400, VoicePreset.HYPE_VARDY)
            }
            Rarity.ORANGE -> {
                vm.celebrate(Sfx.CHANT)
                vm.sfx.play(Sfx.HORN)
                vm.character.showProp(Prop.FLARE, 3500)
                vm.perform(CharacterState.CELEBRATING, TaffLines.pick(CardLines.orange), null, Buzz.GOAL, 3500, VoicePreset.HYPE_VARDY)
            }
        }
        if (pull.foil) {
            vm.fx(FxEvent.Sparks(0.5f, 0.42f, gold))
            vm.sfx.play(Sfx.COIN)
            if (pull.card.rarity.ordinal < Rarity.PURPLE.ordinal) {
                vm.perform(CharacterState.HYPED, TaffLines.pick(CardLines.foil), null, Buzz.SUCCESS, 2200, VoicePreset.HYPE_VARDY)
            }
        }
    }

    // ------------------------------------------------------------------ squish

    /** Squish up to [n] spare copies of [card]. Returns the Fox Coins earned. */
    fun squish(card: Card, n: Int = Int.MAX_VALUE): Int {
        val p = vm.player.value
        val take = min(n, spares(p, card))
        if (take <= 0) return 0
        val value = take * card.rarity.squish
        vm.mutate { s ->
            val t = min(take, spares(s, card))
            s.withStat(Stat.card(card.id), s.cardCount(card.id) - t).inc(Stat.CARD_SQUISHED, t)
        }
        vm.addCoins(value, "Squished $take spare ${card.name}")
        vm.sfx.play(Sfx.SLURP)
        return value
    }

    fun squishAll(): Int {
        val p = vm.player.value
        val total = spareValue(p)
        val count = spareCount(p)
        if (count <= 0) {
            vm.character.say(TaffLines.pick(CardLines.noSpares))
            return 0
        }
        vm.mutate { s ->
            var n = s
            var squished = 0
            for (c in CardCatalog.all) {
                val t = spares(n, c)
                if (t > 0) {
                    n = n.withStat(Stat.card(c.id), n.cardCount(c.id) - t)
                    squished += t
                }
            }
            n.inc(Stat.CARD_SQUISHED, squished)
        }
        vm.addCoins(total, "Squished $count spare cards")
        vm.sfx.play(Sfx.SLURP)
        vm.perform(CharacterState.CELEBRATING, TaffLines.pick(CardLines.squish), null, Buzz.SUCCESS, 2200)
        return total
    }

    // ------------------------------------------------------------------ battles

    fun onBattleStart(rival: Rival) {
        val preset = if (rival == Rival.STEVE) VoicePreset.BIG_STEVE else VoicePreset.STANDARD
        vm.perform(CharacterState.HACKER_SMUG, TaffLines.pick(CardLines.battleStart), Sfx.WHISTLE, Buzz.TAP, 2400, preset)
    }

    fun onBattleRound(rival: Rival, r: RoundResult) {
        val steve = rival == Rival.STEVE
        val preset = if (steve) VoicePreset.BIG_STEVE else VoicePreset.STANDARD
        when (r.winner) {
            BattleSide.PLAYER -> {
                vm.sfx.play(Sfx.CORRECT)
                vm.haptics.buzz(Buzz.TAP)
                vm.fx(FxEvent.Sparks(0.3f, 0.45f, Color(0xFF00FF88)))
                vm.perform(CharacterState.ANNOYED, TaffLines.pick(if (steve) CardLines.steveLosesRound else CardLines.playerWinsRound), null, null, 1800, preset)
            }
            BattleSide.RIVAL -> {
                vm.sfx.play(Sfx.WRONG)
                vm.haptics.buzz(Buzz.THUD)
                vm.perform(CharacterState.HACKER_SMUG, TaffLines.pick(if (steve) CardLines.steveWinsRound else CardLines.rivalWinsRound), null, null, 1800, preset)
            }
            null -> {
                vm.sfx.play(Sfx.BEEP)
                vm.character.say(TaffLines.pick(CardLines.tiedRound))
            }
        }
    }

    /** Saves the result and pays out. Returns the Fox Coins won. */
    fun finishBattle(rival: Rival, difficulty: Difficulty, outcome: BattleOutcome): Int {
        val coins = when (outcome) {
            BattleOutcome.WIN -> difficulty.reward
            BattleOutcome.DRAW -> difficulty.reward / 4
            BattleOutcome.LOSE -> 5
        }
        vm.mutate { s ->
            var n = s.inc(Stat.CARD_BATTLES)
            if (outcome == BattleOutcome.WIN) n = n.inc(Stat.CARD_WINS)
            n
        }
        vm.addCoins(coins, "Top Taff vs ${rival.label} (${difficulty.label})")
        val steve = rival == Rival.STEVE
        val preset = if (steve) VoicePreset.BIG_STEVE else VoicePreset.STANDARD
        when (outcome) {
            BattleOutcome.WIN -> {
                vm.celebrate(Sfx.CHEER)
                vm.perform(CharacterState.ANNOYED, TaffLines.pick(if (steve) CardLines.steveLosesBattle else CardLines.playerWinsBattle), null, Buzz.GOAL, 3500, preset)
            }
            BattleOutcome.LOSE -> {
                vm.slam(0.5f)
                vm.perform(CharacterState.CELEBRATING, TaffLines.pick(if (steve) CardLines.steveWinsBattle else CardLines.rivalWinsBattle), null, null, 3500, preset)
            }
            BattleOutcome.DRAW -> vm.perform(CharacterState.THINKING, TaffLines.pick(CardLines.drawBattle), Sfx.WHISTLE, Buzz.THUD, 2500, preset)
        }
        return coins
    }
}
