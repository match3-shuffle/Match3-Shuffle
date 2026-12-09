package com.example.game

const val BOARD_SIZE = 8
const val NUM_FRUIT_TYPES = 7

enum class FruitType(
    val displayName: String,
    val shortLabel: String
) {
    STRAWBERRY("Crimson Ruby", "Ruby"),
    LEMON("Golden Citrine", "Citrine"),
    LIME("Royal Emerald", "Emerald"),
    BLUEBERRY("Ice Sapphire", "Sapphire"),
    GRAPE("Violet Amethyst", "Amethyst"),
    TANGERINE("Fire Amber", "Amber"),
    DRAGONFRUIT("Prism Tourmaline", "Tourmaline")
}

enum class SpecialPower {
    NONE,
    FLAME,      // 4-in-a-row: clears 3x3 area
    STARBURST,  // L or T shape: clears entire row & column
    HYPERNOVA   // 5-in-a-row: clears all fruits of swapped color
}

data class GridPos(val row: Int, val col: Int)

data class Tile(
    val id: Long,
    val fruit: FruitType,
    val special: SpecialPower = SpecialPower.NONE
)

enum class GamePhase {
    IDLE,
    SWAPPING,
    EXPLODING,
    CASCADING,
    SHUFFLING
}

data class MatchGroup(
    val positions: Set<GridPos>,
    val fruit: FruitType,
    val spawnSpecial: SpecialPower,
    val anchor: GridPos
)

data class SwapAnimation(
    val id: Long,
    val from: GridPos,
    val to: GridPos,
    val isReject: Boolean,
    val initialProgress: Float = 0f
)

data class BurstEffect(
    val id: Long,
    val row: Int,
    val col: Int,
    val fruit: FruitType,
    val special: SpecialPower
)

data class LaserLineEffect(
    val id: Long,
    val row: Int,
    val col: Int,
    val horizontal: Boolean,
    val vertical: Boolean
)

data class ScorePopup(
    val id: Long,
    val row: Int,
    val col: Int,
    val points: Int,
    val combo: Int
)

data class GameUiState(
    val board: List<List<Tile>> = emptyList(),
    val spawnStartRows: Map<Long, Float> = emptyMap(),
    val selectedCell: GridPos? = null,
    val phase: GamePhase = GamePhase.IDLE,
    val swapAnimation: SwapAnimation? = null,
    val explodingPositions: Set<GridPos> = emptySet(),
    val burstEffects: List<BurstEffect> = emptyList(),
    val laserEffects: List<LaserLineEffect> = emptyList(),
    val scorePopups: List<ScorePopup> = emptyList(),
    val score: Long = 0L,
    val highScore: Long = 0L,
    val comboCount: Int = 0,
    val bestCombo: Int = 0,
    val shuffleCount: Int = 0,
    val validMovesAvailable: Int = 0,
    val isLiteRtActive: Boolean = false,
    val integrityVerified: Boolean = true,
    val integrityNoticePending: Boolean = false,
    val hapticsEnabled: Boolean = true,
    val showShuffleBanner: Boolean = false,
    val showRulesDialog: Boolean = false
)
