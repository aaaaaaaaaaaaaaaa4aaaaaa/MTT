package com.charlietaff.mytalkingtaff.essay

import kotlin.math.ceil
import kotlin.math.max
import kotlin.random.Random

enum class Grade(val label: String, val coins: Int) {
    U("U", 2), D("D", 5), C("C", 10), B("B", 18), A("A", 28), A_STAR("A*", 45);
}

enum class TapResult { TYPED, BLOCKED, SECTION_DONE, FINISHED }

/**
 * One Essay Speedrun, free of Android so it can be unit-tested.
 *
 * - Each tap "types" a few characters of the generated essay (hacker-typer style).
 * - Finishing a section records a split. Between sections you must pick the strongest word.
 * - Distractions pop up on a timer and block typing until dismissed. Peeking costs time.
 * - Final time = elapsed + penalties. Grade = quality scaled by pace against par.
 */
class EssayRun(val topic: EssayTopic, private val random: Random = Random.Default) {
    val text: String
    /** Character index where each of the four sections ends (exclusive). */
    val sectionEnds: IntArray
    val tapsTarget: Int
    val charsPerTap: Int
    /** Par time for a strong run, used for grading. */
    val parMs: Long

    var typed = 0; private set
    var elapsedMs = 0L; private set
    var penaltyMs = 0L; private set
    var quality = 100; private set
    var section = 0; private set
    val splits = LongArray(4) { -1L }
    var distraction: Distraction? = null; private set
    var choice: WordChoice? = null; private set
    var choiceOptions: List<String> = emptyList(); private set
    var distractionsIgnored = 0; private set
    var distractionsPeeked = 0; private set
    var wrongChoices = 0; private set
    var finished = false; private set

    private var nextDistractionAt = 0L
    private val usedChoices = HashSet<WordChoice>()
    private var lastDistractionId: String? = null

    init {
        val perSection = max(30, topic.targetWords / 4)
        val sb = StringBuilder()
        val ends = IntArray(4)
        val waffle = EssayContent.waffle.shuffled(random).toMutableList()
        topic.sections.forEachIndexed { i, pool ->
            if (i > 0) sb.append("\n\n")
            // Intro and conclusion keep their order; body paragraphs are shuffled each run.
            val sentences = (if (i == 1 || i == 2) pool.shuffled(random) else pool).toMutableList()
            var words = 0
            var first = true
            while (words < perSection) {
                val s = if (sentences.isNotEmpty()) sentences.removeAt(0) else {
                    if (waffle.isEmpty()) waffle.addAll(EssayContent.waffle.shuffled(random))
                    waffle.removeAt(0)
                }
                if (!first) sb.append(' ')
                sb.append(s)
                words += wordCount(s)
                first = false
            }
            // Conclusion always ends on its final line, even past the quota.
            ends[i] = sb.length
        }
        text = sb.toString()
        sectionEnds = ends
        tapsTarget = max(80, (topic.targetWords * 0.65f).toInt())
        charsPerTap = ceil(text.length.toDouble() / tapsTarget).toInt().coerceAtLeast(1)
        // Par = a sharp run: ~7.5 taps a second, plus a few seconds for word choices and dismissals.
        parMs = (tapsTarget / 7.5 * 1000).toLong() + 5000L
        scheduleDistraction(initial = true)
    }

    val totalMs: Long get() = elapsedMs + penaltyMs
    val blocked: Boolean get() = distraction != null || choice != null
    val progress: Float get() = typed.toFloat() / text.length
    val typedText: String get() = text.substring(0, typed)
    val wordsTyped: Int get() = wordCount(typedText)
    val totalWords: Int get() = wordCount(text)

    /** Advance the clock. Spawns distractions while you're typing. */
    fun tick(dtMs: Long) {
        if (finished || dtMs <= 0) return
        elapsedMs += dtMs
        if (!blocked && elapsedMs >= nextDistractionAt) spawnDistraction()
    }

    fun tap(): TapResult {
        if (finished) return TapResult.FINISHED
        if (blocked) return TapResult.BLOCKED
        val end = sectionEnds[section]
        typed = (typed + charsPerTap).coerceAtMost(end)
        if (typed < end) return TapResult.TYPED
        splits[section] = totalMs
        if (section == sectionEnds.lastIndex) {
            finished = true
            distraction = null
            return TapResult.FINISHED
        }
        section++
        // Skip the paragraph break so the next tap starts on the new paragraph.
        typed = (typed + 2).coerceAtMost(text.length)
        offerChoice()
        return TapResult.SECTION_DONE
    }

    /** Dismiss the current distraction. [peek] = gave in and looked: costs time and a little quality. */
    fun dismiss(peek: Boolean) {
        val d = distraction ?: return
        if (peek) {
            penaltyMs += d.lookPenaltyMs
            quality = (quality - 3).coerceAtLeast(0)
            distractionsPeeked++
        } else {
            distractionsIgnored++
        }
        distraction = null
        scheduleDistraction()
    }

    /** Returns whether [option] was the strongest word. Wrong picks cost quality and 2 seconds. */
    fun answer(option: String): Boolean {
        val c = choice ?: return false
        val right = option == c.correct
        if (!right) {
            quality = (quality - 12).coerceAtLeast(0)
            penaltyMs += 2000
            wrongChoices++
        }
        choice = null
        choiceOptions = emptyList()
        scheduleDistraction()
        return right
    }

    fun grade(): Grade {
        val pace = (parMs.toDouble() / max(1L, totalMs)).coerceIn(0.5, 1.25)
        val score = quality * pace
        return when {
            score >= 98 -> Grade.A_STAR
            score >= 86 -> Grade.A
            score >= 74 -> Grade.B
            score >= 62 -> Grade.C
            score >= 48 -> Grade.D
            else -> Grade.U
        }
    }

    private fun offerChoice() {
        val pool = EssayContent.wordChoices.filter { it !in usedChoices }.ifEmpty { EssayContent.wordChoices }
        val c = pool[random.nextInt(pool.size)]
        usedChoices += c
        choice = c
        choiceOptions = c.options.shuffled(random)
    }

    private fun spawnDistraction() {
        val pool = EssayContent.distractions.filter { it.id != lastDistractionId }
        val d = pool[random.nextInt(pool.size)]
        lastDistractionId = d.id
        distraction = d
    }

    private fun scheduleDistraction(initial: Boolean = false) {
        // First one comes quickly so players learn the mechanic; then every 2.5–5 seconds.
        val gap = if (initial) 2000L + random.nextLong(1000) else 2500L + random.nextLong(2500)
        nextDistractionAt = elapsedMs + gap
    }

    companion object {
        fun wordCount(s: String): Int = s.split(Regex("\\s+")).count { it.isNotBlank() }

        /** mm:ss.cc for speedrun timers. */
        fun formatTime(ms: Long): String {
            val m = ms / 60000
            val s = (ms / 1000) % 60
            val cs = (ms / 10) % 100
            return "%d:%02d.%02d".format(m, s, cs)
        }

        /** +1.23 / -0.45 split deltas. */
        fun formatDelta(ms: Long): String {
            val sign = if (ms < 0) "-" else "+"
            val a = kotlin.math.abs(ms)
            return "%s%d.%02d".format(sign, a / 1000, (a / 10) % 100)
        }
    }
}
