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
import com.charlietaff.mytalkingtaff.character.Prop
import com.charlietaff.mytalkingtaff.content.ShowLines
import com.charlietaff.mytalkingtaff.content.TaffLines
import com.charlietaff.mytalkingtaff.device.Buzz
import com.charlietaff.mytalkingtaff.film.Ben
import com.charlietaff.mytalkingtaff.film.Film
import com.charlietaff.mytalkingtaff.film.LetterboxdClient
import com.charlietaff.mytalkingtaff.film.LetterboxdResult
import com.charlietaff.mytalkingtaff.film.FilmTakes
import com.charlietaff.mytalkingtaff.film.Pitch
import com.charlietaff.mytalkingtaff.film.PitchGenerator
import com.charlietaff.mytalkingtaff.quiz.AskedQuestion
import com.charlietaff.mytalkingtaff.quiz.QuestionDeck
import com.charlietaff.mytalkingtaff.quiz.QuizCategory
import com.charlietaff.mytalkingtaff.ui.fx.FxEvent
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** "Cinema & Director's Cut": film hot-takes roulette, film trivia, and the pitch generator. */
class FilmSession(private val vm: TaffViewModel) {
    // ---- hot-takes roulette ----
    var rouletteTitle by mutableStateOf<String?>(null)
        private set
    var spinning by mutableStateOf(false)
        private set
    var film by mutableStateOf<Film?>(null)
        private set

    // ---- trivia ----
    var triviaQuestion by mutableStateOf<AskedQuestion?>(null)
        private set
    var triviaIndex by mutableIntStateOf(0)
        private set
    var triviaScore by mutableIntStateOf(0)
        private set
    var triviaPicked by mutableStateOf<Int?>(null)
        private set
    var triviaDone by mutableStateOf(false)
        private set

    // ---- pitches ----
    var pitch by mutableStateOf<Pitch?>(null)
        private set
    /** True while the trailer voiceover plays; the screen slides the letterbox in for it. */
    var trailerPlaying by mutableStateOf(false)
        private set

    // ---- Ben ----
    /** Ben's counter-rating to the last hot take. */
    var benTake by mutableStateOf<Ben.CounterTake?>(null)
        private set
    var diary by mutableStateOf<LetterboxdResult?>(null)
        private set
    var diaryLoading by mutableStateOf(false)
        private set
    private val letterboxd by lazy { LetterboxdClient(vm.getApplication()) }

    private var job: Job? = null
    private var deck = QuestionDeck(categories = setOf(QuizCategory.CINEMA))

    fun spinRoulette() {
        if (spinning) return
        job?.cancel()
        job = vm.viewModelScope.launch {
            spinning = true
            film = null
            benTake = null
            vm.character.showProp(Prop.FILM_STRIP, 2600)
            vm.perform(CharacterState.THINKING, TaffLines.pick(ShowLines.filmRouletteSpin), Sfx.PROJECTOR, Buzz.TAP, 2200, VoicePreset.FILM_CRITIC)
            // Decelerating reel: fast flicks that slow to a stop.
            repeat(18) { i ->
                rouletteTitle = FilmTakes.random().title
                vm.sfx.play(Sfx.TICK, 0.6f)
                delay(45L + i * i * 2L)
            }
            val pick = FilmTakes.random()
            rouletteTitle = pick.title
            film = pick
            spinning = false
            vm.sfx.play(Sfx.CLAPPER)
            vm.character.showProp(Prop.CLAPPERBOARD, 3200)
            val state = when {
                pick.rating >= 10 -> CharacterState.CELEBRATING
                pick.rating >= 9 -> CharacterState.HYPED
                pick.rating >= 8 -> CharacterState.TALKING
                else -> CharacterState.HACKER_SMUG
            }
            if (pick.rating >= 10) {
                vm.fx(FxEvent.Sparks(0.5f, 0.3f))
                vm.character.punchIn(1.25f, 1500)
            }
            vm.perform(state, FilmTakes.monologue(pick), null, Buzz.THUD, 7000, VoicePreset.FILM_CRITIC)
            vm.mutate { it.inc(Stat.FILM_TAKES) }
            // Ben answers once Charlie has finished his monologue.
            delay(800)
            while (vm.tts.speaking.value) delay(150)
            delay(400)
            val counter = Ben.counterTake(pick)
            benTake = counter
            vm.sfx.play(Sfx.POP)
            val benState = if (counter.halfStars == pick.rating) CharacterState.TALKING else CharacterState.ANNOYED
            vm.perform(benState, counter.line, null, Buzz.TAP, 4000, VoicePreset.BEN)
        }
    }

    fun startTrivia() {
        job?.cancel()
        deck = QuestionDeck(categories = setOf(QuizCategory.CINEMA))
        triviaIndex = 0
        triviaScore = 0
        triviaDone = false
        triviaPicked = null
        triviaQuestion = deck.next(3)
        vm.character.showProp(Prop.POPCORN, 3000)
        vm.perform(CharacterState.TALKING, TaffLines.pick(ShowLines.filmTriviaIntro), Sfx.CLAPPER, Buzz.TAP, 3000, VoicePreset.FILM_CRITIC)
    }

    fun answerTrivia(index: Int) {
        val q = triviaQuestion ?: return
        if (triviaPicked != null || triviaDone) return
        triviaPicked = index
        val right = q.isCorrect(index)
        if (right) {
            triviaScore++
            vm.fx(FxEvent.Sparks(0.5f, 0.55f))
            vm.mutate { it.inc(Stat.FILM_TRIVIA_CORRECT).inc(Stat.QUIZ_CORRECT) }
            vm.perform(CharacterState.CELEBRATING, TaffLines.pick(ShowLines.filmTriviaRight), Sfx.CORRECT, Buzz.TAP, 1600, VoicePreset.FILM_CRITIC)
        } else {
            vm.slam(0.6f)
            vm.perform(CharacterState.ANNOYED, TaffLines.pick(ShowLines.filmTriviaWrong) + " It was " + q.question.correct + ".", null, null, 2200, VoicePreset.FILM_CRITIC)
        }
        job?.cancel()
        job = vm.viewModelScope.launch {
            delay(1700)
            if (triviaIndex >= TRIVIA_LENGTH - 1) {
                triviaDone = true
                val perfect = triviaScore == TRIVIA_LENGTH
                if (perfect) {
                    vm.mutate { it.inc(Stat.FILM_TRIVIA_PERFECT) }
                    vm.celebrate()
                    vm.character.showProp(Prop.CLAPPERBOARD, 3000)
                }
                vm.addCoins(triviaScore * 3 + if (perfect) 15 else 0, "Director's Cut: $triviaScore/$TRIVIA_LENGTH")
            } else {
                triviaIndex++
                triviaPicked = null
                triviaQuestion = deck.next(3)
                vm.sfx.play(Sfx.WHOOSH, 0.7f)
            }
        }
    }

    fun generatePitch() {
        job?.cancel()
        val p = PitchGenerator.generate()
        pitch = p
        vm.mutate { it.inc(Stat.PITCHES) }
        vm.sfx.play(Sfx.CLAPPER)
        vm.character.showProp(Prop.CLAPPERBOARD, 2200)
        job = vm.viewModelScope.launch {
            trailerPlaying = true
            delay(500) // let the clapper snap and the bars slide in before the voiceover
            vm.character.punchIn(1.2f, 2500)
            vm.perform(CharacterState.HYPED, p.voiceover, null, Buzz.THUD, 8000, VoicePreset.TRAILER)
            // Rough read time for the trailer voice; the TTS "speaking" flag also ends it.
            delay((p.voiceover.length * 85L).coerceIn(4000L, 14000L))
            trailerPlaying = false
        }
    }

    /** Load Charlie's recent Letterboxd diary (falls back to the offline cache). */
    fun loadDiary(force: Boolean = false) {
        if (diaryLoading || (diary != null && !force)) return
        diaryLoading = true
        vm.viewModelScope.launch {
            diary = letterboxd.load()
            diaryLoading = false
        }
    }

    /** Point the diary at a different Letterboxd handle (the account name isn't always the display name). */
    fun setLetterboxdUser(raw: String): Boolean {
        if (!letterboxd.setUser(raw)) return false
        diary = null
        loadDiary(force = true)
        return true
    }

    fun cancel() {
        job?.cancel()
        spinning = false
        trailerPlaying = false
    }

    companion object {
        const val TRIVIA_LENGTH = 5
    }
}
