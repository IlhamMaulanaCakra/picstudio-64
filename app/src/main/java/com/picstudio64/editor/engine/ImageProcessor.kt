package com.picstudio64.editor.engine

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.Shader
import com.picstudio64.editor.model.AdjustmentState
import com.picstudio64.editor.model.EffectConfig
import com.picstudio64.editor.model.EffectType
import com.picstudio64.editor.model.TransformState
import com.picstudio64.editor.model.WarpMesh
import com.picstudio64.editor.model.WarpMode
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

object ImageProcessor {

    fun renderBasePipeline(
        source: Bitmap,
        transform: TransformState,
        warpMesh: WarpMesh,
        adjustments: AdjustmentState,
        effect: EffectConfig
    ): Bitmap {
        var current = applyTransform(source, transform)
        if (!warpMesh.isIdentity) {
            val warped = applyWarpMesh(current, warpMesh)
            if (current !== source) current.recycle()
            current = warped
        }
        if (!adjustments.isIdentity) {
            val adjusted = applyAdjustments(current, adjustments)
            if (current !== source) current.recycle()
            current = adjusted
        }
        if (effect.type != EffectType.NONE && effect.intensity > 0.001f) {
            val effected = applyEffect(current, effect)
            if (current !== source) current.recycle()
            current = effected
        }
        return if (current === source) {
            source.copy(Bitmap.Config.ARGB_8888, false)
        } else {
            current
        }
    }

    fun applyTransform(source: Bitmap, transform: TransformState): Bitmap {
        if (transform.isIdentity) return source

        // 1. Crop normalized rect
        val l = (transform.cropLeft.coerceIn(0f, 0.98f) * source.width).roundToInt()
        val t = (transform.cropTop.coerceIn(0f, 0.98f) * source.height).roundToInt()
        val r = (transform.cropRight.coerceIn(0.02f, 1f) * source.width).roundToInt().coerceAtLeast(l + 1)
        val b = (transform.cropBottom.coerceIn(0.02f, 1f) * source.height).roundToInt().coerceAtLeast(t + 1)
        val cropped = Bitmap.createBitmap(source, l, t, r - l, b - t)

        // 2. Rotate90 + Flip + Straighten
        val matrix = Matrix()
        val sx = if (transform.flipH) -1f else 1f
        val sy = if (transform.flipV) -1f else 1f
        if (sx != 1f || sy != 1f) {
            matrix.postScale(sx, sy)
        }
        if (transform.rotation90 != 0) {
            matrix.postRotate(transform.rotation90.toFloat())
        }
        if (abs(transform.straightenDeg) > 0.05f) {
            // Zoom slightly so straighten corners don't leave black triangles
            val rad = Math.toRadians(abs(transform.straightenDeg).toDouble())
            val boost = (cos(rad) + sin(rad)).toFloat()
            matrix.postRotate(transform.straightenDeg)
            matrix.postScale(boost, boost)
        }

        if (matrix.isIdentity) return cropped

        val transformed = Bitmap.createBitmap(cropped, 0, 0, cropped.width, cropped.height, matrix, true)
        if (transformed !== cropped) cropped.recycle()

        // If straightened, center-crop back to proportional aspect to avoid blank corners
        if (abs(transform.straightenDeg) > 0.05f) {
            val cw = cropped.width.coerceAtMost(transformed.width)
            val ch = cropped.height.coerceAtMost(transformed.height)
            val x0 = ((transformed.width - cw) / 2).coerceAtLeast(0)
            val y0 = ((transformed.height - ch) / 2).coerceAtLeast(0)
            val clean = Bitmap.createBitmap(transformed, x0, y0, cw, ch)
            transformed.recycle()
            return clean
        }
        return transformed
    }

    fun applyWarpMesh(source: Bitmap, mesh: WarpMesh): Bitmap {
        val out = Bitmap.createBitmap(source.width, source.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val scaledVerts = FloatArray(mesh.verts.size)
        val w = source.width.toFloat()
        val h = source.height.toFloat()
        var i = 0
        while (i < mesh.verts.size) {
            scaledVerts[i] = mesh.verts[i] * w
            scaledVerts[i + 1] = mesh.verts[i + 1] * h
            i += 2
        }
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        canvas.drawBitmapMesh(source, mesh.cols, mesh.rows, scaledVerts, 0, null, 0, paint)
        return out
    }

    fun deformWarpMesh(
        mesh: WarpMesh,
        mode: WarpMode,
        cx: Float,
        cy: Float,
        prevX: Float,
        prevY: Float,
        radius: Float,
        strength: Float
    ): WarpMesh {
        val verts = mesh.verts.copyOf()
        val r = radius.coerceIn(0.05f, 0.5f)
        val s = strength.coerceIn(0.05f, 1f)
        val dxMove = cx - prevX
        val dyMove = cy - prevY

        var i = 0
        while (i < verts.size) {
            val vx = verts[i]
            val vy = verts[i + 1]
            // Keep outer border pinned so edges stay clean
            if (vx <= 0.001f || vx >= 0.999f || vy <= 0.001f || vy >= 0.999f) {
                i += 2
                continue
            }
            val dx = vx - cx
            val dy = vy - cy
            val dist = hypot(dx, dy)
            if (dist < r) {
                val falloff = ((1f - dist / r).pow(2f))
                when (mode) {
                    WarpMode.PUSH -> {
                        verts[i] = (vx + dxMove * falloff * (0.4f + s * 0.9f)).coerceIn(0.002f, 0.998f)
                        verts[i + 1] = (vy + dyMove * falloff * (0.4f + s * 0.9f)).coerceIn(0.002f, 0.998f)
                    }
                    WarpMode.BLOAT -> {
                        val factor = falloff * s * 0.08f
                        verts[i] = (vx + dx * factor).coerceIn(0.002f, 0.998f)
                        verts[i + 1] = (vy + dy * factor).coerceIn(0.002f, 0.998f)
                    }
                    WarpMode.PINCH -> {
                        val factor = falloff * s * 0.08f
                        verts[i] = (vx - dx * factor).coerceIn(0.002f, 0.998f)
                        verts[i + 1] = (vy - dy * factor).coerceIn(0.002f, 0.998f)
                    }
                    WarpMode.SWIRL -> {
                        val angle = falloff * s * 0.28f
                        val cosA = cos(angle)
                        val sinA = sin(angle)
                        val nx = cx + (dx * cosA - dy * sinA)
                        val ny = cy + (dx * sinA + dy * cosA)
                        verts[i] = nx.coerceIn(0.002f, 0.998f)
                        verts[i + 1] = ny.coerceIn(0.002f, 0.998f)
                    }
                }
            }
            i += 2
        }
        return WarpMesh(mesh.cols, mesh.rows, verts)
    }

    fun applyAdjustments(source: Bitmap, adj: AdjustmentState): Bitmap {
        val out = Bitmap.createBitmap(source.width, source.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)

        val cm = ColorMatrix()

        if (adj.grayscale) {
            cm.setSaturation(0f)
        } else if (adj.saturation != 1f) {
            cm.setSaturation(adj.saturation)
        }

        if (abs(adj.hue) > 0.5f) {
            val hueCm = buildHueMatrix(adj.hue)
            cm.postConcat(hueCm)
        }

        // Contrast + Brightness + RGB Gains + Warmth + Tint
        val c = adj.contrast
        val b = adj.brightness * 255f
        val translate = (-0.5f * c + 0.5f) * 255f + b
        val rScale = c * adj.redGain * (1f + adj.warmth * 0.18f)
        val gScale = c * adj.greenGain * (1f - adj.tint * 0.14f)
        val bScale = c * adj.blueGain * (1f - adj.warmth * 0.18f + adj.tint * 0.12f)

        val scaleCm = ColorMatrix(
            floatArrayOf(
                rScale, 0f, 0f, 0f, translate,
                0f, gScale, 0f, 0f, translate,
                0f, 0f, bScale, 0f, translate,
                0f, 0f, 0f, 1f, 0f
            )
        )
        cm.postConcat(scaleCm)

        if (adj.invert) {
            val invCm = ColorMatrix(
                floatArrayOf(
                    -1f, 0f, 0f, 0f, 255f,
                    0f, -1f, 0f, 0f, 255f,
                    0f, 0f, -1f, 0f, 255f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
            cm.postConcat(invCm)
        }

        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(cm)
        }
        canvas.drawBitmap(source, 0f, 0f, paint)

        // Pixel-level passes for Highlights/Shadows & Sharpen
        if (abs(adj.highlights) > 0.01f || abs(adj.shadows) > 0.01f) {
            applyHighlightsShadowsInPlace(out, adj.highlights, adj.shadows)
        }
        if (adj.sharpen > 0.02f) {
            val sharpened = applySharpen(out, adj.sharpen)
            out.recycle()
            if (adj.vignette > 0.01f) {
                applyVignetteInPlace(sharpened, adj.vignette)
            }
            return sharpened
        }
        if (adj.vignette > 0.01f) {
            applyVignetteInPlace(out, adj.vignette)
        }
        return out
    }

    private fun buildHueMatrix(degrees: Float): ColorMatrix {
        val rad = (degrees * PI / 180.0).toFloat()
        val cosA = cos(rad)
        val sinA = sin(rad)
        val lumR = 0.213f
        val lumG = 0.715f
        val lumB = 0.072f
        return ColorMatrix(
            floatArrayOf(
                lumR + cosA * (1 - lumR) + sinA * (-lumR), lumG + cosA * (-lumG) + sinA * (-lumG), lumB + cosA * (-lumB) + sinA * (1 - lumB), 0f, 0f,
                lumR + cosA * (-lumR) + sinA * 0.143f, lumG + cosA * (1 - lumG) + sinA * 0.14f, lumB + cosA * (-lumB) + sinA * (-0.283f), 0f, 0f,
                lumR + cosA * (-lumR) + sinA * (-(1 - lumR)), lumG + cosA * (-lumG) + sinA * lumG, lumB + cosA * (1 - lumB) + sinA * lumB, 0f, 0f,
                0f, 0f, 0f, 1f, 0f
            )
        )
    }

    private fun applyHighlightsShadowsInPlace(bmp: Bitmap, highlights: Float, shadows: Float) {
        val w = bmp.width
        val h = bmp.height
        val pixels = IntArray(w * h)
        bmp.getPixels(pixels, 0, w, 0, 0, w, h)
        for (i in pixels.indices) {
            val p = pixels[i]
            val a = (p ushr 24) and 0xFF
            var r = (p ushr 16) and 0xFF
            var g = (p ushr 8) and 0xFF
            var b = p and 0xFF
            val lum = (0.299f * r + 0.587f * g + 0.114f * b) / 255f
            val shadowW = (1f - lum) * (1f - lum)
            val highW = lum * lum
            val delta = (shadows * shadowW * 95f + highlights * highW * 95f).roundToInt()
            if (delta != 0) {
                r = (r + delta).coerceIn(0, 255)
                g = (g + delta).coerceIn(0, 255)
                b = (b + delta).coerceIn(0, 255)
                pixels[i] = (a shl 24) or (r shl 16) or (g shl 8) or b
            }
        }
        bmp.setPixels(pixels, 0, w, 0, 0, w, h)
    }

    private fun applySharpen(src: Bitmap, amount: Float): Bitmap {
        val w = src.width
        val h = src.height
        val inPx = IntArray(w * h)
        val outPx = IntArray(w * h)
        src.getPixels(inPx, 0, w, 0, 0, w, h)
        System.arraycopy(inPx, 0, outPx, 0, inPx.size)

        val k = amount.coerceIn(0f, 1f) * 1.4f
        for (y in 1 until h - 1) {
            val row = y * w
            for (x in 1 until w - 1) {
                val idx = row + x
                val c = inPx[idx]
                val top = inPx[idx - w]
                val bot = inPx[idx + w]
                val lft = inPx[idx - 1]
                val rgt = inPx[idx + 1]

                val a = (c ushr 24) and 0xFF
                val r = sharpenChan((c ushr 16) and 0xFF, (top ushr 16) and 0xFF, (bot ushr 16) and 0xFF, (lft ushr 16) and 0xFF, (rgt ushr 16) and 0xFF, k)
                val g = sharpenChan((c ushr 8) and 0xFF, (top ushr 8) and 0xFF, (bot ushr 8) and 0xFF, (lft ushr 8) and 0xFF, (rgt ushr 8) and 0xFF, k)
                val b = sharpenChan(c and 0xFF, top and 0xFF, bot and 0xFF, lft and 0xFF, rgt and 0xFF, k)
                outPx[idx] = (a shl 24) or (r shl 16) or (g shl 8) or b
            }
        }
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        out.setPixels(outPx, 0, w, 0, 0, w, h)
        return out
    }

    private fun sharpenChan(c: Int, t: Int, b: Int, l: Int, r: Int, k: Float): Int {
        val avg = (t + b + l + r) * 0.25f
        return (c + (c - avg) * k).roundToInt().coerceIn(0, 255)
    }

    private fun applyVignetteInPlace(bmp: Bitmap, amount: Float) {
        val canvas = Canvas(bmp)
        val cx = bmp.width / 2f
        val cy = bmp.height / 2f
        val radius = max(cx, cy) * 1.25f
        val alpha = (amount.coerceIn(0f, 1f) * 215).roundToInt()
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                cx, cy, radius,
                intArrayOf(Color.TRANSPARENT, Color.TRANSPARENT, Color.argb(alpha, 0, 0, 0)),
                floatArrayOf(0f, 0.45f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, bmp.width.toFloat(), bmp.height.toFloat(), paint)
    }

    fun applyEffect(source: Bitmap, config: EffectConfig): Bitmap {
        val filtered = when (config.type) {
            EffectType.NONE -> return source
            EffectType.VINTAGE -> applyColorMatrix(
                source,
                floatArrayOf(
                    0.95f, 0.25f, 0.05f, 0f, 18f,
                    0.05f, 0.88f, 0.08f, 0f, 10f,
                    0.02f, 0.10f, 0.70f, 0f, -6f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
            EffectType.POP_COLOR -> {
                val cm = ColorMatrix().apply { setSaturation(1.75f) }
                val c = 1.22f
                val t = (-0.5f * c + 0.5f) * 255f
                cm.postConcat(
                    ColorMatrix(
                        floatArrayOf(
                            c, 0f, 0f, 0f, t,
                            0f, c, 0f, 0f, t,
                            0f, 0f, c, 0f, t,
                            0f, 0f, 0f, 1f, 0f
                        )
                    )
                )
                applyColorMatrix(source, cm.array)
            }
            EffectType.CROSS_PROCESS -> applyColorMatrix(
                source,
                floatArrayOf(
                    1.25f, -0.05f, 0.05f, 0f, -10f,
                    0.05f, 1.15f, -0.10f, 0f, 12f,
                    -0.10f, 0.10f, 1.30f, 0f, 20f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
            EffectType.LOMO -> {
                val base = applyColorMatrix(
                    source,
                    floatArrayOf(
                        1.30f, 0f, 0f, 0f, -18f,
                        0f, 1.22f, 0f, 0f, -12f,
                        0f, 0f, 1.08f, 0f, -8f,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
                applyVignetteInPlace(base, 0.72f)
                base
            }
            EffectType.NOIR -> {
                val cm = ColorMatrix().apply { setSaturation(0f) }
                val c = 1.45f
                val t = (-0.5f * c + 0.5f) * 255f - 10f
                cm.postConcat(
                    ColorMatrix(
                        floatArrayOf(
                            c, 0f, 0f, 0f, t,
                            0f, c, 0f, 0f, t,
                            0f, 0f, c, 0f, t,
                            0f, 0f, 0f, 1f, 0f
                        )
                    )
                )
                val out = applyColorMatrix(source, cm.array)
                applyVignetteInPlace(out, 0.5f)
                out
            }
            EffectType.CYBERPUNK -> applyColorMatrix(
                source,
                floatArrayOf(
                    1.15f, -0.1f, 0.35f, 0f, 12f,
                    -0.05f, 0.92f, 0.25f, 0f, 0f,
                    0.30f, 0.15f, 1.35f, 0f, 22f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
            EffectType.WARM_FILM -> applyColorMatrix(
                source,
                floatArrayOf(
                    1.14f, 0.08f, 0f, 0f, 14f,
                    0.02f, 1.04f, 0f, 0f, 6f,
                    0f, 0f, 0.84f, 0f, -8f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
            EffectType.COOL_CINEMA -> applyColorMatrix(
                source,
                floatArrayOf(
                    0.88f, 0f, 0.05f, 0f, -8f,
                    0f, 1.02f, 0.08f, 0f, 4f,
                    0.05f, 0.10f, 1.22f, 0f, 16f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
            EffectType.DUOTONE -> applyDuotone(source, config.color1, config.color2)
            EffectType.PIXELATE -> applyPixelate(source, (6 + config.param1 * 38).roundToInt())
            EffectType.POSTERIZE -> applyPosterize(source, (2 + config.param1 * 6).roundToInt())
            EffectType.SOLARIZE -> applySolarize(source, (40 + config.param1 * 180).roundToInt())
            EffectType.EMBOSS -> applyEmboss(source)
            EffectType.SKETCH -> applySketch(source)
            EffectType.HALFTONE -> applyHalftone(source, (6 + config.param1 * 16).roundToInt())
            EffectType.GAUSSIAN_BLUR -> applyStackBlur(source, (2 + config.param1 * 22).roundToInt())
            EffectType.TILT_SHIFT -> applyTiltShift(source, config.param1)
            EffectType.GLITCH_RGB -> applyGlitchRgb(source, (4 + config.param1 * 36).roundToInt())
            EffectType.KALEIDOSCOPE -> applyKaleidoscope(source)
            EffectType.SPOTLIGHT -> applySpotlight(source, config.param1)
            EffectType.COLOR_SPLASH -> applyColorSplash(source, config.param1 * 360f)
        }

        val blended = if (config.intensity >= 0.99f) filtered else blendBitmaps(source, filtered, config.intensity)
        if (config.maskStrokes.isEmpty()) return blended

        val out = source.copy(Bitmap.Config.ARGB_8888, true)
        val canvas = Canvas(out)
        val mask = InpaintEngine.buildMaskBitmap(source.width, source.height, config.maskStrokes, feather = true)
        val saveId = canvas.saveLayer(0f, 0f, source.width.toFloat(), source.height.toFloat(), null)
        canvas.drawBitmap(blended, 0f, 0f, null)
        val mode = if (config.invertMask) PorterDuff.Mode.DST_OUT else PorterDuff.Mode.DST_IN
        val maskPaint = Paint().apply { xfermode = PorterDuffXfermode(mode) }
        canvas.drawBitmap(mask, 0f, 0f, maskPaint)
        canvas.restoreToCount(saveId)
        mask.recycle()
        if (blended !== source) blended.recycle()
        return out
    }

    private fun blendBitmaps(base: Bitmap, overlay: Bitmap, alpha: Float): Bitmap {
        val out = base.copy(Bitmap.Config.ARGB_8888, true)
        val canvas = Canvas(out)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.alpha = (alpha.coerceIn(0f, 1f) * 255).roundToInt()
        }
        canvas.drawBitmap(overlay, 0f, 0f, paint)
        overlay.recycle()
        return out
    }

    private fun applyColorMatrix(source: Bitmap, matrix: FloatArray): Bitmap {
        val out = Bitmap.createBitmap(source.width, source.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(ColorMatrix(matrix))
        }
        canvas.drawBitmap(source, 0f, 0f, paint)
        return out
    }

    private fun applyDuotone(src: Bitmap, darkColor: Int, lightColor: Int): Bitmap {
        val w = src.width
        val h = src.height
        val px = IntArray(w * h)
        src.getPixels(px, 0, w, 0, 0, w, h)
        val dr = Color.red(darkColor)
        val dg = Color.green(darkColor)
        val db = Color.blue(darkColor)
        val lr = Color.red(lightColor)
        val lg = Color.green(lightColor)
        val lb = Color.blue(lightColor)
        for (i in px.indices) {
            val p = px[i]
            val a = (p ushr 24) and 0xFF
            val r = (p ushr 16) and 0xFF
            val g = (p ushr 8) and 0xFF
            val b = p and 0xFF
            val t = (0.299f * r + 0.587f * g + 0.114f * b) / 255f
            val nr = (dr + (lr - dr) * t).roundToInt().coerceIn(0, 255)
            val ng = (dg + (lg - dg) * t).roundToInt().coerceIn(0, 255)
            val nb = (db + (lb - db) * t).roundToInt().coerceIn(0, 255)
            px[i] = (a shl 24) or (nr shl 16) or (ng shl 8) or nb
        }
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        out.setPixels(px, 0, w, 0, 0, w, h)
        return out
    }

    private fun applyPixelate(src: Bitmap, blockSize: Int): Bitmap {
        val b = blockSize.coerceAtLeast(2)
        val sw = (src.width / b).coerceAtLeast(1)
        val sh = (src.height / b).coerceAtLeast(1)
        val tiny = Bitmap.createScaledBitmap(src, sw, sh, true)
        val out = Bitmap.createScaledBitmap(tiny, src.width, src.height, false)
        tiny.recycle()
        return out
    }

    private fun applyPosterize(src: Bitmap, levels: Int): Bitmap {
        val lv = levels.coerceIn(2, 16)
        val step = 255f / (lv - 1)
        val w = src.width
        val h = src.height
        val px = IntArray(w * h)
        src.getPixels(px, 0, w, 0, 0, w, h)
        for (i in px.indices) {
            val p = px[i]
            val a = (p ushr 24) and 0xFF
            val r = (((((p ushr 16) and 0xFF) / 255f) * (lv - 1)).roundToInt() * step).roundToInt().coerceIn(0, 255)
            val g = (((((p ushr 8) and 0xFF) / 255f) * (lv - 1)).roundToInt() * step).roundToInt().coerceIn(0, 255)
            val b = ((((p and 0xFF) / 255f) * (lv - 1)).roundToInt() * step).roundToInt().coerceIn(0, 255)
            px[i] = (a shl 24) or (r shl 16) or (g shl 8) or b
        }
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        out.setPixels(px, 0, w, 0, 0, w, h)
        return out
    }

    private fun applySolarize(src: Bitmap, threshold: Int): Bitmap {
        val w = src.width
        val h = src.height
        val px = IntArray(w * h)
        src.getPixels(px, 0, w, 0, 0, w, h)
        for (i in px.indices) {
            val p = px[i]
            val a = (p ushr 24) and 0xFF
            var r = (p ushr 16) and 0xFF
            var g = (p ushr 8) and 0xFF
            var b = p and 0xFF
            if (r > threshold) r = 255 - r
            if (g > threshold) g = 255 - g
            if (b > threshold) b = 255 - b
            px[i] = (a shl 24) or (r shl 16) or (g shl 8) or b
        }
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        out.setPixels(px, 0, w, 0, 0, w, h)
        return out
    }

    private fun applyEmboss(src: Bitmap): Bitmap {
        val w = src.width
        val h = src.height
        val inPx = IntArray(w * h)
        val outPx = IntArray(w * h)
        src.getPixels(inPx, 0, w, 0, 0, w, h)
        for (y in 1 until h - 1) {
            val row = y * w
            for (x in 1 until w - 1) {
                val tl = inPx[row - w + x - 1]
                val br = inPx[row + w + x + 1]
                val a = (inPx[row + x] ushr 24) and 0xFF
                val dr = ((br ushr 16) and 0xFF) - ((tl ushr 16) and 0xFF)
                val dg = ((br ushr 8) and 0xFF) - ((tl ushr 8) and 0xFF)
                val db = (br and 0xFF) - (tl and 0xFF)
                val gray = (128 + ((dr + dg + db) * 0.6f)).roundToInt().coerceIn(0, 255)
                outPx[row + x] = (a shl 24) or (gray shl 16) or (gray shl 8) or gray
            }
        }
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        out.setPixels(outPx, 0, w, 0, 0, w, h)
        return out
    }

    private fun applySketch(src: Bitmap): Bitmap {
        val w = src.width
        val h = src.height
        val inPx = IntArray(w * h)
        val outPx = IntArray(w * h)
        src.getPixels(inPx, 0, w, 0, 0, w, h)
        val lum = IntArray(w * h)
        for (i in inPx.indices) {
            val p = inPx[i]
            val r = (p ushr 16) and 0xFF
            val g = (p ushr 8) and 0xFF
            val b = p and 0xFF
            lum[i] = (0.299f * r + 0.587f * g + 0.114f * b).roundToInt()
        }
        for (y in 1 until h - 1) {
            val row = y * w
            for (x in 1 until w - 1) {
                val gx = -lum[row - w + x - 1] + lum[row - w + x + 1] -
                    2 * lum[row + x - 1] + 2 * lum[row + x + 1] -
                    lum[row + w + x - 1] + lum[row + w + x + 1]
                val gy = -lum[row - w + x - 1] - 2 * lum[row - w + x] - lum[row - w + x + 1] +
                    lum[row + w + x - 1] + 2 * lum[row + w + x] + lum[row + w + x + 1]
                val edge = sqrt((gx * gx + gy * gy).toFloat()).roundToInt().coerceIn(0, 255)
                val inv = (255 - edge).coerceIn(0, 255)
                val a = (inPx[row + x] ushr 24) and 0xFF
                outPx[row + x] = (a shl 24) or (inv shl 16) or (inv shl 8) or inv
            }
        }
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        out.setPixels(outPx, 0, w, 0, 0, w, h)
        return out
    }

    private fun applyHalftone(src: Bitmap, dotSize: Int): Bitmap {
        val step = dotSize.coerceIn(6, 26)
        val w = src.width
        val h = src.height
        val px = IntArray(w * h)
        src.getPixels(px, 0, w, 0, 0, w, h)
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        canvas.drawColor(Color.parseColor("#F5F2EB"))
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#14171F")
            style = Paint.Style.FILL
        }
        val half = step / 2f
        var y = 0
        while (y < h) {
            var x = 0
            while (x < w) {
                val sx = (x + step / 2).coerceAtMost(w - 1)
                val sy = (y + step / 2).coerceAtMost(h - 1)
                val p = px[sy * w + sx]
                val lum = (0.299f * ((p ushr 16) and 0xFF) + 0.587f * ((p ushr 8) and 0xFF) + 0.114f * (p and 0xFF)) / 255f
                val r = half * (1f - lum) * 0.95f
                if (r > 0.5f) {
                    canvas.drawCircle(x + half, y + half, r, paint)
                }
                x += step
            }
            y += step
        }
        return out
    }

    fun applyStackBlur(src: Bitmap, radius: Int): Bitmap {
        val r = radius.coerceIn(1, 30)
        // Downscale -> box blur -> upscale for fast, smooth Gaussian-like blur on 64-bit JVM
        val scaleDown = if (r > 10) 0.25f else 0.5f
        val sw = (src.width * scaleDown).roundToInt().coerceAtLeast(1)
        val sh = (src.height * scaleDown).roundToInt().coerceAtLeast(1)
        val small = Bitmap.createScaledBitmap(src, sw, sh, true)
        val sr = (r * scaleDown).roundToInt().coerceAtLeast(1)
        val px = IntArray(sw * sh)
        val tmp = IntArray(sw * sh)
        small.getPixels(px, 0, sw, 0, 0, sw, sh)

        val div = sr * 2 + 1
        // Horizontal pass
        for (y in 0 until sh) {
            val row = y * sw
            var rSum = 0; var gSum = 0; var bSum = 0; var aSum = 0
            for (k in -sr..sr) {
                val p = px[row + k.coerceIn(0, sw - 1)]
                aSum += (p ushr 24) and 0xFF
                rSum += (p ushr 16) and 0xFF
                gSum += (p ushr 8) and 0xFF
                bSum += p and 0xFF
            }
            for (x in 0 until sw) {
                tmp[row + x] = ((aSum / div) shl 24) or ((rSum / div) shl 16) or ((gSum / div) shl 8) or (bSum / div)
                val pOut = px[row + (x - sr).coerceIn(0, sw - 1)]
                val pIn = px[row + (x + sr + 1).coerceIn(0, sw - 1)]
                aSum += ((pIn ushr 24) and 0xFF) - ((pOut ushr 24) and 0xFF)
                rSum += ((pIn ushr 16) and 0xFF) - ((pOut ushr 16) and 0xFF)
                gSum += ((pIn ushr 8) and 0xFF) - ((pOut ushr 8) and 0xFF)
                bSum += (pIn and 0xFF) - (pOut and 0xFF)
            }
        }
        // Vertical pass
        for (x in 0 until sw) {
            var rSum = 0; var gSum = 0; var bSum = 0; var aSum = 0
            for (k in -sr..sr) {
                val p = tmp[k.coerceIn(0, sh - 1) * sw + x]
                aSum += (p ushr 24) and 0xFF
                rSum += (p ushr 16) and 0xFF
                gSum += (p ushr 8) and 0xFF
                bSum += p and 0xFF
            }
            for (y in 0 until sh) {
                px[y * sw + x] = ((aSum / div) shl 24) or ((rSum / div) shl 16) or ((gSum / div) shl 8) or (bSum / div)
                val pOut = tmp[(y - sr).coerceIn(0, sh - 1) * sw + x]
                val pIn = tmp[(y + sr + 1).coerceIn(0, sh - 1) * sw + x]
                aSum += ((pIn ushr 24) and 0xFF) - ((pOut ushr 24) and 0xFF)
                rSum += ((pIn ushr 16) and 0xFF) - ((pOut ushr 16) and 0xFF)
                gSum += ((pIn ushr 8) and 0xFF) - ((pOut ushr 8) and 0xFF)
                bSum += (pIn and 0xFF) - (pOut and 0xFF)
            }
        }
        small.setPixels(px, 0, sw, 0, 0, sw, sh)
        val out = Bitmap.createScaledBitmap(small, src.width, src.height, true)
        small.recycle()
        return out
    }

    private fun applyTiltShift(src: Bitmap, bandSize: Float): Bitmap {
        val blurred = applyStackBlur(src, 18)
        val out = src.copy(Bitmap.Config.ARGB_8888, true)
        val canvas = Canvas(out)
        val h = src.height.toFloat()
        val band = (0.12f + bandSize * 0.25f).coerceIn(0.1f, 0.42f)

        val maskBmp = Bitmap.createBitmap(src.width, src.height, Bitmap.Config.ARGB_8888)
        val maskCanvas = Canvas(maskBmp)
        val gradPaint = Paint().apply {
            shader = LinearGradient(
                0f, 0f, 0f, h,
                intArrayOf(Color.BLACK, Color.TRANSPARENT, Color.TRANSPARENT, Color.BLACK),
                floatArrayOf(0f, (0.5f - band).coerceAtLeast(0.05f), (0.5f + band).coerceAtMost(0.95f), 1f),
                Shader.TileMode.CLAMP
            )
        }
        maskCanvas.drawRect(0f, 0f, src.width.toFloat(), h, gradPaint)

        val layerId = canvas.saveLayer(0f, 0f, src.width.toFloat(), h, null)
        canvas.drawBitmap(blurred, 0f, 0f, null)
        val maskPaint = Paint().apply { xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN) }
        canvas.drawBitmap(maskBmp, 0f, 0f, maskPaint)
        canvas.restoreToCount(layerId)

        blurred.recycle()
        maskBmp.recycle()
        return out
    }

    private fun applyGlitchRgb(src: Bitmap, shiftPx: Int): Bitmap {
        val w = src.width
        val h = src.height
        val s = shiftPx.coerceIn(2, max(4, w / 16))
        val inPx = IntArray(w * h)
        val outPx = IntArray(w * h)
        src.getPixels(inPx, 0, w, 0, 0, w, h)
        for (y in 0 until h) {
            val row = y * w
            val jitter = if ((y / 14) % 5 == 0) s else s / 2
            for (x in 0 until w) {
                val pCenter = inPx[row + x]
                val pLeft = inPx[row + (x - jitter).coerceIn(0, w - 1)]
                val pRight = inPx[row + (x + jitter).coerceIn(0, w - 1)]
                val a = (pCenter ushr 24) and 0xFF
                val r = (pLeft ushr 16) and 0xFF
                val g = (pCenter ushr 8) and 0xFF
                val b = pRight and 0xFF
                outPx[row + x] = (a shl 24) or (r shl 16) or (g shl 8) or b
            }
        }
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        out.setPixels(outPx, 0, w, 0, 0, w, h)
        return out
    }

    private fun applyKaleidoscope(src: Bitmap): Bitmap {
        val w = src.width
        val h = src.height
        val hw = w / 2
        val hh = h / 2
        val quad = Bitmap.createBitmap(src, 0, 0, hw.coerceAtLeast(1), hh.coerceAtLeast(1))
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val dst = Rect(0, 0, hw, hh)
        canvas.drawBitmap(quad, null, dst, null)

        canvas.save()
        canvas.scale(-1f, 1f, w / 2f, h / 2f)
        canvas.drawBitmap(quad, null, dst, null)
        canvas.restore()

        canvas.save()
        canvas.scale(1f, -1f, w / 2f, h / 2f)
        canvas.drawBitmap(quad, null, dst, null)
        canvas.restore()

        canvas.save()
        canvas.scale(-1f, -1f, w / 2f, h / 2f)
        canvas.drawBitmap(quad, null, dst, null)
        canvas.restore()

        quad.recycle()
        return out
    }

    private fun applySpotlight(src: Bitmap, spotSize: Float): Bitmap {
        val out = src.copy(Bitmap.Config.ARGB_8888, true)
        val canvas = Canvas(out)
        val cx = src.width / 2f
        val cy = src.height / 2f
        val radius = min(cx, cy) * (0.45f + spotSize * 1.1f)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                cx, cy, radius,
                intArrayOf(Color.TRANSPARENT, Color.argb(60, 0, 0, 0), Color.argb(215, 0, 0, 0)),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, src.width.toFloat(), src.height.toFloat(), paint)
        return out
    }

    private fun applyColorSplash(src: Bitmap, targetHue: Float): Bitmap {
        val w = src.width
        val h = src.height
        val px = IntArray(w * h)
        src.getPixels(px, 0, w, 0, 0, w, h)
        val hsv = FloatArray(3)
        for (i in px.indices) {
            val p = px[i]
            Color.colorToHSV(p, hsv)
            var diff = abs(hsv[0] - targetHue)
            if (diff > 180f) diff = 360f - diff
            if (diff > 34f) {
                val a = (p ushr 24) and 0xFF
                val r = (p ushr 16) and 0xFF
                val g = (p ushr 8) and 0xFF
                val b = p and 0xFF
                val gray = (0.299f * r + 0.587f * g + 0.114f * b).roundToInt().coerceIn(0, 255)
                px[i] = (a shl 24) or (gray shl 16) or (gray shl 8) or gray
            }
        }
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        out.setPixels(px, 0, w, 0, 0, w, h)
        return out
    }
}
