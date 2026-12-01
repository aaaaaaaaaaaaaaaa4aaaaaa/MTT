package com.charlietaff.mytalkingtaff.ui

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.charlietaff.mytalkingtaff.character.Lighting
import com.charlietaff.mytalkingtaff.fx.ParticleSystem
import kotlin.math.sin
import kotlin.random.Random

/** Lighting rig per set, fed to Charlie's renderer so he sits in the room. */
fun SetPiece.lighting(): Lighting = when (this) {
    SetPiece.LOUNGE -> Lighting(Color(0xFFDCE8FF), Color(0xFF6FA0FF), keySide = -1f)
    SetPiece.BUNKER -> Lighting(Color(0xFF7DFFB5), Color(0xFF00FF88), shadow = Color(0xFF000804), keyStrength = 0.28f, rimStrength = 0.85f, keySide = 1f)
    SetPiece.TROPHY -> Lighting(Color(0xFFFFE0A0), Color(0xFFFFC72C), shadow = Color(0xFF1A0C02), keyStrength = 0.36f, keySide = -1f)
    SetPiece.PUB -> Lighting(Color(0xFFFFCC80), Color(0xFFFF9E40), shadow = Color(0xFF140802), keySide = 1f)
    SetPiece.CINEMA -> Lighting(Color(0xFFBBD7FF), Color(0xFFFF4D6D), shadow = Color(0xFF07030A), keyStrength = 0.26f, rimStrength = 0.9f, keySide = 1f)
    SetPiece.QUIZ_STUDIO -> Lighting(Color(0xFFE1D5FF), Color(0xFFFF4DFF), shadow = Color(0xFF07021A), keyStrength = 0.34f, rimStrength = 0.9f, keySide = -1f)
}

/**
 * A multi-plane set:
 *  back plane  (room backdrop)      — moves least,
 *  [content]   (Charlie)            — mid,
 *  desk plane  (desk + set props)   — in front of Charlie,
 *  front plane (dust, flares, grain)— moves most.
 * Parallax comes from device tilt plus wherever the player's finger is.
 */
@Composable
fun Stage(
    set: SetPiece,
    tilt: Pair<Float, Float>,
    modifier: Modifier = Modifier,
    parallax: Boolean = true,
    showDesk: Boolean = true,
    content: @Composable BoxScope.() -> Unit,
) {
    var touch by remember { mutableStateOf(0f to 0f) }
    val tx by animateFloatAsState(if (parallax) (tilt.first + touch.first).coerceIn(-1.2f, 1.2f) else 0f, tween(250), label = "px")
    val ty by animateFloatAsState(if (parallax) (tilt.second + touch.second).coerceIn(-1.2f, 1.2f) else 0f, tween(250), label = "py")

    Box(
        modifier
            .clipToBounds()
            .pointerInput(Unit) {
                // Observe (never consume) touches so Charlie's own gestures keep working.
                awaitPointerEventScope {
                    while (true) {
                        val e = awaitPointerEvent(PointerEventPass.Initial)
                        val ch = e.changes.firstOrNull() ?: continue
                        touch = if (ch.pressed) {
                            ((ch.position.x / size.width) * 2f - 1f) * 0.5f to ((ch.position.y / size.height) * 2f - 1f) * 0.3f
                        } else 0f to 0f
                    }
                }
            },
    ) {
        RoomBackground(
            set,
            Modifier.fillMaxSize().graphicsLayer {
                scaleX = 1.08f; scaleY = 1.08f
                translationX = -tx * 10.dp.toPx(); translationY = -ty * 8.dp.toPx()
            },
        )
        Box(
            Modifier.fillMaxSize().graphicsLayer { translationX = tx * 6.dp.toPx(); translationY = ty * 4.dp.toPx() },
            content = content,
        )
        if (showDesk) {
            StageDesk(set, Modifier.fillMaxSize().graphicsLayer { translationX = tx * 16.dp.toPx(); translationY = ty * 6.dp.toPx() })
        }
        StageForeground(set, Modifier.fillMaxSize().graphicsLayer { translationX = tx * 28.dp.toPx(); translationY = ty * 14.dp.toPx() })
    }
}

/** The desk/counter in front of Charlie, with props per set. */
@Composable
private fun StageDesk(set: SetPiece, modifier: Modifier) {
    var t by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        val start = withFrameNanos { it }
        while (true) withFrameNanos { t = (it - start) / 1e9f }
    }
    val paint = remember { Paint().apply { isAntiAlias = true; typeface = Typeface.MONOSPACE } }
    Canvas(modifier) {
        val deskTop = size.height * 0.9f
        val (top, front, edge) = when (set) {
            SetPiece.LOUNGE -> Triple(Color(0xFF1E3E9E), Color(0xFF0B2370), Color(0xFF6FA0FF))
            SetPiece.BUNKER -> Triple(Color(0xFF0F1A14), Color(0xFF050A07), Color(0xFF00FF88))
            SetPiece.TROPHY -> Triple(Color(0xFF6D4325), Color(0xFF3E2412), Color(0xFFFFC72C))
            SetPiece.PUB -> Triple(Color(0xFF7A4A22), Color(0xFF4A2A10), Color(0xFFFFB74D))
            SetPiece.CINEMA -> Triple(Color(0xFF3A0A14), Color(0xFF1C0409), Color(0xFFFF4D6D))
            SetPiece.QUIZ_STUDIO -> Triple(Color(0xFF241060), Color(0xFF12073A), Color(0xFFFF4DFF))
        }
        // Desk slab with a glossy edge highlight.
        drawRect(Brush.verticalGradient(listOf(top, front), startY = deskTop, endY = size.height), Offset(0f, deskTop), Size(size.width, size.height - deskTop))
        drawRect(Brush.horizontalGradient(listOf(Color.Transparent, edge.copy(alpha = 0.8f), Color.Transparent)), Offset(0f, deskTop), Size(size.width, 3.dp.toPx()))
        drawRect(Brush.verticalGradient(listOf(Color(0x40FFFFFF), Color.Transparent), startY = deskTop, endY = deskTop + 14.dp.toPx()), Offset(0f, deskTop), Size(size.width, 14.dp.toPx()))
        when (set) {
            SetPiece.BUNKER -> {
                // Laptop with glowing screen and scrolling code.
                val lw = size.width * 0.22f
                val lx = size.width * 0.06f
                drawRoundRect(Color(0xFF1A1A1A), Offset(lx, deskTop - lw * 0.62f), Size(lw, lw * 0.62f), CornerRadius(6f))
                drawRect(Color(0xFF021A0C), Offset(lx + 4f, deskTop - lw * 0.62f + 4f), Size(lw - 8f, lw * 0.62f - 8f))
                paint.textSize = lw * 0.07f
                paint.color = Color(0xFF00FF88).toArgb()
                for (i in 0 until 6) {
                    val line = listOf("$ nmap --banter", "root@kali:~#", "[+] vardy.ko", "ping kingpower", "sudo make tea", "0xF0X 1516")[(i + (t * 2).toInt()) % 6]
                    drawContext.canvas.nativeCanvas.drawText(line, lx + 8f, deskTop - lw * 0.62f + 14f + i * lw * 0.085f, paint)
                }
                drawCircle(Brush.radialGradient(listOf(Color(0x4400FF88), Color.Transparent), center = Offset(lx + lw / 2, deskTop - lw * 0.3f), radius = lw), lw, Offset(lx + lw / 2, deskTop - lw * 0.3f))
                drawEnergyCan(Offset(size.width * 0.86f, deskTop), size.width * 0.05f)
            }
            SetPiece.CINEMA -> {
                drawPopcornBucket(Offset(size.width * 0.12f, deskTop), size.width * 0.12f, t)
                drawFilmReel(Offset(size.width * 0.86f, deskTop - size.width * 0.07f), size.width * 0.07f, t)
            }
            SetPiece.QUIZ_STUDIO -> {
                // Buzzer podium light strip.
                val n = 16
                for (i in 0 until n) {
                    val on = ((t * 8).toInt() + i) % 4 == 0
                    drawCircle((if (on) Color(0xFFFFC72C) else Color(0x55FFC72C)), 3.dp.toPx(), Offset(size.width * (i + 0.5f) / n, deskTop + 10.dp.toPx()))
                }
            }
            SetPiece.PUB -> {
                for (k in 0..1) {
                    val gx = size.width * (if (k == 0) 0.1f else 0.85f)
                    val gw = size.width * 0.06f
                    drawRoundRect(Brush.verticalGradient(listOf(Color(0xCCFFB74D), Color(0xEEB86B12)), startY = deskTop - gw * 1.8f, endY = deskTop), Offset(gx, deskTop - gw * 1.8f), Size(gw, gw * 1.8f), CornerRadius(4f))
                    drawRect(Color(0xEEFFFFFF), Offset(gx, deskTop - gw * 1.8f), Size(gw, gw * 0.3f))
                }
            }
            SetPiece.TROPHY -> {
                val m = Offset(size.width * 0.88f, deskTop)
                drawCircle(Brush.radialGradient(listOf(Color(0xFFFFF0A0), Color(0xFFB8860B)), center = m - Offset(0f, size.width * 0.04f), radius = size.width * 0.04f), size.width * 0.04f, m - Offset(0f, size.width * 0.04f))
                drawRect(Color(0xFF0B3BAA), m - Offset(size.width * 0.01f, size.width * 0.12f), Size(size.width * 0.02f, size.width * 0.06f))
            }
            SetPiece.LOUNGE -> {
                // Mug with a fox and steam.
                val mx = size.width * 0.1f
                val mw = size.width * 0.07f
                drawRoundRect(Color.White, Offset(mx, deskTop - mw * 1.1f), Size(mw, mw * 1.1f), CornerRadius(6f))
                drawRect(Color(0xFF0B3BAA), Offset(mx, deskTop - mw * 0.75f), Size(mw, mw * 0.25f))
                for (k in 0..2) {
                    val sy = deskTop - mw * 1.2f - ((t * 18f + k * 12f) % 36f)
                    drawCircle(Color.White.copy(alpha = 0.18f), mw * 0.12f, Offset(mx + mw * (0.3f + 0.2f * k) + sin(t * 2f + k) * 4f, sy))
                }
            }
        }
    }
}

/** Foreground plane: drifting dust, lens flares, scanlines, film grain. Never takes touches. */
@Composable
private fun StageForeground(set: SetPiece, modifier: Modifier) {
    val particles = remember { ParticleSystem(140) }
    var t by remember { mutableFloatStateOf(0f) }
    var w by remember { mutableFloatStateOf(0f) }
    var h by remember { mutableFloatStateOf(0f) }
    val dustColor = when (set) {
        SetPiece.BUNKER -> Color(0xFF7DFFB5)
        SetPiece.TROPHY, SetPiece.PUB -> Color(0xFFFFE0A0)
        else -> Color.White
    }
    LaunchedEffect(set) {
        var last = withFrameNanos { it }
        val start = last
        while (true) withFrameNanos { n ->
            val dt = ((n - last) / 1e9f).coerceAtMost(0.05f)
            last = n
            t = (n - start) / 1e9f
            if (w > 0f && Random.nextFloat() < 0.25f) particles.dust(w, h, dustColor)
            particles.update(dt)
        }
    }
    Canvas(modifier) {
        w = size.width; h = size.height
        val time = t // read every frame so the particles redraw on every set
        particles.draw(this)
        when (set) {
            SetPiece.LOUNGE, SetPiece.QUIZ_STUDIO -> drawLensFlare(Offset(size.width * 0.85f, size.height * 0.08f), time, if (set == SetPiece.QUIZ_STUDIO) Color(0xFFFF4DFF) else Color(0xFFBBD7FF))
            SetPiece.BUNKER -> {
                var y = (time * 20f) % 6f
                while (y < size.height) { drawLine(Color(0x1400FF66), Offset(0f, y), Offset(size.width, y), 1f); y += 6f }
            }
            SetPiece.CINEMA -> drawFilmGrain(time, 0.6f)
            else -> Unit
        }
    }
}

private fun DrawScope.drawLensFlare(src: Offset, t: Float, tint: Color) {
    val pulse = 0.8f + 0.2f * sin(t * 1.4f)
    drawCircle(Brush.radialGradient(listOf(tint.copy(alpha = 0.35f * pulse), Color.Transparent), center = src, radius = size.width * 0.3f), size.width * 0.3f, src, blendMode = BlendMode.Plus)
    // Ghost discs along the line through the centre.
    val axis = center - src
    listOf(0.4f to 0.05f, 0.7f to 0.03f, 1.15f to 0.08f, 1.5f to 0.04f).forEachIndexed { i, (k, r) ->
        val c = src + axis * k
        drawCircle(tint.copy(alpha = 0.07f + 0.03f * sin(t + i)), size.width * r, c, blendMode = BlendMode.Plus)
    }
}

/** Animated 35mm-style grain: a few hundred specks re-seeded every frame, plus vignette. */
fun DrawScope.drawFilmGrain(t: Float, strength: Float) {
    val rnd = Random((t * 24f).toInt())
    val n = (size.width * size.height / 2600f * strength).toInt().coerceAtMost(900)
    repeat(n) {
        val c = if (rnd.nextBoolean()) Color.White else Color.Black
        drawRect(c.copy(alpha = 0.05f + rnd.nextFloat() * 0.07f * strength), Offset(rnd.nextFloat() * size.width, rnd.nextFloat() * size.height), Size(2f, 2f))
    }
    // Occasional vertical scratch.
    if (rnd.nextFloat() < 0.18f) {
        val x = rnd.nextFloat() * size.width
        drawLine(Color(0x33FFFFFF), Offset(x, 0f), Offset(x + rnd.nextFloat() * 6f, size.height), 1.2f)
    }
    drawRect(Brush.radialGradient(listOf(Color.Transparent, Color(0x66000000)), center = center, radius = size.maxDimension * 0.7f))
}

private fun DrawScope.drawEnergyCan(base: Offset, w: Float) {
    val h = w * 2.1f
    drawRoundRect(Brush.horizontalGradient(listOf(Color(0xFF1B2A6B), Color(0xFF3D5AFE), Color(0xFFC0C8E8), Color(0xFF1B2A6B)), startX = base.x - w / 2, endX = base.x + w / 2), Offset(base.x - w / 2, base.y - h), Size(w, h), CornerRadius(w * 0.2f))
}

private fun DrawScope.drawPopcornBucket(base: Offset, w: Float, t: Float) {
    val h = w * 1.1f
    for (i in 0 until 6) {
        drawRect(if (i % 2 == 0) Color(0xFFD32F2F) else Color.White, Offset(base.x - w / 2 + i * w / 6f, base.y - h), Size(w / 6f + 1f, h))
    }
    for (k in 0 until 10) {
        drawCircle(Color(0xFFFFF8E1), w * 0.09f, Offset(base.x - w * 0.4f + (k % 5) * w * 0.2f, base.y - h - w * 0.06f - (k / 5) * w * 0.1f + sin(t * 3f + k) * 1.2f))
    }
}

private fun DrawScope.drawFilmReel(c: Offset, r: Float, t: Float) {
    drawCircle(Color(0xFF263238), r, c)
    for (k in 0 until 5) {
        val a = t * 1.5f + k * (2 * Math.PI.toFloat() / 5)
        drawCircle(Color(0xFF0B0B0B), r * 0.22f, Offset(c.x + kotlin.math.cos(a) * r * 0.55f, c.y + sin(a) * r * 0.55f))
    }
    drawCircle(Color(0xFF90A4AE), r * 0.12f, c)
}
