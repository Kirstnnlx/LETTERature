package com.example.letterature.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Typeface
import android.util.AttributeSet
import android.view.View
import android.view.ViewGroup
import kotlin.math.roundToInt

class BottomNavigationView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : ViewGroup(context, attrs, defStyleAttr) {

    enum class Tab(val label: String) {
        SAVED("Saved"),
        HOME("Home"),
        CREATE("Create"),
        INBOX("Inbox"),
        SETTINGS("Settings")
    }

    private val cream =
        Color.parseColor("#FAF9F7")

    private val brown =
        Color.parseColor("#795548")

    private val burgundy =
        Color.parseColor("#943D46")

    private val lightCream =
        Color.parseColor("#FFF7EF")

    private val backgroundPaint =
        Paint(Paint.ANTI_ALIAS_FLAG)

    private val backgroundPath = Path()

    private var selectedTab = Tab.HOME

    private var inboxPendingCount = 0

    private var tabListener: ((Tab) -> Unit)? = null

    private val tabs = Tab.entries

    private val navigationItems =
        tabs.map { tab ->

            NavigationItemView(context, tab).apply {

                setOnClickListener {
                    handleTabClick(tab)
                }

                addView(this)
            }
        }

    init {

        setWillNotDraw(false)

        clipChildren = false

        clipToPadding = false

        importantForAccessibility =
            IMPORTANT_FOR_ACCESSIBILITY_NO

        updateSelectedItems()
    }

    // NAVIGATION CALLBACK

    fun setOnTabSelectedListener(
        listener: (Tab) -> Unit
    ) {

        tabListener = listener
    }

    // UPDATE INBOX NOTIFICATION BADGE

    fun setInboxPendingCount(count: Int) {

        val newCount = count.coerceAtLeast(0)

        if (inboxPendingCount == newCount) return

        inboxPendingCount = newCount

        navigationItems
            .firstOrNull { it.tab == Tab.INBOX }
            ?.updateSelectedState(
                selectedTab == Tab.INBOX
            )
    }

    // CHANGE THE ACTIVE NAVIGATION ITEM

    fun setSelectedTab(tab: Tab) {

        if (tab == Tab.CREATE) return

        selectedTab = tab

        updateSelectedItems()
    }

    fun getSelectedTab(): Tab {

        return selectedTab
    }

    private fun handleTabClick(tab: Tab) {

        if (tab != Tab.CREATE) {

            setSelectedTab(tab)
        }

        tabListener?.invoke(tab)
    }

    private fun updateSelectedItems() {

        navigationItems.forEach { item ->

            item.updateSelectedState(
                item.tab == selectedTab
            )
        }
    }

    // MEASURE ALL FIVE NAVIGATION ITEMS

    override fun onMeasure(
        widthMeasureSpec: Int,
        heightMeasureSpec: Int
    ) {

        val desiredWidth =
            dp(360f).roundToInt()

        val desiredHeight =
            dp(94f).roundToInt()

        val measuredWidth =
            resolveSize(
                desiredWidth,
                widthMeasureSpec
            )

        val measuredHeight =
            resolveSize(
                desiredHeight,
                heightMeasureSpec
            )

        setMeasuredDimension(
            measuredWidth,
            measuredHeight
        )

        navigationItems.forEachIndexed { index, item ->

            val left =
                measuredWidth * index / tabs.size

            val right =
                measuredWidth * (index + 1) / tabs.size

            item.measure(

                MeasureSpec.makeMeasureSpec(
                    right - left,
                    MeasureSpec.EXACTLY
                ),

                MeasureSpec.makeMeasureSpec(
                    measuredHeight,
                    MeasureSpec.EXACTLY
                )
            )
        }
    }

    // POSITION ALL FIVE NAVIGATION ITEMS

    override fun onLayout(
        changed: Boolean,
        left: Int,
        top: Int,
        right: Int,
        bottom: Int
    ) {

        navigationItems.forEachIndexed { index, item ->

            val itemLeft =
                width * index / tabs.size

            val itemRight =
                width * (index + 1) / tabs.size

            item.layout(
                itemLeft,
                0,
                itemRight,
                height
            )
        }
    }

    // DRAW THE CREAM NAVIGATION BAR
    // WITH THE CURVED CENTER CUTOUT

    override fun onDraw(canvas: Canvas) {

        super.onDraw(canvas)

        val barTop = dp(26f)

        val cornerRadius = dp(18f)

        val centerX = width / 2f

        val cutoutHalfWidth = minOf(
            dp(40f),
            width / 8f
        )

        val cutoutDepth = dp(34f)

        backgroundPath.reset()

        backgroundPath.apply {

            moveTo(
                0f,
                barTop + cornerRadius
            )

            quadTo(
                0f,
                barTop,
                cornerRadius,
                barTop
            )

            lineTo(
                centerX - cutoutHalfWidth,
                barTop
            )

            // Left edge of center cutout.

            cubicTo(
                centerX - cutoutHalfWidth + dp(10f),
                barTop,

                centerX - dp(34f),
                barTop + cutoutDepth,

                centerX,
                barTop + cutoutDepth
            )

            // Right edge of center cutout.

            cubicTo(
                centerX + dp(34f),
                barTop + cutoutDepth,

                centerX + cutoutHalfWidth - dp(10f),
                barTop,

                centerX + cutoutHalfWidth,
                barTop
            )

            lineTo(
                width - cornerRadius,
                barTop
            )

            quadTo(
                width.toFloat(),
                barTop,
                width.toFloat(),
                barTop + cornerRadius
            )

            lineTo(
                width.toFloat(),
                height.toFloat()
            )

            lineTo(
                0f,
                height.toFloat()
            )

            close()
        }

        backgroundPaint.color = cream

        backgroundPaint.style =
            Paint.Style.FILL

        canvas.drawPath(
            backgroundPath,
            backgroundPaint
        )
    }

    // INDIVIDUAL NAVIGATION ITEM

    private inner class NavigationItemView(
        context: Context,
        val tab: Tab
    ) : View(context) {

        private val paint =
            Paint(Paint.ANTI_ALIAS_FLAG)

        private var active = false

        init {

            isClickable = true

            isFocusable = true

            importantForAccessibility =
                IMPORTANT_FOR_ACCESSIBILITY_YES
        }

        fun updateSelectedState(selected: Boolean) {

            active = selected

            isSelected = selected

            val description = when {

                tab == Tab.CREATE -> {

                    "Create a new letter"
                }

                selected -> {

                    "${tab.label}, selected"
                }

                else -> {

                    tab.label
                }
            }

            contentDescription =

                if (
                    tab == Tab.INBOX &&
                    inboxPendingCount > 0
                ) {

                    val requestLabel =
                        if (inboxPendingCount == 1) {
                            "request"
                        } else {
                            "requests"
                        }

                    "$description, " +
                            "$inboxPendingCount pending $requestLabel"

                } else {

                    description
                }

            invalidate()
        }

        override fun onDraw(canvas: Canvas) {

            super.onDraw(canvas)

            val centerX = width / 2f

            if (tab == Tab.CREATE) {

                drawCreateButton(
                    canvas,
                    centerX
                )

            } else {

                drawRegularIcon(
                    canvas,
                    centerX
                )
            }

            drawLabel(
                canvas,
                centerX
            )

            // Display badge only when requests exist.

            if (
                tab == Tab.INBOX &&
                inboxPendingCount > 0
            ) {

                drawInboxBadge(
                    canvas,
                    centerX
                )
            }
        }

        // INBOX NOTIFICATION BADGE

        private fun drawInboxBadge(
            canvas: Canvas,
            centerX: Float
        ) {

            val badgeText =
                if (inboxPendingCount > 99) {

                    "99+"

                } else {

                    inboxPendingCount.toString()
                }

            paint.reset()

            paint.isAntiAlias = true

            paint.typeface = Typeface.create(
                "sans-serif",
                Typeface.BOLD
            )

            paint.textSize = dp(10f)

            paint.textAlign = Paint.Align.CENTER

            val badgeHeight = dp(18f)

            val badgeWidth = maxOf(
                badgeHeight,
                paint.measureText(badgeText) + dp(8f)
            )

            val badgeCenterX = minOf(
                centerX + dp(12f),
                width - badgeWidth / 2f - dp(2f)
            )

            val badgeCenterY = dp(37f)

            val badgeLeft =
                badgeCenterX - badgeWidth / 2f

            val badgeRight =
                badgeCenterX + badgeWidth / 2f

            val badgeTop =
                badgeCenterY - badgeHeight / 2f

            val badgeBottom =
                badgeCenterY + badgeHeight / 2f

            val badgeRadius =
                badgeHeight / 2f

            // Burgundy badge background.

            paint.style = Paint.Style.FILL

            paint.color = burgundy

            canvas.drawRoundRect(
                badgeLeft,
                badgeTop,
                badgeRight,
                badgeBottom,
                badgeRadius,
                badgeRadius,
                paint
            )

            // Cream outline.

            paint.style = Paint.Style.STROKE

            paint.strokeWidth = dp(1.5f)

            paint.color = cream

            canvas.drawRoundRect(
                badgeLeft,
                badgeTop,
                badgeRight,
                badgeBottom,
                badgeRadius,
                badgeRadius,
                paint
            )

            // Centered notification count.

            paint.style = Paint.Style.FILL

            paint.color = Color.WHITE

            val textBaseline =
                badgeCenterY -
                        (paint.ascent() + paint.descent()) / 2f

            canvas.drawText(
                badgeText,
                badgeCenterX,
                textBaseline,
                paint
            )
        }

        // FLOATING BURGUNDY CREATE BUTTON

        private fun drawCreateButton(
            canvas: Canvas,
            centerX: Float
        ) {

            val centerY = dp(28f)

            val radius = minOf(
                dp(27f),
                width / 2f - dp(3f)
            ).coerceAtLeast(0f)

            // Subtle shadow.

            paint.reset()

            paint.isAntiAlias = true

            paint.style = Paint.Style.FILL

            paint.color =
                Color.parseColor("#23943D46")

            canvas.drawCircle(
                centerX,
                centerY + dp(3f),
                radius,
                paint
            )

            // Main circular button.

            paint.color =

                if (isPressed) {

                    Color.parseColor("#78313A")

                } else {

                    burgundy
                }

            canvas.drawCircle(
                centerX,
                centerY,
                radius,
                paint
            )

            // Plus symbol.

            paint.color = lightCream

            paint.style = Paint.Style.STROKE

            paint.strokeWidth = dp(2.3f)

            paint.strokeCap = Paint.Cap.ROUND

            val plusSize = dp(11f)

            canvas.drawLine(
                centerX - plusSize,
                centerY,
                centerX + plusSize,
                centerY,
                paint
            )

            canvas.drawLine(
                centerX,
                centerY - plusSize,
                centerX,
                centerY + plusSize,
                paint
            )
        }

        // REGULAR OUTLINE ICONS

        private fun drawRegularIcon(
            canvas: Canvas,
            centerX: Float
        ) {

            canvas.save()

            canvas.translate(
                centerX - dp(12f),
                dp(37f)
            )

            val iconScale = dp(1f)

            canvas.scale(
                iconScale,
                iconScale
            )

            paint.reset()

            paint.isAntiAlias = true

            paint.color =

                if (active) {

                    burgundy

                } else {

                    brown
                }

            paint.style = Paint.Style.STROKE

            paint.strokeWidth = 1.7f

            paint.strokeCap = Paint.Cap.ROUND

            paint.strokeJoin = Paint.Join.ROUND

            when (tab) {

                Tab.SAVED -> drawSavedIcon(canvas)

                Tab.HOME -> drawHomeIcon(canvas)

                Tab.INBOX -> drawInboxIcon(canvas)

                Tab.SETTINGS -> drawSettingsIcon(canvas)

                Tab.CREATE -> Unit
            }

            canvas.restore()
        }

        // SAVED BOOKMARK ICON

        private fun drawSavedIcon(canvas: Canvas) {

            val path = Path().apply {

                moveTo(6f, 3f)

                lineTo(18f, 3f)

                lineTo(18f, 21f)

                lineTo(12f, 16f)

                lineTo(6f, 21f)

                close()
            }

            canvas.drawPath(
                path,
                paint
            )
        }

        // HOME ICON

        private fun drawHomeIcon(canvas: Canvas) {

            val roof = Path().apply {

                moveTo(2f, 11f)

                lineTo(12f, 2f)

                lineTo(22f, 11f)
            }

            canvas.drawPath(
                roof,
                paint
            )

            val house = Path().apply {

                moveTo(5f, 9f)

                lineTo(5f, 21f)

                lineTo(19f, 21f)

                lineTo(19f, 9f)
            }

            canvas.drawPath(
                house,
                paint
            )

            val door = Path().apply {

                moveTo(10f, 21f)

                lineTo(10f, 14f)

                lineTo(14f, 14f)

                lineTo(14f, 21f)
            }

            canvas.drawPath(
                door,
                paint
            )
        }

        // INBOX ENVELOPE ICON

        private fun drawInboxIcon(canvas: Canvas) {

            canvas.drawRoundRect(
                2f,
                4f,
                22f,
                20f,
                2f,
                2f,
                paint
            )

            val flap = Path().apply {

                moveTo(3f, 6f)

                lineTo(12f, 13f)

                lineTo(21f, 6f)
            }

            canvas.drawPath(
                flap,
                paint
            )
        }

        // SETTINGS GEAR ICON

        private fun drawSettingsIcon(canvas: Canvas) {

            val gear = Path().apply {

                moveTo(9f, 2f)

                lineTo(15f, 2f)

                lineTo(16f, 5f)

                lineTo(19f, 5f)

                lineTo(22f, 10f)

                lineTo(20f, 12f)

                lineTo(22f, 14f)

                lineTo(19f, 19f)

                lineTo(16f, 19f)

                lineTo(15f, 22f)

                lineTo(9f, 22f)

                lineTo(8f, 19f)

                lineTo(5f, 19f)

                lineTo(2f, 14f)

                lineTo(4f, 12f)

                lineTo(2f, 10f)

                lineTo(5f, 5f)

                lineTo(8f, 5f)

                close()
            }

            canvas.drawPath(
                gear,
                paint
            )

            canvas.drawCircle(
                12f,
                12f,
                3.5f,
                paint
            )
        }

        // NAVIGATION ITEM LABEL

        private fun drawLabel(
            canvas: Canvas,
            centerX: Float
        ) {

            paint.reset()

            paint.isAntiAlias = true

            paint.style = Paint.Style.FILL

            paint.textAlign = Paint.Align.CENTER

            paint.textSize = sp(10f)

            paint.typeface = Typeface.create(
                "sans-serif",

                if (active) {

                    Typeface.BOLD

                } else {

                    Typeface.NORMAL
                }
            )

            paint.color =

                if (active) {

                    burgundy

                } else {

                    brown
                }

            while (
                paint.measureText(tab.label) >
                width - dp(4f) &&
                paint.textSize > sp(8f)
            ) {

                paint.textSize -= 0.5f
            }

            canvas.drawText(
                tab.label,
                centerX,
                dp(78f),
                paint
            )
        }

        override fun drawableStateChanged() {

            super.drawableStateChanged()

            invalidate()
        }
    }

    // DIMENSION HELPERS

    private fun dp(value: Float): Float {

        return value *
                resources.displayMetrics.density
    }

    private fun sp(value: Float): Float {

        return value *
                resources.displayMetrics.scaledDensity
    }
}
