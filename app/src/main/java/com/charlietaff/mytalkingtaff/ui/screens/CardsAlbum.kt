package com.charlietaff.mytalkingtaff.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.charlietaff.mytalkingtaff.TaffViewModel
import com.charlietaff.mytalkingtaff.cards.Card
import com.charlietaff.mytalkingtaff.cards.CardCatalog
import com.charlietaff.mytalkingtaff.cards.CardSet
import com.charlietaff.mytalkingtaff.cards.CardStat
import com.charlietaff.mytalkingtaff.cards.Rarity
import com.charlietaff.mytalkingtaff.game.CardSession
import com.charlietaff.mytalkingtaff.game.PlayerState
import com.charlietaff.mytalkingtaff.ui.Pill
import com.charlietaff.mytalkingtaff.ui.cards.LockedCardView
import com.charlietaff.mytalkingtaff.ui.cards.TaffCardView
import com.charlietaff.mytalkingtaff.ui.cards.color
import com.charlietaff.mytalkingtaff.ui.theme.TaffColors

private enum class AlbumFilter(val label: String) { ALL("All"), OWNED("Owned"), MISSING("Missing") }

/** The album: every card in the game, grouped by set, with filters and progress. */
@Composable
fun CardsAlbum(vm: TaffViewModel, cs: CardSession, p: PlayerState) {
    var filter by rememberSaveable { mutableStateOf(AlbumFilter.ALL) }
    var rarity by rememberSaveable { mutableStateOf<Rarity?>(null) }
    var detail by remember { mutableStateOf<Card?>(null) }

    val total = CardCatalog.all.size
    val setsDone = CardSet.entries.count { s -> CardCatalog.setComplete(s) { p.cardCount(it) } }

    LazyVerticalGrid(
        columns = GridCells.Adaptive(104.dp),
        modifier = Modifier.fillMaxHeight().fillMaxWidth(),
        contentPadding = PaddingValues(12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("${p.uniqueCards}/$total cards", color = Color.White, fontWeight = FontWeight.Black, fontSize = 20.sp, modifier = Modifier.weight(1f))
                    Text("$setsDone/${CardSet.entries.size} sets", color = TaffColors.Gold, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
                Box(Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)).background(Color(0x33FFFFFF))) {
                    Box(Modifier.fillMaxWidth(p.uniqueCards.toFloat() / total).fillMaxHeight().background(TaffColors.Kali))
                }
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    AlbumFilter.entries.forEach { f ->
                        Pill(f.label, color = if (filter == f) TaffColors.Blue else TaffColors.PanelHigh) { filter = f }
                    }
                    Pill("Any colour", color = if (rarity == null) TaffColors.Blue else TaffColors.PanelHigh) { rarity = null }
                    Rarity.entries.forEach { r ->
                        Pill(
                            r.label, color = if (rarity == r) r.color() else TaffColors.PanelHigh,
                            textColor = if (rarity == r) Color.Black else r.color(),
                        ) { rarity = if (rarity == r) null else r }
                    }
                }
            }
        }
        CardSet.entries.forEach { set ->
            val cards = CardCatalog.bySet.getValue(set).filter { c ->
                val owned = p.cardCount(c.id) > 0
                (rarity == null || c.rarity == rarity) &&
                    when (filter) {
                        AlbumFilter.ALL -> true
                        AlbumFilter.OWNED -> owned
                        AlbumFilter.MISSING -> !owned
                    }
            }
            if (cards.isNotEmpty()) {
                val all = CardCatalog.bySet.getValue(set)
                val have = all.count { p.cardCount(it.id) > 0 }
                item(key = "hdr_${set.name}", span = { GridItemSpan(maxLineSpan) }) {
                    Row(Modifier.padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("${set.emoji} ${set.label}", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp, modifier = Modifier.weight(1f))
                        Text(
                            if (have == all.size) "COMPLETE ✓  +${cs.setBonus(set)}🦊 bonus" else "$have/${all.size}",
                            color = if (have == all.size) TaffColors.Gold else TaffColors.Muted, fontSize = 12.sp, fontFamily = FontFamily.Monospace,
                        )
                    }
                }
                items(cards, key = { it.id }) { c ->
                    val count = p.cardCount(c.id)
                    if (count > 0) {
                        TaffCardView(
                            c, Modifier.clickable { detail = c }, foil = p.foilCount(c.id) > 0, compact = true, count = count,
                        )
                    } else {
                        LockedCardView(c)
                    }
                }
            }
        }
    }

    detail?.let { c -> CardDetailDialog(vm, cs, c, p) { detail = null } }
}

@Composable
private fun CardDetailDialog(vm: TaffViewModel, cs: CardSession, card: Card, p: PlayerState, onDismiss: () -> Unit) {
    val tilt by vm.tilt.tilt.collectAsStateWithLifecycle()
    val count = p.cardCount(card.id)
    val foil = p.foilCount(card.id) > 0
    val spares = cs.spares(p, card)
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        BoxWithConstraints(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
            val cardWidth = minOf(maxWidth * 0.78f, maxHeight * 0.6f * 5f / 7f, 340.dp)
            Column(
                Modifier.clip(RoundedCornerShape(20.dp)).background(Color(0xF00B1226)).padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                TaffCardView(card, Modifier.width(cardWidth), foil = foil, sheen = 0.5f + tilt.first * 0.5f)
                Text(
                    "${card.set.emoji} ${card.set.label} · you own $count" + if (foil) " (foil)" else "",
                    color = TaffColors.Muted, fontSize = 12.sp, textAlign = TextAlign.Center,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    CardStat.entries.forEach { s ->
                        Text("${s.emoji} ${s.label}", color = TaffColors.Muted, fontSize = 10.sp, fontStyle = FontStyle.Normal)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (spares > 0) {
                        Pill("Squish $spares spare${if (spares == 1) "" else "s"} · +${spares * card.rarity.squish} 🦊", color = TaffColors.Kali, textColor = Color.Black) { cs.squish(card) }
                    }
                    Pill("Close", onClick = onDismiss)
                }
            }
        }
    }
}
