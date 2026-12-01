package com.charlietaff.mytalkingtaff.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/** Looping background beds. All synthesised on device: no audio files ship with the app. */
enum class AmbienceBed(val gain: Float) {
    NONE(0f),
    STADIUM(0.8f),
    SERVER_ROOM(0.7f),
    STUDIO(0.6f),
    PUB(0.75f),
    PROJECTOR(0.7f),
    TENSION(0.9f),
}

/**
 * The ambience channel: two AudioTrack slots so beds crossfade, plus ducking.
 * Final gain = master volume × bed gain × duck factor, ramped smoothly every 30 ms.
 */
class AmbienceEngine {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val cache = HashMap<AmbienceBed, ShortArray>()

    private class Slot(val bed: AmbienceBed, val track: AudioTrack) {
        var gain = 0f
        var target = 0f
    }

    private val slots = ArrayList<Slot>()
    private var current: AmbienceBed = AmbienceBed.NONE
    private var rampJob: Job? = null

    @Volatile var masterVolume = 0.45f
    @Volatile private var duck = 1f
    @Volatile private var paused = false

    fun setBed(bed: AmbienceBed) {
        if (bed == current) return
        current = bed
        scope.launch {
            synchronized(slots) { slots.forEach { it.target = 0f } }
            if (bed != AmbienceBed.NONE) {
                val pcm = synchronized(cache) { cache.getOrPut(bed) { AmbienceSynth.render(bed) } }
                if (current != bed) return@launch // changed again while rendering
                val track = buildTrack(pcm) ?: return@launch
                synchronized(slots) { slots.add(Slot(bed, track).apply { target = 1f }) }
                if (!paused) track.play()
            }
            ensureRamp()
        }
    }

    /** 0..1: how loud the beds should be relative to normal (1 = no ducking). */
    fun setDuck(factor: Float) {
        duck = factor.coerceIn(0f, 1f)
        ensureRamp()
    }

    fun pause() {
        paused = true
        synchronized(slots) { slots.forEach { runCatching { it.track.pause() } } }
    }

    fun resume() {
        paused = false
        synchronized(slots) { slots.forEach { runCatching { it.track.play() } } }
        ensureRamp()
    }

    fun release() {
        scope.cancel()
        synchronized(slots) {
            slots.forEach { runCatching { it.track.stop(); it.track.release() } }
            slots.clear()
        }
    }

    private fun ensureRamp() {
        if (rampJob?.isActive == true) return
        rampJob = scope.launch {
            while (isActive) {
                var settled = true
                synchronized(slots) {
                    val dead = ArrayList<Slot>()
                    for (s in slots) {
                        val goal = s.target
                        s.gain += (goal - s.gain) * 0.12f
                        if (abs(goal - s.gain) < 0.004f) s.gain = goal else settled = false
                        val v = (s.gain * masterVolume * s.bed.gain * duck).coerceIn(0f, 1f)
                        runCatching { s.track.setVolume(v) }
                        if (s.target == 0f && s.gain == 0f) dead.add(s)
                    }
                    dead.forEach { runCatching { it.track.stop(); it.track.release() } }
                    slots.removeAll(dead.toSet())
                }
                if (settled) break
                delay(30)
            }
        }
    }

    private fun buildTrack(pcm: ShortArray): AudioTrack? = try {
        val track = AudioTrack.Builder()
            .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
            .setAudioFormat(AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT).setSampleRate(AmbienceSynth.RATE).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
            .setBufferSizeInBytes(pcm.size * 2)
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build()
        track.write(pcm, 0, pcm.size)
        track.setLoopPoints(0, pcm.size, -1)
        track.setVolume(0f)
        track
    } catch (_: Exception) {
        null
    }
}

/**
 * Loopable 4-second beds. Every periodic component uses a frequency that completes a whole
 * number of cycles in the loop, and noise tails are crossfaded into the head, so the seam
 * is inaudible.
 */
object AmbienceSynth {
    const val RATE = 22050
    private const val SECONDS = 4.0
    private val N = (RATE * SECONDS).toInt()

    fun render(bed: AmbienceBed): ShortArray {
        val d = when (bed) {
            AmbienceBed.NONE -> DoubleArray(N)
            AmbienceBed.STADIUM -> stadium()
            AmbienceBed.SERVER_ROOM -> serverRoom()
            AmbienceBed.STUDIO -> studio()
            AmbienceBed.PUB -> pub()
            AmbienceBed.PROJECTOR -> projector()
            AmbienceBed.TENSION -> tension()
        }
        return toPcm(seamless(d))
    }

    /** Snap a frequency so it loops cleanly. */
    private fun f(hz: Double) = Math.round(hz * SECONDS) / SECONDS

    private fun stadium(): DoubleArray {
        val rnd = Random(101)
        val d = DoubleArray(N)
        var brown = 0.0
        var lp = 0.0
        for (i in d.indices) {
            val t = i.toDouble() / RATE
            brown = (brown + (rnd.nextDouble() * 2 - 1) * 0.02) * 0.998
            lp += 0.08 * ((rnd.nextDouble() * 2 - 1) - lp)
            val swell = 0.7 + 0.3 * sin(2 * PI * f(0.25) * t)
            val chant = 0.25 * (sin(2 * PI * f(220.0) * t) + 0.6 * sin(2 * PI * f(277.0) * t)) * (0.5 + 0.5 * sin(2 * PI * f(1.5) * t)).coerceAtLeast(0.0)
            val drum = if ((t * 2.0) % 1.0 < 0.04) sin(2 * PI * 80 * ((t * 2.0) % 1.0)) * 0.6 else 0.0
            d[i] = (brown * 6 + lp * 1.4) * swell + chant * 0.35 + drum * 0.5
        }
        return d
    }

    private fun serverRoom(): DoubleArray {
        val rnd = Random(202)
        val d = DoubleArray(N)
        var hiss = 0.0
        for (i in d.indices) {
            val t = i.toDouble() / RATE
            hiss += 0.5 * ((rnd.nextDouble() * 2 - 1) - hiss)
            val hum = sin(2 * PI * f(60.0) * t) * 0.5 + sin(2 * PI * f(120.0) * t) * 0.25 + sin(2 * PI * f(180.0) * t) * 0.1
            val fan = 0.15 * sin(2 * PI * f(31.0) * t) * (1 + 0.2 * sin(2 * PI * f(0.5) * t))
            val beep = if (t in 1.0..1.06 || t in 3.2..3.24) sin(2 * PI * 1400 * t) * 0.25 else 0.0
            d[i] = hum + fan + hiss * 0.12 + beep
        }
        return d
    }

    private fun studio(): DoubleArray {
        val rnd = Random(303)
        val d = DoubleArray(N)
        var lp = 0.0
        val chord = doubleArrayOf(f(130.75), f(155.5), f(196.0), f(261.5))
        for (i in d.indices) {
            val t = i.toDouble() / RATE
            lp += 0.03 * ((rnd.nextDouble() * 2 - 1) - lp)
            var pad = 0.0
            chord.forEachIndexed { k, hz -> pad += sin(2 * PI * hz * t + k) * (0.6 + 0.4 * sin(2 * PI * f(0.25) * t + k)) }
            d[i] = pad * 0.18 + lp * 0.8
        }
        return d
    }

    private fun pub(): DoubleArray {
        val rnd = Random(404)
        val d = DoubleArray(N)
        var lp = 0.0
        var talk = 0.0
        var talkTarget = 0.3
        for (i in d.indices) {
            val t = i.toDouble() / RATE
            if (i % 1600 == 0) talkTarget = 0.15 + rnd.nextDouble() * 0.6
            talk += (talkTarget - talk) * 0.002
            lp += 0.2 * ((rnd.nextDouble() * 2 - 1) - lp)
            val murmur = lp * talk * (1 + 0.5 * sin(2 * PI * f(4.75) * t))
            val clinkAt = doubleArrayOf(0.7, 2.35, 3.6)
            var clink = 0.0
            for (c in clinkAt) if (t >= c && t < c + 0.25) clink += sin(2 * PI * 3100 * (t - c)) * exp(-(t - c) * 30) * 0.4
            d[i] = murmur * 1.8 + clink
        }
        return d
    }

    private fun projector(): DoubleArray {
        val rnd = Random(505)
        val d = DoubleArray(N)
        for (i in d.indices) {
            val t = i.toDouble() / RATE
            val frame = (t * 24.0) % 1.0
            val clack = if (frame < 0.12) (rnd.nextDouble() * 2 - 1) * (1 - frame / 0.12) * 0.5 else 0.0
            val motor = sin(2 * PI * f(100.0) * t) * 0.18 + sin(2 * PI * f(48.0) * t) * 0.12
            d[i] = clack + motor + (rnd.nextDouble() * 2 - 1) * 0.03
        }
        return d
    }

    private fun tension(): DoubleArray {
        val d = DoubleArray(N)
        for (i in d.indices) {
            val t = i.toDouble() / RATE
            val drone = sin(2 * PI * f(55.0) * t) * 0.6 + sin(2 * PI * f(82.5) * t) * 0.3
            val beat = (t * 1.5) % 1.0 // 90 bpm heartbeat, 6 beats per loop
            val heart = (if (beat < 0.08) sin(PI * beat / 0.08) else 0.0) + (if (beat in 0.18..0.26) 0.6 * sin(PI * (beat - 0.18) / 0.08) else 0.0)
            val shimmer = sin(2 * PI * f(880.0) * t) * 0.05 * (0.5 + 0.5 * sin(2 * PI * f(0.5) * t))
            d[i] = drone * (0.8 + 0.2 * sin(2 * PI * f(0.25) * t)) + heart * sin(2 * PI * 50 * t) * 0.9 + shimmer
        }
        return d
    }

    /** Crossfade the last 0.3 s into the first 0.3 s so random noise loops without a click. */
    private fun seamless(d: DoubleArray): DoubleArray {
        val fade = (RATE * 0.3).toInt()
        val out = d.copyOf(d.size - fade)
        for (i in 0 until fade) {
            val a = i.toDouble() / fade
            out[i] = d[i] * a + d[d.size - fade + i] * (1 - a)
        }
        return out
    }

    private fun toPcm(d: DoubleArray): ShortArray {
        var peak = 1e-9
        for (v in d) if (abs(v) > peak) peak = abs(v)
        val k = 0.7 / peak
        return ShortArray(d.size) { (d[it] * k * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort() }
    }
}
