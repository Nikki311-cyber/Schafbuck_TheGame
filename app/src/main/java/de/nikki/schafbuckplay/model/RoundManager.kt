package de.nikki.schafbuckplay.model

enum class RoundType {
    NORMAL,
    GEIER,
    WENZ,
    RAMSCH,
    TRUMP_ANNOUNCEMENT
}

data class RoundConfig(
    val cardCount: Int,
    val roundType: RoundType
)

val COMPLETE_GAME_ROUNDS = listOf(
    "1", "2", "3", "4", "5", "6", "7", "8",
    "O", "U", "R",
    "T", "T", "T", "T",
    "R", "U", "O",
    "8", "7", "6", "5", "4", "3", "2", "1"
)
val SIMPLE_GAME_ROUNDS = listOf("O", "U", "R", "T")

fun parseRoundConfig(round: String): RoundConfig {
    return when (round) {
        "O" -> RoundConfig(cardCount = 8, roundType = RoundType.GEIER)
        "U" -> RoundConfig(cardCount = 8, roundType = RoundType.WENZ)
        "R" -> RoundConfig(cardCount = 8, roundType = RoundType.RAMSCH)
        "T" -> RoundConfig(cardCount = 8, roundType = RoundType.TRUMP_ANNOUNCEMENT)
        else -> RoundConfig(cardCount = round.toInt(), roundType = RoundType.NORMAL)
    }
}

fun determineTrumpMode(
    roundConfig: RoundConfig,
    remainingCards: List<Card>
): TrumpMode {
    return when (roundConfig.roundType) {
        RoundType.GEIER -> TrumpMode.Geier
        RoundType.WENZ -> TrumpMode.Wenz
        RoundType.RAMSCH -> TrumpMode.Ramsch
        RoundType.TRUMP_ANNOUNCEMENT -> TrumpMode.NoTrump
        RoundType.NORMAL -> {
            if (remainingCards.isEmpty()) {
                TrumpMode.SuitTrump(Suit.entries.random())
            } else {
                val topCard = remainingCards.first()
                when (topCard.rank) {
                    Rank.OVER -> TrumpMode.Geier
                    Rank.UNDER -> TrumpMode.Wenz
                    else -> TrumpMode.SuitTrump(topCard.suit)
                }
            }
        }
    }
}