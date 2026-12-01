package com.charlietaff.mytalkingtaff.quiz

import kotlin.random.Random

enum class QuizCategory(val label: String, val emoji: String) {
    CINEMA("Cinema & Film", "🎬"),
    FOOTBALL("Leicester & Football", "⚽"),
    TECH("Tech & Kali Lore", "🖥️"),
    BRAIN("Brainteasers", "🧠"),
    KARTS("Go-karts & Racing", "🏎️"),
    AI("AI & Machines", "🤖"),
    BRIGHTON("Brighton & the Albion", "🔵"),
    ;

    companion object {
        /** Charlie's show. */
        val CHARLIE: Set<QuizCategory> = setOf(CINEMA, FOOTBALL, TECH, BRAIN)
        /** Ben's show: karts, AI and the Seagulls, with a few brainteasers to keep it fair. */
        val BEN: Set<QuizCategory> = setOf(KARTS, AI, BRIGHTON, BRAIN)
    }
}

/** [answers] holds the correct answer first; options are shuffled when the question is asked. */
data class Question(
    val id: String,
    val category: QuizCategory,
    val text: String,
    val answers: List<String>,
    val difficulty: Int,
) {
    val correct: String get() = answers[0]
}

data class AskedQuestion(val question: Question, val options: List<String>, val correctIndex: Int) {
    fun isCorrect(index: Int) = index == correctIndex
}

/** Fully offline question bank. Three options each; correct answer listed first. */
object QuizBank {
    private fun q(cat: QuizCategory, n: Int, d: Int, text: String, vararg answers: String) =
        Question("${cat.name.lowercase()}_$n", cat, text, answers.toList(), d)

    private val C = QuizCategory.CINEMA
    private val F = QuizCategory.FOOTBALL
    private val T = QuizCategory.TECH
    private val B = QuizCategory.BRAIN
    private val K = QuizCategory.KARTS
    private val A = QuizCategory.AI
    private val G = QuizCategory.BRIGHTON

    val all: List<Question> = listOf(
        // ---------------- Cinema & Film ----------------
        q(C, 1, 1, "Who directed Jaws (1975)?", "Steven Spielberg", "George Lucas", "Ridley Scott"),
        q(C, 2, 2, "Which film features the line \"Here's looking at you, kid\"?", "Casablanca", "Gone with the Wind", "Citizen Kane"),
        q(C, 3, 1, "Christopher Nolan's dream-heist film is called…", "Inception", "Tenet", "Memento"),
        q(C, 4, 1, "Who directed Pulp Fiction?", "Quentin Tarantino", "Martin Scorsese", "Guy Ritchie"),
        q(C, 5, 1, "In The Matrix, which pill does Neo take?", "The red pill", "The blue pill", "The green pill"),
        q(C, 6, 2, "What is the hotel called in The Shining?", "The Overlook Hotel", "The Bates Motel", "The Grand Budapest"),
        q(C, 7, 2, "Who directed 2001: A Space Odyssey?", "Stanley Kubrick", "Ridley Scott", "Andrei Tarkovsky"),
        q(C, 8, 2, "A \"Dutch angle\" shot is one where the camera is…", "Tilted on its axis", "Placed directly overhead", "Moving on rails"),
        q(C, 9, 3, "Which Hitchcock film made the \"dolly zoom\" famous?", "Vertigo", "Psycho", "The Birds"),
        q(C, 10, 3, "Which film won the very first Academy Award for Best Picture?", "Wings", "Sunrise", "Metropolis"),
        q(C, 11, 1, "Who says \"I'll be back\"?", "The Terminator", "RoboCop", "John McClane"),
        q(C, 12, 2, "Who directed Parasite (2019)?", "Bong Joon-ho", "Park Chan-wook", "Hirokazu Kore-eda"),
        q(C, 13, 2, "In Citizen Kane, what is \"Rosebud\"?", "A sled", "A horse", "A lost love"),
        q(C, 14, 2, "Which Guy Ritchie film is narrated by a character called Turkish?", "Snatch", "Lock, Stock and Two Smoking Barrels", "RocknRolla"),
        q(C, 15, 1, "Who composed the Star Wars score?", "John Williams", "Hans Zimmer", "Ennio Morricone"),
        q(C, 16, 2, "Who composed the score for Inception?", "Hans Zimmer", "John Williams", "Howard Shore"),
        q(C, 17, 2, "Who directed Fight Club?", "David Fincher", "Danny Boyle", "Darren Aronofsky"),
        q(C, 18, 1, "In Back to the Future, what speed must the DeLorean hit?", "88 mph", "99 mph", "77 mph"),
        q(C, 19, 3, "The \"180-degree rule\" is about keeping…", "Characters on consistent sides of the frame", "Every shot under 180 seconds", "The camera perfectly level"),
        q(C, 20, 2, "Hill Valley is the town in which film?", "Back to the Future", "Gremlins", "E.T."),
        q(C, 21, 2, "Who directed Trainspotting (1996)?", "Danny Boyle", "Guy Ritchie", "Ken Loach"),
        q(C, 22, 1, "Which film features the computer HAL 9000?", "2001: A Space Odyssey", "Alien", "Blade Runner"),
        q(C, 23, 3, "What is the spaceship called in Alien (1979)?", "Nostromo", "Sulaco", "Prometheus"),
        q(C, 24, 2, "Blade Runner (1982) is set in which city?", "Los Angeles", "New York", "Tokyo"),
        q(C, 25, 1, "In The Wizard of Oz (1939), Dorothy's slippers are made of…", "Rubies", "Silver", "Glass"),
        q(C, 26, 2, "\"In space no one can hear you scream\" was the tagline for…", "Alien", "Gravity", "Event Horizon"),
        q(C, 27, 3, "Jurassic Park's park is on which island?", "Isla Nublar", "Isla Sorna", "Skull Island"),
        q(C, 28, 1, "Who played the Joker in The Dark Knight (2008)?", "Heath Ledger", "Joaquin Phoenix", "Jared Leto"),
        q(C, 29, 2, "In film-speak, a \"MacGuffin\" is…", "An object that drives the plot", "A type of camera lens", "The final twist"),
        q(C, 30, 2, "Which Wes Anderson film follows a hotel concierge?", "The Grand Budapest Hotel", "The Royal Tenenbaums", "Moonrise Kingdom"),

        // ---------------- Leicester & Football ----------------
        q(F, 1, 1, "Which season did Leicester City win the Premier League?", "2015/16", "2014/15", "2016/17"),
        q(F, 2, 1, "Who managed Leicester to the Premier League title?", "Claudio Ranieri", "Brendan Rodgers", "Nigel Pearson"),
        q(F, 3, 2, "Vardy set a Premier League record by scoring in how many consecutive games?", "11", "9", "13"),
        q(F, 4, 1, "What is Leicester City's home ground?", "King Power Stadium", "Filbert Street", "City Ground"),
        q(F, 5, 1, "What is Leicester City's nickname?", "The Foxes", "The Owls", "The Rams"),
        q(F, 6, 2, "Before Leicester, Jamie Vardy played for which non-league club?", "Fleetwood Town", "Burton Albion", "Barnet"),
        q(F, 7, 1, "Leicester's pre-season odds to win the 2015/16 title were…", "5000-1", "500-1", "1000-1"),
        q(F, 8, 2, "Which Leicester player won the 2016 PFA Players' Player of the Year?", "Riyad Mahrez", "Jamie Vardy", "N'Golo Kanté"),
        q(F, 9, 2, "In which year did Leicester win the FA Cup?", "2021", "2019", "2016"),
        q(F, 10, 2, "Who scored the winner in the 2021 FA Cup final for Leicester?", "Youri Tielemans", "Jamie Vardy", "Kelechi Iheanacho"),
        q(F, 11, 1, "Leicester's goalkeeper in the title-winning season was…", "Kasper Schmeichel", "Peter Schmeichel", "Jordan Pickford"),
        q(F, 12, 1, "Which club plays at the City Ground?", "Nottingham Forest", "Derby County", "Notts County"),
        q(F, 13, 1, "How many players does each team have on the pitch?", "11", "10", "12"),
        q(F, 14, 1, "Which country hosted the 2018 FIFA World Cup?", "Russia", "Qatar", "Brazil"),
        q(F, 15, 1, "A hat-trick is how many goals by one player in a match?", "3", "2", "4"),
        q(F, 16, 1, "Who won the 2022 World Cup?", "Argentina", "France", "Brazil"),
        q(F, 17, 1, "How long is a standard match, excluding stoppage time?", "90 minutes", "80 minutes", "100 minutes"),
        q(F, 18, 1, "Which English club is nicknamed \"The Gunners\"?", "Arsenal", "West Ham", "Chelsea"),
        q(F, 19, 1, "Finish the chant: \"Jamie Vardy's having a…\"", "Party", "Laugh", "Barbecue"),
        q(F, 20, 2, "In which year was the Premier League founded?", "1992", "1988", "1996"),
        q(F, 21, 2, "Who was Leicester's captain in the 2015/16 title season?", "Wes Morgan", "Danny Drinkwater", "Robert Huth"),
        q(F, 22, 2, "N'Golo Kanté left Leicester in 2016 to join…", "Chelsea", "PSG", "Arsenal"),
        q(F, 23, 1, "What does VAR stand for?", "Video Assistant Referee", "Video Automatic Review", "Visual Action Replay"),
        q(F, 24, 1, "Which card means a player is sent off?", "Red", "Yellow", "Blue"),
        q(F, 25, 3, "Leicester legend Gary Lineker won the Golden Boot at which World Cup?", "1986", "1990", "1982"),

        // ---------------- Tech & Kali lore ----------------
        q(T, 1, 1, "Kali Linux is based on which distribution?", "Debian", "Arch", "Fedora"),
        q(T, 2, 1, "Which command lists the files in a directory?", "ls", "cd", "pwd"),
        q(T, 3, 1, "What does sudo let you do?", "Run a command as another user, usually root", "Shut the system down", "Undo the last command"),
        q(T, 4, 1, "What does pwd print?", "The current working directory", "Your password", "Running processes"),
        q(T, 5, 1, "What is the Linux superuser account called?", "root", "admin", "sys"),
        q(T, 6, 2, "Which command changes a file's permissions?", "chmod", "chown", "chgrp"),
        q(T, 7, 1, "Who created the Linux kernel?", "Linus Torvalds", "Richard Stallman", "Ken Thompson"),
        q(T, 8, 1, "What does grep do?", "Searches text for patterns", "Compresses files", "Changes directory"),
        q(T, 9, 2, "Which company maintains Kali Linux?", "OffSec (Offensive Security)", "Canonical", "Red Hat"),
        q(T, 10, 1, "What is the default port for HTTPS?", "443", "80", "8080"),
        q(T, 11, 1, "What is the default port for SSH?", "22", "21", "23"),
        q(T, 12, 1, "What is nmap mainly used for?", "Scanning networks and ports", "Editing text", "Managing packages"),
        q(T, 13, 2, "chmod 755 gives the file's owner…", "Read, write and execute", "Read only", "Read and write only"),
        q(T, 14, 1, "Which package tool do Kali and Debian use?", "apt", "pacman", "dnf"),
        q(T, 15, 2, "What does rm -r do?", "Removes a directory and its contents", "Renames a file", "Restores a deleted file"),
        q(T, 16, 3, "Since release 2020.4, Kali's default shell is…", "zsh", "bash", "fish"),
        q(T, 17, 1, "What does CPU stand for?", "Central Processing Unit", "Computer Power Unit", "Core Processing Utility"),
        q(T, 18, 1, "How many bits are in a byte?", "8", "4", "16"),
        q(T, 19, 1, "What is 127.0.0.1?", "Localhost, your own machine", "The default router", "A public DNS server"),
        q(T, 20, 2, "Which symbol pipes one command's output into another?", "|", ">", "&"),
        q(T, 21, 1, "What does cat do?", "Prints a file's contents", "Copies a file", "Creates a folder"),
        q(T, 22, 1, "Tux the penguin is the mascot of…", "Linux", "FreeBSD", "Windows"),
        q(T, 23, 2, "What does man ls show you?", "The manual page for ls", "Who is logged in", "Hidden files"),
        q(T, 24, 1, "What does HTML stand for?", "HyperText Markup Language", "High Tech Modern Language", "Hyperlink Text Making Language"),
        q(T, 25, 2, "What is binary 1010 in decimal?", "10", "12", "8"),

        // ---------------- Go-karts & Racing (Ben) ----------------
        q(K, 1, 1, "How many wheels does a standard go-kart have?", "4", "3", "6"),
        q(K, 2, 1, "What does the chequered flag signal?", "The end of the race", "A hazard ahead", "The pit lane is open"),
        q(K, 3, 1, "What does a yellow flag mean on track?", "Caution, hazard ahead", "Race over", "Let a faster car through"),
        q(K, 4, 2, "Which Nintendo racing series has a track called Rainbow Road?", "Mario Kart", "F-Zero Grand Prix", "Pokémon Racers"),
        q(K, 5, 2, "Racing \"slick\" tyres have no…", "Tread pattern", "Rubber", "Air"),
        q(K, 6, 2, "In a corner, the \"apex\" is the point…", "Closest to the inside of the bend", "Where you brake hardest", "At the pit entrance"),
        q(K, 7, 2, "Which British driver won his first F1 title with McLaren in 2008?", "Lewis Hamilton", "Jenson Button", "Nigel Mansell"),
        q(K, 8, 2, "A blue flag tells a driver to…", "Let a faster car past", "Stop in the pits", "Slow for an accident"),
        q(K, 9, 3, "Which circuit hosts the British Grand Prix?", "Silverstone", "Brands Hatch", "Donington Park"),
        q(K, 10, 3, "What does DRS stand for in Formula 1?", "Drag Reduction System", "Direct Race Speed", "Dynamic Rear Spoiler"),
        q(K, 11, 3, "How many points does an F1 race winner score today?", "25", "10", "15"),
        q(K, 12, 3, "For a wide corner, which way do racers usually enter to get the best line?", "From the outside", "From the inside", "Straight down the middle"),

        q(K, 13, 1, "What does a red flag mean in motorsport?", "The session is stopped", "The race has finished", "The pit lane is open"),
        q(K, 14, 1, "Which tiny country hosts a famous street-circuit Grand Prix?", "Monaco", "Luxembourg", "Malta"),
        q(K, 15, 1, "Which F1 team has a prancing horse badge?", "Ferrari", "Lamborghini", "Porsche"),
        q(K, 16, 1, "Where do cars line up before a race starts?", "The grid", "The paddock", "The pit wall"),
        q(K, 17, 1, "What is a pit stop mainly for?", "Changing tyres and servicing the car", "Resting the driver", "Judging the race"),
        q(K, 18, 2, "A \"chicane\" is a…", "Tight S-bend in the track", "Type of tyre", "Safety car"),
        q(K, 19, 2, "Most go-karts have what kind of suspension?", "None", "Air suspension", "Hydraulic suspension"),
        q(K, 20, 2, "Which German won seven F1 titles, five of them with Ferrari?", "Michael Schumacher", "Sebastian Vettel", "Nico Rosberg"),
        q(K, 21, 2, "What does the safety car do in a race?", "Leads the field slowly while a hazard is cleared", "Wins the race", "Takes drivers to the pits"),
        q(K, 22, 2, "Which Italian circuit is nicknamed the Temple of Speed?", "Monza", "Silverstone", "Spa-Francorchamps"),

        // ---------------- AI & Machines (Ben) ----------------
        q(A, 1, 1, "What does AI stand for?", "Artificial Intelligence", "Automated Input", "Advanced Internet"),
        q(A, 2, 1, "What is a \"prompt\"?", "The text you give an AI to respond to", "A type of computer chip", "A phone battery"),
        q(A, 3, 1, "When an AI confidently makes something up, it's called a…", "Hallucination", "Reboot", "Overclock"),
        q(A, 4, 1, "Which company makes the Claude AI models?", "Anthropic", "Netflix", "Spotify"),
        q(A, 5, 2, "Which board game did AlphaGo beat world champion Lee Sedol at in 2016?", "Go", "Chess", "Monopoly"),
        q(A, 6, 2, "Which computer beat chess champion Garry Kasparov in 1997?", "Deep Blue", "HAL 9000", "Skynet"),
        q(A, 7, 2, "A neural network is loosely inspired by…", "The brain", "A spider's web", "A road map"),
        q(A, 8, 2, "In AI, \"training data\" is…", "The examples a model learns from", "A model's password", "A cheat sheet for users"),
        q(A, 9, 2, "Who proposed the famous \"Turing test\"?", "Alan Turing", "Ada Lovelace", "Tim Berners-Lee"),
        q(A, 10, 3, "What does GPT stand for in ChatGPT?", "Generative Pre-trained Transformer", "General Purpose Terminal", "Great Python Tool"),
        q(A, 11, 3, "In language models, a \"token\" is roughly…", "A chunk of a word", "A coin", "A password"),
        q(A, 12, 3, "A chatbot's \"context window\" is how much…", "Text it can consider at once", "Screen it can show", "Power it uses"),

        q(A, 13, 1, "What is machine learning?", "Computers learning patterns from data", "Typing faster", "Repairing machines"),
        q(A, 14, 1, "Which voice assistant is made by Apple?", "Siri", "Alexa", "Cortana"),
        q(A, 15, 1, "Which voice assistant is made by Amazon?", "Alexa", "Siri", "Bixby"),
        q(A, 16, 1, "A robot built to look like a human is called…", "Humanoid", "Hyperlink", "Hypervisor"),
        q(A, 17, 1, "A step-by-step set of instructions for a computer is an…", "Algorithm", "Browser", "Cookie"),
        q(A, 18, 1, "What is a chatbot?", "A program you hold a conversation with", "A cooking robot", "A tiny keyboard"),
        q(A, 19, 1, "What does CPU stand for?", "Central Processing Unit", "Computer Power Unit", "Core Program Utility"),
        q(A, 20, 2, "Which language is most used for machine learning?", "Python", "CSS", "HTML"),
        q(A, 21, 2, "What does LLM stand for?", "Large Language Model", "Long Learning Machine", "Light Logic Module"),
        q(A, 22, 3, "Many self-driving cars use LIDAR, which measures distance using…", "Laser light", "Sound", "Magnets"),
        q(A, 23, 3, "GPUs are popular for AI because they…", "Do many calculations in parallel", "Are cheap", "Never get hot"),

        // ---------------- Brighton & the Albion (Ben) ----------------
        q(G, 1, 1, "What is Brighton & Hove Albion's nickname?", "The Seagulls", "The Foxes", "The Magpies"),
        q(G, 2, 1, "What colours is Brighton's famous home shirt?", "Blue and white stripes", "Red and white", "Yellow and green"),
        q(G, 3, 1, "Brighton is on which coast of England?", "The south coast", "The north coast", "The east coast"),
        q(G, 4, 2, "Brighton's stadium, the Amex, is in which village?", "Falmer", "Hove", "Lewes"),
        q(G, 5, 2, "Which famous seaside landmark is a pier in Brighton?", "Palace Pier", "Blackpool Tower", "The Spinnaker"),
        q(G, 6, 2, "Brighton's first Premier League season was…", "2017–18", "1992–93", "2009–10"),
        q(G, 7, 2, "In 2023, Brighton reached the semi-finals of which cup?", "The FA Cup", "The League Cup", "The Europa League"),
        q(G, 8, 3, "Which Japanese winger starred for Brighton from 2021?", "Kaoru Mitoma", "Shinji Kagawa", "Takumi Minamino"),
        q(G, 9, 3, "Brighton finished a record 6th in the Premier League in which season?", "2022–23", "2018–19", "2020–21"),
        q(G, 10, 3, "Which manager led Brighton to the Europa League in 2023?", "Roberto De Zerbi", "Graham Potter", "Chris Hughton"),

        q(G, 11, 1, "What number does a goalkeeper usually wear?", "1", "9", "7"),
        q(G, 12, 1, "Brighton's beach is mostly covered in…", "Pebbles", "Fine golden sand", "Rocks and moss"),
        q(G, 13, 1, "Brighton Pride celebrates which community?", "The LGBTQ+ community", "Football fans", "Street food"),
        q(G, 14, 2, "Brighton & Hove Albion were founded in which year?", "1901", "1881", "1923"),
        q(G, 15, 2, "Brighton's Royal Pavilion was originally built as…", "A seaside royal residence", "A castle fortress", "A railway station"),
        q(G, 16, 2, "The annual veteran car run from London ends in which town?", "Brighton", "Bournemouth", "Blackpool"),
        q(G, 17, 2, "Brighton's local derby rivals, in the M23 derby, are…", "Crystal Palace", "Arsenal", "Southampton"),
        q(G, 18, 2, "What is Brighton's club mascot?", "Gully the Seagull", "Filbert Fox", "Captain Blue"),
        q(G, 19, 3, "Which manager took Brighton up to the Premier League in 2017?", "Chris Hughton", "Graham Potter", "Gus Poyet"),
        q(G, 20, 3, "Which manager left Brighton for Chelsea in 2022?", "Graham Potter", "Roberto De Zerbi", "Chris Hughton"),
        q(G, 21, 3, "Brighton moved into the Falmer stadium in which year?", "2011", "1997", "2005"),
        q(G, 22, 3, "How many players is a football team allowed on the pitch?", "11", "9", "10"),

        // ---------------- Brainteasers ----------------
        q(B, 1, 1, "What is 7 × 8?", "56", "54", "64"),
        q(B, 2, 1, "How many sides does a hexagon have?", "6", "8", "5"),
        q(B, 3, 1, "Which planet is closest to the Sun?", "Mercury", "Venus", "Mars"),
        q(B, 4, 1, "What comes next: 2, 4, 8, 16, …?", "32", "24", "30"),
        q(B, 5, 2, "You overtake the person in 2nd place. What place are you in?", "2nd", "1st", "3rd"),
        q(B, 6, 1, "How many minutes are there in 3 hours?", "180", "120", "300"),
        q(B, 7, 2, "What is the capital of Australia?", "Canberra", "Sydney", "Melbourne"),
        q(B, 8, 2, "What is 15% of 200?", "30", "15", "20"),
        q(B, 9, 1, "Which is heavier: a kilo of feathers or a kilo of bricks?", "They weigh the same", "The bricks", "The feathers"),
        q(B, 10, 1, "How many days are in a leap year?", "366", "365", "364"),
        q(B, 11, 1, "What is the square root of 144?", "12", "14", "11"),
        q(B, 12, 2, "Which word is an anagram of LISTEN?", "SILENT", "LISTED", "STOLEN"),
        q(B, 13, 3, "A bat and ball cost £1.10. The bat costs £1 more than the ball. How much is the ball?", "5p", "10p", "1p"),
        q(B, 14, 1, "How many continents are there in the usual seven-continent model?", "7", "6", "5"),
        q(B, 15, 1, "What is the largest ocean on Earth?", "Pacific", "Atlantic", "Indian"),
        q(B, 16, 2, "What comes next: 1, 1, 2, 3, 5, 8, …?", "13", "11", "12"),
        q(B, 17, 1, "How many seconds are in an hour?", "3600", "6000", "360"),
        q(B, 18, 2, "What is 50 in Roman numerals?", "L", "C", "D"),
        q(B, 19, 1, "What is 9 squared?", "81", "72", "99"),
        q(B, 20, 2, "A train leaves at 14:45 and the trip takes 50 minutes. When does it arrive?", "15:35", "15:25", "15:45"),
        q(B, 21, 1, "At sea level, water boils at how many °C?", "100", "90", "120"),
        q(B, 22, 2, "What is the chemical symbol for gold?", "Au", "Ag", "Gd"),
        q(B, 23, 1, "How many legs does a spider have?", "8", "6", "10"),
        q(B, 24, 1, "What is half of a quarter?", "An eighth", "A sixth", "A third"),
        q(B, 25, 2, "How many hours are there in a week?", "168", "148", "172"),
    )

    fun byCategory(cat: QuizCategory): List<Question> = all.filter { it.category == cat }
}

/**
 * Deals questions without repeats until the pool runs out, then reshuffles. Difficulty
 * "ramps" by preferring questions at or below [maxDifficulty].
 */
class QuestionDeck(
    private val random: Random = Random.Default,
    private val categories: Set<QuizCategory> = QuizCategory.CHARLIE,
) {
    private val used = HashSet<String>()

    fun next(maxDifficulty: Int = 3): AskedQuestion {
        val pool = QuizBank.all.filter { it.category in categories }
        var candidates = pool.filter { it.id !in used && it.difficulty <= maxDifficulty }
        if (candidates.isEmpty()) candidates = pool.filter { it.id !in used }
        if (candidates.isEmpty()) {
            used.clear()
            candidates = pool.filter { it.difficulty <= maxDifficulty }.ifEmpty { pool }
        }
        val q = candidates[random.nextInt(candidates.size)]
        used += q.id
        val options = q.answers.shuffled(random)
        return AskedQuestion(q, options, options.indexOf(q.correct))
    }
}
