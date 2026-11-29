package com.example.letterature.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.util.AttributeSet
import android.view.View

class BluetoothStatusView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    enum class Status(
        val backgroundColor: String,
        val iconColor: String,
        val description: String
    ) {

        CONNECTED(
            "#E2E9DC",
            "#627A50",
            "Bluetooth connected"
        ),

        DISCONNECTED(
            "#EEE2CD",
            "#A18454",
            "Bluetooth on, no connected device"
        ),

        OFF(
            "#E8DEDA",
            "#947B73",
            "Bluetooth off"
        ),

        UNAVAILABLE(
            "#E8DEDA",
            "#947B73",
            "Bluetooth unavailable"
        ),

        UNKNOWN(
            "#E8DEDA",
            "#947B73",
            "Bluetooth status unavailable"
        )
    }

    private val paint = Paint(
        Paint.ANTI_ALIAS_FLAG
    )

    private var currentStatus =
        Status.UNKNOWN

    init {

        isClickable = true
        isFocusable = true

        updateAccessibility()
    }

    // UPDATE BLUETOOTH STATUS

    fun setStatus(status: Status) {

        if (currentStatus == status) return

        currentStatus = status

        updateAccessibility()

        invalidate()
    }

    private fun updateAccessibility() {

        contentDescription =
            "${currentStatus.description}. " +
                    "Tap for Bluetooth settings."
    }

    // DRAW STATUS INDICATOR

    override fun onDraw(canvas: Canvas) {

        super.onDraw(canvas)

        val referenceSize = 44f

        val scale = minOf(

            width / referenceSize,

            height / referenceSize
        )

        if (scale <= 0f) return

        canvas.save()

        canvas.translate(

            (width - referenceSize * scale) / 2f,

            (height - referenceSize * scale) / 2f
        )

        canvas.scale(scale, scale)

        drawBackground(canvas)

        drawBluetoothIcon(canvas)

        when (currentStatus) {

            Status.CONNECTED -> {

                drawConnectionDot(canvas)
            }

            Status.OFF,
            Status.UNAVAILABLE -> {

                drawDisabledLine(canvas)
            }

            Status.DISCONNECTED,
            Status.UNKNOWN -> Unit
        }

        canvas.restore()
    }

    // CIRCULAR BACKGROUND

    private fun drawBackground(canvas: Canvas) {

        paint.reset()

        paint.isAntiAlias = true

        paint.style = Paint.Style.FILL

        paint.color = Color.parseColor(
            currentStatus.backgroundColor
        )

        canvas.drawCircle(

            22f,

            22f,

            21f,

            paint
        )
    }

    // BLUETOOTH SYMBOL

    private fun drawBluetoothIcon(canvas: Canvas) {

        paint.reset()

        paint.isAntiAlias = true

        paint.style = Paint.Style.STROKE

        paint.strokeWidth = 1.9f

        paint.strokeCap = Paint.Cap.ROUND

        paint.strokeJoin = Paint.Join.ROUND

        paint.color = Color.parseColor(
            currentStatus.iconColor
        )

        val bluetoothPath = Path().apply {

            moveTo(22f, 11f)

            lineTo(22f, 33f)

            lineTo(29f, 26f)

            lineTo(15f, 16f)

            moveTo(15f, 28f)

            lineTo(29f, 18f)

            lineTo(22f, 11f)
        }

        canvas.drawPath(
            bluetoothPath,
            paint
        )
    }

    // GREEN CONNECTION DOT

    private fun drawConnectionDot(canvas: Canvas) {

        paint.style = Paint.Style.FILL

        paint.color =
            Color.parseColor("#F7F2EB")

        canvas.drawCircle(

            35f,

            35f,

            5.5f,

            paint
        )

        paint.color =
            Color.parseColor("#627A50")

        canvas.drawCircle(

            35f,

            35f,

            3.7f,

            paint
        )
    }

    // BLUETOOTH OFF INDICATOR

    private fun drawDisabledLine(canvas: Canvas) {

        paint.style = Paint.Style.STROKE

        paint.strokeCap = Paint.Cap.ROUND

        paint.strokeWidth = 4.5f

        paint.color = Color.parseColor(
            currentStatus.backgroundColor
        )

        canvas.drawLine(

            12f, 12f,

            32f, 32f,

            paint
        )

        paint.strokeWidth = 1.9f

        paint.color = Color.parseColor(
            currentStatus.iconColor
        )

        canvas.drawLine(

            12f, 12f,

            32f, 32f,

            paint
        )
    }
}
