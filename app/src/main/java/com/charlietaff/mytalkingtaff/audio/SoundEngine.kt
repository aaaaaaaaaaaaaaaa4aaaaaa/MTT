package com.charlietaff.mytalkingtaff.audio

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

/** Mixer state. The master mute silences every channel; each channel also has its own. */
data class MixerSettings(
    val masterMuted: Boolean = false,
    val sfxVolume: Float = 0.9f,
    val voiceVolume: Float = 1f,
    val ambienceVolume: Float = 0.45f,
    val sfxOn: Boolean = true,
    val voiceOn: Boolean = true,
    val ambienceOn: Boolean = true,
)

/**
 * Central sound engine with three channels:
 *  - SFX: [SfxEngine] (SoundPool, synthesised effects),
 *  - Voice: [TtsEngine] with [VoicePreset]s,
 *  - Ambience: [AmbienceEngine] looping beds with crossfades.
 *
 * Ambience ducks automatically while Charlie speaks, and harder while a quiz clock is
 * running ([setTension]). The talk-back mic echo lives in VoiceEcho and also ducks it.
 */
class SoundEngine(context: Context) {
    val sfx = SfxEngine(context)
    val voice = TtsEngine(context)
    val ambience = AmbienceEngine()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val _mixer = MutableStateFlow(MixerSettings())
    val mixer: StateFlow<MixerSettings> = _mixer

    private val tension = MutableStateFlow(false)
    private val echoActive = MutableStateFlow(false)
    private var requestedBed = AmbienceBed.NONE
    private var bedBeforeTension: AmbienceBed? = null

    init {
        voice.onPresetStart = { preset ->
            if (preset == VoicePreset.ROOT_GLITCH) sfx.play(Sfx.GLITCH, 0.6f)
            if (preset == VoicePreset.TRAILER) sfx.play(Sfx.STING, 0.7f)
        }
        scope.launch {
            combine(voice.speaking, tension, echoActive) { speaking, tense, echo ->
                when {
                    echo -> 0.15f
                    speaking && tense -> 0.45f
                    speaking -> 0.35f
                    else -> 1f
                }
            }.collect { ambience.setDuck(it) }
        }
    }

    fun apply(settings: MixerSettings) {
        _mixer.value = settings
        val m = settings.masterMuted
        sfx.muted = m || !settings.sfxOn
        sfx.volume = settings.sfxVolume
        voice.muted = m || !settings.voiceOn
        voice.volume = settings.voiceVolume
        ambience.masterVolume = if (m || !settings.ambienceOn) 0f else settings.ambienceVolume
        ambience.setDuck(if (voice.speaking.value) 0.35f else 1f)
    }

    fun play(s: Sfx, volume: Float = 1f, rate: Float = 1f) = sfx.play(s, volume, rate)

    fun speak(text: String, preset: VoicePreset = VoicePreset.STANDARD) = voice.speak(text, preset)

    /** Ask for a room bed. While tension is on the tension bed wins; the request is remembered. */
    fun setAmbience(bed: AmbienceBed) {
        requestedBed = bed
        if (!tension.value) ambience.setBed(bed)
    }

    /** Quiz clocks: swap to the heartbeat tension bed until switched off. */
    fun setTension(on: Boolean) {
        if (tension.value == on) return
        tension.value = on
        if (on) {
            bedBeforeTension = requestedBed
            ambience.setBed(AmbienceBed.TENSION)
        } else {
            ambience.setBed(bedBeforeTension ?: requestedBed)
            bedBeforeTension = null
        }
    }

    fun setEchoActive(active: Boolean) {
        echoActive.value = active
    }

    fun onForeground(fg: Boolean) {
        if (fg) ambience.resume() else {
            ambience.pause()
            voice.stop()
        }
    }

    fun release() {
        scope.cancel()
        voice.shutdown()
        sfx.release()
        ambience.release()
    }
}
