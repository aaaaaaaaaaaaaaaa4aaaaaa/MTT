package com.charlietaff.mytalkingtaff.dash

import kotlin.random.Random

/** Searches the deterministic engine for an input sequence that beats a level. */
object DashSolver {
    data class Result(val won: Boolean, val bestX: Float, val frames: Int, val peak: Int)

    private data class Key(val y: Int, val vy: Int, val g: Boolean, val orbs: Long, val held: Boolean)

    /** [step] frames of constant input between decisions: 4 frames ≈ 67 ms timing precision. */
    fun solve(level: DashLevel, step: Int = 4, cap: Int = 600): Result {
        var frontier = listOf(DashEngine(level))
        var frames = 0
        var best = 0f
        var peak = 0
        val rnd = Random(1)
        while (frontier.isNotEmpty() && frames < 60 * 120) {
            val next = HashMap<Key, DashEngine>()
            for (e in frontier) {
                for (held in booleanArrayOf(false, true)) {
                    val c = e.copy()
                    val startAttempt = c.attempt
                    var dead = false
                    for (k in 0 until step) {
                        c.frame(held)
                        if (c.attempt != startAttempt) { dead = true; break }
                        if (c.won) break
                    }
                    if (dead) continue
                    if (c.x > best) best = c.x
                    if (c.won) return Result(true, c.x, frames + step, peak)
                    val key = Key((c.y * 20).toInt(), (c.vy * 4).toInt(), c.grounded, c.orbMask, held)
                    next.putIfAbsent(key, c)
                }
            }
            frames += step
            frontier = if (next.size > cap) next.values.shuffled(rnd).take(cap) else next.values.toList()
            if (frontier.size > peak) peak = frontier.size
        }
        return Result(false, best, frames, peak)
    }
}
