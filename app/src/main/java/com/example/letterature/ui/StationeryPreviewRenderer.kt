package com.example.letterature.ui

import android.content.Context
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.Typeface
import android.util.TypedValue
import android.view.Gravity
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.TextView
import com.example.letterature.data.local.LetterEntity
import kotlin.math.roundToInt

object StationeryPreviewRenderer {

    private val defaultTextColor =
        Color.parseColor("#382B25")

    // CREATE STATIONERY PREVIEW

    fun createPreview(
        context: Context,
        letter: LetterEntity,
        previewSize: Int
    ): FrameLayout {

        val canvas = FrameLayout(context).apply {

            layoutParams = FrameLayout.LayoutParams(
                previewSize,
                previewSize
            )

            setBackgroundColor(Color.TRANSPARENT)

            clipChildren = true
        }

        // Template background

        val templateBackground = ImageView(context).apply {

            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )

            scaleType = ImageView.ScaleType.FIT_XY
        }

        canvas.addView(templateBackground)

        val hasTemplate = loadTemplate(
            context,
            templateBackground,
            letter.stationeryId
        )

        // Apply saved paper appearance.

        applyPaperAppearance(
            canvas,
            templateBackground,
            letter,
            hasTemplate
        )

        // Create the saved message.

        val messageText = TextView(context).apply {

            val margin = (previewSize * 0.085f)
                .roundToInt()

            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            ).apply {

                setMargins(
                    margin,
                    margin,
                    margin,
                    margin
                )
            }

            text = letter.message

            setTextColor(
                if (letter.textColorChosen) {
                    letter.textColor
                } else {
                    defaultTextColor
                }
            )

            // Scale text proportionally for the thumbnail.

            val referenceCanvasSize = TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP,
                280f,
                context.resources.displayMetrics
            )

            val originalTextSize = TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_SP,
                letter.fontSize.toFloat(),
                context.resources.displayMetrics
            )

            val scaledTextSize =
                originalTextSize * (previewSize / referenceCanvasSize)

            setTextSize(
                TypedValue.COMPLEX_UNIT_PX,
                scaledTextSize
            )

            includeFontPadding = true

            setPadding(0, 0, 0, 0)

            gravity = when (letter.alignment) {

                0 -> Gravity.LEFT or Gravity.CENTER_VERTICAL

                2 -> Gravity.RIGHT or Gravity.CENTER_VERTICAL

                else -> Gravity.CENTER
            }

            applyTextFormatting(
                context,
                this,
                letter
            )
        }

        canvas.addView(messageText)

        return canvas
    }

    // LOAD TEMPLATE IMAGE

    private fun loadTemplate(
        context: Context,
        imageView: ImageView,
        stationeryId: String
    ): Boolean {

        if (
            stationeryId.isBlank() ||
            stationeryId == "blank"
        ) {
            return false
        }

        return try {

            context.assets.open(
                "templates/$stationeryId"
            ).use { inputStream ->

                val bitmap = BitmapFactory.decodeStream(
                    inputStream
                )

                if (bitmap != null) {

                    imageView.setImageBitmap(bitmap)

                    true

                } else {

                    false
                }
            }

        } catch (e: Exception) {

            // Older letters may contain legacy template IDs.

            false
        }
    }

    // APPLY PAPER COLOR AND TINT

    private fun applyPaperAppearance(
        canvas: FrameLayout,
        templateBackground: ImageView,
        letter: LetterEntity,
        hasTemplate: Boolean
    ) {

        val paperColor = letter.paperColor

        templateBackground.clearColorFilter()

        if (hasTemplate) {

            // Preserve transparent template edges.

            canvas.setBackgroundColor(
                Color.TRANSPARENT
            )

            if (paperColor != null) {

                val opacity = letter.paperTintOpacity
                    .coerceIn(0, 100)

                val alpha = (
                        opacity / 100f * 255
                        ).roundToInt()

                val tintColor = Color.argb(
                    alpha,
                    Color.red(paperColor),
                    Color.green(paperColor),
                    Color.blue(paperColor)
                )

                templateBackground.setColorFilter(
                    tintColor,
                    PorterDuff.Mode.SRC_ATOP
                )
            }

        } else {

            canvas.setBackgroundColor(
                paperColor ?: Color.WHITE
            )
        }
    }

    // APPLY SAVED TEXT FORMATTING

    private fun applyTextFormatting(
        context: Context,
        textView: TextView,
        letter: LetterEntity
    ) {

        val baseTypeface = loadTypeface(
            context,
            letter.fontId
        )

        val supportsBold = letter.fontId in setOf(
            "builtin/classic",
            "builtin/modern",
            "builtin/minimal"
        )

        val useBold = letter.bold && supportsBold

        val style = when {

            useBold && letter.italic ->
                Typeface.BOLD_ITALIC

            useBold ->
                Typeface.BOLD

            letter.italic ->
                Typeface.ITALIC

            else ->
                Typeface.NORMAL
        }

        textView.typeface = Typeface.create(
            baseTypeface,
            style
        )

        textView.paintFlags = if (letter.underline) {

            textView.paintFlags or
                    Paint.UNDERLINE_TEXT_FLAG

        } else {

            textView.paintFlags and
                    Paint.UNDERLINE_TEXT_FLAG.inv()
        }
    }

    // LOAD SAVED FONT

    private fun loadTypeface(
        context: Context,
        fontId: String
    ): Typeface {

        return when (fontId) {

            "builtin/classic" ->
                Typeface.create(
                    "serif",
                    Typeface.NORMAL
                )

            "builtin/modern" ->
                Typeface.create(
                    "sans-serif",
                    Typeface.NORMAL
                )

            "builtin/typewriter" ->
                Typeface.create(
                    "monospace",
                    Typeface.NORMAL
                )

            "builtin/poster" ->
                Typeface.create(
                    "sans-serif-black",
                    Typeface.NORMAL
                )

            "builtin/minimal" ->
                Typeface.create(
                    "sans-serif-light",
                    Typeface.NORMAL
                )

            else -> {

                try {

                    Typeface.createFromAsset(
                        context.assets,
                        fontId
                    )

                } catch (e: Exception) {

                    Typeface.SERIF
                }
            }
        }
    }
}