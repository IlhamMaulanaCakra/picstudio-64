package com.picstudio64.editor.model

import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.RectF
import java.util.UUID

enum class EditorTool(val label: String) {
    ADJUST("Adjust"),
    EFFECTS("Effects"),
    RETOUCH("Retouch"),
    MOSAIC("Mosaic"),
    BALLOON("Balloon"),
    TITLE("Title"),
    STICKERS("Stickers"),
    PAINT("Paint"),
    WARP("Warp"),
    CROP("Crop"),
    LAYERS("Layers")
}

enum class RetouchMode(val label: String) {
    SMART_ERASE("AI Erase"),
    SPOT_HEAL("Spot Heal"),
    RED_EYE("Red-Eye"),
    CLONE_STAMP("Clone")
}

enum class MosaicStyle(val label: String) {
    PIXELATE("Pixelate"),
    BLUR("Privacy Blur"),
    BLACK_BAR("Black Bar")
}

data class MosaicStroke(
    val id: String = UUID.randomUUID().toString(),
    val points: List<NormalizedPoint>,
    val style: MosaicStyle = MosaicStyle.PIXELATE,
    val brushSize: Float = 0.045f,
    val blockSize: Float = 0.5f
)

data class AdjustmentState(
    val brightness: Float = 0f,     // -1f..1f
    val contrast: Float = 1f,       // 0f..2f
    val saturation: Float = 1f,     // 0f..2f
    val warmth: Float = 0f,         // -1f..1f
    val tint: Float = 0f,           // -1f..1f
    val hue: Float = 0f,            // -180f..180f
    val highlights: Float = 0f,     // -1f..1f
    val shadows: Float = 0f,        // -1f..1f
    val sharpen: Float = 0f,        // 0f..1f
    val vignette: Float = 0f,       // 0f..1f
    val redGain: Float = 1f,        // 0f..2f
    val greenGain: Float = 1f,      // 0f..2f
    val blueGain: Float = 1f,       // 0f..2f
    val invert: Boolean = false,
    val grayscale: Boolean = false
) {
    val isIdentity: Boolean
        get() = brightness == 0f &&
            contrast == 1f &&
            saturation == 1f &&
            warmth == 0f &&
            tint == 0f &&
            hue == 0f &&
            highlights == 0f &&
            shadows == 0f &&
            sharpen == 0f &&
            vignette == 0f &&
            redGain == 1f &&
            greenGain == 1f &&
            blueGain == 1f &&
            !invert &&
            !grayscale
}

enum class EffectCategory(val title: String) {
    PRESETS("Presets"),
    ARTISTIC("Artistic"),
    STYLIZE("Stylize")
}

enum class EffectType(
    val displayName: String,
    val category: EffectCategory,
    val hasParam1: Boolean = false,
    val param1Label: String = "Param",
    val hasColors: Boolean = false
) {
    NONE("Original", EffectCategory.PRESETS),
    VINTAGE("Vintage", EffectCategory.PRESETS),
    POP_COLOR("Pop Color", EffectCategory.PRESETS),
    CROSS_PROCESS("Cross Process", EffectCategory.PRESETS),
    LOMO("Lomo", EffectCategory.PRESETS),
    DUOTONE("Duotone", EffectCategory.PRESETS, hasColors = true),
    NOIR("Noir", EffectCategory.PRESETS),
    CYBERPUNK("Cyberpunk", EffectCategory.PRESETS),
    WARM_FILM("Warm Film", EffectCategory.PRESETS),
    COOL_CINEMA("Cool Cinema", EffectCategory.PRESETS),

    PIXELATE("Pixelate", EffectCategory.ARTISTIC, hasParam1 = true, param1Label = "Block Size"),
    POSTERIZE("Posterize", EffectCategory.ARTISTIC, hasParam1 = true, param1Label = "Levels"),
    SOLARIZE("Solarize", EffectCategory.ARTISTIC, hasParam1 = true, param1Label = "Threshold"),
    EMBOSS("Emboss", EffectCategory.ARTISTIC),
    SKETCH("Pencil Sketch", EffectCategory.ARTISTIC),
    HALFTONE("Comic Halftone", EffectCategory.ARTISTIC, hasParam1 = true, param1Label = "Dot Size"),

    GAUSSIAN_BLUR("Soft Blur", EffectCategory.STYLIZE, hasParam1 = true, param1Label = "Radius"),
    TILT_SHIFT("Tilt-Shift", EffectCategory.STYLIZE, hasParam1 = true, param1Label = "Band Size"),
    GLITCH_RGB("RGB Glitch", EffectCategory.STYLIZE, hasParam1 = true, param1Label = "Shift"),
    KALEIDOSCOPE("Kaleidoscope", EffectCategory.STYLIZE),
    SPOTLIGHT("Spotlight", EffectCategory.STYLIZE, hasParam1 = true, param1Label = "Spot Size"),
    COLOR_SPLASH("Color Splash", EffectCategory.STYLIZE, hasParam1 = true, param1Label = "Target Hue")
}

data class EffectConfig(
    val type: EffectType = EffectType.NONE,
    val intensity: Float = 1f,
    val param1: Float = 0.5f,
    val param2: Float = 0.5f,
    val color1: Int = Color.parseColor("#1D1B4B"),
    val color2: Int = Color.parseColor("#FF6B9D"),
    val maskStrokes: List<EraseStroke> = emptyList(),
    val invertMask: Boolean = false
)

data class TransformState(
    val rotation90: Int = 0, // 0, 90, 180, 270
    val straightenDeg: Float = 0f,
    val flipH: Boolean = false,
    val flipV: Boolean = false,
    val cropLeft: Float = 0f,
    val cropTop: Float = 0f,
    val cropRight: Float = 1f,
    val cropBottom: Float = 1f
) {
    val isIdentity: Boolean
        get() = rotation90 == 0 &&
            straightenDeg == 0f &&
            !flipH &&
            !flipV &&
            cropLeft <= 0.001f &&
            cropTop <= 0.001f &&
            cropRight >= 0.999f &&
            cropBottom >= 0.999f

    fun cropRectF(): RectF = RectF(cropLeft, cropTop, cropRight, cropBottom)
}

enum class WarpMode(val label: String) {
    PUSH("Push"),
    BLOAT("Bloat"),
    PINCH("Pinch"),
    SWIRL("Swirl")
}

data class WarpMesh(
    val cols: Int = 24,
    val rows: Int = 24,
    val verts: FloatArray = createIdentityMesh(24, 24)
) {
    val isIdentity: Boolean
        get() {
            val id = createIdentityMesh(cols, rows)
            for (i in verts.indices) {
                if (kotlin.math.abs(verts[i] - id[i]) > 0.0005f) return false
            }
            return true
        }

    fun copyMesh(): WarpMesh = WarpMesh(cols, rows, verts.copyOf())

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is WarpMesh) return false
        return cols == other.cols && rows == other.rows && verts.contentEquals(other.verts)
    }

    override fun hashCode(): Int = 31 * (31 * cols + rows) + verts.contentHashCode()

    companion object {
        fun createIdentityMesh(cols: Int, rows: Int): FloatArray {
            val count = (cols + 1) * (rows + 1) * 2
            val out = FloatArray(count)
            var idx = 0
            for (r in 0..rows) {
                val y = r.toFloat() / rows
                for (c in 0..cols) {
                    val x = c.toFloat() / cols
                    out[idx++] = x
                    out[idx++] = y
                }
            }
            return out
        }
    }
}

enum class LayerBlendMode(val label: String) {
    NORMAL("Normal"),
    MULTIPLY("Multiply"),
    SCREEN("Screen"),
    OVERLAY("Overlay"),
    DARKEN("Darken"),
    LIGHTEN("Lighten"),
    ADD("Add")
}

enum class EditorFontStyle(val label: String) {
    SANS_BOLD("Bold Sans"),
    COMIC("Comic"),
    SERIF("Classic Serif"),
    MONO("Mono"),
    CONDENSED("Impact")
}

enum class BalloonStyle(val label: String) {
    ROUND_SPEECH("Speech"),
    CLOUD_THOUGHT("Thought"),
    JAGGED_SHOUT("Shout"),
    ROUNDED_RECT("Box"),
    CAPTION_BOX("Caption"),
    WHISPER_DASHED("Whisper")
}

enum class StickerCategory(val label: String) {
    COMIC("Comic & Pop"),
    SHAPES("Shapes & Frames"),
    PROPS("Fun & Props"),
    EMOJI("Emoji")
}

data class StickerSpec(
    val id: String,
    val label: String,
    val category: StickerCategory,
    val defaultPrimary: Int,
    val defaultSecondary: Int
)

data class NormalizedPoint(val x: Float, val y: Float)

data class EraseStroke(
    val points: List<NormalizedPoint>,
    val radius: Float
)

sealed class OverlayLayer {
    abstract val id: String
    abstract val name: String
    abstract val visible: Boolean
    abstract val locked: Boolean
    abstract val opacity: Float
    abstract val blendMode: LayerBlendMode
    abstract val x: Float // normalized 0..1
    abstract val y: Float // normalized 0..1
    abstract val scale: Float
    abstract val rotation: Float
    abstract val flipH: Boolean
    abstract val flipV: Boolean

    fun withCommon(
        name: String = this.name,
        visible: Boolean = this.visible,
        locked: Boolean = this.locked,
        opacity: Float = this.opacity,
        blendMode: LayerBlendMode = this.blendMode,
        x: Float = this.x,
        y: Float = this.y,
        scale: Float = this.scale,
        rotation: Float = this.rotation,
        flipH: Boolean = this.flipH,
        flipV: Boolean = this.flipV
    ): OverlayLayer = when (this) {
        is WordBalloonLayer -> copy(
            name = name, visible = visible, locked = locked, opacity = opacity,
            blendMode = blendMode, x = x, y = y, scale = scale, rotation = rotation,
            flipH = flipH, flipV = flipV
        )
        is TitleLayer -> copy(
            name = name, visible = visible, locked = locked, opacity = opacity,
            blendMode = blendMode, x = x, y = y, scale = scale, rotation = rotation,
            flipH = flipH, flipV = flipV
        )
        is StickerLayer -> copy(
            name = name, visible = visible, locked = locked, opacity = opacity,
            blendMode = blendMode, x = x, y = y, scale = scale, rotation = rotation,
            flipH = flipH, flipV = flipV
        )
        is ImageOverlayLayer -> copy(
            name = name, visible = visible, locked = locked, opacity = opacity,
            blendMode = blendMode, x = x, y = y, scale = scale, rotation = rotation,
            flipH = flipH, flipV = flipV
        )
    }

    fun duplicateWithNewId(): OverlayLayer {
        val newId = UUID.randomUUID().toString()
        val nx = (x + 0.05f).coerceIn(0.05f, 0.95f)
        val ny = (y + 0.05f).coerceIn(0.05f, 0.95f)
        return when (this) {
            is WordBalloonLayer -> copy(
                id = newId,
                name = "$name Copy",
                x = nx,
                y = ny,
                tailX = (tailX + 0.05f).coerceIn(0f, 1f),
                tailY = (tailY + 0.05f).coerceIn(0f, 1f)
            )
            is TitleLayer -> copy(id = newId, name = "$name Copy", x = nx, y = ny)
            is StickerLayer -> copy(id = newId, name = "$name Copy", x = nx, y = ny)
            is ImageOverlayLayer -> copy(id = newId, name = "$name Copy", x = nx, y = ny)
        }
    }
}

data class WordBalloonLayer(
    override val id: String = UUID.randomUUID().toString(),
    override val name: String = "Speech Balloon",
    override val visible: Boolean = true,
    override val locked: Boolean = false,
    override val opacity: Float = 1f,
    override val blendMode: LayerBlendMode = LayerBlendMode.NORMAL,
    override val x: Float = 0.5f,
    override val y: Float = 0.32f,
    override val scale: Float = 1f,
    override val rotation: Float = 0f,
    override val flipH: Boolean = false,
    override val flipV: Boolean = false,
    val text: String = "Hello!",
    val style: BalloonStyle = BalloonStyle.ROUND_SPEECH,
    val tailX: Float = 0.55f,
    val tailY: Float = 0.50f,
    val fillColor: Int = Color.WHITE,
    val strokeColor: Int = Color.BLACK,
    val strokeWidth: Float = 4f,
    val textColor: Int = Color.BLACK,
    val fontStyle: EditorFontStyle = EditorFontStyle.COMIC,
    val textSize: Float = 26f,
    val shadowEnabled: Boolean = true
) : OverlayLayer()

data class TitleLayer(
    override val id: String = UUID.randomUUID().toString(),
    override val name: String = "Title",
    override val visible: Boolean = true,
    override val locked: Boolean = false,
    override val opacity: Float = 1f,
    override val blendMode: LayerBlendMode = LayerBlendMode.NORMAL,
    override val x: Float = 0.5f,
    override val y: Float = 0.25f,
    override val scale: Float = 1f,
    override val rotation: Float = 0f,
    override val flipH: Boolean = false,
    override val flipV: Boolean = false,
    val text: String = "PICSTUDIO 64",
    val fillColor: Int = Color.parseColor("#FFFFFF"),
    val gradientEndColor: Int? = Color.parseColor("#00D4FF"),
    val strokeColor: Int = Color.parseColor("#0E1014"),
    val strokeWidth: Float = 6f,
    val shadowColor: Int = Color.argb(180, 0, 0, 0),
    val shadowRadius: Float = 10f,
    val bgPillColor: Int? = null,
    val curveAmount: Float = 0f, // -1f..1f
    val fontStyle: EditorFontStyle = EditorFontStyle.CONDENSED,
    val textSize: Float = 46f,
    val letterSpacing: Float = 0.04f
) : OverlayLayer()

data class StickerLayer(
    override val id: String = UUID.randomUUID().toString(),
    override val name: String = "Sticker",
    override val visible: Boolean = true,
    override val locked: Boolean = false,
    override val opacity: Float = 1f,
    override val blendMode: LayerBlendMode = LayerBlendMode.NORMAL,
    override val x: Float = 0.5f,
    override val y: Float = 0.5f,
    override val scale: Float = 1f,
    override val rotation: Float = 0f,
    override val flipH: Boolean = false,
    override val flipV: Boolean = false,
    val stickerId: String = "pow",
    val tintColor: Int = Color.parseColor("#FFD600"),
    val secondaryColor: Int = Color.parseColor("#FF3D57")
) : OverlayLayer()

data class ImageOverlayLayer(
    override val id: String = UUID.randomUUID().toString(),
    override val name: String = "Inserted Image",
    override val visible: Boolean = true,
    override val locked: Boolean = false,
    override val opacity: Float = 1f,
    override val blendMode: LayerBlendMode = LayerBlendMode.NORMAL,
    override val x: Float = 0.5f,
    override val y: Float = 0.5f,
    override val scale: Float = 0.5f,
    override val rotation: Float = 0f,
    override val flipH: Boolean = false,
    override val flipV: Boolean = false,
    val bitmap: Bitmap,
    val eraseStrokes: List<EraseStroke> = emptyList()
) : OverlayLayer()

enum class BrushType(val label: String) {
    NORMAL("Pen"),
    AIRBRUSH("Airbrush"),
    NEON("Neon"),
    HIGHLIGHTER("Marker"),
    MOSAIC_CENSOR("Mosaic"),
    ERASER("Eraser")
}

data class PaintStroke(
    val id: String = UUID.randomUUID().toString(),
    val points: List<NormalizedPoint>,
    val brushType: BrushType,
    val color: Int,
    val strokeWidth: Float, // normalized to min(width, height) * 0.001..0.08
    val opacity: Float
)

data class EditorSnapshot(
    val adjustments: AdjustmentState = AdjustmentState(),
    val effect: EffectConfig = EffectConfig(),
    val transform: TransformState = TransformState(),
    val warpMesh: WarpMesh = WarpMesh(),
    val retouchedBitmap: Bitmap? = null,
    val mosaicStrokes: List<MosaicStroke> = emptyList(),
    val layers: List<OverlayLayer> = emptyList(),
    val paintStrokes: List<PaintStroke> = emptyList()
)

enum class ExportFormat(val label: String, val extension: String, val mimeType: String) {
    PNG("PNG (Lossless)", "png", "image/png"),
    JPEG("JPEG", "jpg", "image/jpeg"),
    WEBP("WebP", "webp", "image/webp")
}

enum class BlankCanvasBg(val label: String) {
    WHITE("White"),
    DARK("Studio Dark"),
    TRANSPARENT("Transparent"),
    GRADIENT_PURPLE("Neon Gradient")
}
