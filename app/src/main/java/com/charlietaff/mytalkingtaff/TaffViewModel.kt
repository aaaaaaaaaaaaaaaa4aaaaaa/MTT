package com.charlietaff.mytalkingtaff

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.charlietaff.mytalkingtaff.audio.AmbienceBed
import com.charlietaff.mytalkingtaff.audio.MixerSettings
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import com.charlietaff.mytalkingtaff.audio.Sfx
import com.charlietaff.mytalkingtaff.audio.SfxEngine
import com.charlietaff.mytalkingtaff.audio.SoundEngine
import com.charlietaff.mytalkingtaff.audio.TtsEngine
import com.charlietaff.mytalkingtaff.audio.VoiceEcho
import com.charlietaff.mytalkingtaff.audio.VoicePreset
import com.charlietaff.mytalkingtaff.character.Burst
import com.charlietaff.mytalkingtaff.character.Emote
import com.charlietaff.mytalkingtaff.character.Prop
import com.charlietaff.mytalkingtaff.device.TiltSensor
import com.charlietaff.mytalkingtaff.game.EssaySession
import com.charlietaff.mytalkingtaff.game.FilmSession
import com.charlietaff.mytalkingtaff.game.QuizSession
import com.charlietaff.mytalkingtaff.game.RaceSession
import com.charlietaff.mytalkingtaff.ui.fx.FxEvent
import com.charlietaff.mytalkingtaff.ui.fx.ScreenShake
import com.charlietaff.mytalkingtaff.character.CharacterController
import com.charlietaff.mytalkingtaff.character.CharacterState
import com.charlietaff.mytalkingtaff.character.TaffAssets
import com.charlietaff.mytalkingtaff.character.TouchZone
import com.charlietaff.mytalkingtaff.game.CardSession
import com.charlietaff.mytalkingtaff.game.ChessSession
import com.charlietaff.mytalkingtaff.content.Oracle
import com.charlietaff.mytalkingtaff.content.Prophecy
import com.charlietaff.mytalkingtaff.content.SoundboardPad
import com.charlietaff.mytalkingtaff.content.LineCategory
import com.charlietaff.mytalkingtaff.content.TaffLines
import com.charlietaff.mytalkingtaff.content.VoiceLine
import com.charlietaff.mytalkingtaff.content.VoiceLines
import com.charlietaff.mytalkingtaff.content.Terminal
import com.charlietaff.mytalkingtaff.content.TerminalOutput
import com.charlietaff.mytalkingtaff.content.Verdict
import com.charlietaff.mytalkingtaff.data.GameStore
import com.charlietaff.mytalkingtaff.device.Buzz
import com.charlietaff.mytalkingtaff.device.Haptics
import com.charlietaff.mytalkingtaff.device.ShakeDetector
import com.charlietaff.mytalkingtaff.game.Accessory
import com.charlietaff.mytalkingtaff.game.Achievements
import com.charlietaff.mytalkingtaff.game.Feed
import com.charlietaff.mytalkingtaff.game.ItemKind
import com.charlietaff.mytalkingtaff.game.PlayerState
import com.charlietaff.mytalkingtaff.game.ShopItem
import com.charlietaff.mytalkingtaff.game.Stat
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.time.LocalDate

data class Meters(val hype: Float, val uptime: Float, val banter: Float) {
    val allMaxed: Boolean get() = hype >= 0.99f && uptime >= 0.99f && banter >= 0.99f
}

/** One-off UI messages (achievement toasts, purchases, coin rewards). */
data class Toast(val title: String, val body: String, val emoji: String = "🦊")

enum class Hero { CHARLIE, BEN }

class TaffViewModel(app: Application) : AndroidViewModel(app) {
    val store = GameStore(app)
    /** Central sound engine: SFX, voice (TTS presets) and ambience channels + mixer. */
    val audio = SoundEngine(app)
    val tts: TtsEngine get() = audio.voice
    val sfx: SfxEngine get() = audio.sfx
    val haptics = Haptics(app)
    val tilt = TiltSensor(app)
    val shake = ShakeDetector(app)
    val echo = VoiceEcho(app)
    val assets = TaffAssets(app)
    val character = CharacterController()
    /** Ben: a second photo-based character on the same rig (assets/ben_renders.json, ben_* drawables). */
    val benAssets = TaffAssets(app, "ben_renders.json", "ben_", builtIns = false)
    val ben = CharacterController()
    /** Which of the two is on the main stage (Den, quiz, film...). Switch from the Den or the Garage. */
    var hero by androidx.compose.runtime.mutableStateOf(Hero.CHARLIE)
        private set
    val speaker: CharacterController get() = if (hero == Hero.BEN) ben else character

    fun switchHero(to: Hero = if (hero == Hero.CHARLIE) Hero.BEN else Hero.CHARLIE) {
        if (to == hero) return
        hero = to
        sfx.play(Sfx.WHOOSH, 0.5f)
        haptics.buzz(Buzz.TAP)
        if (to == Hero.BEN) performBen(CharacterState.HYPED, TaffLines.pick(com.charlietaff.mytalkingtaff.film.Ben.greet), 3200)
        else perform(CharacterState.CELEBRATING, "Ay up! Charlie's back on the mic.", Sfx.CHEER, null, 2600)
    }
    val chess = ChessSession(this)
    val quiz = QuizSession(this)
    val film = FilmSession(this)
    val essay = EssaySession(this)
    val race = RaceSession(this)
    val dash = com.charlietaff.mytalkingtaff.game.DashSession(this)
    val rhythm = com.charlietaff.mytalkingtaff.game.RhythmSession(this)
    val night = com.charlietaff.mytalkingtaff.game.NightSession(this)
    val phone = com.charlietaff.mytalkingtaff.game.PhoneSession(this)
    val chat = com.charlietaff.mytalkingtaff.game.ChatSession(this)
    val platformer = com.charlietaff.mytalkingtaff.game.PlatformerSession(this)
    val cards = CardSession(this)

    private val _fx = MutableSharedFlow<FxEvent>(extraBufferCapacity = 16)
    val fxEvents: SharedFlow<FxEvent> = _fx
    val screenShake = ScreenShake()

    private val _player = MutableStateFlow(PlayerState())
    val player: StateFlow<PlayerState> = _player

    private val _meters = MutableStateFlow(Meters(0.6f, 0.6f, 0.6f))
    val meters: StateFlow<Meters> = _meters

    private val _toasts = MutableSharedFlow<Toast>(extraBufferCapacity = 8)
    val toasts: SharedFlow<Toast> = _toasts

    private var greeted = false
    private var metersLoaded = false
    private val recentPokes = ArrayDeque<Long>()
    private var foreground = true
    private var lastIdleChatter = System.currentTimeMillis()

    init {
        viewModelScope.launch {
            store.state.collect { s ->
                _player.value = s
                applySettings(s)
                if (!metersLoaded && s.loaded) {
                    metersLoaded = true
                    // Meters drain slowly while the app is closed (about 10% an hour).
                    val hours = if (s.metersAt > 0) (System.currentTimeMillis() - s.metersAt) / 3_600_000f else 0f
                    val drain = (hours * 0.1f).coerceAtMost(0.5f)
                    _meters.value = Meters(
                        (s.hype - drain).coerceIn(0.05f, 1f),
                        (s.uptime - drain).coerceIn(0.05f, 1f),
                        (s.banter - drain).coerceIn(0.05f, 1f),
                    )
                }
                if (!greeted && s.loaded) {
                    greeted = true
                    delay(600)
                    // Half the time, greet for the time of day.
                    val greeting = if (kotlin.random.Random.nextBoolean()) {
                        VoiceLines.timeGreeting(java.time.LocalTime.now().hour)
                    } else {
                        TaffLines.pick(TaffLines.greet)
                    }
                    perform(CharacterState.TALKING, greeting)
                }
            }
        }
        // Talk-back ducks the ambience while the mic is live or replaying.
        viewModelScope.launch {
            echo.phase.collect { audio.setEchoActive(it != VoiceEcho.Phase.OFF) }
        }
        // Live meter decay + occasional idle chatter.
        viewModelScope.launch {
            var tick = 0
            while (true) {
                delay(1000)
                if (!foreground) continue
                val m = _meters.value
                _meters.value = Meters(
                    (m.hype - 0.0020f).coerceAtLeast(0f),
                    (m.uptime - 0.0008f).coerceAtLeast(0f),
                    (m.banter - 0.0012f).coerceAtLeast(0f),
                )
                if (++tick % 30 == 0) saveMeters()
                val now = System.currentTimeMillis()
                if (now - lastIdleChatter > 45_000 && !tts.speaking.value && character.state == CharacterState.IDLE) {
                    lastIdleChatter = now
                    // Lines the player has liked come back in idle chatter now and then.
                    val liked = _player.value.likedLines.mapNotNull { VoiceLines.byId(it) }
                    if (liked.isNotEmpty() && kotlin.random.Random.nextFloat() < 0.4f) {
                        val line = liked.random()
                        perform(line.category.state, line.text, null, null, 3000, line.category.preset)
                    } else {
                        perform(CharacterState.TALKING, TaffLines.pick(TaffLines.idle))
                    }
                }
            }
        }
    }

    private fun applySettings(s: PlayerState) {
        audio.apply(
            MixerSettings(
                masterMuted = s.muted,
                sfxVolume = s.sfxVolume,
                voiceVolume = s.voiceVolume,
                ambienceVolume = s.ambienceVolume,
                sfxOn = s.sfxOn,
                voiceOn = s.voiceOn,
                ambienceOn = s.ambienceOn,
            ),
        )
        haptics.enabled = s.haptics
        if (tts.pitch != s.ttsPitch) tts.pitch = s.ttsPitch
        if (tts.rate != s.ttsRate) tts.rate = s.ttsRate
        syncEcho()
    }

    // ------------------------------------------------------------------ core actions

    /** Make Charlie do something: pose, line (spoken + subtitled), optional sound and buzz. */
    fun perform(
        state: CharacterState,
        line: String?,
        sfxToPlay: Sfx? = null,
        buzz: Buzz? = null,
        durationMs: Long = 2800,
        voice: VoicePreset = VoicePreset.STANDARD,
    ) {
        lastIdleChatter = System.currentTimeMillis()
        speaker.react(state, line, durationMs)
        sfxToPlay?.let { sfx.play(it) }
        buzz?.let { haptics.buzz(it) }
        val voice = if (hero == Hero.BEN && voice == VoicePreset.STANDARD) VoicePreset.BEN else voice
        // Talk-back mode owns the speaker; Charlie's own lines go to subtitles only meanwhile.
        if (line != null && !_player.value.voiceEcho) audio.speak(line, voice)
    }

    /** Ben's version of [perform]: his own rig and voice preset, same speaker. */
    fun performBen(state: CharacterState, line: String?, durationMs: Long = 2800, sfxToPlay: Sfx? = null, buzz: Buzz? = null) {
        lastIdleChatter = System.currentTimeMillis()
        ben.react(state, line, durationMs)
        sfxToPlay?.let { sfx.play(it) }
        buzz?.let { haptics.buzz(it) }
        if (line != null) audio.speak(line, VoicePreset.BEN)
    }

    // ------------------------------------------------------------------ juice

    fun fx(event: FxEvent) {
        _fx.tryEmit(event)
    }

    /** Big win moment: confetti, flash, close-up on Charlie, stadium horn. */
    fun celebrate(sound: Sfx = Sfx.CHEER) {
        fx(FxEvent.Confetti)
        fx(FxEvent.Flash(androidx.compose.ui.graphics.Color(0x55FFFFFF), 220))
        speaker.punchIn(1.3f, 1200)
        speaker.burst(Burst.CONFETTI)
        sfx.play(sound)
        haptics.buzz(Buzz.GOAL)
    }

    /** Bad answer / buzzer moment: hit-stop, screen shake, red flash, Charlie recoils. */
    fun slam(strength: Float = 1f) {
        speaker.hitStop(120)
        speaker.impact(strength, if (System.nanoTime() % 2 == 0L) 1f else -1f)
        fx(FxEvent.Shake(12f * strength, 380))
        fx(FxEvent.Flash(androidx.compose.ui.graphics.Color(0x66FF1744), 200))
        sfx.play(Sfx.SLAM)
        haptics.buzz(Buzz.ERROR)
    }

    fun mutate(transform: (PlayerState) -> PlayerState) {
        viewModelScope.launch {
            val (before, after) = store.update { s -> Achievements.evaluate(transform(s)).first }
            val fresh = Achievements.all.filter { it.id in after.achievements && it.id !in before.achievements }
            fresh.forEach { a ->
                _toasts.tryEmit(Toast("Achievement: ${a.title}", "${a.description}  +${a.reward} Fox Coins", "🏆"))
            }
            if (fresh.isNotEmpty()) {
                sfx.play(Sfx.CHIME)
                haptics.buzz(Buzz.SUCCESS)
                fx(FxEvent.Confetti)
                character.say(TaffLines.pick(TaffLines.achievement))
            }
        }
    }

    /** Pop a toast card at the top of the screen. */
    fun toast(title: String, body: String, emoji: String = "\uD83E\uDD8A") {
        _toasts.tryEmit(Toast(title, body, emoji))
    }

    fun addCoins(amount: Int, reason: String) {
        if (amount <= 0) return
        mutate { it.copy(coins = it.coins + amount) }
        sfx.play(Sfx.COIN)
        _toasts.tryEmit(Toast("+$amount Fox Coins", reason, "🪙"))
    }

    // ------------------------------------------------------------------ Command Den

    fun onPoke(zone: TouchZone) {
        if (hero == Hero.BEN) {
            mutate { it.inc(Stat.POKES) }
            val b = com.charlietaff.mytalkingtaff.film.Ben
            when (zone) {
                TouchZone.HEAD -> performBen(CharacterState.ANNOYED, TaffLines.pick(b.tapHead), 2200, Sfx.POP, Buzz.TAP)
                TouchZone.TORSO -> performBen(CharacterState.THINKING, TaffLines.pick(b.tapTorso), 2200, Sfx.POP, Buzz.TAP)
                TouchZone.BOOTS -> performBen(CharacterState.HYPED, TaffLines.pick(b.tapBoots), 2200, Sfx.WHOOSH, Buzz.TAP)
            }
            return
        }
        val now = System.currentTimeMillis()
        recentPokes.addLast(now)
        while (recentPokes.isNotEmpty() && now - recentPokes.first() > 5000) recentPokes.removeFirst()
        mutate { it.inc(Stat.POKES) }
        bumpMeters(banter = 0.02f)
        if (recentPokes.size >= 6) {
            recentPokes.clear()
            character.shake()
            perform(CharacterState.ANNOYED, TaffLines.pick(TaffLines.pokedTooMuch), Sfx.BUZZER, Buzz.ERROR, 3200)
            return
        }
        when (zone) {
            TouchZone.HEAD -> perform(CharacterState.ANNOYED, TaffLines.pick(TaffLines.tapHead), Sfx.POP, Buzz.TAP, 1800)
            TouchZone.TORSO -> perform(CharacterState.TALKING, TaffLines.pick(TaffLines.tapTorso), Sfx.POP, Buzz.TAP, 1800)
            TouchZone.BOOTS -> perform(CharacterState.THINKING, TaffLines.pick(TaffLines.tapBoots), Sfx.KICK, Buzz.THUD, 2200)
        }
    }

    fun onSwipe(up: Boolean) {
        mutate { it.inc(Stat.SPINS) }
        if (up) {
            character.yeet()
            perform(CharacterState.CELEBRATING, TaffLines.pick(TaffLines.yeet), Sfx.BOOM, Buzz.THUD, 1600)
        } else {
            perform(CharacterState.HYPED, TaffLines.pick(TaffLines.spin), Sfx.WHISTLE, Buzz.TAP, 1500)
        }
        bumpMeters(hype = 0.03f)
    }

    fun onLongPress() {
        character.overclock()
        mutate { it.inc(Stat.OVERCLOCKS) }
        bumpMeters(uptime = 0.15f, hype = 0.05f)
        fx(FxEvent.Flash(androidx.compose.ui.graphics.Color(0x4400FF88), 260))
        perform(CharacterState.HACKER_SMUG, TaffLines.pick(TaffLines.overclock), Sfx.GLITCH, Buzz.RUMBLE, 6000, VoicePreset.ROOT_GLITCH)
    }

    fun feed(f: Feed) {
        val s = _player.value
        if (s.coins < f.price) {
            perform(CharacterState.ANNOYED, TaffLines.pick(TaffLines.notEnoughCoins), Sfx.BUZZER, Buzz.ERROR)
            return
        }
        bumpMeters(f.hype, f.uptime, f.banter)
        val maxed = _meters.value.allMaxed
        mutate {
            var n = it.copy(coins = it.coins - f.price).inc(Stat.FEEDS)
            if (maxed) n = n.inc(Stat.HYPE_MAXED)
            n
        }
        val line = when (f) {
            Feed.RED_BULL -> TaffLines.pick(TaffLines.redBull)
            Feed.ESPRESSO -> TaffLines.pick(TaffLines.espresso)
            Feed.APT_UPDATE -> TaffLines.pick(TaffLines.aptUpdate)
        }
        val state = if (f == Feed.APT_UPDATE) CharacterState.HACKER_SMUG else CharacterState.HYPED
        character.showProp(
            when (f) {
                Feed.RED_BULL -> Prop.ENERGY_CAN
                Feed.ESPRESSO -> Prop.ESPRESSO
                Feed.APT_UPDATE -> Prop.VISOR
            },
            2800,
        )
        if (f == Feed.RED_BULL) character.stretch(1.1f)
        val preset = when (f) {
            Feed.RED_BULL -> VoicePreset.HYPE_VARDY
            Feed.APT_UPDATE -> VoicePreset.ROOT_GLITCH
            Feed.ESPRESSO -> VoicePreset.STANDARD
        }
        perform(state, line, if (f == Feed.APT_UPDATE) Sfx.CLACK_BURST else Sfx.SLURP, Buzz.SUCCESS, 3000, preset)
        if (_meters.value.allMaxed) {
            character.showProp(Prop.FLARE, 3500)
            celebrate(Sfx.CHANT)
        }
        saveMeters()
    }

    private fun bumpMeters(hype: Float = 0f, uptime: Float = 0f, banter: Float = 0f) {
        val m = _meters.value
        _meters.value = Meters((m.hype + hype).coerceIn(0f, 1f), (m.uptime + uptime).coerceIn(0f, 1f), (m.banter + banter).coerceIn(0f, 1f))
    }

    private fun saveMeters() {
        val m = _meters.value
        mutate { it.copy(hype = m.hype, uptime = m.uptime, banter = m.banter, metersAt = System.currentTimeMillis()) }
    }

    fun canCheckIn(s: PlayerState = _player.value): Boolean = s.loaded && s.lastCheckInDay != LocalDate.now().toEpochDay()

    fun checkIn() {
        val s = _player.value
        if (!canCheckIn(s)) return
        val today = LocalDate.now().toEpochDay()
        val streak = if (s.lastCheckInDay == today - 1) s.checkInStreak + 1 else 1
        val reward = 20 + 5 * minOf(streak - 1, 6)
        mutate { it.copy(lastCheckInDay = today, checkInStreak = streak, coins = it.coins + reward) }
        sfx.play(Sfx.COIN)
        _toasts.tryEmit(Toast("Daily check-in: day $streak", "+$reward Fox Coins", "📅"))
        fx(FxEvent.Confetti)
        perform(CharacterState.CELEBRATING, TaffLines.pick(TaffLines.checkIn), null, Buzz.SUCCESS)
    }

    // ------------------------------------------------------------------ shop

    fun buyOrEquip(item: ShopItem) {
        val s = _player.value
        if (item.id !in s.owned) {
            if (s.coins < item.price) {
                perform(CharacterState.ANNOYED, TaffLines.pick(TaffLines.notEnoughCoins), Sfx.BUZZER, Buzz.ERROR)
                return
            }
            mutate { equip(it.copy(coins = it.coins - item.price, owned = it.owned + item.id), item) }
            perform(CharacterState.CELEBRATING, TaffLines.pick(TaffLines.purchase), Sfx.COIN, Buzz.SUCCESS)
            _toasts.tryEmit(Toast("Unlocked: ${item.title}", "-${item.price} Fox Coins", item.emoji))
        } else {
            mutate { equip(it, item) }
            sfx.play(Sfx.POP)
            haptics.buzz(Buzz.TAP)
            if (item.kind == ItemKind.FILTER || item.kind == ItemKind.ROOM) character.glitch(400)
        }
    }

    private fun equip(s: PlayerState, item: ShopItem): PlayerState = when (item.kind) {
        ItemKind.ROOM -> s.copy(room = item.id)
        ItemKind.FILTER -> s.copy(filter = item.id)
        ItemKind.ACCESSORY -> if (item.id in s.accessories) s.copy(accessories = s.accessories - item.id) else s.copy(accessories = s.accessories + item.id)
    }

    fun isEquipped(s: PlayerState, item: ShopItem): Boolean = when (item.kind) {
        ItemKind.ROOM -> s.room == item.id
        ItemKind.FILTER -> s.filter == item.id
        ItemKind.ACCESSORY -> item.id in s.accessories
    }

    fun wornAccessories(s: PlayerState): List<Accessory> = s.wornAccessories

    // ------------------------------------------------------------------ settings

    fun setMuted(muted: Boolean) {
        mutate { it.copy(muted = muted) }
        if (muted) character.say(TaffLines.muteHint)
    }

    fun setHaptics(on: Boolean) = mutate { it.copy(haptics = on) }
    fun setSubtitles(on: Boolean) = mutate { it.copy(subtitles = on) }
    fun setVoice(pitch: Float, rate: Float) = mutate { it.copy(ttsPitch = pitch, ttsRate = rate) }

    fun setMixer(transform: (PlayerState) -> PlayerState) = mutate(transform)
    fun setLetterbox(on: Boolean) = mutate { it.copy(letterbox = on) }
    fun setGrain(on: Boolean) = mutate { it.copy(filmGrain = on) }
    fun setParallax(on: Boolean) {
        mutate { it.copy(parallax = on) }
        if (on && foreground) tilt.start() else tilt.stop()
    }

    /** Called by the app shell when the visible screen changes. */
    fun setAmbience(bed: AmbienceBed) = audio.setAmbience(bed)

    /** Try a voice preset from Settings. */
    fun previewVoice(preset: VoicePreset) {
        val line = when (preset) {
            VoicePreset.STANDARD -> "Ay up! Standard Taff, reporting for duty."
            VoicePreset.HYPE_VARDY -> "Vardy's through on goal, he shoots, he scores! Get in!"
            VoicePreset.FILM_CRITIC -> "A bold, meditative piece. The cinematography? Sublime. Four stars."
            VoicePreset.ROOT_GLITCH -> "Access granted. Root shell open. All your base are belong to the Foxes."
            VoicePreset.TRAILER -> "In a world… where one fox… dared to dream."
            VoicePreset.BEN -> "Ben here. Go-karts, AI and the Albion. Ask me anything."
        }
        perform(if (preset == VoicePreset.ROOT_GLITCH) CharacterState.HACKER_SMUG else CharacterState.TALKING, line, null, Buzz.TAP, 2600, preset)
    }
    fun setVoiceEcho(on: Boolean) {
        mutate { it.copy(voiceEcho = on) }
        if (on) {
            tts.stop()
            character.say(TaffLines.voiceEchoOn[0])
        }
    }

    private fun syncEcho() {
        val s = _player.value
        if (s.voiceEcho && !s.muted && foreground && echo.hasPermission()) echo.start() else echo.stop()
    }

    fun onForeground(isForeground: Boolean) {
        foreground = isForeground
        audio.onForeground(isForeground)
        if (!isForeground) {
            quiz.onAppForeground(false)
            essay.onAppForeground(false)
            race.onAppForeground(false)
            platformer.onAppForeground(false)
            dash.onAppForeground(false)
            rhythm.onAppForeground(false)
            night.onAppForeground(false)
            saveMeters()
            tilt.stop()
        } else {
            quiz.onAppForeground(true)
            essay.onAppForeground(true)
            race.onAppForeground(true)
            platformer.onAppForeground(true)
            dash.onAppForeground(true)
            rhythm.onAppForeground(true)
            night.onAppForeground(true)
            if (_player.value.parallax) tilt.start()
        }
        syncEcho()
    }

    fun onMicPermissionResult(granted: Boolean) {
        if (!granted) mutate { it.copy(voiceEcho = false) }
        syncEcho()
    }

    // ------------------------------------------------------------------ oracle / terminal / soundboard

    fun startOracle() {
        character.shake(1300)
        character.glitch(1300)
        perform(CharacterState.THINKING, "Executing ./8ball.sh ...", Sfx.GLITCH, Buzz.RUMBLE, 1400)
    }

    fun revealOracle(question: String): Prophecy {
        val p = Oracle.reveal(question)
        mutate { it.inc(Stat.FORTUNES) }
        val (state, s) = when (p.verdict) {
            Verdict.YES -> CharacterState.CELEBRATING to Sfx.CHEER
            Verdict.MAYBE -> CharacterState.THINKING to Sfx.BEEP
            Verdict.NO -> CharacterState.HACKER_SMUG to Sfx.BUZZER
        }
        perform(state, p.text, s, Buzz.THUD, 4000)
        return p
    }

    fun runCommand(input: String): TerminalOutput {
        val out = Terminal.run(input)
        out.stat?.let { key ->
            mutate {
                var n = it.inc(Stat.TERMINAL)
                if (key == "vardy_party") n = n.inc(Stat.VARDY_PARTY)
                n
            }
        }
        if (out.stat == "apt") bumpMeters(banter = 0.1f)
        if (out.stat == "vardy_party") bumpMeters(hype = 0.2f)
        perform(out.state, out.speech, out.sfx, if (out.state == CharacterState.ANNOYED) Buzz.ERROR else Buzz.TAP, 2600)
        return out
    }

    fun playPad(pad: SoundboardPad) {
        mutate { it.inc(Stat.SOUNDBOARD) }
        perform(pad.state, pad.speech, pad.sfx, Buzz.TAP, 2200)
    }

    // ------------------------------------------------------------------ voice lab

    private var playlistJob: kotlinx.coroutines.Job? = null
    private val _playlistPlaying = MutableStateFlow(false)
    val playlistPlaying: StateFlow<Boolean> = _playlistPlaying

    /** Play one library line in its category's voice preset, with a matching pose and prop. */
    fun playLine(line: VoiceLine) {
        mutate { it.inc(Stat.LINES_PLAYED) }
        when (line.category) {
            LineCategory.FILM -> character.showProp(Prop.CLAPPERBOARD, 2600)
            LineCategory.KALI -> character.showProp(Prop.VISOR, 2600)
            LineCategory.VARDY, LineCategory.LEICESTER -> if (kotlin.random.Random.nextBoolean()) character.showProp(Prop.FLARE, 2600)
            LineCategory.HYPE -> character.stretch(1f)
            LineCategory.FACTS -> character.emote(Emote.EXCLAIM, 1400)
            LineCategory.BANTER -> Unit
        }
        val sound = when (line.category) {
            LineCategory.LEICESTER, LineCategory.VARDY -> Sfx.CHANT
            LineCategory.KALI -> Sfx.CLACK_BURST
            LineCategory.FILM -> Sfx.CLAPPER
            LineCategory.HYPE -> Sfx.HORN
            LineCategory.FACTS -> Sfx.CHIME
            LineCategory.BANTER -> Sfx.POP
        }
        perform(line.category.state, line.text, sound, Buzz.TAP, maxOf(2500L, line.text.length * 75L), line.category.preset)
    }

    fun toggleLike(line: VoiceLine) {
        val liked = line.id in _player.value.likedLines
        mutate { if (liked) it.copy(likedLines = it.likedLines - line.id) else it.copy(likedLines = it.likedLines + line.id) }
        sfx.play(if (liked) Sfx.CLICK else Sfx.POP)
        haptics.buzz(Buzz.TAP)
        if (!liked) {
            character.emote(Emote.SPARKLE, 1200)
            character.stretch(0.5f)
        }
    }

    /** "Make Taff say it": any text, in any preset. */
    fun saySomething(text: String, preset: VoicePreset) {
        val clean = text.trim().take(200)
        if (clean.isEmpty()) return
        mutate { it.inc(Stat.CUSTOM_SAYS) }
        val state = when (preset) {
            VoicePreset.HYPE_VARDY -> CharacterState.HYPED
            VoicePreset.ROOT_GLITCH -> CharacterState.HACKER_SMUG
            VoicePreset.FILM_CRITIC -> CharacterState.THINKING
            VoicePreset.TRAILER -> CharacterState.CELEBRATING
            VoicePreset.STANDARD -> CharacterState.TALKING
            VoicePreset.BEN -> CharacterState.HACKER_SMUG
        }
        if (preset == VoicePreset.TRAILER) character.punchIn(1.2f, 2000)
        perform(state, clean, null, Buzz.TAP, maxOf(2500L, clean.length * 80L), preset)
    }

    /** Shuffle-play the liked lines back to back, waiting for each to finish. */
    fun playLiked() {
        val lines = _player.value.likedLines.mapNotNull { VoiceLines.byId(it) }.shuffled()
        if (lines.isEmpty()) return
        playlistJob?.cancel()
        playlistJob = viewModelScope.launch {
            _playlistPlaying.value = true
            try {
                for (line in lines.take(12)) {
                    playLine(line)
                    // Give the speech a moment to start, then wait for it to finish.
                    // When the voice is off, wait a reading-speed amount of time instead.
                    delay(600)
                    val p = _player.value
                    if (p.muted || !p.voiceOn || p.voiceEcho) {
                        delay(maxOf(2000L, line.text.length * 60L))
                    } else {
                        val deadline = System.currentTimeMillis() + maxOf(3000L, line.text.length * 95L)
                        while (tts.speaking.value && System.currentTimeMillis() < deadline) delay(100)
                    }
                    delay(600)
                }
            } finally {
                _playlistPlaying.value = false
            }
        }
    }

    fun stopPlaylist() {
        playlistJob?.cancel()
        tts.stop()
    }

    // ------------------------------------------------------------------ penalties

    fun penaltyShot(success: Boolean) {
        mutate {
            val streak = if (success) it.stat(Stat.PEN_STREAK) + 1 else 0
            it.copy(stats = it.stats + (Stat.PEN_STREAK to streak)).max(Stat.PEN_BEST_STREAK, streak)
        }
    }

    fun penaltyRoundFinished(shooting: Boolean, score: Int, outOf: Int) {
        val perfect = score == outOf
        mutate {
            var n = if (shooting) it.inc(Stat.PEN_GOALS, score).max(Stat.PEN_HIGH_SHOOT, score) else it.inc(Stat.PEN_SAVES, score).max(Stat.PEN_HIGH_SAVE, score)
            if (perfect) n = n.inc(if (shooting) Stat.PEN_PERFECT_SHOOT else Stat.PEN_PERFECT_SAVE)
            n
        }
        if (perfect) celebrate(Sfx.CHANT)
        val coins = score * 4 + if (perfect) 20 else 0
        addCoins(coins, if (shooting) "Penalties: $score/$outOf scored" else "Penalties: $score/$outOf saved")
    }

    override fun onCleared() {
        chess.cancel()
        quiz.cancel()
        essay.cancel()
        race.cancel()
        platformer.cancel()
        dash.cancel()
        rhythm.cancel()
        night.cancel()
        echo.stop()
        shake.stop()
        tilt.stop()
        audio.release()
        super.onCleared()
    }
}
