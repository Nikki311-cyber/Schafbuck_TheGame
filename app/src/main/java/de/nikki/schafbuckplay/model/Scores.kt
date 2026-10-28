package de.nikki.schafbuckplay.model

fun calculateRoundScores(gameState: GameState): GameState {
    return if (gameState.trumpMode == TrumpMode.Ramsch) { calculateRamschScores(gameState) }
    else { calculateNormalScores(gameState) }
}

private fun calculateNormalScores(gameState: GameState): GameState {
    val updatedScores = gameState.scores.toMutableMap()
    val roundScores = mutableMapOf<Int, Int>()

    for (player in gameState.players) {
        val playerId = player.id
        val wonTricks = gameState.completedTricks.count { it.winnerPlayerId == playerId }
        val prediction = gameState.predictions[playerId] ?:0

        var roundPoints = wonTricks
        if (wonTricks == prediction) roundPoints += 15

        roundScores[playerId] = roundPoints
        updatedScores[playerId] = (updatedScores[playerId] ?:0) + roundPoints
    }

    return gameState.copy(
        scores = updatedScores,
        lastRoundScores = roundScores,
        scoresAlreadyCalculated = true
    )
}

private fun getCardValue(rank: Rank): Int {
    return when (rank) {
        Rank.ACE -> 11
        Rank.TEN -> 10
        Rank.KING -> 4
        Rank.OVER -> 3
        Rank.UNDER -> 2
        else -> 0
    }
}

private fun calculateRamschScores(gameState: GameState): GameState {
    val updatedScores = gameState.scores.toMutableMap()
    val roundScores = mutableMapOf<Int, Int>()

    val tricksPerPlayer = gameState.players.associate { player ->
        player.id to gameState.completedTricks.count { it.winnerPlayerId == player.id}
    }

    val cardPointsPerPlayer = gameState.players.associate { player ->
        player.id to gameState.completedTricks
            .filter { it.winnerPlayerId == player.id }
            .sumOf { trick -> trick.cards.sumOf { getCardValue(it.card.rank) } }
    }

    val sortedPlayers = gameState.players.sortedWith(
        compareBy<Player> { tricksPerPlayer[it.id] ?:0 }
            .thenBy { cardPointsPerPlayer[it.id] ?:0 }
    )

    val ramschPoints = listOf(15, 10, 5, 0)

    sortedPlayers.forEachIndexed { index, player ->
        val points = ramschPoints[index]
        roundScores[player.id] = points
        updatedScores[player.id] = (updatedScores[player.id] ?:0) + points
    }

    return gameState.copy(
        scores = updatedScores,
        lastRoundScores = roundScores,
        scoresAlreadyCalculated = true
    )
}