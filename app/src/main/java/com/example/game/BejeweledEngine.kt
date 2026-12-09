package com.example.game

import com.example.ml.BoardAdvisor
import kotlin.math.abs
import kotlin.random.Random

class BejeweledEngine(
    private val random: Random = Random.Default
) {
    private var nextTileId = 1L

    fun nextId(): Long = nextTileId++

    fun createInitialBoard(advisor: BoardAdvisor): List<List<Tile>> {
        repeat(40) {
            val grid = MutableList(BOARD_SIZE) {
                MutableList(BOARD_SIZE) {
                    Tile(id = 0L, fruit = FruitType.STRAWBERRY)
                }
            }
            for (r in 0 until BOARD_SIZE) {
                for (c in 0 until BOARD_SIZE) {
                    val forbidden = mutableSetOf<FruitType>()
                    if (c >= 2 && grid[r][c - 1].fruit == grid[r][c - 2].fruit) {
                        forbidden.add(grid[r][c - 1].fruit)
                    }
                    if (r >= 2 && grid[r - 1][c].fruit == grid[r - 2][c].fruit) {
                        forbidden.add(grid[r - 1][c].fruit)
                    }
                    val allowed = FruitType.entries.filter { it !in forbidden }
                    val chosen = allowed[random.nextInt(allowed.size)]
                    grid[r][c] = Tile(id = nextId(), fruit = chosen)
                }
            }
            val immutable = grid.map { it.toList() }
            if (findMatchGroups(immutable).isEmpty() && findValidMoves(immutable).size >= 3) {
                return immutable
            }
        }
        // Fallback: guarantee at least one valid swap via smart shuffle
        val base = List(BOARD_SIZE) { r ->
            List(BOARD_SIZE) { c ->
                val fruit = FruitType.entries[(r * 2 + c) % NUM_FRUIT_TYPES]
                Tile(id = nextId(), fruit = fruit)
            }
        }
        return findSmartShuffle(base, advisor)
    }

    fun areAdjacent(a: GridPos, b: GridPos): Boolean {
        return abs(a.row - b.row) + abs(a.col - b.col) == 1
    }

    fun swap(board: List<List<Tile>>, a: GridPos, b: GridPos): List<List<Tile>> {
        if (!inBounds(a) || !inBounds(b) || !areAdjacent(a, b)) return board
        val mutable = board.map { it.toMutableList() }
        val temp = mutable[a.row][a.col]
        mutable[a.row][a.col] = mutable[b.row][b.col]
        mutable[b.row][b.col] = temp
        return mutable.map { it.toList() }
    }

    fun inBounds(pos: GridPos): Boolean =
        pos.row in 0 until BOARD_SIZE && pos.col in 0 until BOARD_SIZE

    fun findMatchGroups(
        board: List<List<Tile>>,
        preferredAnchors: List<GridPos> = emptyList()
    ): List<MatchGroup> {
        val horizontalRuns = mutableListOf<Set<GridPos>>()
        val verticalRuns = mutableListOf<Set<GridPos>>()

        // Horizontal runs
        for (r in 0 until BOARD_SIZE) {
            var c = 0
            while (c < BOARD_SIZE) {
                val fruit = board[r][c].fruit
                val isHyper = board[r][c].special == SpecialPower.HYPERNOVA
                if (isHyper) {
                    c++
                    continue
                }
                var end = c + 1
                while (end < BOARD_SIZE &&
                    board[r][end].fruit == fruit &&
                    board[r][end].special != SpecialPower.HYPERNOVA
                ) {
                    end++
                }
                if (end - c >= 3) {
                    horizontalRuns.add((c until end).map { GridPos(r, it) }.toSet())
                }
                c = end
            }
        }

        // Vertical runs
        for (c in 0 until BOARD_SIZE) {
            var r = 0
            while (r < BOARD_SIZE) {
                val fruit = board[r][c].fruit
                val isHyper = board[r][c].special == SpecialPower.HYPERNOVA
                if (isHyper) {
                    r++
                    continue
                }
                var end = r + 1
                while (end < BOARD_SIZE &&
                    board[end][c].fruit == fruit &&
                    board[end][c].special != SpecialPower.HYPERNOVA
                ) {
                    end++
                }
                if (end - r >= 3) {
                    verticalRuns.add((r until end).map { GridPos(it, c) }.toSet())
                }
                r = end
            }
        }

        val allRuns = (horizontalRuns.map { true to it } + verticalRuns.map { false to it })
        if (allRuns.isEmpty()) return emptyList()

        // Merge intersecting runs of the same fruit
        val visited = BooleanArray(allRuns.size)
        val groups = mutableListOf<MatchGroup>()

        for (i in allRuns.indices) {
            if (visited[i]) continue
            visited[i] = true
            val firstPos = allRuns[i].second.first()
            val fruit = board[firstPos.row][firstPos.col].fruit
            val queue = ArrayDeque<Int>()
            queue.add(i)
            val combinedPositions = mutableSetOf<GridPos>()
            var hasHorizontal = false
            var hasVertical = false
            var maxLineLen = 0

            while (queue.isNotEmpty()) {
                val idx = queue.removeFirst()
                val (isHoriz, runSet) = allRuns[idx]
                if (isHoriz) hasHorizontal = true else hasVertical = true
                if (runSet.size > maxLineLen) maxLineLen = runSet.size
                combinedPositions.addAll(runSet)

                for (j in allRuns.indices) {
                    if (!visited[j]) {
                        val otherFirst = allRuns[j].second.first()
                        val otherFruit = board[otherFirst.row][otherFirst.col].fruit
                        if (otherFruit == fruit && allRuns[j].second.any { it in combinedPositions }) {
                            visited[j] = true
                            queue.add(j)
                        }
                    }
                }
            }

            val spawnSpecial = when {
                maxLineLen >= 5 -> SpecialPower.HYPERNOVA
                hasHorizontal && hasVertical -> SpecialPower.STARBURST
                maxLineLen == 4 -> SpecialPower.FLAME
                else -> SpecialPower.NONE
            }

            val anchor = preferredAnchors.firstOrNull { it in combinedPositions }
                ?: combinedPositions.first()

            groups.add(
                MatchGroup(
                    positions = combinedPositions,
                    fruit = fruit,
                    spawnSpecial = spawnSpecial,
                    anchor = anchor
                )
            )
        }
        return groups
    }

    data class ResolutionStep(
        val clearedPositions: Set<GridPos>,
        val specialCreations: Map<GridPos, Tile>,
        val triggeredLasers: List<GridPos>,
        val triggeredFlames: List<GridPos>,
        val pointsEarned: Long,
        val popupPosition: GridPos
    )

    fun resolveSwapOrMatches(
        board: List<List<Tile>>,
        swappedA: GridPos? = null,
        swappedB: GridPos? = null,
        comboStep: Int
    ): ResolutionStep? {
        val cleared = mutableSetOf<GridPos>()
        val specialCreations = mutableMapOf<GridPos, Tile>()
        val triggeredFlames = mutableListOf<GridPos>()
        val triggeredLasers = mutableListOf<GridPos>()
        var bonusPoints = 0L

        // Check Hypernova direct swap activation first
        if (swappedA != null && swappedB != null) {
            val tileA = board[swappedA.row][swappedA.col]
            val tileB = board[swappedB.row][swappedB.col]
            if (tileA.special == SpecialPower.HYPERNOVA || tileB.special == SpecialPower.HYPERNOVA) {
                cleared.add(swappedA)
                cleared.add(swappedB)
                if (tileA.special == SpecialPower.HYPERNOVA && tileB.special == SpecialPower.HYPERNOVA) {
                    // Double Hypernova wipes entire 8x8 board!
                    for (r in 0 until BOARD_SIZE) {
                        for (c in 0 until BOARD_SIZE) {
                            cleared.add(GridPos(r, c))
                        }
                    }
                    bonusPoints += 1200L
                } else {
                    val targetFruit = if (tileA.special == SpecialPower.HYPERNOVA) {
                        tileB.fruit
                    } else {
                        tileA.fruit
                    }
                    for (r in 0 until BOARD_SIZE) {
                        for (c in 0 until BOARD_SIZE) {
                            if (board[r][c].fruit == targetFruit) {
                                cleared.add(GridPos(r, c))
                            }
                        }
                    }
                    bonusPoints += 500L
                }
            }
        }

        val anchors = listOfNotNull(swappedA, swappedB)
        val matchGroups = findMatchGroups(board, anchors)
        if (matchGroups.isEmpty() && cleared.isEmpty()) {
            return null
        }

        for (group in matchGroups) {
            cleared.addAll(group.positions)
            if (group.spawnSpecial != SpecialPower.NONE) {
                specialCreations[group.anchor] = Tile(
                    id = nextId(),
                    fruit = group.fruit,
                    special = group.spawnSpecial
                )
            }
        }

        // Expand chain reactions for any FLAME or STARBURST tiles in cleared set
        val processedSpecials = mutableSetOf<GridPos>()
        val expansionQueue = ArrayDeque<GridPos>()
        expansionQueue.addAll(cleared)

        while (expansionQueue.isNotEmpty()) {
            val pos = expansionQueue.removeFirst()
            if (pos in processedSpecials) continue
            processedSpecials.add(pos)
            val tile = board[pos.row][pos.col]
            when (tile.special) {
                SpecialPower.FLAME -> {
                    triggeredFlames.add(pos)
                    bonusPoints += 150L
                    for (dr in -1..1) {
                        for (dc in -1..1) {
                            val np = GridPos(pos.row + dr, pos.col + dc)
                            if (inBounds(np) && cleared.add(np)) {
                                expansionQueue.add(np)
                            }
                        }
                    }
                }
                SpecialPower.STARBURST -> {
                    triggeredLasers.add(pos)
                    bonusPoints += 250L
                    for (c in 0 until BOARD_SIZE) {
                        val np = GridPos(pos.row, c)
                        if (cleared.add(np)) expansionQueue.add(np)
                    }
                    for (r in 0 until BOARD_SIZE) {
                        val np = GridPos(r, pos.col)
                        if (cleared.add(np)) expansionQueue.add(np)
                    }
                }
                SpecialPower.HYPERNOVA -> {
                    // Caught inside a secondary blast: clear random fruit color
                    if (swappedA == null && swappedB == null ||
                        (pos != swappedA && pos != swappedB)
                    ) {
                        val target = tile.fruit
                        for (r in 0 until BOARD_SIZE) {
                            for (c in 0 until BOARD_SIZE) {
                                val np = GridPos(r, c)
                                if (board[r][c].fruit == target && cleared.add(np)) {
                                    expansionQueue.add(np)
                                }
                            }
                        }
                        bonusPoints += 400L
                    }
                }
                SpecialPower.NONE -> Unit
            }
        }

        // Keep specialCreation tiles from being deleted; they replace their anchor slot
        val finalCleared = cleared - specialCreations.keys
        val basePoints = cleared.size * 50L + specialCreations.size * 120L + bonusPoints
        val totalPoints = basePoints * comboStep.coerceAtLeast(1)

        val popupCenter = matchGroups.firstOrNull()?.anchor
            ?: swappedB
            ?: cleared.firstOrNull()
            ?: GridPos(3, 3)

        return ResolutionStep(
            clearedPositions = finalCleared,
            specialCreations = specialCreations,
            triggeredLasers = triggeredLasers,
            triggeredFlames = triggeredFlames,
            pointsEarned = totalPoints,
            popupPosition = popupCenter
        )
    }

    data class GravityResult(
        val board: List<List<Tile>>,
        val spawnStartRows: Map<Long, Float>
    )

    fun applyGravityAndRefill(
        board: List<List<Tile>>,
        step: ResolutionStep,
        advisor: BoardAdvisor,
        comboStep: Int
    ): List<List<Tile>> {
        return applyGravityAndRefillWithOrigins(board, step, advisor, comboStep).board
    }

    fun applyGravityAndRefillWithOrigins(
        board: List<List<Tile>>,
        step: ResolutionStep,
        advisor: BoardAdvisor,
        comboStep: Int
    ): GravityResult {
        val spawnStartRows = mutableMapOf<Long, Float>()
        val nextGrid = MutableList(BOARD_SIZE) { r ->
            MutableList<Tile?>(BOARD_SIZE) { c ->
                val pos = GridPos(r, c)
                when {
                    pos in step.specialCreations -> {
                        val specialTile = step.specialCreations.getValue(pos)
                        spawnStartRows[specialTile.id] = r.toFloat()
                        specialTile
                    }
                    pos in step.clearedPositions -> null
                    else -> board[r][c]
                }
            }
        }

        // Collapse each column downward
        for (c in 0 until BOARD_SIZE) {
            val surviving = mutableListOf<Tile>()
            for (r in BOARD_SIZE - 1 downTo 0) {
                nextGrid[r][c]?.let { surviving.add(it) }
            }
            var writeRow = BOARD_SIZE - 1
            for (tile in surviving) {
                nextGrid[writeRow][c] = tile
                writeRow--
            }
            val emptyCount = writeRow + 1
            if (emptyCount > 0) {
                val snapshot = MutableList(BOARD_SIZE) { sr ->
                    MutableList(BOARD_SIZE) { sc ->
                        nextGrid[sr][sc] ?: Tile(-1L, FruitType.entries[(sr * 3 + sc) % NUM_FRUIT_TYPES])
                    }
                }
                val validMoves = findValidMoves(snapshot).size
                while (writeRow >= 0) {
                    val fruit = advisor.sampleAdaptiveFruit(
                        board = snapshot,
                        targetRow = writeRow,
                        targetCol = c,
                        validMovesCount = validMoves,
                        comboStep = comboStep,
                        random = random
                    )
                    val spawned = Tile(id = nextId(), fruit = fruit)
                    nextGrid[writeRow][c] = spawned
                    snapshot[writeRow][c] = spawned
                    // Align newly spawned tiles evenly 1.0 cell apart right above row 0
                    spawnStartRows[spawned.id] = (writeRow - emptyCount).toFloat()
                    writeRow--
                }
            }
        }

        return GravityResult(
            board = nextGrid.map { row -> row.map { it!! } },
            spawnStartRows = spawnStartRows
        )
    }

    fun findValidMoves(board: List<List<Tile>>): List<Pair<GridPos, GridPos>> {
        val moves = mutableListOf<Pair<GridPos, GridPos>>()
        for (r in 0 until BOARD_SIZE) {
            for (c in 0 until BOARD_SIZE) {
                val pos = GridPos(r, c)
                val neighbors = listOf(GridPos(r, c + 1), GridPos(r + 1, c))
                for (n in neighbors) {
                    if (!inBounds(n)) continue
                    val t1 = board[pos.row][pos.col]
                    val t2 = board[n.row][n.col]
                    if (t1.special == SpecialPower.HYPERNOVA || t2.special == SpecialPower.HYPERNOVA) {
                        moves.add(pos to n)
                        continue
                    }
                    if (t1.fruit == t2.fruit) continue
                    val swapped = swap(board, pos, n)
                    if (hasAnyMatchAt(swapped, pos) || hasAnyMatchAt(swapped, n)) {
                        moves.add(pos to n)
                    }
                }
            }
        }
        return moves
    }

    private fun hasAnyMatchAt(board: List<List<Tile>>, pos: GridPos): Boolean {
        val tile = board[pos.row][pos.col]
        if (tile.special == SpecialPower.HYPERNOVA) return false
        val fruit = tile.fruit

        var hCount = 1
        var c = pos.col - 1
        while (c >= 0 && board[pos.row][c].fruit == fruit && board[pos.row][c].special != SpecialPower.HYPERNOVA) {
            hCount++
            c--
        }
        c = pos.col + 1
        while (c < BOARD_SIZE && board[pos.row][c].fruit == fruit && board[pos.row][c].special != SpecialPower.HYPERNOVA) {
            hCount++
            c++
        }
        if (hCount >= 3) return true

        var vCount = 1
        var r = pos.row - 1
        while (r >= 0 && board[r][pos.col].fruit == fruit && board[r][pos.col].special != SpecialPower.HYPERNOVA) {
            vCount++
            r--
        }
        r = pos.row + 1
        while (r < BOARD_SIZE && board[r][pos.col].fruit == fruit && board[r][pos.col].special != SpecialPower.HYPERNOVA) {
            vCount++
            r++
        }
        return vCount >= 3
    }

    fun findSmartShuffle(
        board: List<List<Tile>>,
        advisor: BoardAdvisor
    ): List<List<Tile>> {
        val allTiles = board.flatten()
        var bestCandidate: List<List<Tile>>? = null
        var bestScore = Float.NEGATIVE_INFINITY

        // Score multiple permutations using LiteRT neural network to pick highest-flow board
        repeat(24) {
            val shuffled = allTiles.shuffled(random)
            val candidate = List(BOARD_SIZE) { r ->
                List(BOARD_SIZE) { c ->
                    shuffled[r * BOARD_SIZE + c]
                }
            }
            if (findMatchGroups(candidate).isEmpty()) {
                val moves = findValidMoves(candidate).size
                if (moves >= 2) {
                    val neuralScore = advisor.scoreBoardPlayability(candidate, moves, comboStep = 1)
                    if (neuralScore > bestScore) {
                        bestScore = neuralScore
                        bestCandidate = candidate
                    }
                }
            }
        }
        bestCandidate?.let { return it }

        // Deterministic guaranteed playable rearrangement preserving specials if random attempts hit rare edge case
        val fallback = MutableList(BOARD_SIZE) { r ->
            MutableList(BOARD_SIZE) { c ->
                val src = allTiles[(r * BOARD_SIZE + c)]
                src
            }
        }
        // Build a guaranteed match-free board with at least one L-swap pattern
        for (r in 0 until BOARD_SIZE) {
            for (c in 0 until BOARD_SIZE) {
                val forbidden = mutableSetOf<FruitType>()
                if (c >= 2 && fallback[r][c - 1].fruit == fallback[r][c - 2].fruit) {
                    forbidden.add(fallback[r][c - 1].fruit)
                }
                if (r >= 2 && fallback[r - 1][c].fruit == fallback[r - 2][c].fruit) {
                    forbidden.add(fallback[r - 1][c].fruit)
                }
                if (fallback[r][c].fruit in forbidden) {
                    val replacement = FruitType.entries.first { it !in forbidden }
                    fallback[r][c] = fallback[r][c].copy(fruit = replacement)
                }
            }
        }
        // Inject a clean valid swap near center if still zero moves, without creating auto-matches
        val immutable = fallback.map { it.toList() }
        if (findValidMoves(immutable).isEmpty()) {
            val fA = FruitType.STRAWBERRY
            val fB = FruitType.BLUEBERRY
            val fSafe = FruitType.LEMON
            fallback[3][2] = fallback[3][2].copy(fruit = fA)
            fallback[3][3] = fallback[3][3].copy(fruit = fA)
            fallback[3][4] = fallback[3][4].copy(fruit = fB)
            fallback[4][4] = fallback[4][4].copy(fruit = fA)
            if (fallback[3][1].fruit == fA) fallback[3][1] = fallback[3][1].copy(fruit = fSafe)
            if (fallback[3][5].fruit == fB) fallback[3][5] = fallback[3][5].copy(fruit = fSafe)
            if (fallback[2][2].fruit == fA) fallback[2][2] = fallback[2][2].copy(fruit = fSafe)
            if (fallback[2][3].fruit == fA) fallback[2][3] = fallback[2][3].copy(fruit = fSafe)
            if (fallback[5][4].fruit == fA) fallback[5][4] = fallback[5][4].copy(fruit = fSafe)
        }
        return fallback.map { it.toList() }
    }
}
