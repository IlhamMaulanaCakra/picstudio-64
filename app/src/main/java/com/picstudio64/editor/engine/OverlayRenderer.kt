package com.picstudio64.editor.engine

import android.graphics.Bitmap
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import com.picstudio64.editor.model.BalloonStyle
import com.picstudio64.editor.model.BrushType
import com.picstudio64.editor.model.EditorFontStyle
import com.picstudio64.editor.model.EditorSnapshot
import com.picstudio64.editor.model.ImageOverlayLayer
import com.picstudio64.editor.model.LayerBlendMode
import com.picstudio64.editor.model.MosaicStroke
import com.picstudio64.editor.model.MosaicStyle
import com.picstudio64.editor.model.OverlayLayer
import com.picstudio64.editor.model.PaintStroke
import com.picstudio64.editor.model.StickerLayer
import com.picstudio64.editor.model.TitleLayer
import com.picstudio64.editor.model.WordBalloonLayer
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

object OverlayRenderer {

    fun composeFullExport(
        sourceFull: Bitmap,
        snapshot: EditorSnapshot,
        scaleFactor: Float = 1f
    ): Bitmap {
        val effectiveSource = snapshot.retouchedBitmap ?: sourceFull
        val base = ImageProcessor.renderBasePipeline(
            source = effectiveSource,
            transform = snapshot.transform,
            warpMesh = snapshot.warpMesh,
            adjustments = snapshot.adjustments,
            effect = snapshot.effect
        )
        val scaledBase = if (scaleFactor < 0.99f) {
            val nw = (base.width * scaleFactor).roundToInt().coerceAtLeast(1)
            val nh = (base.height * scaleFactor).roundToInt().coerceAtLeast(1)
            val sb = Bitmap.createScaledBitmap(base, nw, nh, true)
            base.recycle()
            sb
        } else {
            base
        }

        val out = scaledBase.copy(Bitmap.Config.ARGB_8888, true)
        scaledBase.recycle()
        val canvas = Canvas(out)
        renderOverlaysAndPaint(
            canvas = canvas,
            width = out.width.toFloat(),
            height = out.height.toFloat(),
            baseBitmap = out,
            mosaicStrokes = snapshot.mosaicStrokes,
            paintStrokes = snapshot.paintStrokes,
            layers = snapshot.layers
        )
        return out
    }

    fun renderOverlaysAndPaint(
        canvas: Canvas,
        width: Float,
        height: Float,
        baseBitmap: Bitmap?,
        mosaicStrokes: List<MosaicStroke> = emptyList(),
        paintStrokes: List<PaintStroke>,
        layers: List<OverlayLayer>
    ) {
        // 0. Dedicated Mosaic / Censor strokes
        if (mosaicStrokes.isNotEmpty()) {
            drawMosaicStrokes(canvas, width, height, baseBitmap, mosaicStrokes)
        }

        // 1. Paint strokes layer (supports Eraser & Mosaic cleanly)
        if (paintStrokes.isNotEmpty()) {
            val saveCount = canvas.saveLayer(0f, 0f, width, height, null)
            for (stroke in paintStrokes) {
                drawPaintStroke(canvas, width, height, baseBitmap, stroke)
            }
            canvas.restoreToCount(saveCount)
        }

        // 2. Unified overlay layers in order
        for (layer in layers) {
            if (!layer.visible) continue
            drawOverlayLayer(canvas, width, height, layer)
        }
    }

    private fun drawMosaicStrokes(
        canvas: Canvas,
        width: Float,
        height: Float,
        baseBitmap: Bitmap?,
        strokes: List<MosaicStroke>
    ) {
        val minDim = min(width, height)
        for (stroke in strokes) {
            if (stroke.points.isEmpty()) continue
            val strokePx = (stroke.brushSize * minDim).coerceAtLeast(6f)
            val path = Path()
            val p0 = stroke.points.first()
            path.moveTo(p0.x * width, p0.y * height)
            if (stroke.points.size == 1) {
                path.lineTo(p0.x * width + 0.5f, p0.y * height + 0.5f)
            } else {
                for (i in 1 until stroke.points.size) {
                    val prev = stroke.points[i - 1]
                    val curr = stroke.points[i]
                    path.quadTo(
                        prev.x * width, prev.y * height,
                        (prev.x + curr.x) * 0.5f * width, (prev.y + curr.y) * 0.5f * height
                    )
                }
                val last = stroke.points.last()
                path.lineTo(last.x * width, last.y * height)
            }

            if (stroke.style == MosaicStyle.BLACK_BAR || baseBitmap == null) {
                val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeCap = Paint.Cap.SQUARE
                    strokeJoin = Paint.Join.MITER
                    strokeWidth = strokePx
                    color = Color.BLACK
                }
                canvas.drawPath(path, p)
                continue
            }

            val effectBmp = when (stroke.style) {
                MosaicStyle.PIXELATE -> {
                    val block = (8 + stroke.blockSize * 36).roundToInt().coerceAtLeast(4)
                    val sw = (baseBitmap.width / block).coerceAtLeast(1)
                    val sh = (baseBitmap.height / block).coerceAtLeast(1)
                    val tiny = Bitmap.createScaledBitmap(baseBitmap, sw, sh, true)
                    val pix = Bitmap.createScaledBitmap(tiny, baseBitmap.width, baseBitmap.height, false)
                    tiny.recycle()
                    pix
                }
                MosaicStyle.BLUR -> {
                    val r = (8 + stroke.blockSize * 20).roundToInt().coerceIn(4, 28)
                    ImageProcessor.applyStackBlur(baseBitmap, r)
                }
                MosaicStyle.BLACK_BAR -> baseBitmap
            }

            val saveId = canvas.saveLayer(0f, 0f, width, height, null)
            val maskPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeCap = Paint.Cap.ROUND
                strokeJoin = Paint.Join.ROUND
                strokeWidth = strokePx
                color = Color.WHITE
            }
            canvas.drawPath(path, maskPaint)
            val bmpPaint = Paint(Paint.FILTER_BITMAP_FLAG).apply {
                xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
            }
            canvas.drawBitmap(effectBmp, null, RectF(0f, 0f, width, height), bmpPaint)
            canvas.restoreToCount(saveId)
            effectBmp.recycle()
        }
    }

    private fun drawPaintStroke(
        canvas: Canvas,
        width: Float,
        height: Float,
        baseBitmap: Bitmap?,
        stroke: PaintStroke
    ) {
        if (stroke.points.isEmpty()) return
        val minDim = min(width, height)
        val strokePx = (stroke.strokeWidth * minDim).coerceAtLeast(2f)
        val alphaInt = (stroke.opacity.coerceIn(0.05f, 1f) * 255).roundToInt()

        val path = Path()
        val p0 = stroke.points.first()
        path.moveTo(p0.x * width, p0.y * height)
        if (stroke.points.size == 1) {
            path.lineTo(p0.x * width + 0.5f, p0.y * height + 0.5f)
        } else {
            for (i in 1 until stroke.points.size) {
                val prev = stroke.points[i - 1]
                val curr = stroke.points[i]
                val mx = (prev.x + curr.x) * 0.5f * width
                val my = (prev.y + curr.y) * 0.5f * height
                path.quadTo(prev.x * width, prev.y * height, mx, my)
            }
            val last = stroke.points.last()
            path.lineTo(last.x * width, last.y * height)
        }

        when (stroke.brushType) {
            BrushType.NORMAL -> {
                val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeCap = Paint.Cap.ROUND
                    strokeJoin = Paint.Join.ROUND
                    strokeWidth = strokePx
                    color = stroke.color
                    alpha = alphaInt
                }
                canvas.drawPath(path, p)
            }
            BrushType.AIRBRUSH -> {
                val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeCap = Paint.Cap.ROUND
                    strokeJoin = Paint.Join.ROUND
                    strokeWidth = strokePx * 1.4f
                    color = stroke.color
                    alpha = (alphaInt * 0.75f).roundToInt()
                    maskFilter = BlurMaskFilter(max(2f, strokePx * 0.5f), BlurMaskFilter.Blur.NORMAL)
                }
                canvas.drawPath(path, p)
            }
            BrushType.NEON -> {
                val glow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeCap = Paint.Cap.ROUND
                    strokeJoin = Paint.Join.ROUND
                    strokeWidth = strokePx * 2.1f
                    color = stroke.color
                    alpha = (alphaInt * 0.65f).roundToInt()
                    maskFilter = BlurMaskFilter(max(3f, strokePx * 0.7f), BlurMaskFilter.Blur.NORMAL)
                }
                val core = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeCap = Paint.Cap.ROUND
                    strokeJoin = Paint.Join.ROUND
                    strokeWidth = strokePx * 0.7f
                    color = Color.WHITE
                    alpha = alphaInt
                }
                canvas.drawPath(path, glow)
                canvas.drawPath(path, core)
            }
            BrushType.HIGHLIGHTER -> {
                val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeCap = Paint.Cap.SQUARE
                    strokeJoin = Paint.Join.MITER
                    strokeWidth = strokePx * 1.6f
                    color = stroke.color
                    alpha = (alphaInt * 0.42f).roundToInt()
                }
                canvas.drawPath(path, p)
            }
            BrushType.MOSAIC_CENSOR -> {
                val block = max(8f, strokePx * 0.55f)
                val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
                val step = max(1, stroke.points.size / 60)
                for (i in stroke.points.indices step step) {
                    val pt = stroke.points[i]
                    val cx = (pt.x * width).roundToInt().coerceIn(0, width.roundToInt() - 1)
                    val cy = (pt.y * height).roundToInt().coerceIn(0, height.roundToInt() - 1)
                    val sampled = if (baseBitmap != null && cx < baseBitmap.width && cy < baseBitmap.height) {
                        baseBitmap.getPixel(cx, cy)
                    } else {
                        Color.DKGRAY
                    }
                    p.color = sampled
                    p.alpha = alphaInt
                    val bx = (cx / block).toInt() * block
                    val by = (cy / block).toInt() * block
                    canvas.drawRect(bx, by, bx + block, by + block, p)
                    canvas.drawRect(bx + block, by, bx + block * 2, by + block, p)
                }
            }
            BrushType.ERASER -> {
                val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeCap = Paint.Cap.ROUND
                    strokeJoin = Paint.Join.ROUND
                    strokeWidth = strokePx * 1.4f
                    xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR)
                }
                canvas.drawPath(path, p)
            }
        }
    }

    fun drawOverlayLayer(canvas: Canvas, width: Float, height: Float, layer: OverlayLayer) {
        val layerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            alpha = (layer.opacity.coerceIn(0f, 1f) * 255).roundToInt()
            xfermode = toXfermode(layer.blendMode)
        }

        val needLayer = layer.opacity < 0.99f || layer.blendMode != LayerBlendMode.NORMAL || layer is ImageOverlayLayer
        val saveLayerId = if (needLayer) {
            canvas.saveLayer(0f, 0f, width, height, layerPaint)
        } else {
            canvas.save()
        }

        val cx = layer.x * width
        val cy = layer.y * height
        val minDim = min(width, height)

        when (layer) {
            is WordBalloonLayer -> drawWordBalloon(canvas, width, height, minDim, cx, cy, layer)
            is TitleLayer -> drawTitleLayer(canvas, minDim, cx, cy, layer)
            is StickerLayer -> drawStickerLayer(canvas, minDim, cx, cy, layer)
            is ImageOverlayLayer -> drawImageOverlayLayer(canvas, minDim, cx, cy, layer)
        }

        canvas.restoreToCount(saveLayerId)
    }

    private fun drawWordBalloon(
        canvas: Canvas,
        width: Float,
        height: Float,
        minDim: Float,
        cx: Float,
        cy: Float,
        layer: WordBalloonLayer
    ) {
        val fontPx = (layer.textSize / 400f) * minDim * layer.scale
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = layer.textColor
            textSize = fontPx
            typeface = toTypeface(layer.fontStyle)
            textAlign = Paint.Align.CENTER
        }

        val lines = wrapText(layer.text.ifBlank { " " }, textPaint, minDim * 0.65f * layer.scale)
        val lineHeight = textPaint.fontSpacing
        val maxLineW = lines.maxOfOrNull { textPaint.measureText(it) } ?: fontPx
        val padX = fontPx * 0.9f
        val padY = fontPx * 0.65f
        val boxW = max(fontPx * 3.2f, maxLineW + padX * 2f)
        val boxH = max(fontPx * 2.2f, lines.size * lineHeight + padY * 2f)

        val tailPxX = layer.tailX * width
        val tailPxY = layer.tailY * height

        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = layer.fillColor
            if (layer.shadowEnabled) {
                setShadowLayer(fontPx * 0.28f, 0f, fontPx * 0.12f, Color.argb(110, 0, 0, 0))
            }
        }
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = layer.strokeColor
            strokeWidth = (layer.strokeWidth / 400f) * minDim * layer.scale
            strokeJoin = Paint.Join.ROUND
            if (layer.style == BalloonStyle.WHISPER_DASHED) {
                pathEffect = DashPathEffect(floatArrayOf(fontPx * 0.45f, fontPx * 0.25f), 0f)
            }
        }

        canvas.save()
        canvas.translate(cx, cy)
        canvas.rotate(layer.rotation)
        if (layer.flipH || layer.flipV) {
            canvas.scale(if (layer.flipH) -1f else 1f, if (layer.flipV) -1f else 1f)
        }

        // Convert world tail coordinates into local rotated space
        val rad = Math.toRadians((-layer.rotation).toDouble())
        val dx = tailPxX - cx
        val dy = tailPxY - cy
        val localTailX = (dx * cos(rad) - dy * sin(rad)).toFloat() * (if (layer.flipH) -1f else 1f)
        val localTailY = (dx * sin(rad) + dy * cos(rad)).toFloat() * (if (layer.flipV) -1f else 1f)

        val rect = RectF(-boxW / 2f, -boxH / 2f, boxW / 2f, boxH / 2f)

        when (layer.style) {
            BalloonStyle.ROUND_SPEECH, BalloonStyle.WHISPER_DASHED -> {
                val tailPath = buildSpeechTailPath(localTailX, localTailY, boxW * 0.12f)
                val bodyPath = Path().apply { addOval(rect, Path.Direction.CW) }
                bodyPath.op(tailPath, Path.Op.UNION)
                canvas.drawPath(bodyPath, fillPaint)
                if (layer.strokeWidth > 0.2f) canvas.drawPath(bodyPath, strokePaint)
            }
            BalloonStyle.ROUNDED_RECT -> {
                val tailPath = buildSpeechTailPath(localTailX, localTailY, boxW * 0.10f)
                val bodyPath = Path().apply {
                    addRoundRect(rect, fontPx * 0.55f, fontPx * 0.55f, Path.Direction.CW)
                }
                bodyPath.op(tailPath, Path.Op.UNION)
                canvas.drawPath(bodyPath, fillPaint)
                if (layer.strokeWidth > 0.2f) canvas.drawPath(bodyPath, strokePaint)
            }
            BalloonStyle.CAPTION_BOX -> {
                canvas.drawRect(rect, fillPaint)
                if (layer.strokeWidth > 0.2f) canvas.drawRect(rect, strokePaint)
            }
            BalloonStyle.CLOUD_THOUGHT -> {
                val cloudPath = buildCloudPath(rect)
                canvas.drawPath(cloudPath, fillPaint)
                if (layer.strokeWidth > 0.2f) canvas.drawPath(cloudPath, strokePaint)
                // Thought bubbles trailing toward tail
                val dist = hypot(localTailX, localTailY)
                if (dist > boxH * 0.45f) {
                    val r1 = fontPx * 0.34f
                    val r2 = fontPx * 0.20f
                    canvas.drawCircle(localTailX * 0.65f, localTailY * 0.65f, r1, fillPaint)
                    if (layer.strokeWidth > 0.2f) canvas.drawCircle(localTailX * 0.65f, localTailY * 0.65f, r1, strokePaint)
                    canvas.drawCircle(localTailX * 0.88f, localTailY * 0.88f, r2, fillPaint)
                    if (layer.strokeWidth > 0.2f) canvas.drawCircle(localTailX * 0.88f, localTailY * 0.88f, r2, strokePaint)
                }
            }
            BalloonStyle.JAGGED_SHOUT -> {
                val burst = buildJaggedPath(boxW * 0.62f, boxH * 0.68f, 16)
                val tailPath = buildSpeechTailPath(localTailX, localTailY, boxW * 0.11f)
                burst.op(tailPath, Path.Op.UNION)
                canvas.drawPath(burst, fillPaint)
                if (layer.strokeWidth > 0.2f) canvas.drawPath(burst, strokePaint)
            }
        }

        // Draw wrapped centered text
        val totalTextH = lines.size * lineHeight
        var yPos = -totalTextH / 2f - textPaint.ascent() - (lineHeight - (textPaint.descent() - textPaint.ascent())) / 2f
        for (line in lines) {
            canvas.drawText(line, 0f, yPos, textPaint)
            yPos += lineHeight
        }

        canvas.restore()
    }

    private fun buildSpeechTailPath(tailX: Float, tailY: Float, baseHalf: Float): Path {
        val angle = atan2(tailY, tailX)
        val perpX = -sin(angle) * baseHalf
        val perpY = cos(angle) * baseHalf
        return Path().apply {
            moveTo(perpX, perpY)
            lineTo(tailX, tailY)
            lineTo(-perpX, -perpY)
            close()
        }
    }

    private fun buildCloudPath(rect: RectF): Path {
        val path = Path()
        val rx = rect.width() / 2f
        val ry = rect.height() / 2f
        val lobes = 12
        for (i in 0 until lobes) {
            val a = (i * 2.0 * PI / lobes)
            val lx = (cos(a) * rx * 0.86f).toFloat()
            val ly = (sin(a) * ry * 0.84f).toFloat()
            path.addCircle(lx, ly, max(rx, ry) * 0.30f, Path.Direction.CW)
        }
        path.addOval(RectF(-rx * 0.85f, -ry * 0.82f, rx * 0.85f, ry * 0.82f), Path.Direction.CW)
        return path
    }

    private fun buildJaggedPath(rx: Float, ry: Float, spikes: Int): Path {
        val path = Path()
        val total = spikes * 2
        for (i in 0 until total) {
            val mult = if (i % 2 == 0) 1.0f else 0.72f
            val angle = i * PI / spikes
            val x = (cos(angle) * rx * mult).toFloat()
            val y = (sin(angle) * ry * mult).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        return path
    }

    private fun drawTitleLayer(
        canvas: Canvas,
        minDim: Float,
        cx: Float,
        cy: Float,
        layer: TitleLayer
    ) {
        val fontPx = (layer.textSize / 400f) * minDim * layer.scale
        val text = layer.text.ifBlank { " " }

        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = fontPx
            typeface = toTypeface(layer.fontStyle)
            textAlign = Paint.Align.CENTER
            letterSpacing = layer.letterSpacing
            if (layer.gradientEndColor != null) {
                shader = LinearGradient(
                    0f, -fontPx * 0.7f, 0f, fontPx * 0.3f,
                    layer.fillColor, layer.gradientEndColor, Shader.TileMode.CLAMP
                )
            } else {
                color = layer.fillColor
            }
            if (layer.shadowRadius > 0.5f) {
                setShadowLayer(
                    (layer.shadowRadius / 400f) * minDim,
                    0f,
                    fontPx * 0.08f,
                    layer.shadowColor
                )
            }
        }

        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = (layer.strokeWidth / 400f) * minDim * layer.scale
            strokeJoin = Paint.Join.ROUND
            color = layer.strokeColor
            textSize = fontPx
            typeface = toTypeface(layer.fontStyle)
            textAlign = Paint.Align.CENTER
            letterSpacing = layer.letterSpacing
        }

        canvas.save()
        canvas.translate(cx, cy)
        canvas.rotate(layer.rotation)
        if (layer.flipH || layer.flipV) {
            canvas.scale(if (layer.flipH) -1f else 1f, if (layer.flipV) -1f else 1f)
        }

        val lines = text.split("\n")
        val lineH = fillPaint.fontSpacing
        val maxW = lines.maxOfOrNull { fillPaint.measureText(it) } ?: fontPx

        if (layer.bgPillColor != null && kotlin.math.abs(layer.curveAmount) < 0.05f) {
            val pillRect = RectF(
                -maxW / 2f - fontPx * 0.55f,
                -(lines.size * lineH) / 2f - fontPx * 0.25f,
                maxW / 2f + fontPx * 0.55f,
                (lines.size * lineH) / 2f + fontPx * 0.25f
            )
            val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = layer.bgPillColor }
            canvas.drawRoundRect(pillRect, fontPx * 0.35f, fontPx * 0.35f, pillPaint)
        }

        if (kotlin.math.abs(layer.curveAmount) >= 0.05f && lines.size == 1) {
            val arcRadius = (minDim * 0.9f) / kotlin.math.abs(layer.curveAmount).coerceAtLeast(0.1f)
            val path = Path()
            val sweep = 110f * kotlin.math.abs(layer.curveAmount)
            if (layer.curveAmount > 0f) {
                val oval = RectF(-arcRadius, 0f, arcRadius, arcRadius * 2f)
                path.addArc(oval, 270f - sweep / 2f, sweep)
            } else {
                val oval = RectF(-arcRadius, -arcRadius * 2f, arcRadius, 0f)
                path.addArc(oval, 90f + sweep / 2f, -sweep)
            }
            if (layer.strokeWidth > 0.2f) canvas.drawTextOnPath(text, path, 0f, fontPx * 0.3f, strokePaint)
            canvas.drawTextOnPath(text, path, 0f, fontPx * 0.3f, fillPaint)
        } else {
            var yPos = -(lines.size * lineH) / 2f - fillPaint.ascent() - (lineH - (fillPaint.descent() - fillPaint.ascent())) / 2f
            for (line in lines) {
                if (layer.strokeWidth > 0.2f) canvas.drawText(line, 0f, yPos, strokePaint)
                canvas.drawText(line, 0f, yPos, fillPaint)
                yPos += lineH
            }
        }

        canvas.restore()
    }

    private fun drawStickerLayer(
        canvas: Canvas,
        minDim: Float,
        cx: Float,
        cy: Float,
        layer: StickerLayer
    ) {
        val size = minDim * 0.32f * layer.scale
        canvas.save()
        canvas.translate(cx, cy)
        canvas.rotate(layer.rotation)
        if (layer.flipH || layer.flipV) {
            canvas.scale(if (layer.flipH) -1f else 1f, if (layer.flipV) -1f else 1f)
        }
        StickerCatalog.drawSticker(canvas, layer.stickerId, size, layer.tintColor, layer.secondaryColor)
        canvas.restore()
    }

    private fun drawImageOverlayLayer(
        canvas: Canvas,
        minDim: Float,
        cx: Float,
        cy: Float,
        layer: ImageOverlayLayer
    ) {
        val bmp = layer.bitmap
        val targetMax = minDim * 0.75f * layer.scale
        val aspect = bmp.width.toFloat() / bmp.height.coerceAtLeast(1)
        val drawW: Float
        val drawH: Float
        if (aspect >= 1f) {
            drawW = targetMax
            drawH = targetMax / aspect
        } else {
            drawH = targetMax
            drawW = targetMax * aspect
        }

        canvas.save()
        canvas.translate(cx, cy)
        canvas.rotate(layer.rotation)
        if (layer.flipH || layer.flipV) {
            canvas.scale(if (layer.flipH) -1f else 1f, if (layer.flipV) -1f else 1f)
        }

        val halfW = drawW / 2f
        val halfH = drawH / 2f
        val saveId = canvas.saveLayer(-halfW, -halfH, halfW, halfH, null)
        val dst = RectF(-halfW, -halfH, halfW, halfH)
        canvas.drawBitmap(bmp, null, dst, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))

        if (layer.eraseStrokes.isNotEmpty()) {
            val erasePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeCap = Paint.Cap.ROUND
                strokeJoin = Paint.Join.ROUND
                xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_OUT)
            }
            for (es in layer.eraseStrokes) {
                if (es.points.isEmpty()) continue
                erasePaint.strokeWidth = es.radius * min(drawW, drawH)
                val path = Path()
                val p0 = es.points.first()
                path.moveTo((p0.x - 0.5f) * drawW, (p0.y - 0.5f) * drawH)
                for (i in 1 until es.points.size) {
                    val pt = es.points[i]
                    path.lineTo((pt.x - 0.5f) * drawW, (pt.y - 0.5f) * drawH)
                }
                canvas.drawPath(path, erasePaint)
            }
        }
        canvas.restoreToCount(saveId)
        canvas.restore()
    }

    private fun wrapText(text: String, paint: Paint, maxWidth: Float): List<String> {
        val result = mutableListOf<String>()
        for (paragraph in text.split("\n")) {
            val words = paragraph.split(" ")
            var current = ""
            for (word in words) {
                val candidate = if (current.isEmpty()) word else "$current $word"
                if (paint.measureText(candidate) <= maxWidth || current.isEmpty()) {
                    current = candidate
                } else {
                    result.add(current)
                    current = word
                }
            }
            result.add(current)
        }
        return result
    }

    private fun toTypeface(style: EditorFontStyle): Typeface = when (style) {
        EditorFontStyle.SANS_BOLD -> Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        EditorFontStyle.COMIC -> Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD_ITALIC)
        EditorFontStyle.SERIF -> Typeface.create(Typeface.SERIF, Typeface.BOLD)
        EditorFontStyle.MONO -> Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        EditorFontStyle.CONDENSED -> Typeface.create("sans-serif-condensed", Typeface.BOLD)
    }

    private fun toXfermode(mode: LayerBlendMode): PorterDuffXfermode? = when (mode) {
        LayerBlendMode.NORMAL -> null
        LayerBlendMode.MULTIPLY -> PorterDuffXfermode(PorterDuff.Mode.MULTIPLY)
        LayerBlendMode.SCREEN -> PorterDuffXfermode(PorterDuff.Mode.SCREEN)
        LayerBlendMode.OVERLAY -> PorterDuffXfermode(PorterDuff.Mode.OVERLAY)
        LayerBlendMode.DARKEN -> PorterDuffXfermode(PorterDuff.Mode.DARKEN)
        LayerBlendMode.LIGHTEN -> PorterDuffXfermode(PorterDuff.Mode.LIGHTEN)
        LayerBlendMode.ADD -> PorterDuffXfermode(PorterDuff.Mode.ADD)
    }
}
