package com.charlietaff.mytalkingtaff.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.charlietaff.mytalkingtaff.TaffViewModel
import com.charlietaff.mytalkingtaff.character.Lighting
import com.charlietaff.mytalkingtaff.character.TaffCharacter
import com.charlietaff.mytalkingtaff.character.TouchZone

/** Ben on the same rig as Charlie, driven by his own controller. His jaw moves while the voice is speaking. */
@Composable
fun BenView(
    vm: TaffViewModel,
    modifier: Modifier = Modifier,
    lighting: Lighting = Lighting.Neutral,
    onTap: ((TouchZone) -> Unit)? = null,
) {
    val speaking by vm.tts.speaking.collectAsStateWithLifecycle()
    val pulse by vm.tts.wordPulse.collectAsStateWithLifecycle()
    TaffCharacter(
        controller = vm.ben,
        assets = vm.benAssets,
        accessories = emptyList(),
        speaking = speaking,
        wordPulse = pulse,
        echoLevel = 0f,
        modifier = modifier,
        showSubtitles = true,
        lighting = lighting,
        onTap = onTap,
    )
}
