package com.charlietaff.mytalkingtaff.game

import com.charlietaff.mytalkingtaff.cards.CardCatalog
import com.charlietaff.mytalkingtaff.cards.CardSet
import com.charlietaff.mytalkingtaff.chess.AiTier

/** Persistent player state. Everything lives offline in DataStore (see GameStore). */
data class PlayerState(
    val loaded: Boolean = false,
    val coins: Int = 100,
    val owned: Set<String> = setOf(RoomTheme.LOUNGE.id, ScreenFilter.NONE.id),
    val room: String = RoomTheme.LOUNGE.id,
    val filter: String = ScreenFilter.NONE.id,
    val accessories: Set<String> = emptySet(),
    val achievements: Set<String> = emptySet(),
    val stats: Map<String, Int> = emptyMap(),
    val muted: Boolean = false,
    val haptics: Boolean = true,
    val voiceEcho: Boolean = false,
    val subtitles: Boolean = true,
    val ttsPitch: Float = 0.88f,
    val ttsRate: Float = 1.05f,
    val lastCheckInDay: Long = -1,
    val checkInStreak: Int = 0,
    val hype: Float = 0.6f,
    val uptime: Float = 0.6f,
    val banter: Float = 0.6f,
    val metersAt: Long = 0,
    // Audio mixer (the master mute above still silences everything).
    val sfxVolume: Float = 0.9f,
    val voiceVolume: Float = 1f,
    val ambienceVolume: Float = 0.45f,
    val sfxOn: Boolean = true,
    val voiceOn: Boolean = true,
    val ambienceOn: Boolean = true,
    // Cinema set dressing.
    val letterbox: Boolean = false,
    val filmGrain: Boolean = true,
    val parallax: Boolean = true,
    /** Voice Lab: ids of liked voice lines (see content/VoiceLines.kt). */
    val likedLines: Set<String> = emptySet(),
) {
    fun stat(key: String): Int = stats[key] ?: 0
    fun withStat(key: String, value: Int): PlayerState = copy(stats = stats + (key to value))
    /** Copies of a card you own (foil copies included). */
    fun cardCount(id: String): Int = stat(Stat.card(id))
    fun foilCount(id: String): Int = stat(Stat.foil(id))
    val uniqueCards: Int get() = CardCatalog.all.count { cardCount(it.id) > 0 }
    fun inc(key: String, by: Int = 1): PlayerState = copy(stats = stats + (key to stat(key) + by))
    fun max(key: String, value: Int): PlayerState = if (value > stat(key)) copy(stats = stats + (key to value)) else this
    val roomTheme: RoomTheme get() = RoomTheme.entries.firstOrNull { it.id == room } ?: RoomTheme.LOUNGE
    val screenFilter: ScreenFilter get() = ScreenFilter.entries.firstOrNull { it.id == filter } ?: ScreenFilter.NONE
    val wornAccessories: List<Accessory> get() = Accessory.entries.filter { it.id in accessories }
    val totalChessWins: Int get() = AiTier.entries.sumOf { stat(Stat.chessWin(it)) }
}

object Stat {
    fun chessWin(tier: AiTier) = "chess_win_${tier.name.lowercase()}"
    const val CHESS_LOSS = "chess_loss"
    const val CHESS_DRAW = "chess_draw"
    const val PEN_GOALS = "pen_goals"
    const val PEN_SAVES = "pen_saves"
    const val PEN_HIGH_SHOOT = "pen_high_shoot"
    const val PEN_HIGH_SAVE = "pen_high_save"
    const val PEN_STREAK = "pen_streak"
    const val PEN_BEST_STREAK = "pen_best_streak"
    const val PEN_PERFECT_SHOOT = "pen_perfect_shoot"
    const val PEN_PERFECT_SAVE = "pen_perfect_save"
    const val FORTUNES = "fortunes"
    const val VARDY_PARTY = "vardy_party"
    const val POKES = "pokes"
    const val FEEDS = "feeds"
    const val TERMINAL = "terminal"
    const val OVERCLOCKS = "overclocks"
    const val HYPE_MAXED = "hype_maxed"
    const val SOUNDBOARD = "soundboard"
    const val SPINS = "spins"
    const val QUIZ_PLAYED = "quiz_played"
    const val QUIZ_WINS = "quiz_wins"
    const val QUIZ_ROOT_WINS = "quiz_root_wins"
    const val QUIZ_CORRECT = "quiz_correct"
    const val QUIZ_BEST_POT = "quiz_best_pot"
    const val QUIZ_BEST_PRIZE = "quiz_best_prize"
    const val FILM_TAKES = "film_takes"
    const val PITCHES = "pitches"
    const val FILM_TRIVIA_CORRECT = "film_trivia_correct"
    const val FILM_TRIVIA_PERFECT = "film_trivia_perfect"
    const val CUSTOM_SAYS = "custom_says"
    const val LINES_PLAYED = "lines_played"
    const val ESSAYS_DONE = "essays_done"
    const val ESSAY_A_STARS = "essay_a_stars"
    /** Best grade ever, as Grade ordinal + 1 (0 = never finished). */
    const val ESSAY_BEST_GRADE = "essay_best_grade"
    const val ESSAY_IGNORED = "essay_distractions_ignored"
    const val ESSAY_PBS = "essay_pbs"
    // Taff Cards. Ownership is stored as plain counters, so there is no schema to migrate.
    fun card(id: String) = "own_$id"
    fun foil(id: String) = "foil_$id"
    fun setDone(set: String) = "setdone_$set"
    const val CARD_PACKS = "card_packs"
    const val CARD_ORANGE_PULLS = "card_orange_pulls"
    const val CARD_FOILS = "card_foils"
    const val CARD_SQUISHED = "card_squished"
    const val CARD_BATTLES = "card_battles"
    const val CARD_WINS = "card_wins"
    const val PITY_PURPLE = "pity_purple"
    const val PITY_ORANGE = "pity_orange"
    const val DAILY_PACK_DAY = "daily_pack_day"
    const val RACES = "races"
    const val RACE_WINS = "race_wins"
    const val RACE_CLEAN_WINS = "race_clean_wins"
    const val RACE_BEST_MS = "race_best_ms"
    fun essayPb(topic: String) = "essay_pb_$topic"
    fun essaySplit(topic: String, i: Int) = "essay_split_${topic}_$i"
    fun essayGold(topic: String, i: Int) = "essay_gold_${topic}_$i"
}

enum class ItemKind(val title: String) { ROOM("Rooms"), FILTER("Screen Filters"), ACCESSORY("Drip") }

interface ShopItem {
    val id: String
    val kind: ItemKind
    val title: String
    val blurb: String
    val price: Int
    val emoji: String
}

enum class RoomTheme(
    override val id: String,
    override val title: String,
    override val blurb: String,
    override val price: Int,
    override val emoji: String,
) : ShopItem {
    LOUNGE("room_lounge", "King Power Blue Lounge", "Floodlights, blue seats, home sweet home.", 0, "🔵"),
    BUNKER("room_bunker", "Dark Kali Terminal Bunker", "Green rain, black walls, root vibes.", 150, "🖥️"),
    TROPHY("room_trophy", "2015/16 Trophy Room", "Gold everywhere. 5000-1 on the wall.", 300, "🏆"),
    PUB("room_pub", "Matchday Pub", "Bunting, pints of squash, telly on.", 200, "🍺"),
    CINEMA("room_cinema", "Late-Night Film Screening Room", "Velvet seats, projector beam, popcorn.", 250, "\uD83C\uDFAC");

    override val kind get() = ItemKind.ROOM
}

enum class ScreenFilter(
    override val id: String,
    override val title: String,
    override val blurb: String,
    override val price: Int,
    override val emoji: String,
) : ShopItem {
    NONE("filter_none", "Clean Feed", "No filter. Raw HD Taff.", 0, "⬜"),
    CRT_GREEN("filter_crt", "CRT Terminal Green", "Phosphor glow and scanlines.", 120, "🟩"),
    PS1("filter_ps1", "Retro PS1 Dither", "Wobbly polygons energy.", 180, "🕹️"),
    BLUE_GLOW("filter_blue", "Leicester Blue Glow", "Everything bathed in royal blue.", 150, "💙"),
    FILM_35MM("filter_35mm", "35mm Film Stock", "Warm grade, grain, gate weave.", 160, "\uD83C\uDF9E\uFE0F");

    override val kind get() = ItemKind.FILTER
}

enum class Accessory(
    override val id: String,
    override val title: String,
    override val blurb: String,
    override val price: Int,
    override val emoji: String,
) : ShopItem {
    SCARF("acc_scarf", "Leicester Scarf", "Blue and white, wrapped twice.", 100, "🧣"),
    SHADES("acc_shades", "Hacker Shades", "Can't see the screen. Don't care.", 120, "🕶️"),
    HOODIE("acc_hoodie", "Hacker Hoodie", "The official uniform of root.", 160, "🧥"),
    CROWN("acc_crown", "Premier League Crown", "Champions. Say it again.", 400, "👑"),
    FOX_EARS("acc_ears", "Fox Ears", "Become the Fox.", 90, "🦊");

    override val kind get() = ItemKind.ACCESSORY
}

object Shop {
    val all: List<ShopItem> = RoomTheme.entries + ScreenFilter.entries + Accessory.entries
    fun byId(id: String): ShopItem? = all.firstOrNull { it.id == id }
}

/** Consumables you feed Charlie from the Den. */
enum class Feed(val title: String, val emoji: String, val price: Int, val hype: Float, val uptime: Float, val banter: Float) {
    RED_BULL("Red Bull", "🥤", 5, 0.30f, 0.10f, 0.10f),
    ESPRESSO("Espresso", "☕", 3, 0.10f, 0.30f, 0.05f),
    APT_UPDATE("sudo apt update", "📦", 0, 0.05f, 0.10f, 0.30f),
}

data class Achievement(
    val id: String,
    val title: String,
    val description: String,
    val reward: Int,
    val progress: (PlayerState) -> Pair<Int, Int>,
)

object Achievements {
    val all = listOf(
        Achievement("first_win", "Foxes Gambit", "Win your first chess game against Charlie", 25) { it.totalChessWins.coerceAtMost(1) to 1 },
        Achievement("beat_root", "sudo checkmate", "Beat Charlie on Root Access", 300) { it.stat(Stat.chessWin(AiTier.ROOT)).coerceAtMost(1) to 1 },
        Achievement("beat_vardy", "Stopped the Counter", "Beat Vardy Counter-Attack", 100) { it.stat(Stat.chessWin(AiTier.VARDY)).coerceAtMost(1) to 1 },
        Achievement("chess_10", "Grandmaster of the Den", "Win 10 chess games", 150) { it.totalChessWins.coerceAtMost(10) to 10 },
        Achievement("draw", "Nil-Nil at Burnley", "Draw a chess game", 20) { it.stat(Stat.CHESS_DRAW).coerceAtMost(1) to 1 },
        Achievement("vardy_10", "10x Vardy Party", "Run sudo vardy --party 10 times", 75) { it.stat(Stat.VARDY_PARTY).coerceAtMost(10) to 10 },
        Achievement("fortunes_50", "Shake 50 Fortunes", "Consult the oracle 50 times", 100) { it.stat(Stat.FORTUNES).coerceAtMost(50) to 50 },
        Achievement("pokes_100", "Chat Shit, Get Banged", "Poke Charlie 100 times", 50) { it.stat(Stat.POKES).coerceAtMost(100) to 100 },
        Achievement("pen_perfect", "Top Bins x5", "Score 5 out of 5 penalties", 60) { it.stat(Stat.PEN_PERFECT_SHOOT).coerceAtMost(1) to 1 },
        Achievement("save_perfect", "The Wall", "Save 5 out of 5 penalties", 80) { it.stat(Stat.PEN_PERFECT_SAVE).coerceAtMost(1) to 1 },
        Achievement("pen_streak_10", "On Fire", "Hit a 10 penalty win streak", 80) { it.stat(Stat.PEN_BEST_STREAK).coerceAtMost(10) to 10 },
        Achievement("feed_25", "Red Bull Gives You Wings", "Feed Charlie 25 times", 40) { it.stat(Stat.FEEDS).coerceAtMost(25) to 25 },
        Achievement("terminal_25", "Terminal Junkie", "Run 25 terminal commands", 40) { it.stat(Stat.TERMINAL).coerceAtMost(25) to 25 },
        Achievement("overclock_5", "Root Overclock", "Long-press Charlie to overclock 5 times", 30) { it.stat(Stat.OVERCLOCKS).coerceAtMost(5) to 5 },
        Achievement("hype_max", "Full Send", "Max out all three meters at once", 60) { it.stat(Stat.HYPE_MAXED).coerceAtMost(1) to 1 },
        Achievement("collector", "Kit Man", "Own 6 shop items", 100) { (it.owned.size - 2).coerceIn(0, 6) to 6 },
        Achievement("daily_7", "Season Ticket", "Reach a 7 day check-in streak", 120) { it.checkInStreak.coerceAtMost(7) to 7 },
        Achievement("quiz_win", "Beat the Taff", "Win a Beat the Taff clock duel", 75) { it.stat(Stat.QUIZ_WINS).coerceAtMost(1) to 1 },
        Achievement("quiz_root", "sudo all-in", "Beat the Taff after taking the sudo all-in offer", 250) { it.stat(Stat.QUIZ_ROOT_WINS).coerceAtMost(1) to 1 },
        Achievement("quiz_5", "Quiz Show Regular", "Win 5 Beat the Taff duels", 150) { it.stat(Stat.QUIZ_WINS).coerceAtMost(5) to 5 },
        Achievement("quiz_correct_100", "Walking Encyclopaedia", "Answer 100 quiz questions correctly", 120) { it.stat(Stat.QUIZ_CORRECT).coerceAtMost(100) to 100 },
        Achievement("film_takes_25", "Certified Film Bro", "Hear 25 of Charlie's film hot-takes", 60) { it.stat(Stat.FILM_TAKES).coerceAtMost(25) to 25 },
        Achievement("pitches_20", "Greenlit", "Generate 20 scene pitches", 60) { it.stat(Stat.PITCHES).coerceAtMost(20) to 20 },
        Achievement("ventriloquist", "Ventriloquist", "Make Taff say 20 things in the Voice Lab", 60) { it.stat(Stat.CUSTOM_SAYS).coerceAtMost(20) to 20 },
        Achievement("fan_favourite", "Fan Favourite", "Like 10 of Charlie's voice lines", 40) { it.likedLines.size.coerceAtMost(10) to 10 },
        Achievement("box_set", "Box Set Binge", "Play 50 voice lines", 50) { it.stat(Stat.LINES_PLAYED).coerceAtMost(50) to 50 },
        Achievement("essay_done", "Deadline Dodger", "Finish an Essay Speedrun", 30) { it.stat(Stat.ESSAYS_DONE).coerceAtMost(1) to 1 },
        Achievement("essay_astar", "A* Student", "Get an A* in the Essay Speedrun", 120) { it.stat(Stat.ESSAY_A_STARS).coerceAtMost(1) to 1 },
        Achievement("essay_all", "Coursework Complete", "Finish every essay topic", 100) {
            com.charlietaff.mytalkingtaff.essay.EssayContent.topics.count { t -> it.stat(Stat.essayPb(t.id)) > 0 } to com.charlietaff.mytalkingtaff.essay.EssayContent.topics.size
        },
        Achievement("essay_focus", "Unbothered", "Ignore 50 essay distractions", 60) { it.stat(Stat.ESSAY_IGNORED).coerceAtMost(50) to 50 },
        Achievement("race_win", "Podium Taff", "Beat Ben in a race", 60) { it.stat(Stat.RACE_WINS).coerceAtMost(1) to 1 },
        Achievement("race_clean", "Clean Lap", "Beat Ben without hitting anything", 120) { it.stat(Stat.RACE_CLEAN_WINS).coerceAtMost(1) to 1 },
        Achievement("race_5", "Grand Prix", "Beat Ben 5 times", 150) { it.stat(Stat.RACE_WINS).coerceAtMost(5) to 5 },
        Achievement("plat_1", "First Steps", "Clear a Taff Run level", 30) { it.stat(PlatformerSession.LEVELS_CLEARED_TOTAL).coerceAtMost(1) to 1 },
        Achievement("plat_all", "Level Select", "Clear all 10 Taff Run levels", 200) { s -> com.charlietaff.mytalkingtaff.platformer.Levels.all.count { s.stat(PlatformerSession.bestKey(it.id)) > 0 } to 10 },
        Achievement("plat_par", "Beat The Par", "Beat the par time on 5 levels", 120) { it.stat(PlatformerSession.PLAT_PAR_BEATS).coerceAtMost(5) to 5 },
        Achievement("plat_run", "Any% Taff", "Finish a full 10-level speedrun", 150) { it.stat(PlatformerSession.PLAT_RUNS).coerceAtMost(1) to 1 },
        Achievement("dash_1", "Warmed Up", "Clear Taff Dash level 1", 40) { it.stat(DashSession.bestKey(1)).coerceAtMost(100) to 100 },
        Achievement("dash_2", "Counter-Attack", "Clear Taff Dash level 2", 60) { it.stat(DashSession.bestKey(2)).coerceAtMost(100) to 100 },
        Achievement("dash_3", "Grid Runner", "Clear Taff Dash level 3", 80) { it.stat(DashSession.bestKey(3)).coerceAtMost(100) to 100 },
        Achievement("dash_4", "Reel Rusher", "Clear Taff Dash level 4", 100) { it.stat(DashSession.bestKey(4)).coerceAtMost(100) to 100 },
        Achievement("dash_5", "Root Overclocked", "Clear the Demon Gauntlet", 200) { it.stat(DashSession.bestKey(5)).coerceAtMost(100) to 100 },
        Achievement("dash_flawless", "No Hit Wonder", "Clear a Taff Dash level first try", 120) { it.stat(DashSession.DASH_FLAWLESS).coerceAtMost(1) to 1 },
        Achievement("dash_500", "Practice Makes Perfect", "Make 500 Taff Dash attempts", 100) { it.stat(DashSession.DASH_ATTEMPTS).coerceAtMost(500) to 500 },
        Achievement("fnt_clear", "Opening Act", "Clear a Friday Night Taffing song", 30) { it.stat(RhythmSession.SONGS_CLEARED).coerceAtMost(1) to 1 },
        Achievement("fnt_fc", "Full Combo", "Finish a song without a single miss", 120) { it.stat(RhythmSession.FULL_COMBOS).coerceAtMost(1) to 1 },
        Achievement("fnt_set", "Set List", "Clear all three songs", 100) { s ->
            com.charlietaff.mytalkingtaff.rhythm.Tracks.all.count { t -> com.charlietaff.mytalkingtaff.rhythm.Difficulty.entries.any { d -> s.stat(RhythmSession.rankKey(t.id, d)) > 0 } } to 3
        },
        Achievement("fnt_s", "S Rank", "Get an S rank on any song", 150) { s ->
            (if (com.charlietaff.mytalkingtaff.rhythm.Tracks.all.any { t -> com.charlietaff.mytalkingtaff.rhythm.Difficulty.entries.any { d -> s.stat(RhythmSession.rankKey(t.id, d)) >= 6 } }) 1 else 0) to 1
        },
        Achievement("fn_1", "First Night", "Survive night 1 at Taff's", 40) { it.stat(NightSession.BEST_NIGHT).coerceAtMost(1) to 1 },
        Achievement("fn_all", "Night Watch", "Survive all five nights", 250) { it.stat(NightSession.BEST_NIGHT).coerceAtMost(5) to 5 },
        Achievement("fn_power", "Power Saver", "Survive a night with 30% Root Juice left", 100) { it.stat(NightSession.BEST_POWER).coerceAtMost(30) to 30 },
        Achievement("first_pack", "First Squish", "Open your first card pack", 20) { it.stat(Stat.CARD_PACKS).coerceAtMost(1) to 1 },
        Achievement("packs_25", "Box Breaker", "Open 25 card packs", 100) { it.stat(Stat.CARD_PACKS).coerceAtMost(25) to 25 },
        Achievement("cards_25", "Collector", "Collect 25 different cards", 100) { it.uniqueCards.coerceAtMost(25) to 25 },
        Achievement("cards_all", "Full Set", "Collect every card", 500) { it.uniqueCards to CardCatalog.all.size },
        Achievement("orange_pull", "Orange Alert", "Pull an Orange card", 80) { it.stat(Stat.CARD_ORANGE_PULLS).coerceAtMost(1) to 1 },
        Achievement("foil_pull", "Shiny!", "Pull a foil card", 40) { it.stat(Stat.CARD_FOILS).coerceAtMost(1) to 1 },
        Achievement("set_done", "Set Complete", "Complete any card set", 100) {
            CardSet.entries.count { s -> it.stat(Stat.setDone(s.name)) > 0 }.coerceAtMost(1) to 1
        },
        Achievement("card_wins_5", "Top Taff", "Win 5 card battles", 80) { it.stat(Stat.CARD_WINS).coerceAtMost(5) to 5 },
        Achievement("film_trivia_perfect", "Director's Cut", "Get 5/5 in Director's Cut trivia", 80) { it.stat(Stat.FILM_TRIVIA_PERFECT).coerceAtMost(1) to 1 },
    )

    /** Returns the state with any newly-completed achievements granted (and their coins added). */
    fun evaluate(state: PlayerState): Pair<PlayerState, List<Achievement>> {
        val fresh = all.filter { it.id !in state.achievements && it.progress(state).let { (a, b) -> a >= b } }
        if (fresh.isEmpty()) return state to emptyList()
        return state.copy(
            achievements = state.achievements + fresh.map { it.id },
            coins = state.coins + fresh.sumOf { it.reward },
        ) to fresh
    }
}
