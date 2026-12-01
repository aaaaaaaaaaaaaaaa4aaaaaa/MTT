package com.charlietaff.mytalkingtaff.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.text.font.FontWeight
import com.charlietaff.mytalkingtaff.audio.VoicePreset
import com.charlietaff.mytalkingtaff.ui.SetPiece
import com.charlietaff.mytalkingtaff.ui.Stage
import com.charlietaff.mytalkingtaff.ui.fx.CinemaOverlay
import com.charlietaff.mytalkingtaff.ui.lighting
import com.charlietaff.mytalkingtaff.ui.toSet
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.charlietaff.mytalkingtaff.TaffViewModel
import com.charlietaff.mytalkingtaff.audio.VoiceEcho
import com.charlietaff.mytalkingtaff.game.Feed
import com.charlietaff.mytalkingtaff.ui.CharlieView
import com.charlietaff.mytalkingtaff.ui.CoinBadge
import com.charlietaff.mytalkingtaff.ui.MeterBar
import com.charlietaff.mytalkingtaff.ui.Panel
import com.charlietaff.mytalkingtaff.ui.Pill
import com.charlietaff.mytalkingtaff.ui.theme.TaffColors

/** The Command Den: Charlie front and centre with touch zones, meters and feeding. */
@Composable
fun HomeScreen(vm: TaffViewModel, requestMic: () -> Unit) {
    val player by vm.player.collectAsStateWithLifecycle()
    val meters by vm.meters.collectAsStateWithLifecycle()
    val echoPhase by vm.echo.phase.collectAsStateWithLifecycle()
    val tilt by vm.tilt.tilt.collectAsStateWithLifecycle()
    var showSettings by remember { mutableStateOf(false) }
    val set = player.roomTheme.toSet()

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val wide = maxWidth > 600.dp && maxWidth > maxHeight * 0.9f
        // Layered set: backdrop, Charlie, desk, foreground FX. UI floats on top.
        Stage(set, tilt, Modifier.fillMaxSize(), parallax = player.parallax) {
            val charlieModifier = if (wide) {
                Modifier.fillMaxHeight().fillMaxWidth(0.55f).padding(top = 12.dp, bottom = 24.dp)
            } else {
                Modifier.fillMaxSize().padding(top = 150.dp, bottom = 96.dp)
            }
            CharlieView(vm, charlieModifier, interactive = true, lighting = set.lighting())
        }
        if (set == SetPiece.CINEMA) CinemaOverlay(player.letterbox, player.filmGrain, Modifier.fillMaxSize())
        Box(Modifier.fillMaxSize()) {

            val topBar: @Composable () -> Unit = {
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    CoinBadge(player.coins)
                    if (vm.canCheckIn(player)) {
                        Pill("📅 Check in", color = TaffColors.Fox, textColor = Color.Black) { vm.checkIn() }
                    }
                    Spacer(Modifier.weight(1f))
                    Pill(if (player.voiceEcho) "🎙️ On" else "🎙️", color = if (player.voiceEcho) TaffColors.Kali.copy(alpha = 0.35f) else TaffColors.PanelHigh) {
                        if (player.voiceEcho) vm.setVoiceEcho(false)
                        else if (vm.echo.hasPermission()) vm.setVoiceEcho(true)
                        else requestMic()
                    }
                    Pill(if (vm.hero == com.charlietaff.mytalkingtaff.Hero.BEN) "🔁 Charlie" else "🔁 Ben") { vm.switchHero() }
                    Pill(if (player.muted) "🔇" else "🔊") { vm.setMuted(!player.muted) }
                    Pill("⚙️") { showSettings = true }
                }
            }
            val meterPanel: @Composable (Modifier) -> Unit = { m ->
                Panel(m) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        MeterBar("⚡ Vardy Hype", meters.hype, TaffColors.Fox)
                        MeterBar("🖥️ Root Uptime", meters.uptime, TaffColors.Kali)
                        MeterBar("🗣️ Matchday Banter", meters.banter, TaffColors.Blue)
                    }
                }
            }
            val feedRow: @Composable (Modifier) -> Unit = { m ->
                Row(m, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Feed.entries.forEach { f ->
                        Pill(
                            "${f.emoji} ${f.title}\n${if (f.price == 0) "free" else "${f.price} 🦊"}",
                            modifier = Modifier.weight(1f),
                        ) { vm.feed(f) }
                    }
                }
            }
            val hint: @Composable () -> Unit = {
                val status = when (echoPhase) {
                    VoiceEcho.Phase.LISTENING -> "🎙️ Talk-back on: say something…"
                    VoiceEcho.Phase.HEARING -> "🎙️ Listening…"
                    VoiceEcho.Phase.REPLAYING -> "🦊 Taff's version:"
                    VoiceEcho.Phase.OFF -> "Tap head / body / boots · swipe to spin · swipe up to launch · long-press to overclock"
                }
                Text(status, color = TaffColors.Muted, fontSize = 11.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            }

            if (wide) {
                Row(Modifier.fillMaxSize().padding(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Spacer(Modifier.weight(1.2f))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        topBar()
                        meterPanel(Modifier.fillMaxWidth())
                        Spacer(Modifier.weight(1f))
                        hint()
                        feedRow(Modifier.fillMaxWidth())
                    }
                }
            } else {
                Column(Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    topBar()
                    meterPanel(Modifier.fillMaxWidth())
                    Spacer(Modifier.weight(1f))
                    hint()
                    feedRow(Modifier.fillMaxWidth())
                }
            }
        }
    }

    if (showSettings) SettingsDialog(vm, requestMic) { showSettings = false }
}

@Composable
fun SettingsDialog(vm: TaffViewModel, requestMic: () -> Unit, onDismiss: () -> Unit) {
    val player by vm.player.collectAsStateWithLifecycle()
    var pitch by remember { mutableFloatStateOf(player.ttsPitch) }
    var rate by remember { mutableFloatStateOf(player.ttsRate) }
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = {
                vm.setVoice(pitch, rate)
                vm.tts.pitch = pitch
                vm.tts.rate = rate
                vm.tts.speak("Ay up. This is me new voice. Chat shit, get banged.")
                onDismiss()
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Close") } },
        title = { Text("Settings") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                SettingSwitch("Sound (master)", !player.muted) { vm.setMuted(!it) }
                SettingSwitch("Haptics", player.haptics) { vm.setHaptics(it) }
                SettingSwitch("Live subtitles", player.subtitles) { vm.setSubtitles(it) }
                SettingSwitch("Talk-back (mic echo)", player.voiceEcho) {
                    if (!it) vm.setVoiceEcho(false) else if (vm.echo.hasPermission()) vm.setVoiceEcho(true) else requestMic()
                }
                HorizontalDivider(Modifier.padding(vertical = 6.dp))
                Text("Voice pitch: ${"%.2f".format(pitch)}", fontSize = 13.sp)
                Slider(pitch, { pitch = it }, valueRange = 0.6f..1.4f)
                Text("Voice speed: ${"%.2f".format(rate)}", fontSize = 13.sp)
                Slider(rate, { rate = it }, valueRange = 0.6f..1.6f)
                Text("Talk-back pitch: ${"%.2f".format(vm.echo.pitchFactor)}x", fontSize = 13.sp, color = TaffColors.Muted)

                HorizontalDivider(Modifier.padding(vertical = 6.dp))
                Text("Audio mixer", fontWeight = FontWeight.Bold)
                MixerRow("\uD83D\uDD14 SFX", player.sfxOn, player.sfxVolume, { on -> vm.setMixer { it.copy(sfxOn = on) } }) { v -> vm.setMixer { it.copy(sfxVolume = v) } }
                MixerRow("\uD83D\uDDE3\uFE0F Voice", player.voiceOn, player.voiceVolume, { on -> vm.setMixer { it.copy(voiceOn = on) } }) { v -> vm.setMixer { it.copy(voiceVolume = v) } }
                MixerRow("\uD83C\uDFDF\uFE0F Ambience", player.ambienceOn, player.ambienceVolume, { on -> vm.setMixer { it.copy(ambienceOn = on) } }) { v -> vm.setMixer { it.copy(ambienceVolume = v) } }

                HorizontalDivider(Modifier.padding(vertical = 6.dp))
                Text("Voice presets (tap to preview)", fontWeight = FontWeight.Bold)
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    VoicePreset.entries.forEach { p -> Pill(p.label) { vm.previewVoice(p) } }
                }

                HorizontalDivider(Modifier.padding(vertical = 6.dp))
                Text("Cinema & depth", fontWeight = FontWeight.Bold)
                SettingSwitch("Letterbox bars", player.letterbox) { vm.setLetterbox(it) }
                SettingSwitch("Film grain", player.filmGrain) { vm.setGrain(it) }
                SettingSwitch("Tilt parallax", player.parallax) { vm.setParallax(it) }
            }
        },
    )
}

@Composable
private fun MixerRow(label: String, on: Boolean, volume: Float, onToggle: (Boolean) -> Unit, onVolume: (Float) -> Unit) {
    // Local slider state so dragging is smooth; the value is saved when the drag ends.
    var v by remember(volume) { mutableFloatStateOf(volume) }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, fontSize = 13.sp, modifier = Modifier.width(96.dp))
        Slider(v, { v = it }, onValueChangeFinished = { onVolume(v) }, enabled = on, modifier = Modifier.weight(1f))
        Switch(checked = on, onCheckedChange = onToggle)
    }
}

@Composable
private fun SettingSwitch(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, modifier = Modifier.weight(1f))
        Spacer(Modifier.width(8.dp))
        Switch(checked = checked, onCheckedChange = onChange)
    }
    Spacer(Modifier.height(2.dp))
}
