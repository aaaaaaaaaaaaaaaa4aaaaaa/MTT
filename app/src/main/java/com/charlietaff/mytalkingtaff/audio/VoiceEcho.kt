package com.charlietaff.mytalkingtaff.audio

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.AudioTrack
import android.media.MediaRecorder
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlin.math.max
import kotlin.math.sqrt

/**
 * Talking-Tom style talk-back. Listens on the mic, captures a phrase once you start
 * speaking, waits for a pause, then plays it back faster and higher in "Charlie's voice".
 * Runs on its own thread; [start]/[stop] are safe to call repeatedly.
 */
class VoiceEcho(private val context: Context) {

    enum class Phase { OFF, LISTENING, HEARING, REPLAYING }

    private val _phase = MutableStateFlow(Phase.OFF)
    val phase: StateFlow<Phase> = _phase

    /** 0..1 loudness of whatever is being heard or replayed; drives the mouth animation. */
    private val _level = MutableStateFlow(0f)
    val level: StateFlow<Float> = _level

    @Volatile private var running = false
    private var worker: Thread? = null

    /** Playback speed multiplier. 1.5 = classic chipmunk-ish Talking Tom pitch. */
    @Volatile var pitchFactor = 1.45f

    fun hasPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED

    fun start() {
        if (running || !hasPermission()) return
        running = true
        worker = Thread({ loop() }, "taff-voice-echo").also { it.start() }
    }

    fun stop() {
        running = false
        worker?.interrupt()
        worker = null
        _phase.value = Phase.OFF
        _level.value = 0f
    }

    @SuppressLint("MissingPermission") // checked in start()
    private fun loop() {
        val minBuf = AudioRecord.getMinBufferSize(RATE, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT)
        if (minBuf <= 0) { running = false; _phase.value = Phase.OFF; return }
        val record = try {
            AudioRecord(MediaRecorder.AudioSource.MIC, RATE, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, max(minBuf, CHUNK * 4))
        } catch (_: Exception) {
            running = false; _phase.value = Phase.OFF; return
        }
        if (record.state != AudioRecord.STATE_INITIALIZED) {
            record.release(); running = false; _phase.value = Phase.OFF; return
        }
        val chunk = ShortArray(CHUNK)
        val phrase = ShortArray(RATE * MAX_SECONDS)
        try {
            while (running) {
                _phase.value = Phase.LISTENING
                record.startRecording()
                var len = 0
                var heard = false
                var silentChunks = 0
                // Keep a little pre-roll so the first syllable isn't clipped.
                val preRoll = ShortArray(CHUNK * 3)
                var preLen = 0
                while (running) {
                    val n = record.read(chunk, 0, CHUNK)
                    if (n <= 0) continue
                    val rms = rms(chunk, n)
                    _level.value = (rms / 6000f).coerceIn(0f, 1f)
                    if (!heard) {
                        // Slide the pre-roll window.
                        if (preLen + n > preRoll.size) {
                            val drop = preLen + n - preRoll.size
                            System.arraycopy(preRoll, drop, preRoll, 0, preLen - drop)
                            preLen -= drop
                        }
                        System.arraycopy(chunk, 0, preRoll, preLen, n); preLen += n
                        if (rms > START_RMS) {
                            heard = true
                            _phase.value = Phase.HEARING
                            System.arraycopy(preRoll, 0, phrase, 0, preLen); len = preLen
                        }
                    } else {
                        val room = phrase.size - len
                        val copy = minOf(room, n)
                        System.arraycopy(chunk, 0, phrase, len, copy); len += copy
                        silentChunks = if (rms < STOP_RMS) silentChunks + 1 else 0
                        if (silentChunks * CHUNK > RATE * 0.7 || len >= phrase.size) break
                    }
                }
                record.stop()
                if (!running || !heard || len < RATE / 4) continue
                replay(phrase, len)
            }
        } catch (_: InterruptedException) {
            // stop() interrupts us; fall through to release.
        } finally {
            try { record.stop() } catch (_: Exception) {}
            record.release()
            _phase.value = Phase.OFF
            _level.value = 0f
        }
    }

    private fun replay(pcm: ShortArray, len: Int) {
        _phase.value = Phase.REPLAYING
        val outRate = (RATE * pitchFactor).toInt()
        val track = AudioTrack.Builder()
            .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build())
            .setAudioFormat(AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT).setSampleRate(outRate).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
            .setBufferSizeInBytes(len * 2)
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build()
        try {
            track.write(pcm, 0, len)
            track.play()
            val durationMs = (len * 1000L) / outRate
            val start = System.currentTimeMillis()
            while (running && System.currentTimeMillis() - start < durationMs + 80) {
                val pos = ((System.currentTimeMillis() - start) * outRate / 1000L).toInt().coerceIn(0, len - 1)
                val from = (pos - 512).coerceAtLeast(0)
                _level.value = (rmsRange(pcm, from, pos + 1) / 6000f).coerceIn(0f, 1f)
                Thread.sleep(33)
            }
        } finally {
            try { track.stop() } catch (_: Exception) {}
            track.release()
            _level.value = 0f
        }
    }

    private fun rms(b: ShortArray, n: Int): Float = rmsRange(b, 0, n)

    private fun rmsRange(b: ShortArray, from: Int, to: Int): Float {
        if (to <= from) return 0f
        var sum = 0.0
        for (i in from until to) sum += b[i].toDouble() * b[i]
        return sqrt(sum / (to - from)).toFloat()
    }

    private companion object {
        const val RATE = 16000
        const val CHUNK = 1024
        const val MAX_SECONDS = 6
        const val START_RMS = 1400f
        const val STOP_RMS = 700f
    }
}
