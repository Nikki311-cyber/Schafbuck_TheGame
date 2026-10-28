package de.nikki.schafbuckplay.model

fun isTrump(
    card: Card,
    trumpMode: TrumpMode
): Boolean {
    return when (trumpMode) {
        TrumpMode.NoTrump -> {
            false
        }

        is TrumpMode.SuitTrump -> {
            card.rank == Rank.OVER ||
                    card.rank == Rank.UNDER ||
                    card.suit == trumpMode.suit
        }

        TrumpMode.Geier -> {
            card.rank == Rank.OVER
        }

        TrumpMode.Wenz -> {
            card.rank == Rank.UNDER
        }

        TrumpMode.Ramsch -> {
            card.rank == Rank.OVER ||
                    card.rank == Rank.UNDER ||
                    card.suit == Suit.HEARTS
        }
    }
}