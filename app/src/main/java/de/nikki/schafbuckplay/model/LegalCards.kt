package de.nikki.schafbuckplay.model

import androidx.compose.ui.platform.WindowRecomposerPolicy

private val noTrumpRankOrder = mapOf(
    Rank.SEVEN to 0,
    Rank.EIGHT to 1,
    Rank.NINE to 2,
    Rank.UNDER to 3,
    Rank.OVER to 4,
    Rank.KING to 5,
    Rank.TEN to 6,
    Rank.ACE to 7
)

fun getLegalCardsWithoutTrump(
    hand: List<Card>,
    currentTrick: List<PlayedCard>
): List<Card> {
    if (currentTrick.isEmpty()) {
        return hand
    }

    val leadingSuit = currentTrick.first().card.suit

    val cardsOfLeadingSuit = hand.filter { card ->
        card.suit == leadingSuit
    }

    if (cardsOfLeadingSuit.isEmpty()) {
        return hand
    }

    val currentlyWinningCard = currentTrick
        .map { playedCard -> playedCard.card }
        .filter { card -> card.suit == leadingSuit }
        .maxBy { card -> getNoTrumpRankValue(card.rank) }

    val cardsThatCanOvertake = cardsOfLeadingSuit.filter { card ->
        getNoTrumpRankValue(card.rank) > getNoTrumpRankValue(currentlyWinningCard.rank)
    }

    return if (cardsThatCanOvertake.isNotEmpty()) cardsThatCanOvertake else cardsOfLeadingSuit
}

fun getNoTrumpRankValue(rank: Rank): Int {
    return noTrumpRankOrder[rank] ?: 0
}

fun getLegalCardsWithTrump(
    hand: List<Card>,
    currentTrick: List<PlayedCard>,
    trumpMode: TrumpMode,
    isFirstTrickOfTrumpRound: Boolean = false
): List<Card> {
    if (hand.isEmpty()) return emptyList()
    if (isFirstTrickOfTrumpRound) return getLegalCardsFirstTrickTrumpRound(hand, currentTrick)
    if (currentTrick.isEmpty()) return hand

    if (trumpMode == TrumpMode.Ramsch) return getLegalCardsRamsch(hand, currentTrick)

    val leadingCard = currentTrick.first().card
    return if (isTrump(leadingCard, trumpMode)) {
        getLegalCardsWhenTrumpWasLed(hand, currentTrick, trumpMode)
    } else {
        getLegalCardsWhenNormalSuitWasLed(hand, currentTrick, trumpMode)
    }
}

private fun getLegalCardsFirstTrickTrumpRound(
    hand: List<Card>,
    currentTrick: List<PlayedCard>
): List<Card> {
    if (currentTrick.isEmpty()) {
        val nonStamm = hand.filter { it.rank != Rank.OVER && it.rank != Rank.UNDER }
        return nonStamm.ifEmpty { hand }
    }

    val leadingSuit = currentTrick.first().card.suit
    val suitCardsNonStamm = hand.filter { card ->
        card.suit == leadingSuit && card.rank != Rank.OVER && card.rank != Rank.UNDER
    }

    return if (suitCardsNonStamm.isNotEmpty()) suitCardsNonStamm else hand
}

private fun getLegalCardsRamsch(
    hand: List<Card>,
    currentTrick: List<PlayedCard>
): List<Card> {
    val leadingCard = currentTrick.first().card
    val leadingCardIsTrump = isTrump(leadingCard, TrumpMode.Ramsch)

    return if (leadingCardIsTrump) {
        val trumpCardsInHand = hand.filter { card -> isTrump(card, TrumpMode.Ramsch) }
        if (trumpCardsInHand.isNotEmpty()) trumpCardsInHand else hand
    } else {
        val cardsOfLeadingSuit = hand.filter { card ->
            card.suit == leadingCard.suit && !isTrump(card,TrumpMode.Ramsch)
        }
        if (cardsOfLeadingSuit.isNotEmpty()) cardsOfLeadingSuit else hand
    }
}

private fun getLegalCardsWhenTrumpWasLed(
    hand: List<Card>,
    currentTrick: List<PlayedCard>,
    trumpMode: TrumpMode,
): List<Card> {
    val trumpCardsInHand = hand.filter { card ->
        isTrump(card, trumpMode)
    }

    if (trumpCardsInHand.isEmpty()) {
        return hand
    }

    val highestTrumpInTrick = currentTrick
        .map { playedCard -> playedCard.card }
        .filter { card -> isTrump(card, trumpMode) }
        .maxByOrNull { card -> getTrumpStrength(card, trumpMode) ?: -1 }

    if (highestTrumpInTrick == null) return trumpCardsInHand

    val highestTrumpStrength = getTrumpStrength(
        card = highestTrumpInTrick,
        trumpMode = trumpMode
    ) ?: -1

    val trumpCardsThatCanOvertake = trumpCardsInHand.filter { card ->
        val cardStrength = getTrumpStrength(card = card, trumpMode = trumpMode) ?: -1

        cardStrength > highestTrumpStrength
    }

    return if (trumpCardsThatCanOvertake.isNotEmpty()) trumpCardsThatCanOvertake else trumpCardsInHand
}

private fun getLegalCardsWhenNormalSuitWasLed(
    hand: List<Card>,
    currentTrick: List<PlayedCard>,
    trumpMode: TrumpMode
): List<Card> {
    val leadingSuit = currentTrick.first().card.suit

    val normalSuitCardsInHand = hand.filter { card -> card.suit == leadingSuit && !isTrump(card, trumpMode) }

    if (normalSuitCardsInHand.isNotEmpty()) {
        return getLegalNormalSuitCards(
            cardsOfLeadingSuit = normalSuitCardsInHand,
            currentTrick = currentTrick,
            leadingSuit = leadingSuit,
            trumpMode = trumpMode
        )
    }

    val trumpCardsInHand = hand.filter { card -> isTrump(card, trumpMode) }

    if (trumpCardsInHand.isNotEmpty()) {
        return getLegalTrumpCardsWhenNormalSuitWasLed(
            trumpCardsInHand = trumpCardsInHand,
            currentTrick = currentTrick,
            trumpMode = trumpMode
        )
    }

    return hand
}

private fun getLegalNormalSuitCards(
    cardsOfLeadingSuit: List<Card>,
    currentTrick: List<PlayedCard>,
    leadingSuit: Suit,
    trumpMode: TrumpMode
): List<Card> {
    val trumpIsWinning = currentTrick.any { isTrump(it.card, trumpMode) }
    if (trumpIsWinning) return cardsOfLeadingSuit

    val highestNormalSuitCardInTrick = currentTrick
        .map { playedCard -> playedCard.card }
        .filter { card -> card.suit == leadingSuit && !isTrump(card, trumpMode) }
        .maxByOrNull { card -> getNoTrumpRankValue(card.rank) }

    if (highestNormalSuitCardInTrick == null) return cardsOfLeadingSuit

    val cardsThatCanOvertake = cardsOfLeadingSuit.filter { card ->
        getNoTrumpRankValue(card.rank) > getNoTrumpRankValue(highestNormalSuitCardInTrick.rank)
    }

    return if (cardsThatCanOvertake.isNotEmpty()) cardsThatCanOvertake else cardsOfLeadingSuit
}

private fun getLegalTrumpCardsWhenNormalSuitWasLed(
    trumpCardsInHand: List<Card>,
    currentTrick: List<PlayedCard>,
    trumpMode: TrumpMode
): List<Card> {
    val highestTrumpInTrick = currentTrick
        .map { playedCard -> playedCard.card }
        .filter { card -> isTrump(card, trumpMode) }
        .maxByOrNull { card -> getTrumpStrength(card, trumpMode) ?: -1 }

    if (highestTrumpInTrick == null) return trumpCardsInHand

    val highestTrumpStrength = getTrumpStrength(
        card = highestTrumpInTrick,
        trumpMode = trumpMode
    ) ?: -1

    val trumpCardsThatCanOvertake = trumpCardsInHand.filter { card ->
        val cardStrength = getTrumpStrength(card = card, trumpMode = trumpMode) ?: -1

        cardStrength > highestTrumpStrength
    }

    return if (trumpCardsThatCanOvertake.isNotEmpty()) trumpCardsThatCanOvertake else trumpCardsInHand
}