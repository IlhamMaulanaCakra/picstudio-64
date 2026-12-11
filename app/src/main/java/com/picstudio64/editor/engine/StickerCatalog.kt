package com.picstudio64.editor.engine

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import com.picstudio64.editor.model.StickerCategory
import com.picstudio64.editor.model.StickerSpec
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

object StickerCatalog {

    val allStickers: List<StickerSpec> = listOf(
        // Comic & Pop
        StickerSpec("pow", "POW!", StickerCategory.COMIC, Color.parseColor("#FFD600"), Color.parseColor("#FF3D57")),
        StickerSpec("bam", "BAM!", StickerCategory.COMIC, Color.parseColor("#00E5FF"), Color.parseColor("#7C6CFF")),
        StickerSpec("omg", "OMG!", StickerCategory.COMIC, Color.parseColor("#FF4081"), Color.parseColor("#FFD600")),
        StickerSpec("starburst", "Starburst", StickerCategory.COMIC, Color.parseColor("#FF9100"), Color.parseColor("#FF3D00")),
        StickerSpec("lightning", "Bolt", StickerCategory.COMIC, Color.parseColor("#FFEE58"), Color.parseColor("#FF8F00")),
        StickerSpec("fire", "Flame", StickerCategory.COMIC, Color.parseColor("#FF6D00"), Color.parseColor("#FFD600")),
        StickerSpec("sparkles", "Sparkles", StickerCategory.COMIC, Color.parseColor("#00E5FF"), Color.parseColor("#FFFFFF")),

        // Shapes & Frames
        StickerSpec("heart", "Heart", StickerCategory.SHAPES, Color.parseColor("#FF3D6E"), Color.parseColor("#FF8FA3")),
        StickerSpec("star", "Star", StickerCategory.SHAPES, Color.parseColor("#FFD600"), Color.parseColor("#FF9100")),
        StickerSpec("arrow", "Arrow", StickerCategory.SHAPES, Color.parseColor("#00E676"), Color.parseColor("#00B0FF")),
        StickerSpec("badge", "Verified", StickerCategory.SHAPES, Color.parseColor("#2979FF"), Color.WHITE),
        StickerSpec("ribbon", "Banner", StickerCategory.SHAPES, Color.parseColor("#7C6CFF"), Color.parseColor("#FFD600")),
        StickerSpec("polaroid", "Polaroid", StickerCategory.SHAPES, Color.WHITE, Color.parseColor("#1C2029")),
        StickerSpec("neon_ring", "Neon Ring", StickerCategory.SHAPES, Color.parseColor("#00D4FF"), Color.parseColor("#FF2E93")),

        // Fun & Props
        StickerSpec("sunglasses", "Shades", StickerCategory.PROPS, Color.parseColor("#14171F"), Color.parseColor("#00D4FF")),
        StickerSpec("crown", "Crown", StickerCategory.PROPS, Color.parseColor("#FFD600"), Color.parseColor("#FF3D57")),
        StickerSpec("mustache", "Mustache", StickerCategory.PROPS, Color.parseColor("#3E2723"), Color.parseColor("#6D4C41")),
        StickerSpec("tophat", "Top Hat", StickerCategory.PROPS, Color.parseColor("#1A1D26"), Color.parseColor("#FF3D57")),
        StickerSpec("censor", "CENSORED", StickerCategory.PROPS, Color.BLACK, Color.parseColor("#FF3D57")),
        StickerSpec("wings", "Wings", StickerCategory.PROPS, Color.WHITE, Color.parseColor("#80D8FF")),
        StickerSpec("music", "Music", StickerCategory.PROPS, Color.parseColor("#7C6CFF"), Color.parseColor("#00E5FF")),

        // Emoji Stickers
        StickerSpec("emoji:😂", "😂", StickerCategory.EMOJI, Color.WHITE, Color.BLACK),
        StickerSpec("emoji:🔥", "🔥", StickerCategory.EMOJI, Color.WHITE, Color.BLACK),
        StickerSpec("emoji:❤️", "❤️", StickerCategory.EMOJI, Color.WHITE, Color.BLACK),
        StickerSpec("emoji:😎", "😎", StickerCategory.EMOJI, Color.WHITE, Color.BLACK),
        StickerSpec("emoji:✨", "✨", StickerCategory.EMOJI, Color.WHITE, Color.BLACK),
        StickerSpec("emoji:👑", "👑", StickerCategory.EMOJI, Color.WHITE, Color.BLACK),
        StickerSpec("emoji:💯", "💯", StickerCategory.EMOJI, Color.WHITE, Color.BLACK),
        StickerSpec("emoji:🎉", "🎉", StickerCategory.EMOJI, Color.WHITE, Color.BLACK),
        StickerSpec("emoji:🚀", "🚀", StickerCategory.EMOJI, Color.WHITE, Color.BLACK),
        StickerSpec("emoji:⚡", "⚡", StickerCategory.EMOJI, Color.WHITE, Color.BLACK),
        StickerSpec("emoji:💀", "💀", StickerCategory.EMOJI, Color.WHITE, Color.BLACK),
        StickerSpec("emoji:🤯", "🤯", StickerCategory.EMOJI, Color.WHITE, Color.BLACK),
        StickerSpec("emoji:🫶", "🫶", StickerCategory.EMOJI, Color.WHITE, Color.BLACK),
        StickerSpec("emoji:⭐", "⭐", StickerCategory.EMOJI, Color.WHITE, Color.BLACK),
        StickerSpec("emoji:🌈", "🌈", StickerCategory.EMOJI, Color.WHITE, Color.BLACK),
        StickerSpec("emoji:🎯", "🎯", StickerCategory.EMOJI, Color.WHITE, Color.BLACK),
        StickerSpec("emoji:💬", "💬", StickerCategory.EMOJI, Color.WHITE, Color.BLACK),
        StickerSpec("emoji:🎵", "🎵", StickerCategory.EMOJI, Color.WHITE, Color.BLACK)
    )

    fun drawSticker(
        canvas: Canvas,
        stickerId: String,
        size: Float,
        primaryColor: Int,
        secondaryColor: Int
    ) {
        if (stickerId.startsWith("emoji:")) {
            val emoji = stickerId.removePrefix("emoji:")
            val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                textAlign = Paint.Align.CENTER
                textSize = size * 0.78f
            }
            canvas.drawText(emoji, 0f, -(tp.descent() + tp.ascent()) / 2f, tp)
            return
        }
        val half = size / 2f
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = primaryColor
        }
        val secPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = secondaryColor
        }
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = size * 0.035f
            strokeJoin = Paint.Join.ROUND
            strokeCap = Paint.Cap.ROUND
            color = Color.BLACK
        }

        when (stickerId) {
            "pow", "bam", "omg" -> {
                val label = stickerId.uppercase() + "!"
                val burst = createStarPath(14, half * 0.96f, half * 0.62f)
                canvas.drawPath(burst, secPaint)
                canvas.drawPath(burst, strokePaint)
                val inner = createStarPath(14, half * 0.78f, half * 0.50f)
                canvas.drawPath(inner, fillPaint)

                val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.WHITE
                    textAlign = Paint.Align.CENTER
                    textSize = size * 0.25f
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD_ITALIC)
                }
                val tsp = Paint(tp).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = size * 0.045f
                    color = Color.BLACK
                }
                val ty = -(tp.descent() + tp.ascent()) / 2f
                canvas.save()
                canvas.rotate(-8f)
                canvas.drawText(label, 0f, ty, tsp)
                canvas.drawText(label, 0f, ty, tp)
                canvas.restore()
            }

            "starburst" -> {
                val p = createStarPath(16, half * 0.96f, half * 0.48f)
                canvas.drawPath(p, fillPaint)
                canvas.drawPath(p, strokePaint)
                val inner = createStarPath(16, half * 0.56f, half * 0.26f)
                canvas.drawPath(inner, secPaint)
            }

            "lightning" -> {
                val p = Path().apply {
                    moveTo(half * 0.15f, -half * 0.9f)
                    lineTo(-half * 0.45f, half * 0.08f)
                    lineTo(-half * 0.02f, half * 0.08f)
                    lineTo(-half * 0.2f, half * 0.92f)
                    lineTo(half * 0.48f, -half * 0.08f)
                    lineTo(half * 0.05f, -half * 0.08f)
                    close()
                }
                canvas.drawPath(p, fillPaint)
                strokePaint.color = secondaryColor
                canvas.drawPath(p, strokePaint)
            }

            "fire" -> {
                val outer = Path().apply {
                    moveTo(0f, -half * 0.9f)
                    cubicTo(half * 0.4f, -half * 0.4f, half * 0.78f, half * 0.1f, half * 0.55f, half * 0.65f)
                    cubicTo(half * 0.35f, half * 0.92f, -half * 0.35f, half * 0.92f, -half * 0.55f, half * 0.65f)
                    cubicTo(-half * 0.78f, half * 0.1f, -half * 0.3f, -half * 0.35f, 0f, -half * 0.9f)
                    close()
                }
                canvas.drawPath(outer, fillPaint)
                canvas.drawPath(outer, strokePaint)
                val inner = Path().apply {
                    moveTo(0f, -half * 0.3f)
                    cubicTo(half * 0.25f, 0f, half * 0.35f, half * 0.45f, 0f, half * 0.72f)
                    cubicTo(-half * 0.35f, half * 0.45f, -half * 0.25f, 0f, 0f, -half * 0.3f)
                    close()
                }
                canvas.drawPath(inner, secPaint)
            }

            "sparkles" -> {
                val big = createFourPointStar(0f, 0f, half * 0.75f, half * 0.2f)
                canvas.drawPath(big, fillPaint)
                val s1 = createFourPointStar(-half * 0.55f, -half * 0.5f, half * 0.32f, half * 0.09f)
                val s2 = createFourPointStar(half * 0.58f, half * 0.48f, half * 0.28f, half * 0.08f)
                canvas.drawPath(s1, secPaint)
                canvas.drawPath(s2, secPaint)
            }

            "heart" -> {
                val p = Path().apply {
                    moveTo(0f, half * 0.78f)
                    cubicTo(-half * 1.15f, half * 0.12f, -half * 0.95f, -half * 0.85f, 0f, -half * 0.32f)
                    cubicTo(half * 0.95f, -half * 0.85f, half * 1.15f, half * 0.12f, 0f, half * 0.78f)
                    close()
                }
                fillPaint.shader = LinearGradient(
                    0f, -half, 0f, half, primaryColor, secondaryColor, Shader.TileMode.CLAMP
                )
                canvas.drawPath(p, fillPaint)
                canvas.drawPath(p, strokePaint)
            }

            "star" -> {
                val p = createStarPath(5, half * 0.92f, half * 0.42f)
                fillPaint.shader = LinearGradient(
                    0f, -half, 0f, half, primaryColor, secondaryColor, Shader.TileMode.CLAMP
                )
                canvas.drawPath(p, fillPaint)
                canvas.drawPath(p, strokePaint)
            }

            "arrow" -> {
                val p = Path().apply {
                    moveTo(-half * 0.85f, -half * 0.26f)
                    lineTo(half * 0.15f, -half * 0.26f)
                    lineTo(half * 0.15f, -half * 0.62f)
                    lineTo(half * 0.9f, 0f)
                    lineTo(half * 0.15f, half * 0.62f)
                    lineTo(half * 0.15f, half * 0.26f)
                    lineTo(-half * 0.85f, half * 0.26f)
                    close()
                }
                canvas.drawPath(p, fillPaint)
                canvas.drawPath(p, strokePaint)
            }

            "badge" -> {
                val p = createStarPath(12, half * 0.9f, half * 0.72f)
                canvas.drawPath(p, fillPaint)
                canvas.drawPath(p, strokePaint)
                val check = Path().apply {
                    moveTo(-half * 0.34f, half * 0.02f)
                    lineTo(-half * 0.08f, half * 0.30f)
                    lineTo(half * 0.38f, -half * 0.26f)
                }
                val cp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = size * 0.1f
                    strokeCap = Paint.Cap.ROUND
                    strokeJoin = Paint.Join.ROUND
                    color = secondaryColor
                }
                canvas.drawPath(check, cp)
            }

            "ribbon" -> {
                val rect = RectF(-half * 0.88f, -half * 0.28f, half * 0.88f, half * 0.28f)
                canvas.drawRoundRect(rect, half * 0.1f, half * 0.1f, fillPaint)
                canvas.drawRoundRect(rect, half * 0.1f, half * 0.1f, strokePaint)
                val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = secondaryColor
                    textAlign = Paint.Align.CENTER
                    textSize = size * 0.19f
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                }
                canvas.drawText("AWESOME", 0f, -(tp.descent() + tp.ascent()) / 2f, tp)
            }

            "polaroid" -> {
                val outer = RectF(-half * 0.82f, -half * 0.92f, half * 0.82f, half * 0.92f)
                canvas.drawRoundRect(outer, half * 0.06f, half * 0.06f, fillPaint)
                canvas.drawRoundRect(outer, half * 0.06f, half * 0.06f, strokePaint)
                val inner = RectF(-half * 0.68f, -half * 0.76f, half * 0.68f, half * 0.44f)
                canvas.drawRect(inner, secPaint)
            }

            "neon_ring" -> {
                val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = size * 0.08f
                    shader = LinearGradient(-half, -half, half, half, primaryColor, secondaryColor, Shader.TileMode.CLAMP)
                }
                canvas.drawCircle(0f, 0f, half * 0.76f, p)
            }

            "sunglasses" -> {
                val left = RectF(-half * 0.88f, -half * 0.28f, -half * 0.08f, half * 0.28f)
                val right = RectF(half * 0.08f, -half * 0.28f, half * 0.88f, half * 0.28f)
                canvas.drawRoundRect(left, half * 0.16f, half * 0.16f, fillPaint)
                canvas.drawRoundRect(right, half * 0.16f, half * 0.16f, fillPaint)
                val bridge = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = size * 0.06f
                    color = primaryColor
                }
                canvas.drawLine(-half * 0.1f, -half * 0.12f, half * 0.1f, -half * 0.12f, bridge)
                val glint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = size * 0.045f
                    strokeCap = Paint.Cap.ROUND
                    color = secondaryColor
                }
                canvas.drawLine(-half * 0.72f, -half * 0.12f, -half * 0.46f, half * 0.14f, glint)
                canvas.drawLine(half * 0.24f, -half * 0.12f, half * 0.50f, half * 0.14f, glint)
            }

            "crown" -> {
                val p = Path().apply {
                    moveTo(-half * 0.8f, half * 0.55f)
                    lineTo(-half * 0.88f, -half * 0.42f)
                    lineTo(-half * 0.35f, half * 0.05f)
                    lineTo(0f, -half * 0.65f)
                    lineTo(half * 0.35f, half * 0.05f)
                    lineTo(half * 0.88f, -half * 0.42f)
                    lineTo(half * 0.8f, half * 0.55f)
                    close()
                }
                canvas.drawPath(p, fillPaint)
                canvas.drawPath(p, strokePaint)
                canvas.drawCircle(0f, -half * 0.68f, half * 0.1f, secPaint)
                canvas.drawCircle(-half * 0.88f, -half * 0.45f, half * 0.09f, secPaint)
                canvas.drawCircle(half * 0.88f, -half * 0.45f, half * 0.09f, secPaint)
            }

            "mustache" -> {
                val p = Path().apply {
                    moveTo(0f, -half * 0.08f)
                    cubicTo(-half * 0.25f, -half * 0.4f, -half * 0.72f, -half * 0.12f, -half * 0.88f, half * 0.15f)
                    cubicTo(-half * 0.62f, half * 0.42f, -half * 0.22f, half * 0.24f, 0f, half * 0.12f)
                    cubicTo(half * 0.22f, half * 0.24f, half * 0.62f, half * 0.42f, half * 0.88f, half * 0.15f)
                    cubicTo(half * 0.72f, -half * 0.12f, half * 0.25f, -half * 0.4f, 0f, -half * 0.08f)
                    close()
                }
                canvas.drawPath(p, fillPaint)
                canvas.drawPath(p, strokePaint)
            }

            "tophat" -> {
                val crown = RectF(-half * 0.54f, -half * 0.82f, half * 0.54f, half * 0.35f)
                canvas.drawRoundRect(crown, half * 0.08f, half * 0.08f, fillPaint)
                val band = RectF(-half * 0.54f, half * 0.05f, half * 0.54f, half * 0.28f)
                canvas.drawRect(band, secPaint)
                val brim = RectF(-half * 0.92f, half * 0.26f, half * 0.92f, half * 0.48f)
                canvas.drawRoundRect(brim, half * 0.1f, half * 0.1f, fillPaint)
            }

            "censor" -> {
                val bar = RectF(-half * 0.92f, -half * 0.32f, half * 0.92f, half * 0.32f)
                canvas.drawRect(bar, fillPaint)
                val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = secondaryColor
                    textAlign = Paint.Align.CENTER
                    textSize = size * 0.19f
                    typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                }
                canvas.drawText("CENSORED", 0f, -(tp.descent() + tp.ascent()) / 2f, tp)
            }

            "wings" -> {
                for (sign in listOf(-1f, 1f)) {
                    canvas.save()
                    canvas.scale(sign, 1f)
                    val wing = Path().apply {
                        moveTo(half * 0.12f, half * 0.2f)
                        cubicTo(half * 0.35f, -half * 0.75f, half * 0.95f, -half * 0.65f, half * 0.92f, -half * 0.1f)
                        cubicTo(half * 0.78f, half * 0.25f, half * 0.45f, half * 0.45f, half * 0.12f, half * 0.2f)
                        close()
                    }
                    canvas.drawPath(wing, fillPaint)
                    strokePaint.color = secondaryColor
                    canvas.drawPath(wing, strokePaint)
                    canvas.restore()
                }
            }

            "music" -> {
                val stem = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = size * 0.08f
                    strokeCap = Paint.Cap.ROUND
                    color = primaryColor
                }
                canvas.drawOval(RectF(-half * 0.65f, half * 0.2f, -half * 0.15f, half * 0.6f), fillPaint)
                canvas.drawOval(RectF(half * 0.12f, half * 0.05f, half * 0.62f, half * 0.45f), secPaint)
                canvas.drawLine(-half * 0.18f, half * 0.35f, -half * 0.18f, -half * 0.55f, stem)
                canvas.drawLine(half * 0.59f, half * 0.2f, half * 0.59f, -half * 0.68f, stem)
                canvas.drawLine(-half * 0.18f, -half * 0.55f, half * 0.59f, -half * 0.68f, stem)
            }
        }
    }

    private fun createStarPath(points: Int, outerR: Float, innerR: Float): Path {
        val path = Path()
        val total = points * 2
        for (i in 0 until total) {
            val r = if (i % 2 == 0) outerR else innerR
            val angle = (i * PI / points) - PI / 2.0
            val x = (cos(angle) * r).toFloat()
            val y = (sin(angle) * r).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        return path
    }

    private fun createFourPointStar(cx: Float, cy: Float, outerR: Float, innerR: Float): Path {
        val path = Path()
        for (i in 0 until 8) {
            val r = if (i % 2 == 0) outerR else innerR
            val angle = i * PI / 4.0
            val x = cx + (cos(angle) * r).toFloat()
            val y = cy + (sin(angle) * r).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        return path
    }
}
