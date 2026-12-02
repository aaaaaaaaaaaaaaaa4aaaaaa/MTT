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
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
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
import com.charlietaff.mytalkingtaff.game.NightPhase
import com.charlietaff.mytalkingtaff.game.NightSession
import com.charlietaff.mytalkingtaff.night.NightConfig
import com.charlietaff.mytalkingtaff.night.NightEngine
import com.charlietaff.mytalkingtaff.night.NightLength
import com.charlietaff.mytalkingtaff.night.Room
import com.charlietaff.mytalkingtaff.ui.Pill
import com.charlietaff.mytalkingtaff.ui.theme.TaffColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

private val Grey = ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })

/** "Five Nights at Taff's": a compressed night shift in the security booth. */
@Composable
fun NightScreen(vm: TaffViewModel) {
    val s = vm.night
    DisposableEffect(Unit) {
        s.setScreenVisible(true)
        onDispose { s.setScreenVisible(false) }
    }
    val charlie = ImageBitmap.imageResource(R.drawable.taff_front)
    val paint = remember { Paint().apply { isAntiAlias = true; textAlign = Paint.Align.CENTER; typeface = Typeface.MONOSPACE } }
    Box(Modifier.fillMaxSize().background(Color(0xFF020305))) {
        when (s.phase) {
            NightPhase.MENU -> NightMenu(s)
            NightPhase.INTRO -> NightIntro(s)
            NightPhase.PLAYING, NightPhase.SCARE -> NightPlay(s, charlie, paint)
            NightPhase.DEAD -> NightEnd(s, won = false)
            NightPhase.WON -> NightEnd(s, won = true)
        }
    }
}

@Composable
private fun NightMenu(s: NightSession) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("FIVE NIGHTS AT TAFF'S", color = Color(0xFFFF5252), fontWeight = FontWeight.Black, fontSize = 24.sp)
        Text(
            "Survive the night shift from midnight to 6 AM. Charlie wanders the building towards your door. Watch the cameras, " +
                "close the shutter when he's in the hallway, shine the flash to scare him off, and ping a camera to lure him away. " +
                "Everything costs Root Juice, and if it hits zero you're in the dark.",
            color = TaffColors.Muted, fontSize = 13.sp,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            NightLength.entries.forEach { l -> Pill(l.label, color = if (s.length == l) TaffColors.Blue else TaffColors.PanelHigh) { s.length = l } }
        }
        Text("Nights survived: ${s.bestNight()}/5", color = TaffColors.Gold, fontWeight = FontWeight.Bold, fontSize = 13.sp)
        (1..5).forEach { n ->
            val ok = s.unlocked(n)
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(if (ok) Color(0xFF1A0D12) else Color(0xFF0D0D12))
                    .clickable(enabled = ok) { s.start(n) }.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Night $n", color = if (ok) Color.White else Color(0xFF66666F), fontWeight = FontWeight.Black, fontSize = 17.sp)
                    Text(
                        listOf("Charlie is just getting started.", "He's getting restless.", "He knows the building now.", "Don't blink.", "Root access. No mercy.")[n - 1],
                        color = Color(0xFF9AA0B0), fontSize = 11.sp,
                    )
                }
                Text(if (s.bestNight() >= n) "✓ SURVIVED" else if (ok) "▶" else "🔒", color = if (s.bestNight() >= n) TaffColors.Kali else Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            }
        }
    }
}

@Composable
private fun NightIntro(s: NightSession) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("NIGHT ${s.cfg.night}", color = Color.White, fontWeight = FontWeight.Black, fontSize = 40.sp, fontFamily = FontFamily.Monospace)
            Text("12:00 AM", color = Color(0xFFFF5252), fontWeight = FontWeight.Bold, fontSize = 22.sp, fontFamily = FontFamily.Monospace)
            Text("Charlie's building. Your shift.", color = TaffColors.Muted, fontSize = 12.sp)
        }
    }
}

@Composable
private fun NightPlay(s: NightSession, charlie: ImageBitmap, paint: Paint) {
    val e = s.engine ?: return
    val scaring = s.phase == NightPhase.SCARE
    // Top status refreshes a few times a second; the feed redraws every frame.
    @Suppress("UNUSED_VARIABLE") val hudTick = s.version / 6
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("${e.clockLabel}  ·  Night ${s.cfg.night}", color = Color.White, fontWeight = FontWeight.Black, fontSize = 18.sp, fontFamily = FontFamily.Monospace)
                Text("ROOT JUICE ${e.power.toInt()}%", color = if (e.power < 20f) Color(0xFFFF5252) else TaffColors.Kali, fontSize = 12.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
            }
            val usage = (e.drainRate * e.cfg.timeScale / NightEngine.BASE_DRAIN).toInt().coerceIn(1, 9)
            Text("▮".repeat(min(usage, 9)), color = Color(0xFFFFB74D), fontFamily = FontFamily.Monospace, fontSize = 14.sp)
        }
        Box(Modifier.fillMaxWidth().height(6.dp).background(Color(0xFF14171F))) {
            Box(Modifier.fillMaxWidth((e.power / 100f).coerceIn(0f, 1f)).height(6.dp).background(if (e.power < 20f) Color(0xFFFF5252) else TaffColors.Kali))
        }
        Box(Modifier.fillMaxWidth().weight(1f)) {
            Canvas(Modifier.fillMaxSize()) {
                s.version
                if (scaring) drawJumpscare(s, charlie, paint)
                else if (e.monitorOpen && !e.blackout) drawCamera(e, s, charlie, paint)
                else drawOffice(e, s, charlie, paint)
            }
        }
        if (!scaring) NightControls(s, e)
    }
}

@Composable
private fun NightControls(s: NightSession, e: NightEngine) {
    Column(Modifier.fillMaxWidth().background(Color(0xFF0A0C12)).padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (e.monitorOpen) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                (1..4).forEach { c ->
                    Pill("CAM $c", Modifier.weight(1f), color = if (e.camera == c) Color(0xFF00695C) else TaffColors.PanelHigh) { s.selectCamera(c) }
                }
                Pill(
                    if (e.pingCooldown > 0f) "📣 ${e.pingCooldown.toInt() + 1}s" else "📣 Ping",
                    Modifier.weight(1.1f), color = Color(0xFF6A1B9A), enabled = e.pingCooldown <= 0f && e.power >= NightEngine.PING_COST,
                ) { s.ping() }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            Pill(if (e.monitorOpen) "📹 Close" else "📹 Cameras", Modifier.weight(1f), color = if (e.monitorOpen) Color(0xFF00695C) else TaffColors.PanelHigh) { s.toggleMonitor() }
            Pill(if (e.shutterClosed) "🚪 CLOSED" else "🚪 Shutter", Modifier.weight(1f), color = if (e.shutterClosed) Color(0xFFB71C1C) else TaffColors.PanelHigh) { s.toggleShutter() }
            HoldPill("💡 Flash (hold)", Modifier.weight(1.2f), active = e.flashOn) { s.setFlash(it) }
        }
    }
}

@Composable
private fun HoldPill(label: String, modifier: Modifier, active: Boolean, onHold: (Boolean) -> Unit) {
    var down by remember { mutableStateOf(false) }
    Box(
        modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (active || down) Color(0xFFFFD54F) else TaffColors.PanelHigh)
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val ev = awaitPointerEvent()
                        val p = ev.changes.any { it.pressed }
                        if (p != down) { down = p; onHold(p) }
                        ev.changes.forEach { it.consume() }
                    }
                }
            }
            .padding(vertical = 11.dp),
        contentAlignment = Alignment.Center,
    ) { Text(label, color = if (active || down) Color.Black else Color.White, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, textAlign = TextAlign.Center) }
}

@Composable
private fun NightEnd(s: NightSession, won: Boolean) {
    val r = s.result ?: return
    Column(
        Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically),
    ) {
        Text(if (won) "6:00 AM" else "YOU GOT CAUGHT", color = if (won) TaffColors.Gold else Color(0xFFFF5252), fontWeight = FontWeight.Black, fontSize = 34.sp, fontFamily = FontFamily.Monospace)
        Text(
            if (won) "Night ${r.night} survived with ${r.powerLeft}% Root Juice left." + if (r.firstClear) "  First time!" else ""
            else "Night ${r.night}, ${if (r.hour == 0) "12 AM" else "${r.hour} AM"}. " + if (r.cause == "blackout") "The power ran out." else "The door was open.",
            color = Color.White, fontSize = 15.sp, textAlign = TextAlign.Center,
        )
        if (r.coins > 0) Text("+${r.coins} Fox Coins", color = TaffColors.Gold, fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (won && r.night < 5) Pill("Night ${r.night + 1} ▶", color = TaffColors.Kali, textColor = Color.Black) { s.start(r.night + 1) }
            Pill(if (won) "Replay" else "Try again", color = if (won) TaffColors.PanelHigh else TaffColors.Kali, textColor = if (won) Color.White else Color.Black) { s.start(r.night) }
            Pill("Nights") { s.backToMenu() }
        }
    }
}

// ---------------------------------------------------------------- drawing

private fun DrawScope.noise(rnd: Random, amount: Float, color: Color = Color.White) {
    val n = (60 + amount * 220).toInt()
    repeat(n) {
        drawRect(color.copy(alpha = 0.05f + rnd.nextFloat() * 0.18f * (0.4f + amount)), Offset(rnd.nextFloat() * size.width, rnd.nextFloat() * size.height), Size(2f + rnd.nextFloat() * 14f, 1.5f))
    }
}

private fun DrawScope.scanlines(alpha: Float) {
    var y = 0f
    while (y < size.height) { drawRect(Color.Black.copy(alpha = alpha), Offset(0f, y), Size(size.width, 1.5f)); y += 4f }
}

private fun DrawScope.vignette(strength: Float) {
    drawRect(
        Brush.radialGradient(listOf(Color.Transparent, Color.Black.copy(alpha = strength)), center = center, radius = size.maxDimension * 0.75f),
        size = size,
    )
}

private fun DrawScope.charlieAt(bmp: ImageBitmap, cx: Float, bottom: Float, h: Float, tint: Color?, alpha: Float, sway: Float) {
    val w = h * bmp.width / bmp.height
    val left = cx - w / 2f + sway
    drawImage(bmp, dstOffset = IntOffset(left.toInt(), (bottom - h).toInt()), dstSize = IntSize(w.toInt(), h.toInt()), alpha = alpha, colorFilter = if (tint != null) Grey else null)
    if (tint != null) drawRect(tint.copy(alpha = 0.18f * alpha), Offset(left, bottom - h), Size(w, h))
    // Glowing eyes (anchors from the front render).
    val ey = bottom - h + h * 0.257f
    for (ex in floatArrayOf(0.413f, 0.533f)) {
        val c = Offset(left + w * ex, ey)
        drawCircle(Brush.radialGradient(listOf(Color(0xFFFF5252), Color.Transparent), center = c, radius = h * 0.07f), h * 0.07f, c)
        drawCircle(Color.White, h * 0.012f, c)
    }
}

private fun DrawScope.drawOffice(e: NightEngine, s: NightSession, charlie: ImageBitmap, paint: Paint) {
    val rnd = Random((e.t * 24f).toInt())
    drawRect(Brush.verticalGradient(listOf(Color(0xFF07080D), Color(0xFF12141C))), size = size)
    val doorW = size.width * 0.5f; val doorH = size.height * 0.68f
    val dl = (size.width - doorW) / 2f; val dt = size.height * 0.08f
    // Hallway beyond the door.
    val lit = e.flashOn && !e.blackout
    drawRect(if (lit) Brush.verticalGradient(listOf(Color(0xFF4A4630), Color(0xFF1B1A12))) else Brush.verticalGradient(listOf(Color(0xFF050608), Color(0xFF0B0C10))), Offset(dl, dt), Size(doorW, doorH))
    val vp = Offset(size.width / 2f, dt + doorH * 0.45f)
    for (i in 0..6) { // perspective lines
        val x = dl + doorW * i / 6f
        drawLine(Color.White.copy(alpha = if (lit) 0.14f else 0.04f), Offset(x, dt + doorH), vp, 2f)
    }
    if (e.charlie == Room.HALL) {
        if (lit) {
            charlieAt(charlie, size.width / 2f, dt + doorH, doorH * 0.78f, null, 1f, sin(e.t * 3f) * 3f)
        } else if (e.cfg.night <= 2) {
            // Early nights give a faint tell: eyes in the dark.
            val a = 0.25f + 0.2f * sin(e.t * 6f)
            for (dx in floatArrayOf(-0.03f, 0.03f)) drawCircle(Color(0xFFFF5252).copy(alpha = a), 5f, Offset(size.width / 2f + dx * size.width, vp.y))
        }
    }
    // Door frame.
    drawRect(Color(0xFF1C2030), Offset(dl - 14f, dt - 14f), Size(doorW + 28f, 14f))
    drawRect(Color(0xFF1C2030), Offset(dl - 14f, dt), Size(14f, doorH))
    drawRect(Color(0xFF1C2030), Offset(dl + doorW, dt), Size(14f, doorH))
    // Shutter.
    val sh = doorH * s.shutterAnim
    if (sh > 2f) {
        drawRect(Color(0xFF2A2F40), Offset(dl, dt), Size(doorW, sh))
        var y = dt
        while (y < dt + sh) { drawRect(Color(0xFF3A4054), Offset(dl, y), Size(doorW, 3f)); y += 16f }
        drawRect(Color(0xFFFF5252).copy(alpha = 0.7f), Offset(dl, dt + sh - 6f), Size(doorW, 6f))
    }
    // Desk, monitor glow and fan.
    drawRect(Brush.verticalGradient(listOf(Color(0xFF14161E), Color(0xFF06070A))), Offset(0f, size.height * 0.80f), Size(size.width, size.height * 0.2f))
    drawRoundRect(Color(0xFF0B1A12), Offset(size.width * 0.06f, size.height * 0.84f), Size(size.width * 0.28f, size.height * 0.12f), CornerRadius(8f))
    drawRoundRect(Color(0xFF00FF88).copy(alpha = 0.15f + 0.1f * sin(e.t * 2f)), Offset(size.width * 0.07f, size.height * 0.85f), Size(size.width * 0.26f, size.height * 0.10f), CornerRadius(6f))
    val fc = Offset(size.width * 0.86f, size.height * 0.88f)
    rotate(e.t * 540f, fc) { for (k in 0 until 3) rotate(120f * k, fc) { drawRect(Color(0xFF2B3040), Offset(fc.x - 4f, fc.y - size.height * 0.05f), Size(8f, size.height * 0.05f)) } }
    drawCircle(Color(0xFF3A4054), 6f, fc)
    // Flash light cone.
    if (lit) drawRect(Brush.radialGradient(listOf(Color(0x55FFF3C0), Color.Transparent), center = Offset(size.width / 2f, dt + doorH * 0.5f), radius = size.width * 0.7f), size = size)
    if (s.flicker > 0f && rnd.nextFloat() < 0.5f) drawRect(Color.White.copy(alpha = 0.05f * s.flicker), size = size)
    if (e.blackout) {
        drawRect(Color.Black.copy(alpha = 0.93f), size = size)
        // His eyes creep closer in the dark.
        val k = (s.blackoutT / 8f).coerceIn(0f, 1f)
        val r = 4f + 26f * k
        val flick = if (rnd.nextFloat() < 0.15f) 0f else 1f
        for (dx in floatArrayOf(-0.05f - 0.04f * k, 0.05f + 0.04f * k)) {
            val c = Offset(size.width / 2f + dx * size.width, size.height * 0.4f)
            drawCircle(Color(0xFFFF1744).copy(alpha = (0.4f + 0.5f * k) * flick), r, c)
        }
    }
    scanlines(0.10f)
    vignette(0.6f)
    if (s.staticBurst > 0f) noise(rnd, s.staticBurst)
    // Hints.
    paint.typeface = Typeface.MONOSPACE; paint.textSize = size.width * 0.032f; paint.color = 0x88FFFFFF.toInt()
    drawContext.canvas.nativeCanvas.drawText(
        when {
            e.blackout -> "POWER OUT"
            e.charlie == Room.HALL && lit -> "HE'S IN THE HALL"
            else -> "Listen for footsteps."
        }, size.width / 2f, size.height * 0.97f, paint,
    )
}

private fun DrawScope.drawCamera(e: NightEngine, s: NightSession, charlie: ImageBitmap, paint: Paint) {
    val room = Room.forCam(e.camera)
    val rnd = Random((e.t * 18f).toInt() + e.camera * 99)
    val w = size.width; val h = size.height
    drawRect(Color(0xFF0A120E), size = size)
    when (room) {
        Room.DEN -> {
            drawRect(Color(0xFF16221C), Offset(0f, h * 0.62f), Size(w, h * 0.38f)) // floor
            drawRoundRect(Color(0xFF1F3329), Offset(w * 0.05f, h * 0.5f), Size(w * 0.4f, h * 0.18f), CornerRadius(12f)) // couch
            drawRect(Color(0xFF0D1A14), Offset(w * 0.58f, h * 0.30f), Size(w * 0.34f, h * 0.22f)) // desk + PC
            for (i in 0 until 5) drawRect(Color(0xFF00FF88).copy(alpha = 0.25f + 0.2f * sin(e.t * 3f + i)), Offset(w * 0.6f, h * 0.32f + i * h * 0.035f), Size(w * (0.12f + 0.04f * ((i * 7) % 4)), 4f))
            drawRect(Color(0xFFFF9800).copy(alpha = 0.5f), Offset(w * 0.08f, h * 0.18f), Size(w * 0.16f, h * 0.2f)) // fox poster
        }
        Room.SERVER -> {
            for (i in 0 until 4) {
                val x = w * (0.08f + i * 0.23f)
                drawRect(Color(0xFF111A17), Offset(x, h * 0.1f), Size(w * 0.18f, h * 0.78f))
                for (j in 0 until 10) drawCircle(if ((i + j + (e.t * 2f).toInt()) % 3 == 0) Color(0xFF00FF88) else Color(0xFFFF5252).copy(alpha = 0.7f), 4f, Offset(x + w * 0.04f + (j % 2) * w * 0.08f, h * 0.15f + j * h * 0.07f))
            }
        }
        Room.SCREENING -> {
            drawRect(Color(0xFF241A3A), Offset(w * 0.18f, h * 0.08f), Size(w * 0.64f, h * 0.32f)) // screen
            drawRect(Color.White.copy(alpha = 0.10f + 0.06f * sin(e.t * 9f)), Offset(w * 0.18f, h * 0.08f), Size(w * 0.64f, h * 0.32f))
            for (r in 0 until 3) for (c in 0 until 6) drawRoundRect(Color(0xFF3A2A2A), Offset(w * (0.08f + c * 0.15f), h * (0.55f + r * 0.13f)), Size(w * 0.11f, h * 0.09f), CornerRadius(8f))
            val rc = Offset(w * 0.88f, h * 0.2f)
            rotate(e.t * 180f, rc) { drawCircle(Color(0xFFFFD54F).copy(alpha = 0.55f), w * 0.07f, rc, style = Stroke(5f)); for (k in 0 until 4) rotate(90f * k, rc) { drawLine(Color(0xFFFFD54F).copy(alpha = 0.6f), rc, Offset(rc.x, rc.y - w * 0.06f), 4f) } }
        }
        Room.TUNNEL -> {
            val vp = Offset(w / 2f, h * 0.45f)
            for (i in 0..5) {
                drawLine(Color(0xFF2A3A33), Offset(w * i / 5f, h), vp, 3f)
                drawLine(Color(0xFF2A3A33), Offset(w * i / 5f, 0f), vp, 3f)
            }
            for (k in 1..4) { val f = k / 5f; drawRect(Color(0xFFFFF59D).copy(alpha = 0.10f + 0.05f * sin(e.t * 4f + k)), Offset(w * (0.5f - 0.3f * (1f - f)), h * (0.1f + 0.35f * f)), Size(w * 0.6f * (1f - f), 6f)) }
            drawRect(Color(0xFF0B3BAA).copy(alpha = 0.5f), Offset(w * 0.14f, h * 0.22f), Size(w * 0.05f, h * 0.4f)) // scarf on the wall
        }
        else -> {}
    }
    // Charlie, with a room-specific cue.
    if (e.charlie == room) {
        val spot = when (room) {
            Room.DEN -> 0.30f; Room.SERVER -> 0.50f; Room.SCREENING -> 0.55f; else -> 0.52f
        }
        charlieAt(charlie, w * spot, h * 0.92f, h * (if (room == Room.TUNNEL) 0.42f else 0.58f), Color(0xFF00FF88), if (rnd.nextFloat() < 0.07f) 0.5f else 0.92f, sin(e.t * 1.5f) * 6f)
        when (room) {
            Room.SERVER -> drawRect(Color(0xFFFF1744).copy(alpha = 0.5f), Offset(w * (spot - 0.08f), h * 0.92f - h * 0.58f + h * 0.14f), Size(w * 0.16f, 6f)) // visor glow
            Room.TUNNEL -> if ((e.t * 6f).toInt() % 2 == 0) drawRect(Color(0xFF2E6BFF).copy(alpha = 0.5f), Offset(w * spot - w * 0.1f, h * 0.55f), Size(w * 0.2f, 10f)) // scarf flash
            else -> {}
        }
    }
    drawRect(Color(0x2200FF55), size = size)
    scanlines(0.16f)
    noise(rnd, 0.1f + s.staticBurst, Color(0xFFB9FFD9))
    if (s.staticBurst > 0.4f) repeat(4) { drawRect(Color.White.copy(alpha = 0.15f), Offset(0f, rnd.nextFloat() * h), Size(w, 3f + rnd.nextFloat() * 12f)) }
    vignette(0.75f)
    paint.typeface = Typeface.MONOSPACE
    paint.textAlign = Paint.Align.LEFT; paint.textSize = w * 0.04f; paint.color = 0xCCB9FFD9.toInt()
    val nc = drawContext.canvas.nativeCanvas
    nc.drawText(room.label, 14f, h - 16f, paint)
    nc.drawText("${if (e.hour == 0) 12 else e.hour}:${"%02d".format(((e.t / e.cfg.length.hourSeconds) % 1f * 60f).toInt())} AM", 14f, w * 0.06f, paint)
    paint.textAlign = Paint.Align.CENTER
    if ((e.t * 2f).toInt() % 2 == 0) drawCircle(Color(0xFFFF1744), 7f, Offset(w - 22f, 24f))
}

private fun DrawScope.drawJumpscare(s: NightSession, charlie: ImageBitmap, paint: Paint) {
    val rnd = Random((s.scareT * 90f).toInt())
    val p = (s.scareT / NightSession.SCARE_SECONDS).coerceIn(0f, 1f)
    drawRect(Color.Black, size = size)
    val grow = (p / 0.22f).coerceIn(0f, 1f)
    // Fast zoom in with a little overshoot, then hold.
    val sc = 0.5f + 2.6f * (1f - (1f - grow) * (1f - grow)) + 0.35f * sin(grow * PI.toFloat()) * (1f - grow)
    val squash = 1f + 0.22f * sin(p * 60f) * (1f - p)
    val shake = 34f * (1f - p * 0.6f)
    val bh = size.height * 0.62f * sc
    val bw = bh * charlie.width / charlie.height
    translate((rnd.nextFloat() - 0.5f) * shake, (rnd.nextFloat() - 0.5f) * shake) {
        scale(1f / squash, squash, pivot = Offset(size.width / 2f, size.height * 0.9f)) {
            drawImage(charlie, dstOffset = IntOffset((size.width / 2f - bw / 2f).toInt(), (size.height * 0.95f - bh).toInt()), dstSize = IntSize(bw.toInt(), bh.toInt()))
            for (ex in floatArrayOf(0.413f, 0.533f)) {
                val c = Offset(size.width / 2f - bw / 2f + bw * ex, size.height * 0.95f - bh + bh * 0.257f)
                drawCircle(Brush.radialGradient(listOf(Color(0xFFFF1744), Color.Transparent), center = c, radius = bh * 0.12f), bh * 0.12f, c)
            }
        }
    }
    if (p < 0.3f) drawRect(Color(0xFFFF1744).copy(alpha = 0.5f * (1f - p / 0.3f)), size = size)
    noise(rnd, 1f)
    scanlines(0.2f)
    if (p > 0.45f) {
        paint.typeface = Typeface.DEFAULT_BOLD; paint.color = android.graphics.Color.WHITE; paint.textAlign = Paint.Align.CENTER
        paint.textSize = size.width * 0.12f
        drawContext.canvas.nativeCanvas.drawText("CHAT SH*T, GET CAUGHT", size.width / 2f, size.height * 0.15f, paint)
    }
}
