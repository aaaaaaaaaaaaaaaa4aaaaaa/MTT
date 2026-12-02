package com.charlietaff.mytalkingtaff.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

enum class Sfx {
    HORN, CLACK, CLACK_BURST, BUZZER, CHEER, WHISTLE, KICK, GLITCH, COIN, BEEP, BOOM, CHIME, POP, SLURP,
    // Added with the Sound Engine: quiz-show, film and comic-impact palette.
    CLAPPER, TICK, TICK_URGENT, SLAM, IMPACT, CHANT, WHOOSH, CORRECT, WRONG, STING, CLICK, PROJECTOR,
    // Arcade pack: Taff Dash, Friday Night Taffing and Five Nights at Taff's.
    DASH_JUMP, DASH_ORB, DASH_PORTAL, DASH_DEATH,
    DRUM_KICK, DRUM_SNARE, DRUM_HAT, BASS, NOTE_L, NOTE_D, NOTE_U, NOTE_R,
    STATIC, DOOR, JUMPSCARE, POWER_DOWN, FOOTSTEP, FLASH, PING,
}

/**
 * SoundPool-backed effects. Every sound is synthesised into a small WAV in the cache
 * directory on first launch, so the APK ships no audio files and nothing needs licensing.
 */
class SfxEngine(private val context: Context) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val pool: SoundPool = SoundPool.Builder()
        .setMaxStreams(8)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build(),
        )
        .build()
    private val ids = HashMap<Sfx, Int>()
    private val loaded = HashSet<Int>()

    @Volatile var muted: Boolean = false

    /** SFX channel volume from the mixer, 0..1. */
    @Volatile var volume: Float = 1f

    init {
        pool.setOnLoadCompleteListener { _, sampleId, status -> if (status == 0) synchronized(loaded) { loaded.add(sampleId) } }
        scope.launch {
            val dir = File(context.cacheDir, "sfx_v2").apply { mkdirs() }
            for (sfx in Sfx.entries) {
                val f = File(dir, sfx.name.lowercase() + ".wav")
                if (!f.exists() || f.length() < 64) writeWav(f, Synth.render(sfx))
                val id = pool.load(f.absolutePath, 1)
                synchronized(ids) { ids[sfx] = id }
            }
        }
    }

    fun play(sfx: Sfx, volume: Float = 1f, rate: Float = 1f) {
        if (muted || volume <= 0f) return
        val id = synchronized(ids) { ids[sfx] } ?: return
        if (synchronized(loaded) { id !in loaded }) return
        val v = (volume * this.volume).coerceIn(0f, 1f)
        pool.play(id, v, v, 1, 0, rate.coerceIn(0.5f, 2f))
    }

    fun release() {
        scope.cancel()
        pool.release()
    }

    private fun writeWav(file: File, pcm: ShortArray) {
        val dataLen = pcm.size * 2
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray()); putInt(36 + dataLen); put("WAVE".toByteArray())
            put("fmt ".toByteArray()); putInt(16); putShort(1.toShort()); putShort(1.toShort())
            putInt(Synth.RATE); putInt(Synth.RATE * 2); putShort(2.toShort()); putShort(16.toShort())
            put("data".toByteArray()); putInt(dataLen)
        }
        val body = ByteBuffer.allocate(dataLen).order(ByteOrder.LITTLE_ENDIAN)
        pcm.forEach { body.putShort(it) }
        FileOutputStream(file).use { it.write(header.array()); it.write(body.array()) }
    }
}

/** Tiny additive / noise synthesiser for the game's sound effects. */
object Synth {
    const val RATE = 22050

    fun render(sfx: Sfx): ShortArray = when (sfx) {
        Sfx.HORN -> horn()
        Sfx.CLACK -> clack(1)
        Sfx.CLACK_BURST -> clack(9)
        Sfx.BUZZER -> buzzer()
        Sfx.CHEER -> cheer()
        Sfx.WHISTLE -> whistle()
        Sfx.KICK -> kick()
        Sfx.GLITCH -> glitch()
        Sfx.COIN -> tones(listOf(988.0 to 0.07, 1319.0 to 0.18), square = true)
        Sfx.BEEP -> tones(listOf(880.0 to 0.12), square = false)
        Sfx.BOOM -> boom()
        Sfx.CHIME -> tones(listOf(523.0 to 0.1, 659.0 to 0.1, 784.0 to 0.1, 1047.0 to 0.3), square = false)
        Sfx.POP -> pop()
        Sfx.SLURP -> slurp()
        Sfx.CLAPPER -> clapper()
        Sfx.TICK -> tick(1800.0, 0.35)
        Sfx.TICK_URGENT -> tick(2600.0, 0.6)
        Sfx.SLAM -> slam()
        Sfx.IMPACT -> impact()
        Sfx.CHANT -> chant()
        Sfx.WHOOSH -> whoosh()
        Sfx.CORRECT -> tones(listOf(784.0 to 0.08, 1175.0 to 0.22), square = false)
        Sfx.WRONG -> wrong()
        Sfx.STING -> sting()
        Sfx.CLICK -> tick(3200.0, 0.25)
        Sfx.PROJECTOR -> projector()
        Sfx.DASH_JUMP -> chirp(420.0, 880.0, 0.11, 0.6)
        Sfx.DASH_ORB -> tones(listOf(1175.0 to 0.05, 1568.0 to 0.12), square = true)
        Sfx.DASH_PORTAL -> chirp(300.0, 1500.0, 0.3, 0.55)
        Sfx.DASH_DEATH -> dashDeath()
        Sfx.DRUM_KICK -> drumKick()
        Sfx.DRUM_SNARE -> drumSnare()
        Sfx.DRUM_HAT -> drumHat()
        Sfx.BASS -> bass()
        Sfx.NOTE_L -> note(330.0)
        Sfx.NOTE_D -> note(392.0)
        Sfx.NOTE_U -> note(494.0)
        Sfx.NOTE_R -> note(587.0)
        Sfx.STATIC -> staticNoise()
        Sfx.DOOR -> door()
        Sfx.JUMPSCARE -> jumpscare()
        Sfx.POWER_DOWN -> chirp(520.0, 55.0, 1.1, 0.7)
        Sfx.FOOTSTEP -> footstep()
        Sfx.FLASH -> flashClick()
        Sfx.PING -> ping()
    }

    private fun buf(seconds: Double) = DoubleArray((seconds * RATE).toInt())

    private fun toPcm(d: DoubleArray, gain: Double = 0.8): ShortArray {
        var peak = 1e-9
        for (v in d) if (kotlin.math.abs(v) > peak) peak = kotlin.math.abs(v)
        val k = gain / peak
        return ShortArray(d.size) { (d[it] * k * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort() }
    }

    private fun env(i: Int, n: Int, attack: Double, release: Double): Double {
        val t = i.toDouble() / RATE
        val total = n.toDouble() / RATE
        val a = if (attack > 0) min(1.0, t / attack) else 1.0
        val r = if (release > 0) min(1.0, (total - t) / release) else 1.0
        return a * r.coerceAtLeast(0.0)
    }

    private fun saw(phase: Double) = 2.0 * (phase - kotlin.math.floor(phase + 0.5))
    private fun sq(phase: Double) = if ((phase - kotlin.math.floor(phase)) < 0.5) 1.0 else -1.0

    private fun horn(): ShortArray {
        val d = buf(1.3)
        val freqs = doubleArrayOf(233.0, 293.0, 349.0)
        for (i in d.indices) {
            val t = i.toDouble() / RATE
            var v = 0.0
            for (f in freqs) v += saw(f * t * (1 + 0.004 * sin(2 * PI * 5 * t)))
            d[i] = v * env(i, d.size, 0.04, 0.2)
        }
        return toPcm(lowpass(d, 0.35))
    }

    private fun clack(count: Int): ShortArray {
        val rnd = Random(7)
        val d = buf(0.05 + count * 0.085)
        for (c in 0 until count) {
            val start = (c * 0.085 * RATE + rnd.nextInt(0, 400)).toInt()
            val len = (0.03 * RATE).toInt()
            for (j in 0 until len) {
                val i = start + j
                if (i >= d.size) break
                d[i] += (rnd.nextDouble() * 2 - 1) * exp(-j / (0.004 * RATE)) + 0.4 * sin(2 * PI * 2400 * j / RATE) * exp(-j / (0.002 * RATE))
            }
        }
        return toPcm(highpass(d), 0.7)
    }

    private fun buzzer(): ShortArray {
        val d = buf(0.55)
        for (i in d.indices) {
            val t = i.toDouble() / RATE
            d[i] = (sq(110 * t) * 0.6 + sq(116.5 * t) * 0.4) * env(i, d.size, 0.005, 0.05)
        }
        return toPcm(lowpass(d, 0.5), 0.6)
    }

    private fun cheer(): ShortArray {
        val rnd = Random(3)
        val d = buf(2.2)
        var lp = 0.0
        for (i in d.indices) {
            val t = i.toDouble() / RATE
            val noise = rnd.nextDouble() * 2 - 1
            lp += 0.18 * (noise - lp)
            val swell = sin(PI * min(1.0, t / 2.2))
            val chant = 1 + 0.35 * sin(2 * PI * 3.1 * t) * sin(2 * PI * 0.7 * t)
            // A few "voices" as formant-ish tones under the noise.
            val voices = 0.15 * (sin(2 * PI * 310 * t + sin(2 * PI * 5 * t)) + sin(2 * PI * 415 * t + sin(2 * PI * 6 * t)))
            d[i] = (lp * 2.2 + voices) * swell * chant
        }
        return toPcm(d, 0.75)
    }

    private fun whistle(): ShortArray {
        val d = buf(0.8)
        for (i in d.indices) {
            val t = i.toDouble() / RATE
            val trill = 1 + 0.03 * sq(32 * t)
            d[i] = sin(2 * PI * 2800 * trill * t) * env(i, d.size, 0.01, 0.08) * (if (t in 0.3..0.36) 0.1 else 1.0)
        }
        return toPcm(d, 0.5)
    }

    private fun kick(): ShortArray {
        val rnd = Random(11)
        val d = buf(0.22)
        var phase = 0.0
        for (i in d.indices) {
            val t = i.toDouble() / RATE
            val f = 160 * exp(-t * 18) + 45
            phase += f / RATE
            d[i] = sin(2 * PI * phase) * exp(-t * 14) + (rnd.nextDouble() * 2 - 1) * exp(-t * 90) * 0.6
        }
        return toPcm(d)
    }

    private fun glitch(): ShortArray {
        val rnd = Random(5)
        val d = buf(0.45)
        var hold = 0.0
        var holdLeft = 0
        for (i in d.indices) {
            if (holdLeft-- <= 0) {
                hold = (rnd.nextDouble() * 2 - 1)
                holdLeft = rnd.nextInt(8, 220)
            }
            val t = i.toDouble() / RATE
            val bit = if (rnd.nextDouble() < 0.02) 0.0 else 1.0
            d[i] = (hold * 0.6 + 0.4 * sq((300 + 1800 * rnd.nextDouble()) * t)) * bit * env(i, d.size, 0.0, 0.05)
        }
        return toPcm(d, 0.55)
    }

    private fun tones(notes: List<Pair<Double, Double>>, square: Boolean): ShortArray {
        val total = notes.sumOf { it.second }
        val d = buf(total)
        var offset = 0
        for ((f, dur) in notes) {
            val n = (dur * RATE).toInt()
            for (j in 0 until n) {
                val i = offset + j
                if (i >= d.size) break
                val t = j.toDouble() / RATE
                val osc = if (square) sq(f * t) * 0.5 else sin(2 * PI * f * t) + 0.3 * sin(4 * PI * f * t)
                d[i] = osc * env(j, n, 0.005, dur * 0.5)
            }
            offset += n
        }
        return toPcm(d, 0.6)
    }

    private fun boom(): ShortArray {
        val rnd = Random(9)
        val d = buf(0.9)
        var phase = 0.0
        var lp = 0.0
        for (i in d.indices) {
            val t = i.toDouble() / RATE
            phase += (90 * exp(-t * 4) + 30) / RATE
            lp += 0.05 * ((rnd.nextDouble() * 2 - 1) - lp)
            d[i] = (sin(2 * PI * phase) + lp * 3) * exp(-t * 4)
        }
        return toPcm(d)
    }

    private fun pop(): ShortArray {
        val d = buf(0.12)
        var phase = 0.0
        for (i in d.indices) {
            val t = i.toDouble() / RATE
            phase += (400 + 1400 * t / 0.12) / RATE
            d[i] = sin(2 * PI * phase) * exp(-t * 30)
        }
        return toPcm(d, 0.6)
    }

    private fun slurp(): ShortArray {
        val rnd = Random(13)
        val d = buf(0.6)
        var lp = 0.0
        for (i in d.indices) {
            val t = i.toDouble() / RATE
            lp += (0.1 + 0.25 * sin(2 * PI * 9 * t).coerceAtLeast(0.0)) * ((rnd.nextDouble() * 2 - 1) - lp)
            d[i] = lp * env(i, d.size, 0.03, 0.1) * (0.6 + 0.4 * sin(2 * PI * 7 * t))
        }
        return toPcm(d, 0.6)
    }

    private fun clapper(): ShortArray {
        // Two wooden sticks: a sharp transient plus a short hollow body resonance.
        val rnd = Random(21)
        val d = buf(0.25)
        for (i in d.indices) {
            val t = i.toDouble() / RATE
            d[i] = (rnd.nextDouble() * 2 - 1) * exp(-t * 160) + 0.7 * sin(2 * PI * 520 * t) * exp(-t * 40) + 0.4 * sin(2 * PI * 1250 * t) * exp(-t * 60)
        }
        return toPcm(d, 0.85)
    }

    private fun tick(freq: Double, gain: Double): ShortArray {
        val d = buf(0.06)
        for (i in d.indices) {
            val t = i.toDouble() / RATE
            d[i] = sin(2 * PI * freq * t) * exp(-t * 90)
        }
        return toPcm(d, gain)
    }

    private fun slam(): ShortArray {
        // Game-show buzzer slam: low square chord + a thud.
        val d = buf(0.7)
        var phase = 0.0
        for (i in d.indices) {
            val t = i.toDouble() / RATE
            phase += (70 * exp(-t * 6) + 40) / RATE
            d[i] = (sq(98 * t) * 0.5 + sq(103.8 * t) * 0.4 + sq(146.8 * t) * 0.3) * env(i, d.size, 0.002, 0.15) + sin(2 * PI * phase) * exp(-t * 9) * 1.2
        }
        return toPcm(lowpass(d, 0.45), 0.85)
    }

    private fun impact(): ShortArray {
        // Comic "bonk": falling pitch sine + click.
        val d = buf(0.3)
        var phase = 0.0
        for (i in d.indices) {
            val t = i.toDouble() / RATE
            phase += (900 * exp(-t * 14) + 120) / RATE
            d[i] = sin(2 * PI * phase) * exp(-t * 11) + (if (i < 80) (1 - i / 80.0) else 0.0)
        }
        return toPcm(d, 0.8)
    }

    private fun chant(): ShortArray {
        // A crowd "oh-oh-oh": cheer noise gated in a three-beat rhythm with vowel formants.
        val rnd = Random(17)
        val d = buf(2.0)
        var lp = 0.0
        for (i in d.indices) {
            val t = i.toDouble() / RATE
            lp += 0.12 * ((rnd.nextDouble() * 2 - 1) - lp)
            val beat = (t * 3.0) % 1.0
            val gate = if (beat < 0.55) sin(PI * beat / 0.55) else 0.0
            val vowel = sin(2 * PI * 220 * t) * 0.35 + sin(2 * PI * 330 * t + sin(2 * PI * 5 * t)) * 0.25 + sin(2 * PI * 440 * t) * 0.15
            d[i] = (lp * 1.6 + vowel) * gate * env(i, d.size, 0.05, 0.2)
        }
        return toPcm(d, 0.7)
    }

    private fun whoosh(): ShortArray {
        val rnd = Random(23)
        val d = buf(0.45)
        var lp = 0.0
        for (i in d.indices) {
            val t = i.toDouble() / RATE
            val cutoff = 0.03 + 0.4 * sin(PI * t / 0.45)
            lp += cutoff * ((rnd.nextDouble() * 2 - 1) - lp)
            d[i] = lp * sin(PI * t / 0.45)
        }
        return toPcm(d, 0.6)
    }

    private fun wrong(): ShortArray {
        val d = buf(0.5)
        var phase = 0.0
        for (i in d.indices) {
            val t = i.toDouble() / RATE
            phase += (330 - 180 * t / 0.5) / RATE
            d[i] = sq(phase) * 0.6 * env(i, d.size, 0.005, 0.1)
        }
        return toPcm(lowpass(d, 0.3), 0.6)
    }

    private fun sting(): ShortArray {
        // Dramatic "dun-dun-DUN" film sting.
        val d = buf(1.6)
        val notes = listOf(0.0 to 146.8, 0.28 to 138.6, 0.56 to 110.0)
        for (i in d.indices) {
            val t = i.toDouble() / RATE
            var v = 0.0
            for ((start, f) in notes) {
                if (t >= start) {
                    val lt = t - start
                    val e = if (start == 0.56) exp(-lt * 1.6) else exp(-lt * 7)
                    v += (saw(f * lt) * 0.5 + saw(f * 1.5 * lt) * 0.3 + saw(f * 2 * lt) * 0.2) * e
                }
            }
            d[i] = v
        }
        return toPcm(lowpass(d, 0.25), 0.85)
    }

    private fun projector(): ShortArray {
        // 24 frames-per-second shutter clatter.
        val rnd = Random(29)
        val d = buf(1.0)
        for (f in 0 until 24) {
            val start = (f / 24.0 * RATE).toInt()
            for (j in 0 until 180) {
                val i = start + j
                if (i < d.size) d[i] += (rnd.nextDouble() * 2 - 1) * exp(-j / 30.0) * 0.8
            }
        }
        for (i in d.indices) d[i] += 0.15 * sin(2 * PI * 100 * i / RATE)
        return toPcm(d, 0.5)
    }

    /** Rising or falling pitch sweep. */
    private fun chirp(from: Double, to: Double, seconds: Double, gain: Double): ShortArray {
        val d = buf(seconds)
        var phase = 0.0
        for (i in d.indices) {
            val k = i.toDouble() / d.size
            phase += (from + (to - from) * k) / RATE
            d[i] = sin(2 * PI * phase) * env(i, d.size, 0.004, seconds * 0.4)
        }
        return toPcm(d, gain)
    }

    private fun dashDeath(): ShortArray {
        val rnd = Random(31)
        val d = buf(0.35)
        var phase = 0.0
        for (i in d.indices) {
            val t = i.toDouble() / RATE
            phase += (600 * exp(-t * 9) + 70) / RATE
            d[i] = sq(phase) * 0.5 * exp(-t * 8) + (rnd.nextDouble() * 2 - 1) * exp(-t * 28) * 0.7
        }
        return toPcm(d, 0.8)
    }

    private fun drumKick(): ShortArray {
        val d = buf(0.26)
        var phase = 0.0
        for (i in d.indices) {
            val t = i.toDouble() / RATE
            phase += (130 * exp(-t * 22) + 42) / RATE
            d[i] = sin(2 * PI * phase) * exp(-t * 11)
        }
        return toPcm(d, 0.9)
    }

    private fun drumSnare(): ShortArray {
        val rnd = Random(41)
        val d = buf(0.2)
        for (i in d.indices) {
            val t = i.toDouble() / RATE
            d[i] = (rnd.nextDouble() * 2 - 1) * exp(-t * 24) * 0.8 + sin(2 * PI * 190 * t) * exp(-t * 30) * 0.5
        }
        return toPcm(d, 0.7)
    }

    private fun drumHat(): ShortArray {
        val rnd = Random(43)
        val d = buf(0.07)
        for (i in d.indices) d[i] = (rnd.nextDouble() * 2 - 1) * exp(-(i.toDouble() / RATE) * 70)
        return toPcm(highpass(d), 0.4)
    }

    private fun bass(): ShortArray {
        val d = buf(0.3)
        for (i in d.indices) {
            val t = i.toDouble() / RATE
            d[i] = (saw(55.0 * t) * 0.6 + sin(2 * PI * 55.0 * t)) * env(i, d.size, 0.004, 0.18)
        }
        return toPcm(lowpass(d, 0.3), 0.75)
    }

    private fun note(freq: Double): ShortArray {
        val d = buf(0.16)
        for (i in d.indices) {
            val t = i.toDouble() / RATE
            d[i] = (sq(freq * t) * 0.35 + sin(2 * PI * freq * t)) * env(i, d.size, 0.003, 0.1)
        }
        return toPcm(d, 0.6)
    }

    private fun staticNoise(): ShortArray {
        val rnd = Random(47)
        val d = buf(0.5)
        for (i in d.indices) d[i] = (rnd.nextDouble() * 2 - 1) * (0.6 + 0.4 * sin(2 * PI * 7 * i / RATE)) * env(i, d.size, 0.02, 0.1)
        return toPcm(d, 0.4)
    }

    private fun door(): ShortArray {
        val rnd = Random(53)
        val d = buf(0.5)
        var phase = 0.0
        for (i in d.indices) {
            val t = i.toDouble() / RATE
            phase += (140 * exp(-t * 8) + 50) / RATE
            d[i] = sin(2 * PI * phase) * exp(-t * 7) + (rnd.nextDouble() * 2 - 1) * exp(-t * 40) * 0.5 + sin(2 * PI * 880 * t) * exp(-t * 20) * 0.2
        }
        return toPcm(d, 0.85)
    }

    private fun jumpscare(): ShortArray {
        val rnd = Random(59)
        val d = buf(1.1)
        for (i in d.indices) {
            val t = i.toDouble() / RATE
            val screech = sq((880 + 400 * sin(2 * PI * 9 * t)) * t) * 0.5 + sq(932 * t) * 0.4 + sq(1244 * t) * 0.3
            d[i] = (screech + (rnd.nextDouble() * 2 - 1) * 0.9) * env(i, d.size, 0.002, 0.5) + sin(2 * PI * 45 * t) * exp(-t * 3)
        }
        return toPcm(d, 0.95)
    }

    private fun footstep(): ShortArray {
        val rnd = Random(61)
        val d = buf(0.14)
        for (i in d.indices) {
            val t = i.toDouble() / RATE
            d[i] = sin(2 * PI * 70 * t) * exp(-t * 28) + (rnd.nextDouble() * 2 - 1) * exp(-t * 90) * 0.3
        }
        return toPcm(d, 0.55)
    }

    private fun flashClick(): ShortArray {
        val d = buf(0.12)
        for (i in d.indices) {
            val t = i.toDouble() / RATE
            d[i] = (sin(2 * PI * 3000 * t) * exp(-t * 120)) + sin(2 * PI * 120 * t) * exp(-t * 20) * 0.4
        }
        return toPcm(d, 0.5)
    }

    private fun ping(): ShortArray {
        val d = buf(0.5)
        for (i in d.indices) {
            val t = i.toDouble() / RATE
            d[i] = sin(2 * PI * 1250 * t) * exp(-t * 7) + 0.3 * sin(2 * PI * 2500 * t) * exp(-t * 11)
        }
        return toPcm(d, 0.6)
    }

    private fun lowpass(d: DoubleArray, a: Double): DoubleArray {
        var y = 0.0
        return DoubleArray(d.size) { y += a * (d[it] - y); y }
    }

    private fun highpass(d: DoubleArray): DoubleArray {
        var prevX = 0.0
        var prevY = 0.0
        return DoubleArray(d.size) {
            val y = 0.9 * (prevY + d[it] - prevX)
            prevX = d[it]; prevY = y; y
        }
    }
}
