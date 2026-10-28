package de.nikki.schafbuckplay.model

import android.content.Context
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private const val SAVE_PREFS_NAME = "schafbuck_save"
private const val SAVE_KEY_GAME = "current_game"

private val json = Json {
    ignoreUnknownKeys = true
    encodeDefaults = true
}

fun saveGame(context: Context, gameState: GameState) {
    context.getSharedPreferences(SAVE_PREFS_NAME, Context.MODE_PRIVATE)
        .edit()
        .putString(SAVE_KEY_GAME, json.encodeToString(gameState))
        .apply()
}

fun loadGame(context: Context): GameState? {
    val jsonString = context.getSharedPreferences(SAVE_PREFS_NAME, Context.MODE_PRIVATE)
        .getString(SAVE_KEY_GAME, null) ?: return null

    return try {
        json.decodeFromString<GameState>(jsonString)
    } catch (error: Exception) { null }
}

fun hasSavedGame(context: Context): Boolean {
    return context.getSharedPreferences(SAVE_PREFS_NAME, Context.MODE_PRIVATE)
        .contains(SAVE_KEY_GAME)
}

fun clearSavedGame(context: Context) {
    context.getSharedPreferences(SAVE_PREFS_NAME, Context.MODE_PRIVATE)
        .edit()
        .remove(SAVE_KEY_GAME)
        .apply()
}