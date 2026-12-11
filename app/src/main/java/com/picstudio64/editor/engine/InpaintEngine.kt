package com.picstudio64.editor.engine

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import com.picstudio64.editor.model.EraseStroke
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

object InpaintEngine {

    fun smartErase(source: Bitmap, maskStrokes: List<EraseStroke>): Bitmap {
        if (maskStrokes.isEmpty()) return source.copy(Bitmap.Config.ARGB_8888, false)
        return runInpaint(source, maskStrokes, patchSynthesisPasses = 2, maxSolveEdge = 640)
    }

    fun spotHeal(source: Bitmap, stroke: EraseStroke): Bitmap {
        return runInpaint(source, listOf(stroke), patchSynthesisPasses = 1, maxSolveEdge = 800)
    }

    fun fixRedEye(source: Bitmap, stroke: EraseStroke): Bitmap {
        val out = source.copy(Bitmap.Config.ARGB_8888, true)
        val w = out.width
        val h = out.height
        val maskBmp = buildMaskBitmap(w, h, listOf(stroke))
        val px = IntArray(w * h)
        val mPx = IntArray(w * h)
        out.getPixels(px, 0, w, 0, 0, w, h)
        maskBmp.getPixels(mPx, 0, w, 0, 0, w, h)
        maskBmp.recycle()

        for (i in px.indices) {
            if (((mPx[i] ushr 24) and 0xFF) < 64) continue
            val p = px[i]
            val a = (p ushr 24) and 0xFF
            val r = (p ushr 16) and 0xFF
            val g = (p ushr 8) and 0xFF
            val b = p and 0xFF
            val gbAvg = (g + b) * 0.5f
            if (r > 65 && r > gbAvg * 1.35f) {
                val nr = (gbAvg * 0.85f).roundToInt().coerceIn(0, 255)
                val ng = (g * 0.90f).roundToInt().coerceIn(0, 255)
                val nb = (b * 0.90f).roundToInt().coerceIn(0, 255)
                px[i] = (a shl 24) or (nr shl 16) or (ng shl 8) or nb
            }
        }
        out.setPixels(px, 0, w, 0, 0, w, h)
        return out
    }

    fun cloneStamp(
        source: Bitmap,
        stroke: EraseStroke,
        srcNormX: Float,
        srcNormY: Float
    ): Bitmap {
        if (stroke.points.isEmpty()) return source.copy(Bitmap.Config.ARGB_8888, false)
        val out = source.copy(Bitmap.Config.ARGB_8888, true)
        val w = out.width
        val h = out.height
        val dstStart = stroke.points.first()
        val offsetX = ((srcNormX - dstStart.x) * w).roundToInt()
        val offsetY = ((srcNormY - dstStart.y) * h).roundToInt()

        val maskBmp = buildMaskBitmap(w, h, listOf(stroke))
        val srcPx = IntArray(w * h)
        val outPx = IntArray(w * h)
        val mPx = IntArray(w * h)
        source.getPixels(srcPx, 0, w, 0, 0, w, h)
        out.getPixels(outPx, 0, w, 0, 0, w, h)
        maskBmp.getPixels(mPx, 0, w, 0, 0, w, h)
        maskBmp.recycle()

        for (y in 0 until h) {
            val row = y * w
            for (x in 0 until w) {
                val ma = (mPx[row + x] ushr 24) and 0xFF
                if (ma == 0) continue
                val sx = (x + offsetX).coerceIn(0, w - 1)
                val sy = (y + offsetY).coerceIn(0, h - 1)
                val sp = srcPx[sy * w + sx]
                if (ma >= 250) {
                    outPx[row + x] = sp
                } else {
                    val alpha = ma / 255f
                    outPx[row + x] = blendArgb(outPx[row + x], sp, alpha)
                }
            }
        }
        out.setPixels(outPx, 0, w, 0, 0, w, h)
        return out
    }

    private fun runInpaint(
        source: Bitmap,
        maskStrokes: List<EraseStroke>,
        patchSynthesisPasses: Int,
        maxSolveEdge: Int
    ): Bitmap {
        val origW = source.width
        val origH = source.height
        val maxDim = max(origW, origH)
        val scale = if (maxDim > maxSolveEdge) maxSolveEdge.toFloat() / maxDim else 1f
        val sw = (origW * scale).roundToInt().coerceAtLeast(16)
        val sh = (origH * scale).roundToInt().coerceAtLeast(16)

        val workBmp = if (scale < 0.99f) {
            Bitmap.createScaledBitmap(source, sw, sh, true)
        } else {
            source.copy(Bitmap.Config.ARGB_8888, true)
        }

        val maskBmp = buildMaskBitmap(sw, sh, maskStrokes)
        val px = IntArray(sw * sh)
        val maskPx = IntArray(sw * sh)
        workBmp.getPixels(px, 0, sw, 0, 0, sw, sh)
        maskBmp.getPixels(maskPx, 0, sw, 0, 0, sw, sh)
        maskBmp.recycle()

        // Track pixel states: 0 = original valid, 1 = unfilled mask, 2 = filled
        val state = ByteArray(sw * sh)
        var minX = sw; var minY = sh; var maxX = -1; var maxY = -1
        for (y in 0 until sh) {
            val row = y * sw
            for (x in 0 until sw) {
                val idx = row + x
                if (((maskPx[idx] ushr 24) and 0xFF) > 32) {
                    state[idx] = 1
                    if (x < minX) minX = x
                    if (x > maxX) maxX = x
                    if (y < minY) minY = y
                    if (y > maxY) maxY = y
                }
            }
        }

        if (maxX < 0) {
            if (workBmp !== source) workBmp.recycle()
            return source.copy(Bitmap.Config.ARGB_8888, false)
        }

        val pad = 16
        val bx0 = (minX - pad).coerceAtLeast(0)
        val by0 = (minY - pad).coerceAtLeast(0)
        val bx1 = (maxX + pad).coerceAtMost(sw - 1)
        val by1 = (maxY + pad).coerceAtMost(sh - 1)

        // Stage 1: Concentric inward diffusion from valid boundary pixels
        val nextFill = ArrayList<Int>(1024)
        var guard = 0
        while (guard < sw + sh) {
            guard++
            nextFill.clear()
            for (y in by0..by1) {
                val row = y * sw
                for (x in bx0..bx1) {
                    val idx = row + x
                    if (state[idx].toInt() != 1) continue
                    var rSum = 0f; var gSum = 0f; var bSum = 0f; var wSum = 0f
                    for (dy in -1..1) {
                        val ny = y + dy
                        if (ny < 0 || ny >= sh) continue
                        val nRow = ny * sw
                        for (dx in -1..1) {
                            if (dx == 0 && dy == 0) continue
                            val nx = x + dx
                            if (nx < 0 || nx >= sw) continue
                            val nIdx = nRow + nx
                            if (state[nIdx].toInt() != 1) {
                                val weight = if (dx == 0 || dy == 0) 1.0f else 0.707f
                                val c = px[nIdx]
                                rSum += ((c ushr 16) and 0xFF) * weight
                                gSum += ((c ushr 8) and 0xFF) * weight
                                bSum += (c and 0xFF) * weight
                                wSum += weight
                            }
                        }
                    }
                    if (wSum > 0f) {
                        val r = (rSum / wSum).roundToInt().coerceIn(0, 255)
                        val g = (gSum / wSum).roundToInt().coerceIn(0, 255)
                        val b = (bSum / wSum).roundToInt().coerceIn(0, 255)
                        px[idx] = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
                        nextFill.add(idx)
                    }
                }
            }
            if (nextFill.isEmpty()) break
            for (idx in nextFill) state[idx] = 2
        }

        // Stage 2: Local patch-matching texture synthesis over masked region
        if (patchSynthesisPasses > 0) {
            val maskIndices = IntArray(nextFill.size.coerceAtLeast(1))
            val filledList = ArrayList<Int>(4096)
            val candidatePool = ArrayList<Int>(2048)
            for (y in by0..by1) {
                val row = y * sw
                for (x in bx0..bx1) {
                    val idx = row + x
                    if (state[idx].toInt() == 2) {
                        filledList.add(idx)
                    } else if (state[idx].toInt() == 0 && x >= 3 && x < sw - 3 && y >= 3 && y < sh - 3) {
                        // Prefer boundary-adjacent valid pixels as texture donors
                        if (x < minX || x > maxX || y < minY || y > maxY) {
                            if ((x + y) % 3 == 0) candidatePool.add(idx)
                        }
                    }
                }
            }

            if (candidatePool.isNotEmpty() && filledList.isNotEmpty()) {
                val maxCandidates = min(candidatePool.size, 64)
                val candStep = max(1, candidatePool.size / maxCandidates)
                val sampledCands = ArrayList<Int>(maxCandidates)
                var ci = 0
                while (ci < candidatePool.size) {
                    sampledCands.add(candidatePool[ci])
                    ci += candStep
                }

                val workCopy = px.copyOf()
                repeat(patchSynthesisPasses) {
                    for (idx in filledList) {
                        val x = idx % sw
                        val y = idx / sw
                        if (x < 2 || x >= sw - 2 || y < 2 || y >= sh - 2) continue

                        var bestCand = sampledCands[0]
                        var bestErr = Int.MAX_VALUE
                        for (cand in sampledCands) {
                            var err = 0
                            // Compare 3x3 neighborhood color similarity
                            for (dy in -2..2 step 2) {
                                val r1 = (y + dy) * sw + x
                                val r2 = (cand / sw + dy) * sw + (cand % sw)
                                for (dx in -2..2 step 2) {
                                    val c1 = workCopy[r1 + dx]
                                    val c2 = workCopy[r2 + dx]
                                    err += abs(((c1 ushr 16) and 0xFF) - ((c2 ushr 16) and 0xFF)) +
                                        abs(((c1 ushr 8) and 0xFF) - ((c2 ushr 8) and 0xFF)) +
                                        abs((c1 and 0xFF) - (c2 and 0xFF))
                                }
                            }
                            if (err < bestErr) {
                                bestErr = err
                                bestCand = cand
                            }
                        }
                        // Blend 55% of best matching texture pixel into diffusion base
                        px[idx] = blendArgb(workCopy[idx], workCopy[bestCand], 0.55f)
                    }
                    System.arraycopy(px, 0, workCopy, 0, px.size)
                }
            }
        }

        workBmp.setPixels(px, 0, sw, 0, 0, sw, sh)

        // Composite ONLY the masked region back onto full-res copy with soft edge feathering
        val fullOut = source.copy(Bitmap.Config.ARGB_8888, true)
        val scaledInpaint = if (sw != origW || sh != origH) {
            val up = Bitmap.createScaledBitmap(workBmp, origW, origH, true)
            workBmp.recycle()
            up
        } else {
            workBmp
        }
        val fullMask = buildMaskBitmap(origW, origH, maskStrokes, feather = true)
        val canvas = Canvas(fullOut)
        val saveId = canvas.saveLayer(0f, 0f, origW.toFloat(), origH.toFloat(), null)
        canvas.drawBitmap(scaledInpaint, 0f, 0f, null)
        val maskPaint = Paint().apply { xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN) }
        canvas.drawBitmap(fullMask, 0f, 0f, maskPaint)
        canvas.restoreToCount(saveId)

        scaledInpaint.recycle()
        fullMask.recycle()
        return fullOut
    }

    fun buildMaskBitmap(
        width: Int,
        height: Int,
        strokes: List<EraseStroke>,
        feather: Boolean = false
    ): Bitmap {
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val minDim = min(width, height).toFloat()
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
            color = Color.WHITE
        }
        for (s in strokes) {
            if (s.points.isEmpty()) continue
            val strokePx = (s.radius * minDim).coerceAtLeast(4f)
            paint.strokeWidth = strokePx
            if (feather) {
                paint.maskFilter = android.graphics.BlurMaskFilter(
                    max(2f, strokePx * 0.25f),
                    android.graphics.BlurMaskFilter.Blur.NORMAL
                )
            }
            val path = Path()
            val p0 = s.points.first()
            path.moveTo(p0.x * width, p0.y * height)
            if (s.points.size == 1) {
                path.lineTo(p0.x * width + 0.5f, p0.y * height + 0.5f)
            } else {
                for (i in 1 until s.points.size) {
                    val prev = s.points[i - 1]
                    val curr = s.points[i]
                    path.quadTo(
                        prev.x * width,
                        prev.y * height,
                        (prev.x + curr.x) * 0.5f * width,
                        (prev.y + curr.y) * 0.5f * height
                    )
                }
                val last = s.points.last()
                path.lineTo(last.x * width, last.y * height)
            }
            canvas.drawPath(path, paint)
        }
        return bmp
    }

    private fun blendArgb(c1: Int, c2: Int, t: Float): Int {
        val inv = 1f - t
        val a = (((c1 ushr 24) and 0xFF) * inv + ((c2 ushr 24) and 0xFF) * t).roundToInt().coerceIn(0, 255)
        val r = (((c1 ushr 16) and 0xFF) * inv + ((c2 ushr 16) and 0xFF) * t).roundToInt().coerceIn(0, 255)
        val g = (((c1 ushr 8) and 0xFF) * inv + ((c2 ushr 8) and 0xFF) * t).roundToInt().coerceIn(0, 255)
        val b = ((c1 and 0xFF) * inv + (c2 and 0xFF) * t).roundToInt().coerceIn(0, 255)
        return (a shl 24) or (r shl 16) or (g shl 8) or b
    }
}
