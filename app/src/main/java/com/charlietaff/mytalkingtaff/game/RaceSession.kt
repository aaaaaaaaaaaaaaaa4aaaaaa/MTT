package com.charlietaff.mytalkingtaff.game

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewModelScope
import com.charlietaff.mytalkingtaff.TaffViewModel
import com.charlietaff.mytalkingtaff.audio.Sfx
import com.charlietaff.mytalkingtaff.audio.VoicePreset
import com.charlietaff.mytalkingtaff.character.CharacterState
import com.charlietaff.mytalkingtaff.content.TaffLines
import com.charlietaff.mytalkingtaff.device.Buzz
import com.charlietaff.mytalkingtaff.film.BigSteve
import com.charlietaff.mytalkingtaff.race.Driver
import com.charlietaff.mytalkingtaff.race.ObstacleType
import com.charlietaff.mytalkingtaff.race.RaceEngine
import com.charlietaff.mytalkingtaff.race.RaceEvent
import com.charlietaff.mytalkingtaff.ui.fx.FxEvent
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

enum class RacePhase { INTRO, COUNTDOWN, RACING, FINISHED }

data class RaceResult(val won: Boolean, val playerTime: Float, val steveTime: Float?, val hits: Int, val coins: Int, val isBest: Boolean)

/**
 * "Race Big Steve": wraps the pure [RaceEngine] with the frame loop, steering input,
 * Steve's trash talk (in his own voice preset), sound, juice and saving results.
 */
class RaceSession(private val vm: TaffViewModel) {
    var phase by mutableStateOf(RacePhase.INTRO)
        private set
    var engine by mutableStateOf<RaceEngine?>(null)
        private set
    var version by mutableIntStateOf(0)
        private set
    var countdown by mutableIntStateOf(3)
        private set
    var result by mutableStateOf<RaceResult?>(null)
        private set

    /** Where the player's finger is steering (-1..1), or null when not touching. */
    @Volatile var steer: Float? = null

    private var loop: Job? = null
    private var screenVisible = false
    private var appForeground = true
    private var lastTalk = 0L

    private val running: Boolean get() = screenVisible && appForeground

    fun setScreenVisible(v: Boolean) {
        screenVisible = v
        if (!v) steer = null
    }

    fun onAppForeground(fg: Boolean) {
        appForeground = fg
    }

    fun cancel() {
        loop?.cancel()
    }

    fun start() {
        cancel()
        val e = RaceEngine()
        engine = e
        result = null
        steer = null
        phase = RacePhase.COUNTDOWN
        version++
        talk(TaffLines.pick(BigSteve.raceStart), force = true)
        loop = vm.viewModelScope.launch {
            for (n in 3 downTo 1) {
                countdown = n
                vm.sfx.play(Sfx.BEEP)
                vm.haptics.buzz(Buzz.TAP)
                delay(800)
            }
            countdown = 0
            vm.sfx.play(Sfx.HORN)
            vm.fx(FxEvent.Flash(androidx.compose.ui.graphics.Color(0x3300E054), 200))
            phase = RacePhase.RACING
            var last = System.nanoTime()
            while (isActive && phase == RacePhase.RACING) {
                delay(16)
                val now = System.nanoTime()
                val dt = ((now - last) / 1e9f).coerceAtMost(0.05f)
                last = now
                if (!running) continue
                // Finger first; otherwise tilt the phone to steer.
                val target = steer ?: vm.tilt.tilt.value.first.let { if (kotlin.math.abs(it) > 0.08f) (e.player.x + it * 0.9f) else null }
                e.step(dt, target).forEach { handle(it, e) }
                version++
                if (e.over) finish(e)
            }
        }
    }

    private fun handle(ev: RaceEvent, e: RaceEngine) {
        when (ev) {
            is RaceEvent.Hit -> if (ev.who == Driver.PLAYER) {
                vm.sfx.play(if (ev.type == ObstacleType.OIL) Sfx.GLITCH else Sfx.IMPACT)
                vm.haptics.buzz(if (ev.type == ObstacleType.PUDDLE) Buzz.TAP else Buzz.THUD)
                vm.fx(FxEvent.Shake(if (ev.type == ObstacleType.PUDDLE) 4f else 10f, 300))
                if (ev.type != ObstacleType.PUDDLE) talk(TaffLines.pick(BigSteve.playerHit))
            } else {
                vm.sfx.play(Sfx.IMPACT, 0.5f)
                talk(TaffLines.pick(BigSteve.steveHit))
            }
            is RaceEvent.Boost -> if (ev.who == Driver.PLAYER) {
                vm.sfx.play(Sfx.WHOOSH)
                vm.haptics.buzz(Buzz.SUCCESS)
                vm.fx(FxEvent.Flash(androidx.compose.ui.graphics.Color(0x2200E054), 150))
            }
            is RaceEvent.Coin -> vm.sfx.play(Sfx.COIN, 0.7f)
            is RaceEvent.LeadChange -> if (e.time > 3f) {
                if (ev.leader == Driver.STEVE) talk(TaffLines.pick(BigSteve.steveOvertakes)) else talk(TaffLines.pick(BigSteve.playerOvertakes))
            }
            is RaceEvent.Finished -> if (ev.who == Driver.STEVE) vm.sfx.play(Sfx.WHISTLE)
        }
    }

    /** Steve's trash talk, rate-limited so it doesn't drown the race. */
    private fun talk(line: String, force: Boolean = false) {
        val now = System.currentTimeMillis()
        if (!force && now - lastTalk < 3500) return
        lastTalk = now
        vm.perform(CharacterState.HACKER_SMUG, line, null, null, 2500, VoicePreset.BIG_STEVE)
    }

    private fun finish(e: RaceEngine) {
        phase = RacePhase.FINISHED
        val won = e.playerWon
        val time = e.player.finishTime ?: e.time
        val best = vm.player.value.stat(Stat.RACE_BEST_MS)
        val ms = (time * 1000).toInt()
        val isBest = best == 0 || ms < best
        val coins = (if (won) 40 else 8) + e.player.coins * 2
        result = RaceResult(won, time, e.steve.finishTime, e.player.hits, coins, isBest)
        vm.mutate { s ->
            var n = s.inc(Stat.RACES)
            if (won) n = n.inc(Stat.RACE_WINS)
            if (won && e.player.hits == 0) n = n.inc(Stat.RACE_CLEAN_WINS)
            if (isBest) n = n.copy(stats = n.stats + (Stat.RACE_BEST_MS to ms))
            n
        }
        vm.addCoins(coins, if (won) "Beat Big Steve in ${RaceEngine.formatTime(time)}" else "Raced Big Steve")
        if (won) {
            vm.celebrate(Sfx.CHANT)
            lastTalk = 0
            talk(TaffLines.pick(BigSteve.playerWins), force = true)
        } else {
            vm.slam(0.5f)
            talk(TaffLines.pick(BigSteve.steveWins), force = true)
        }
        version++
    }

    fun backToIntro() {
        cancel()
        phase = RacePhase.INTRO
        engine = null
        result = null
        version++
    }
}
