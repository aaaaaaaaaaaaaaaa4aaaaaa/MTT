package com.charlietaff.mytalkingtaff.ui.screens

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.charlietaff.mytalkingtaff.R
import com.charlietaff.mytalkingtaff.TaffViewModel
import com.charlietaff.mytalkingtaff.film.CharlieBoxd
import com.charlietaff.mytalkingtaff.game.RacePhase
import com.charlietaff.mytalkingtaff.game.RaceSession
import com.charlietaff.mytalkingtaff.game.Stat
import com.charlietaff.mytalkingtaff.race.ObstacleType
import com.charlietaff.mytalkingtaff.race.RaceEngine
import com.charlietaff.mytalkingtaff.race.Racer
import com.charlietaff.mytalkingtaff.ui.Pill
import com.charlietaff.mytalkingtaff.ui.fx.springIn
import com.charlietaff.mytalkingtaff.ui.theme.TaffColors
import kotlin.math.floor
import kotlin.math.sin

private val BenGreen = Color(0xFF00E054)
private val LcfcBlue = Color(0xFF1E56D8)

/** "Race Ben": top-down kart race. Drag to steer (or tilt the phone). */
@Composable
fun RaceScreen(vm: TaffViewModel) {
    val s = vm.race
    DisposableEffect(Unit) {
        s.setScreenVisible(true)
        onDispose { s.setScreenVisible(false) }
    }
    val taffHead = ImageBitmap.imageResource(R.drawable.taff_head)
    val benHead = ImageBitmap.imageResource(R.drawable.ben_head)
    val paint = remember { Paint().apply { isAntiAlias = true; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD); textAlign = Paint.Align.CENTER } }

    Box(Modifier.fillMaxSize().background(Color(0xFF1B5E20))) {
        val e = s.engine
        if (s.phase == RacePhase.INTRO || e == null) {
            RaceIntro(vm, s)
        } else {
            // Only the HUD recomposes (every few frames); the road redraws every frame via the draw-phase read below.
            val hudTick = s.version / 6
            Canvas(
                Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        var anchorX: Float? = null
                        var anchorLane = 0f
                        awaitPointerEventScope {
                            while (true) {
                                val ev = awaitPointerEvent()
                                val c = ev.changes.firstOrNull { it.pressed }
                                if (c == null) {
                                    s.steer = null; anchorX = null
                                } else {
                                    // Relative steering: slide your thumb anywhere, the kart follows the movement.
                                    if (anchorX == null) { anchorX = c.position.x; anchorLane = s.engine?.player?.x ?: 0f }
                                    s.steer = (anchorLane + (c.position.x - anchorX!!) / (size.width * 0.32f)).coerceIn(-1f, 1f)
                                }
                                ev.changes.forEach { it.consume() }
                            }
                        }
                    },
            ) {
                s.version
                drawRace(e, taffHead, benHead, paint)
            }
            RaceHud(e, hudTick, Modifier.align(Alignment.TopCenter))
            vm.speaker.subtitle?.let { line ->
                Row(
                    Modifier.align(Alignment.BottomCenter).padding(12.dp).fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp)).background(Color(0xCC05070F)).padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    BenAvatar(Modifier.size(32.dp))
                    Text(line, color = Color.White, fontSize = 12.sp, modifier = Modifier.padding(start = 8.dp))
                }
            }
            if (s.phase == RacePhase.COUNTDOWN) {
                Text(
                    if (s.countdown > 0) "${s.countdown}" else "GO!",
                    color = Color.White, fontWeight = FontWeight.Black, fontSize = 96.sp,
                    modifier = Modifier.align(Alignment.Center),
                )
            }
            s.result?.let { r ->
                Column(
                    Modifier.align(Alignment.Center).padding(20.dp).springIn()
                        .clip(RoundedCornerShape(18.dp)).background(Color(0xF00B1226))
                        .border(2.dp, if (r.won) TaffColors.Gold else BenGreen, RoundedCornerShape(18.dp))
                        .padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(if (r.won) "YOU BEAT BEN!" else "BEN WINS", color = if (r.won) TaffColors.Gold else BenGreen, fontWeight = FontWeight.Black, fontSize = 24.sp, textAlign = TextAlign.Center)
                    Text("Your time ${RaceEngine.formatTime(r.playerTime)}" + if (r.isBest) "  (best!)" else "", color = Color.White, fontFamily = FontFamily.Monospace)
                    r.benTime?.let { Text("Ben ${RaceEngine.formatTime(it)}", color = TaffColors.Muted, fontFamily = FontFamily.Monospace) }
                    Text("Hits ${r.hits} · +${r.coins} Fox Coins", color = TaffColors.Muted, fontSize = 12.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Pill("🏁 Rematch", color = TaffColors.Fox, textColor = Color.Black) { s.start() }
                        Pill("Back") { s.backToIntro() }
                    }
                }
            }
        }
    }
}

@Composable
private fun RaceIntro(vm: TaffViewModel, s: RaceSession) {
    val player by vm.player.collectAsStateWithLifecycle()
    Column(
        Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF0B1226), Color(0xFF14331A)))).padding(18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
    ) {
        Text("RACE BEN", color = TaffColors.Gold, fontWeight = FontWeight.Black, fontSize = 28.sp)
        Row(verticalAlignment = Alignment.CenterVertically) {
            androidx.compose.foundation.Image(
                androidx.compose.ui.res.painterResource(R.drawable.taff_head), "Charlie",
                Modifier.size(90.dp).clip(androidx.compose.foundation.shape.CircleShape).background(LcfcBlue),
            )
            Text("  VS  ", color = Color.White, fontWeight = FontWeight.Black, fontSize = 22.sp)
            BenAvatar(Modifier.size(90.dp))
        }
        Text(
            "Three kilometres, one winner. Put your thumb anywhere and slide left or right: the kart follows your thumb. " +
                "Dodge cones, oil and puddles, hit the green boost pads, grab Fox Coins. Ben knows the track, but he isn't perfect.",
            color = Color.White, fontSize = 13.sp, textAlign = TextAlign.Center,
        )
        Text(
            "Races ${player.stat(Stat.RACES)} · Wins ${player.stat(Stat.RACE_WINS)} · Best " +
                (player.stat(Stat.RACE_BEST_MS).takeIf { it > 0 }?.let { RaceEngine.formatTime(it / 1000f) } ?: "-"),
            color = TaffColors.Muted, fontSize = 12.sp,
        )
        Pill("🏎️ Start race", Modifier.fillMaxWidth().height(54.dp), color = BenGreen, textColor = Color.Black) { s.start() }
    }
}

@Composable
private fun RaceHud(e: RaceEngine, @Suppress("UNUSED_PARAMETER") tick: Int, modifier: Modifier) {
    val leading = e.player.distance >= e.ben.distance
    Column(modifier.fillMaxWidth().padding(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(if (leading) "1st" else "2nd", color = if (leading) TaffColors.Gold else Color.White, fontWeight = FontWeight.Black, fontSize = 30.sp)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(RaceEngine.formatTime(e.time), color = Color.White, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                Text("${(e.player.speed * 3.6f).toInt()} km/h" + if (e.player.boostT > 0f) "  BOOST!" else "", color = if (e.player.boostT > 0f) BenGreen else TaffColors.Muted, fontSize = 12.sp, fontFamily = FontFamily.Monospace)
            }
            Text("🪙 ${e.player.coins}", color = TaffColors.Gold, fontWeight = FontWeight.Bold)
        }
        // Progress strip with both racers.
        Box(Modifier.fillMaxWidth().padding(top = 6.dp).height(10.dp).clip(RoundedCornerShape(5.dp)).background(Color(0x55000000))) {
            val pf = (e.player.distance / e.trackLength).coerceIn(0f, 1f)
            val sf = (e.ben.distance / e.trackLength).coerceIn(0f, 1f)
            Box(Modifier.fillMaxWidth(sf).height(10.dp).background(BenGreen.copy(alpha = 0.6f)))
            Box(Modifier.fillMaxWidth(pf).height(10.dp).background(LcfcBlue.copy(alpha = 0.85f)))
        }
    }
}

private fun DrawScope.drawRace(e: RaceEngine, taffHead: ImageBitmap, benHead: ImageBitmap, paint: Paint) {
    val w = size.width
    val h = size.height
    val camY = h * 0.72f
    val pxPerM = h / 190f
    val roadW = w * 0.78f
    val roadL = (w - roadW) / 2f
    val pd = e.player.distance
    fun yOf(d: Float) = camY - (d - pd) * pxPerM
    fun xOf(x: Float) = w / 2f + x * roadW / 2f * 0.92f

    // Grass with mowing stripes, fixed to the world so they scroll with speed.
    var gd = floor((pd - 40f) / 20f) * 20f
    while (gd < pd + 220f) {
        val band = (gd / 20f).toInt()
        drawRect(if (band % 2 == 0) Color(0xFF2E7D32) else Color(0xFF388E3C), Offset(0f, yOf(gd + 20f)), Size(w, 20f * pxPerM + 1f))
        gd += 20f
    }
    // Road + kerbs.
    drawRect(Brush.horizontalGradient(listOf(Color(0xFF37474F), Color(0xFF455A64), Color(0xFF37474F)), startX = roadL, endX = roadL + roadW), Offset(roadL, 0f), Size(roadW, h))
    val kerbLen = 6f
    var d = floor((pd - 40f) / kerbLen) * kerbLen
    while (d < pd + 200f) {
        val y = yOf(d + kerbLen)
        val c = if ((d / kerbLen).toInt() % 2 == 0) Color(0xFFE53935) else Color.White
        drawRect(c, Offset(roadL - 10f, y), Size(10f, kerbLen * pxPerM))
        drawRect(c, Offset(roadL + roadW, y), Size(10f, kerbLen * pxPerM))
        d += kerbLen
    }
    // Lane dashes.
    d = floor((pd - 40f) / 12f) * 12f
    while (d < pd + 200f) {
        for (lx in floatArrayOf(-0.31f, 0.31f)) drawRect(Color(0xCCFFFFFF), Offset(xOf(lx) - 3f, yOf(d + 6f)), Size(6f, 6f * pxPerM))
        d += 12f
    }
    // Start / finish lines.
    for (line in floatArrayOf(0f, e.trackLength)) {
        val y = yOf(line)
        if (y < -40f || y > h + 40f) continue
        val sq = roadW / 16f
        for (i in 0 until 16) for (j in 0..1) {
            drawRect(if ((i + j) % 2 == 0) Color.Black else Color.White, Offset(roadL + i * sq, y - (j + 1) * sq), Size(sq, sq))
        }
    }
    // Roadside billboards every 150 m.
    val boards = listOf("KING POWER", "UP THE ALBION", "KALI LINUX", "5000-1", "BRAKE LATE", "LETTERBOXD @${CharlieBoxd.username}", "GO-KART GP", "AI INSIDE")
    var bd = floor((pd - 40f) / 150f) * 150f
    while (bd < pd + 220f) {
        if (bd > 0f) {
            val i = (bd / 150f).toInt()
            val left = i % 2 == 0
            val y = yOf(bd)
            val bw = roadL * 0.9f
            val bx = if (left) roadL * 0.05f else roadL + roadW + roadL * 0.05f
            drawRoundRect(if (i % 3 == 0) LcfcBlue else Color(0xFF14181F), Offset(bx, y - 60f), Size(bw, 120f), CornerRadius(8f))
            paint.color = Color.White.toArgb()
            paint.textSize = (bw / 7.5f).coerceAtMost(28f)
            drawContext.canvas.nativeCanvas.save()
            drawContext.canvas.nativeCanvas.rotate(if (left) -90f else 90f, bx + bw / 2, y)
            drawContext.canvas.nativeCanvas.drawText(boards[i % boards.size], bx + bw / 2, y + paint.textSize / 3, paint)
            drawContext.canvas.nativeCanvas.restore()
        }
        bd += 150f
    }
    // Obstacles and pickups.
    val t = e.time
    for (o in e.obstacles) {
        val y = yOf(o.distance)
        if (y < -60f || y > h + 60f) continue
        val x = xOf(o.x)
        val r = roadW * 0.07f
        when (o.type) {
            ObstacleType.CONE -> {
                val p = Path().apply { moveTo(x, y - r * 1.2f); lineTo(x + r * 0.8f, y + r * 0.8f); lineTo(x - r * 0.8f, y + r * 0.8f); close() }
                drawPath(p, Color(0xFFFF6D00))
                drawRect(Color.White, Offset(x - r * 0.45f, y - r * 0.1f), Size(r * 0.9f, r * 0.25f))
            }
            ObstacleType.OIL -> {
                drawOval(Color(0xFF111111), Offset(x - r * 1.3f, y - r * 0.8f), Size(r * 2.6f, r * 1.6f))
                drawOval(Brush.linearGradient(listOf(Color(0x66B388FF), Color(0x6600E5FF))), Offset(x - r * 0.8f, y - r * 0.5f), Size(r * 1.2f, r * 0.6f), blendMode = BlendMode.Plus)
            }
            ObstacleType.PUDDLE -> drawOval(Color(0xAA64B5F6), Offset(x - r * 1.4f, y - r * 0.7f), Size(r * 2.8f, r * 1.4f))
            ObstacleType.BOOST -> {
                val glow = 0.6f + 0.4f * sin(t * 10f)
                drawRoundRect(BenGreen.copy(alpha = 0.35f + 0.3f * glow), Offset(x - r * 1.2f, y - r * 1.2f), Size(r * 2.4f, r * 2.4f), CornerRadius(8f))
                for (c in 0..1) {
                    val cy = y + r * 0.6f - c * r * 0.9f
                    val p = Path().apply { moveTo(x - r * 0.8f, cy); lineTo(x, cy - r * 0.6f); lineTo(x + r * 0.8f, cy) }
                    drawPath(p, Color.White, style = androidx.compose.ui.graphics.drawscope.Stroke(r * 0.25f))
                }
            }
            ObstacleType.COIN -> if (o.id !in touchedIds(e)) {
                val sx = kotlin.math.abs(sin(t * 4f + o.id))
                drawOval(TaffColors.Gold, Offset(x - r * 0.7f * sx, y - r * 0.7f), Size(r * 1.4f * sx.coerceAtLeast(0.15f), r * 1.4f))
            }
        }
    }
    // Racers: draw the one further up the screen first.
    val racers = listOf(e.ben to benHead, e.player to taffHead).sortedBy { yOf(it.first.distance) }
    for ((r, head) in racers) drawKart(r, head, xOf(r.x), yOf(r.distance), roadW * 0.11f, r === e.player, t)
    // Speed lines while boosting.
    if (e.player.boostT > 0f) {
        for (i in 0 until 14) {
            val lx = ((i * 97 + (t * 900).toInt()) % w.toInt()).toFloat()
            val ly = ((i * 211 + (t * 2400).toInt()) % h.toInt()).toFloat()
            drawLine(Color(0x55FFFFFF), Offset(lx, ly), Offset(lx, ly + 80f), strokeWidth = 3f)
        }
    }
}

/** Coins the player already collected vanish from the road. */
private fun touchedIds(e: RaceEngine): Set<Int> = e.playerTouched


private fun DrawScope.drawKart(r: Racer, head: ImageBitmap, x: Float, y: Float, s: Float, isPlayer: Boolean, t: Float) {
    val body = if (isPlayer) LcfcBlue else BenGreen
    rotate(r.spinAngle, Offset(x, y)) {
        // Shadow, wheels, body.
        drawOval(Color(0x55000000), Offset(x - s * 0.9f, y - s * 1.1f + 6f), Size(s * 1.8f, s * 2.4f))
        for (dx in floatArrayOf(-1f, 1f)) for (dy in floatArrayOf(-0.75f, 0.75f)) {
            drawRoundRect(Color(0xFF111111), Offset(x + dx * s * 0.78f - s * 0.18f, y + dy * s - s * 0.3f), Size(s * 0.36f, s * 0.6f), CornerRadius(4f))
        }
        drawRoundRect(body, Offset(x - s * 0.7f, y - s * 1.15f), Size(s * 1.4f, s * 2.3f), CornerRadius(s * 0.45f))
        drawRoundRect(Color(0x33FFFFFF), Offset(x - s * 0.5f, y - s * 1.05f), Size(s * 0.3f, s * 1.9f), CornerRadius(s * 0.15f))
        // Number plate.
        drawRoundRect(Color.White, Offset(x - s * 0.35f, y + s * 0.72f), Size(s * 0.7f, s * 0.32f), CornerRadius(4f))
        // Driver's head.
        val hs = s * 1.35f
        val clip = Path().apply { addOval(androidx.compose.ui.geometry.Rect(Offset(x, y - s * 0.15f), hs / 2f)) }
        clipPath(clip) {
            drawImage(head, dstOffset = IntOffset((x - hs / 2).toInt(), (y - s * 0.15f - hs / 2).toInt()), dstSize = IntSize(hs.toInt(), hs.toInt()))
        }
    }
    // Boost flames.
    if (r.boostT > 0f) {
        val f = 0.7f + 0.3f * sin(t * 40f)
        for (dx in floatArrayOf(-0.35f, 0.35f)) {
            val p = Path().apply {
                moveTo(x + dx * s - s * 0.15f, y + s * 1.15f); lineTo(x + dx * s, y + s * (1.15f + 0.9f * f)); lineTo(x + dx * s + s * 0.15f, y + s * 1.15f); close()
            }
            drawPath(p, Brush.verticalGradient(listOf(Color(0xFFFFEB3B), Color(0xFFFF5722), Color.Transparent), startY = y + s, endY = y + s * 2.2f))
        }
    }
}
