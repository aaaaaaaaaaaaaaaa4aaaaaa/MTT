package com.charlietaff.mytalkingtaff.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.charlietaff.mytalkingtaff.Dest
import com.charlietaff.mytalkingtaff.TaffViewModel
import com.charlietaff.mytalkingtaff.audio.Sfx
import com.charlietaff.mytalkingtaff.film.CharlieBoxd
import com.charlietaff.mytalkingtaff.game.Stat as PlayerStat
import com.charlietaff.mytalkingtaff.phone.Email
import com.charlietaff.mytalkingtaff.phone.Emails
import com.charlietaff.mytalkingtaff.phone.Match
import com.charlietaff.mytalkingtaff.phone.MatchState
import com.charlietaff.mytalkingtaff.phone.Scores
import com.charlietaff.mytalkingtaff.ui.Pill
import com.charlietaff.mytalkingtaff.ui.theme.TaffColors
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private enum class PhoneApp(val label: String, val emoji: String, val c1: Color, val c2: Color) {
    SCORES("Scores", "⚽", Color(0xFF1B5E20), Color(0xFF66BB6A)),
    MAIL("Mail", "✉️", Color(0xFF0D47A1), Color(0xFF42A5F5)),
    FILMS("Films", "🎬", Color(0xFF263238), Color(0xFF00E054)),
    VRFS("VRFS", "🥽", Color(0xFF4A148C), Color(0xFFAB47BC)),
    MESSAGES("Messages", "💬", Color(0xFF00695C), Color(0xFF26C6DA)),
    TERMINAL("Terminal", "💻", Color(0xFF000000), Color(0xFF00C853)),
    NOTES("Notes", "📝", Color(0xFFF9A825), Color(0xFFFFEE58)),
    DASH("Dash", "🟦", Color(0xFF0B3BAA), Color(0xFF00B0FF)),
    RHYTHM("Taffing", "🎤", Color(0xFF880E4F), Color(0xFFFF4081)),
    NIGHT("5 Nights", "📹", Color(0xFF3E0000), Color(0xFFB71C1C)),
    GAMES("Games", "🕹️", Color(0xFFB71C1C), Color(0xFFFF7043)),
}

private val timeFmt = DateTimeFormatter.ofPattern("HH:mm")
private val dayFmt = DateTimeFormatter.ofPattern("EEE d MMM HH:mm")

private fun kickoffLabel(m: Match): String =
    Instant.ofEpochMilli(m.kickoffUtc).atZone(ZoneId.systemDefault()).format(dayFmt)

/** Charlie's phone: looks like a normal phone, but it's all about him. */
@Composable
fun PhoneScreen(vm: TaffViewModel, onOpen: (Dest) -> Unit) {
    val phone = vm.phone
    var app by remember { mutableStateOf<PhoneApp?>(null) }
    var openMail by remember { mutableStateOf<Email?>(null) }
    LaunchedEffect(Unit) { phone.refresh() }
    BackHandler(enabled = app != null) {
        if (openMail != null) openMail = null else app = null
    }

    Box(Modifier.fillMaxSize().background(Color(0xFF05070F)), contentAlignment = Alignment.Center) {
        Column(
            Modifier
                .widthIn(max = 430.dp)
                .fillMaxSize()
                .padding(6.dp)
                .clip(RoundedCornerShape(28.dp))
                .border(2.dp, Color(0xFF2A3355), RoundedCornerShape(28.dp))
                .background(Color(0xFF0B1226)),
        ) {
            StatusBar()
            Box(Modifier.weight(1f).fillMaxWidth()) {
                when (app) {
                    null -> HomeScreenView(vm, onOpen = { a ->
                        vm.sfx.play(Sfx.CLICK, 0.5f)
                        when (a) {
                            PhoneApp.MESSAGES -> onOpen(Dest.CHAT)
                            PhoneApp.TERMINAL -> onOpen(Dest.TERMINAL)
                            PhoneApp.GAMES -> onOpen(Dest.GAMES)
                            PhoneApp.DASH -> onOpen(Dest.DASH)
                            PhoneApp.RHYTHM -> onOpen(Dest.RHYTHM)
                            PhoneApp.NIGHT -> onOpen(Dest.NIGHT)
                            else -> app = a
                        }
                    })
                    PhoneApp.SCORES -> ScoresApp(vm)
                    PhoneApp.MAIL -> MailApp(vm, openMail) { openMail = it }
                    PhoneApp.FILMS -> FilmsApp(vm)
                    PhoneApp.VRFS -> VrfsApp(vm, onOpen)
                    PhoneApp.NOTES -> NotesApp()
                    else -> {}
                }
            }
            // Gesture bar: tap to go home.
            Box(Modifier.fillMaxWidth().height(26.dp).clickable { app = null; openMail = null }, contentAlignment = Alignment.Center) {
                Box(Modifier.size(width = 110.dp, height = 4.dp).clip(CircleShape).background(Color(0x88FFFFFF)))
            }
        }
    }
}

@Composable
private fun StatusBar() {
    var now by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) { now = System.currentTimeMillis(); kotlinx.coroutines.delay(15_000) }
    }
    Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(Instant.ofEpochMilli(now).atZone(ZoneId.systemDefault()).format(timeFmt), color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp, modifier = Modifier.weight(1f))
        Text("5G ▂▄▆  🔋 78%", color = Color.White, fontSize = 11.sp)
    }
}

// ---------------------------------------------------------------- home

@Composable
private fun HomeScreenView(vm: TaffViewModel, onOpen: (PhoneApp) -> Unit) {
    val phone = vm.phone
    val scores = phone.scores
    val matches = scores?.matches.orEmpty()
    val unread = phone.unread()
    Column(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF0B3BAA), Color(0xFF071233))))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Scores widget.
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Color(0x55000000)).clickable { onOpen(PhoneApp.SCORES) }.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Text("🦊 LEICESTER", color = TaffColors.Gold, fontWeight = FontWeight.Black, fontSize = 11.sp, letterSpacing = 1.sp)
            val live = Scores.live(matches)
            val last = Scores.lastResults(matches, 1).firstOrNull()
            val next = Scores.nextFixtures(matches, 1).firstOrNull()
            when {
                live != null -> {
                    Text(live.scoreLine, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Text("LIVE · ${live.detail}", color = Color(0xFFFF5252), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
                last != null -> {
                    Text(last.scoreLine, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Text("${last.detail} · form ${Scores.form(matches).ifBlank { "-" }}", color = Color(0xCCFFFFFF), fontSize = 12.sp)
                }
                phone.loading -> Text("Fetching scores…", color = Color(0xCCFFFFFF), fontSize = 13.sp)
                else -> Text("Open Scores to load fixtures", color = Color(0xCCFFFFFF), fontSize = 13.sp)
            }
            next?.let { Text("Next: ${it.home} v ${it.away} · ${kickoffLabel(it)}", color = Color(0xCCFFFFFF), fontSize = 11.sp) }
        }
        // App grid.
        val apps = PhoneApp.entries
        apps.chunked(4).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                row.forEach { a -> AppIcon(a, badge = if (a == PhoneApp.MAIL) unread else 0) { onOpen(a) } }
                repeat(4 - row.size) { Spacer(Modifier.size(64.dp)) }
            }
        }
        Spacer(Modifier.weight(1f))
        Text("Charlie's phone · wallpaper: the 5000-1 season", color = Color(0x88FFFFFF), fontSize = 10.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
    }
}

@Composable
private fun AppIcon(a: PhoneApp, badge: Int, onClick: () -> Unit) {
    Column(Modifier.clickable(onClick = onClick), horizontalAlignment = Alignment.CenterHorizontally) {
        Box {
            Box(
                Modifier.size(58.dp).clip(RoundedCornerShape(16.dp)).background(Brush.linearGradient(listOf(a.c1, a.c2))),
                contentAlignment = Alignment.Center,
            ) { Text(a.emoji, fontSize = 28.sp) }
            if (badge > 0) {
                Box(Modifier.align(Alignment.TopEnd).size(20.dp).clip(CircleShape).background(Color(0xFFFF1744)), contentAlignment = Alignment.Center) {
                    Text("$badge", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
        Text(a.label, color = Color.White, fontSize = 11.sp, modifier = Modifier.padding(top = 3.dp))
    }
}

@Composable
private fun AppBar(title: String, trailing: (@Composable () -> Unit)? = null) {
    Row(Modifier.fillMaxWidth().background(Color(0xFF0F1A38)).padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(title, color = Color.White, fontWeight = FontWeight.Black, fontSize = 18.sp, modifier = Modifier.weight(1f))
        trailing?.invoke()
    }
}

// ---------------------------------------------------------------- scores

@Composable
private fun ScoresApp(vm: TaffViewModel) {
    val phone = vm.phone
    val res = phone.scores
    val matches = res?.matches.orEmpty()
    val now = System.currentTimeMillis()
    Column(Modifier.fillMaxSize()) {
        AppBar("⚽ Scores") { Pill(if (phone.loading) "…" else "↻") { phone.refresh(force = true) } }
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (res?.error != null) Text(res.error + if (matches.isNotEmpty()) " Showing the last saved scores." else "", color = Color(0xFFFFB74D), fontSize = 11.sp)
            if (res == null && phone.loading) Text("Fetching the latest scores…", color = TaffColors.Muted)
            if (res != null && matches.isEmpty() && res.error == null) Text("No fixtures found around today.", color = TaffColors.Muted)

            val mine = Scores.forTeam(matches)
            if (mine.isNotEmpty()) {
                Text("LEICESTER CITY", color = TaffColors.Gold, fontWeight = FontWeight.Black, fontSize = 12.sp)
                Text("Form: ${Scores.form(matches).ifBlank { "-" }}", color = Color.White, fontFamily = FontFamily.Monospace, fontSize = 13.sp)
                Scores.live(matches)?.let { MatchRow(it, highlight = true) }
                Scores.lastResults(matches, 3).forEach { MatchRow(it, highlight = true) }
                Scores.nextFixtures(matches, 3).forEach { MatchRow(it, highlight = true) }
            } else if (matches.isNotEmpty()) {
                Text("No Leicester match in the next ten days or the last ten.", color = TaffColors.Muted, fontSize = 12.sp)
            }
            val others = Scores.around(matches, now).take(24)
            if (others.isNotEmpty()) {
                Text("AROUND THE GROUNDS", color = TaffColors.Muted, fontWeight = FontWeight.Black, fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp))
                others.forEach { MatchRow(it, highlight = false) }
            }
            if (res != null && res.fromCache && res.savedAt > 0) {
                Text("Saved ${Instant.ofEpochMilli(res.savedAt).atZone(ZoneId.systemDefault()).format(dayFmt)}", color = TaffColors.Muted, fontSize = 10.sp)
            }
        }
    }
}

@Composable
private fun MatchRow(m: Match, highlight: Boolean) {
    val live = m.state == MatchState.LIVE
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(if (highlight) Color(0xFF14264F) else Color(0xFF141B33)).padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(m.home, color = Color.White, fontWeight = if (m.homeScore != null && (m.homeScore > (m.awayScore ?: 0))) FontWeight.Bold else FontWeight.Normal, fontSize = 13.sp)
            Text(m.away, color = Color.White, fontWeight = if (m.awayScore != null && (m.awayScore > (m.homeScore ?: 0))) FontWeight.Bold else FontWeight.Normal, fontSize = 13.sp)
        }
        if (m.state != MatchState.UPCOMING) {
            Column(horizontalAlignment = Alignment.End) {
                Text("${m.homeScore ?: "-"}", color = Color.White, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Black, fontSize = 15.sp)
                Text("${m.awayScore ?: "-"}", color = Color.White, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Black, fontSize = 15.sp)
            }
        }
        Column(Modifier.padding(start = 12.dp).widthIn(min = 70.dp), horizontalAlignment = Alignment.End) {
            Text(
                if (m.state == MatchState.UPCOMING) kickoffLabel(m) else m.detail.ifBlank { "FT" },
                color = if (live) Color(0xFFFF5252) else TaffColors.Muted, fontSize = 11.sp, fontWeight = if (live) FontWeight.Bold else FontWeight.Normal,
                textAlign = TextAlign.End,
            )
            Text(m.league, color = Color(0x88FFFFFF), fontSize = 9.sp)
        }
    }
}

// ---------------------------------------------------------------- mail

@Composable
private fun MailApp(vm: TaffViewModel, open: Email?, setOpen: (Email?) -> Unit) {
    val phone = vm.phone
    val inbox = phone.inbox()
    if (open != null) {
        Column(Modifier.fillMaxSize()) {
            AppBar("${open.emoji} ${open.from}") { Pill("Inbox") { setOpen(null) } }
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(open.subject, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                Text("${open.from} · ${Emails.ageLabel(open.ageMinutes)} ago", color = TaffColors.Muted, fontSize = 11.sp)
                Text(open.body, color = Color(0xEEFFFFFF), fontSize = 14.sp)
                Text("Everything in this inbox is made up for the game.", color = TaffColors.Muted, fontSize = 10.sp)
            }
        }
        return
    }
    Column(Modifier.fillMaxSize()) {
        AppBar("✉️ Inbox") { Text("${phone.unread()} unread", color = TaffColors.Muted, fontSize = 12.sp) }
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            inbox.forEach { e ->
                val unread = e.id !in phone.read
                Row(
                    Modifier.fillMaxWidth().clickable { phone.markRead(e.id); setOpen(e) }.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.size(38.dp).clip(CircleShape).background(Color(0xFF1C2546)), contentAlignment = Alignment.Center) { Text(e.emoji, fontSize = 18.sp) }
                    Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
                        Text(e.from, color = Color.White, fontWeight = if (unread) FontWeight.Black else FontWeight.Normal, fontSize = 13.sp)
                        Text(e.subject, color = if (unread) Color.White else Color(0xCCFFFFFF), fontWeight = if (unread) FontWeight.Bold else FontWeight.Normal, fontSize = 13.sp, maxLines = 1)
                        Text(e.preview, color = TaffColors.Muted, fontSize = 11.sp, maxLines = 1)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(Emails.ageLabel(e.ageMinutes), color = TaffColors.Muted, fontSize = 11.sp)
                        if (unread) Box(Modifier.padding(top = 4.dp).size(9.dp).clip(CircleShape).background(Color(0xFF2E6BFF)))
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------- films

@Composable
private fun FilmsApp(vm: TaffViewModel) {
    val phone = vm.phone
    val uri = LocalUriHandler.current
    val diary = vm.film.diary
    Column(Modifier.fillMaxSize()) {
        AppBar("🎬 ${CharlieBoxd.DISPLAY_NAME}") { Pill(if (vm.film.diaryLoading) "…" else "↻") { phone.refresh(force = true) } }
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("@${CharlieBoxd.username} · ${CharlieBoxd.LOCATION} · \"${CharlieBoxd.BIO}\"", color = TaffColors.Muted, fontSize = 12.sp)
            Text("FAVOURITES", color = Color(0xFF00E054), fontWeight = FontWeight.Black, fontSize = 12.sp)
            CharlieBoxd.favourites.forEach { f -> Text("★ ${f.title} (${f.year})", color = Color.White, fontSize = 14.sp) }
            Text("DIARY", color = Color(0xFF00E054), fontWeight = FontWeight.Black, fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp))
            if (diary == null) Text("Loading his latest logs…", color = TaffColors.Muted, fontSize = 12.sp)
            diary?.error?.let { Text(it, color = Color(0xFFFFB74D), fontSize = 11.sp) }
            val entries = diary?.entries.orEmpty()
            if (entries.isEmpty()) {
                CharlieBoxd.recent.forEach { l ->
                    FilmRow(l.title + if (l.rewatch) " (rewatch)" else "", CharlieBoxd.starString(l.halfStars), null)
                }
            } else {
                entries.forEach { e -> FilmRow(e.filmTitle + (e.filmYear?.let { " ($it)" } ?: ""), e.stars, e.review.takeIf { it.isNotBlank() }) }
            }
            Pill("Open on Letterboxd", Modifier.fillMaxWidth(), color = Color(0xFF00E054), textColor = Color.Black) { runCatching { uri.openUri(CharlieBoxd.profileUrl) } }
        }
    }
}

@Composable
private fun FilmRow(title: String, stars: String, review: String?) {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color(0xFF1C2233)).padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row {
            Text(title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp, modifier = Modifier.weight(1f))
            Text(stars, color = Color(0xFF00E054), fontSize = 14.sp)
        }
        if (review != null) Text(review, color = Color(0xDDFFFFFF), fontSize = 12.sp, maxLines = 3)
    }
}

// ---------------------------------------------------------------- VRFS

@Composable
private fun VrfsApp(vm: TaffViewModel, onOpen: (Dest) -> Unit) {
    val player by vm.player.collectAsStateWithLifecycle()
    val goals = player.stat(PlayerStat.PEN_GOALS)
    val saves = player.stat(PlayerStat.PEN_SAVES)
    val tips = listOf(
        "Swing through the ball, don't poke it.", "Check your shoulders before you receive it.",
        "Keep your off-hand loose, it helps your balance.", "Play the pass, not the player.",
        "Take a breath before a penalty. Then ignore all of this and blast it.",
    )
    var tip by remember { mutableStateOf(tips[(System.currentTimeMillis() / 86_400_000L % tips.size).toInt()]) }
    Column(Modifier.fillMaxSize()) {
        AppBar("🥽 VRFS Locker")
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Charlie's VR football log. The numbers are for fun and made up, apart from the penalties, which are from this game.", color = TaffColors.Muted, fontSize = 11.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Stat("Headset", "78%")
                Stat("Penalties scored", "$goals")
                Stat("Penalties saved", "$saves")
            }
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color(0xFF241046)).padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("RECENT SESSIONS (made up)", color = Color(0xFFCE93D8), fontWeight = FontWeight.Black, fontSize = 11.sp)
                listOf(
                    "Tue · 3 v 3 · 4 goals, 2 assists", "Thu · Free-kick practice · 11/20", "Sat · Lobby match · 1 own goal. We don't talk about it.",
                ).forEach { Text(it, color = Color.White, fontSize = 13.sp) }
            }
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color(0xFF14264F)).padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("TIP OF THE DAY", color = TaffColors.Gold, fontWeight = FontWeight.Black, fontSize = 11.sp)
                Text(tip, color = Color.White, fontSize = 14.sp)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Pill("Penalty practice") { onOpen(Dest.PENS) }
                Pill("Another tip") { tip = tips[(tips.indexOf(tip) + 1) % tips.size] }
            }
        }
    }
}

@Composable
private fun RowScope.Stat(label: String, value: String) {
    Column(
        Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).background(Color(0xFF1C2546)).padding(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(value, color = Color.White, fontWeight = FontWeight.Black, fontSize = 20.sp)
        Text(label, color = TaffColors.Muted, fontSize = 10.sp, textAlign = TextAlign.Center)
    }
}

// ---------------------------------------------------------------- notes

@Composable
private fun NotesApp() {
    val notes = listOf(
        "TODO" to "1. sudo make coffee\n2. beat Ben at karts\n3. watch something with a good score\n4. do NOT mention the own goal",
        "Pizza rules" to "Clean sheet = pizza.\nWin = extra pizza.\nDraw = pizza, but sad.",
        "Film ideas" to "A heist inside a dream inside a simulation, but it's a Tuesday.",
        "VR" to "Don't punch the wall mid free-kick. Again.",
        "5000-1" to "Never forget. Never.",
    )
    Column(Modifier.fillMaxSize()) {
        AppBar("📝 Notes")
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            notes.forEach { (t, b) ->
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color(0xFF3A3410)).padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(t, color = Color(0xFFFFEE58), fontWeight = FontWeight.Black, fontSize = 14.sp)
                    Text(b, color = Color.White, fontSize = 13.sp)
                }
            }
        }
    }
}
