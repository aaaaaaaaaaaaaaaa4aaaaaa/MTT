package com.charlietaff.mytalkingtaff.platformer

/**
 * Column-by-column level builder. Every helper keeps the route completable with a normal jump
 * (gaps <= 4 tiles, steps <= 2 tiles, hazards separated by flat ground), and the tests prove it
 * by running an autoplayer through each level.
 */
private class LevelBuilder {
    /** Run [section] [times] times: levels are a few repeats of a hand-built pattern, which keeps them long enough to speedrun. */
    fun repeat(times: Int, section: LevelBuilder.() -> Unit): LevelBuilder { for (i in 0 until times) section(); return this }

    private val columns = ArrayList<CharArray>()
    private var ground = BASE

    private fun newColumn(top: Int?): CharArray {
        val col = CharArray(ROWS) { '.' }
        if (top != null) for (r in top until ROWS) col[r] = '#'
        columns.add(col)
        return col
    }

    fun flat(n: Int): LevelBuilder { repeat(n) { newColumn(ground) }; return this }
    fun gap(n: Int): LevelBuilder { repeat(n) { newColumn(null) }; return this }
    fun up(h: Int): LevelBuilder { ground = (ground - h).coerceAtLeast(5); return this }
    fun down(h: Int): LevelBuilder { ground = (ground + h).coerceAtMost(BASE); return this }
    fun spikes(n: Int): LevelBuilder { repeat(n) { newColumn(ground)[ground - 1] = '^' }; return this }

    /** A baddie standing a few columns before the end of the run just laid. */
    fun enemy(): LevelBuilder { columns[columns.size - 3][ground - 1] = 'e'; return this }
    fun checkpoint(): LevelBuilder { columns.last()[ground - 1] = 'C'; return this }

    /** Pickups across the last [n] columns, [height] tiles above the ground. */
    fun coins(n: Int, height: Int = 2): LevelBuilder {
        for (i in columns.size - n until columns.size) if (i >= 0) {
            val r = ground - height
            if (columns[i][r] == '.') columns[i][r] = 'o'
        }
        return this
    }

    /** Thin floating platforms over a pit: [count] platforms of [len], separated by [gapLen] tiles, at ground height. */
    fun bridge(count: Int, len: Int = 2, gapLen: Int = 3): LevelBuilder {
        repeat(count) {
            gap(gapLen)
            repeat(len) { columns.add(CharArray(ROWS) { r -> if (r == ground) '#' else '.' }) }
            columns.last()[ground - 2] = 'o'
        }
        return this
    }

    /** A spring pad followed by clear runway and a trail of pickups high above it. */
    fun springRun(runway: Int = 12): LevelBuilder {
        newColumn(ground)[ground - 1] = 'B'
        flat(runway)
        for (i in columns.size - runway until columns.size - 1) columns[i][ground - 5] = 'o'
        return this
    }

    fun rows(): List<String> = List(ROWS) { r -> String(CharArray(columns.size) { c -> columns[c][r] }) }

    fun start(): LevelBuilder { flat(4); columns.last()[ground - 1] = 'S'; return this }
    fun finish(): LevelBuilder {
        flat(4)
        val pole = newColumn(ground)
        for (r in ground - 5 until ground) pole[r] = 'F' // a tall pole so a jump can't sail over it
        flat(3)
        return this
    }

    companion object {
        const val ROWS = 14
        const val BASE = 11
    }
}

private fun theme(skyTop: Long, skyBottom: Long, groundTop: Long, groundBody: Long, accent: Long, pickup: String, enemy: String, backdrop: String) =
    Theme(skyTop, skyBottom, groundTop, groundBody, accent, pickup, enemy, backdrop)

/** Ten levels built from Charlie's interests: Leicester, Vardy, Kali, films, Red Bull, penalties, chess, karts, root and 5000-1. */
object Levels {
    private fun make(id: Int, name: String, blurb: String, th: Theme, b: LevelBuilder) =
        LevelDef(id, name, blurb, th, b.rows())

    val all: List<LevelDef> = listOf(
        make(
            1, "King Power Kickoff", "Warm up at the King Power. Grab the footballs, dodge the yellow cards.",
            theme(0xFF0B3BAA, 0xFF6FA0FF, 0xFF2E7D32, 0xFF1B5E20, 0xFFFFC72C, "⚽", "🟨", "stadium"),
            LevelBuilder().start().repeat(2) { this.flat(8).coins(6).gap(2).flat(8).enemy().coins(4).checkpoint().flat(4)
                .up(1).flat(6).coins(4).down(1).flat(5).gap(3).flat(8).enemy().flat(4) }.finish(),
        ),
        make(
            2, "Vardy Sprint", "Eleven in a row! Run, run, and keep running in behind.",
            theme(0xFF1E3E9E, 0xFFFF9E57, 0xFF37474F, 0xFF263238, 0xFFFFFFFF, "👟", "🐌", "dusk"),
            LevelBuilder().start().repeat(2) { this.flat(10).coins(8).gap(3).flat(6).gap(4).flat(7).enemy().checkpoint().flat(4)
                .gap(3).flat(6).spikes(2).flat(8).coins(6).gap(4).flat(6).enemy().flat(5) }.finish(),
        ),
        make(
            3, "Kali Bunker", "Root access granted. Careful: the bugs bite.",
            theme(0xFF03140C, 0xFF0B3D24, 0xFF00C853, 0xFF04230F, 0xFF00FF88, "💾", "🐛", "matrix"),
            LevelBuilder().start().repeat(2) { this.flat(8).spikes(2).flat(6).coins(5).enemy().flat(4).up(2).flat(6).coins(4).checkpoint()
                .down(2).flat(5).spikes(3).flat(7).gap(3).flat(8).enemy().coins(5).flat(4).spikes(2).flat(5) }.finish(),
        ),
        make(
            4, "Screen 5", "Roll the film. Collect the reels before the credits.",
            theme(0xFF12081F, 0xFF3A1C5C, 0xFF6A1B9A, 0xFF2A0D3D, 0xFFFFD54F, "🎞️", "🕷️", "cinema"),
            LevelBuilder().start().repeat(2) { this.flat(6).bridge(3, 3, 3).flat(5).enemy().coins(4).flat(4).checkpoint().up(1).flat(5).up(1)
                .flat(6).coins(5).down(2).flat(4).spikes(2).flat(7).enemy().flat(4).gap(4).flat(7) }.finish(),
        ),
        make(
            5, "Red Bull Rush", "Wings! Hit the springs and fly over everything.",
            theme(0xFF0A1A4A, 0xFF4FC3F7, 0xFF1565C0, 0xFF0D2B5E, 0xFFFF1744, "🥤", "🐝", "sky"),
            LevelBuilder().start().repeat(2) { this.flat(6).springRun().flat(6).enemy().checkpoint().flat(3).gap(3).flat(6).springRun(14)
                .flat(5).spikes(2).flat(6).gap(4).flat(7).enemy().coins(6).springRun().flat(4) }.finish(),
        ),
        make(
            6, "Penalty Box", "Chat shit, get saved. The keepers are everywhere.",
            theme(0xFF0B2E13, 0xFF43A047, 0xFF66BB6A, 0xFF1B5E20, 0xFFFFFFFF, "🥅", "🧤", "pitch"),
            LevelBuilder().start().repeat(2) { this.flat(8).enemy().flat(5).enemy().coins(4).checkpoint().flat(4).gap(3).flat(7).enemy().flat(5)
                .spikes(2).flat(6).up(1).flat(6).enemy().down(1).flat(6).gap(4).flat(6).enemy().coins(5).flat(5) }.finish(),
        ),
        make(
            7, "Foxes Gambit", "Chess tower. Climb the board, avoid the pawns.",
            theme(0xFF161B2E, 0xFF3F4A7A, 0xFFEEEEEE, 0xFF424242, 0xFFFFC72C, "👑", "♟️", "board"),
            LevelBuilder().start().repeat(2) { this.flat(6).up(1).flat(4).up(1).flat(4).coins(3).up(1).flat(5).enemy().checkpoint().up(1).flat(5)
                .coins(4).down(2).flat(5).spikes(2).flat(5).down(2).flat(7).bridge(4, 3, 3).flat(6).enemy().flat(4)
                .spikes(3).flat(5) }.finish(),
        ),
        make(
            8, "Ben's Kart Circuit", "Go-karts, hairpins and the Albion. Brake late, win late.",
            theme(0xFF0B3BAA, 0xFF8EC5FF, 0xFF455A64, 0xFF263238, 0xFFFFFFFF, "🏁", "🚧", "circuit"),
            LevelBuilder().start().repeat(2) { this.flat(8).coins(6).springRun().flat(6).spikes(2).flat(6).enemy().checkpoint().gap(4).flat(6)
                .spikes(3).flat(6).enemy().coins(4).gap(3).flat(5).springRun(14).flat(5).spikes(2).flat(6).gap(4).flat(7).enemy()
                .flat(4) }.finish(),
        ),
        make(
            9, "Root Shell", "sudo run. Every second counts and every bug bites.",
            theme(0xFF000000, 0xFF0A2A12, 0xFF00E676, 0xFF03140A, 0xFF00FF66, "🔑", "🦠", "terminal"),
            LevelBuilder().start().repeat(2) { this.flat(6).spikes(2).flat(5).enemy().flat(5).gap(3).flat(5).spikes(3).flat(5).checkpoint()
                .up(2).flat(5).coins(4).enemy().down(2).flat(5).bridge(4, 3, 3).flat(5).spikes(2).flat(5).enemy().gap(4)
                .flat(6).spikes(3).flat(5).enemy().flat(4) }.finish(),
        ),
        make(
            10, "Five Thousand To One", "The impossible season. One last gauntlet, then lift the trophy.",
            theme(0xFF0B3BAA, 0xFFFFD54F, 0xFFFFC72C, 0xFF0B2370, 0xFFFFFFFF, "🏆", "🃏", "trophy"),
            LevelBuilder().start().repeat(1) { this.flat(6).spikes(2).flat(5).enemy().flat(5).gap(4).flat(5).springRun().flat(5).checkpoint()
                .spikes(3).flat(5).enemy().flat(5).bridge(4, 3, 3).flat(5).up(2).flat(5).enemy().spikes(2).flat(5)
                .down(2).flat(5).gap(4).flat(5).spikes(3).flat(5).enemy().checkpoint().flat(4).bridge(3, 3, 4).flat(5)
                .enemy().flat(5) }.finish(),
        ),
    )

    fun byId(id: Int): LevelDef = all.first { it.id == id }
}
