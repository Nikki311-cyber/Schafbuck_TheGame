package de.nikki.schafbuckplay.model

import kotlinx.serialization.Serializable

@Serializable
data class PlayedCard(
    val playerId: Int,
    val card: Card
)

@Serializable
data class CompletedTrick(
    val cards: List<PlayedCard>,
    val winnerPlayerId: Int
)

@Serializable
data class GameState(
    val players: List<Player>,
    val hands: Map<Int, List<Card>>,
    val dealerPlayerId: Int,
    val activePlayerId: Int,
    val trumpMode: TrumpMode,
    val currentTrick: List<PlayedCard>,
    val completedTricks: List<CompletedTrick>,
    val isRoundFinished: Boolean,
    val predictions: Map<Int, Int> = emptyMap(),
    val isPredictionPhase: Boolean = true,
    val predictionPlayerId: Int = 1,
    val scores: Map<Int, Int> = mapOf( 0 to 0, 1 to 0, 2 to 0, 3 to 0 ),
    val scoresAlreadyCalculated: Boolean = false,
    val roundIndex: Int = 0,
    val roundSequence: List<String> = SIMPLE_GAME_ROUNDS,
    val isTrumpAnnouncementRound: Boolean = false,
    val isFirstTrickDone: Boolean = false,
    val awaitingTrumpAnnouncement: Boolean = false,
    val trumpAnnouncerId: Int = 0,
    val lastRoundScores: Map<Int, Int> = emptyMap()
)