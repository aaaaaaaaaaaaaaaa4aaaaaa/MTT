package com.charlietaff.mytalkingtaff.dash

import kotlin.math.PI
import kotlin.math.min
import kotlin.math.sin

enum class DashMode { CUBE, SHIP }

/** All world coordinates are tiles; y = 0 is the floor and +y is up. */
data class Block(val x: Float, val y: Float, val w: Float, val h: Float)
data class Spike(val x: Float, val y: Float)
data class Orb(val x: Float, val y: Float)
data class Coin(val x: Float, val y: Float)
data class SpeedPortal(val x: Float, val mult: Float)
data class ModePortal(val x: Float, val mode: DashMode)
data class Gap(val x0: Float, val x1: Float)

/** A thin platform bobbing up and down over a pit. */
data class Mover(val x: Float, val y0: Float, val w: Float, val amp: Float, val period: Float, val phase: Float) {
    fun top(t: Float): Float = y0 + amp * sin(2f * PI.toFloat() * t / period + phase)
}

/** Colours are ARGB longs so this file has no Android dependency. */
data class DashTheme(
    val skyTop: Long, val skyBottom: Long, val floor: Long, val floorLine: Long,
    val block: Long, val accent: Long, val spike: Long, val kind: String,
)

class DashLevel(
    val id: Int,
    val name: String,
    val blurb: String,
    val theme: DashTheme,
    val bpm: Int,
    val baseSpeed: Float,
    val length: Float,
    val gaps: List<Gap>,
    val blocks: List<Block>,
    val spikes: List<Spike>,
    val orbs: List<Orb>,
    val coins: List<Coin>,
    val speedPortals: List<SpeedPortal>,
    val modePortals: List<ModePortal>,
    val movers: List<Mover>,
    /** Ranges with a solid ceiling (ship corridors). */
    val ceilings: List<Gap>,
) {
    /** Seconds the level takes at its base speed, ignoring portals. */
    val seconds: Float get() = length / baseSpeed
}

sealed class DashEvent {
    data object Jump : DashEvent()
    data object Orb : DashEvent()
    data object Coin : DashEvent()
    data class Portal(val mult: Float?, val mode: DashMode?) : DashEvent()
    data class Death(val cause: String, val percent: Int, val attempt: Int) : DashEvent()
    data object Win : DashEvent()
}

/**
 * Pure Geometry-Dash-style engine. The level scrolls at a constant speed; the player either
 * hops (cube: hold to jump, orbs boost a mid-air tap) or holds to fly (ship). Any hit sends
 * you straight back to the start of the level in the same step, with the attempt counter up.
 *
 * Physics runs in fixed 1/120 s sub-steps and is fully deterministic, so a test solver can
 * search it and prove every level is beatable.
 */
class DashEngine(val level: DashLevel) {
    var x = 0f; private set
    var y = 0f; private set
    var vy = 0f; private set
    var t = 0f; private set
    var grounded = true; private set
    var mode = DashMode.CUBE; private set
    var speedMult = 1f; private set
    var attempt = 1; private set
    var won = false; private set
    var bestX = 0f; private set
    var coinsThisRun = 0; private set
    var coinsCollected = 0; private set
    /** Orbs used this attempt, as a bitmask over [DashLevel.orbs] (up to 62). */
    var orbMask = 0L; private set
    private val coinTaken = BooleanArray(level.coins.size)
    private val coinsPending = ArrayList<Int>()
    private var prevHeld = false
    private var nextSpeed = 0
    private var nextMode = 0
    private var rotation = 0f

    /** Player's visual rotation in degrees (the cube spins in the air). */
    val spin: Float get() = rotation
    val speed: Float get() = level.baseSpeed * speedMult
    val percent: Float get() = (x / level.length * 100f).coerceIn(0f, 100f)
    val inShipZone: Boolean get() = mode == DashMode.SHIP

    fun ceilingHere(): Boolean = level.ceilings.any { x + PW > it.x0 && x < it.x1 }

    /** Advance one 60 Hz frame (two physics sub-steps). Used by the solver and tests. */
    fun frame(held: Boolean): List<DashEvent> {
        val ev = ArrayList<DashEvent>(1)
        sub(held, ev)
        if (!won) sub(held, ev)
        return ev
    }

    /** Advance by [dt] real seconds. */
    fun advance(dt: Float, held: Boolean): List<DashEvent> {
        val ev = ArrayList<DashEvent>(1)
        var left = min(dt, 0.05f)
        while (left > 1e-6f && !won) {
            val h = min(left, H)
            sub(held, ev, h)
            left -= h
        }
        return ev
    }

    /** Collect the coins picked up in a finished attempt (kept only when the attempt reaches a win). */
    fun takeCoinsOnWin(): Int = coinsCollected

    private fun sub(held: Boolean, ev: MutableList<DashEvent>, h: Float = H) {
        val pressed = held && !prevHeld
        prevHeld = held
        t += h
        x += speed * h

        // Portals fire once as the player crosses them.
        val sp = level.speedPortals
        while (nextSpeed < sp.size && x >= sp[nextSpeed].x) { speedMult = sp[nextSpeed].mult; ev.add(DashEvent.Portal(speedMult, null)); nextSpeed++ }
        val mp = level.modePortals
        while (nextMode < mp.size && x >= mp[nextMode].x) {
            mode = mp[nextMode].mode
            if (mode == DashMode.SHIP) grounded = false
            ev.add(DashEvent.Portal(null, mode)); nextMode++
        }

        if (mode == DashMode.CUBE) {
            if (grounded && held) { vy = JUMP_V; grounded = false; ev.add(DashEvent.Jump) }
            else if (!grounded && pressed) tryOrb(ev)
            if (!grounded) vy -= GRAV * h
        } else {
            val acc = if (held) SHIP_UP else -SHIP_DOWN
            vy = (vy + acc * h).coerceIn(-SHIP_MAX_V, SHIP_MAX_V)
            grounded = false
        }
        val prevY = y
        y += vy * h
        if (!grounded) rotation += (if (mode == DashMode.CUBE) 330f else 0f) * h else rotation = (rotation / 90f).let { Math.round(it) * 90f }

        // Floor.
        var support = false
        if (floorUnder() && y <= 0f && prevY >= -0.25f) { y = 0f; if (vy < 0f) vy = 0f; support = true }
        // Ceiling (ship corridors only).
        if (ceilingHere() && y + PH > CEIL) { y = CEIL - PH; if (vy > 0f) vy = 0f }
        // Solid blocks and moving platforms: land on top or die.
        for (b in level.blocks) {
            if (overlap(x, y, PW, PH, b.x, b.y, b.w, b.h)) {
                if (vy <= 0f && prevY >= b.y + b.h - LAND_SLACK) { y = b.y + b.h; vy = 0f; support = true }
                else return die("block", ev)
            }
        }
        for (m in level.movers) {
            val top = m.top(t)
            if (overlap(x, y, PW, PH, m.x, top - MOVER_H, m.w, MOVER_H)) {
                if (vy <= 0f && prevY >= top - LAND_SLACK) { y = top; vy = 0f; support = true }
                else return die("platform", ev)
            }
        }
        grounded = support && mode == DashMode.CUBE

        for (s in level.spikes) {
            if (s.x > x + 2f) break
            if (overlap(x, y, PW, PH, s.x + 0.3f, s.y, 0.4f, 0.45f)) return die("spikes", ev)
        }
        if (y < -4f) return die("pit", ev)

        for (i in level.coins.indices) {
            if (!coinTaken[i]) {
                val c = level.coins[i]
                if (overlap(x, y, PW, PH, c.x, c.y, 1f, 1f)) { coinTaken[i] = true; coinsPending.add(i); ev.add(DashEvent.Coin) }
            }
        }
        if (x > bestX) bestX = x
        if (x >= level.length) { won = true; coinsCollected = coinsPending.size; ev.add(DashEvent.Win) }
    }

    private fun tryOrb(ev: MutableList<DashEvent>) {
        for (i in level.orbs.indices) {
            val o = level.orbs[i]
            if (orbMask and (1L shl i) != 0L) continue
            val dx = (x + PW / 2f) - (o.x + 0.5f)
            val dy = (y + PH / 2f) - (o.y + 0.5f)
            if (dx * dx + dy * dy <= ORB_R * ORB_R) {
                orbMask = orbMask or (1L shl i)
                vy = ORB_V
                grounded = false
                ev.add(DashEvent.Orb)
                return
            }
        }
    }

    private fun floorUnder(): Boolean = level.gaps.none { x >= it.x0 && x + PW <= it.x1 }

    private fun die(cause: String, ev: MutableList<DashEvent>) {
        val pct = percent.toInt()
        val a = attempt
        restart()
        attempt = a + 1
        ev.add(DashEvent.Death(cause, pct, a))
    }

    /** Back to the start with nothing carried over except the attempt number and best distance. */
    fun restart() {
        x = 0f; y = 0f; vy = 0f; t = 0f; grounded = true; mode = DashMode.CUBE; speedMult = 1f
        orbMask = 0L; prevHeld = false; nextSpeed = 0; nextMode = 0; rotation = 0f
        coinsPending.clear(); coinTaken.fill(false)
    }

    /** Independent copy of the current state, for the solver. */
    fun copy(): DashEngine {
        val e = DashEngine(level)
        e.x = x; e.y = y; e.vy = vy; e.t = t; e.grounded = grounded; e.mode = mode; e.speedMult = speedMult
        e.attempt = attempt; e.won = won; e.bestX = bestX; e.orbMask = orbMask; e.prevHeld = prevHeld
        e.nextSpeed = nextSpeed; e.nextMode = nextMode; e.rotation = rotation
        for (i in coinTaken.indices) e.coinTaken[i] = coinTaken[i]
        e.coinsPending.addAll(coinsPending)
        return e
    }

    fun coinTaken(i: Int) = coinTaken[i]

    /** True once coin [i] has been picked up in this attempt (so the screen stops drawing it). */
    fun coinsPending(i: Int) = coinTaken[i]

    private fun overlap(ax: Float, ay: Float, aw: Float, ah: Float, bx: Float, by: Float, bw: Float, bh: Float) =
        ax < bx + bw && ax + aw > bx && ay < by + bh && ay + ah > by

    companion object {
        const val H = 1f / 120f
        const val PW = 0.8f
        const val PH = 0.8f
        const val GRAV = 70f
        const val JUMP_V = 16.5f
        const val ORB_V = 16f
        const val ORB_R = 0.95f
        const val SHIP_UP = 46f
        const val SHIP_DOWN = 38f
        const val SHIP_MAX_V = 8.5f
        const val CEIL = 7.5f
        const val LAND_SLACK = 0.3f
        const val MOVER_H = 0.35f

    }
}
