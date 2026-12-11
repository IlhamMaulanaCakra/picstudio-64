package com.picstudio64.editor.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.picstudio64.editor.model.AdjustmentState
import com.picstudio64.editor.model.BalloonStyle
import com.picstudio64.editor.model.EditorFontStyle
import com.picstudio64.editor.model.EditorSnapshot
import com.picstudio64.editor.model.EffectConfig
import com.picstudio64.editor.model.EffectType
import com.picstudio64.editor.model.LayerBlendMode
import com.picstudio64.editor.model.OverlayLayer
import com.picstudio64.editor.model.StickerLayer
import com.picstudio64.editor.model.TitleLayer
import com.picstudio64.editor.model.TransformState
import com.picstudio64.editor.model.WordBalloonLayer
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream

object DraftManager {

    private const val DIR_NAME = "draft"
    private const val IMG_FILE = "draft_source.png"
    private const val META_FILE = "draft_meta.json"

    private fun draftDir(context: Context): File =
        File(context.filesDir, DIR_NAME).apply { mkdirs() }

    fun hasDraft(context: Context): Boolean {
        val dir = draftDir(context)
        return File(dir, IMG_FILE).exists() && File(dir, META_FILE).exists()
    }

    fun loadDraftThumbnail(context: Context): Bitmap? {
        val f = File(draftDir(context), IMG_FILE)
        if (!f.exists()) return null
        val opts = BitmapFactory.Options().apply { inSampleSize = 4 }
        return BitmapFactory.decodeFile(f.absolutePath, opts)
    }

    fun saveDraft(context: Context, sourceBitmap: Bitmap, snapshot: EditorSnapshot) {
        try {
            val dir = draftDir(context)
            val baseToSave = snapshot.retouchedBitmap ?: sourceBitmap
            FileOutputStream(File(dir, IMG_FILE)).use { out ->
                baseToSave.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            val json = serializeSnapshot(snapshot)
            File(dir, META_FILE).writeText(json.toString())
        } catch (_: Exception) {
            // Ignore draft write errors
        }
    }

    fun loadDraft(context: Context): Pair<Bitmap, EditorSnapshot>? {
        return try {
            val dir = draftDir(context)
            val imgFile = File(dir, IMG_FILE)
            val metaFile = File(dir, META_FILE)
            if (!imgFile.exists() || !metaFile.exists()) return null
            val bmp = BitmapFactory.decodeFile(imgFile.absolutePath) ?: return null
            val snap = deserializeSnapshot(JSONObject(metaFile.readText()))
            bmp to snap
        } catch (_: Exception) {
            null
        }
    }

    fun clearDraft(context: Context) {
        val dir = draftDir(context)
        File(dir, IMG_FILE).delete()
        File(dir, META_FILE).delete()
    }

    fun serializeSnapshot(snap: EditorSnapshot): JSONObject {
        val adj = JSONObject().apply {
            put("brightness", snap.adjustments.brightness.toDouble())
            put("contrast", snap.adjustments.contrast.toDouble())
            put("saturation", snap.adjustments.saturation.toDouble())
            put("warmth", snap.adjustments.warmth.toDouble())
            put("tint", snap.adjustments.tint.toDouble())
            put("hue", snap.adjustments.hue.toDouble())
            put("highlights", snap.adjustments.highlights.toDouble())
            put("shadows", snap.adjustments.shadows.toDouble())
            put("sharpen", snap.adjustments.sharpen.toDouble())
            put("vignette", snap.adjustments.vignette.toDouble())
            put("redGain", snap.adjustments.redGain.toDouble())
            put("greenGain", snap.adjustments.greenGain.toDouble())
            put("blueGain", snap.adjustments.blueGain.toDouble())
            put("invert", snap.adjustments.invert)
            put("grayscale", snap.adjustments.grayscale)
        }

        val eff = JSONObject().apply {
            put("type", snap.effect.type.name)
            put("intensity", snap.effect.intensity.toDouble())
            put("param1", snap.effect.param1.toDouble())
            put("param2", snap.effect.param2.toDouble())
            put("color1", snap.effect.color1)
            put("color2", snap.effect.color2)
            put("invertMask", snap.effect.invertMask)
        }

        val tr = JSONObject().apply {
            put("rotation90", snap.transform.rotation90)
            put("straightenDeg", snap.transform.straightenDeg.toDouble())
            put("flipH", snap.transform.flipH)
            put("flipV", snap.transform.flipV)
            put("cropLeft", snap.transform.cropLeft.toDouble())
            put("cropTop", snap.transform.cropTop.toDouble())
            put("cropRight", snap.transform.cropRight.toDouble())
            put("cropBottom", snap.transform.cropBottom.toDouble())
        }

        val layersArr = JSONArray()
        for (layer in snap.layers) {
            val obj = JSONObject().apply {
                put("id", layer.id)
                put("name", layer.name)
                put("visible", layer.visible)
                put("opacity", layer.opacity.toDouble())
                put("blendMode", layer.blendMode.name)
                put("x", layer.x.toDouble())
                put("y", layer.y.toDouble())
                put("scale", layer.scale.toDouble())
                put("rotation", layer.rotation.toDouble())
            }
            when (layer) {
                is WordBalloonLayer -> {
                    obj.put("kind", "balloon")
                    obj.put("text", layer.text)
                    obj.put("style", layer.style.name)
                    obj.put("tailX", layer.tailX.toDouble())
                    obj.put("tailY", layer.tailY.toDouble())
                    obj.put("fillColor", layer.fillColor)
                    obj.put("strokeColor", layer.strokeColor)
                    obj.put("textColor", layer.textColor)
                    obj.put("fontStyle", layer.fontStyle.name)
                    obj.put("textSize", layer.textSize.toDouble())
                    layersArr.put(obj)
                }
                is TitleLayer -> {
                    obj.put("kind", "title")
                    obj.put("text", layer.text)
                    obj.put("fillColor", layer.fillColor)
                    obj.put("gradientEndColor", layer.gradientEndColor ?: JSONObject.NULL)
                    obj.put("strokeColor", layer.strokeColor)
                    obj.put("strokeWidth", layer.strokeWidth.toDouble())
                    obj.put("curveAmount", layer.curveAmount.toDouble())
                    obj.put("fontStyle", layer.fontStyle.name)
                    obj.put("textSize", layer.textSize.toDouble())
                    layersArr.put(obj)
                }
                is StickerLayer -> {
                    obj.put("kind", "sticker")
                    obj.put("stickerId", layer.stickerId)
                    obj.put("tintColor", layer.tintColor)
                    obj.put("secondaryColor", layer.secondaryColor)
                    layersArr.put(obj)
                }
                else -> Unit
            }
        }

        return JSONObject().apply {
            put("adjustments", adj)
            put("effect", eff)
            put("transform", tr)
            put("layers", layersArr)
        }
    }

    fun deserializeSnapshot(root: JSONObject): EditorSnapshot {
        val adjObj = root.optJSONObject("adjustments")
        val adjustments = if (adjObj != null) {
            AdjustmentState(
                brightness = adjObj.optDouble("brightness", 0.0).toFloat(),
                contrast = adjObj.optDouble("contrast", 1.0).toFloat(),
                saturation = adjObj.optDouble("saturation", 1.0).toFloat(),
                warmth = adjObj.optDouble("warmth", 0.0).toFloat(),
                tint = adjObj.optDouble("tint", 0.0).toFloat(),
                hue = adjObj.optDouble("hue", 0.0).toFloat(),
                highlights = adjObj.optDouble("highlights", 0.0).toFloat(),
                shadows = adjObj.optDouble("shadows", 0.0).toFloat(),
                sharpen = adjObj.optDouble("sharpen", 0.0).toFloat(),
                vignette = adjObj.optDouble("vignette", 0.0).toFloat(),
                redGain = adjObj.optDouble("redGain", 1.0).toFloat(),
                greenGain = adjObj.optDouble("greenGain", 1.0).toFloat(),
                blueGain = adjObj.optDouble("blueGain", 1.0).toFloat(),
                invert = adjObj.optBoolean("invert", false),
                grayscale = adjObj.optBoolean("grayscale", false)
            )
        } else AdjustmentState()

        val effObj = root.optJSONObject("effect")
        val effect = if (effObj != null) {
            EffectConfig(
                type = runCatching { EffectType.valueOf(effObj.optString("type")) }.getOrDefault(EffectType.NONE),
                intensity = effObj.optDouble("intensity", 1.0).toFloat(),
                param1 = effObj.optDouble("param1", 0.5).toFloat(),
                param2 = effObj.optDouble("param2", 0.5).toFloat(),
                color1 = effObj.optInt("color1", 0xFF1D1B4B.toInt()),
                color2 = effObj.optInt("color2", 0xFFFF6B9D.toInt()),
                invertMask = effObj.optBoolean("invertMask", false)
            )
        } else EffectConfig()

        val trObj = root.optJSONObject("transform")
        val transform = if (trObj != null) {
            TransformState(
                rotation90 = trObj.optInt("rotation90", 0),
                straightenDeg = trObj.optDouble("straightenDeg", 0.0).toFloat(),
                flipH = trObj.optBoolean("flipH", false),
                flipV = trObj.optBoolean("flipV", false),
                cropLeft = trObj.optDouble("cropLeft", 0.0).toFloat(),
                cropTop = trObj.optDouble("cropTop", 0.0).toFloat(),
                cropRight = trObj.optDouble("cropRight", 1.0).toFloat(),
                cropBottom = trObj.optDouble("cropBottom", 1.0).toFloat()
            )
        } else TransformState()

        val layers = mutableListOf<OverlayLayer>()
        val arr = root.optJSONArray("layers")
        if (arr != null) {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val kind = o.optString("kind")
                val id = o.optString("id")
                val name = o.optString("name")
                val visible = o.optBoolean("visible", true)
                val opacity = o.optDouble("opacity", 1.0).toFloat()
                val bm = runCatching { LayerBlendMode.valueOf(o.optString("blendMode")) }.getOrDefault(LayerBlendMode.NORMAL)
                val x = o.optDouble("x", 0.5).toFloat()
                val y = o.optDouble("y", 0.5).toFloat()
                val scale = o.optDouble("scale", 1.0).toFloat()
                val rot = o.optDouble("rotation", 0.0).toFloat()

                when (kind) {
                    "balloon" -> layers.add(
                        WordBalloonLayer(
                            id = id, name = name, visible = visible, opacity = opacity, blendMode = bm,
                            x = x, y = y, scale = scale, rotation = rot,
                            text = o.optString("text", "Hello!"),
                            style = runCatching { BalloonStyle.valueOf(o.optString("style")) }.getOrDefault(BalloonStyle.ROUND_SPEECH),
                            tailX = o.optDouble("tailX", 0.55).toFloat(),
                            tailY = o.optDouble("tailY", 0.50).toFloat(),
                            fillColor = o.optInt("fillColor", -1),
                            strokeColor = o.optInt("strokeColor", 0xFF000000.toInt()),
                            textColor = o.optInt("textColor", 0xFF000000.toInt()),
                            fontStyle = runCatching { EditorFontStyle.valueOf(o.optString("fontStyle")) }.getOrDefault(EditorFontStyle.COMIC),
                            textSize = o.optDouble("textSize", 26.0).toFloat()
                        )
                    )
                    "title" -> layers.add(
                        TitleLayer(
                            id = id, name = name, visible = visible, opacity = opacity, blendMode = bm,
                            x = x, y = y, scale = scale, rotation = rot,
                            text = o.optString("text", "TITLE"),
                            fillColor = o.optInt("fillColor", -1),
                            gradientEndColor = if (o.isNull("gradientEndColor")) null else o.optInt("gradientEndColor"),
                            strokeColor = o.optInt("strokeColor", 0xFF0E1014.toInt()),
                            strokeWidth = o.optDouble("strokeWidth", 6.0).toFloat(),
                            curveAmount = o.optDouble("curveAmount", 0.0).toFloat(),
                            fontStyle = runCatching { EditorFontStyle.valueOf(o.optString("fontStyle")) }.getOrDefault(EditorFontStyle.CONDENSED),
                            textSize = o.optDouble("textSize", 46.0).toFloat()
                        )
                    )
                    "sticker" -> layers.add(
                        StickerLayer(
                            id = id, name = name, visible = visible, opacity = opacity, blendMode = bm,
                            x = x, y = y, scale = scale, rotation = rot,
                            stickerId = o.optString("stickerId", "pow"),
                            tintColor = o.optInt("tintColor", 0xFFFFD600.toInt()),
                            secondaryColor = o.optInt("secondaryColor", 0xFFFF3D57.toInt())
                        )
                    )
                }
            }
        }

        return EditorSnapshot(
            adjustments = adjustments,
            effect = effect,
            transform = transform,
            layers = layers
        )
    }
}
