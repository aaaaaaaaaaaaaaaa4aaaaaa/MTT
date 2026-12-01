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
import com.charlietaff.mytalkingtaff.platformer.Level
import com.charlietaff.mytalkingtaff.platformer.Levels
import com.charlietaff.mytalkingtaff.platformer.PlatEvent
import com.charlietaff.mytalkingtaff.platformer.PlatInput
import com.charlietaff.mytalkingtaff.platformer.PlatformerEngine
import com.charlietaff.mytalkingtaff.ui.fx.FxEvent
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

enum class PlatPhase { MENU, COUNTDOWN, PLAYING, LEVEL_DONE, RUN_DONE }

data class PlatResult(
    val levelId: Int,
    val time: Float,
    val par: Float,
    val collected: Int,
    val total: Int,
    val deaths: Int,
    val coins: Int,
    val newBest: Boolean,
    /** Seconds faster (negative) or slower than the previous best on this level; null on a first clear. */
    val deltaToBest: Float?,
)

/**
 * "Taff Run": ten side-scrolling levels with a speedrun timer. Wraps the pure
 * [PlatformerEngine] with the frame loop, controls, sound, Charlie's commentary,
 * best times and Fox Coin rewards. Speedrun mode chains all ten levels on one clock.
 */
class PlatformerSession(private val vm: TaffViewModel) {
    var phase by mutableStateOf(PlatPhase.MENU)
        private set
    var engine by mutableStateOf<PlatformerEngine?>(null)
        private set
    var version by mutableIntStateOf(0)
        private set
    var countdown by mutableIntStateOf(3)
        private set
    var levelId by mutableIntStateOf(1)
        private set
    var speedrun by mutableStateOf(false)
        private set
    var result by mutableStateOf<PlatResult?>(null)
        private set
    /** Sum of finished level times in the current speedrun. */
    var runBanked by mutableStateOf(0f)
        private set
    val splits = ArrayList<PlatResult>()
    var runTotal by mutableStateOf<Float?>(null)
        private set
    var runIsBest by mutableStateOf(false)
        private set

    /** Written by the on-screen buttons. */
    val input = PlatInput()

    private var loop: Job? = null
    private var screenVisible = false
    private var appForeground = true
    private var lastTalk = 0L
    private val running: Boolean get() = screenVisible && appForeground

    fun setScreenVisible(v: Boolean) {
        screenVisible = v
        if (!v) releaseInput()
    }

    fun onAppForeground(fg: Boolean) {
        appForeground = fg
        if (!fg) releaseInput()
    }

    private fun releaseInput() {
        input.left = false; input.right = false; input.jump = false
    }

    fun cancel() {
        loop?.cancel()
    }

    // ---------------- stats ----------------
    fun best(id: Int): Int = vm.player.value.stat(bestKey(id))
    fun unlocked(id: Int): Boolean = id == 1 || best(id - 1) > 0
    fun runBest(): Int = vm.player.value.stat(RUN_BEST)
    fun cleared(): Int = Levels.all.count { best(it.id) > 0 }

    // ---------------- flow ----------------
    fun playLevel(id: Int) {
        speedrun = false
        runBanked = 0f
        splits.clear()
        runTotal = null
        begin(id, withCountdown = true)
    }

    fun startSpeedrun() {
        speedrun = true
        runBanked = 0f
        splits.clear()
        runTotal = null
        runIsBest = false
        begin(1, withCountdown = true)
    }

    fun retry() {
        if (speedrun) startSpeedrun() else begin(levelId, withCountdown = true)
    }

    fun next() {
        val nextId = levelId + 1
        if (nextId > Levels.all.size) { phase = PlatPhase.MENU; return }
        begin(nextId, withCountdown = !speedrun)
    }

    fun backToMenu() {
        cancel()
        releaseInput()
        phase = PlatPhase.MENU
        engine = null
        result = null
        version++
    }

    private fun begin(id: Int, withCountdown: Boolean) {
        cancel()
        releaseInput()
        levelId = id
        val e = PlatformerEngine(Level(Levels.byId(id)))
        engine = e
        result = null
        phase = PlatPhase.COUNTDOWN
        version++
        if (id == 1 || !speedrun) talk(TaffLines.pick(PlatLines.start), CharacterState.HYPED, force = true)
        loop = vm.viewModelScope.launch {
            if (withCountdown) {
                for (n in 3 downTo 1) {
                    countdown = n
                    vm.sfx.play(Sfx.BEEP)
                    delay(650)
                }
            }
            countdown = 0
            vm.sfx.play(Sfx.HORN, 0.6f)
            phase = PlatPhase.PLAYING
            var last = System.nanoTime()
            while (isActive && phase == PlatPhase.PLAYING) {
                delay(8)
                val now = System.nanoTime()
                val dt = ((now - last) / 1e9f).coerceAtMost(0.05f)
                last = now
                if (!running) continue
                e.step(dt, input).forEach { handle(it) }
                version++
                if (e.finished) { finish(e); break }
            }
        }
    }

    private fun handle(ev: PlatEvent) {
        when (ev) {
            PlatEvent.Jump -> vm.sfx.play(Sfx.POP, 0.35f)
            PlatEvent.Land -> {}
            PlatEvent.Coin -> vm.sfx.play(Sfx.COIN, 0.6f)
            PlatEvent.Stomp -> { vm.sfx.play(Sfx.KICK, 0.8f); vm.haptics.buzz(Buzz.TAP); talk(TaffLines.pick(PlatLines.stomp), CharacterState.CELEBRATING) }
            PlatEvent.Bounce -> { vm.sfx.play(Sfx.WHOOSH, 0.8f); vm.haptics.buzz(Buzz.TAP) }
            PlatEvent.Checkpoint -> { vm.sfx.play(Sfx.CHIME, 0.7f); talk(TaffLines.pick(PlatLines.checkpoint), CharacterState.TALKING) }
            is PlatEvent.Death -> {
                vm.sfx.play(Sfx.IMPACT)
                vm.haptics.buzz(Buzz.THUD)
                vm.fx(FxEvent.Shake(8f, 250))
                talk(TaffLines.pick(PlatLines.death), CharacterState.ANNOYED)
            }
            PlatEvent.Finish -> {}
        }
    }

    private fun talk(line: String, state: CharacterState, force: Boolean = false) {
        val now = System.currentTimeMillis()
        if (!force && now - lastTalk < 4000) return
        lastTalk = now
        vm.perform(state, line, null, null, 1800)
    }

    private fun finish(e: PlatformerEngine) {
        val def = Levels.byId(levelId)
        val time = e.finishTime
        val ms = (time * 1000).toInt()
        val prev = best(levelId)
        val first = prev == 0
        val newBest = first || ms < prev
        val underPar = time < def.parSeconds
        val coins = 10 + e.collected + (if (underPar) 15 else 0) + (if (first) 20 else 0)
        val res = PlatResult(
            levelId, time, def.parSeconds, e.collected, e.totalPickups, e.deaths, coins, newBest,
            if (first) null else (ms - prev) / 1000f,
        )
        result = res
        vm.mutate { s ->
            var n = s.inc(LEVELS_CLEARED_TOTAL)
            n = n.inc(PLAT_DEATHS, e.deaths)
            n = n.inc(PLAT_PICKUPS, e.collected)
            if (underPar) n = n.inc(PLAT_PAR_BEATS)
            if (newBest) n = n.copy(stats = n.stats + (bestKey(levelId) to ms))
            n
        }
        vm.addCoins(coins, "Taff Run: ${def.name}")
        vm.sfx.play(Sfx.HORN)
        vm.haptics.buzz(Buzz.GOAL)
        talk(TaffLines.pick(if (newBest) PlatLines.newBest else PlatLines.finish), CharacterState.CELEBRATING, force = true)
        splits.add(res)
        if (speedrun) runBanked += time
        if (speedrun && levelId == Levels.all.size) finishRun() else phase = PlatPhase.LEVEL_DONE
        version++
    }

    private fun finishRun() {
        val total = runBanked
        val ms = (total * 1000).toInt()
        val prev = runBest()
        val isBest = prev == 0 || ms < prev
        runTotal = total
        runIsBest = isBest
        val parTotal = Levels.all.sumOf { it.parSeconds.toDouble() }.toFloat()
        val bonus = 100 + (if (total < parTotal) 150 else 0)
        vm.mutate { s ->
            var n = s.inc(PLAT_RUNS)
            if (isBest) n = n.copy(stats = n.stats + (RUN_BEST to ms))
            n
        }
        vm.addCoins(bonus, "Taff Run: full speedrun")
        vm.celebrate(Sfx.CHANT)
        phase = PlatPhase.RUN_DONE
    }

    companion object {
        fun bestKey(id: Int) = "plat_best_$id"
        const val RUN_BEST = "plat_run_best"
        const val PLAT_RUNS = "plat_runs"
        const val LEVELS_CLEARED_TOTAL = "plat_clears"
        const val PLAT_DEATHS = "plat_deaths"
        const val PLAT_PICKUPS = "plat_pickups"
        const val PLAT_PAR_BEATS = "plat_par_beats"
    }
}

/** Charlie's running commentary for Taff Run. */
object PlatLines {
    val start = listOf("Taff Run! Ten levels. Mind the gaps.", "Right, speedrun mode. Timer's live. Don't blink.", "Let's go! Chat shit, get running!")
    val stomp = listOf("Stomped!", "Get in! Straight on his head!", "Squish! Sorry. Not sorry.", "Boing! Defender down!")
    val checkpoint = listOf("Checkpoint! Banked.", "Safe point. Like a good back four.", "Flag planted. Carry on.")
    val death = listOf("Ouch! Back to the checkpoint.", "That's a red card. Run it back.", "Segmentation fault! Respawning…", "Lag! That was lag!", "Not the spikes again!")
    val finish = listOf("Level clear! Next!", "Done! Keep that pace.", "Over the line! Onwards!")
    val newBest = listOf("New personal best! Frame it!", "PB! Absolute speedrunner energy!", "Gold split! That's a record!")
}
