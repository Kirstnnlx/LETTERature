package com.example.letterature.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.RenderEffect
import android.graphics.Shader
import android.os.Build
import android.view.View
import android.widget.ImageView
import androidx.annotation.RequiresApi
import kotlin.math.roundToInt

object LetterBackgroundBlur {

    private const val BLUR_RADIUS = 22f
    private const val FALLBACK_SCALE = 0.075f

    // APPLY BACKGROUND BLUR

    fun apply(
        backgroundView: View,
        fallbackImage: ImageView
    ) {

        if (
            backgroundView.width <= 0 ||
            backgroundView.height <= 0
        ) return

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {

            fallbackImage.visibility = View.GONE

            applyNativeBlur(backgroundView)

        } else {

            applyBitmapBlur(
                backgroundView,
                fallbackImage
            )
        }
    }

    // ANDROID 12 AND ABOVE

    @RequiresApi(Build.VERSION_CODES.S)
    private fun applyNativeBlur(
        backgroundView: View
    ) {

        val density =
            backgroundView.resources.displayMetrics.density

        val radius =
            BLUR_RADIUS * density

        backgroundView.setRenderEffect(
            RenderEffect.createBlurEffect(
                radius,
                radius,
                Shader.TileMode.CLAMP
            )
        )
    }

    // ANDROID 11 AND BELOW

    private fun applyBitmapBlur(
        backgroundView: View,
        fallbackImage: ImageView
    ) {

        val originalWidth = backgroundView.width
        val originalHeight = backgroundView.height

        val scaledWidth = (
                originalWidth * FALLBACK_SCALE
                ).roundToInt().coerceAtLeast(1)

        val scaledHeight = (
                originalHeight * FALLBACK_SCALE
                ).roundToInt().coerceAtLeast(1)

        // Capture a reduced-size copy of the scene.

        val smallBitmap = Bitmap.createBitmap(
            scaledWidth,
            scaledHeight,
            Bitmap.Config.ARGB_8888
        )

        val canvas = Canvas(smallBitmap)

        canvas.scale(
            scaledWidth.toFloat() / originalWidth,
            scaledHeight.toFloat() / originalHeight
        )

        backgroundView.draw(canvas)

        // Smooth the reduced-size image further.

        val blurredBitmap = boxBlur(
            smallBitmap,
            radius = 3
        )

        smallBitmap.recycle()

        // Enlarge the blurred image to cover
        // the original incoming letter screen.

        fallbackImage.setImageBitmap(
            blurredBitmap
        )

        fallbackImage.visibility = View.VISIBLE
    }

    // LIGHTWEIGHT BITMAP BLUR

    private fun boxBlur(
        source: Bitmap,
        radius: Int
    ): Bitmap {

        val width = source.width
        val height = source.height

        val pixels = IntArray(width * height)

        source.getPixels(
            pixels,
            0,
            width,
            0,
            0,
            width,
            height
        )

        val horizontal = IntArray(pixels.size)
        val vertical = IntArray(pixels.size)

        val windowSize = radius * 2 + 1

        // Horizontal blur pass.

        for (y in 0 until height) {

            for (x in 0 until width) {

                var alpha = 0
                var red = 0
                var green = 0
                var blue = 0

                for (offset in -radius..radius) {

                    val sampleX =
                        (x + offset).coerceIn(
                            0,
                            width - 1
                        )

                    val color =
                        pixels[y * width + sampleX]

                    alpha += (color ushr 24) and 0xFF
                    red += (color ushr 16) and 0xFF
                    green += (color ushr 8) and 0xFF
                    blue += color and 0xFF
                }

                horizontal[y * width + x] =
                    ((alpha / windowSize) shl 24) or
                            ((red / windowSize) shl 16) or
                            ((green / windowSize) shl 8) or
                            (blue / windowSize)
            }
        }

        // Vertical blur pass.

        for (y in 0 until height) {

            for (x in 0 until width) {

                var alpha = 0
                var red = 0
                var green = 0
                var blue = 0

                for (offset in -radius..radius) {

                    val sampleY =
                        (y + offset).coerceIn(
                            0,
                            height - 1
                        )

                    val color =
                        horizontal[sampleY * width + x]

                    alpha += (color ushr 24) and 0xFF
                    red += (color ushr 16) and 0xFF
                    green += (color ushr 8) and 0xFF
                    blue += color and 0xFF
                }

                vertical[y * width + x] =
                    ((alpha / windowSize) shl 24) or
                            ((red / windowSize) shl 16) or
                            ((green / windowSize) shl 8) or
                            (blue / windowSize)
            }
        }

        return Bitmap.createBitmap(
            vertical,
            width,
            height,
            Bitmap.Config.ARGB_8888
        )
    }

    // REMOVE BACKGROUND BLUR

    fun clear(
        backgroundView: View,
        fallbackImage: ImageView
    ) {

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {

            clearNativeBlur(backgroundView)
        }

        fallbackImage.visibility = View.GONE

        fallbackImage.setImageDrawable(null)
    }

    @RequiresApi(Build.VERSION_CODES.S)
    private fun clearNativeBlur(
        backgroundView: View
    ) {

        backgroundView.setRenderEffect(null)
    }
}
