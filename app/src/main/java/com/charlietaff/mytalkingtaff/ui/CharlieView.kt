package com.charlietaff.mytalkingtaff.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.charlietaff.mytalkingtaff.TaffViewModel
import com.charlietaff.mytalkingtaff.audio.VoiceEcho
import com.charlietaff.mytalkingtaff.character.Lighting
import com.charlietaff.mytalkingtaff.character.TaffCharacter

/** Charlie wired to the shared ViewModel: voice, mouth level, accessories and subtitles. */
@Composable
fun CharlieView(
    vm: TaffViewModel,
    modifier: Modifier = Modifier,
    interactive: Boolean = false,
    subtitles: Boolean = true,
    lighting: Lighting = Lighting.Neutral,
) {
    if (vm.hero == com.charlietaff.mytalkingtaff.Hero.BEN) {
        BenView(vm, modifier, lighting, if (interactive) vm::onPoke else null)
        return
    }
    val player by vm.player.collectAsStateWithLifecycle()
    val speaking by vm.tts.speaking.collectAsStateWithLifecycle()
    val pulse by vm.tts.wordPulse.collectAsStateWithLifecycle()
    val echoPhase by vm.echo.phase.collectAsStateWithLifecycle()
    val echoLevel by vm.echo.level.collectAsStateWithLifecycle()
    // Only move the mouth for the replay, not while he is "listening" to you.
    val mouthFromEcho = if (echoPhase == VoiceEcho.Phase.REPLAYING) echoLevel * 1.6f else 0f
    TaffCharacter(
        controller = vm.character,
        assets = vm.assets,
        accessories = player.wornAccessories,
        speaking = speaking || echoPhase == VoiceEcho.Phase.REPLAYING,
        wordPulse = pulse,
        echoLevel = mouthFromEcho.coerceAtMost(1f),
        modifier = modifier,
        showSubtitles = subtitles && player.subtitles,
        lighting = lighting,
        onTap = if (interactive) vm::onPoke else null,
        onSwipe = if (interactive) vm::onSwipe else null,
        onLongPress = if (interactive) vm::onLongPress else null,
    )
}
