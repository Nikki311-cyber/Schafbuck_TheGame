package de.nikki.schafbuckplay.model

import kotlinx.serialization.Serializable

@Serializable
sealed class TrumpMode {
    @Serializable
    data object NoTrump : TrumpMode()

    @Serializable
    data class SuitTrump(
        val suit: Suit
    ) : TrumpMode()

    @Serializable
    data object Geier : TrumpMode()

    @Serializable
    data object Wenz : TrumpMode()

    @Serializable
    data object Ramsch : TrumpMode()
}

fun TrumpMode.displayName(): String {
    return when (this) {
        TrumpMode.NoTrump -> "Kein Trumpf"

        is TrumpMode.SuitTrump -> {
            "${suit.displayName} ist Trumpf"
        }

        TrumpMode.Geier -> "Geier"

        TrumpMode.Wenz -> "Wenz"

        TrumpMode.Ramsch -> "Ramsch"
    }
}