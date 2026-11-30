package com.voxelnova.chess.ui

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import com.voxelnova.chess.R
import com.voxelnova.chess.core.Piece

/** Drawable for a signed piece code (cburnett set). */
fun pieceRes(piece: Int): Int {
    val white = piece > 0
    return when (Piece.type(piece)) {
        Piece.KING -> if (white) R.drawable.piece_wk else R.drawable.piece_bk
        Piece.QUEEN -> if (white) R.drawable.piece_wq else R.drawable.piece_bq
        Piece.ROOK -> if (white) R.drawable.piece_wr else R.drawable.piece_br
        Piece.BISHOP -> if (white) R.drawable.piece_wb else R.drawable.piece_bb
        Piece.KNIGHT -> if (white) R.drawable.piece_wn else R.drawable.piece_bn
        else -> if (white) R.drawable.piece_wp else R.drawable.piece_bp
    }
}

/** All 12 piece bitmaps, indexed by piece code + 6. */
@Composable
fun rememberPieceBitmaps(): Array<ImageBitmap?> {
    val list = arrayOfNulls<ImageBitmap>(13)
    for (p in -6..6) {
        if (p == 0) continue
        list[p + 6] = ImageBitmap.imageResource(pieceRes(p))
    }
    return remember { list }
}

@Composable
fun PieceImage(piece: Int, size: Dp, modifier: Modifier = Modifier) {
    Image(painterResource(pieceRes(piece)), contentDescription = null, modifier = modifier.size(size))
}

fun pieceValue(type: Int) = when (type) {
    Piece.PAWN -> 1; Piece.KNIGHT, Piece.BISHOP -> 3; Piece.ROOK -> 5; Piece.QUEEN -> 9
    else -> 0
}

/** Short sound effects played with SoundPool. */
class Sounds(context: Context) {
    private val pool = SoundPool.Builder()
        .setMaxStreams(3)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
        ).build()
    private val move = pool.load(context, R.raw.move, 1)
    private val capture = pool.load(context, R.raw.capture, 1)
    private val check = pool.load(context, R.raw.check, 1)
    private val end = pool.load(context, R.raw.game_end, 1)

    fun playMove(san: String) {
        val id = when {
            san.contains('+') || san.contains('#') -> check
            san.contains('x') -> capture
            else -> move
        }
        pool.play(id, 1f, 1f, 1, 0, 1f)
    }

    fun playEnd() { pool.play(end, 0.9f, 0.9f, 1, 0, 1f) }

    fun release() = pool.release()
}
