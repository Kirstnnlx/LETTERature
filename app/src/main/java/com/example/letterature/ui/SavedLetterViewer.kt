package com.example.letterature.ui

import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.AppCompatButton
import androidx.lifecycle.lifecycleScope
import com.example.letterature.data.local.LetterDao
import com.example.letterature.data.local.LetterEntity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import android.view.View
import android.widget.ImageView
import android.view.animation.DecelerateInterpolator
import android.view.WindowManager

object SavedLetterViewer {

    fun show(
        activity: AppCompatActivity,
        letter: LetterEntity,
        letterDao: LetterDao
    ) {

        if (activity.isFinishing ||
            activity.isDestroyed
        ) return

        if (letter.isDraft) return

        fun dp(value: Int): Int {

            return (
                    value *
                            activity.resources
                                .displayMetrics.density
                    ).toInt()
        }

        val cream =
            Color.parseColor("#FAF5EC")

        val burgundy =
            Color.parseColor("#943D46")

        val mutedLavender =
            Color.parseColor("#D3BEDD")

        var currentFavorite = letter.isFavorite

        var isUpdatingFavorite = false

        // MAIN VIEWER CONTAINER

        val root = LinearLayout(activity).apply {

            orientation = LinearLayout.VERTICAL

            gravity = Gravity.CENTER_HORIZONTAL

            setPadding(
                dp(16),
                dp(14),
                dp(16),
                dp(20)
            )

            setBackgroundColor(Color.TRANSPARENT)

            clipChildren = false

            clipToPadding = false
        }

        // TOP BAR

        val topBar = LinearLayout(activity).apply {

            orientation = LinearLayout.HORIZONTAL

            gravity = Gravity.CENTER_VERTICAL

            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        }

        val viewerLabel = View(activity).apply {

            layoutParams = LinearLayout.LayoutParams(
                0,
                0,
                1f
            )
        }

        val closeButton =
            AppCompatButton(activity).apply {

                text = "×"

                textSize = 24f

                setTextColor(burgundy)

                isAllCaps = false

                minimumWidth = 0
                minimumHeight = 0

                minWidth = 0
                minHeight = 0

                setPadding(0, 0, 0, 0)

                stateListAnimator = null

                backgroundTintList = null

                contentDescription = "Close letter"

                background = GradientDrawable().apply {

                    shape = GradientDrawable.OVAL

                    setColor(cream)
                }

                layoutParams = LinearLayout.LayoutParams(
                    dp(44),
                    dp(44)
                )
            }

        topBar.addView(viewerLabel)

        topBar.addView(closeButton)

        root.addView(topBar)

        // PERSONALIZED STATIONERY

        val stationeryContainer =
            FrameLayout(activity).apply {

                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply {

                    topMargin = dp(18)

                    bottomMargin = dp(16)
                }

                elevation = dp(5).toFloat()
            }

        root.addView(stationeryContainer)

        // SENDER OR RECIPIENT NAME

        val senderText = TextView(activity).apply {

            text = if (letter.isReceived) {

                "From ${letter.senderName}"

            } else {

                "To ${letter.recipientName}"
            }

            textSize = 20f

            gravity = Gravity.CENTER

            setTextColor(cream)

            typeface = Typeface.create(
                "serif",
                Typeface.NORMAL
            )

            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        }

        root.addView(senderText)

        // LETTER DATE

        val dateText = TextView(activity).apply {

            text = SimpleDateFormat(
                "MMMM d, yyyy",
                Locale.ENGLISH
            ).format(
                Date(letter.createdAt)
            )

            textSize = 12f

            gravity = Gravity.CENTER

            setTextColor(mutedLavender)

            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {

                topMargin = dp(5)
            }
        }

        root.addView(dateText)

        // FAVORITE BUTTON

        val favoriteButton =
            AppCompatButton(activity).apply {

                isAllCaps = false

                textSize = 13f

                setTextColor(burgundy)

                stateListAnimator = null

                backgroundTintList = null

                background = GradientDrawable().apply {

                    setColor(cream)

                    cornerRadius = dp(28).toFloat()
                }

                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    dp(48)
                ).apply {

                    topMargin = dp(18)
                }
            }

        fun updateFavoriteButton() {

            favoriteButton.text =

                if (currentFavorite) {

                    "♥  Favorited"

                } else {

                    "♡  Add to favorites"
                }

            favoriteButton.contentDescription =

                if (currentFavorite) {

                    "Remove from favorites"

                } else {

                    "Add to favorites"
                }
        }

        updateFavoriteButton()

        root.addView(favoriteButton)

        // SCROLLABLE LETTER VIEWER
        // Home itself remains non-scrollable.

        val scrollView = ScrollView(activity).apply {

            isFillViewport = false

            isVerticalScrollBarEnabled = false

            addView(
                root,
                FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                )
            )
        }

        // CREATE THE VIEWER DIALOG

        val dialog = AlertDialog.Builder(activity)

            .setView(scrollView)

            .create()

        closeButton.setOnClickListener {

            dialog.dismiss()
        }

        // SAVE FAVORITE STATUS TO ROOM

        favoriteButton.setOnClickListener {

            if (isUpdatingFavorite) {
                return@setOnClickListener
            }

            isUpdatingFavorite = true

            favoriteButton.isEnabled = false

            val newFavoriteStatus = !currentFavorite

            activity.lifecycleScope.launch {

                try {

                    val updated = withContext(
                        Dispatchers.IO
                    ) {

                        val existingLetter =
                            letterDao.getLetterById(
                                letter.id
                            )

                        if (
                            existingLetter == null ||
                            existingLetter.isDraft
                        ) {

                            false

                        } else {

                            letterDao.updateFavorite(
                                letter.id,
                                newFavoriteStatus
                            )

                            true
                        }
                    }

                    if (updated) {

                        currentFavorite =
                            newFavoriteStatus

                        updateFavoriteButton()

                    } else {

                        Toast.makeText(
                            activity,
                            "This letter is no longer available.",
                            Toast.LENGTH_SHORT
                        ).show()

                        dialog.dismiss()
                    }

                } catch (e: CancellationException) {

                    throw e

                } catch (e: Exception) {

                    Toast.makeText(
                        activity,
                        "Unable to update favorite.",
                        Toast.LENGTH_SHORT
                    ).show()

                } finally {

                    isUpdatingFavorite = false

                    favoriteButton.isEnabled = true
                }
            }
        }


// DISPLAY THE LETTER WITH A BLURRED BACKGROUND

        val backgroundView =
            activity.findViewById<FrameLayout>(
                android.R.id.content
            )

// Fallback blur for Android 11 and below.

        val fallbackBlurImage = ImageView(activity).apply {

            scaleType = ImageView.ScaleType.FIT_XY

            visibility = View.GONE

            isClickable = false

            isFocusable = false

            importantForAccessibility =
                View.IMPORTANT_FOR_ACCESSIBILITY_NO

            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        }

// Restore the original screen whenever
// the letter viewer is dismissed.

        dialog.setOnDismissListener {

            root.animate().cancel()

            LetterBackgroundBlur.clear(
                backgroundView,
                fallbackBlurImage
            )

            backgroundView.removeView(
                fallbackBlurImage
            )
        }

        try {

            // Apply blur before adding the fallback image
            // so the captured scene contains only the
            // original screen.

            LetterBackgroundBlur.apply(
                backgroundView,
                fallbackBlurImage
            )

            backgroundView.addView(
                fallbackBlurImage
            )

        } catch (_: Exception) {

            // Continue with a dimmed background
            // if blur is unavailable.

            LetterBackgroundBlur.clear(
                backgroundView,
                fallbackBlurImage
            )

            backgroundView.removeView(
                fallbackBlurImage
            )
        }

// Prepare the opening animation.

        root.alpha = 0f

        root.scaleX = 0.88f

        root.scaleY = 0.88f

        try {

            dialog.show()

        } catch (exception: Exception) {

            LetterBackgroundBlur.clear(
                backgroundView,
                fallbackBlurImage
            )

            backgroundView.removeView(
                fallbackBlurImage
            )

            return
        }

        dialog.window?.apply {

            setBackgroundDrawable(
                ColorDrawable(Color.TRANSPARENT)
            )

            val dialogWidth = minOf(

                (
                        backgroundView.width - dp(12)
                        ).coerceAtLeast(dp(120)),

                dp(480)
            )

            setLayout(
                dialogWidth,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )

            setGravity(Gravity.CENTER)

            addFlags(
                WindowManager.LayoutParams.FLAG_DIM_BEHIND
            )

            setDimAmount(0.45f)

            setWindowAnimations(0)
        }

// Smoothly expand the personalized letter.

        root.animate()

            .alpha(1f)

            .scaleX(1f)

            .scaleY(1f)

            .setDuration(280L)

            .setInterpolator(
                DecelerateInterpolator()
            )

            .start()

        // RENDER ORIGINAL PERSONALIZED STATIONERY

        stationeryContainer.post {

            if (!dialog.isShowing) {
                return@post
            }

            val previewSize = minOf(

                stationeryContainer.width,

                (
                        backgroundView.height - dp(210)
                        ).coerceAtLeast(dp(100))
            )

            if (previewSize <= 0) {
                return@post
            }

            stationeryContainer.layoutParams =
                (stationeryContainer.layoutParams
                        as LinearLayout.LayoutParams).apply {

                    width = previewSize

                    height = previewSize

                    gravity = Gravity.CENTER_HORIZONTAL
                }

            try {

                val stationeryPreview =
                    StationeryPreviewRenderer.createPreview(

                        context = activity,

                        letter = letter,

                        previewSize = previewSize
                    )

                stationeryContainer.removeAllViews()

                stationeryContainer.addView(
                    stationeryPreview
                )

            } catch (e: Exception) {

                val fallbackText =
                    TextView(activity).apply {

                        text = letter.message

                        textSize = 16f

                        gravity = Gravity.CENTER

                        setTextColor(
                            Color.parseColor("#382B25")
                        )

                        setBackgroundColor(cream)

                        setPadding(
                            dp(16),
                            dp(16),
                            dp(16),
                            dp(16)
                        )
                    }

                stationeryContainer.removeAllViews()

                stationeryContainer.addView(
                    fallbackText,
                    FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                )
            }
        }
    }
}
