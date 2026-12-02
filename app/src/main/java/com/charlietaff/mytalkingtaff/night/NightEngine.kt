package com.charlietaff.mytalkingtaff.night

import kotlin.random.Random

enum class Room(val label: String, val cam: Int?) {
    DEN("CAM 01: The Command Den", 1),
    SERVER("CAM 02: Server Rack / Kali Rig", 2),
    SCREENING("CAM 03: Screening Room", 3),
    TUNNEL("CAM 04: Pitchside Tunnel", 4),
    HALL("The Hallway", null),
    DOOR("Your Door", null),
    ;

    companion object {
        fun forCam(cam: Int): Room = entries.first { it.cam == cam }
    }
}

enum class NightLength(val label: String, val hourSeconds: Int) {
    QUICK("Quick (2 min)", 20), STANDARD("Standard (4 min)", 40), LONG("Long (7.5 min)", 75),
}

data class NightConfig(val night: Int, val length: NightLength = NightLength.STANDARD) {
    /** Charlie's move chance out of 20 at the start of the night. */
    val ai: Int get() = intArrayOf(3, 6, 9, 13, 18)[(night - 1).coerceIn(0, 4)]
    val baseInterval: Float get() = floatArrayOf(5.2f, 4.8f, 4.4f, 3.8f, 3.2f)[(night - 1).coerceIn(0, 4)]
    /** Seconds he can stand in the hallway before the door gives way (shutter open). */
    val attackDelay: Float get() = floatArrayOf(3.4f, 3.0f, 2.6f, 2.1f, 1.6f)[(night - 1).coerceIn(0, 4)]
    /** Time compression: shorter hours make everything he does proportionally quicker. */
    val timeScale: Float get() = length.hourSeconds / 40f
    val nightSeconds: Float get() = length.hourSeconds * 6f
}

sealed class NightEvent {
    data class Moved(val from: Room, val to: Room, val audible: Boolean) : NightEvent()
    data object Knock : NightEvent()
    data class FlashScare(val worked: Boolean) : NightEvent()
    data object PowerOut : NightEvent()
    data class Hour(val hour: Int) : NightEvent()
    data class JumpScare(val cause: String) : NightEvent()
    data object Lure : NightEvent()
    data object Won : NightEvent()
}

enum class NightState { PLAYING, WON, DEAD }

/**
 * Pure survival-shift rules. Charlie wanders a small graph of rooms towards your door while you
 * watch cameras and manage Root Juice (power). Everything is deterministic for a given seed.
 */
class NightEngine(val cfg: NightConfig, seed: Long = 1L) {
    private val rnd = Random(seed)
    var t = 0f; private set
    var hour = 0; private set
    var power = 100f; private set
    var charlie = Room.DEN; private set
    var shutterClosed = false; private set
    var flashOn = false; private set
    var monitorOpen = false; private set
    var camera = 1; private set
    var state = NightState.PLAYING; private set
    var deathCause: String? = null; private set
    var blackout = false; private set
    var pingCooldown = 0f; private set
    var lureRoom: Room? = null; private set
    private var lureLeft = 0f
    private var moveTimer = 0f
    private var hallTime = 0f
    private var flashTime = 0f
    private var flashResolved = false
    private var knocked = false
    private var blackoutLeft = 0f

    val aiNow: Int get() = cfg.ai + (if (hour >= 2) 1 else 0) + (if (hour >= 4) 1 else 0)
    val clockLabel: String get() = if (hour == 0) "12 AM" else "$hour AM"
    val progress: Float get() = (t / cfg.nightSeconds).coerceIn(0f, 1f)
    private val drainScale: Float get() = 1f / cfg.timeScale

    /** Power per second at the current settings. */
    val drainRate: Float
        get() = (BASE_DRAIN + (if (shutterClosed) SHUTTER_DRAIN else 0f) + (if (flashOn) FLASH_DRAIN else 0f) + (if (monitorOpen) MONITOR_DRAIN else 0f)) * drainScale

    fun toggleShutter(): Boolean {
        if (state != NightState.PLAYING || blackout) return false
        shutterClosed = !shutterClosed
        return true
    }

    fun setShutter(closed: Boolean) { if (shutterClosed != closed) toggleShutter() }

    fun setFlash(on: Boolean) { flashOn = on && !blackout && state == NightState.PLAYING }

    fun setMonitor(open: Boolean) { monitorOpen = open && !blackout && state == NightState.PLAYING; if (!monitorOpen) { /* camera choice is kept */ } }

    fun selectCamera(cam: Int) { camera = cam.coerceIn(1, 4) }

    /** Is Charlie on the camera that's currently showing? */
    fun onCamera(cam: Int): Boolean = !blackout && monitorOpen && charlie.cam == cam

    /** Visible in the hallway only while the light is on. */
    val visibleInHall: Boolean get() = flashOn && charlie == Room.HALL

    /** Send a banter ping to a camera: lures Charlie there for a while. Costs power, has a cooldown. */
    fun ping(cam: Int): Boolean {
        if (state != NightState.PLAYING || blackout || pingCooldown > 0f || power < PING_COST) return false
        power -= PING_COST
        pingCooldown = PING_COOLDOWN
        lureRoom = Room.forCam(cam)
        lureLeft = LURE_SECONDS
        return true
    }

    fun step(dt: Float): List<NightEvent> {
        val out = ArrayList<NightEvent>(2)
        if (state != NightState.PLAYING) return out
        t += dt
        pingCooldown = (pingCooldown - dt).coerceAtLeast(0f)
        if (lureLeft > 0f) { lureLeft -= dt; if (lureLeft <= 0f) lureRoom = null }

        val newHour = (t / cfg.length.hourSeconds).toInt()
        if (newHour > hour) {
            hour = newHour
            if (hour >= 6) { state = NightState.WON; out.add(NightEvent.Won); return out }
            out.add(NightEvent.Hour(hour))
        }

        if (!blackout) {
            power -= drainRate * dt
            if (power <= 0f) {
                power = 0f; blackout = true
                shutterClosed = false; flashOn = false; monitorOpen = false
                blackoutLeft = (BLACKOUT_MIN + rnd.nextFloat() * (BLACKOUT_MAX - BLACKOUT_MIN)) * cfg.timeScale
                out.add(NightEvent.PowerOut)
            }
        } else {
            blackoutLeft -= dt
            if (blackoutLeft <= 0f) return die("blackout", out)
            return out
        }

        if (charlie == Room.HALL) {
            hallTime += dt
            if (flashOn) flashTime += dt else flashTime = (flashTime - dt).coerceAtLeast(0f)
            if (!flashResolved && flashTime >= FLASH_REPEL) {
                flashResolved = true
                val worked = rnd.nextFloat() < FLASH_SUCCESS
                out.add(NightEvent.FlashScare(worked))
                if (worked) { retreat(out); return out }
            }
            if (shutterClosed) {
                if (!knocked) { knocked = true; out.add(NightEvent.Knock) }
                if (hallTime >= PATIENCE * cfg.timeScale) { retreat(out); return out }
            } else if (hallTime >= cfg.attackDelay) {
                return die("door", out)
            }
            return out
        }

        moveTimer += dt
        val interval = cfg.baseInterval * cfg.timeScale
        if (moveTimer >= interval) {
            moveTimer -= interval
            attemptMove(out)
        }
        return out
    }

    private fun attemptMove(out: MutableList<NightEvent>) {
        val lure = lureRoom
        val roll = rnd.nextInt(20) + 1
        if (lure == null && roll > aiNow) return
        val options = NEIGHBOURS.getValue(charlie)
        val to: Room = if (lure != null) {
            if (charlie == lure) return // stalls on the lure
            options.minBy { dist(it, lure) }
        } else {
            val here = DOOR_DIST.getValue(charlie)
            val weights = options.map { n ->
                val d = DOOR_DIST.getValue(n)
                if (d < here) 0.6 else if (d == here) 0.25 else 0.15
            }
            var r = rnd.nextDouble() * weights.sum()
            var pick = options.last()
            for (i in options.indices) { r -= weights[i]; if (r <= 0) { pick = options[i]; break } }
            pick
        }
        val from = charlie
        charlie = to
        out.add(NightEvent.Moved(from, to, audible = to == Room.HALL || to == Room.TUNNEL))
        if (to == Room.HALL) { hallTime = 0f; flashTime = 0f; flashResolved = false; knocked = false }
    }

    private fun retreat(out: MutableList<NightEvent>) {
        val from = charlie
        charlie = Room.TUNNEL
        hallTime = 0f; flashTime = 0f; moveTimer = 0f
        out.add(NightEvent.Moved(from, Room.TUNNEL, audible = true))
    }

    private fun die(cause: String, out: MutableList<NightEvent>): List<NightEvent> {
        state = NightState.DEAD
        deathCause = cause
        charlie = Room.DOOR
        out.add(NightEvent.JumpScare(cause))
        return out
    }

    /** Fox Coins for the shift. */
    fun coins(): Int = when (state) {
        NightState.WON -> 60 + cfg.night * 20 + (power / 5f).toInt()
        else -> hour * 6
    }

    companion object {
        const val BASE_DRAIN = 0.10f
        const val SHUTTER_DRAIN = 0.36f
        const val FLASH_DRAIN = 0.55f
        const val MONITOR_DRAIN = 0.15f
        const val PING_COST = 2f
        const val PING_COOLDOWN = 7f
        const val LURE_SECONDS = 8f
        const val FLASH_REPEL = 1.0f
        const val FLASH_SUCCESS = 0.65f
        const val PATIENCE = 6f
        const val BLACKOUT_MIN = 6f
        const val BLACKOUT_MAX = 12f

        val NEIGHBOURS: Map<Room, List<Room>> = mapOf(
            Room.DEN to listOf(Room.SERVER, Room.SCREENING),
            Room.SERVER to listOf(Room.DEN, Room.SCREENING, Room.TUNNEL),
            Room.SCREENING to listOf(Room.DEN, Room.SERVER, Room.TUNNEL),
            Room.TUNNEL to listOf(Room.SERVER, Room.SCREENING, Room.HALL),
        )

        /** Steps from each room to the hallway. */
        val DOOR_DIST: Map<Room, Int> = mapOf(Room.HALL to 0, Room.TUNNEL to 1, Room.SERVER to 2, Room.SCREENING to 2, Room.DEN to 3)

        fun dist(a: Room, b: Room): Int {
            if (a == b) return 0
            val seen = HashSet<Room>(); var frontier = listOf(a); var d = 0
            seen.add(a)
            while (frontier.isNotEmpty()) {
                d++
                val next = ArrayList<Room>()
                for (r in frontier) for (n in NEIGHBOURS[r].orEmpty()) if (seen.add(n)) { if (n == b) return d; next.add(n) }
                frontier = next
            }
            return 99
        }
    }
}
