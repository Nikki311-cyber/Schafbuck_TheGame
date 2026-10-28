package de.nikki.schafbuckplay.model

fun getAllowedPredictions(gameState: GameState): List<Int> {
    val tricksPerRound = gameState.hands.values.firstOrNull()?.size ?: 8
    val allValues = (0..tricksPerRound).toList()

    val isLastPlayer = gameState.predictions.size == gameState.players.size - 1
    if (!isLastPlayer) return allValues

    val currentSum = gameState.predictions.values.sum()
    val forbiddenValue = tricksPerRound - currentSum

    return allValues.filter { it != forbiddenValue }
}

fun makePrediction(
    gameState: GameState,
    playerId: Int,
    prediction: Int
): GameState {
    val tricksPerRound = gameState.hands.values.firstOrNull()?.size ?: 8

    val isLastPlayer = gameState.predictions.size == gameState.players.size - 1
    if (isLastPlayer) {
        val currentSum = gameState.predictions.values.sum()
        val forbiddenValue = tricksPerRound - currentSum
        if (prediction == forbiddenValue) { return gameState }
    }

    val updatedPredictions = gameState.predictions + ( playerId to prediction )
    val nextPlayerId = getNextPlayerId(gameState.players, playerId)
    val allPlayersPredicted = updatedPredictions.size == gameState.players.size

    return if (allPlayersPredicted) {
        gameState.copy(
            predictions = updatedPredictions,
            isPredictionPhase = false
        )
    } else {
        gameState.copy(
            predictions = updatedPredictions,
            predictionPlayerId = nextPlayerId
        )
    }
}