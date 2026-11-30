package com.voxelnova.chess.ui

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.voxelnova.chess.R
import com.voxelnova.chess.core.BLACK
import com.voxelnova.chess.core.EndReason
import com.voxelnova.chess.core.GameResult
import com.voxelnova.chess.core.Piece
import com.voxelnova.chess.core.WHITE

@Composable
fun GameScreen(vm: GameViewModel, state: UiState, onMenu: () -> Unit) {
    var showNewGame by remember { mutableStateOf(false) }
    var confirmResign by remember { mutableStateOf(false) }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val wide = maxWidth > maxHeight
        if (wide) {
            Row(Modifier.fillMaxSize().padding(12.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                ChessBoard(state, vm::onSquareTapped, Modifier.fillMaxHeight())
                Column(Modifier.weight(1f).fillMaxSize().verticalScroll(rememberScrollState())) {
                    InfoPanel(state)
                    Spacer(Modifier.height(12.dp))
                    Controls(vm, state, onMenu, { showNewGame = true }, { confirmResign = true })
                }
            }
        } else {
            Column(Modifier.fillMaxSize().padding(vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                CapturedRow(state, if (state.flipped) WHITE else BLACK)
                ChessBoard(state, vm::onSquareTapped, Modifier.fillMaxWidth().widthIn(max = 640.dp))
                CapturedRow(state, if (state.flipped) BLACK else WHITE)
                Column(Modifier.padding(horizontal = 12.dp).weight(1f).verticalScroll(rememberScrollState())) {
                    StatusLine(state)
                    MoveList(state)
                }
                Controls(vm, state, onMenu, { showNewGame = true }, { confirmResign = true })
            }
        }
    }

    state.pendingPromotion?.let {
        PromotionDialog(color = state.position.sideToMove, onPick = vm::choosePromotion)
    }
    if (state.showGameOver) GameOverDialog(state, onNew = { vm.dismissGameOver(); showNewGame = true }, onClose = vm::dismissGameOver)
    if (state.engineError) {
        AlertDialog(
            onDismissRequest = vm::dismissEngineError,
            confirmButton = { TextButton(onClick = vm::dismissEngineError) { Text(stringResource(R.string.ok)) } },
            title = { Text(stringResource(R.string.engine_error_title)) },
            text = { Text(stringResource(R.string.engine_error_text)) },
        )
    }
    if (showNewGame) {
        NewGameDialog(initial = vm.lastSettings, onStart = { showNewGame = false; vm.newGame(it) }, onDismiss = { showNewGame = false })
    }
    if (confirmResign) {
        AlertDialog(
            onDismissRequest = { confirmResign = false },
            confirmButton = { TextButton(onClick = { confirmResign = false; vm.resign() }) { Text(stringResource(R.string.resign)) } },
            dismissButton = { TextButton(onClick = { confirmResign = false }) { Text(stringResource(R.string.cancel)) } },
            title = { Text(stringResource(R.string.resign_confirm)) },
        )
    }
}

@Composable
private fun InfoPanel(state: UiState) {
    CapturedRow(state, BLACK)
    CapturedRow(state, WHITE)
    StatusLine(state)
    MoveList(state)
}

@Composable
private fun CapturedRow(state: UiState, ofColor: Int) {
    // Show pieces of the opposite colour that `ofColor` has captured.
    val pieces = state.captured.filter { Piece.color(it) == -ofColor }
        .sortedByDescending { Piece.type(it) }
    val text = pieces.joinToString("") { pieceGlyph(it) }
    Text(
        text = text,
        fontSize = 20.sp,
        color = if (ofColor == WHITE) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.fillMaxWidth().height(28.dp).padding(horizontal = 12.dp),
    )
}

@Composable
private fun StatusLine(state: UiState) {
    val pos = state.position
    val text = when {
        state.result != GameResult.ONGOING -> resultText(state)
        state.thinking && state.humanToMove -> stringResource(R.string.thinking_hint)
        state.thinking -> stringResource(R.string.thinking)
        state.settings.mode == Mode.COMPUTER -> stringResource(if (pos.inCheck()) R.string.your_move_check else R.string.your_move)
        else -> {
            val side = stringResource(if (pos.sideToMove == WHITE) R.string.white else R.string.black)
            stringResource(if (pos.inCheck()) R.string.side_to_move_check else R.string.side_to_move, side)
        }
    }
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        if (state.thinking) {
            CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
            Spacer(Modifier.width(8.dp))
        }
        Text(text, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun resultText(state: UiState): String {
    val who = when (state.result) {
        GameResult.WHITE_WINS -> stringResource(R.string.white_wins)
        GameResult.BLACK_WINS -> stringResource(R.string.black_wins)
        else -> stringResource(R.string.draw)
    }
    val why = when (state.endReason) {
        EndReason.CHECKMATE -> stringResource(R.string.reason_checkmate)
        EndReason.STALEMATE -> stringResource(R.string.reason_stalemate)
        EndReason.REPETITION -> stringResource(R.string.reason_repetition)
        EndReason.FIFTY_MOVES -> stringResource(R.string.reason_fifty)
        EndReason.INSUFFICIENT_MATERIAL -> stringResource(R.string.reason_material)
        EndReason.RESIGNATION -> stringResource(R.string.reason_resign)
        EndReason.NONE -> ""
    }
    return "$who · $why"
}

@Composable
private fun MoveList(state: UiState) {
    val scroll = rememberScrollState()
    LaunchedEffect(state.sanMoves.size) { scroll.animateScrollTo(scroll.maxValue) }
    val sb = StringBuilder()
    state.sanMoves.forEachIndexed { i, s ->
        if (i % 2 == 0) sb.append("${i / 2 + 1}. ")
        sb.append(s).append(if (i % 2 == 0) " " else "   ")
    }
    Text(
        text = sb.toString().ifEmpty { "—" },
        style = MaterialTheme.typography.bodyMedium,
        modifier = Modifier.fillMaxWidth().horizontalScroll(scroll).padding(vertical = 4.dp),
        maxLines = 1,
        softWrap = false,
    )
}

@Composable
private fun Controls(vm: GameViewModel, state: UiState, onMenu: () -> Unit, onNew: () -> Unit, onResign: () -> Unit) {
    val context = LocalContext.current
    val canAct = !state.thinking
    val over = state.result != GameResult.ONGOING
    val white = stringResource(R.string.white)
    val black = stringResource(R.string.black)
    val you = stringResource(R.string.you)
    val computer = stringResource(R.string.computer)
    Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FilledTonalButton(onClick = vm::undo, enabled = state.canUndo, modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.undo), maxLines = 1)
            }
            FilledTonalButton(
                onClick = vm::hint,
                enabled = canAct && !over && state.humanToMove,
                modifier = Modifier.weight(1f),
            ) { Text(stringResource(R.string.hint), maxLines = 1) }
            FilledTonalButton(onClick = vm::flip, modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.flip), maxLines = 1)
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            OutlinedButton(onClick = onMenu, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.menu), maxLines = 1) }
            OutlinedButton(onClick = onNew, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.new_game), maxLines = 1) }
            if (over) {
                OutlinedButton(onClick = {
                    val s = state.settings
                    val (w, b) = if (s.mode == Mode.FRIEND) white to black
                    else if (s.humanColor == WHITE) you to computer else computer to you
                    val send = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, vm.pgn(w, b))
                    }
                    context.startActivity(Intent.createChooser(send, null))
                }, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.share), maxLines = 1) }
            } else {
                OutlinedButton(onClick = onResign, enabled = state.canUndo, modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.resign), maxLines = 1)
                }
            }
        }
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
                    Box(Modifier.size(64.dp), contentAlignment = Alignment.Center) {
                        TextButton(onClick = { onPick(t) }) {
                            Text(pieceGlyph(t * color), fontSize = 40.sp, textAlign = TextAlign.Center)
                        }
                    }
                }
            }
        },
    )
}

@Composable
private fun GameOverDialog(state: UiState, onNew: () -> Unit, onClose: () -> Unit) {
    val title = when {
        state.result == GameResult.DRAW -> stringResource(R.string.draw)
        state.settings.mode == Mode.COMPUTER -> {
            val humanWon = (state.result == GameResult.WHITE_WINS && state.settings.humanColor == WHITE) ||
                (state.result == GameResult.BLACK_WINS && state.settings.humanColor == BLACK)
            stringResource(if (humanWon) R.string.you_won else R.string.you_lost)
        }
        else -> stringResource(if (state.result == GameResult.WHITE_WINS) R.string.white_wins else R.string.black_wins)
    }
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(title) },
        text = { Text(resultText(state)) },
        confirmButton = { TextButton(onClick = onNew) { Text(stringResource(R.string.new_game)) } },
        dismissButton = { TextButton(onClick = onClose) { Text(stringResource(R.string.close)) } },
    )
}
