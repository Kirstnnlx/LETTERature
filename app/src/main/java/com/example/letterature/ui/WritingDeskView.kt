package com.example.letterature.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.util.AttributeSet
import android.view.View

class WritingDeskView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private val paint = Paint(
        Paint.ANTI_ALIAS_FLAG
    )

    init {

        isClickable = false
        isFocusable = false

        importantForAccessibility =
            IMPORTANT_FOR_ACCESSIBILITY_NO
    }

    override fun onDraw(canvas: Canvas) {

        super.onDraw(canvas)

        val drawingWidth = 190f
        val drawingHeight = 200f

        val scale = minOf(
            width / drawingWidth,
            height / drawingHeight
        )

        if (scale <= 0f) return

        canvas.save()

        canvas.translate(
            (width - drawingWidth * scale) / 2f,
            (height - drawingHeight * scale) / 2f
        )

        canvas.scale(scale, scale)

        drawSparkles(canvas)
        drawDeskShadow(canvas)
        drawStationery(canvas)
        drawCoffee(canvas)
        drawEnvelope(canvas)
        drawPen(canvas)

        canvas.restore()
    }

    // SOFT DECORATIVE SHADOW

    private fun drawDeskShadow(canvas: Canvas) {

        fill("#251B30")

        paint.alpha = 150

        canvas.drawOval(
            RectF(12f, 174f, 183f, 190f),
            paint
        )

        paint.alpha = 255
    }

    // VINTAGE STATIONERY SHEET

    private fun drawStationery(canvas: Canvas) {

        canvas.save()

        canvas.rotate(
            -12f,
            77f,
            102f
        )

        // Paper shadow.

        fill("#211729")

        paint.alpha = 100

        canvas.drawRoundRect(
            RectF(34f, 35f, 128f, 162f),
            4f,
            4f,
            paint
        )

        paint.alpha = 255

        // Back paper layer.

        fill("#C4A98A")

        canvas.drawRoundRect(
            RectF(31f, 32f, 125f, 159f),
            3f,
            3f,
            paint
        )

        // Main stationery.

        fill("#FAEDDA")

        paint.shader = LinearGradient(
            28f,
            29f,
            121f,
            154f,
            Color.parseColor("#FFF6E7"),
            Color.parseColor("#E4CEB0"),
            Shader.TileMode.CLAMP
        )

        canvas.drawRoundRect(
            RectF(28f, 28f, 122f, 155f),
            3f,
            3f,
            paint
        )

        paint.shader = null

        // Decorative paper border.

        stroke("#CBB397", 0.8f)

        canvas.drawRoundRect(
            RectF(35f, 35f, 115f, 148f),
            2f,
            2f,
            paint
        )

        // Handwritten introduction.

        fill("#795548")

        paint.typeface = Typeface.create(
            "serif",
            Typeface.ITALIC
        )

        paint.textSize = 14f

        canvas.drawText(
            "Dear...",
            42f,
            54f,
            paint
        )

        // Writing lines.

        stroke("#CFB99F", 0.9f)

        repeat(6) { index ->

            val y = 68f + index * 11f

            canvas.drawLine(
                41f,
                y,
                110f,
                y,
                paint
            )
        }

        // Small handwritten flourish.

        stroke("#943D46", 1.1f)

        val flourish = Path().apply {

            moveTo(44f, 139f)

            cubicTo(
                56f, 127f,
                66f, 147f,
                78f, 134f
            )

            quadTo(
                84f, 130f,
                93f, 135f
            )
        }

        canvas.drawPath(
            flourish,
            paint
        )

        canvas.restore()
    }

    // COFFEE CUP AND SAUCER

    private fun drawCoffee(canvas: Canvas) {

        val cx = 152f
        val cy = 61f

        fill("#251B30")

        paint.alpha = 110

        canvas.drawCircle(
            cx + 3f,
            cy + 5f,
            28f,
            paint
        )

        paint.alpha = 255

        // Saucer.

        fill("#D3BDA3")

        canvas.drawCircle(
            cx,
            cy,
            27f,
            paint
        )

        stroke("#B79B79", 0.8f)

        canvas.drawCircle(
            cx,
            cy,
            24f,
            paint
        )

        // Cup handle.

        stroke("#FAF5EC", 6f)

        canvas.drawOval(
            RectF(
                cx + 15f,
                cy - 9f,
                cx + 34f,
                cy + 9f
            ),
            paint
        )

        // Cup body.

        fill("#FAF5EC")

        canvas.drawCircle(
            cx,
            cy,
            21f,
            paint
        )

        // Coffee.

        fill("#9D7155")

        canvas.drawCircle(
            cx,
            cy,
            16f,
            paint
        )

        fill("#805A43")

        canvas.drawCircle(
            cx,
            cy,
            13f,
            paint
        )

        // Heart-shaped latte art.

        fill("#EADCC7")

        val heart = Path().apply {

            moveTo(cx, cy + 11f)

            cubicTo(
                cx - 22f, cy - 5f,
                cx - 8f, cy - 15f,
                cx, cy - 5f
            )

            cubicTo(
                cx + 8f, cy - 15f,
                cx + 22f, cy - 5f,
                cx, cy + 11f
            )

            close()
        }

        canvas.drawPath(
            heart,
            paint
        )
    }

    // SEALED VINTAGE ENVELOPE

    private fun drawEnvelope(canvas: Canvas) {

        canvas.save()

        canvas.rotate(
            13f,
            136f,
            144f
        )

        val left = 88f
        val top = 112f
        val right = 184f
        val bottom = 174f
        val centerX = 136f

        // Envelope shadow.

        fill("#211729")

        paint.alpha = 100

        canvas.drawRoundRect(
            RectF(
                left + 3f,
                top + 4f,
                right + 3f,
                bottom + 4f
            ),
            4f,
            4f,
            paint
        )

        paint.alpha = 255

        // Main envelope body.

        fill("#C7AA87")

        canvas.drawRoundRect(
            RectF(left, top, right, bottom),
            4f,
            4f,
            paint
        )

        // Bottom fold.

        val bottomFold = Path().apply {

            moveTo(left + 1f, bottom - 2f)

            lineTo(
                centerX,
                top + 25f
            )

            lineTo(right - 1f, bottom - 2f)
            lineTo(right - 4f, bottom)
            lineTo(left + 4f, bottom)

            close()
        }

        fill("#EADCC7")

        canvas.drawPath(
            bottomFold,
            paint
        )

        stroke("#B79B79", 0.9f)

        canvas.drawPath(
            bottomFold,
            paint
        )

        // Top flap.

        val topFlap = Path().apply {

            moveTo(left + 1f, top + 1f)
            lineTo(right - 1f, top + 1f)

            lineTo(
                centerX + 5f,
                top + 36f
            )

            quadTo(
                centerX,
                top + 41f,
                centerX - 5f,
                top + 36f
            )

            close()
        }

        fill("#FFF6E7")

        canvas.drawPath(
            topFlap,
            paint
        )

        stroke("#B79B79", 0.9f)

        canvas.drawPath(
            topFlap,
            paint
        )

        // Wax seal.

        val sealY = top + 37f

        fill("#702B34")

        canvas.drawCircle(
            centerX,
            sealY + 2f,
            13f,
            paint
        )

        fill("#943D46")

        canvas.drawCircle(
            centerX,
            sealY,
            13f,
            paint
        )

        stroke("#C08077", 1.1f)

        canvas.drawCircle(
            centerX,
            sealY,
            10f,
            paint
        )

        // Heart impression.

        fill("#E8B7AA")

        val heart = Path().apply {

            moveTo(
                centerX,
                sealY + 7f
            )

            cubicTo(
                centerX - 15f, sealY - 3f,
                centerX - 5f, sealY - 9f,
                centerX, sealY - 2f
            )

            cubicTo(
                centerX + 5f, sealY - 9f,
                centerX + 15f, sealY - 3f,
                centerX, sealY + 7f
            )

            close()
        }

        canvas.drawPath(
            heart,
            paint
        )

        canvas.restore()
    }

    // BURGUNDY FOUNTAIN PEN

    private fun drawPen(canvas: Canvas) {

        canvas.save()

        canvas.rotate(
            -28f,
            25f,
            114f
        )

        // Pen body.

        fill("#943D46")

        canvas.drawRoundRect(
            RectF(20f, 54f, 30f, 158f),
            4f,
            4f,
            paint
        )

        // Gold accents.

        fill("#D1AF7E")

        canvas.drawRect(
            20f,
            68f,
            30f,
            72f,
            paint
        )

        canvas.drawRect(
            20f,
            143f,
            30f,
            147f,
            paint
        )

        // Pen clip.

        stroke("#D1AF7E", 2f)

        canvas.drawLine(
            28f,
            59f,
            28f,
            82f,
            paint
        )

        // Fountain pen nib.

        fill("#D1AF7E")

        val nib = Path().apply {

            moveTo(20f, 155f)
            lineTo(30f, 155f)
            lineTo(25f, 171f)

            close()
        }

        canvas.drawPath(
            nib,
            paint
        )

        stroke("#795548", 0.8f)

        canvas.drawLine(
            25f,
            158f,
            25f,
            168f,
            paint
        )

        canvas.restore()
    }

    // ANTIQUE GOLD SPARKLES

    private fun drawSparkles(canvas: Canvas) {

        drawSparkle(
            canvas,
            28f,
            20f,
            8f
        )

        drawSparkle(
            canvas,
            163f,
            15f,
            11f
        )

        drawSparkle(
            canvas,
            103f,
            16f,
            4f
        )

        fill("#D1AF7E")

        canvas.drawCircle(
            179f,
            94f,
            2f,
            paint
        )
    }

    private fun drawSparkle(
        canvas: Canvas,
        x: Float,
        y: Float,
        radius: Float
    ) {

        fill("#D1AF7E")

        val path = Path().apply {

            moveTo(x, y - radius)

            lineTo(
                x + radius * 0.25f,
                y - radius * 0.25f
            )

            lineTo(x + radius, y)

            lineTo(
                x + radius * 0.25f,
                y + radius * 0.25f
            )

            lineTo(x, y + radius)

            lineTo(
                x - radius * 0.25f,
                y + radius * 0.25f
            )

            lineTo(x - radius, y)

            lineTo(
                x - radius * 0.25f,
                y - radius * 0.25f
            )

            close()
        }

        canvas.drawPath(
            path,
            paint
        )
    }

    // PAINT HELPERS

    private fun fill(color: String) {

        paint.reset()

        paint.isAntiAlias = true
        paint.style = Paint.Style.FILL
        paint.color = Color.parseColor(color)
    }

    private fun stroke(
        color: String,
        width: Float
    ) {

        paint.reset()

        paint.isAntiAlias = true
        paint.style = Paint.Style.STROKE
        paint.color = Color.parseColor(color)
        paint.strokeWidth = width
        paint.strokeCap = Paint.Cap.ROUND
        paint.strokeJoin = Paint.Join.ROUND
    }
}
