package com.charlietaff.mytalkingtaff.chess

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

enum class AiTier(
    val label: String,
    val tagline: String,
    val maxDepth: Int,
    val timeBudgetMs: Long,
    val blunderChance: Double,
    val noise: Int,
    val aggression: Int,
    val quiescence: Boolean,
    val coinReward: Int,
) {
    SUNDAY_LEAGUE("Sunday League", "Hungover, wrong boots, still turned up", 1, 400, 0.35, 120, 0, false, 15),
    ACADEMY("LCFC Academy", "Solid fundamentals, does his homework", 2, 900, 0.04, 25, 0, true, 30),
    VARDY("Vardy Counter-Attack", "Sacrifices pawns, runs in behind", 3, 1500, 0.0, 12, 1, true, 60),
    ROOT("Root Access (sudo chess)", "Minimax + alpha-beta. No mercy.", 6, 3500, 0.0, 0, 0, true, 150),
}

data class AiResult(val move: Move, val score: Int, val depth: Int, val nodes: Long)

/** Static evaluation. Scores are from White's point of view in centipawns. */
object Evaluator {
    // Piece-square tables written from White's view with a8 first (row 0 = rank 8).
    private val PAWN = intArrayOf(
        0, 0, 0, 0, 0, 0, 0, 0,
        50, 50, 50, 50, 50, 50, 50, 50,
        10, 10, 20, 30, 30, 20, 10, 10,
        5, 5, 10, 25, 25, 10, 5, 5,
        0, 0, 0, 20, 20, 0, 0, 0,
        5, -5, -10, 0, 0, -10, -5, 5,
        5, 10, 10, -20, -20, 10, 10, 5,
        0, 0, 0, 0, 0, 0, 0, 0,
    )
    private val KNIGHT = intArrayOf(
        -50, -40, -30, -30, -30, -30, -40, -50,
        -40, -20, 0, 0, 0, 0, -20, -40,
        -30, 0, 10, 15, 15, 10, 0, -30,
        -30, 5, 15, 20, 20, 15, 5, -30,
        -30, 0, 15, 20, 20, 15, 0, -30,
        -30, 5, 10, 15, 15, 10, 5, -30,
        -40, -20, 0, 5, 5, 0, -20, -40,
        -50, -40, -30, -30, -30, -30, -40, -50,
    )
    private val BISHOP = intArrayOf(
        -20, -10, -10, -10, -10, -10, -10, -20,
        -10, 0, 0, 0, 0, 0, 0, -10,
        -10, 0, 5, 10, 10, 5, 0, -10,
        -10, 5, 5, 10, 10, 5, 5, -10,
        -10, 0, 10, 10, 10, 10, 0, -10,
        -10, 10, 10, 10, 10, 10, 10, -10,
        -10, 5, 0, 0, 0, 0, 5, -10,
        -20, -10, -10, -10, -10, -10, -10, -20,
    )
    private val ROOK = intArrayOf(
        0, 0, 0, 0, 0, 0, 0, 0,
        5, 10, 10, 10, 10, 10, 10, 5,
        -5, 0, 0, 0, 0, 0, 0, -5,
        -5, 0, 0, 0, 0, 0, 0, -5,
        -5, 0, 0, 0, 0, 0, 0, -5,
        -5, 0, 0, 0, 0, 0, 0, -5,
        -5, 0, 0, 0, 0, 0, 0, -5,
        0, 0, 0, 5, 5, 0, 0, 0,
    )
    private val QUEEN = intArrayOf(
        -20, -10, -10, -5, -5, -10, -10, -20,
        -10, 0, 0, 0, 0, 0, 0, -10,
        -10, 0, 5, 5, 5, 5, 0, -10,
        -5, 0, 5, 5, 5, 5, 0, -5,
        0, 0, 5, 5, 5, 5, 0, -5,
        -10, 5, 5, 5, 5, 5, 0, -10,
        -10, 0, 5, 0, 0, 0, 0, -10,
        -20, -10, -10, -5, -5, -10, -10, -20,
    )
    private val KING_MID = intArrayOf(
        -30, -40, -40, -50, -50, -40, -40, -30,
        -30, -40, -40, -50, -50, -40, -40, -30,
        -30, -40, -40, -50, -50, -40, -40, -30,
        -30, -40, -40, -50, -50, -40, -40, -30,
        -20, -30, -30, -40, -40, -30, -30, -20,
        -10, -20, -20, -20, -20, -20, -20, -10,
        20, 20, 0, 0, 0, 0, 20, 20,
        20, 30, 10, 0, 0, 10, 30, 20,
    )
    private val KING_END = intArrayOf(
        -50, -40, -30, -20, -20, -30, -40, -50,
        -30, -20, -10, 0, 0, -10, -20, -30,
        -30, -10, 20, 30, 30, 20, -10, -30,
        -30, -10, 30, 40, 40, 30, -10, -30,
        -30, -10, 30, 40, 40, 30, -10, -30,
        -30, -10, 20, 30, 30, 20, -10, -30,
        -30, -30, 0, 0, 0, 0, -30, -30,
        -50, -30, -30, -30, -30, -30, -30, -50,
    )

    private fun pstIndex(sq: Int, side: Side): Int {
        val f = fileOf(sq)
        val r = rankOf(sq)
        return if (side == Side.WHITE) (7 - r) * 8 + f else r * 8 + f
    }

    fun material(pos: Position, side: Side): Int {
        var total = 0
        for (i in 0 until 64) {
            val p = pos[i] ?: continue
            if (p.side == side && p.type != PieceType.KING) total += p.type.value
        }
        return total
    }

    /**
     * @param aggressionFor if non-null, that side gets bonuses for pieces near the enemy king
     * and values its own pawns a bit less (it is happy to sacrifice them).
     */
    fun evaluate(pos: Position, aggressionFor: Side? = null): Int {
        var nonPawnMaterial = 0
        for (i in 0 until 64) {
            val p = pos[i] ?: continue
            if (p.type != PieceType.PAWN && p.type != PieceType.KING) nonPawnMaterial += p.type.value
        }
        val endgame = nonPawnMaterial <= 2600
        var score = 0
        val wKing = pos.kingSquare(Side.WHITE)
        val bKing = pos.kingSquare(Side.BLACK)
        var whiteBishops = 0
        var blackBishops = 0
        for (i in 0 until 64) {
            val p = pos[i] ?: continue
            val idx = pstIndex(i, p.side)
            var v = when (p.type) {
                PieceType.PAWN -> PAWN[idx]
                PieceType.KNIGHT -> KNIGHT[idx]
                PieceType.BISHOP -> BISHOP[idx]
                PieceType.ROOK -> ROOK[idx]
                PieceType.QUEEN -> QUEEN[idx]
                PieceType.KING -> if (endgame) KING_END[idx] else KING_MID[idx]
            }
            if (p.type != PieceType.KING) {
                v += if (p.type == PieceType.PAWN && aggressionFor == p.side) 80 else p.type.value
            }
            if (p.type == PieceType.BISHOP) {
                if (p.side == Side.WHITE) whiteBishops++ else blackBishops++
            }
            if (aggressionFor == p.side && p.type != PieceType.KING && p.type != PieceType.PAWN) {
                val enemyKing = if (p.side == Side.WHITE) bKing else wKing
                if (enemyKing >= 0) {
                    val dist = max(abs(fileOf(i) - fileOf(enemyKing)), abs(rankOf(i) - rankOf(enemyKing)))
                    v += (7 - dist) * if (p.type == PieceType.QUEEN) 6 else 4
                }
            }
            score += if (p.side == Side.WHITE) v else -v
        }
        if (whiteBishops >= 2) score += 30
        if (blackBishops >= 2) score -= 30
        // Endgame: push the losing king to the edge so mates actually happen.
        if (endgame && wKing >= 0 && bKing >= 0 && abs(score) > 300) {
            val loserKing = if (score > 0) bKing else wKing
            val centreDist = max(abs(fileOf(loserKing) * 2 - 7), abs(rankOf(loserKing) * 2 - 7))
            val kingsDist = max(abs(fileOf(wKing) - fileOf(bKing)), abs(rankOf(wKing) - rankOf(bKing)))
            val bonus = centreDist * 10 + (14 - kingsDist) * 4
            score += if (score > 0) bonus else -bonus
        }
        return score
    }
}

class ChessAI(private val tier: AiTier, private val random: Random = Random.Default) {
    private var nodes = 0L
    private var deadline = 0L
    private var aborted = false
    private var aggressionSide: Side? = null
    private val killers = Array(64) { arrayOfNulls<Move>(2) }

    /**
     * Pick a move for the side to move in [game]. [shouldStop] lets a coroutine cancel the search.
     */
    fun chooseMove(game: ChessGame, shouldStop: () -> Boolean = { false }): AiResult? =
        chooseMove(game.position, game.repetitionKeys(), shouldStop)

    /**
     * Thread-safe variant: [root] is immutable and [history] is a snapshot of the game's
     * repetition keys, so the caller may keep mutating its ChessGame meanwhile.
     */
    fun chooseMove(root: Position, history: List<String>, shouldStop: () -> Boolean = { false }): AiResult? {
        val legal = root.legalMoves()
        if (legal.isEmpty()) return null
        nodes = 0
        aborted = false
        for (k in killers) { k[0] = null; k[1] = null }
        aggressionSide = if (tier.aggression > 0) root.sideToMove else null
        deadline = System.currentTimeMillis() + tier.timeBudgetMs

        if (legal.size == 1) return AiResult(legal[0], 0, 0, 0)
        if (random.nextDouble() < tier.blunderChance) {
            // Sunday League special: grab whatever looks shiny.
            val shiny = legal.filter { it.isCapture }
            val pick = if (shiny.isNotEmpty() && random.nextBoolean()) shiny.random(random) else legal.random(random)
            return AiResult(pick, 0, 0, 0)
        }

        // Root moves that walk into a repeated position (see [history]) are scored as a draw.

        var bestMove = legal[0]
        var bestScore = -INF
        var completedDepth = 0
        var ordered = orderMoves(legal, null, 0)
        val exactRoot = tier.noise > 0 || tier.aggression > 0
        for (depth in 1..tier.maxDepth) {
            var alpha = -INF
            val beta = INF
            var iterBest: Move? = null
            var iterBestScore = -INF
            val scored = ArrayList<Pair<Move, Int>>(ordered.size)
            for (m in ordered) {
                val child = root.makeMove(m)
                var score = if (history.count { it == child.repetitionKey() } >= 2) {
                    0
                } else {
                    -negamax(child, depth - 1, -beta, -alpha, 1, shouldStop)
                }
                if (aborted) break
                if (tier.noise > 0) score += random.nextInt(-tier.noise, tier.noise + 1)
                if (tier.aggression > 0) {
                    if (m.isCapture) score += 10
                    if (child.inCheck()) score += 25
                }
                scored.add(m to score)
                if (score > iterBestScore) {
                    iterBestScore = score
                    iterBest = m
                }
                // Tiers that add noise or style bonuses need exact root scores, so they keep a full
                // window; otherwise a fail-low bound plus noise can outrank the real best move.
                if (!exactRoot) alpha = max(alpha, score)
            }
            if (aborted || iterBest == null) break
            bestMove = iterBest
            bestScore = iterBestScore
            completedDepth = depth
            ordered = scored.sortedByDescending { it.second }.map { it.first }
            if (abs(bestScore) > MATE - 100) break
            if (System.currentTimeMillis() > deadline - tier.timeBudgetMs / 3) break
        }
        return AiResult(bestMove, bestScore, completedDepth, nodes)
    }

    private fun negamax(pos: Position, depth: Int, alphaIn: Int, beta: Int, ply: Int, shouldStop: () -> Boolean): Int {
        nodes++
        if ((nodes and 1023L) == 0L && (System.currentTimeMillis() > deadline || shouldStop())) aborted = true
        if (aborted) return 0
        if (pos.halfmoveClock >= 100) return 0

        if (depth <= 0) {
            return if (tier.quiescence) quiesce(pos, alphaIn, beta, 0) else sideScore(pos)
        }
        var alpha = alphaIn
        val us = pos.sideToMove
        val inCheck = pos.inCheck(us)
        val moves = orderMoves(pos.pseudoLegalMoves(), null, ply)
        var legalCount = 0
        var best = -INF
        // Check extension keeps the engine from walking into mating nets.
        val nextDepth = if (inCheck) depth else depth - 1
        for (m in moves) {
            val child = pos.makeMove(m)
            if (child.inCheck(us)) continue
            legalCount++
            val score = -negamax(child, nextDepth, -beta, -alpha, ply + 1, shouldStop)
            if (aborted) return 0
            if (score > best) best = score
            if (score > alpha) alpha = score
            if (alpha >= beta) {
                if (!m.isCapture && ply < killers.size) {
                    killers[ply][1] = killers[ply][0]
                    killers[ply][0] = m
                }
                break
            }
        }
        if (legalCount == 0) return if (inCheck) -MATE + ply else 0
        return best
    }

    private fun quiesce(pos: Position, alphaIn: Int, beta: Int, qply: Int): Int {
        nodes++
        val standPat = sideScore(pos)
        if (standPat >= beta) return standPat
        var alpha = max(alphaIn, standPat)
        if (qply > 6) return standPat
        val us = pos.sideToMove
        val captures = pos.pseudoLegalMoves(capturesOnly = true)
            .sortedByDescending { mvvLva(it) }
        for (m in captures) {
            // Delta pruning: skip captures that cannot possibly raise alpha.
            val gain = (m.captured?.type?.value ?: 0) + if (m.promotion != null) 800 else 0
            if (standPat + gain + 200 < alpha) continue
            val child = pos.makeMove(m)
            if (child.inCheck(us)) continue
            val score = -quiesce(child, -beta, -alpha, qply + 1)
            if (score >= beta) return score
            if (score > alpha) alpha = score
        }
        return alpha
    }

    private fun sideScore(pos: Position): Int {
        val e = Evaluator.evaluate(pos, aggressionSide)
        return if (pos.sideToMove == Side.WHITE) e else -e
    }

    private fun mvvLva(m: Move): Int {
        val victim = m.captured?.type?.value ?: 0
        val attacker = if (m.piece.type == PieceType.KING) 1000 else m.piece.type.value
        return victim * 10 - attacker / 10 + if (m.promotion == PieceType.QUEEN) 8000 else 0
    }

    private fun orderMoves(moves: List<Move>, pv: Move?, ply: Int): List<Move> {
        val k0 = if (ply < killers.size) killers[ply][0] else null
        val k1 = if (ply < killers.size) killers[ply][1] else null
        return moves.sortedByDescending { m ->
            when {
                pv != null && m == pv -> 1_000_000
                m.isCapture || m.promotion != null -> 100_000 + mvvLva(m)
                m == k0 -> 90_000
                m == k1 -> 80_000
                m.isCastle -> 500
                else -> 0
            }
        }
    }

    companion object {
        const val INF = 1_000_000
        const val MATE = 100_000

        /** Quick tactical assessment (White's view) used for live commentary. */
        fun assess(pos: Position): Int {
            val ai = ChessAI(AiTier.ACADEMY)
            ai.deadline = Long.MAX_VALUE
            val legal = pos.legalMoves()
            if (legal.isEmpty()) {
                return if (pos.inCheck()) {
                    if (pos.sideToMove == Side.WHITE) -MATE else MATE
                } else 0
            }
            val s = ai.quiesce(pos, -INF, INF, 0)
            return if (pos.sideToMove == Side.WHITE) s else -s
        }

        fun clampEval(score: Int): Int = min(2000, max(-2000, score))
    }
}
