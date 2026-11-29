package com.example.letterature.ui

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.SweepGradient
import android.graphics.Typeface
import android.util.AttributeSet
import android.view.View
import android.view.animation.LinearInterpolator
import kotlin.math.cos
import kotlin.math.sin

class BluetoothRadarView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    // VINTAGE COLOR PALETTE

    private val ringColor =
        Color.parseColor("#C9B5A2")

    private val outerRingColor =
        Color.parseColor("#B49A83")

    private val accentColor =
        Color.parseColor("#943D46")

    private val creamColor =
        Color.parseColor("#FFF7EF")

    private val ivoryColor =
        Color.parseColor("#FFFCF7")

    private val labelColor =
        Color.parseColor("#795548")

    private val espressoColor =
        Color.parseColor("#382B25")

    private val screenColor =
        Color.parseColor("#D8C8BE")

    // INDIVIDUALLY COLORED DEVICE ICONS

    private val deviceColors = intArrayOf(

        Color.parseColor("#B6CBDC"), // Dusty blue

        Color.parseColor("#D5B88D"), // Muted gold

        Color.parseColor("#C7D0AF"), // Sage green

        Color.parseColor("#C6B3D5")  // Lavender
    )

    private val paint =
        Paint(Paint.ANTI_ALIAS_FLAG)

    private val labelTypeface =
        Typeface.create("sans-serif", Typeface.NORMAL)

    private val boldTypeface =
        Typeface.create("sans-serif", Typeface.BOLD)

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

    // MAIN RADAR DRAWING

    override fun onDraw(canvas: Canvas) {

        super.onDraw(canvas)

        val centerX = width / 2f

        val centerY = height / 2f

        val radius = minOf(width, height) * 0.42f

        if (radius <= 0f) return

        drawRadarBackground(
            canvas,
            centerX,
            centerY,
            radius
        )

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

    // WARM PARCHMENT RADAR BACKGROUND

    private fun drawRadarBackground(
        canvas: Canvas,
        centerX: Float,
        centerY: Float,
        radius: Float
    ) {

        resetPaint()

        paint.shader = RadialGradient(
            centerX,
            centerY,
            radius,
            intArrayOf(
                Color.parseColor("#E6D8C7"),
                Color.parseColor("#F7F2EB")
            ),
            null,
            Shader.TileMode.CLAMP
        )

        canvas.drawCircle(
            centerX,
            centerY,
            radius,
            paint
        )

        paint.shader = null
    }

    // RADAR RINGS AND CROSSHAIR

    private fun drawRadarRings(
        canvas: Canvas,
        centerX: Float,
        centerY: Float,
        radius: Float
    ) {

        resetPaint()

        paint.color = ringColor

        paint.style = Paint.Style.STROKE

        paint.strokeWidth = dp(0.8f)

        paint.pathEffect = DashPathEffect(
            floatArrayOf(
                dp(3f),
                dp(3f)
            ),
            0f
        )

        // Three dashed inner rings.

        for (ring in 1..3) {

            canvas.drawCircle(
                centerX,
                centerY,
                radius * ring / 4f,
                paint
            )
        }

        // Solid outer ring.

        paint.pathEffect = null

        paint.color = outerRingColor

        paint.strokeWidth = dp(1.3f)

        canvas.drawCircle(
            centerX,
            centerY,
            radius,
            paint
        )

        // Subtle crosshair.

        paint.color = ringColor

        paint.alpha = 170

        paint.strokeWidth = dp(0.7f)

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

    // MUTED CRIMSON SCANNING SWEEP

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

        resetPaint()

        paint.shader = SweepGradient(
            centerX,
            centerY,
            intArrayOf(

                Color.TRANSPARENT,

                Color.TRANSPARENT,

                Color.argb(
                    95,
                    148,
                    61,
                    70
                ),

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

        paint.strokeWidth = dp(1.6f)

        paint.strokeCap = Paint.Cap.ROUND

        canvas.drawLine(
            centerX,
            centerY,
            centerX + radius,
            centerY,
            paint
        )

        canvas.restore()
    }

    // DRAW ACTUAL DISCOVERED DEVICES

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
                Math.toRadians(
                    angleDegrees.toDouble()
                )

            val distance =
                if (device.positionIndex % 2 == 0) {

                    radius * 0.60f

                } else {

                    radius * 0.78f
                }

            val deviceX =
                centerX +
                        cos(angleRadians).toFloat() *
                        distance

            val deviceY =
                centerY +
                        sin(angleRadians).toFloat() *
                        distance

            val iconRadius =
                minOf(
                    dp(18f),
                    radius * 0.145f
                )

            val deviceColor =
                deviceColors[
                    device.positionIndex %
                            deviceColors.size
                ]

            drawPhoneIcon(

                canvas = canvas,

                x = deviceX,

                y = deviceY,

                iconRadius = iconRadius,

                phoneColor = deviceColor,

                isOwnDevice = false
            )

            drawDeviceLabel(

                canvas = canvas,

                name = device.name,

                x = deviceX,

                y = deviceY +
                        iconRadius +
                        dp(12f),

                isOwnDevice = false
            )
        }

        val remainingDevices =
            radarDevices.size - maxVisibleDevices

        if (remainingDevices > 0) {

            resetPaint()

            paint.color = labelColor

            paint.textAlign = Paint.Align.CENTER

            paint.textSize = dp(10f)

            paint.typeface = labelTypeface

            canvas.drawText(
                "+$remainingDevices more devices",
                centerX,
                height - dp(5f),
                paint
            )
        }
    }

    // DRAW YOUR OWN DEVICE

    private fun drawCenterDevice(
        canvas: Canvas,
        centerX: Float,
        centerY: Float,
        radius: Float
    ) {

        val deviceRadius =
            radius * 0.19f

        // Soft crimson halo.

        resetPaint()

        paint.color =
            Color.argb(
                28,
                148,
                61,
                70
            )

        canvas.drawCircle(
            centerX,
            centerY,
            deviceRadius * 1.23f,
            paint
        )

        drawPhoneIcon(

            canvas = canvas,

            x = centerX,

            y = centerY,

            iconRadius = deviceRadius,

            phoneColor = creamColor,

            isOwnDevice = true
        )

        drawDeviceLabel(

            canvas = canvas,

            name = "You",

            x = centerX,

            y = centerY +
                    deviceRadius +
                    dp(15f),

            isOwnDevice = true
        )
    }

    // COLORED PHONE ILLUSTRATION

    private fun drawPhoneIcon(
        canvas: Canvas,
        x: Float,
        y: Float,
        iconRadius: Float,
        phoneColor: Int,
        isOwnDevice: Boolean
    ) {

        resetPaint()

        // Circular backing.

        paint.color =
            if (isOwnDevice) {
                accentColor
            } else {
                ivoryColor
            }

        canvas.drawCircle(
            x,
            y,
            iconRadius,
            paint
        )

        // Circular outline.

        paint.style = Paint.Style.STROKE

        paint.color =
            if (isOwnDevice) {
                Color.parseColor("#78313B")
            } else {
                ringColor
            }

        paint.strokeWidth = dp(0.9f)

        canvas.drawCircle(
            x,
            y,
            iconRadius,
            paint
        )

        val phoneWidth =
            iconRadius * 0.88f

        val phoneHeight =
            iconRadius * 1.48f

        val phoneRect = RectF(

            x - phoneWidth / 2f,

            y - phoneHeight / 2f,

            x + phoneWidth / 2f,

            y + phoneHeight / 2f
        )

        // Colored phone body.

        paint.style = Paint.Style.FILL

        paint.color = phoneColor

        canvas.drawRoundRect(

            phoneRect,

            iconRadius * 0.18f,

            iconRadius * 0.18f,

            paint
        )

        // Phone outline.

        paint.style = Paint.Style.STROKE

        paint.color =
            if (isOwnDevice) {
                creamColor
            } else {
                labelColor
            }

        paint.strokeWidth = dp(0.7f)

        canvas.drawRoundRect(

            phoneRect,

            iconRadius * 0.18f,

            iconRadius * 0.18f,

            paint
        )

        // Display area.

        val screenRect = RectF(

            phoneRect.left +
                    phoneWidth * 0.15f,

            phoneRect.top +
                    phoneHeight * 0.17f,

            phoneRect.right -
                    phoneWidth * 0.15f,

            phoneRect.bottom -
                    phoneHeight * 0.19f
        )

        paint.style = Paint.Style.FILL

        paint.color =
            if (isOwnDevice) {
                screenColor
            } else {
                creamColor
            }

        canvas.drawRoundRect(

            screenRect,

            iconRadius * 0.08f,

            iconRadius * 0.08f,

            paint
        )

        // Small speaker line.

        paint.color =
            if (isOwnDevice) {
                accentColor
            } else {
                labelColor
            }

        paint.strokeWidth =
            dp(0.8f)

        paint.strokeCap =
            Paint.Cap.ROUND

        canvas.drawLine(

            x - phoneWidth * 0.13f,

            phoneRect.top +
                    phoneHeight * 0.09f,

            x + phoneWidth * 0.13f,

            phoneRect.top +
                    phoneHeight * 0.09f,

            paint
        )

        // Small home indicator.

        canvas.drawLine(

            x - phoneWidth * 0.15f,

            phoneRect.bottom -
                    phoneHeight * 0.09f,

            x + phoneWidth * 0.15f,

            phoneRect.bottom -
                    phoneHeight * 0.09f,

            paint
        )
    }

    // DEVICE NAME LABELS

    private fun drawDeviceLabel(
        canvas: Canvas,
        name: String,
        x: Float,
        y: Float,
        isOwnDevice: Boolean
    ) {

        resetPaint()

        paint.color =
            if (isOwnDevice) {
                accentColor
            } else {
                espressoColor
            }

        paint.textSize =
            if (isOwnDevice) {
                dp(11f)
            } else {
                dp(10f)
            }

        paint.typeface =
            if (isOwnDevice) {
                boldTypeface
            } else {
                labelTypeface
            }

        paint.textAlign =
            Paint.Align.CENTER

        var displayName =

            if (name.length > 14) {

                name.take(12) + "..."

            } else {

                name
            }

        // Prevent names from occupying too much space.

        val maxLabelWidth =
            minOf(
                dp(96f),
                width * 0.38f
            )

        while (
            paint.measureText(displayName) >
            maxLabelWidth &&
            displayName.length > 4
        ) {

            displayName =
                displayName
                    .removeSuffix("...")
                    .dropLast(1) + "..."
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

            maxOf(
                dp(12f),
                height - dp(4f)
            )
        )

        canvas.drawText(

            displayName,

            safeX,

            safeY,

            paint
        )
    }

    // RESET DRAWING PAINT

    private fun resetPaint() {

        paint.reset()

        paint.isAntiAlias = true

        paint.style = Paint.Style.FILL

        paint.alpha = 255

        paint.strokeCap = Paint.Cap.ROUND

        paint.strokeJoin = Paint.Join.ROUND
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

        return value *
                resources.displayMetrics.density
    }
}
