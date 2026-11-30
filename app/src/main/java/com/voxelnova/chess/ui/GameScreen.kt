package com.voxelnova.chess.ui

import android.content.Intent
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.AlertDialog
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.voxelnova.chess.R
import com.voxelnova.chess.core.BLACK
import com.voxelnova.chess.core.EndReason
import com.voxelnova.chess.core.GameResult
import com.voxelnova.chess.core.Piece
import com.voxelnova.chess.core.WHITE
import com.voxelnova.chess.data.AppSettings
import com.voxelnova.chess.ui.theme.MoveTextStyle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GameScreen(
    vm: GameViewModel,
    state: UiState,
    settings: AppSettings,
    onBack: () -> Unit,
    onNewGame: () -> Unit,
    onSettings: () -> Unit,
) {
    var confirmResign by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val sounds = remember { Sounds(context) }
    DisposableEffect(Unit) { onDispose { sounds.release() } }

    // Sound + haptics when a move is played
    var lastCount by remember { mutableIntStateOf(state.sanMoves.size) }
    LaunchedEffect(state.sanMoves.size, state.result) {
        val n = state.sanMoves.size
        if (n == lastCount + 1) {
            if (settings.sound) sounds.playMove(state.sanMoves.last())
            if (settings.haptics) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
        lastCount = n
    }
    LaunchedEffect(state.showGameOver) {
        if (state.showGameOver && settings.sound) sounds.playEnd()
    }

    val title = if (state.settings.mode == Mode.COMPUTER) {
        stringResource(R.string.vs_computer_level, state.settings.level)
    } else stringResource(R.string.play_friend)

    androidx.compose.material3.Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(title, style = MaterialTheme.typography.titleMedium) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(painterResource(R.drawable.ic_arrow_back), stringResource(R.string.back)) }
                },
                actions = {
                    IconButton(onClick = onSettings) { Icon(painterResource(R.drawable.ic_settings), stringResource(R.string.settings)) }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = Color.Transparent),
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) { padding ->
        BoxWithConstraints(Modifier.fillMaxSize().padding(padding)) {
            val wide = maxWidth > maxHeight * 1.1f
            val board = @Composable { m: Modifier ->
                ChessBoard(
                    state = state,
                    settings = settings,
                    onTap = vm::onSquareTapped,
                    onDragStart = vm::select,
                    onDrop = vm::drop,
                    modifier = m,
                )
            }
            val topColor = if (state.flipped) WHITE else BLACK
            if (wide) {
                Row(Modifier.fillMaxSize().padding(12.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    board(Modifier.fillMaxHeight())
                    Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        PlayerBar(state, topColor)
                        PlayerBar(state, -topColor)
                        StatusChip(state)
                        MoveList(state)
                        Spacer(Modifier.weight(1f))
                        ActionBar(vm, state, onNewGame, { confirmResign = true })
                    }
                }
            } else {
                Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Column(
                        Modifier.widthIn(max = 640.dp).padding(horizontal = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        PlayerBar(state, topColor)
                        board(Modifier.fillMaxWidth())
                        PlayerBar(state, -topColor)
                    }
                    Spacer(Modifier.height(10.dp))
                    Column(Modifier.widthIn(max = 640.dp).padding(horizontal = 12.dp).weight(1f)) {
                        StatusChip(state)
                        Spacer(Modifier.height(6.dp))
                        MoveList(state)
                    }
                    ActionBar(vm, state, onNewGame, { confirmResign = true })
                }
            }
        }
    }

    state.pendingPromotion?.let { PromotionDialog(color = state.position.sideToMove, onPick = vm::choosePromotion) }
    if (state.showGameOver) {
        GameOverDialog(
            state = state,
            onRematch = { vm.dismissGameOver(); vm.newGame(state.settings) },
            onNew = { vm.dismissGameOver(); onNewGame() },
            onShare = { sharePgn(context, vm, state, context.getString(R.string.white), context.getString(R.string.black), context.getString(R.string.you), context.getString(R.string.computer)) },
            onClose = vm::dismissGameOver,
        )
    }
    if (state.engineError) {
        AlertDialog(
            onDismissRequest = vm::dismissEngineError,
            confirmButton = { TextButton(onClick = vm::dismissEngineError) { Text(stringResource(R.string.ok)) } },
            title = { Text(stringResource(R.string.engine_error_title)) },
            text = { Text(stringResource(R.string.engine_error_text)) },
        )
    }
    if (confirmResign) {
        AlertDialog(
            onDismissRequest = { confirmResign = false },
            confirmButton = { TextButton(onClick = { confirmResign = false; vm.resign() }) { Text(stringResource(R.string.resign)) } },
            dismissButton = { TextButton(onClick = { confirmResign = false }) { Text(stringResource(R.string.cancel)) } },
            icon = { Icon(painterResource(R.drawable.ic_flag), null) },
            title = { Text(stringResource(R.string.resign_confirm)) },
        )
    }
}

private fun sharePgn(context: android.content.Context, vm: GameViewModel, state: UiState, white: String, black: String, you: String, computer: String) {
    val s = state.settings
    val (w, b) = when {
        s.mode == Mode.FRIEND -> white to black
        s.humanColor == WHITE -> you to "$computer (${s.level})"
        else -> "$computer (${s.level})" to you
    }
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, vm.pgn(w, b))
    }
    context.startActivity(Intent.createChooser(send, null))
}

@Composable
private fun PlayerBar(state: UiState, color: Int) {
    val s = state.settings
    val isComputer = s.mode == Mode.COMPUTER && color != s.humanColor
    val name = when {
        s.mode == Mode.FRIEND -> stringResource(if (color == WHITE) R.string.white else R.string.black)
        isComputer -> stringResource(R.string.computer)
        else -> stringResource(R.string.you)
    }
    val subtitle = when {
        isComputer -> stringResource(R.string.level_short, s.level, stringResource(levelName(s.level)))
        else -> stringResource(if (color == WHITE) R.string.white else R.string.black)
    }
    val active = state.result == GameResult.ONGOING && state.position.sideToMove == color
    val border by animateColorAsState(
        if (active) MaterialTheme.colorScheme.primary else Color.Transparent, label = "turn",
    )

    // Captured pieces (of the opponent) and material advantage
    val captured = state.captured.filter { Piece.color(it) == -color }.sortedByDescending { pieceValue(Piece.type(it)) }
    var mine = 0; var theirs = 0
    for (sq in 0 until 64) {
        val p = state.position[sq]
        if (Piece.color(p) == color) mine += pieceValue(Piece.type(p))
        else if (p != 0) theirs += pieceValue(Piece.type(p))
    }
    val adv = mine - theirs

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(2.dp, border),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(40.dp).clip(RoundedCornerShape(10.dp))
                    .background(if (color == WHITE) Color(0xFFF2E6D6) else Color(0xFF3A3029)),
                contentAlignment = Alignment.Center,
            ) {
                if (isComputer) Icon(painterResource(R.drawable.ic_smart_toy), null,
                    tint = if (color == WHITE) Color(0xFF5A3D1C) else Color(0xFFE8B86D), modifier = Modifier.size(26.dp))
                else PieceImage(Piece.KING * color, 34.dp)
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, maxLines = 1)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (captured.isEmpty()) {
                        Text(subtitle, style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    } else {
                        Box(Modifier.height(18.dp)) {
                            captured.forEachIndexed { i, p ->
                                PieceImage(p, 18.dp, Modifier.offset(x = (i * 11).dp))
                            }
                        }
                        Spacer(Modifier.width((captured.size * 11 + 10).dp))
                        if (adv > 0) Text("+$adv", style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            if (isComputer && state.thinking) {
                CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
            }
        }
    }
}

@Composable
private fun StatusChip(state: UiState) {
    val pos = state.position
    val over = state.result != GameResult.ONGOING
    val text = when {
        over -> resultText(state)
        state.thinking && state.humanToMove -> stringResource(R.string.thinking_hint)
        state.thinking -> stringResource(R.string.thinking)
        state.settings.mode == Mode.COMPUTER -> stringResource(if (pos.inCheck()) R.string.your_move_check else R.string.your_move)
        else -> {
            val side = stringResource(if (pos.sideToMove == WHITE) R.string.white else R.string.black)
            stringResource(if (pos.inCheck()) R.string.side_to_move_check else R.string.side_to_move, side)
        }
    }
    val bg = when {
        over -> MaterialTheme.colorScheme.tertiary.copy(alpha = 0.2f)
        pos.inCheck() -> Color(0x33E53935)
        else -> MaterialTheme.colorScheme.secondaryContainer
    }
    Box(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(bg).padding(horizontal = 14.dp, vertical = 8.dp),
    ) {
        Text(text, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun resultText(state: UiState): String {
    val who = when (state.result) {
        GameResult.WHITE_WINS -> stringResource(R.string.white_wins)
        GameResult.BLACK_WINS -> stringResource(R.string.black_wins)
        else -> stringResource(R.string.draw)
    }
    return "$who · ${reasonText(state.endReason)}"
}

@Composable
private fun reasonText(r: EndReason): String = when (r) {
    EndReason.CHECKMATE -> stringResource(R.string.reason_checkmate)
    EndReason.STALEMATE -> stringResource(R.string.reason_stalemate)
    EndReason.REPETITION -> stringResource(R.string.reason_repetition)
    EndReason.FIFTY_MOVES -> stringResource(R.string.reason_fifty)
    EndReason.INSUFFICIENT_MATERIAL -> stringResource(R.string.reason_material)
    EndReason.RESIGNATION -> stringResource(R.string.reason_resign)
    EndReason.NONE -> ""
}

@Composable
private fun MoveList(state: UiState) {
    val listState = rememberLazyListState()
    val pairs = state.sanMoves.chunked(2)
    LaunchedEffect(state.sanMoves.size) {
        if (pairs.isNotEmpty()) listState.animateScrollToItem(pairs.lastIndex)
    }
    if (pairs.isEmpty()) {
        Text(
            stringResource(R.string.no_moves_yet),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(vertical = 6.dp, horizontal = 4.dp),
        )
        return
    }
    LazyRow(state = listState, horizontalArrangement = Arrangement.spacedBy(6.dp), contentPadding = PaddingValues(vertical = 4.dp)) {
        itemsIndexed(pairs) { i, pair ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("${i + 1}.", style = MoveTextStyle, color = MaterialTheme.colorScheme.onSurfaceVariant)
                pair.forEachIndexed { j, san ->
                    val isLast = i * 2 + j == state.sanMoves.lastIndex
                    Text(
                        san,
                        style = MoveTextStyle,
                        fontWeight = if (isLast) FontWeight.Bold else FontWeight.Medium,
                        color = if (isLast) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(start = 4.dp).clip(RoundedCornerShape(6.dp))
                            .background(if (isLast) MaterialTheme.colorScheme.primary else Color.Transparent)
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun ActionBar(vm: GameViewModel, state: UiState, onNewGame: () -> Unit, onResign: () -> Unit) {
    val over = state.result != GameResult.ONGOING
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            Modifier.fillMaxWidth().widthIn(max = 640.dp).padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            ActionButton(R.drawable.ic_add, R.string.new_game_short, true, onNewGame)
            ActionButton(R.drawable.ic_undo, R.string.undo, state.canUndo) { vm.undo() }
            ActionButton(R.drawable.ic_lightbulb, R.string.hint, state.interactive) { vm.hint() }
            ActionButton(R.drawable.ic_swap_vert, R.string.flip, true) { vm.flip() }
            ActionButton(R.drawable.ic_flag, R.string.resign, !over && state.canUndo, onResign)
        }
    }
}

@Composable
private fun ActionButton(icon: Int, label: Int, enabled: Boolean, onClick: () -> Unit) {
    val alpha = if (enabled) 1f else 0.38f
    Column(
        Modifier.clip(RoundedCornerShape(12.dp)).clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(painterResource(icon), null, tint = MaterialTheme.colorScheme.onSurface.copy(alpha = alpha), modifier = Modifier.size(24.dp))
        Text(stringResource(label), style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = alpha), maxLines = 1)
    }
}

@Composable
private fun PromotionDialog(color: Int, onPick: (Int?) -> Unit) {
    AlertDialog(
        onDismissRequest = { onPick(null) },
        confirmButton = {},
        dismissButton = { TextButton(onClick = { onPick(null) }) { Text(stringResource(R.string.cancel)) } },
        title = { Text(stringResource(R.string.promote_to)) },
        text = {
            Row(horizontalArrangement = Arrangement.SpaceEvenly, modifier = Modifier.fillMaxWidth()) {
                for (t in listOf(Piece.QUEEN, Piece.ROOK, Piece.BISHOP, Piece.KNIGHT)) {
                    Box(
                        Modifier.size(60.dp).clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                            .clickable { onPick(t) },
                        contentAlignment = Alignment.Center,
                    ) { PieceImage(t * color, 50.dp) }
                }
            }
        },
    )
}

@Composable
private fun GameOverDialog(state: UiState, onRematch: () -> Unit, onNew: () -> Unit, onShare: () -> Unit, onClose: () -> Unit) {
    val s = state.settings
    val humanWon = s.mode == Mode.COMPUTER && (
        (state.result == GameResult.WHITE_WINS && s.humanColor == WHITE) ||
            (state.result == GameResult.BLACK_WINS && s.humanColor == BLACK))
    val title = when {
        state.result == GameResult.DRAW -> stringResource(R.string.draw)
        s.mode == Mode.COMPUTER -> stringResource(if (humanWon) R.string.you_won else R.string.you_lost)
        else -> stringResource(if (state.result == GameResult.WHITE_WINS) R.string.white_wins else R.string.black_wins)
    }
    Dialog(onDismissRequest = onClose) {
        Card(
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        ) {
            Column(Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    Modifier.size(88.dp).clip(CircleShape)
                        .background(MaterialTheme.colorScheme.tertiary.copy(alpha = 0.18f))
                        .border(2.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.6f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    when {
                        humanWon -> Icon(painterResource(R.drawable.ic_emoji_events), null,
                            tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(52.dp))
                        state.result == GameResult.DRAW -> Row {
                            PieceImage(Piece.KING, 40.dp); PieceImage(-Piece.KING, 40.dp)
                        }
                        else -> PieceImage(if (state.result == GameResult.WHITE_WINS) Piece.KING else -Piece.KING, 64.dp)
                    }
                }
                Spacer(Modifier.height(16.dp))
                Text(title, style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
                Spacer(Modifier.height(4.dp))
                Text(reasonText(state.endReason), style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(4.dp))
                Text(stringResource(R.string.moves_count, (state.sanMoves.size + 1) / 2),
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(20.dp))
                Button(onClick = onRematch, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                    Icon(painterResource(R.drawable.ic_refresh), null, Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.rematch))
                }
                Spacer(Modifier.height(8.dp))
                OutlinedButton(onClick = onNew, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                    Text(stringResource(R.string.new_game))
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    TextButton(onClick = onShare) {
                        Icon(painterResource(R.drawable.ic_share), null, Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.share))
                    }
                    TextButton(onClick = onClose) { Text(stringResource(R.string.view_board)) }
                }
            }
        }
    }
}

fun levelName(level: Int): Int = when {
    level <= 2 -> R.string.level_name_beginner
    level <= 4 -> R.string.level_name_casual
    level <= 6 -> R.string.level_name_club
    level <= 8 -> R.string.level_name_strong
    else -> R.string.level_name_master
}
