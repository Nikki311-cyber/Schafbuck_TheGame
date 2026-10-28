package de.nikki.schafbuckplay.model

fun createInitialGameState(): GameState {
    return createGameStateForRoundIndex(
        roundIndex = 0,
        roundSequence = COMPLETE_GAME_ROUNDS,
        players = createDefaultPlayers(),
        scores = mapOf(0 to 0, 1 to 0, 2 to 0, 3 to 0),
        dealerPlayerId = 3
    )
}

fun createGameStateForRoundIndex(
    roundIndex: Int,
    roundSequence: List<String>,
    players: List<Player>,
    scores: Map<Int, Int>,
    dealerPlayerId: Int
): GameState {
    val roundConfig = parseRoundConfig(roundSequence[roundIndex])
    val shuffledDeck = createSchafbuckDeck().shuffled()

    val hands = players.associate { player ->
        val playerCards = shuffledDeck
            .drop(player.id * roundConfig.cardCount)
            .take(roundConfig.cardCount)
            .let { sortCardsBasic(it) }
        player.id to playerCards
    }

    val totalCardsDealt = roundConfig.cardCount * players.size
    val remainingCards = shuffledDeck.drop(totalCardsDealt)
    val trumpMode = determineTrumpMode(roundConfig, remainingCards)

    val activePlayerId = getNextPlayerId(players, dealerPlayerId)
    val isTrumpAnnouncementRound = roundConfig.roundType == RoundType.TRUMP_ANNOUNCEMENT
    val isPredictionPhase = roundConfig.roundType != RoundType.RAMSCH

    return GameState(
        players = players,
        hands = hands,
        dealerPlayerId = dealerPlayerId,
        activePlayerId = activePlayerId,
        trumpMode = trumpMode,
        currentTrick = emptyList(),
        completedTricks = emptyList(),
        isRoundFinished = false,
        predictions = emptyMap(),
        isPredictionPhase = isPredictionPhase,
        predictionPlayerId = activePlayerId,
        scores = scores,
        scoresAlreadyCalculated = false,
        roundIndex = roundIndex,
        roundSequence = roundSequence,
        isTrumpAnnouncementRound = isTrumpAnnouncementRound,
        isFirstTrickDone = false,
        awaitingTrumpAnnouncement = false,
        trumpAnnouncerId = if (isTrumpAnnouncementRound) activePlayerId else 0
    )
}