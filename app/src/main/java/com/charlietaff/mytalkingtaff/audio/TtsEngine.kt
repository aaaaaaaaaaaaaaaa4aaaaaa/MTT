package com.charlietaff.mytalkingtaff.audio

import android.content.Context
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.util.Locale
import java.util.concurrent.atomic.AtomicInteger

/**
 * Charlie's voice: Android TextToSpeech tuned to a British male-ish pitch and rate.
 * Exposes [speaking] and a [wordPulse] counter (bumped at each word boundary) so the
 * character renderer can bounce the mouth in time with the speech.
 */
class TtsEngine(context: Context) {
    private val _speaking = MutableStateFlow(false)
    val speaking: StateFlow<Boolean> = _speaking
    private val _wordPulse = MutableStateFlow(0)
    val wordPulse: StateFlow<Int> = _wordPulse

    private val ready = MutableStateFlow(false)
    private val counter = AtomicInteger()
    private var pending: String? = null

    @Volatile var muted = false
        set(value) {
            field = value
            if (value) stop()
        }
    var pitch = 0.88f
        set(value) { field = value; tts.setPitch(value) }
    var rate = 1.05f
        set(value) { field = value; tts.setSpeechRate(value) }

    private val tts: TextToSpeech = TextToSpeech(context.applicationContext) { status ->
        if (status == TextToSpeech.SUCCESS) configure()
    }

    private fun configure() {
        val uk = Locale.UK
        val res = tts.setLanguage(uk)
        if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) tts.setLanguage(Locale.ENGLISH)
        pickMaleBritishVoice()?.let { tts.voice = it }
        tts.setPitch(pitch)
        tts.setSpeechRate(rate)
        tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) { _speaking.value = true }
            override fun onDone(utteranceId: String?) { _speaking.value = false }
            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) { _speaking.value = false }
            override fun onError(utteranceId: String?, errorCode: Int) { _speaking.value = false }
            override fun onStop(utteranceId: String?, interrupted: Boolean) { _speaking.value = false }
            override fun onRangeStart(utteranceId: String?, start: Int, end: Int, frame: Int) {
                _wordPulse.value = _wordPulse.value + 1
            }
        })
        ready.value = true
        pending?.let { pending = null; speak(it) }
    }

    private fun pickMaleBritishVoice(): Voice? = try {
        val voices = tts.voices.orEmpty().filter {
            it.locale.language == "en" && it.locale.country.equals("GB", true) && !it.isNetworkConnectionRequired
        }
        // Google's en-GB male voices are rjs / gbd / gbb; engines that say "male" in the name win outright.
        voices.firstOrNull { it.name.contains("male", true) && !it.name.contains("female", true) }
            ?: voices.firstOrNull { v -> listOf("rjs", "gbd", "gbb").any { v.name.contains(it, true) } }
            ?: voices.firstOrNull()
    } catch (_: Exception) {
        null
    }

    /** Speak [text]. Returns false when muted (callers still show subtitles). */
    fun speak(text: String): Boolean {
        if (muted) return false
        if (!ready.value) { pending = text; return true }
        val id = "taff-${counter.incrementAndGet()}"
        tts.speak(text, TextToSpeech.QUEUE_FLUSH, Bundle(), id)
        return true
    }

    fun stop() {
        if (ready.value) tts.stop()
        _speaking.value = false
    }

    fun shutdown() {
        tts.stop()
        tts.shutdown()
    }
}
