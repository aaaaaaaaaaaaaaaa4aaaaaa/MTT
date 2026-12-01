package com.charlietaff.mytalkingtaff.game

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
) {
    fun stat(key: String): Int = stats[key] ?: 0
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
    PUB("room_pub", "Matchday Pub", "Bunting, pints of squash, telly on.", 200, "🍺");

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
    BLUE_GLOW("filter_blue", "Leicester Blue Glow", "Everything bathed in royal blue.", 150, "💙");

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
