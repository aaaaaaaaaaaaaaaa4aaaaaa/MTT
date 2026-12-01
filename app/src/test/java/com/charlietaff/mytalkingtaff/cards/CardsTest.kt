package com.charlietaff.mytalkingtaff.cards

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class CardsTest {

    // ---------------- catalog ----------------
    @Test fun catalogIsWellFormed() {
        val all = CardCatalog.all
        assertEquals(67, all.size)
        assertEquals(all.size, all.map { it.id }.toSet().size)
        assertEquals((1..all.size).toList(), all.map { it.number })
        all.forEach { c ->
            assertTrue(c.id, c.name.isNotBlank() && c.flavour.isNotBlank())
            CardStat.entries.forEach { assertTrue("${c.id} ${it.name}", c.stats[it] in 10..99) }
            when (c.art.kind) {
                ArtKind.ICON -> assertNotNull(c.id, c.art.emoji)
                else -> assertNotNull(c.id, c.art.res)
            }
            assertTrue(c.id, c.art.bg.size >= 2)
        }
    }

    @Test fun everyRarityAndSetIsPopulated() {
        Rarity.entries.forEach { assertTrue(it.name, CardCatalog.byRarity.getValue(it).size >= 6) }
        CardSet.entries.forEach { assertTrue(it.name, CardCatalog.bySet.getValue(it).size >= 4) }
        // The four colourways of the 3D-printed bust are one per rarity.
        val busts = listOf("print_blue", "print_silver", "print_purple", "print_orange").map { CardCatalog.byId.getValue(it) }
        assertEquals(Rarity.entries.toSet(), busts.map { it.rarity }.toSet())
    }

    @Test fun higherRarityMeansHigherPower() {
        val avg = Rarity.entries.map { r -> CardCatalog.byRarity.getValue(r).map { it.stats.total }.average() }
        assertTrue(avg.zipWithNext().all { (a, b) -> a < b })
    }

    // ---------------- packs ----------------
    @Test fun packsHaveTheRightSizeAndGuarantees() {
        val rnd = Random(1)
        repeat(2000) {
            val std = PackEngine.open(PackType.STANDARD, random = rnd)
            assertEquals(5, std.pulls.size)
            assertTrue(std.pulls.last().card.rarity.ordinal >= Rarity.SILVER.ordinal)
            val dlx = PackEngine.open(PackType.DELUXE, random = rnd)
            assertEquals(8, dlx.pulls.size)
            assertTrue(dlx.pulls.count { it.card.rarity.ordinal >= Rarity.PURPLE.ordinal } >= 1)
            assertTrue(dlx.pulls.count { it.card.rarity.ordinal >= Rarity.SILVER.ordinal } >= 3)
            // Best card last, for the reveal.
            assertTrue(dlx.pulls.map { it.card.rarity.ordinal }.let { it == it.sorted() })
        }
        assertEquals(3, PackEngine.open(PackType.DAILY, random = rnd).pulls.size)
    }

    @Test fun rarityOddsMatchTheWeights() {
        val rnd = Random(7)
        val n = 60_000
        val counts = IntArray(4)
        repeat(n) { counts[PackEngine.rollRarity(null, rnd).ordinal]++ }
        val total = Rarity.entries.sumOf { it.weight }.toDouble()
        Rarity.entries.forEach { r ->
            val expected = r.weight / total
            val actual = counts[r.ordinal] / n.toDouble()
            assertEquals(r.name, expected, actual, 0.01)
        }
    }

    @Test fun foilsAreRareButExist() {
        val rnd = Random(3)
        val pulls = (1..4000).flatMap { PackEngine.open(PackType.STANDARD, random = rnd).pulls }
        val rate = pulls.count { it.foil } / pulls.size.toDouble()
        assertEquals(PackEngine.FOIL_CHANCE, rate, 0.015)
    }

    @Test fun pityGuaranteesPurpleAndOrange() {
        val rnd = Random(11)
        // Walk packs with the counters, never touching luck: the pity must always fire in time.
        var pity = Pity()
        var sinceOrange = 0
        var sincePurple = 0
        repeat(3000) {
            val r = PackEngine.open(PackType.STANDARD, pity, rnd)
            sincePurple = if (r.pulls.any { it.card.rarity.ordinal >= Rarity.PURPLE.ordinal }) 0 else sincePurple + 1
            sinceOrange = if (r.pulls.any { it.card.rarity == Rarity.ORANGE }) 0 else sinceOrange + 1
            assertTrue("purple drought $sincePurple", sincePurple < PackEngine.PURPLE_PITY)
            assertTrue("orange drought $sinceOrange", sinceOrange < PackEngine.ORANGE_PITY)
            pity = r.pity
        }
    }

    @Test fun pityFiresOnTheNextPack() {
        val forced = PackEngine.open(PackType.STANDARD, Pity(purple = 4, orange = 14), Random(5))
        assertTrue(forced.pulls.any { it.card.rarity == Rarity.ORANGE })
        assertEquals(0, forced.pity.orange)
        assertEquals(0, forced.pity.purple)
        val fresh = PackEngine.open(PackType.DAILY, Pity(0, 0), Random(2))
        assertTrue(fresh.pity.orange in 0..1)
    }

    // ---------------- battles ----------------
    private fun fighters(r: Rarity, n: Int = 5) = CardCatalog.byRarity.getValue(r).take(n).map { Fighter(it) }

    @Test fun foilBoostsStats() {
        val c = CardCatalog.byId.getValue("charlie_root")
        assertTrue(Fighter(c, true).power > Fighter(c, false).power)
    }

    @Test fun aBattleRunsFiveRoundsAndScoresAddUp() {
        val b = CardBattle(fighters(Rarity.SILVER), fighters(Rarity.BLUE), Difficulty.NORMAL, Random(1))
        assertNull(b.outcome)
        repeat(5) { i ->
            assertEquals(BattlePhase.PICK_CARD, b.phase)
            assertTrue(b.playCard(0))
            assertEquals(BattlePhase.PICK_STAT, b.phase)
            assertEquals(if (i % 2 == 0) BattleSide.PLAYER else BattleSide.RIVAL, b.chooser)
            assertFalse(b.playCard(0)) // can't play twice in a round
            if (b.chooser == BattleSide.PLAYER) {
                assertNull(b.resolve()) // must name a stat
                assertNotNull(b.resolve(CardStat.BRAINS))
            } else {
                assertNotNull(b.rivalStat)
                assertNotNull(b.resolve())
            }
            b.nextRound()
        }
        assertEquals(BattlePhase.DONE, b.phase)
        assertEquals(5, b.results.size)
        assertEquals(b.results.count { it.winner == BattleSide.PLAYER }, b.playerScore)
        assertEquals(b.results.count { it.winner == BattleSide.RIVAL }, b.rivalScore)
        assertNotNull(b.outcome)
        assertTrue(b.playerHand.isEmpty() && b.rivalHand.isEmpty())
    }

    private fun winRate(player: List<Fighter>, rival: List<Fighter>, diff: Difficulty, games: Int = 400): Double {
        var wins = 0
        for (g in 0 until games) {
            val rnd = Random(g)
            val b = CardBattle(player.shuffled(rnd), rival, diff, rnd)
            var guard = 0
            while (b.phase != BattlePhase.DONE && guard++ < 50) {
                b.playCard(rnd.nextInt(b.playerHand.size))
                b.resolve(CardStat.entries[rnd.nextInt(4)])?.let { } ?: b.resolve()
                b.nextRound()
            }
            if (b.outcome == BattleOutcome.WIN) wins++
        }
        return wins / games.toDouble()
    }

    @Test fun strongerDecksWinMostGames() {
        assertTrue(winRate(fighters(Rarity.ORANGE, 5), fighters(Rarity.BLUE), Difficulty.HARD) > 0.85)
        assertTrue(winRate(fighters(Rarity.BLUE), fighters(Rarity.PURPLE), Difficulty.HARD) < 0.25)
    }

    @Test fun rivalDecksMatchTheirDifficulty() {
        fun avg(r: Rival, d: Difficulty) = (1..60).map { RivalDecks.build(r, d, Random(it)).map { f -> f.card.stats.total }.average() }.average()
        Rival.entries.forEach { r ->
            assertTrue(avg(r, Difficulty.EASY) < avg(r, Difficulty.NORMAL))
            assertTrue(avg(r, Difficulty.NORMAL) < avg(r, Difficulty.HARD))
            RivalDecks.build(r, Difficulty.HARD, Random(4)).let { deck ->
                assertEquals(5, deck.size)
                assertEquals(5, deck.map { it.card.id }.toSet().size)
            }
        }
    }

    @Test fun autoDeckPicksTheStrongest() {
        val owned = CardCatalog.all.map { Fighter(it) }
        val deck = CardBattle.autoDeck(owned)
        assertEquals(5, deck.size)
        assertTrue(deck.map { it.power }.min() >= owned.sortedByDescending { it.power }[5].power)
    }
}
