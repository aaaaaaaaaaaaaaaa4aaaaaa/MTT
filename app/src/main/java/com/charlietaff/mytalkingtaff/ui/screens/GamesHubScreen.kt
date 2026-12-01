package com.charlietaff.mytalkingtaff.ui.screens

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.charlietaff.mytalkingtaff.ui.fx.springIn
import com.charlietaff.mytalkingtaff.ui.fx.springPress
import com.charlietaff.mytalkingtaff.ui.theme.TaffColors

data class HubEntry(val key: String, val emoji: String, val title: String, val blurb: String, val c1: Color, val c2: Color)

/** Arcade hub for the original mini-games: chess, 8-ball, penalties and the Kali terminal. */
@Composable
fun GamesHubScreen(entries: List<HubEntry>, onOpen: (String) -> Unit) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(160.dp),
        modifier = Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF071233), TaffColors.Night))),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Text("Taff's Arcade", color = Color.White, fontWeight = FontWeight.Black, fontSize = 24.sp, modifier = Modifier.padding(bottom = 4.dp))
        }
        itemsIndexed(entries) { i, e ->
            val src = remember { MutableInteractionSource() }
            Column(
                Modifier
                    .fillMaxWidth()
                    .springIn(i)
                    .springPress(src)
                    .clip(RoundedCornerShape(18.dp))
                    .background(Brush.linearGradient(listOf(e.c1, e.c2)))
                    .border(1.dp, Color(0x33FFFFFF), RoundedCornerShape(18.dp))
                    .clickable(interactionSource = src, indication = LocalIndication.current) { onOpen(e.key) }
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(e.emoji, fontSize = 40.sp)
                Text(e.title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                Text(e.blurb, color = Color(0xCCFFFFFF), fontSize = 12.sp)
            }
        }
    }
}
