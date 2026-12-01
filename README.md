# My Talking Taff

An offline Android toy/game starring **Charlie Taff**: a Leicester City diehard who lives in a (strictly pretend) Kali Linux root shell and will not shut up about Jamie Vardy and 2015/16.

Kotlin, Jetpack Compose with Canvas rendering, and no network access at all. Each push to GitHub builds an installable APK (see [Getting the APK](#getting-the-apk)).

## Features

| Mode | What it does |
|---|---|
| **Command Den** (home) | Charlie stands in a room you pick: King Power Blue Lounge, Kali Bunker, 2015/16 Trophy Room or Matchday Pub. Tap his head, body or "boots". Swipe sideways to spin him between his 3D angles, swipe up to launch him, long-press for **Root Overclock**. He talks through TextToSpeech with live subtitles. There are three meters (Vardy Hype, Root Uptime, Matchday Banter), feeding (Red Bull, espresso, `sudo apt update`), a daily check-in and an optional Talking-Tom style **talk-back** mode that uses the mic. |
| **Foxes Gambit** (chess) | Full rules: castling, en passant, promotion, check, mate, stalemate, threefold repetition, the fifty-move rule and insufficient material. It also has a SAN move log, captured-piece bars, an eval bar, undo, board flip and a choice of colour. Four AI tiers: Sunday League, LCFC Academy, Vardy Counter-Attack and Root Access. Charlie comments as the evaluation swings. |
| **`./8ball.sh`** | Type a question or pick a quick prompt, then shake the phone or tap Execute. The screen glitches, the phone rumbles and Charlie gives a yes, maybe or savage no. |
| **Chat Shit, Get Saved** (pens) | Swipe to shoot past Charlie in goal, or swap and dive to save his shots. Rounds are five penalties, with streaks and high scores. |
| **`taff@kali:~$`** | A toy bash prompt (`nmap --banter`, `ping kingpower.local`, `sudo vardy --party`, `neofetch`, `cowsay`, …) that prints animated output, plus a soundboard. |
| **Shop & Achievements** | Spend Fox Coins on rooms, screen filters (CRT green, PS1 dither, Leicester blue glow) and wearables (scarf, hacker shades, hoodie, Premier League crown, fox ears). There are 17 achievements and a career stats page. |

## Getting the APK

`.github/workflows/build-apk.yml` runs on every push and does three things:

1. Runs the chess-engine unit tests.
2. Builds the debug and release APKs. The release APK is signed with the debug key so it installs directly.
3. Uploads both APKs as the **MyTalkingTaff-apk** artifact.

To install from GitHub: open **Actions**, pick the latest **Build APK** run, download the artifact, unzip it and install the `.apk`. Your phone has to allow installs from unknown sources.

To build locally (needs the Android SDK and JDK 17): `./gradlew assembleDebug`.

## Architecture

```
┌──────────────────────────── MainActivity ────────────────────────────┐
│  TaffTheme → TaffApp (bottom nav, toasts, mic permission, filter)    │
│     ├─ HomeScreen ── RoomBackground + CharlieView(interactive)       │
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
│ CharacterController   TtsEngine   SfxEngine   VoiceEcho   Haptics    │
│ TaffAssets            GameStore   ShakeDetector  ChessSession        │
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
├── audio/   SfxEngine.kt  TtsEngine.kt  VoiceEcho.kt
├── device/  Haptics.kt  ShakeDetector.kt
├── data/    GameStore.kt
├── character/ AssetConfig.kt  CharacterController.kt  TaffCharacter.kt  Accessories.kt
├── chess/   Chess.kt  ChessAI.kt
├── content/ TaffLines.kt  Oracle.kt  Terminal.kt
├── game/    Progression.kt (state, shop, achievements)  ChessSession.kt
└── ui/      Components.kt  CharlieView.kt  RoomBackground.kt  ScreenFilters.kt
             theme/Theme.kt
             screens/ Home  Chess  Oracle  Penalty  Terminal  Shop
app/src/test/.../chess/ChessEngineTest.kt   perft + rules + AI tests
```

All the hacking in the app is fictional and harmless. No command touches a network.
