package com.voxelnova.chess.core

enum class GameResult { ONGOING, WHITE_WINS, BLACK_WINS, DRAW }

enum class EndReason { NONE, CHECKMATE, STALEMATE, REPETITION, FIFTY_MOVES, INSUFFICIENT_MATERIAL, RESIGNATION }

/** A game: start position plus the list of moves played. */
class Game(val startFen: String = Position.START_FEN) {
    private val positions = mutableListOf(Position.fromFen(startFen))
    private val _moves = mutableListOf<Move>()
    private val _sans = mutableListOf<String>()
    private var resignedBy = 0

    val moves: List<Move> get() = _moves
    val sanMoves: List<String> get() = _sans
    val position: Position get() = positions.last()
    val lastMove: Move? get() = _moves.lastOrNull()

    /** Plays a move if it is legal. Returns false otherwise. */
    fun play(m: Move): Boolean {
        if (isOver) return false
        val pos = position
        if (!pos.isLegal(m)) return false
        val san = San.of(pos, m)
        positions.add(pos.play(m))
        _moves.add(m)
        _sans.add(san)
        return true
    }

    fun playUci(uci: String): Boolean = Move.fromUci(uci)?.let { play(it) } ?: false

    fun undo(): Boolean {
        if (_moves.isEmpty()) return false
        resignedBy = 0
        positions.removeAt(positions.lastIndex)
        _moves.removeAt(_moves.lastIndex)
        _sans.removeAt(_sans.lastIndex)
        return true
    }

    fun resign(color: Int) { resignedBy = color }

    val endReason: EndReason
        get() {
            if (resignedBy != 0) return EndReason.RESIGNATION
            val pos = position
            if (pos.legalMoves().isEmpty()) return if (pos.inCheck()) EndReason.CHECKMATE else EndReason.STALEMATE
            if (pos.insufficientMaterial()) return EndReason.INSUFFICIENT_MATERIAL
            if (pos.halfmoveClock >= 100) return EndReason.FIFTY_MOVES
            val key = pos.repetitionKey()
            if (positions.count { it.repetitionKey() == key } >= 3) return EndReason.REPETITION
            return EndReason.NONE
        }

    val result: GameResult
        get() = when (endReason) {
            EndReason.NONE -> GameResult.ONGOING
            EndReason.CHECKMATE -> if (position.sideToMove == WHITE) GameResult.BLACK_WINS else GameResult.WHITE_WINS
            EndReason.RESIGNATION -> if (resignedBy == WHITE) GameResult.BLACK_WINS else GameResult.WHITE_WINS
            else -> GameResult.DRAW
        }

    val isOver: Boolean get() = endReason != EndReason.NONE

    /** Moves in UCI notation for the engine "position ... moves" command. */
    fun uciMoves(): String = _moves.joinToString(" ") { it.uci() }

    /** Pieces captured so far: list of piece codes (signed) that left the board. */
    fun capturedPieces(): List<Int> {
        val start = IntArray(13)
        val now = IntArray(13)
        val first = positions.first()
        val cur = position
        for (i in 0 until 64) {
            start[first[i] + 6]++
            now[cur[i] + 6]++
        }
        val res = ArrayList<Int>()
        for (p in -6..6) {
            if (p == 0) continue
            // Promotions can make "now" exceed "start"; ignore negatives.
            repeat(maxOf(0, start[p + 6] - now[p + 6])) { res.add(p) }
        }
        return res
    }

    fun pgn(whiteName: String, blackName: String): String {
        val res = when (result) {
            GameResult.WHITE_WINS -> "1-0"; GameResult.BLACK_WINS -> "0-1"
            GameResult.DRAW -> "1/2-1/2"; GameResult.ONGOING -> "*"
        }
        val sb = StringBuilder()
        sb.append("[White \"$whiteName\"]\n[Black \"$blackName\"]\n[Result \"$res\"]\n")
        if (startFen != Position.START_FEN) sb.append("[SetUp \"1\"]\n[FEN \"$startFen\"]\n")
        sb.append('\n')
        val first = positions.first()
        var num = first.fullmoveNumber
        var white = first.sideToMove == WHITE
        _sans.forEachIndexed { i, s ->
            if (white) sb.append("$num. ") else if (i == 0) sb.append("$num... ")
            sb.append(s).append(' ')
            if (!white) num++
            white = !white
        }
        sb.append(res)
        return sb.toString()
    }
}

object San {
    fun of(pos: Position, m: Move): String {
        val p = pos[m.from]
        val type = Piece.type(p)
        val sb = StringBuilder()
        if (type == Piece.KING && kotlin.math.abs(m.to - m.from) == 2) {
            sb.append(if (m.to > m.from) "O-O" else "O-O-O")
        } else {
            val capture = pos.isCapture(m)
            if (type == Piece.PAWN) {
                if (capture) sb.append('a' + Sq.file(m.from)).append('x')
                sb.append(Sq.name(m.to))
                if (m.promo != 0) sb.append('=').append(Piece.toChar(m.promo))
            } else {
                sb.append(Piece.toChar(type))
                val others = pos.legalMoves().filter {
                    it.to == m.to && it.from != m.from && pos[it.from] == p
                }
                if (others.isNotEmpty()) {
                    val sameFile = others.any { Sq.file(it.from) == Sq.file(m.from) }
                    val sameRank = others.any { Sq.rank(it.from) == Sq.rank(m.from) }
                    when {
                        !sameFile -> sb.append('a' + Sq.file(m.from))
                        !sameRank -> sb.append('1' + Sq.rank(m.from))
                        else -> sb.append(Sq.name(m.from))
                    }
                }
                if (capture) sb.append('x')
                sb.append(Sq.name(m.to))
            }
        }
        val next = pos.play(m)
        if (next.inCheck()) sb.append(if (next.legalMoves().isEmpty()) '#' else '+')
        return sb.toString()
    }
}
