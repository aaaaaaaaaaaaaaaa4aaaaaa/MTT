package com.charlietaff.mytalkingtaff.phone

/** One entry from Charlie's (made-up) inbox. */
data class Email(
    val id: String,
    val from: String,
    val subject: String,
    val preview: String,
    val body: String,
    /** How long ago it arrived, in minutes; the screen turns this into "5m", "3h" or "Yesterday". */
    val ageMinutes: Int,
    val emoji: String,
)

data class FilmLog(val title: String, val stars: String)

/** Everything the inbox can mention, so the emails reflect real scores and ratings. */
data class EmailContext(
    val nowMs: Long,
    val matches: List<Match>,
    val films: List<FilmLog>,
    val penaltyGoals: Int,
    val coins: Int,
)

/**
 * Charlie's inbox. Every sender and message is made up for the game (none are real people or
 * companies). A few are generated from the live scores and his film diary, so they change.
 */
object Emails {
    fun inbox(ctx: EmailContext): List<Email> {
        val out = ArrayList<Email>()
        var age = 4

        Scores.live(ctx.matches)?.let { m ->
            out.add(Email("live", "Matchday Alerts", "LIVE: ${m.scoreLine}", "${m.detail} · ${m.league}",
                "${m.scoreLine}\n${m.detail}\n\nYou are receiving this because you set an alert for every Leicester match. Including the boring ones.", age, "🔴"))
            age += 3
        }
        Scores.lastResults(ctx.matches, 2).forEach { m ->
            val o = m.outcome(Scores.TEAM)
            val mood = when (o) { 'W' -> "Three points. Pizza time."; 'D' -> "A point. Could be worse. Could be better."; else -> "We go again. Chin up." }
            out.add(Email("res_${m.kickoffUtc}", "Matchday Alerts", "Full time: ${m.scoreLine}", mood,
                "FT: ${m.scoreLine}\n${m.league}\n\n$mood\n\nForm: ${Scores.form(ctx.matches)}", age + (((ctx.nowMs - m.kickoffUtc) / 60_000L).toInt().coerceIn(30, 5000)), "⚽"))
        }
        Scores.nextFixtures(ctx.matches, 1).firstOrNull()?.let { m ->
            out.add(Email("next", "Fixture Reminder", "Up next: ${m.home} v ${m.away}", "${m.detail} · ${m.league}",
                "${m.home} v ${m.away}\n${m.league}\n${m.detail}\n\nGet the scarf out. Charge the phone. Clear the weekend.", 90, "📅"))
        }
        ctx.films.firstOrNull()?.let { f ->
            out.add(Email("film", "Film Club Weekly", "You rated ${f.title} ${f.stars}", "Your latest log",
                "Your latest log: ${f.title} ${f.stars}.\n\n${ctx.films.drop(1).take(3).joinToString("\n") { "• ${it.title} ${it.stars}" }}\n\nKeep the diary going.", 200, "🎬"))
        }
        out.add(Email("vr", "Headset Club", "Your VRFS session recap", "Goals, assists and one very bad miss",
            "Another night in the headset. Penalties scored in Taff so far: ${ctx.penaltyGoals}.\n\nTip: swing through the ball, don't poke it.\n\n(Stats are for fun and made up.)", 340, "🥽"))
        out.add(Email("bank", "Fox Coins Bank", "Your statement is ready", "Balance: ${ctx.coins} 🦊",
            "Balance: ${ctx.coins} Fox Coins.\n\nNo, you can't overdraw it on a Red Bull.", 600, "🦊"))
        out.addAll(fixed)
        return out
    }

    private val fixed = listOf(
        Email("kali", "Kali Bunker Admin", "Your root password expires in 5000 days", "It's 'password'. We've told you before.",
            "Your root password expires in 5000 days.\n\nReminder: it is still 'password'. Please pick something harder. Like 'passw0rd'.", 900, "💻"),
        Email("pizza", "Matchday Pizza Co.", "Clean sheet = free pizza", "Show this email at the counter",
            "Keep a clean sheet, get a free pizza. Show this email at the counter.\n\nDilly ding, dilly dong.", 1500, "🍕"),
        Email("ben", "Ben", "Kart or Seagulls on Saturday?", "I've booked the circuit. Bring your helmet hair.",
            "Mate, kart or the Albion on Saturday? I've booked the circuit anyway. Bring the helmet. And no hair gel, it won't fit.\n\nBrake late. Win late.\n\nBen", 1800, "🏎️"),
        Email("mum", "Mum", "Tea's at 6", "Don't be late. And boots off the table.",
            "Tea's at 6. Don't be late.\n\nAnd boots off the table. I can see them in the photo.\n\nMum x", 2400, "🍝"),
        Email("hr", "Taff Industries HR", "Reminder: banter is not a fire exit", "Please stop using it as one",
            "Please stop using banter as a fire exit. In an emergency, use the actual fire exit.\n\nThank you,\nHR (a fox in a tie)", 3000, "📎"),
        Email("it", "IT Support", "Have you tried turning it off and on again?", "Ticket #5000 closed: user error",
            "Ticket #5000 has been closed.\n\nResolution: user error.\n\nIf the problem returns, please try turning yourself off and on again.", 4200, "🛠️"),
        Email("wings", "Wings Rewards", "You've earned 1 can", "Collect before it goes flat",
            "You've earned 1 can. Collect it before it goes flat.\n\nNo refunds on wings.", 5000, "🥤"),
    )

    /** "5m", "3h", "Yesterday", "3d". */
    fun ageLabel(minutes: Int): String = when {
        minutes < 60 -> "${minutes.coerceAtLeast(1)}m"
        minutes < 60 * 24 -> "${minutes / 60}h"
        minutes < 60 * 48 -> "Yesterday"
        else -> "${minutes / (60 * 24)}d"
    }
}
