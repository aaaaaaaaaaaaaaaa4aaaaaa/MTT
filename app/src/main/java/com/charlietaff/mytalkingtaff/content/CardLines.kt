package com.charlietaff.mytalkingtaff.content

/** What Charlie (and Charlie doing Big Steve) says while you open packs and battle. */
object CardLines {
    val openPack = listOf("Open Taff up!", "What Taff will YOU get to squish?", "Box time. Steady hands.", "Lid up. Hype on.")
    val dupe = listOf("Dupe. Squish it for coins.", "Got that one already. Squish time.", "Spare! That's coin money.")
    val silver = listOf("Silver! Shiny and smug.", "Silver. A proper pull.")
    val purple = listOf("PURPLE! Now we're talking!", "Rare! Mind the edges, it's slippery.", "Purple! That's a collector's piece.")
    val orange = listOf(
        "ORANGE! LEGENDARY! Frame it!", "ORANGE?! Five thousand to one, and you got it!",
        "Orange! Somebody call the museum!",
    )
    val foil = listOf("FOIL! It sparkles!", "Shiny! Don't breathe on it.", "A foil! Eight percent of luck, that.")
    val setComplete = listOf("SET COMPLETE! Every card in the sleeve!", "That's the whole set! Absolute collector.")
    val squish = listOf("Squish! Coins incoming.", "Squished. Gloriously.", "Spares squished. Wallet fatter.")
    val noSpares = listOf("Nothing to squish. Collect more.", "No spares yet, duck.")

    // Battles
    val battleStart = listOf("Top Taff! Pick your card, name your stat.", "Five rounds. Higher stat wins. Simple.")
    val playerWinsRound = listOf("Ooh, that's a good card.", "Lucky draw. Lucky draw!", "Fine. One to you.")
    val rivalWinsRound = listOf("Gotcha! Stats don't lie.", "Round to me. Easy.", "Higher number. Always the higher number.")
    val tiedRound = listOf("A tie! Nobody scores.", "Dead level. Nil-nil.")
    val playerWinsBattle = listOf("You beat me?! Rematch! Immediately!", "Fair play. You earned that.")
    val rivalWinsBattle = listOf("Top Taff! Better luck next pack.", "Beaten. Open more packs, duck.")
    val drawBattle = listOf("A draw! Like a nil-nil at Burnley.")

    val steveWinsRound = listOf("Half a star for that card of yours.", "Stats don't lie. Neither do my reviews.", "Round to Steve. Log it.")
    val steveLosesRound = listOf("That card's overrated. One star.", "Fine. You took that one. Rewatch pending.", "Scandalous. I'm leaving a review.")
    val steveWinsBattle = listOf("Big Steve wins. Five stars. Masterpiece.", "Another win for the critic. Rate my deck.")
    val steveLosesBattle = listOf("You beat me?! I'm logging this as horror.", "Rematch. This review is unpublished.")
}
