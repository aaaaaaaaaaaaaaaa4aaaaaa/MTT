package com.charlietaff.mytalkingtaff.platformer

import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min

enum class Tile { EMPTY, SOLID, SPIKE, BOUNCE, FLAG }

/** A patrolling baddie. x,y is its top-left corner in tile units. */
class Walker(var x: Float, var y: Float, var dir: Float) {
    var alive = true
}

class Pickup(val col: Int, val row: Int) {
    var taken = false
}

/** Colours are ARGB longs so this file has no Android dependency. */
data class Theme(
    val skyTop: Long, val skyBottom: Long, val groundTop: Long, val groundBody: Long,
    val accent: Long, val pickup: String, val enemy: String, val backdrop: String,
)

class LevelDef(
    val id: Int,
    val name: String,
    val blurb: String,
    val theme: Theme,
    val rows: List<String>,
) {
    val cols: Int get() = rows.maxOf { it.length }

    /** Par time (a decent but not perfect run). */
    val parSeconds: Float get() = cols / 6.2f
}

/**
 * Tile map parsed from [LevelDef.rows].
 *  '#' solid, '^' spike, 'B' bounce pad, 'F' goal flag, 'o' pickup, 'e' walker, 'S' start, 'C' checkpoint.
 */
class Level(val def: LevelDef) {
    val rows = def.rows.size
    val cols = def.cols
    val tiles = Array(rows) { Array(cols) { Tile.EMPTY } }
    val pickups = ArrayList<Pickup>()
    val walkerSpawns = ArrayList<Pair<Int, Int>>()
    val checkpoints = ArrayList<Pair<Int, Int>>()
    var startCol = 1
    var startRow = 1
    var flagCol = cols - 2

    init {
        for (r in 0 until rows) {
            val line = def.rows[r]
            for (c in 0 until cols) {
                when (line.getOrElse(c) { '.' }) {
                    '#' -> tiles[r][c] = Tile.SOLID
                    '^' -> tiles[r][c] = Tile.SPIKE
                    'B' -> tiles[r][c] = Tile.BOUNCE
                    'F' -> { tiles[r][c] = Tile.FLAG; flagCol = c }
                    'o' -> pickups.add(Pickup(c, r))
                    'e' -> walkerSpawns.add(c to r)
                    'S' -> { startCol = c; startRow = r }
                    'C' -> checkpoints.add(c to r)
                }
            }
        }
    }

    fun tile(c: Int, r: Int): Tile = when {
        c < 0 || c >= cols -> Tile.SOLID // invisible walls at both ends
        r < 0 -> Tile.EMPTY
        r >= rows -> Tile.EMPTY // the pit
        else -> tiles[r][c]
    }

    fun solid(c: Int, r: Int) = tile(c, r) == Tile.SOLID
}

class PlatInput(var left: Boolean = false, var right: Boolean = false, var jump: Boolean = false)

sealed class PlatEvent {
    data object Jump : PlatEvent()
    data object Land : PlatEvent()
    data object Coin : PlatEvent()
    data object Stomp : PlatEvent()
    data object Bounce : PlatEvent()
    data object Checkpoint : PlatEvent()
    data class Death(val cause: String) : PlatEvent()
    data object Finish : PlatEvent()
}

/**
 * Pure platformer physics for one level. Units are tiles and seconds. Call [step] every frame;
 * it runs fixed 1/120 s substeps so collisions never tunnel and results are deterministic.
 */
class PlatformerEngine(val level: Level) {
    var x = 0f; private set
    var y = 0f; private set
    var vx = 0f; private set
    var vy = 0f; private set
    var onGround = false; private set
    var facing = 1f; private set
    var time = 0f; private set
    var deaths = 0; private set
    var collected = 0; private set
    var finished = false; private set
    var finishTime = 0f; private set
    var invuln = 0f; private set
    val walkers = ArrayList<Walker>()
    private var respawnX = 0f
    private var respawnY = 0f
    private var coyote = 0f
    private var buffer = 0f
    private var prevJump = false
    private var cpIndex = -1
    /** True while rising from a jump the player can still cut short (springs and stomps are not cuttable). */
    private var jumpActive = false

    init {
        respawnX = level.startCol + (1f - W) / 2f
        respawnY = level.startRow + 1f - H
        x = respawnX; y = respawnY
        for ((c, r) in level.walkerSpawns) walkers.add(Walker(c + (1f - EW) / 2f, r + 1f - EH, -1f))
    }

    val totalPickups: Int get() = level.pickups.size

    fun step(dt: Float, input: PlatInput): List<PlatEvent> {
        val events = ArrayList<PlatEvent>(2)
        if (finished) return events
        var left = min(dt, 0.05f)
        while (left > 1e-6f && !finished) {
            val h = min(left, SUB)
            sub(h, input, events)
            left -= h
        }
        return events
    }

    private fun sub(h: Float, inp: PlatInput, ev: MutableList<PlatEvent>) {
        time += h
        invuln = max(0f, invuln - h)
        if (inp.jump && !prevJump) buffer = BUFFER
        prevJump = inp.jump
        buffer = max(0f, buffer - h)
        coyote = if (onGround) COYOTE else max(0f, coyote - h)

        val dir = (if (inp.right) 1f else 0f) - (if (inp.left) 1f else 0f)
        if (dir != 0f) facing = dir
        val accel = if (onGround) 70f else 48f
        vx = approach(vx, dir * RUN, accel * h)

        if (buffer > 0f && coyote > 0f) {
            vy = -JUMP_V; buffer = 0f; coyote = 0f; onGround = false; jumpActive = true
            ev.add(PlatEvent.Jump)
        }
        val g = GRAV * (if (jumpActive && vy < 0f && !inp.jump) 2.2f else 1f)
        vy = min(vy + g * h, MAX_FALL)

        x += vx * h
        resolveX()
        y += vy * h
        val wasGround = onGround
        resolveY()
        if (onGround) jumpActive = false
        if (onGround && !wasGround) ev.add(PlatEvent.Land)

        hazards(ev)
        if (!finished) updateWalkers(h, ev)
    }

    private fun resolveX() {
        if (vx == 0f) return
        val r0 = floor(y).toInt(); val r1 = floor(y + H - EPS).toInt()
        val c0 = floor(x).toInt(); val c1 = floor(x + W - EPS).toInt()
        for (r in r0..r1) for (c in c0..c1) {
            if (level.solid(c, r)) {
                if (vx > 0f) x = c - W - EPS else x = c + 1f + EPS
                vx = 0f
                return
            }
        }
    }

    private fun resolveY() {
        onGround = false
        val r0 = floor(y).toInt(); val r1 = floor(y + H - EPS).toInt()
        val c0 = floor(x).toInt(); val c1 = floor(x + W - EPS).toInt()
        for (r in r0..r1) for (c in c0..c1) {
            if (level.solid(c, r)) {
                if (vy >= 0f) { y = r - H - EPS; onGround = true } else y = r + 1f + EPS
                vy = 0f
                return
            }
        }
    }

    private fun overlaps(ax: Float, ay: Float, aw: Float, ah: Float, bx: Float, by: Float, bw: Float, bh: Float) =
        ax < bx + bw && ax + aw > bx && ay < by + bh && ay + ah > by

    private fun hazards(ev: MutableList<PlatEvent>) {
        val c0 = floor(x).toInt(); val c1 = floor(x + W).toInt()
        val r0 = floor(y).toInt(); val r1 = floor(y + H).toInt()
        for (r in r0..r1) for (c in c0..c1) {
            when (level.tile(c, r)) {
                Tile.SPIKE -> if (invuln <= 0f && overlaps(x, y, W, H, c + 0.15f, r + 0.5f, 0.7f, 0.5f)) { die("spikes", ev); return }
                Tile.BOUNCE -> if (vy >= 0f && overlaps(x, y, W, H, c.toFloat(), r + 0.6f, 1f, 0.4f)) {
                    vy = -BOUNCE_V; onGround = false; jumpActive = false; ev.add(PlatEvent.Bounce)
                }
                Tile.FLAG -> if (overlaps(x, y, W, H, c + 0.25f, r.toFloat(), 0.5f, 1f)) {
                    finished = true; finishTime = time; ev.add(PlatEvent.Finish); return
                }
                else -> {}
            }
        }
        for (p in level.pickups) {
            if (!p.taken && overlaps(x, y, W, H, p.col + 0.2f, p.row + 0.2f, 0.6f, 0.6f)) {
                p.taken = true; collected++; ev.add(PlatEvent.Coin)
            }
        }
        for (i in level.checkpoints.indices) {
            if (i > cpIndex) {
                val (c, r) = level.checkpoints[i]
                if (overlaps(x, y, W, H, c.toFloat(), r.toFloat(), 1f, 1f)) {
                    cpIndex = i
                    respawnX = c + (1f - W) / 2f
                    respawnY = r + 1f - H
                    ev.add(PlatEvent.Checkpoint)
                }
            }
        }
        if (y > level.rows + 1.5f) die("pit", ev)
    }

    private fun updateWalkers(h: Float, ev: MutableList<PlatEvent>) {
        for (w in walkers) {
            if (!w.alive) continue
            w.x += w.dir * WALK * h
            val frontX = if (w.dir > 0f) w.x + EW + 0.05f else w.x - 0.05f
            val bodyRow = floor(w.y + EH * 0.5f).toInt()
            val footRow = floor(w.y + EH + 0.1f).toInt()
            if (level.solid(floor(frontX).toInt(), bodyRow) || !level.solid(floor(frontX).toInt(), footRow)) w.dir = -w.dir
            if (overlaps(x, y, W, H, w.x, w.y, EW, EH)) {
                if (vy > 0f && (y + H) - w.y < 0.55f) {
                    w.alive = false; vy = -STOMP_V; onGround = false; jumpActive = false; ev.add(PlatEvent.Stomp)
                } else if (invuln <= 0f) {
                    die("baddie", ev); return
                }
            }
        }
    }

    private fun die(cause: String, ev: MutableList<PlatEvent>) {
        deaths++
        x = respawnX; y = respawnY; vx = 0f; vy = 0f
        invuln = 0.9f
        ev.add(PlatEvent.Death(cause))
    }

    private fun approach(v: Float, target: Float, by: Float) =
        if (v < target) min(v + by, target) else max(v - by, target)

    companion object {
        const val W = 0.7f
        const val H = 0.92f
        const val EW = 0.8f
        const val EH = 0.8f
        const val RUN = 7.5f
        const val GRAV = 40f
        const val JUMP_V = 14.5f
        const val BOUNCE_V = 21f
        const val STOMP_V = 11f
        const val MAX_FALL = 22f
        const val WALK = 2f
        const val COYOTE = 0.1f
        const val BUFFER = 0.12f
        const val SUB = 1f / 120f
        const val EPS = 0.001f

        /** m:ss.cc */
        fun formatTime(seconds: Float): String {
            val total = (seconds * 100f).toInt().coerceAtLeast(0)
            val cs = total % 100
            val s = (total / 100) % 60
            val m = total / 6000
            return "%d:%02d.%02d".format(m, s, cs)
        }
    }
}

/** Tiny autoplayer used by the tests to prove every level is completable. */
class PlatBot(private val e: PlatformerEngine) {
    private var lastJump = false

    fun input(): PlatInput {
        val lv = e.level
        val front = e.x + PlatformerEngine.W
        val feetRow = floor(e.y + PlatformerEngine.H - 0.05f).toInt()
        var jump = !e.onGround && e.vy < 0f // hold jump while rising for the full arc
        if (e.onGround) {
            // Edge ahead.
            val probeCol = floor(front + 0.3f).toInt()
            // A pit (nothing solid within three rows) needs a jump; a short drop does not.
            if ((1..3).none { lv.solid(probeCol, feetRow + it) }) jump = true
            // Wall or spike ahead.
            for (k in 0..1) {
                val c = floor(front + 0.9f + k * 0.0f).toInt()
                if (lv.solid(c, feetRow) || lv.tile(c, feetRow) == Tile.SPIKE) jump = true
            }
            // Baddie ahead.
            for (w in e.walkers) if (w.alive && w.x > e.x && w.x - front < 3.2f && abs(w.y - e.y) < 1.5f) jump = true
        }
        // Releasing between presses gives the engine a fresh jump edge.
        if (e.onGround && lastJump) jump = false
        lastJump = jump
        return PlatInput(left = false, right = true, jump = jump)
    }
}
