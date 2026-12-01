package com.charlietaff.mytalkingtaff.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.charlietaff.mytalkingtaff.TaffViewModel
import com.charlietaff.mytalkingtaff.chess.AiTier
import com.charlietaff.mytalkingtaff.chess.Piece
import com.charlietaff.mytalkingtaff.chess.PieceType
import com.charlietaff.mytalkingtaff.chess.Side
import com.charlietaff.mytalkingtaff.chess.square
import com.charlietaff.mytalkingtaff.game.ChessSession
import com.charlietaff.mytalkingtaff.ui.CharlieView
import com.charlietaff.mytalkingtaff.ui.Panel
import com.charlietaff.mytalkingtaff.ui.Pill
import com.charlietaff.mytalkingtaff.ui.theme.TaffColors

private val LightSq = Color(0xFFDCE6FF)
private val DarkSq = Color(0xFF2E5BC7)

/** "Foxes Gambit" — chess vs Charlie. */
@Composable
fun ChessScreen(vm: TaffViewModel) {
    val s = vm.chess
    var showNewGame by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        if (s.game.plyCount == 0 && !s.thinking) showNewGame = true
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF071233), TaffColors.Night))),
    ) {
        BoxWithConstraints(Modifier.fillMaxSize().padding(10.dp)) {
            val wide = maxWidth > 600.dp && maxWidth > maxHeight
            if (wide) {
                val boardSize = minOf(maxHeight - 60.dp, maxWidth * 0.55f)
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column(Modifier.width(boardSize)) {
                        CapturedRow(s, top = true)
                        Board(s, boardSize)
                        CapturedRow(s, top = false)
                    }
                    Column(Modifier.fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        CharlieView(vm, Modifier.fillMaxWidth().weight(1f))
                        StatusPanel(s)
                        Controls(s) { showNewGame = true }
                        History(s)
                    }
                }
            } else {
                val boardSize = minOf(maxWidth, maxHeight * 0.56f)
                Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(Modifier.fillMaxWidth().weight(1f), verticalAlignment = Alignment.CenterVertically) {
                        CharlieView(vm, Modifier.weight(1f).fillMaxHeight())
                        StatusPanel(s, Modifier.width(150.dp))
                    }
                    Column(Modifier.width(boardSize)) {
                        CapturedRow(s, top = true)
                        Board(s, boardSize)
                        CapturedRow(s, top = false)
                    }
                    Controls(s) { showNewGame = true }
                    History(s)
                }
            }
        }

        s.resultText?.let { text ->
            Panel(Modifier.align(Alignment.Center).padding(24.dp)) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(text, fontWeight = FontWeight.Bold, fontSize = 20.sp, color = TaffColors.Gold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Pill("Rematch", color = TaffColors.Blue) { s.newGame() }
                        Pill("Change tier") { showNewGame = true }
                    }
                }
            }
        }
    }

    s.pendingPromotion?.let {
        AlertDialog(
            onDismissRequest = { s.cancelPromotion() },
            confirmButton = {},
            title = { Text("Promote to…") },
            text = {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    listOf(PieceType.QUEEN, PieceType.ROOK, PieceType.BISHOP, PieceType.KNIGHT).forEach { type ->
                        val piece = Piece.of(type, s.playerSide)
                        Box(
                            Modifier.size(56.dp).clip(RoundedCornerShape(10.dp)).background(DarkSq).clickable { s.promote(type) },
                            contentAlignment = Alignment.Center,
                        ) { PieceGlyph(piece, 40.sp) }
                    }
                }
            },
        )
    }

    if (showNewGame) NewGameDialog(s) { showNewGame = false }
}

@Composable
private fun Board(s: ChessSession, size: Dp) {
    s.version // recompose when the mutable game changes
    val pos = s.game.position
    val last = s.game.lastMove
    val targets = s.targets.map { it.to }.toSet()
    val checkSq = if (pos.inCheck()) pos.kingSquare(pos.sideToMove) else -1
    Column(
        Modifier
            .size(size)
            .clip(RoundedCornerShape(6.dp))
            .border(2.dp, Color(0xFF0B3BAA), RoundedCornerShape(6.dp)),
    ) {
        for (row in 0 until 8) {
            Row(Modifier.weight(1f)) {
                for (col in 0 until 8) {
                    val file = if (s.flipped) 7 - col else col
                    val rank = if (s.flipped) row else 7 - row
                    val sq = square(file, rank)
                    val light = (file + rank) % 2 == 1
                    var bg = if (light) LightSq else DarkSq
                    if (last != null && (sq == last.from || sq == last.to)) bg = Color(0xFFF2C14E).copy(alpha = 0.85f)
                    if (sq == s.selected) bg = TaffColors.Fox
                    if (sq == checkSq) bg = TaffColors.Danger
                    Box(
                        Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .background(bg)
                            .clickable { s.onSquareTap(sq) },
                        contentAlignment = Alignment.Center,
                    ) {
                        pos[sq]?.let { PieceGlyph(it, (size.value / 8f * 0.68f).sp) }
                        if (sq in targets) {
                            val capture = pos[sq] != null
                            Box(
                                Modifier
                                    .fillMaxSize(if (capture) 0.9f else 0.3f)
                                    .clip(CircleShape)
                                    .then(
                                        if (capture) Modifier.border(3.dp, Color(0xAA0B1020), CircleShape)
                                        else Modifier.background(Color(0x880B1020)),
                                    ),
                            )
                        }
                        // Coordinates on the edge squares.
                        if (col == 0) Text("${rank + 1}", fontSize = 8.sp, color = if (light) DarkSq else LightSq, modifier = Modifier.align(Alignment.TopStart).padding(2.dp))
                        if (row == 7) Text("${'a' + file}", fontSize = 8.sp, color = if (light) DarkSq else LightSq, modifier = Modifier.align(Alignment.BottomEnd).padding(2.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun PieceGlyph(p: Piece, fontSize: androidx.compose.ui.unit.TextUnit) {
    val white = p.side == Side.WHITE
    Text(
        // U+FE0E forces text (not emoji) presentation of the chess glyph.
        text = p.glyph + "︎",
        fontSize = fontSize,
        color = if (white) Color(0xFFFFFFFF) else Color(0xFF0A0A0A),
        style = TextStyle(
            shadow = Shadow(
                color = if (white) Color(0xFF000000) else Color(0xFFFFFFFF),
                offset = Offset(0f, 0f),
                blurRadius = 6f,
            ),
        ),
    )
}

@Composable
private fun CapturedRow(s: ChessSession, top: Boolean) {
    s.version // recompose when the mutable game changes
    // Top row shows what Charlie has taken from you; bottom shows what you've taken from him.
    val victims = if (top) s.playerSide else s.playerSide.opponent
    val pieces = s.game.capturedPieces(victims).sortedByDescending { it.type.value }
    val adv = pieces.sumOf { it.type.value } - s.game.capturedPieces(victims.opponent).sumOf { it.type.value }
    Row(Modifier.fillMaxWidth().height(24.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(if (top) "Taff: " else "You: ", fontSize = 11.sp, color = TaffColors.Muted)
        pieces.forEach { PieceGlyph(it, 15.sp) }
        if (adv > 0) Text("  +${adv / 100}", fontSize = 11.sp, color = TaffColors.Kali, fontFamily = FontFamily.Monospace)
    }
}

@Composable
private fun StatusPanel(s: ChessSession, modifier: Modifier = Modifier) {
    s.version // recompose when the mutable game changes
    val evalFrac by animateFloatAsState(((s.evalForPlayer + 1000) / 2000f).coerceIn(0.02f, 0.98f), label = "eval")
    Panel(modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(s.tier.label, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = TaffColors.Fox)
            Text(s.tier.tagline, fontSize = 10.sp, color = TaffColors.Muted)
            val turn = when {
                s.status.isOver -> "Game over"
                s.thinking -> "Taff is thinking…"
                s.game.position.sideToMove == s.playerSide -> "Your move"
                else -> "Taff to move"
            }
            Text(turn, fontSize = 12.sp, color = if (s.thinking) TaffColors.Kali else Color.White, fontFamily = FontFamily.Monospace)
            Text("Eval (you)", fontSize = 10.sp, color = TaffColors.Muted)
            Box(Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(5.dp)).background(Color(0xFF111111))) {
                Box(Modifier.fillMaxWidth(evalFrac).fillMaxHeight().background(Color(0xFFEDEDED)))
            }
        }
    }
}

@Composable
private fun Controls(s: ChessSession, onNewGame: () -> Unit) {
    s.version // recompose when the mutable game changes
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Pill("➕ New", Modifier.weight(1f), color = TaffColors.Blue, onClick = onNewGame)
        Pill("↩️ Undo", Modifier.weight(1f), enabled = s.game.plyCount > 0) { s.undo() }
        Pill("🔄 Flip", Modifier.weight(1f)) { s.flip() }
    }
}

@Composable
private fun History(s: ChessSession) {
    s.version // recompose when the mutable game changes
    val scroll = rememberScrollState()
    val moves = s.game.history
    LaunchedEffect(moves.size) { scroll.animateScrollTo(scroll.maxValue) }
    val text = buildString {
        moves.forEachIndexed { i, pm ->
            if (i % 2 == 0) append("${i / 2 + 1}. ")
            append(pm.san).append(' ')
        }
    }.ifBlank { "No moves yet. White moves first." }
    Box(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(TaffColors.TerminalBg)
            .horizontalScroll(scroll)
            .padding(horizontal = 10.dp, vertical = 8.dp),
    ) {
        Text(text, color = TaffColors.Kali, fontFamily = FontFamily.Monospace, fontSize = 12.sp, maxLines = 1)
    }
}

@Composable
private fun NewGameDialog(s: ChessSession, onDismiss: () -> Unit) {
    var tier by remember { mutableStateOf(s.tier) }
    var side by remember { mutableStateOf(s.playerSide) }
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = { s.newGame(tier, side); onDismiss() }) { Text("Kick off") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
        title = { Text("Foxes Gambit") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                AiTier.entries.forEach { t ->
                    val selected = t == tier
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selected) TaffColors.Blue.copy(alpha = 0.35f) else Color(0x22FFFFFF))
                            .border(1.dp, if (selected) TaffColors.Blue else Color.Transparent, RoundedCornerShape(10.dp))
                            .clickable { tier = t }
                            .padding(10.dp),
                    ) {
                        Text(t.label, fontWeight = FontWeight.Bold)
                        Text("${t.tagline} · win: ${t.coinReward} 🦊", fontSize = 12.sp, color = TaffColors.Muted)
                    }
                }
                Spacer(Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Pill("Play White", color = if (side == Side.WHITE) TaffColors.Fox else TaffColors.PanelHigh) { side = Side.WHITE }
                    Pill("Play Black", color = if (side == Side.BLACK) TaffColors.Fox else TaffColors.PanelHigh) { side = Side.BLACK }
                }
            }
        },
    )
}
