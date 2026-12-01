package com.charlietaff.mytalkingtaff.ui

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import com.charlietaff.mytalkingtaff.game.RoomTheme
import kotlin.math.sin

/** Animated, fully procedural room backdrops for the Command Den. */
@Composable
fun RoomBackground(theme: RoomTheme, modifier: Modifier = Modifier) {
    var t by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        val start = withFrameMillis { it }
        while (true) withFrameMillis { t = (it - start) / 1000f }
    }
    val paint = remember { Paint().apply { isAntiAlias = true; typeface = Typeface.MONOSPACE } }
    Canvas(modifier) {
        when (theme) {
            RoomTheme.LOUNGE -> drawLounge(t)
            RoomTheme.BUNKER -> drawBunker(t, paint)
            RoomTheme.TROPHY -> drawTrophyRoom(t, paint)
            RoomTheme.PUB -> drawPub(t, paint)
        }
    }
}

private fun DrawScope.drawLounge(t: Float) {
    drawRect(Brush.verticalGradient(listOf(Color(0xFF071A4D), Color(0xFF0B3BAA), Color(0xFF061238))))
    // Floodlight glows.
    for (i in 0..1) {
        val x = if (i == 0) size.width * 0.12f else size.width * 0.88f
        val pulse = 0.75f + 0.25f * sin(t * 1.3f + i)
        drawCircle(Brush.radialGradient(listOf(Color.White.copy(alpha = 0.35f * pulse), Color.Transparent), center = Offset(x, size.height * 0.08f), radius = size.width * 0.45f), radius = size.width * 0.45f, center = Offset(x, size.height * 0.08f))
    }
    // Rows of stadium seats.
    val rowH = size.height * 0.045f
    for (r in 0 until 9) {
        val y = size.height * 0.35f + r * rowH * 1.25f
        val seatW = size.width / 22f
        for (s in 0 until 23) {
            val bounce = if ((s + r) % 5 == 0) sin(t * 4f + s) * 2f else 0f
            drawRoundRect(
                color = if ((s * 7 + r * 3) % 11 == 0) Color.White.copy(alpha = 0.55f) else Color(0xFF1E56D8).copy(alpha = 0.55f),
                topLeft = Offset(s * seatW - seatW * 0.5f + (r % 2) * seatW * 0.5f, y + bounce),
                size = Size(seatW * 0.8f, rowH),
                cornerRadius = CornerRadius(6f),
            )
        }
    }
    drawRect(Brush.verticalGradient(listOf(Color.Transparent, Color(0xEE040A20)), startY = size.height * 0.55f, endY = size.height))
}

private fun DrawScope.drawBunker(t: Float, paint: Paint) {
    drawRect(Color(0xFF020504))
    // Grid floor.
    val horizon = size.height * 0.62f
    for (i in 0..12) {
        val y = horizon + (size.height - horizon) * (i / 12f) * (i / 12f)
        drawLine(Color(0x3300FF66), Offset(0f, y), Offset(size.width, y), 1.5f)
    }
    for (i in -10..10) {
        drawLine(Color(0x2200FF66), Offset(size.width / 2 + i * size.width * 0.04f, horizon), Offset(size.width / 2 + i * size.width * 0.22f, size.height), 1.5f)
    }
    // Code rain.
    val cols = 22
    val colW = size.width / cols
    paint.textSize = colW * 0.8f
    val glyphs = "01アカサタナハマヤラワ$#{}[]<>/\\sudo"
    for (c in 0 until cols) {
        val speed = 60f + (c * 37 % 90)
        val headY = ((t * speed + c * 173f) % (size.height + 400f)) - 200f
        for (k in 0 until 14) {
            val y = headY - k * paint.textSize
            if (y < -paint.textSize || y > horizon) continue
            val alpha = ((1f - k / 14f) * if (k == 0) 1f else 0.6f).coerceIn(0f, 1f)
            paint.color = (if (k == 0) Color(0xFFCCFFDD) else Color(0xFF00FF66)).copy(alpha = alpha * 0.7f).toArgb()
            val ch = glyphs[(c * 31 + k * 7 + (t * 6).toInt()) % glyphs.length]
            drawContext.canvas.nativeCanvas.drawText(ch.toString(), c * colW, y, paint)
        }
    }
    drawRect(Brush.radialGradient(listOf(Color.Transparent, Color(0xCC000000)), center = center, radius = size.maxDimension * 0.7f))
}

private fun DrawScope.drawTrophyRoom(t: Float, paint: Paint) {
    drawRect(Brush.verticalGradient(listOf(Color(0xFF2B1A0E), Color(0xFF4A2C14), Color(0xFF1C0F07))))
    // Wood panels.
    val panelW = size.width / 6f
    for (i in 0..6) drawLine(Color(0x33000000), Offset(i * panelW, 0f), Offset(i * panelW, size.height * 0.7f), 4f)
    // Shelf + golden trophy silhouettes.
    val shelfY = size.height * 0.42f
    drawRect(Color(0xFF6B4423), Offset(0f, shelfY), Size(size.width, size.height * 0.02f))
    listOf(0.12f, 0.88f).forEachIndexed { i, fx ->
        drawTrophy(Offset(size.width * fx, shelfY), size.width * 0.12f, t + i)
    }
    // Banner.
    paint.textSize = size.width * 0.075f
    paint.color = Color(0xFFFFC72C).toArgb()
    paint.textAlign = Paint.Align.CENTER
    paint.isFakeBoldText = true
    drawContext.canvas.nativeCanvas.drawText("CHAMPIONS 2015/16", size.width / 2, size.height * 0.1f, paint)
    paint.textSize = size.width * 0.05f
    paint.color = Color(0xAAFFE7A0).toArgb()
    drawContext.canvas.nativeCanvas.drawText("5000 - 1", size.width / 2, size.height * 0.16f, paint)
    paint.textAlign = Paint.Align.LEFT
    paint.isFakeBoldText = false
    // Floating gold dust.
    for (i in 0 until 30) {
        val x = (i * 97f + t * 12f * (1 + i % 3)) % size.width
        val y = (i * 53f + sin(t + i) * 20f + size.height * 0.2f) % size.height
        drawCircle(Color(0xFFFFD86B).copy(alpha = 0.25f + 0.25f * sin(t * 2 + i)), radius = 2f + i % 3, center = Offset(x, y))
    }
    drawRect(Brush.verticalGradient(listOf(Color.Transparent, Color(0xDD120804)), startY = size.height * 0.6f, endY = size.height))
}

private fun DrawScope.drawTrophy(base: Offset, w: Float, t: Float) {
    val gold = Brush.verticalGradient(listOf(Color(0xFFFFF0A0), Color(0xFFFFC72C), Color(0xFF9C6B00)), startY = base.y - w * 1.6f, endY = base.y)
    val cup = Path().apply {
        moveTo(base.x - w * 0.5f, base.y - w * 1.6f)
        lineTo(base.x + w * 0.5f, base.y - w * 1.6f)
        quadraticTo(base.x + w * 0.45f, base.y - w * 0.8f, base.x + w * 0.08f, base.y - w * 0.65f)
        lineTo(base.x + w * 0.08f, base.y - w * 0.3f)
        lineTo(base.x + w * 0.3f, base.y - w * 0.15f)
        lineTo(base.x + w * 0.3f, base.y)
        lineTo(base.x - w * 0.3f, base.y)
        lineTo(base.x - w * 0.3f, base.y - w * 0.15f)
        lineTo(base.x - w * 0.08f, base.y - w * 0.3f)
        lineTo(base.x - w * 0.08f, base.y - w * 0.65f)
        quadraticTo(base.x - w * 0.45f, base.y - w * 0.8f, base.x - w * 0.5f, base.y - w * 1.6f)
        close()
    }
    drawPath(cup, gold)
    // Handles.
    drawArc(Color(0xFFFFC72C), 90f, 180f, false, Offset(base.x - w * 0.75f, base.y - w * 1.5f), Size(w * 0.5f, w * 0.6f), style = Stroke(w * 0.07f))
    drawArc(Color(0xFFFFC72C), -90f, 180f, false, Offset(base.x + w * 0.25f, base.y - w * 1.5f), Size(w * 0.5f, w * 0.6f), style = Stroke(w * 0.07f))
    val glint = (sin(t * 1.5f) + 1f) / 2f
    drawCircle(Color.White.copy(alpha = glint * 0.8f), radius = w * 0.06f, center = Offset(base.x - w * 0.2f, base.y - w * 1.35f))
}

private fun DrawScope.drawPub(t: Float, paint: Paint) {
    drawRect(Brush.verticalGradient(listOf(Color(0xFF3A1F10), Color(0xFF5C3418), Color(0xFF2A160A))))
    // Bunting.
    val flags = 12
    for (i in 0 until flags) {
        val x0 = size.width * i / flags
        val x1 = size.width * (i + 1) / flags
        val sway = sin(t * 2f + i) * 3f
        val y = size.height * 0.05f + sin(i / flags.toFloat() * 3.14f) * size.height * 0.03f
        val p = Path().apply { moveTo(x0, y); lineTo(x1, y); lineTo((x0 + x1) / 2 + sway, y + size.height * 0.06f); close() }
        drawPath(p, if (i % 2 == 0) Color(0xFF0B3BAA) else Color.White)
    }
    // Bottle shelves.
    for (s in 0..1) {
        val y = size.height * (0.28f + s * 0.14f)
        drawRect(Color(0xFF7A4A22), Offset(0f, y), Size(size.width, size.height * 0.012f))
        for (b in 0 until 14) {
            val bx = size.width * (0.02f + b * 0.07f)
            if (bx in size.width * 0.3f..size.width * 0.7f) continue
            val h = size.height * (0.06f + (b * 13 % 5) * 0.006f)
            val col = listOf(Color(0xFF2E7D32), Color(0xFF8D6E63), Color(0xFFB71C1C), Color(0xFFFFB300))[(b + s) % 4]
            drawRoundRect(col.copy(alpha = 0.8f), Offset(bx, y - h), Size(size.width * 0.035f, h), CornerRadius(6f))
        }
    }
    // Telly showing the match.
    val tvW = size.width * 0.38f
    val tvH = tvW * 0.58f
    val tv = Offset(size.width / 2 - tvW / 2, size.height * 0.13f)
    drawRoundRect(Color(0xFF111111), tv - Offset(8f, 8f), Size(tvW + 16f, tvH + 16f), CornerRadius(10f))
    drawRect(Color(0xFF2E7D32), tv, Size(tvW, tvH))
    for (i in 0..5) drawRect(Color(0x1AFFFFFF), Offset(tv.x + i * tvW / 6f, tv.y), Size(tvW / 12f, tvH))
    drawLine(Color.White, Offset(tv.x + tvW / 2, tv.y), Offset(tv.x + tvW / 2, tv.y + tvH), 2f)
    drawCircle(Color.White, tvH * 0.18f, Offset(tv.x + tvW / 2, tv.y + tvH / 2), style = Stroke(2f))
    val ballX = tv.x + tvW * (0.5f + 0.4f * sin(t * 0.9f))
    val ballY = tv.y + tvH * (0.5f + 0.35f * sin(t * 1.7f))
    drawCircle(Color.White, tvH * 0.035f, Offset(ballX, ballY))
    paint.textSize = tvH * 0.12f
    paint.color = Color.White.toArgb()
    drawContext.canvas.nativeCanvas.drawText("LEI 5 - 1 ???", tv.x + 8f, tv.y + paint.textSize + 4f, paint)
    // Bar counter.
    drawRect(Brush.verticalGradient(listOf(Color(0xFF6D3F1C), Color(0xFF3B200D)), startY = size.height * 0.72f, endY = size.height), Offset(0f, size.height * 0.72f), Size(size.width, size.height * 0.28f))
    drawRect(Brush.radialGradient(listOf(Color(0x33FFB74D), Color.Transparent), center = Offset(size.width / 2, size.height * 0.3f), radius = size.width))
}
