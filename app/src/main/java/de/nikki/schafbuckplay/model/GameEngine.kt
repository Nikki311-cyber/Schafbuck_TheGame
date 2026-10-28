package de.nikki.schafbuckplay.model

fun playCard(
    gameState: GameState,
    playerId: Int,
    card: Card
): GameState {
    if (gameState.isRoundFinished) return gameState
    if (gameState.activePlayerId != playerId) return gameState
    if (gameState.currentTrick.size >= gameState.players.size) return gameState

    val currentHand = gameState.hands[playerId].orEmpty()

    if (!currentHand.contains(card)) return gameState

    val legalCards = getLegalCardsWithTrump(
        hand = currentHand,
        currentTrick = gameState.currentTrick,
        trumpMode = gameState.trumpMode,
        isFirstTrickOfTrumpRound = gameState.isTrumpAnnouncementRound && !gameState.isFirstTrickDone
    )
    if (!legalCards.contains(card)) return gameState

    val updatedHand = currentHand - card
    val updatedHands = gameState.hands.toMutableMap()
    updatedHands[playerId] = updatedHand

    val updatedTrick = gameState.currentTrick + PlayedCard(
        playerId = playerId,
        card = card
    )
    val nextPlayerId = getNextPlayerId(
        players = gameState.players,
        currentPlayerId = playerId
    )

    return gameState.copy(
        hands = updatedHands,
        currentTrick = updatedTrick,
        activePlayerId = nextPlayerId
    )
}

fun getNextPlayerId(
    players: List<Player>,
    currentPlayerId: Int
): Int {
    val currentIndex = players.indexOfFirst { it.id == currentPlayerId }

    if (currentIndex == -1) {
        return players.first().id
    }

    val nextIndex = (currentIndex + 1) % players.size
    return players[nextIndex].id
}

fun playBotTurnIfNeeded(
    gameState: GameState
): GameState {
    if (gameState.isRoundFinished) return gameState

    val activePlayer = gameState.players.firstOrNull { it.id == gameState.activePlayerId }
        ?: return gameState

    if (activePlayer.isHuman) return gameState
    if (gameState.currentTrick.size >= gameState.players.size) return gameState

    val botHand = gameState.hands[activePlayer.id].orEmpty()
    if (botHand.isEmpty()) return gameState

    val legalCards = getLegalCardsWithTrump(
        hand = botHand,
        currentTrick = gameState.currentTrick,
        trumpMode = gameState.trumpMode,
        isFirstTrickOfTrumpRound = gameState.isTrumpAnnouncementRound && !gameState.isFirstTrickDone
    )

    val selectedCard = legalCards.random()

    return playCard(
        gameState = gameState,
        playerId = activePlayer.id,
        card = selectedCard
    )
}

fun isTrickComplete(gameState: GameState): Boolean {
    return gameState.currentTrick.size == gameState.players.size
}

fun determineTrickWinnerWithoutTrump(
    trick: List<PlayedCard>
): Int {
    if (trick.isEmpty()) {
        error("Cannot determine winner of an empty trick.")
    }

    val leadingSuit = trick.first().card.suit

    val winningCard = trick
        .filter { playedCard ->
            playedCard.card.suit == leadingSuit
        }
        .maxBy { playedCard ->
            getNoTrumpRankValue(playedCard.card.rank)
        }

    return winningCard.playerId
}

fun determineTrickWinnerWithTrump(
    trick: List<PlayedCard>,
    trumpMode: TrumpMode
): Int {
    if (trick.isEmpty()) {
        error("Cannot determine winner of an empty trick.")
    }

    val playedTrumpCards = trick.filter { playedCard ->
        isTrump(
            card = playedCard.card,
            trumpMode = trumpMode
        )
    }

    if (playedTrumpCards.isNotEmpty()) {
        val winningTrumpCard = playedTrumpCards.maxBy { playedCard ->
            getTrumpStrength(
                card = playedCard.card,
                trumpMode = trumpMode
            ) ?: -1
        }

        return winningTrumpCard.playerId
    }

    return determineTrickWinnerWithoutTrump(trick)
}

fun completeCurrentTrickIfNeeded(
    gameState: GameState
): GameState {
    if (!isTrickComplete(gameState)) return gameState

    val winnerPlayerId = determineTrickWinnerWithTrump(
        trick = gameState.currentTrick,
        trumpMode = gameState.trumpMode
    )

    val completedTrick = CompletedTrick(
        cards = gameState.currentTrick,
        winnerPlayerId = winnerPlayerId
    )

    if (gameState.isTrumpAnnouncementRound && !gameState.isFirstTrickDone) {
        return gameState.copy(
            currentTrick = emptyList(),
            completedTricks = gameState.completedTricks + completedTrick,
            activePlayerId = winnerPlayerId,
            isFirstTrickDone = true,
            awaitingTrumpAnnouncement = true
        )
    }

    return gameState.copy(
        currentTrick = emptyList(),
        completedTricks = gameState.completedTricks + completedTrick,
        activePlayerId = winnerPlayerId
    )
}

fun announceTrump(
    gameState: GameState,
    suit: Suit
): GameState {
    return gameState.copy(
        trumpMode = TrumpMode.SuitTrump(suit),
        awaitingTrumpAnnouncement = false
    )
}

fun finishRoundIfNeeded(
    gameState: GameState
): GameState {
    if (gameState.isRoundFinished) return gameState

    if (gameState.currentTrick.isNotEmpty()) return gameState

    val allHandsAreEmpty = gameState.players.all { player ->
        gameState.hands[player.id].orEmpty().isEmpty()
    }

    if (!allHandsAreEmpty) return gameState

    return gameState.copy(isRoundFinished = true)
}