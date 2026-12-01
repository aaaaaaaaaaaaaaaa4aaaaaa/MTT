package com.charlietaff.mytalkingtaff.ui.cards

import android.annotation.SuppressLint
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import com.charlietaff.mytalkingtaff.cards.ArtKind
import com.charlietaff.mytalkingtaff.cards.Card
import com.charlietaff.mytalkingtaff.cards.CardStat
import com.charlietaff.mytalkingtaff.cards.PackType
import com.charlietaff.mytalkingtaff.cards.Rarity

/** Box colours from the "Play With Taff!" 3D-print packaging. */
val BoxBlue = Color(0xFF3A9BE0)
val BoxInk = Color(0xFF2B2B30)
val BoxRed = Color(0xFFE5483F)

fun Rarity.color(): Color = Color(argb)

fun rarityBrush(r: Rarity): Brush {
    val c = r.color()
    return Brush.linearGradient(listOf(lerp(c, Color.White, 0.5f), c, lerp(c, Color.Black, 0.5f)))
}

@SuppressLint("DiscouragedApi") // Cards name their art by string, so new art needs no code.
@Composable
fun rememberDrawableId(name: String?): Int {
    val ctx = LocalContext.current
    return remember(name) { if (name == null) 0 else ctx.resources.getIdentifier(name, "drawable", ctx.packageName) }
}

/** dp-sized text that ignores the user's font scale, so card layouts never overflow. */
@Composable
private fun cardSp(dp: Float): TextUnit = with(LocalDensity.current) { dp.dp.toSp() }

/** The picture part of a card: a photo, a cut-out render/bust on a gradient, or a big emoji. */
@Composable
fun CardArtContent(card: Card, modifier: Modifier = Modifier) {
    val art = card.art
    val rar = card.rarity.color()
    BoxWithConstraints(modifier.background(Brush.verticalGradient(art.bg.map { Color(it) }))) {
        val u = maxWidth.value
        when (art.kind) {
            ArtKind.PHOTO -> {
                val id = rememberDrawableId(art.res)
                if (id != 0) {
                    Image(
                        painterResource(id), null, Modifier.fillMaxSize(),
                        contentScale = if (art.fit) ContentScale.Fit else ContentScale.Crop,
                        alignment = BiasAlignment(0f, art.focusY * 2f - 1f),
                    )
                }
            }
            ArtKind.CUTOUT -> {
                Canvas(Modifier.fillMaxSize()) {
                    drawRect(Brush.radialGradient(listOf(rar.copy(alpha = 0.5f), Color.Transparent), center = Offset(size.width / 2f, size.height * 0.62f), radius = size.minDimension * 0.85f))
                }
                val id = rememberDrawableId(art.res)
                if (id != 0) {
                    Image(
                        painterResource(id), null, Modifier.fillMaxSize().padding(top = (u * 0.05f).dp),
                        contentScale = ContentScale.Fit, alignment = Alignment.BottomCenter,
                        colorFilter = art.tint?.let { ColorFilter.tint(Color(it).copy(alpha = art.tintStrength), BlendMode.SrcAtop) },
                    )
                }
            }
            ArtKind.ICON -> {
                Canvas(Modifier.fillMaxSize()) {
                    drawCircle(Brush.radialGradient(listOf(rar.copy(alpha = 0.55f), Color.Transparent), center = center, radius = size.minDimension * 0.62f), radius = size.minDimension * 0.62f, center = center)
                    for (i in 1..3) drawCircle(rar.copy(alpha = 0.10f), radius = size.minDimension * (0.2f + i * 0.14f), center = center, style = androidx.compose.ui.graphics.drawscope.Stroke(2f))
                }
                Text(art.emoji ?: "?", fontSize = cardSp(u * 0.40f), modifier = Modifier.align(Alignment.Center))
            }
        }
        art.sticker?.let {
            Box(
                Modifier.align(Alignment.TopEnd).padding((u * 0.03f).dp)
                    .clip(RoundedCornerShape((u * 0.04f).dp)).background(Color(0xAA000000)).padding(horizontal = (u * 0.03f).dp, vertical = (u * 0.012f).dp),
            ) { Text(it, fontSize = cardSp(u * 0.075f), color = Color.White, fontWeight = FontWeight.Bold) }
        }
    }
}

/**
 * A Taff Card, 5:7. [sheen] (0..1) slides the foil highlight, e.g. driven by device tilt.
 * [compact] drops the flavour text for album grids.
 */
@Composable
fun TaffCardView(
    card: Card,
    modifier: Modifier = Modifier,
    foil: Boolean = false,
    sheen: Float = 0.5f,
    compact: Boolean = false,
    count: Int = 0,
) {
    val rar = card.rarity.color()
    BoxWithConstraints(modifier.aspectRatio(5f / 7f)) {
        val u = maxWidth.value
        val corner = (u * 0.07f).dp
        Box(
            Modifier.fillMaxSize().shadow((u * 0.03f).dp, RoundedCornerShape(corner)).clip(RoundedCornerShape(corner)).background(rarityBrush(card.rarity)),
        ) {
            Column(
                Modifier.fillMaxSize().padding((u * 0.032f).dp).clip(RoundedCornerShape((u * 0.05f).dp))
                    .background(Color(0xFF0E1324)).padding((u * 0.03f).dp),
                verticalArrangement = Arrangement.spacedBy((u * 0.014f).dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        card.name, Modifier.weight(1f), color = Color.White, fontWeight = FontWeight.Black,
                        fontSize = cardSp(u * 0.072f), maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                    Text(card.set.emoji, fontSize = cardSp(u * 0.07f))
                }
                CardArtContent(
                    card,
                    Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape((u * 0.03f).dp)).border((u * 0.008f).dp, rar.copy(alpha = 0.8f), RoundedCornerShape((u * 0.03f).dp)),
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size((u * 0.04f).dp).clip(CircleShape).background(rar))
                    Text(
                        "  ${card.rarity.label.uppercase()} · ${card.rarity.tier}", color = rar, fontWeight = FontWeight.Bold,
                        fontSize = cardSp(u * 0.048f), modifier = Modifier.weight(1f), maxLines = 1,
                    )
                    Text("#%03d".format(card.number), color = Color(0xFF8C97B8), fontSize = cardSp(u * 0.048f))
                }
                val best = card.stats.best
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    CardStat.entries.forEach { s ->
                        val value = if (foil) (card.stats[s] * 1.08f).toInt() else card.stats[s]
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(s.emoji, fontSize = cardSp(u * 0.058f))
                            Text(
                                "$value", color = if (s == best) rar else Color.White, fontWeight = FontWeight.Black,
                                fontSize = cardSp(u * 0.085f), style = TextStyle(),
                            )
                        }
                    }
                }
                if (!compact) {
                    Text(
                        "“${card.flavour}”", color = Color(0xFFB4BEDA), fontSize = cardSp(u * 0.047f), fontStyle = FontStyle.Italic,
                        maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
            if (foil) {
                Canvas(Modifier.fillMaxSize()) {
                    val x = size.width * (sheen * 1.6f - 0.3f)
                    drawRect(
                        Brush.linearGradient(
                            listOf(Color.Transparent, Color(0x4400E5FF), Color(0x44FF4DFF), Color(0x44FFE066), Color.Transparent),
                            start = Offset(x - size.width * 0.6f, 0f), end = Offset(x + size.width * 0.6f, size.height),
                        ),
                        blendMode = BlendMode.Screen,
                    )
                }
                Text(
                    "FOIL", Modifier.align(Alignment.BottomEnd).padding((u * 0.07f).dp), color = Color(0xFFFFE066),
                    fontWeight = FontWeight.Black, fontSize = cardSp(u * 0.05f),
                )
            }
            if (count > 1) {
                Box(
                    Modifier.align(Alignment.TopEnd).padding((u * 0.06f).dp).clip(CircleShape).background(Color(0xE6FF8A1F)).padding(horizontal = (u * 0.04f).dp, vertical = (u * 0.01f).dp),
                ) { Text("×$count", color = Color.Black, fontWeight = FontWeight.Black, fontSize = cardSp(u * 0.06f)) }
            }
        }
    }
}

/** A card slot you haven't filled yet: rarity colour and number only, no spoilers. */
@Composable
fun LockedCardView(card: Card, modifier: Modifier = Modifier) {
    val rar = card.rarity.color()
    BoxWithConstraints(modifier.aspectRatio(5f / 7f)) {
        val u = maxWidth.value
        Box(
            Modifier.fillMaxSize().clip(RoundedCornerShape((u * 0.07f).dp)).background(Color(0xFF0B0F1E))
                .border((u * 0.02f).dp, rar.copy(alpha = 0.35f), RoundedCornerShape((u * 0.07f).dp)),
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("?", fontSize = cardSp(u * 0.4f), color = rar.copy(alpha = 0.35f), fontWeight = FontWeight.Black)
                Text("#%03d".format(card.number), fontSize = cardSp(u * 0.075f), color = Color(0xFF6C7699))
                Text(card.rarity.label, fontSize = cardSp(u * 0.06f), color = rar.copy(alpha = 0.55f))
            }
        }
    }
}

/** The back of every card: the white "Play With Taff!" box look. */
@Composable
fun TaffCardBack(modifier: Modifier = Modifier, glow: Color? = null) {
    BoxWithConstraints(modifier.aspectRatio(5f / 7f)) {
        val u = maxWidth.value
        val corner = (u * 0.07f).dp
        Box(
            Modifier.fillMaxSize().shadow((u * 0.03f).dp, RoundedCornerShape(corner)).clip(RoundedCornerShape(corner))
                .background(Color(0xFFF7F8FA)).border((u * 0.03f).dp, glow ?: BoxBlue, RoundedCornerShape(corner)),
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("🦊", fontSize = cardSp(u * 0.2f))
                BoxWord("Play", BoxBlue, u * 0.2f)
                BoxWord("With", BoxInk, u * 0.2f)
                BoxWord("Taff!", BoxRed, u * 0.2f)
                Spacer(Modifier.height((u * 0.04f).dp))
                Row(horizontalArrangement = Arrangement.spacedBy((u * 0.025f).dp)) {
                    Rarity.entries.forEach { Box(Modifier.size((u * 0.06f).dp).clip(CircleShape).background(it.color())) }
                }
            }
        }
    }
}

@Composable
private fun BoxWord(text: String, color: Color, size: Float) {
    Text(
        text, color = color, fontWeight = FontWeight.Black, fontSize = cardSp(size),
        style = TextStyle(shadow = Shadow(Color(0x33000000), Offset(2f, 3f), 4f)),
    )
}

/** The little white 3D-printed box, drawn in the packaging's blue / black / red lettering. */
@Composable
fun PackBox(type: PackType, modifier: Modifier = Modifier, tilt: Pair<Float, Float> = 0f to 0f) {
    BoxWithConstraints(modifier.aspectRatio(1f)) {
        val u = maxWidth.value
        Column(
            Modifier.fillMaxSize().graphicsLayer {
                rotationY = tilt.first * 14f
                rotationX = -tilt.second * 10f
                cameraDistance = 16f * density
            },
        ) {
            // Folded top flap.
            Canvas(Modifier.fillMaxWidth().height((u * 0.14f).dp)) {
                val path = androidx.compose.ui.graphics.Path().apply {
                    moveTo(size.width * 0.06f, size.height); lineTo(size.width * 0.18f, 0f); lineTo(size.width * 0.82f, 0f); lineTo(size.width * 0.94f, size.height); close()
                }
                drawPath(path, Brush.verticalGradient(listOf(Color(0xFFE8EBF0), Color(0xFFD5D9E2))))
            }
            Box(
                Modifier.fillMaxWidth().weight(1f).shadow((u * 0.04f).dp, RoundedCornerShape((u * 0.05f).dp))
                    .clip(RoundedCornerShape((u * 0.05f).dp)).background(Brush.verticalGradient(listOf(Color.White, Color(0xFFEDEFF4)))),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    when (type) {
                        PackType.STANDARD -> {
                            BoxWord("Play", BoxBlue, u * 0.2f); BoxWord("With", BoxInk, u * 0.2f); BoxWord("Taff!", BoxRed, u * 0.2f)
                        }
                        PackType.DELUXE -> {
                            BoxWord("4 Unique", BoxBlue, u * 0.13f); BoxWord("Colors!", BoxBlue, u * 0.13f)
                            Spacer(Modifier.height((u * 0.03f).dp))
                            Rarity.entries.reversed().forEach { Text(it.label.uppercase(), color = BoxInk, fontWeight = FontWeight.Bold, fontSize = cardSp(u * 0.075f)) }
                        }
                        PackType.DAILY -> {
                            BoxWord("Squish With", BoxBlue, u * 0.12f); BoxWord("Taff", BoxRed, u * 0.26f)
                        }
                    }
                }
            }
        }
    }
}

/** Two-sided flip: shows [back] until [showFace], then spins to [face]. */
@Composable
fun FlipCard(showFace: Boolean, modifier: Modifier = Modifier, back: @Composable () -> Unit, face: @Composable () -> Unit) {
    val rot by animateFloatAsState(if (showFace) 180f else 0f, spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessLow), label = "flip")
    Box(modifier.graphicsLayer { rotationY = rot; cameraDistance = 18f * density }) {
        if (rot < 90f) back() else Box(Modifier.graphicsLayer { rotationY = 180f }) { face() }
    }
}
