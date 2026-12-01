package com.charlietaff.mytalkingtaff.content

/** Charlie as "The Taff", quiz-show chaser, and as an insufferable film critic. */
object ShowLines {
    val quizIntro = listOf(
        "Welcome to Beat the Taff! I'm The Taff. Also known as The Root. Also known as your worst nightmare.",
        "Lights, camera, buzzer! Build your pot, then try and beat me on the clock. Spoiler: you won't.",
        "Ladies and gentlemen, it's quiz o'clock. I've revised. Have you? Didn't think so.",
    )
    val cashBuilderStart = listOf(
        "Cash Builder! Answer as many as you can. Every right answer is Fox Coins in the pot. Go!",
        "Clock's running. Rapid fire. Don't think, just answer. Like Vardy in the box.",
    )
    val cashBuilderEnd = listOf(
        "Time! Let's see what you've built. Now I'll make you an offer you can't refuse.",
        "That's your pot. Now, offers. Pick wisely. Or don't, I like winning.",
    )
    val offerSafe = listOf("The Safe Seat? Parking the bus. Very Sunday League of you.", "Playing it safe. Respect. Boring, but respect.")
    val offerFair = listOf("Fair Play. Level clocks. Like a proper derby.", "Fair and square. May the better fox win. It's me.")
    val offerVardy = listOf("Vardy Run! Running in behind with less time. I like the energy.", "Triple or nothing! You absolute madman.")
    val offerRoot = listOf("SUDO ALL-IN?! Twenty seconds? Root or reboot, mate!", "All in! Kernel panic incoming. Yours, not mine.")
    val duelStart = listOf(
        "Clocks on! Your turn. Answer right and my clock starts. Get it wrong and yours keeps ticking.",
        "Head to head. Tick tock. I can hear your CPU fan from here.",
    )
    val taffFastCorrect = listOf(
        "Easy. Next.", "Instant. I'm basically running on fibre.", "Get in! Faster than a Vardy counter-attack.",
        "Ping: one millisecond. Correct.", "Did that one with my eyes shut. Root access, baby.", "Chat shit, get quizzed!",
    )
    val taffSlowCorrect = listOf("Phew. Got there. Buffering. Buffering. Yes!", "Close one. Packet loss. Still correct though.")
    val taffWrong = listOf(
        "Lag! That was lag! I demand a VAR check!", "Bad script! Who wrote that question? I want to see the director!",
        "My keyboard's on the wrong layout! UK, not US!", "That's a typo in the question. Must be.", "Segmentation fault! Recovering…",
    )
    val playerCorrect = listOf("Fine. Lucky.", "Hmm. Correct. I'm not impressed. Well, a bit.", "Okay, okay, you know stuff.", "Yeah, yeah. Over to me.")
    val playerWrong = listOf(
        "Wrong! Clock's still ticking!", "Nope! Have another go, the clock won't wait.", "Oh dear. That's a Sunday League answer.",
        "Incorrect. Logging it to /var/log/your-shame.",
    )
    val playerTimeLow = listOf("Ten seconds! Sweat, sweat!", "Tick tock, tick tock!", "Your clock's in the red. Panic!")
    val taffTimeLow = listOf("Wait. WAIT. My clock! Why is my clock red?!", "No no no, kernel panic, kernel panic!")
    val playerWins = listOf(
        "NO! You beat The Taff! I'm going to sit in the dark and watch Rocky.",
        "Beaten. On my own show. Roll the credits, I'm done.",
    )
    val taffWins = listOf(
        "The Taff wins! Chat shit, get banged! Better luck next season.",
        "Root access retained! Your pot goes back in my server.",
    )

    val filmRouletteSpin = listOf("Spinning the film wheel…", "Pulling a reel from the vault…", "Rolling film…")
    val filmTriviaIntro = listOf(
        "Director's Cut trivia. Five questions. Pure cinema. No pressure. Loads of pressure.",
        "Let's see if you're a real film buff or just someone who's seen Paddington 2 eleven times. Respect either way.",
    )
    val filmTriviaRight = listOf("Correct! You've got taste.", "Yes! That's a cinephile answer.", "Spot on. Chef's kiss.")
    val filmTriviaWrong = listOf("Wrong! Go and watch it tonight.", "No! Did you sleep through it?", "Cut! Cut! Wrong answer.")
    // ---------- Essay Speedrun ----------
    val essayStart = listOf(
        "Essay speedrun, any percent! Deadline's in… now. Go go go!",
        "Three, two, one, type! Don't look at your phone. Well, look at this phone.",
        "Timer's running. Word count's hungry. Feed it!",
    )
    val essayAhead = listOf(
        "Ahead of PB! World record pace!", "Green split! He's flying! Vardy pace!", "That's a gold run brewing, keep mashing!",
    )
    val essayBehind = listOf(
        "Behind PB, mate. Stop reading the group chat.", "Red split. Bit of time loss there. Recoverable!", "Slower than last time. Did you stop for a snack?",
    )
    val essayGold = listOf("GOLD SPLIT! Best segment ever!", "Gold! Fastest that paragraph has ever been written!")
    val essayIgnored = listOf("Ignored! Discipline!", "Swiped away. Focus mode.", "Not today, distractions.")
    val essayBlocked = listOf("Can't type through a notification, duck!", "Deal with the pop-up first!")
    val essayGrade = mapOf(
        "A*" to listOf("A STAR! Frame them, print them, laminate them!", "A star! Professor Taff is proud."),
        "A" to listOf("An A! Proper scholar.", "Grade A. Top of the class, like Leicester 2016."),
        "B" to listOf("A B. Solid. Mid-table, but solid.", "B grade. Respectable. Like a nil-nil away from home."),
        "C" to listOf("A C. It's a pass! Just about.", "C grade. Scraped it, like a ninetieth-minute equaliser."),
        "D" to listOf("A D. You were distracted, weren't you?", "D. Too much group chat, not enough essay."),
        "U" to listOf("Ungraded! Did you write it in the group chat?", "U. The marker cried. So did I."),
    )
    val essayPb = listOf("NEW PERSONAL BEST! Submit it to the leaderboards!", "PB! Absolute speedrunner energy!")

    val pitchIntro = listOf("Right, pitching mode. Clapperboard ready.", "Studio execs are waiting. Let's greenlight something mad.")
}
