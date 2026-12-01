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
import com.charlietaff.mytalkingtaff.rhythm.BeatHit
import com.charlietaff.mytalkingtaff.rhythm.Chart
import com.charlietaff.mytalkingtaff.rhythm.Charts
import com.charlietaff.mytalkingtaff.rhythm.Difficulty
import com.charlietaff.mytalkingtaff.rhythm.Judgement
import com.charlietaff.mytalkingtaff.rhythm.Rank
import com.charlietaff.mytalkingtaff.rhythm.RhythmEngine
import com.charlietaff.mytalkingtaff.rhythm.RhythmEvent
import com.charlietaff.mytalkingtaff.rhythm.Track
import com.charlietaff.mytalkingtaff.rhythm.Tracks
import com.charlietaff.mytalkingtaff.ui.fx.FxEvent
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

enum class RhythmPhase { MENU, PLAYING, DONE }

class RhythmPopup(val text: String, val color: Long, var age: Float, val lane: Int)

data class RhythmResult(
    val rank: Rank, val score: Int, val accuracy: Float, val maxCombo: Int, val counts: IntArray,
    val fullCombo: Boolean, val failed: Boolean, val coins: Int, val newBest: Boolean,
)

/**
 * "Friday Night Taffing": wraps the pure [RhythmEngine] with the song clock, touch input, the
 * Sound Engine backing beat, Charlie's on-beat animation, best scores and Fox Coin payouts.
 */
class RhythmSession(private val vm: TaffViewModel) {
    var phase by mutableStateOf(RhythmPhase.MENU)
        private set
    var chart by mutableStateOf<Chart?>(null)
        private set
    var engine by mutableStateOf<RhythmEngine?>(null)
        private set
    var version by mutableIntStateOf(0)
        private set
    var result by mutableStateOf<RhythmResult?>(null)
        private set
    var difficulty by mutableStateOf(Difficulty.NORMAL)
    var offsetMs by mutableIntStateOf(0)
        private set

    val popups = ArrayList<RhythmPopup>()
    val laneFlash = FloatArray(4)
    var beatPulse = 0f
    private var startNanos = 0L
    private var beatIdx = 0
    private var lastBeatIndex = -1
    private var loop: Job? = null
    private var screenVisible = false
    private var appForeground = true
    private var lastTalk = 0L
    private var lastPose = 0L

    private val running: Boolean get() = screenVisible && appForeground

    init {
        offsetMs = runCatching { vm.player.value.stat(OFFSET_KEY) - 1000 }.getOrDefault(0)
    }

    fun setScreenVisible(v: Boolean) {
        screenVisible = v
        if (!v && phase == RhythmPhase.PLAYING) backToMenu()
    }

    fun onAppForeground(fg: Boolean) {
        appForeground = fg
        if (!fg && phase == RhythmPhase.PLAYING) backToMenu()
    }

    fun cancel() { loop?.cancel() }

    fun adjustOffset(delta: Int) {
        offsetMs = (offsetMs + delta).coerceIn(-200, 200)
        vm.mutate { it.copy(stats = it.stats + (OFFSET_KEY to offsetMs + 1000)) }
    }

    fun best(track: Track, d: Difficulty) = vm.player.value.stat(bestKey(track.id, d))
    fun bestRank(track: Track, d: Difficulty): Rank? = vm.player.value.stat(rankKey(track.id, d)).takeIf { it > 0 }?.let { Rank.entries[(6 - it).coerceIn(0, 5)] }

    /** Elapsed song time in ms; negative during the count-in. */
    fun elapsedMs(): Int = ((System.nanoTime() - startNanos) / 1_000_000L).toInt()

    fun start(track: Track, d: Difficulty = difficulty) {
        cancel()
        difficulty = d
        val c = Charts.generate(track, d)
        val e = RhythmEngine(c)
        chart = c; engine = e; result = null
        popups.clear(); laneFlash.fill(0f)
        beatIdx = 0; lastBeatIndex = -1
        startNanos = System.nanoTime() + COUNT_IN_MS * 1_000_000L
        phase = RhythmPhase.PLAYING
        version++
        talk(TaffLines.pick(RhythmLines.start), CharacterState.HYPED, force = true)
        loop = vm.viewModelScope.launch {
            var lastNs = System.nanoTime()
            while (isActive && phase == RhythmPhase.PLAYING) {
                delay(6)
                val nowNs = System.nanoTime()
                val dt = ((nowNs - lastNs) / 1e9f).coerceAtMost(0.05f)
                lastNs = nowNs
                if (!running) continue
                val now = elapsedMs()
                scheduleBeats(c, now)
                e.update(now).forEach { handle(it, e) }
                decay(dt, c, now)
                version++
                if (e.finished || e.failed) { finish(e, c); break }
            }
        }
    }

    fun backToMenu() {
        cancel()
        phase = RhythmPhase.MENU
        engine = null
        result = null
        version++
    }

    fun tap(lane: Int) {
        val e = engine ?: return
        if (phase != RhythmPhase.PLAYING) return
        laneFlash[lane] = 1f
        val ev = e.tap(lane, elapsedMs() - offsetMs)
        vm.sfx.play(LANE_SFX[lane], if (ev != null) 0.8f else 0.25f)
        if (ev != null) onHit(ev, e)
    }

    private fun scheduleBeats(c: Chart, now: Int) {
        while (beatIdx < c.beats.size && c.beats[beatIdx].timeMs - AUDIO_LEAD_MS <= now) {
            val b = c.beats[beatIdx]
            if (b.timeMs >= now - 150) {
                when (b.kind) {
                    BeatHit.Kind.KICK -> vm.sfx.play(Sfx.DRUM_KICK, 0.8f)
                    BeatHit.Kind.SNARE -> vm.sfx.play(Sfx.DRUM_SNARE, 0.6f)
                    BeatHit.Kind.HAT -> vm.sfx.play(Sfx.DRUM_HAT, 0.22f)
                    BeatHit.Kind.BASS -> vm.sfx.play(Sfx.BASS, 0.6f)
                }
            }
            beatIdx++
        }
    }

    private fun onHit(ev: RhythmEvent.Hit, e: RhythmEngine) {
        val (txt, col) = when (ev.judgement) {
            Judgement.SICK -> "SICK!" to 0xFF00E5FF
            Judgement.GOOD -> "GOOD" to 0xFF69F0AE
            Judgement.OK -> "OK" to 0xFFFFD54F
            Judgement.MISS -> "MISS" to 0xFFFF5252
        }
        popups.add(RhythmPopup(txt, col, 0f, ev.lane))
        val c = vm.speaker
        if (ev.judgement == Judgement.SICK) { c.squash.kick(2.2f); c.lean.kick((ev.lane - 1.5f) * 22f) }
        if (e.combo == 10 || e.combo == 25 || e.combo == 50 || e.combo == 100) {
            vm.fx(FxEvent.Sparks(0.5f, 0.25f))
            talk("${e.combo} combo!", CharacterState.CELEBRATING)
            c.stretch(0.9f)
        }
    }

    private fun handle(ev: RhythmEvent, e: RhythmEngine) {
        when (ev) {
            is RhythmEvent.Hit -> onHit(ev, e)
            is RhythmEvent.Missed -> {
                popups.add(RhythmPopup("MISS", 0xFFFF5252, 0f, ev.lane))
                vm.sfx.play(Sfx.WRONG, 0.35f)
                vm.speaker.impact(0.6f, if (ev.lane < 2) -1f else 1f)
                vm.haptics.buzz(Buzz.TAP)
                if (e.combo == 0 && e.counts[Judgement.MISS.ordinal] % 5 == 0) talk(TaffLines.pick(RhythmLines.missing), CharacterState.HACKER_SMUG)
            }
            is RhythmEvent.OpponentSing -> {
                vm.sfx.play(LANE_SFX[ev.lane], 0.35f, rate = 0.75f)
                val c = vm.speaker
                c.squash.kick(3.2f)
                c.lean.kick((ev.lane - 1.5f) * 40f)
            }
            RhythmEvent.Finished, RhythmEvent.Failed -> {}
        }
    }

    private fun decay(dt: Float, c: Chart, now: Int) {
        for (i in laneFlash.indices) laneFlash[i] = (laneFlash[i] - dt * 6f).coerceAtLeast(0f)
        val it = popups.iterator()
        while (it.hasNext()) { val p = it.next(); p.age += dt; if (p.age > 0.7f) it.remove() }
        // On-beat bob and pulse.
        val beat = (now / c.track.beatMs).toInt()
        if (now > 0 && beat != lastBeatIndex) {
            lastBeatIndex = beat
            beatPulse = 1f
            vm.speaker.squash.kick(if (beat % 4 == 0) 1.6f else 0.8f)
        }
        beatPulse = (beatPulse - dt * 4f).coerceAtLeast(0f)
        // Pose follows who is winning.
        val e = engine ?: return
        val t = System.currentTimeMillis()
        if (t - lastPose > 1500) {
            lastPose = t
            when {
                e.hype > 0.7f -> vm.speaker.react(CharacterState.HACKER_SMUG, null, 1500)
                e.hype < 0.25f -> { vm.speaker.react(CharacterState.ANNOYED, null, 1500); vm.speaker.glitch(350) }
            }
        }
    }

    private fun finish(e: RhythmEngine, c: Chart) {
        val coins = e.coins()
        val prevBest = best(c.track, c.difficulty)
        val newBest = !e.failed && e.score > prevBest
        val rankKeyVal = 6 - e.rank().ordinal
        val prevRank = vm.player.value.stat(rankKey(c.track.id, c.difficulty))
        result = RhythmResult(e.rank(), e.score, e.accuracy, e.maxCombo, e.counts.copyOf(), e.fullCombo, e.failed, coins, newBest)
        vm.mutate { s ->
            var n = s.inc(SONGS_PLAYED)
            if (!e.failed) {
                n = n.inc(SONGS_CLEARED)
                if (newBest) n = n.copy(stats = n.stats + (bestKey(c.track.id, c.difficulty) to e.score))
                if (rankKeyVal > prevRank) n = n.copy(stats = n.stats + (rankKey(c.track.id, c.difficulty) to rankKeyVal))
                if (e.fullCombo) n = n.inc(FULL_COMBOS)
                if (e.maxCombo > n.stat(BEST_COMBO)) n = n.copy(stats = n.stats + (BEST_COMBO to e.maxCombo))
            }
            n
        }
        if (coins > 0) vm.addCoins(coins, "Friday Night Taffing: ${c.track.name}")
        phase = RhythmPhase.DONE
        if (e.failed) {
            vm.slam(0.6f)
            talk(TaffLines.pick(RhythmLines.fail), CharacterState.HACKER_SMUG, force = true)
        } else {
            vm.celebrate(Sfx.CHEER)
            talk(TaffLines.pick(if (e.rank() == Rank.S) RhythmLines.rankS else RhythmLines.pass), CharacterState.CELEBRATING, force = true)
        }
        version++
    }

    private fun talk(line: String, state: CharacterState, force: Boolean = false) {
        val now = System.currentTimeMillis()
        if (!force && now - lastTalk < 5000) return
        lastTalk = now
        vm.perform(state, line, null, null, 1800)
    }

    companion object {
        const val COUNT_IN_MS = 2000
        const val AUDIO_LEAD_MS = 45
        val LANE_SFX = arrayOf(Sfx.NOTE_L, Sfx.NOTE_D, Sfx.NOTE_U, Sfx.NOTE_R)
        fun bestKey(track: String, d: Difficulty) = "fnt_best_${track}_${d.name.lowercase()}"
        fun rankKey(track: String, d: Difficulty) = "fnt_rank_${track}_${d.name.lowercase()}"
        const val OFFSET_KEY = "fnt_offset"
        const val SONGS_PLAYED = "fnt_played"
        const val SONGS_CLEARED = "fnt_cleared"
        const val FULL_COMBOS = "fnt_fc"
        const val BEST_COMBO = "fnt_best_combo"
    }
}

object RhythmLines {
    val start = listOf("Friday Night Taffing! Hit the arrows on the beat.", "Step up to the mic. I'll go first.", "Rap battle! Chat shit, get rhythm!")
    val missing = listOf("You've got two left feet!", "Miss, miss, miss. Watch the arrows!", "Is your phone buffering?")
    val fail = listOf("Booed off stage! Again?", "Hype bar empty. Smug mode: on.", "Not a chance, mate. Go again.")
    val pass = listOf("Nice one! The crowd's loving it.", "Song cleared! You can dance.", "Respect. That was tight.")
    val rankS = listOf("S RANK! Absolute legend!", "Perfect! Frame that scorecard!", "Sick! Not a single miss. Unreal!")
}
