package com.charlietaff.mytalkingtaff.chess

/**
 * Complete chess rules: legal move generation, castling, en passant, promotion,
 * check / checkmate / stalemate, threefold repetition, fifty-move rule and
 * insufficient material. Squares are 0..63, index = rank * 8 + file, rank 0 = White's back rank.
 */

enum class Side {
    WHITE, BLACK;

    val opponent: Side get() = if (this == WHITE) BLACK else WHITE
}

enum class PieceType(val value: Int, val letter: Char) {
    PAWN(100, 'P'), KNIGHT(320, 'N'), BISHOP(330, 'B'), ROOK(500, 'R'), QUEEN(900, 'Q'), KING(20000, 'K')
}

data class Piece(val type: PieceType, val side: Side) {
    val symbol: Char get() = if (side == Side.WHITE) type.letter else type.letter.lowercaseChar()

    /** Unicode glyph; the solid set is used for both sides and tinted in the UI. */
    val glyph: String
        get() = when (type) {
            PieceType.KING -> "♚"
            PieceType.QUEEN -> "♛"
            PieceType.ROOK -> "♜"
            PieceType.BISHOP -> "♝"
            PieceType.KNIGHT -> "♞"
            PieceType.PAWN -> "♟"
        }

    companion object {
        // Built once up front, so it is safe to read from the AI's background thread.
        private val all: Array<Piece> = Array(12) { Piece(PieceType.entries[it / 2], Side.entries[it % 2]) }
        fun of(type: PieceType, side: Side): Piece = all[type.ordinal * 2 + side.ordinal]
    }
}

data class Move(
    val from: Int,
    val to: Int,
    val piece: Piece,
    val captured: Piece? = null,
    val promotion: PieceType? = null,
    val isEnPassant: Boolean = false,
    val isCastle: Boolean = false,
    val isDoublePush: Boolean = false,
) {
    val isCapture: Boolean get() = captured != null
    val uci: String get() = squareName(from) + squareName(to) + (promotion?.letter?.lowercaseChar()?.toString() ?: "")
}

fun fileOf(sq: Int) = sq and 7
fun rankOf(sq: Int) = sq shr 3
fun square(file: Int, rank: Int) = rank * 8 + file
fun squareName(sq: Int) = "${'a' + fileOf(sq)}${rankOf(sq) + 1}"
fun parseSquare(name: String): Int = square(name[0] - 'a', name[1] - '1')

object Castling {
    const val WK = 1
    const val WQ = 2
    const val BK = 4
    const val BQ = 8
}

class Position(
    val board: Array<Piece?>,
    val sideToMove: Side,
    val castling: Int,
    val epSquare: Int,
    val halfmoveClock: Int,
    val fullmoveNumber: Int,
) {
    operator fun get(sq: Int): Piece? = board[sq]

    fun kingSquare(side: Side): Int {
        for (i in 0 until 64) {
            val p = board[i]
            if (p != null && p.type == PieceType.KING && p.side == side) return i
        }
        return -1
    }

    fun inCheck(side: Side = sideToMove): Boolean {
        val k = kingSquare(side)
        return k >= 0 && isAttacked(k, side.opponent)
    }

    /** Is [sq] attacked by any piece of [by]? */
    fun isAttacked(sq: Int, by: Side): Boolean {
        val f = fileOf(sq)
        val r = rankOf(sq)
        // Pawns
        val pawnRank = if (by == Side.WHITE) r - 1 else r + 1
        if (pawnRank in 0..7) {
            for (df in intArrayOf(-1, 1)) {
                val pf = f + df
                if (pf in 0..7) {
                    val p = board[square(pf, pawnRank)]
                    if (p != null && p.side == by && p.type == PieceType.PAWN) return true
                }
            }
        }
        // Knights
        for ((df, dr) in KNIGHT_DELTAS) {
            val nf = f + df
            val nr = r + dr
            if (nf in 0..7 && nr in 0..7) {
                val p = board[square(nf, nr)]
                if (p != null && p.side == by && p.type == PieceType.KNIGHT) return true
            }
        }
        // King
        for ((df, dr) in KING_DELTAS) {
            val nf = f + df
            val nr = r + dr
            if (nf in 0..7 && nr in 0..7) {
                val p = board[square(nf, nr)]
                if (p != null && p.side == by && p.type == PieceType.KING) return true
            }
        }
        // Sliders
        for ((df, dr) in ROOK_DIRS) {
            var nf = f + df
            var nr = r + dr
            while (nf in 0..7 && nr in 0..7) {
                val p = board[square(nf, nr)]
                if (p != null) {
                    if (p.side == by && (p.type == PieceType.ROOK || p.type == PieceType.QUEEN)) return true
                    break
                }
                nf += df; nr += dr
            }
        }
        for ((df, dr) in BISHOP_DIRS) {
            var nf = f + df
            var nr = r + dr
            while (nf in 0..7 && nr in 0..7) {
                val p = board[square(nf, nr)]
                if (p != null) {
                    if (p.side == by && (p.type == PieceType.BISHOP || p.type == PieceType.QUEEN)) return true
                    break
                }
                nf += df; nr += dr
            }
        }
        return false
    }

    /** Moves that obey piece movement but may leave the own king in check. */
    fun pseudoLegalMoves(capturesOnly: Boolean = false): MutableList<Move> {
        val moves = ArrayList<Move>(48)
        val us = sideToMove
        for (from in 0 until 64) {
            val p = board[from] ?: continue
            if (p.side != us) continue
            val f = fileOf(from)
            val r = rankOf(from)
            when (p.type) {
                PieceType.PAWN -> genPawn(from, f, r, p, moves, capturesOnly)
                PieceType.KNIGHT -> genSteps(from, f, r, p, KNIGHT_DELTAS, moves, capturesOnly)
                PieceType.KING -> {
                    genSteps(from, f, r, p, KING_DELTAS, moves, capturesOnly)
                    if (!capturesOnly) genCastles(from, p, moves)
                }
                PieceType.BISHOP -> genSlides(from, f, r, p, BISHOP_DIRS, moves, capturesOnly)
                PieceType.ROOK -> genSlides(from, f, r, p, ROOK_DIRS, moves, capturesOnly)
                PieceType.QUEEN -> {
                    genSlides(from, f, r, p, BISHOP_DIRS, moves, capturesOnly)
                    genSlides(from, f, r, p, ROOK_DIRS, moves, capturesOnly)
                }
            }
        }
        return moves
    }

    private fun genPawn(from: Int, f: Int, r: Int, p: Piece, out: MutableList<Move>, capturesOnly: Boolean) {
        val dir = if (p.side == Side.WHITE) 1 else -1
        val startRank = if (p.side == Side.WHITE) 1 else 6
        val promoRank = if (p.side == Side.WHITE) 7 else 0
        val r1 = r + dir
        if (r1 !in 0..7) return
        val one = square(f, r1)
        if (board[one] == null) {
            if (r1 == promoRank) {
                for (t in PROMOTIONS) out.add(Move(from, one, p, promotion = t))
            } else if (!capturesOnly) {
                out.add(Move(from, one, p))
                if (r == startRank) {
                    val two = square(f, r + 2 * dir)
                    if (board[two] == null) out.add(Move(from, two, p, isDoublePush = true))
                }
            }
        }
        for (df in intArrayOf(-1, 1)) {
            val nf = f + df
            if (nf !in 0..7) continue
            val to = square(nf, r1)
            val target = board[to]
            if (target != null && target.side != p.side) {
                if (r1 == promoRank) {
                    for (t in PROMOTIONS) out.add(Move(from, to, p, captured = target, promotion = t))
                } else {
                    out.add(Move(from, to, p, captured = target))
                }
            } else if (to == epSquare && target == null) {
                val capSq = square(nf, r)
                val victim = board[capSq]
                if (victim != null && victim.type == PieceType.PAWN && victim.side != p.side) {
                    out.add(Move(from, to, p, captured = victim, isEnPassant = true))
                }
            }
        }
    }

    private fun genSteps(
        from: Int, f: Int, r: Int, p: Piece, deltas: Array<IntArray>, out: MutableList<Move>, capturesOnly: Boolean,
    ) {
        for (d in deltas) {
            val nf = f + d[0]
            val nr = r + d[1]
            if (nf !in 0..7 || nr !in 0..7) continue
            val to = square(nf, nr)
            val target = board[to]
            if (target == null) {
                if (!capturesOnly) out.add(Move(from, to, p))
            } else if (target.side != p.side) {
                out.add(Move(from, to, p, captured = target))
            }
        }
    }

    private fun genSlides(
        from: Int, f: Int, r: Int, p: Piece, dirs: Array<IntArray>, out: MutableList<Move>, capturesOnly: Boolean,
    ) {
        for (d in dirs) {
            var nf = f + d[0]
            var nr = r + d[1]
            while (nf in 0..7 && nr in 0..7) {
                val to = square(nf, nr)
                val target = board[to]
                if (target == null) {
                    if (!capturesOnly) out.add(Move(from, to, p))
                } else {
                    if (target.side != p.side) out.add(Move(from, to, p, captured = target))
                    break
                }
                nf += d[0]; nr += d[1]
            }
        }
    }

    private fun genCastles(from: Int, king: Piece, out: MutableList<Move>) {
        val side = king.side
        val home = if (side == Side.WHITE) 4 else 60
        if (from != home) return
        val enemy = side.opponent
        val kRight = if (side == Side.WHITE) Castling.WK else Castling.BK
        val qRight = if (side == Side.WHITE) Castling.WQ else Castling.BQ
        if (castling and (kRight or qRight) == 0) return
        if (isAttacked(home, enemy)) return
        val rookType = Piece.of(PieceType.ROOK, side)
        if (castling and kRight != 0 &&
            board[home + 1] == null && board[home + 2] == null && board[home + 3] == rookType &&
            !isAttacked(home + 1, enemy) && !isAttacked(home + 2, enemy)
        ) {
            out.add(Move(home, home + 2, king, isCastle = true))
        }
        if (castling and qRight != 0 &&
            board[home - 1] == null && board[home - 2] == null && board[home - 3] == null && board[home - 4] == rookType &&
            !isAttacked(home - 1, enemy) && !isAttacked(home - 2, enemy)
        ) {
            out.add(Move(home, home - 2, king, isCastle = true))
        }
    }

    fun makeMove(m: Move): Position {
        val b = board.copyOf()
        val us = sideToMove
        b[m.from] = null
        if (m.isEnPassant) {
            b[square(fileOf(m.to), rankOf(m.from))] = null
        }
        b[m.to] = if (m.promotion != null) Piece.of(m.promotion, us) else m.piece
        if (m.isCastle) {
            if (m.to > m.from) { // king side
                b[m.from + 3] = null
                b[m.from + 1] = Piece.of(PieceType.ROOK, us)
            } else {
                b[m.from - 4] = null
                b[m.from - 1] = Piece.of(PieceType.ROOK, us)
            }
        }
        var c = castling
        if (m.piece.type == PieceType.KING) {
            c = c and if (us == Side.WHITE) (Castling.WK or Castling.WQ).inv() else (Castling.BK or Castling.BQ).inv()
        }
        c = c and CASTLE_MASK[m.from] and CASTLE_MASK[m.to]
        val ep = if (m.isDoublePush) (m.from + m.to) / 2 else -1
        val half = if (m.piece.type == PieceType.PAWN || m.isCapture) 0 else halfmoveClock + 1
        val full = if (us == Side.BLACK) fullmoveNumber + 1 else fullmoveNumber
        return Position(b, us.opponent, c, ep, half, full)
    }

    fun legalMoves(): List<Move> {
        val us = sideToMove
        return pseudoLegalMoves().filter { !makeMove(it).inCheck(us) }
    }

    /** Key used for repetition detection (placement, side, castling rights, en passant). */
    fun repetitionKey(): String {
        val sb = StringBuilder(80)
        for (i in 0 until 64) sb.append(board[i]?.symbol ?: '.')
        sb.append(if (sideToMove == Side.WHITE) 'w' else 'b').append(castling)
        // Only count the ep square if a capture is actually possible (FIDE rule).
        val epUsable = epSquare >= 0 && pseudoLegalMoves(capturesOnly = true).any { it.isEnPassant }
        sb.append(if (epUsable) epSquare else -1)
        return sb.toString()
    }

    fun hasInsufficientMaterial(): Boolean {
        val minors = ArrayList<Pair<PieceType, Int>>()
        for (i in 0 until 64) {
            val p = board[i] ?: continue
            when (p.type) {
                PieceType.KING -> {}
                PieceType.BISHOP, PieceType.KNIGHT -> minors.add(p.type to i)
                else -> return false
            }
        }
        if (minors.size <= 1) return true
        // Only bishops, all on the same colour squares.
        if (minors.all { it.first == PieceType.BISHOP }) {
            val colour = (fileOf(minors[0].second) + rankOf(minors[0].second)) % 2
            return minors.all { (fileOf(it.second) + rankOf(it.second)) % 2 == colour }
        }
        return false
    }

    fun toFen(): String {
        val sb = StringBuilder()
        for (r in 7 downTo 0) {
            var empty = 0
            for (f in 0..7) {
                val p = board[square(f, r)]
                if (p == null) empty++ else {
                    if (empty > 0) { sb.append(empty); empty = 0 }
                    sb.append(p.symbol)
                }
            }
            if (empty > 0) sb.append(empty)
            if (r > 0) sb.append('/')
        }
        sb.append(if (sideToMove == Side.WHITE) " w " else " b ")
        var cs = ""
        if (castling and Castling.WK != 0) cs += "K"
        if (castling and Castling.WQ != 0) cs += "Q"
        if (castling and Castling.BK != 0) cs += "k"
        if (castling and Castling.BQ != 0) cs += "q"
        sb.append(cs.ifEmpty { "-" })
        sb.append(' ').append(if (epSquare >= 0) squareName(epSquare) else "-")
        sb.append(' ').append(halfmoveClock).append(' ').append(fullmoveNumber)
        return sb.toString()
    }

    companion object {
        val KNIGHT_DELTAS = arrayOf(
            intArrayOf(1, 2), intArrayOf(2, 1), intArrayOf(2, -1), intArrayOf(1, -2),
            intArrayOf(-1, -2), intArrayOf(-2, -1), intArrayOf(-2, 1), intArrayOf(-1, 2),
        )
        val KING_DELTAS = arrayOf(
            intArrayOf(1, 0), intArrayOf(1, 1), intArrayOf(0, 1), intArrayOf(-1, 1),
            intArrayOf(-1, 0), intArrayOf(-1, -1), intArrayOf(0, -1), intArrayOf(1, -1),
        )
        val ROOK_DIRS = arrayOf(intArrayOf(1, 0), intArrayOf(-1, 0), intArrayOf(0, 1), intArrayOf(0, -1))
        val BISHOP_DIRS = arrayOf(intArrayOf(1, 1), intArrayOf(1, -1), intArrayOf(-1, 1), intArrayOf(-1, -1))
        val PROMOTIONS = arrayOf(PieceType.QUEEN, PieceType.ROOK, PieceType.BISHOP, PieceType.KNIGHT)

        /** AND-mask applied to castling rights when a move touches a square (rook/king homes). */
        private val CASTLE_MASK = IntArray(64) { 15 }.also {
            it[0] = 15 and Castling.WQ.inv()
            it[7] = 15 and Castling.WK.inv()
            it[56] = 15 and Castling.BQ.inv()
            it[63] = 15 and Castling.BK.inv()
        }

        const val START_FEN = "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1"

        fun fromFen(fen: String): Position {
            val parts = fen.trim().split(Regex("\\s+"))
            val b = arrayOfNulls<Piece>(64)
            var r = 7
            var f = 0
            for (ch in parts[0]) {
                when {
                    ch == '/' -> { r--; f = 0 }
                    ch.isDigit() -> f += ch - '0'
                    else -> {
                        val side = if (ch.isUpperCase()) Side.WHITE else Side.BLACK
                        val type = PieceType.entries.first { it.letter == ch.uppercaseChar() }
                        b[square(f, r)] = Piece.of(type, side)
                        f++
                    }
                }
            }
            val side = if (parts.getOrNull(1) == "b") Side.BLACK else Side.WHITE
            var c = 0
            parts.getOrNull(2)?.forEach {
                when (it) {
                    'K' -> c = c or Castling.WK
                    'Q' -> c = c or Castling.WQ
                    'k' -> c = c or Castling.BK
                    'q' -> c = c or Castling.BQ
                }
            }
            val ep = parts.getOrNull(3)?.let { if (it == "-") -1 else parseSquare(it) } ?: -1
            val half = parts.getOrNull(4)?.toIntOrNull() ?: 0
            val full = parts.getOrNull(5)?.toIntOrNull() ?: 1
            return Position(b, side, c, ep, half, full)
        }

        fun start(): Position = fromFen(START_FEN)
    }
}

enum class GameStatus(val isOver: Boolean) {
    ONGOING(false), CHECKMATE(true), STALEMATE(true), THREEFOLD(true), FIFTY_MOVE(true), INSUFFICIENT(true)
}

data class PlayedMove(val move: Move, val san: String, val positionAfter: Position)

/** A game with history: undo, SAN log, captured pieces and draw detection. */
class ChessGame(startFen: String = Position.START_FEN) {
    private val positions = ArrayList<Position>().apply { add(Position.fromFen(startFen)) }
    private val played = ArrayList<PlayedMove>()

    val position: Position get() = positions.last()
    val history: List<PlayedMove> get() = played
    val lastMove: Move? get() = played.lastOrNull()?.move
    val plyCount: Int get() = played.size

    fun legalMoves(): List<Move> = position.legalMoves()

    fun legalMovesFrom(sq: Int): List<Move> = legalMoves().filter { it.from == sq }

    fun play(move: Move): PlayedMove {
        val before = position
        val san = toSan(before, move)
        val after = before.makeMove(move)
        val suffix = when {
            after.inCheck() && after.legalMoves().isEmpty() -> "#"
            after.inCheck() -> "+"
            else -> ""
        }
        val pm = PlayedMove(move, san + suffix, after)
        positions.add(after)
        played.add(pm)
        return pm
    }

    /** Play a move given as UCI text (e.g. "e2e4", "e7e8q"). Returns null if it is not legal. */
    fun playUci(uci: String): PlayedMove? {
        val m = legalMoves().firstOrNull { it.uci == uci } ?: return null
        return play(m)
    }

    fun undo(): Boolean {
        if (played.isEmpty()) return false
        played.removeAt(played.lastIndex)
        positions.removeAt(positions.lastIndex)
        return true
    }

    fun repetitionCount(): Int {
        val key = position.repetitionKey()
        return positions.count { it.repetitionKey() == key }
    }

    fun status(): GameStatus {
        val pos = position
        if (pos.legalMoves().isEmpty()) {
            return if (pos.inCheck()) GameStatus.CHECKMATE else GameStatus.STALEMATE
        }
        if (pos.hasInsufficientMaterial()) return GameStatus.INSUFFICIENT
        if (pos.halfmoveClock >= 100) return GameStatus.FIFTY_MOVE
        if (repetitionCount() >= 3) return GameStatus.THREEFOLD
        return GameStatus.ONGOING
    }

    /** Pieces captured from [victimSide], in capture order. */
    fun capturedPieces(victimSide: Side): List<Piece> =
        played.mapNotNull { it.move.captured }.filter { it.side == victimSide }

    /** Copy of the position stack so the AI can search for repetitions without touching the game. */
    fun repetitionKeys(): List<String> = positions.map { it.repetitionKey() }

    companion object {
        fun toSan(pos: Position, m: Move): String {
            if (m.isCastle) return if (m.to > m.from) "O-O" else "O-O-O"
            val sb = StringBuilder()
            if (m.piece.type == PieceType.PAWN) {
                if (m.isCapture) sb.append('a' + fileOf(m.from)).append('x')
                sb.append(squareName(m.to))
                if (m.promotion != null) sb.append('=').append(m.promotion.letter)
                return sb.toString()
            }
            sb.append(m.piece.type.letter)
            val rivals = pos.legalMoves().filter {
                it.piece == m.piece && it.to == m.to && it.from != m.from
            }
            if (rivals.isNotEmpty()) {
                val sameFile = rivals.any { fileOf(it.from) == fileOf(m.from) }
                val sameRank = rivals.any { rankOf(it.from) == rankOf(m.from) }
                when {
                    !sameFile -> sb.append('a' + fileOf(m.from))
                    !sameRank -> sb.append('1' + rankOf(m.from))
                    else -> sb.append(squareName(m.from))
                }
            }
            if (m.isCapture) sb.append('x')
            sb.append(squareName(m.to))
            return sb.toString()
        }
    }
}
