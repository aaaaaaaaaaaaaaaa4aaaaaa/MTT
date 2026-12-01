package com.charlietaff.mytalkingtaff.character

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val BrowColor = Color(0xFF8E4A1C)
private val emotePaint = Paint().apply { isAntiAlias = true; typeface = Typeface.DEFAULT_BOLD; textAlign = Paint.Align.CENTER }

/**
 * Brow overlays that push each state's expression further than the static render can:
 * knitted for ANNOYED, raised for CELEBRATING/HYPED, one-up for THINKING and HACKER_SMUG.
 * Neutral states draw nothing so the render's own brows show.
 */
internal fun DrawScope.drawBrows(state: CharacterState, a: RenderAnchors, rect: Rect, intensity: Float) {
    if (intensity <= 0.01f || a.facing == Facing.TOP) return
    val eyes = listOfNotNull(a.eyeL, a.eyeR).map { Offset(rect.left + it.x * rect.width, rect.top + it.y * rect.height) }.sortedBy { it.x }
    if (eyes.isEmpty()) return
    val es = a.eyeSize * rect.width
    val len = es * 1.5f
    val thick = es * 0.26f
    eyes.forEachIndexed { i, e ->
        val isLeft = if (eyes.size == 2) i == 0 else a.facing == Facing.RIGHT
        // (lift in eye-sizes, angle in degrees; positive angle drops the inner end)
        val (lift, angle) = when (state) {
            CharacterState.ANNOYED -> 0.75f to 22f
            CharacterState.CELEBRATING, CharacterState.HYPED -> 1.35f to -10f
            CharacterState.THINKING -> if (isLeft) 1.0f to 8f else 1.45f to -14f
            CharacterState.HACKER_SMUG -> if (isLeft) 0.95f to 6f else 1.3f to -12f
            else -> return@forEachIndexed
        }
        val centre = Offset(e.x, e.y - es * lift * intensity.coerceAtLeast(0.6f))
        val dir = if (isLeft) 1f else -1f // inner end points toward the nose
        val rad = (angle * intensity * dir) / 180f * PI.toFloat()
        val dx = cos(rad) * len / 2
        val dy = sin(rad) * len / 2
        drawLine(BrowColor.copy(alpha = 0.92f * intensity), Offset(centre.x - dx, centre.y - dy), Offset(centre.x + dx, centre.y + dy), strokeWidth = thick, cap = StrokeCap.Round)
    }
}

/** Cartoon emote pops around the head (sweat drop, anger vein, !, ?, dizzy stars, sparkles). */
internal fun DrawScope.drawEmote(emote: Emote, a: RenderAnchors, rect: Rect, age: Float, t: Float) {
    if (emote == Emote.NONE || a.facing == Facing.TOP) return
    val faceW = a.faceW * rect.width
    val head = Offset(rect.left + a.headCenter.x * rect.width, rect.top + a.headCenter.y * rect.height)
    val side = if (a.facing == Facing.LEFT) -1f else 1f
    val pop = if (age < 0.25f) 0.4f + 0.6f * (age / 0.25f) * (1.2f - 0.2f * (age / 0.25f)) else 1f
    val corner = Offset(head.x + side * faceW * 0.75f, head.y - faceW * 0.55f)
    when (emote) {
        Emote.SWEAT -> {
            val y = head.y - faceW * 0.25f + (age * faceW * 0.25f) % (faceW * 0.4f)
            val c = Offset(head.x - side * faceW * 0.55f, y)
            val s = faceW * 0.12f * pop
            val drop = Path().apply {
                moveTo(c.x, c.y - s * 1.6f)
                cubicTo(c.x + s, c.y - s * 0.2f, c.x + s, c.y + s, c.x, c.y + s)
                cubicTo(c.x - s, c.y + s, c.x - s, c.y - s * 0.2f, c.x, c.y - s * 1.6f)
                close()
            }
            drawPath(drop, Color(0xCC7FD3FF))
            drawCircle(Color(0x99FFFFFF), s * 0.25f, Offset(c.x - s * 0.3f, c.y))
        }
        Emote.ANGER -> {
            val s = faceW * 0.16f * pop * (1f + 0.12f * sin(t * 18f))
            val col = Color(0xFFE53935)
            for (k in 0 until 4) {
                rotate(k * 90f + 45f, corner) {
                    drawArc(col, 200f, 140f, false, Offset(corner.x - s * 0.2f, corner.y - s), Size(s, s), style = Stroke(s * 0.22f, cap = StrokeCap.Round))
                }
            }
        }
        Emote.EXCLAIM, Emote.QUESTION -> {
            val r = faceW * 0.22f * pop
            val bob = sin(t * 6f) * faceW * 0.03f
            val c = Offset(corner.x, corner.y + bob)
            drawCircle(Color.White, r, c)
            drawCircle(Color(0xFF222222), r, c, style = Stroke(r * 0.08f))
            emotePaint.color = (if (emote == Emote.EXCLAIM) Color(0xFFE53935) else Color(0xFF2E6BFF)).toArgb()
            emotePaint.textSize = r * 1.5f
            drawContext.canvas.nativeCanvas.drawText(if (emote == Emote.EXCLAIM) "!" else "?", c.x, c.y + r * 0.5f, emotePaint)
        }
        Emote.DIZZY -> {
            for (k in 0 until 4) {
                val ang = t * 4f + k * (PI.toFloat() / 2f)
                val c = Offset(head.x + cos(ang) * faceW * 0.7f, head.y - faceW * 0.65f + sin(ang) * faceW * 0.15f)
                drawStar(c, faceW * 0.09f * pop, Color(0xFFFFEB3B))
            }
        }
        Emote.SPARKLE -> {
            for (k in 0 until 3) {
                val tw = (sin(t * 7f + k * 2f) + 1f) / 2f
                val c = Offset(head.x + (k - 1) * faceW * 0.65f, head.y - faceW * (0.7f + 0.12f * (k % 2)))
                drawStar(c, faceW * (0.05f + 0.06f * tw) * pop, Color(0xFFFFF59D))
            }
        }
        Emote.NONE -> Unit
    }
}

private fun DrawScope.drawStar(c: Offset, r: Float, color: Color) {
    val path = Path()
    for (k in 0 until 8) {
        val rr = if (k % 2 == 0) r else r * 0.35f
        val ang = k / 8f * 2f * PI.toFloat() - PI.toFloat() / 2f
        val x = c.x + cos(ang) * rr
        val y = c.y + sin(ang) * rr
        if (k == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    drawPath(path, color)
}
