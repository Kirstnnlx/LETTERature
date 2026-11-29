package com.example.letterature.ui

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.drawable.Drawable

class ArchiveIconDrawable(
    private val type: ArchiveCardView.ArchiveType
) : Drawable() {

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    private var drawableAlpha = 255

    private var drawableColorFilter: ColorFilter? = null

    override fun draw(canvas: Canvas) {

        val scale = minOf(
            bounds.width() / 64f,
            bounds.height() / 64f
        )

        if (scale <= 0f) return

        canvas.save()

        canvas.translate(
            bounds.left + (bounds.width() - 64f * scale) / 2f,
            bounds.top + (bounds.height() - 64f * scale) / 2f
        )

        canvas.scale(scale, scale)

        when (type) {

            ArchiveCardView.ArchiveType.DRAFTS ->
                drawDrafts(canvas)

            ArchiveCardView.ArchiveType.RECEIVED ->
                drawReceived(canvas)

            ArchiveCardView.ArchiveType.SENT ->
                drawSent(canvas)

            ArchiveCardView.ArchiveType.FAVORITES ->
                drawFavorites(canvas)
        }

        canvas.restore()
    }

    // DRAFTS: PARCHMENT AND PENCIL

    private fun drawDrafts(canvas: Canvas) {

        canvas.save()

        canvas.rotate(-9f, 30f, 30f)

        roundedRect(
            canvas,
            12f, 8f, 47f, 55f,
            3f,
            "#D5B88D"
        )

        canvas.restore()

        val paper = Path().apply {

            moveTo(14f, 5f)

            lineTo(39f, 5f)

            lineTo(50f, 16f)

            lineTo(50f, 56f)

            lineTo(14f, 56f)

            close()
        }

        coloredPath(
            canvas,
            paper,
            "#F4E7CA",
            "#BFA47B"
        )

        val foldedCorner = Path().apply {

            moveTo(39f, 5f)

            lineTo(39f, 16f)

            lineTo(50f, 16f)

            close()
        }

        coloredPath(
            canvas,
            foldedCorner,
            "#DDC29B",
            "#BFA47B"
        )

        for (y in listOf(23f, 30f, 37f, 44f)) {

            line(
                canvas,
                21f, y,
                if (y == 44f) 36f else 42f, y,
                "#BA9A74"
            )
        }

        canvas.save()

        canvas.rotate(34f, 46f, 39f)

        roundedRect(
            canvas,
            43f, 19f, 50f, 50f,
            2f,
            "#BB845B",
            "#956344"
        )

        roundedRect(
            canvas,
            43f, 19f, 50f, 25f,
            2f,
            "#DDA1A2"
        )

        line(
            canvas,
            43f, 26f, 50f, 26f,
            "#D9C2A1"
        )

        val pencilTip = Path().apply {

            moveTo(43f, 50f)

            lineTo(46.5f, 58f)

            lineTo(50f, 50f)

            close()
        }

        coloredPath(
            canvas,
            pencilTip,
            "#C9AA7F",
            "#956344"
        )

        val graphite = Path().apply {

            moveTo(45f, 55f)

            lineTo(46.5f, 58f)

            lineTo(48f, 55f)

            close()
        }

        coloredPath(
            canvas,
            graphite,
            "#795548"
        )

        canvas.restore()

        sparkle(canvas, 55f, 8f, 4f)
    }

    // RECEIVED: DUSTY ROSE OPEN ENVELOPE

    private fun drawReceived(canvas: Canvas) {

        val back = Path().apply {

            moveTo(7f, 27f)

            lineTo(32f, 9f)

            lineTo(57f, 27f)

            lineTo(57f, 56f)

            lineTo(7f, 56f)

            close()
        }

        coloredPath(
            canvas,
            back,
            "#BC858E",
            "#A26D75"
        )

        roundedRect(
            canvas,
            16f, 14f, 48f, 46f,
            3f,
            "#FFF2DC",
            "#C8B397"
        )

        line(canvas, 22f, 22f, 42f, 22f, "#BC9E85")

        line(canvas, 22f, 28f, 39f, 28f, "#BC9E85")

        line(canvas, 22f, 34f, 42f, 34f, "#BC9E85")

        val front = Path().apply {

            moveTo(7f, 27f)

            lineTo(32f, 42f)

            lineTo(57f, 27f)

            lineTo(57f, 52f)

            quadTo(57f, 56f, 53f, 56f)

            lineTo(11f, 56f)

            quadTo(7f, 56f, 7f, 52f)

            close()
        }

        coloredPath(
            canvas,
            front,
            "#E5B5B9",
            "#AC757B"
        )

        line(canvas, 9f, 54f, 25f, 39f, "#AC757B")

        line(canvas, 55f, 54f, 39f, 39f, "#AC757B")

        circle(
            canvas,
            32f, 42f, 5.5f,
            "#A95460"
        )

        circle(
            canvas,
            32f, 42f, 3.5f,
            "#C47A84"
        )

        sparkle(canvas, 55f, 10f, 4f)
    }

    // SENT: DUSTY BLUE SEALED ENVELOPE

    private fun drawSent(canvas: Canvas) {

        canvas.save()

        canvas.rotate(-13f, 32f, 32f)

        roundedRect(
            canvas,
            8f, 17f, 57f, 52f,
            4f,
            "#B6CBDC",
            "#7799B2"
        )

        val flap = Path().apply {

            moveTo(9f, 18f)

            lineTo(32f, 36f)

            lineTo(56f, 18f)

            close()
        }

        coloredPath(
            canvas,
            flap,
            "#DCEAF3",
            "#7799B2"
        )

        line(canvas, 9f, 51f, 24f, 30f, "#7799B2")

        line(canvas, 56f, 51f, 40f, 30f, "#7799B2")

        circle(
            canvas,
            32f, 36f, 5.5f,
            "#789AB5"
        )

        line(canvas, 29f, 36f, 31f, 38f, "#FFF7EF")

        line(canvas, 31f, 38f, 35f, 34f, "#FFF7EF")

        canvas.restore()

        line(canvas, 3f, 14f, 16f, 11f, "#BAA173")

        line(canvas, 3f, 22f, 10f, 20f, "#BAA173")

        sparkle(canvas, 53f, 7f, 4f)
    }

    // FAVORITES: LAVENDER LETTER AND HEART

    private fun drawFavorites(canvas: Canvas) {

        canvas.save()

        canvas.rotate(-10f, 32f, 32f)

        roundedRect(
            canvas,
            9f, 10f, 56f, 53f,
            5f,
            "#C6B3D5",
            "#A28AB9"
        )

        roundedRect(
            canvas,
            14f, 15f, 51f, 48f,
            2f,
            "#EAE0F1",
            "#B59CC9"
        )

        val heart = Path().apply {

            moveTo(32f, 42f)

            cubicTo(
                13f, 29f,
                25f, 17f,
                32f, 28f
            )

            cubicTo(
                40f, 17f,
                51f, 30f,
                32f, 42f
            )

            close()
        }

        coloredPath(
            canvas,
            heart,
            "#B46F87",
            "#995B75"
        )

        line(canvas, 23f, 28f, 26f, 25f, "#E7B6C5")

        canvas.restore()

        sparkle(canvas, 55f, 7f, 5f)

        sparkle(canvas, 9f, 56f, 3f)
    }

    // DRAWING HELPERS

    private fun preparePaint(
        color: String,
        style: Paint.Style = Paint.Style.FILL,
        strokeWidth: Float = 1.3f
    ) {

        paint.reset()

        paint.isAntiAlias = true

        paint.color = Color.parseColor(color)

        paint.alpha = drawableAlpha

        paint.colorFilter = drawableColorFilter

        paint.style = style

        paint.strokeWidth = strokeWidth

        paint.strokeCap = Paint.Cap.ROUND

        paint.strokeJoin = Paint.Join.ROUND
    }

    private fun coloredPath(
        canvas: Canvas,
        path: Path,
        fillColor: String,
        outlineColor: String? = null
    ) {

        preparePaint(fillColor)

        canvas.drawPath(path, paint)

        if (outlineColor != null) {

            preparePaint(
                outlineColor,
                Paint.Style.STROKE
            )

            canvas.drawPath(path, paint)
        }
    }

    private fun roundedRect(
        canvas: Canvas,
        left: Float,
        top: Float,
        right: Float,
        bottom: Float,
        radius: Float,
        fillColor: String,
        outlineColor: String? = null
    ) {

        preparePaint(fillColor)

        canvas.drawRoundRect(
            left, top, right, bottom,
            radius, radius,
            paint
        )

        if (outlineColor != null) {

            preparePaint(
                outlineColor,
                Paint.Style.STROKE
            )

            canvas.drawRoundRect(
                left, top, right, bottom,
                radius, radius,
                paint
            )
        }
    }

    private fun circle(
        canvas: Canvas,
        x: Float,
        y: Float,
        radius: Float,
        color: String
    ) {

        preparePaint(color)

        canvas.drawCircle(x, y, radius, paint)
    }

    private fun line(
        canvas: Canvas,
        startX: Float,
        startY: Float,
        endX: Float,
        endY: Float,
        color: String
    ) {

        preparePaint(
            color,
            Paint.Style.STROKE
        )

        canvas.drawLine(
            startX, startY,
            endX, endY,
            paint
        )
    }

    private fun sparkle(
        canvas: Canvas,
        x: Float,
        y: Float,
        size: Float
    ) {

        val star = Path().apply {

            moveTo(x, y - size)

            quadTo(x + 1f, y - 1f, x + size, y)

            quadTo(x + 1f, y + 1f, x, y + size)

            quadTo(x - 1f, y + 1f, x - size, y)

            quadTo(x - 1f, y - 1f, x, y - size)

            close()
        }

        coloredPath(
            canvas,
            star,
            "#C6A267"
        )
    }

    // DRAWABLE CONFIGURATION

    override fun setAlpha(alpha: Int) {

        drawableAlpha = alpha.coerceIn(0, 255)

        invalidateSelf()
    }

    override fun setColorFilter(
        colorFilter: ColorFilter?
    ) {

        drawableColorFilter = colorFilter

        invalidateSelf()
    }

    @Suppress("DEPRECATION")
    override fun getOpacity(): Int {

        return PixelFormat.TRANSLUCENT
    }
}
