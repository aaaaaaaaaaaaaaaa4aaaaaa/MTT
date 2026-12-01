package com.charlietaff.mytalkingtaff.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.charlietaff.mytalkingtaff.TaffViewModel
import com.charlietaff.mytalkingtaff.content.Soundboard
import com.charlietaff.mytalkingtaff.content.Terminal
import com.charlietaff.mytalkingtaff.ui.CharlieView
import com.charlietaff.mytalkingtaff.ui.Pill
import com.charlietaff.mytalkingtaff.ui.theme.TaffColors
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** taff@kali:~$ — a toy terminal plus the Taff soundboard. */
@Composable
fun TerminalScreen(vm: TaffViewModel) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    Column(Modifier.fillMaxSize().background(TaffColors.TerminalBg)) {
        TabRow(selectedTabIndex = tab, containerColor = Color(0xFF07110B), contentColor = TaffColors.Kali) {
            Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("taff@kali:~$", fontFamily = FontFamily.Monospace) })
            Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Soundboard") })
        }
        Box(Modifier.fillMaxWidth().height(170.dp)) {
            CharlieView(vm, Modifier.fillMaxSize())
        }
        if (tab == 0) TerminalPane(vm) else SoundboardPane(vm)
    }
}

/** Terminal output survives tab switches within the session. */
private object TerminalBuffer {
    val lines = mutableStateListOf<String>().apply { addAll(Terminal.motd) }
    val history = mutableListOf<String>()
}

@Composable
private fun TerminalPane(vm: TaffViewModel) {
    val lines = TerminalBuffer.lines
    var input by remember { mutableStateOf("") }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    var typing by remember { mutableStateOf<Job?>(null) }
    var historyIdx by remember { mutableIntStateOf(-1) }

    LaunchedEffect(lines.size) { if (lines.isNotEmpty()) listState.animateScrollToItem(lines.lastIndex) }

    fun run(cmd: String) {
        if (cmd.isBlank() || typing?.isActive == true) return
        TerminalBuffer.history.add(cmd)
        historyIdx = -1
        lines.add(Terminal.PROMPT + cmd)
        val out = vm.runCommand(cmd)
        if (out.clear) {
            lines.clear()
            return
        }
        // Print output line by line like a slow SSH session.
        typing = scope.launch {
            for (l in out.lines) {
                delay(if (l.isBlank()) 40 else 70)
                lines.add(l)
            }
            while (lines.size > 400) lines.removeAt(0)
        }
    }

    Column(Modifier.fillMaxSize().padding(horizontal = 10.dp)) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0xFF020403))
                .border(1.dp, Color(0x3300FF88), RoundedCornerShape(8.dp))
                .padding(8.dp),
        ) {
            items(lines) { l ->
                Text(
                    l,
                    color = if (l.startsWith(Terminal.PROMPT)) Color(0xFF7CFFB2) else TaffColors.Kali,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.sp,
                    lineHeight = 15.sp,
                    softWrap = false,
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                )
            }
        }
        Row(
            Modifier.fillMaxWidth().padding(vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(Terminal.PROMPT, color = Color(0xFF7CFFB2), fontFamily = FontFamily.Monospace, fontSize = 13.sp)
            BasicTextField(
                value = input,
                onValueChange = { input = it.take(80) },
                singleLine = true,
                textStyle = TextStyle(color = TaffColors.Kali, fontFamily = FontFamily.Monospace, fontSize = 13.sp),
                cursorBrush = SolidColor(TaffColors.Kali),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send, autoCorrectEnabled = false),
                keyboardActions = KeyboardActions(onSend = { run(input); input = "" }),
                modifier = Modifier.weight(1f),
            )
            Pill("↑", color = Color(0xFF0E2A1A), textColor = TaffColors.Kali, mono = true) {
                val h = TerminalBuffer.history
                if (h.isNotEmpty()) {
                    historyIdx = if (historyIdx <= 0) h.lastIndex else historyIdx - 1
                    input = h[historyIdx]
                }
            }
            Box(Modifier.width(6.dp))
            Pill("⏎", color = TaffColors.Kali, textColor = Color.Black, mono = true) { run(input); input = "" }
        }
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Terminal.quickCommands.forEach { c ->
                Pill(c, color = Color(0xFF0E2A1A), textColor = TaffColors.Kali, mono = true) { run(c) }
            }
        }
    }
}

@Composable
private fun SoundboardPane(vm: TaffViewModel) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 100.dp),
        modifier = Modifier.fillMaxSize().padding(10.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        items(Soundboard.pads) { pad ->
            Box(
                Modifier
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Brush.linearGradient(listOf(TaffColors.DeepBlue, Color(0xFF06331C))))
                    .border(1.dp, Color(0x5500FF88), RoundedCornerShape(16.dp))
                    .clickable { vm.playPad(pad) }
                    .padding(8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(pad.label, color = Color.White, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, fontSize = 14.sp)
            }
        }
    }
}
