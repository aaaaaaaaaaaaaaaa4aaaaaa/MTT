package com.charlietaff.mytalkingtaff.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.charlietaff.mytalkingtaff.TaffViewModel
import com.charlietaff.mytalkingtaff.audio.Sfx
import com.charlietaff.mytalkingtaff.character.CharacterState
import com.charlietaff.mytalkingtaff.character.Emote
import com.charlietaff.mytalkingtaff.character.TouchZone
import com.charlietaff.mytalkingtaff.content.TaffLines
import com.charlietaff.mytalkingtaff.device.Buzz
import com.charlietaff.mytalkingtaff.film.Ben
import com.charlietaff.mytalkingtaff.ui.BenView
import com.charlietaff.mytalkingtaff.ui.Pill
import com.charlietaff.mytalkingtaff.ui.SetPiece
import com.charlietaff.mytalkingtaff.ui.Stage
import com.charlietaff.mytalkingtaff.ui.theme.TaffColors

/** Ben's Garage: a second talking character. Poke him, or ask about go-karts, AI and Brighton. */
@Composable
fun GarageScreen(vm: TaffViewModel) {
    val tilt by vm.tilt.tilt.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) {
        vm.performBen(CharacterState.TALKING, TaffLines.pick(Ben.greet), 3200)
    }
    Column(Modifier.fillMaxSize()) {
        Stage(SetPiece.LOUNGE, tilt, Modifier.weight(1f).fillMaxWidth()) {
            BenView(vm, Modifier.fillMaxSize()) { zone ->
                when (zone) {
                    TouchZone.HEAD -> vm.performBen(CharacterState.ANNOYED, TaffLines.pick(Ben.tapHead), 2400, Sfx.POP, Buzz.TAP)
                    TouchZone.TORSO -> vm.performBen(CharacterState.THINKING, TaffLines.pick(Ben.tapTorso), 2400, Sfx.POP, Buzz.TAP)
                    TouchZone.BOOTS -> vm.performBen(CharacterState.HYPED, TaffLines.pick(Ben.tapBoots), 2400, Sfx.WHOOSH, Buzz.TAP)
                }
            }
        }
        Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                Ben.interests.joinToString("   "), color = TaffColors.Muted, fontSize = 12.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Pill("🏎️ Go-karts") {
                    vm.performBen(CharacterState.HYPED, TaffLines.pick(Ben.kartTalk), 4500, Sfx.WHOOSH, Buzz.TAP)
                }
                Pill("🤖 AI") {
                    vm.performBen(CharacterState.HACKER_SMUG, TaffLines.pick(Ben.aiTalk), 4500, Sfx.GLITCH, Buzz.TAP)
                }
                Pill("🔵⚪ Brighton") {
                    vm.performBen(CharacterState.CELEBRATING, TaffLines.pick(Ben.brightonTalk), 4000, Sfx.CHANT, Buzz.TAP)
                }
                Pill(if (vm.hero == com.charlietaff.mytalkingtaff.Hero.BEN) "🔁 Back to Charlie" else "🔁 Make Ben the host") { vm.switchHero() }
                Pill("🏁 Full throttle", color = Color(0xFF00C853), textColor = Color.Black) {
                    vm.ben.emote(Emote.ANGER, 1500)
                    vm.ben.punchIn(1.25f, 1200)
                    vm.performBen(CharacterState.CELEBRATING, TaffLines.pick(Ben.turbo), 3000, Sfx.HORN, Buzz.THUD)
                }
            }
        }
    }
}
