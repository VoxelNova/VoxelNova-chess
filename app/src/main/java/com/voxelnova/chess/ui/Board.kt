package com.voxelnova.chess.ui

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import com.voxelnova.chess.core.Piece
import com.voxelnova.chess.core.Sq
import com.voxelnova.chess.core.WHITE

object BoardColors {
    val light = Color(0xFFF0D9B5)
    val dark = Color(0xFFB58863)
    val lastMove = Color(0x99CDD26A)
    val selected = Color(0xAA829769)
    val target = Color(0x55303030)
    val check = Color(0xCCE04040)
    val hint = Color(0xCC3A7BD5)
}

/** Glyphs for the filled ("black") chess symbols, forced to text presentation. */
private fun glyph(type: Int): String = when (type) {
    Piece.KING -> "♚"
    Piece.QUEEN -> "♛"
    Piece.ROOK -> "♜"
    Piece.BISHOP -> "♝"
    Piece.KNIGHT -> "♞"
    else -> "♟"
} + "︎"

fun pieceGlyph(piece: Int): String = glyph(Piece.type(piece))

@Composable
fun ChessBoard(
    state: UiState,
    onSquare: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val fill = remember { Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER; typeface = Typeface.DEFAULT } }
    val stroke = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER; typeface = Typeface.DEFAULT; style = Paint.Style.STROKE
        }
    }
    val coord = remember { Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = Typeface.DEFAULT_BOLD } }

    val flipped = state.flipped
    Canvas(
        modifier = modifier
            .aspectRatio(1f)
            .pointerInput(flipped) {
                detectTapGestures { offset ->
                    // Read the size at tap time: it is always the current, measured size.
                    val cell = size.width / 8f
                    if (cell <= 0f) return@detectTapGestures
                    val col = (offset.x / cell).toInt().coerceIn(0, 7)
                    val row = (offset.y / cell).toInt().coerceIn(0, 7)
                    onSquare(squareAt(col, row, flipped))
                }
            }
    ) {
        val cell = size.width / 8f
        val pos = state.position
        val checkSq = if (pos.inCheck()) pos.kingSquare(pos.sideToMove) else -1

        for (row in 0..7) for (col in 0..7) {
            val sq = squareAt(col, row, flipped)
            val topLeft = Offset(col * cell, row * cell)
            val isLight = (Sq.file(sq) + Sq.rank(sq)) % 2 == 1
            drawRect(if (isLight) BoardColors.light else BoardColors.dark, topLeft, Size(cell, cell))
            val lm = state.lastMove
            if (lm != null && (sq == lm.from || sq == lm.to)) drawRect(BoardColors.lastMove, topLeft, Size(cell, cell))
            if (sq == state.selected) drawRect(BoardColors.selected, topLeft, Size(cell, cell))
            if (sq == checkSq) {
                drawCircle(BoardColors.check, radius = cell * 0.48f, center = topLeft + Offset(cell / 2, cell / 2))
            }
            val h = state.hint
            if (h != null && (sq == h.from || sq == h.to)) {
                drawRect(BoardColors.hint, topLeft + Offset(2f, 2f), Size(cell - 4f, cell - 4f), style = Stroke(width = cell * 0.08f))
            }
        }

        // Pieces
        drawIntoCanvas { canvas ->
            val nc = canvas.nativeCanvas
            fill.textSize = cell * 0.82f
            stroke.textSize = cell * 0.82f
            stroke.strokeWidth = cell * 0.035f
            val fm = fill.fontMetrics
            val baselineShift = -(fm.ascent + fm.descent) / 2f
            for (row in 0..7) for (col in 0..7) {
                val sq = squareAt(col, row, flipped)
                val p = pos[sq]
                if (p == 0) continue
                val cx = col * cell + cell / 2
                val cy = row * cell + cell / 2 + baselineShift
                val g = pieceGlyph(p)
                if (Piece.color(p) == WHITE) {
                    fill.color = 0xFFFFFFFF.toInt()
                    stroke.color = 0xFF222222.toInt()
                } else {
                    fill.color = 0xFF1E1E1E.toInt()
                    stroke.color = 0xFF000000.toInt()
                }
                nc.drawText(g, cx, cy, fill)
                nc.drawText(g, cx, cy, stroke)
            }

            // Coordinates
            coord.textSize = cell * 0.2f
            for (i in 0..7) {
                val fileSq = squareAt(i, 7, flipped)
                val rankSq = squareAt(0, i, flipped)
                coord.color = (if ((Sq.file(fileSq) + Sq.rank(fileSq)) % 2 == 1) BoardColors.dark else BoardColors.light).toArgb()
                nc.drawText(('a' + Sq.file(fileSq)).toString(), i * cell + cell - cell * 0.18f, 8 * cell - cell * 0.06f, coord)
                coord.color = (if ((Sq.file(rankSq) + Sq.rank(rankSq)) % 2 == 1) BoardColors.dark else BoardColors.light).toArgb()
                nc.drawText(('1' + Sq.rank(rankSq)).toString(), cell * 0.05f, i * cell + cell * 0.22f, coord)
            }
        }

        // Legal move markers on top of pieces
        for (t in state.targets) {
            val (col, row) = cellOf(t, flipped)
            val center = Offset(col * cell + cell / 2, row * cell + cell / 2)
            if (pos[t] != 0) drawCircle(BoardColors.target, radius = cell * 0.46f, center = center, style = Stroke(width = cell * 0.08f))
            else drawCircle(BoardColors.target, radius = cell * 0.16f, center = center)
        }
    }
}

private fun squareAt(col: Int, row: Int, flipped: Boolean): Int =
    if (!flipped) Sq.of(col, 7 - row) else Sq.of(7 - col, row)

private fun cellOf(sq: Int, flipped: Boolean): Pair<Int, Int> =
    if (!flipped) Sq.file(sq) to 7 - Sq.rank(sq) else 7 - Sq.file(sq) to Sq.rank(sq)

