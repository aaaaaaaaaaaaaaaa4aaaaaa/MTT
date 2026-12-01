package com.charlietaff.mytalkingtaff.fx

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

enum class ParticleKind { CONFETTI, SPARK, SMOKE, DUST, POPCORN, STAR, GLYPH, EMBER }

class Particle(
    var kind: ParticleKind,
    var x: Float, var y: Float,
    var vx: Float, var vy: Float,
    var life: Float, var maxLife: Float,
    var size: Float,
    var color: Color,
    var rot: Float = 0f, var vrot: Float = 0f,
    var gravity: Float = 0f,
    var drag: Float = 0f,
    var glyph: Char = '0',
)

/**
 * Lightweight CPU particle system drawn with Compose DrawScope. Coordinates are in the
 * owning Canvas's pixels. Hard-capped so a burst-happy player can't tank the frame rate.
 */
class ParticleSystem(private val cap: Int = 450) {
    private val particles = ArrayList<Particle>(cap)
    private val random = Random(System.nanoTime())
    private val textPaint = Paint().apply { isAntiAlias = true; typeface = Typeface.MONOSPACE }

    val count: Int get() = particles.size

    private fun add(p: Particle) {
        if (particles.size >= cap) particles.removeAt(0)
        particles.add(p)
    }

    private fun rnd(a: Float, b: Float) = a + random.nextFloat() * (b - a)

    fun confetti(origin: Offset, spread: Float, n: Int = 90) {
        val palette = listOf(Color(0xFF2E6BFF), Color.White, Color(0xFFFFC72C), Color(0xFFF28C28), Color(0xFF00FF88), Color(0xFFFF4D8D))
        repeat(n) {
            val ang = rnd(-PI.toFloat() * 0.95f, -PI.toFloat() * 0.05f)
            val speed = rnd(0.6f, 1.4f) * spread
            add(Particle(ParticleKind.CONFETTI, origin.x, origin.y, cos(ang) * speed, sin(ang) * speed, 0f, rnd(2.2f, 3.6f),
                rnd(6f, 13f), palette.random(random), rnd(0f, 360f), rnd(-540f, 540f), gravity = spread * 0.9f, drag = 1.4f))
        }
    }

    fun sparks(origin: Offset, spread: Float, n: Int = 26, color: Color = Color(0xFFFFE08A)) {
        repeat(n) {
            val ang = rnd(0f, 2f * PI.toFloat())
            val speed = rnd(0.5f, 1.2f) * spread
            add(Particle(ParticleKind.SPARK, origin.x, origin.y, cos(ang) * speed, sin(ang) * speed, 0f, rnd(0.35f, 0.7f),
                rnd(2f, 4f), color, gravity = spread * 0.6f, drag = 2.5f))
        }
    }

    fun stars(origin: Offset, spread: Float, n: Int = 10) {
        repeat(n) {
            val ang = rnd(0f, 2f * PI.toFloat())
            val speed = rnd(0.2f, 0.6f) * spread
            add(Particle(ParticleKind.STAR, origin.x, origin.y, cos(ang) * speed, sin(ang) * speed, 0f, rnd(0.7f, 1.2f),
                rnd(8f, 16f), Color(0xFFFFF59D), rnd(0f, 90f), rnd(-200f, 200f), drag = 2f))
        }
    }

    fun smoke(origin: Offset, n: Int = 3, color: Color = Color(0xFFB0C4FF)) {
        repeat(n) {
            add(Particle(ParticleKind.SMOKE, origin.x + rnd(-6f, 6f), origin.y, rnd(-18f, 18f), rnd(-70f, -40f), 0f, rnd(1.4f, 2.4f),
                rnd(10f, 18f), color, drag = 0.4f))
        }
    }

    fun embers(origin: Offset, n: Int = 2, color: Color = Color(0xFFFF6A3D)) {
        repeat(n) {
            add(Particle(ParticleKind.EMBER, origin.x, origin.y, rnd(-40f, 40f), rnd(-160f, -80f), 0f, rnd(0.5f, 1f),
                rnd(2f, 3.5f), color, gravity = 60f, drag = 0.8f))
        }
    }

    fun popcorn(origin: Offset, spread: Float, n: Int = 14) {
        repeat(n) {
            val ang = rnd(-PI.toFloat() * 0.85f, -PI.toFloat() * 0.15f)
            val speed = rnd(0.5f, 1f) * spread
            add(Particle(ParticleKind.POPCORN, origin.x, origin.y, cos(ang) * speed, sin(ang) * speed, 0f, rnd(1.2f, 1.8f),
                rnd(5f, 9f), Color(0xFFFFF8E1), rnd(0f, 360f), rnd(-300f, 300f), gravity = spread * 1.6f, drag = 0.5f))
        }
    }

    fun code(origin: Offset, spread: Float, n: Int = 16) {
        repeat(n) {
            add(Particle(ParticleKind.GLYPH, origin.x + rnd(-spread, spread) * 0.5f, origin.y + rnd(-spread, spread) * 0.3f, rnd(-10f, 10f), rnd(-80f, -30f), 0f, rnd(0.8f, 1.4f),
                rnd(10f, 16f), Color(0xFF00FF88), glyph = "01$#{}<>/".random(random)))
        }
    }

    /** Slow drifting motes for set dressing; call every frame with a small chance. */
    fun dust(width: Float, height: Float, color: Color = Color(0xFFFFFFFF)) {
        add(Particle(ParticleKind.DUST, rnd(0f, width), rnd(0f, height), rnd(-8f, 8f), rnd(-10f, 4f), 0f, rnd(4f, 8f),
            rnd(1.2f, 3f), color.copy(alpha = rnd(0.15f, 0.45f))))
    }

    fun update(dt: Float) {
        val it = particles.iterator()
        while (it.hasNext()) {
            val p = it.next()
            p.life += dt
            if (p.life >= p.maxLife) { it.remove(); continue }
            val dragK = (1f - p.drag * dt).coerceAtLeast(0f)
            p.vx *= dragK
            p.vy = p.vy * dragK + p.gravity * dt
            if (p.kind == ParticleKind.CONFETTI) p.vx += sin(p.life * 9f + p.rot) * 30f * dt // flutter
            if (p.kind == ParticleKind.SMOKE) p.size += 22f * dt
            p.x += p.vx * dt
            p.y += p.vy * dt
            p.rot += p.vrot * dt
        }
    }

    fun draw(scope: DrawScope) = with(scope) {
        for (p in particles) {
            val t = p.life / p.maxLife
            val fade = if (t > 0.7f) 1f - (t - 0.7f) / 0.3f else 1f
            val c = Offset(p.x, p.y)
            when (p.kind) {
                ParticleKind.CONFETTI -> rotate(p.rot, c) {
                    val squeeze = 0.35f + 0.65f * kotlin.math.abs(cos(p.rot / 57f))
                    drawRect(p.color.copy(alpha = fade), Offset(p.x - p.size / 2, p.y - p.size * 0.3f * squeeze), Size(p.size, p.size * 0.6f * squeeze))
                }
                ParticleKind.SPARK, ParticleKind.EMBER -> {
                    val tail = Offset(p.x - p.vx * 0.04f, p.y - p.vy * 0.04f)
                    drawLine(p.color.copy(alpha = fade), tail, c, strokeWidth = p.size, cap = StrokeCap.Round, blendMode = BlendMode.Plus)
                }
                ParticleKind.SMOKE -> drawCircle(
                    Brush.radialGradient(listOf(p.color.copy(alpha = 0.28f * (1f - t)), Color.Transparent), center = c, radius = p.size),
                    radius = p.size, center = c,
                )
                ParticleKind.DUST -> {
                    val twinkle = 0.6f + 0.4f * sin(p.life * 3f + p.x)
                    drawCircle(p.color.copy(alpha = p.color.alpha * twinkle * fade * (if (t < 0.15f) t / 0.15f else 1f)), p.size, c)
                }
                ParticleKind.POPCORN -> rotate(p.rot, c) {
                    drawCircle(p.color.copy(alpha = fade), p.size * 0.6f, Offset(p.x - p.size * 0.3f, p.y))
                    drawCircle(p.color.copy(alpha = fade), p.size * 0.55f, Offset(p.x + p.size * 0.3f, p.y - p.size * 0.15f))
                    drawCircle(Color(0xFFFFE082).copy(alpha = fade), p.size * 0.4f, Offset(p.x, p.y + p.size * 0.25f))
                }
                ParticleKind.STAR -> rotate(p.rot, c) {
                    val path = Path()
                    for (k in 0 until 8) {
                        val r = if (k % 2 == 0) p.size else p.size * 0.38f
                        val a = k / 8f * 2f * PI.toFloat()
                        val pt = Offset(p.x + cos(a) * r, p.y + sin(a) * r)
                        if (k == 0) path.moveTo(pt.x, pt.y) else path.lineTo(pt.x, pt.y)
                    }
                    path.close()
                    drawPath(path, p.color.copy(alpha = fade))
                }
                ParticleKind.GLYPH -> {
                    textPaint.textSize = p.size
                    textPaint.color = p.color.copy(alpha = fade).toArgb()
                    drawContext.canvas.nativeCanvas.drawText(p.glyph.toString(), p.x, p.y, textPaint)
                }
            }
        }
    }

    fun clear() = particles.clear()
}
