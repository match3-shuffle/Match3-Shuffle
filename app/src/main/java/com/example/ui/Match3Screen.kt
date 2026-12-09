package com.example.ui

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.systemGestureExclusion
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.zIndex
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.game.BOARD_SIZE
import com.example.game.GamePhase
import com.example.game.GameUiState
import com.example.game.GridPos
import com.example.game.SpecialPower
import com.example.game.Tile
import com.example.ui.components.NeonFruitPiece
import com.example.ui.components.primaryColor
import com.example.ui.theme.ArcadeSurface
import com.example.ui.theme.ArcadeSurfaceElevated
import com.example.ui.theme.CellWellEven
import com.example.ui.theme.CellWellOdd
import com.example.ui.theme.GridBorder
import com.example.ui.theme.LaserLime
import com.example.ui.theme.MidnightVignette
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SolarGold
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlinx.coroutines.launch

@Composable
fun Match3Screen(
    viewModel: Match3ViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val savedMsg = stringResource(R.string.msg_html_saved)
    val saveFailedMsg = stringResource(R.string.msg_html_save_failed)
    val integrityResetMsg = stringResource(R.string.msg_integrity_reset)

    val createHtmlLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/html")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val ok = viewModel.exportOfflineHtml(context, uri)
                snackbarHostState.showSnackbar(if (ok) savedMsg else saveFailedMsg)
            }
        }
    }

    LaunchedEffect(uiState.comboCount) {
        if (uiState.hapticsEnabled && uiState.comboCount > 0) {
            haptics.performHapticFeedback(
                if (uiState.comboCount >= 2) HapticFeedbackType.LongPress
                else HapticFeedbackType.TextHandleMove
            )
        }
    }

    LaunchedEffect(uiState.integrityNoticePending) {
        if (uiState.integrityNoticePending) {
            Toast.makeText(context, integrityResetMsg, Toast.LENGTH_LONG).show()
            viewModel.dismissIntegrityNotice()
        }
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .drawBehind {
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(MidnightVignette, ObsidianBg),
                        center = Offset(size.width * 0.5f, size.height * 0.25f),
                        radius = maxOf(size.width, size.height) * 0.9f
                    )
                )
            },
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.navigationBarsPadding()
            )
        }
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            val rootWidth = maxWidth
            val rootHeight = maxHeight
            val isSideBySide = rootWidth > rootHeight * 1.08f && rootWidth >= 480.dp
            val isCompactHeight = rootHeight < 420.dp
            val outerHPad = if (rootWidth < 400.dp) 10.dp else 16.dp
            val outerVPad = if (rootHeight < 480.dp) 6.dp else 10.dp

            if (isSideBySide) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = outerHPad, vertical = outerVPad)
                        .widthIn(max = 1120.dp)
                        .align(Alignment.Center),
                    horizontalArrangement = Arrangement.spacedBy(
                        if (isCompactHeight) 12.dp else 20.dp,
                        Alignment.CenterHorizontally
                    ),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier
                            .widthIn(min = 160.dp, max = if (rootWidth >= 900.dp) 280.dp else 230.dp)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(
                            if (isCompactHeight) 8.dp else 14.dp,
                            Alignment.CenterVertically
                        )
                    ) {
                        ArcadeActionBar(
                            uiState = uiState,
                            onDownloadClick = { createHtmlLauncher.launch("match3_shuffle.html") },
                            onNewGameClick = viewModel::startNewGame,
                            onToggleHaptics = viewModel::toggleHaptics
                        )
                        IconScoreboardGrid(uiState = uiState, columns = 2)
                    }

                    BoxWithConstraints(
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .fillMaxHeight(),
                        contentAlignment = Alignment.Center
                    ) {
                        val boardMaxSquare = minOf(maxWidth, maxHeight) * 0.98f
                        NeonMatch3Board(
                            uiState = uiState,
                            onCellTapped = viewModel::onCellTapped,
                            onSwipe = viewModel::onSwipe,
                            onSwapForwardComplete = viewModel::notifySwapForwardComplete,
                            onSwapRejectComplete = viewModel::notifySwapRejectComplete,
                            modifier = Modifier.size(boardMaxSquare)
                        )
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = outerHPad, vertical = outerVPad)
                        .widthIn(max = 760.dp)
                        .align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(if (isCompactHeight) 6.dp else 10.dp)
                    ) {
                        ArcadeActionBar(
                            uiState = uiState,
                            onDownloadClick = { createHtmlLauncher.launch("match3_shuffle.html") },
                            onNewGameClick = viewModel::startNewGame,
                            onToggleHaptics = viewModel::toggleHaptics
                        )
                        IconScoreboardGrid(uiState = uiState, columns = 4)
                    }

                    BoxWithConstraints(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(vertical = if (isCompactHeight) 4.dp else 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        val boardMaxSquare = minOf(maxWidth, maxHeight)
                        NeonMatch3Board(
                            uiState = uiState,
                            onCellTapped = viewModel::onCellTapped,
                            onSwipe = viewModel::onSwipe,
                            onSwapForwardComplete = viewModel::notifySwapForwardComplete,
                            onSwapRejectComplete = viewModel::notifySwapRejectComplete,
                            modifier = Modifier.size(boardMaxSquare)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ArcadeActionBar(
    uiState: GameUiState,
    onDownloadClick: () -> Unit,
    onNewGameClick: () -> Unit,
    onToggleHaptics: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .background(ArcadeSurface, RoundedCornerShape(12.dp))
                    .border(
                        1.dp,
                        if (uiState.integrityVerified) LaserLime.copy(alpha = 0.55f)
                        else NeonMagenta.copy(alpha = 0.65f),
                        RoundedCornerShape(12.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.VerifiedUser,
                    contentDescription = stringResource(R.string.label_anti_cheat_verified),
                    tint = if (uiState.integrityVerified) LaserLime else NeonMagenta
                )
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ArcadeIconButton(
                onClick = onDownloadClick,
                accentBorder = NeonCyan.copy(alpha = 0.7f),
                modifier = Modifier.testTag("download_html_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Download,
                    contentDescription = stringResource(R.string.cd_download_offline_html),
                    tint = NeonCyan
                )
            }

            ArcadeIconButton(
                onClick = onToggleHaptics,
                accentBorder = if (uiState.hapticsEnabled) GridBorder else NeonMagenta.copy(alpha = 0.5f),
                modifier = Modifier.testTag("haptics_toggle_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Vibration,
                    contentDescription = stringResource(R.string.cd_sound_toggle),
                    tint = if (uiState.hapticsEnabled) TextPrimary else TextSecondary
                )
            }

            ArcadeIconButton(
                onClick = onNewGameClick,
                modifier = Modifier.testTag("new_game_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = stringResource(R.string.cd_new_game),
                    tint = TextPrimary
                )
            }
        }
    }
}

@Composable
private fun ArcadeIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accentBorder: Color = GridBorder,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = ArcadeSurface,
        modifier = modifier
            .size(48.dp)
            .border(1.dp, accentBorder, RoundedCornerShape(12.dp))
            .clip(RoundedCornerShape(12.dp))
    ) {
        IconButton(
            onClick = onClick,
            modifier = Modifier
                .fillMaxSize()
                .pointerHoverIcon(PointerIcon.Hand)
        ) {
            content()
        }
    }
}

private data class StatCounter(
    val icon: ImageVector,
    val contentDesc: String,
    val value: String,
    val color: Color
)

@Composable
private fun IconScoreboardGrid(uiState: GameUiState, columns: Int) {
    val items = listOf(
        StatCounter(
            icon = Icons.Rounded.Star,
            contentDesc = stringResource(R.string.label_score),
            value = uiState.score.toString(),
            color = NeonCyan
        ),
        StatCounter(
            icon = Icons.Rounded.EmojiEvents,
            contentDesc = stringResource(R.string.label_best),
            value = uiState.highScore.toString(),
            color = SolarGold
        ),
        StatCounter(
            icon = Icons.Rounded.Bolt,
            contentDesc = stringResource(R.string.label_combo),
            value = "${uiState.comboCount.coerceAtLeast(1)}×",
            color = NeonMagenta
        ),
        StatCounter(
            icon = Icons.Rounded.Shuffle,
            contentDesc = stringResource(R.string.label_shuffles),
            value = uiState.shuffleCount.toString(),
            color = LaserLime
        )
    )

    if (columns == 4) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items.forEach { item ->
                IconStatTile(item = item, modifier = Modifier.weight(1f))
            }
        }
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IconStatTile(items[0], Modifier.weight(1f))
                IconStatTile(items[1], Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IconStatTile(items[2], Modifier.weight(1f))
                IconStatTile(items[3], Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun IconStatTile(
    item: StatCounter,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .background(ArcadeSurface, RoundedCornerShape(14.dp))
            .border(1.dp, GridBorder, RoundedCornerShape(14.dp))
            .padding(horizontal = 8.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = item.icon,
            contentDescription = item.contentDesc,
            tint = item.color.copy(alpha = 0.85f),
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = item.value,
            style = MaterialTheme.typography.titleMedium.copy(
                fontFeatureSettings = "tnum"
            ),
            color = item.color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun NeonMatch3Board(
    uiState: GameUiState,
    onCellTapped: (GridPos) -> Unit,
    onSwipe: (GridPos, GridPos, Float) -> Unit,
    onSwapForwardComplete: (Long) -> Unit,
    onSwapRejectComplete: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val boardPadding = 8.dp
    val density = LocalDensity.current
    val boardPaddingPx = with(density) { boardPadding.toPx() }
    val canInteract = uiState.phase == GamePhase.IDLE
    val latestCanInteract by rememberUpdatedState(canInteract)
    val latestOnTap by rememberUpdatedState(onCellTapped)
    val latestOnSwipe by rememberUpdatedState(onSwipe)
    val latestOnForwardDone by rememberUpdatedState(onSwapForwardComplete)
    val latestOnRejectDone by rememberUpdatedState(onSwapRejectComplete)
    val latestBoardPaddingPx by rememberUpdatedState(boardPaddingPx)
    var latestCellSizePxState by remember { mutableFloatStateOf(0f) }
    val latestCellSizePx by rememberUpdatedState(latestCellSizePxState)

    val scope = rememberCoroutineScope()
    var liveDrag by remember { mutableStateOf<Pair<GridPos, GridPos>?>(null) }
    val slideProgress = remember { Animatable(0f) }

    val activeSwap = uiState.swapAnimation
    LaunchedEffect(activeSwap?.id, activeSwap?.isReject, uiState.phase) {
        if (uiState.phase == GamePhase.SWAPPING && activeSwap != null) {
            liveDrag = null
            if (!activeSwap.isReject) {
                slideProgress.snapTo(activeSwap.initialProgress)
                val dur = ((1f - activeSwap.initialProgress) * 185f).toInt().coerceIn(55, 185)
                slideProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = dur, easing = FastOutSlowInEasing)
                )
                latestOnForwardDone(activeSwap.id)
            } else {
                slideProgress.snapTo(activeSwap.initialProgress)
                slideProgress.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(durationMillis = 185, easing = FastOutSlowInEasing)
                )
                latestOnRejectDone(activeSwap.id)
            }
        } else if (uiState.phase != GamePhase.SWAPPING && liveDrag == null) {
            slideProgress.snapTo(0f)
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .background(ArcadeSurface, RoundedCornerShape(22.dp))
            .border(1.5.dp, GridBorder, RoundedCornerShape(22.dp))
            .pointerHoverIcon(PointerIcon.Hand)
            .systemGestureExclusion()
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    if (!latestCanInteract || latestCellSizePx <= 0f) {
                        do {
                            val ev = awaitPointerEvent()
                            ev.changes.forEach { it.consume() }
                        } while (ev.changes.any { it.pressed })
                        return@awaitEachGesture
                    }
                    val startPos = down.position
                    val startCol = ((startPos.x - latestBoardPaddingPx) / latestCellSizePx)
                        .toInt().coerceIn(0, BOARD_SIZE - 1)
                    val startRow = ((startPos.y - latestBoardPaddingPx) / latestCellSizePx)
                        .toInt().coerceIn(0, BOARD_SIZE - 1)
                    val startCell = GridPos(startRow, startCol)
                    val deadzone = (latestCellSizePx * 0.06f).coerceAtLeast(4f)
                    val commitFraction = 0.28f
                    val flickThreshold = (latestCellSizePx * 0.16f).coerceAtLeast(9f)
                    var swiped = false
                    var hasRenderedDrag = false
                    var lastTarget: GridPos? = null

                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id }
                            ?: event.changes.firstOrNull()
                            ?: break
                        val dx = change.position.x - startPos.x
                        val dy = change.position.y - startPos.y
                        val dist = hypot(dx, dy)

                        if (!swiped && dist >= deadzone) {
                            val dr: Int
                            val dc: Int
                            if (abs(dx) >= abs(dy)) {
                                dr = 0
                                dc = if (dx > 0f) 1 else -1
                            } else {
                                dr = if (dy > 0f) 1 else -1
                                dc = 0
                            }
                            val target = GridPos(startRow + dr, startCol + dc)
                            if (target.row in 0 until BOARD_SIZE && target.col in 0 until BOARD_SIZE) {
                                val travel = if (dr != 0) dy * dr else dx * dc
                                val fraction = (travel / latestCellSizePx).coerceIn(0f, 1f)
                                lastTarget = target
                                if (fraction >= commitFraction || (!change.pressed && dist >= flickThreshold)) {
                                    swiped = true
                                    if (latestCanInteract) {
                                        val startProg = if (hasRenderedDrag) {
                                            slideProgress.value.coerceIn(0f, 0.45f)
                                        } else {
                                            0f
                                        }
                                        liveDrag = startCell to target
                                        latestOnSwipe(startCell, target, startProg)
                                    }
                                } else if (change.pressed) {
                                    val pair = startCell to target
                                    if (liveDrag != pair) liveDrag = pair
                                    hasRenderedDrag = true
                                    scope.launch { slideProgress.snapTo(fraction) }
                                }
                            } else {
                                lastTarget = null
                                hasRenderedDrag = false
                                if (liveDrag != null) {
                                    liveDrag = null
                                    scope.launch { slideProgress.snapTo(0f) }
                                }
                            }
                        }

                        change.consume()

                        if (swiped) {
                            if (event.changes.any { it.pressed }) {
                                do {
                                    val drain = awaitPointerEvent()
                                    drain.changes.forEach { it.consume() }
                                } while (drain.changes.any { it.pressed })
                            }
                            break
                        }

                        if (!change.pressed) {
                            val t = lastTarget
                            if (t != null && dist >= flickThreshold && latestCanInteract) {
                                val startProg = if (hasRenderedDrag) {
                                    slideProgress.value.coerceIn(0f, 0.45f)
                                } else {
                                    0f
                                }
                                liveDrag = startCell to t
                                latestOnSwipe(startCell, t, startProg)
                            } else {
                                val cancellingDrag = liveDrag
                                if (cancellingDrag != null) {
                                    scope.launch {
                                        slideProgress.animateTo(0f, tween(110, easing = FastOutSlowInEasing))
                                        if (liveDrag == cancellingDrag) {
                                            liveDrag = null
                                        }
                                    }
                                }
                                if (dist < deadzone && latestCanInteract) {
                                    latestOnTap(startCell)
                                }
                            }
                            break
                        }
                    }
                }
            }
            .padding(boardPadding)
    ) {
        val boardSizeDp = minOf(maxWidth, maxHeight)
        val cellSizeDp = boardSizeDp / BOARD_SIZE
        val cellSizePx = with(density) { cellSizeDp.toPx() }
        latestCellSizePxState = cellSizePx

        val hasSpecials = remember(uiState.board) {
            uiState.board.any { row -> row.any { it.special != SpecialPower.NONE } }
        }
        val specialTransition = rememberInfiniteTransition(label = "board_specials")
        val specialPulseState = specialTransition.animateFloat(
            initialValue = 0.88f,
            targetValue = 1.12f,
            animationSpec = infiniteRepeatable(
                animation = tween(720, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "special_pulse"
        )
        val specialSpinState = specialTransition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(3200),
                repeatMode = RepeatMode.Restart
            ),
            label = "special_spin"
        )
        val pulseProvider = remember(hasSpecials) {
            { if (hasSpecials) specialPulseState.value else 1f }
        }
        val spinProvider = remember(hasSpecials) {
            { if (hasSpecials) specialSpinState.value else 0f }
        }

        Box(
            modifier = Modifier
                .size(boardSizeDp)
                .align(Alignment.Center)
                .clip(RoundedCornerShape(14.dp))
                .clipToBounds()
        ) {
            // 8x8 Checkerboard Wells (64 Bejeweled Boxes)
            Column(modifier = Modifier.fillMaxSize()) {
                for (r in 0 until BOARD_SIZE) {
                    Row(modifier = Modifier.weight(1f)) {
                        for (c in 0 until BOARD_SIZE) {
                            val wellColor = if ((r + c) % 2 == 0) CellWellEven else CellWellOdd
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .padding(2.dp)
                                    .background(wellColor, RoundedCornerShape(9.dp))
                            )
                        }
                    }
                }
            }

            // Animated Fruit Tiles keyed by Tile.id with GPU graphicsLayer transforms
            val board = uiState.board
            val slideFrom = if (uiState.phase == GamePhase.SWAPPING && activeSwap != null) {
                activeSwap.from
            } else {
                liveDrag?.first
            }
            val slideTo = if (uiState.phase == GamePhase.SWAPPING && activeSwap != null) {
                activeSwap.to
            } else {
                liveDrag?.second
            }

            if (board.size == BOARD_SIZE) {
                for (r in 0 until BOARD_SIZE) {
                    for (c in 0 until BOARD_SIZE) {
                        val tile = board[r][c]
                        val pos = GridPos(r, c)
                        val swapZIndex = when (pos) {
                            slideFrom -> 3f
                            slideTo -> 2f
                            else -> 0f
                        }
                        val slideOffsetXProvider: () -> Float = when (pos) {
                            slideFrom -> {
                                val dx = ((slideTo?.col ?: pos.col) - pos.col) * cellSizePx
                                { dx * slideProgress.value }
                            }
                            slideTo -> {
                                val dx = ((slideFrom?.col ?: pos.col) - pos.col) * cellSizePx
                                { dx * slideProgress.value }
                            }
                            else -> { { 0f } }
                        }
                        val slideOffsetYProvider: () -> Float = when (pos) {
                            slideFrom -> {
                                val dy = ((slideTo?.row ?: pos.row) - pos.row) * cellSizePx
                                { dy * slideProgress.value }
                            }
                            slideTo -> {
                                val dy = ((slideFrom?.row ?: pos.row) - pos.row) * cellSizePx
                                { dy * slideProgress.value }
                            }
                            else -> { { 0f } }
                        }
                        key(tile.id) {
                            AnimatedFruitCell(
                                tile = tile,
                                pos = pos,
                                cellSizeDp = cellSizeDp,
                                cellSizePx = cellSizePx,
                                phase = uiState.phase,
                                spawnStartRow = uiState.spawnStartRows[tile.id],
                                isSelected = uiState.selectedCell == pos,
                                swapZIndex = swapZIndex,
                                isExploding = pos in uiState.explodingPositions,
                                slideOffsetXProvider = slideOffsetXProvider,
                                slideOffsetYProvider = slideOffsetYProvider,
                                specialPulseProvider = pulseProvider,
                                specialSpinProvider = spinProvider
                            )
                        }
                    }
                }
            }

            // Starburst Row/Col Laser Beams
            uiState.laserEffects.forEach { laser ->
                key(laser.id) {
                    LaserBeamOverlay(
                        row = laser.row,
                        col = laser.col,
                        cellSizePx = cellSizePx,
                        boardSizeDp = boardSizeDp
                    )
                }
            }

            // Particle Bursts + Neon Shockwaves
            uiState.burstEffects.forEach { burst ->
                key(burst.id) {
                    ParticleBurstOverlay(
                        row = burst.row,
                        col = burst.col,
                        color = burst.fruit.primaryColor(),
                        cellSizePx = cellSizePx,
                        boardSizeDp = boardSizeDp
                    )
                }
            }

            // Floating Numeric Score Popups
            uiState.scorePopups.forEach { popup ->
                key(popup.id) {
                    ScorePopupOverlay(
                        row = popup.row,
                        col = popup.col,
                        points = popup.points,
                        combo = popup.combo,
                        cellSizePx = cellSizePx
                    )
                }
            }

            // Text-free Smart Shuffle icon overlay
            AnimatedVisibility(
                visible = uiState.showShuffleBanner,
                enter = fadeIn(tween(180)) + scaleIn(initialScale = 0.85f),
                exit = fadeOut(tween(180)) + scaleOut(targetScale = 0.88f),
                modifier = Modifier.fillMaxSize()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(ObsidianBg.copy(alpha = 0.72f), RoundedCornerShape(16.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .background(ArcadeSurfaceElevated, RoundedCornerShape(20.dp))
                            .border(2.dp, NeonCyan, RoundedCornerShape(20.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Shuffle,
                            contentDescription = stringResource(R.string.msg_smart_shuffle),
                            tint = NeonCyan,
                            modifier = Modifier.size(38.dp)
                        )
                    }
                }
            }
        }
    }
}

private val CascadeEasing = CubicBezierEasing(0.22f, 0.90f, 0.32f, 1.0f)

@Composable
private fun AnimatedFruitCell(
    tile: Tile,
    pos: GridPos,
    cellSizeDp: Dp,
    cellSizePx: Float,
    phase: GamePhase,
    spawnStartRow: Float?,
    isSelected: Boolean,
    swapZIndex: Float,
    isExploding: Boolean,
    slideOffsetXProvider: () -> Float,
    slideOffsetYProvider: () -> Float,
    specialPulseProvider: () -> Float,
    specialSpinProvider: () -> Float
) {
    val targetXPx = cellSizePx * pos.col
    val targetYPx = cellSizePx * pos.row

    val animX = remember { Animatable(targetXPx) }
    val animY = remember { Animatable(targetYPx) }
    val spawnPop = remember { Animatable(1f) }
    var initialized by remember { mutableStateOf(false) }
    var lastCellSizePx by remember { mutableFloatStateOf(0f) }
    var wasInSwapping by remember { mutableStateOf(false) }
    val latestPhase by rememberUpdatedState(phase)

    if (phase == GamePhase.SWAPPING) {
        wasInSwapping = true
    } else if (phase != GamePhase.EXPLODING) {
        wasInSwapping = false
    }

    LaunchedEffect(targetXPx, targetYPx, cellSizePx) {
        if (cellSizePx <= 0f) return@LaunchedEffect

        if (!initialized) {
            initialized = true
            lastCellSizePx = cellSizePx
            animX.snapTo(targetXPx)
            if (spawnStartRow != null) {
                val startYPx = spawnStartRow * cellSizePx
                animY.snapTo(startYPx)
                if (abs(startYPx - targetYPx) > 0.5f) {
                    animY.animateTo(
                        targetValue = targetYPx,
                        animationSpec = tween(durationMillis = 225, easing = CascadeEasing)
                    )
                } else {
                    // Special tile forged in-place at anchor pops cleanly instead of falling
                    spawnPop.snapTo(0.62f)
                    spawnPop.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing)
                    )
                }
            } else {
                animY.snapTo(targetYPx)
            }
            return@LaunchedEffect
        }

        if (abs(lastCellSizePx - cellSizePx) > 0.5f) {
            lastCellSizePx = cellSizePx
            animX.snapTo(targetXPx)
            animY.snapTo(targetYPx)
            return@LaunchedEffect
        }

        // Swapped tiles were already slid visually to their destination via slideProgress == 1f
        if (wasInSwapping && latestPhase == GamePhase.EXPLODING) {
            wasInSwapping = false
            animX.snapTo(targetXPx)
            animY.snapTo(targetYPx)
            return@LaunchedEffect
        }

        val moveSpec = when (latestPhase) {
            GamePhase.SHUFFLING -> tween<Float>(durationMillis = 250, easing = FastOutSlowInEasing)
            GamePhase.CASCADING -> tween<Float>(durationMillis = 215, easing = CascadeEasing)
            else -> tween<Float>(durationMillis = 140, easing = FastOutSlowInEasing)
        }

        launch {
            if (abs(animX.value - targetXPx) > 0.5f) {
                animX.animateTo(targetValue = targetXPx, animationSpec = moveSpec)
            } else {
                animX.snapTo(targetXPx)
            }
        }
        launch {
            if (abs(animY.value - targetYPx) > 0.5f) {
                animY.animateTo(targetValue = targetYPx, animationSpec = moveSpec)
            } else {
                animY.snapTo(targetYPx)
            }
        }
    }

    val scale by animateFloatAsState(
        targetValue = when {
            isExploding -> 0.14f
            isSelected -> 1.10f
            else -> 1.0f
        },
        animationSpec = tween(
            durationMillis = if (isExploding) 155 else 120,
            easing = FastOutSlowInEasing
        ),
        label = "tile_scale"
    )
    val alpha by animateFloatAsState(
        targetValue = if (isExploding) 0f else 1f,
        animationSpec = tween(durationMillis = 155, easing = FastOutSlowInEasing),
        label = "tile_alpha"
    )

    val effectiveZ = if (isSelected) maxOf(swapZIndex, 2f) else swapZIndex
    val isSnappingFromSwap = wasInSwapping && phase == GamePhase.EXPLODING

    Box(
        modifier = Modifier
            .size(cellSizeDp)
            .zIndex(effectiveZ)
            .graphicsLayer {
                val combinedScale = scale * spawnPop.value
                val baseX = if (isSnappingFromSwap) targetXPx else animX.value
                val baseY = if (isSnappingFromSwap) targetYPx else animY.value
                translationX = baseX + slideOffsetXProvider()
                translationY = baseY + slideOffsetYProvider()
                scaleX = combinedScale
                scaleY = combinedScale
                this.alpha = alpha
            }
            .padding(3.dp)
            .then(
                if (isSelected) {
                    Modifier
                        .background(NeonCyan.copy(alpha = 0.16f), RoundedCornerShape(11.dp))
                        .border(2.dp, NeonCyan, RoundedCornerShape(11.dp))
                } else {
                    Modifier
                }
            )
            .testTag("cell_${pos.row}_${pos.col}"),
        contentAlignment = Alignment.Center
    ) {
        NeonFruitPiece(
            fruit = tile.fruit,
            special = tile.special,
            isSelected = isSelected,
            specialPulseProvider = specialPulseProvider,
            specialSpinProvider = specialSpinProvider
        )
    }
}

@Composable
private fun LaserBeamOverlay(
    row: Int,
    col: Int,
    cellSizePx: Float,
    boardSizeDp: Dp
) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        progress.animateTo(1f, tween(220, easing = FastOutSlowInEasing))
    }
    Canvas(modifier = Modifier.size(boardSizeDp)) {
        val cx = (col + 0.5f) * cellSizePx
        val cy = (row + 0.5f) * cellSizePx
        val alpha = (1f - progress.value * 0.6f).coerceIn(0f, 1f)
        val stroke = cellSizePx * 0.34f * (1f - progress.value * 0.5f)
        drawLine(
            color = NeonCyan.copy(alpha = alpha),
            start = Offset(0f, cy),
            end = Offset(size.width, cy),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
        drawLine(
            color = NeonCyan.copy(alpha = alpha),
            start = Offset(cx, 0f),
            end = Offset(cx, size.height),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
    }
}

@Composable
private fun ParticleBurstOverlay(
    row: Int,
    col: Int,
    color: Color,
    cellSizePx: Float,
    boardSizeDp: Dp
) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        progress.animateTo(1f, tween(250, easing = FastOutSlowInEasing))
    }
    Canvas(modifier = Modifier.size(boardSizeDp)) {
        val cx = (col + 0.5f) * cellSizePx
        val cy = (row + 0.5f) * cellSizePx
        val p = progress.value
        val alpha = (1f - p).coerceIn(0f, 1f)

        // Expanding neon shockwave ring
        drawCircle(
            color = color.copy(alpha = alpha * 0.75f),
            radius = cellSizePx * (0.28f + p * 0.85f),
            center = Offset(cx, cy),
            style = Stroke(width = cellSizePx * 0.08f * (1f - p * 0.7f))
        )

        val radius = cellSizePx * (0.2f + p * 0.85f)
        for (i in 0 until 8) {
            val angle = Math.toRadians((i * 45).toDouble())
            val px = cx + (cos(angle) * radius).toFloat()
            val py = cy + (sin(angle) * radius).toFloat()
            drawCircle(
                color = color.copy(alpha = alpha),
                radius = cellSizePx * 0.095f * (1f - p * 0.5f),
                center = Offset(px, py)
            )
        }
    }
}

@Composable
private fun ScorePopupOverlay(
    row: Int,
    col: Int,
    points: Int,
    combo: Int,
    cellSizePx: Float
) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        progress.animateTo(1f, tween(680, easing = FastOutSlowInEasing))
    }
    val text = if (combo > 1) "+$points ${combo}×" else "+$points"
    Box(
        modifier = Modifier
            .zIndex(5f)
            .graphicsLayer {
                val p = progress.value
                translationX = (col + 0.15f) * cellSizePx
                translationY = (row + 0.25f) * cellSizePx - p * cellSizePx * 0.85f
                val s = if (p < 0.2f) 0.75f + p * 1.75f else 1.1f - (p - 0.2f) * 0.2f
                scaleX = s
                scaleY = s
                alpha = if (p < 0.7f) 1f else ((1f - p) / 0.3f).coerceIn(0f, 1f)
            }
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.titleMedium.copy(
                fontFeatureSettings = "tnum"
            ),
            color = if (combo > 1) NeonCyan else SolarGold
        )
    }
}
