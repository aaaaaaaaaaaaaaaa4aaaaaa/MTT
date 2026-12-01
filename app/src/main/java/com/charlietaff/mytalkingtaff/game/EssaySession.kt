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
import com.charlietaff.mytalkingtaff.character.Emote
import com.charlietaff.mytalkingtaff.character.Prop
import com.charlietaff.mytalkingtaff.content.ShowLines
import com.charlietaff.mytalkingtaff.content.TaffLines
import com.charlietaff.mytalkingtaff.device.Buzz
import com.charlietaff.mytalkingtaff.essay.EssayContent
import com.charlietaff.mytalkingtaff.essay.EssayRun
import com.charlietaff.mytalkingtaff.essay.EssayTopic
import com.charlietaff.mytalkingtaff.essay.Grade
import com.charlietaff.mytalkingtaff.essay.TapResult
import com.charlietaff.mytalkingtaff.ui.fx.FxEvent
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.random.Random

enum class EssayPhase { SELECT, COUNTDOWN, RUNNING, FINISHED }

/** One split as shown in the splits panel. */
data class SplitRow(val name: String, val time: Long?, val delta: Long?, val gold: Boolean, val pbTime: Long?)

data class EssayResult(val grade: Grade, val timeMs: Long, val isPb: Boolean, val previousPb: Long?, val coins: Int)

/**
 * Essay Speedrun: mash the keyboard to type an essay against a speedrun timer, with
 * LiveSplit-style splits vs your personal best, distractions to dismiss and word choices.
 * Wraps the pure rules in essay/EssayRun.kt with the clock, sound, Charlie and saving.
 */
class EssaySession(private val vm: TaffViewModel) {
    var phase by mutableStateOf(EssayPhase.SELECT)
        private set
    var run by mutableStateOf<EssayRun?>(null)
        private set
    /** Bumped on every change to the (mutable) run so the UI re-reads it. */
    var version by mutableIntStateOf(0)
        private set
    var countdown by mutableIntStateOf(3)
        private set
    var lastSplit by mutableStateOf<SplitRow?>(null)
        private set
    var result by mutableStateOf<EssayResult?>(null)
        private set
    /** Key index to flash on the fake keyboard. */
    var flashKey by mutableIntStateOf(-1)
        private set

    private var loop: Job? = null
    private var screenVisible = false
    private var appForeground = true
    private val random = Random(System.nanoTime())
    private var lastDistractionId: String? = null
    private var tapCount = 0

    private val running: Boolean get() = screenVisible && appForeground

    fun setScreenVisible(v: Boolean) {
        screenVisible = v
        updateTension()
    }

    fun onAppForeground(fg: Boolean) {
        appForeground = fg
        updateTension()
    }

    private fun updateTension() {
        vm.audio.setTension(running && phase == EssayPhase.RUNNING)
    }

    fun cancel() {
        loop?.cancel()
        vm.audio.setTension(false)
    }

    // ------------------------------------------------------------------ flow

    fun start(topic: EssayTopic) {
        cancel()
        run = EssayRun(topic, random)
        result = null
        lastSplit = null
        lastDistractionId = null
        tapCount = 0
        phase = EssayPhase.COUNTDOWN
        version++
        vm.character.showProp(Prop.CLAPPERBOARD, 2500)
        loop = vm.viewModelScope.launch {
            for (n in 3 downTo 1) {
                countdown = n
                vm.sfx.play(Sfx.TICK_URGENT)
                vm.haptics.buzz(Buzz.TAP)
                delay(700)
            }
            countdown = 0
            vm.sfx.play(Sfx.WHISTLE)
            vm.fx(FxEvent.Flash(androidx.compose.ui.graphics.Color(0x33FFFFFF), 150))
            phase = EssayPhase.RUNNING
            updateTension()
            vm.perform(CharacterState.HYPED, TaffLines.pick(ShowLines.essayStart), null, Buzz.THUD, 2000, VoicePreset.HYPE_VARDY)
            var last = System.currentTimeMillis()
            while (isActive && phase == EssayPhase.RUNNING) {
                delay(33)
                val now = System.currentTimeMillis()
                val dt = now - last
                last = now
                val r = run ?: break
                if (!running) continue
                r.tick(dt)
                val d = r.distraction
                if (d != null && d.id != lastDistractionId) {
                    lastDistractionId = d.id
                    vm.sfx.play(Sfx.POP)
                    vm.haptics.buzz(Buzz.TAP)
                    vm.character.emote(Emote.EXCLAIM, 900)
                }
                if (d == null) lastDistractionId = null
                version++
            }
        }
    }

    /** One keyboard tap (each finger counts). */
    fun tap() {
        val r = run ?: return
        if (phase != EssayPhase.RUNNING) return
        when (r.tap()) {
            TapResult.TYPED -> {
                tapCount++
                flashKey = random.nextInt(30)
                vm.sfx.play(Sfx.CLACK, 0.35f, 0.85f + random.nextFloat() * 0.4f)
                if (tapCount % 6 == 0) vm.character.squash.kick(0.4f)
            }
            TapResult.BLOCKED -> {
                vm.haptics.buzz(Buzz.TAP)
                if (random.nextFloat() < 0.15f) vm.character.say(TaffLines.pick(ShowLines.essayBlocked))
            }
            TapResult.SECTION_DONE -> recordSplit(r, r.section - 1)
            TapResult.FINISHED -> {
                recordSplit(r, r.sectionEnds.lastIndex)
                finish(r)
            }
        }
        version++
    }

    fun dismiss(peek: Boolean) {
        val r = run ?: return
        val d = r.distraction ?: return
        r.dismiss(peek)
        if (peek) {
            vm.sfx.play(Sfx.WRONG, 0.6f)
            when (d.id) {
                "vardy" -> vm.character.showProp(Prop.FLARE, 2000)
                "trailer" -> vm.character.showProp(Prop.FILM_STRIP, 2000)
                "redbull" -> vm.character.showProp(Prop.ENERGY_CAN, 2000)
                "apt", "kali" -> vm.character.showProp(Prop.VISOR, 2000)
                "fridge" -> vm.character.showProp(Prop.POPCORN, 2000)
            }
            vm.perform(CharacterState.CELEBRATING, d.taffLine, null, Buzz.THUD, 1800)
        } else {
            vm.sfx.play(Sfx.WHOOSH, 0.6f)
            if (random.nextFloat() < 0.25f) vm.character.say(TaffLines.pick(ShowLines.essayIgnored))
        }
        version++
    }

    fun answer(option: String) {
        val r = run ?: return
        val right = r.answer(option)
        if (right) {
            vm.sfx.play(Sfx.CORRECT)
            vm.fx(FxEvent.Sparks(0.5f, 0.45f, androidx.compose.ui.graphics.Color(0xFF00FF88)))
            vm.character.stretch(0.5f)
        } else {
            vm.slam(0.6f)
        }
        version++
    }

    private fun recordSplit(r: EssayRun, i: Int) {
        val id = r.topic.id
        val p = vm.player.value
        val time = r.splits[i]
        val segment = time - (if (i > 0) r.splits[i - 1] else 0L)
        val pbSplit = p.stat(Stat.essaySplit(id, i)).toLong().takeIf { it > 0 }
        val gold = p.stat(Stat.essayGold(id, i)).toLong()
        val isGold = gold == 0L || segment < gold
        if (isGold) vm.mutate { it.copy(stats = it.stats + (Stat.essayGold(id, i) to segment.toInt())) }
        val delta = pbSplit?.let { time - it }
        lastSplit = SplitRow(EssayContent.sectionNames[i], time, delta, isGold && gold != 0L, pbSplit)
        if (i == r.sectionEnds.lastIndex) return // finish() does the big reaction
        when {
            isGold && gold != 0L -> {
                vm.sfx.play(Sfx.CHIME)
                vm.fx(FxEvent.Sparks(0.8f, 0.12f, androidx.compose.ui.graphics.Color(0xFFFFC72C)))
                vm.perform(CharacterState.CELEBRATING, TaffLines.pick(ShowLines.essayGold), null, Buzz.SUCCESS, 1600, VoicePreset.HYPE_VARDY)
            }
            delta != null && delta < 0 -> {
                vm.sfx.play(Sfx.CORRECT, 0.7f)
                vm.perform(CharacterState.HYPED, TaffLines.pick(ShowLines.essayAhead), null, Buzz.TAP, 1500, VoicePreset.HYPE_VARDY)
            }
            delta != null -> {
                vm.sfx.play(Sfx.BEEP, 0.7f)
                vm.character.emote(Emote.SWEAT, 1500)
                vm.perform(CharacterState.ANNOYED, TaffLines.pick(ShowLines.essayBehind), null, Buzz.TAP, 1500)
            }
            else -> vm.sfx.play(Sfx.CHIME, 0.6f)
        }
    }

    private fun finish(r: EssayRun) {
        phase = EssayPhase.FINISHED
        loop?.cancel()
        updateTension()
        val id = r.topic.id
        val p = vm.player.value
        val time = r.totalMs
        val prev = p.stat(Stat.essayPb(id)).toLong().takeIf { it > 0 }
        val isPb = prev == null || time < prev
        val grade = r.grade()
        val coins = grade.coins + if (isPb && prev != null) 15 else 0
        result = EssayResult(grade, time, isPb, prev, coins)
        vm.mutate { s ->
            var n = s.inc(Stat.ESSAYS_DONE).inc(Stat.ESSAY_IGNORED, r.distractionsIgnored).max(Stat.ESSAY_BEST_GRADE, grade.ordinal + 1)
            if (grade == Grade.A_STAR) n = n.inc(Stat.ESSAY_A_STARS)
            if (isPb) {
                n = n.copy(stats = n.stats + (Stat.essayPb(id) to time.toInt()))
                r.splits.forEachIndexed { i, t -> n = n.copy(stats = n.stats + (Stat.essaySplit(id, i) to t.toInt())) }
                if (prev != null) n = n.inc(Stat.ESSAY_PBS)
            }
            n
        }
        vm.addCoins(coins, "Essay speedrun: ${grade.label} in ${EssayRun.formatTime(time)}")
        val gradeLine = TaffLines.pick(ShowLines.essayGrade.getValue(grade.label))
        if (grade >= Grade.A || (isPb && prev != null)) {
            vm.celebrate(Sfx.CHEER)
            vm.character.showProp(Prop.CLAPPERBOARD, 3000)
        } else if (grade <= Grade.D) {
            vm.slam(0.5f)
        }
        val line = if (isPb && prev != null) TaffLines.pick(ShowLines.essayPb) + " " + gradeLine else gradeLine
        val state = when {
            grade >= Grade.A -> CharacterState.CELEBRATING
            grade >= Grade.C -> CharacterState.TALKING
            else -> CharacterState.ANNOYED
        }
        vm.perform(state, line, Sfx.CHIME, Buzz.GOAL, 4000, if (grade >= Grade.A) VoicePreset.HYPE_VARDY else VoicePreset.STANDARD)
        version++
    }

    fun backToSelect() {
        cancel()
        phase = EssayPhase.SELECT
        run = null
        result = null
        version++
    }

    /** Rows for the splits panel: this run's splits, or the PB splits before they happen. */
    fun splitRows(): List<SplitRow> {
        val r = run ?: return emptyList()
        val p = vm.player.value
        return EssayContent.sectionNames.mapIndexed { i, name ->
            val t = r.splits[i].takeIf { it >= 0 }
            val pb = p.stat(Stat.essaySplit(r.topic.id, i)).toLong().takeIf { it > 0 }
            val delta = if (t != null && pb != null) t - pb else null
            SplitRow(name, t, delta, false, pb)
        }
    }
}
