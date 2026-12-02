package com.charlietaff.mytalkingtaff.rhythm

import kotlin.math.abs
import kotlin.random.Random

enum class Difficulty(val label: String, val travelMs: Int) {
    EASY("Easy", 1750), NORMAL("Normal", 1450), HARD("Hard", 1150),
}

enum class Judgement(val label: String, val score: Int, val hype: Float, val weight: Float) {
    SICK("SICK!", 350, 0.035f, 1.0f),
    GOOD("GOOD", 200, 0.02f, 0.75f),
    OK("OK", 100, 0.005f, 0.4f),
    MISS("MISS", 0, -0.08f, 0.0f),
}

/** One falling arrow. Lane 0..3 = Left, Down, Up, Right. */
data class Note(val timeMs: Int, val lane: Int)

/** Backing-beat hits scheduled in time, played through the Sound Engine. */
data class BeatHit(val timeMs: Int, val kind: Kind) { enum class Kind { KICK, SNARE, HAT, BASS } }

data class Track(
    val id: String,
    val name: String,
    val blurb: String,
    val bpm: Int,
    val bars: Int,
    val seed: Int,
    /** Where the notes fall within a bar (16 steps); weights per difficulty are applied on top. */
    val accents: List<Int>,
    val bassSteps: List<Int>,
    val accent: Long,
    val bg1: Long,
    val bg2: Long,
) {
    val beatMs: Double get() = 60000.0 / bpm
    val stepMs: Double get() = beatMs / 4.0
    val barMs: Double get() = beatMs * 4.0
}

class Chart(
    val track: Track,
    val difficulty: Difficulty,
    val notes: List<Note>,
    /** Charlie's lines, played automatically while he "sings". */
    val opponent: List<Note>,
    val beats: List<BeatHit>,
    val lengthMs: Int,
)

object Tracks {
    val all = listOf(
        Track(
            "foxes", "Foxes Anthem Beat", "Terrace stomp. Easy to feel, hard to stop.", 120, 24, 11,
            accents = listOf(0, 4, 8, 12), bassSteps = listOf(0, 6, 8, 14), accent = 0xFF2E6BFF, bg1 = 0xFF0B3BAA, bg2 = 0xFF071233,
        ),
        Track(
            "terminal", "Midnight Terminal Synth", "Offbeat arpeggios from the Kali bunker.", 140, 28, 23,
            accents = listOf(2, 6, 10, 14, 0, 8), bassSteps = listOf(0, 3, 8, 11), accent = 0xFF00FF88, bg1 = 0xFF03140C, bg2 = 0xFF0B3D24,
        ),
        Track(
            "cinema", "Cinema Finale Groove", "Big credits, bigger climbs.", 160, 32, 37,
            accents = listOf(0, 3, 6, 8, 11, 14), bassSteps = listOf(0, 4, 8, 12), accent = 0xFFFFD54F, bg1 = 0xFF12081F, bg2 = 0xFF3A1C5C,
        ),
    )

    fun byId(id: String) = all.first { it.id == id }
}

object Charts {
    /** A song starts with two empty bars, then alternates 2-bar sections: Charlie sings, then you. */
    private const val INTRO_BARS = 2

    fun generate(track: Track, diff: Difficulty): Chart {
        val rnd = Random(track.seed * 31 + diff.ordinal)
        val notes = ArrayList<Note>()
        val opp = ArrayList<Note>()
        val beats = ArrayList<BeatHit>()
        var lastLane = -1
        var repeats = 0
        fun pickLane(): Int {
            var l = rnd.nextInt(4)
            if (l == lastLane && repeats >= (if (diff == Difficulty.HARD) 2 else 1)) l = (l + 1 + rnd.nextInt(3)) % 4
            repeats = if (l == lastLane) repeats + 1 else 0
            lastLane = l
            return l
        }
        for (bar in 0 until track.bars) {
            val barStart = bar * track.barMs
            // Backing beat in every bar.
            for (beat in 0 until 4) {
                val bt = (barStart + beat * track.beatMs).toInt()
                if (beat % 2 == 0) beats.add(BeatHit(bt, BeatHit.Kind.KICK)) else beats.add(BeatHit(bt, BeatHit.Kind.SNARE))
            }
            for (step in 0 until 16 step 2) beats.add(BeatHit((barStart + step * track.stepMs).toInt(), BeatHit.Kind.HAT))
            for (s in track.bassSteps) beats.add(BeatHit((barStart + s * track.stepMs).toInt(), BeatHit.Kind.BASS))
            if (bar < INTRO_BARS) continue
            val section = (bar - INTRO_BARS) / 2
            val charlieSings = section % 2 == 0
            // The last two bars are always yours.
            val yours = !charlieSings || bar >= track.bars - 2
            val steps = stepsFor(track, diff, rnd, bar)
            for (step in steps) {
                val time = (barStart + step * track.stepMs).toInt()
                if (yours) notes.add(Note(time, pickLane())) else opp.add(Note(time, rnd.nextInt(4)))
            }
        }
        val length = (track.bars * track.barMs).toInt() + 1500
        return Chart(track, diff, notes.sortedBy { it.timeMs }, opp.sortedBy { it.timeMs }, beats.sortedBy { it.timeMs }, length)
    }

    private fun stepsFor(track: Track, diff: Difficulty, rnd: Random, bar: Int): List<Int> {
        val out = ArrayList<Int>()
        when (diff) {
            Difficulty.EASY -> for (s in listOf(0, 4, 8, 12)) if (s == 0 || s == 8 || rnd.nextFloat() < 0.8f) out.add(s)
            Difficulty.NORMAL -> {
                for (s in 0 until 16 step 2) {
                    val p = if (s % 4 == 0) 0.95f else if (s in track.accents) 0.75f else 0.35f
                    if (rnd.nextFloat() < p) out.add(s)
                }
            }
            Difficulty.HARD -> {
                for (s in 0 until 16) {
                    val p = if (s % 4 == 0) 0.95f else if (s in track.accents) 0.8f else if (s % 2 == 0) 0.55f else if (bar % 4 == 3) 0.45f else 0.15f
                    if (rnd.nextFloat() < p) out.add(s)
                }
            }
        }
        return out.ifEmpty { listOf(0) }
    }
}

sealed class RhythmEvent {
    data class Hit(val lane: Int, val judgement: Judgement, val deltaMs: Int, val combo: Int) : RhythmEvent()
    data class Missed(val lane: Int) : RhythmEvent()
    data class OpponentSing(val lane: Int) : RhythmEvent()
    data object Finished : RhythmEvent()
    data object Failed : RhythmEvent()
}

enum class Rank(val label: String) { S("S"), A("A"), B("B"), C("C"), D("D"), F("F") }

/**
 * Pure rhythm rules for one song: timing windows, combo, score, the tug-of-war hype bar and accuracy.
 * The caller feeds in the song clock; no Android dependencies, so it is tested on the JVM.
 */
class RhythmEngine(val chart: Chart) {
    var score = 0; private set
    var combo = 0; private set
    var maxCombo = 0; private set
    var hype = 0.5f; private set
    var finished = false; private set
    var failed = false; private set
    val counts = IntArray(Judgement.entries.size)
    private val hit = BooleanArray(chart.notes.size)
    private val missed = BooleanArray(chart.notes.size)
    private var nextOpp = 0
    private var nextCheck = 0

    val total: Int get() = chart.notes.size
    val judged: Int get() = counts.sum()

    val accuracy: Float
        get() {
            if (judged == 0) return 1f
            val w = Judgement.entries.sumOf { (counts[it.ordinal] * it.weight).toDouble() }
            return (w / judged).toFloat()
        }
    val fullCombo: Boolean get() = finished && counts[Judgement.MISS.ordinal] == 0

    fun rank(): Rank {
        if (failed) return Rank.F
        val a = accuracy * 100f
        return when {
            a >= 95f -> Rank.S
            a >= 88f -> Rank.A
            a >= 75f -> Rank.B
            a >= 60f -> Rank.C
            else -> Rank.D
        }
    }

    /** Advance the clock: auto-misses, Charlie's lines, and the end of the song. */
    fun update(nowMs: Int): List<RhythmEvent> {
        val out = ArrayList<RhythmEvent>(2)
        if (finished || failed) return out
        while (nextOpp < chart.opponent.size && chart.opponent[nextOpp].timeMs <= nowMs) {
            out.add(RhythmEvent.OpponentSing(chart.opponent[nextOpp].lane))
            hype = (hype - OPP_DRAIN).coerceAtLeast(0.06f)
            nextOpp++
        }
        // Notes that slid past the last window are misses.
        while (nextCheck < chart.notes.size && chart.notes[nextCheck].timeMs + OK_MS < nowMs) {
            if (!hit[nextCheck] && !missed[nextCheck]) {
                missed[nextCheck] = true
                register(Judgement.MISS)
                out.add(RhythmEvent.Missed(chart.notes[nextCheck].lane))
                if (failed) { out.add(RhythmEvent.Failed); return out }
            }
            nextCheck++
        }
        if (nowMs >= chart.lengthMs) { finished = true; out.add(RhythmEvent.Finished) }
        return out
    }

    /** A tap on [lane] at song time [nowMs]. Returns the judgement, or null for a ghost tap. */
    fun tap(lane: Int, nowMs: Int): RhythmEvent.Hit? {
        if (finished || failed) return null
        var best = -1
        var bestAbs = Int.MAX_VALUE
        var i = nextCheck
        while (i < chart.notes.size && chart.notes[i].timeMs - OK_MS <= nowMs) {
            val n = chart.notes[i]
            if (n.lane == lane && !hit[i] && !missed[i]) {
                val d = abs(n.timeMs - nowMs)
                if (d <= OK_MS && d < bestAbs) { best = i; bestAbs = d }
            }
            i++
        }
        if (best < 0) return null
        hit[best] = true
        val j = when {
            bestAbs <= SICK_MS -> Judgement.SICK
            bestAbs <= GOOD_MS -> Judgement.GOOD
            else -> Judgement.OK
        }
        register(j)
        return RhythmEvent.Hit(lane, j, chart.notes[best].timeMs - nowMs, combo)
    }

    private fun register(j: Judgement) {
        counts[j.ordinal]++
        if (j == Judgement.MISS) combo = 0 else { combo++; if (combo > maxCombo) maxCombo = combo }
        val mult = 1f + minOf(combo, 50) / 50f
        score += (j.score * mult).toInt()
        hype = (hype + j.hype).coerceIn(0f, 1f)
        if (hype <= 0f) failed = true
    }

    /** Fox Coins for finishing: scales with rank and difficulty. */
    fun coins(): Int {
        if (!finished) return 0
        val base = when (rank()) { Rank.S -> 60; Rank.A -> 45; Rank.B -> 30; Rank.C -> 20; else -> 10 }
        return base + chart.difficulty.ordinal * 15 + if (fullCombo) 40 else 0
    }

    companion object {
        const val SICK_MS = 40
        const val GOOD_MS = 85
        const val OK_MS = 130
        const val OPP_DRAIN = 0.006f
    }
}
