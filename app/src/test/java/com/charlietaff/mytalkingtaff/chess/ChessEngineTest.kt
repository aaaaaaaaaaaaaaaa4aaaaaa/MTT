package com.charlietaff.mytalkingtaff.chess

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ChessEngineTest {

    private fun perft(pos: Position, depth: Int): Long {
        if (depth == 0) return 1
        var n = 0L
        for (m in pos.legalMoves()) n += perft(pos.makeMove(m), depth - 1)
        return n
    }

    @Test fun perftStartPosition() {
        val p = Position.start()
        assertEquals(20L, perft(p, 1))
        assertEquals(400L, perft(p, 2))
        assertEquals(8902L, perft(p, 3))
        assertEquals(197281L, perft(p, 4))
    }

    @Test fun perftKiwipete() {
        // Castling, en passant, promotions and pins all at once.
        val p = Position.fromFen("r3k2r/p1ppqpb1/bn2pnp1/3PN3/1p2P3/2N2Q1p/PPPBBPPP/R3K2R w KQkq - 0 1")
        assertEquals(48L, perft(p, 1))
        assertEquals(2039L, perft(p, 2))
        assertEquals(97862L, perft(p, 3))
    }

    @Test fun perftEndgameEnPassantPins() {
        val p = Position.fromFen("8/2p5/3p4/KP5r/1R3p1k/8/4P1P1/8 w - - 0 1")
        assertEquals(14L, perft(p, 1))
        assertEquals(191L, perft(p, 2))
        assertEquals(2812L, perft(p, 3))
        assertEquals(43238L, perft(p, 4))
    }

    @Test fun perftPromotionMess() {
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

    @Test fun foolsMateIsCheckmate() {
        val g = ChessGame()
        listOf("f2f3", "e7e5", "g2g4", "d8h4").forEach { assertNotNull(g.playUci(it)) }
        assertEquals(GameStatus.CHECKMATE, g.status())
        assertEquals("Qh4#", g.history.last().san)
    }

    @Test fun stalemateDetected() {
        val g = ChessGame("7k/5Q2/6K1/8/8/8/8/8 b - - 0 1")
        assertEquals(GameStatus.STALEMATE, g.status())
    }

    @Test fun threefoldRepetition() {
        val g = ChessGame()
        repeat(2) { listOf("g1f3", "g8f6", "f3g1", "f6g8").forEach { assertNotNull(g.playUci(it)) } }
        assertEquals(GameStatus.THREEFOLD, g.status())
    }

    @Test fun insufficientMaterial() {
        assertEquals(GameStatus.INSUFFICIENT, ChessGame("8/8/4k3/8/8/2KB4/8/8 w - - 0 1").status())
        assertEquals(GameStatus.ONGOING, ChessGame("8/8/4k3/8/8/2KR4/8/8 w - - 0 1").status())
    }

    @Test fun castlingAndEnPassantSan() {
        val g = ChessGame()
        listOf("e2e4", "a7a6", "e4e5", "d7d5").forEach { assertNotNull(g.playUci(it)) }
        val ep = g.playUci("e5d6")
        assertNotNull(ep)
        assertTrue(ep!!.move.isEnPassant)
        assertEquals("exd6", ep.san)
        val g2 = ChessGame("r3k2r/8/8/8/8/8/8/R3K2R w KQkq - 0 1")
        assertEquals("O-O", g2.playUci("e1g1")!!.san)
        assertEquals("O-O-O", g2.playUci("e8c8")!!.san)
    }

    @Test fun promotionAndUndo() {
        val g = ChessGame("8/P6k/8/8/8/8/8/K7 w - - 0 1")
        val pm = g.playUci("a7a8q")
        assertEquals("a8=Q", pm!!.san)
        assertEquals(PieceType.QUEEN, g.position[parseSquare("a8")]!!.type)
        assertTrue(g.undo())
        assertEquals(PieceType.PAWN, g.position[parseSquare("a7")]!!.type)
        assertFalse(g.undo())
    }

    @Test fun rootAccessFindsMateInOne() {
        val g = ChessGame("6k1/5ppp/8/8/8/8/5PPP/3R2K1 w - - 0 1")
        val r = ChessAI(AiTier.ROOT).chooseMove(g)
        assertEquals("d1d8", r!!.move.uci)
    }

    @Test fun academyTakesFreeQueen() {
        val g = ChessGame("4k3/8/8/3q4/8/8/3R4/4K3 w - - 0 1")
        // Seeds vary the noise; depth 0 means the deliberate blunder roll fired, which is allowed.
        repeat(20) { seed ->
            val r = ChessAI(AiTier.ACADEMY, kotlin.random.Random(seed + 1000)).chooseMove(g)
            if (r!!.depth > 0) assertEquals("d2d5", r.move.uci)
        }
    }

    @Test fun everyTierReturnsLegalMove() {
        for (tier in AiTier.entries) {
            val g = ChessGame()
            repeat(6) {
                val r = ChessAI(tier).chooseMove(g)
                assertNotNull(r)
                assertTrue(g.legalMoves().contains(r!!.move))
                g.play(r.move)
            }
        }
    }
}
