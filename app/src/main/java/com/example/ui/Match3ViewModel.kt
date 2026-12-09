package com.example.ui

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.export.OfflineHtmlExporter
import com.example.game.BOARD_SIZE
import com.example.game.BejeweledEngine
import com.example.game.BurstEffect
import com.example.game.GamePhase
import com.example.game.GameUiState
import com.example.game.GridPos
import com.example.game.LaserLineEffect
import com.example.game.ScorePopup
import com.example.game.SwapAnimation
import com.example.game.Tile
import com.example.ml.LiteRtBoardAdvisor
import com.example.security.AntiCheatVault
import com.example.security.SessionIntegrityGuard
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

class Match3ViewModel(application: Application) : AndroidViewModel(application) {

    private val advisor = LiteRtBoardAdvisor(application.applicationContext)
    private val engine = BejeweledEngine()
    private val integrityGuard = SessionIntegrityGuard()
    private val vault = AntiCheatVault(application.applicationContext)

    private val _uiState = MutableStateFlow(GameUiState())
    val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

    private var effectIdCounter = 1L
    private var swapIdCounter = 1L
    private var totalShufflesLifetime = 0
    private var activeMoveJob: Job? = null
    private var pendingSwapForward: Pair<Long, CompletableDeferred<Unit>>? = null
    private var pendingSwapReject: Pair<Long, CompletableDeferred<Unit>>? = null

    init {
        initializeGame()
    }

    private fun buildWaterfallOrigins(board: List<List<Tile>>): Map<Long, Float> {
        val origins = mutableMapOf<Long, Float>()
        for (r in 0 until BOARD_SIZE) {
            for (c in 0 until BOARD_SIZE) {
                // Staggered waterfall from just above row 0
                origins[board[r][c].id] = (r - BOARD_SIZE - (c * 0.18f))
            }
        }
        return origins
    }

    private fun initializeGame() {
        val initialBoard = engine.createInitialBoard(advisor)
        integrityGuard.resetSession(initialBoard)
        val movesCount = engine.findValidMoves(initialBoard).size

        _uiState.update {
            it.copy(
                board = initialBoard,
                spawnStartRows = buildWaterfallOrigins(initialBoard),
                selectedCell = null,
                phase = GamePhase.IDLE,
                score = 0L,
                comboCount = 0,
                validMovesAvailable = movesCount,
                isLiteRtActive = advisor.isLiteRtReady,
                integrityVerified = true,
                showShuffleBanner = false
            )
        }

        viewModelScope.launch {
            try {
                val stats = vault.loadVerifiedStats()
                totalShufflesLifetime = maxOf(totalShufflesLifetime, stats.totalShuffles)
                _uiState.update {
                    it.copy(
                        highScore = maxOf(it.highScore, stats.highScore),
                        bestCombo = maxOf(it.bestCombo, stats.bestCombo),
                        integrityVerified = stats.integrityValid,
                        integrityNoticePending = stats.tamperedResetOccurred
                    )
                }
            } catch (_: Throwable) {
                // Ignore transient vault read issue on startup
            }
        }
    }

    fun dismissIntegrityNotice() {
        _uiState.update { it.copy(integrityNoticePending = false) }
    }

    fun toggleHaptics() {
        _uiState.update { it.copy(hapticsEnabled = !it.hapticsEnabled) }
    }

    fun startNewGame() {
        activeMoveJob?.cancel()
        activeMoveJob = null
        pendingSwapForward?.second?.cancel()
        pendingSwapForward = null
        pendingSwapReject?.second?.cancel()
        pendingSwapReject = null
        val newBoard = engine.createInitialBoard(advisor)
        integrityGuard.resetSession(newBoard)
        val movesCount = engine.findValidMoves(newBoard).size
        _uiState.update {
            it.copy(
                board = newBoard,
                spawnStartRows = buildWaterfallOrigins(newBoard),
                selectedCell = null,
                phase = GamePhase.IDLE,
                swapAnimation = null,
                explodingPositions = emptySet(),
                burstEffects = emptyList(),
                laserEffects = emptyList(),
                scorePopups = emptyList(),
                score = 0L,
                comboCount = 0,
                shuffleCount = 0,
                validMovesAvailable = movesCount,
                showShuffleBanner = false
            )
        }
    }

    fun onCellTapped(pos: GridPos) {
        val current = _uiState.value
        if (current.phase != GamePhase.IDLE) return
        if (!engine.inBounds(pos)) return

        val selected = current.selectedCell
        if (selected == null) {
            _uiState.update { it.copy(selectedCell = pos) }
            return
        }
        if (selected == pos) {
            _uiState.update { it.copy(selectedCell = null) }
            return
        }
        if (engine.areAdjacent(selected, pos)) {
            _uiState.update { it.copy(selectedCell = null) }
            attemptSwap(selected, pos, initialProgress = 0f)
        } else {
            _uiState.update { it.copy(selectedCell = pos) }
        }
    }

    fun onSwipe(from: GridPos, to: GridPos, initialProgress: Float = 0f) {
        val current = _uiState.value
        if (current.phase != GamePhase.IDLE) return
        if (!engine.inBounds(from) || !engine.inBounds(to)) return
        if (!engine.areAdjacent(from, to)) return
        _uiState.update { it.copy(selectedCell = null) }
        attemptSwap(from, to, initialProgress = initialProgress)
    }

    fun notifySwapForwardComplete(swapId: Long) {
        val pending = pendingSwapForward
        if (pending != null && pending.first == swapId) {
            pending.second.complete(Unit)
            pendingSwapForward = null
        }
    }

    fun notifySwapRejectComplete(swapId: Long) {
        val pending = pendingSwapReject
        if (pending != null && pending.first == swapId) {
            pending.second.complete(Unit)
            pendingSwapReject = null
        }
    }

    private fun attemptSwap(from: GridPos, to: GridPos, initialProgress: Float) {
        if (_uiState.value.phase != GamePhase.IDLE) return

        activeMoveJob = viewModelScope.launch {
            val originalBoard = _uiState.value.board
            val swappedBoard = engine.swap(originalBoard, from, to)
            val swapId = swapIdCounter++
            val forwardDone = CompletableDeferred<Unit>()
            pendingSwapForward = swapId to forwardDone

            _uiState.update {
                it.copy(
                    board = originalBoard,
                    spawnStartRows = emptyMap(),
                    phase = GamePhase.SWAPPING,
                    swapAnimation = SwapAnimation(
                        id = swapId,
                        from = from,
                        to = to,
                        isReject = false,
                        initialProgress = initialProgress.coerceIn(0f, 0.92f)
                    )
                )
            }

            // Evaluate match while the UI slides smoothly to 100%
            val stepDeferred = async(Dispatchers.Default) {
                engine.resolveSwapOrMatches(
                    board = swappedBoard,
                    swappedA = from,
                    swappedB = to,
                    comboStep = 1
                )
            }

            withTimeoutOrNull(600L) { forwardDone.await() }
            pendingSwapForward = null
            val firstStep = stepDeferred.await()

            if (firstStep == null) {
                // Illegal Bejeweled move -> slide cleanly back to origin with zero points
                val rejectDone = CompletableDeferred<Unit>()
                pendingSwapReject = swapId to rejectDone
                _uiState.update {
                    it.copy(
                        board = originalBoard,
                        swapAnimation = SwapAnimation(
                            id = swapId,
                            from = from,
                            to = to,
                            isReject = true,
                            initialProgress = 1f
                        )
                    )
                }
                withTimeoutOrNull(600L) { rejectDone.await() }
                pendingSwapReject = null
                _uiState.update {
                    it.copy(
                        phase = GamePhase.IDLE,
                        swapAnimation = null
                    )
                }
                return@launch
            }

            // Valid move: run full Bejeweled cascade loop (commit swappedBoard atomically with EXPLODING)
            var workingBoard = swappedBoard
            var combo = 1
            var currentStep: BejeweledEngine.ResolutionStep? = firstStep

            while (currentStep != null) {
                val step = currentStep
                val expectedTotal = _uiState.value.score + step.pointsEarned
                val stepVerified = integrityGuard.commitVerifiedStep(
                    board = workingBoard,
                    deltaScore = step.pointsEarned,
                    expectedTotalScore = expectedTotal
                )

                val bursts = (step.clearedPositions + step.specialCreations.keys).take(24).map { gp ->
                    val t = workingBoard[gp.row][gp.col]
                    BurstEffect(
                        id = effectIdCounter++,
                        row = gp.row,
                        col = gp.col,
                        fruit = t.fruit,
                        special = t.special
                    )
                }
                val lasers = step.triggeredLasers.map { gp ->
                    LaserLineEffect(
                        id = effectIdCounter++,
                        row = gp.row,
                        col = gp.col,
                        horizontal = true,
                        vertical = true
                    )
                }
                val popup = ScorePopup(
                    id = effectIdCounter++,
                    row = step.popupPosition.row,
                    col = step.popupPosition.col,
                    points = step.pointsEarned.toInt(),
                    combo = combo
                )

                val newScore = if (stepVerified) expectedTotal else integrityGuard.currentVerifiedScore()
                val newHigh = maxOf(_uiState.value.highScore, newScore)
                val newBestCombo = maxOf(_uiState.value.bestCombo, combo)

                _uiState.update {
                    it.copy(
                        board = workingBoard,
                        phase = GamePhase.EXPLODING,
                        swapAnimation = null,
                        explodingPositions = step.clearedPositions,
                        burstEffects = bursts,
                        laserEffects = lasers,
                        scorePopups = (it.scorePopups + popup).takeLast(5),
                        score = newScore,
                        highScore = newHigh,
                        comboCount = combo,
                        bestCombo = newBestCombo,
                        integrityVerified = stepVerified
                    )
                }

                // Wait slightly longer than UI 155ms explosion tween
                delay(185L)

                val gravityResult = withContext(Dispatchers.Default) {
                    engine.applyGravityAndRefillWithOrigins(
                        board = workingBoard,
                        step = step,
                        advisor = advisor,
                        comboStep = combo
                    )
                }
                workingBoard = gravityResult.board

                _uiState.update {
                    it.copy(
                        board = workingBoard,
                        spawnStartRows = gravityResult.spawnStartRows,
                        phase = GamePhase.CASCADING,
                        explodingPositions = emptySet(),
                        laserEffects = emptyList()
                    )
                }

                // Wait slightly longer than UI 215ms cascade tween so all tiles land cleanly
                delay(250L)

                combo++
                currentStep = withContext(Dispatchers.Default) {
                    engine.resolveSwapOrMatches(
                        board = workingBoard,
                        swappedA = null,
                        swappedB = null,
                        comboStep = combo
                    )
                }
            }

            // Check if board has valid moves; if deadlocked, invoke LiteRT Smart Shuffle
            var validMoves = withContext(Dispatchers.Default) {
                engine.findValidMoves(workingBoard).size
            }
            if (validMoves == 0) {
                totalShufflesLifetime++
                _uiState.update {
                    it.copy(
                        phase = GamePhase.SHUFFLING,
                        spawnStartRows = emptyMap(),
                        showShuffleBanner = true
                    )
                }
                val shuffledBoard = withContext(Dispatchers.Default) {
                    engine.findSmartShuffle(workingBoard, advisor)
                }
                delay(240L)
                workingBoard = shuffledBoard
                validMoves = withContext(Dispatchers.Default) {
                    engine.findValidMoves(workingBoard).size
                }
                _uiState.update {
                    it.copy(
                        board = workingBoard,
                        spawnStartRows = emptyMap(),
                        shuffleCount = it.shuffleCount + 1,
                        validMovesAvailable = validMoves
                    )
                }
                delay(285L)
            }

            val finalState = _uiState.value
            _uiState.update {
                it.copy(
                    phase = GamePhase.IDLE,
                    spawnStartRows = emptyMap(),
                    comboCount = 0,
                    validMovesAvailable = validMoves,
                    burstEffects = emptyList(),
                    scorePopups = emptyList(),
                    showShuffleBanner = false
                )
            }

            // Persist verified stats asynchronously so input is never blocked after a cascade
            if (finalState.integrityVerified) {
                viewModelScope.launch(Dispatchers.IO) {
                    try {
                        vault.saveVerifiedStats(
                            highScore = finalState.highScore,
                            bestCombo = finalState.bestCombo,
                            totalShuffles = totalShufflesLifetime
                        )
                    } catch (_: Throwable) {
                        // Do not interrupt gameplay if disk write fails
                    }
                }
            }
        }
    }

    suspend fun exportOfflineHtml(context: Context, uri: Uri): Boolean {
        return withContext(Dispatchers.IO) {
            try {
                val html = OfflineHtmlExporter.buildOfflineHtml(context)
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(html.toByteArray(Charsets.UTF_8))
                    out.flush()
                    true
                } ?: false
            } catch (_: Throwable) {
                false
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        advisor.close()
    }
}
