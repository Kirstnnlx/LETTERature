package com.example.letterature.ui

import android.animation.ObjectAnimator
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
import android.view.animation.AccelerateDecelerateInterpolator

class MemoryJarView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private val paint = Paint(
        Paint.ANTI_ALIAS_FLAG
    )

    private var memoryCount = 0

    private var shakeAnimator: ObjectAnimator? = null

    private data class FoldedLetter(
        val x: Float,
        val y: Float,
        val rotation: Float,
        val color: String
    )

    private val foldedLetters = listOf(

        FoldedLetter(
            36f, 143f, -15f, "#E5BEC8"
        ),

        FoldedLetter(
            89f, 143f, 15f, "#CBD7E3"
        ),

        FoldedLetter(
            63f, 116f, -8f, "#DFD0E7"
        ),

        FoldedLetter(
            34f, 92f, 17f, "#E6D6B6"
        ),

        FoldedLetter(
            99f, 86f, 12f, "#D5DECA"
        ),

        FoldedLetter(
            68f, 65f, -13f, "#EAD0BA"
        )
    )

    init {

        isClickable = true
        isFocusable = true

        updateAccessibility()
    }

    // UPDATE THE NUMBER OF SAVED MEMORIES

    fun setMemoryCount(count: Int) {

        memoryCount = count.coerceAtLeast(0)

        updateAccessibility()

        invalidate()
    }

    private fun updateAccessibility() {

        contentDescription = if (memoryCount == 0) {

            "Empty memory jar"

        } else {

            "Memory jar with $memoryCount saved letters. " +
                    "Tap to pick a memory."
        }
    }

    // GENTLE JAR SHAKING ANIMATION

    fun shakeJar() {

        if (memoryCount == 0) return

        shakeAnimator?.cancel()

        rotation = 0f

        shakeAnimator = ObjectAnimator.ofFloat(
            this,
            View.ROTATION,
            0f,
            -6f,
            6f,
            -4f,
            4f,
            -2f,
            0f
        ).apply {

            duration = 500L

            interpolator =
                AccelerateDecelerateInterpolator()

            start()
        }
    }

    // DRAW THE MEMORY JAR

    override fun onDraw(canvas: Canvas) {

        super.onDraw(canvas)

        val referenceWidth = 180f
        val referenceHeight = 200f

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

        drawShadow(canvas)

        drawGlassJar(canvas)

        drawFoldedLetters(canvas)

        drawGlassHighlights(canvas)

        drawCorkLid(canvas)

        drawRibbon(canvas)

        drawJarLabel(canvas)

        drawSparkles(canvas)

        canvas.restore()
    }

    // SOFT SHADOW BELOW THE JAR

    private fun drawShadow(canvas: Canvas) {

        fill("#795548")

        paint.alpha = 28

        canvas.drawOval(
            RectF(
                22f,
                180f,
                158f,
                196f
            ),
            paint
        )

        paint.alpha = 255
    }

    // GLASS JAR SHAPE

    private fun createJarPath(): Path {

        return Path().apply {

            moveTo(52f, 31f)

            lineTo(52f, 53f)

            quadTo(
                20f, 66f,
                20f, 94f
            )

            lineTo(20f, 162f)

            quadTo(
                20f, 185f,
                43f, 185f
            )

            lineTo(137f, 185f)

            quadTo(
                160f, 185f,
                160f, 162f
            )

            lineTo(160f, 94f)

            quadTo(
                160f, 66f,
                128f, 53f
            )

            lineTo(128f, 31f)

            close()
        }
    }

    private fun drawGlassJar(canvas: Canvas) {

        val jarPath = createJarPath()

        fill("#D5E0D9")

        paint.shader = LinearGradient(

            20f,
            0f,
            160f,
            0f,

            intArrayOf(

                Color.parseColor("#CCC4D4C9"),

                Color.parseColor("#44FFFDF4"),

                Color.parseColor("#CCBCD0C4")
            ),

            floatArrayOf(
                0f,
                0.5f,
                1f
            ),

            Shader.TileMode.CLAMP
        )

        canvas.drawPath(
            jarPath,
            paint
        )

        paint.shader = null

        stroke("#9EAFA5", 1.7f)

        canvas.drawPath(
            jarPath,
            paint
        )
    }

    // FOLDED LETTERS INSIDE THE GLASS JAR

    private fun drawFoldedLetters(canvas: Canvas) {

        val visibleCount = memoryCount.coerceAtMost(
            foldedLetters.size
        )

        canvas.save()

        canvas.clipPath(
            createJarPath()
        )

        foldedLetters.take(visibleCount).forEach { letter ->

            drawFoldedLetter(
                canvas,
                letter
            )
        }

        canvas.restore()
    }

    private fun drawFoldedLetter(
        canvas: Canvas,
        letter: FoldedLetter
    ) {

        canvas.save()

        canvas.translate(
            letter.x,
            letter.y
        )

        canvas.rotate(letter.rotation)

        // Paper shadow.

        fill("#795548")

        paint.alpha = 30

        canvas.drawRoundRect(
            2f,
            3f,
            47f,
            33f,
            3f,
            3f,
            paint
        )

        paint.alpha = 255

        // Main folded paper.

        fill(letter.color)

        canvas.drawRoundRect(
            0f,
            0f,
            45f,
            30f,
            3f,
            3f,
            paint
        )

        stroke("#A9917E", 0.8f)

        canvas.drawRoundRect(
            0f,
            0f,
            45f,
            30f,
            3f,
            3f,
            paint
        )

        // Folded top flap.

        val fold = Path().apply {

            moveTo(1f, 1f)

            lineTo(22.5f, 18f)

            lineTo(44f, 1f)

            close()
        }

        fill("#FFFDF4")

        paint.alpha = 115

        canvas.drawPath(
            fold,
            paint
        )

        paint.alpha = 255

        stroke("#A9917E", 0.7f)

        canvas.drawPath(
            fold,
            paint
        )

        canvas.restore()
    }

    // GLASS REFLECTIONS

    private fun drawGlassHighlights(canvas: Canvas) {

        stroke("#FFFFFF", 5f)

        paint.alpha = 180

        val reflection = Path().apply {

            moveTo(32f, 95f)

            lineTo(32f, 153f)

            quadTo(
                32f, 165f,
                41f, 170f
            )
        }

        canvas.drawPath(
            reflection,
            paint
        )

        paint.alpha = 255

        stroke("#FFFFFF", 2f)

        paint.alpha = 110

        canvas.drawLine(
            149f,
            103f,
            149f,
            145f,
            paint
        )

        paint.alpha = 255
    }

    // VINTAGE CORK LID

    private fun drawCorkLid(canvas: Canvas) {

        fill("#C5A27E")

        paint.shader = LinearGradient(

            47f,
            13f,
            133f,
            40f,

            Color.parseColor("#D6BA94"),

            Color.parseColor("#B28E69"),

            Shader.TileMode.CLAMP
        )

        canvas.drawRoundRect(
            47f,
            13f,
            133f,
            40f,
            5f,
            5f,
            paint
        )

        paint.shader = null

        stroke("#A38263", 1f)

        canvas.drawRoundRect(
            47f,
            13f,
            133f,
            40f,
            5f,
            5f,
            paint
        )

        // Subtle cork texture.

        fill("#927255")

        paint.alpha = 110

        repeat(12) { index ->

            canvas.drawCircle(

                53f + index * 6.5f,

                20f + (index % 3) * 6f,

                0.9f,

                paint
            )
        }

        paint.alpha = 255
    }

    // BURGUNDY RIBBON

    private fun drawRibbon(canvas: Canvas) {

        stroke("#943D46", 2.8f)

        val ribbon = Path().apply {

            moveTo(49f, 48f)

            quadTo(
                90f, 54f,
                131f, 48f
            )

            moveTo(90f, 50f)

            quadTo(
                55f, 28f,
                61f, 56f
            )

            quadTo(
                68f, 69f,
                90f, 50f
            )

            quadTo(
                125f, 28f,
                119f, 56f
            )

            quadTo(
                112f, 69f,
                90f, 50f
            )

            lineTo(75f, 77f)

            moveTo(90f, 50f)

            lineTo(107f, 77f)
        }

        canvas.drawPath(
            ribbon,
            paint
        )

        fill("#943D46")

        canvas.drawCircle(
            90f,
            50f,
            3.5f,
            paint
        )
    }

    // DECORATIVE PAPER LABEL

    private fun drawJarLabel(canvas: Canvas) {

        fill("#FAF5EC")

        canvas.drawRoundRect(
            55f,
            127f,
            125f,
            168f,
            4f,
            4f,
            paint
        )

        stroke("#C8B8A2", 0.9f)

        canvas.drawRoundRect(
            55f,
            127f,
            125f,
            168f,
            4f,
            4f,
            paint
        )

        fill("#795548")

        paint.typeface = Typeface.create(
            "serif",
            Typeface.ITALIC
        )

        paint.textAlign = Paint.Align.CENTER

        paint.textSize = 11f

        canvas.drawText(
            "little",
            90f,
            143f,
            paint
        )

        canvas.drawText(
            "memories ♡",
            90f,
            157f,
            paint
        )
    }

    // DECORATIVE GOLD SPARKLES

    private fun drawSparkles(canvas: Canvas) {

        drawSparkle(
            canvas,
            24f,
            48f,
            10f
        )

        drawSparkle(
            canvas,
            153f,
            27f,
            9f
        )

        drawSparkle(
            canvas,
            169f,
            79f,
            4f
        )
    }

    private fun drawSparkle(
        canvas: Canvas,
        x: Float,
        y: Float,
        radius: Float
    ) {

        fill("#B99B65")

        val path = Path().apply {

            moveTo(
                x,
                y - radius
            )

            lineTo(
                x + radius * 0.25f,
                y - radius * 0.25f
            )

            lineTo(
                x + radius,
                y
            )

            lineTo(
                x + radius * 0.25f,
                y + radius * 0.25f
            )

            lineTo(
                x,
                y + radius
            )

            lineTo(
                x - radius * 0.25f,
                y + radius * 0.25f
            )

            lineTo(
                x - radius,
                y
            )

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

    override fun onDetachedFromWindow() {

        shakeAnimator?.cancel()

        shakeAnimator = null

        rotation = 0f

        super.onDetachedFromWindow()
    }
}
