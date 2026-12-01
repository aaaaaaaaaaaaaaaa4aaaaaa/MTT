package com.charlietaff.mytalkingtaff.character

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import com.charlietaff.mytalkingtaff.fx.ParticleSystem
import kotlin.math.PI
import kotlin.math.sin

private val propPaint = Paint().apply { isAntiAlias = true; typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD) }

/**
 * Animated props drawn relative to the sprite rect. [age] is seconds since the prop appeared,
 * so each prop can do its own little entrance (clapper snap, can pop-in, flare ignition).
 */
internal fun DrawScope.drawProp(
    prop: Prop,
    a: RenderAnchors,
    rect: Rect,
    age: Float,
    t: Float,
    particles: ParticleSystem,
) {
    fun p(pt: Pt) = Offset(rect.left + pt.x * rect.width, rect.top + pt.y * rect.height)
    val faceW = a.faceW * rect.width
    // "Hand" position: lower front of the bust, on the side Charlie is facing.
    val handSide = when (a.facing) {
        Facing.LEFT -> -1f
        else -> 1f
    }
    val hand = Offset(rect.center.x + handSide * rect.width * 0.28f, rect.top + rect.height * 0.8f)
    val pop = popIn(age)

    when (prop) {
        Prop.CLAPPERBOARD -> drawClapper(hand, faceW * 1.1f * pop, age, t)
        Prop.FILM_STRIP -> drawFilmStrip(rect, t, pop)
        Prop.ENERGY_CAN -> drawCan(hand, faceW * 0.85f * pop, age, t)
        Prop.ESPRESSO -> drawEspresso(hand, faceW * 0.8f * pop, t, particles)
        Prop.POPCORN -> drawPopcorn(hand, faceW * 1.0f * pop, t)
        Prop.VISOR -> drawVisor(a, ::p, rect, faceW, t, pop)
        Prop.FLARE -> drawFlare(hand, faceW * pop, t, particles)
    }
}

/** Overshooting scale-in over the first ~0.35 s. */
private fun popIn(age: Float): Float {
    if (age >= 0.35f) return 1f
    val x = (age / 0.35f).coerceIn(0f, 1f)
    return (1f + 0.35f * sin(x * PI.toFloat())) * x.coerceAtLeast(0.05f)
}

private fun DrawScope.drawClapper(at: Offset, w: Float, age: Float, t: Float) {
    val h = w * 0.72f
    val body = Rect(at.x - w / 2, at.y - h * 0.4f, at.x + w / 2, at.y + h * 0.6f)
    rotate(-8f, at) {
        drawRoundRect(Color(0xFF111111), body.topLeft, body.size, CornerRadius(w * 0.04f))
        // Slate text.
        propPaint.color = Color.White.toArgb()
        propPaint.textSize = h * 0.16f
        val nc = drawContext.canvas.nativeCanvas
        nc.drawText("TAFF PROD.", body.left + w * 0.06f, body.top + h * 0.3f, propPaint)
        nc.drawText("SCENE 5000", body.left + w * 0.06f, body.top + h * 0.55f, propPaint)
        nc.drawText("TAKE 1", body.left + w * 0.06f, body.top + h * 0.8f, propPaint)
        // Clapper arm: open, then SNAP shut at ~0.45 s, then open again for the next take.
        val cycle = age % 2.2f
        val open = when {
            cycle < 0.45f -> 28f
            cycle < 0.55f -> 28f * (1f - (cycle - 0.45f) / 0.1f)
            cycle < 1.6f -> 0f
            else -> 28f * ((cycle - 1.6f) / 0.6f)
        }
        val hinge = Offset(body.left, body.top)
        rotate(-open, hinge) {
            val arm = Rect(body.left, body.top - h * 0.2f, body.right, body.top)
            drawRect(Color.White, arm.topLeft, arm.size)
            val stripe = w / 6f
            var x = arm.left
            var i = 0
            while (x < arm.right) {
                if (i % 2 == 0) {
                    val path = Path().apply {
                        moveTo(x, arm.bottom); lineTo(x + stripe * 0.6f, arm.top); lineTo(x + stripe * 1.2f, arm.top); lineTo(x + stripe * 0.6f, arm.bottom); close()
                    }
                    clipPath(Path().apply { addRect(arm) }) { drawPath(path, Color(0xFF111111)) }
                }
                x += stripe * 0.6f; i++
            }
        }
    }
}

private fun DrawScope.drawFilmStrip(rect: Rect, t: Float, pop: Float) {
    // A 35mm strip sweeping across the front of the bust, frames scrolling.
    val h = rect.height * 0.13f * pop
    val y = rect.top + rect.height * 0.72f
    val path = Path().apply {
        moveTo(rect.left - 40f, y + h)
        cubicTo(rect.left + rect.width * 0.3f, y - h, rect.left + rect.width * 0.7f, y + h * 2f, rect.right + 40f, y)
    }
    drawPath(path, Color(0xFF1A1A1A), style = Stroke(width = h, cap = StrokeCap.Butt))
    // Frames + sprocket holes as dashed strokes along the same curve.
    val frameLen = h * 1.1f
    val phase = (t * 120f) % frameLen
    drawPath(
        path,
        Brush.horizontalGradient(listOf(Color(0xFF8EC5FF), Color(0xFFFFE0B2), Color(0xFFB39DDB))),
        style = Stroke(width = h * 0.6f, pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(frameLen * 0.85f, frameLen * 0.15f), phase)),
        alpha = 0.75f,
    )
    val holes = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(h * 0.12f, h * 0.18f), phase)
    // Approximate the edges by offsetting the same path up and down.
    for (dy in listOf(-h * 0.4f, h * 0.4f)) {
        val edge = Path().apply { addPath(path, Offset(0f, dy)) }
        drawPath(edge, Color(0xFFE0E0E0), style = Stroke(width = h * 0.09f, pathEffect = holes))
    }
}

private fun DrawScope.drawCan(at: Offset, w: Float, age: Float, t: Float) {
    val cw = w * 0.42f
    val ch = w * 1.05f
    val tilt = -15f + sin(t * 3f) * 6f + if (age < 0.6f) (0.6f - age) * 60f else 0f
    rotate(tilt, at) {
        val body = Rect(at.x - cw / 2, at.y - ch * 0.6f, at.x + cw / 2, at.y + ch * 0.4f)
        drawRoundRect(
            Brush.horizontalGradient(listOf(Color(0xFF1B2A6B), Color(0xFF3D5AFE), Color(0xFFC0C8E8), Color(0xFF3D5AFE), Color(0xFF1B2A6B)), startX = body.left, endX = body.right),
            body.topLeft, body.size, CornerRadius(cw * 0.18f),
        )
        // Silver half + rim.
        drawRect(Brush.horizontalGradient(listOf(Color(0xFF9EA7B8), Color(0xFFF5F7FA), Color(0xFF9EA7B8)), startX = body.left, endX = body.right), Offset(body.left, body.center.y), Size(cw, body.height * 0.2f))
        drawRoundRect(Color(0xFFB0B8C8), Offset(body.left + cw * 0.08f, body.top - ch * 0.04f), Size(cw * 0.84f, ch * 0.06f), CornerRadius(cw * 0.1f))
        propPaint.color = Color(0xFFFFC72C).toArgb()
        propPaint.textSize = cw * 0.24f
        drawContext.canvas.nativeCanvas.drawText("ENERGY", body.left + cw * 0.08f, body.top + body.height * 0.35f, propPaint)
        // Specular stripe.
        drawRect(Color(0x55FFFFFF), Offset(body.left + cw * 0.22f, body.top + ch * 0.05f), Size(cw * 0.08f, body.height * 0.85f))
    }
}

private fun DrawScope.drawEspresso(at: Offset, w: Float, t: Float, particles: ParticleSystem) {
    val cw = w * 0.5f
    val ch = w * 0.38f
    val cup = Rect(at.x - cw / 2, at.y - ch / 2, at.x + cw / 2, at.y + ch / 2)
    drawRoundRect(Color(0xFF3E2723), Offset(cup.left - cw * 0.15f, cup.bottom - ch * 0.1f), Size(cw * 1.3f, ch * 0.16f), CornerRadius(ch))
    drawRoundRect(Brush.horizontalGradient(listOf(Color(0xFFE0E0E0), Color.White, Color(0xFFBDBDBD)), startX = cup.left, endX = cup.right), cup.topLeft, cup.size, CornerRadius(cw * 0.12f, cw * 0.25f))
    drawOval(Color(0xFF4E342E), Offset(cup.left + cw * 0.06f, cup.top - ch * 0.06f), Size(cw * 0.88f, ch * 0.2f))
    drawArc(Color(0xFFE0E0E0), -90f, 180f, false, Offset(cup.right - cw * 0.1f, cup.top + ch * 0.15f), Size(cw * 0.35f, ch * 0.5f), style = Stroke(cw * 0.08f))
    if ((t * 10).toInt() % 3 == 0) particles.smoke(Offset(at.x, cup.top - ch * 0.1f), 1, Color(0xFFFFFFFF))
}

private fun DrawScope.drawPopcorn(at: Offset, w: Float, t: Float) {
    val bw = w * 0.6f
    val bh = w * 0.75f
    val top = at.y - bh * 0.5f
    val bucket = Path().apply {
        moveTo(at.x - bw / 2, top); lineTo(at.x + bw / 2, top); lineTo(at.x + bw * 0.38f, top + bh); lineTo(at.x - bw * 0.38f, top + bh); close()
    }
    clipPath(bucket) {
        drawRect(Color.White, Offset(at.x - bw, top), Size(bw * 2, bh))
        var x = at.x - bw / 2
        var i = 0
        while (x < at.x + bw / 2) {
            if (i % 2 == 0) drawRect(Color(0xFFD32F2F), Offset(x, top), Size(bw / 8f, bh))
            x += bw / 8f; i++
        }
    }
    // Heap of kernels on top, bobbing slightly.
    for (k in 0 until 9) {
        val kx = at.x - bw * 0.42f + (k % 5) * bw * 0.21f
        val ky = top - bw * 0.05f - (k / 5) * bw * 0.12f + sin(t * 4f + k) * 1.5f
        drawCircle(Color(0xFFFFF8E1), bw * 0.1f, Offset(kx, ky))
        drawCircle(Color(0xFFFFE082), bw * 0.05f, Offset(kx + bw * 0.03f, ky + bw * 0.03f))
    }
}

private fun DrawScope.drawVisor(a: RenderAnchors, p: (Pt) -> Offset, rect: Rect, faceW: Float, t: Float, pop: Float) {
    val eyes = listOfNotNull(a.eyeL, a.eyeR).map(p)
    if (eyes.isEmpty()) return
    val cy = eyes.map { it.y }.average().toFloat()
    val left = (eyes.minOf { it.x }) - faceW * (if (eyes.size == 2) 0.3f else 0.35f)
    val right = (eyes.maxOf { it.x }) + faceW * (if (eyes.size == 2) 0.3f else 0.35f)
    val h = faceW * 0.26f * pop
    val band = Rect(left, cy - h / 2, right, cy + h / 2)
    val glow = 0.7f + 0.3f * sin(t * 6f)
    drawRoundRect(Brush.radialGradient(listOf(Color(0x8800FF88), Color.Transparent), center = band.center, radius = band.width * 0.8f), Offset(band.left - h, band.top - h), Size(band.width + h * 2, band.height + h * 2), CornerRadius(h))
    drawRoundRect(Color(0xE6051A0E), band.topLeft, band.size, CornerRadius(h * 0.45f))
    drawRoundRect(Color(0xFF00FF88).copy(alpha = glow), band.topLeft, band.size, CornerRadius(h * 0.45f), style = Stroke(h * 0.1f))
    // Scanning line + tiny text.
    val scanX = band.left + ((t * 0.9f) % 1f) * band.width
    drawLine(Color(0xFFB9FFD9), Offset(scanX, band.top + h * 0.15f), Offset(scanX, band.bottom - h * 0.15f), strokeWidth = h * 0.08f, blendMode = BlendMode.Plus)
    propPaint.color = Color(0xFF00FF88).toArgb()
    propPaint.textSize = h * 0.42f
    drawContext.canvas.nativeCanvas.drawText("root@taff#", band.left + h * 0.4f, band.center.y + h * 0.15f, propPaint)
}

private fun DrawScope.drawFlare(at: Offset, w: Float, t: Float, particles: ParticleSystem) {
    val stickH = w * 0.9f
    val tip = Offset(at.x + w * 0.08f, at.y - stickH * 0.55f)
    drawLine(Color(0xFF263238), Offset(at.x, at.y + stickH * 0.4f), tip, strokeWidth = w * 0.11f, cap = StrokeCap.Round)
    val flicker = 0.75f + 0.25f * sin(t * 37f) * sin(t * 13f)
    val r = w * 0.9f * flicker
    drawCircle(Brush.radialGradient(listOf(Color(0xCCFFFFFF), Color(0xAA3D7BFF), Color(0x552E6BFF), Color.Transparent), center = tip, radius = r), r, tip, blendMode = BlendMode.Plus)
    drawCircle(Color.White, w * 0.07f, tip)
    particles.smoke(Offset(tip.x, tip.y - w * 0.1f), 1, Color(0xFF6C8CFF))
    if ((t * 30).toInt() % 2 == 0) particles.embers(tip, 1, Color(0xFF9FC1FF))
}
