package com.voxelnova.chess.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RulesTest {

    private fun perft(p: Position, depth: Int): Long {
        if (depth == 0) return 1
        val moves = p.legalMoves()
        if (depth == 1) return moves.size.toLong()
        var n = 0L
        for (m in moves) n += perft(p.play(m), depth - 1)
        return n
    }

    @Test fun perftStart() {
        val p = Position.start()
        assertEquals(20L, perft(p, 1))
        assertEquals(400L, perft(p, 2))
        assertEquals(8902L, perft(p, 3))
        assertEquals(197281L, perft(p, 4))
    }

    // "Kiwipete" — castling, en passant, promotions, pins
    @Test fun perftKiwipete() {
        val p = Position.fromFen("r3k2r/p1ppqpb1/bn2pnp1/3PN3/1p2P3/2N2Q1p/PPPBBPPP/R3K2R w KQkq - 0 1")
        assertEquals(48L, perft(p, 1))
        assertEquals(2039L, perft(p, 2))
        assertEquals(97862L, perft(p, 3))
    }

    @Test fun perftPosition3() {
        val p = Position.fromFen("8/2p5/3p4/KP5r/1R3p1k/8/4P1P1/8 w - - 0 1")
        assertEquals(14L, perft(p, 1))
        assertEquals(191L, perft(p, 2))
        assertEquals(2812L, perft(p, 3))
        assertEquals(43238L, perft(p, 4))
    }

    @Test fun perftPosition4() {
        val p = Position.fromFen("r3k2r/Pppp1ppp/1b3nbN/nP6/BBP1P3/q4N2/Pp1P2PP/R2Q1RK1 w kq - 0 1")
        assertEquals(6L, perft(p, 1))
        assertEquals(264L, perft(p, 2))
        assertEquals(9467L, perft(p, 3))
    }

    @Test fun perftPosition5() {
        val p = Position.fromFen("rnbq1k1r/pp1Pbppp/2p5/8/2B5/8/PPP1NnPP/RNBQK2R w KQ - 1 8")
        assertEquals(44L, perft(p, 1))
        assertEquals(1486L, perft(p, 2))
        assertEquals(62379L, perft(p, 3))
    }

    @Test fun fenRoundTrip() {
        val fen = "r3k2r/p1ppqpb1/bn2pnp1/3PN3/1p2P3/2N2Q1p/PPPBBPPP/R3K2R w KQkq - 0 1"
        assertEquals(fen, Position.fromFen(fen).fen())
    }

    @Test fun foolsMate() {
        val g = Game()
        for (m in listOf("f2f3", "e7e5", "g2g4", "d8h4")) assertTrue(g.playUci(m))
        assertEquals(EndReason.CHECKMATE, g.endReason)
        assertEquals(GameResult.BLACK_WINS, g.result)
        assertEquals(listOf("f3", "e5", "g4", "Qh4#"), g.sanMoves)
    }

    @Test fun stalemate() {
        val g = Game("7k/5Q2/6K1/8/8/8/8/8 b - - 0 1")
        assertEquals(EndReason.STALEMATE, g.endReason)
    }

    @Test fun threefoldRepetition() {
        val g = Game()
        repeat(2) { for (m in listOf("g1f3", "g8f6", "f3g1", "f6g8")) assertTrue(g.playUci(m)) }
        assertEquals(EndReason.REPETITION, g.endReason)
    }

    @Test fun insufficientMaterial() {
        assertTrue(Position.fromFen("8/8/4k3/8/8/2KB4/8/8 w - - 0 1").insufficientMaterial())
        assertFalse(Position.fromFen("8/8/4k3/8/8/2KR4/8/8 w - - 0 1").insufficientMaterial())
    }

    @Test fun sanDisambiguationAndCastling() {
        val g = Game("r3k2r/8/8/8/8/8/8/R3K2R w KQkq - 0 1")
        assertTrue(g.playUci("e1g1"))
        assertEquals("O-O", g.sanMoves.last())
        val g2 = Game("4k3/8/8/8/8/8/4K3/R6R w - - 0 1")
        assertTrue(g2.playUci("a1d1"))
        assertEquals("Rad1", g2.sanMoves.last())
    }

    @Test fun illegalMoveRejected() {
        val g = Game()
        assertFalse(g.playUci("e2e5"))
        assertFalse(g.playUci("e1e2"))
    }

    @Test fun promotionSan() {
        val g = Game("8/P7/8/8/8/8/8/k6K w - - 0 1")
        assertTrue(g.playUci("a7a8q"))
        assertEquals("a8=Q+", g.sanMoves.last())
    }
}
