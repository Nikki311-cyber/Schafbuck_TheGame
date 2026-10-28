package de.nikki.schafbuckplay.model

private val suitSortOrder = mapOf(
    Suit.BELLS to 0,
    Suit.HEARTS to 1,
    Suit.LEAVES to 2,
    Suit.ACORNS to 3
)

private val rankSortOrder = mapOf(
    Rank.SEVEN to 0,
    Rank.EIGHT to 1,
    Rank.NINE to 2,
    Rank.UNDER to 3,
    Rank.OVER to 4,
    Rank.KING to 5,
    Rank.TEN to 6,
    Rank.ACE to 7
)

fun sortCardsBasic(cards: List<Card>): List<Card> {
    return cards.sortedWith(
        compareBy<Card> { card ->
            suitSortOrder[card.suit] ?: 99
        }.thenBy { card ->
            rankSortOrder[card.rank] ?: 99
        }
    )
}