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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.nativeCanvas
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
import com.charlietaff.mytalkingtaff.dash.DashEngine
import com.charlietaff.mytalkingtaff.dash.DashLevel
import com.charlietaff.mytalkingtaff.dash.DashLevels
import com.charlietaff.mytalkingtaff.dash.DashMode
import com.charlietaff.mytalkingtaff.game.DashPhase
import com.charlietaff.mytalkingtaff.game.DashSession
import com.charlietaff.mytalkingtaff.ui.Pill
import com.charlietaff.mytalkingtaff.ui.theme.TaffColors
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/** "Taff Dash": five rhythm side-scroller levels. Tap to jump, hold to fly, tap in mid-air on orbs. */
@Composable
fun DashScreen(vm: TaffViewModel) {
    val s = vm.dash
    DisposableEffect(Unit) {
        s.setScreenVisible(true)
        onDispose { s.setScreenVisible(false) }
    }
    val head = ImageBitmap.imageResource(R.drawable.taff_head)
    val paint = remember { Paint().apply { isAntiAlias = true; textAlign = Paint.Align.CENTER } }
    Box(Modifier.fillMaxSize().background(Color(0xFF05070F))) {
        when (s.phase) {
            DashPhase.MENU -> DashMenu(s)
            DashPhase.PLAYING -> DashPlay(s, head, paint)
            DashPhase.WON -> DashWon(s)
        }
    }
}

@Composable
private fun DashMenu(s: DashSession) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("TAFF DASH", color = Color.White, fontWeight = FontWeight.Black, fontSize = 28.sp)
        Text(
            "Tap to jump over spikes and pits. Hold to keep hopping, and hold to fly in the ship sections. Tap in mid-air on a yellow orb for a boost. " +
                "Hit a spike or a wall and you restart instantly. Cleared ${s.clearedCount()}/5.",
            color = TaffColors.Muted, fontSize = 13.sp,
        )
        DashLevels.all.forEach { l ->
            val best = s.best(l.id)
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                    .background(Brush.horizontalGradient(listOf(Color(l.theme.skyTop), Color(l.theme.skyBottom))))
                    .clickable { s.start(l.id) }.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(40.dp).clip(CircleShape).background(Color(0x66000000)), contentAlignment = Alignment.Center) {
                    Text("${l.id}", color = Color.White, fontWeight = FontWeight.Black, fontSize = 18.sp)
                }
                Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
                    Text(l.name, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    Text(l.blurb, color = Color(0xCCFFFFFF), fontSize = 11.sp)
                    Text("${l.bpm} BPM · ${"%.0f".format(l.seconds)} s", color = Color(0x99FFFFFF), fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(if (best >= 100) "CLEAR" else "$best%", color = if (best >= 100) TaffColors.Gold else Color.White, fontWeight = FontWeight.Black, fontSize = 16.sp)
                    val att = s.attemptsBest(l.id)
                    if (att > 0) Text("best: $att att", color = Color(0xCCFFFFFF), fontSize = 10.sp)
                }
            }
        }
    }
}

@Composable
private fun DashPlay(s: DashSession, head: ImageBitmap, paint: Paint) {
    val e = s.engine ?: return
    val lv = s.level ?: return
    Box(Modifier.fillMaxSize()) {
        Canvas(
            Modifier.fillMaxSize().pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val ev = awaitPointerEvent()
                        s.held = ev.changes.any { it.pressed }
                        ev.changes.forEach { it.consume() }
                    }
                }
            },
        ) {
            s.version
            drawDash(e, lv, s, head, paint)
        }
        // Progress bar + counters.
        Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(lv.name, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp, modifier = Modifier.weight(1f))
                Pill("✕") { s.backToMenu() }
            }
            Box(Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)).background(Color(0x55000000))) {
                Box(Modifier.fillMaxWidth(e.percent / 100f).height(8.dp).background(Color(lv.theme.accent)))
            }
        }
    }
}

@Composable
private fun DashWon(s: DashSession) {
    val r = s.result ?: return
    val lv = DashLevels.byId(r.levelId)
    Column(
        Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically),
    ) {
        Text("LEVEL COMPLETE", color = TaffColors.Gold, fontWeight = FontWeight.Black, fontSize = 26.sp)
        Text(lv.name, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
        Text("${r.attempts} attempt${if (r.attempts == 1) "" else "s"}" + if (r.flawless) "  ★ FLAWLESS" else "", color = Color.White, fontSize = 18.sp, fontFamily = FontFamily.Monospace)
        Text("🦊 ${r.coinsPicked}/${r.totalCoinsInLevel} coins   +${r.reward} Fox Coins" + if (r.firstClear) "   (first clear!)" else "", color = TaffColors.Muted, fontSize = 13.sp, textAlign = TextAlign.Center)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (r.levelId < DashLevels.all.size) Pill("Next level ▶", color = TaffColors.Kali, textColor = Color.Black) { s.start(r.levelId + 1) }
            Pill("Replay") { s.start(r.levelId) }
            Pill("Levels") { s.backToMenu() }
        }
    }
}

// ---------------------------------------------------------------- drawing

private fun DrawScope.drawDash(e: DashEngine, lv: DashLevel, s: DashSession, head: ImageBitmap, paint: Paint) {
    val th = lv.theme
    val ppt = size.height / 10f
    val floorY = size.height * 0.80f
    val camX = e.x - 3.4f
    fun sx(wx: Float) = (wx - camX) * ppt
    fun sy(wy: Float) = floorY - wy * ppt

    val phase = (e.t * lv.bpm / 60f) % 1f
    val beat = (1f - phase).let { it * it * it }
    val zoom = 1f + beat * 0.018f + s.zoomPulse
    val shake = if (s.shakeT > 0f) s.shakeT * 18f else 0f
    val rnd = Random((e.t * 60f).toInt())

    drawRect(Brush.verticalGradient(listOf(Color(th.skyTop), Color(th.skyBottom))), size = size)
    translate((rnd.nextFloat() - 0.5f) * shake, (rnd.nextFloat() - 0.5f) * shake) {
        scale(zoom, zoom, pivot = Offset(size.width * 0.3f, floorY)) {
            drawBackdrop(lv, e, ppt, floorY, camX, beat, rnd)

            // Ceilings (ship corridors).
            for (c in lv.ceilings) {
                val x0 = sx(c.x0); val x1 = sx(c.x1)
                if (x1 < -50f || x0 > size.width + 50f) continue
                drawRect(Color(th.floor), Offset(x0, 0f), Size(x1 - x0, sy(DashEngine.CEIL)))
                drawRect(Color(th.floorLine), Offset(x0, sy(DashEngine.CEIL) - 3f), Size(x1 - x0, 3f))
            }
            // Floor with gaps.
            var fx = camX - 6f
            val edges = lv.gaps.sortedBy { it.x0 }
            var cursor = camX - 6f
            val endX = camX + size.width / ppt + 6f
            for (g in edges + com.charlietaff.mytalkingtaff.dash.Gap(endX + 1f, endX + 2f)) {
                val a = max(cursor, camX - 6f); val b = min(g.x0, endX)
                if (b > a) {
                    drawRect(Color(th.floor), Offset(sx(a), floorY), Size((b - a) * ppt, size.height - floorY))
                    drawRect(Color(th.floorLine), Offset(sx(a), floorY), Size((b - a) * ppt, 4f))
                }
                cursor = g.x1
            }
            // Blocks.
            for (b in lv.blocks) {
                if (b.x + b.w < camX - 1f || b.x > endX) continue
                val tl = Offset(sx(b.x), sy(b.y + b.h))
                drawRoundRect(Color(th.block), tl, Size(b.w * ppt, b.h * ppt), CornerRadius(5f))
                drawRoundRect(Color(th.accent), tl, Size(b.w * ppt, b.h * ppt), CornerRadius(5f), style = Stroke(3f))
            }
            // Movers.
            for (m in lv.movers) {
                if (m.x + m.w < camX - 1f || m.x > endX) continue
                val top = m.top(e.t)
                val tl = Offset(sx(m.x), sy(top))
                drawRoundRect(Color(th.accent), tl, Size(m.w * ppt, DashEngine.MOVER_H * ppt), CornerRadius(8f))
                drawRoundRect(Color(0x55FFFFFF), tl, Size(m.w * ppt, 5f), CornerRadius(4f))
            }
            // Spikes.
            for (sp in lv.spikes) {
                if (sp.x < camX - 1f) continue
                if (sp.x > endX) break
                val x = sx(sp.x); val yb = sy(sp.y)
                val p = Path().apply { moveTo(x + 2f, yb); lineTo(x + ppt / 2f, yb - ppt * 0.95f); lineTo(x + ppt - 2f, yb); close() }
                drawPath(p, Color(th.spike))
                drawPath(p, Color(th.accent), style = Stroke(2.5f))
                if (th.kind == "reel") { drawCircle(Color(0xFF12081F), 3.5f, Offset(x + ppt * 0.3f, yb - ppt * 0.12f)); drawCircle(Color(0xFF12081F), 3.5f, Offset(x + ppt * 0.7f, yb - ppt * 0.12f)) }
            }
            // Orbs, coins, portals.
            for ((i, o) in lv.orbs.withIndex()) {
                if (o.x < camX - 2f || o.x > endX) continue
                val used = e.orbMask and (1L shl i) != 0L
                val c = Offset(sx(o.x + 0.5f), sy(o.y + 0.5f))
                val r = ppt * (0.32f + 0.06f * beat)
                drawCircle(Color(0xFFFFEB3B).copy(alpha = if (used) 0.27f else 1f), r, c)
                drawCircle(Color(0x88FFFFFF), r * 1.5f, c, style = Stroke(3f))
            }
            paint.textSize = ppt * 0.8f
            paint.typeface = Typeface.DEFAULT
            for ((i, c) in lv.coins.withIndex()) {
                if (e.coinsPending(i) || c.x < camX - 2f || c.x > endX) continue
                drawContext.canvas.nativeCanvas.drawText("🦊", sx(c.x + 0.5f), sy(c.y) - ppt * 0.1f + sin(e.t * 5f + i) * 4f, paint)
            }
            for (p in lv.speedPortals) {
                if (p.x < camX - 2f || p.x > endX) continue
                val c = Offset(sx(p.x), sy(2.5f))
                val col = if (p.mult > 1f) Color(0xFFFF9100) else Color(0xFF40C4FF)
                drawOval(col.copy(alpha = 0.55f), Offset(c.x - ppt * 0.35f, c.y - ppt * 2.5f), Size(ppt * 0.7f, ppt * 5f))
                drawOval(col, Offset(c.x - ppt * 0.35f, c.y - ppt * 2.5f), Size(ppt * 0.7f, ppt * 5f), style = Stroke(4f))
            }
            for (p in lv.modePortals) {
                if (p.x < camX - 2f || p.x > endX) continue
                val c = Offset(sx(p.x), sy(3.5f))
                val col = if (p.mode == DashMode.SHIP) Color(0xFFE040FB) else Color(0xFF69F0AE)
                drawOval(col.copy(alpha = 0.5f), Offset(c.x - ppt * 0.4f, c.y - ppt * 3.8f), Size(ppt * 0.8f, ppt * 7.6f))
                drawOval(col, Offset(c.x - ppt * 0.4f, c.y - ppt * 3.8f), Size(ppt * 0.8f, ppt * 7.6f), style = Stroke(4f))
            }
            // Finish line.
            val fin = sx(lv.length)
            if (fin < size.width + 50f) {
                drawRect(Color.White, Offset(fin, 0f), Size(6f, size.height))
                for (i in 0 until 14) drawRect(if (i % 2 == 0) Color.Black else Color.White, Offset(fin + 6f, i * size.height / 14f), Size(ppt * 0.5f, size.height / 14f))
            }
            // Particles (trail and bursts) in world space.
            for (p in s.particles) {
                val a = (p.life * 2f).coerceIn(0f, 1f)
                drawCircle(Color(p.color).copy(alpha = a), p.size * ppt, Offset(sx(p.x), sy(p.y)))
            }
            drawPlayer(e, lv, s, ppt, ::sx, ::sy, head)
        }
    }

    // Full-screen flashes and HUD text.
    if (s.deathFlash > 0f) drawRect(Color.White.copy(alpha = s.deathFlash), size = size)
    if (s.flashT > 0f) drawRect(Color(th.accent).copy(alpha = s.flashT * 0.5f), size = size)
    val pc = drawContext.canvas.nativeCanvas
    paint.typeface = Typeface.DEFAULT_BOLD
    paint.color = android.graphics.Color.WHITE
    paint.textAlign = Paint.Align.LEFT
    paint.textSize = ppt * 0.7f
    pc.drawText("${e.percent.toInt()}%", 14f, ppt * 1.9f, paint)
    paint.textSize = ppt * 0.4f
    paint.color = 0xCCFFFFFF.toInt()
    pc.drawText("Attempt ${e.attempt}   best ${s.sessionBest}%", 14f, ppt * 2.5f, paint)
    paint.textAlign = Paint.Align.CENTER
}

private fun DrawScope.drawPlayer(
    e: DashEngine, lv: DashLevel, s: DashSession, ppt: Float,
    sx: (Float) -> Float, sy: (Float) -> Float, head: ImageBitmap,
) {
    val cx = sx(e.x) + ppt * 0.4f
    val cy = sy(e.y) - ppt * 0.4f
    val body = ppt * 0.8f
    val sq = s.squash.value.coerceIn(0.6f, 1.5f)
    val sxs = (2f - sq).coerceIn(0.6f, 1.5f)
    val accent = Color(lv.theme.accent)
    if (e.mode == DashMode.CUBE) {
        scale(sxs, sq, pivot = Offset(cx, cy + body / 2f)) {
            rotate(e.spin, Offset(cx, cy)) {
                // Rim light.
                drawRoundRect(accent.copy(alpha = 0.35f), Offset(cx - body * 0.62f, cy - body * 0.62f), Size(body * 1.24f, body * 1.24f), CornerRadius(body * 0.28f))
                drawRoundRect(Brush.linearGradient(listOf(Color(0xFF2E6BFF), Color(0xFF0B3BAA))), Offset(cx - body / 2f, cy - body / 2f), Size(body, body), CornerRadius(body * 0.22f))
                drawRoundRect(Color.White, Offset(cx - body / 2f, cy - body / 2f), Size(body, body), CornerRadius(body * 0.22f), style = Stroke(3f))
                drawImage(head, dstOffset = IntOffset((cx - body * 0.4f).toInt(), (cy - body * 0.4f).toInt()), dstSize = IntSize((body * 0.8f).toInt(), (body * 0.8f).toInt()))
            }
        }
    } else {
        val tilt = (-e.vy * 3.2f).coerceIn(-28f, 28f)
        rotate(tilt, Offset(cx, cy)) {
            val p = Path().apply {
                moveTo(cx - body * 0.7f, cy + body * 0.3f); lineTo(cx + body * 0.8f, cy + body * 0.05f)
                lineTo(cx + body * 0.4f, cy + body * 0.45f); lineTo(cx - body * 0.5f, cy + body * 0.5f); close()
            }
            drawPath(p, accent.copy(alpha = 0.4f), style = Stroke(10f))
            drawPath(p, Color(0xFF2E6BFF))
            drawPath(p, Color.White, style = Stroke(3f))
            drawImage(head, dstOffset = IntOffset((cx - body * 0.3f).toInt(), (cy - body * 0.55f).toInt()), dstSize = IntSize((body * 0.7f).toInt(), (body * 0.7f).toInt()))
        }
    }
}

/** Per-theme moving backdrops, on a slow parallax. */
private fun DrawScope.drawBackdrop(lv: DashLevel, e: DashEngine, ppt: Float, floorY: Float, camX: Float, beat: Float, rnd: Random) {
    val th = lv.theme
    val acc = Color(th.accent)
    val par = camX * 0.35f
    when (th.kind) {
        "stadium" -> {
            var i = floor(par / 14f).toInt() - 1
            while (i < floor(par / 14f).toInt() + 5) {
                val x = (i * 14f - par) * ppt
                drawRect(Color(0xFF0A1F5C), Offset(x, floorY - ppt * 5f), Size(ppt * 0.5f, ppt * 5f))
                drawRect(Color.White.copy(alpha = 0.35f + 0.25f * beat), Offset(x - ppt * 0.5f, floorY - ppt * 5.6f), Size(ppt * 1.5f, ppt * 0.6f))
                val cone = Path().apply { moveTo(x + ppt * 0.25f, floorY - ppt * 5.3f); lineTo(x - ppt * 2.5f, floorY); lineTo(x + ppt * 3f, floorY); close() }
                drawPath(cone, Color.White.copy(alpha = 0.06f + 0.05f * beat))
                i++
            }
        }
        "dusk" -> {
            var i = floor(par / 3f).toInt() - 1
            while (i < floor(par / 3f).toInt() + 14) {
                val h = 2f + ((i * 37) and 7) * 0.7f
                drawRect(Color(0xFF14183A).copy(alpha = 0.85f), Offset((i * 3f - par) * ppt, floorY - h * ppt), Size(ppt * 2.6f, h * ppt))
                i++
            }
        }
        "grid" -> {
            var gx = -(par % 2f) * ppt
            while (gx < size.width) { drawLine(acc.copy(alpha = 0.10f), Offset(gx, 0f), Offset(gx, size.height), 2f); gx += 2f * ppt }
            var gy = 0f
            while (gy < size.height) { drawLine(acc.copy(alpha = 0.08f), Offset(0f, gy), Offset(size.width, gy), 2f); gy += 2f * ppt }
            if (beat > 0.6f && rnd.nextFloat() < 0.6f) { // glitch slices
                repeat(3) { val y = rnd.nextFloat() * size.height; drawRect(acc.copy(alpha = 0.18f), Offset(rnd.nextFloat() * 40f, y), Size(size.width, 4f + rnd.nextFloat() * 10f)) }
            }
        }
        "reel" -> {
            val strip = ppt * 1.1f
            for (band in 0..1) {
                val y = if (band == 0) 0f else size.height - strip
                drawRect(Color(0xFF05020A), Offset(0f, y), Size(size.width, strip))
                var hx = -((par * 1.4f) % 1f) * ppt
                while (hx < size.width) { drawRect(Color(0xFFFFD54F).copy(alpha = 0.7f), Offset(hx, y + strip * 0.3f), Size(ppt * 0.35f, strip * 0.4f)); hx += ppt }
            }
            drawCircle(acc.copy(alpha = 0.10f + 0.06f * beat), ppt * 3f, Offset(size.width * 0.75f, size.height * 0.4f))
            drawCircle(acc.copy(alpha = 0.20f), ppt * 3f, Offset(size.width * 0.75f, size.height * 0.4f), style = Stroke(6f))
        }
        else -> { // root
            var i = 0
            while (i < 22) {
                val x = ((i * 53 + 17) % 100) / 100f * size.width
                val h = ((i * 31) % 60 + 20) / 100f * size.height
                val off = ((e.t * (0.4f + (i % 5) * 0.15f)) % 1f) * size.height
                drawRect(acc.copy(alpha = 0.08f), Offset(x, off - h), Size(ppt * 0.35f, h))
                i++
            }
            if (beat > 0.7f) drawRect(acc.copy(alpha = 0.08f), size = size)
        }
    }
}
