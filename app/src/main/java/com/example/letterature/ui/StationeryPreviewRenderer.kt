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
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import com.example.letterature.model.LetterSerializer
import org.json.JSONArray

object StationeryPreviewRenderer {

    private val defaultTextColor =
        Color.parseColor("#382B25")

    private const val REFERENCE_CANVAS_SIZE = 280
    private const val REFERENCE_TEXT_MARGIN = 24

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

            scaleType = ImageView.ScaleType.FIT_CENTER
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

            val margin = (
                    previewSize *
                            (REFERENCE_TEXT_MARGIN.toFloat() /
                                    REFERENCE_CANVAS_SIZE.toFloat())
                    ).roundToInt()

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
                REFERENCE_CANVAS_SIZE.toFloat(),
                context.resources.displayMetrics
            ).roundToInt().toFloat()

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

// Render saved stickers above the message.
        renderStickers(
            context,
            canvas,
            letter,
            previewSize
        )

        return canvas
    }


// RENDER PERSONALIZED STATIONERY AS BITMAP

    fun createBitmap(
        context: Context,
        letter: LetterEntity,
        previewSize: Int
    ): Bitmap {

        val size = previewSize.coerceAtLeast(1)

        val stationeryView = createPreview(
            context,
            letter,
            size
        )

        val measureSpec = View.MeasureSpec.makeMeasureSpec(
            size,
            View.MeasureSpec.EXACTLY
        )

        stationeryView.measure(
            measureSpec,
            measureSpec
        )

        stationeryView.layout(
            0,
            0,
            size,
            size
        )

        val bitmap = Bitmap.createBitmap(
            size,
            size,
            Bitmap.Config.ARGB_8888
        )

        val bitmapCanvas = Canvas(bitmap)

        stationeryView.draw(bitmapCanvas)

        return bitmap
    }

    private fun renderStickers(
        context: Context,
        canvas: FrameLayout,
        letter: LetterEntity,
        previewSize: Int
    ) {

        val stickers = try {

            LetterSerializer.stickersFromJson(
                JSONArray(letter.stickersJson)
            )

        } catch (e: Exception) {
            return
        }

        if (stickers.isEmpty()) return

        val stickerLayer = FrameLayout(context).apply {

            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )

            clipChildren = true
            clipToPadding = true

            isClickable = false
            isFocusable = false
        }

        canvas.addView(stickerLayer)

        stickers.forEach { sticker ->

            val bitmap = try {

                context.assets.open(
                    "stickers/${sticker.filename}"
                ).use { stream ->

                    BitmapFactory.decodeStream(stream)
                }

            } catch (e: Exception) {
                null
            } ?: return@forEach

            val baseSize = (previewSize * 0.25f)
                .roundToInt()
                .coerceAtLeast(1)

            val stickerView = ImageView(context).apply {

                setImageBitmap(bitmap)

                scaleType = ImageView.ScaleType.FIT_CENTER

                layoutParams = FrameLayout.LayoutParams(
                    baseSize,
                    baseSize,
                    Gravity.TOP or Gravity.LEFT
                )

                pivotX = baseSize / 2f
                pivotY = baseSize / 2f

                scaleX = sticker.size * previewSize / baseSize
                scaleY = scaleX

                rotation = sticker.rotation

                translationX =
                    sticker.centerX * previewSize - baseSize / 2f

                translationY =
                    sticker.centerY * previewSize - baseSize / 2f

                isClickable = false
                isFocusable = false
            }

            stickerLayer.addView(stickerView)
        }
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

        textView.setTypeface(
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