package de.nikki.schafbuckplay.model

import kotlinx.serialization.Serializable

@Serializable
enum class Suit(
    val displayName: String,
    val symbol: String
) {
    BELLS("Schellen", "S"),
    HEARTS("Herz", "H"),
    LEAVES("Blatt", "B"),
    ACORNS("Eichel", "E")
}

@Serializable
enum class Rank(
    val displayName: String,
    val shortName: String
) {
    SEVEN("Sieben", "7"),
    EIGHT("Acht", "8"),
    NINE("Neun", "9"),
    UNDER("Unter", "U"),
    OVER("Ober", "O"),
    KING("König", "K"),
    TEN("Zehn", "10"),
    ACE("Ass", "A")
}

@Serializable
data class Card(
    val suit: Suit,
    val rank: Rank
) {
    val displayName: String
        get() = "${suit.displayName} ${rank.displayName}"

    val shortName: String
        get() = "${rank.shortName} ${suit.symbol}"
}

fun createSchafbuckDeck(): List<Card> {
    return Suit.entries.flatMap { suit ->
        Rank.entries.map { rank ->
            Card(
                suit = suit,
                rank = rank
            )
        }
    }
}