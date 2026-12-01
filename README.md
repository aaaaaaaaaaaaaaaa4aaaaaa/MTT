# My Talking Taff

An offline Android toy/game starring **Charlie Taff**: a Leicester City diehard who lives in a (strictly pretend) Kali Linux root shell, will not shut up about Jamie Vardy and 2015/16, and has a film opinion for every occasion.

Kotlin, Jetpack Compose with Canvas rendering. Everything works offline; the only network call reads Charlie's public Letterboxd feed. Each push to GitHub builds an installable APK (see [Getting the APK](#getting-the-apk)).

## Features

| Mode | What it does |
|---|---|
| **Command Den** (home) | Charlie stands in a room you pick: King Power Blue Lounge, Kali Bunker, 2015/16 Trophy Room or Matchday Pub. Tap his head, body or "boots". Swipe sideways to spin him between his 3D angles, swipe up to launch him, long-press for **Root Overclock**. He talks through TextToSpeech with live subtitles. There are three meters (Vardy Hype, Root Uptime, Matchday Banter), feeding (Red Bull, espresso, `sudo apt update`), a daily check-in and an optional Talking-Tom style **talk-back** mode that uses the mic. |
| **Foxes Gambit** (chess) | Full rules: castling, en passant, promotion, check, mate, stalemate, threefold repetition, the fifty-move rule and insufficient material. It also has a SAN move log, captured-piece bars, an eval bar, undo, board flip and a choice of colour. Four AI tiers: Sunday League, LCFC Academy, Vardy Counter-Attack and Root Access. Charlie comments as the evaluation swings. |
| **`./8ball.sh`** | Type a question or pick a quick prompt, then shake the phone or tap Execute. The screen glitches, the phone rumbles and Charlie gives a yes, maybe or savage no. |
| **Chat Shit, Get Saved** (pens) | Swipe to shoot past Charlie in goal, or swap and dive to save his shots. Rounds are five penalties, with streaks and high scores. |
| **`taff@kali:~$`** | A toy bash prompt (`nmap --banter`, `ping kingpower.local`, `sudo vardy --party`, `neofetch`, `cowsay`, …) that prints animated output, plus a soundboard. |
| **Beat the Taff** (quiz) | A quiz show in three stages. **Cash Builder** gives you 45 seconds of rapid-fire questions to build a Fox Coin pot. **Offers** lets you pick a deal: Safe Seat, Fair Play, Vardy Run or `sudo all-in`, each trading pot size against clock time. **Clock Duel** is a head-to-head against Charlie, where only the answering side's clock runs. He roasts you when he answers fast, and blames lag, a bad script or VAR when he slips. There are 105 offline questions across Cinema, Leicester & Football, Tech & Kali, and Brainteasers, with difficulty that ramps up. |
| **Cinema & Director's Cut** | Film hot-takes roulette (Charlie rates 32 films in a critic voice), five-question film trivia, and a scene-pitch generator that Charlie reads in a trailer voice while letterbox bars slide in. Letterbox and 35mm grain toggles are on this screen. **Ben** answers each hot take with his own star rating in his own voice. The "Charlie's Boxd" tab (the handle is editable in the app: it's the part after letterboxd.com/) links Charlie's Letterboxd account (letterboxd.com/andtaff, display name "big steve"), showing his favourites and recent diary from the public feed, cached for offline use. This feed is the app's only network access. |
| **Essay Speedrun** | Mash a fake keyboard (every finger counts) to type out one of five essays, from "Is Die Hard a Christmas film?" to "Critically analyse Jamie Vardy's knee slide", against a speedrun timer. LiveSplit-style splits compare each paragraph against your personal best and highlight gold segments. Charlie throws distractions at you (group chat, Vardy highlights, Nolan trailers, `apt upgrade`): ignore them, or peek and take a time penalty. Between paragraphs you pick the strongest word. You get a grade from A* to U, Fox Coins, PBs per essay and 4 achievements. |
| **Beat Ben** | Switch the host to Ben (🔁 in the Den) and the quiz becomes his show: go-karts & racing, AI & machines, Brighton & the Albion (plus brainteasers), with his own lines and voice. |
| **Taff Cards** | A 76-card trading card game starring Charlie and Ben, built from your photos and 3D renders. **Packs** come in the white "Play With Taff!" box: the free daily *Squish With Taff* pack (3 cards), the 100-coin *Play With Taff!* pack (5 cards, 1 Silver+ guaranteed) and the 300-coin *4 Unique Colors!* pack (8 cards, 1 Purple+ and 2 Silver+ guaranteed). Rarities are the box's four colours: **Blue, Silver, Purple, Orange**. Orange is 2% per card, 8% of cards are foil, and pity timers guarantee a Purple+ every 5 packs and an Orange every 15. The pack opening is a ceremony: tear the box, flip each card, and the rarity lights up the screen. The **Album** tracks 8 sets (Charlie, Ben, Moments, Taff Prints, Matchday, Kali, Cinema, Arcade) with set bonuses. Spare copies can be squished for Fox Coins. **Top Taff** is a five-round stat battle (Banter, Pace, Brains, Hype) against Charlie or Ben at three difficulties. |
| **Taff Dash** | Five hand-built Geometry-Dash-style levels (Filbert Way Warmup, King Power Counter-Attack, nmap Grid & Laser Gaps, 35mm Reel Rush, Root Overclock) with cube jumps (hold to keep hopping), a hold-to-fly ship mode with laser-gap corridors, jump orbs, speed portals, bobbing platforms, spikes and pits. A hit restarts you instantly with an attempt counter, progress bar and best percentage. A solver in the unit tests proves every level is beatable with input only every fourth frame. |
| **Friday Night Taffing** | A four-lane rhythm battle against Charlie on 3 charted tracks (Foxes Anthem Beat, Midnight Terminal Synth, Cinema Finale Groove) and 3 difficulties. SICK/GOOD/OK/MISS windows, combo multiplier, a tug-of-war hype bar, accuracy and S-to-F ranks, with a backing beat played through the Sound Engine and an adjustable audio offset. Charlie bobs on the beat, squashes on his lines, and turns smug or glitches depending on who is winning. |
| **Five Nights at Taff's** | A compressed night shift (Quick 2 min, Standard 4 min or Long 7.5 min). Watch four CCTV cameras (Den, Server Rack, Screening Room, Pitchside Tunnel) as Charlie wanders to your door, close the shutter, hold the flash to scare him off, ping a camera to lure him away, and watch your Root Juice. Run out of power or leave the door open and you get the jump scare. Five nights of rising difficulty; bot tests keep the balance honest. |
| **Charlie's Phone** | A normal-looking phone, all about Charlie. **Scores** pulls real Premier League and Championship fixtures and results (a few days either side of today) from a public scoreboard feed, with a Leicester widget, form guide and live scores, cached for offline. **Films** shows his Letterboxd favourites and diary. **Mail** is a made-up inbox whose newest emails are generated from the real scores and his film ratings. **VRFS Locker** is a made-up log for his VR football sessions that also shows your penalty stats from this game. Plus Notes, and shortcuts to Messages (Hey Chat), the Kali terminal and the Games hub. The only network calls are the scores feed and Letterboxd. |
| **Hey Chat** | Chat with whoever is hosting (Charlie or Ben) in their own voice, and send a photo of your homework with 📷. Offline they banter and **decline the homework** (with a study tip). Optional **AI mode**: paste your own Anthropic API key in the chat settings (stored only on the phone, never shipped in the app) and they reply for real and work through the photo step by step like a tutor. In AI mode your messages and photos are sent to Anthropic; with no key nothing leaves the phone. |
| **Taff Run** | A 2D side-scrolling platformer with 10 levels built from Charlie's interests (Leicester, Vardy, Kali, films, Red Bull, penalties, chess, Ben's karts, root, 5000-1). Run, jump (hold for height), stomp baddies, hit spring pads, grab pickups, and use checkpoints. Every level has a par time and a saved best; **Speedrun** chains all ten on one clock with per-level splits and a saved run PB. The physics is a pure, deterministic engine proven by a bot that completes every level in the unit tests. |
| **Ben's Garage** | Ben is a second talking character on the same rig (photo-based 2.5D, `assets/ben_renders.json`). Chat about go-karts, AI and Brighton, and switch him in as the host from the Den (🔁 button) or the Garage. |
| **Race Ben** | A top-down kart race against Ben (go-karts, AI and Brighton), with both heads in the karts. Slide your thumb anywhere to steer (relative control, long view distance), dodge cones, oil and puddles, hit boost pads and grab Fox Coins. Ben's AI reads the road but makes human mistakes, and he trash-talks you in his own voice. Earns Fox Coins, keeps your best time, and has 3 achievements. |
| **Voice Lab** | Make Charlie say anything you type, in any of his five voices. Browse 66 voice lines across Leicester, Vardy, Kali, Film, Banter, Hype and Taff Facts, ❤ the ones you like, and shuffle-play your liked mixtape. Liked lines also turn up in his idle chatter. |
| **Shop & Achievements** | Spend Fox Coins on rooms (including the Late-Night Film Screening Room), screen filters (CRT green, PS1 dither, Leicester blue glow, 35mm film stock) and wearables (scarf, hacker shades, hoodie, Premier League crown, fox ears). There are 42 achievements and a career stats page. |

## Getting the APK

`.github/workflows/build-apk.yml` runs on every push and does three things:

1. Runs the chess-engine unit tests.
2. Builds the debug and release APKs. The release APK is signed with the debug key so it installs directly.
3. Uploads both APKs as the **MyTalkingTaff-apk** artifact.

To install from GitHub: open **Actions**, pick the latest **Build APK** run, download the artifact, unzip it and install the `.apk`. Your phone has to allow installs from unknown sources.

To build locally (needs the Android SDK and JDK 17): `./gradlew assembleDebug`.

## Presentation and sound

* **Character rig** (`character/`). Springs drive squash-and-stretch (volume-preserving `scaleX`/`scaleY`) and lean. Big reactions get camera punch-ins on the face, and impacts get hit-stop.
  * Every pose has its own physical reaction. Brow overlays and emotes (sweat drop, anger vein, !, ?, dizzy stars, sparkles) push each expression further than the static render can.
  * Charlie holds animated props: a clapperboard that snaps, a scrolling 35mm strip, an energy can, an espresso that steams, a glowing terminal visor, a smoking stadium flare and popcorn.
  * **Lighting:** each set has its own rig. A rim-light silhouette sits behind Charlie. Key light, under-shadow and hair gloss are composited in a layer with `SrcAtop`, so they only land on his silhouette.
* **Sets** (`ui/Stage.kt`). Each set has four planes: backdrop, Charlie, a desk with props, and a foreground with dust motes, lens flares, scanlines or grain. Parallax comes from device tilt (`TiltSensor`) plus where your finger is.
* **Juice** (`ui/fx/`). Full-screen confetti, sparks and flashes (`FxOverlay`), screen shake, springy press feedback on every button, and cards that spring in.
* **Sound engine** (`audio/SoundEngine.kt`) has three channels:
  * **SFX:** SoundPool with 26 synthesised effects, including clapper, ticks, buzzer slam, comic impact, crowd chant, whoosh, film sting and projector.
  * **Voice:** TTS with five presets: Standard, Hype Vardy Commentary, Film Critic, Root/Glitch and Trailer.
  * **Ambience:** synthesised looping beds (stadium, server room, studio, pub, projector, tension) that crossfade between screens. They duck while Charlie talks and switch to a heartbeat tension bed during quiz clocks.

  The mixer in Settings has a volume slider and a mute for each channel, plus the master mute.

## Architecture

```
┌──────────────────────────── MainActivity ────────────────────────────┐
│  TaffTheme → TaffApp (bottom nav, toasts, mic permission, filter)    │
│     ├─ HomeScreen ── Stage(parallax) + CharlieView(interactive)      │
│     ├─ QuizScreen ── Stage(studio) + Cash Builder/Offers/Duel ← QuizSession │
│     ├─ FilmScreen ── Stage(cinema) + roulette/trivia/pitch  ← FilmSession   │
│     ├─ GamesHubScreen → Chess / Oracle / Pens / Terminal             │
│     ├─ ChessScreen ─ Board / StatusPanel / History  ← ChessSession   │
│     ├─ OracleScreen ─ EightBall + ShakeDetector                      │
│     ├─ PenaltyScreen ─ Canvas mini-game                              │
│     ├─ TerminalScreen ─ fake bash + Soundboard                       │
│     └─ ShopScreen ─ shop / achievements / stats                      │
└──────────────────────────────┬───────────────────────────────────────┘
                               │ (one shared AndroidViewModel)
┌──────────────────────────── TaffViewModel ───────────────────────────┐
│ perform(state, line, sfx, buzz)  ← every reaction goes through this  │
│ mutate { PlayerState }          ← DataStore write + achievements     │
│                                                                      │
│ CharacterController(+springs) SoundEngine(SFX/Voice/Ambience) Haptics│
│ TaffAssets  GameStore  VoiceEcho  ShakeDetector  TiltSensor          │
│ ChessSession  QuizSession  FilmSession   fxEvents → FxOverlay        │
└──────────────────────────────────────────────────────────────────────┘
```

* **Character engine** (`character/`)
  * `TaffAssets` resolves a render for each of the seven states: `IDLE`, `TALKING`, `CELEBRATING`, `HACKER_SMUG`, `THINKING`, `ANNOYED` and `HYPED`.
  * `StateLook` layers procedural effects on top of the render: tint, saturation, tilt, bob, jump, slide, shake, chromatic glitch, CRT scanlines and aura.
  * `TaffCharacter` also draws breathing, blinks in sampled skin colour, a flinch on pokes, and an audio-reactive jaw drop and scale bounce. The jaw is driven by TTS word-boundary pulses, or by the mic level in talk-back mode.
  * The same file handles the turntable spin, the "yeet" with its top-down render, and accessories. Accessories are drawn against per-render face anchors, so they follow every pose.
* **Asset config and fallback.** Renders are found by name at runtime, in this order:
  1. A file named `taff_<state>.png`, e.g. `taff_celebrating.png`, in `res/drawable-nodpi/` or `assets/renders/`.
  2. The `states` list in `assets/taff_renders.json`.
  3. Built-in defaults.
  4. The base render plus that state's `StateLook` effects.

  To add new 3D renders, drop the PNGs in and (optionally) add their anchors to the JSON. No Kotlin changes are needed.
* **Chess** (`chess/`)
  * `Chess.kt` is pure Kotlin with no Android imports. It handles move generation, legality, SAN, FEN and draw rules, and is perft-verified on five standard positions in `ChessEngineTest`.
  * `ChessAI.kt` is a negamax search with alpha-beta pruning, iterative deepening, quiescence, MVV-LVA and killer-move ordering, check extensions and piece-square tables.
  * Each tier sets search depth, time budget, blunder rate, evaluation noise and an "aggression" style. The Vardy tier gets king-attack bonuses and is willing to sacrifice pawns.
* **Audio.**
  * `TtsEngine` uses an en-GB voice (a male voice where the engine has one) with adjustable pitch and rate.
  * `SfxEngine` synthesises every sound effect (horn, cheer, clacks, buzzer, whistle, glitch, …) into WAV files on first launch and plays them through SoundPool, so the APK ships no audio files.
  * `VoiceEcho` records with `AudioRecord`, detects when you stop talking, and plays the phrase back through `AudioTrack` at ×1.45 speed and pitch.
* **Persistence.** `GameStore` saves coins, unlocks, equipped items, settings, meters and every stat counter to DataStore Preferences. Stats are stored under dynamic `stat_*` keys, so adding a stat never needs a migration.
* **Lifecycle.** The mic and meter decay pause in `onStop`. TTS, SoundPool and the recorder are released in `ViewModel.onCleared`. The shake listener is registered only while the Oracle screen is on screen.
* **Responsive layout.** The app is portrait-first. On wide screens (foldables, tablets, landscape), the Den and Chess screens switch to two-pane layouts. Charlie is always fitted to his box by aspect ratio and anchored to the bottom, and the chess board is sized to `min(width, height × 0.56)`.

## File tree

```
.github/workflows/build-apk.yml        CI: tests + APKs → artifact
settings.gradle.kts / build.gradle.kts / gradle.properties / gradlew
app/build.gradle.kts                    AGP 8.10, Kotlin 2.1, Compose BOM, DataStore
app/src/main/AndroidManifest.xml        RECORD_AUDIO (optional), VIBRATE, TTS query
app/src/main/assets/taff_renders.json   render manifest: anchors + state → render map
app/src/main/res/drawable-nodpi/        taff_front / three_quarter / profile_left / profile_right / top
app/src/main/java/com/charlietaff/mytalkingtaff/
├── MainActivity.kt                     edge-to-edge host, foreground/background hooks
├── TaffApp.kt                          nav bar, toasts, mic permission, global filter
├── TaffViewModel.kt                    the brain: reactions, economy, settings, games
├── audio/   SoundEngine.kt (mixer, ducking)  SfxEngine.kt  TtsEngine.kt (VoicePreset)
│            AmbienceEngine.kt  VoiceEcho.kt
├── device/  Haptics.kt  ShakeDetector.kt  TiltSensor.kt
├── data/    GameStore.kt
├── character/ AssetConfig.kt  CharacterController.kt  TaffCharacter.kt  Juice.kt
│              Props.kt  Expressions.kt  Accessories.kt
├── fx/      Particles.kt (confetti, sparks, smoke, dust, popcorn, stars, code)
├── chess/   Chess.kt  ChessAI.kt
├── quiz/    QuizBank.kt (105 questions)  BeatTheTaff.kt (cash builder, offers, clock duel)
├── film/    FilmContent.kt (film takes, pitch generator)  Ben.kt  CharlieBoxd.kt  Letterboxd.kt (RSS parser)  LetterboxdClient.kt
├── platformer/ Platformer.kt (physics, bot)  Levels.kt (10 levels)
├── dash/    DashEngine.kt  DashLevels.kt
├── rhythm/  Rhythm.kt (charts, judging, ranks)
├── night/   NightEngine.kt
├── phone/   Scores.kt (feed parser)  ScoresClient.kt  Emails.kt (generated inbox)
├── chat/    ChatBrain.kt (offline replies)  ChatClient.kt (optional AI mode)
├── race/    RaceEngine.kt (kart race vs Ben)
├── cards/   CardCatalog.kt (65 cards, rarities, sets)  PackEngine.kt (odds, pity)  CardBattle.kt (Top Taff rules, rival decks)
├── essay/   EssayContent.kt (topics, distractions, word choices)  EssayRun.kt (speedrun rules)
├── content/ TaffLines.kt  ShowLines.kt  Oracle.kt  Terminal.kt
├── game/    Progression.kt  ChessSession.kt  QuizSession.kt  FilmSession.kt
└── ui/      Components.kt  CharlieView.kt  Stage.kt  RoomBackground.kt  ScreenFilters.kt
             fx/Fx.kt (FxOverlay, ScreenShake, CinemaOverlay, springPress, springIn)
             theme/Theme.kt
             screens/ Home  Quiz  Film  GamesHub  Chess  Oracle  Penalty  Terminal  Shop
app/src/test/.../chess/ChessEngineTest.kt   perft + rules + AI tests
app/src/test/.../essay/EssayRunTest.kt         essay speedrun rules, grading, splits
app/src/test/.../quiz/BeatTheTaffTest.kt    question bank, deck, cash builder, offers, clock duel, film content
```

All the hacking in the app is fictional and harmless. No command touches a network.
