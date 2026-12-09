package com.example

import com.example.game.BOARD_SIZE
import com.example.game.BejeweledEngine
import com.example.game.FruitType
import com.example.game.GridPos
import com.example.game.SpecialPower
import com.example.game.Tile
import com.example.ml.BoardAdvisor
import com.example.security.SessionIntegrityGuard
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class Match3EngineTest {

    private val stubAdvisor = object : BoardAdvisor {
        override val isLiteRtReady: Boolean = true
        override fun sampleAdaptiveFruit(
            board: List<List<Tile>>,
            targetRow: Int,
            targetCol: Int,
            validMovesCount: Int,
            comboStep: Int,
            random: Random
        ): FruitType = FruitType.entries[(targetRow + targetCol + random.nextInt(7)) % 7]

        override fun scoreBoardPlayability(
            board: List<List<Tile>>,
            validMovesCount: Int,
            comboStep: Int
        ): Float = validMovesCount.toFloat()
    }

    @Test
    fun `initial board is 8x8 with zero auto matches and playable moves`() {
        val engine = BejeweledEngine(Random(42))
        val board = engine.createInitialBoard(stubAdvisor)
        assertEquals(8, board.size)
        assertEquals(64, board.flatten().size)
        assertTrue(engine.findMatchGroups(board).isEmpty())
        assertTrue(engine.findValidMoves(board).isNotEmpty())
    }

    @Test
    fun `invalid swap yields null resolution and creates no points`() {
        val engine = BejeweledEngine(Random(7))
        val board = List(BOARD_SIZE) { r ->
            List(BOARD_SIZE) { c ->
                Tile(id = (r * 8 + c + 1).toLong(), fruit = FruitType.entries[(r * 2 + c) % 7])
            }
        }
        val swapped = engine.swap(board, GridPos(0, 0), GridPos(0, 1))
        val step = engine.resolveSwapOrMatches(swapped, GridPos(0, 0), GridPos(0, 1), 1)
        assertNull(step)
    }

    @Test
    fun `match 4 spawns FLAME and match 5 spawns HYPERNOVA`() {
        val engine = BejeweledEngine(Random(1))
        val grid = MutableList(BOARD_SIZE) { r ->
            MutableList(BOARD_SIZE) { c ->
                Tile(id = (r * 8 + c + 1).toLong(), fruit = FruitType.entries[(r * 3 + c) % 5 + 2])
            }
        }
        // Row 0: 4 strawberries
        for (c in 0..3) grid[0][c] = Tile(id = 100L + c, fruit = FruitType.STRAWBERRY)
        // Row 4: 5 lemons
        for (c in 1..5) grid[4][c] = Tile(id = 200L + c, fruit = FruitType.LEMON)

        val groups = engine.findMatchGroups(grid.map { it.toList() })
        assertEquals(2, groups.size)
        assertTrue(groups.any { it.spawnSpecial == SpecialPower.FLAME })
        assertTrue(groups.any { it.spawnSpecial == SpecialPower.HYPERNOVA })
    }

    @Test
    fun `smart shuffle resolves deadlocked board into playable moves`() {
        val engine = BejeweledEngine(Random(99))
        val deadlocked = List(BOARD_SIZE) { r ->
            List(BOARD_SIZE) { c ->
                Tile(id = (r * 8 + c + 1).toLong(), fruit = FruitType.entries[(r * 3 + c) % 7])
            }
        }
        assertTrue(engine.findValidMoves(deadlocked).isEmpty())
        val reshuffled = engine.findSmartShuffle(deadlocked, stubAdvisor)
        assertTrue(engine.findMatchGroups(reshuffled).isEmpty())
        assertTrue(engine.findValidMoves(reshuffled).isNotEmpty())
    }

    @Test
    fun `session integrity guard rejects score tampering`() {
        val engine = BejeweledEngine(Random(3))
        val board = engine.createInitialBoard(stubAdvisor)
        val guard = SessionIntegrityGuard()
        guard.resetSession(board)

        assertTrue(guard.commitVerifiedStep(board, 150L, 150L))
        // Forged score jump should fail verification
        assertFalse(guard.commitVerifiedStep(board, 150L, 99999L))
        // Negative delta should fail verification
        assertFalse(guard.commitVerifiedStep(board, -50L, 100L))
        assertNotNull(guard.boardFingerprint(board))
    }

    @Test
    fun `vertical swipe up match resolves cleanly and gravity assigns exact spawn origins`() {
        val engine = BejeweledEngine(Random(12))
        val grid = MutableList(BOARD_SIZE) { r ->
            MutableList(BOARD_SIZE) { c ->
                Tile(id = (r * 8 + c + 1).toLong(), fruit = FruitType.entries[(r * 3 + c) % 5 + 2])
            }
        }
        // Set up horizontal 4-match after swiping UP from (4, 3) to (3, 3)
        grid[3][1] = Tile(id = 301L, fruit = FruitType.STRAWBERRY)
        grid[3][2] = Tile(id = 302L, fruit = FruitType.STRAWBERRY)
        grid[3][3] = Tile(id = 303L, fruit = FruitType.LEMON)
        grid[3][4] = Tile(id = 304L, fruit = FruitType.STRAWBERRY)
        grid[4][3] = Tile(id = 305L, fruit = FruitType.STRAWBERRY)

        val board = grid.map { it.toList() }
        val swappedUp = engine.swap(board, GridPos(4, 3), GridPos(3, 3))
        val step = engine.resolveSwapOrMatches(swappedUp, GridPos(4, 3), GridPos(3, 3), 1)
        assertNotNull(step)
        assertEquals(1, step!!.specialCreations.size)
        val createdSpecial = step.specialCreations.values.first()
        assertEquals(SpecialPower.FLAME, createdSpecial.special)

        val gravity = engine.applyGravityAndRefillWithOrigins(swappedUp, step, stubAdvisor, 1)
        // Newly forged special fruit must originate at its match row (3.0f), NOT above row 0
        assertEquals(3f, gravity.spawnStartRows[createdSpecial.id])

        // Column 1 lost 1 tile at row 3, so new tile at row 0 must spawn at -1.0f
        val newCol1Tile = gravity.board[0][1]
        assertEquals(-1f, gravity.spawnStartRows[newCol1Tile.id])
    }
}
