package de.nikki.schafbuckplay

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.nikki.schafbuckplay.model.GameState
import de.nikki.schafbuckplay.model.PlayedCard
import de.nikki.schafbuckplay.model.Player
import de.nikki.schafbuckplay.model.Suit
import de.nikki.schafbuckplay.model.TrumpMode
import de.nikki.schafbuckplay.model.announceTrump
import de.nikki.schafbuckplay.model.completeCurrentTrickIfNeeded
import de.nikki.schafbuckplay.model.createInitialGameState
import de.nikki.schafbuckplay.model.displayName
import de.nikki.schafbuckplay.model.getLegalCardsWithTrump
import de.nikki.schafbuckplay.model.isTrump
import de.nikki.schafbuckplay.model.playBotTurnIfNeeded
import de.nikki.schafbuckplay.model.playCard
import de.nikki.schafbuckplay.model.Card as PlayingCard
import de.nikki.schafbuckplay.model.finishRoundIfNeeded
import de.nikki.schafbuckplay.model.makePrediction
import de.nikki.schafbuckplay.model.calculateRoundScores
import de.nikki.schafbuckplay.model.createGameStateForRoundIndex
import de.nikki.schafbuckplay.model.getAllowedPredictions
import de.nikki.schafbuckplay.model.getNextPlayerId
import androidx.compose.ui.platform.LocalContext
import de.nikki.schafbuckplay.model.saveGame
import de.nikki.schafbuckplay.model.loadGame
import de.nikki.schafbuckplay.model.hasSavedGame
import de.nikki.schafbuckplay.model.clearSavedGame

val ColorDarkBlue = Color(0xFF101820)
val ColorYellow = Color(0xFFFFC857)
val ColorSoftBlue = Color(0xFF263445)
val ColorBlueGrey = Color(0xFF182636)
val ColorLightGrey = Color(0xFF888888)
val ColorBeige = Color(0xFFFFF1B8)
val ColorGold = Color(0xFFB8860B)

enum class AppScreen {
    START,
    GAME,
    ROUND_END,
    GAME_END
}

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            SchafbuckApp()
        }
    }
}

fun getRoundDisplayName(roundSequence: List<String>, roundIndex: Int): String {
    return when (roundSequence.getOrNull(roundIndex) ?: "") {
        "O" -> "Geier"
        "U" -> "Wenz"
        "R" -> "Ramsch"
        "T" -> "Trumpfansage"
        else -> "${roundSequence.getOrNull(roundIndex) ?: "?"} Karten"
    }
}

fun roundScoreToTen(score: Int): Int {
    return Math.round(score / 10.0).toInt() * 10
}

data class Payment(val from: Player, val to: Player, val amount: Double)

fun calculatePayments(
    sortedPlayers: List<Player>,
    roundedScores: Map<Int, Int>
): List<Payment> {
    val payments = mutableListOf<Payment>()
    val n = sortedPlayers.size
    for (i in 0 until n / 2) {
        val winner = sortedPlayers[i]
        val loser = sortedPlayers[n - 1 -i]
        val diff = (roundedScores[winner.id] ?: 0) - (roundedScores[loser.id] ?: 0)
        val amount = (diff / 10) * 0.50
        if (amount > 0) payments.add(Payment(from = loser, to = winner, amount = amount))
    }
    return payments
}

@Composable
fun SchafbuckApp() {
    val context = LocalContext.current

    var currentScreen by remember { mutableStateOf(AppScreen.START) }
    var gameState by remember { mutableStateOf(createInitialGameState()) }
    var showOverwriteDialog by remember { mutableStateOf(false) }

    LaunchedEffect(gameState.isRoundFinished, gameState.scoresAlreadyCalculated) {
        if (gameState.isRoundFinished && gameState.scoresAlreadyCalculated && currentScreen == AppScreen.GAME) {
            kotlinx.coroutines.delay(500)
            currentScreen = AppScreen.ROUND_END
        }
    }

    LaunchedEffect(gameState) {
        if (currentScreen == AppScreen.GAME || currentScreen == AppScreen.ROUND_END) saveGame(context, gameState)
    }

    Surface(modifier = Modifier.fillMaxSize(), color = ColorDarkBlue) {
        when (currentScreen) {
            AppScreen.START -> StartScreen(
                hasSavedGame = hasSavedGame(context),
                onNewGameClick = {
                    if (hasSavedGame(context)) {
                        showOverwriteDialog = true
                    } else {
                        gameState = createInitialGameState()
                        saveGame(context, gameState)
                        currentScreen = AppScreen.GAME
                    }
                },
                onContinueGameClick = {
                    loadGame(context)?.let { saved ->
                        gameState = saved
                        currentScreen = if (saved.isRoundFinished && saved.scoresAlreadyCalculated) AppScreen.ROUND_END else AppScreen.GAME
                    }
                }
            )

            AppScreen.GAME -> GameScreen(
                gameState = gameState,
                onCardSelected = { card ->
                    gameState = playCard(
                        gameState = gameState,
                        playerId = 0,
                        card = card
                    )
                },
                onGameStateChanged = { newGameState -> gameState = newGameState }
            )

            AppScreen.ROUND_END -> RoundEndScreen(
                gameState = gameState,
                onNextRoundClick = {
                    val nextRoundIndex = gameState.roundIndex + 1
                    if (nextRoundIndex >= gameState.roundSequence.size) { currentScreen = AppScreen.GAME_END }
                    else {
                        val nextDealerPlayerId = getNextPlayerId(gameState.players, gameState.dealerPlayerId)
                        gameState = createGameStateForRoundIndex(
                            roundIndex = nextRoundIndex,
                            roundSequence = gameState.roundSequence,
                            players = gameState.players,
                            scores = gameState.scores,
                            dealerPlayerId = nextDealerPlayerId
                        )
                        currentScreen = AppScreen.GAME
                    }
                },
                onBackToMenuClick = { currentScreen = AppScreen.START }
            )

            AppScreen.GAME_END -> GameEndScreen(
                gameState = gameState,
                onNewGameClick = {
                    clearSavedGame(context)
                    gameState = createInitialGameState()
                    currentScreen = AppScreen.START
                }
            )
        }

        if (showOverwriteDialog) {
            AlertDialog(
                onDismissRequest = { showOverwriteDialog = false },
                title = { Text(text = "Neues Spiel starten?") },
                text = { Text(text = "Es gibt einen gespeicherten Spielstand. Möchtest du ihn überschreiben?") },
                confirmButton = {
                    TextButton(onClick = {
                        gameState = createInitialGameState()
                        saveGame(context, gameState)
                        currentScreen = AppScreen.GAME
                        showOverwriteDialog = false
                    }) {
                        Text(text = "Überschreiben", color = ColorYellow)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showOverwriteDialog = false }) {
                        Text(text = "Abbrechen", color = Color.White)
                    }
                },
                containerColor = ColorSoftBlue
            )
        }
    }
}

@Composable
fun StartScreen(
    hasSavedGame: Boolean,
    onNewGameClick: () -> Unit,
    onContinueGameClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ColorDarkBlue)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "Schafbuck",
            color = Color.White,
            fontSize = 36.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = "Das Kartenspiel",
            color = ColorYellow,
            fontSize = 20.sp
        )

        Spacer(modifier = Modifier.height(40.dp))

        if (hasSavedGame) {
            Button(
                onClick = onContinueGameClick,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = ColorYellow, contentColor = Color.Black)
            ) {
                Text(text = "Spiel Fortsetzen", fontSize = 18.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.height(16.dp))
        }

        Button(
            onClick = onNewGameClick,
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = ColorYellow,
                contentColor = Color.Black
            )
        ) {
            Text(
                text = "Neues Spiel",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        Button(
            onClick = {
                // Hier öffnen wir später die Regeln
            },
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = Color.DarkGray,
                contentColor = Color.White
            )
        ) {
            Text(
                text = "Regeln",
                fontSize = 18.sp
            )
        }
    }
}

@Composable
fun GameScreen(
    gameState: GameState,
    onCardSelected: (PlayingCard) -> Unit,
    onGameStateChanged: (GameState) -> Unit
) {
    val humanHand = gameState.hands[0].orEmpty()
    val bot1Hand = gameState.hands[1].orEmpty()
    val bot2Hand = gameState.hands[2].orEmpty()
    val bot3Hand = gameState.hands[3].orEmpty()

    val activePlayer = gameState.players.first { it.id == gameState.activePlayerId }
    val predictionPlayer = gameState.players.first { it.id == gameState.predictionPlayerId }
    val legalHumanCards =
        if (gameState.isPredictionPhase || gameState.awaitingTrumpAnnouncement) {
            emptyList()
        } else {
            getLegalCardsWithTrump(
                hand = humanHand,
                currentTrick = gameState.currentTrick,
                trumpMode = gameState.trumpMode,
                isFirstTrickOfTrumpRound = gameState.isTrumpAnnouncementRound && !gameState.isFirstTrickDone
            )
        }

    LaunchedEffect(
        gameState.activePlayerId,
        gameState.currentTrick.size,
        gameState.completedTricks.size,
        gameState.isRoundFinished,
        gameState.isPredictionPhase,
        gameState.predictionPlayerId,
        gameState.predictions.size,
        gameState.awaitingTrumpAnnouncement
    ) {
        if (gameState.isPredictionPhase) {
            val predictionPlayer = gameState.predictionPlayerId

            if (predictionPlayer != 0) {
                kotlinx.coroutines.delay(1000)

                val allowed = getAllowedPredictions(gameState)
                val realistic = allowed.filter { it <= 4 }
                val pool = realistic.ifEmpty { allowed }
                val randomPrediction = pool.random()

                val updatedGameState = makePrediction(
                    gameState = gameState,
                    playerId = predictionPlayer,
                    prediction = randomPrediction
                )

                onGameStateChanged(updatedGameState)
            }

            return@LaunchedEffect
        }

        if (gameState.awaitingTrumpAnnouncement) {
            if (gameState.trumpAnnouncerId != 0) {
                kotlinx.coroutines.delay(1000)
                val randomSuit = Suit.entries.random()
                onGameStateChanged(announceTrump(gameState, randomSuit))
            }

            return@LaunchedEffect
        }

        val afterBotMove = playBotTurnIfNeeded(gameState)

        if (afterBotMove != gameState) {
            kotlinx.coroutines.delay(1000)
            onGameStateChanged(afterBotMove)
            return@LaunchedEffect
        }

        val afterCompletedTrick = completeCurrentTrickIfNeeded(gameState)

        if (afterCompletedTrick != gameState) {
            kotlinx.coroutines.delay(2000)
            onGameStateChanged(afterCompletedTrick)
            return@LaunchedEffect
        }

        val afterRoundFinished = finishRoundIfNeeded(gameState)

        if (afterRoundFinished != gameState) {
            if (!afterRoundFinished.scoresAlreadyCalculated) {
                val scoredGameState = calculateRoundScores(afterRoundFinished)

                onGameStateChanged(scoredGameState)
            } else {
                onGameStateChanged(afterRoundFinished)
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ColorDarkBlue)
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        OpponentArea(
            name = "Bot 2",
            cardCount = bot2Hand.size,
            debugHand = bot2Hand,
            trumpMode = gameState.trumpMode
        )

        Spacer(modifier = Modifier.height(16.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            OpponentArea(
                name = "Bot 1",
                cardCount = bot1Hand.size,
                debugHand = bot1Hand,
                trumpMode = gameState.trumpMode
            )

            TableCenter(
                playedCards = gameState.currentTrick,
                players = gameState.players,
                trumpMode = gameState.trumpMode
            )

            OpponentArea(
                name = "Bot 3",
                cardCount = bot3Hand.size,
                debugHand = bot3Hand,
                trumpMode = gameState.trumpMode
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "Du",
            fontSize = 16.sp,
            color = Color.White
        )

        Spacer(modifier = Modifier.height(6.dp))

        HandCardsRow(
            cards = humanHand,
            legalCards = legalHumanCards,
            trumpMode = gameState.trumpMode,
            onCardSelected = onCardSelected
        )

        Spacer(modifier = Modifier.height(20.dp))

        if (gameState.isPredictionPhase) {
            Text(
                text = "Stiche ansagen",
                color = Color.White,
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold
            )
        } else if (!gameState.isRoundFinished) {
            Text(
                text = "Runde spielen",
                color = Color.White,
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold
            )
        }

        if (gameState.isPredictionPhase) {
            Spacer(modifier = Modifier.height(6.dp))
            PredictionSection(
                gameState = gameState,
                onPredictionSelected = { prediction ->
                    val updatedGameState = makePrediction(
                        gameState = gameState,
                        playerId = 0,
                        prediction = prediction
                    )
                    onGameStateChanged(updatedGameState)
                }
            )
        }

        if (gameState.awaitingTrumpAnnouncement && gameState.trumpAnnouncerId == 0) {
            Spacer(modifier = Modifier.height(6.dp))
            TrumpAnnouncementSection(
                onSuitSelected = { suit -> onGameStateChanged(announceTrump(gameState, suit)) }
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = "Stiche (Ansage): " +
                    gameState.players.joinToString(" | ") { player ->
                        val prediction = gameState.predictions[player.id]?.toString() ?: "-"
                        val tricks = gameState.completedTricks.count { it.winnerPlayerId == player.id }

                        "${player.name} $tricks ($prediction)"
                    },
            color = Color.LightGray,
            fontSize = 20.sp
        )

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = if (!gameState.isPredictionPhase) "Am Zug: ${activePlayer.name}" else "Am Zug: ${predictionPlayer.name}",
            color = ColorYellow,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun RoundEndScreen(
    gameState: GameState,
    onNextRoundClick: () -> Unit,
    onBackToMenuClick: () -> Unit
) {
    val roundLabel = getRoundDisplayName(gameState.roundSequence, gameState.roundIndex)
    val isLastRound = gameState.roundIndex >= gameState.roundSequence.size - 1
    val isRamsch = gameState.trumpMode == TrumpMode.Ramsch
    val sortedPlayers = gameState.players.sortedByDescending { gameState.lastRoundScores[it.id] ?: 0 }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ColorDarkBlue)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Rundenabschluss",
            color = ColorYellow,
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = roundLabel,
            color = Color.LightGray,
            fontSize = 18.sp
        )
        Spacer(modifier = Modifier.height(24.dp))

        sortedPlayers.forEach { player ->
            val wonTricks = gameState.completedTricks.count { it.winnerPlayerId == player.id }
            val prediction = gameState.predictions[player.id]
            val roundPoints = gameState.lastRoundScores[player.id] ?: 0
            val totalScore = gameState.scores[player.id] ?: 0
            val hitPrediction = !isRamsch && prediction != null && wonTricks == prediction

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = ColorSoftBlue)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = player.name,
                        color = if (player.name != "Du") Color.White else ColorYellow,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )

                    if (isRamsch) {
                        Text(
                            text = "Stiche: ${wonTricks}",
                            color = Color.LightGray,
                            fontSize = 14.sp
                        )
                    } else {
                        Text(
                            text = "Ansage: ${prediction ?: "-"} | Stiche: ${wonTricks}",
                            color = if (hitPrediction) ColorYellow else Color.LightGray,
                            fontSize = 14.sp
                        )
                    }

                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "+$roundPoints Pkt",
                            color = ColorYellow,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Gesamt: $totalScore",
                            color = Color.LightGray,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(32.dp))

        Button(
            onClick = onNextRoundClick,
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = ColorYellow, contentColor = Color.Black)
        ) {
            Text(
                text = if (isLastRound) "Spielende ->" else "Nächste Runde ->",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Button(
            onClick = onBackToMenuClick,
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color.DarkGray, contentColor = Color.White)
        ) {
            Text(text = "Menü", fontSize = 16.sp)
        }
    }
}

@Composable
fun GameEndScreen(
    gameState: GameState,
    onNewGameClick: () -> Unit
) {
    val sortedPlayers = gameState.players.sortedByDescending { gameState.scores[it.id] ?: 0 }
    val roundedScores = sortedPlayers.associate { player ->
        player.id to roundScoreToTen(gameState.scores[player.id] ?: 0)
    }
    val payments = calculatePayments(sortedPlayers, roundedScores)
    val rankEmojis = listOf("🥇", "🥈", "🥉", "4.")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ColorDarkBlue)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Spiel beendet!",
            color = ColorYellow,
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(24.dp))
        Text(
            text = "Endstand",
            color = Color.White,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(12.dp))

        sortedPlayers.forEachIndexed { index, player ->
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = ColorSoftBlue)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${rankEmojis[index]} ${player.name}",
                        color = Color.White,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "${gameState.scores[player.id] ?: 0} Punkte",
                            color = ColorYellow,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "gerundet: ${roundedScores[player.id] ?: 0}",
                            color = Color.LightGray,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
        Text(
            text = "Abrechnung",
            color = Color.White,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(8.dp))

        if (payments.isEmpty()) {
            Text(
                text = "Keine Zahlung nötig",
                color = Color.LightGray,
                fontSize = 14.sp
            )
        } else {
            payments.forEach { payment ->
                Text(
                    text = "${payment.from.name} zahlt ${payment.to.name}: ${"%.2f".format(payment.amount)} €",
                    color = Color.White,
                    fontSize = 16.sp
                )
                Spacer(modifier = Modifier.height(4.dp))
            }
        }
        Spacer(modifier = Modifier.height(32.dp))

        Button(
            onClick = onNewGameClick,
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = ColorYellow,
                contentColor = Color.Black
            )
        ) {
            Text(
                text = "Neues Spiel",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun OpponentArea(
    name: String,
    cardCount: Int,
    debugHand: List<PlayingCard> = emptyList(),
    trumpMode: TrumpMode = TrumpMode.NoTrump
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = name,
            color = Color.White,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(6.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy((-12).dp)
        ) {
            repeat(cardCount.coerceAtMost(8)) {
                CardBackView()
            }
        }

//        Row(
//            horizontalArrangement = Arrangement.spacedBy(4.dp)
//        ) {
//            debugHand.forEach { card ->
//                PlayingCardView(
//                    card = card,
//                    isTrump= isTrump(card, trumpMode)
//                )
//            }
//        }
    }
}

@Composable
fun CardBackView() {
    Card(
        modifier = Modifier
            .height(70.dp)
            .padding(2.dp),
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(
            containerColor = ColorSoftBlue
        )
    ) {
        Column(
            modifier = Modifier
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = "#",
                color = ColorYellow,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun TableCenter(
    playedCards: List<PlayedCard>,
    players: List<de.nikki.schafbuckplay.model.Player>,
    trumpMode: TrumpMode
) {
    Card(
        modifier = Modifier
            .padding(12.dp),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = ColorBlueGrey
        )
    ) {
        Column(
            modifier = Modifier
                .padding(horizontal = 28.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = "Tisch",
                color = ColorYellow,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "Spielform: ${trumpMode.displayName()}",
                color = Color.White,
                fontSize = 20.sp
            )

            Spacer(modifier = Modifier.height(12.dp))

            if (playedCards.isEmpty()) {
                Text(
                    text = "Noch keine Karten gespielt",
                    color = Color.LightGray,
                    fontSize = 14.sp
                )
            } else {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    playedCards.forEach { playedCard ->
                        val playerName = players
                            .firstOrNull { it.id == playedCard.playerId }
                            ?.name
                            ?:"?"

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = playerName,
                                color = Color.LightGray,
                                fontSize = 12.sp
                            )

                            PlayingCardView(
                                card = playedCard.card,
                                isTrump = isTrump(
                                    card = playedCard.card,
                                    trumpMode = trumpMode
                                )
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun HandCardsRow(
    cards: List<PlayingCard>,
    legalCards: List<PlayingCard>,
    trumpMode: TrumpMode,
    onCardSelected: (PlayingCard) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.Center
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            cards.forEach { card ->
                val isLegal = legalCards.contains(card)
                val cardIsTrump = isTrump(
                    card = card,
                    trumpMode = trumpMode
                )

                PlayingCardView(
                    card = card,
                    isEnabled = isLegal,
                    isTrump = cardIsTrump,
                    onClick = { if (isLegal) onCardSelected(card) }
                )
            }
        }
    }
}

@Composable
fun PlayingCardView(
    card: PlayingCard,
    isEnabled: Boolean = true,
    isTrump: Boolean = false,
    onClick: (() -> Unit)? = null
) {
    Card(
        modifier = Modifier
            .width(64.dp)
            .height(94.dp)
            .padding(2.dp)
            .then(
                if (onClick != null && isEnabled) {
                    Modifier.clickable { onClick() }
                } else {
                    Modifier
                }
            ),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = when {
                !isEnabled -> ColorLightGrey
                isTrump -> ColorBeige
                else -> Color.White
            }
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = card.rank.shortName,
                color = if (isEnabled) Color.Black else Color.DarkGray,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = card.suit.symbol,
                color = if (isEnabled) Color.Black else Color.DarkGray,
                fontSize = 24.sp
            )

            if (isTrump) {
                Text(
                    text = "T",
                    color = ColorGold,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun PredictionSection(
    gameState: GameState,
    onPredictionSelected: (Int) -> Unit
) {
    val currentPredictionPlayer = gameState.predictionPlayerId
    val allowedPredictions = getAllowedPredictions(gameState)

    Column(
        modifier = Modifier
            .horizontalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (currentPredictionPlayer == 0) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val tricksPerRound = gameState.hands.values.firstOrNull()?.size ?: 8
                for (prediction in 0..tricksPerRound) {
                    val isAllowed = allowedPredictions.contains(prediction)

                    Button(
                        onClick = { onPredictionSelected(prediction) },
                        enabled = isAllowed,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.White,
                            contentColor = Color.Black,
                            disabledContainerColor = ColorLightGrey,
                            disabledContentColor = Color.DarkGray
                        )
                    ) {
                        Text(
                            text = prediction.toString()
                        )
                    }
                }
            }
        } else {
            Text(
                text = "Bot denkt nach..",
                color = Color.LightGray,
                fontSize = 16.sp
            )
        }
    }
}

@Composable
fun TrumpAnnouncementSection(
    onSuitSelected: (Suit) -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Trumpf ansagen:",
            color = Color.White,
            fontSize = 16.sp
        )

        Spacer(modifier = Modifier.height(6.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Suit.entries.forEach { suit ->
                Button(
                    onClick = { onSuitSelected(suit) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ColorYellow,
                        contentColor = Color.Black
                    )
                ) {
                    Text(text = suit.displayName)
                }
            }
        }
    }
}