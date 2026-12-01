package com.charlietaff.mytalkingtaff.ui

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import com.charlietaff.mytalkingtaff.chess.Piece
import com.charlietaff.mytalkingtaff.chess.PieceType
import com.charlietaff.mytalkingtaff.chess.Side

/**
 * Vector chess pieces. Drawn as paths rather than Unicode glyphs: fonts vary between phones,
 * some swap the pawn for a coloured emoji, and glyph colouring was unreliable. Each piece is
 * a solid silhouette with a contrasting outline, so both sides read clearly on any square.
 */
@Composable
fun ChessPieceIcon(piece: Piece, modifier: Modifier = Modifier) {
    Canvas(modifier) { drawChessPiece(piece) }
}

private val WhiteFill = Brush.verticalGradient(listOf(Color(0xFFFFFFFF), Color(0xFFDCDCDC)))
private val WhiteLine = Color(0xFF1A1A1A)
private val BlackFill = Brush.verticalGradient(listOf(Color(0xFF3A3A3A), Color(0xFF0A0A0A)))
private val BlackLine = Color(0xFFF2F2F2)

/** Draws [piece] in a 100×100 design box scaled to fit the current DrawScope. */
fun DrawScope.drawChessPiece(piece: Piece) {
    val s = minOf(size.width, size.height) / 100f
    val dx = (size.width - 100f * s) / 2f
    val dy = (size.height - 100f * s) / 2f
    val white = piece.side == Side.WHITE
    val fill = if (white) WhiteFill else BlackFill
    val line = if (white) WhiteLine else BlackLine
    val outline = Stroke(width = 4.5f, join = StrokeJoin.Round, cap = StrokeCap.Round)
    translate(dx, dy) {
        scale(s, s, pivot = Offset.Zero) {
            // Soft drop shadow so pieces lift off the board.
            drawOval(Color(0x40000000), Offset(22f, 85f), Size(56f, 10f))
            val shapes = shapesFor(piece.type)
            shapes.forEach { drawPath(it, fill) }
            shapes.forEach { drawPath(it, line, style = outline) }
            detailsFor(piece.type).forEach { drawPath(it, line, style = Stroke(width = 3.5f, cap = StrokeCap.Round)) }
        }
    }
}

private fun base() = Path().apply {
    moveTo(22f, 90f); lineTo(78f, 90f); lineTo(78f, 82f); quadraticTo(78f, 77f, 72f, 77f)
    lineTo(28f, 77f); quadraticTo(22f, 77f, 22f, 82f); close()
}

private fun shapesFor(type: PieceType): List<Path> = when (type) {
    PieceType.PAWN -> listOf(
        base(),
        Path().apply { moveTo(36f, 77f); quadraticTo(40f, 58f, 44f, 48f); lineTo(56f, 48f); quadraticTo(60f, 58f, 64f, 77f); close() },
        Path().apply { addOval(androidx.compose.ui.geometry.Rect(Offset(50f, 34f), 13f)) },
    )
    PieceType.ROOK -> listOf(
        base(),
        Path().apply { moveTo(32f, 77f); lineTo(35f, 40f); lineTo(65f, 40f); lineTo(68f, 77f); close() },
        Path().apply {
            moveTo(28f, 40f); lineTo(28f, 18f); lineTo(37f, 18f); lineTo(37f, 25f); lineTo(45f, 25f); lineTo(45f, 18f)
            lineTo(55f, 18f); lineTo(55f, 25f); lineTo(63f, 25f); lineTo(63f, 18f); lineTo(72f, 18f); lineTo(72f, 40f); close()
        },
    )
    PieceType.KNIGHT -> listOf(
        base(),
        Path().apply {
            moveTo(30f, 77f); lineTo(70f, 77f)
            quadraticTo(74f, 50f, 64f, 32f)
            quadraticTo(56f, 18f, 44f, 14f)
            lineTo(44f, 22f)
            quadraticTo(32f, 28f, 26f, 46f)
            quadraticTo(24f, 54f, 30f, 56f)
            quadraticTo(36f, 58f, 40f, 52f)
            quadraticTo(46f, 48f, 50f, 46f)
            quadraticTo(42f, 60f, 30f, 77f)
            close()
        },
    )
    PieceType.BISHOP -> listOf(
        base(),
        Path().apply { moveTo(36f, 77f); quadraticTo(40f, 66f, 42f, 62f); lineTo(58f, 62f); quadraticTo(60f, 66f, 64f, 77f); close() },
        Path().apply {
            moveTo(50f, 18f)
            cubicTo(66f, 30f, 68f, 48f, 60f, 62f)
            lineTo(40f, 62f)
            cubicTo(32f, 48f, 34f, 30f, 50f, 18f)
            close()
        },
        Path().apply { addOval(androidx.compose.ui.geometry.Rect(Offset(50f, 13f), 5f)) },
    )
    PieceType.QUEEN -> listOf(
        base(),
        Path().apply {
            moveTo(32f, 77f); lineTo(24f, 34f); lineTo(36f, 50f); lineTo(42f, 28f); lineTo(50f, 48f)
            lineTo(58f, 28f); lineTo(64f, 50f); lineTo(76f, 34f); lineTo(68f, 77f); close()
        },
        Path().apply {
            listOf(24f to 30f, 42f to 24f, 58f to 24f, 76f to 30f).forEach { (x, y) ->
                addOval(androidx.compose.ui.geometry.Rect(Offset(x, y), 5f))
            }
        },
    )
    PieceType.KING -> listOf(
        base(),
        Path().apply {
            moveTo(33f, 77f); lineTo(28f, 44f); quadraticTo(50f, 36f, 72f, 44f); lineTo(67f, 77f); close()
        },
        Path().apply {
            // Cross.
            moveTo(46f, 40f); lineTo(46f, 24f); lineTo(39f, 24f); lineTo(39f, 17f); lineTo(46f, 17f); lineTo(46f, 9f)
            lineTo(54f, 9f); lineTo(54f, 17f); lineTo(61f, 17f); lineTo(61f, 24f); lineTo(54f, 24f); lineTo(54f, 40f); close()
        },
    )
}

/** Interior detail lines (collars, mitre slit, horse's eye) drawn in the outline colour. */
private fun detailsFor(type: PieceType): List<Path> = when (type) {
    PieceType.PAWN -> listOf(Path().apply { moveTo(40f, 50f); lineTo(60f, 50f) })
    PieceType.ROOK -> listOf(Path().apply { moveTo(33f, 47f); lineTo(67f, 47f) }, Path().apply { moveTo(33f, 70f); lineTo(67f, 70f) })
    PieceType.KNIGHT -> listOf(
        Path().apply { addOval(androidx.compose.ui.geometry.Rect(Offset(46f, 31f), 2.5f)) },
        Path().apply { moveTo(56f, 28f); quadraticTo(66f, 44f, 64f, 70f) },
    )
    PieceType.BISHOP -> listOf(Path().apply { moveTo(56f, 32f); lineTo(46f, 46f) }, Path().apply { moveTo(40f, 66f); lineTo(60f, 66f) })
    PieceType.QUEEN -> listOf(Path().apply { moveTo(33f, 68f); lineTo(67f, 68f) })
    PieceType.KING -> listOf(Path().apply { moveTo(31f, 52f); quadraticTo(50f, 46f, 69f, 52f) }, Path().apply { moveTo(32f, 68f); lineTo(68f, 68f) })
}
