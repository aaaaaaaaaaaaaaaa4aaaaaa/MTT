package com.charlietaff.mytalkingtaff.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.charlietaff.mytalkingtaff.TaffViewModel
import com.charlietaff.mytalkingtaff.game.QuizPhase
import com.charlietaff.mytalkingtaff.game.QuizSession
import com.charlietaff.mytalkingtaff.game.Stat
import com.charlietaff.mytalkingtaff.quiz.AskedQuestion
import com.charlietaff.mytalkingtaff.quiz.Duelist
import com.charlietaff.mytalkingtaff.quiz.Offer
import com.charlietaff.mytalkingtaff.quiz.OfferTier
import com.charlietaff.mytalkingtaff.ui.CharlieView
import com.charlietaff.mytalkingtaff.ui.Pill
import com.charlietaff.mytalkingtaff.ui.SetPiece
import com.charlietaff.mytalkingtaff.ui.Stage
import com.charlietaff.mytalkingtaff.ui.fx.springIn
import com.charlietaff.mytalkingtaff.ui.fx.springPress
import com.charlietaff.mytalkingtaff.ui.lighting
import com.charlietaff.mytalkingtaff.ui.theme.TaffColors
import kotlin.math.sin

/** "Beat the Taff": a quiz-show showdown against Charlie, "The Taff" / "The Root". */
@Composable
fun QuizScreen(vm: TaffViewModel) {
    val q = vm.quiz
    val player by vm.player.collectAsStateWithLifecycle()
    val tilt by vm.tilt.tilt.collectAsStateWithLifecycle()

    DisposableEffect(Unit) {
        q.setScreenVisible(true)
        if (q.phase == QuizPhase.LOBBY) q.intro()
        onDispose { q.setScreenVisible(false) }
    }

    BoxWithConstraints(Modifier.fillMaxSize().background(Color(0xFF070318))) {
        val wide = maxWidth > 600.dp && maxWidth > maxHeight
        val stage: @Composable (Modifier) -> Unit = { m ->
            Stage(SetPiece.QUIZ_STUDIO, tilt, m, parallax = player.parallax) {
                CharlieView(vm, Modifier.fillMaxSize().padding(top = 24.dp), lighting = SetPiece.QUIZ_STUDIO.lighting())
                Nameplate(q.hostName, Modifier.align(Alignment.BottomCenter).padding(bottom = 6.dp))
            }
        }
        if (wide) {
            Row(Modifier.fillMaxSize()) {
                stage(Modifier.weight(1f).fillMaxHeight())
                Column(Modifier.weight(1f).fillMaxHeight().padding(12.dp)) { QuizPanel(vm, q) }
            }
        } else {
            Column(Modifier.fillMaxSize()) {
                stage(Modifier.fillMaxWidth().weight(0.34f))
                Column(Modifier.fillMaxWidth().weight(0.66f).padding(horizontal = 12.dp, vertical = 8.dp)) { QuizPanel(vm, q) }
            }
        }
    }
}

@Composable
private fun Nameplate(name: String, modifier: Modifier) {
    Box(
        modifier
            .clip(RoundedCornerShape(8.dp))
            .background(Brush.horizontalGradient(listOf(Color(0xFF7C4DFF), Color(0xFFFF4DFF))))
            .padding(horizontal = 14.dp, vertical = 4.dp),
    ) {
        Text(if (name == "Ben") "BEN · KARTS · AI · THE ALBION" else "THE TAFF · a.k.a. THE ROOT", color = Color.White, fontWeight = FontWeight.Black, fontSize = 12.sp, letterSpacing = 1.sp)
    }
}

@Composable
private fun ColumnScope.QuizPanel(vm: TaffViewModel, q: QuizSession) {
    AnimatedContent(
        targetState = q.phase,
        transitionSpec = { (fadeIn(tween(250)) + scaleIn(initialScale = 0.92f)) togetherWith fadeOut(tween(150)) },
        modifier = Modifier.fillMaxWidth().weight(1f),
        label = "quizPhase",
    ) { phase ->
        // One scroll container for every phase, so long questions and the answer buttons
        // are always reachable on small phones (the panel used to clip them).
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            when (phase) {
                QuizPhase.LOBBY -> Lobby(vm, q)
                QuizPhase.CASH_BUILDER -> CashBuilderPanel(q)
                QuizPhase.OFFERS -> OffersPanel(q)
                QuizPhase.DUEL -> DuelPanel(q)
                QuizPhase.RESULT -> ResultPanel(q)
            }
        }
    }
}

@Composable
private fun Lobby(vm: TaffViewModel, q: QuizSession) {
    val player by vm.player.collectAsStateWithLifecycle()
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(q.showTitle.uppercase(), color = TaffColors.Gold, fontWeight = FontWeight.Black, fontSize = 26.sp)
        Rule("1", "Cash Builder", "45 seconds of rapid-fire questions. Every right answer adds Fox Coins to your pot. Three in a row adds a bonus.")
        Rule("2", "The Offers", "Pick a deal. Safe Seat halves the pot for a big time lead. sudo all-in pays five times the pot, with 20 seconds on your clock.")
        Rule("3", "Clock Duel", "You and ${q.hostName} take turns. Only the answering side's clock runs. A right answer passes the turn. A wrong one gets you a new question while your clock keeps ticking.")
        Text(
            "Wins ${player.stat(Stat.QUIZ_WINS)} · Best pot ${player.stat(Stat.QUIZ_BEST_POT)} · Best prize ${player.stat(Stat.QUIZ_BEST_PRIZE)} 🦊",
            color = TaffColors.Muted, fontSize = 12.sp,
        )
        Pill("▶ Start the show", Modifier.fillMaxWidth().height(54.dp), color = TaffColors.Gold, textColor = Color.Black) { q.start() }
    }
}

@Composable
private fun Rule(n: String, title: String, body: String) {
    Row(verticalAlignment = Alignment.Top) {
        Box(Modifier.clip(RoundedCornerShape(50)).background(Color(0xFF7C4DFF)).padding(horizontal = 9.dp, vertical = 2.dp)) {
            Text(n, color = Color.White, fontWeight = FontWeight.Bold)
        }
        Column(Modifier.padding(start = 10.dp)) {
            Text(title, color = Color.White, fontWeight = FontWeight.Bold)
            Text(body, color = TaffColors.Muted, fontSize = 12.sp)
        }
    }
}

@Composable
private fun CashBuilderPanel(q: QuizSession) {
    val potShown by animateIntAsState(q.pot, tween(400), label = "pot")
    val frac = (q.cashMs / 45_000f).coerceIn(0f, 1f)
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text("CASH BUILDER", color = TaffColors.Kali, fontWeight = FontWeight.Black, modifier = Modifier.weight(1f))
        Text("POT $potShown 🦊", color = TaffColors.Gold, fontWeight = FontWeight.Black, fontSize = 20.sp, fontFamily = FontFamily.Monospace)
    }
    ClockBar(frac, q.cashMs, urgent = q.cashMs < 10_000)
    q.question?.let { QuestionCard(it, q.picked, q.revealed, q.pickedBy, enabled = !q.revealed, host = q.hostName) { i -> q.answer(i) } }
}

@Composable
private fun ClockBar(frac: Float, ms: Long, urgent: Boolean) {
    val f by animateFloatAsState(frac, tween(120), label = "clock")
    Box(Modifier.fillMaxWidth().height(22.dp).clip(RoundedCornerShape(11.dp)).background(Color(0x33FFFFFF))) {
        Box(
            Modifier.fillMaxWidth(f).fillMaxHeight().background(
                Brush.horizontalGradient(if (urgent) listOf(Color(0xFFFF1744), Color(0xFFFF8A80)) else listOf(Color(0xFF2E6BFF), Color(0xFF00E5FF))),
            ),
        )
        Text("${(ms + 999) / 1000}s", color = Color.White, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace, fontSize = 12.sp, modifier = Modifier.align(Alignment.Center))
    }
}

@Composable
private fun QuestionCard(aq: AskedQuestion, picked: Int?, revealed: Boolean, pickedBy: Duelist, enabled: Boolean, host: String, onPick: (Int) -> Unit) {
    // Re-key on the question so each new card pops in with a spring.
    androidx.compose.runtime.key(aq.question.id) {
        Column(Modifier.fillMaxWidth().springIn(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Brush.verticalGradient(listOf(Color(0xFF1B0B45), Color(0xFF0E0628))))
                    .border(1.dp, Color(0x557C4DFF), RoundedCornerShape(14.dp))
                    .padding(14.dp),
            ) {
                Column {
                    Text("${aq.question.category.emoji} ${aq.question.category.label}", color = TaffColors.Muted, fontSize = 11.sp)
                    Text(aq.question.text, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                }
            }
            aq.options.forEachIndexed { i, opt ->
                val isCorrect = i == aq.correctIndex
                val bg = when {
                    revealed && isCorrect -> Color(0xFF1B8E4A)
                    revealed && i == picked -> Color(0xFFB71C1C)
                    i == picked -> Color(0xFF7C4DFF)
                    else -> Color(0xFF221455)
                }
                AnswerButton(
                    label = "${'A' + i}  $opt" + if (revealed && i == picked && pickedBy == Duelist.TAFF) "   ← $host" else "",
                    bg = bg,
                    enabled = enabled,
                    modifier = Modifier.springIn(i + 1),
                ) { onPick(i) }
            }
        }
    }
}

@Composable
private fun AnswerButton(label: String, bg: Color, enabled: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val src = remember { MutableInteractionSource() }
    Box(
        modifier
            .fillMaxWidth()
            .springPress(src)
            .clip(RoundedCornerShape(12.dp))
            .background(bg)
            .border(1.dp, Color(0x33FFFFFF), RoundedCornerShape(12.dp))
            .clickable(interactionSource = src, indication = LocalIndication.current, enabled = enabled, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
    ) {
        Text(label, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun OffersPanel(q: QuizSession) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("THE OFFERS", color = TaffColors.Gold, fontWeight = FontWeight.Black, fontSize = 20.sp)
        Text("You built a pot of ${q.pot} 🦊 from ${q.cashCorrect} right answers. Pick your deal.", color = TaffColors.Muted, fontSize = 13.sp)
        q.offers.forEachIndexed { i, o -> OfferCard(o, Modifier.springIn(i)) { q.choose(o) } }
    }
}

@Composable
private fun OfferCard(o: Offer, modifier: Modifier, onClick: () -> Unit) {
    val src = remember { MutableInteractionSource() }
    val (c1, c2) = when (o.tier) {
        OfferTier.SAFE -> Color(0xFF0B3BAA) to Color(0xFF2E6BFF)
        OfferTier.FAIR -> Color(0xFF37474F) to Color(0xFF607D8B)
        OfferTier.VARDY_RUN -> Color(0xFFBF360C) to Color(0xFFF28C28)
        OfferTier.ROOT -> Color(0xFF00381A) to Color(0xFF00C853)
    }
    Row(
        modifier
            .fillMaxWidth()
            .springPress(src)
            .clip(RoundedCornerShape(14.dp))
            .background(Brush.horizontalGradient(listOf(c1, c2)))
            .clickable(interactionSource = src, indication = LocalIndication.current, onClick = onClick)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(o.title, color = Color.White, fontWeight = FontWeight.Black, fontSize = 16.sp, fontFamily = if (o.tier == OfferTier.ROOT) FontFamily.Monospace else FontFamily.Default)
            Text(o.blurb, color = Color(0xDDFFFFFF), fontSize = 11.sp)
            Text("You ${o.playerClockMs / 1000}s  vs  Taff ${o.taffClockMs / 1000}s", color = Color.White, fontSize = 12.sp, fontFamily = FontFamily.Monospace)
        }
        Text("${o.prize}\n🦊", color = TaffColors.Gold, fontWeight = FontWeight.Black, fontSize = 22.sp, textAlign = TextAlign.Center)
    }
}

@Composable
private fun DuelPanel(q: QuizSession) {
    val offer = q.chosen
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        DuelClock("YOU", q.playerMs, offer?.playerClockMs ?: 1, active = q.turn == Duelist.PLAYER, Modifier.weight(1f))
        DuelClock(q.hostName.uppercase(), q.taffMs, offer?.taffClockMs ?: 1, active = q.turn == Duelist.TAFF, Modifier.weight(1f))
    }
    Text(
        when {
            q.taffThinking -> "${q.hostName} is thinking… his clock is running"
            q.turn == Duelist.PLAYER -> "Your turn. Your clock is running!"
            else -> "${q.hostName}'s turn"
        },
        color = if (q.turn == Duelist.PLAYER) TaffColors.Kali else Color(0xFFFF80AB),
        fontSize = 12.sp,
        fontFamily = FontFamily.Monospace,
    )
    q.question?.let {
        QuestionCard(it, q.picked, q.revealed, q.pickedBy, enabled = q.turn == Duelist.PLAYER && !q.revealed, host = q.hostName) { i -> q.answer(i) }
    }
}

@Composable
private fun DuelClock(label: String, ms: Long, total: Long, active: Boolean, modifier: Modifier) {
    val urgent = ms < 10_000
    val glow by animateFloatAsState(if (active) 1f else 0.4f, tween(250), label = "glow")
    val t = (System.currentTimeMillis() % 1000) / 1000f
    val pulse = if (active && urgent) 1f + 0.05f * sin(t * 2f * Math.PI.toFloat()) else 1f
    Column(
        modifier
            .graphicsLayer { scaleX = pulse; scaleY = pulse; alpha = 0.55f + 0.45f * glow }
            .clip(RoundedCornerShape(14.dp))
            .background(if (urgent && active) Color(0xFF4A0010) else Color(0xFF140A35))
            .border(2.dp, if (active) (if (urgent) Color(0xFFFF1744) else Color(0xFF7C4DFF)) else Color(0x22FFFFFF), RoundedCornerShape(14.dp))
            .padding(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(label, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
        Text(
            "%d.%d".format(ms / 1000, (ms % 1000) / 100),
            color = if (urgent) Color(0xFFFF5252) else Color.White,
            fontWeight = FontWeight.Black,
            fontSize = 30.sp,
            fontFamily = FontFamily.Monospace,
        )
        Spacer(Modifier.height(4.dp))
        Box(Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)).background(Color(0x33FFFFFF))) {
            Box(Modifier.fillMaxWidth((ms.toFloat() / total).coerceIn(0f, 1f)).fillMaxHeight().background(if (urgent) Color(0xFFFF1744) else Color(0xFF7C4DFF)))
        }
    }
}

@Composable
private fun ResultPanel(q: QuizSession) {
    Column(Modifier.fillMaxWidth().padding(top = 24.dp).springIn(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(if (q.playerWon) "YOU BEAT ${q.hostName.uppercase()}!" else "${q.hostName.uppercase()} WINS", color = if (q.playerWon) TaffColors.Gold else Color(0xFFFF80AB), fontWeight = FontWeight.Black, fontSize = 28.sp, textAlign = TextAlign.Center)
        Text(
            if (q.playerWon) "+${q.prize} Fox Coins (${q.chosen?.title})" else "Your pot goes back into his server. +5 🦊 consolation pint.",
            color = Color.White, textAlign = TextAlign.Center,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Pill("🔁 Play again", color = TaffColors.Gold, textColor = Color.Black) { q.start() }
            Pill("Back to lobby") { q.backToLobby() }
        }
    }
}
