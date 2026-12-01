package com.charlietaff.mytalkingtaff.content

import com.charlietaff.mytalkingtaff.audio.VoicePreset
import com.charlietaff.mytalkingtaff.character.CharacterState

enum class LineCategory(val label: String, val emoji: String, val preset: VoicePreset, val state: CharacterState) {
    LEICESTER("Leicester", "🦊", VoicePreset.HYPE_VARDY, CharacterState.CELEBRATING),
    VARDY("Vardy", "⚽", VoicePreset.HYPE_VARDY, CharacterState.HYPED),
    KALI("Kali & Code", "🖥️", VoicePreset.ROOT_GLITCH, CharacterState.HACKER_SMUG),
    FILM("Film Buff", "🎬", VoicePreset.FILM_CRITIC, CharacterState.THINKING),
    BANTER("Banter", "🗣️", VoicePreset.STANDARD, CharacterState.TALKING),
    HYPE("Hype Me Up", "🔥", VoicePreset.HYPE_VARDY, CharacterState.HYPED),
    FACTS("Taff Facts", "🧠", VoicePreset.STANDARD, CharacterState.THINKING),
}

data class VoiceLine(val id: String, val category: LineCategory, val text: String)

/** Charlie's voice-line library. Ids are stable so likes survive updates. */
object VoiceLines {
    private fun cat(c: LineCategory, vararg lines: String) =
        lines.mapIndexed { i, t -> VoiceLine("${c.name.lowercase()}_${i + 1}", c, t) }

    val all: List<VoiceLine> =
        cat(
            LineCategory.LEICESTER,
            "Five thousand to one. Say it slowly. Five. Thousand. To one.",
            "We are top of the league! Say we are top of the league!",
            "King Power on a Tuesday night under the lights. Nothing like it.",
            "Fearless. That's the word. Fearless Foxes.",
            "Dilly ding, dilly dong! Wake up, lads!",
            "Blue army! Blue army! Blue army!",
            "Twenty sixteen wasn't a season, it was a film. And I've seen it four hundred times.",
            "Leicester till I die. And then probably a bit after, as a ghost in the East Stand.",
            "When the Foxes score, the whole of the East Midlands shakes. Seismologists hate us.",
            "FA Cup winners twenty twenty-one. Tielemans, top bins, Wembley. Lovely.",
        ) + cat(
            LineCategory.VARDY,
            "Jamie Vardy's having a party!",
            "Eleven games in a row. Eleven! Look it up. Actually don't, I'll tell you. Eleven.",
            "Non-league to Premier League champion. If he can do it, you can do your homework.",
            "He's quick, he's lethal, he's in behind you right now.",
            "Chat shit, get banged. The Vardy philosophy.",
            "Long ball over the top, Vardy's away! Goal! Every time!",
            "Vardy doesn't warm up. The pitch warms up to Vardy.",
            "Red Bull, a sprint and a knee slide. That's the Vardy diet.",
        ) + cat(
            LineCategory.KALI,
            "sudo make me a sandwich. Okay. Making sandwich.",
            "There's no place like one two seven dot zero dot zero dot one.",
            "I don't have bugs. I have undocumented features.",
            "rm -rf boredom. Done. You're welcome.",
            "Root access granted. Please wipe your feet on the way in.",
            "My password is five thousand to one. Don't tell anyone.",
            "Have you tried turning it off and on again? Have you tried turning me off? You can't.",
            "It works on my machine. Ship it.",
            "There are ten types of people. Those who understand binary, and those who don't.",
            "Kernel panic? Calm down, kernel.",
        ) + cat(
            LineCategory.FILM,
            "That was a bold directorial choice. Wrong, but bold.",
            "I'd watch it. Then I'd watch the director's cut. Then the commentary track.",
            "Ninety minutes, no twist? Absolute robbery.",
            "The cinematography in that? Sublime. The plot? Offside.",
            "Never trust a film with a happy ending in the first ten minutes.",
            "Practical effects. Real explosions. Proper cinema.",
            "This scene needs a slow-motion walk and a synth score. Every scene does, really.",
            "Roll credits. And stay for the post-credits scene, you animal.",
            "Popcorn sweet or salted? Wrong. Both. Mixed.",
            "Four stars. I'd have given five, but I didn't like the font in the titles.",
        ) + cat(
            LineCategory.BANTER,
            "Ay up me duck! You alright?",
            "You're like VAR. Slow, confusing, and nobody asked for you. Love you though.",
            "I'd roast you, but my mum said not to burn rubbish.",
            "Is that your final answer? Because it's wrong.",
            "Proper mardy today, aren't ya?",
            "Get the kettle on, we're having a debrief.",
            "You've got the energy of a nil-nil draw in February.",
            "I'm not saying you're slow, but the Sunday League AI beat you.",
            "Cheers, duck. Proper top bins, you.",
            "Stop poking me. Or don't. I'm a bust, I've got nowhere to be.",
        ) + cat(
            LineCategory.HYPE,
            "You've got this! Five thousand to one, and still you've got this!",
            "Today's a cup final. Lace them boots.",
            "Back yourself. Vardy did. Look where it got him.",
            "Deep breath. Big game energy. Let's go!",
            "If at first you don't succeed, sudo try again.",
            "Champions mentality! Get up, get out, get it done!",
            "Every legend started on a Sunday League pitch. Go on, then.",
            "Nobody believed in Leicester either. Prove them wrong.",
        ) + cat(
            LineCategory.FACTS,
            "Taff fact: Leicester's 2016 title is one of the biggest upsets in sporting history.",
            "Taff fact: Kali Linux is built on Debian.",
            "Taff fact: Jaws barely shows the shark because the mechanical one kept breaking. Constraint made it scarier.",
            "Taff fact: the first ever web server was on a NeXT computer at CERN.",
            "Taff fact: Hitchcock's Vertigo made the dolly zoom famous.",
            "Taff fact: the Premier League was founded in nineteen ninety-two.",
            "Taff fact: Linus Torvalds released the first Linux kernel in nineteen ninety-one.",
            "Taff fact: a hat-trick originally came from cricket.",
            "Taff fact: Toy Story was the first fully computer-animated feature film.",
            "Taff fact: Gary Lineker was never booked in his whole career. Never!",
        )

    fun byId(id: String): VoiceLine? = all.firstOrNull { it.id == id }
    fun inCategory(c: LineCategory): List<VoiceLine> = all.filter { it.category == c }

    /** Greeting that knows the time of day. */
    fun timeGreeting(hour: Int): String = when (hour) {
        in 5..11 -> listOf(
            "Morning, duck! Espresso's on, root shell's warm.",
            "Ay up! Early start? Proper professional. Like Vardy at training.",
        ).random()
        in 12..17 -> listOf(
            "Afternoon! Perfect time for a quiz. Or a nap. Quiz first.",
            "Ay up, afternoon shift! Kettle, chess, banter. In that order.",
        ).random()
        in 18..22 -> listOf(
            "Evening! Matchday lights are on. Let's have it.",
            "Evening, duck. Film night? I've already got opinions.",
        ).random()
        else -> listOf(
            "It's gone midnight. Proper hacker hours. Respect.",
            "Can't sleep? Me neither. I'm a 3D render. Let's play chess.",
        ).random()
    }
}
