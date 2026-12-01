package com.charlietaff.mytalkingtaff.game

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewModelScope
import com.charlietaff.mytalkingtaff.TaffViewModel
import com.charlietaff.mytalkingtaff.audio.Sfx
import com.charlietaff.mytalkingtaff.character.CharacterState
import com.charlietaff.mytalkingtaff.chess.AiTier
import com.charlietaff.mytalkingtaff.chess.ChessAI
import com.charlietaff.mytalkingtaff.chess.ChessGame
import com.charlietaff.mytalkingtaff.chess.GameStatus
import com.charlietaff.mytalkingtaff.chess.Move
import com.charlietaff.mytalkingtaff.chess.Piece
import com.charlietaff.mytalkingtaff.chess.PieceType
import com.charlietaff.mytalkingtaff.chess.PlayedMove
import com.charlietaff.mytalkingtaff.chess.Position
import com.charlietaff.mytalkingtaff.chess.Side
import com.charlietaff.mytalkingtaff.content.TaffLines
import com.charlietaff.mytalkingtaff.device.Buzz
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.random.Random

/**
 * "Foxes Gambit": the live chess match against Charlie. Lives in the ViewModel so a game
 * survives navigating away from the chess tab. All fields are Compose state.
 */
class ChessSession(private val vm: TaffViewModel) {
    var game by mutableStateOf(ChessGame())
        private set

    /** Bumped on every change so composables re-read the (mutable) game. */
    var version by mutableIntStateOf(0)
        private set
    var tier by mutableStateOf(AiTier.ACADEMY)
        private set
    var playerSide by mutableStateOf(Side.WHITE)
        private set
    var flipped by mutableStateOf(false)
    var selected by mutableStateOf<Int?>(null)
        private set
    var targets by mutableStateOf<List<Move>>(emptyList())
        private set
    var pendingPromotion by mutableStateOf<List<Move>?>(null)
        private set
    var thinking by mutableStateOf(false)
        private set
    var status by mutableStateOf(GameStatus.ONGOING)
        private set
    /** Evaluation from the player's point of view in centipawns (for the eval bar). */
    var evalForPlayer by mutableIntStateOf(0)
        private set
    var resultText by mutableStateOf<String?>(null)
        private set

    private var aiJob: Job? = null
    private var recorded = false
    private val charlieSide: Side get() = playerSide.opponent

    fun newGame(newTier: AiTier = tier, side: Side = playerSide) {
        cancel()
        tier = newTier
        playerSide = side
        flipped = side == Side.BLACK
        game = ChessGame()
        selected = null
        targets = emptyList()
        pendingPromotion = null
        status = GameStatus.ONGOING
        resultText = null
        evalForPlayer = 0
        recorded = false
        version++
        vm.perform(CharacterState.HACKER_SMUG, TaffLines.pick(TaffLines.chessStart), Sfx.CLACK, Buzz.TAP)
        if (game.position.sideToMove == charlieSide) charlieMove()
    }

    fun onSquareTap(sq: Int) {
        if (thinking || status.isOver || game.position.sideToMove != playerSide || pendingPromotion != null) return
        val piece = game.position[sq]
        val sel = selected
        if (sel != null) {
            val chosen = targets.filter { it.to == sq }
            if (chosen.isNotEmpty()) {
                if (chosen.size > 1) {
                    pendingPromotion = chosen // promotion: let the player pick the piece
                } else {
                    playerMove(chosen[0])
                }
                return
            }
        }
        if (piece != null && piece.side == playerSide) {
            selected = sq
            targets = game.legalMovesFrom(sq)
            vm.sfx.play(Sfx.CLACK, 0.5f)
        } else {
            selected = null
            targets = emptyList()
        }
    }

    fun promote(type: PieceType) {
        val options = pendingPromotion ?: return
        pendingPromotion = null
        options.firstOrNull { it.promotion == type }?.let { playerMove(it) }
    }

    fun cancelPromotion() {
        pendingPromotion = null
    }

    fun undo() {
        if (thinking) cancel()
        if (game.plyCount == 0) return
        // Take back Charlie's reply (if any) and the player's last move.
        game.undo()
        while (game.plyCount > 0 && game.position.sideToMove != playerSide) game.undo()
        selected = null
        targets = emptyList()
        status = game.status()
        resultText = null
        version++
        vm.perform(CharacterState.ANNOYED, "Undo? Fine. Cheat code accepted. I'm watching you.", Sfx.GLITCH, Buzz.TAP, 1800)
        if (game.position.sideToMove == charlieSide && !status.isOver) charlieMove()
    }

    fun flip() {
        flipped = !flipped
    }

    fun cancel() {
        aiJob?.cancel()
        aiJob = null
        thinking = false
    }

    private fun playerMove(m: Move) {
        val before = ChessAI.assess(game.position)
        val pm = game.play(m)
        selected = null
        targets = emptyList()
        version++
        vm.sfx.play(if (m.isCapture) Sfx.KICK else Sfx.CLACK)
        val after = ChessAI.assess(game.position)
        updateEval(after)
        reactToPlayerMove(pm, before, after)
        if (!checkGameOver()) charlieMove()
    }

    private fun charlieMove() {
        thinking = true
        val snapshot = game
        val rootPos = game.position
        val history = game.repetitionKeys()
        val plyAtStart = game.plyCount
        aiJob = vm.viewModelScope.launch {
            if (Random.nextFloat() < 0.35f) vm.perform(CharacterState.THINKING, TaffLines.pick(TaffLines.chessThinking), null, null, 2000)
            else vm.character.react(CharacterState.THINKING, null, 1500)
            val started = System.currentTimeMillis()
            val result = withContext(Dispatchers.Default) {
                val job = coroutineContext
                ChessAI(tier).chooseMove(rootPos, history) { !job.isActive }
            }
            // Never reply instantly; it feels like a bot. Vardy tier is quick on the break, though.
            val minThink = if (tier == AiTier.VARDY) 250L else 600L
            val elapsed = System.currentTimeMillis() - started
            if (elapsed < minThink) delay(minThink - elapsed)
            thinking = false
            if (result == null || snapshot !== game || game.plyCount != plyAtStart) return@launch
            val before = ChessAI.assess(game.position)
            val pm = game.play(result.move)
            version++
            vm.sfx.play(if (result.move.isCapture) Sfx.KICK else Sfx.CLACK)
            val after = ChessAI.assess(game.position)
            updateEval(after)
            reactToCharlieMove(pm, before, after)
            checkGameOver()
        }
    }

    private fun updateEval(whiteEval: Int) {
        evalForPlayer = ChessAI.clampEval(if (playerSide == Side.WHITE) whiteEval else -whiteEval)
    }

    /** Positive = good for Charlie. */
    private fun forCharlie(whiteEval: Int) = if (charlieSide == Side.WHITE) whiteEval else -whiteEval

    private fun reactToPlayerMove(pm: PlayedMove, beforeW: Int, afterW: Int) {
        val swing = forCharlie(afterW) - forCharlie(beforeW)
        val pos = game.position
        when {
            pos.inCheck(charlieSide) && !game.status().isOver ->
                vm.perform(CharacterState.ANNOYED, TaffLines.pick(TaffLines.chessCheckReceived), null, Buzz.THUD)
            queenThreatened(pos, charlieSide) ->
                vm.perform(CharacterState.ANNOYED, TaffLines.pick(TaffLines.chessQueenThreatened), Sfx.BUZZER, Buzz.RUMBLE)
            swing > 220 ->
                vm.perform(CharacterState.HACKER_SMUG, TaffLines.pick(TaffLines.chessPlayerBlunder), Sfx.GLITCH, Buzz.TAP)
            pm.move.promotion != null ->
                vm.perform(CharacterState.ANNOYED, TaffLines.pick(TaffLines.chessPromotion), null, Buzz.TAP)
            pm.move.isCastle && Random.nextBoolean() ->
                vm.perform(CharacterState.TALKING, TaffLines.pick(TaffLines.chessCastle))
        }
    }

    private fun reactToCharlieMove(pm: PlayedMove, beforeW: Int, afterW: Int) {
        val swing = forCharlie(afterW) - forCharlie(beforeW)
        val pos = game.position
        val vardy = tier == AiTier.VARDY
        when {
            game.status().isOver -> Unit // handled by checkGameOver
            pos.inCheck(playerSide) -> vm.perform(
                CharacterState.CELEBRATING,
                TaffLines.pick(if (vardy) TaffLines.chessCounterAttack else TaffLines.chessCheckGiven),
                Sfx.WHISTLE, Buzz.THUD,
            )
            swing < -220 ->
                vm.perform(CharacterState.ANNOYED, TaffLines.pick(TaffLines.chessCharlieBlunder), Sfx.BUZZER, Buzz.TAP)
            vardy && (pm.move.isCapture || pm.move.piece.type == PieceType.PAWN && pm.move.isDoublePush) && Random.nextFloat() < 0.4f ->
                vm.perform(CharacterState.HYPED, TaffLines.pick(TaffLines.chessCounterAttack), Sfx.CHEER, Buzz.TAP)
            pm.move.promotion != null ->
                vm.perform(CharacterState.CELEBRATING, TaffLines.pick(TaffLines.chessPromotion), Sfx.CHIME, Buzz.SUCCESS)
            pm.move.isCapture && Random.nextFloat() < 0.5f ->
                vm.perform(CharacterState.HACKER_SMUG, TaffLines.pick(TaffLines.chessCapture), null, Buzz.TAP)
        }
    }

    /** Is [side]'s queen hanging: attacked by something cheaper, or attacked and undefended? */
    private fun queenThreatened(pos: Position, side: Side): Boolean {
        val q = (0 until 64).firstOrNull { pos[it]?.let { p -> p.type == PieceType.QUEEN && p.side == side } == true } ?: return false
        val enemy = side.opponent
        if (!pos.isAttacked(q, enemy)) return false
        val asEnemy = Position(pos.board, enemy, pos.castling, -1, pos.halfmoveClock, pos.fullmoveNumber)
        val cheapAttacker = asEnemy.pseudoLegalMoves(capturesOnly = true).any { it.to == q && it.piece.type.value < PieceType.QUEEN.value }
        // isAttacked() never counts a piece defending its own square, so swap the queen's colour
        // for a moment and ask whether [side] attacks that square, i.e. defends the queen.
        val swapped = pos.board.copyOf()
        swapped[q] = Piece.of(PieceType.QUEEN, enemy)
        val defended = Position(swapped, side, 0, -1, 0, 1).isAttacked(q, side)
        return cheapAttacker || !defended
    }

    /** Returns true if the game ended (and records the result once). */
    private fun checkGameOver(): Boolean {
        val st = game.status()
        status = st
        if (!st.isOver) return false
        if (recorded) return true
        recorded = true
        when (st) {
            GameStatus.CHECKMATE -> {
                val loser = game.position.sideToMove
                if (loser == charlieSide) {
                    resultText = "You beat Charlie on ${tier.label}!"
                    vm.mutate { it.inc(Stat.chessWin(tier)) }
                    vm.addCoins(tier.coinReward, "Beat Charlie on ${tier.label}")
                    vm.celebrate()
                    vm.character.shake()
                    vm.perform(CharacterState.ANNOYED, TaffLines.pick(TaffLines.chessPlayerWins), Sfx.BUZZER, Buzz.ERROR, 4000)
                } else {
                    resultText = "Checkmate. Charlie wins."
                    vm.mutate { it.inc(Stat.CHESS_LOSS) }
                    vm.addCoins(2, "Consolation pint money")
                    vm.character.showProp(com.charlietaff.mytalkingtaff.character.Prop.FLARE, 4000)
                    vm.character.punchIn(1.3f, 1500)
                    vm.perform(CharacterState.CELEBRATING, TaffLines.pick(TaffLines.chessCharlieWins), Sfx.HORN, Buzz.GOAL, 4500)
                }
            }
            else -> {
                resultText = when (st) {
                    GameStatus.STALEMATE -> "Stalemate. Draw."
                    GameStatus.THREEFOLD -> "Threefold repetition. Draw."
                    GameStatus.FIFTY_MOVE -> "Fifty-move rule. Draw."
                    else -> "Insufficient material. Draw."
                }
                vm.mutate { it.inc(Stat.CHESS_DRAW) }
                vm.addCoins(tier.coinReward / 3, "Draw on ${tier.label}")
                vm.perform(CharacterState.THINKING, TaffLines.pick(TaffLines.chessDraw), Sfx.WHISTLE, Buzz.THUD, 3500)
            }
        }
        return true
    }
}
