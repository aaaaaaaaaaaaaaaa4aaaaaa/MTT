package com.charlietaff.mytalkingtaff.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.charlietaff.mytalkingtaff.TaffViewModel
import com.charlietaff.mytalkingtaff.content.Oracle
import com.charlietaff.mytalkingtaff.content.Prophecy
import com.charlietaff.mytalkingtaff.content.Verdict
import com.charlietaff.mytalkingtaff.ui.CharlieView
import com.charlietaff.mytalkingtaff.ui.Pill
import com.charlietaff.mytalkingtaff.ui.theme.TaffColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.sin
import kotlin.random.Random

private enum class OraclePhase { IDLE, CHURNING, REVEALED }

/** ./8ball.sh — Taff's Oracle. Type or pick a question, shake or tap Execute. */
@Composable
fun OracleScreen(vm: TaffViewModel) {
    var question by remember { mutableStateOf("") }
    var phase by remember { mutableStateOf(OraclePhase.IDLE) }
    var prophecy by remember { mutableStateOf<Prophecy?>(null) }
    var runs by remember { mutableIntStateOf(0) }
    val scope = rememberCoroutineScope()

    val execute: () -> Unit = {
        if (phase != OraclePhase.CHURNING) {
            phase = OraclePhase.CHURNING
            runs++
            vm.startOracle()
            scope.launch {
                delay(1400)
                prophecy = vm.revealOracle(question.ifBlank { "fortune" })
                phase = OraclePhase.REVEALED
            }
        }
    }
    val executeNow by rememberUpdatedState(execute)

    DisposableEffect(Unit) {
        vm.shake.start { executeNow() }
        onDispose { vm.shake.stop() }
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF020805), Color(0xFF06140C), TaffColors.Night)))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text("taff@kali:~$ ./8ball.sh", color = TaffColors.Kali, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 16.sp)
        Text("Taff's Oracle · ask a yes/no question, then shake the phone or hit Execute", color = TaffColors.Muted, fontSize = 12.sp)

        Row(Modifier.fillMaxWidth().weight(1f), verticalAlignment = Alignment.CenterVertically) {
            CharlieView(vm, Modifier.weight(1f).fillMaxSize())
            EightBall(phase, prophecy, runs, Modifier.size(170.dp))
        }

        OutlinedTextField(
            value = question,
            onValueChange = { question = it.take(120) },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            placeholder = { Text("Will Leicester win the league again?", fontFamily = FontFamily.Monospace) },
            textStyle = androidx.compose.ui.text.TextStyle(fontFamily = FontFamily.Monospace, color = TaffColors.Kali),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
            keyboardActions = KeyboardActions(onGo = { execute() }),
            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = TaffColors.Kali, cursorColor = TaffColors.Kali),
        )
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Oracle.quickPrompts.forEach { q -> Pill(q, color = Color(0xFF0E2A1A)) { question = q } }
        }
        Pill(
            if (phase == OraclePhase.CHURNING) "Executing…" else "▶ Execute Oracle",
            Modifier.fillMaxWidth().height(52.dp),
            color = TaffColors.Kali,
            textColor = Color.Black,
            enabled = phase != OraclePhase.CHURNING,
            mono = true,
            onClick = execute,
        )
        if (!vm.shake.available) Text("No accelerometer found: tap Execute instead.", color = TaffColors.Muted, fontSize = 11.sp)
    }
}

@Composable
private fun EightBall(phase: OraclePhase, prophecy: Prophecy?, runs: Int, modifier: Modifier) {
    var t by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        val start = withFrameMillis { it }
        while (true) withFrameMillis { t = (it - start) / 1000f }
    }
    val churning = phase == OraclePhase.CHURNING
    Box(modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val shake = if (churning) sin(t * 60f) * 8f else 0f
            val r = size.minDimension / 2f * 0.95f
            val c = Offset(size.width / 2 + shake, size.height / 2)
            drawCircle(Brush.radialGradient(listOf(Color(0xFF3A3A3A), Color(0xFF050505)), center = c - Offset(r * 0.35f, r * 0.35f), radius = r * 1.4f), r, c)
            // Window.
            val wr = r * 0.52f
            drawCircle(Color(0xFF07122E), wr, c)
            if (phase == OraclePhase.REVEALED && prophecy != null) {
                val col = when (prophecy.verdict) {
                    Verdict.YES -> TaffColors.Kali
                    Verdict.MAYBE -> TaffColors.Gold
                    Verdict.NO -> TaffColors.Danger
                }
                val tri = Path().apply {
                    moveTo(c.x, c.y - wr * 0.75f)
                    lineTo(c.x + wr * 0.7f, c.y + wr * 0.5f)
                    lineTo(c.x - wr * 0.7f, c.y + wr * 0.5f)
                    close()
                }
                drawPath(tri, col.copy(alpha = 0.85f))
            } else {
                drawCircle(Color.White, wr * 0.55f, c)
            }
            // Glitch bands while the oracle "runs".
            if (churning) {
                val rnd = Random((t * 20).toInt() + runs)
                repeat(6) {
                    val y = rnd.nextFloat() * size.height
                    drawRect(
                        (if (it % 2 == 0) Color(0x8800FF88) else Color(0x88FF0040)),
                        Offset(rnd.nextFloat() * size.width * 0.3f, y),
                        Size(size.width * (0.4f + rnd.nextFloat() * 0.6f), 3f + rnd.nextFloat() * 8f),
                    )
                }
            }
            // Specular highlight.
            rotate(-30f, c) {
                drawOval(Color(0x33FFFFFF), Offset(c.x - r * 0.55f, c.y - r * 0.85f), Size(r * 0.7f, r * 0.35f))
            }
        }
        when {
            churning -> Text("…", color = Color.Black, fontSize = 30.sp, fontWeight = FontWeight.Bold)
            phase == OraclePhase.REVEALED && prophecy != null -> Text(
                when (prophecy.verdict) {
                    Verdict.YES -> "YES"
                    Verdict.MAYBE -> "MAYBE"
                    Verdict.NO -> "NO"
                },
                color = Color.Black,
                fontWeight = FontWeight.Black,
                fontSize = 18.sp,
                fontFamily = FontFamily.Monospace,
                textAlign = TextAlign.Center,
            )
            else -> Text("8", color = Color.Black, fontSize = 34.sp, fontWeight = FontWeight.Black)
        }
    }
}
