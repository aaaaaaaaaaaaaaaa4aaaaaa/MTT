package com.charlietaff.mytalkingtaff.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.charlietaff.mytalkingtaff.TaffViewModel
import com.charlietaff.mytalkingtaff.chess.AiTier
import com.charlietaff.mytalkingtaff.game.Achievements
import com.charlietaff.mytalkingtaff.game.ItemKind
import com.charlietaff.mytalkingtaff.game.PlayerState
import com.charlietaff.mytalkingtaff.game.Shop
import com.charlietaff.mytalkingtaff.game.ShopItem
import com.charlietaff.mytalkingtaff.game.Stat
import com.charlietaff.mytalkingtaff.ui.CharlieView
import com.charlietaff.mytalkingtaff.ui.CoinBadge
import com.charlietaff.mytalkingtaff.ui.Pill
import com.charlietaff.mytalkingtaff.ui.theme.TaffColors

/** Fox Coin shop, achievements tracker and career stats. */
@Composable
fun ShopScreen(vm: TaffViewModel) {
    val player by vm.player.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableIntStateOf(0) }
    Column(Modifier.fillMaxSize().background(TaffColors.Night)) {
        Row(Modifier.fillMaxWidth().height(150.dp), verticalAlignment = Alignment.CenterVertically) {
            CharlieView(vm, Modifier.weight(1f).fillMaxSize(), subtitles = true)
            Column(Modifier.padding(12.dp), horizontalAlignment = Alignment.End) {
                CoinBadge(player.coins)
                Spacer(Modifier.height(6.dp))
                Text("${player.achievements.size}/${Achievements.all.size} 🏆", color = TaffColors.Gold, fontSize = 13.sp)
            }
        }
        TabRow(selectedTabIndex = tab, containerColor = TaffColors.Panel) {
            listOf("Shop", "Achievements", "Stats").forEachIndexed { i, label ->
                Tab(selected = tab == i, onClick = { tab = i }, text = { Text(label) })
            }
        }
        when (tab) {
            0 -> ShopGrid(vm, player)
            1 -> AchievementList(player)
            else -> StatsList(player)
        }
    }
}

@Composable
private fun ShopGrid(vm: TaffViewModel, player: PlayerState) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(160.dp),
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(10.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        ItemKind.entries.forEach { kind ->
            item(span = { GridItemSpan(maxLineSpan) }) {
                Text(kind.title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp, modifier = Modifier.padding(top = 6.dp))
            }
            items(Shop.all.filter { it.kind == kind }) { item -> ShopCard(vm, player, item) }
        }
    }
}

@Composable
private fun ShopCard(vm: TaffViewModel, player: PlayerState, item: ShopItem) {
    val owned = item.id in player.owned
    val equipped = vm.isEquipped(player, item)
    Column(
        Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(TaffColors.Panel)
            .border(1.dp, if (equipped) TaffColors.Kali else Color(0x22FFFFFF), RoundedCornerShape(14.dp))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(item.emoji, fontSize = 28.sp)
        Text(item.title, fontWeight = FontWeight.Bold, color = Color.White, fontSize = 14.sp)
        Text(item.blurb, color = TaffColors.Muted, fontSize = 11.sp, minLines = 2, maxLines = 2)
        val label = when {
            equipped && item.kind == ItemKind.ACCESSORY -> "Wearing ✓ (tap to remove)"
            equipped -> "Equipped ✓"
            owned -> if (item.kind == ItemKind.ACCESSORY) "Wear" else "Equip"
            else -> "Buy · ${item.price} 🦊"
        }
        val canAct = !(equipped && item.kind != ItemKind.ACCESSORY)
        Pill(
            label,
            Modifier.fillMaxWidth(),
            color = when {
                equipped -> TaffColors.Kali.copy(alpha = 0.3f)
                owned -> TaffColors.Blue
                player.coins >= item.price -> TaffColors.Fox
                else -> TaffColors.PanelHigh
            },
            textColor = if (!owned && player.coins >= item.price) Color.Black else Color.White,
            enabled = canAct,
        ) { vm.buyOrEquip(item) }
    }
}

@Composable
private fun AchievementList(player: PlayerState) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(300.dp),
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(Achievements.all) { a ->
            val done = a.id in player.achievements
            val (cur, goal) = a.progress(player)
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (done) Color(0xFF2A2410) else TaffColors.Panel)
                    .padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(if (done) "🏆" else "🔒", fontSize = 24.sp, modifier = Modifier.size(36.dp))
                Spacer(Modifier.width(8.dp))
                Column(Modifier.weight(1f)) {
                    Text(a.title, fontWeight = FontWeight.Bold, color = if (done) TaffColors.Gold else Color.White, fontSize = 14.sp)
                    Text(a.description, color = TaffColors.Muted, fontSize = 11.sp)
                    Spacer(Modifier.height(4.dp))
                    LinearProgressIndicator(
                        progress = { if (goal == 0) 1f else cur.toFloat() / goal },
                        modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(3.dp)),
                        color = if (done) TaffColors.Gold else TaffColors.Blue,
                        trackColor = Color(0x33FFFFFF),
                    )
                }
                Spacer(Modifier.width(8.dp))
                Text("$cur/$goal\n+${a.reward}🦊", color = TaffColors.Muted, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
            }
        }
    }
}

@Composable
private fun StatsList(player: PlayerState) {
    val rows = buildList {
        AiTier.entries.forEach { add("Chess wins · ${it.label}" to player.stat(Stat.chessWin(it))) }
        add("Chess losses" to player.stat(Stat.CHESS_LOSS))
        add("Chess draws" to player.stat(Stat.CHESS_DRAW))
        add("Penalties scored" to player.stat(Stat.PEN_GOALS))
        add("Penalties saved" to player.stat(Stat.PEN_SAVES))
        add("Best penalty streak" to player.stat(Stat.PEN_BEST_STREAK))
        add("Fortunes shaken" to player.stat(Stat.FORTUNES))
        add("Vardy parties" to player.stat(Stat.VARDY_PARTY))
        add("Terminal commands" to player.stat(Stat.TERMINAL))
        add("Pokes" to player.stat(Stat.POKES))
        add("Spins & launches" to player.stat(Stat.SPINS))
        add("Root overclocks" to player.stat(Stat.OVERCLOCKS))
        add("Energy fed" to player.stat(Stat.FEEDS))
        add("Soundboard hits" to player.stat(Stat.SOUNDBOARD))
        add("Check-in streak" to player.checkInStreak)
        add("Beat the Taff played" to player.stat(Stat.QUIZ_PLAYED))
        add("Beat the Taff wins" to player.stat(Stat.QUIZ_WINS))
        add("sudo all-in wins" to player.stat(Stat.QUIZ_ROOT_WINS))
        add("Quiz answers correct" to player.stat(Stat.QUIZ_CORRECT))
        add("Best Cash Builder pot" to player.stat(Stat.QUIZ_BEST_POT))
        add("Biggest quiz prize" to player.stat(Stat.QUIZ_BEST_PRIZE))
        add("Film hot-takes heard" to player.stat(Stat.FILM_TAKES))
        add("Film trivia correct" to player.stat(Stat.FILM_TRIVIA_CORRECT))
        add("Scene pitches" to player.stat(Stat.PITCHES))
        add("Voice lines played" to player.stat(Stat.LINES_PLAYED))
        add("Things you made Taff say" to player.stat(Stat.CUSTOM_SAYS))
        add("Liked lines" to player.likedLines.size)
        add("Essays speedrun" to player.stat(Stat.ESSAYS_DONE))
        add("Essay A*s" to player.stat(Stat.ESSAY_A_STARS))
        add("Essay PBs beaten" to player.stat(Stat.ESSAY_PBS))
        add("Distractions ignored" to player.stat(Stat.ESSAY_IGNORED))
        add("Cards collected" to player.uniqueCards)
        add("Card packs opened" to player.stat(Stat.CARD_PACKS))
        add("Card battles won" to player.stat(Stat.CARD_WINS))
        add("Races vs Big Steve" to player.stat(Stat.RACES))
        add("Wins vs Big Steve" to player.stat(Stat.RACE_WINS))
    }
    LazyVerticalGrid(
        columns = GridCells.Adaptive(300.dp),
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        items(rows) { (label, value) ->
            Row(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                Text(label, color = Color.White, modifier = Modifier.weight(1f), fontSize = 14.sp)
                Text("$value", color = TaffColors.Kali, fontFamily = FontFamily.Monospace, fontSize = 14.sp)
            }
        }
    }
}
