package com.charlietaff.mytalkingtaff.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.charlietaff.mytalkingtaff.Hero
import com.charlietaff.mytalkingtaff.TaffViewModel
import com.charlietaff.mytalkingtaff.chat.Persona
import com.charlietaff.mytalkingtaff.game.ChatMsg
import com.charlietaff.mytalkingtaff.ui.Pill
import com.charlietaff.mytalkingtaff.ui.theme.TaffColors

/** "Hey Chat": talk to Charlie or Ben, and send a photo of your homework. */
@Composable
fun ChatScreen(vm: TaffViewModel) {
    val chat = vm.chat
    var draft by remember { mutableStateOf("") }
    var showSettings by remember { mutableStateOf(false) }
    var keyDraft by remember { mutableStateOf("") }
    val list = rememberLazyListState()
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri -> if (uri != null) chat.attach(uri) }

    DisposableEffect(Unit) { chat.open(); onDispose { } }
    LaunchedEffect(chat.messages.size, chat.typing) {
        if (chat.messages.isNotEmpty()) list.animateScrollToItem(chat.messages.lastIndex)
    }

    Column(Modifier.fillMaxSize().background(Color(0xFF0B1226))) {
        Row(Modifier.fillMaxWidth().padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
            if (vm.hero == Hero.BEN) BenAvatar(Modifier.size(40.dp)) else CharlieAvatar(Modifier.size(40.dp))
            Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
                Text("Hey ${chat.persona.displayName}", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Text(
                    if (chat.aiOn) "AI mode: real replies, can work through your homework photo" else "Offline: banter only, declines homework",
                    color = if (chat.aiOn) TaffColors.Kali else TaffColors.Muted, fontSize = 11.sp,
                )
            }
            Pill(if (vm.hero == Hero.BEN) "🔁 Charlie" else "🔁 Ben") { vm.switchHero() }
            Box(Modifier.padding(start = 6.dp)) { Pill("⚙️") { showSettings = !showSettings } }
        }

        if (showSettings) {
            Column(
                Modifier.fillMaxWidth().padding(horizontal = 10.dp).clip(RoundedCornerShape(14.dp)).background(Color(0xFF141B33)).padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("AI mode", color = Color.White, fontWeight = FontWeight.Bold)
                        Text(
                            "Optional. Paste your own Anthropic API key and the chat gives real replies and works through homework photos like a tutor. " +
                                "The key stays on this phone. In AI mode your messages and photos are sent to Anthropic. Without a key everything stays offline.",
                            color = TaffColors.Muted, fontSize = 11.sp,
                        )
                    }
                    Switch(checked = chat.aiOn, onCheckedChange = { chat.setAi(it) }, enabled = chat.hasKey)
                }
                OutlinedTextField(
                    value = keyDraft, onValueChange = { keyDraft = it }, singleLine = true,
                    label = { Text(if (chat.hasKey) "API key saved (paste to replace)" else "API key", fontSize = 11.sp) },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Pill("Save key") { chat.saveKey(keyDraft); keyDraft = "" }
                    if (chat.hasKey) Pill("Remove key") { chat.clearKey() }
                    Pill("Clear chat") { chat.clearChat() }
                }
            }
        }

        LazyColumn(
            Modifier.weight(1f).fillMaxWidth().padding(horizontal = 10.dp),
            state = list, verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(chat.messages) { m -> Bubble(m, chat.persona) }
            if (chat.typing) item { Text("${chat.persona.displayName} is typing…", color = TaffColors.Muted, fontSize = 12.sp) }
        }

        chat.error?.let { Text(it, color = Color(0xFFFFB74D), fontSize = 11.sp, modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp)) }

        chat.pendingThumb?.let { t ->
            Row(Modifier.padding(horizontal = 10.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Image(t, null, Modifier.size(56.dp).clip(RoundedCornerShape(10.dp)), contentScale = ContentScale.Crop)
                Text("  Photo attached", color = TaffColors.Muted, fontSize = 12.sp, modifier = Modifier.weight(1f))
                Pill("✕") { chat.clearPhoto() }
            }
        }

        Row(Modifier.fillMaxWidth().padding(10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Pill("📷") { picker.launch("image/*") }
            OutlinedTextField(
                value = draft, onValueChange = { draft = it },
                placeholder = { Text("Say something…", fontSize = 13.sp) },
                modifier = Modifier.weight(1f).heightIn(min = 52.dp), maxLines = 3,
            )
            Pill("Send", color = TaffColors.Kali, textColor = Color.Black, enabled = !chat.typing) {
                chat.send(draft); draft = ""
            }
        }
    }
}

@Composable
private fun Bubble(m: ChatMsg, persona: Persona) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = if (m.fromUser) Arrangement.End else Arrangement.Start) {
        Column(
            Modifier
                .widthIn(max = 300.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(if (m.fromUser) Color(0xFF2E6BFF) else Color(0xFF1C2546))
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            m.thumb?.let { Image(it, null, Modifier.size(160.dp).clip(RoundedCornerShape(10.dp)), contentScale = ContentScale.Crop) }
            if (m.text.isNotBlank()) Text(m.text, color = Color.White, fontSize = 14.sp)
            if (!m.fromUser && m.ai) Text("AI reply", color = TaffColors.Kali, fontSize = 9.sp)
        }
    }
}
