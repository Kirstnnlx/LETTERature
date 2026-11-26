package com.example.letterature.ui

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.SweepGradient
import android.util.AttributeSet
import android.view.View
import android.view.animation.LinearInterpolator
import kotlin.math.cos
import kotlin.math.sin

class BluetoothRadarView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    private val ringColor = Color.parseColor("#80698D")
    private val accentColor = Color.parseColor("#E9A8C4")
    private val backgroundColor = Color.parseColor("#30223F")
    private val labelColor = Color.parseColor("#F8EDE7")
    private val deviceColor = Color.parseColor("#B3A0CC")

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    private var sweepAngle = 0f
    private var scanAnimator: ValueAnimator? = null
    private var isScanning = false

    // RADAR DEVICE MODEL

    private data class RadarDevice(
        val address: String,
        val name: String,
        val positionIndex: Int
    )

    private val radarDevices =
        linkedMapOf<String, RadarDevice>()

    private val maxVisibleDevices = 8

    // ADD OR UPDATE A DISCOVERED DEVICE

    fun addDevice(
        address: String,
        name: String
    ) {

        val existingDevice = radarDevices[address]

        if (existingDevice != null) {

            radarDevices[address] =
                existingDevice.copy(name = name)

        } else {

            radarDevices[address] = RadarDevice(
                address = address,
                name = name,
                positionIndex = radarDevices.size
            )
        }

        invalidate()
    }

    // CLEAR PREVIOUS SCAN RESULTS

    fun clearDevices() {

        radarDevices.clear()

        invalidate()
    }

    // DRAW RADAR

    override fun onDraw(canvas: Canvas) {

        super.onDraw(canvas)

        val centerX = width / 2f
        val centerY = height / 2f

        val radius = minOf(width, height) * 0.43f

        if (radius <= 0f) return

        drawRadarRings(
            canvas,
            centerX,
            centerY,
            radius
        )

        if (isScanning) {

            drawRadarSweep(
                canvas,
                centerX,
                centerY,
                radius
            )
        }

        drawDiscoveredDevices(
            canvas,
            centerX,
            centerY,
            radius
        )

        drawCenterDevice(
            canvas,
            centerX,
            centerY,
            radius
        )
    }

    // RADAR RINGS AND CROSSHAIR

    private fun drawRadarRings(
        canvas: Canvas,
        centerX: Float,
        centerY: Float,
        radius: Float
    ) {

        paint.shader = null
        paint.color = ringColor
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = dp(1f)
        paint.alpha = 255

        for (ring in 1..4) {

            canvas.drawCircle(
                centerX,
                centerY,
                radius * ring / 4f,
                paint
            )
        }

        paint.alpha = 100

        canvas.drawLine(
            centerX - radius,
            centerY,
            centerX + radius,
            centerY,
            paint
        )

        canvas.drawLine(
            centerX,
            centerY - radius,
            centerX,
            centerY + radius,
            paint
        )

        paint.alpha = 255
    }

    // ROTATING SCANNING SWEEP

    private fun drawRadarSweep(
        canvas: Canvas,
        centerX: Float,
        centerY: Float,
        radius: Float
    ) {

        canvas.save()

        canvas.rotate(
            sweepAngle,
            centerX,
            centerY
        )

        paint.style = Paint.Style.FILL

        paint.shader = SweepGradient(
            centerX,
            centerY,
            intArrayOf(
                Color.TRANSPARENT,
                Color.TRANSPARENT,
                Color.argb(110, 233, 168, 196),
                Color.TRANSPARENT
            ),
            floatArrayOf(
                0f,
                0.75f,
                0.999f,
                1f
            )
        )

        canvas.drawCircle(
            centerX,
            centerY,
            radius,
            paint
        )

        paint.shader = null
        paint.color = accentColor
        paint.strokeWidth = dp(2f)

        canvas.drawLine(
            centerX,
            centerY,
            centerX + radius,
            centerY,
            paint
        )

        canvas.restore()
    }

    // DRAW DISCOVERED DEVICES

    private fun drawDiscoveredDevices(
        canvas: Canvas,
        centerX: Float,
        centerY: Float,
        radius: Float
    ) {

        val visibleDevices =
            radarDevices.values.take(maxVisibleDevices)

        visibleDevices.forEach { device ->

            val angleDegrees =
                -90f + device.positionIndex * 135f

            val angleRadians =
                Math.toRadians(angleDegrees.toDouble())

            val distance =
                if (device.positionIndex % 2 == 0) {

                    radius * 0.65f

                } else {

                    radius * 0.83f
                }

            val deviceX =
                centerX +
                        cos(angleRadians).toFloat() * distance

            val deviceY =
                centerY +
                        sin(angleRadians).toFloat() * distance

            val iconRadius =
                minOf(dp(15f), radius * 0.12f)

            drawPhoneIcon(
                canvas = canvas,
                x = deviceX,
                y = deviceY,
                iconRadius = iconRadius,
                circleColor = deviceColor
            )

            drawDeviceLabel(
                canvas = canvas,
                name = device.name,
                x = deviceX,
                y = deviceY + iconRadius + dp(13f)
            )
        }

        val remainingDevices =
            radarDevices.size - maxVisibleDevices

        if (remainingDevices > 0) {

            paint.shader = null
            paint.style = Paint.Style.FILL
            paint.color = labelColor
            paint.textAlign = Paint.Align.CENTER
            paint.textSize = dp(11f)

            canvas.drawText(
                "+$remainingDevices more devices",
                centerX,
                height - dp(5f),
                paint
            )
        }
    }

    // DRAW THE USER'S DEVICE

    private fun drawCenterDevice(
        canvas: Canvas,
        centerX: Float,
        centerY: Float,
        radius: Float
    ) {

        val deviceRadius = radius * 0.18f

        drawPhoneIcon(
            canvas = canvas,
            x = centerX,
            y = centerY,
            iconRadius = deviceRadius,
            circleColor = accentColor
        )

        drawDeviceLabel(
            canvas = canvas,
            name = "You",
            x = centerX,
            y = centerY + deviceRadius + dp(16f)
        )
    }

    // REUSABLE PHONE ICON

    private fun drawPhoneIcon(
        canvas: Canvas,
        x: Float,
        y: Float,
        iconRadius: Float,
        circleColor: Int
    ) {

        paint.shader = null
        paint.style = Paint.Style.FILL
        paint.color = circleColor

        canvas.drawCircle(
            x,
            y,
            iconRadius,
            paint
        )

        val phoneWidth = iconRadius * 0.65f
        val phoneHeight = iconRadius * 1.1f

        val phoneRect = RectF(
            x - phoneWidth / 2f,
            y - phoneHeight / 2f,
            x + phoneWidth / 2f,
            y + phoneHeight / 2f
        )

        paint.color = backgroundColor
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = dp(1.5f)

        canvas.drawRoundRect(
            phoneRect,
            dp(2f),
            dp(2f),
            paint
        )

        paint.style = Paint.Style.FILL

        canvas.drawCircle(
            x,
            phoneRect.bottom - phoneHeight * 0.15f,
            dp(1f),
            paint
        )
    }

    // DEVICE NAME LABEL

    private fun drawDeviceLabel(
        canvas: Canvas,
        name: String,
        x: Float,
        y: Float
    ) {

        paint.shader = null
        paint.style = Paint.Style.FILL
        paint.color = labelColor
        paint.textSize = dp(11f)
        paint.textAlign = Paint.Align.CENTER

        val displayName =
            if (name.length > 14) {

                name.take(12) + "..."

            } else {

                name
            }

        val halfTextWidth =
            paint.measureText(displayName) / 2f

        val safeX = x.coerceIn(
            halfTextWidth,
            maxOf(
                halfTextWidth,
                width - halfTextWidth
            )
        )

        val safeY = y.coerceIn(
            dp(12f),
            maxOf(dp(12f), height - dp(4f))
        )

        canvas.drawText(
            displayName,
            safeX,
            safeY,
            paint
        )
    }

    // START SCANNING ANIMATION

    fun startScanning() {

        if (isScanning) return

        isScanning = true

        scanAnimator = ValueAnimator.ofFloat(
            0f,
            360f
        ).apply {

            duration = 3500L

            repeatCount = ValueAnimator.INFINITE

            interpolator = LinearInterpolator()

            addUpdateListener { animation ->

                sweepAngle =
                    animation.animatedValue as Float

                invalidate()
            }

            start()
        }
    }

    // STOP SCANNING ANIMATION

    fun stopScanning() {

        isScanning = false

        scanAnimator?.cancel()

        scanAnimator = null

        invalidate()
    }

    // CLEAN UP ANIMATION

    override fun onDetachedFromWindow() {

        stopScanning()

        super.onDetachedFromWindow()
    }

    private fun dp(value: Float): Float {

        return value * resources.displayMetrics.density
    }
}