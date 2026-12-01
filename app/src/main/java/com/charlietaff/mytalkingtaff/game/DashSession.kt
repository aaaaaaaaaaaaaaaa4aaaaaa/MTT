package com.charlietaff.mytalkingtaff.game

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewModelScope
import com.charlietaff.mytalkingtaff.TaffViewModel
import com.charlietaff.mytalkingtaff.audio.Sfx
import com.charlietaff.mytalkingtaff.character.CharacterState
import com.charlietaff.mytalkingtaff.character.Spring
import com.charlietaff.mytalkingtaff.content.TaffLines
import com.charlietaff.mytalkingtaff.dash.DashEngine
import com.charlietaff.mytalkingtaff.dash.DashEvent
import com.charlietaff.mytalkingtaff.dash.DashLevel
import com.charlietaff.mytalkingtaff.dash.DashLevels
import com.charlietaff.mytalkingtaff.device.Buzz
import com.charlietaff.mytalkingtaff.ui.fx.FxEvent
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.random.Random

enum class DashPhase { MENU, PLAYING, WON }

class DashParticle(var x: Float, var y: Float, var vx: Float, var vy: Float, var life: Float, val color: Long, val size: Float)

data class DashResult(val levelId: Int, val attempts: Int, val coinsPicked: Int, val totalCoinsInLevel: Int, val reward: Int, val firstClear: Boolean, val flawless: Boolean)

/**
 * "Taff Dash": wraps the pure [DashEngine] with the frame loop, one-touch input, sound, particles,
 * Charlie's attempt-count commentary, best percentages and Fox Coin payouts.
 */
class DashSession(private val vm: TaffViewModel) {
    var phase by mutableStateOf(DashPhase.MENU)
        private set
    var level by mutableStateOf<DashLevel?>(null)
        private set
    var engine by mutableStateOf<DashEngine?>(null)
        private set
    var version by mutableIntStateOf(0)
        private set
    var result by mutableStateOf<DashResult?>(null)
        private set
    var sessionBest by mutableIntStateOf(0)
        private set

    /** True while a finger is down. */
    @Volatile var held = false

    // Juice read by the canvas every frame (plain fields on purpose).
    val particles = ArrayList<DashParticle>()
    val squash = Spring(1f, stiffness = 380f, damping = 15f)
    var zoomPulse = 0f
    var flashT = 0f
    var shakeT = 0f
    var deathFlash = 0f
    private var wasGrounded = true

    private var loop: Job? = null
    private var screenVisible = false
    private var appForeground = true
    private var lastTalk = 0L
    private var unsaved = false
    private val running: Boolean get() = screenVisible && appForeground
    private val rnd = Random(7)

    fun setScreenVisible(v: Boolean) {
        screenVisible = v
        if (!v) { held = false; flushBest() }
    }

    fun onAppForeground(fg: Boolean) {
        appForeground = fg
        if (!fg) { held = false; flushBest() }
    }

    fun cancel() { loop?.cancel() }

    fun best(id: Int) = vm.player.value.stat(bestKey(id))
    fun attemptsBest(id: Int) = vm.player.value.stat(attKey(id))
    fun cleared(id: Int) = best(id) >= 100
    fun clearedCount() = DashLevels.all.count { cleared(it.id) }

    fun start(id: Int) {
        cancel()
        val lv = DashLevels.byId(id)
        level = lv
        val e = DashEngine(lv)
        engine = e
        result = null
        sessionBest = best(id)
        particles.clear()
        phase = DashPhase.PLAYING
        wasGrounded = true
        version++
        talk(TaffLines.pick(DashLines.start), CharacterState.HYPED, force = true)
        loop = vm.viewModelScope.launch {
            var last = System.nanoTime()
            while (isActive && phase == DashPhase.PLAYING) {
                delay(8)
                val now = System.nanoTime()
                val dt = ((now - last) / 1e9f).coerceAtMost(0.05f)
                last = now
                if (!running) continue
                val px = e.x; val py = e.y
                val events = e.advance(dt, held)
                events.forEach { handle(it, e, px, py) }
                tickFx(e, dt)
                version++
                if (e.won) { win(e); break }
            }
        }
    }

    fun backToMenu() {
        cancel()
        held = false
        flushBest()
        phase = DashPhase.MENU
        engine = null
        result = null
        version++
    }

    private fun handle(ev: DashEvent, e: DashEngine, px: Float, py: Float) {
        when (ev) {
            DashEvent.Jump -> { vm.sfx.play(Sfx.DASH_JUMP, 0.35f); squash.kick(5f) }
            DashEvent.Orb -> { vm.sfx.play(Sfx.DASH_ORB, 0.6f); squash.kick(6f); burst(e.x, e.y + 0.4f, 0xFFFFEB3B, 10) }
            DashEvent.Coin -> vm.sfx.play(Sfx.COIN, 0.6f)
            is DashEvent.Portal -> { vm.sfx.play(Sfx.DASH_PORTAL, 0.6f); zoomPulse = 0.12f; flashT = 0.25f; vm.haptics.buzz(Buzz.TAP) }
            is DashEvent.Death -> {
                vm.sfx.play(Sfx.DASH_DEATH, 0.8f)
                vm.haptics.buzz(Buzz.THUD)
                vm.fx(FxEvent.Shake(7f, 220))
                burst(px, py + 0.4f, 0xFFFFFFFF, 26)
                burst(px, py + 0.4f, level?.theme?.accent ?: 0xFFFF1744, 16)
                deathFlash = 0.35f; shakeT = 0.25f
                if (ev.percent > sessionBest) { sessionBest = ev.percent; unsaved = true }
                if (ev.attempt % 5 == 0) flushBest()
                vm.mutate { it.inc(DASH_ATTEMPTS) }
                commentary(ev)
            }
            DashEvent.Win -> {}
        }
    }

    private fun commentary(d: DashEvent.Death) {
        val n = d.attempt
        val line = when {
            d.percent >= 92 -> TaffLines.pick(DashLines.soClose)
            n == 5 || n == 10 -> TaffLines.pick(DashLines.early)
            n % 15 == 0 -> TaffLines.pick(DashLines.roast)
            else -> return
        }
        talk(line, if (d.percent >= 92) CharacterState.HYPED else CharacterState.ANNOYED)
    }

    private fun burst(x: Float, y: Float, color: Long, n: Int) {
        repeat(n) {
            val a = rnd.nextFloat() * 6.283f
            val s = 2f + rnd.nextFloat() * 7f
            particles.add(DashParticle(x + 0.4f, y, kotlin.math.cos(a) * s, kotlin.math.sin(a) * s + 2f, 0.5f + rnd.nextFloat() * 0.5f, color, 0.08f + rnd.nextFloat() * 0.12f))
        }
    }

    private fun tickFx(e: DashEngine, dt: Float) {
        squash.step(dt)
        // Squash on landing, trail while moving.
        if (e.grounded && !wasGrounded) { squash.kick(-7f); burst(e.x - 0.2f, 0.05f, 0x88FFFFFF, 4) }
        wasGrounded = e.grounded
        if (rnd.nextFloat() < 0.5f) particles.add(DashParticle(e.x, e.y + 0.1f + rnd.nextFloat() * 0.5f, -2f, 0.3f, 0.35f, level?.theme?.accent ?: 0xFFFFFFFF, 0.07f))
        val it = particles.iterator()
        while (it.hasNext()) {
            val p = it.next()
            p.x += p.vx * dt; p.y += p.vy * dt; p.vy -= 14f * dt; p.life -= dt
            if (p.life <= 0f) it.remove()
        }
        if (particles.size > 400) repeat(particles.size - 400) { particles.removeAt(0) }
        zoomPulse = (zoomPulse - dt * 0.4f).coerceAtLeast(0f)
        flashT = (flashT - dt).coerceAtLeast(0f)
        shakeT = (shakeT - dt).coerceAtLeast(0f)
        deathFlash = (deathFlash - dt).coerceAtLeast(0f)
    }

    private fun win(e: DashEngine) {
        val lv = level ?: return
        val prevBest = best(lv.id)
        val first = prevBest < 100
        val flawless = e.attempt == 1
        val picked = e.takeCoinsOnWin()
        val reward = 30 + lv.id * 10 + picked * 5 + (if (first) 40 else 0) + (if (flawless) 50 else 0)
        sessionBest = 100
        val prevAtt = vm.player.value.stat(attKey(lv.id))
        vm.mutate { s ->
            var n = s.copy(stats = s.stats + (bestKey(lv.id) to 100))
            n = n.inc(DASH_CLEARS)
            if (prevAtt == 0 || e.attempt < prevAtt) n = n.copy(stats = n.stats + (attKey(lv.id) to e.attempt))
            if (flawless) n = n.inc(DASH_FLAWLESS)
            n.inc(DASH_ATTEMPTS)
        }
        unsaved = false
        vm.addCoins(reward, "Taff Dash: ${lv.name}")
        result = DashResult(lv.id, e.attempt, picked, lv.coins.size, reward, first, flawless)
        phase = DashPhase.WON
        vm.sfx.play(Sfx.CHEER)
        vm.celebrate(Sfx.CHIME)
        talk(TaffLines.pick(DashLines.win), CharacterState.CELEBRATING, force = true)
        version++
    }

    private fun flushBest() {
        val lv = level ?: return
        if (!unsaved) return
        unsaved = false
        val pct = sessionBest
        vm.mutate { s -> if (s.stat(bestKey(lv.id)) < pct) s.copy(stats = s.stats + (bestKey(lv.id) to pct)) else s }
    }

    private fun talk(line: String, state: CharacterState, force: Boolean = false) {
        val now = System.currentTimeMillis()
        if (!force && now - lastTalk < 3500) return
        lastTalk = now
        vm.perform(state, line, null, null, 1800)
    }

    companion object {
        fun bestKey(id: Int) = "dash_best_$id"
        fun attKey(id: Int) = "dash_att_$id"
        const val DASH_ATTEMPTS = "dash_attempts"
        const val DASH_CLEARS = "dash_clears"
        const val DASH_FLAWLESS = "dash_flawless"
    }
}

object DashLines {
    val start = listOf("Taff Dash! Tap to jump. Hold to fly.", "Right, rhythm time. Feel the beat.", "Spikes are rude. Jump them.")
    val early = listOf("Attempt five already? Warm-up's over!", "Ten attempts. It's called practice, mate.")
    val roast = listOf(
        "That's a Sunday League run. Again!", "Did you blink? Because the spikes didn't.", "Segmentation fault! Try the other buttons. Oh wait, there's one.",
        "Even Ben cleared that one. In his sleep.",
    )
    val soClose = listOf("SO close! One more!", "Ninety-whatever percent! Go again!", "That was a post and out. Next time!")
    val win = listOf("LEVEL CLEAR! Chat shit, get dashed!", "Clean! Absolutely clean!", "Get in! Next level!")
}
