package com.charlietaff.mytalkingtaff.content

import com.charlietaff.mytalkingtaff.audio.Sfx
import com.charlietaff.mytalkingtaff.character.CharacterState
import kotlin.random.Random

/** Result of running one fake command in taff@kali. Purely cosmetic: nothing touches a network. */
data class TerminalOutput(
    val lines: List<String>,
    val state: CharacterState = CharacterState.HACKER_SMUG,
    val sfx: Sfx? = Sfx.CLACK,
    val speech: String? = null,
    val clear: Boolean = false,
    val stat: String? = null,
)

object Terminal {
    const val PROMPT = "taff@kali:~$ "

    val quickCommands = listOf(
        "nmap --banter",
        "ping kingpower.local",
        "sudo vardy --party",
        "neofetch",
        "cowsay up the foxes",
        "sudo apt update",
        "cat chants.txt",
        "fortune",
        "whoami",
        "help",
    )

    val motd = listOf(
        "Kali GNU/Linux Rolling (Fox Edition) — tty1",
        "Everything here is pretend. No packets were harmed.",
        "Type 'help' or tap a command below.",
        "",
    )

    fun run(raw: String, random: Random = Random.Default): TerminalOutput {
        val input = raw.trim()
        if (input.isEmpty()) return TerminalOutput(emptyList(), sfx = null)
        val parts = input.split(Regex("\\s+"))
        val sudo = parts[0] == "sudo"
        val cmd = if (sudo) parts.getOrElse(1) { "" } else parts[0]
        val args = parts.drop(if (sudo) 2 else 1)

        return when (cmd) {
            "help" -> TerminalOutput(
                listOf(
                    "Available commands:",
                    "  nmap --banter          scan the room for chat",
                    "  ping kingpower.local   check the stadium's still there",
                    "  sudo vardy --party     you know what this does",
                    "  neofetch               system info, Taff edition",
                    "  cowsay <text>          a cow, saying it",
                    "  sudo apt update        upgrade the banter",
                    "  cat chants.txt         the classics",
                    "  fortune                ask the oracle",
                    "  whoami | uname -a | ls | date | clear | exit",
                ),
                state = CharacterState.IDLE,
            )
            "nmap" -> TerminalOutput(
                listOf(
                    "Starting Nmap 7.95 ( banter edition ) at ${clock()}",
                    "Nmap scan report for living-room.local (127.0.0.1)",
                    "PORT      STATE  SERVICE",
                    "22/tcp    open   ssh-chat",
                    "80/tcp    open   http-banter",
                    "443/tcp   open   https-wind-ups",
                    "1516/tcp  open   premier-league-champions",
                    "5000/tcp  open   odds-to-one",
                    "6969/tcp  closed spurs-trophy-cabinet",
                    "Nmap done: 1 IP address (1 host up), banter level: ELITE",
                ),
                speech = "Scan complete. Banter ports wide open. Spurs trophy cabinet: closed, as usual.",
                stat = "terminal",
            )
            "ping" -> {
                val host = args.firstOrNull() ?: "kingpower.local"
                val lines = mutableListOf("PING $host (10.15.20.16) 56(84) bytes of data.")
                repeat(4) { i ->
                    val ms = 9 + random.nextInt(30)
                    lines += "64 bytes from $host: icmp_seq=${i + 1} ttl=64 time=$ms ms  (crowd: ${listOf("roaring", "singing", "bouncing", "booing the ref").random(random)})"
                }
                lines += "--- $host ping statistics ---"
                lines += "4 packets transmitted, 4 received, 0% packet loss. Fortress intact."
                TerminalOutput(lines, state = CharacterState.HYPED, sfx = Sfx.BEEP, speech = "King Power's up. Ninety minutes of noise, zero packet loss.", stat = "terminal")
            }
            "vardy" -> if (sudo && args.contains("--party")) {
                TerminalOutput(
                    listOf(
                        "[sudo] password for taff: ********",
                        "Loading module: knee_slide.ko ... OK",
                        "Loading module: corner_flag.ko ... OK",
                        "",
                        "   \\o/   JAMIE VARDY'S HAVING A PARTY",
                        "    |    ===========================",
                        "   / \\   bring your scarf, bring your mates",
                        "",
                        "Party started (pid ${1000 + random.nextInt(8999)}). Neighbours notified.",
                    ),
                    state = CharacterState.CELEBRATING,
                    sfx = Sfx.HORN,
                    speech = TaffLines.pick(TaffLines.vardyParty, random),
                    stat = "vardy_party",
                )
            } else {
                TerminalOutput(listOf("vardy: permission denied. Parties need sudo, mate."), state = CharacterState.ANNOYED, sfx = Sfx.BUZZER)
            }
            "neofetch" -> TerminalOutput(
                listOf(
                    "      /\\_/\\        taff@kali",
                    "     ( o.o )       ---------",
                    "      > ^ <        OS: Kali GNU/Linux Fox Edition",
                    "     /     \\       Host: King Power Stadium",
                    "    (  | |  )      Kernel: 5000.1-vardy",
                    "     \\_|_|_/       Uptime: since 2016, never rebooted",
                    "                   Shell: bash (banter-enabled)",
                    "                   Packages: 1516 (dpkg), 9 (vardy goals in a row... 11 actually)",
                    "                   CPU: Red Bull x8 @ 5.0GHz",
                    "                   Memory: every Vardy goal / infinite",
                ),
                state = CharacterState.HACKER_SMUG,
                speech = "Look at that spec. Uptime since twenty sixteen.",
                stat = "terminal",
            )
            "cowsay" -> {
                val text = args.joinToString(" ").ifBlank { "moo, up the foxes" }
                val bar = "-".repeat(text.length + 2)
                TerminalOutput(
                    listOf(
                        " _$bar".replace('-', '_'),
                        "< $text >",
                        " $bar",
                        "        \\   ^__^",
                        "         \\  (oo)\\_______",
                        "            (__)\\       )\\/\\",
                        "                ||----w |",
                        "                ||     ||",
                    ),
                    state = CharacterState.TALKING,
                    speech = "The cow says: $text",
                    stat = "terminal",
                )
            }
            "apt", "apt-get" -> if (sudo) {
                TerminalOutput(
                    listOf(
                        "Hit:1 http://http.kali.org/kali kali-rolling InRelease",
                        "Get:2 http://banter.local/foxes main Packages [5,000 kB]",
                        "Get:3 http://banter.local/foxes chants Translation-en [1,516 kB]",
                        "Reading package lists... Done",
                        "42 packages can be upgraded. Mostly chants.",
                    ),
                    state = CharacterState.HYPED,
                    sfx = Sfx.CHIME,
                    speech = TaffLines.pick(TaffLines.aptUpdate, random),
                    stat = "apt",
                )
            } else {
                TerminalOutput(listOf("E: Could not open lock file - are you root? (Spoiler: no.)"), state = CharacterState.ANNOYED, sfx = Sfx.BUZZER)
            }
            "cat" -> if (args.firstOrNull() == "chants.txt") {
                TerminalOutput(
                    listOf(
                        "# chants.txt",
                        "1. Jamie Vardy's having a party",
                        "2. We are top of the league, say we are top of the league",
                        "3. Chat shit, get banged",
                        "4. Dilly ding, dilly dong",
                        "5. Five thousand to one (spoken, never sung, always wept)",
                    ),
                    state = CharacterState.CELEBRATING,
                    sfx = Sfx.CHEER,
                    speech = "We are top of the league! Say we are top of the league!",
                    stat = "terminal",
                )
            } else {
                TerminalOutput(listOf("cat: ${args.firstOrNull() ?: ""}: No such file or directory"), state = CharacterState.ANNOYED, sfx = Sfx.BUZZER)
            }
            "ls" -> TerminalOutput(
                listOf("chants.txt  exploits_for_fun_only/  vardy_goals.csv  ranieri_pizza_receipts/  definitely_not_homework/"),
                state = CharacterState.IDLE,
            )
            "fortune" -> {
                val p = Oracle.reveal("fortune", random)
                TerminalOutput(listOf("./8ball.sh --quick", p.text), state = CharacterState.THINKING, sfx = Sfx.GLITCH, speech = p.text, stat = "terminal")
            }
            "whoami" -> TerminalOutput(listOf(if (sudo) "root" else "taff  (Leicester till I die, root till I log out)"), state = CharacterState.HACKER_SMUG)
            "uname" -> TerminalOutput(listOf("Linux kali 5000.1-vardy #1516 SMP PREEMPT_DYNAMIC Foxes x86_64 GNU/Linux"), state = CharacterState.HACKER_SMUG)
            "date" -> TerminalOutput(listOf("${clock()} — still not over 2016."), state = CharacterState.IDLE)
            "clear" -> TerminalOutput(emptyList(), clear = true, sfx = null, state = CharacterState.IDLE)
            "exit", "logout" -> TerminalOutput(listOf("logout", "Nice try. You can never leave the Den."), state = CharacterState.ANNOYED, sfx = Sfx.BUZZER, speech = "You can check out any time you like, but you can never leave.")
            "rm" -> TerminalOutput(listOf("rm: refusing to remove '/': this is a family-friendly fox den"), state = CharacterState.ANNOYED, sfx = Sfx.BUZZER, speech = "Absolutely not. Nice try.")
            else -> TerminalOutput(
                listOf("bash: $cmd: command not found. Chat shit, get banged."),
                state = CharacterState.ANNOYED,
                sfx = Sfx.BUZZER,
            )
        }
    }

    private fun clock(): String =
        java.text.SimpleDateFormat("EEE dd MMM yyyy HH:mm", java.util.Locale.UK).format(java.util.Date())
}

/** Soundboard: one-tap lines and effects. */
data class SoundboardPad(val label: String, val sfx: Sfx?, val speech: String?, val state: CharacterState)

object Soundboard {
    val pads = listOf(
        SoundboardPad("Chat Shit,\nGet Banged", Sfx.HORN, "Chat shit, get banged!", CharacterState.CELEBRATING),
        SoundboardPad("Stadium\nHorn", Sfx.HORN, null, CharacterState.HYPED),
        SoundboardPad("Crowd\nCheer", Sfx.CHEER, null, CharacterState.CELEBRATING),
        SoundboardPad("Keyboard\nClacks", Sfx.CLACK_BURST, null, CharacterState.HACKER_SMUG),
        SoundboardPad("Error\nBuzzer", Sfx.BUZZER, "Segmentation fault. Core dumped.", CharacterState.ANNOYED),
        SoundboardPad("Ref's\nWhistle", Sfx.WHISTLE, null, CharacterState.THINKING),
        SoundboardPad("5000\nto 1", Sfx.CHIME, "Five thousand to one. Never forget.", CharacterState.CELEBRATING),
        SoundboardPad("Dilly\nDing", Sfx.CHIME, "Dilly ding, dilly dong!", CharacterState.TALKING),
        SoundboardPad("Top of\nthe League", Sfx.CHEER, "We are top of the league! Say we are top of the league!", CharacterState.CELEBRATING),
        SoundboardPad("Access\nGranted", Sfx.GLITCH, "Access granted. Welcome, root.", CharacterState.HACKER_SMUG),
        SoundboardPad("Access\nDenied", Sfx.BUZZER, "Access denied. Chat shit, get banged.", CharacterState.ANNOYED),
        SoundboardPad("Vardy\nParty", Sfx.HORN, "Jamie Vardy's having a party!", CharacterState.CELEBRATING),
    )
}
