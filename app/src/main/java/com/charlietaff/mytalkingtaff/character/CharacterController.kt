package com.charlietaff.mytalkingtaff.character

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlin.math.abs
import kotlin.math.roundToInt

enum class TouchZone { HEAD, TORSO, BOOTS }

/**
 * Visual state machine for Charlie. Pure UI state (Compose snapshot state), owned by the
 * ViewModel so every screen shares the same Charlie. All times are wall-clock millis.
 *
 * On top of the pose state it now carries the "juice": springs for squash-and-stretch and
 * lean, a camera zoom for punch-ins, hit-stop, props, emotes and particle bursts.
 */
class CharacterController {
    var state by mutableStateOf(CharacterState.IDLE)
        private set
    private var stateUntil = 0L

    var subtitle by mutableStateOf<String?>(null)
        private set
    private var subtitleUntil = 0L

    /** Bumped whenever a new reaction starts, so the renderer can fire one-shot effects. */
    var reactionId by mutableLongStateOf(0L)
        private set
    var glitchUntil by mutableLongStateOf(0L)
        private set
    var overclockUntil by mutableLongStateOf(0L)
        private set
    var yeetStart by mutableLongStateOf(0L)
        private set
    var shakeUntil by mutableLongStateOf(0L)
        private set

    /** Turntable angle in degrees; 0 = front render. */
    var spinAngle by mutableFloatStateOf(0f)
    var spinVelocity by mutableFloatStateOf(0f)

    /** Head tilt "flinch" for pokes, decays in the renderer. */
    var flinch by mutableFloatStateOf(0f)

    // ---- juice (plain fields: the renderer reads them every frame anyway) ----
    /** scaleY multiplier; scaleX is derived to roughly preserve volume. */
    val squash = Spring(1f, stiffness = 320f, damping = 13f)
    /** Lean in degrees. */
    val lean = Spring(0f, stiffness = 140f, damping = 9f)
    /** Camera zoom towards the head (1 = framed normally). */
    val zoom = Spring(1f, stiffness = 90f, damping = 15f)
    private var zoomHoldUntil = 0L
    var hitStopUntil = 0L
        private set

    var prop by mutableStateOf<Prop?>(null)
        private set
    var propStart = 0L
        private set
    private var propUntil = 0L

    var emote by mutableStateOf(Emote.NONE)
        private set
    var emoteStart = 0L
        private set
    private var emoteUntil = 0L

    /** Bursts waiting for the renderer to spawn; drained by [takeBursts]. */
    private val pendingBursts = ArrayList<Burst>()

    fun react(next: CharacterState, line: String?, durationMs: Long = 2600, now: Long = System.currentTimeMillis()) {
        state = next
        stateUntil = now + durationMs
        reactionId++
        if (next == CharacterState.HACKER_SMUG) glitch(650, now)
        applyDefaultJuice(next, now)
        if (line != null) {
            subtitle = line
            // Roughly reading speed, with a floor so short lines are still readable.
            subtitleUntil = now + maxOf(2200L, line.length * 70L)
        }
    }

    /** Each pose gets a signature physical reaction, so every call site feels alive for free. */
    private fun applyDefaultJuice(s: CharacterState, now: Long) {
        when (s) {
            CharacterState.CELEBRATING -> { stretch(0.9f); burst(Burst.SPARKS); emote(Emote.SPARKLE, 1400, now) }
            CharacterState.ANNOYED -> { impact(0.7f, if (now % 2 == 0L) 1f else -1f); emote(Emote.ANGER, 1500, now) }
            CharacterState.HYPED -> stretch(0.6f)
            CharacterState.HACKER_SMUG -> { lean.kick(-40f); burst(Burst.CODE) }
            CharacterState.THINKING -> { lean.kick(-30f); emote(Emote.QUESTION, 1600, now) }
            CharacterState.TALKING -> squash.kick(0.6f)
            CharacterState.IDLE -> Unit
        }
    }

    fun say(line: String, now: Long = System.currentTimeMillis()) {
        subtitle = line
        subtitleUntil = now + maxOf(2200L, line.length * 70L)
    }

    fun glitch(durationMs: Long = 600, now: Long = System.currentTimeMillis()) {
        glitchUntil = now + durationMs
    }

    fun shake(durationMs: Long = 700, now: Long = System.currentTimeMillis()) {
        shakeUntil = now + durationMs
    }

    fun overclock(durationMs: Long = 6000, now: Long = System.currentTimeMillis()) {
        overclockUntil = now + durationMs
        glitch(900, now)
        showProp(Prop.VISOR, durationMs, now)
        punchIn(1.25f, 900, now)
    }

    fun yeet(now: Long = System.currentTimeMillis()) {
        yeetStart = now
        stretch(1.2f)
    }

    fun poke(zone: TouchZone) {
        flinch = when (zone) {
            TouchZone.HEAD -> 1f
            TouchZone.TORSO -> 0.6f
            TouchZone.BOOTS -> -0.5f
        }
        when (zone) {
            TouchZone.HEAD -> impact(0.8f, 1f)
            TouchZone.TORSO -> impact(0.5f, -0.5f)
            TouchZone.BOOTS -> stretch(0.8f)
        }
    }

    /** Squash down and lean away from a hit. [direction] -1 = pushed left, 1 = right. */
    fun impact(strength: Float, direction: Float = 0f) {
        squash.kick(-6f * strength)
        lean.kick(direction * 120f * strength)
    }

    /** Pop upwards (stretch), e.g. celebrations. */
    fun stretch(strength: Float) {
        squash.kick(5f * strength)
    }

    /** Dramatic close-up on the face, then ease back out. */
    fun punchIn(amount: Float = 1.35f, holdMs: Long = 900, now: Long = System.currentTimeMillis()) {
        zoom.target = amount
        zoom.kick(2f)
        zoomHoldUntil = now + holdMs
    }

    /** Freeze the character's animation briefly for impact (classic hit-stop). */
    fun hitStop(ms: Long = 110, now: Long = System.currentTimeMillis()) {
        hitStopUntil = now + ms
    }

    fun showProp(p: Prop, durationMs: Long = 2500, now: Long = System.currentTimeMillis()) {
        prop = p
        propStart = now
        propUntil = now + durationMs
    }

    fun emote(e: Emote, durationMs: Long = 1500, now: Long = System.currentTimeMillis()) {
        emote = e
        emoteStart = now
        emoteUntil = now + durationMs
    }

    fun burst(b: Burst) {
        synchronized(pendingBursts) { pendingBursts.add(b) }
    }

    fun takeBursts(): List<Burst> = synchronized(pendingBursts) {
        if (pendingBursts.isEmpty()) emptyList() else pendingBursts.toList().also { pendingBursts.clear() }
    }

    /** Called every frame by the renderer. Returns false while hit-stop freezes animation. */
    fun tick(now: Long, dtSec: Float, speaking: Boolean): Boolean {
        if (now > stateUntil && state != CharacterState.IDLE) {
            state = if (speaking) CharacterState.TALKING else CharacterState.IDLE
            if (speaking) stateUntil = now + 400
        }
        if (subtitle != null && now > subtitleUntil && !speaking) subtitle = null
        if (prop != null && now > propUntil) prop = null
        if (emote != Emote.NONE && now > emoteUntil) emote = Emote.NONE
        if (now > zoomHoldUntil && zoom.target != 1f) zoom.target = 1f

        if (now < hitStopUntil) return false

        squash.step(dtSec)
        lean.step(dtSec)
        zoom.step(dtSec)
        squash.value = squash.value.coerceIn(0.6f, 1.45f)
        lean.value = lean.value.coerceIn(-25f, 25f)

        // Turntable physics: coast, then ease onto the nearest authored angle.
        if (abs(spinVelocity) > 8f) {
            spinAngle += spinVelocity * dtSec
            spinVelocity *= (1f - 2.2f * dtSec).coerceAtLeast(0f)
        } else {
            spinVelocity = 0f
            val target = (spinAngle / 90f).roundToInt() * 90f
            spinAngle += (target - spinAngle) * (8f * dtSec).coerceAtMost(1f)
        }
        spinAngle = ((spinAngle % 360f) + 360f) % 360f
        flinch *= (1f - 6f * dtSec).coerceAtLeast(0f)
        return true
    }

    val isOverclocked: Boolean get() = System.currentTimeMillis() < overclockUntil
}
