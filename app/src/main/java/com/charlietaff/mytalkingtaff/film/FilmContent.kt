package com.charlietaff.mytalkingtaff.film

import kotlin.random.Random

/** A film Charlie has Opinions about. Ratings and takes are his, not gospel. */
data class Film(val title: String, val year: Int, val director: String, val rating: Int, val take: String)

object FilmTakes {
    val films = listOf(
        Film("Jaws", 1975, "Steven Spielberg", 10, "A shark that barely works, so you hardly see it, and that's the genius. Constraint is the mother of suspense."),
        Film("The Shining", 1980, "Stanley Kubrick", 9, "Those Steadicam shots down the corridors live in me head rent free. All work and no Vardy makes Taff a dull boy."),
        Film("Pulp Fiction", 1994, "Quentin Tarantino", 9, "Non-linear storytelling, a briefcase MacGuffin, and the best dance scene ever filmed. Chef's kiss."),
        Film("The Matrix", 1999, "The Wachowskis", 10, "A hacker discovers reality is a simulation. Basically my Tuesday. Red pill, every time."),
        Film("Inception", 2010, "Christopher Nolan", 9, "A heist inside a dream inside a dream. That spinning top still hasn't fallen in my house."),
        Film("The Dark Knight", 2008, "Christopher Nolan", 10, "Ledger's Joker is the scariest agent of chaos this side of a Spurs defence."),
        Film("Parasite", 2019, "Bong Joon-ho", 10, "Genre-shifting masterpiece. Starts as a comedy, ends with me staring at the ceiling."),
        Film("Back to the Future", 1985, "Robert Zemeckis", 9, "Eighty-eight miles per hour. Same speed Vardy runs in behind. Coincidence? No."),
        Film("Alien", 1979, "Ridley Scott", 9, "Haunted house in space with the best production design going. Nobody's eating in my Den after this."),
        Film("Blade Runner", 1982, "Ridley Scott", 8, "Neon, rain, synths and existential dread. Basically the Kali Bunker with better lighting."),
        Film("Fight Club", 1999, "David Fincher", 8, "First rule of Fight Club: you don't talk about the twist. I'm talking about it in me head constantly."),
        Film("Trainspotting", 1996, "Danny Boyle", 9, "Choose life. Choose a root shell. Choose a 5000-1 title win. Absolute energy."),
        Film("Snatch", 2000, "Guy Ritchie", 8, "Fast cuts, faster mouths. Nobody understands Brad Pitt and that's the point."),
        Film("Hot Fuzz", 2007, "Edgar Wright", 10, "Whip-pans, crash zooms and the greater good. Edgar Wright edits like Vardy finishes."),
        Film("Shaun of the Dead", 2004, "Edgar Wright", 9, "Go to the Winchester, have a pint, wait for this all to blow over. Proper British cinema."),
        Film("The Godfather", 1972, "Francis Ford Coppola", 10, "An offer you can't refuse. Like a 'Fair Play' deal on Beat the Taff, but with more horse."),
        Film("Goodfellas", 1990, "Martin Scorsese", 9, "That Copacabana long take. One shot. No cuts. Pure flex."),
        Film("Mad Max: Fury Road", 2015, "George Miller", 10, "Two hours of practical stunts. Same year as the title charge. 2015 was a good year for chaos."),
        Film("Hackers", 1995, "Iain Softley", 7, "Hilariously wrong about computers and I love every frame. Hack the planet!"),
        Film("WarGames", 1983, "John Badham", 8, "A teenager nearly starts a war from a bedroom modem. The only winning move is not to play. Except chess. Play chess with me."),
        Film("Everything Everywhere All at Once", 2022, "The Daniels", 10, "A multiverse, a tax audit and hot dog fingers, and it still wrecks me. Every genre, one heart. Me favourite film, no arguments."),
        Film("Spider-Man: Across the Spider-Verse", 2023, "Joaquim Dos Santos", 10, "Every frame is a different art style and it's all in motion. Animation's never looked this good."),
        Film("Whiplash", 2014, "Damien Chazelle", 10, "A drum solo shot like a boxing match. Not quite me tempo, but I'm out of breath every time."),
        Film("Shang-Chi and the Legend of the Ten Rings", 2021, "Destin Daniel Cretton", 8, "That bus fight is choreography on another level. Rewatched it again and it still holds up."),
        Film("Good Will Hunting", 1997, "Gus Van Sant", 8, "The park bench scene is the whole film. Not your fault, lad."),
        Film("Interstellar", 2014, "Christopher Nolan", 8, "Docking scene plus Zimmer's organ equals goosebumps. Time is relative, especially in stoppage time."),
        Film("Paddington 2", 2017, "Paul King", 10, "Statistically one of the best-reviewed films ever and I won't hear otherwise. Hard stare."),
        Film("Jurassic Park", 1993, "Steven Spielberg", 10, "That water ripple in the cup. Sound design and suspense in one shot. Life finds a way."),
        Film("Die Hard", 1988, "John McTiernan", 9, "Yes, it's a Christmas film. Yippee-ki-yay, chat shit get banged."),
        Film("Toy Story", 1995, "John Lasseter", 9, "First fully computer-animated feature. Rendered on machines weaker than me phone."),
        Film("Rocky", 1976, "John G. Avildsen", 9, "Underdog story for the ages. Basically Leicester 2016 with more raw eggs."),
        Film("The Social Network", 2010, "David Fincher", 8, "A film about coding where the typing actually sounds right. Reznor and Ross went mad on that score."),
        Film("Oppenheimer", 2023, "Christopher Nolan", 8, "Three hours of men in hats talking, and somehow it's a thriller. IMAX film, practical effects, no CGI explosion."),
        Film("Gladiator", 2000, "Ridley Scott", 8, "Are you not entertained? I am. Proper matchday crowd energy in the Colosseum."),
        Film("The Grand Budapest Hotel", 2014, "Wes Anderson", 9, "Perfect symmetry, pastel palettes and aspect ratios that change with the timeline. Nerd heaven."),
        Film("Tron", 1982, "Steven Lisberger", 7, "A man gets sucked into a computer. Been there. Light cycles slap."),
        Film("Escape to Victory", 1981, "John Huston", 7, "Pelé, Bobby Moore and Stallone in goal. Football films peaked in 1981."),
    )

    fun random(random: Random = Random.Default): Film = films[random.nextInt(films.size)]

    fun verdict(f: Film): String = when {
        f.rating >= 10 -> "Masterpiece. Ten out of ten. Top bins."
        f.rating >= 9 -> "Nine out of ten. Champions League level."
        f.rating >= 8 -> "Eight out of ten. Solid top-half finish."
        else -> "${f.rating} out of ten. Cult classic, judge me."
    }

    fun monologue(f: Film): String =
        "${f.title}. ${f.year}. Directed by ${f.director}. ${f.take} ${verdict(f)}"
}

data class Pitch(val title: String, val logline: String, val tagline: String, val genre: String) {
    /** Movie-trailer voiceover read in Charlie's "trailer voice" preset. */
    val voiceover: String
        get() = "In a world… $logline This summer… $tagline ${title}."
}

/** Absurd film pitches mashing up Charlie's three loves. */
object PitchGenerator {
    private val genres = listOf("gritty thriller", "slow-burn noir", "cyber-heist caper", "sports drama", "space opera", "found-footage horror", "period piece", "buddy-cop comedy", "musical", "nature documentary")
    private val heroes = listOf(
        "Jamie Vardy", "a retired Sunday League keeper", "a sentient Kali terminal", "Charlie Taff", "a fox who learned Python",
        "the King Power groundsman", "an ex-Premier League ref haunted by VAR", "a hacker who only speaks in chants", "Claudio Ranieri's pizza delivery driver",
    )
    private val missions = listOf(
        "must win the league from 5000-1",
        "must root a casino's mainframe before the final whistle",
        "must find the lost 2016 match ball",
        "must stop a rogue AI from cancelling football",
        "must survive one night in a haunted server room",
        "must teach a chess AI the meaning of banter",
        "must escape a film that is stuck on a loop",
        "must score in eleven consecutive games",
    )
    private val settings = listOf(
        "in a rain-soaked Leicester", "aboard a spaceship called the Nostromo Fox", "inside a dream inside a VAR review",
        "in a Matchday pub with dodgy Wi-Fi", "in 1985, at eighty-eight miles per hour", "on the night bus to the King Power",
        "deep in the Kali Bunker", "in a slow-motion tunnel walk that never ends",
    )
    private val twists = listOf(
        "but the referee was the villain all along.", "but it was all a dream. Or was it?", "but the hacker is his own twin.",
        "but every pass is a pawn sacrifice.", "but the stadium is a simulation.", "but the pizza holds the encryption key.",
        "but he has to do it all in one continuous take.", "but sudo has been revoked.",
    )
    private val taglines = listOf(
        "Chat shit. Get banged.", "Some odds were made to be broken.", "Root access was only the beginning.",
        "One fox. One shot. No VAR.", "The only winning move… is to counter-attack.", "In this league, nobody can hear you scream.",
        "Five thousand to one. One take.", "Kick-off is just the beginning.",
    )
    private val titleA = listOf("Fox", "Root", "Counter", "Offside", "Kernel", "Last", "Midnight", "Top Bins", "Dark", "Final")
    private val titleB = listOf("Protocol", "Attack", "Party", "Gambit", "Panic", "Whistle", "Exploit", "Fury Road", "Knight", "Cut")

    fun generate(random: Random = Random.Default): Pitch {
        fun <T> List<T>.pick() = this[random.nextInt(size)]
        val genre = genres.pick()
        val hero = heroes.pick()
        val title = "${titleA.pick()} ${titleB.pick()}"
        val logline = "$hero ${missions.pick()} ${settings.pick()}… ${twists.pick()}"
        return Pitch(title, logline.replaceFirstChar { it.uppercase() }, taglines.pick(), genre)
    }
}
