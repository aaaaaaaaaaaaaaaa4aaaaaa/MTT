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
 * ViewModel so every screen shares the same Charlie. All times are SystemClock-style millis.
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

    fun react(next: CharacterState, line: String?, durationMs: Long = 2600, now: Long = System.currentTimeMillis()) {
        state = next
        stateUntil = now + durationMs
        reactionId++
        if (next == CharacterState.HACKER_SMUG) glitch(650, now)
        if (line != null) {
            subtitle = line
            // Roughly reading speed, with a floor so short lines are still readable.
            subtitleUntil = now + maxOf(2200L, line.length * 70L)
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
    }

    fun yeet(now: Long = System.currentTimeMillis()) {
        yeetStart = now
    }

    fun poke(zone: TouchZone) {
        flinch = when (zone) {
            TouchZone.HEAD -> 1f
            TouchZone.TORSO -> 0.6f
            TouchZone.BOOTS -> -0.5f
        }
    }

    /** Called every frame by the renderer. */
    fun tick(now: Long, dtSec: Float, speaking: Boolean) {
        if (now > stateUntil && state != CharacterState.IDLE) {
            state = if (speaking) CharacterState.TALKING else CharacterState.IDLE
            if (speaking) stateUntil = now + 400
        }
        if (subtitle != null && now > subtitleUntil && !speaking) subtitle = null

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
    }

    val isOverclocked: Boolean get() = System.currentTimeMillis() < overclockUntil
}
