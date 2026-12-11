package com.picstudio64.editor.ui

import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Paint as AndroidPaint
import android.graphics.Path as AndroidPath
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateRotation
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import com.picstudio64.editor.engine.OverlayRenderer
import com.picstudio64.editor.model.EditorSnapshot
import com.picstudio64.editor.model.EditorTool
import com.picstudio64.editor.model.EraseStroke
import com.picstudio64.editor.model.ImageOverlayLayer
import com.picstudio64.editor.model.MosaicStroke
import com.picstudio64.editor.model.NormalizedPoint
import com.picstudio64.editor.model.OverlayLayer
import com.picstudio64.editor.model.PaintStroke
import com.picstudio64.editor.model.WordBalloonLayer
import com.picstudio64.editor.ui.theme.StudioBg
import kotlin.math.hypot
import kotlin.math.min

@Composable
fun EditorCanvas(
    baseBitmap: Bitmap?,
    originalBitmap: Bitmap?,
    snapshot: EditorSnapshot,
    activeTool: EditorTool?,
    selectedLayerId: String?,
    isComparingOriginal: Boolean,
    activePaintStroke: PaintStroke?,
    isErasingImageLayer: Boolean,
    pendingEraseMasks: List<EraseStroke>,
    activeRetouchStroke: EraseStroke?,
    cloneSourcePoint: NormalizedPoint?,
    activeMosaicStroke: MosaicStroke?,
    isMaskingEffect: Boolean,
    activeEffectMaskStroke: EraseStroke?,
    onSelectLayer: (String?) -> Unit,
    onUpdateLayer: (OverlayLayer, Boolean) -> Unit,
    onStartPaint: (NormalizedPoint) -> Unit,
    onAppendPaint: (NormalizedPoint) -> Unit,
    onCommitPaint: () -> Unit,
    onStepWarp: (Float, Float, Float, Float) -> Unit,
    onCommitWarp: () -> Unit,
    onStartRetouch: (NormalizedPoint) -> Unit,
    onAppendRetouch: (NormalizedPoint) -> Unit,
    onCommitRetouch: () -> Unit,
    onStartMosaic: (NormalizedPoint) -> Unit,
    onAppendMosaic: (NormalizedPoint) -> Unit,
    onCommitMosaic: () -> Unit,
    onStartEffectMask: (NormalizedPoint) -> Unit,
    onAppendEffectMask: (NormalizedPoint) -> Unit,
    onCommitEffectMask: () -> Unit,
    onUpdateCrop: (Float, Float, Float, Float, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    var viewSize by remember { mutableStateOf(IntSize.Zero) }
    var zoom by remember { mutableFloatStateOf(1f) }
    var panX by remember { mutableFloatStateOf(0f) }
    var panY by remember { mutableFloatStateOf(0f) }

    val displayBmp = if (isComparingOriginal) originalBitmap else baseBitmap

    val imgRect = remember(viewSize, displayBmp, zoom, panX, panY) {
        if (viewSize.width == 0 || viewSize.height == 0 || displayBmp == null) {
            null
        } else {
            val vw = viewSize.width.toFloat()
            val vh = viewSize.height.toFloat()
            val bw = displayBmp.width.toFloat()
            val bh = displayBmp.height.toFloat()
            val fitScale = min(vw / bw, vh / bh) * 0.96f * zoom
            val dw = bw * fitScale
            val dh = bh * fitScale
            val left = (vw - dw) / 2f + panX
            val top = (vh - dh) / 2f + panY
            android.graphics.RectF(left, top, left + dw, top + dh)
        }
    }

    val latestTool by rememberUpdatedState(activeTool)
    val latestSnapshot by rememberUpdatedState(snapshot)
    val latestSelectedId by rememberUpdatedState(selectedLayerId)
    val latestImgRect by rememberUpdatedState(imgRect)
    val latestErasingImage by rememberUpdatedState(isErasingImageLayer)
    val latestMaskingEffect by rememberUpdatedState(isMaskingEffect)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(StudioBg)
            .onSizeChanged { viewSize = it }
            .pointerInput(Unit) {
                detectTapGestures(
                    onDoubleTap = {
                        zoom = 1f
                        panX = 0f
                        panY = 0f
                    },
                    onTap = { tap ->
                        val rect = latestImgRect ?: return@detectTapGestures
                        if (latestTool == EditorTool.PAINT ||
                            latestTool == EditorTool.WARP ||
                            latestTool == EditorTool.CROP ||
                            latestTool == EditorTool.RETOUCH ||
                            latestTool == EditorTool.MOSAIC ||
                            (latestTool == EditorTool.EFFECTS && latestMaskingEffect)
                        ) {
                            return@detectTapGestures
                        }
                        val nx = ((tap.x - rect.left) / rect.width()).coerceIn(0f, 1f)
                        val ny = ((tap.y - rect.top) / rect.height()).coerceIn(0f, 1f)
                        val hit = latestSnapshot.layers.lastOrNull { layer ->
                            layer.visible && hypot(layer.x - nx, layer.y - ny) < 0.14f * layer.scale.coerceAtLeast(0.7f)
                        }
                        onSelectLayer(hit?.id)
                    }
                )
            }
            .pointerInput(Unit) {
                awaitEachGesture {
                    val firstDown = awaitFirstDown(requireUnconsumed = false)
                    val rect = latestImgRect ?: return@awaitEachGesture
                    val tool = latestTool

                    fun toNorm(pos: Offset): NormalizedPoint = NormalizedPoint(
                        ((pos.x - rect.left) / rect.width()).coerceIn(0f, 1f),
                        ((pos.y - rect.top) / rect.height()).coerceIn(0f, 1f)
                    )

                    val startNorm = toNorm(firstDown.position)

                    // Helper for single-finger stroke with 2-finger pinch/pan fallback
                    suspend fun AwaitPointerEventScope.handleBrushOrPan(
                        onStart: (NormalizedPoint) -> Unit,
                        onAppend: (NormalizedPoint) -> Unit,
                        onCommit: () -> Unit
                    ) {
                        var switchedToPan = false
                        onStart(startNorm)
                        do {
                            val event = awaitPointerEvent()
                            val pressedCount = event.changes.count { it.pressed }
                            if (pressedCount >= 2) {
                                switchedToPan = true
                                val zoomDelta = event.calculateZoom()
                                val pan = event.calculatePan()
                                if (zoomDelta != 1f || pan != Offset.Zero) {
                                    zoom = (zoom * zoomDelta).coerceIn(0.6f, 5f)
                                    panX += pan.x
                                    panY += pan.y
                                }
                                event.changes.forEach { if (it.pressed) it.consume() }
                            } else if (!switchedToPan) {
                                val pt = event.changes.firstOrNull { it.id == firstDown.id }
                                if (pt != null && pt.pressed) {
                                    pt.consume()
                                    onAppend(toNorm(pt.position))
                                }
                            }
                        } while (event.changes.any { it.pressed })
                        if (!switchedToPan) {
                            onCommit()
                        }
                    }

                    // Mode 1: Paint
                    if (tool == EditorTool.PAINT) {
                        handleBrushOrPan(onStartPaint, onAppendPaint, onCommitPaint)
                        return@awaitEachGesture
                    }

                    // Mode 1b: Retouch (AI Erase / Spot Heal / Red-Eye / Clone)
                    if (tool == EditorTool.RETOUCH) {
                        handleBrushOrPan(onStartRetouch, onAppendRetouch, onCommitRetouch)
                        return@awaitEachGesture
                    }

                    // Mode 1c: Mosaic / Censor
                    if (tool == EditorTool.MOSAIC) {
                        handleBrushOrPan(onStartMosaic, onAppendMosaic, onCommitMosaic)
                        return@awaitEachGesture
                    }

                    // Mode 1d: Selective Effect Brush Mask
                    if (tool == EditorTool.EFFECTS && latestMaskingEffect) {
                        handleBrushOrPan(onStartEffectMask, onAppendEffectMask, onCommitEffectMask)
                        return@awaitEachGesture
                    }

                    // Mode 2: Warp (with 2-finger zoom/pan support)
                    if (tool == EditorTool.WARP) {
                        var prev = startNorm
                        var switchedToPan = false
                        do {
                            val event = awaitPointerEvent()
                            if (event.changes.count { it.pressed } >= 2) {
                                switchedToPan = true
                                val zoomDelta = event.calculateZoom()
                                val pan = event.calculatePan()
                                if (zoomDelta != 1f || pan != Offset.Zero) {
                                    zoom = (zoom * zoomDelta).coerceIn(0.6f, 5f)
                                    panX += pan.x
                                    panY += pan.y
                                }
                                event.changes.forEach { if (it.pressed) it.consume() }
                            } else if (!switchedToPan) {
                                val pt = event.changes.firstOrNull { it.id == firstDown.id }
                                if (pt != null && pt.pressed) {
                                    pt.consume()
                                    val cur = toNorm(pt.position)
                                    onStepWarp(cur.x, cur.y, prev.x, prev.y)
                                    prev = cur
                                }
                            }
                        } while (event.changes.any { it.pressed })
                        onCommitWarp()
                        return@awaitEachGesture
                    }

                    // Mode 3: Crop handles
                    if (tool == EditorTool.CROP) {
                        val t = latestSnapshot.transform
                        var cl = t.cropLeft
                        var ct = t.cropTop
                        var cr = t.cropRight
                        var cb = t.cropBottom
                        val nearL = kotlin.math.abs(startNorm.x - cl) < 0.08f
                        val nearR = kotlin.math.abs(startNorm.x - cr) < 0.08f
                        val nearT = kotlin.math.abs(startNorm.y - ct) < 0.08f
                        val nearB = kotlin.math.abs(startNorm.y - cb) < 0.08f
                        var prevPos = firstDown.position

                        do {
                            val event = awaitPointerEvent()
                            val pt = event.changes.firstOrNull { it.id == firstDown.id }
                            if (pt != null && pt.pressed) {
                                pt.consume()
                                val dx = (pt.position.x - prevPos.x) / rect.width()
                                val dy = (pt.position.y - prevPos.y) / rect.height()
                                prevPos = pt.position
                                if (nearL) cl = (cl + dx).coerceIn(0f, cr - 0.1f)
                                if (nearR) cr = (cr + dx).coerceIn(cl + 0.1f, 1f)
                                if (nearT) ct = (ct + dy).coerceIn(0f, cb - 0.1f)
                                if (nearB) cb = (cb + dy).coerceIn(ct + 0.1f, 1f)
                                onUpdateCrop(cl, ct, cr, cb, false)
                            }
                        } while (event.changes.any { it.pressed })
                        onUpdateCrop(cl, ct, cr, cb, true)
                        return@awaitEachGesture
                    }

                    // Mode 4: Selected overlay manipulation
                    val selLayer = latestSnapshot.layers.firstOrNull { it.id == latestSelectedId }
                    if (selLayer != null && !selLayer.locked) {
                        if (selLayer is WordBalloonLayer &&
                            hypot(startNorm.x - selLayer.tailX, startNorm.y - selLayer.tailY) < 0.07f
                        ) {
                            var currentBalloon: WordBalloonLayer = selLayer
                            do {
                                val event = awaitPointerEvent()
                                val pt = event.changes.firstOrNull { it.id == firstDown.id }
                                if (pt != null && pt.pressed) {
                                    pt.consume()
                                    val n = toNorm(pt.position)
                                    currentBalloon = currentBalloon.copy(tailX = n.x, tailY = n.y)
                                    onUpdateLayer(currentBalloon, false)
                                }
                            } while (event.changes.any { it.pressed })
                            onUpdateLayer(currentBalloon, true)
                            return@awaitEachGesture
                        }

                        if (selLayer is ImageOverlayLayer && latestErasingImage) {
                            val strokePts = mutableListOf<NormalizedPoint>()
                            var currentImg: ImageOverlayLayer = selLayer
                            do {
                                val event = awaitPointerEvent()
                                val pt = event.changes.firstOrNull { it.id == firstDown.id }
                                if (pt != null && pt.pressed) {
                                    pt.consume()
                                    val n = toNorm(pt.position)
                                    val span = 0.75f * currentImg.scale
                                    val lx = ((n.x - currentImg.x) / span + 0.5f).coerceIn(0f, 1f)
                                    val ly = ((n.y - currentImg.y) / span + 0.5f).coerceIn(0f, 1f)
                                    strokePts.add(NormalizedPoint(lx, ly))
                                    val updatedStrokes = selLayer.eraseStrokes + EraseStroke(strokePts.toList(), 0.08f)
                                    currentImg = selLayer.copy(eraseStrokes = updatedStrokes)
                                    onUpdateLayer(currentImg, false)
                                }
                            } while (event.changes.any { it.pressed })
                            onUpdateLayer(currentImg, true)
                            return@awaitEachGesture
                        }

                        val distToLayer = hypot(startNorm.x - selLayer.x, startNorm.y - selLayer.y)
                        if (distToLayer < 0.25f * selLayer.scale.coerceAtLeast(0.8f)) {
                            var working: OverlayLayer = selLayer
                            do {
                                val event = awaitPointerEvent()
                                val pan = event.calculatePan()
                                val zoomDelta = event.calculateZoom()
                                val rotDelta = event.calculateRotation()
                                event.changes.forEach { if (it.pressed) it.consume() }
                                if (pan != Offset.Zero || zoomDelta != 1f || rotDelta != 0f) {
                                    working = working.withCommon(
                                        x = (working.x + pan.x / rect.width()).coerceIn(0.02f, 0.98f),
                                        y = (working.y + pan.y / rect.height()).coerceIn(0.02f, 0.98f),
                                        scale = (working.scale * zoomDelta).coerceIn(0.2f, 4.5f),
                                        rotation = (working.rotation + rotDelta) % 360f
                                    )
                                    onUpdateLayer(working, false)
                                }
                            } while (event.changes.any { it.pressed })
                            onUpdateLayer(working, true)
                            return@awaitEachGesture
                        }
                    }

                    // Mode 5: Canvas pan & zoom
                    do {
                        val event = awaitPointerEvent()
                        val zoomDelta = event.calculateZoom()
                        val pan = event.calculatePan()
                        if (zoomDelta != 1f || pan != Offset.Zero) {
                            zoom = (zoom * zoomDelta).coerceIn(0.6f, 5f)
                            panX += pan.x
                            panY += pan.y
                            event.changes.forEach { if (it.pressed) it.consume() }
                        }
                    } while (event.changes.any { it.pressed })
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val rect = imgRect ?: return@Canvas
            val bmp = displayBmp ?: return@Canvas

            drawIntoCanvas { canvas ->
                val nc: AndroidCanvas = canvas.nativeCanvas
                val checker = AndroidPaint().apply { color = android.graphics.Color.parseColor("#1A1E28") }
                nc.drawRect(rect, checker)
                nc.drawBitmap(bmp, null, rect, AndroidPaint(AndroidPaint.FILTER_BITMAP_FLAG))

                if (!isComparingOriginal) {
                    nc.save()
                    nc.translate(rect.left, rect.top)
                    val allMosaics = if (activeMosaicStroke != null) {
                        snapshot.mosaicStrokes + activeMosaicStroke
                    } else {
                        snapshot.mosaicStrokes
                    }
                    val allStrokes = if (activePaintStroke != null) {
                        snapshot.paintStrokes + activePaintStroke
                    } else {
                        snapshot.paintStrokes
                    }
                    OverlayRenderer.renderOverlaysAndPaint(
                        canvas = nc,
                        width = rect.width(),
                        height = rect.height(),
                        baseBitmap = bmp,
                        mosaicStrokes = allMosaics,
                        paintStrokes = allStrokes,
                        layers = snapshot.layers
                    )

                    // Draw translucent red Smart Erase / Retouch preview strokes
                    val erasePreview = if (activeRetouchStroke != null) {
                        pendingEraseMasks + activeRetouchStroke
                    } else {
                        pendingEraseMasks
                    }
                    if (erasePreview.isNotEmpty()) {
                        drawMaskPreview(
                            nc, rect.width(), rect.height(), erasePreview,
                            android.graphics.Color.argb(135, 255, 61, 110)
                        )
                    }

                    // Draw purple Effect Mask preview while actively brushing
                    if (isMaskingEffect && activeEffectMaskStroke != null) {
                        drawMaskPreview(
                            nc, rect.width(), rect.height(), listOf(activeEffectMaskStroke),
                            android.graphics.Color.argb(120, 124, 108, 255)
                        )
                    }
                    nc.restore()
                }
            }

            // Clone source crosshair
            if (activeTool == EditorTool.RETOUCH && cloneSourcePoint != null && !isComparingOriginal) {
                val cx = rect.left + cloneSourcePoint.x * rect.width()
                val cy = rect.top + cloneSourcePoint.y * rect.height()
                drawCircle(Color(0xFF00D4FF), radius = 18f, center = Offset(cx, cy), style = Stroke(3f))
                drawLine(Color(0xFF00D4FF), Offset(cx - 24f, cy), Offset(cx + 24f, cy), strokeWidth = 2f)
                drawLine(Color(0xFF00D4FF), Offset(cx, cy - 24f), Offset(cx, cy + 24f), strokeWidth = 2f)
            }

            // Selection box & draggable tail handle
            val sel = snapshot.layers.firstOrNull { it.id == selectedLayerId && it.visible }
            if (sel != null && !isComparingOriginal && activeTool != EditorTool.CROP) {
                val cx = rect.left + sel.x * rect.width()
                val cy = rect.top + sel.y * rect.height()
                val halfBox = min(rect.width(), rect.height()) * 0.16f * sel.scale
                drawRect(
                    color = Color(0xFF00D4FF),
                    topLeft = Offset(cx - halfBox, cy - halfBox),
                    size = Size(halfBox * 2f, halfBox * 2f),
                    style = Stroke(width = 3f)
                )
                if (sel is WordBalloonLayer) {
                    val tx = rect.left + sel.tailX * rect.width()
                    val ty = rect.top + sel.tailY * rect.height()
                    drawLine(
                        color = Color(0xFF00D4FF).copy(alpha = 0.6f),
                        start = Offset(cx, cy),
                        end = Offset(tx, ty),
                        strokeWidth = 2f
                    )
                    drawCircle(color = Color(0xFF00D4FF), radius = 16f, center = Offset(tx, ty))
                    drawCircle(color = Color.White, radius = 7f, center = Offset(tx, ty))
                }
            }

            // Crop overlay guide
            if (activeTool == EditorTool.CROP) {
                val t = snapshot.transform
                val cl = rect.left + t.cropLeft * rect.width()
                val ct = rect.top + t.cropTop * rect.height()
                val cr = rect.left + t.cropRight * rect.width()
                val cb = rect.top + t.cropBottom * rect.height()
                drawRect(
                    color = Color(0xFF00D4FF),
                    topLeft = Offset(cl, ct),
                    size = Size(cr - cl, cb - ct),
                    style = Stroke(width = 4f)
                )
                listOf(Offset(cl, ct), Offset(cr, ct), Offset(cl, cb), Offset(cr, cb)).forEach { c ->
                    drawCircle(color = Color(0xFF00D4FF), radius = 12f, center = c)
                }
            }
        }
    }
}

private fun drawMaskPreview(
    canvas: AndroidCanvas,
    width: Float,
    height: Float,
    strokes: List<EraseStroke>,
    argbColor: Int
) {
    val minDim = min(width, height)
    val paint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        style = AndroidPaint.Style.STROKE
        strokeCap = AndroidPaint.Cap.ROUND
        strokeJoin = AndroidPaint.Join.ROUND
        color = argbColor
    }
    for (s in strokes) {
        if (s.points.isEmpty()) continue
        paint.strokeWidth = (s.radius * minDim).coerceAtLeast(4f)
        val path = AndroidPath()
        val p0 = s.points.first()
        path.moveTo(p0.x * width, p0.y * height)
        if (s.points.size == 1) {
            path.lineTo(p0.x * width + 0.5f, p0.y * height + 0.5f)
        } else {
            for (i in 1 until s.points.size) {
                val prev = s.points[i - 1]
                val curr = s.points[i]
                path.quadTo(
                    prev.x * width, prev.y * height,
                    (prev.x + curr.x) * 0.5f * width, (prev.y + curr.y) * 0.5f * height
                )
            }
            val last = s.points.last()
            path.lineTo(last.x * width, last.y * height)
        }
        canvas.drawPath(path, paint)
    }
}
