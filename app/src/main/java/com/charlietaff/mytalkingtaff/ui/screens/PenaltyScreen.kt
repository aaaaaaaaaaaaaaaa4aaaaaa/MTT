package com.charlietaff.mytalkingtaff.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.charlietaff.mytalkingtaff.TaffViewModel
import com.charlietaff.mytalkingtaff.audio.Sfx
import com.charlietaff.mytalkingtaff.character.CharacterState
import com.charlietaff.mytalkingtaff.content.TaffLines
import com.charlietaff.mytalkingtaff.device.Buzz
import com.charlietaff.mytalkingtaff.game.Stat
import com.charlietaff.mytalkingtaff.ui.Panel
import com.charlietaff.mytalkingtaff.ui.Pill
import com.charlietaff.mytalkingtaff.ui.theme.TaffColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

private enum class PenMode { SHOOT, SAVE }
private enum class PenPhase { MENU, AIM, FLIGHT, RESULT, SUMMARY }
private enum class Outcome { GOAL, SAVED, MISSED }

/** Goal-space point: x -1..1 post to post, y 0..1 ground to bar. */
private data class GoalPt(val x: Float, val y: Float)

private const val SHOTS = 5

/** "Chat Shit, Get Saved" — penalties vs Taff. */
@Composable
fun PenaltyScreen(vm: TaffViewModel) {
    val player by vm.player.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()

    var mode by remember { mutableStateOf(PenMode.SHOOT) }
    var phase by remember { mutableStateOf(PenPhase.MENU) }
    val results = remember { mutableStateListOf<Outcome>() }
    var score by remember { mutableIntStateOf(0) }
    var target by remember { mutableStateOf(GoalPt(0f, 0.3f)) }
    var keeper by remember { mutableStateOf(GoalPt(0f, 0.3f)) }
    var dive by remember { mutableStateOf<GoalPt?>(null) } // player's dive in SAVE mode
    var lastOutcome by remember { mutableStateOf<Outcome?>(null) }
    val flight = remember { Animatable(0f) }
    val keeperMove = remember { Animatable(0f) }
    var goalRect by remember { mutableStateOf(Rect.Zero) }
    var aimLine by remember { mutableStateOf<Pair<Offset, Offset>?>(null) }
    // Bumped whenever Taff should take his next penalty in SAVE mode.
    var taffShotToken by remember { mutableIntStateOf(0) }

    val shotNumber = results.size
    // Taff gets sharper as the round goes on.
    fun difficulty() = 0.35f + shotNumber * 0.08f

    fun startRound(m: PenMode) {
        mode = m
        results.clear()
        score = 0
        dive = null
        lastOutcome = null
        phase = PenPhase.AIM
        scope.launch { flight.snapTo(0f); keeperMove.snapTo(0f) }
        if (m == PenMode.SAVE) {
            vm.perform(CharacterState.HYPED, "My turn to shoot. Get your gloves on.", Sfx.WHISTLE, Buzz.TAP)
            taffShotToken++
        } else vm.perform(CharacterState.HACKER_SMUG, "Right, I'm in goal. Chat shit, get saved.", Sfx.WHISTLE, Buzz.TAP)
    }

    fun finishShot(outcome: Outcome) {
        lastOutcome = outcome
        results.add(outcome)
        val success = if (mode == PenMode.SHOOT) outcome == Outcome.GOAL else outcome == Outcome.SAVED
        if (success) score++
        vm.penaltyShot(success)
        when {
            mode == PenMode.SHOOT && outcome == Outcome.GOAL -> vm.perform(CharacterState.ANNOYED, TaffLines.pick(TaffLines.penScored), Sfx.CHEER, Buzz.GOAL)
            mode == PenMode.SHOOT && outcome == Outcome.SAVED -> vm.perform(CharacterState.CELEBRATING, TaffLines.pick(TaffLines.penSaved), Sfx.HORN, Buzz.THUD)
            mode == PenMode.SHOOT -> vm.perform(CharacterState.CELEBRATING, TaffLines.pick(TaffLines.penMissed), Sfx.BUZZER, Buzz.ERROR)
            outcome == Outcome.SAVED -> vm.perform(CharacterState.ANNOYED, TaffLines.pick(TaffLines.penPlayerSaves), Sfx.CHEER, Buzz.GOAL)
            outcome == Outcome.GOAL -> vm.perform(CharacterState.CELEBRATING, TaffLines.pick(TaffLines.penTaffScores), Sfx.HORN, Buzz.THUD)
            else -> vm.perform(CharacterState.ANNOYED, "Wide?! The wind! It was the wind!", Sfx.BUZZER, Buzz.TAP)
        }
        phase = PenPhase.RESULT
        scope.launch {
            delay(1300)
            if (results.size >= SHOTS) {
                phase = PenPhase.SUMMARY
                vm.penaltyRoundFinished(mode == PenMode.SHOOT, score, SHOTS)
            } else {
                dive = null
                flight.snapTo(0f)
                keeperMove.snapTo(0f)
                phase = PenPhase.AIM
                if (mode == PenMode.SAVE) taffShotToken++
            }
        }
    }

    // ---- SHOOT: player swipes, Taff dives ----
    fun shoot(t: GoalPt) {
        if (phase != PenPhase.AIM) return
        target = t
        phase = PenPhase.FLIGHT
        vm.sfx.play(Sfx.KICK)
        // Taff reads the shot with probability = difficulty, otherwise guesses.
        val guessRight = Random.nextFloat() < difficulty()
        keeper = if (guessRight) {
            GoalPt((t.x + Random.nextFloat() * 0.3f - 0.15f).coerceIn(-0.8f, 0.8f), t.y.coerceIn(0.2f, 0.8f))
        } else {
            GoalPt(listOf(-0.65f, 0f, 0.65f).random(), listOf(0.25f, 0.7f).random())
        }
        scope.launch {
            launch { keeperMove.animateTo(1f, tween(420, delayMillis = 80, easing = FastOutSlowInEasing)) }
            flight.animateTo(1f, tween(520, easing = LinearEasing))
            val outcome = when {
                abs(t.x) > 1f || t.y > 1f -> Outcome.MISSED
                // Top bins (corners) are much harder to reach.
                hypot((t.x - keeper.x) * 1.0f, (t.y - keeper.y) * 0.8f) < (if (abs(t.x) > 0.8f && t.y > 0.75f) 0.18f else 0.38f) -> Outcome.SAVED
                else -> Outcome.GOAL
            }
            finishShot(outcome)
        }
    }

    // ---- SAVE: Taff shoots, player dives ----
    suspend fun takeTaffShot() {
        val t = GoalPt((Random.nextFloat() * 1.9f - 0.95f), Random.nextFloat() * 0.9f + 0.05f)
        // Occasionally Taff skies it, to keep things honest.
        target = if (Random.nextFloat() < 0.08f) GoalPt(t.x * 1.3f, 1.15f) else t
        delay(900)
        if (phase != PenPhase.AIM || mode != PenMode.SAVE) return
        phase = PenPhase.FLIGHT
        vm.sfx.play(Sfx.KICK)
        val duration = (950 - shotNumber * 80).coerceAtLeast(560)
        flight.animateTo(1f, tween(duration, easing = LinearEasing))
        val d = dive
        val outcome = when {
            abs(target.x) > 1f || target.y > 1f -> Outcome.MISSED
            d != null && hypot(target.x - d.x, (target.y - d.y) * 0.8f) < 0.42f -> Outcome.SAVED
            else -> Outcome.GOAL
        }
        finishShot(outcome)
    }

    LaunchedEffect(taffShotToken) {
        if (taffShotToken > 0 && mode == PenMode.SAVE) takeTaffShot()
    }

    fun toGoal(o: Offset): GoalPt {
        val r = goalRect
        if (r.width <= 0f) return GoalPt(0f, 0f)
        return GoalPt((o.x - r.center.x) / (r.width / 2f), (r.bottom - o.y) / r.height)
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF041029), Color(0xFF0B3BAA), Color(0xFF0E5A22)))),
    ) {
        Canvas(
            Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    var start = Offset.Zero
                    var end = Offset.Zero
                    detectDragGestures(
                        onDragStart = { start = it; end = it },
                        onDragEnd = {
                            aimLine = null
                            val dx = end.x - start.x
                            val dy = end.y - start.y
                            if (mode == PenMode.SHOOT && phase == PenPhase.AIM && dy < -40f) {
                                val h = size.height.toFloat()
                                val w = size.width.toFloat()
                                val gx = dx / (w * 0.32f)
                                val gy = ((-dy) - h * 0.12f) / (h * 0.32f)
                                shoot(GoalPt(gx.coerceIn(-1.6f, 1.6f), gy.coerceIn(0.02f, 1.4f)))
                            } else if (mode == PenMode.SAVE && phase in setOf(PenPhase.AIM, PenPhase.FLIGHT) && dive == null) {
                                dive = toGoal(end)
                                vm.haptics.buzz(Buzz.TAP)
                            }
                        },
                    ) { change, _ ->
                        end = change.position
                        aimLine = start to end
                    }
                }
                .pointerInput(Unit) {
                    detectTapGestures { o ->
                        if (mode == PenMode.SAVE && phase in setOf(PenPhase.AIM, PenPhase.FLIGHT) && dive == null) {
                            dive = toGoal(o)
                            vm.haptics.buzz(Buzz.TAP)
                        }
                    }
                },
        ) {
            val gw = size.width * 0.82f
            val gh = gw * 0.38f
            val gr = Rect(Offset((size.width - gw) / 2f, size.height * 0.2f), Size(gw, gh))
            goalRect = gr
            drawPitch(gr)
            fun gp(p: GoalPt) = Offset(gr.center.x + p.x * gr.width / 2f, gr.bottom - p.y * gr.height)

            val img = vm.assets.bitmap(vm.assets.base)
            if (mode == PenMode.SHOOT) {
                // Taff in goal, diving towards `keeper` as keeperMove goes 0 -> 1.
                if (img != null) {
                    val k = keeperMove.value
                    val kh = gr.height * 1.05f
                    val kw = kh * img.width / img.height
                    val home = Offset(gr.center.x, gr.bottom)
                    val aim = gp(keeper)
                    val pos = Offset(home.x + (aim.x - home.x) * k, home.y - (home.y - aim.y) * 0.6f * k)
                    val tilt = keeper.x * 70f * k
                    withTransform({ rotate(tilt, pos) }) {
                        drawImage(img, dstOffset = IntOffset((pos.x - kw / 2).toInt(), (pos.y - kh).toInt()), dstSize = IntSize(kw.toInt(), kh.toInt()))
                    }
                }
            } else {
                // Taff as the penalty taker at the bottom; player's gloves in goal.
                if (img != null) {
                    val th = size.height * 0.2f
                    val tw = th * img.width / img.height
                    drawImage(img, dstOffset = IntOffset((size.width * 0.18f - tw / 2).toInt(), (size.height * 0.98f - th).toInt()), dstSize = IntSize(tw.toInt(), th.toInt()))
                }
                val d = dive
                val glove = if (d != null) gp(d) else Offset(gr.center.x, gr.bottom - gr.height * 0.35f)
                drawGloves(glove, gr.height * 0.18f, d != null)
            }

            // Ball.
            val start = Offset(size.width / 2f, size.height * 0.86f)
            val end = gp(target)
            val p = flight.value
            val showBall = phase != PenPhase.MENU && phase != PenPhase.SUMMARY
            if (showBall) {
                val arc = sin(p * Math.PI.toFloat()) * size.height * 0.06f
                val bp = Offset(start.x + (end.x - start.x) * p, start.y + (end.y - start.y) * p - arc)
                val br = size.width * 0.045f * (1f - 0.45f * p)
                drawCircle(Color(0x55000000), br * 0.9f, Offset(bp.x, start.y + (end.y - start.y) * p + br))
                drawBall(bp, br, p * 900f)
            }
            aimLine?.let { (a, b) ->
                if (mode == PenMode.SHOOT && phase == PenPhase.AIM) drawLine(Color(0x88FFFFFF), a, b, strokeWidth = 6f)
            }
        }

        // HUD.
        Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    if (mode == PenMode.SHOOT) "⚽ You shoot · Taff in goal" else "🧤 Taff shoots · you save",
                    color = Color.White, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f),
                )
                Text("Streak ${player.stat(Stat.PEN_STREAK)}", color = TaffColors.Gold, fontFamily = FontFamily.Monospace, fontSize = 12.sp)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                for (i in 0 until SHOTS) {
                    val o = results.getOrNull(i)
                    val ok = o != null && (if (mode == PenMode.SHOOT) o == Outcome.GOAL else o == Outcome.SAVED)
                    Text(
                        when {
                            o == null -> "⚪"
                            ok -> "🟢"
                            else -> "🔴"
                        },
                        fontSize = 18.sp,
                    )
                }
            }
            Text(
                "Best: ${player.stat(Stat.PEN_HIGH_SHOOT)}/$SHOTS scored · ${player.stat(Stat.PEN_HIGH_SAVE)}/$SHOTS saved · best streak ${player.stat(Stat.PEN_BEST_STREAK)}",
                color = TaffColors.Muted, fontSize = 11.sp,
            )
        }

        val hint = when {
            phase == PenPhase.AIM && mode == PenMode.SHOOT -> "Swipe up from the ball. Further = higher, sideways = corner."
            phase == PenPhase.AIM && mode == PenMode.SAVE -> "Watch Taff... tap or swipe where you'll dive!"
            phase == PenPhase.FLIGHT && mode == PenMode.SAVE && dive == null -> "DIVE! Tap the goal!"
            else -> null
        }
        if (hint != null) {
            Text(hint, color = Color.White, fontSize = 13.sp, modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 18.dp).background(Color(0x88000000)).padding(8.dp))
        }

        lastOutcome?.takeIf { phase == PenPhase.RESULT }?.let { o ->
            val (txt, col) = when (o) {
                Outcome.GOAL -> "GOAL!" to TaffColors.Gold
                Outcome.SAVED -> "SAVED!" to TaffColors.Kali
                Outcome.MISSED -> "MISS!" to TaffColors.Danger
            }
            Text(txt, color = col, fontSize = 54.sp, fontWeight = FontWeight.Black, modifier = Modifier.align(Alignment.Center))
        }

        if (phase == PenPhase.MENU || phase == PenPhase.SUMMARY) {
            Panel(Modifier.align(Alignment.Center).padding(24.dp)) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Chat Shit, Get Saved", fontWeight = FontWeight.Black, fontSize = 22.sp, color = TaffColors.Fox)
                    if (phase == PenPhase.SUMMARY) {
                        Text(
                            if (mode == PenMode.SHOOT) "You scored $score / $SHOTS" else "You saved $score / $SHOTS",
                            fontSize = 18.sp, color = Color.White, fontWeight = FontWeight.Bold,
                        )
                        Text("+${score * 4 + if (score == SHOTS) 20 else 0} Fox Coins", color = TaffColors.Gold)
                    } else {
                        Text("Five pens. Fox Coins for every goal or save.", color = TaffColors.Muted, fontSize = 13.sp)
                    }
                    Pill("⚽ Take the pens", Modifier.fillMaxWidth(), color = TaffColors.Blue) { startRound(PenMode.SHOOT) }
                    Pill("🧤 Go in goal", Modifier.fillMaxWidth(), color = TaffColors.Kali, textColor = Color.Black) {
                        startRound(PenMode.SAVE)
                    }
                }
            }
        }
    }
}

private fun DrawScope.drawPitch(goal: Rect) {
    // Grass stripes below the goal line.
    val stripe = size.height / 14f
    for (i in 0 until 14) {
        val y = goal.bottom + i * stripe
        if (y > size.height) break
        drawRect(if (i % 2 == 0) Color(0xFF1B7A33) else Color(0xFF17692C), Offset(0f, y), Size(size.width, stripe))
    }
    // Six-yard box + penalty spot.
    drawRect(Color.White, Offset(goal.left - goal.width * 0.12f, goal.bottom), Size(goal.width * 1.24f, size.height * 0.12f), style = Stroke(4f))
    drawCircle(Color.White, 6f, Offset(size.width / 2f, size.height * 0.86f))
    // Net.
    drawRect(Color(0x33FFFFFF), goal.topLeft, goal.size)
    val mesh = goal.width / 24f
    var x = goal.left
    while (x <= goal.right) { drawLine(Color(0x44FFFFFF), Offset(x, goal.top), Offset(x, goal.bottom), 1.5f); x += mesh }
    var y = goal.top
    while (y <= goal.bottom) { drawLine(Color(0x44FFFFFF), Offset(goal.left, y), Offset(goal.right, y), 1.5f); y += mesh }
    // Posts and bar.
    val post = goal.width * 0.018f
    drawRect(Color.White, Offset(goal.left - post, goal.top - post), Size(goal.width + post * 2, post))
    drawRect(Color.White, Offset(goal.left - post, goal.top - post), Size(post, goal.height + post))
    drawRect(Color.White, Offset(goal.right, goal.top - post), Size(post, goal.height + post))
}

private fun DrawScope.drawBall(c: Offset, r: Float, spin: Float) {
    drawCircle(Color.White, r, c)
    rotate(spin, c) {
        for (i in 0 until 5) {
            val a = i / 5f * 2f * Math.PI.toFloat()
            drawCircle(Color(0xFF111111), r * 0.22f, Offset(c.x + kotlin.math.cos(a) * r * 0.6f, c.y + sin(a) * r * 0.6f))
        }
        drawCircle(Color(0xFF111111), r * 0.25f, c)
    }
    drawCircle(Color(0x33000000), r, c, style = Stroke(2f))
}

private fun DrawScope.drawGloves(c: Offset, s: Float, diving: Boolean) {
    for (side in listOf(-1f, 1f)) {
        val gc = Offset(c.x + side * s * 0.7f, c.y)
        drawRoundRect(
            color = if (diving) TaffColors.Kali else TaffColors.Fox,
            topLeft = Offset(gc.x - s * 0.5f, gc.y - s * 0.6f),
            size = Size(s, s * 1.2f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(s * 0.4f),
        )
        drawRoundRect(
            color = Color.White,
            topLeft = Offset(gc.x - s * 0.5f, gc.y + s * 0.35f),
            size = Size(s, s * 0.25f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(s * 0.1f),
        )
    }
}
