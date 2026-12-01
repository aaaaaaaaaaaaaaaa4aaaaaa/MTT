package com.charlietaff.mytalkingtaff.essay

/**
 * Essay topics for the Essay Speedrun. Each has sentence pools for its four sections
 * (intro, two body paragraphs, conclusion). The run assembles the essay from these, padding
 * with [EssayContent.waffle] when a pool runs dry, which is very true to life.
 */
data class EssayTopic(
    val id: String,
    val title: String,
    val subject: String,
    val emoji: String,
    val targetWords: Int,
    val intro: List<String>,
    val body1: List<String>,
    val body2: List<String>,
    val conclusion: List<String>,
) {
    val sections: List<List<String>> get() = listOf(intro, body1, body2, conclusion)
}

data class WordChoice(val sentence: String, val options: List<String>) {
    /** The first option is correct; screens show [shuffled]. */
    val correct: String get() = options[0]
}

data class Distraction(val id: String, val emoji: String, val title: String, val body: String, val lookPenaltyMs: Long, val taffLine: String)

object EssayContent {
    val sectionNames = listOf("Intro", "Body 1", "Body 2", "Conclusion")

    val topics = listOf(
        EssayTopic(
            "leicester", "Leicester 2015/16: the greatest underdog story in sport?", "History of Sport", "🦊", 260,
            intro = listOf(
                "In August 2015, bookmakers priced Leicester City at five thousand to one to win the Premier League.",
                "Nine months later, the club lifted the trophy, and the sporting world had to rethink what was possible.",
                "This essay argues that their title is the greatest underdog story in modern sport.",
            ),
            body1 = listOf(
                "The squad was assembled for a fraction of the cost of its rivals' benches.",
                "Jamie Vardy, signed from non-league Fleetwood Town, scored in eleven consecutive league matches.",
                "Riyad Mahrez combined flair with end product and was named the PFA Players' Player of the Year.",
                "N'Golo Kanté covered so much ground that fans joked the pitch was mostly him.",
                "Claudio Ranieri kept the mood light, famously rewarding clean sheets with pizza.",
            ),
            body2 = listOf(
                "Critics expected the bubble to burst by Christmas, yet the team only grew stronger.",
                "Their counter-attacking style turned low possession into a weapon rather than a weakness.",
                "Wes Morgan and Robert Huth formed a defensive partnership built on pure determination.",
                "Other underdog stories exist, but few involved odds this long across a full season.",
                "The title was not a single lucky result but thirty-eight matches of consistency.",
            ),
            conclusion = listOf(
                "In conclusion, Leicester's title remains the benchmark for every underdog that dares to dream.",
                "Five thousand to one was not a prediction; it was a challenge, and the Foxes accepted it.",
                "No other story in sport combines such long odds with such a complete, season-long triumph.",
            ),
        ),
        EssayTopic(
            "diehard", "Is Die Hard a Christmas film? Discuss.", "Film Studies", "🎄", 240,
            intro = listOf(
                "Few debates divide households in December quite like whether Die Hard counts as a Christmas film.",
                "Released in 1988 and directed by John McTiernan, it is set entirely on Christmas Eve.",
                "This essay will argue, confidently and correctly, that it absolutely is a Christmas film.",
            ),
            body1 = listOf(
                "The story takes place at an office Christmas party, which drives every event in the plot.",
                "John McClane travels to reconcile with his family for the holidays, a classic festive motivation.",
                "The soundtrack features Christmas music, including Run-DMC's Christmas in Hollis.",
                "Snow is replaced by falling paper and broken glass, which is still technically festive.",
                "Even the villain's plan relies on the building being quiet because of the holiday.",
            ),
            body2 = listOf(
                "Opponents argue that a Christmas film must be primarily about Christmas.",
                "However, many beloved festive films are really about family, redemption and reunion.",
                "By that definition, Die Hard fits as comfortably as any film with a talking snowman.",
                "The final scene, set to Let It Snow, removes any lingering doubt.",
                "Genre is defined as much by the audience's traditions as by the director's intent.",
            ),
            conclusion = listOf(
                "In conclusion, Die Hard is a Christmas film, and anyone who disagrees should watch it again.",
                "It delivers family, redemption and seasonal cheer, just with more explosions than usual.",
                "Yippee-ki-yay, and a merry Christmas to all.",
            ),
        ),
        EssayTopic(
            "linux", "Linux or Windows: a perfectly balanced essay", "Computing", "🐧", 280,
            intro = listOf(
                "The choice of operating system is one of the most passionate debates in computing.",
                "This essay will weigh up Linux and Windows fairly, with no bias whatsoever.",
                "Spoiler: the author runs Kali Linux and owns a fox-themed terminal.",
            ),
            body1 = listOf(
                "Linux is free and open source, so anyone can read, change and share its code.",
                "Its package managers, such as apt on Debian-based systems, make installing software quick.",
                "Linux powers most of the world's servers and every one of the top supercomputers.",
                "Distributions like Kali are built for security testing and come packed with tools.",
                "The terminal rewards curiosity, and every command learned is a small superpower.",
            ),
            body2 = listOf(
                "Windows, to be fair, runs a huge range of games and familiar office software.",
                "Many people already know it, which makes it easy to pick up at school or work.",
                "However, forced updates have a habit of arriving at the worst possible moment.",
                "Windows can run a Linux environment through its subsystem, which says a lot.",
                "Both systems have their place, but only one lets you type sudo with confidence.",
            ),
            conclusion = listOf(
                "In conclusion, both operating systems are valid choices for different people.",
                "That said, the balanced verdict of this essay is that Linux wins, comfortably.",
                "Root access granted. Essay terminated successfully.",
            ),
        ),
        EssayTopic(
            "vardy", "Critically analyse Jamie Vardy's knee slide", "Sports Science", "⚽", 220,
            intro = listOf(
                "Few celebrations in English football are as recognisable as Jamie Vardy's knee slide.",
                "This essay will examine its technique, its meaning and its effect on the crowd.",
            ),
            body1 = listOf(
                "The slide begins at full sprint, which means the approach must be timed perfectly.",
                "Vardy drops to his knees on a well-watered pitch to maximise the distance travelled.",
                "Arms spread wide, he turns the celebration into a direct invitation to the fans.",
                "Grass stains are accepted as a small price for such an iconic moment.",
            ),
            body2 = listOf(
                "The knee slide also carries meaning: it is pure joy from a player who rose from non-league.",
                "It transforms a single goal into a shared memory for thousands of supporters.",
                "Critics may question the strain on the knees, but the emotional return is enormous.",
                "Younger players across Leicester have copied it on every park pitch in the city.",
            ),
            conclusion = listOf(
                "In conclusion, the knee slide is not just a celebration but a statement of identity.",
                "It is fast, fearless and full of joy, much like the striker who performs it.",
            ),
        ),
        EssayTopic(
            "matrix", "Is The Matrix secretly a documentary?", "Philosophy", "💊", 300,
            intro = listOf(
                "The Matrix, released in 1999, asks whether the world we experience is real.",
                "Directed by the Wachowskis, it follows a hacker who discovers he lives in a simulation.",
                "This essay asks, mostly seriously, whether the film is a documentary in disguise.",
            ),
            body1 = listOf(
                "The idea that reality might be an illusion is far older than the film itself.",
                "Philosophers have long asked how we could ever prove we are not dreaming.",
                "The film's red pill has become shorthand for choosing an uncomfortable truth.",
                "Its famous bullet-time effect made the impossible look completely real on screen.",
                "Neo's journey from office worker to hacker is relatable to anyone stuck in a cubicle.",
            ),
            body2 = listOf(
                "Some modern thinkers argue that we might genuinely be living in a simulation.",
                "However, a documentary presents evidence, and the film presents kung fu.",
                "If this essay were inside a simulation, the deadline would surely be more generous.",
                "The film is better understood as a powerful thought experiment than as fact.",
                "Still, every glitch on a laptop invites the question, just for a moment.",
            ),
            conclusion = listOf(
                "In conclusion, The Matrix is not a documentary, but it is a brilliant question.",
                "It invites viewers to doubt, to think and to choose curiosity over comfort.",
                "There is no spoon, but there is a word count, and it has now been reached.",
            ),
        ),
    )

    /** Filler sentences used when a section's pool is exhausted. */
    val waffle = listOf(
        "Furthermore, it is worth considering the wider context of this point.",
        "This clearly demonstrates the significance of the argument made above.",
        "Moreover, many experts would agree with this interpretation.",
        "It could be argued that this is the most important consideration of all.",
        "Having established this, it is useful to examine the evidence more closely.",
        "In other words, the point stands, and it stands firmly.",
        "This leads naturally to the next stage of the argument.",
        "Indeed, the implications of this are both broad and deep.",
    )

    val wordChoices = listOf(
        WordChoice("The evidence clearly ___ the argument.", listOf("supports", "vibes with", "is near")),
        WordChoice("This was an ___ achievement.", listOf("unprecedented", "okay-ish", "lowkey mid")),
        WordChoice("___, the opposing view has some merit.", listOf("Admittedly", "Lol", "Whatever")),
        WordChoice("The author's point is ___ made.", listOf("persuasively", "kind of", "accidentally")),
        WordChoice("This ___ that the claim is valid.", listOf("suggests", "screams", "maybe")),
        WordChoice("The results were ___ significant.", listOf("statistically", "proper", "dead")),
        WordChoice("___ this, the second point is stronger.", listOf("Despite", "Because vibes", "Ignoring")),
        WordChoice("The essay will ___ both sides.", listOf("evaluate", "roast", "skip")),
        WordChoice("This idea is ___ to the conclusion.", listOf("central", "next", "kinda related")),
        WordChoice("The source is ___ reliable.", listOf("generally", "trust me", "probably not")),
        WordChoice("In ___, the evidence is overwhelming.", listOf("summary", "my opinion innit", "short, idk")),
        WordChoice("The argument is ___ by the data.", listOf("reinforced", "vibed", "ignored")),
    )

    val distractions = listOf(
        Distraction("groupchat", "💬", "Group chat", "47 new messages in 'Foxes Til I Die'", 2500, "Ooh, what are they saying? Just a quick peek… no! Essay!"),
        Distraction("vardy", "⚽", "Highlights", "Vardy goal compilation (2016 remaster) is live", 3500, "A Vardy compilation? That's basically research."),
        Distraction("trailer", "🎬", "New trailer", "Nolan's new film trailer just dropped", 3000, "A Nolan trailer! Five minutes of pausing every frame, coming up."),
        Distraction("apt", "📦", "sudo apt upgrade", "312 packages can be upgraded (2.1 GB)", 3000, "Upgrade now? Mid-essay? Living dangerously."),
        Distraction("redbull", "🥤", "Energy check", "Red Bull o'clock. You've earned it?", 2000, "Hydration. Caffeination. Procrastination."),
        Distraction("chess", "♞︎", "Chess", "Charlie challenged you to a quick game", 3000, "One game. Two minutes. Twenty minutes. Same thing."),
        Distraction("meme", "😂", "Meme", "Someone sent a fox meme. It's very good.", 1500, "It is a very good meme though."),
        Distraction("fridge", "🧀", "Snack", "The fridge is calling your name", 2500, "Brain food. Essential for essays. Probably."),
        Distraction("tiktok", "📱", "Short video", "Just one short video. Just one.", 4000, "Just one, he said. Forty minutes ago, he said."),
        Distraction("kali", "🖥️", "Terminal", "Your terminal theme could be 2% greener", 2000, "Ricing the terminal instead of writing. Respect, honestly."),
    )
}
