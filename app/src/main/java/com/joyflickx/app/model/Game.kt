package com.joyflickx.app.model

enum class GameCategory(val label: String) {
    ALL("All Games"),
    ARCADE_RUNNER("Arcade & Runner"),
    RACING_DRIVING("Racing & Driving"),
    PUZZLE("Puzzle"),
    ADVENTURE_SKILL("Adventure & Skill"),
    FRIENDS_MULTIPLAYER("Multiplayer")
}

data class StudioGameDefinition(
    val slotNumber: Int,
    val slug: String,
    val title: String,
    val category: GameCategory,
    val shortDescription: String,
    val controlsSummary: String,
    val accentHex: String = "#258BFA",
    val secondaryHex: String = "#101216",
    val levelCount: Int = 5,
    val hasCoins: Boolean = true,
    val isMultiplayer: Boolean = false,
    val version: String = "1.0.0"
)
