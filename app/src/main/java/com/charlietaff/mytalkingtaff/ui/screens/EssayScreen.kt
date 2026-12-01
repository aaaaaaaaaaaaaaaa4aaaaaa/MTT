package com.charlietaff.mytalkingtaff.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.scaleIn
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.changedToDown
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.charlietaff.mytalkingtaff.TaffViewModel
import com.charlietaff.mytalkingtaff.essay.EssayContent
import com.charlietaff.mytalkingtaff.essay.EssayRun
import com.charlietaff.mytalkingtaff.essay.Grade
import com.charlietaff.mytalkingtaff.game.EssayPhase
import com.charlietaff.mytalkingtaff.game.EssaySession
import com.charlietaff.mytalkingtaff.game.SplitRow
import com.charlietaff.mytalkingtaff.game.Stat
import com.charlietaff.mytalkingtaff.ui.CharlieView
import com.charlietaff.mytalkingtaff.ui.Pill
import com.charlietaff.mytalkingtaff.ui.fx.springIn
import com.charlietaff.mytalkingtaff.ui.theme.TaffColors

private val Green = Color(0xFF2ECC71)
private val Red = Color(0xFFFF5252)
private val GoldC = Color(0xFFFFC72C)

/** Essay Speedrun: mash-to-type an essay against the clock, with splits vs your PB. */
@Composable
fun EssayScreen(vm: TaffViewModel) {
    val e = vm.essay
    DisposableEffect(Unit) {
        e.setScreenVisible(true)
        onDispose { e.setScreenVisible(false) }
    }
    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF0B1226), Color(0xFF151B33))))) {
        when (e.phase) {
            EssayPhase.SELECT -> TopicSelect(vm, e)
            else -> RunView(vm, e)
        }
    }
}

@Composable
private fun TopicSelect(vm: TaffViewModel, e: EssaySession) {
    val player by vm.player.collectAsStateWithLifecycle()
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("ESSAY SPEEDRUN", color = GoldC, fontWeight = FontWeight.Black, fontSize = 24.sp)
                Text("Any%. Deadline: now.", color = TaffColors.Muted, fontSize = 12.sp, fontFamily = FontFamily.Monospace)
            }
            CharlieView(vm, Modifier.width(110.dp).height(120.dp), subtitles = false)
        }
        Text(
            "Mash the keyboard to type (use both thumbs). Swipe away Charlie's distractions, or peek and lose time. " +
                "Between paragraphs, pick the strongest word. Beat your splits and par time for an A*.",
            color = Color.White, fontSize = 13.sp,
        )
        EssayContent.topics.forEachIndexed { i, t ->
            val pb = player.stat(Stat.essayPb(t.id)).toLong()
            Column(
                Modifier
                    .fillMaxWidth()
                    .springIn(i)
                    .clip(RoundedCornerShape(14.dp))
                    .background(TaffColors.Panel)
                    .border(1.dp, Color(0x22FFFFFF), RoundedCornerShape(14.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(t.emoji, fontSize = 26.sp)
                    Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
                        Text(t.title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        Text("${t.subject} · ~${t.targetWords} words", color = TaffColors.Muted, fontSize = 11.sp)
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        if (pb > 0) "PB ${EssayRun.formatTime(pb)}" else "No PB yet",
                        color = if (pb > 0) Green else TaffColors.Muted,
                        fontFamily = FontFamily.Monospace, fontSize = 13.sp, modifier = Modifier.weight(1f),
                    )
                    Pill("▶ Start run", color = TaffColors.Fox, textColor = Color.Black) { e.start(t) }
                }
            }
        }
        val best = player.stat(Stat.ESSAY_BEST_GRADE)
        Text(
            "Essays finished ${player.stat(Stat.ESSAYS_DONE)} · Best grade ${if (best > 0) Grade.entries[best - 1].label else "-"} · A*s ${player.stat(Stat.ESSAY_A_STARS)}",
            color = TaffColors.Muted, fontSize = 12.sp,
        )
    }
}

@Composable
private fun RunView(vm: TaffViewModel, e: EssaySession) {
    val r = e.run ?: return
    e.version // re-read the mutable run every update
    Column(Modifier.fillMaxSize()) {
        // Header: Charlie + timer + splits.
        Row(Modifier.fillMaxWidth().height(150.dp).padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            CharlieView(vm, Modifier.width(120.dp).fillMaxHeight(), subtitles = false)
            Column(Modifier.weight(1f).padding(start = 6.dp)) {
                Text(r.topic.title, color = TaffColors.Muted, fontSize = 10.sp, maxLines = 1)
                Text(EssayRun.formatTime(r.totalMs), color = timerColor(e), fontWeight = FontWeight.Black, fontSize = 30.sp, fontFamily = FontFamily.Monospace)
                if (r.penaltyMs > 0) Text("incl. +${EssayRun.formatTime(r.penaltyMs)} penalties", color = Red, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                SplitsPanel(e.splitRows(), r.section, e.phase == EssayPhase.FINISHED)
            }
        }
        // Subtitles live here so they don't cover the essay.
        vm.character.subtitle?.let {
            Text(it, color = Color.White, fontSize = 12.sp, textAlign = TextAlign.Center, maxLines = 2, modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp))
        }
        Box(Modifier.fillMaxWidth().weight(1f).padding(horizontal = 10.dp, vertical = 6.dp)) {
            Document(r)
            r.choice?.let { WordChoiceCard(r, e, Modifier.align(Alignment.Center)) }
            e.result?.let { ResultCard(e, it, Modifier.align(Alignment.Center)) }
        }
        Box(Modifier.fillMaxWidth().weight(0.8f)) {
            Keyboard(e, enabled = e.phase == EssayPhase.RUNNING && !r.blocked)
            DistractionPopup(e, r, Modifier.align(Alignment.TopCenter).padding(top = 6.dp))
        }
    }
    if (e.phase == EssayPhase.COUNTDOWN) Countdown(e.countdown)
}

private fun timerColor(e: EssaySession): Color {
    val s = e.lastSplit ?: return Color.White
    val d = s.delta ?: return Color.White
    return when {
        s.gold -> GoldC
        d < 0 -> Green
        else -> Red
    }
}

@Composable
private fun SplitsPanel(rows: List<SplitRow>, current: Int, done: Boolean) {
    Column(Modifier.fillMaxWidth().padding(top = 2.dp)) {
        rows.forEachIndexed { i, row ->
            val active = !done && i == current
            Row(
                Modifier.fillMaxWidth().background(if (active) Color(0x332E6BFF) else Color.Transparent).padding(horizontal = 4.dp, vertical = 1.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(row.name, color = Color.White, fontSize = 11.sp, modifier = Modifier.weight(1f))
                val d = row.delta
                if (d != null) {
                    Text(EssayRun.formatDelta(d), color = if (d < 0) Green else Red, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                    Spacer(Modifier.width(6.dp))
                }
                Text(
                    (row.time ?: row.pbTime)?.let { EssayRun.formatTime(it) } ?: "-",
                    color = if (row.time != null) Color.White else TaffColors.Muted,
                    fontSize = 11.sp, fontFamily = FontFamily.Monospace,
                )
            }
        }
    }
}

@Composable
private fun Document(r: EssayRun) {
    // Show the tail of the typed essay on "paper", with a blinking cursor.
    val shown = r.typedText.takeLast(900)
    val cursorOn = (System.currentTimeMillis() / 400) % 2 == 0L
    Column(
        Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xFFFDFCF7))
            .padding(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(r.topic.title, color = Color(0xFF1A237E), fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1, modifier = Modifier.weight(1f))
            Text("${r.wordsTyped}/${r.totalWords} words", color = Color(0xFF555555), fontSize = 11.sp, fontFamily = FontFamily.Monospace)
        }
        // Progress bar with section ticks.
        Box(Modifier.fillMaxWidth().padding(vertical = 6.dp).height(6.dp).clip(RoundedCornerShape(3.dp)).background(Color(0xFFE0E0E0))) {
            Box(Modifier.fillMaxWidth(r.progress.coerceIn(0f, 1f)).fillMaxHeight().background(Color(0xFF2E6BFF)))
        }
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomStart) {
            Text(
                shown + if (cursorOn) "▌" else " ",
                color = Color(0xFF222222),
                fontSize = 13.sp,
                lineHeight = 18.sp,
                fontFamily = FontFamily.Serif,
            )
        }
    }
}

private val keyRows = listOf("QWERTYUIOP", "ASDFGHJKL", "ZXCVBNM")

@Composable
private fun Keyboard(e: EssaySession, enabled: Boolean) {
    val dim by animateFloatAsState(if (enabled) 1f else 0.4f, label = "kbd")
    Column(
        Modifier
            .fillMaxSize()
            .graphicsLayer { alpha = dim }
            .background(Color(0xFF0E1324))
            .pointerInput(Unit) {
                // Every finger down is a keystroke, so two-thumb mashing counts double.
                awaitPointerEventScope {
                    while (true) {
                        val ev = awaitPointerEvent()
                        ev.changes.forEach { c ->
                            if (c.changedToDown()) {
                                c.consume()
                                e.tap()
                            }
                        }
                    }
                }
            }
            .padding(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        var index = 0
        keyRows.forEach { row ->
            Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally)) {
                row.forEach { ch ->
                    val k = index++
                    val lit = k == e.flashKey
                    Box(
                        Modifier
                            .weight(1f, fill = false)
                            .width(30.dp)
                            .fillMaxHeight()
                            .graphicsLayer { if (lit) { scaleX = 0.9f; scaleY = 0.9f } }
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (lit) TaffColors.Fox else Color(0xFF2A3150)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("$ch", color = if (lit) Color.Black else Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    }
                }
            }
        }
        Box(
            Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(6.dp)).background(Color(0xFF2A3150)),
            contentAlignment = Alignment.Center,
        ) {
            Text(if (enabled) "MASH ANYWHERE ⌨️" else "…", color = TaffColors.Muted, fontSize = 12.sp, fontFamily = FontFamily.Monospace)
        }
    }
}

@Composable
private fun DistractionPopup(e: EssaySession, r: EssayRun, modifier: Modifier) {
    val d = r.distraction
    AnimatedVisibility(
        visible = d != null && e.phase == EssayPhase.RUNNING,
        enter = slideInVertically { -it } + fadeIn(),
        exit = fadeOut(),
        modifier = modifier,
    ) {
        val shown = d ?: return@AnimatedVisibility
        val wobble by animateFloatAsState(1f, spring(dampingRatio = Spring.DampingRatioHighBouncy), label = "pop")
        Column(
            Modifier
                .padding(horizontal = 14.dp)
                .fillMaxWidth()
                .graphicsLayer { scaleX = wobble; scaleY = wobble }
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xF7FFFFFF))
                .border(2.dp, TaffColors.Fox, RoundedCornerShape(16.dp))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(shown.emoji, fontSize = 26.sp)
                Column(Modifier.weight(1f).padding(start = 8.dp)) {
                    Text(shown.title, color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Text(shown.body, color = Color(0xFF333333), fontSize = 12.sp)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Pill("✕ Ignore", Modifier.weight(1f), color = TaffColors.Blue) { e.dismiss(peek = false) }
                Pill("Peek (+${shown.lookPenaltyMs / 1000.0}s)", Modifier.weight(1f), color = Color(0xFFE0E0E0), textColor = Color.Black) { e.dismiss(peek = true) }
            }
        }
    }
}

@Composable
private fun WordChoiceCard(r: EssayRun, e: EssaySession, modifier: Modifier) {
    val c = r.choice ?: return
    androidx.compose.runtime.key(c.sentence) {
        Column(
            modifier
                .padding(10.dp)
                .springIn()
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0xFF1A237E))
                .border(2.dp, GoldC, RoundedCornerShape(14.dp))
                .padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text("Pick the strongest word", color = GoldC, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            Text(c.sentence, color = Color.White, fontSize = 16.sp, fontFamily = FontFamily.Serif, textAlign = TextAlign.Center)
            r.choiceOptions.forEachIndexed { i, opt ->
                Pill(opt, Modifier.fillMaxWidth().springIn(i + 1), color = Color(0xFF283593)) { e.answer(opt) }
            }
        }
    }
}

@Composable
private fun ResultCard(e: EssaySession, res: com.charlietaff.mytalkingtaff.game.EssayResult, modifier: Modifier) {
    val r = e.run ?: return
    Column(
        modifier
            .padding(10.dp)
            .springIn()
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xF00B1226))
            .border(2.dp, if (res.grade >= Grade.A) GoldC else Color(0x55FFFFFF), RoundedCornerShape(16.dp))
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(res.grade.label, color = if (res.grade >= Grade.A) GoldC else Color.White, fontWeight = FontWeight.Black, fontSize = 54.sp)
        Text(EssayRun.formatTime(res.timeMs), color = Color.White, fontSize = 22.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
        when {
            res.isPb && res.previousPb != null -> Text("NEW PB! (${EssayRun.formatDelta(res.timeMs - res.previousPb)})", color = Green, fontWeight = FontWeight.Bold)
            res.isPb -> Text("First run on the board!", color = Green, fontWeight = FontWeight.Bold)
            res.previousPb != null -> Text("PB ${EssayRun.formatTime(res.previousPb)} (${EssayRun.formatDelta(res.timeMs - res.previousPb)})", color = Red)
        }
        Text(
            "Par ${EssayRun.formatTime(r.parMs)} · Quality ${r.quality}% · Ignored ${r.distractionsIgnored} · Peeked ${r.distractionsPeeked}",
            color = TaffColors.Muted, fontSize = 11.sp, textAlign = TextAlign.Center,
        )
        Text("+${res.coins} Fox Coins", color = GoldC, fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Pill("🔁 Retry", color = TaffColors.Fox, textColor = Color.Black) { e.start(r.topic) }
            Pill("Choose essay") { e.backToSelect() }
        }
    }
}

@Composable
private fun Countdown(n: Int) {
    Box(Modifier.fillMaxSize().background(Color(0x99000000)), contentAlignment = Alignment.Center) {
        androidx.compose.runtime.key(n) {
            AnimatedVisibility(visible = true, enter = scaleIn(initialScale = 2f) + fadeIn()) {
                Text(if (n > 0) "$n" else "GO!", color = GoldC, fontWeight = FontWeight.Black, fontSize = 96.sp)
            }
        }
    }
}
