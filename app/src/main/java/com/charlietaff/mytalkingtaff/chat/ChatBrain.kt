package com.charlietaff.mytalkingtaff.chat

import kotlin.random.Random

enum class Persona(val displayName: String) { CHARLIE("Charlie"), BEN("Ben") }

enum class Intent { HOMEWORK, GREETING, HOW_ARE_YOU, THANKS, BYE, INSULT, FOOTBALL, KALI, FILM, KARTS, AI, BRIGHTON, QUESTION, UNKNOWN }

/**
 * Offline replies for "Hey Chat". Keyword intents with in-character answers for Charlie and Ben,
 * so the chat works with no network. Pure Kotlin, unit-tested on the JVM.
 *
 * Sending a photo is treated as homework: offline, they decline (with a study tip). The optional
 * AI mode in the app (your own API key) is what lets them actually work through it.
 */
object ChatBrain {
    private fun has(t: String, vararg words: String) = words.any { w ->
        Regex("(^|[^a-z])" + Regex.escape(w) + "([^a-z]|$)").containsMatchIn(t)
    }

    fun intent(text: String, hasPhoto: Boolean = false): Intent {
        val t = text.lowercase()
        return when {
            hasPhoto || has(t, "homework", "essay", "coursework", "revise", "revision", "exam", "assignment", "maths", "math", "worksheet", "answer", "answers") -> Intent.HOMEWORK
            has(t, "idiot", "stupid", "rubbish", "useless", "shut up", "dumb", "boring") -> Intent.INSULT
            has(t, "thanks", "thank you", "cheers", "ta", "legend") -> Intent.THANKS
            has(t, "bye", "goodbye", "see ya", "laters", "night", "gotta go") -> Intent.BYE
            has(t, "how are you", "how r u", "you ok", "how's it going", "hows it going", "alright") -> Intent.HOW_ARE_YOU
            has(t, "hey", "hi", "hello", "yo", "sup", "ay up", "oi", "morning", "evening") -> Intent.GREETING
            has(t, "brighton", "albion", "seagulls", "falmer", "mitoma", "de zerbi") -> Intent.BRIGHTON
            has(t, "leicester", "lcfc", "foxes", "vardy", "football", "match", "goal", "5000", "king power", "ranieri") -> Intent.FOOTBALL
            has(t, "kali", "linux", "hack", "hacker", "terminal", "root", "sudo", "nmap") -> Intent.KALI
            has(t, "film", "movie", "cinema", "letterboxd", "director", "rating") -> Intent.FILM
            has(t, "kart", "karting", "go-kart", "go kart", "race", "racing", "f1", "lap") -> Intent.KARTS
            has(t, "ai", "chatbot", "gpt", "claude", "prompt", "model", "robot") -> Intent.AI
            t.contains('?') -> Intent.QUESTION
            else -> Intent.UNKNOWN
        }
    }

    fun reply(text: String, who: Persona, hasPhoto: Boolean = false, random: Random = Random.Default): String {
        val i = intent(text, hasPhoto)
        val base = pick(lines(who, i), random)
        return if (i == Intent.HOMEWORK) "$base ${pick(studyTips, random)}" else base
    }

    fun greeting(who: Persona, random: Random = Random.Default): String = pick(lines(who, Intent.GREETING), random)

    private fun pick(l: List<String>, r: Random) = l[r.nextInt(l.size)]

    val studyTips = listOf(
        "Tip: do the first question yourself, then check it with a mate.",
        "Tip: write down what the question is actually asking before you touch it.",
        "Tip: twenty-five minutes on, five off. Then back on it.",
        "Tip: do the one you're dreading first. Everything after is easy.",
        "Tip: if you're stuck, say the problem out loud. Rubber duck, or Charlie.",
    )

    fun lines(who: Persona, i: Intent): List<String> = (if (who == Persona.CHARLIE) charlie else ben).getValue(i)

    private val charlie: Map<Intent, List<String>> = mapOf(
        Intent.HOMEWORK to listOf(
            "Nope. I'm not doing your homework. Chat shit, get a detention.",
            "Cheeky! I've got a Kali box to configure. Do your own homework.",
            "I'd fail you for the effort, never mind the answers. Declined.",
            "Sending me homework? That's the longest ball I've ever refused.",
            "I'm a fox, not a tutor. Declined. With love.",
        ),
        Intent.GREETING to listOf("Ay up!", "Alright, mate? Charlie here.", "Oi oi! What's the chat?", "Hey! Ask me about Vardy, Kali or films."),
        Intent.HOW_ARE_YOU to listOf("Flying. Leicester won in my head, so I'm happy.", "Running at root. Never better.", "Buzzing. Red Bull's kicked in."),
        Intent.THANKS to listOf("No bother!", "Anytime, mate.", "Chat shit, get thanked!"),
        Intent.BYE to listOf("Laters! Don't forget the Foxes.", "See ya! Stay in the box.", "Bye! sudo shutdown -h now."),
        Intent.INSULT to listOf("Oi! Rude. I'm telling Vardy.", "That's a yellow card. Watch it.", "Ouch. My hair's hurt."),
        Intent.FOOTBALL to listOf(
            "Five thousand to one. Never forget it.", "Vardy's having a party! Eleven in a row, look it up.",
            "Ranieri's pizza. Dilly ding, dilly dong.", "King Power on a Saturday. Nothing beats it.",
        ),
        Intent.KALI to listOf("Kali's my home. root@taff, always.", "nmap the world and find every open port. Legally, obviously.", "sudo make me a sandwich. It works, trust me."),
        Intent.FILM to listOf("Film talk? Jaws. Matrix. Everything Everywhere. Pick one.", "Ten out of ten if there's a good score. Zimmer helps.", "My Letterboxd's a mess. Every film's four stars."),
        Intent.KARTS to listOf("Karts? Ben's the one for that. I'd crash on lap one.", "I'm more a goal-celebration sprinter than a driver."),
        Intent.AI to listOf("AI? I'm a hacker, not a chatbot. Mostly.", "Prompt engineering is just asking nicely, with extra steps."),
        Intent.BRIGHTON to listOf("Brighton? Ben's lot. Good side, shame about the colours.", "The Seagulls are alright. For a team that isn't us."),
        Intent.QUESTION to listOf("Good question. Short answer: probably. Long answer: also probably.", "Ask the 8-ball. It's never wrong. It's never right either.", "Hmm. Let me check the logs… nope, nothing."),
        Intent.UNKNOWN to listOf("Go on…", "I'm listening. Mostly.", "Say that again, my ears are buffering.", "Interesting. Tell me more, mate."),
    )

    private val ben: Map<Intent, List<String>> = mapOf(
        Intent.HOMEWORK to listOf(
            "Nope. Do your own homework. Brake late, study early.",
            "I'd help, but an AI wrote my last essay and it hallucinated a Brighton title.",
            "Declined. I've got a kart to tune and a match to watch.",
            "Homework? That's a red flag. Not helping.",
            "Even a chatbot would tell you to do it yourself. Declined.",
        ),
        Intent.GREETING to listOf("Ben here! Karts, AI, Albion. Pick one.", "Hey! Mind the tyre marks.", "Alright! What's the chat?", "Up the Albion! What's up?"),
        Intent.HOW_ARE_YOU to listOf("Pole position. You?", "Good. The Seagulls won, the kart's fast, life's sorted.", "Running smoothly. No hallucinations today."),
        Intent.THANKS to listOf("No worries!", "Anytime. Late brakes, all round.", "Cheers! Up the Albion."),
        Intent.BYE to listOf("Laters! Brake late.", "See ya. Chequered flag for you.", "Bye! Up the Seagulls."),
        Intent.INSULT to listOf("Oi! Black flag for you.", "That's a yellow card. Watch it.", "Rude! Even an AI would've phrased that nicer."),
        Intent.FOOTBALL to listOf("Leicester? Fine side. Not as good as the Albion, mind.", "Vardy's quick. Not Mitoma quick, though."),
        Intent.KALI to listOf("Charlie's the Kali one. I just let the AI do the hacking.", "sudo make me a kart. See if it works."),
        Intent.FILM to listOf("Films? Anything with a car chase. Charlie rates everything four stars.", "Best film: whichever has a go-kart scene."),
        Intent.KARTS to listOf(
            "Brake late, win late. Rule one of karting.", "The apex is a suggestion. The apex is also where the fun is.",
            "A kart's just a lawnmower that's been to the gym.", "Slick tyres, dry track, clean line. Sorted.",
        ),
        Intent.AI to listOf(
            "I asked an AI to build a kart. It gave me a very confident bicycle.", "Ninety percent of AI is prompts. The other ten is hallucinations.",
            "Every model is state of the art until the next model.",
        ),
        Intent.BRIGHTON to listOf(
            "Sussex by the sea! Up the Albion!", "Falmer on a Saturday. Nothing like it. Well, nothing except a kart.",
            "Blue and white stripes. Seagulls forever.", "Mitoma on the wing. That's art.",
        ),
        Intent.QUESTION to listOf("Good question. Let me ask an AI. Actually, no, it'll make something up.", "Short answer: yes. Long answer: lap times.", "Hmm. I'd check the telemetry."),
        Intent.UNKNOWN to listOf("Go on…", "I'm listening. Mostly.", "Say that again, my engine was loud.", "Interesting. Tell me more."),
    )
}
