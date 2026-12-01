package com.charlietaff.mytalkingtaff.ui.fx

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.charlietaff.mytalkingtaff.fx.ParticleSystem
import com.charlietaff.mytalkingtaff.ui.drawFilmGrain
import kotlinx.coroutines.flow.SharedFlow
import kotlin.math.sin

/** Screen-level juice requests, emitted by the ViewModel and played by [FxOverlay]. */
sealed class FxEvent {
    /** Confetti cannon from the top of the screen. */
    data object Confetti : FxEvent()
    /** Spark burst at a point given in 0..1 screen fractions. */
    data class Sparks(val x: Float, val y: Float, val color: Color = Color(0xFFFFE08A)) : FxEvent()
    /** Full-screen flash (e.g. red on a buzzer slam, white on a big reveal). */
    data class Flash(val color: Color, val ms: Long = 180) : FxEvent()
    /** Screen shake: [strength] in dp. */
    data class Shake(val strength: Float = 10f, val ms: Long = 380) : FxEvent()
}

/** Holds the live screen-shake offset so the app root can apply it with graphicsLayer. */
class ScreenShake {
    var offsetX by mutableFloatStateOf(0f)
    var offsetY by mutableFloatStateOf(0f)
    internal var until = 0L
    internal var strength = 0f
    internal var total = 1L
}

/**
 * Full-screen effects layer drawn above the UI: confetti, sparks and flashes. It has no
 * pointer input, so touches pass straight through to the screens underneath.
 */
@Composable
fun FxOverlay(events: SharedFlow<FxEvent>, shake: ScreenShake, modifier: Modifier = Modifier) {
    val particles = remember { ParticleSystem(500) }
    var frame by remember { mutableLongStateOf(0L) }
    var w by remember { mutableFloatStateOf(0f) }
    var h by remember { mutableFloatStateOf(0f) }
    var flash by remember { mutableStateOf<Pair<Color, Long>?>(null) }
    var flashStart by remember { mutableLongStateOf(0L) }

    LaunchedEffect(events) {
        events.collect { e ->
            val now = System.currentTimeMillis()
            when (e) {
                FxEvent.Confetti -> if (w > 0f) {
                    particles.confetti(Offset(w * 0.2f, h * 0.25f), w * 0.9f, 70)
                    particles.confetti(Offset(w * 0.8f, h * 0.25f), w * 0.9f, 70)
                }
                is FxEvent.Sparks -> if (w > 0f) particles.sparks(Offset(e.x * w, e.y * h), w * 0.6f, 34, e.color)
                is FxEvent.Flash -> { flash = e.color to e.ms; flashStart = now }
                is FxEvent.Shake -> {
                    shake.strength = e.strength
                    shake.until = now + e.ms
                    shake.total = e.ms
                }
            }
        }
    }
    LaunchedEffect(Unit) {
        var last = withFrameNanos { it }
        while (true) withFrameNanos { n ->
            val dt = ((n - last) / 1e9f).coerceAtMost(0.05f)
            last = n
            particles.update(dt)
            val now = System.currentTimeMillis()
            if (now < shake.until) {
                val k = (shake.until - now).toFloat() / shake.total // decays to zero
                shake.offsetX = sin(now / 18f) * shake.strength * k
                shake.offsetY = sin(now / 23f + 1f) * shake.strength * 0.6f * k
            } else if (shake.offsetX != 0f || shake.offsetY != 0f) {
                shake.offsetX = 0f; shake.offsetY = 0f
            }
            frame = n
        }
    }
    Canvas(modifier.fillMaxSize()) {
        w = size.width; h = size.height
        @Suppress("UNUSED_VARIABLE") val f = frame
        particles.draw(this)
        flash?.let { (c, ms) ->
            val age = System.currentTimeMillis() - flashStart
            if (age < ms) drawRect(c.copy(alpha = c.alpha * (1f - age.toFloat() / ms)), Offset.Zero, Size(size.width, size.height))
        }
    }
}

/** Applies the current screen shake (in dp) to whatever it's attached to. */
fun Modifier.shaken(shake: ScreenShake): Modifier = graphicsLayer {
    translationX = shake.offsetX * 1.dp.toPx()
    translationY = shake.offsetY * 1.dp.toPx()
}

/** Cinema dressing: letterbox bars that slide in, plus optional animated grain. */
@Composable
fun CinemaOverlay(letterbox: Boolean, grain: Boolean, modifier: Modifier = Modifier) {
    val bars by animateFloatAsState(if (letterbox) 1f else 0f, tween(700), label = "letterbox")
    if (bars <= 0.001f && !grain) return
    var t by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(grain) {
        if (!grain) return@LaunchedEffect
        val start = withFrameNanos { it }
        while (true) withFrameNanos { t = (it - start) / 1e9f }
    }
    Box(modifier) {
        Canvas(Modifier.fillMaxSize()) {
            if (grain) drawFilmGrain(t, 0.8f)
            if (bars > 0f) {
                // 2.39:1 scope framing inside whatever the box is.
                val target = size.width / 2.39f
                val bar = ((size.height - target) / 2f).coerceAtLeast(size.height * 0.08f) * bars
                drawRect(Color.Black, Offset.Zero, Size(size.width, bar))
                drawRect(Color.Black, Offset(0f, size.height - bar), Size(size.width, bar))
            }
        }
    }
}

/** Springy press feedback for any clickable: squashes on press, bounces back on release. */
fun Modifier.springPress(source: MutableInteractionSource): Modifier = composed {
    val pressed by source.collectIsPressedAsState()
    val s by animateFloatAsState(
        if (pressed) 0.9f else 1f,
        spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "press",
    )
    graphicsLayer { scaleX = s; scaleY = s }
}

/** Cards that pop in with a spring when they first appear, staggered by [index]. */
fun Modifier.springIn(index: Int = 0): Modifier = composed {
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(60L * index)
        shown = true
    }
    val s by animateFloatAsState(
        if (shown) 1f else 0.6f,
        spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessLow),
        label = "springIn",
    )
    val a by animateFloatAsState(if (shown) 1f else 0f, tween(220), label = "fadeIn")
    graphicsLayer { scaleX = s; scaleY = s; alpha = a }
}
