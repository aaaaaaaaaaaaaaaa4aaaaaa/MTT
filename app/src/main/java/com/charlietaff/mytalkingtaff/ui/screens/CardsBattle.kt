package com.charlietaff.mytalkingtaff.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.charlietaff.mytalkingtaff.R
import com.charlietaff.mytalkingtaff.TaffViewModel
import com.charlietaff.mytalkingtaff.cards.BattleOutcome
import com.charlietaff.mytalkingtaff.cards.BattlePhase
import com.charlietaff.mytalkingtaff.cards.BattleSide
import com.charlietaff.mytalkingtaff.cards.CardBattle
import com.charlietaff.mytalkingtaff.cards.CardStat
import com.charlietaff.mytalkingtaff.cards.Difficulty
import com.charlietaff.mytalkingtaff.cards.Fighter
import com.charlietaff.mytalkingtaff.cards.Rival
import com.charlietaff.mytalkingtaff.cards.RivalDecks
import com.charlietaff.mytalkingtaff.game.CardSession
import com.charlietaff.mytalkingtaff.game.PlayerState
import com.charlietaff.mytalkingtaff.game.Stat
import com.charlietaff.mytalkingtaff.ui.Pill
import com.charlietaff.mytalkingtaff.ui.cards.FlipCard
import com.charlietaff.mytalkingtaff.ui.cards.TaffCardBack
import com.charlietaff.mytalkingtaff.ui.cards.TaffCardView
import com.charlietaff.mytalkingtaff.ui.fx.springIn
import com.charlietaff.mytalkingtaff.ui.theme.TaffColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val DECK_SIZE = 5

/** Top Taff: a five-round stat-battle card game against Charlie or Big Steve. */
@Composable
fun CardsBattle(vm: TaffViewModel, cs: CardSession, p: PlayerState) {
    var rival by remember { mutableStateOf(Rival.STEVE) }
    var difficulty by remember { mutableStateOf(Difficulty.EASY) }
    val deck = remember { mutableStateListOf<String>() }
    var battle by remember { mutableStateOf<CardBattle?>(null) }
    var version by remember { mutableIntStateOf(0) }
    var reward by remember { mutableStateOf<Int?>(null) }
    val scope = rememberCoroutineScope()

    val b = battle
    if (b == null) {
        BattleSetup(
            cs, p, rival, difficulty, deck,
            onRival = { rival = it }, onDifficulty = { difficulty = it },
            onFight = {
                val fighters = cs.ownedFighters(p).filter { it.card.id in deck }
                if (fighters.size == DECK_SIZE) {
                    battle = CardBattle(fighters, RivalDecks.build(rival, difficulty), difficulty)
                    reward = null
                    version++
                    cs.onBattleStart(rival)
                }
            },
        )
    } else {
        BattleArena(
            b, version, rival, reward,
            onPlay = { i ->
                if (b.playCard(i)) {
                    version++
                    if (b.chooser == BattleSide.RIVAL) {
                        // The rival names his stat after a beat, so you can see it coming.
                        scope.launch {
                            delay(1100)
                            b.resolve()?.let { cs.onBattleRound(rival, it) }
                            version++
                        }
                    }
                }
            },
            onStat = { stat ->
                b.resolve(stat)?.let { cs.onBattleRound(rival, it) }
                version++
            },
            onNext = {
                b.nextRound()
                version++
                if (b.phase == BattlePhase.DONE && reward == null) {
                    reward = cs.finishBattle(rival, difficulty, b.outcome ?: BattleOutcome.DRAW)
                }
            },
            onRematch = {
                val fighters = cs.ownedFighters(p).filter { it.card.id in deck }
                battle = CardBattle(fighters, RivalDecks.build(rival, difficulty), difficulty)
                reward = null
                version++
                cs.onBattleStart(rival)
            },
            onExit = { battle = null; reward = null },
        )
    }
}

@Composable
private fun RivalAvatar(rival: Rival, size: Int = 48) {
    Image(
        painterResource(if (rival == Rival.STEVE) R.drawable.big_steve_head else R.drawable.taff_head),
        rival.label,
        Modifier.size(size.dp).clip(CircleShape).background(if (rival == Rival.STEVE) Color(0xFF00E054) else TaffColors.DeepBlue)
            .border(2.dp, Color(0x66FFFFFF), CircleShape),
    )
}

@Composable
private fun BattleSetup(
    cs: CardSession,
    p: PlayerState,
    rival: Rival,
    difficulty: Difficulty,
    deck: MutableList<String>,
    onRival: (Rival) -> Unit,
    onDifficulty: (Difficulty) -> Unit,
    onFight: () -> Unit,
) {
    val owned = cs.ownedFighters(p).sortedByDescending { it.power }
    // Cards you squished away no longer count towards the deck.
    val inDeck = owned.count { it.card.id in deck }
    LazyVerticalGrid(
        columns = GridCells.Adaptive(96.dp), modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("TOP TAFF", color = TaffColors.Gold, fontWeight = FontWeight.Black, fontSize = 24.sp)
                Text(
                    "Five rounds. Each round you both play a card, then one of you names a stat: higher number wins. You name the stat on rounds 1, 3 and 5, your rival on 2 and 4.",
                    color = Color.White, fontSize = 12.sp,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Rival.entries.forEach { r ->
                        Row(
                            Modifier.weight(1f).clip(RoundedCornerShape(14.dp))
                                .background(if (rival == r) TaffColors.Blue.copy(alpha = 0.4f) else TaffColors.Panel)
                                .border(2.dp, if (rival == r) TaffColors.Blue else Color.Transparent, RoundedCornerShape(14.dp))
                                .clickable { onRival(r) }.padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RivalAvatar(r, 40)
                            Text(r.label, color = Color.White, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 8.dp))
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Difficulty.entries.forEach { d ->
                        Pill("${d.label} · ${d.reward}🦊", Modifier.weight(1f), color = if (difficulty == d) TaffColors.Fox else TaffColors.PanelHigh, textColor = if (difficulty == d) Color.Black else Color.White) { onDifficulty(d) }
                    }
                }
                Text(
                    "Wins ${p.stat(Stat.CARD_WINS)} of ${p.stat(Stat.CARD_BATTLES)} battles · your deck $inDeck/$DECK_SIZE",
                    color = TaffColors.Muted, fontSize = 12.sp, fontFamily = FontFamily.Monospace,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Pill("Auto-pick best", Modifier.weight(1f), enabled = owned.size >= DECK_SIZE) {
                        deck.clear(); deck.addAll(CardBattle.autoDeck(owned).map { it.card.id })
                    }
                    Pill("Clear", enabled = deck.isNotEmpty()) { deck.clear() }
                    Pill("⚔ Fight!", Modifier.weight(1f), color = TaffColors.Kali, textColor = Color.Black, enabled = inDeck == DECK_SIZE, onClick = onFight)
                }
                if (owned.size < DECK_SIZE) {
                    Text("You need $DECK_SIZE different cards to battle. You have ${owned.size}. Open a pack!", color = Color(0xFFFFB74D), fontSize = 12.sp)
                } else {
                    Text("Tap cards to build your deck:", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
            }
        }
        items(owned, key = { it.card.id }) { f ->
            val picked = f.card.id in deck
            Box(
                Modifier.clip(RoundedCornerShape(12.dp)).border(3.dp, if (picked) TaffColors.Kali else Color.Transparent, RoundedCornerShape(12.dp))
                    .clickable {
                        deck.removeAll { id -> owned.none { it.card.id == id } }
                        if (picked) deck.remove(f.card.id) else if (deck.size < DECK_SIZE) deck.add(f.card.id)
                    },
            ) {
                TaffCardView(f.card, foil = f.foil, compact = true)
                Text(
                    "${f.power}", Modifier.align(Alignment.BottomStart).padding(6.dp).clip(RoundedCornerShape(6.dp)).background(Color(0xCC000000)).padding(horizontal = 5.dp, vertical = 1.dp),
                    color = Color.White, fontSize = 10.sp, fontFamily = FontFamily.Monospace,
                )
            }
        }
    }
}

@Composable
private fun BattleArena(
    b: CardBattle,
    @Suppress("UNUSED_PARAMETER") version: Int, // changes on every move, which makes Compose re-read the mutable battle
    rival: Rival,
    reward: Int?,
    onPlay: (Int) -> Unit,
    onStat: (CardStat) -> Unit,
    onNext: () -> Unit,
    onRematch: () -> Unit,
    onExit: () -> Unit,
) {
    val done = b.phase == BattlePhase.DONE
    val result = b.results.lastOrNull()
    Column(Modifier.fillMaxSize().padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // Scoreboard.
        Row(verticalAlignment = Alignment.CenterVertically) {
            RivalAvatar(rival, 44)
            Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
                Text(rival.label, color = Color.White, fontWeight = FontWeight.Bold)
                Text(if (done) "Final" else "Round ${b.round + 1} of ${b.totalRounds}", color = TaffColors.Muted, fontSize = 12.sp)
            }
            Text("${b.playerScore} – ${b.rivalScore}", color = TaffColors.Gold, fontWeight = FontWeight.Black, fontSize = 28.sp, fontFamily = FontFamily.Monospace)
            Pill("Quit", Modifier.padding(start = 8.dp), onClick = onExit)
        }
        if (done) {
            BattleResult(b, rival, reward, onRematch, onExit)
        } else {
            // The two cards in play, sized to whatever space is left.
            val revealed = b.phase == BattlePhase.RESOLVED
            BoxWithConstraints(Modifier.fillMaxWidth().weight(1f)) {
                val cardW = minOf(maxWidth / 2f - 14.dp, (maxHeight - 26.dp) * 5f / 7f).coerceAtLeast(60.dp)
                Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                    Slot("You") {
                        b.playerCard?.let { f -> TaffCardView(f.card, Modifier.width(cardW), foil = f.foil, compact = true) } ?: EmptySlot(cardW)
                    }
                    Slot(rival.label) {
                        val rc = b.rivalCard
                        if (rc == null) EmptySlot(cardW) else {
                            FlipCard(
                                showFace = revealed,
                                modifier = Modifier.width(cardW),
                                back = { TaffCardBack(Modifier.fillMaxWidth()) },
                                face = { TaffCardView(rc.card, Modifier.fillMaxWidth(), foil = rc.foil, compact = true) },
                            )
                        }
                    }
                }
            }
            // What to do now.
            when (b.phase) {
                BattlePhase.PICK_CARD -> Text("Pick a card from your hand.", color = Color.White, fontWeight = FontWeight.Bold, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
                BattlePhase.PICK_STAT -> {
                    if (b.chooser == BattleSide.PLAYER) {
                        Text("Name a stat, blind to ${rival.label}'s card:", color = Color.White, fontWeight = FontWeight.Bold, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
                        val mine = b.playerCard
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            CardStat.entries.forEach { s ->
                                Pill("${s.emoji} ${mine?.stat(s) ?: ""}", Modifier.weight(1f), color = TaffColors.Blue) { onStat(s) }
                            }
                        }
                    } else {
                        Text("${rival.label} names ${b.rivalStat?.let { "${it.emoji} ${it.label}" } ?: "a stat"}…", color = TaffColors.Fox, fontWeight = FontWeight.Bold, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
                    }
                }
                BattlePhase.RESOLVED -> if (result != null) {
                    val headline = when (result.winner) {
                        BattleSide.PLAYER -> "You win the round!"
                        BattleSide.RIVAL -> "${rival.label} wins the round."
                        null -> "Tie. Nobody scores."
                    }
                    Column(Modifier.fillMaxWidth().springIn(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(headline, color = when (result.winner) { BattleSide.PLAYER -> TaffColors.Kali; BattleSide.RIVAL -> TaffColors.Danger; null -> Color.White }, fontWeight = FontWeight.Black, fontSize = 18.sp)
                        Text("${result.stat.emoji} ${result.stat.label}: ${result.playerValue} vs ${result.rivalValue}", color = Color.White, fontFamily = FontFamily.Monospace)
                        Pill(if (b.round + 1 >= b.totalRounds) "See result" else "Next round ▶", Modifier.fillMaxWidth(), color = TaffColors.Fox, textColor = Color.Black, onClick = onNext)
                    }
                }
                BattlePhase.DONE -> Unit
            }
            // Your hand.
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                itemsIndexed(b.playerHand.toList()) { i, f ->
                    val canPlay = b.phase == BattlePhase.PICK_CARD
                    TaffCardView(
                        f.card,
                        Modifier.width(84.dp).then(if (canPlay) Modifier.clickable { onPlay(i) } else Modifier),
                        foil = f.foil, compact = true,
                    )
                }
            }
        }
    }
}

@Composable
private fun androidx.compose.foundation.layout.RowScope.Slot(label: String, content: @Composable () -> Unit) {
    Column(Modifier.weight(1f).padding(horizontal = 6.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, color = TaffColors.Muted, fontSize = 12.sp)
        content()
    }
}

@Composable
private fun EmptySlot(width: androidx.compose.ui.unit.Dp) {
    Box(
        Modifier.width(width).height(width * 1.4f).clip(RoundedCornerShape(12.dp)).border(2.dp, Color(0x33FFFFFF), RoundedCornerShape(12.dp)),
        contentAlignment = Alignment.Center,
    ) { Text("…", color = TaffColors.Muted, fontSize = 28.sp) }
}

@Composable
private fun BattleResult(b: CardBattle, rival: Rival, reward: Int?, onRematch: () -> Unit, onExit: () -> Unit) {
    val outcome = b.outcome ?: BattleOutcome.DRAW
    Column(
        Modifier.fillMaxWidth().springIn().clip(RoundedCornerShape(18.dp)).background(Color(0xF00B1226)).padding(18.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            when (outcome) {
                BattleOutcome.WIN -> "YOU WIN!"
                BattleOutcome.LOSE -> "${rival.label.uppercase()} WINS"
                BattleOutcome.DRAW -> "DRAW"
            },
            color = when (outcome) { BattleOutcome.WIN -> TaffColors.Gold; BattleOutcome.LOSE -> TaffColors.Danger; BattleOutcome.DRAW -> Color.White },
            fontWeight = FontWeight.Black, fontSize = 30.sp,
        )
        Text("${b.playerScore} – ${b.rivalScore}", color = Color.White, fontSize = 22.sp, fontFamily = FontFamily.Monospace)
        b.results.forEach { r ->
            val mark = when (r.winner) { BattleSide.PLAYER -> "✅"; BattleSide.RIVAL -> "❌"; null -> "➖" }
            Text(
                "$mark R${r.round + 1}: ${r.playerCard.card.name} vs ${r.rivalCard.card.name} · ${r.stat.emoji} ${r.playerValue}–${r.rivalValue}",
                color = Color(0xFFB4BEDA), fontSize = 11.sp, maxLines = 1,
            )
        }
        reward?.let { Text("+$it Fox Coins", color = TaffColors.Gold, fontWeight = FontWeight.Bold) }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Pill("🔁 Rematch", color = TaffColors.Fox, textColor = Color.Black, onClick = onRematch)
            Pill("Change deck", onClick = onExit)
        }
    }
}
