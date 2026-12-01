package com.charlietaff.mytalkingtaff.character

/**
 * Damped spring used for squash-and-stretch, lean and camera zoom.
 * Semi-implicit Euler; stable at the frame rates Compose gives us (dt is capped by the caller).
 */
class Spring(var value: Float, var target: Float = value, private val stiffness: Float = 260f, private val damping: Float = 14f) {
    var velocity = 0f

    fun step(dt: Float) {
        val force = -stiffness * (value - target) - damping * velocity
        velocity += force * dt
        value += velocity * dt
    }

    fun kick(impulse: Float) {
        velocity += impulse
    }

    fun snap(v: Float) {
        value = v
        velocity = 0f
    }
}

/** Animated props Charlie can hold or wear for a moment. */
enum class Prop { CLAPPERBOARD, FILM_STRIP, ENERGY_CAN, VISOR, FLARE, POPCORN, ESPRESSO }

/** Cartoon expression overlays layered on the render. */
enum class Emote { NONE, SWEAT, ANGER, EXCLAIM, QUESTION, DIZZY, SPARKLE }

/** Particle bursts spawned around Charlie. */
enum class Burst { SPARKS, CONFETTI, SMOKE, POPCORN, STARS, CODE }

/** Lighting rig for the stage Charlie stands in: key light, rim light and ambient grade. */
data class Lighting(
    val key: androidx.compose.ui.graphics.Color,
    val rim: androidx.compose.ui.graphics.Color,
    val shadow: androidx.compose.ui.graphics.Color = androidx.compose.ui.graphics.Color(0xFF050814),
    val keyStrength: Float = 0.32f,
    val rimStrength: Float = 0.75f,
    /** -1 = key light from the left, 1 = from the right. */
    val keySide: Float = -1f,
) {
    companion object {
        val Neutral = Lighting(androidx.compose.ui.graphics.Color(0xFFFFF3E0), androidx.compose.ui.graphics.Color(0xFF9CC2FF))
    }
}
