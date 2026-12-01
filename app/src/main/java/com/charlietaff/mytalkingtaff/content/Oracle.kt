package com.charlietaff.mytalkingtaff.content

import kotlin.random.Random

enum class Verdict { YES, MAYBE, NO }

data class Prophecy(val verdict: Verdict, val text: String)

/** ./8ball.sh — Taff's Oracle. */
object Oracle {
    val quickPrompts = listOf(
        "Will Leicester win the league again?",
        "Should I skip revision?",
        "Am I getting root access?",
        "Will Vardy score this weekend?",
        "Should I text them back?",
        "Is it Red Bull o'clock?",
        "Will my code compile first time?",
        "Am I the main character?",
    )

    private val yes = listOf(
        "[ OK ] Prophecy confirmed. Yes. Five thousand to one? More like one to one.",
        "exit code 0. That's a yes, duck.",
        "sudo says YES. And sudo is never wrong.",
        "Signs point to yes. So does Vardy, from the corner flag.",
        "Absolutely. Write it in the kernel log.",
        "Yes. I've run nmap on the future and every port says open.",
        "Root access granted. Go on then.",
    )
    private val maybe = listOf(
        "[WARN] Results inconclusive. Try again after a Red Bull.",
        "Connection timed out. Ask again when the Wi-Fi's back.",
        "Hmm. 404: certainty not found.",
        "Maybe. Like a VAR decision. Could go either way.",
        "The oracle is compiling. Ask again later.",
        "ping future.local: 50% packet loss. Make of that what you will.",
    )
    private val no = listOf(
        "[FAIL] Permission denied. Chat shit, get banged.",
        "No. Not even with sudo. Not even with Ranieri's tinkering.",
        "exit code 1. That's a no from me, duck.",
        "Absolutely not. I've seen your browser history. Metaphorically.",
        "Segmentation fault (core dumped). Which means no.",
        "No chance. Spurs have a better shot at a trophy.",
        "rm -rf that idea. Dead. Gone. /dev/null.",
    )

    fun reveal(question: String, random: Random = Random.Default): Prophecy {
        // Leicester questions get a little home bias. Obviously.
        val loyal = question.contains("leicester", true) || question.contains("vardy", true) || question.contains("fox", true)
        val roll = random.nextDouble()
        val verdict = when {
            loyal && roll < 0.55 -> Verdict.YES
            roll < 0.4 -> Verdict.YES
            roll < 0.7 -> Verdict.MAYBE
            else -> Verdict.NO
        }
        val pool = when (verdict) {
            Verdict.YES -> yes
            Verdict.MAYBE -> maybe
            Verdict.NO -> no
        }
        return Prophecy(verdict, pool[random.nextInt(pool.size)])
    }
}
