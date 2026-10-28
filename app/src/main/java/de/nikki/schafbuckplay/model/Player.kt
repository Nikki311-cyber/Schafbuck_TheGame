package de.nikki.schafbuckplay.model

import kotlinx.serialization.Serializable

@Serializable
data class Player(
    val id: Int,
    val name: String,
    val isHuman: Boolean
)

fun createDefaultPlayers(): List<Player> {
    return listOf(
        Player(id = 0, name = "Du", isHuman = true),
        Player(id = 1, name = "Bot 1", isHuman = false),
        Player(id = 2, name = "Bot 2", isHuman = false),
        Player(id = 3, name = "Bot 3", isHuman = false)
    )
}