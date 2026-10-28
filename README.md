# Schafbuck

A native Android app for **Schafbuck**, a German trick-taking card game played with a traditional Bavarian (Schafkopf) deck. Inspired by the style of the official Schafkopf app, Schafbuck lets you play full games against computer opponents — complete with trick predictions, changing trump modes, Ramsch rounds and a payout at the end.

> The app's UI and in-game terminology are in German (e.g. *Stamm*, *Vorne*, *Stiche*, *Ansagen*, *Trumpfansage*).

## Gameplay

A game consists of a fixed sequence of rounds. Depending on the round, players play with a set trump mode, announce trump themselves, or play Ramsch.

- **Trick predictions (Ansagen)** – Before each round, every player predicts how many tricks they will take. The sum of all predictions may never equal the number of tricks in the round, so at least one player is always going to miss.
- **Legal card logic** – Players must follow suit and, where the rules require it, overtake or play trump. Only legal cards can be played.
- **Trump announcement rounds (Trumpfansage)** – In these rounds trump is announced by a player, with special restrictions on the first trick.
- **Ramsch** – Suit must be followed, but there is no obligation to trump or overtrump. Players are ranked by fewest tricks taken; ties are broken by card points (Ace 11, Ten 10, King 4, Ober 3, Unter 2). Points are awarded as 15 / 10 / 5 / 0.
- **Scoring & payout** – After each round a summary screen shows the results; at the end of the game, scores are converted into money (10 points = €0.50).
- **Computer opponents** – Bots make predictions, announce trump and play cards within the rules.

## Features

- Full game flow from setup through round summaries to the final results screen
- Configurable round sequence with automatic trump-mode handling
- Save & resume: the current game is stored locally and can be continued at any time ("Spiel fortsetzen")
- Confirmation dialog before a new game overwrites an existing save

## Tech Stack

- **Kotlin** (native Android)
- **Jetpack Compose** for the UI
- **kotlinx.serialization** for JSON persistence of the game state
- **SharedPreferences** for local storage

## Project Structure

| File | Responsibility |
|---|---|
| `Card.kt` | Card model (suits, ranks, card values) |
| `Player.kt` | Player model (human and bots) |
| `TrumpMode.kt` | Trump modes and their rules |
| `GameState.kt` | Serializable state of the running game |
| `GameEngine.kt` | Core game logic: dealing, playing cards, resolving tricks |
| `LegalCards.kt` | Determines which cards may be played |
| `PredictionLogic.kt` | Trick predictions and their constraints |
| `RoundManager.kt` | Round sequence and trump mode per round |
| `Scores.kt` | Scoring, including Ramsch ranking |
| `GameSetup.kt` | Setup of a new game |
| `MainActivity.kt` | Entry point and screen navigation |

## Getting Started

1. Clone the repository
2. Open the project in Android Studio
3. Let Gradle sync, then run the app on an emulator or a physical device

## Roadmap

- [ ] Pause menu
- [ ] Real card graphics and further UI polish
- [ ] Smarter computer opponents (strategic instead of random decisions)
- [ ] Code cleanup: shared button and score card components, consolidation of trump-related code
