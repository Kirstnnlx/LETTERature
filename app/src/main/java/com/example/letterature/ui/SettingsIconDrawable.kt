package com.example.letterature.ui

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.RectF
import android.graphics.drawable.Drawable

class SettingsIconDrawable(
    private val type: IconType
) : Drawable() {

    enum class IconType {
        PROFILE,
        BLUETOOTH,
        DEVICE,
        RADAR
    }

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    private var drawableAlpha = 255

    private var drawableColorFilter: ColorFilter? = null

    override fun draw(canvas: Canvas) {

        if (bounds.isEmpty) return

        canvas.save()

        val size = minOf(
            bounds.width(),
            bounds.height()
        ).toFloat()

        canvas.translate(
            bounds.left + (bounds.width() - size) / 2f,
            bounds.top + (bounds.height() - size) / 2f
        )

        canvas.scale(
            size / 64f,
            size / 64f
        )

        when (type) {

            IconType.PROFILE ->
                drawProfile(canvas)

            IconType.BLUETOOTH ->
                drawBluetooth(canvas)

            IconType.DEVICE ->
                drawDevice(canvas)

            IconType.RADAR ->
                drawRadar(canvas)
        }

        canvas.restore()
    }

    // PROFILE: VINTAGE PERSONAL CARD

    private fun drawProfile(canvas: Canvas) {

        canvas.save()

        canvas.rotate(-7f, 32f, 32f)

        fill("#E6CBB1")

        canvas.drawRoundRect(
            10f, 12f,
            54f, 55f,
            5f, 5f,
            paint
        )

        stroke("#A68062", 1.4f)

        canvas.drawRoundRect(
            10f, 12f,
            54f, 55f,
            5f, 5f,
            paint
        )

        canvas.restore()

        fill("#FFF7E7")

        canvas.drawRoundRect(
            14f, 9f,
            52f, 53f,
            5f, 5f,
            paint
        )

        stroke("#C4A389", 1.5f)

        canvas.drawRoundRect(
            14f, 9f,
            52f, 53f,
            5f, 5f,
            paint
        )

        // Portrait head.

        fill("#C7959E")

        canvas.drawCircle(
            33f, 23f, 8f,
            paint
        )

        // Portrait shoulders.

        val shoulders = Path().apply {

            moveTo(20f, 44f)

            quadTo(
                20f, 31f,
                33f, 31f
            )

            quadTo(
                46f, 31f,
                46f, 44f
            )

            close()
        }

        fill("#943D46")

        canvas.drawPath(
            shoulders,
            paint
        )

        drawSparkle(
            canvas,
            10f, 12f,
            7f
        )
    }

    // BLUETOOTH: SOFT BLUE EMBLEM

    private fun drawBluetooth(canvas: Canvas) {

        val emblem = Path().apply {

            moveTo(32f, 5f)

            cubicTo(
                17f, 5f,
                11f, 15f,
                11f, 32f
            )

            cubicTo(
                11f, 50f,
                19f, 59f,
                32f, 59f
            )

            cubicTo(
                46f, 59f,
                53f, 48f,
                53f, 32f
            )

            cubicTo(
                53f, 15f,
                46f, 5f,
                32f, 5f
            )

            close()
        }

        fill("#89A9BF")

        canvas.drawPath(
            emblem,
            paint
        )

        stroke("#607D96", 1.4f)

        canvas.drawPath(
            emblem,
            paint
        )

        // Bluetooth symbol.

        val symbol = Path().apply {

            moveTo(31f, 14f)

            lineTo(31f, 50f)

            lineTo(43f, 40f)

            lineTo(21f, 22f)

            moveTo(31f, 14f)

            lineTo(43f, 24f)

            lineTo(21f, 42f)
        }

        stroke("#FFF7EF", 4f)

        canvas.drawPath(
            symbol,
            paint
        )

        // Decorative golden accents.

        stroke("#D3AD70", 2f)

        canvas.drawLine(
            46f, 10f,
            52f, 7f,
            paint
        )

        fill("#D3AD70")

        canvas.drawCircle(
            56f, 17f, 2f,
            paint
        )
    }

    // DEVICE: PHONE WITH SEALED LETTER

    private fun drawDevice(canvas: Canvas) {

        // Phone body.

        fill("#795548")

        canvas.drawRoundRect(
            16f, 5f,
            48f, 59f,
            7f, 7f,
            paint
        )

        // Phone screen.

        fill("#E7D6B9")

        canvas.drawRoundRect(
            20f, 12f,
            44f, 48f,
            2f, 2f,
            paint
        )

        // Small speaker.

        stroke("#D3AD70", 1.5f)

        canvas.drawLine(
            28f, 9f,
            36f, 9f,
            paint
        )

        // Envelope.

        fill("#FFFCF8")

        canvas.drawRoundRect(
            23f, 22f,
            41f, 35f,
            2f, 2f,
            paint
        )

        stroke("#B99B79", 1f)

        canvas.drawRoundRect(
            23f, 22f,
            41f, 35f,
            2f, 2f,
            paint
        )

        val flap = Path().apply {

            moveTo(24f, 23f)

            lineTo(32f, 30f)

            lineTo(40f, 23f)
        }

        canvas.drawPath(
            flap,
            paint
        )

        // Wax seal.

        fill("#943D46")

        canvas.drawCircle(
            32f, 29f, 3.5f,
            paint
        )

        // Golden home button.

        fill("#D3AD70")

        canvas.drawCircle(
            32f, 53f, 2.5f,
            paint
        )
    }

    // RADAR: LAVENDER DISCOVERY RADAR

    private fun drawRadar(canvas: Canvas) {

        // Outer frame.

        fill("#D9C9DF")

        canvas.drawCircle(
            32f, 32f, 26f,
            paint
        )

        stroke("#947DA5", 2f)

        canvas.drawCircle(
            32f, 32f, 26f,
            paint
        )

        // Inner surface.

        fill("#F0E9F2")

        canvas.drawCircle(
            32f, 32f, 20f,
            paint
        )

        stroke("#947DA5", 1f)

        canvas.drawCircle(
            32f, 32f, 20f,
            paint
        )

        // Radar rings.

        stroke("#B9A3C5", 1f)

        canvas.drawCircle(
            32f, 32f, 13f,
            paint
        )

        canvas.drawCircle(
            32f, 32f, 6f,
            paint
        )

        // Radar sweep.

        fill("#B29AC1")

        canvas.drawArc(
            RectF(
                12f, 12f,
                52f, 52f
            ),
            -90f,
            60f,
            true,
            paint
        )

        stroke("#795D89", 2.5f)

        canvas.drawLine(
            32f, 32f,
            47f, 17f,
            paint
        )

        // Detected device indicators.

        fill("#943D46")

        canvas.drawCircle(
            22f, 22f, 3.5f,
            paint
        )

        fill("#C5A265")

        canvas.drawCircle(
            43f, 40f, 3f,
            paint
        )

        fill("#795D89")

        canvas.drawCircle(
            32f, 32f, 3f,
            paint
        )
    }

    // DECORATIVE SPARKLE

    private fun drawSparkle(
        canvas: Canvas,
        x: Float,
        y: Float,
        size: Float
    ) {

        val sparkle = Path().apply {

            moveTo(x, y - size)

            lineTo(
                x + size * 0.3f,
                y - size * 0.3f
            )

            lineTo(x + size, y)

            lineTo(
                x + size * 0.3f,
                y + size * 0.3f
            )

            lineTo(x, y + size)

            lineTo(
                x - size * 0.3f,
                y + size * 0.3f
            )

            lineTo(x - size, y)

            lineTo(
                x - size * 0.3f,
                y - size * 0.3f
            )

            close()
        }

        fill("#D3AD70")

        canvas.drawPath(
            sparkle,
            paint
        )
    }

    // PAINT HELPERS

    private fun fill(color: String) {

        paint.style = Paint.Style.FILL

        paint.color = Color.parseColor(color)

        paint.alpha = drawableAlpha

        paint.colorFilter = drawableColorFilter
    }

    private fun stroke(
        color: String,
        width: Float
    ) {

        paint.style = Paint.Style.STROKE

        paint.color = Color.parseColor(color)

        paint.strokeWidth = width

        paint.strokeCap = Paint.Cap.ROUND

        paint.strokeJoin = Paint.Join.ROUND

        paint.alpha = drawableAlpha

        paint.colorFilter = drawableColorFilter
    }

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
