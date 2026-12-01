package com.charlietaff.mytalkingtaff.content

import kotlin.random.Random

/**
 * Everything Charlie says. East Midlands matchday banter crossed with a (strictly pretend)
 * Kali Linux terminal nerd. All "hacking" here is fictional and harmless.
 */
object TaffLines {

    fun pick(list: List<String>, random: Random = Random.Default): String = list[random.nextInt(list.size)]

    val greet = listOf(
        "Ay up me duck! Root shell's open, kettle's on, Vardy's on the telly.",
        "Alright? Taff here. Logged in as root, supporting the Foxes, judging your life choices.",
        "Welcome back to the Command Den. Mind the cables, they're load-bearing.",
        "Ey up! Five thousand to one, mate. Never forget. Never.",
    )

    val idle = listOf(
        "Bored now. Shall I nmap the biscuit tin?",
        "Fun fact: my uptime is longer than most managers last at Chelsea.",
        "Just compiling a chant. It's taking ages, too many verses about Vardy.",
        "Anyone fancy a game of chess? I'll go easy. I won't, actually.",
        "If you're not gonna poke me, at least feed me a Red Bull.",
        "sudo make me a sandwich. Permission denied. Story of my life.",
        "Still thinking about that 2015/16 season. Every single day.",
    )

    val tapHead = listOf(
        "Oi! Mind the hair, that took a full apt upgrade to style.",
        "That's me CPU you're prodding, careful, it's running hot.",
        "Head tap? Rude. Chat shit, get banged!",
        "Stop it, you'll corrupt me memory. I need that for chant lyrics.",
        "Ow! That's where I keep all me Vardy goals. All of 'em.",
    )

    val tapTorso = listOf(
        "Easy on the suit, it's me matchday best.",
        "Tickles! Segfault! Segfault!",
        "Poking me tie won't give you root access, mate.",
        "That's the heart of a Fox, that is. Beats in blue.",
        "Hands off, I'm not a touchscreen. Well, I am. But still.",
    )

    val tapBoots = listOf(
        "You've tapped where me boots would be. The renderer ran out of budget.",
        "Feet? I'm a bust, mate. Pure upper-body content.",
        "Down there's /dev/null. Nothing comes back from down there.",
        "If I had boots I'd be knee-sliding to the corner flag right now.",
    )

    val spin = listOf(
        "Wheee! Sixty frames a second of pure Taff!",
        "Dizzy! Is this a 3D render or a washing machine?",
        "Spinning faster than a hard drive in 2005!",
        "Steady on, I've just had an espresso!",
    )

    val yeet = listOf(
        "I'm flying! Top-down view, you can see me bald spot! I haven't got one!",
        "Launched like a Vardy volley!",
        "Houston, we have banter!",
    )

    val overclock = listOf(
        "ROOT OVERCLOCK ENGAGED. sudo rm -rf boredom. Done.",
        "Kernel panic? No mate, kernel PARTY.",
        "Overclocking to five thousand to one megahertz!",
        "Access granted. Hacker mode on. Sunglasses optional, swagger mandatory.",
    )

    val pokedTooMuch = listOf(
        "Right, that's it. I'm putting you in iptables. DROP.",
        "Keep poking and I'll rate-limit you, I swear down.",
        "You're like a Spurs fan in May. Annoying and going nowhere.",
        "Chat shit, get banged! And you are chatting shit, physically.",
    )

    val redBull = listOf(
        "Red Bull! Gives you wings! And palpitations!",
        "Glug glug. Hype levels: Champions League night.",
        "That's the stuff. I can hear colours now.",
    )

    val espresso = listOf(
        "Espresso shot! Uptime extended by about a fortnight.",
        "Coffee. The real root password.",
        "Ooh, Italian. Like Ranieri. Dilly ding, dilly dong!",
    )

    val aptUpdate = listOf(
        "sudo apt update. Reading package lists... Banter upgraded!",
        "Fetched 42 megabytes of fresh chat. Lovely.",
        "Upgrading: vardy-hype 2016.1 to 2016.2. Done.",
    )

    val notEnoughCoins = listOf(
        "You're skint, mate. Go win some Fox Coins.",
        "Insufficient funds. Even the Sunday League lot can afford that.",
    )

    val checkIn = listOf(
        "Daily check-in! Here's some Fox Coins. Don't spend 'em all on Red Bull. Do, actually.",
        "Back again? Loyal. Like a season ticket holder. Have some coins.",
    )

    val achievement = listOf(
        "Achievement unlocked! Proper fox behaviour, that.",
        "Ding! Another trophy for the cabinet. Next to the big one.",
    )

    val purchase = listOf(
        "Ooh, new drip! Looking like a Premier League winner. Again.",
        "Bought it! Installing... done. No reboot needed.",
    )

    val vardyParty = listOf(
        "VARDY'S HAVING A PARTY! Bring your scarf and bring your mates!",
        "Jamie Vardy's having a party! Everybody in the Den!",
        "Knee slide to the corner flag! Five thousand to one!",
    )

    val muteHint = "Muted. I'll keep subtitles on so you can still read the banter."

    val voiceEchoOn = listOf(
        "Talk-back mode on! Say something and I'll repeat it in me own lovely voice.",
    )

    // ---------- Chess ----------
    val chessStart = listOf(
        "Foxes Gambit! Let's have it. I'm black, like me coffee and me terminal.",
        "Right, chess. Pieces out. Prepare to be counter-attacked.",
        "New game. sudo chess --start. Don't cry when I win.",
    )
    val chessPlayerBlunder = listOf(
        "Oh dear oh dear. That's a Sunday League move, that.",
        "Blunder detected! Logging it to /var/log/your-shame.",
        "Did you just give that away? Cheers, I'll have that.",
        "That move's got more holes than Spurs' trophy cabinet.",
    )
    val chessCharlieBlunder = listOf(
        "Ah. Hmm. That was a test. To see if you'd spot it.",
        "Lag! That was lag! I demand a VAR check!",
        "Okay, okay. Packet loss. Didn't mean to send that.",
    )
    val chessQueenThreatened = listOf(
        "Oi! Leave me queen alone! She's done nothing wrong!",
        "Queen under attack! Evacuate! Evacuate!",
        "Not the queen! She's me best player! She's me Vardy!",
    )
    val chessCheckGiven = listOf(
        "Check! Run, king, run!",
        "Check, mate. Not checkmate. Yet.",
        "Vardy's in behind! Check!",
    )
    val chessCheckReceived = listOf(
        "Check? Me? Rude.",
        "Alright, alright, I'm moving. Calm down.",
    )
    val chessCapture = listOf(
        "Nom nom. Piece acquired.",
        "Into the bin it goes. rm that pawn.",
        "Thanks for the donation!",
    )
    val chessCounterAttack = listOf(
        "COUNTER-ATTACK! Long ball over the top, Vardy's away!",
        "Pawn sac! Who needs pawns when you've got pace?",
        "He's quick, he's lethal, he's coming for your king!",
    )
    val chessThinking = listOf(
        "Hmm. Running minimax. Don't rush me.",
        "Thinking... alpha-beta pruning your hopes and dreams.",
        "Calculating. Bit like Ranieri doing the tinkering.",
    )
    val chessCharlieWins = listOf(
        "CHECKMATE! Chat shit, get banged!",
        "Game over! Root access: retained. Dignity: yours, gone.",
        "Five thousand to one you'd beat me. Didn't happen.",
    )
    val chessPlayerWins = listOf(
        "No! NO! I demand a rematch. And a VAR review.",
        "Fair play. You've earned that. Don't tell anyone.",
        "Beaten. I'm going to sit in the dark terminal for a bit.",
    )
    val chessDraw = listOf(
        "A draw. Like a nil-nil at Burnley. Nobody wins.",
        "Stalemate. Honours even. Grim.",
    )
    val chessCastle = listOf(
        "Castling. Parking the bus, are we?",
        "King tucked away. Very Academy.",
    )
    val chessPromotion = listOf(
        "Promotion! Like going up from the Championship!",
        "Pawn to queen. Rags to riches. Leicester to champions!",
    )

    // ---------- Penalties ----------
    val penScored = listOf(
        "Top bins! I didn't even see it.",
        "Goal! Fine. FINE. Lucky.",
        "That's in. I was looking at me phone.",
    )
    val penSaved = listOf(
        "SAVED! Kasper would be proud of me!",
        "Not today! The wall has spoken!",
        "Chat shit, get SAVED!",
    )
    val penMissed = listOf(
        "Wide! Into Row Z! Lovely.",
        "That's gone over the King Power roof.",
    )
    val penTaffScores = listOf(
        "GOAL! Vardy-style rocket, top corner!",
        "Get in! Knee slide!",
    )
    val penPlayerSaves = listOf(
        "How?! That was going in!",
        "Fine save that. Grudging respect.",
    )
}
