package com.charlietaff.mytalkingtaff.content

/** Charlie as "The Taff", quiz-show chaser, and as an insufferable film critic. */
/** The quiz-show host's lines. Charlie ([ShowLines]) and Ben ([BenShowLines]) each have their own. */
interface QuizLines {
    val quizIntro: List<String>
    val cashBuilderStart: List<String>
    val cashBuilderEnd: List<String>
    val offerSafe: List<String>
    val offerFair: List<String>
    val offerVardy: List<String>
    val offerRoot: List<String>
    val duelStart: List<String>
    val taffFastCorrect: List<String>
    val taffSlowCorrect: List<String>
    val taffWrong: List<String>
    val playerCorrect: List<String>
    val playerWrong: List<String>
    val playerTimeLow: List<String>
    val taffTimeLow: List<String>
    val playerWins: List<String>
    val taffWins: List<String>
}

object ShowLines : QuizLines {
    override val quizIntro = listOf(
        "Welcome to Beat the Taff! I'm The Taff. Also known as The Root. Also known as your worst nightmare.",
        "Lights, camera, buzzer! Build your pot, then try and beat me on the clock. Spoiler: you won't.",
        "Ladies and gentlemen, it's quiz o'clock. I've revised. Have you? Didn't think so.",
    )
    override val cashBuilderStart = listOf(
        "Cash Builder! Answer as many as you can. Every right answer is Fox Coins in the pot. Go!",
        "Clock's running. Rapid fire. Don't think, just answer. Like Vardy in the box.",
    )
    override val cashBuilderEnd = listOf(
        "Time! Let's see what you've built. Now I'll make you an offer you can't refuse.",
        "That's your pot. Now, offers. Pick wisely. Or don't, I like winning.",
    )
    override val offerSafe = listOf("The Safe Seat? Parking the bus. Very Sunday League of you.", "Playing it safe. Respect. Boring, but respect.")
    override val offerFair = listOf("Fair Play. Level clocks. Like a proper derby.", "Fair and square. May the better fox win. It's me.")
    override val offerVardy = listOf("Vardy Run! Running in behind with less time. I like the energy.", "Triple or nothing! You absolute madman.")
    override val offerRoot = listOf("SUDO ALL-IN?! Twenty seconds? Root or reboot, mate!", "All in! Kernel panic incoming. Yours, not mine.")
    override val duelStart = listOf(
        "Clocks on! Your turn. Answer right and my clock starts. Get it wrong and yours keeps ticking.",
        "Head to head. Tick tock. I can hear your CPU fan from here.",
    )
    override val taffFastCorrect = listOf(
        "Easy. Next.", "Instant. I'm basically running on fibre.", "Get in! Faster than a Vardy counter-attack.",
        "Ping: one millisecond. Correct.", "Did that one with my eyes shut. Root access, baby.", "Chat shit, get quizzed!",
    )
    override val taffSlowCorrect = listOf("Phew. Got there. Buffering. Buffering. Yes!", "Close one. Packet loss. Still correct though.")
    override val taffWrong = listOf(
        "Lag! That was lag! I demand a VAR check!", "Bad script! Who wrote that question? I want to see the director!",
        "My keyboard's on the wrong layout! UK, not US!", "That's a typo in the question. Must be.", "Segmentation fault! Recovering…",
    )
    override val playerCorrect = listOf("Fine. Lucky.", "Hmm. Correct. I'm not impressed. Well, a bit.", "Okay, okay, you know stuff.", "Yeah, yeah. Over to me.")
    override val playerWrong = listOf(
        "Wrong! Clock's still ticking!", "Nope! Have another go, the clock won't wait.", "Oh dear. That's a Sunday League answer.",
        "Incorrect. Logging it to /var/log/your-shame.",
    )
    override val playerTimeLow = listOf("Ten seconds! Sweat, sweat!", "Tick tock, tick tock!", "Your clock's in the red. Panic!")
    override val taffTimeLow = listOf("Wait. WAIT. My clock! Why is my clock red?!", "No no no, kernel panic, kernel panic!")
    override val playerWins = listOf(
        "NO! You beat The Taff! I'm going to sit in the dark and watch Rocky.",
        "Beaten. On my own show. Roll the credits, I'm done.",
    )
    override val taffWins = listOf(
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

/** Ben hosts "Beat Ben": go-karts, AI and Brighton. */
object BenShowLines : QuizLines {
    override val quizIntro = listOf(
        "Welcome to Beat Ben! Go-karts, AI and the Albion. Charlie's not allowed in.",
        "Lights out and away we go! Build your pot, then beat me on the clock. Brake late, win late.",
        "It's quiz o'clock. I've been prompting an AI all week to revise. It hallucinated half of it.",
    )
    override val cashBuilderStart = listOf(
        "Cash Builder! Every right answer goes in the pot. Foot down, no braking!",
        "Clock's running. Rapid fire. Think like a racing line: smooth and quick.",
    )
    override val cashBuilderEnd = listOf(
        "Chequered flag! Let's see your pot. Now, offers.",
        "That's your pot. Now pick a grid slot. Or don't, I like winning.",
    )
    override val offerSafe = listOf("The Safe Seat? Parking the bus. Very Brighton at Anfield.", "Playing it safe. Respect. Slow, but respect.")
    override val offerFair = listOf("Fair Play. Level clocks, like a clean start on the grid.", "Fair and square. May the better Ben win. It's me.")
    override val offerVardy = listOf("Qualifying lap! Less time, more risk. I like the nerve.", "Triple or nothing! Full throttle!")
    override val offerRoot = listOf("ALL IN?! Twenty seconds? That's a hairpin at 60 mph!", "All in! Pit wall says you're mad. I agree.")
    override val duelStart = listOf(
        "Head to head. Only the answering clock runs. Right answer passes the turn.",
        "Duel time. Lights out. Tick tock.",
    )
    override val taffFastCorrect = listOf(
        "Easy. Next.", "Instant. Faster than a Mitoma sprint.", "Pole position, that one.",
        "Quick as an AI with a good prompt.", "Fastest lap! Next question.", "Up the Albion!",
    )
    override val taffSlowCorrect = listOf("Phew. Late on the brakes, but I made the corner.", "Buffering. Buffering. Yes! Correct.")
    override val taffWrong = listOf(
        "That's a hallucination in the question! Not mine!", "Oil on the track! That wasn't on the racing line!",
        "VAR! I want a VAR check on that one!", "The AI told me that was right. I'm blaming the AI.", "Spun out. Recovering…",
    )
    override val playerCorrect = listOf("Fine. Lucky.", "Hmm. Correct. Good racing line.", "Okay, you know your stuff.", "Yeah, yeah. Over to me.")
    override val playerWrong = listOf(
        "Wrong! Clock's still ticking!", "Into the gravel! Have another go.", "Oh dear. That's a Sunday League answer.",
        "Incorrect. Even a chatbot would've got that.",
    )
    override val playerTimeLow = listOf("Ten seconds! Last lap!", "Tick tock, tick tock!", "Your clock's in the red. Box, box!")
    override val taffTimeLow = listOf("Wait. WAIT. My clock! Why is my clock red?!", "No no no, engine's overheating!")
    override val playerWins = listOf(
        "NO! You beat Ben! I'm going to sit in the garage and sulk.",
        "Beaten. On my own show. Roll the credits.",
    )
    override val taffWins = listOf(
        "Ben takes the win! Up the Seagulls! Better luck next race.",
        "Chequered flag for me! Your pot goes back in the garage.",
    )
}
