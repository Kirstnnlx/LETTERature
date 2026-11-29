package com.example.letterature.ui

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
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

    enum class AnimationMode {
        SENDING,
        INCOMING
    }

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    private var animationProgress = 0f
    private var animator: ValueAnimator? = null

    var animationMode = AnimationMode.SENDING
        set(value) {
            field = value
            invalidate()
        }

    // Vintage stationery palette

    private val paperIvory = Color.parseColor("#FFF6E7")
    private val paperCream = Color.parseColor("#F4E6D2")
    private val paperBeige = Color.parseColor("#EADCC7")
    private val paperBrown = Color.parseColor("#C7AA87")
    private val paperOutline = Color.parseColor("#B79B79")

    private val sealLight = Color.parseColor("#B35D5C")
    private val sealCrimson = Color.parseColor("#8D343C")
    private val sealDark = Color.parseColor("#67232D")
    private val sealOutline = Color.parseColor("#C08077")
    private val heartColor = Color.parseColor("#D5A299")

    private val sparkleGold = Color.parseColor("#B99B65")
    private val trailGold = Color.parseColor("#D7B783")

    fun startAnimation() {
        if (animator?.isRunning == true) return

        animator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 3600L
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

        if (animationMode == AnimationMode.SENDING) {
            drawOrbit(canvas)
            drawFlightTrail(canvas)
        } else {
            drawGroundShadow(canvas)
        }

        drawSparkles(canvas)
        drawFloatingEnvelope(canvas)

        canvas.restore()
    }

    // Sending animation decorations

    private fun drawOrbit(canvas: Canvas) {
        canvas.save()

        canvas.rotate(-20f, 180f, 110f)

        paint.apply {
            style = Paint.Style.STROKE
            color = sparkleGold
            alpha = 90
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
            color = trailGold
            alpha = 180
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

    // Incoming envelope shadow

    private fun drawGroundShadow(canvas: Canvas) {
        val wave = (
                (cos(animationProgress * 2.0 * PI) + 1.0) / 2.0
                ).toFloat()

        val shadowWidth = 76f + wave * 14f

        paint.apply {
            style = Paint.Style.FILL
            color = Color.parseColor("#806144")
            alpha = (12 + wave * 16).toInt()
        }

        canvas.drawOval(
            RectF(
                180f - shadowWidth,
                188f,
                180f + shadowWidth,
                199f
            ),
            paint
        )

        resetPaint()
    }

    // Twinkling antique gold sparkles

    private fun drawSparkles(canvas: Canvas) {
        drawSparkle(canvas, 65f, 43f, 12f, 0f)
        drawSparkle(canvas, 290f, 45f, 15f, 0.25f)
        drawSparkle(canvas, 75f, 167f, 9f, 0.5f)
        drawSparkle(canvas, 280f, 161f, 10f, 0.75f)
        drawSparkle(canvas, 225f, 25f, 6f, 0.4f)
        drawSparkle(canvas, 45f, 115f, 4f, 0.8f)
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
            quadTo(x, y, x + animatedSize, y)
            quadTo(x, y, x, y + animatedSize)
            quadTo(x, y, x - animatedSize, y)
            quadTo(x, y, x, y - animatedSize)
            close()
        }

        paint.apply {
            style = Paint.Style.FILL

            color = if (animationMode == AnimationMode.SENDING) {
                trailGold
            } else {
                sparkleGold
            }

            alpha = (55 + wave * 190).toInt()
        }

        canvas.drawPath(sparkle, paint)

        resetPaint()
    }

    // Shared envelope movement

    private fun drawFloatingEnvelope(canvas: Canvas) {
        val angle = animationProgress * 2.0 * PI
        val wave = cos(angle).toFloat()

        val movementX: Float
        val movementY: Float
        val rotation: Float

        if (animationMode == AnimationMode.SENDING) {
            movementX = -wave * 11f
            movementY = wave * 10f
            rotation = -3f - wave * 7f
        } else {
            movementX = wave * 2f
            movementY = -3f + wave * 7f
            rotation = -1f - wave * 4f
        }

        canvas.save()

        canvas.translate(movementX, movementY)
        canvas.rotate(rotation, 180f, 110f)

        drawEnvelopeShadow(canvas)
        drawEnvelopeBody(canvas)
        drawEnvelopeFolds(canvas)
        drawEnvelopeFlap(canvas)
        drawPaperHighlights(canvas)
        drawWaxSeal(canvas)

        canvas.restore()
    }

    // Soft dimensional envelope shadow

    private fun drawEnvelopeShadow(canvas: Canvas) {
        for (i in 5 downTo 1) {
            val spread = i * 1.3f

            paint.apply {
                style = Paint.Style.FILL
                color = Color.parseColor("#59402E")
                alpha = 7
            }

            canvas.drawRoundRect(
                RectF(
                    84f - spread + 3f,
                    49f - spread + 7f,
                    276f + spread + 3f,
                    171f + spread + 7f
                ),
                9f + spread,
                9f + spread,
                paint
            )
        }

        resetPaint()
    }

    // Parchment envelope body

    private fun drawEnvelopeBody(canvas: Canvas) {
        val body = RectF(
            84f,
            49f,
            276f,
            171f
        )

        paint.apply {
            style = Paint.Style.FILL
            shader = LinearGradient(
                84f, 49f,
                276f, 171f,
                paperBeige,
                paperBrown,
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

        paint.apply {
            style = Paint.Style.STROKE
            color = paperOutline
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

    // Bottom paper folds

    private fun drawEnvelopeFolds(canvas: Canvas) {
        val bottomFold = Path().apply {
            moveTo(85f, 166f)
            lineTo(173f, 96f)

            quadTo(
                180f, 90f,
                187f, 96f
            )

            lineTo(275f, 166f)
            quadTo(275f, 171f, 268f, 171f)
            lineTo(92f, 171f)
            quadTo(85f, 171f, 85f, 166f)
            close()
        }

        paint.apply {
            style = Paint.Style.FILL

            shader = LinearGradient(
                180f, 92f,
                180f, 171f,
                Color.parseColor("#DCC3A4"),
                paperCream,
                Shader.TileMode.CLAMP
            )
        }

        canvas.drawPath(bottomFold, paint)

        resetPaint()

        paint.apply {
            style = Paint.Style.STROKE
            color = paperOutline
            strokeWidth = 1.1f
            strokeJoin = Paint.Join.ROUND
        }

        canvas.drawPath(bottomFold, paint)

        resetPaint()
    }

    // Ivory envelope flap

    private fun drawEnvelopeFlap(canvas: Canvas) {
        val flap = Path().apply {
            moveTo(85f, 54f)
            quadTo(85f, 49f, 92f, 49f)
            lineTo(268f, 49f)
            quadTo(275f, 49f, 275f, 54f)

            lineTo(188f, 124f)

            quadTo(
                180f, 132f,
                172f, 124f
            )

            close()
        }

        paint.apply {
            style = Paint.Style.FILL

            shader = LinearGradient(
                180f, 49f,
                180f, 132f,
                paperIvory,
                Color.parseColor("#E4CEB0"),
                Shader.TileMode.CLAMP
            )
        }

        canvas.drawPath(flap, paint)

        resetPaint()

        paint.apply {
            style = Paint.Style.STROKE
            color = paperOutline
            strokeWidth = 1.1f
            strokeJoin = Paint.Join.ROUND
        }

        canvas.drawPath(flap, paint)

        resetPaint()
    }

    // Delicate paper edge highlights

    private fun drawPaperHighlights(canvas: Canvas) {
        paint.apply {
            style = Paint.Style.STROKE
            color = Color.parseColor("#FFF9F0")
            strokeWidth = 1.4f
            strokeCap = Paint.Cap.ROUND
            alpha = 195
        }

        canvas.drawLine(
            94f, 53f,
            266f, 53f,
            paint
        )

        paint.alpha = 150
        paint.strokeWidth = 1f

        canvas.drawLine(
            96f, 167f,
            264f, 167f,
            paint
        )

        resetPaint()
    }

    // Handcrafted crimson wax seal

    private fun drawWaxSeal(canvas: Canvas) {
        val waxShape = Path().apply {
            moveTo(180f, 103f)

            cubicTo(
                188f, 101f,
                196f, 106f,
                200f, 114f
            )

            cubicTo(
                205f, 122f,
                203f, 134f,
                198f, 140f
            )

            cubicTo(
                192f, 148f,
                180f, 149f,
                172f, 145f
            )

            cubicTo(
                162f, 146f,
                155f, 137f,
                157f, 128f
            )

            cubicTo(
                153f, 120f,
                160f, 109f,
                169f, 106f
            )

            quadTo(
                175f, 102f,
                180f, 103f
            )

            close()
        }

        // Seal shadow

        canvas.save()
        canvas.translate(1f, 3f)

        paint.apply {
            style = Paint.Style.FILL
            color = sealDark
            alpha = 55
        }

        canvas.drawPath(waxShape, paint)

        resetPaint()
        canvas.restore()

        // Wax gradient

        paint.apply {
            style = Paint.Style.FILL

            shader = RadialGradient(
                173f,
                113f,
                36f,
                intArrayOf(
                    sealLight,
                    sealCrimson,
                    sealDark
                ),
                floatArrayOf(
                    0f,
                    0.65f,
                    1f
                ),
                Shader.TileMode.CLAMP
            )
        }

        canvas.drawPath(waxShape, paint)

        resetPaint()

        paint.apply {
            style = Paint.Style.STROKE
            color = sealDark
            strokeWidth = 1f
        }

        canvas.drawPath(waxShape, paint)

        resetPaint()

        // Embossed outer ring

        paint.apply {
            style = Paint.Style.STROKE
            color = sealOutline
            strokeWidth = 1.5f
            alpha = 210
        }

        canvas.drawCircle(
            180f,
            126f,
            17f,
            paint
        )

        resetPaint()

        paint.apply {
            style = Paint.Style.STROKE
            color = sealDark
            strokeWidth = 0.9f
        }

        canvas.drawCircle(
            180f,
            126f,
            14.5f,
            paint
        )

        resetPaint()

        // Signature heart

        val heart = Path().apply {
            moveTo(180f, 137f)

            cubicTo(
                156f, 122f,
                172f, 112f,
                180f, 123f
            )

            cubicTo(
                188f, 112f,
                204f, 122f,
                180f, 137f
            )

            close()
        }

        canvas.save()
        canvas.translate(0f, 1.3f)

        paint.apply {
            style = Paint.Style.FILL
            color = sealDark
            alpha = 180
        }

        canvas.drawPath(heart, paint)

        resetPaint()
        canvas.restore()

        paint.apply {
            style = Paint.Style.FILL

            shader = LinearGradient(
                180f, 115f,
                180f, 137f,
                Color.parseColor("#E8B7AA"),
                heartColor,
                Shader.TileMode.CLAMP
            )
        }

        canvas.drawPath(heart, paint)

        resetPaint()

        // Subtle wax highlight

        val highlight = Path().apply {
            moveTo(164f, 117f)

            quadTo(
                168f, 110f,
                176f, 109f
            )
        }

        paint.apply {
            style = Paint.Style.STROKE
            color = Color.parseColor("#E0A095")
            strokeWidth = 1.5f
            strokeCap = Paint.Cap.ROUND
            alpha = 140
        }

        canvas.drawPath(highlight, paint)

        resetPaint()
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
