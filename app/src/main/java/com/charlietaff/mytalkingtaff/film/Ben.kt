package com.charlietaff.mytalkingtaff.film

import kotlin.random.Random

/**
 * Ben: Charlie's mate and rival. Into go-karts, AI and Brighton & Hove Albion (the Seagulls),
 * so that's what he talks about, whatever the topic.
 */
object Ben {
    const val NAME = "Ben"
    val interests = listOf("🏎️ Go-karts", "🤖 AI", "🔵⚪ Brighton FC")

    /** Ben's counter-rating to one of Charlie's film takes, in Letterboxd half-stars (1..10). */
    data class CounterTake(val halfStars: Int, val line: String) {
        val stars: String get() = CharlieBoxd.starString(halfStars)
    }

    fun counterTake(film: Film, random: Random = Random.Default): CounterTake {
        // Charlie rates out of ten; Ben rates in stars and rarely agrees exactly.
        val drift = listOf(-3, -2, -1, -1, 0, 1, 1, 2)[random.nextInt(8)]
        val half = (film.rating + drift).coerceIn(1, 10)
        val s = CharlieBoxd.starString(half)
        val lines = when {
            half >= film.rating + 2 -> listOf(
                "Ben says $s. There's definitely a go-kart chase in there somewhere.",
                "$s from me. Better than Brighton's last-minute winner, and I'll defend that.",
            )
            half <= film.rating - 2 -> listOf(
                "Ben logs $s. Not one go-kart. Not one.",
                "$s. An AI could've written a tighter third act, Charlie.",
                "$s from Ben. Brighton would've finished that off by the sixtieth minute.",
            )
            else -> listOf(
                "Ben agrees, for once. $s. Even an AI would give it that.",
                "$s. Fine. Charlie's right. Frame it, it won't happen again.",
            )
        }
        return CounterTake(half, lines[random.nextInt(lines.size)])
    }

    // ---------- Ben's Garage ----------
    val greet = listOf(
        "Ben here. Go-karts, AI and the Albion. Pick one.",
        "Welcome to the garage. Mind the tyres, mind the Seagulls scarf.",
        "Charlie sent you? Fine. I've got a kart with your name on it.",
    )
    val tapHead = listOf(
        "Oi, helmet hair! Careful!", "That's my prompt-engineering head. Don't smudge it.", "Easy! I need that for the race.",
    )
    val tapTorso = listOf(
        "Suit's for weddings, not poking.", "Hands off the tie, it's my lucky one.", "I'm a bust, not a punch bag.",
    )
    val tapBoots = listOf(
        "No boots on a bust. Pedals are down there.", "That's where the throttle would be. Full send.",
    )
    val turbo = listOf("FULL THROTTLE!", "Helmet on. Visor down. Send it!", "Hairpin coming up, hold on!")
    val kartTalk = listOf(
        "Rule one of go-karting: brake late, win late. Rule two: see rule one.",
        "Karts have no suspension. You feel every bump. That's the point.",
        "Slick tyres, dry track, clean racing line. Sorted.",
        "The apex is a suggestion. The apex is also where the fun is.",
        "A kart is just a lawnmower that's been to the gym.",
    )
    val aiTalk = listOf(
        "AI isn't taking my job. It's taking Charlie's, and he hasn't noticed.",
        "I asked an AI to build a kart. It gave me a very confident bicycle.",
        "Ninety percent of AI is prompts. The other ten percent is hallucinations.",
        "Give an AI a chess board and it'll explain the rules beautifully. Then lose to Charlie.",
        "Every model is state of the art until the next model.",
    )
    val brightonTalk = listOf(
        "Sussex by the sea! Up the Albion!", "Blue and white stripes. Seagulls forever.",
        "Falmer on a Saturday. Nothing like it. Well, nothing except a kart.",
        "We play out from the back. Charlie plays out from the back garden.",
    )

    // ---------- Racing banter ----------
    val raceStart = listOf(
        "Ben on the grid. I've been karting since I could reach the pedals.",
        "Lights out and away we go. Try to keep up, Charlie.",
        "Brake late, win late. See you at the line.",
    )
    val benOvertakes = listOf(
        "See ya, Charlie! Late on the brakes!", "Overtaken! That's going in my highlights reel.",
        "Too slow! My kart has more horsepower than your hair has curls.",
    )
    val playerOvertakes = listOf(
        "Oi! That's a dirty move!", "Fine, take the lead. The last lap is mine.", "Enjoy it while it lasts, Charlie.",
    )
    val benHit = listOf(
        "Who put a cone there?! Is this AI-generated track design?!", "Oil?! That's not on the racing line!",
        "Puddle! Brighton in February, this is.",
    )
    val playerHit = listOf(
        "Ha! Straight into a cone. Very Charlie.", "Spun out! Should've braked late. Then braked earlier.",
    )
    val benWins = listOf(
        "Chequered flag! Up the Seagulls!", "Ben takes the win. Podium, champagne, the lot.",
    )
    val playerWins = listOf(
        "You beat me?! I'm filing a complaint with the AI steward.", "Rematch. Immediately. That track was rigged.",
    )
}
