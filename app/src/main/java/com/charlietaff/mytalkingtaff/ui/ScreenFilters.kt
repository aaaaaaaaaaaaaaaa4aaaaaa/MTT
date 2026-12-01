package com.charlietaff.mytalkingtaff.ui

import android.graphics.RenderEffect
import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import com.charlietaff.mytalkingtaff.game.ScreenFilter
import kotlin.math.sin

/**
 * Full-screen filter applied to the whole app. On Android 12+ the colour work is a real
 * RenderEffect colour matrix; older phones get an overlay approximation. Scanlines,
 * dithering and glow are drawn over the content on every version.
 */
@Composable
fun Modifier.screenFilter(filter: ScreenFilter): Modifier {
    if (filter == ScreenFilter.NONE) return this
    var t by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(filter) {
        val start = withFrameMillis { it }
        while (true) withFrameMillis { t = (it - start) / 1000f }
    }
    val matrix: FloatArray? = when (filter) {
        ScreenFilter.CRT_GREEN -> floatArrayOf(
            0.10f, 0.20f, 0.05f, 0f, 0f,
            0.30f, 0.80f, 0.20f, 0f, 10f,
            0.10f, 0.20f, 0.10f, 0f, 0f,
            0f, 0f, 0f, 1f, 0f,
        )
        ScreenFilter.BLUE_GLOW -> floatArrayOf(
            0.70f, 0.05f, 0.05f, 0f, 0f,
            0.05f, 0.80f, 0.10f, 0f, 0f,
            0.15f, 0.20f, 1.10f, 0f, 25f,
            0f, 0f, 0f, 1f, 0f,
        )
        ScreenFilter.PS1 -> floatArrayOf(
            1.15f, 0f, 0f, 0f, -10f,
            0f, 1.15f, 0f, 0f, -10f,
            0f, 0f, 1.15f, 0f, -10f,
            0f, 0f, 0f, 1f, 0f,
        )
        ScreenFilter.FILM_35MM -> floatArrayOf(
            1.08f, 0.06f, 0.00f, 0f, 8f,
            0.04f, 0.98f, 0.02f, 0f, 2f,
            0.00f, 0.06f, 0.82f, 0f, -6f,
            0f, 0f, 0f, 1f, 0f,
        )
        ScreenFilter.NONE -> null
    }
    val colourLayer = if (matrix != null && Build.VERSION.SDK_INT >= 31) {
        Modifier.graphicsLayer {
            renderEffect = RenderEffect.createColorFilterEffect(android.graphics.ColorMatrixColorFilter(matrix)).asComposeRenderEffect()
        }
    } else {
        Modifier
    }
    return this.then(colourLayer).drawWithContent {
        drawContent()
        when (filter) {
            ScreenFilter.CRT_GREEN -> {
                if (Build.VERSION.SDK_INT < 31) drawRect(Color(0x5500FF55), blendMode = BlendMode.Modulate)
                val step = 3.dp2px(density)
                var y = (t * 40f) % step
                while (y < size.height) {
                    drawRect(Color(0x44000000), Offset(0f, y), Size(size.width, step / 2f))
                    y += step
                }
                // Rolling bright band + vignette.
                val band = (t * 0.25f % 1f) * size.height
                drawRect(Brush.verticalGradient(listOf(Color.Transparent, Color(0x1800FF66), Color.Transparent), startY = band - 80f, endY = band + 80f))
                drawRect(Brush.radialGradient(listOf(Color.Transparent, Color(0xAA001000)), center = center, radius = size.maxDimension * 0.75f))
            }
            ScreenFilter.PS1 -> {
                // 4x4 ordered-dither style dot grid + slight banding.
                val cell = 4.dp2px(density)
                var y = 0f
                var row = 0
                while (y < size.height) {
                    var x = if (row % 2 == 0) 0f else cell / 2f
                    while (x < size.width) {
                        drawRect(Color(0x1A000000), Offset(x, y), Size(cell / 2f, cell / 2f))
                        x += cell
                    }
                    y += cell / 2f; row++
                }
                val wobble = sin(t * 3f) * 0.02f
                drawRect(Color(0x10FF00FF).copy(alpha = 0.05f + wobble.coerceAtLeast(0f)))
            }
            ScreenFilter.BLUE_GLOW -> {
                if (Build.VERSION.SDK_INT < 31) drawRect(Color(0x332E6BFF))
                val pulse = 0.6f + 0.2f * sin(t * 1.5f)
                drawRect(Brush.radialGradient(listOf(Color.Transparent, Color(0xFF0B3BAA).copy(alpha = 0.55f * pulse)), center = center, radius = size.maxDimension * 0.7f))
            }
            ScreenFilter.FILM_35MM -> {
                if (Build.VERSION.SDK_INT < 31) drawRect(Color(0x22FFB74D))
                drawFilmGrain(t, 0.7f)
                // Gate weave: a faint frame edge that drifts a pixel or two.
                val weave = sin(t * 9f) * 1.5f
                drawRect(Color(0x22000000), Offset(weave, 0f), Size(size.width, 3f))
            }
            ScreenFilter.NONE -> Unit
        }
    }
}

private fun Int.dp2px(density: Float): Float = this * density
