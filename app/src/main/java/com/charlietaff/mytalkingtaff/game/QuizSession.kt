package com.charlietaff.mytalkingtaff.game

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewModelScope
import com.charlietaff.mytalkingtaff.TaffViewModel
import com.charlietaff.mytalkingtaff.audio.Sfx
import com.charlietaff.mytalkingtaff.audio.VoicePreset
import com.charlietaff.mytalkingtaff.character.CharacterState
import com.charlietaff.mytalkingtaff.character.Emote
import com.charlietaff.mytalkingtaff.character.Prop
import com.charlietaff.mytalkingtaff.content.BenShowLines
import com.charlietaff.mytalkingtaff.content.QuizLines
import com.charlietaff.mytalkingtaff.content.ShowLines
import com.charlietaff.mytalkingtaff.content.TaffLines
import com.charlietaff.mytalkingtaff.device.Buzz
import com.charlietaff.mytalkingtaff.quiz.AskedQuestion
import com.charlietaff.mytalkingtaff.quiz.CashBuilder
import com.charlietaff.mytalkingtaff.quiz.ClockDuel
import com.charlietaff.mytalkingtaff.quiz.Duelist
import com.charlietaff.mytalkingtaff.quiz.Offer
import com.charlietaff.mytalkingtaff.quiz.OfferTier
import com.charlietaff.mytalkingtaff.quiz.Offers
import com.charlietaff.mytalkingtaff.Hero
import com.charlietaff.mytalkingtaff.quiz.QuestionDeck
import com.charlietaff.mytalkingtaff.quiz.QuizCategory
import com.charlietaff.mytalkingtaff.quiz.TaffBrain
import com.charlietaff.mytalkingtaff.ui.fx.FxEvent
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.random.Random

enum class QuizPhase { LOBBY, CASH_BUILDER, OFFERS, DUEL, RESULT }

/**
 * "Beat the Taff": Cash Builder → Offers → Clock Duel → Result. Wraps the pure rules in
 * quiz/BeatTheTaff.kt with timers, The Taff's AI, commentary, sound and juice.
 * Lives in the ViewModel so a match survives tab switches (clocks pause off-screen).
 */
class QuizSession(private val vm: TaffViewModel) {
    var phase by mutableStateOf(QuizPhase.LOBBY)
        private set
    var question by mutableStateOf<AskedQuestion?>(null)
        private set
    /** Index the player (or Taff) picked; shown highlighted. */
    var picked by mutableStateOf<Int?>(null)
        private set
    /** When non-null the correct answer is revealed. */
    var revealed by mutableStateOf(false)
        private set
    var pickedBy by mutableStateOf(Duelist.PLAYER)
        private set
    var pot by mutableIntStateOf(0)
        private set
    var cashMs by mutableLongStateOf(0L)
        private set
    var cashCorrect by mutableIntStateOf(0)
        private set
    var offers by mutableStateOf<List<Offer>>(emptyList())
        private set
    var chosen by mutableStateOf<Offer?>(null)
        private set
    var playerMs by mutableLongStateOf(0L)
        private set
    var taffMs by mutableLongStateOf(0L)
        private set
    var turn by mutableStateOf(Duelist.PLAYER)
        private set
    var taffThinking by mutableStateOf(false)
        private set
    var playerWon by mutableStateOf(false)
        private set
    var prize by mutableIntStateOf(0)
        private set

    private var deck = QuestionDeck()

    /** Who is hosting this run: Charlie ("The Taff") or Ben, with his own questions, lines and voice. */
    var host by mutableStateOf(Hero.CHARLIE)
        private set
    /** In the lobby, show whoever is hosting right now; during a run, whoever started it. */
    private val shown: Hero get() = if (phase == QuizPhase.LOBBY) vm.hero else host
    val hostName: String get() = if (shown == Hero.BEN) "Ben" else "The Taff"
    val showTitle: String get() = if (shown == Hero.BEN) "Beat Ben" else "Beat the Taff"
    private val L: QuizLines get() = if (host == Hero.BEN) BenShowLines else ShowLines
    private val voiceA: VoicePreset get() = if (host == Hero.BEN) VoicePreset.BEN else VoicePreset.HYPE_VARDY
    private val voiceB: VoicePreset get() = if (host == Hero.BEN) VoicePreset.BEN else VoicePreset.ROOT_GLITCH
    private var cash: CashBuilder? = null
    private var duel: ClockDuel? = null
    private var brain = TaffBrain.forOffer(OfferTier.FAIR)
    private var clockJob: Job? = null
    private var taffJob: Job? = null
    private var revealJob: Job? = null
    private var inputLocked = false
    private var screenVisible = false
    private var appForeground = true
    private var duelAnswers = 0
    private val random = Random(System.nanoTime())
    private var warnedPlayerLow = false
    private var warnedTaffLow = false

    private val running: Boolean get() = screenVisible && appForeground

    // ------------------------------------------------------------------ lifecycle

    fun setScreenVisible(visible: Boolean) {
        screenVisible = visible
        updateTension()
    }

    fun onAppForeground(fg: Boolean) {
        appForeground = fg
        updateTension()
    }

    private fun updateTension() {
        vm.audio.setTension(running && (phase == QuizPhase.CASH_BUILDER || phase == QuizPhase.DUEL))
    }

    fun cancel() {
        clockJob?.cancel()
        taffJob?.cancel()
        revealJob?.cancel()
        vm.audio.setTension(false)
    }

    // ------------------------------------------------------------------ flow

    fun start() {
        cancel()
        host = vm.hero
        deck = QuestionDeck(random, if (host == Hero.BEN) QuizCategory.BEN else QuizCategory.CHARLIE)
        cash = CashBuilder()
        duel = null
        chosen = null
        pot = 0
        cashCorrect = 0
        cashMs = cash!!.durationMs
        duelAnswers = 0
        warnedPlayerLow = false
        warnedTaffLow = false
        phase = QuizPhase.CASH_BUILDER
        vm.mutate { it.inc(Stat.QUIZ_PLAYED) }
        vm.character.showProp(Prop.VISOR, 1800)
        vm.perform(CharacterState.HACKER_SMUG, TaffLines.pick(L.cashBuilderStart), Sfx.STING, Buzz.THUD, 2600, voiceA)
        nextQuestion()
        startClock()
        updateTension()
    }

    fun intro() {
        vm.perform(CharacterState.HACKER_SMUG, TaffLines.pick(L.quizIntro), Sfx.STING, Buzz.TAP, 3500, voiceA)
    }

    private fun startClock() {
        clockJob?.cancel()
        clockJob = vm.viewModelScope.launch {
            var last = System.currentTimeMillis()
            var lastWholeSecond = Long.MAX_VALUE
            while (isActive) {
                delay(50)
                val now = System.currentTimeMillis()
                val dt = now - last
                last = now
                if (!running || inputLocked && phase == QuizPhase.CASH_BUILDER && revealed) continue
                when (phase) {
                    QuizPhase.CASH_BUILDER -> {
                        val c = cash ?: continue
                        c.tick(dt)
                        cashMs = c.remainingMs
                        lastWholeSecond = tickSound(c.remainingMs, lastWholeSecond)
                        if (c.finished) endCashBuilder()
                    }
                    QuizPhase.DUEL -> {
                        val d = duel ?: continue
                        // Hand-over moment after a correct answer: neither clock runs until the
                        // next question is on screen. (After a wrong answer the clock keeps going.)
                        if (revealed && turn != d.turn) continue
                        d.tick(dt)
                        playerMs = d.playerMs
                        taffMs = d.taffMs
                        lastWholeSecond = tickSound(d.remaining(d.turn), lastWholeSecond)
                        commentOnLowClock(d)
                        if (d.isOver) finishDuel(d.winner == Duelist.PLAYER)
                    }
                    else -> Unit
                }
            }
        }
    }

    /** Tick every second; urgent ticks in the last ten. Returns the new "last second". */
    private fun tickSound(remaining: Long, lastSecond: Long): Long {
        val sec = remaining / 1000
        if (sec != lastSecond && remaining > 0) {
            if (sec < 10) {
                vm.sfx.play(Sfx.TICK_URGENT, 0.8f)
                vm.haptics.buzz(Buzz.TAP)
            } else if (sec % 5 == 0L) {
                vm.sfx.play(Sfx.TICK, 0.5f)
            }
        }
        return sec
    }

    private fun commentOnLowClock(d: ClockDuel) {
        if (!warnedPlayerLow && d.turn == Duelist.PLAYER && d.playerMs in 1..9_999) {
            warnedPlayerLow = true
            vm.perform(CharacterState.HACKER_SMUG, TaffLines.pick(L.playerTimeLow), null, null, 1500)
        }
        if (!warnedTaffLow && d.turn == Duelist.TAFF && d.taffMs in 1..9_999) {
            warnedTaffLow = true
            vm.character.emote(Emote.SWEAT, 3000)
            vm.perform(CharacterState.ANNOYED, TaffLines.pick(L.taffTimeLow), null, Buzz.TAP, 1800)
        }
    }

    private fun maxDifficulty(): Int = when (phase) {
        QuizPhase.CASH_BUILDER -> 1 + (cashCorrect / 4).coerceAtMost(2)
        else -> if (duelAnswers < 6) 2 else 3
    }

    private fun nextQuestion() {
        question = deck.next(maxDifficulty())
        picked = null
        revealed = false
        inputLocked = false
        if (phase == QuizPhase.DUEL && duel?.turn == Duelist.TAFF) taffTakesTurn()
    }

    /** Player taps an answer. */
    fun answer(index: Int) {
        val q = question ?: return
        if (inputLocked) return
        when (phase) {
            QuizPhase.CASH_BUILDER -> {
                val c = cash ?: return
                inputLocked = true
                picked = index
                pickedBy = Duelist.PLAYER
                revealed = true
                val right = q.isCorrect(index)
                c.answer(right)
                pot = c.pot
                cashCorrect = c.correct
                if (right) {
                    vm.sfx.play(Sfx.CORRECT)
                    vm.haptics.buzz(Buzz.TAP)
                    vm.fx(FxEvent.Sparks(0.5f, 0.32f))
                    vm.character.stretch(0.5f)
                } else {
                    vm.sfx.play(Sfx.WRONG)
                    vm.haptics.buzz(Buzz.THUD)
                    vm.fx(FxEvent.Shake(5f, 200))
                    vm.character.emote(Emote.EXCLAIM, 700)
                }
                revealJob = vm.viewModelScope.launch {
                    delay(if (right) 350 else 750)
                    if (phase == QuizPhase.CASH_BUILDER) nextQuestion()
                }
            }
            QuizPhase.DUEL -> {
                val d = duel ?: return
                if (d.turn != Duelist.PLAYER || d.isOver) return
                inputLocked = true
                picked = index
                pickedBy = Duelist.PLAYER
                revealed = true
                val right = q.isCorrect(index)
                d.answer(right)
                duelAnswers++
                if (right) {
                    vm.mutate { it.inc(Stat.QUIZ_CORRECT) }
                    vm.sfx.play(Sfx.CORRECT)
                    vm.fx(FxEvent.Sparks(0.5f, 0.32f, androidx.compose.ui.graphics.Color(0xFF00FF88)))
                    vm.perform(CharacterState.THINKING, TaffLines.pick(L.playerCorrect), null, Buzz.TAP, 1500)
                } else {
                    vm.slam(0.8f)
                    if (random.nextBoolean()) vm.perform(CharacterState.HACKER_SMUG, TaffLines.pick(L.playerWrong), null, null, 1500)
                }
                revealJob = vm.viewModelScope.launch {
                    delay(if (right) 600 else 800)
                    if (phase == QuizPhase.DUEL && duel?.isOver == false) {
                        turn = d.turn
                        nextQuestion()
                    }
                }
            }
            else -> Unit
        }
    }

    private fun endCashBuilder() {
        val c = cash ?: return
        revealJob?.cancel()
        // Correct answers in the cash builder count toward the encyclopaedia achievement too.
        vm.mutate { it.inc(Stat.QUIZ_CORRECT, c.correct).max(Stat.QUIZ_BEST_POT, c.pot) }
        offers = Offers.forPot(c.pot)
        question = null
        phase = QuizPhase.OFFERS
        updateTension()
        vm.sfx.play(Sfx.WHISTLE)
        vm.character.punchIn(1.2f, 900)
        vm.perform(CharacterState.HACKER_SMUG, TaffLines.pick(L.cashBuilderEnd), Sfx.STING, Buzz.THUD, 3000, voiceA)
    }

    fun choose(offer: Offer) {
        if (phase != QuizPhase.OFFERS) return
        chosen = offer
        brain = TaffBrain.forOffer(offer.tier)
        val d = ClockDuel(offer.playerClockMs, offer.taffClockMs, Duelist.PLAYER)
        duel = d
        playerMs = d.playerMs
        taffMs = d.taffMs
        turn = d.turn
        duelAnswers = 0
        phase = QuizPhase.DUEL
        updateTension()
        val (line, state) = when (offer.tier) {
            OfferTier.SAFE -> L.offerSafe to CharacterState.HACKER_SMUG
            OfferTier.FAIR -> L.offerFair to CharacterState.TALKING
            OfferTier.VARDY_RUN -> L.offerVardy to CharacterState.HYPED
            OfferTier.ROOT -> L.offerRoot to CharacterState.ANNOYED
        }
        vm.sfx.play(Sfx.CLAPPER)
        if (offer.tier == OfferTier.ROOT) {
            vm.character.glitch(800)
            vm.fx(FxEvent.Flash(androidx.compose.ui.graphics.Color(0x5500FF88), 300))
        }
        vm.perform(state, TaffLines.pick(line), Sfx.WHOOSH, Buzz.THUD, 2400, if (offer.tier == OfferTier.ROOT) voiceB else voiceA)
        nextQuestion()
    }

    /** The Taff answers on his own clock: think, maybe fumble, then lock in. */
    private fun taffTakesTurn() {
        val q = question ?: return
        val d = duel ?: return
        inputLocked = true
        taffThinking = true
        val think = brain.thinkTime(q.question.difficulty, random)
        val right = brain.answersCorrectly(q.question.difficulty, random)
        taffJob?.cancel()
        taffJob = vm.viewModelScope.launch {
            // Wait on *his* clock, which only runs while the quiz screen is live.
            var waited = 0L
            var last = System.currentTimeMillis()
            while (waited < think) {
                delay(50)
                val now = System.currentTimeMillis()
                if (running) waited += now - last
                last = now
                if (d.isOver || phase != QuizPhase.DUEL) return@launch
            }
            taffThinking = false
            val choice = if (right) q.correctIndex else (q.options.indices - q.correctIndex).random(random)
            picked = choice
            pickedBy = Duelist.TAFF
            revealed = true
            d.answer(right)
            duelAnswers++
            if (right) {
                val fast = think < (brain.minThinkMs + brain.maxThinkMs) / 2
                vm.sfx.play(Sfx.CORRECT)
                vm.perform(
                    if (fast) CharacterState.HACKER_SMUG else CharacterState.TALKING,
                    TaffLines.pick(if (fast) L.taffFastCorrect else L.taffSlowCorrect),
                    null, Buzz.TAP, 1600, if (fast) voiceB else VoicePreset.STANDARD,
                )
            } else {
                vm.sfx.play(Sfx.WRONG)
                vm.character.emote(Emote.SWEAT, 1600)
                vm.character.impact(0.6f, -1f)
                vm.perform(CharacterState.ANNOYED, TaffLines.pick(L.taffWrong), Sfx.GLITCH, Buzz.TAP, 1800)
            }
            delay(900)
            if (phase == QuizPhase.DUEL && !d.isOver) {
                turn = d.turn
                nextQuestion()
            }
        }
    }

    private fun finishDuel(playerWins: Boolean) {
        if (phase != QuizPhase.DUEL) return
        taffJob?.cancel()
        revealJob?.cancel()
        val offer = chosen
        phase = QuizPhase.RESULT
        playerWon = playerWins
        taffThinking = false
        updateTension()
        if (playerWins && offer != null) {
            prize = offer.prize
            vm.mutate {
                var n = it.inc(Stat.QUIZ_WINS).max(Stat.QUIZ_BEST_PRIZE, offer.prize)
                if (offer.tier == OfferTier.ROOT) n = n.inc(Stat.QUIZ_ROOT_WINS)
                n
            }
            vm.addCoins(offer.prize, "$showTitle: ${offer.title}")
            vm.celebrate(Sfx.CHANT)
            vm.character.shake(900)
            vm.perform(CharacterState.ANNOYED, TaffLines.pick(L.playerWins), Sfx.HORN, Buzz.GOAL, 4500)
        } else {
            prize = 0
            vm.addCoins(5, "$showTitle: consolation pint")
            vm.character.showProp(Prop.FLARE, 4000)
            vm.character.punchIn(1.35f, 1500)
            vm.fx(FxEvent.Shake(8f, 300))
            vm.perform(CharacterState.CELEBRATING, TaffLines.pick(L.taffWins), Sfx.HORN, Buzz.GOAL, 4500, voiceA)
        }
    }

    fun backToLobby() {
        cancel()
        phase = QuizPhase.LOBBY
        question = null
        updateTension()
    }
}
