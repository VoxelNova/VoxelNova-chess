package com.voxelnova.chess.ui

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.voxelnova.chess.core.Move
import com.voxelnova.chess.core.Piece
import com.voxelnova.chess.core.Sq
import com.voxelnova.chess.data.AppSettings
import com.voxelnova.chess.ui.theme.palette
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun ChessBoard(
    state: UiState,
    settings: AppSettings,
    onTap: (Int) -> Unit,
    onDragStart: (Int) -> Unit,
    onDrop: (from: Int, to: Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val pal = settings.boardTheme.palette()
    val bitmaps = rememberPieceBitmaps()
    val coordPaint = remember { Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = Typeface.DEFAULT_BOLD } }

    val flipped = state.flipped
    val currentState by rememberUpdatedState(state)
    val tap by rememberUpdatedState(onTap)
    val dragStart by rememberUpdatedState(onDragStart)
    val drop by rememberUpdatedState(onDrop)

    // Drag state
    var dragFrom by remember { mutableIntStateOf(-1) }
    var dragPos by remember { mutableStateOf(Offset.Zero) }
    var droppedTo by remember { mutableIntStateOf(-1) }

    // Move animation
    val moveCount = state.sanMoves.size
    val anim = remember { Animatable(1f) }
    var animMove by remember { mutableStateOf<Move?>(null) }
    var prevCount by remember { mutableIntStateOf(moveCount) }
    LaunchedEffect(moveCount) {
        val lm = currentState.lastMove
        val forward = moveCount == prevCount + 1
        prevCount = moveCount
        if (forward && lm != null && settings.animations && lm.to != droppedTo) {
            animMove = lm
            anim.snapTo(0f)
            anim.animateTo(1f, tween(durationMillis = 200, easing = FastOutSlowInEasing))
        } else {
            anim.snapTo(1f)
        }
        animMove = null
        droppedTo = -1
    }

    Canvas(
        modifier = modifier
            .aspectRatio(1f)
            .shadow(8.dp, RoundedCornerShape(6.dp))
            .clip(RoundedCornerShape(6.dp))
            .pointerInput(flipped) {
                awaitEachGesture {
                    val down = awaitFirstDown()
                    val cell = size.width / 8f
                    if (cell <= 0f) return@awaitEachGesture
                    fun sqAt(o: Offset): Int {
                        val col = (o.x / cell).toInt().coerceIn(0, 7)
                        val row = (o.y / cell).toInt().coerceIn(0, 7)
                        return squareAt(col, row, flipped)
                    }
                    val from = sqAt(down.position)
                    val s = currentState
                    val p = s.position[from]
                    val canDrag = s.interactive && p != 0 && Piece.color(p) == s.position.sideToMove
                    var dragging = false
                    try {
                        while (true) {
                            val ev = awaitPointerEvent()
                            val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                            if (!ch.pressed) {
                                if (dragging) {
                                    val inside = ch.position.x in 0f..size.width.toFloat() &&
                                        ch.position.y in 0f..size.height.toFloat()
                                    val to = sqAt(ch.position)
                                    if (inside && to != from) {
                                        droppedTo = to
                                        drop(from, to)
                                    }
                                } else {
                                    tap(from)
                                }
                                ch.consume()
                                break
                            }
                            if (!dragging && canDrag &&
                                (ch.position - down.position).getDistance() > viewConfiguration.touchSlop
                            ) {
                                dragging = true
                                dragStart(from)
                                dragFrom = from
                            }
                            if (dragging) {
                                dragPos = ch.position
                                ch.consume()
                            }
                        }
                    } finally {
                        dragFrom = -1
                    }
                }
            }
    ) {
        val cell = size.width / 8f
        val pos = state.position
        val checkSq = if (pos.inCheck()) pos.kingSquare(pos.sideToMove) else -1
        fun topLeft(sq: Int): Offset { val (c, r) = cellOf(sq, flipped); return Offset(c * cell, r * cell) }
        val cellSize = Size(cell, cell)

        // Squares and highlights
        for (sq in 0 until 64) {
            val tl = topLeft(sq)
            val isLight = (Sq.file(sq) + Sq.rank(sq)) % 2 == 1
            drawRect(if (isLight) pal.light else pal.dark, tl, cellSize)
            val lm = state.lastMove
            if (lm != null && (sq == lm.from || sq == lm.to)) drawRect(pal.lastMove, tl, cellSize)
            if (sq == state.selected || sq == dragFrom) drawRect(pal.selected, tl, cellSize)
            if (sq == checkSq) {
                val c = tl + Offset(cell / 2, cell / 2)
                drawCircle(
                    Brush.radialGradient(
                        listOf(Color(0xFFFF2D20), Color(0xCCE53935), Color(0x00E53935)),
                        center = c, radius = cell * 0.62f,
                    ),
                    radius = cell * 0.62f, center = c,
                )
            }
        }

        // Coordinates
        if (settings.showCoordinates) drawIntoCanvas { canvas ->
            val nc = canvas.nativeCanvas
            coordPaint.textSize = cell * 0.19f
            for (i in 0..7) {
                val fileSq = squareAt(i, 7, flipped)
                coordPaint.color = (if ((Sq.file(fileSq) + Sq.rank(fileSq)) % 2 == 1) pal.dark else pal.light).toArgb()
                nc.drawText(('a' + Sq.file(fileSq)).toString(), i * cell + cell * 0.80f, 8 * cell - cell * 0.07f, coordPaint)
                val rankSq = squareAt(0, i, flipped)
                coordPaint.color = (if ((Sq.file(rankSq) + Sq.rank(rankSq)) % 2 == 1) pal.dark else pal.light).toArgb()
                nc.drawText(('1' + Sq.rank(rankSq)).toString(), cell * 0.06f, i * cell + cell * 0.22f, coordPaint)
            }
        }

        // Hover square while dragging
        if (dragFrom >= 0) {
            val col = (dragPos.x / cell).toInt().coerceIn(0, 7)
            val row = (dragPos.y / cell).toInt().coerceIn(0, 7)
            drawRect(Color(0x66FFFFFF), Offset(col * cell, row * cell), cellSize, style = Stroke(cell * 0.07f))
        }

        // Pieces
        val am = animMove
        val t = anim.value
        val rookAnim: Pair<Int, Int>? = am?.let {
            if (Piece.type(pos[it.to]) == Piece.KING && kotlin.math.abs(it.to - it.from) == 2) {
                if (it.to > it.from) (it.from + 3) to (it.from + 1) else (it.from - 4) to (it.from - 1)
            } else null
        }
        for (sq in 0 until 64) {
            val p = pos[sq]
            if (p == 0 || sq == dragFrom) continue
            var o = topLeft(sq)
            if (am != null && t < 1f) {
                if (sq == am.to) o = lerp(topLeft(am.from), o, t)
                if (rookAnim != null && sq == rookAnim.second) o = lerp(topLeft(rookAnim.first), o, t)
            }
            drawPiece(bitmaps[p + 6], o, cell)
        }

        // Legal move markers
        if (settings.showLegalMoves) for (target in state.targets) {
            val c = topLeft(target) + Offset(cell / 2, cell / 2)
            if (pos[target] != 0) drawCircle(pal.marker, radius = cell * 0.46f, center = c, style = Stroke(cell * 0.085f))
            else drawCircle(pal.marker, radius = cell * 0.15f, center = c)
        }

        // Hint arrow
        state.hint?.let { h ->
            drawArrow(topLeft(h.from) + Offset(cell / 2, cell / 2), topLeft(h.to) + Offset(cell / 2, cell / 2), cell, Color(0xCC2F80ED))
        }

        // Dragged piece follows the finger, slightly enlarged and lifted
        if (dragFrom >= 0) {
            val p = pos[dragFrom]
            if (p != 0) {
                val big = cell * 1.35f
                drawPiece(bitmaps[p + 6], Offset(dragPos.x - big / 2, dragPos.y - big * 0.75f), big)
            }
        }
    }
}

private fun DrawScope.drawPiece(img: ImageBitmap?, topLeft: Offset, cell: Float) {
    if (img == null) return
    val pad = cell * 0.04f
    drawImage(
        image = img,
        srcOffset = IntOffset.Zero,
        srcSize = IntSize(img.width, img.height),
        dstOffset = IntOffset((topLeft.x + pad).toInt(), (topLeft.y + pad).toInt()),
        dstSize = IntSize((cell - 2 * pad).toInt(), (cell - 2 * pad).toInt()),
        filterQuality = FilterQuality.High,
    )
}

private fun DrawScope.drawArrow(from: Offset, to: Offset, cell: Float, color: Color) {
    val angle = atan2(to.y - from.y, to.x - from.x)
    val head = cell * 0.42f
    val end = Offset(to.x - cos(angle) * head * 0.8f, to.y - sin(angle) * head * 0.8f)
    drawLine(color, from, end, strokeWidth = cell * 0.17f, cap = StrokeCap.Round)
    val path = Path().apply {
        moveTo(to.x, to.y)
        lineTo(to.x - cos(angle - 0.5f) * head, to.y - sin(angle - 0.5f) * head)
        lineTo(to.x - cos(angle + 0.5f) * head, to.y - sin(angle + 0.5f) * head)
        close()
    }
    drawPath(path, color)
}

private fun squareAt(col: Int, row: Int, flipped: Boolean): Int =
    if (!flipped) Sq.of(col, 7 - row) else Sq.of(7 - col, row)

private fun cellOf(sq: Int, flipped: Boolean): Pair<Int, Int> =
    if (!flipped) Sq.file(sq) to 7 - Sq.rank(sq) else 7 - Sq.file(sq) to Sq.rank(sq)
