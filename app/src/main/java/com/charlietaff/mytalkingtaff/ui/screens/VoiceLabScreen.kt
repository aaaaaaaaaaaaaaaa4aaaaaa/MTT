package com.charlietaff.mytalkingtaff.ui.screens

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.charlietaff.mytalkingtaff.TaffViewModel
import com.charlietaff.mytalkingtaff.audio.VoicePreset
import com.charlietaff.mytalkingtaff.content.LineCategory
import com.charlietaff.mytalkingtaff.content.VoiceLine
import com.charlietaff.mytalkingtaff.content.VoiceLines
import com.charlietaff.mytalkingtaff.ui.CharlieView
import com.charlietaff.mytalkingtaff.ui.Pill
import com.charlietaff.mytalkingtaff.ui.Stage
import com.charlietaff.mytalkingtaff.ui.lighting
import com.charlietaff.mytalkingtaff.ui.theme.TaffColors
import com.charlietaff.mytalkingtaff.ui.toSet

private val sayIdeas = listOf(
    "Happy birthday, you absolute legend!",
    "Up the Foxes!",
    "Revision can wait. Chess can't.",
    "I am inevitable. And so is Vardy.",
    "This message will self-destruct in five seconds.",
    "Who's a good fox? You are!",
)

/** Voice Lab: make Taff say anything, browse his voice lines, and like your favourites. */
@Composable
fun VoiceLabScreen(vm: TaffViewModel) {
    val player by vm.player.collectAsStateWithLifecycle()
    val tilt by vm.tilt.tilt.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val set = player.roomTheme.toSet()

    DisposableEffect(Unit) { onDispose { vm.stopPlaylist() } }

    Column(Modifier.fillMaxSize().background(TaffColors.Night)) {
        Stage(set, tilt, Modifier.fillMaxWidth().weight(0.36f), parallax = player.parallax) {
            CharlieView(vm, Modifier.fillMaxSize().padding(top = 8.dp), lighting = set.lighting())
        }
        TabRow(selectedTabIndex = tab, containerColor = TaffColors.Panel) {
            listOf("🎙️ Say It", "📚 Lines", "❤️ Liked (${player.likedLines.size})").forEachIndexed { i, label ->
                Tab(selected = tab == i, onClick = { tab = i }, text = { Text(label, fontSize = 12.sp, maxLines = 1) })
            }
        }
        Box(Modifier.fillMaxWidth().weight(0.64f)) {
            when (tab) {
                0 -> SayIt(vm)
                1 -> LineLibrary(vm, player.likedLines)
                else -> LikedLines(vm, player.likedLines)
            }
        }
    }
}

@Composable
private fun SayIt(vm: TaffViewModel) {
    var text by rememberSaveable { mutableStateOf("") }
    var preset by rememberSaveable { mutableStateOf(VoicePreset.STANDARD) }
    val recent = remember { mutableStateListOf<Pair<String, VoicePreset>>() }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text("Make Taff say it", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
        OutlinedTextField(
            value = text,
            onValueChange = { text = it.take(200) },
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("Type anything…") },
            maxLines = 4,
            supportingText = { Text("${text.length}/200", fontSize = 11.sp) },
        )
        Text("Voice", color = TaffColors.Muted, fontSize = 12.sp)
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            VoicePreset.entries.forEach { p ->
                Pill(p.label, color = if (p == preset) TaffColors.Fox else TaffColors.PanelHigh, textColor = if (p == preset) Color.Black else Color.White) { preset = p }
            }
        }
        Pill("🎙️ Say it", Modifier.fillMaxWidth().height(50.dp), color = TaffColors.Blue, enabled = text.isNotBlank()) {
            vm.saySomething(text, preset)
            recent.remove(text.trim() to preset)
            recent.add(0, text.trim() to preset)
            if (recent.size > 6) recent.removeAt(recent.lastIndex)
        }
        Text("Ideas", color = TaffColors.Muted, fontSize = 12.sp)
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            sayIdeas.forEach { idea -> Pill(idea) { text = idea } }
        }
        if (recent.isNotEmpty()) {
            Text("Recent", color = TaffColors.Muted, fontSize = 12.sp)
            recent.forEach { (t, p) ->
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(TaffColors.Panel).padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(t, color = Color.White, fontSize = 13.sp, maxLines = 2)
                        Text(p.label, color = TaffColors.Muted, fontSize = 10.sp)
                    }
                    Pill("▶") { vm.saySomething(t, p) }
                }
            }
        }
    }
}

@Composable
private fun LineLibrary(vm: TaffViewModel, liked: Set<String>) {
    var category by rememberSaveable { mutableStateOf(LineCategory.LEICESTER) }
    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            LineCategory.entries.forEach { c ->
                Pill("${c.emoji} ${c.label}", color = if (c == category) TaffColors.Fox else TaffColors.PanelHigh, textColor = if (c == category) Color.Black else Color.White) { category = c }
            }
        }
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 10.dp, end = 10.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(VoiceLines.inCategory(category), key = { it.id }) { line ->
                LineRow(line, line.id in liked, onPlay = { vm.playLine(line) }, onLike = { vm.toggleLike(line) })
            }
        }
    }
}

@Composable
private fun LikedLines(vm: TaffViewModel, liked: Set<String>) {
    val playing by vm.playlistPlaying.collectAsStateWithLifecycle()
    val lines = VoiceLines.all.filter { it.id in liked }
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Your Taff mixtape", color = Color.White, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            if (playing) {
                Pill("■ Stop", color = TaffColors.Danger) { vm.stopPlaylist() }
            } else {
                Pill("🔀 Shuffle play", color = TaffColors.Kali, textColor = Color.Black, enabled = lines.isNotEmpty()) { vm.playLiked() }
            }
        }
        if (lines.isEmpty()) {
            Text(
                "No likes yet. Tap ♡ on any line in the Lines tab and it lands here. Charlie also slips your liked lines into his idle chatter.",
                color = TaffColors.Muted,
                fontSize = 13.sp,
                modifier = Modifier.padding(horizontal = 14.dp),
            )
        } else {
            LazyColumn(
                Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 10.dp, end = 10.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(lines, key = { it.id }) { line ->
                    LineRow(line, true, onPlay = { vm.playLine(line) }, onLike = { vm.toggleLike(line) })
                }
            }
        }
    }
}

@Composable
private fun LineRow(line: VoiceLine, liked: Boolean, onPlay: () -> Unit, onLike: () -> Unit) {
    // The heart pops with a spring when liked.
    val heart by animateFloatAsState(
        if (liked) 1.25f else 1f,
        spring(dampingRatio = Spring.DampingRatioHighBouncy, stiffness = Spring.StiffnessMedium),
        label = "heart",
    )
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(TaffColors.Panel)
            .border(1.dp, if (liked) Color(0x66FF4D8D) else Color(0x22FFFFFF), RoundedCornerShape(12.dp))
            .clickable(onClick = onPlay)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(line.category.emoji, fontSize = 18.sp)
        Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
            Text(line.text, color = Color.White, fontSize = 14.sp)
            Text(line.category.preset.label, color = TaffColors.Muted, fontSize = 10.sp)
        }
        Box(
            Modifier
                .size(40.dp)
                .graphicsLayer { scaleX = heart; scaleY = heart }
                .clip(CircleShape)
                .clickable(onClick = onLike),
            contentAlignment = Alignment.Center,
        ) {
            Text(if (liked) "❤️" else "♡", fontSize = 22.sp, color = if (liked) Color(0xFFFF4D8D) else Color.White)
        }
    }
}
