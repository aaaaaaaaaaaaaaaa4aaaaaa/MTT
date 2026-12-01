package com.charlietaff.mytalkingtaff.character

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import com.charlietaff.mytalkingtaff.game.Accessory
import kotlin.math.sin

private val LcfcBlue = Color(0xFF0B3BAA)
private val Gold = Color(0xFFFFC72C)
private val FoxOrange = Color(0xFFF28C28)

/**
 * Wearables drawn procedurally against the render's anchors, so they follow every pose
 * (and any future render that ships anchors) without new art.
 */
internal fun DrawScope.drawAccessories(list: List<Accessory>, a: RenderAnchors, rect: Rect, behind: Boolean, t: Float) {
    if (list.isEmpty() || a.facing == Facing.TOP) {
        if (!behind && Accessory.CROWN in list && a.facing == Facing.TOP) {
            drawCrown(Offset(rect.left + a.headTop.x * rect.width, rect.top + a.headTop.y * rect.height), a.faceW * rect.width * 0.7f, t)
        }
        return
    }
    fun p(pt: Pt) = Offset(rect.left + pt.x * rect.width, rect.top + pt.y * rect.height)
    val faceW = a.faceW * rect.width
    if (behind) {
        if (Accessory.HOODIE in list) drawHood(p(a.headCenter), faceW, a.facing)
        return
    }
    if (Accessory.HOODIE in list) drawDrawstrings(p(a.neck), faceW, t)
    if (Accessory.SCARF in list) drawScarf(p(a.neck), faceW, a.facing, t)
    if (Accessory.SHADES in list) drawShades(a, ::p, rect, faceW)
    if (Accessory.FOX_EARS in list) drawEars(p(a.headTop), faceW, a.facing, t)
    if (Accessory.CROWN in list) drawCrown(p(a.headTop), faceW, t)
}

private fun DrawScope.drawHood(center: Offset, faceW: Float, facing: Facing) {
    val w = faceW * 2.1f
    val h = faceW * 2.3f
    val dx = when (facing) {
        Facing.LEFT -> faceW * 0.25f
        Facing.RIGHT -> -faceW * 0.25f
        else -> 0f
    }
    val topLeft = Offset(center.x - w / 2 + dx, center.y - h * 0.52f)
    drawOval(
        Brush.verticalGradient(listOf(Color(0xFF2A2D33), Color(0xFF111316)), startY = topLeft.y, endY = topLeft.y + h),
        topLeft = topLeft,
        size = Size(w, h),
    )
    drawOval(Color(0xFF3A3E46), topLeft = topLeft, size = Size(w, h), style = Stroke(width = faceW * 0.05f))
}

private fun DrawScope.drawDrawstrings(neck: Offset, faceW: Float, t: Float) {
    val sway = sin(t * 2f) * faceW * 0.02f
    for (side in listOf(-1f, 1f)) {
        val x = neck.x + side * faceW * 0.18f
        drawLine(Color(0xFFEDEDED), Offset(x, neck.y - faceW * 0.05f), Offset(x + sway, neck.y + faceW * 0.55f), strokeWidth = faceW * 0.03f, cap = StrokeCap.Round)
        drawCircle(Color(0xFFBDBDBD), radius = faceW * 0.03f, center = Offset(x + sway, neck.y + faceW * 0.57f))
    }
}

private fun DrawScope.drawScarf(neck: Offset, faceW: Float, facing: Facing, t: Float) {
    val w = faceW * 1.35f
    val h = faceW * 0.22f
    val band = Rect(neck.x - w / 2, neck.y - h * 0.55f, neck.x + w / 2, neck.y + h * 0.45f)
    val bandPath = Path().apply {
        addRoundRect(androidx.compose.ui.geometry.RoundRect(band, CornerRadius(h / 2, h / 2)))
    }
    clipPath(bandPath) {
        drawRect(LcfcBlue, band.topLeft, band.size)
        var x = band.left
        var i = 0
        while (x < band.right) {
            if (i % 2 == 1) drawRect(Color.White, Offset(x, band.top), Size(h * 0.45f, h))
            x += h * 0.45f; i++
        }
    }
    // Hanging tail with stripes and fringe.
    val tailSide = if (facing == Facing.LEFT) 1f else -1f
    val tailX = neck.x + tailSide * w * 0.22f
    val sway = sin(t * 1.7f) * 4f
    rotate(degrees = 6f * tailSide + sway, pivot = Offset(tailX, band.bottom)) {
        val tw = h * 1.05f
        val th = faceW * 0.85f
        val tail = Rect(tailX - tw / 2, band.center.y, tailX + tw / 2, band.center.y + th)
        drawRect(LcfcBlue, tail.topLeft, tail.size)
        var y = tail.top + th * 0.15f
        while (y < tail.bottom - th * 0.1f) {
            drawRect(Color.White, Offset(tail.left, y), Size(tw, th * 0.09f))
            y += th * 0.22f
        }
        var fx = tail.left + 2f
        while (fx < tail.right) {
            drawLine(Color.White, Offset(fx, tail.bottom), Offset(fx, tail.bottom + th * 0.1f), strokeWidth = 2f)
            fx += tw / 6f
        }
    }
}

private fun DrawScope.drawShades(a: RenderAnchors, p: (Pt) -> Offset, rect: Rect, faceW: Float) {
    val eyes = listOfNotNull(a.eyeL, a.eyeR).map(p)
    if (eyes.isEmpty()) return
    val lw = a.eyeSize * rect.width * 2.0f
    val lh = lw * 0.62f
    val frame = Color(0xFF0A0A0A)
    eyes.forEach { e ->
        val tl = Offset(e.x - lw / 2, e.y - lh * 0.45f)
        drawRoundRect(Brush.linearGradient(listOf(Color(0xFF101010), Color(0xFF0D3B22)), start = tl, end = tl + Offset(lw, lh)), tl, Size(lw, lh), CornerRadius(lh * 0.35f))
        drawRoundRect(frame, tl, Size(lw, lh), CornerRadius(lh * 0.35f), style = Stroke(width = lh * 0.12f))
        // Little green terminal glint.
        drawLine(Color(0xAA00FF88), tl + Offset(lw * 0.2f, lh * 0.3f), tl + Offset(lw * 0.45f, lh * 0.3f), strokeWidth = lh * 0.08f)
    }
    if (eyes.size == 2) {
        val l = eyes.minByOrNull { it.x }!!
        val r = eyes.maxByOrNull { it.x }!!
        drawLine(frame, Offset(l.x + lw / 2, l.y - lh * 0.2f), Offset(r.x - lw / 2, r.y - lh * 0.2f), strokeWidth = lh * 0.12f)
    } else {
        // Profile: arm runs back towards the ear.
        val e = eyes[0]
        val dir = if (a.facing == Facing.LEFT) 1f else -1f
        drawLine(frame, Offset(e.x + dir * lw / 2, e.y - lh * 0.2f), Offset(e.x + dir * faceW * 0.55f, e.y - lh * 0.05f), strokeWidth = lh * 0.12f)
    }
}

private fun DrawScope.drawEars(headTop: Offset, faceW: Float, facing: Facing, t: Float) {
    val spread = when (facing) {
        Facing.FRONT -> faceW * 0.42f
        else -> faceW * 0.28f
    }
    val twitch = sin(t * 6f).coerceAtLeast(0.9f) - 0.9f
    for (side in listOf(-1f, 1f)) {
        val base = Offset(headTop.x + side * spread, headTop.y + faceW * 0.12f)
        val tip = Offset(base.x + side * faceW * 0.12f, base.y - faceW * (0.42f + twitch * 0.8f))
        val outer = Path().apply {
            moveTo(base.x - faceW * 0.15f, base.y)
            lineTo(tip.x, tip.y)
            lineTo(base.x + faceW * 0.15f, base.y)
            close()
        }
        drawPath(outer, FoxOrange)
        val inner = Path().apply {
            moveTo(base.x - faceW * 0.07f, base.y - faceW * 0.02f)
            lineTo(tip.x - side * faceW * 0.01f, tip.y + faceW * 0.12f)
            lineTo(base.x + faceW * 0.07f, base.y - faceW * 0.02f)
            close()
        }
        drawPath(inner, Color(0xFFFFF1E0))
        drawPath(outer, Color(0xFF7A3E0A), style = Stroke(width = faceW * 0.02f))
    }
}

private fun DrawScope.drawCrown(headTop: Offset, faceW: Float, t: Float) {
    val w = faceW * 0.85f
    val h = faceW * 0.42f
    val bob = sin(t * 2.4f) * faceW * 0.015f
    val baseY = headTop.y + faceW * 0.08f + bob
    val l = headTop.x - w / 2
    val path = Path().apply {
        moveTo(l, baseY)
        lineTo(l, baseY - h * 0.55f)
        lineTo(l + w * 0.2f, baseY - h * 0.25f)
        lineTo(l + w * 0.35f, baseY - h)
        lineTo(l + w * 0.5f, baseY - h * 0.35f)
        lineTo(l + w * 0.65f, baseY - h)
        lineTo(l + w * 0.8f, baseY - h * 0.25f)
        lineTo(l + w, baseY - h * 0.55f)
        lineTo(l + w, baseY)
        close()
    }
    drawPath(path, Brush.verticalGradient(listOf(Color(0xFFFFE680), Gold, Color(0xFFB8860B)), startY = baseY - h, endY = baseY))
    drawPath(path, Color(0xFF8B6508), style = Stroke(width = faceW * 0.02f))
    val gemY = baseY - h * 0.18f
    listOf(0.25f to Color(0xFF0B3BAA), 0.5f to Color(0xFFE53935), 0.75f to Color(0xFF0B3BAA)).forEach { (fx, col) ->
        drawCircle(col, radius = h * 0.09f, center = Offset(l + w * fx, gemY))
    }
    // Sparkle.
    val sp = (sin(t * 3f) + 1f) / 2f
    drawCircle(Color.White.copy(alpha = sp * 0.9f), radius = h * 0.06f, center = Offset(l + w * 0.35f, baseY - h))
}
