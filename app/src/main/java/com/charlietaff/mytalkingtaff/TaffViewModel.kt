package com.charlietaff.mytalkingtaff

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.charlietaff.mytalkingtaff.audio.Sfx
import com.charlietaff.mytalkingtaff.audio.SfxEngine
import com.charlietaff.mytalkingtaff.audio.TtsEngine
import com.charlietaff.mytalkingtaff.audio.VoiceEcho
import com.charlietaff.mytalkingtaff.character.CharacterController
import com.charlietaff.mytalkingtaff.character.CharacterState
import com.charlietaff.mytalkingtaff.character.TaffAssets
import com.charlietaff.mytalkingtaff.character.TouchZone
import com.charlietaff.mytalkingtaff.game.ChessSession
import com.charlietaff.mytalkingtaff.content.Oracle
import com.charlietaff.mytalkingtaff.content.Prophecy
import com.charlietaff.mytalkingtaff.content.SoundboardPad
import com.charlietaff.mytalkingtaff.content.TaffLines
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

class TaffViewModel(app: Application) : AndroidViewModel(app) {
    val store = GameStore(app)
    val tts = TtsEngine(app)
    val sfx = SfxEngine(app)
    val haptics = Haptics(app)
    val shake = ShakeDetector(app)
    val echo = VoiceEcho(app)
    val assets = TaffAssets(app)
    val character = CharacterController()
    val chess = ChessSession(this)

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
                    perform(CharacterState.TALKING, TaffLines.pick(TaffLines.greet))
                }
            }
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
                    perform(CharacterState.TALKING, TaffLines.pick(TaffLines.idle))
                }
            }
        }
    }

    private fun applySettings(s: PlayerState) {
        tts.muted = s.muted
        sfx.muted = s.muted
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
    ) {
        lastIdleChatter = System.currentTimeMillis()
        character.react(state, line, durationMs)
        sfxToPlay?.let { sfx.play(it) }
        buzz?.let { haptics.buzz(it) }
        // Talk-back mode owns the speaker; Charlie's own lines go to subtitles only meanwhile.
        if (line != null && !_player.value.voiceEcho) tts.speak(line)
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
                character.say(TaffLines.pick(TaffLines.achievement))
            }
        }
    }

    fun addCoins(amount: Int, reason: String) {
        if (amount <= 0) return
        mutate { it.copy(coins = it.coins + amount) }
        sfx.play(Sfx.COIN)
        _toasts.tryEmit(Toast("+$amount Fox Coins", reason, "🪙"))
    }

    // ------------------------------------------------------------------ Command Den

    fun onPoke(zone: TouchZone) {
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
        perform(CharacterState.HACKER_SMUG, TaffLines.pick(TaffLines.overclock), Sfx.GLITCH, Buzz.RUMBLE, 6000)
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
        perform(state, line, if (f == Feed.APT_UPDATE) Sfx.CLACK_BURST else Sfx.SLURP, Buzz.SUCCESS, 3000)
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
        if (!isForeground) {
            tts.stop()
            saveMeters()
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
        val coins = score * 4 + if (perfect) 20 else 0
        addCoins(coins, if (shooting) "Penalties: $score/$outOf scored" else "Penalties: $score/$outOf saved")
    }

    override fun onCleared() {
        chess.cancel()
        echo.stop()
        shake.stop()
        tts.shutdown()
        sfx.release()
        super.onCleared()
    }
}
