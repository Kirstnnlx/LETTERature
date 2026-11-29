package com.example.letterature.ui

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.util.AttributeSet
import android.view.View
import android.view.animation.LinearInterpolator
import androidx.core.animation.doOnEnd
import android.graphics.Bitmap
import com.example.letterature.data.local.LetterEntity

class EnvelopeOpeningView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    private var progress = 0f
    private var animator: ValueAnimator? = null
    private var letterBitmap: Bitmap? = null

    private val paperIvory =
        Color.parseColor("#FFF6E7")

    private val paperCream =
        Color.parseColor("#F4E6D2")

    private val paperBeige =
        Color.parseColor("#EADCC7")

    private val paperBrown =
        Color.parseColor("#C7AA87")

    private val paperOutline =
        Color.parseColor("#B79B79")

    private val sealLight =
        Color.parseColor("#B35D5C")

    private val sealCrimson =
        Color.parseColor("#8D343C")

    private val sealDark =
        Color.parseColor("#67232D")

    private val sealOutline =
        Color.parseColor("#C08077")

    private val heartColor =
        Color.parseColor("#D5A299")


    fun setPersonalizedLetter(letter: LetterEntity) {

        letterBitmap = StationeryPreviewRenderer.createBitmap(
            context = context,
            letter = letter,
            previewSize = 1080
        )

        invalidate()
    }

    fun startOpening(onFinished: () -> Unit) {
        stopAnimation()

        progress = 0f
        invalidate()

        val openingAnimator =
            ValueAnimator.ofFloat(0f, 1f)

        animator = openingAnimator

        openingAnimator.apply {
            duration = 4000L
            interpolator = LinearInterpolator()

            addUpdateListener {
                progress = it.animatedValue as Float
                invalidate()
            }

            doOnEnd {
                if (animator === openingAnimator) {
                    animator = null
                    onFinished()
                }
            }

            start()
        }
    }

    fun stopAnimation() {
        val currentAnimator = animator

        animator = null

        currentAnimator?.cancel()
    }

    override fun onDetachedFromWindow() {
        stopAnimation()

        super.onDetachedFromWindow()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        if (width == 0 || height == 0) return

        val scale = minOf(
            width / 360f,
            height / 260f
        )

        canvas.save()

        canvas.translate(
            (width - 360f * scale) / 2f,
            (height - 260f * scale) / 2f
        )

        canvas.scale(scale, scale)

        drawShadow(canvas)
        drawEnvelopeBack(canvas)

        if (progress >= 0.3f) {
            drawOpenFlap(canvas)
        }

        drawLetterPaper(canvas)
        drawEnvelopeFront(canvas)

        if (progress < 0.3f) {
            drawClosedFlap(canvas)
        }

        if (progress < 0.18f) {
            drawWaxSeal(canvas)
        }

        canvas.restore()
    }

    private fun drawShadow(canvas: Canvas) {
        paint.apply {
            style = Paint.Style.FILL
            color = Color.parseColor("#806144")
            alpha = 30
        }

        canvas.drawOval(
            RectF(
                90f, 238f,
                270f, 250f
            ),
            paint
        )

        resetPaint()
    }

    private fun drawEnvelopeBack(canvas: Canvas) {
        val body = RectF(
            77f, 106f,
            283f, 236f
        )

        paint.apply {
            style = Paint.Style.FILL

            shader = LinearGradient(
                77f, 106f,
                283f, 236f,
                paperBrown,
                paperBeige,
                Shader.TileMode.CLAMP
            )
        }

        canvas.drawRoundRect(
            body,
            8f,
            8f,
            paint
        )

        resetPaint()

        drawRoundedOutline(canvas, body)
    }

    private fun drawOpenFlap(canvas: Canvas) {
        val openingProgress = (
                (progress - 0.3f) / 0.25f
                ).coerceIn(0f, 1f)

        val flapHeight = 83f *
                easeOut(openingProgress)

        val flap = Path().apply {
            moveTo(78f, 107f)

            lineTo(
                172f,
                107f - flapHeight
            )

            quadTo(
                180f,
                101f - flapHeight,
                188f,
                107f - flapHeight
            )

            lineTo(282f, 107f)
            close()
        }

        fillPaper(
            canvas,
            flap,
            107f - flapHeight,
            107f
        )
    }


    private fun drawLetterPaper(canvas: Canvas) {

        val bitmap = letterBitmap ?: return

        // Wait until the envelope flap begins opening.

        if (progress < 0.52f) return

        val riseProgress = (
                (progress - 0.52f) / 0.40f
                ).coerceIn(0f, 1f)

        val sheetSize = 180f

        val rise = 166f * easeOut(riseProgress)

        val sheetTop = 192f - rise

        val sheet = RectF(
            180f - sheetSize / 2f,
            sheetTop,
            180f + sheetSize / 2f,
            sheetTop + sheetSize
        )

        canvas.save()

        // Prevent the letter from appearing
        // below the envelope.

        canvas.clipRect(
            78f,
            0f,
            282f,
            234f
        )

        paint.apply {
            style = Paint.Style.FILL
            alpha = 255
            isFilterBitmap = true
        }

        canvas.drawBitmap(
            bitmap,
            null,
            sheet,
            paint
        )

        resetPaint()

        canvas.restore()
    }

    private fun drawEnvelopeFront(canvas: Canvas) {
        val sides = Path().apply {
            moveTo(78f, 108f)
            lineTo(180f, 186f)
            lineTo(282f, 108f)

            lineTo(282f, 228f)

            quadTo(
                282f, 236f,
                274f, 236f
            )

            lineTo(86f, 236f)

            quadTo(
                78f, 236f,
                78f, 228f
            )

            close()
        }

        paint.apply {
            style = Paint.Style.FILL
            color = paperBeige
        }

        canvas.drawPath(sides, paint)

        resetPaint()

        val bottomFold = Path().apply {
            moveTo(79f, 231f)
            lineTo(172f, 157f)

            quadTo(
                180f, 150f,
                188f, 157f
            )

            lineTo(281f, 231f)

            quadTo(
                281f, 236f,
                274f, 236f
            )

            lineTo(86f, 236f)

            quadTo(
                79f, 236f,
                79f, 231f
            )

            close()
        }

        fillPaper(
            canvas,
            bottomFold,
            150f,
            236f
        )
    }

    private fun drawClosedFlap(canvas: Canvas) {
        val closingProgress = (
                progress / 0.3f
                ).coerceIn(0f, 1f)

        val flapHeight = 86f *
                (1f - easeOut(closingProgress))

        val flap = Path().apply {
            moveTo(78f, 107f)
            lineTo(282f, 107f)

            lineTo(
                188f,
                107f + flapHeight
            )

            quadTo(
                180f,
                113f + flapHeight,
                172f,
                107f + flapHeight
            )

            close()
        }

        fillPaper(
            canvas,
            flap,
            107f,
            107f + flapHeight.coerceAtLeast(1f)
        )
    }

    private fun drawWaxSeal(canvas: Canvas) {
        val sealProgress = (
                progress / 0.18f
                ).coerceIn(0f, 1f)

        val alpha = (
                255f * (1f - sealProgress)
                ).toInt()

        val flapProgress = (
                progress / 0.3f
                ).coerceIn(0f, 1f)

        val sealY =
            188f - 86f * easeOut(flapProgress)

        val scale = 1f - sealProgress * 0.3f

        canvas.save()

        canvas.translate(
            180f,
            sealY
        )

        canvas.scale(
            scale,
            scale
        )

        val wax = Path().apply {
            moveTo(0f, -23f)

            cubicTo(
                10f, -25f,
                22f, -13f,
                23f, -4f
            )

            cubicTo(
                27f, 9f,
                17f, 24f,
                4f, 23f
            )

            cubicTo(
                -9f, 27f,
                -23f, 16f,
                -23f, 3f
            )

            cubicTo(
                -28f, -9f,
                -13f, -24f,
                0f, -23f
            )

            close()
        }

        paint.apply {
            style = Paint.Style.FILL

            shader = RadialGradient(
                -7f, -13f,
                34f,
                intArrayOf(
                    sealLight,
                    sealCrimson,
                    sealDark
                ),
                floatArrayOf(
                    0f, 0.65f, 1f
                ),
                Shader.TileMode.CLAMP
            )

            this.alpha = alpha
        }

        canvas.drawPath(wax, paint)

        resetPaint()

        paint.apply {
            style = Paint.Style.STROKE
            color = sealOutline
            strokeWidth = 1.5f
            this.alpha = alpha
        }

        canvas.drawCircle(
            0f, 0f,
            17f,
            paint
        )

        resetPaint()

        paint.apply {
            style = Paint.Style.STROKE
            color = sealDark
            strokeWidth = 1f
            this.alpha = alpha
        }

        canvas.drawCircle(
            0f, 0f,
            14.5f,
            paint
        )

        resetPaint()

        val heart = Path().apply {
            moveTo(0f, 11f)

            cubicTo(
                -24f, -4f,
                -8f, -14f,
                0f, -3f
            )

            cubicTo(
                8f, -14f,
                24f, -4f,
                0f, 11f
            )

            close()
        }

        paint.apply {
            style = Paint.Style.FILL
            color = heartColor
            this.alpha = alpha
        }

        canvas.drawPath(
            heart,
            paint
        )

        resetPaint()
        canvas.restore()
    }

    private fun fillPaper(
        canvas: Canvas,
        path: Path,
        startY: Float,
        endY: Float
    ) {
        paint.apply {
            style = Paint.Style.FILL

            shader = LinearGradient(
                180f, startY,
                180f, endY,
                paperIvory,
                paperCream,
                Shader.TileMode.CLAMP
            )
        }

        canvas.drawPath(
            path,
            paint
        )

        resetPaint()

        paint.apply {
            style = Paint.Style.STROKE
            color = paperOutline
            strokeWidth = 1.1f
            strokeJoin = Paint.Join.ROUND
        }

        canvas.drawPath(
            path,
            paint
        )

        resetPaint()
    }

    private fun drawRoundedOutline(
        canvas: Canvas,
        bounds: RectF
    ) {
        paint.apply {
            style = Paint.Style.STROKE
            color = paperOutline
            strokeWidth = 1.2f
        }

        canvas.drawRoundRect(
            bounds,
            8f,
            8f,
            paint
        )

        resetPaint()
    }

    private fun easeOut(value: Float): Float {
        return 1f -
                (1f - value) *
                (1f - value) *
                (1f - value)
    }

    private fun resetPaint() {
        paint.apply {
            shader = null
            alpha = 255
            style = Paint.Style.FILL
            pathEffect = null
            strokeWidth = 1f
            strokeCap = Paint.Cap.BUTT
            strokeJoin = Paint.Join.MITER
        }
    }
}
