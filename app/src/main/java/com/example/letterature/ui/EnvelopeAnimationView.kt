package com.example.letterature.ui

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View
import android.view.animation.LinearInterpolator
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

class EnvelopeAnimationView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    private var animationProgress = 0f
    private var animator: ValueAnimator? = null

    private val envelopeColor = Color.parseColor("#DDA8B7")
    private val envelopeLight = Color.parseColor("#EBC4D0")
    private val envelopeFlap = Color.parseColor("#F5DCE3")
    private val envelopeOutline = Color.parseColor("#BD8598")

    private val sealColor = Color.parseColor("#A54E67")
    private val sealOutline = Color.parseColor("#C57B90")
    private val heartColor = Color.parseColor("#F1C9D6")

    private val trailColor = Color.parseColor("#D3A5BD")
    private val sparkleColor = Color.parseColor("#EDB8D0")
    private val orbitColor = Color.parseColor("#80698D")

    fun startAnimation() {
        if (animator?.isRunning == true) return

        animator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 3200L
            repeatCount = ValueAnimator.INFINITE
            interpolator = LinearInterpolator()

            addUpdateListener { animation ->
                animationProgress = animation.animatedValue as Float
                invalidate()
            }

            start()
        }
    }

    fun stopAnimation() {
        animator?.cancel()
        animator = null
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        startAnimation()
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
            height / 220f
        )

        canvas.save()

        canvas.translate(
            (width - 360f * scale) / 2f,
            (height - 220f * scale) / 2f
        )

        canvas.scale(scale, scale)

        drawOrbit(canvas)
        drawFlightTrail(canvas)
        drawSparkles(canvas)
        drawFloatingEnvelope(canvas)

        canvas.restore()
    }

    private fun drawOrbit(canvas: Canvas) {
        canvas.save()

        canvas.rotate(-20f, 180f, 110f)

        paint.apply {
            style = Paint.Style.STROKE
            color = orbitColor
            alpha = 110
            strokeWidth = 1.2f
            pathEffect = DashPathEffect(
                floatArrayOf(3f, 7f),
                0f
            )
        }

        canvas.drawOval(
            RectF(40f, 48f, 320f, 172f),
            paint
        )

        resetPaint()
        canvas.restore()
    }

    private fun drawFlightTrail(canvas: Canvas) {
        val trail = Path().apply {
            moveTo(8f, 178f)

            quadTo(
                80f, 205f,
                125f, 135f
            )

            cubicTo(
                170f, 65f,
                245f, 95f,
                330f, 43f
            )
        }

        paint.apply {
            style = Paint.Style.STROKE
            color = trailColor
            alpha = 170
            strokeWidth = 2f
            strokeCap = Paint.Cap.ROUND

            pathEffect = DashPathEffect(
                floatArrayOf(5f, 9f),
                -animationProgress * 56f
            )
        }

        canvas.drawPath(trail, paint)

        resetPaint()
    }

    private fun drawSparkles(canvas: Canvas) {
        drawSparkle(canvas, 65f, 43f, 12f, 0f)
        drawSparkle(canvas, 290f, 45f, 15f, 0.25f)
        drawSparkle(canvas, 75f, 167f, 9f, 0.5f)
        drawSparkle(canvas, 280f, 161f, 10f, 0.75f)
        drawSparkle(canvas, 225f, 25f, 6f, 0.4f)
        drawSparkle(canvas, 140f, 190f, 5f, 0.8f)
    }

    private fun drawSparkle(
        canvas: Canvas,
        x: Float,
        y: Float,
        size: Float,
        phase: Float
    ) {
        val wave = (
                (sin(
                    (animationProgress + phase) * 2.0 * PI
                ) + 1.0) / 2.0
                ).toFloat()

        val animatedSize = size * (0.65f + wave * 0.5f)

        val sparkle = Path().apply {
            moveTo(x, y - animatedSize)

            quadTo(
                x, y,
                x + animatedSize, y
            )

            quadTo(
                x, y,
                x, y + animatedSize
            )

            quadTo(
                x, y,
                x - animatedSize, y
            )

            quadTo(
                x, y,
                x, y - animatedSize
            )

            close()
        }

        paint.apply {
            style = Paint.Style.FILL
            color = sparkleColor
            alpha = (65 + wave * 190).toInt()
        }

        canvas.drawPath(sparkle, paint)

        resetPaint()
    }

    private fun drawFloatingEnvelope(canvas: Canvas) {
        val angle = animationProgress * 2.0 * PI

        val movementX = (-cos(angle) * 11).toFloat()
        val movementY = (cos(angle) * 10).toFloat()

        val rotation = (
                -3.0 - cos(angle) * 7.0
                ).toFloat()

        canvas.save()

        canvas.translate(movementX, movementY)
        canvas.rotate(rotation, 180f, 110f)

        drawEnvelopeShadow(canvas)
        drawEnvelopeBody(canvas)
        drawEnvelopeFolds(canvas)
        drawEnvelopeFlap(canvas)
        drawWaxSeal(canvas)

        canvas.restore()
    }

    private fun drawEnvelopeShadow(canvas: Canvas) {
        paint.apply {
            style = Paint.Style.FILL
            color = Color.BLACK
            alpha = 45
        }

        canvas.drawRoundRect(
            RectF(102f, 64f, 268f, 174f),
            9f,
            9f,
            paint
        )

        resetPaint()
    }

    private fun drawEnvelopeBody(canvas: Canvas) {
        val body = RectF(
            97f,
            55f,
            263f,
            165f
        )

        paint.apply {
            style = Paint.Style.FILL
            color = envelopeColor
        }

        canvas.drawRoundRect(
            body,
            8f,
            8f,
            paint
        )

        paint.apply {
            style = Paint.Style.STROKE
            color = envelopeOutline
            strokeWidth = 1.2f
        }

        canvas.drawRoundRect(
            body,
            8f,
            8f,
            paint
        )

        resetPaint()
    }

    private fun drawEnvelopeFolds(canvas: Canvas) {
        val bottomFold = Path().apply {
            moveTo(98f, 161f)
            lineTo(180f, 98f)
            lineTo(262f, 161f)
            quadTo(262f, 165f, 255f, 165f)
            lineTo(105f, 165f)
            quadTo(98f, 165f, 98f, 161f)
            close()
        }

        paint.apply {
            style = Paint.Style.FILL
            color = envelopeLight
        }

        canvas.drawPath(bottomFold, paint)

        paint.apply {
            style = Paint.Style.STROKE
            color = envelopeOutline
            strokeWidth = 1.2f
            strokeJoin = Paint.Join.ROUND
        }

        canvas.drawPath(bottomFold, paint)

        resetPaint()
    }

    private fun drawEnvelopeFlap(canvas: Canvas) {
        val flap = Path().apply {
            moveTo(98f, 59f)
            quadTo(98f, 55f, 105f, 55f)
            lineTo(255f, 55f)
            quadTo(262f, 55f, 262f, 59f)

            lineTo(185f, 119f)

            quadTo(
                180f, 124f,
                175f, 119f
            )

            close()
        }

        paint.apply {
            style = Paint.Style.FILL
            color = envelopeFlap
        }

        canvas.drawPath(flap, paint)

        paint.apply {
            style = Paint.Style.STROKE
            color = envelopeOutline
            strokeWidth = 1.2f
            strokeJoin = Paint.Join.ROUND
        }

        canvas.drawPath(flap, paint)

        resetPaint()
    }

    private fun drawWaxSeal(canvas: Canvas) {
        paint.apply {
            style = Paint.Style.FILL
            color = sealColor
        }

        canvas.drawCircle(
            180f,
            121f,
            16f,
            paint
        )

        paint.apply {
            style = Paint.Style.STROKE
            color = sealOutline
            strokeWidth = 2f
        }

        canvas.drawCircle(
            180f,
            121f,
            14f,
            paint
        )

        val heart = Path().apply {
            moveTo(180f, 130f)

            cubicTo(
                155f, 115f,
                172f, 106f,
                180f, 117f
            )

            cubicTo(
                188f, 106f,
                205f, 115f,
                180f, 130f
            )

            close()
        }

        paint.apply {
            style = Paint.Style.FILL
            color = heartColor
        }

        canvas.drawPath(heart, paint)

        resetPaint()
    }

    private fun resetPaint() {
        paint.apply {
            alpha = 255
            style = Paint.Style.FILL
            pathEffect = null
            strokeWidth = 1f
            strokeCap = Paint.Cap.BUTT
            strokeJoin = Paint.Join.MITER
        }
    }
}
