package com.charlietaff.mytalkingtaff.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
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
import com.charlietaff.mytalkingtaff.audio.Sfx
import com.charlietaff.mytalkingtaff.cards.CardCatalog
import com.charlietaff.mytalkingtaff.cards.PackEngine
import com.charlietaff.mytalkingtaff.cards.PackType
import com.charlietaff.mytalkingtaff.cards.Rarity
import com.charlietaff.mytalkingtaff.game.CardSession
import com.charlietaff.mytalkingtaff.game.CardsTab
import com.charlietaff.mytalkingtaff.game.PackOpening
import com.charlietaff.mytalkingtaff.game.PlayerState
import com.charlietaff.mytalkingtaff.game.Stat
import com.charlietaff.mytalkingtaff.ui.CharlieView
import com.charlietaff.mytalkingtaff.ui.CoinBadge
import com.charlietaff.mytalkingtaff.ui.Pill
import com.charlietaff.mytalkingtaff.ui.cards.FlipCard
import com.charlietaff.mytalkingtaff.ui.cards.PackBox
import com.charlietaff.mytalkingtaff.ui.cards.TaffCardBack
import com.charlietaff.mytalkingtaff.ui.cards.TaffCardView
import com.charlietaff.mytalkingtaff.ui.cards.color
import com.charlietaff.mytalkingtaff.ui.fx.FxEvent
import com.charlietaff.mytalkingtaff.ui.fx.springIn
import com.charlietaff.mytalkingtaff.ui.theme.TaffColors
import kotlinx.coroutines.delay

/** Taff Cards: packs, the album and the Top Taff battle game. */
@Composable
fun CardsScreen(vm: TaffViewModel) {
    val cs = vm.cards
    val player by vm.player.collectAsStateWithLifecycle()
    BackHandler(enabled = cs.opening != null) { cs.closeOpening() }
    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF0B1226), Color(0xFF151B33))))) {
        Column(Modifier.fillMaxSize()) {
            TabRow(selectedTabIndex = cs.tab.ordinal, containerColor = TaffColors.Panel) {
                CardsTab.entries.forEach { t ->
                    Tab(
                        selected = cs.tab == t, onClick = { cs.tab = t },
                        text = { Text(t.label + if (t == CardsTab.ALBUM) " ${player.uniqueCards}/${CardCatalog.all.size}" else "", fontSize = 13.sp, maxLines = 1) },
                    )
                }
            }
            when (cs.tab) {
                CardsTab.PACKS -> PacksTab(vm, cs, player)
                CardsTab.ALBUM -> CardsAlbum(vm, cs, player)
                CardsTab.BATTLE -> CardsBattle(vm, cs, player)
            }
        }
        if (cs.opening != null) PackOpeningOverlay(vm, cs)
    }
}

@Composable
private fun PacksTab(vm: TaffViewModel, cs: CardSession, p: PlayerState) {
    val tilt by vm.tilt.tilt.collectAsStateWithLifecycle()
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            CharlieView(vm, Modifier.size(110.dp, 130.dp), subtitles = false)
            Column(Modifier.weight(1f).padding(start = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                CoinBadge(p.coins)
                Text("What Taff will YOU get to squish?", color = Color.White, fontWeight = FontWeight.Black, fontSize = 17.sp)
                Text(
                    "${p.uniqueCards}/${CardCatalog.all.size} cards · ${p.stat(Stat.CARD_PACKS)} packs opened",
                    color = TaffColors.Muted, fontSize = 12.sp,
                )
                val purpleIn = (PackEngine.PURPLE_PITY - p.stat(Stat.PITY_PURPLE)).coerceAtLeast(1)
                val orangeIn = (PackEngine.ORANGE_PITY - p.stat(Stat.PITY_ORANGE)).coerceAtLeast(1)
                Text(
                    "Guaranteed Purple+ within $purpleIn pack${if (purpleIn == 1) "" else "s"} · Orange within $orangeIn",
                    color = TaffColors.Muted, fontSize = 11.sp,
                )
            }
        }
        vm.character.subtitle?.let {
            Text(it, color = Color.White, fontSize = 12.sp, modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(Color(0x33FFFFFF)).padding(8.dp))
        }
        PackType.entries.forEachIndexed { i, type ->
            val affordable = if (type.daily) cs.dailyAvailable(p) else p.coins >= type.price
            Row(
                Modifier.fillMaxWidth().springIn(i).clip(RoundedCornerShape(16.dp)).background(TaffColors.Panel)
                    .border(1.dp, Color(0x22FFFFFF), RoundedCornerShape(16.dp)).padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                PackBox(type, Modifier.size(118.dp), tilt)
                Column(Modifier.weight(1f).padding(start = 12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(type.title, color = Color.White, fontWeight = FontWeight.Black, fontSize = 17.sp)
                    Text(type.tagline, color = TaffColors.Muted, fontSize = 12.sp)
                    val label = when {
                        type.daily && affordable -> "Open Taff Up! · FREE"
                        type.daily -> "Back tomorrow"
                        affordable -> "Open Taff Up! · ${type.price} 🦊"
                        else -> "Need ${type.price - p.coins} more 🦊"
                    }
                    Pill(label, Modifier.fillMaxWidth(), color = if (affordable) TaffColors.Fox else TaffColors.PanelHigh, textColor = if (affordable) Color.Black else Color.White, enabled = affordable || !type.daily) {
                        cs.openPack(type)
                    }
                }
            }
        }
        val spareValue = cs.spareValue(p)
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(TaffColors.Panel).padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text("Squish With Taff", color = Color.White, fontWeight = FontWeight.Bold)
                Text(
                    if (spareValue > 0) "${cs.spareCount(p)} spare cards are worth $spareValue 🦊" else "No spare copies yet. Duplicates show up here.",
                    color = TaffColors.Muted, fontSize = 12.sp,
                )
            }
            Pill("Squish spares", color = TaffColors.Kali, textColor = Color.Black, enabled = spareValue > 0) { cs.squishAll() }
        }
        Text(
            "Rarities follow the box: Blue, Silver, Purple, Orange. Foil copies (8%) get +8% on every stat in battle.",
            color = TaffColors.Muted, fontSize = 11.sp,
        )
    }
}

/** The full-screen pack ceremony: the box, then every card turned over one by one, then a summary. */
@Composable
private fun PackOpeningOverlay(vm: TaffViewModel, cs: CardSession) {
    val op = cs.opening ?: return
    val player by vm.player.collectAsStateWithLifecycle()
    val tilt by vm.tilt.tilt.collectAsStateWithLifecycle()
    var stage by remember(op) { mutableIntStateOf(0) } // 0 box, 1 reveal, 2 summary
    var index by remember(op) { mutableIntStateOf(0) }
    var flipped by remember(op, index) { mutableStateOf(false) }
    var tearing by remember(op) { mutableStateOf(false) }

    LaunchedEffect(tearing) {
        if (!tearing) return@LaunchedEffect
        vm.sfx.play(Sfx.WHOOSH)
        vm.haptics.buzz(com.charlietaff.mytalkingtaff.device.Buzz.RUMBLE)
        vm.character.shake(500)
        vm.fx(FxEvent.Sparks(0.5f, 0.4f))
        delay(650)
        stage = 1
    }

    BoxWithConstraints(
        Modifier.fillMaxSize().background(Brush.radialGradient(listOf(Color(0xFF1B2447), Color(0xFF05070F)), center = Offset(500f, 700f), radius = 1600f))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                when (stage) {
                    1 -> if (!flipped) {
                        flipped = true
                        cs.onReveal(op.pulls[index], op.isNew[index])
                    } else if (index + 1 < op.pulls.size) {
                        index++
                    } else {
                        stage = 2
                    }
                }
            },
    ) {
        // Charlie reacts in the corner.
        CharlieView(vm, Modifier.align(Alignment.TopEnd).size(100.dp, 120.dp), subtitles = false)
        vm.character.subtitle?.let {
            Text(
                it, color = Color.White, fontSize = 13.sp, textAlign = TextAlign.Center,
                modifier = Modifier.align(Alignment.TopStart).padding(start = 12.dp, top = 16.dp, end = 112.dp),
            )
        }
        when (stage) {
            0 -> {
                val t by animateFloatAsState(if (tearing) 1f else 0f, tween(600), label = "tear")
                val boxSize = minOf(240.dp, maxHeight * 0.42f)
                Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(20.dp)) {
                    PackBox(
                        op.type,
                        Modifier.size(boxSize).graphicsLayer { scaleX = 1f + 0.35f * t; scaleY = 1f + 0.35f * t; alpha = 1f - t; rotationZ = t * 8f },
                        tilt,
                    )
                    Text(op.type.title, color = Color.White, fontWeight = FontWeight.Black, fontSize = 20.sp)
                    Pill("Open Taff Up!", Modifier.width(240.dp).height(56.dp), color = TaffColors.Fox, textColor = Color.Black, enabled = !tearing) { tearing = true }
                }
            }
            1 -> {
                val pull = op.pulls[index]
                val rar = pull.card.rarity
                val enter = remember(index) { Animatable(0f) }
                LaunchedEffect(index) { enter.animateTo(1f, spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMedium)) }
                // The rarity colour glows behind the card.
                val glow by animateFloatAsState(if (flipped) 1f else 0.45f, tween(500), label = "glow")
                val cardWidth = minOf(maxWidth * 0.7f, maxHeight * 0.58f * 5f / 7f)
                Box(
                    Modifier.align(Alignment.Center).size(360.dp).graphicsLayer { alpha = glow }
                        .background(Brush.radialGradient(listOf(rar.color().copy(alpha = if (rar.ordinal >= Rarity.PURPLE.ordinal || flipped) 0.55f else 0.12f), Color.Transparent))),
                )
                Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    FlipCard(
                        showFace = flipped,
                        modifier = Modifier.width(cardWidth).graphicsLayer { translationY = (1f - enter.value) * 500f; alpha = enter.value.coerceIn(0f, 1f) },
                        back = { TaffCardBack(Modifier.fillMaxWidth(), glow = if (rar.ordinal >= Rarity.PURPLE.ordinal) rar.color() else null) },
                        face = { TaffCardView(pull.card, Modifier.fillMaxWidth(), foil = pull.foil, sheen = 0.5f + tilt.first * 0.45f) },
                    )
                    Text(
                        when {
                            !flipped -> "Tap to flip"
                            op.isNew[index] -> "NEW! · ${rar.label}"
                            else -> "Spare · worth ${rar.squish} 🦊"
                        },
                        color = if (flipped && op.isNew[index]) TaffColors.Kali else Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp,
                    )
                }
                Text("${index + 1} / ${op.pulls.size}", Modifier.align(Alignment.BottomCenter).padding(bottom = 22.dp), color = TaffColors.Muted, fontFamily = FontFamily.Monospace)
                Pill("Skip", Modifier.align(Alignment.BottomEnd).padding(14.dp)) { stage = 2 }
            }
            else -> OpeningSummary(vm, cs, op, player)
        }
    }
}

@Composable
private fun OpeningSummary(vm: TaffViewModel, cs: CardSession, op: PackOpening, p: PlayerState) {
    val newCount = op.isNew.count { it }
    val best = op.pulls.maxOf { it.card.rarity.ordinal }
    Column(Modifier.fillMaxSize().padding(12.dp).padding(top = 90.dp), verticalArrangement = Arrangement.spacedBy(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text("Pack opened!", color = Color.White, fontWeight = FontWeight.Black, fontSize = 22.sp)
        Text(
            "$newCount new · ${op.pulls.size - newCount} spare · best pull: ${Rarity.entries[best].label}",
            color = TaffColors.Muted, fontSize = 13.sp,
        )
        if (op.newSets.isNotEmpty()) {
            Text("SET COMPLETE: ${op.newSets.joinToString { it.label }}  +${op.setBonus} 🦊", color = TaffColors.Gold, fontWeight = FontWeight.Bold, fontSize = 13.sp, textAlign = TextAlign.Center)
        }
        LazyVerticalGrid(
            columns = GridCells.Fixed(if (op.pulls.size > 5) 4 else 3), modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(op.pulls.size) { i ->
                val pull = op.pulls[i]
                Box(Modifier.springIn(i)) {
                    TaffCardView(pull.card, foil = pull.foil, compact = true)
                    if (op.isNew[i]) {
                        Text(
                            "NEW", Modifier.align(Alignment.TopStart).padding(6.dp).clip(RoundedCornerShape(6.dp)).background(TaffColors.Kali).padding(horizontal = 5.dp, vertical = 1.dp),
                            color = Color.Black, fontWeight = FontWeight.Black, fontSize = 9.sp,
                        )
                    }
                }
            }
        }
        val spare = cs.spareValue(p)
        if (spare > 0) Pill("Squish spares · +$spare 🦊", Modifier.fillMaxWidth(), color = TaffColors.Kali, textColor = Color.Black) { cs.squishAll() }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            val again = if (op.type.daily) PackType.STANDARD else op.type
            val canAgain = p.coins >= again.price
            Pill("Done", Modifier.weight(1f)) { cs.closeOpening() }
            Pill("Another ${again.title} · ${again.price} 🦊", Modifier.weight(2f), color = TaffColors.Fox, textColor = Color.Black, enabled = canAgain) {
                cs.closeOpening()
                cs.openPack(again)
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}
