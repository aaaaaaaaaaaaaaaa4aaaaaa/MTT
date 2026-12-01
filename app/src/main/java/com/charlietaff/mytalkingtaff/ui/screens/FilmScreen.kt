package com.charlietaff.mytalkingtaff.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import com.charlietaff.mytalkingtaff.R
import com.charlietaff.mytalkingtaff.film.Ben
import com.charlietaff.mytalkingtaff.film.CharlieBoxd
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.charlietaff.mytalkingtaff.TaffViewModel
import com.charlietaff.mytalkingtaff.game.FilmSession
import com.charlietaff.mytalkingtaff.game.Stat
import com.charlietaff.mytalkingtaff.ui.CharlieView
import com.charlietaff.mytalkingtaff.ui.Pill
import com.charlietaff.mytalkingtaff.ui.SetPiece
import com.charlietaff.mytalkingtaff.ui.Stage
import com.charlietaff.mytalkingtaff.ui.fx.CinemaOverlay
import com.charlietaff.mytalkingtaff.ui.fx.springIn
import com.charlietaff.mytalkingtaff.ui.lighting
import com.charlietaff.mytalkingtaff.ui.theme.TaffColors

/** "Cinema & Director's Cut": Charlie the film bro. */
@Composable
fun FilmScreen(vm: TaffViewModel) {
    val f = vm.film
    val player by vm.player.collectAsStateWithLifecycle()
    val tilt by vm.tilt.tilt.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableIntStateOf(0) }

    DisposableEffect(Unit) { onDispose { f.cancel() } }

    BoxWithConstraints(Modifier.fillMaxSize().background(Color(0xFF07030A))) {
        val wide = maxWidth > 600.dp && maxWidth > maxHeight
        val stage: @Composable (Modifier) -> Unit = { m ->
            Box(m) {
                Stage(SetPiece.CINEMA, tilt, Modifier.fillMaxSize(), parallax = player.parallax) {
                    CharlieView(vm, Modifier.fillMaxSize().padding(top = 12.dp), lighting = SetPiece.CINEMA.lighting())
                }
                CinemaOverlay(letterbox = player.letterbox || f.trailerPlaying, grain = player.filmGrain, modifier = Modifier.fillMaxSize())
            }
        }
        val panel: @Composable (Modifier) -> Unit = { m ->
            Column(m) {
                TabRow(selectedTabIndex = tab, containerColor = Color(0xFF14060C), contentColor = Color(0xFFFF4D6D)) {
                    listOf("🎞️ Takes", "🎬 Trivia", "💡 Pitch", "⭐ Charlie's Boxd").forEachIndexed { i, label ->
                        Tab(selected = tab == i, onClick = { tab = i }, text = { Text(label, fontSize = 12.sp, maxLines = 1) })
                    }
                }
                Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Letterbox", fontSize = 12.sp, color = TaffColors.Muted)
                    Switch(player.letterbox, { vm.setLetterbox(it) }, Modifier.padding(horizontal = 6.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("35mm grain", fontSize = 12.sp, color = TaffColors.Muted)
                    Switch(player.filmGrain, { vm.setGrain(it) }, Modifier.padding(horizontal = 6.dp))
                }
                Box(Modifier.fillMaxWidth().weight(1f).padding(horizontal = 12.dp, vertical = 6.dp)) {
                    when (tab) {
                        0 -> HotTakes(f, player.stat(Stat.FILM_TAKES))
                        1 -> DirectorsCut(f)
                        2 -> ScenePitch(f, player.stat(Stat.PITCHES))
                        else -> CharlieBoxdCorner(f)
                    }
                }
            }
        }
        if (wide) {
            Row(Modifier.fillMaxSize()) {
                stage(Modifier.weight(1f).fillMaxHeight())
                panel(Modifier.weight(1f).fillMaxHeight())
            }
        } else {
            Column(Modifier.fillMaxSize()) {
                stage(Modifier.fillMaxWidth().weight(0.42f))
                panel(Modifier.fillMaxWidth().weight(0.58f))
            }
        }
    }
}

@Composable
private fun HotTakes(f: FilmSession, count: Int) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(Brush.verticalGradient(listOf(Color(0xFF2A0710), Color(0xFF12040A))))
                .border(2.dp, Color(0xFFFFC72C).copy(alpha = if (f.spinning) 0.9f else 0.4f), RoundedCornerShape(14.dp))
                .padding(16.dp),
            contentAlignment = Alignment.Center,
        ) {
            AnimatedContent(
                targetState = f.rouletteTitle ?: "Spin the reel",
                transitionSpec = { slideInVertically { -it / 2 } + fadeIn(tween(60)) togetherWith fadeOut(tween(60)) },
                label = "roulette",
            ) { title ->
                Text(title, color = Color.White, fontWeight = FontWeight.Black, fontSize = 22.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            }
        }
        Pill(if (f.spinning) "Rolling…" else "🎰 Spin the film roulette", Modifier.fillMaxWidth().height(50.dp), color = Color(0xFFFF4D6D), enabled = !f.spinning) { f.spinRoulette() }
        f.film?.let { film ->
            androidx.compose.runtime.key(film.title) {
                Column(Modifier.springIn(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("${film.title} (${film.year})", color = TaffColors.Gold, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    Text("Dir. ${film.director}", color = TaffColors.Muted, fontSize = 13.sp, fontStyle = FontStyle.Italic)
                    RatingBar(film.rating)
                    Text("“${film.take}”", color = Color.White, fontSize = 14.sp)
                }
            }
        }
        f.benTake?.let { t ->
            androidx.compose.runtime.key(t.line) {
                Row(
                    Modifier.fillMaxWidth().springIn().clip(RoundedCornerShape(12.dp)).background(Color(0xFF1C2233)).padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    BenAvatar(Modifier.size(44.dp))
                    Column(Modifier.weight(1f).padding(start = 10.dp)) {
                        Text("Ben: ${t.stars}", color = Color(0xFF00E054), fontWeight = FontWeight.Bold)
                        Text(t.line, color = Color.White, fontSize = 13.sp)
                    }
                }
            }
        }
        Text("Takes heard: $count", color = TaffColors.Muted, fontSize = 11.sp)
    }
}

@Composable
private fun RatingBar(rating: Int) {
    val shown by animateFloatAsState(rating / 10f, tween(900), label = "rating")
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.weight(1f).height(10.dp).clip(RoundedCornerShape(5.dp)).background(Color(0x33FFFFFF))) {
            Box(Modifier.fillMaxWidth(shown).fillMaxHeight().background(Brush.horizontalGradient(listOf(Color(0xFFFF4D6D), Color(0xFFFFC72C)))))
        }
        Text("  $rating/10", color = Color.White, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
    }
}

@Composable
private fun DirectorsCut(f: FilmSession) {
    val q = f.triviaQuestion
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (q == null) {
            Text("Five film questions. Directors, quotes, cult classics and camera tricks.", color = Color.White)
            Pill("\uD83C\uDFAC Roll camera", Modifier.fillMaxWidth().height(50.dp), color = Color(0xFFFF4D6D)) { f.startTrivia() }
        } else {
            Row {
                Text("Q ${f.triviaIndex + 1}/${FilmSession.TRIVIA_LENGTH}", color = TaffColors.Muted, modifier = Modifier.weight(1f), fontFamily = FontFamily.Monospace)
                Text("Score ${f.triviaScore}", color = TaffColors.Gold, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
            }
            if (f.triviaDone) {
                Column(Modifier.fillMaxWidth().springIn(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(if (f.triviaScore == FilmSession.TRIVIA_LENGTH) "DIRECTOR'S CUT! 5/5" else "That's a wrap: ${f.triviaScore}/${FilmSession.TRIVIA_LENGTH}", color = TaffColors.Gold, fontWeight = FontWeight.Black, fontSize = 22.sp)
                    Pill("\uD83D\uDD01 Another reel", color = Color(0xFFFF4D6D)) { f.startTrivia() }
                }
            } else {
                androidx.compose.runtime.key(q.question.id) {
                    Column(Modifier.springIn(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(q.question.text, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                        q.options.forEachIndexed { i, opt ->
                            val picked = f.triviaPicked
                            val bg = when {
                                picked != null && i == q.correctIndex -> Color(0xFF1B8E4A)
                                picked == i -> Color(0xFFB71C1C)
                                else -> Color(0xFF3A0A14)
                            }
                            Pill("${'A' + i}  $opt", Modifier.fillMaxWidth().springIn(i + 1), color = bg, enabled = picked == null) { f.answerTrivia(i) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ScenePitch(f: FilmSession, count: Int) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        val p = f.pitch
        if (p == null) {
            Text("Tap to generate an absurd film pitch mashing up Leicester, Kali and cinema. Charlie does the trailer voice.", color = Color.White)
        } else {
            androidx.compose.runtime.key(p.title + p.logline) {
                // Poster-style card.
                Column(
                    Modifier
                        .fillMaxWidth()
                        .springIn()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Brush.verticalGradient(listOf(Color(0xFF0B0F2A), Color(0xFF3A0A14), Color(0xFF000000))))
                        .border(1.dp, Color(0x55FFC72C), RoundedCornerShape(12.dp))
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text("TAFF PICTURES PRESENTS", color = TaffColors.Muted, fontSize = 10.sp, letterSpacing = 3.sp)
                    Text(p.title.uppercase(), color = TaffColors.Gold, fontWeight = FontWeight.Black, fontSize = 26.sp, textAlign = TextAlign.Center, letterSpacing = 2.sp)
                    Text("A ${p.genre}", color = Color(0xFFFF80AB), fontSize = 12.sp, fontStyle = FontStyle.Italic)
                    Text(p.logline, color = Color.White, fontSize = 14.sp, textAlign = TextAlign.Center)
                    Text("“${p.tagline}”", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp, textAlign = TextAlign.Center)
                    Text("COMING SOON TO A DEN NEAR YOU", color = TaffColors.Muted, fontSize = 9.sp, letterSpacing = 2.sp)
                }
            }
        }
        Pill(if (f.trailerPlaying) "🎥 Rolling trailer…" else "💡 Pitch me a film", Modifier.fillMaxWidth().height(50.dp), color = Color(0xFFFFC72C), textColor = Color.Black, enabled = !f.trailerPlaying) { f.generatePitch() }
        Text("Pitches greenlit: $count", color = TaffColors.Muted, fontSize = 11.sp)
    }
}

@Composable
fun CharlieAvatar(modifier: Modifier = Modifier) {
    Image(
        painter = painterResource(R.drawable.taff_head),
        contentDescription = "Charlie",
        modifier = modifier.clip(CircleShape).border(2.dp, Color(0xFF00E054), CircleShape),
    )
}

@Composable
fun BenAvatar(modifier: Modifier = Modifier) {
    Image(
        painter = painterResource(R.drawable.ben_head),
        contentDescription = "Ben",
        modifier = modifier.clip(CircleShape).border(2.dp, Color(0xFF00E054), CircleShape),
    )
}

/** Charlie's Letterboxd corner: his Letterboxd profile and recent diary, pulled from the public feed. */
@Composable
private fun CharlieBoxdCorner(f: FilmSession) {
    val uri = LocalUriHandler.current
    LaunchedEffect(Unit) { f.loadDiary() }
    val d = f.diary
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            CharlieAvatar(Modifier.size(72.dp))
            Column(Modifier.weight(1f).padding(start = 12.dp)) {
                Text(CharlieBoxd.DISPLAY_NAME, color = Color.White, fontWeight = FontWeight.Black, fontSize = 20.sp)
                Text("letterboxd.com/${CharlieBoxd.username} · ${CharlieBoxd.FOLLOWERS_LABEL}", color = Color(0xFF00E054), fontSize = 12.sp)
                Text("Earth 616 · \"${CharlieBoxd.BIO}\"", color = TaffColors.Muted, fontSize = 11.sp)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Pill("Open on Letterboxd", Modifier.weight(1f), color = Color(0xFF00E054), textColor = Color.Black) { runCatching { uri.openUri(CharlieBoxd.profileUrl) } }
            Pill(if (f.diaryLoading) "Loading…" else "\u21BB Refresh", enabled = !f.diaryLoading) { f.loadDiary(force = true) }
        }
        var handle by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(CharlieBoxd.username) }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            androidx.compose.material3.OutlinedTextField(
                value = handle, onValueChange = { handle = it }, singleLine = true,
                label = { Text("Letterboxd handle", fontSize = 11.sp) },
                modifier = Modifier.weight(1f),
            )
            Pill("Use") { f.setLetterboxdUser(handle) }
        }
        Text("The handle is the part after letterboxd.com/ on his profile, which isn't always his display name.", color = TaffColors.Muted, fontSize = 11.sp)
        Text("Favourites: " + CharlieBoxd.favourites.joinToString(" · ") { it.title }, color = TaffColors.Muted, fontSize = 12.sp)
        Text("Recent diary", color = Color.White, fontWeight = FontWeight.Bold)
        when {
            d == null && f.diaryLoading -> Text("Fetching Charlie's latest logs…", color = TaffColors.Muted, fontSize = 13.sp)
            d == null -> Text("Tap Refresh to load his diary.", color = TaffColors.Muted, fontSize = 13.sp)
            else -> {
                if (d.fromCache) {
                    Text(
                        (d.error ?: "Offline.") + if (d.entries.isNotEmpty()) " Showing the last saved copy." else "",
                        color = Color(0xFFFFB74D), fontSize = 11.sp,
                    )
                } else if (d.error != null) {
                    Text(d.error, color = Color(0xFFFFB74D), fontSize = 11.sp)
                }
                d.entries.forEachIndexed { i, e ->
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .springIn(i)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFF1C2233))
                            .clickable { runCatching { uri.openUri(e.link) } }
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                e.filmTitle + (e.filmYear?.let { " ($it)" } ?: ""),
                                color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp, modifier = Modifier.weight(1f),
                            )
                            Text(e.stars, color = Color(0xFF00E054), fontSize = 14.sp)
                        }
                        val meta = listOfNotNull(e.watchedDate?.let { "Watched $it" }, if (e.rewatch) "Rewatch" else null).joinToString(" · ")
                        if (meta.isNotEmpty()) Text(meta, color = TaffColors.Muted, fontSize = 11.sp)
                        if (e.review.isNotBlank()) Text(e.review, color = Color(0xDDFFFFFF), fontSize = 12.sp, maxLines = 4)
                    }
                }
            }
        }
    }
}
