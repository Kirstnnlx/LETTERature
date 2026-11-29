package com.example.letterature.ui

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.util.AttributeSet
import android.view.View

class ArchiveCardView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    enum class ArchiveType(
        val label: String,
        val backgroundColor: String
    ) {
        RECEIVED("Received", "#EAD7D7"),
        SENT("Sent", "#DCE5EC"),
        DRAFTS("Drafts", "#EEE2CD"),
        FAVORITES("Favorites", "#E5DBEA")
    }

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    private val brown = Color.parseColor("#795548")

    private val espresso = Color.parseColor("#382B25")

    private val serifTypeface =
        Typeface.create("serif", Typeface.NORMAL)

    private val labelTypeface =
        Typeface.create("sans-serif", Typeface.NORMAL)

    private var archiveType = ArchiveType.RECEIVED

    private var letterCount = 0

    init {

        isClickable = true

        isFocusable = true

        updateBackground()

        updateAccessibility()
    }

    // CONFIGURE ARCHIVE TYPE

    fun setArchiveType(type: ArchiveType) {

        archiveType = type

        updateAccessibility()

        invalidate()
    }

    // UPDATE LETTER COUNT

    fun setCount(count: Int) {

        letterCount = count.coerceAtLeast(0)

        updateAccessibility()

        invalidate()
    }

    // TRANSPARENT BACKGROUND WITH RIPPLE

    private fun updateBackground() {

        val rippleMask = GradientDrawable().apply {

            shape = GradientDrawable.RECTANGLE

            cornerRadius = dp(14f)

            setColor(Color.WHITE)
        }

        background = RippleDrawable(

            ColorStateList.valueOf(
                Color.parseColor("#18795548")
            ),

            null,

            rippleMask
        )
    }

    private fun updateAccessibility() {

        val noun = if (letterCount == 1) {
            "letter"
        } else {
            "letters"
        }

        contentDescription =
            "${archiveType.label}: $letterCount $noun"
    }

    // DRAW ARCHIVE ITEM

    override fun onDraw(canvas: Canvas) {

        super.onDraw(canvas)

        val referenceWidth = 80f

        val referenceHeight = 98f

        val scale = minOf(
            width / referenceWidth,
            height / referenceHeight
        )

        if (scale <= 0f) return

        canvas.save()

        canvas.translate(

            (width - referenceWidth * scale) / 2f,

            (height - referenceHeight * scale) / 2f
        )

        canvas.scale(scale, scale)

        drawArchiveIcon(canvas)

        drawLetterCount(canvas)

        drawArchiveLabel(canvas)

        canvas.restore()
    }

    // DRAW COLORED ILLUSTRATIONS

    private fun drawArchiveIcon(canvas: Canvas) {

        canvas.save()

        // Fit the illustrations above the count.
        canvas.translate(12f, -2f)

        canvas.scale(0.7f, 0.7f)

        when (archiveType) {

            ArchiveType.RECEIVED ->
                drawReceivedIcon(canvas)

            ArchiveType.SENT ->
                drawSentIcon(canvas)

            ArchiveType.DRAFTS ->
                drawDraftsIcon(canvas)

            ArchiveType.FAVORITES ->
                drawFavoritesIcon(canvas)
        }

        canvas.restore()
    }

    // RECEIVED: DUSTY ROSE OPEN ENVELOPE

    private fun drawReceivedIcon(canvas: Canvas) {

        // Back of the envelope.

        val envelopeBack = Path().apply {

            moveTo(10f, 35f)

            lineTo(40f, 12f)

            lineTo(70f, 35f)

            lineTo(70f, 65f)

            lineTo(10f, 65f)

            close()
        }

        coloredPath(
            canvas,
            envelopeBack,
            "#BC858E",
            "#A26D75"
        )

        // Letter inside the envelope.

        roundedRectangle(
            canvas,
            21f, 19f, 59f, 57f,
            3f,
            "#FFF2DC",
            "#C8B397"
        )

        line(canvas, 28f, 28f, 52f, 28f, "#BC9E85")

        line(canvas, 28f, 35f, 48f, 35f, "#BC9E85")

        line(canvas, 28f, 42f, 52f, 42f, "#BC9E85")

        // Front of the envelope.

        val envelopeFront = Path().apply {

            moveTo(10f, 35f)

            lineTo(40f, 52f)

            lineTo(70f, 35f)

            lineTo(70f, 64f)

            quadTo(70f, 70f, 64f, 70f)

            lineTo(16f, 70f)

            quadTo(10f, 70f, 10f, 64f)

            close()
        }

        coloredPath(
            canvas,
            envelopeFront,
            "#E5B5B9",
            "#AC757B"
        )

        line(canvas, 12f, 67f, 33f, 48f, "#AC757B")

        line(canvas, 68f, 67f, 47f, 48f, "#AC757B")

        // Wax seal.

        circle(
            canvas,
            40f, 52f, 7f,
            "#A95460",
            "#8F4350"
        )

        circle(
            canvas,
            40f, 52f, 4.5f,
            "#C47A84",
            null
        )

        sparkle(canvas, 68f, 14f, 5f)
    }

    // SENT: DUSTY BLUE SEALED ENVELOPE

    private fun drawSentIcon(canvas: Canvas) {

        canvas.save()

        canvas.rotate(-13f, 40f, 42f)

        roundedRectangle(
            canvas,
            11f, 22f, 70f, 65f,
            5f,
            "#B6CBDC",
            "#7799B2"
        )

        val envelopeFlap = Path().apply {

            moveTo(12f, 24f)

            lineTo(40f, 46f)

            lineTo(69f, 24f)

            close()
        }

        coloredPath(
            canvas,
            envelopeFlap,
            "#DCEAF3",
            "#7799B2"
        )

        line(canvas, 12f, 63f, 31f, 40f, "#7799B2")

        line(canvas, 68f, 63f, 49f, 40f, "#7799B2")

        circle(
            canvas,
            40f, 45f, 7f,
            "#789AB5",
            "#597D9B"
        )

        line(canvas, 36f, 45f, 39f, 48f, "#FFF7EF")

        line(canvas, 39f, 48f, 44f, 42f, "#FFF7EF")

        canvas.restore()

        // Decorative movement lines.

        line(canvas, 5f, 19f, 22f, 15f, "#BAA173")

        line(canvas, 3f, 27f, 13f, 24f, "#BAA173")

        sparkle(canvas, 65f, 12f, 5f)
    }

    // DRAFTS: WARM BEIGE PAPER AND PENCIL

    private fun drawDraftsIcon(canvas: Canvas) {

        // Layered paper underneath.

        canvas.save()

        canvas.rotate(-8f, 37f, 40f)

        roundedRectangle(
            canvas,
            14f, 12f, 59f, 71f,
            4f,
            "#D1B58A",
            null
        )

        canvas.restore()

        // Main sheet.

        val paper = Path().apply {

            moveTo(19f, 8f)

            lineTo(49f, 8f)

            lineTo(62f, 22f)

            lineTo(62f, 66f)

            quadTo(62f, 70f, 58f, 70f)

            lineTo(19f, 70f)

            quadTo(15f, 70f, 15f, 66f)

            lineTo(15f, 12f)

            quadTo(15f, 8f, 19f, 8f)

            close()
        }

        coloredPath(
            canvas,
            paper,
            "#F4E7CA",
            "#BFA47B"
        )

        // Folded corner.

        val foldedCorner = Path().apply {

            moveTo(49f, 8f)

            lineTo(49f, 22f)

            lineTo(62f, 22f)

            close()
        }

        coloredPath(
            canvas,
            foldedCorner,
            "#E0C79D",
            "#BFA47B"
        )

        // Lines on the stationery.

        for (y in listOf(29f, 36f, 43f, 50f, 57f)) {

            line(
                canvas,
                24f, y,
                49f, y,
                "#C4A783"
            )
        }

        // Pencil.

        canvas.save()

        canvas.rotate(34f, 58f, 46f)

        roundedRectangle(
            canvas,
            54f, 23f, 62f, 62f,
            2f,
            "#BB845B",
            "#956344"
        )

        roundedRectangle(
            canvas,
            54f, 23f, 62f, 30f,
            2f,
            "#DDA1A2",
            null
        )

        line(canvas, 54f, 31f, 62f, 31f, "#D9C2A1")

        line(canvas, 58f, 34f, 58f, 60f, "#E0B58E")

        val pencilTip = Path().apply {

            moveTo(54f, 62f)

            lineTo(58f, 71f)

            lineTo(62f, 62f)

            close()
        }

        coloredPath(
            canvas,
            pencilTip,
            "#E7C99F",
            "#956344"
        )

        val graphite = Path().apply {

            moveTo(56f, 67f)

            lineTo(58f, 71f)

            lineTo(60f, 67f)

            close()
        }

        coloredPath(
            canvas,
            graphite,
            "#795548",
            null
        )

        canvas.restore()

        sparkle(canvas, 68f, 11f, 4f)
    }

    // FAVORITES: LAVENDER LETTER WITH HEART

    private fun drawFavoritesIcon(canvas: Canvas) {

        canvas.save()

        canvas.rotate(-10f, 40f, 40f)

        roundedRectangle(
            canvas,
            10f, 15f, 69f, 66f,
            5f,
            "#C6B3D5",
            "#A28AB9"
        )

        roundedRectangle(
            canvas,
            16f, 21f, 63f, 60f,
            3f,
            "#EAE0F1",
            "#B59CC9"
        )

        val heart = Path().apply {

            moveTo(39f, 51f)

            cubicTo(
                30f, 43f,
                22f, 37f,
                28f, 31f
            )

            cubicTo(
                32f, 26f,
                37f, 28f,
                39f, 33f
            )

            cubicTo(
                44f, 25f,
                53f, 27f,
                54f, 34f
            )

            cubicTo(
                56f, 41f,
                46f, 47f,
                39f, 51f
            )

            close()
        }

        coloredPath(
            canvas,
            heart,
            "#B46F87",
            "#995B75"
        )

        // Small heart highlight.

        line(canvas, 30f, 34f, 33f, 31f, "#E7B6C5")

        canvas.restore()

        sparkle(canvas, 67f, 11f, 6f)

        sparkle(canvas, 11f, 69f, 4f)
    }

    // DRAWING HELPERS

    private fun preparePaint(
        color: String,
        style: Paint.Style = Paint.Style.FILL,
        strokeWidth: Float = 1.5f
    ) {

        paint.reset()

        paint.isAntiAlias = true

        paint.color = Color.parseColor(color)

        paint.style = style

        paint.strokeWidth = strokeWidth

        paint.strokeCap = Paint.Cap.ROUND

        paint.strokeJoin = Paint.Join.ROUND
    }

    private fun coloredPath(
        canvas: Canvas,
        path: Path,
        fillColor: String,
        outlineColor: String?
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

    private fun roundedRectangle(
        canvas: Canvas,
        left: Float,
        top: Float,
        right: Float,
        bottom: Float,
        radius: Float,
        fillColor: String,
        outlineColor: String?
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
        fillColor: String,
        outlineColor: String?
    ) {

        preparePaint(fillColor)

        canvas.drawCircle(x, y, radius, paint)

        if (outlineColor != null) {

            preparePaint(
                outlineColor,
                Paint.Style.STROKE,
                1f
            )

            canvas.drawCircle(x, y, radius, paint)
        }
    }

    private fun line(
        canvas: Canvas,
        startX: Float,
        startY: Float,
        endX: Float,
        endY: Float,
        color: String,
        strokeWidth: Float = 1.5f
    ) {

        preparePaint(
            color,
            Paint.Style.STROKE,
            strokeWidth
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
            "#C6A267",
            null
        )
    }

    // DRAW LETTER COUNT

    private fun drawLetterCount(canvas: Canvas) {

        paint.reset()

        paint.isAntiAlias = true

        paint.color = espresso

        paint.typeface = serifTypeface

        paint.textAlign = Paint.Align.CENTER

        paint.textSize = 25f

        val countText = letterCount.toString()

        while (
            paint.measureText(countText) > 64f &&
            paint.textSize > 12f
        ) {

            paint.textSize -= 1f
        }

        canvas.drawText(
            countText,
            40f,
            72f,
            paint
        )
    }

    // DRAW CATEGORY LABEL

    private fun drawArchiveLabel(canvas: Canvas) {

        paint.reset()

        paint.isAntiAlias = true

        paint.color = brown

        paint.typeface = labelTypeface

        paint.textSize = 11f

        paint.textAlign = Paint.Align.CENTER

        canvas.drawText(
            archiveType.label,
            40f,
            89f,
            paint
        )
    }

    private fun dp(value: Float): Float {

        return value *
                resources.displayMetrics.density
    }
}
