package com.voxelnova.chess.core

/**
 * Chess position. Squares are 0..63, a1 = 0, h1 = 7, a8 = 56.
 * Pieces: 0 empty, white P=1 N=2 B=3 R=4 Q=5 K=6, black is the negative value.
 */
object Piece {
    const val EMPTY = 0
    const val PAWN = 1
    const val KNIGHT = 2
    const val BISHOP = 3
    const val ROOK = 4
    const val QUEEN = 5
    const val KING = 6

    fun type(p: Int) = if (p < 0) -p else p
    fun color(p: Int) = if (p > 0) WHITE else if (p < 0) BLACK else 0

    fun toChar(p: Int): Char {
        val c = when (type(p)) {
            PAWN -> 'p'; KNIGHT -> 'n'; BISHOP -> 'b'; ROOK -> 'r'; QUEEN -> 'q'; KING -> 'k'
            else -> '.'
        }
        return if (p > 0) c.uppercaseChar() else c
    }

    fun fromChar(c: Char): Int {
        val t = when (c.lowercaseChar()) {
            'p' -> PAWN; 'n' -> KNIGHT; 'b' -> BISHOP; 'r' -> ROOK; 'q' -> QUEEN; 'k' -> KING
            else -> throw IllegalArgumentException("Bad piece char: $c")
        }
        return if (c.isUpperCase()) t else -t
    }
}

const val WHITE = 1
const val BLACK = -1

object Sq {
    fun file(s: Int) = s and 7
    fun rank(s: Int) = s shr 3
    fun of(file: Int, rank: Int) = rank * 8 + file
    fun name(s: Int) = "${'a' + file(s)}${'1' + rank(s)}"
    fun parse(n: String): Int {
        require(n.length == 2) { "Bad square: $n" }
        val f = n[0] - 'a'
        val r = n[1] - '1'
        require(f in 0..7 && r in 0..7) { "Bad square: $n" }
        return of(f, r)
    }
}

/** promo holds the piece type (KNIGHT..QUEEN) or 0. */
data class Move(val from: Int, val to: Int, val promo: Int = 0) {
    fun uci(): String {
        val p = when (promo) {
            Piece.KNIGHT -> "n"; Piece.BISHOP -> "b"; Piece.ROOK -> "r"; Piece.QUEEN -> "q"
            else -> ""
        }
        return Sq.name(from) + Sq.name(to) + p
    }

    companion object {
        fun fromUci(s: String): Move? {
            if (s.length < 4) return null
            return try {
                val from = Sq.parse(s.substring(0, 2))
                val to = Sq.parse(s.substring(2, 4))
                val promo = if (s.length >= 5) when (s[4].lowercaseChar()) {
                    'n' -> Piece.KNIGHT; 'b' -> Piece.BISHOP; 'r' -> Piece.ROOK; 'q' -> Piece.QUEEN
                    else -> 0
                } else 0
                Move(from, to, promo)
            } catch (e: IllegalArgumentException) {
                null
            }
        }
    }
}

class Position private constructor(
    private val board: IntArray,
    val sideToMove: Int,
    /** bit 1 = white O-O, 2 = white O-O-O, 4 = black O-O, 8 = black O-O-O */
    val castling: Int,
    /** en passant target square or -1 */
    val epSquare: Int,
    val halfmoveClock: Int,
    val fullmoveNumber: Int,
) {
    operator fun get(sq: Int): Int = board[sq]

    fun kingSquare(color: Int): Int {
        val k = Piece.KING * color
        for (i in 0 until 64) if (board[i] == k) return i
        return -1
    }

    fun inCheck(color: Int = sideToMove): Boolean {
        val k = kingSquare(color)
        return k >= 0 && isAttacked(k, -color)
    }

    /** Is [sq] attacked by pieces of [by] color. */
    fun isAttacked(sq: Int, by: Int): Boolean {
        val f = Sq.file(sq)
        val r = Sq.rank(sq)
        // Pawns
        val pr = r - by // pawn of color `by` sits one rank "behind" from its perspective
        if (pr in 0..7) {
            if (f > 0 && board[Sq.of(f - 1, pr)] == Piece.PAWN * by) return true
            if (f < 7 && board[Sq.of(f + 1, pr)] == Piece.PAWN * by) return true
        }
        // Knights
        for ((df, dr) in KNIGHT_DELTAS) {
            val nf = f + df; val nr = r + dr
            if (nf in 0..7 && nr in 0..7 && board[Sq.of(nf, nr)] == Piece.KNIGHT * by) return true
        }
        // King
        for ((df, dr) in KING_DELTAS) {
            val nf = f + df; val nr = r + dr
            if (nf in 0..7 && nr in 0..7 && board[Sq.of(nf, nr)] == Piece.KING * by) return true
        }
        // Sliders
        for ((df, dr) in ROOK_DIRS) {
            var nf = f + df; var nr = r + dr
            while (nf in 0..7 && nr in 0..7) {
                val p = board[Sq.of(nf, nr)]
                if (p != 0) {
                    if (p == Piece.ROOK * by || p == Piece.QUEEN * by) return true
                    break
                }
                nf += df; nr += dr
            }
        }
        for ((df, dr) in BISHOP_DIRS) {
            var nf = f + df; var nr = r + dr
            while (nf in 0..7 && nr in 0..7) {
                val p = board[Sq.of(nf, nr)]
                if (p != 0) {
                    if (p == Piece.BISHOP * by || p == Piece.QUEEN * by) return true
                    break
                }
                nf += df; nr += dr
            }
        }
        return false
    }

    private fun pseudoLegalMoves(): List<Move> {
        val us = sideToMove
        val moves = ArrayList<Move>(48)
        for (from in 0 until 64) {
            val p = board[from]
            if (Piece.color(p) != us) continue
            val f = Sq.file(from); val r = Sq.rank(from)
            when (Piece.type(p)) {
                Piece.PAWN -> {
                    val dir = us
                    val startRank = if (us == WHITE) 1 else 6
                    val lastRank = if (us == WHITE) 7 else 0
                    val r1 = r + dir
                    if (r1 in 0..7) {
                        val one = Sq.of(f, r1)
                        if (board[one] == 0) {
                            addPawnMove(moves, from, one, r1 == lastRank)
                            if (r == startRank) {
                                val two = Sq.of(f, r + 2 * dir)
                                if (board[two] == 0) moves.add(Move(from, two))
                            }
                        }
                        for (df in intArrayOf(-1, 1)) {
                            val nf = f + df
                            if (nf !in 0..7) continue
                            val to = Sq.of(nf, r1)
                            val t = board[to]
                            if (t != 0 && Piece.color(t) == -us) addPawnMove(moves, from, to, r1 == lastRank)
                            else if (to == epSquare) moves.add(Move(from, to))
                        }
                    }
                }
                Piece.KNIGHT -> stepMoves(moves, from, f, r, KNIGHT_DELTAS)
                Piece.KING -> {
                    stepMoves(moves, from, f, r, KING_DELTAS)
                    castleMoves(moves, from)
                }
                Piece.BISHOP -> slideMoves(moves, from, f, r, BISHOP_DIRS)
                Piece.ROOK -> slideMoves(moves, from, f, r, ROOK_DIRS)
                Piece.QUEEN -> {
                    slideMoves(moves, from, f, r, BISHOP_DIRS)
                    slideMoves(moves, from, f, r, ROOK_DIRS)
                }
            }
        }
        return moves
    }

    private fun addPawnMove(moves: MutableList<Move>, from: Int, to: Int, promotes: Boolean) {
        if (promotes) {
            moves.add(Move(from, to, Piece.QUEEN))
            moves.add(Move(from, to, Piece.ROOK))
            moves.add(Move(from, to, Piece.BISHOP))
            moves.add(Move(from, to, Piece.KNIGHT))
        } else moves.add(Move(from, to))
    }

    private fun stepMoves(moves: MutableList<Move>, from: Int, f: Int, r: Int, deltas: Array<Pair<Int, Int>>) {
        for ((df, dr) in deltas) {
            val nf = f + df; val nr = r + dr
            if (nf !in 0..7 || nr !in 0..7) continue
            val to = Sq.of(nf, nr)
            if (Piece.color(board[to]) != sideToMove) moves.add(Move(from, to))
        }
    }

    private fun slideMoves(moves: MutableList<Move>, from: Int, f: Int, r: Int, dirs: Array<Pair<Int, Int>>) {
        for ((df, dr) in dirs) {
            var nf = f + df; var nr = r + dr
            while (nf in 0..7 && nr in 0..7) {
                val to = Sq.of(nf, nr)
                val t = board[to]
                if (t == 0) moves.add(Move(from, to))
                else {
                    if (Piece.color(t) != sideToMove) moves.add(Move(from, to))
                    break
                }
                nf += df; nr += dr
            }
        }
    }

    private fun castleMoves(moves: MutableList<Move>, from: Int) {
        val us = sideToMove
        val home = if (us == WHITE) 4 else 60
        if (from != home || isAttacked(home, -us)) return
        val kBit = if (us == WHITE) 1 else 4
        val qBit = if (us == WHITE) 2 else 8
        if (castling and kBit != 0 && board[home + 1] == 0 && board[home + 2] == 0 &&
            board[home + 3] == Piece.ROOK * us &&
            !isAttacked(home + 1, -us) && !isAttacked(home + 2, -us)
        ) moves.add(Move(home, home + 2))
        if (castling and qBit != 0 && board[home - 1] == 0 && board[home - 2] == 0 && board[home - 3] == 0 &&
            board[home - 4] == Piece.ROOK * us &&
            !isAttacked(home - 1, -us) && !isAttacked(home - 2, -us)
        ) moves.add(Move(home, home - 2))
    }

    private var legalCache: List<Move>? = null

    fun legalMoves(): List<Move> {
        legalCache?.let { return it }
        val us = sideToMove
        val res = pseudoLegalMoves().filter { !play(it).inCheck(us) }
        legalCache = res
        return res
    }

    fun isLegal(m: Move): Boolean = legalMoves().contains(m)

    /** Applies a move without legality checks. */
    fun play(m: Move): Position {
        val b = board.copyOf()
        val us = sideToMove
        val p = b[m.from]
        val captured = b[m.to]
        var ep = -1
        var half = halfmoveClock + 1
        var cr = castling

        b[m.from] = 0
        b[m.to] = if (m.promo != 0) m.promo * us else p

        when (Piece.type(p)) {
            Piece.PAWN -> {
                half = 0
                if (m.to == epSquare && captured == 0 && Sq.file(m.from) != Sq.file(m.to)) {
                    b[m.to - 8 * us] = 0
                }
                if (kotlin.math.abs(m.to - m.from) == 16) ep = (m.from + m.to) / 2
            }
            Piece.KING -> {
                if (m.to - m.from == 2) { b[m.from + 1] = b[m.from + 3]; b[m.from + 3] = 0 }
                if (m.from - m.to == 2) { b[m.from - 1] = b[m.from - 4]; b[m.from - 4] = 0 }
                cr = cr and if (us == WHITE) 0b1100 else 0b0011
            }
        }
        if (captured != 0) half = 0
        cr = cr and CASTLE_MASK[m.from] and CASTLE_MASK[m.to]

        return Position(
            b, -us, cr, ep, half,
            if (us == BLACK) fullmoveNumber + 1 else fullmoveNumber,
        )
    }

    fun isCapture(m: Move): Boolean =
        board[m.to] != 0 || (Piece.type(board[m.from]) == Piece.PAWN && m.to == epSquare && Sq.file(m.from) != Sq.file(m.to))

    /** Key used for repetition detection. EP square counts only if an en passant capture is legal. */
    fun repetitionKey(): String {
        val epReal = if (epSquare >= 0 && legalMoves().any {
                it.to == epSquare && Piece.type(board[it.from]) == Piece.PAWN
            }) epSquare else -1
        return fen().substringBeforeLast(' ').substringBeforeLast(' ')
            .let { it.substringBeforeLast(' ') + " " + (if (epReal >= 0) Sq.name(epReal) else "-") }
    }

    fun insufficientMaterial(): Boolean {
        val minors = ArrayList<Pair<Int, Int>>() // type, square color
        for (i in 0 until 64) {
            val t = Piece.type(board[i])
            when (t) {
                0, Piece.KING -> {}
                Piece.KNIGHT, Piece.BISHOP -> minors.add(t to ((Sq.file(i) + Sq.rank(i)) and 1))
                else -> return false
            }
        }
        if (minors.size <= 1) return true
        // Only bishops, all on the same square color
        return minors.all { it.first == Piece.BISHOP } && minors.map { it.second }.distinct().size == 1
    }

    fun fen(): String {
        val sb = StringBuilder()
        for (r in 7 downTo 0) {
            var empty = 0
            for (f in 0..7) {
                val p = board[Sq.of(f, r)]
                if (p == 0) empty++
                else {
                    if (empty > 0) { sb.append(empty); empty = 0 }
                    sb.append(Piece.toChar(p))
                }
            }
            if (empty > 0) sb.append(empty)
            if (r > 0) sb.append('/')
        }
        sb.append(if (sideToMove == WHITE) " w " else " b ")
        var c = ""
        if (castling and 1 != 0) c += "K"
        if (castling and 2 != 0) c += "Q"
        if (castling and 4 != 0) c += "k"
        if (castling and 8 != 0) c += "q"
        sb.append(c.ifEmpty { "-" })
        sb.append(' ').append(if (epSquare >= 0) Sq.name(epSquare) else "-")
        sb.append(' ').append(halfmoveClock).append(' ').append(fullmoveNumber)
        return sb.toString()
    }

    companion object {
        const val START_FEN = "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1"

        private val KNIGHT_DELTAS = arrayOf(1 to 2, 2 to 1, 2 to -1, 1 to -2, -1 to -2, -2 to -1, -2 to 1, -1 to 2)
        private val KING_DELTAS = arrayOf(1 to 0, 1 to 1, 0 to 1, -1 to 1, -1 to 0, -1 to -1, 0 to -1, 1 to -1)
        private val ROOK_DIRS = arrayOf(1 to 0, -1 to 0, 0 to 1, 0 to -1)
        private val BISHOP_DIRS = arrayOf(1 to 1, 1 to -1, -1 to 1, -1 to -1)

        private val CASTLE_MASK = IntArray(64) { 0b1111 }.also {
            it[0] = 0b1101   // a1 rook: lose white O-O-O
            it[7] = 0b1110   // h1 rook: lose white O-O
            it[4] = 0b1100   // e1 king
            it[56] = 0b0111  // a8
            it[63] = 0b1011  // h8
            it[60] = 0b0011  // e8
        }

        fun start() = fromFen(START_FEN)

        fun fromFen(fen: String): Position {
            val parts = fen.trim().split(Regex("\\s+"))
            require(parts.size >= 4) { "Bad FEN: $fen" }
            val b = IntArray(64)
            val rows = parts[0].split('/')
            require(rows.size == 8) { "Bad FEN board: $fen" }
            for ((i, row) in rows.withIndex()) {
                val r = 7 - i
                var f = 0
                for (c in row) {
                    if (c.isDigit()) f += c - '0'
                    else { require(f < 8) { "Bad FEN row: $row" }; b[Sq.of(f, r)] = Piece.fromChar(c); f++ }
                }
                require(f == 8) { "Bad FEN row: $row" }
            }
            val side = if (parts[1] == "b") BLACK else WHITE
            var cr = 0
            if ('K' in parts[2]) cr = cr or 1
            if ('Q' in parts[2]) cr = cr or 2
            if ('k' in parts[2]) cr = cr or 4
            if ('q' in parts[2]) cr = cr or 8
            val ep = if (parts[3] == "-") -1 else Sq.parse(parts[3])
            val half = parts.getOrNull(4)?.toIntOrNull() ?: 0
            val full = parts.getOrNull(5)?.toIntOrNull() ?: 1
            return Position(b, side, cr, ep, half, full)
        }
    }
}
