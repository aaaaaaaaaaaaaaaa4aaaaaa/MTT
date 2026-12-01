package com.charlietaff.mytalkingtaff.race

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

enum class ObstacleType(val bad: Boolean) { CONE(true), OIL(true), PUDDLE(true), BOOST(false), COIN(false) }

/** Something on the track. [x] is lateral position, -1 (left kerb) .. 1 (right kerb). */
data class Obstacle(val id: Int, val distance: Float, val x: Float, val type: ObstacleType)

enum class Driver { PLAYER, STEVE }

class Racer(val who: Driver, startX: Float) {
    var distance = 0f
    var x = startX
    var speed = 0f
    var boostT = 0f
    var spinT = 0f
    var stunT = 0f
    var spinAngle = 0f
    var hits = 0
    var coins = 0
    var finishTime: Float? = null
    internal val touched = HashSet<Int>()
    val finished: Boolean get() = finishTime != null
}

sealed class RaceEvent {
    data class Hit(val who: Driver, val type: ObstacleType) : RaceEvent()
    data class Boost(val who: Driver) : RaceEvent()
    data class Coin(val total: Int) : RaceEvent()
    data class LeadChange(val leader: Driver) : RaceEvent()
    data class Finished(val who: Driver, val time: Float) : RaceEvent()
}

/**
 * Top-down kart race: you vs Big Steve. Pure Kotlin (no Android) so it can be unit-tested.
 * Distances are metres, time is seconds. Call [step] every frame with the player's target lane.
 */
class RaceEngine(val trackLength: Float = 3000f, seed: Int = Random.nextInt()) {
    private val random = Random(seed)
    val obstacles: List<Obstacle>
    val player = Racer(Driver.PLAYER, -0.33f)
    val steve = Racer(Driver.STEVE, 0.33f)
    var time = 0f; private set
    var leader = Driver.PLAYER; private set
    /** Steve's current lane choice, smoothed. */
    private var steveTarget = 0.33f
    private var steveRethink = 0f
    private var steveCommitted = HashSet<Int>()

    init {
        val list = ArrayList<Obstacle>()
        var d = 160f
        var id = 0
        val lanes = floatArrayOf(-0.62f, 0f, 0.62f)
        while (d < trackLength - 120f) {
            val roll = random.nextFloat()
            val type = when {
                roll < 0.33f -> ObstacleType.CONE
                roll < 0.47f -> ObstacleType.OIL
                roll < 0.60f -> ObstacleType.PUDDLE
                roll < 0.75f -> ObstacleType.BOOST
                else -> ObstacleType.COIN
            }
            val x = lanes[random.nextInt(3)] + (random.nextFloat() - 0.5f) * 0.2f
            list.add(Obstacle(id++, d, x, type))
            // Occasionally a second hazard beside it, so you have to pick a gap.
            if (type.bad && random.nextFloat() < 0.35f) {
                val other = lanes.filter { abs(it - x) > 0.4f }.random(random)
                list.add(Obstacle(id++, d + random.nextFloat() * 6f, other, if (random.nextBoolean()) ObstacleType.CONE else ObstacleType.PUDDLE))
            }
            d += 38f + random.nextFloat() * 50f
        }
        obstacles = list
    }

    /** Pickups/hazards the player has already touched (collected coins disappear). */
    val playerTouched: Set<Int> get() = player.touched

    val over: Boolean get() = player.finished
    val playerWon: Boolean get() = player.finished && (steve.finishTime?.let { player.finishTime!! <= it } ?: true)

    fun topSpeed(r: Racer): Float {
        var top = if (r.who == Driver.PLAYER) PLAYER_TOP else STEVE_TOP
        if (r.who == Driver.STEVE) {
            // Light rubber-banding keeps races close without feeling scripted.
            val gap = steve.distance - player.distance
            top *= when {
                gap > 90f -> 0.92f
                gap > 40f -> 0.97f
                gap < -90f -> 1.04f
                gap < -40f -> 1.015f
                else -> 1f
            }
        }
        if (r.boostT > 0f) top *= BOOST_MULT
        return top
    }

    /**
     * Advance the race by [dt] seconds. [playerTargetX] is where the player is steering to
     * (-1..1), or null to hold the current line. Returns what happened this step.
     */
    fun step(dt: Float, playerTargetX: Float?): List<RaceEvent> {
        if (over) return emptyList()
        val events = ArrayList<RaceEvent>()
        time += dt
        thinkSteve(dt)
        move(player, playerTargetX, dt, events)
        move(steve, steveTarget, dt, events)
        val newLeader = if (player.distance >= steve.distance) Driver.PLAYER else Driver.STEVE
        if (newLeader != leader && abs(player.distance - steve.distance) > 1f) {
            leader = newLeader
            events.add(RaceEvent.LeadChange(newLeader))
        }
        return events
    }

    private fun move(r: Racer, targetX: Float?, dt: Float, events: MutableList<RaceEvent>) {
        if (r.finished) {
            // Coast past the line.
            r.speed = max(0f, r.speed - 20f * dt)
            r.distance += r.speed * dt
            return
        }
        r.boostT = max(0f, r.boostT - dt)
        r.stunT = max(0f, r.stunT - dt)
        if (r.spinT > 0f) {
            r.spinT = max(0f, r.spinT - dt)
            r.spinAngle += 900f * dt
            r.speed = max(MIN_SPEED, r.speed - 25f * dt)
        } else {
            r.spinAngle = 0f
            val top = topSpeed(r)
            val accel = if (r.stunT > 0f) ACCEL * 0.3f else ACCEL
            r.speed = if (r.speed < top) min(top, r.speed + accel * dt) else max(top, r.speed - 30f * dt)
            if (targetX != null) {
                val t = targetX.coerceIn(-0.95f, 0.95f)
                val step = STEER * dt
                r.x += (t - r.x).coerceIn(-step, step)
            }
        }
        val before = r.distance
        r.distance += r.speed * dt
        // Collisions with anything we swept past this step.
        for (o in obstacles) {
            if (o.distance < before - 2f || o.distance > r.distance + 2f) continue
            if (o.id in r.touched || abs(o.x - r.x) > HIT_WIDTH) continue
            if (o.type == ObstacleType.COIN && r.who == Driver.STEVE) continue
            r.touched += o.id
            when (o.type) {
                ObstacleType.CONE -> { r.speed *= 0.55f; r.stunT = 0.5f; r.hits++ }
                ObstacleType.OIL -> { r.speed *= 0.65f; r.spinT = 0.9f; r.hits++ }
                ObstacleType.PUDDLE -> { r.speed *= 0.8f; r.hits++ }
                ObstacleType.BOOST -> { r.boostT = 2.2f; events.add(RaceEvent.Boost(r.who)) }
                ObstacleType.COIN -> { r.coins++; events.add(RaceEvent.Coin(r.coins)) }
            }
            if (o.type.bad) events.add(RaceEvent.Hit(r.who, o.type))
        }
        if (r.distance >= trackLength) {
            // Interpolate the exact crossing time within this step.
            val over = (r.distance - trackLength) / max(1f, r.speed)
            r.finishTime = time - over
            events.add(RaceEvent.Finished(r.who, r.finishTime!!))
        }
    }

    /** Steve looks ~40 m ahead and picks the lane with the best cost; he sometimes misjudges. */
    private fun thinkSteve(dt: Float) {
        steveRethink -= dt
        if (steveRethink > 0f) return
        steveRethink = 0.25f
        val lanes = floatArrayOf(-0.62f, 0f, 0.62f)
        val ahead = obstacles.filter { it.distance > steve.distance + 4f && it.distance < steve.distance + STEVE_LOOKAHEAD }
        var best = steveTarget
        var bestCost = Float.MAX_VALUE
        for (lane in lanes) {
            var cost = abs(lane - steve.x) * 0.5f
            for (o in ahead) {
                if (abs(o.x - lane) > HIT_WIDTH + 0.08f) continue
                val near = 1f - (o.distance - steve.distance) / STEVE_LOOKAHEAD
                cost += when (o.type) {
                    ObstacleType.CONE -> 3f
                    ObstacleType.OIL -> 4f
                    ObstacleType.PUDDLE -> 1.5f
                    ObstacleType.BOOST -> -0.8f
                    ObstacleType.COIN -> 0f
                } * (0.5f + near)
            }
            if (cost < bestCost) { bestCost = cost; best = lane }
        }
        // Human error: now and then he commits to a lane without seeing the next hazard.
        val firstBad = ahead.firstOrNull { it.type.bad }
        if (firstBad != null && firstBad.id !in steveCommitted) {
            steveCommitted += firstBad.id
            if (random.nextFloat() < STEVE_MISTAKE) return
        }
        steveTarget = best
    }

    companion object {
        const val PLAYER_TOP = 62f
        const val STEVE_TOP = 59.5f
        const val ACCEL = 20f
        const val MIN_SPEED = 8f
        const val BOOST_MULT = 1.35f
        const val STEER = 2.6f
        const val HIT_WIDTH = 0.26f
        const val STEVE_MISTAKE = 0.25f
        const val STEVE_LOOKAHEAD = 40f

        fun formatTime(seconds: Float): String {
            val cs = (seconds * 100).toInt()
            return "%d:%02d.%02d".format(cs / 6000, (cs / 100) % 60, cs % 100)
        }
    }
}
