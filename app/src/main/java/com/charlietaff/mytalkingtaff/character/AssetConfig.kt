package com.charlietaff.mytalkingtaff.character

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.BitmapFactory
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import org.json.JSONArray
import org.json.JSONObject

enum class CharacterState { IDLE, TALKING, CELEBRATING, HACKER_SMUG, THINKING, ANNOYED, HYPED }

enum class Facing { FRONT, LEFT, RIGHT, TOP }

data class Pt(val x: Float, val y: Float)

/** Where the face features sit in a render, as 0..1 fractions of the image. */
data class RenderAnchors(
    val facing: Facing = Facing.FRONT,
    val eyeL: Pt? = null,
    val eyeR: Pt? = null,
    val eyeSize: Float = 0.05f,
    val mouth: Pt? = null,
    val headTop: Pt = Pt(0.5f, 0.02f),
    val neck: Pt = Pt(0.5f, 0.53f),
    val faceW: Float = 0.29f,
) {
    /** Approximate head centre, used for hoods and auras. */
    val headCenter: Pt get() = Pt(headTop.x, (headTop.y + (mouth?.y ?: (neck.y - 0.12f))) / 2f + 0.03f)
}

/**
 * Procedural "look" applied on top of whatever render a state resolves to. When a state
 * has no dedicated render, these effects are what make it read as a different pose.
 */
data class StateLook(
    val tint: Color? = null,
    val tintStrength: Float = 0f,
    val saturation: Float = 1f,
    val scale: Float = 1f,
    val tiltDeg: Float = 0f,
    val bobHz: Float = 0.35f,
    val bobAmp: Float = 0.010f,
    val jump: Float = 0f,
    val slide: Float = 0f,
    val shake: Float = 0f,
    val glitch: Float = 0f,
    val scanlines: Boolean = false,
    val aura: Color? = null,
)

/** One resolved frame: the bitmap to draw, its anchors, and whether it is a dedicated render. */
data class ResolvedRender(val name: String, val bitmap: ImageBitmap, val anchors: RenderAnchors, val dedicated: Boolean)

/**
 * Asset config + fallback system.
 *
 * Lookup order for a state, e.g. CELEBRATING:
 *  1. a render literally named `taff_celebrating` (drawable or assets/renders/taff_celebrating.png),
 *  2. the render list for the state in assets/taff_renders.json,
 *  3. the built-in defaults below,
 *  4. the base render.
 * Dropping new renders in therefore needs no code changes; unknown renders get front-facing anchors.
 */
class TaffAssets(
    private val context: Context,
    private val manifestName: String = "taff_renders.json",
    private val prefix: String = "taff_",
    builtIns: Boolean = true,
) {
    private val bitmaps = HashMap<String, ImageBitmap?>()
    private val anchors = HashMap<String, RenderAnchors>()
    private val stateRenders = HashMap<CharacterState, List<String>>()
    var base: String = "${prefix}front"; private set
    var turntable: List<String> = if (builtIns) listOf("taff_front", "taff_three_quarter", "taff_profile_right", "taff_profile_left") else listOf("${prefix}front"); private set
    var airborne: String = if (builtIns) "taff_top" else "${prefix}front"; private set

    init {
        if (builtIns) {
            anchors.putAll(DEFAULT_ANCHORS)
            stateRenders.putAll(DEFAULT_STATE_RENDERS)
        }
        loadManifest()
    }

    private fun loadManifest() {
        val json = try {
            context.assets.open(manifestName).bufferedReader().use { it.readText() }
        } catch (_: Exception) {
            return // No manifest: built-in defaults cover the shipped renders.
        }
        try {
            val root = JSONObject(json)
            base = root.optString("base", base)
            airborne = root.optString("airborne", airborne)
            root.optJSONArray("turntable")?.let { arr -> turntable = arr.strings() }
            root.optJSONObject("renders")?.let { renders ->
                for (name in renders.keys()) anchors[name] = parseAnchors(renders.getJSONObject(name))
            }
            root.optJSONObject("states")?.let { states ->
                for (key in states.keys()) {
                    val state = CharacterState.entries.firstOrNull { it.name == key } ?: continue
                    states.getJSONObject(key).optJSONArray("renders")?.let { stateRenders[state] = it.strings() }
                }
            }
        } catch (_: Exception) {
            // A malformed manifest must never crash the game; keep the defaults.
        }
    }

    private fun JSONArray.strings(): List<String> = (0 until length()).map { getString(it) }

    private fun parseAnchors(o: JSONObject): RenderAnchors {
        fun pt(key: String): Pt? = o.optJSONArray(key)?.let { Pt(it.getDouble(0).toFloat(), it.getDouble(1).toFloat()) }
        val d = RenderAnchors()
        return RenderAnchors(
            facing = when (o.optString("facing", "front")) {
                "left" -> Facing.LEFT
                "right" -> Facing.RIGHT
                "top" -> Facing.TOP
                else -> Facing.FRONT
            },
            eyeL = pt("eyeL"),
            eyeR = pt("eyeR"),
            eyeSize = o.optDouble("eyeSize", d.eyeSize.toDouble()).toFloat(),
            mouth = pt("mouth"),
            headTop = pt("headTop") ?: d.headTop,
            neck = pt("neck") ?: d.neck,
            faceW = o.optDouble("faceW", d.faceW.toDouble()).toFloat(),
        )
    }

    @SuppressLint("DiscouragedApi") // Name-based lookup is the point: new renders need no code.
    fun bitmap(name: String): ImageBitmap? = bitmaps.getOrPut(name) {
        val fromAssets = try {
            context.assets.open("renders/$name.png").use { BitmapFactory.decodeStream(it) }
        } catch (_: Exception) {
            null
        }
        val bmp = fromAssets ?: run {
            val id = context.resources.getIdentifier(name, "drawable", context.packageName)
            if (id != 0) BitmapFactory.decodeResource(context.resources, id, BitmapFactory.Options().apply { inScaled = false }) else null
        }
        bmp?.asImageBitmap()
    }

    fun anchorsFor(name: String): RenderAnchors = anchors[name] ?: anchors[base] ?: RenderAnchors()

    fun resolve(name: String): ResolvedRender? = bitmap(name)?.let { ResolvedRender(name, it, anchorsFor(name), dedicated = false) }

    fun resolveState(state: CharacterState): ResolvedRender {
        val dedicatedName = prefix + state.name.lowercase()
        bitmap(dedicatedName)?.let { return ResolvedRender(dedicatedName, it, anchorsFor(dedicatedName), dedicated = true) }
        for (n in stateRenders[state].orEmpty()) resolve(n)?.let { return it }
        return resolve(base) ?: error("Base render '$base' is missing from res/drawable-nodpi")
    }

    fun turntableFrames(): List<ResolvedRender> = turntable.mapNotNull { resolve(it) }.ifEmpty { listOfNotNull(resolve(base)) }

    companion object {
        val LOOKS: Map<CharacterState, StateLook> = mapOf(
            CharacterState.IDLE to StateLook(),
            CharacterState.TALKING to StateLook(bobHz = 0.5f, bobAmp = 0.012f),
            CharacterState.CELEBRATING to StateLook(
                saturation = 1.25f, scale = 1.04f, tiltDeg = 8f, bobHz = 2.2f, jump = 0.06f, slide = 0.05f,
                aura = Color(0xFF2E6BFF),
            ),
            CharacterState.HACKER_SMUG to StateLook(
                tint = Color(0xFF00FF88), tintStrength = 0.22f, tiltDeg = -4f, bobHz = 0.3f,
                glitch = 0.35f, scanlines = true, aura = Color(0xFF00FF66),
            ),
            CharacterState.THINKING to StateLook(tiltDeg = -6f, bobHz = 0.2f, bobAmp = 0.006f, saturation = 0.9f),
            CharacterState.ANNOYED to StateLook(
                tint = Color(0xFFFF3030), tintStrength = 0.18f, tiltDeg = 3f, shake = 1f, bobHz = 0.6f,
            ),
            CharacterState.HYPED to StateLook(
                saturation = 1.35f, scale = 1.06f, bobHz = 2.8f, bobAmp = 0.02f, shake = 0.3f,
                aura = Color(0xFFFFC400),
            ),
        )

        val DEFAULT_ANCHORS = mapOf(
            "taff_front" to RenderAnchors(Facing.FRONT, Pt(0.413f, 0.257f), Pt(0.533f, 0.257f), 0.05f, Pt(0.47f, 0.39f), Pt(0.47f, 0.02f), Pt(0.47f, 0.53f), 0.29f),
            "taff_three_quarter" to RenderAnchors(Facing.RIGHT, Pt(0.516f, 0.264f), Pt(0.638f, 0.262f), 0.045f, Pt(0.565f, 0.377f), Pt(0.56f, 0f), Pt(0.55f, 0.52f), 0.25f),
            "taff_profile_right" to RenderAnchors(Facing.RIGHT, Pt(0.82f, 0.232f), null, 0.04f, Pt(0.81f, 0.355f), Pt(0.62f, 0f), Pt(0.70f, 0.52f), 0.30f),
            "taff_profile_left" to RenderAnchors(Facing.LEFT, Pt(0.18f, 0.24f), null, 0.055f, Pt(0.09f, 0.36f), Pt(0.40f, 0f), Pt(0.35f, 0.52f), 0.40f),
            "taff_top" to RenderAnchors(Facing.TOP, null, null, 0f, null, Pt(0.55f, 0.45f), Pt(0.55f, 0.6f), 0.5f),
        )

        val DEFAULT_STATE_RENDERS = mapOf(
            CharacterState.IDLE to listOf("taff_front"),
            CharacterState.TALKING to listOf("taff_front"),
            CharacterState.CELEBRATING to listOf("taff_three_quarter", "taff_front"),
            CharacterState.HACKER_SMUG to listOf("taff_three_quarter", "taff_front"),
            CharacterState.THINKING to listOf("taff_profile_right", "taff_front"),
            CharacterState.ANNOYED to listOf("taff_profile_left", "taff_front"),
            CharacterState.HYPED to listOf("taff_front"),
        )
    }
}
