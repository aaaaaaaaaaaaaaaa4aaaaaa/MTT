package com.charlietaff.mytalkingtaff.ui.screens

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.charlietaff.mytalkingtaff.R
import com.charlietaff.mytalkingtaff.TaffViewModel
import com.charlietaff.mytalkingtaff.game.PlatPhase
import com.charlietaff.mytalkingtaff.game.PlatformerSession
import com.charlietaff.mytalkingtaff.platformer.Level
import com.charlietaff.mytalkingtaff.platformer.Levels
import com.charlietaff.mytalkingtaff.platformer.PlatformerEngine
import com.charlietaff.mytalkingtaff.platformer.Tile
import com.charlietaff.mytalkingtaff.ui.Pill
import com.charlietaff.mytalkingtaff.ui.theme.TaffColors
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

private val Lcfc = Color(0xFF0B3BAA)
private val Neon = Color(0xFF00E054)

private fun fmt(seconds: Float) = PlatformerEngine.formatTime(seconds)
private fun fmtMs(ms: Int) = PlatformerEngine.formatTime(ms / 1000f)

/** "Taff Run": ten side-scrolling levels with a speedrun timer. */
@Composable
fun PlatformerScreen(vm: TaffViewModel) {
    val s = vm.platformer
    DisposableEffect(Unit) {
        s.setScreenVisible(true)
        onDispose { s.setScreenVisible(false) }
    }
    val head = ImageBitmap.imageResource(R.drawable.taff_head)
    val paint = remember { Paint().apply { isAntiAlias = true; textAlign = Paint.Align.CENTER } }
    Box(Modifier.fillMaxSize().background(Color(0xFF0B1226))) {
        when (s.phase) {
            PlatPhase.MENU -> PlatMenu(s)
            PlatPhase.COUNTDOWN, PlatPhase.PLAYING -> PlatPlay(s, head, paint)
            PlatPhase.LEVEL_DONE -> PlatLevelDone(s)
            PlatPhase.RUN_DONE -> PlatRunDone(s)
        }
    }
}

// ---------------------------------------------------------------- menu

@Composable
private fun PlatMenu(s: PlatformerSession) {
    val runBest = s.runBest()
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text("TAFF RUN", color = Color.White, fontWeight = FontWeight.Black, fontSize = 28.sp)
        Text(
            "Ten levels built from Charlie's interests. Beat the par time on each, or chain all ten in one speedrun with a single clock. " +
                "Stomp baddies, avoid spikes, hit springs and grab the pickups. Dying sends you back to the last checkpoint, and the timer keeps running.",
            color = TaffColors.Muted, fontSize = 13.sp,
        )
        Pill(
            "⏱️ Speedrun all 10" + if (runBest > 0) "   PB ${fmtMs(runBest)}" else "",
            Modifier.fillMaxWidth().height(52.dp), color = Neon, textColor = Color.Black,
        ) { s.startSpeedrun() }
        Text("Cleared ${s.cleared()}/10", color = TaffColors.Gold, fontWeight = FontWeight.Bold, fontSize = 13.sp)
        Levels.all.forEach { d ->
            val unlocked = s.unlocked(d.id)
            val best = s.best(d.id)
            val gold = best > 0 && best / 1000f < d.parSeconds
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Brush.horizontalGradient(listOf(Color(d.theme.skyTop), Color(d.theme.skyBottom).copy(alpha = if (unlocked) 0.9f else 0.35f))))
                    .clickable(enabled = unlocked) { s.playLevel(d.id) }
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(38.dp).clip(CircleShape).background(Color(0x66000000)), contentAlignment = Alignment.Center) {
                    Text(if (unlocked) "${d.id}" else "🔒", color = Color.White, fontWeight = FontWeight.Black, fontSize = 16.sp)
                }
                Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
                    Text("${d.theme.pickup} ${d.name}", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    Text(d.blurb, color = Color(0xCCFFFFFF), fontSize = 11.sp)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(if (best > 0) fmtMs(best) else "--:--", color = if (gold) TaffColors.Gold else Color.White, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Text("par ${fmt(d.parSeconds)}" + if (gold) " ★" else "", color = Color(0xCCFFFFFF), fontFamily = FontFamily.Monospace, fontSize = 10.sp)
                }
            }
        }
        Spacer(Modifier.height(12.dp))
    }
}

// ---------------------------------------------------------------- play

@Composable
private fun PlatPlay(s: PlatformerSession, head: ImageBitmap, paint: Paint) {
    val e = s.engine ?: return
    // The HUD below recomposes a few times a second; the world and the timer redraw every frame in the canvas.
    @Suppress("UNUSED_VARIABLE") val hudTick = s.version / 8 // throttled read: recompose a few times a second
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                (if (s.speedrun) "RUN ${s.levelId}/10 · " else "") + e.level.def.name,
                color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp, modifier = Modifier.weight(1f),
            )
            Text(
                "${e.level.def.theme.pickup} ${e.collected}/${e.totalPickups}   ☠ ${e.deaths}",
                color = TaffColors.Muted, fontSize = 12.sp, fontFamily = FontFamily.Monospace,
            )
        }
        Box(Modifier.weight(1f).fillMaxWidth()) {
            Canvas(Modifier.fillMaxSize()) {
                s.version // redraw every frame
                drawPlatformer(e, paint, head, s)
            }
            if (s.phase == PlatPhase.COUNTDOWN) {
                Text(
                    if (s.countdown > 0) "${s.countdown}" else "GO!",
                    color = Color.White, fontWeight = FontWeight.Black, fontSize = 72.sp, modifier = Modifier.align(Alignment.Center),
                )
            }
        }
        Row(
            Modifier.fillMaxWidth().height(110.dp).padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically,
        ) {
            HoldButton("◀", Modifier.weight(1f).fillMaxSize()) { s.input.left = it }
            HoldButton("▶", Modifier.weight(1f).fillMaxSize()) { s.input.right = it }
            Spacer(Modifier.width(8.dp))
            HoldButton("JUMP", Modifier.weight(1.6f).fillMaxSize(), accent = true) { s.input.jump = it }
        }
    }
}

@Composable
private fun HoldButton(label: String, modifier: Modifier, accent: Boolean = false, onHold: (Boolean) -> Unit) {
    var down by remember { mutableStateOf(false) }
    val base = if (accent) Color(0x8800E054) else Color(0x55FFFFFF)
    Box(
        modifier
            .clip(RoundedCornerShape(20.dp))
            .background(if (down) Color(0xFF3FA9F5) else base)
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val ev = awaitPointerEvent()
                        val pressed = ev.changes.any { it.pressed }
                        if (pressed != down) { down = pressed; onHold(pressed) }
                        ev.changes.forEach { it.consume() }
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Text(label, color = Color.White, fontWeight = FontWeight.Black, fontSize = if (accent) 22.sp else 28.sp)
    }
}

// ---------------------------------------------------------------- results

@Composable
private fun PlatLevelDone(s: PlatformerSession) {
    val r = s.result ?: return
    val def = Levels.byId(r.levelId)
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically),
    ) {
        Text("LEVEL CLEAR", color = TaffColors.Gold, fontWeight = FontWeight.Black, fontSize = 26.sp)
        Text("${def.theme.pickup} ${def.name}", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
        Text(fmt(r.time), color = Color.White, fontWeight = FontWeight.Black, fontSize = 44.sp, fontFamily = FontFamily.Monospace)
        val d = r.deltaToBest
        Text(
            when {
                d == null -> "First clear! Time set"
                r.newBest -> "NEW BEST  ${"%.2f".format(-d)}s faster"
                else -> "+${"%.2f".format(d)}s off your best"
            },
            color = if (r.newBest) Neon else Color(0xFFFF80AB), fontWeight = FontWeight.Bold, fontSize = 14.sp,
        )
        Text("par ${fmt(r.par)}" + if (r.time < r.par) "  ★ under par" else "", color = TaffColors.Muted, fontFamily = FontFamily.Monospace, fontSize = 13.sp)
        Text("${def.theme.pickup} ${r.collected}/${r.total}    ☠ ${r.deaths}    +${r.coins} 🦊", color = Color.White, fontSize = 15.sp)
        if (s.speedrun) Text("Run so far ${fmt(s.runBanked)}", color = Neon, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (r.levelId < Levels.all.size) Pill("Next level ▶", color = Neon, textColor = Color.Black) { s.next() }
            Pill("Retry") { s.retry() }
            Pill("Levels") { s.backToMenu() }
        }
    }
}

@Composable
private fun PlatRunDone(s: PlatformerSession) {
    val total = s.runTotal ?: 0f
    val parTotal = Levels.all.sumOf { it.parSeconds.toDouble() }.toFloat()
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text("SPEEDRUN COMPLETE", color = TaffColors.Gold, fontWeight = FontWeight.Black, fontSize = 24.sp)
        Text(fmt(total), color = Color.White, fontWeight = FontWeight.Black, fontSize = 48.sp, fontFamily = FontFamily.Monospace)
        Text(
            if (s.runIsBest) "NEW PERSONAL BEST" else "PB ${fmtMs(s.runBest())}",
            color = if (s.runIsBest) Neon else TaffColors.Muted, fontWeight = FontWeight.Bold,
        )
        Text("par ${fmt(parTotal)}" + if (total < parTotal) "  ★ under par" else "", color = TaffColors.Muted, fontFamily = FontFamily.Monospace, fontSize = 13.sp)
        Spacer(Modifier.height(6.dp))
        s.splits.forEach { r ->
            val def = Levels.byId(r.levelId)
            Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp)) {
                Text("${r.levelId}. ${def.name}", color = Color.White, fontSize = 13.sp, modifier = Modifier.weight(1f))
                val d = r.deltaToBest
                if (d != null) Text((if (d <= 0f) "-" else "+") + "%.2f".format(abs(d)), color = if (d <= 0f) Neon else Color(0xFFFF80AB), fontFamily = FontFamily.Monospace, fontSize = 12.sp)
                Spacer(Modifier.width(10.dp))
                Text(fmt(r.time), color = Color.White, fontFamily = FontFamily.Monospace, fontSize = 13.sp)
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Pill("Run again", color = Neon, textColor = Color.Black) { s.startSpeedrun() }
            Pill("Levels") { s.backToMenu() }
        }
    }
}

// ---------------------------------------------------------------- drawing

private fun DrawScope.drawPlatformer(e: PlatformerEngine, paint: Paint, head: ImageBitmap, s: PlatformerSession) {
    val lv: Level = e.level
    val th = lv.def.theme
    val t = size.height / lv.rows
    val camX = (e.x * t - size.width * 0.35f).coerceIn(0f, max(0f, lv.cols * t - size.width))
    val canvas = drawContext.canvas.nativeCanvas
    val clock = e.time

    drawRect(Brush.verticalGradient(listOf(Color(th.skyTop), Color(th.skyBottom))), size = size)
    // Parallax hills in the accent colour.
    val span = t * 7f
    val shift = (camX * 0.3f) % span
    var hx = -span - shift
    var i = 0
    while (hx < size.width + span) {
        val radius = t * (2.4f + (i % 3) * 0.9f)
        drawCircle(Color(th.accent).copy(alpha = 0.10f), radius, Offset(hx + span / 2f, size.height - t * 1.2f))
        hx += span; i++
    }

    val c0 = max(0, floor(camX / t).toInt())
    val c1 = min(lv.cols - 1, c0 + ceil(size.width / t).toInt() + 1)
    paint.typeface = Typeface.DEFAULT
    for (c in c0..c1) for (r in 0 until lv.rows) {
        val x = c * t - camX
        val y = r * t
        when (lv.tile(c, r)) {
            Tile.SOLID -> {
                drawRect(Color(th.groundBody), Offset(x, y), Size(t + 1f, t + 1f))
                if (lv.tile(c, r - 1) != Tile.SOLID) drawRect(Color(th.groundTop), Offset(x, y), Size(t + 1f, t * 0.28f))
            }
            Tile.SPIKE -> {
                val path = Path().apply {
                    moveTo(x + t * 0.02f, y + t); lineTo(x + t * 0.27f, y + t * 0.5f); lineTo(x + t * 0.5f, y + t)
                    lineTo(x + t * 0.73f, y + t * 0.5f); lineTo(x + t * 0.98f, y + t); close()
                }
                drawPath(path, Color(0xFFCFD8DC))
            }
            Tile.BOUNCE -> {
                drawRect(Color(0xFF455A64), Offset(x + t * 0.1f, y + t * 0.82f), Size(t * 0.8f, t * 0.18f))
                drawRect(Color(0xFFFF1744), Offset(x + t * 0.2f, y + t * 0.52f), Size(t * 0.6f, t * 0.3f))
            }
            Tile.FLAG -> {
                drawRect(Color.White, Offset(x + t * 0.45f, y), Size(t * 0.1f, t + 1f))
                if (lv.tile(c, r - 1) != Tile.FLAG) {
                    val cloth = Path().apply { moveTo(x + t * 0.55f, y); lineTo(x + t * 1.4f, y + t * 0.35f); lineTo(x + t * 0.55f, y + t * 0.7f); close() }
                    drawPath(cloth, Color(th.accent))
                }
            }
            Tile.EMPTY -> {}
        }
    }
    // Checkpoints.
    for ((c, r) in lv.checkpoints) {
        if (c < c0 - 1 || c > c1 + 1) continue
        val x = c * t - camX
        drawRect(Color(0xCCFFFFFF), Offset(x + t * 0.46f, r * t + t * 0.1f), Size(t * 0.08f, t * 0.9f))
        val pennant = Path().apply { moveTo(x + t * 0.54f, r * t + t * 0.1f); lineTo(x + t * 0.95f, r * t + t * 0.28f); lineTo(x + t * 0.54f, r * t + t * 0.46f); close() }
        drawPath(pennant, Color(0xFFFFC72C))
    }
    // Pickups and baddies are emoji.
    paint.textSize = t * 0.7f
    for (p in lv.pickups) {
        if (p.taken || p.col < c0 - 1 || p.col > c1 + 1) continue
        val bob = sin(clock * 4f + p.col) * t * 0.08f
        canvas.drawText(th.pickup, p.col * t - camX + t / 2f, p.row * t + t * 0.75f + bob, paint)
    }
    for (w in e.walkers) {
        if (!w.alive) continue
        val x = w.x * t - camX
        if (x < -t * 2 || x > size.width + t * 2) continue
        canvas.drawText(th.enemy, x + t * 0.4f, w.y * t + t * 0.78f, paint)
    }

    // Charlie: Leicester-blue body, swinging legs and his head sprite.
    if (e.invuln <= 0f || ((clock * 18f).toInt() % 2 == 0)) {
        val px = e.x * t - camX
        val py = e.y * t
        val moving = e.onGround && abs(e.vx) > 0.5f
        val swing = if (moving) sin(clock * 18f) * t * 0.12f else 0f
        val legColor = Color(0xFFF5F5F5)
        drawRect(legColor, Offset(px + t * 0.14f + swing, py + t * 0.66f), Size(t * 0.17f, t * 0.26f))
        drawRect(legColor, Offset(px + t * 0.40f - swing, py + t * 0.66f), Size(t * 0.17f, t * 0.26f))
        drawRoundRectCompat(Lcfc, Offset(px + t * 0.06f, py + t * 0.34f), Size(t * 0.58f, t * 0.36f))
        val headSize = (t * 0.62f).toInt()
        val hx0 = px + (t * 0.7f - headSize) / 2f
        val flip = e.facing < 0f
        scale(if (flip) -1f else 1f, 1f, pivot = Offset(hx0 + headSize / 2f, py)) {
            drawImage(head, dstOffset = IntOffset(hx0.toInt(), (py - t * 0.02f).toInt()), dstSize = IntSize(headSize, headSize))
        }
    }

    // Speedrun clock, drawn every frame.
    val shownTime = if (s.speedrun) s.runBanked + e.time else e.time
    paint.typeface = Typeface.MONOSPACE
    paint.textAlign = Paint.Align.LEFT
    paint.textSize = t * 1.0f
    paint.color = Color.White.toArgb()
    canvas.drawText(fmt(shownTime), t * 0.4f, t * 1.2f, paint)
    paint.textSize = t * 0.5f
    paint.color = Color(0xCCFFFFFF).toArgb()
    canvas.drawText("par ${fmt(lv.def.parSeconds)}", t * 0.4f, t * 1.85f, paint)
    paint.textAlign = Paint.Align.CENTER
}

private fun DrawScope.drawRoundRectCompat(color: Color, topLeft: Offset, size: Size) {
    drawRoundRect(color, topLeft, size, androidx.compose.ui.geometry.CornerRadius(size.height * 0.25f))
}
