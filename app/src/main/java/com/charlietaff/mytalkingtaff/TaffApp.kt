package com.charlietaff.mytalkingtaff

import android.Manifest
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.charlietaff.mytalkingtaff.audio.AmbienceBed
import com.charlietaff.mytalkingtaff.audio.Sfx
import com.charlietaff.mytalkingtaff.game.RoomTheme
import com.charlietaff.mytalkingtaff.ui.Pill
import com.charlietaff.mytalkingtaff.ui.fx.FxOverlay
import com.charlietaff.mytalkingtaff.ui.fx.shaken
import com.charlietaff.mytalkingtaff.ui.screenFilter
import com.charlietaff.mytalkingtaff.ui.screens.CardsScreen
import com.charlietaff.mytalkingtaff.ui.screens.GarageScreen
import com.charlietaff.mytalkingtaff.ui.screens.ChatScreen
import com.charlietaff.mytalkingtaff.ui.screens.DashScreen
import com.charlietaff.mytalkingtaff.ui.screens.NightScreen
import com.charlietaff.mytalkingtaff.ui.screens.PhoneScreen
import com.charlietaff.mytalkingtaff.ui.screens.RhythmScreen
import com.charlietaff.mytalkingtaff.ui.screens.PlatformerScreen
import com.charlietaff.mytalkingtaff.ui.screens.ChessScreen
import com.charlietaff.mytalkingtaff.ui.screens.EssayScreen
import com.charlietaff.mytalkingtaff.ui.screens.FilmScreen
import com.charlietaff.mytalkingtaff.ui.screens.GamesHubScreen
import com.charlietaff.mytalkingtaff.ui.screens.HomeScreen
import com.charlietaff.mytalkingtaff.ui.screens.HubEntry
import com.charlietaff.mytalkingtaff.ui.screens.OracleScreen
import com.charlietaff.mytalkingtaff.ui.screens.PenaltyScreen
import com.charlietaff.mytalkingtaff.ui.screens.QuizScreen
import com.charlietaff.mytalkingtaff.ui.screens.RaceScreen
import com.charlietaff.mytalkingtaff.ui.screens.ShopScreen
import com.charlietaff.mytalkingtaff.ui.screens.TerminalScreen
import com.charlietaff.mytalkingtaff.ui.screens.VoiceLabScreen
import com.charlietaff.mytalkingtaff.ui.theme.TaffColors
import kotlinx.coroutines.delay

/**
 * Screens. [tab] marks the bottom-bar entries; the arcade games open from the Games hub
 * and show a back bar (system back returns to the hub too).
 */
enum class Dest(val label: String, val icon: String, val tab: Boolean) {
    DEN("Den", "🦊", true),
    QUIZ("Quiz", "🎤", true),
    FILM("Film", "🎬", true),
    GAMES("Games", "🕹️", true),
    SHOP("Shop", "🛒", true),
    CHESS("Foxes Gambit", "♞︎", false),
    ORACLE("./8ball.sh", "🎱", false),
    PENS("Penalties", "⚽", false),
    TERMINAL("taff@kali", ">_", false),
    VOICE_LAB("Voice Lab", "\uD83C\uDF99\uFE0F", false),
    ESSAY("Essay Speedrun", "\uD83D\uDCDD", false),
    RACE("Race Ben", "\uD83C\uDFCE\uFE0F", false),
    CARDS("Taff Cards", "\uD83C\uDCCF", false),
    GARAGE("Ben's Garage", "\uD83D\uDD27", false),
    PLATFORMER("Taff Run", "\uD83C\uDFC3", false),
    CHAT("Hey Chat", "\uD83D\uDCAC", false),
    PHONE("Charlie's Phone", "\uD83D\uDCF1", false),
    DASH("Taff Dash", "\uD83D\uDFE6", false),
    RHYTHM("Friday Night Taffing", "\uD83C\uDFA4", false),
    NIGHT("Five Nights at Taff's", "\uD83D\uDCF9", false),
}

private val hubEntries = listOf(
    HubEntry(Dest.CARDS.name, "\uD83C\uDCCF", "Taff Cards", "Open packs of Charlie & Ben cards, collect them all, battle", Color(0xFFB34700), Color(0xFFFF8A1F)),
    HubEntry(Dest.DASH.name, "\uD83D\uDFE6", "Taff Dash", "5 rhythm levels: tap, hold, fly, don't hit the spikes", Color(0xFF0B3BAA), Color(0xFF00B0FF)),
    HubEntry(Dest.RHYTHM.name, "\uD83C\uDFA4", "Friday Night Taffing", "4-lane rhythm battle vs Charlie, 3 songs", Color(0xFF880E4F), Color(0xFFFF4081)),
    HubEntry(Dest.NIGHT.name, "\uD83D\uDCF9", "Five Nights at Taff's", "Survive the shift: cameras, shutter, flash, power", Color(0xFF3E0000), Color(0xFFB71C1C)),
    HubEntry(Dest.PHONE.name, "\uD83D\uDCF1", "Charlie's Phone", "Live football scores, his film ratings, his inbox and VRFS", Color(0xFF1A237E), Color(0xFF5C6BC0)),
    HubEntry(Dest.CHAT.name, "\uD83D\uDCAC", "Hey Chat", "Talk to Charlie or Ben. Send a photo of your homework (they decline… or help, in AI mode)", Color(0xFF00695C), Color(0xFF26C6DA)),
    HubEntry(Dest.PLATFORMER.name, "\uD83C\uDFC3", "Taff Run", "2D platformer: 10 levels, speedrun timer", Color(0xFF6A1B9A), Color(0xFFFF4D8D)),
    HubEntry(Dest.GARAGE.name, "\uD83D\uDD27", "Ben's Garage", "Chat to Ben: go-karts, AI and the Albion", Color(0xFF0B3BAA), Color(0xFF3FA9F5)),
    HubEntry(Dest.RACE.name, "\uD83C\uDFCE\uFE0F", "Race Ben", "Go-karts vs Ben, who knows every corner", Color(0xFF00692A), Color(0xFF00E054)),
    HubEntry(Dest.ESSAY.name, "\uD83D\uDCDD", "Essay Speedrun", "Mash out an essay vs the clock. Ignore Charlie.", Color(0xFF1A237E), Color(0xFFF28C28)),
    HubEntry(Dest.VOICE_LAB.name, "\uD83C\uDF99\uFE0F", "Voice Lab", "Make Taff say anything, like his best lines", Color(0xFF6A1B9A), Color(0xFFFF4D8D)),
    HubEntry(Dest.CHESS.name, "♞︎", "Foxes Gambit", "Chess vs Charlie, 4 AI tiers", Color(0xFF0B3BAA), Color(0xFF2E6BFF)),
    HubEntry(Dest.ORACLE.name, "🎱", "./8ball.sh", "Shake for Taff's prophecy", Color(0xFF00381A), Color(0xFF00C853)),
    HubEntry(Dest.PENS.name, "⚽", "Penalties", "Chat Shit, Get Saved", Color(0xFF1B5E20), Color(0xFF43A047)),
    HubEntry(Dest.TERMINAL.name, ">_", "taff@kali:~$", "Fake terminal + soundboard", Color(0xFF05080A), Color(0xFF0E2A1A)),
)

private fun ambienceFor(dest: Dest, room: RoomTheme): AmbienceBed = when (dest) {
    Dest.DEN -> when (room) {
        RoomTheme.LOUNGE -> AmbienceBed.STADIUM
        RoomTheme.BUNKER -> AmbienceBed.SERVER_ROOM
        RoomTheme.TROPHY -> AmbienceBed.STUDIO
        RoomTheme.PUB -> AmbienceBed.PUB
        RoomTheme.CINEMA -> AmbienceBed.PROJECTOR
    }
    Dest.QUIZ, Dest.SHOP, Dest.CHESS, Dest.GAMES -> AmbienceBed.STUDIO
    Dest.FILM -> AmbienceBed.PROJECTOR
    Dest.PENS -> AmbienceBed.STADIUM
    Dest.ORACLE, Dest.TERMINAL -> AmbienceBed.SERVER_ROOM
    Dest.VOICE_LAB -> AmbienceBed.STUDIO
    Dest.ESSAY -> AmbienceBed.STUDIO
    Dest.RACE -> AmbienceBed.STADIUM
    Dest.CARDS -> AmbienceBed.STUDIO
    Dest.GARAGE -> AmbienceBed.STADIUM
    Dest.PLATFORMER -> AmbienceBed.STUDIO
    Dest.CHAT -> AmbienceBed.STUDIO
    Dest.PHONE -> AmbienceBed.STUDIO
    Dest.DASH -> AmbienceBed.STADIUM
    Dest.RHYTHM -> AmbienceBed.STUDIO
    Dest.NIGHT -> AmbienceBed.SERVER_ROOM
}

@Composable
fun TaffApp(vm: TaffViewModel) {
    val player by vm.player.collectAsStateWithLifecycle()
    var dest by rememberSaveable { mutableStateOf(Dest.DEN) }
    var toast by remember { mutableStateOf<Toast?>(null) }

    val micLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) vm.setVoiceEcho(true)
        vm.onMicPermissionResult(granted)
    }
    val requestMic = { micLauncher.launch(Manifest.permission.RECORD_AUDIO) }

    LaunchedEffect(Unit) {
        vm.toasts.collect { t ->
            toast = t
            delay(2600)
            toast = null
        }
    }
    // Ambience follows the screen (and the Den's room).
    LaunchedEffect(dest, player.room) { vm.setAmbience(ambienceFor(dest, player.roomTheme)) }

    fun go(d: Dest) {
        if (dest != d) {
            dest = d
            vm.sfx.play(Sfx.CLICK, 0.6f)
            vm.sfx.play(Sfx.WHOOSH, 0.25f)
        }
    }

    BackHandler(enabled = !dest.tab) { go(Dest.GAMES) }

    Box(Modifier.fillMaxSize()) {
        Scaffold(
            modifier = Modifier.screenFilter(player.screenFilter).shaken(vm.screenShake),
            containerColor = TaffColors.Night,
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                NavigationBar(containerColor = Color(0xFF070B18), tonalElevation = 0.dp) {
                    Dest.entries.filter { it.tab }.forEach { d ->
                        val selected = dest == d || (d == Dest.GAMES && !dest.tab)
                        NavigationBarItem(
                            selected = selected,
                            onClick = { go(d) },
                            icon = { Text(d.icon, fontSize = 20.sp, fontWeight = FontWeight.Bold) },
                            label = { Text(d.label, fontSize = 11.sp, maxLines = 1) },
                            colors = NavigationBarItemDefaults.colors(
                                indicatorColor = TaffColors.Blue.copy(alpha = 0.35f),
                                selectedTextColor = Color.White,
                                unselectedTextColor = TaffColors.Muted,
                            ),
                        )
                    }
                }
            },
        ) { padding ->
            Column(Modifier.fillMaxSize().padding(padding)) {
                if (!dest.tab) {
                    Row(
                        Modifier.fillMaxWidth().background(Color(0xFF070B18)).padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Pill("← Arcade") { go(Dest.GAMES) }
                        Spacer(Modifier.width(10.dp))
                        Text("${dest.icon}  ${dest.label}", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
                Box(Modifier.fillMaxSize()) {
                    AnimatedContent(
                        targetState = dest,
                        transitionSpec = { (fadeIn(tween(220)) + scaleIn(initialScale = 0.97f, animationSpec = tween(220))) togetherWith fadeOut(tween(120)) },
                        label = "screen",
                    ) { d ->
                        when (d) {
                            Dest.DEN -> HomeScreen(vm, requestMic)
                            Dest.QUIZ -> QuizScreen(vm)
                            Dest.FILM -> FilmScreen(vm)
                            Dest.GAMES -> GamesHubScreen(hubEntries) { key -> go(Dest.valueOf(key)) }
                            Dest.SHOP -> ShopScreen(vm)
                            Dest.CHESS -> ChessScreen(vm)
                            Dest.ORACLE -> OracleScreen(vm)
                            Dest.PENS -> PenaltyScreen(vm)
                            Dest.TERMINAL -> TerminalScreen(vm)
                            Dest.VOICE_LAB -> VoiceLabScreen(vm)
                            Dest.ESSAY -> EssayScreen(vm)
                            Dest.RACE -> RaceScreen(vm)
                            Dest.CARDS -> CardsScreen(vm)
                            Dest.GARAGE -> GarageScreen(vm)
                            Dest.PLATFORMER -> PlatformerScreen(vm)
                            Dest.CHAT -> ChatScreen(vm)
                            Dest.PHONE -> PhoneScreen(vm) { d -> go(d) }
                            Dest.DASH -> DashScreen(vm)
                            Dest.RHYTHM -> RhythmScreen(vm)
                            Dest.NIGHT -> NightScreen(vm)
                        }
                    }
                }
            }
        }
        // Confetti, sparks and flashes over everything; touches pass straight through.
        FxOverlay(vm.fxEvents, vm.screenShake, Modifier.fillMaxSize())
        AnimatedVisibility(
            visible = toast != null,
            enter = slideInVertically { -it } + fadeIn(),
            exit = slideOutVertically { -it } + fadeOut(),
            modifier = Modifier.align(Alignment.TopCenter).windowInsetsPadding(WindowInsets.safeDrawing).padding(top = 8.dp),
        ) {
            val t = toast
            if (t != null) ToastCard(t)
        }
    }
}

@Composable
private fun ToastCard(t: Toast) {
    Row(
        Modifier
            .padding(horizontal = 16.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xF0101830))
            .border(1.dp, TaffColors.Gold.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(t.emoji, fontSize = 26.sp)
        Spacer(Modifier.width(10.dp))
        Column {
            Text(t.title, color = TaffColors.Gold, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            Text(t.body, color = Color.White, fontSize = 12.sp)
        }
    }
}
