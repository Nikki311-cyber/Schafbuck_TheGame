package de.nikki.schafbuckplay.model

private val trumpSuitOrder = mapOf(
    Suit.BELLS to 0,
    Suit.HEARTS to 1,
    Suit.LEAVES to 2,
    Suit.ACORNS to 3
)

private val suitTrumpRankOrder = mapOf(
    Rank.SEVEN to 0,
    Rank.EIGHT to 1,
    Rank.NINE to 2,
    Rank.KING to 3,
    Rank.TEN to 4,
    Rank.ACE to 5
)

fun getTrumpStrength(
    card: Card,
    trumpMode: TrumpMode
): Int? {
    if (!isTrump(card, trumpMode)) {
        return null
    }

    return when (trumpMode) {
        TrumpMode.NoTrump -> null

        is TrumpMode.SuitTrump -> getSuitTrumpStrength(
            card = card,
            trumpSuit = trumpMode.suit
        )

        TrumpMode.Geier -> getGeierTrumpStrength(card)

        TrumpMode.Wenz -> getWenzTrumpStrength(card)

        TrumpMode.Ramsch -> getSuitTrumpStrength(
            card = card,
            trumpSuit = Suit.HEARTS
        )
    }
}

private fun getSuitTrumpStrength(
    card: Card,
    trumpSuit: Suit
): Int {
    if (card.rank == Rank.OVER) {
        return 100 + getTrumpSuitValue(card.suit)
    }

    if (card.rank == Rank.UNDER) {
        return 90 + getTrumpSuitValue(card.suit)
    }

    if (card.suit == trumpSuit) {
        return suitTrumpRankOrder[card.rank] ?: 0
    }

    return 0
}

private fun getGeierTrumpStrength(card: Card): Int {
    if (card.rank != Rank.OVER) {
        return 0
    }

    return getTrumpSuitValue(card.suit)
}

private fun getWenzTrumpStrength(card: Card): Int {
    if (card.rank != Rank.UNDER) {
        return 0
    }

    return getTrumpSuitValue(card.suit)
}

private fun getTrumpSuitValue(suit: Suit): Int {
    return trumpSuitOrder[suit] ?: 0
}