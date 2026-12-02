package com.charlietaff.mytalkingtaff.ui.screens

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.changedToDown
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.charlietaff.mytalkingtaff.TaffViewModel
import com.charlietaff.mytalkingtaff.game.RhythmPhase
import com.charlietaff.mytalkingtaff.game.RhythmSession
import com.charlietaff.mytalkingtaff.rhythm.Difficulty
import com.charlietaff.mytalkingtaff.rhythm.Judgement
import com.charlietaff.mytalkingtaff.rhythm.Rank
import com.charlietaff.mytalkingtaff.rhythm.RhythmEngine
import com.charlietaff.mytalkingtaff.rhythm.Tracks
import com.charlietaff.mytalkingtaff.ui.CharlieView
import com.charlietaff.mytalkingtaff.ui.Pill
import com.charlietaff.mytalkingtaff.ui.theme.TaffColors
import kotlin.math.ceil

private val LANE_COLORS = longArrayOf(0xFFC24B99, 0xFF00E5FF, 0xFF12FA05, 0xFFF9393F)
private val LANE_ROT = floatArrayOf(-90f, 180f, 0f, 90f) // arrow points up at 0

/** "Friday Night Taffing": four-lane rhythm battle against Charlie. */
@Composable
fun RhythmScreen(vm: TaffViewModel) {
    val s = vm.rhythm
    DisposableEffect(Unit) {
        s.setScreenVisible(true)
        onDispose { s.setScreenVisible(false) }
    }
    Box(Modifier.fillMaxSize().background(Color(0xFF05070F))) {
        when (s.phase) {
            RhythmPhase.MENU -> RhythmMenu(s)
            RhythmPhase.PLAYING -> RhythmPlay(vm, s)
            RhythmPhase.DONE -> RhythmDone(vm, s)
        }
    }
}

@Composable
private fun RhythmMenu(s: RhythmSession) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("FRIDAY NIGHT TAFFING", color = Color.White, fontWeight = FontWeight.Black, fontSize = 24.sp)
        Text(
            "Charlie sings a couple of bars, then it's your turn. Tap the lane when an arrow reaches the bottom: SICK, GOOD, OK or MISS. " +
                "Build a combo, keep the hype bar up and don't get booed off stage.",
            color = TaffColors.Muted, fontSize = 13.sp,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            Difficulty.entries.forEach { d ->
                Pill(d.label, color = if (s.difficulty == d) TaffColors.Blue else TaffColors.PanelHigh) { s.difficulty = d }
            }
        }
        Tracks.all.forEach { tr ->
            val best = s.best(tr, s.difficulty)
            val rank = s.bestRank(tr, s.difficulty)
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                    .background(Brush.horizontalGradient(listOf(Color(tr.bg1), Color(tr.bg2))))
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(tr.name, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Text(tr.blurb, color = Color(0xCCFFFFFF), fontSize = 11.sp)
                    Text("${tr.bpm} BPM · best ${if (best > 0) best else "-"}" + (rank?.let { " · $it" } ?: ""), color = Color(0x99FFFFFF), fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                }
                Pill("Play", color = Color(tr.accent), textColor = Color.Black) { s.start(tr, s.difficulty) }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Audio offset ${s.offsetMs} ms", color = TaffColors.Muted, fontSize = 12.sp, modifier = Modifier.weight(1f))
            Pill("−10") { s.adjustOffset(-10) }
            Pill("+10") { s.adjustOffset(10) }
        }
        Text("If you feel like you're tapping late, raise the offset.", color = TaffColors.Muted, fontSize = 11.sp)
    }
}

@Composable
private fun RhythmPlay(vm: TaffViewModel, s: RhythmSession) {
    val e = s.engine ?: return
    val chart = s.chart ?: return
    val paint = remember { Paint().apply { isAntiAlias = true; textAlign = Paint.Align.CENTER; typeface = Typeface.DEFAULT_BOLD } }
    Column(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(chart.track.bg1), Color(chart.track.bg2))))) {
        Box(Modifier.fillMaxWidth().weight(0.36f)) {
            CharlieView(vm, Modifier.fillMaxSize(), subtitles = false)
            Row(Modifier.fillMaxWidth().padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(chart.track.name, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp, modifier = Modifier.weight(1f))
                Pill("✕") { s.backToMenu() }
            }
        }
        Canvas(
            Modifier.fillMaxWidth().weight(0.64f).pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val ev = awaitPointerEvent()
                        for (c in ev.changes) {
                            if (c.changedToDown()) s.tap((c.position.x / size.width * 4f).toInt().coerceIn(0, 3))
                            c.consume()
                        }
                    }
                }
            },
        ) {
            s.version
            drawLanes(s, e, paint)
        }
    }
}

private fun DrawScope.arrow(center: Offset, r: Float, lane: Int, color: Color, filled: Boolean) {
    rotate(LANE_ROT[lane], center) {
        val p = Path().apply {
            moveTo(center.x, center.y - r)
            lineTo(center.x + r, center.y + r * 0.1f); lineTo(center.x + r * 0.42f, center.y + r * 0.1f)
            lineTo(center.x + r * 0.42f, center.y + r); lineTo(center.x - r * 0.42f, center.y + r)
            lineTo(center.x - r * 0.42f, center.y + r * 0.1f); lineTo(center.x - r, center.y + r * 0.1f); close()
        }
        if (filled) drawPath(p, color) else drawPath(p, color, style = Stroke(r * 0.14f))
        if (filled) drawPath(p, Color.White.copy(alpha = 0.55f), style = Stroke(r * 0.07f))
    }
}

private fun DrawScope.drawLanes(s: RhythmSession, e: RhythmEngine, paint: Paint) {
    val chart = e.chart
    val now = s.elapsedMs()
    val laneW = size.width / 4f
    val recY = size.height * 0.80f
    val topY = -laneW * 0.5f
    val travel = chart.difficulty.travelMs.toFloat()
    val accent = Color(chart.track.accent)
    val r = laneW * 0.36f

    // Beat pulse behind the lanes.
    drawRect(accent.copy(alpha = 0.05f + 0.10f * s.beatPulse), size = size)
    for (i in 0 until 4) {
        drawRect(Color.White.copy(alpha = 0.03f + (if (i % 2 == 0) 0.02f else 0f)), Offset(i * laneW, 0f), Size(laneW, size.height))
        drawRect(Color(LANE_COLORS[i]).copy(alpha = s.laneFlash[i] * 0.22f), Offset(i * laneW, 0f), Size(laneW, size.height))
    }
    // Receptors.
    for (i in 0 until 4) {
        val c = Offset(i * laneW + laneW / 2f, recY)
        val lit = s.laneFlash[i]
        arrow(c, r * (1f + 0.15f * lit), i, Color(LANE_COLORS[i]).copy(alpha = 0.35f + 0.65f * lit), filled = lit > 0.35f)
    }
    // Falling notes.
    for (n in chart.notes) {
        val dt = n.timeMs - now
        if (dt > travel) break
        if (dt < -OK_TAIL) continue
        val y = recY - dt / travel * (recY - topY)
        arrow(Offset(n.lane * laneW + laneW / 2f, y), r, n.lane, Color(LANE_COLORS[n.lane]), filled = true)
    }
    // Popups.
    val pc = drawContext.canvas.nativeCanvas
    for (p in s.popups) {
        paint.textSize = laneW * 0.28f
        paint.color = Color(p.color).copy(alpha = (1f - p.age / 0.7f).coerceIn(0f, 1f)).toArgbCompat()
        pc.drawText(p.text, p.lane * laneW + laneW / 2f, recY - r * 1.5f - p.age * 60f, paint)
    }
    // Count-in, combo, score, hype bar.
    if (now < 0) {
        paint.textSize = laneW * 1.1f; paint.color = android.graphics.Color.WHITE
        pc.drawText("${ceil(-now / (RhythmSession.COUNT_IN_MS / 3f)).toInt().coerceIn(1, 3)}", size.width / 2f, size.height * 0.45f, paint)
    }
    if (e.combo >= 2) {
        paint.textSize = laneW * 0.5f; paint.color = android.graphics.Color.WHITE
        pc.drawText("${e.combo}", size.width / 2f, size.height * 0.28f, paint)
        paint.textSize = laneW * 0.2f; paint.color = 0xAAFFFFFF.toInt()
        pc.drawText("COMBO", size.width / 2f, size.height * 0.28f + laneW * 0.22f, paint)
    }
    paint.textAlign = Paint.Align.LEFT
    paint.textSize = laneW * 0.22f; paint.color = android.graphics.Color.WHITE
    pc.drawText("Score ${e.score}   ${"%.1f".format(e.accuracy * 100f)}%", 14f, laneW * 0.3f, paint)
    paint.textAlign = Paint.Align.CENTER
    val barY = size.height - laneW * 0.28f
    drawRoundRect(Color(0x66000000), Offset(14f, barY), Size(size.width - 28f, 14f), androidx.compose.ui.geometry.CornerRadius(7f))
    val hypeW = (size.width - 28f) * e.hype
    drawRoundRect(
        Brush.horizontalGradient(listOf(Color(0xFFFF5252), Color(0xFFFFD54F), Color(0xFF00E676))),
        Offset(14f, barY), Size(hypeW.coerceAtLeast(2f), 14f), androidx.compose.ui.geometry.CornerRadius(7f),
    )
}

private const val OK_TAIL = 250

private fun Color.toArgbCompat(): Int = this.toArgb()

@Composable
private fun RhythmDone(vm: TaffViewModel, s: RhythmSession) {
    val r = s.result ?: return
    val c = s.chart ?: return
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
    ) {
        Text(if (r.failed) "BOOED OFF" else "SONG CLEARED", color = if (r.failed) Color(0xFFFF5252) else TaffColors.Gold, fontWeight = FontWeight.Black, fontSize = 24.sp)
        Text(c.track.name + " · " + c.difficulty.label, color = Color.White, fontSize = 14.sp)
        Text(r.rank.label, color = rankColor(r.rank), fontWeight = FontWeight.Black, fontSize = 72.sp)
        Text("Score ${r.score}" + if (r.newBest) "  NEW BEST" else "", color = Color.White, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
        Text("Accuracy ${"%.1f".format(r.accuracy * 100f)}%   Max combo ${r.maxCombo}" + if (r.fullCombo) "   FULL COMBO" else "", color = TaffColors.Muted, fontSize = 13.sp, textAlign = TextAlign.Center)
        Text(Judgement.entries.joinToString("   ") { "${it.label.trimEnd('!')} ${r.counts[it.ordinal]}" }, color = TaffColors.Muted, fontSize = 12.sp, fontFamily = FontFamily.Monospace)
        if (r.coins > 0) Text("+${r.coins} Fox Coins", color = TaffColors.Gold, fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Pill("Retry", color = TaffColors.Kali, textColor = Color.Black) { s.start(c.track, c.difficulty) }
            Pill("Songs") { s.backToMenu() }
        }
    }
}

private fun rankColor(r: Rank) = when (r) {
    Rank.S -> Color(0xFFFFD54F); Rank.A -> Color(0xFF69F0AE); Rank.B -> Color(0xFF40C4FF); Rank.C -> Color(0xFFFFB74D); else -> Color(0xFFFF5252)
}
