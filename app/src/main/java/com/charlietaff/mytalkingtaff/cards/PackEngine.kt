package com.charlietaff.mytalkingtaff.cards

import kotlin.random.Random

/**
 * The boxes from the "Play With Taff!" 3D-printed set, as card packs.
 * [guarantees] are minimum rarities that must appear (best one lands in the last slot).
 */
enum class PackType(
    val title: String,
    val tagline: String,
    val size: Int,
    val price: Int,
    val guarantees: List<Rarity>,
    val daily: Boolean = false,
) {
    DAILY("Squish With Taff", "3 cards. Free once a day.", 3, 0, emptyList(), daily = true),
    STANDARD("Play With Taff!", "5 cards. At least 1 Silver or better.", 5, 100, listOf(Rarity.SILVER)),
    DELUXE("4 Unique Colors!", "8 cards. 1 Purple+ and 2 Silver+ guaranteed.", 8, 300, listOf(Rarity.PURPLE, Rarity.SILVER, Rarity.SILVER)),
}

/** Packs opened since the last Purple-or-better / Orange card. */
data class Pity(val purple: Int = 0, val orange: Int = 0)

data class Pull(val card: Card, val foil: Boolean)

data class PackResult(val pulls: List<Pull>, val pity: Pity)

object PackEngine {
    const val FOIL_CHANCE = 0.08
    /** The 5th pack in a row without a Purple+ is guaranteed to contain one. */
    const val PURPLE_PITY = 5
    /** The 15th pack in a row without an Orange is guaranteed to contain one. */
    const val ORANGE_PITY = 15

    fun rollRarity(min: Rarity?, random: Random): Rarity {
        val pool = Rarity.entries.filter { min == null || it.ordinal >= min.ordinal }
        var r = random.nextInt(pool.sumOf { it.weight })
        for (x in pool) {
            r -= x.weight
            if (r < 0) return x
        }
        return pool.last()
    }

    fun open(type: PackType, pity: Pity = Pity(), random: Random = Random.Default): PackResult {
        val mins = arrayOfNulls<Rarity>(type.size)
        type.guarantees.forEachIndexed { i, g -> mins[type.size - 1 - i] = g }
        val rarities = MutableList(type.size) { rollRarity(mins[it], random) }

        // Pity: upgrade the weakest slot so a guaranteed hit never downgrades another card.
        fun weakest() = rarities.indices.minBy { rarities[it].ordinal }
        if (pity.orange + 1 >= ORANGE_PITY && rarities.none { it == Rarity.ORANGE }) rarities[weakest()] = Rarity.ORANGE
        if (pity.purple + 1 >= PURPLE_PITY && rarities.none { it.ordinal >= Rarity.PURPLE.ordinal }) {
            rarities[weakest()] = rollRarity(Rarity.PURPLE, random)
        }

        // Best card last, for the reveal.
        val sorted = rarities.sortedBy { it.ordinal }
        val pulls = sorted.map { r ->
            val pool = CardCatalog.byRarity.getValue(r)
            Pull(pool[random.nextInt(pool.size)], random.nextDouble() < FOIL_CHANCE)
        }
        val hitOrange = sorted.any { it == Rarity.ORANGE }
        val hitPurple = sorted.any { it.ordinal >= Rarity.PURPLE.ordinal }
        return PackResult(
            pulls,
            Pity(
                purple = if (hitPurple) 0 else pity.purple + 1,
                orange = if (hitOrange) 0 else pity.orange + 1,
            ),
        )
    }
}
