package com.charlietaff.mytalkingtaff.game

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewModelScope
import com.charlietaff.mytalkingtaff.TaffViewModel
import com.charlietaff.mytalkingtaff.audio.Sfx
import com.charlietaff.mytalkingtaff.character.CharacterState
import com.charlietaff.mytalkingtaff.content.TaffLines
import com.charlietaff.mytalkingtaff.device.Buzz
import com.charlietaff.mytalkingtaff.night.NightConfig
import com.charlietaff.mytalkingtaff.night.NightEngine
import com.charlietaff.mytalkingtaff.night.NightEvent
import com.charlietaff.mytalkingtaff.night.NightLength
import com.charlietaff.mytalkingtaff.night.NightState
import com.charlietaff.mytalkingtaff.night.Room
import com.charlietaff.mytalkingtaff.ui.fx.FxEvent
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

enum class NightPhase { MENU, INTRO, PLAYING, SCARE, DEAD, WON }

data class NightResult(val won: Boolean, val night: Int, val hour: Int, val coins: Int, val powerLeft: Int, val cause: String?, val firstClear: Boolean)

/**
 * "Five Nights at Taff's": wraps the pure [NightEngine] with the frame loop, cameras and controls,
 * the Sound Engine cues, the jump-scare sequence, best nights and Fox Coin payouts.
 */
class NightSession(private val vm: TaffViewModel) {
    var phase by mutableStateOf(NightPhase.MENU)
        private set
    var engine by mutableStateOf<NightEngine?>(null)
        private set
    var version by mutableIntStateOf(0)
        private set
    var result by mutableStateOf<NightResult?>(null)
        private set
    var length by mutableStateOf(NightLength.STANDARD)
    var cfg by mutableStateOf(NightConfig(1))
        private set

    // Animation state the canvas reads every frame.
    var shutterAnim = 0f
    var scareT = 0f
    var blackoutT = 0f
    var staticBurst = 0f
    var flicker = 0f
    var introT = 0f
    private var lastTalk = 0L

    private var loop: Job? = null
    private var screenVisible = false
    private var appForeground = true
    private val running: Boolean get() = screenVisible && appForeground

    fun setScreenVisible(v: Boolean) {
        screenVisible = v
        if (!v) {
            val e = engine
            if (e != null) { e.setFlash(false) }
            if (phase == NightPhase.PLAYING || phase == NightPhase.INTRO) backToMenu()
        }
    }

    fun onAppForeground(fg: Boolean) {
        appForeground = fg
        engine?.setFlash(false)
    }

    fun cancel() { loop?.cancel() }

    fun bestNight() = vm.player.value.stat(BEST_NIGHT)
    fun unlocked(night: Int) = night == 1 || bestNight() >= night - 1

    fun start(night: Int) {
        cancel()
        cfg = NightConfig(night, length)
        val e = NightEngine(cfg, System.nanoTime())
        engine = e
        result = null
        shutterAnim = 0f; scareT = 0f; blackoutT = 0f; staticBurst = 0f; introT = 0f
        phase = NightPhase.INTRO
        version++
        vm.sfx.play(Sfx.STING, 0.7f)
        loop = vm.viewModelScope.launch {
            var last = System.nanoTime()
            while (isActive) {
                delay(16)
                val now = System.nanoTime()
                val dt = ((now - last) / 1e9f).coerceAtMost(0.05f)
                last = now
                if (!running) continue
                when (phase) {
                    NightPhase.INTRO -> { introT += dt; if (introT >= 2.4f) phase = NightPhase.PLAYING }
                    NightPhase.PLAYING -> {
                        e.step(dt).forEach { handle(it, e) }
                        animate(e, dt)
                        if (e.state == NightState.WON) { win(e); break }
                    }
                    NightPhase.SCARE -> {
                        scareT += dt
                        staticBurst = 1f
                        if (scareT >= SCARE_SECONDS) { die(e); break }
                    }
                    else -> break
                }
                version++
            }
        }
    }

    fun backToMenu() {
        cancel()
        engine?.setFlash(false)
        phase = NightPhase.MENU
        engine = null
        result = null
        version++
    }

    // ---------------- controls ----------------
    fun toggleShutter() {
        val e = engine ?: return
        if (phase != NightPhase.PLAYING) return
        if (e.toggleShutter()) { vm.sfx.play(Sfx.DOOR, 0.8f); vm.haptics.buzz(Buzz.TAP) }
    }

    fun setFlash(on: Boolean) {
        val e = engine ?: return
        if (phase != NightPhase.PLAYING) { e.setFlash(false); return }
        if (on && !e.flashOn && !e.blackout) vm.sfx.play(Sfx.FLASH, 0.7f)
        e.setFlash(on)
    }

    fun toggleMonitor() {
        val e = engine ?: return
        if (phase != NightPhase.PLAYING || e.blackout) return
        e.setMonitor(!e.monitorOpen)
        staticBurst = 0.6f
        vm.sfx.play(Sfx.STATIC, 0.35f)
    }

    fun selectCamera(c: Int) {
        val e = engine ?: return
        e.selectCamera(c)
        staticBurst = 0.5f
        vm.sfx.play(Sfx.CLICK, 0.6f)
    }

    fun ping() {
        val e = engine ?: return
        if (phase != NightPhase.PLAYING) return
        if (e.ping(e.camera)) { vm.sfx.play(Sfx.PING, 0.8f); vm.haptics.buzz(Buzz.TAP) }
    }

    // ---------------- events ----------------
    private fun handle(ev: NightEvent, e: NightEngine) {
        when (ev) {
            is NightEvent.Moved -> {
                if (ev.audible) vm.sfx.play(Sfx.FOOTSTEP, if (ev.to == Room.HALL) 1f else 0.45f)
                if (ev.to == Room.HALL) { vm.sfx.play(Sfx.STING, 0.5f); vm.haptics.buzz(Buzz.THUD); flicker = 0.6f }
                if (e.monitorOpen && (ev.from.cam == e.camera || ev.to.cam == e.camera)) staticBurst = 0.8f
            }
            NightEvent.Knock -> { vm.sfx.play(Sfx.DOOR, 1f); vm.fx(FxEvent.Shake(5f, 200)) }
            is NightEvent.FlashScare -> if (ev.worked) { vm.sfx.play(Sfx.STATIC, 0.6f); vm.sfx.play(Sfx.WHOOSH, 0.7f) }
            NightEvent.PowerOut -> { vm.sfx.play(Sfx.POWER_DOWN, 0.9f); vm.fx(FxEvent.Shake(8f, 400)); blackoutT = 0f }
            is NightEvent.Hour -> { vm.sfx.play(Sfx.CHIME, 0.5f) }
            is NightEvent.JumpScare -> {
                vm.sfx.play(Sfx.JUMPSCARE, 1f)
                vm.haptics.buzz(Buzz.ERROR)
                vm.fx(FxEvent.Shake(26f, 900))
                vm.fx(FxEvent.Flash(androidx.compose.ui.graphics.Color(0xAAFF1744), 300))
                vm.speaker.punchIn(1.5f, 900)
                vm.speaker.impact(1.2f, 1f)
                scareT = 0f
                phase = NightPhase.SCARE
            }
            NightEvent.Lure -> {}
            NightEvent.Won -> {}
        }
    }

    private fun animate(e: NightEngine, dt: Float) {
        val target = if (e.shutterClosed) 1f else 0f
        shutterAnim += (target - shutterAnim).coerceIn(-dt * 5f, dt * 5f)
        if (e.blackout) blackoutT += dt
        staticBurst = (staticBurst - dt * 2.5f).coerceAtLeast(0f)
        flicker = (flicker - dt * 2f).coerceAtLeast(0f)
    }

    private fun die(e: NightEngine) {
        val reward = e.coins()
        result = NightResult(false, cfg.night, e.hour, reward, e.power.toInt(), e.deathCause, false)
        vm.mutate { s -> s.inc(DEATHS).inc(HOURS, e.hour) }
        if (reward > 0) vm.addCoins(reward, "Five Nights at Taff's: night ${cfg.night}")
        phase = NightPhase.DEAD
        vm.slam(0.7f)
        talk(TaffLines.pick(NightLines.roast(e.deathCause)), CharacterState.HACKER_SMUG)
        version++
    }

    private fun win(e: NightEngine) {
        val reward = e.coins()
        val first = bestNight() < cfg.night
        val left = e.power.toInt()
        result = NightResult(true, cfg.night, 6, reward, left, null, first)
        vm.mutate { s ->
            var n = s.inc(WINS).inc(HOURS, 6)
            if (first) n = n.copy(stats = n.stats + (BEST_NIGHT to cfg.night))
            if (left > n.stat(BEST_POWER)) n = n.copy(stats = n.stats + (BEST_POWER to left))
            n
        }
        vm.addCoins(reward, "Five Nights at Taff's: survived night ${cfg.night}")
        phase = NightPhase.WON
        vm.sfx.play(Sfx.CHIME)
        vm.celebrate(Sfx.CHEER)
        talk(TaffLines.pick(NightLines.win), CharacterState.ANNOYED)
        version++
    }

    private fun talk(line: String, state: CharacterState) {
        lastTalk = System.currentTimeMillis()
        vm.perform(state, line, null, null, 2600)
    }

    companion object {
        const val SCARE_SECONDS = 1.7f
        const val BEST_NIGHT = "fn_best_night"
        const val WINS = "fn_wins"
        const val DEATHS = "fn_deaths"
        const val HOURS = "fn_hours"
        const val BEST_POWER = "fn_best_power"
    }
}

object NightLines {
    private val door = listOf(
        "Gotcha! You left the door open. Rookie error.", "Knock knock! Oh, you didn't close the shutter. Shame.",
        "I just wanted a quick chat. And a jump scare.", "Security tip: shutters work when they're shut.",
    )
    private val blackout = listOf(
        "Lights out! Should've watched the Root Juice.", "Battery's flat. So is your shift. Sorry, mate.",
        "sudo shutdown now. Your power's gone and so are you.", "I love a power cut. Perfect for sneaking up.",
    )
    fun roast(cause: String?): List<String> = if (cause == "blackout") blackout else door
    val win = listOf("Six AM! You survived. I'll get you next time.", "Fine, fine. You win. Shift's over.", "Clocked off! Night Watch: promoted.")
}
