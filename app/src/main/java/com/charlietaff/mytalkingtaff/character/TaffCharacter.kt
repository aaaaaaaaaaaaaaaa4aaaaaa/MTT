package com.charlietaff.mytalkingtaff.character

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.charlietaff.mytalkingtaff.game.Accessory
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.roundToInt
import kotlin.math.sin

/** Mutable holder so gesture handlers can see where the sprite was last drawn. */
private class SpriteLayout { var rect: Rect = Rect.Zero; var anchors: RenderAnchors = RenderAnchors() }

/**
 * Charlie, rendered from the 3D renders with procedural micro-animation layered on top:
 * breathing/hover bob, blinks, flinch tilt, audio-reactive jaw + scale bounce, CRT scanlines
 * and chromatic glitch for Kali mode, a turntable spin between authored angles, and accessories.
 */
@Composable
fun TaffCharacter(
    controller: CharacterController,
    assets: TaffAssets,
    accessories: List<Accessory>,
    speaking: Boolean,
    wordPulse: Int,
    echoLevel: Float,
    modifier: Modifier = Modifier,
    showSubtitles: Boolean = true,
    onTap: ((TouchZone) -> Unit)? = null,
    onSwipe: ((up: Boolean) -> Unit)? = null,
    onLongPress: (() -> Unit)? = null,
) {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var lastPulseAt by remember { mutableLongStateOf(0L) }
    var nextBlinkAt by remember { mutableLongStateOf(System.currentTimeMillis() + 2500) }
    var mouth by remember { mutableFloatStateOf(0f) }
    val layout = remember { SpriteLayout() }
    val skinCache = remember { HashMap<String, Color>() }
    val speakingNow by rememberUpdatedState(speaking)
    val echoNow by rememberUpdatedState(echoLevel)

    LaunchedEffect(wordPulse) { lastPulseAt = System.currentTimeMillis() }

    LaunchedEffect(controller) {
        var last = withFrameNanos { it }
        while (true) {
            withFrameNanos { frame ->
                val dt = ((frame - last) / 1_000_000_000f).coerceIn(0f, 0.1f)
                last = frame
                val t = System.currentTimeMillis()
                controller.tick(t, dt, speakingNow)
                // Mouth: TTS word pulses + flutter, or the live mic/replay level in echo mode.
                val target = when {
                    echoNow > 0.02f -> echoNow
                    speakingNow -> {
                        val pulse = exp(-(t - lastPulseAt) / 140f)
                        (0.25f + 0.55f * pulse + 0.2f * abs(sin(t / 55.0)).toFloat()).coerceIn(0f, 1f)
                    }
                    else -> 0f
                }
                mouth += (target - mouth) * (dt * 18f).coerceAtMost(1f)
                if (t > nextBlinkAt + 160) nextBlinkAt = t + 2200 + (t % 2800)
                now = t
            }
        }
    }

    val tapCb by rememberUpdatedState(onTap)
    val swipeCb by rememberUpdatedState(onSwipe)
    val longCb by rememberUpdatedState(onLongPress)

    Box(modifier) {
        Canvas(
            Modifier
                .fillMaxSize()
                .then(
                    if (onTap != null || onLongPress != null) Modifier.pointerInput(Unit) {
                        detectTapGestures(
                            onTap = { o ->
                                val r = layout.rect
                                if (r.width <= 0f) return@detectTapGestures
                                val fy = (o.y - r.top) / r.height
                                val zone = when {
                                    fy < layout.anchors.neck.y -> TouchZone.HEAD
                                    fy < 0.86f -> TouchZone.TORSO
                                    else -> TouchZone.BOOTS
                                }
                                controller.poke(zone)
                                tapCb?.invoke(zone)
                            },
                            onLongPress = { longCb?.invoke() },
                        )
                    } else Modifier,
                )
                .then(
                    if (onSwipe != null) Modifier.pointerInput(Unit) {
                        var total = Offset.Zero
                        detectDragGestures(
                            onDragStart = { total = Offset.Zero },
                            onDragEnd = {
                                if (abs(total.y) > abs(total.x) && total.y < -120f) {
                                    swipeCb?.invoke(true)
                                } else if (abs(total.x) > 40f) {
                                    controller.spinVelocity = (total.x * 2.6f).coerceIn(-1800f, 1800f)
                                    swipeCb?.invoke(false)
                                }
                            },
                        ) { change, amount ->
                            change.consume()
                            total += amount
                            if (abs(total.x) >= abs(total.y)) controller.spinAngle += amount.x * 0.5f
                        }
                    } else Modifier,
                ),
        ) {
            drawTaff(controller, assets, accessories, now, mouth, nextBlinkAt, layout, skinCache)
        }

        val sub = controller.subtitle
        if (showSubtitles && sub != null) {
            Text(
                text = sub,
                color = Color.White,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp)
                    .background(Color(0xCC05070F), RoundedCornerShape(10.dp))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
            )
        }
    }
}

private fun DrawScope.drawTaff(
    c: CharacterController,
    assets: TaffAssets,
    accessories: List<Accessory>,
    now: Long,
    mouth: Float,
    nextBlinkAt: Long,
    layout: SpriteLayout,
    skinCache: HashMap<String, Color>,
) {
    val t = now / 1000f
    val state = c.state
    val look = TaffAssets.LOOKS[state] ?: StateLook()

    // ---- pick the frame: yeet > turntable > state render ----
    val yeetP = ((now - c.yeetStart) / 1400f).takeIf { c.yeetStart > 0 && it in 0f..1f }
    val frames = assets.turntableFrames()
    val spin = c.spinAngle
    val spinIdx = ((spin / 90f).roundToInt()) % frames.size.coerceAtLeast(1)
    val local = spin - (spin / 90f).roundToInt() * 90f // -45..45
    val render: ResolvedRender = when {
        yeetP != null && yeetP in 0.3f..0.7f -> assets.resolve(assets.airborne) ?: assets.resolveState(state)
        spinIdx != 0 || abs(local) > 1f -> frames[spinIdx.coerceIn(0, frames.lastIndex)]
        else -> assets.resolveState(state)
    }
    val img = render.bitmap
    val a = render.anchors
    // A dedicated render already "is" the pose, so procedural effects are toned down for it.
    val fx = if (render.dedicated) 0.4f else 1f

    // ---- fit the sprite, bottom-anchored ----
    val aspect = img.width.toFloat() / img.height
    val dstH = minOf(size.height * 0.9f, size.width * 0.96f / aspect)
    val dstW = dstH * aspect
    val left = (size.width - dstW) / 2f
    val top = if (a.facing == Facing.TOP) (size.height - dstH) / 2f else size.height - dstH - size.height * 0.01f
    val rect = Rect(left, top, left + dstW, top + dstH)
    layout.rect = rect
    layout.anchors = a
    fun p(pt: Pt) = Offset(rect.left + pt.x * rect.width, rect.top + pt.y * rect.height)
    val faceW = a.faceW * rect.width

    // ---- procedural motion ----
    val overclocked = now < c.overclockUntil
    val breathe = 1f + 0.012f * sin(t * 2f * PI.toFloat() * 0.25f)
    val bob = sin(t * 2f * PI.toFloat() * look.bobHz) * look.bobAmp * size.height * fx
    val jump = -abs(sin(t * PI.toFloat() * 2.2f)) * look.jump * size.height * fx
    val slide = sin(t * 1.6f) * look.slide * size.width * fx
    val shaking = now < c.shakeUntil || look.shake > 0f || overclocked
    val shakeAmt = when {
        now < c.shakeUntil -> 1f
        overclocked -> 0.5f
        else -> look.shake * fx
    }
    val shakeX = if (shaking) sin(t * 70f) * 6f * shakeAmt else 0f
    val tilt = look.tiltDeg * fx * (0.7f + 0.3f * sin(t * 0.9f)) + c.flinch * 9f
    val talkBounce = 1f + mouth * 0.025f
    val squashX = cos(local / 180f * PI.toFloat()).coerceAtLeast(0.55f)
    var yeetY = 0f
    var yeetRot = 0f
    if (yeetP != null) {
        yeetY = -sin(yeetP * PI.toFloat()) * size.height * 0.85f
        yeetRot = yeetP * 720f
    }
    val scale = look.scale * breathe * talkBounce * (if (overclocked) 1.03f + 0.02f * sin(t * 20f) else 1f)
    val pivot = Offset(rect.center.x, rect.bottom)

    // ---- aura behind everything ----
    val auraColor = if (overclocked) Color(0xFF00FF66) else look.aura
    if (auraColor != null) {
        val hc = p(a.headCenter)
        val pulse = 0.55f + 0.25f * sin(t * 4f)
        drawCircle(
            Brush.radialGradient(listOf(auraColor.copy(alpha = 0.45f * pulse * fx.coerceAtLeast(0.6f)), Color.Transparent), center = hc, radius = rect.width * 0.75f),
            radius = rect.width * 0.75f,
            center = hc,
        )
    }
    if (overclocked) drawSpeedLines(rect, t)

    val satFilter = when {
        overclocked -> ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(1.4f) })
        look.saturation != 1f -> ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(1f + (look.saturation - 1f) * fx) })
        else -> null
    }
    val glitching = now < c.glitchUntil || overclocked ||
        (look.glitch > 0f && ((now / 90) % 23L).toInt() < (look.glitch * fx * 4).toInt())

    withTransform({
        translate(left = slide + shakeX, top = bob + jump + yeetY)
        rotate(tilt + yeetRot, pivot = if (yeetP != null) rect.center else pivot)
        scale(scaleX = scale * squashX, scaleY = scale, pivot = pivot)
    }) {
        drawAccessories(accessories, a, rect, behind = true, t = t)

        val dst = IntSize(rect.width.toInt().coerceAtLeast(1), rect.height.toInt().coerceAtLeast(1))
        val dstOff = IntOffset(rect.left.toInt(), rect.top.toInt())
        if (glitching) {
            val shift = (6f + 10f * abs(sin(t * 37f))).toInt()
            drawImage(img, dstOffset = dstOff + IntOffset(-shift, 0), dstSize = dst, alpha = 0.55f, colorFilter = ColorFilter.tint(Color(0xFFFF0040), BlendMode.SrcIn))
            drawImage(img, dstOffset = dstOff + IntOffset(shift, 0), dstSize = dst, alpha = 0.55f, colorFilter = ColorFilter.tint(Color(0xFF00E5FF), BlendMode.SrcIn))
        }
        drawImage(img, dstOffset = dstOff, dstSize = dst, colorFilter = satFilter)
        if (look.tint != null && look.tintStrength > 0f) {
            drawImage(img, dstOffset = dstOff, dstSize = dst, alpha = look.tintStrength * fx, colorFilter = ColorFilter.tint(look.tint, BlendMode.SrcIn))
        }
        if (overclocked) {
            drawImage(img, dstOffset = dstOff, dstSize = dst, alpha = 0.18f + 0.1f * sin(t * 12f), colorFilter = ColorFilter.tint(Color(0xFF00FF66), BlendMode.SrcIn))
        }

        // Jaw drop: redraw the strip under the mouth nudged downward.
        val m = a.mouth
        if (m != null && mouth > 0.03f && a.facing != Facing.TOP) {
            val mc = p(m)
            val half = faceW * 0.32f
            val drop = mouth * faceW * 0.05f
            clipRect(mc.x - half, mc.y, mc.x + half, mc.y + faceW * 0.42f) {
                drawImage(img, dstOffset = dstOff + IntOffset(0, drop.toInt()), dstSize = dst)
            }
            // Dark gap between the lips so the open mouth reads at small sizes.
            drawOval(
                Color(0xFF3A1010).copy(alpha = (mouth * 0.85f).coerceAtMost(0.8f)),
                topLeft = Offset(mc.x - faceW * 0.09f, mc.y - drop * 0.2f),
                size = Size(faceW * 0.18f, drop * 1.2f + 1f),
            )
        }

        // Blinks: an eyelid in sampled skin colour.
        val blinkP = ((now - nextBlinkAt) / 160f)
        if (blinkP in 0f..1f || (state == CharacterState.ANNOYED && sin(t * 3f) > 0.85f)) {
            val close = if (blinkP in 0f..1f) sin(blinkP * PI.toFloat()) else 0.6f
            val skin = skinCache.getOrPut(render.name) { sampleSkin(render) }
            listOfNotNull(a.eyeL, a.eyeR).forEach { e ->
                val ec = p(e)
                val w = a.eyeSize * rect.width * 1.25f
                val h = w * 0.62f
                drawOval(skin, topLeft = Offset(ec.x - w / 2f, ec.y - h / 2f), size = Size(w, h * close))
            }
        }

        if (glitching) drawGlitchSlices(img, rect, dstOff, dst, now)
        if (look.scanlines && fx > 0.5f || overclocked) drawScanlines(rect, t)

        drawAccessories(accessories, a, rect, behind = false, t = t)
    }
}

private fun sampleSkin(r: ResolvedRender): Color {
    val a = r.anchors
    val e = a.eyeL ?: return Color(0xFFE8B9A0)
    return try {
        // Cheek, just below the eye.
        val x = (e.x * r.bitmap.width).toInt().coerceIn(0, r.bitmap.width - 1)
        val y = ((e.y + 0.045f) * r.bitmap.height).toInt().coerceIn(0, r.bitmap.height - 1)
        val c = r.bitmap.toPixelMap(x, y, 1, 1)[0, 0]
        if (c.alpha < 0.5f) Color(0xFFE8B9A0) else c.copy(alpha = 1f)
    } catch (_: Exception) {
        Color(0xFFE8B9A0)
    }
}

private fun DrawScope.drawScanlines(rect: Rect, t: Float) {
    val step = 4.dp.toPx()
    var y = rect.top + (t * 30f) % step
    while (y < rect.bottom) {
        drawLine(Color(0x2200FF66), Offset(rect.left, y), Offset(rect.right, y), strokeWidth = 1.5f)
        y += step
    }
}

private fun DrawScope.drawGlitchSlices(
    img: androidx.compose.ui.graphics.ImageBitmap, rect: Rect, dstOff: IntOffset, dst: IntSize, now: Long,
) {
    var seed = (now / 70) * 2654435761L
    repeat(4) {
        seed = seed * 6364136223846793005L + 1442695040888963407L
        val y = rect.top + ((seed ushr 33) % 1000) / 1000f * rect.height
        val h = 4f + ((seed ushr 20) % 24)
        val dx = (((seed ushr 40) % 40) - 20).toInt()
        clipRect(rect.left - 40, y, rect.right + 40, y + h) {
            drawImage(img, dstOffset = dstOff + IntOffset(dx, 0), dstSize = dst)
        }
    }
}

private fun DrawScope.drawSpeedLines(rect: Rect, t: Float) {
    val center = rect.center
    for (i in 0 until 18) {
        val ang = i / 18f * 2f * PI.toFloat() + t * 0.8f
        val r0 = rect.width * (0.55f + 0.08f * sin(t * 9f + i))
        val r1 = r0 + rect.width * 0.25f
        drawLine(
            Color(0x5500FF66),
            Offset(center.x + cos(ang) * r0, center.y + sin(ang) * r0),
            Offset(center.x + cos(ang) * r1, center.y + sin(ang) * r1),
            strokeWidth = 3f,
        )
    }
}
