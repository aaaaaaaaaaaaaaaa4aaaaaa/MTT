package com.charlietaff.mytalkingtaff.cards

import kotlin.math.roundToInt

/**
 * The four "unique colours" from the Play With Taff! box, used as card rarities.
 * [weight] is the per-slot pull weight, [squish] what a spare copy is worth in Fox Coins,
 * [budget] the total stat points a card of this rarity gets to spend.
 */
enum class Rarity(val label: String, val tier: String, val argb: Long, val weight: Int, val squish: Int, val budget: Int) {
    BLUE("Blue", "Common", 0xFF3AA8F0, 600, 3, 150),
    SILVER("Silver", "Uncommon", 0xFFC4CCD8, 280, 8, 200),
    PURPLE("Purple", "Rare", 0xFF9B5CF0, 100, 25, 250),
    ORANGE("Orange", "Legendary", 0xFFFF8A1F, 20, 80, 300),
}

enum class CardStat(val label: String, val emoji: String) {
    BANTER("Banter", "🗣️"),
    PACE("Pace", "⚡"),
    BRAINS("Brains", "🧠"),
    HYPE("Hype", "🔥"),
}

enum class CardSet(val label: String, val emoji: String) {
    CHARLIE("Charlie Taff", "🦊"),
    BEN("Ben", "🏎️"),
    MOMENTS("Moments", "📸"),
    PRINTS("Taff Prints", "🧊"),
    MATCHDAY("Matchday", "⚽"),
    KALI("Kali", "💻"),
    CINEMA("Cinema", "🎬"),
    ARCADE("Arcade", "🕹️"),
}

data class Stats(val banter: Int, val pace: Int, val brains: Int, val hype: Int) {
    operator fun get(s: CardStat): Int = when (s) {
        CardStat.BANTER -> banter
        CardStat.PACE -> pace
        CardStat.BRAINS -> brains
        CardStat.HYPE -> hype
    }
    val total: Int get() = banter + pace + brains + hype
    val best: CardStat get() = CardStat.entries.maxBy { this[it] }
}

enum class ArtKind { PHOTO, CUTOUT, ICON }

/**
 * How a card's picture is drawn. Pure data (resource *names*, ARGB longs) so the catalog has
 * no Android dependency: the UI resolves names to drawables.
 */
data class CardArt(
    val kind: ArtKind,
    val bg: List<Long>,
    val res: String? = null,
    val emoji: String? = null,
    val tint: Long? = null,
    val tintStrength: Float = 0f,
    val sticker: String? = null,
    /** PHOTO only: show the whole picture instead of cropping to fill the window. */
    val fit: Boolean = false,
    /** PHOTO + crop: 0 = keep the top of the picture, 1 = keep the bottom. */
    val focusY: Float = 0.5f,
)

data class Card(
    val id: String,
    val name: String,
    val set: CardSet,
    val rarity: Rarity,
    val art: CardArt,
    val stats: Stats,
    val flavour: String,
    val number: Int,
)

// ---- palette ----
private val BLUE_BG = listOf(0xFF0B3BAA, 0xFF2E6BFF)
private val GREEN_BG = listOf(0xFF03170D, 0xFF0A5C2E)
private val GOLD_BG = listOf(0xFF3A2A05, 0xFFB8860B)
private val PURPLE_BG = listOf(0xFF2A0F55, 0xFF7C4DFF)
private val RED_BG = listOf(0xFF3A0A14, 0xFFC62828)
private val DARK_BG = listOf(0xFF0B1226, 0xFF2A3150)
private val ORANGE_BG = listOf(0xFF4A1E00, 0xFFFF8A1F)
private val TEAL_BG = listOf(0xFF042A33, 0xFF1590A8)

private fun photo(res: String, bg: List<Long>, fit: Boolean = false, sticker: String? = null, focusY: Float = 0.5f) =
    CardArt(ArtKind.PHOTO, bg, res = res, sticker = sticker, fit = fit, focusY = focusY)

private fun cutout(res: String, bg: List<Long>, tint: Long? = null, strength: Float = 0f, sticker: String? = null) =
    CardArt(ArtKind.CUTOUT, bg, res = res, tint = tint, tintStrength = strength, sticker = sticker)

private fun icon(emoji: String, bg: List<Long>) = CardArt(ArtKind.ICON, bg, emoji = emoji)

private fun statsFor(r: Rarity, w: IntArray): Stats {
    val sum = w.sum().toFloat()
    fun f(i: Int) = (r.budget * w[i] / sum).roundToInt().coerceIn(10, 99)
    return Stats(f(0), f(1), f(2), f(3))
}

/** All 76 collectible cards. Order is the card number. */
object CardCatalog {
    val all: List<Card> = build()
    val byId: Map<String, Card> = all.associateBy { it.id }
    val byRarity: Map<Rarity, List<Card>> = Rarity.entries.associateWith { r -> all.filter { it.rarity == r } }
    val bySet: Map<CardSet, List<Card>> = CardSet.entries.associateWith { s -> all.filter { it.set == s } }

    fun setComplete(set: CardSet, owned: (String) -> Int): Boolean = bySet.getValue(set).all { owned(it.id) > 0 }

    private fun build(): List<Card> {
        val list = ArrayList<Card>()
        fun add(id: String, name: String, set: CardSet, rarity: Rarity, art: CardArt, w: IntArray, flavour: String) {
            list.add(Card(id, name, set, rarity, art, statsFor(rarity, w), flavour, list.size + 1))
        }
        fun w(b: Int, p: Int, br: Int, h: Int) = intArrayOf(b, p, br, h)
        val C = CardSet.CHARLIE; val S = CardSet.BEN; val M = CardSet.MOMENTS; val P = CardSet.PRINTS
        val MD = CardSet.MATCHDAY; val K = CardSet.KALI; val CI = CardSet.CINEMA; val A = CardSet.ARCADE
        val B = Rarity.BLUE; val SI = Rarity.SILVER; val PU = Rarity.PURPLE; val O = Rarity.ORANGE

        // ---- Charlie Taff (the 3D renders) ----
        add("charlie_front", "Charlie Taff", C, B, cutout("taff_front", BLUE_BG), w(3, 2, 3, 3), "Ay up. Chat shit, get banged.")
        add("charlie_thinker", "The Thinker", C, B, cutout("taff_profile_right", DARK_BG), w(1, 1, 4, 1), "Calculating the best Red Bull flavour.")
        add("charlie_glare", "Matchday Glare", C, B, cutout("taff_profile_left", BLUE_BG), w(3, 2, 1, 3), "That ref has seen nothing.")
        add("charlie_smug", "Smug Charlie", C, SI, cutout("taff_three_quarter", GREEN_BG, 0xFF00FF88, 0.14f), w(3, 1, 4, 2), "The hacker face. Permanently on.")
        add("charlie_kit", "Kit Man Charlie", C, SI, cutout("taff_front", BLUE_BG, sticker = "🧣"), w(3, 2, 2, 3), "Scarf on. Banter on.")
        add("charlie_critic", "Charlie, Film Critic", C, SI, cutout("taff_three_quarter", RED_BG, sticker = "🎬"), w(3, 1, 4, 2), "Four stars. The font lost it one.")
        add("charlie_haircam", "Hair Cam", C, PU, cutout("taff_top", PURPLE_BG, sticker = "📸"), w(2, 1, 1, 6), "Top-down view of the legendary curls.")
        add("charlie_quiz", "The Taff", C, PU, cutout("taff_front", PURPLE_BG, sticker = "🎤"), w(3, 2, 5, 2), "Quiz-show chaser. Blames lag.")
        add("charlie_vardy", "Vardy Party Charlie", C, PU, cutout("taff_three_quarter", GOLD_BG, sticker = "🎉"), w(3, 3, 1, 5), "Jamie Vardy's having a party!")
        add("charlie_root", "Root Overclock Charlie", C, O, cutout("taff_front", GREEN_BG, 0xFF00FF66, 0.22f, "⚡"), w(3, 3, 5, 4), "sudo make me a legend.")
        add("charlie_5000", "Five Thousand To One", C, O, cutout("taff_three_quarter", GOLD_BG, sticker = "🏆"), w(4, 3, 4, 5), "Never forget. Never.")
        add("charlie_616", "Earth 616 Charlie", C, PU, cutout("taff_three_quarter", PURPLE_BG, sticker = "\uD83C\uDF0C"), w(3, 2, 4, 4), "I have no enemies. Only rivals who lose.")
        add("charlie_10k", "Ten Thousand Followers", C, O, cutout("taff_front", GOLD_BG, sticker = "\u2B50"), w(4, 2, 5, 5), "Ten thousand followers can't be wrong.")

        // ---- Ben (go-karts, AI, Brighton) ----
        add("ben_head", "Ben, Formal", S, B, cutout("ben_head", BLUE_BG), w(2, 2, 3, 2), "Dressed for the occasion. Judging yours.")
        add("ben_rival", "The Rival", S, B, photo("card_ben_portrait", RED_BG, fit = true), w(3, 2, 2, 2), "Brake late, win late.")
        add("ben_portrait", "Ben", S, SI, cutout("ben_front", DARK_BG), w(3, 2, 3, 2), "Seagulls, karts and a very confident chatbot.")
        add("ben_albion", "Up The Albion", S, SI, cutout("ben_front", BLUE_BG, sticker = "\uD83D\uDD35\u26AA"), w(4, 2, 2, 4), "Blue and white stripes. Sussex by the sea.")
        add("ben_racer", "Pole Position Ben", S, PU, cutout("ben_front", ORANGE_BG, sticker = "\uD83C\uDFCE\uFE0F"), w(2, 6, 2, 3), "Knows the track. Ignores the cones.")
        add("ben_ai", "Prompt Engineer Ben", S, PU, cutout("ben_front", GREEN_BG, 0xFF00FF88, 0.12f, "\uD83E\uDD16"), w(2, 1, 6, 3), "Ninety percent prompts. Ten percent hallucination.")
        add("ben_champion", "Chequered Flag Ben", S, O, cutout("ben_front", GOLD_BG, sticker = "\uD83C\uDFC1"), w(4, 5, 4, 5), "Pole, fastest lap and a Seagulls win. Perfect weekend.")

        add("ben_helmet", "Helmet Hair", S, B, icon("\u26D1\uFE0F", BLUE_BG), w(2, 4, 2, 3), "Safety first. Style second. Speed third.")
        add("ben_seagull", "Seagull", S, B, icon("\uD83D\uDD4A\uFE0F", BLUE_BG), w(3, 3, 1, 3), "Steals chips. Wins matches.")
        add("ben_prompt", "Perfect Prompt", S, B, icon("\u2328\uFE0F", GREEN_BG), w(1, 2, 5, 2), "Write it. Rewrite it. Blame the model.")
        add("ben_falmer", "Falmer Floodlights", S, SI, icon("\uD83C\uDFDF\uFE0F", BLUE_BG), w(2, 2, 2, 5), "Under the Downs. Louder than you'd think.")
        add("ben_pit", "Pit Stop", S, SI, icon("\uD83D\uDD27", ORANGE_BG), w(2, 5, 3, 2), "Two seconds. Four tyres. No excuses.")
        add("ben_hallucination", "Confident Hallucination", S, SI, icon("\uD83E\uDD16", PURPLE_BG), w(5, 1, 2, 3), "Sounds right. Is not right.")
        add("ben_mitoma", "Winger Worship", S, PU, icon("\uD83D\uDCA8", BLUE_BG), w(1, 6, 2, 4), "Beats three players, then thinks about it.")
        add("ben_apex", "Late Apex", S, PU, icon("\uD83C\uDFC1", GREEN_BG), w(2, 5, 4, 3), "Brake late. Turn in later. Win latest.")
        add("ben_europe", "European Away Day", S, O, icon("\uD83C\uDFC6", GOLD_BG), w(4, 3, 4, 6), "Seagulls abroad. Sussex by the sea, now in Europe.")

        // ---- Moments (photos, titled by scene) ----
        add("moment_night", "Night Out", M, B, photo("card_night_solo", DARK_BG, focusY = 0.35f), w(2, 2, 2, 3), "Golden hour. Suit game strong.")
        add("moment_fountain", "Fountain Selfie", M, SI, photo("card_night_fountain", TEAL_BG, fit = true), w(3, 2, 2, 4), "Water feature. Main character energy.")
        add("moment_squad", "Two Lads, One Fountain", M, PU, photo("card_night_duo", DARK_BG, focusY = 0.4f), w(3, 2, 2, 5), "The formal-night special.")
        add("moment_duo", "The Dynamic Duo", M, O, photo("card_duo_selfie", GOLD_BG, focusY = 0.4f), w(5, 2, 2, 6), "Two legends. One selfie. Zero chill.")

        // ---- Taff Prints (the 3D-printed busts and the Play With Taff! box) ----
        add("print_blue", "Taff Bust: Blue", P, B, cutout("card_bust_front_blue", DARK_BG), w(2, 1, 2, 3), "Pocket-sized Taff. Do not squish.")
        add("print_back", "Bust: Back Row", P, B, cutout("card_bust_back", DARK_BG), w(1, 1, 3, 1), "The view from behind. Lovely curls.")
        add("print_side", "Bust: Side Profile", P, B, cutout("card_bust_side", BLUE_BG), w(2, 1, 2, 2), "Best angle. Don't tell the others.")
        add("print_open", "Open Taff Up!", P, B, photo("card_box_open", DARK_BG), w(2, 2, 2, 3), "Lid up. Hype on.")
        add("print_silver", "Taff Bust: Silver", P, SI, cutout("card_bust_front_silver", DARK_BG), w(2, 1, 3, 3), "Shiny. Smug. Still a bust.")
        add("print_top", "Bust: Hair Cam", P, SI, cutout("card_bust_top", BLUE_BG), w(1, 1, 1, 4), "Printed in 0.2mm layers of pure curl.")
        add("print_play", "Play With Taff!", P, SI, photo("card_box_play", DARK_BG), w(3, 2, 2, 4), "The box that started it all.")
        add("print_ask", "What Taff Will You Get?", P, SI, photo("card_box_ask", DARK_BG), w(3, 1, 3, 3), "What Taff will YOU get to squish?")
        add("print_purple", "Taff Bust: Purple", P, PU, cutout("card_bust_front_purple", PURPLE_BG), w(3, 2, 3, 4), "Rare colourway. Proper collector's piece.")
        add("print_squish", "Squish With Taff", P, PU, photo("card_box_squish", PURPLE_BG), w(4, 2, 2, 5), "Squish responsibly.")
        add("print_colors", "4 Unique Colors!", P, PU, photo("card_box_colors", DARK_BG), w(2, 2, 5, 3), "Orange. Purple. Blue. Silver.")
        add("print_orange", "Taff Bust: Orange", P, O, cutout("card_bust_front_orange", ORANGE_BG), w(4, 3, 4, 5), "The legendary colourway. Chef's kiss.")

        // ---- Matchday ----
        add("md_foxes", "Fearless Foxes", MD, B, icon("🦊", BLUE_BG), w(3, 3, 1, 3), "Blue army. Blue army.")
        add("md_pizza", "Ranieri's Pizza", MD, B, icon("🍕", RED_BG), w(3, 1, 3, 2), "Clean sheet. Pizza time. Dilly ding.")
        add("md_scarf", "Blue Scarf", MD, B, icon("🧣", BLUE_BG), w(2, 1, 2, 3), "Wrapped twice. Worn always.")
        add("md_floodlights", "King Power Floodlights", MD, SI, icon("🏟️", DARK_BG), w(2, 2, 2, 4), "Ninety minutes of noise.")
        add("md_flare", "Stadium Flare", MD, SI, icon("🔥", RED_BG), w(2, 2, 1, 5), "Not allowed. Looks mint.")
        add("md_boot", "Golden Boot", MD, SI, icon("👟", GOLD_BG), w(1, 5, 1, 3), "Eleven in a row. Look it up.")
        add("md_knee", "The Knee Slide", MD, PU, icon("🏃", BLUE_BG), w(2, 5, 1, 5), "Grass stains are a small price.")
        add("md_5000", "5000-1 Ticket", MD, O, icon("🎟️", GOLD_BG), w(3, 3, 4, 6), "Written in the stars. And on a betting slip.")

        // ---- Kali ----
        add("kali_terminal", "Root Shell", K, B, icon("💻", GREEN_BG), w(1, 2, 5, 2), "root@taff:~#")
        add("kali_penguin", "Penguin Pal", K, B, icon("🐧", DARK_BG), w(3, 1, 3, 2), "Tux says hi.")
        add("kali_rm", "rm -rf boredom", K, B, icon("🧹", GREEN_BG), w(2, 3, 3, 2), "Permission granted. Boredom: deleted.")
        add("kali_nmap", "nmap --banter", K, SI, icon("📡", GREEN_BG), w(4, 1, 4, 1), "All ports open. All of them banter.")
        add("kali_visor", "Terminal Visor", K, SI, icon("🕶️", GREEN_BG), w(2, 1, 3, 4), "Glowing. Scanning. Smug.")
        add("kali_kernel", "Kernel Panic", K, SI, icon("💥", RED_BG), w(1, 3, 2, 4), "Calm down, kernel.")
        add("kali_sudo", "sudo", K, PU, icon("🔑", GREEN_BG), w(2, 2, 6, 2), "With great power comes great root.")
        add("kali_pill", "Red Pill", K, PU, icon("💊", RED_BG), w(2, 2, 5, 3), "Down the rabbit hole. Bring snacks.")

        // ---- Cinema ----
        add("cin_clapper", "Clapperboard", CI, B, icon("🎬", DARK_BG), w(2, 2, 2, 3), "Scene 5000. Take one.")
        add("cin_popcorn", "Popcorn Bucket", CI, B, icon("🍿", RED_BG), w(3, 1, 1, 3), "Sweet or salted? Both. Mixed.")
        add("cin_letterbox", "Letterbox Bars", CI, B, icon("📽️", DARK_BG), w(1, 1, 4, 2), "Scope. 2.39:1. Proper cinema.")
        add("cin_strip", "35mm Strip", CI, SI, icon("🎞️", GOLD_BG), w(1, 2, 4, 2), "Twenty-four lies a second.")
        add("cin_dolly", "Dolly Zoom", CI, SI, icon("🎥", PURPLE_BG), w(1, 3, 4, 2), "Vertigo. The film and the feeling.")
        add("cin_trailer", "In A World…", CI, PU, icon("🎙️", PURPLE_BG), w(4, 1, 2, 5), "One fox. One dream. One trailer voice.")
        add("cin_oscar", "Best Picture", CI, PU, icon("🎖️", GOLD_BG), w(2, 1, 6, 3), "And the winner is… Taff Pictures.")

        // ---- Arcade ----
        add("arc_8ball", "Taff's Oracle", A, B, icon("🎱", DARK_BG), w(2, 1, 3, 2), "Ask again later.")
        add("arc_essay", "Essay Deadline", A, B, icon("📝", RED_BG), w(1, 4, 2, 3), "Due in five minutes. Mash!")
        add("arc_buzzer", "The Buzzer", A, B, icon("🔔", GOLD_BG), w(2, 3, 2, 3), "Wrong! Clock's still ticking!")
        add("arc_voice", "Voice Lab Mic", A, B, icon("🗣️", PURPLE_BG), w(5, 1, 1, 3), "Make Taff say it.")
        add("arc_knight", "Foxes Gambit Knight", A, SI, icon("♞︎", BLUE_BG), w(1, 2, 6, 1), "L-shaped. Sneaky. Underrated.")
        add("arc_pen", "Penalty Spot", A, SI, icon("⚽", GREEN_BG), w(1, 3, 2, 4), "Chat shit, get saved.")
        add("arc_kart", "Ben's Kart", A, PU, icon("🏎️", GREEN_BG), w(2, 6, 2, 3), "Oil! Who directed this track?")
        add("arc_chase", "The Chase", A, PU, icon("⏱️", PURPLE_BG), w(3, 3, 5, 2), "Two clocks. One Taff.")

        return list
    }
}
