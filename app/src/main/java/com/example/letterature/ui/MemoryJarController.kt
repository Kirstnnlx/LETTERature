package com.example.letterature.ui

import android.view.View
import android.widget.TextView
import androidx.appcompat.widget.AppCompatButton
import com.example.letterature.R
import com.example.letterature.data.local.LetterEntity
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MemoryJarController(
    private val homeView: View,
    private val onOpenLetter: (LetterEntity) -> Unit
) {

    private val memoryJar =
        homeView.findViewById<MemoryJarView>(
            R.id.homeMemoryJarContainer
        )

    private val pickMemoryButton =
        homeView.findViewById<AppCompatButton>(
            R.id.homePickMemoryButton
        )

    private val memoryPreview =
        homeView.findViewById<View>(
            R.id.homeMemoryPreview
        )

    private val quoteMark =
        homeView.findViewById<TextView>(
            R.id.homeMemoryQuoteMark
        )

    private val memoryMessage =
        homeView.findViewById<TextView>(
            R.id.homeMemoryMessage
        )

    private val memorySender =
        homeView.findViewById<TextView>(
            R.id.homeMemorySender
        )

    private val memoryDate =
        homeView.findViewById<TextView>(
            R.id.homeMemoryDate
        )

    private val viewFullLetter =
        homeView.findViewById<TextView>(
            R.id.homeViewMemoryLetter
        )

    private var availableLetters =
        emptyList<LetterEntity>()

    private var selectedLetter: LetterEntity? = null

    private var isPickingMemory = false

    private val revealRunnable = Runnable {

        isPickingMemory = false

        val letter = selectedLetter

        if (
            letter != null &&
            availableLetters.any { it.id == letter.id }
        ) {

            showSelectedMemory(letter)

        } else {

            selectedLetter = null

            showInitialState()
        }

        updateInteractionState()
    }

    init {

        setupClickListeners()

        showInitialState()

        updateInteractionState()
    }

    // CLICK LISTENERS

    private fun setupClickListeners() {

        memoryJar.setOnClickListener {

            pickMemory()
        }

        pickMemoryButton.setOnClickListener {

            pickMemory()
        }

        viewFullLetter.setOnClickListener {

            if (!isPickingMemory) {

                selectedLetter?.let { letter ->

                    onOpenLetter(letter)
                }
            }
        }
    }

    // RECEIVE SAVED LETTERS FROM ROOM

    fun updateLetters(
        letters: List<LetterEntity>
    ) {

        availableLetters = letters

            .filter { letter ->

                !letter.isDraft
            }

            .distinctBy { letter ->

                letter.id
            }

        memoryJar.setMemoryCount(
            availableLetters.size
        )

        val currentLetter = selectedLetter

        if (currentLetter != null) {

            selectedLetter =
                availableLetters.find { letter ->

                    letter.id == currentLetter.id
                }
        }

        if (availableLetters.isEmpty()) {

            cancelPendingReveal()

            selectedLetter = null

            showInitialState()

        } else if (selectedLetter == null) {

            cancelPendingReveal()

            showInitialState()

        } else if (!isPickingMemory) {

            selectedLetter?.let { letter ->

                showSelectedMemory(
                    letter,
                    animate = false
                )
            }
        }

        updateInteractionState()
    }

    // RANDOM MEMORY SELECTION

    private fun pickMemory() {

        if (isPickingMemory) return

        if (availableLetters.isEmpty()) return

        val previousLetterId =
            selectedLetter?.id

        val candidates =

            if (availableLetters.size > 1) {

                availableLetters.filter { letter ->

                    letter.id != previousLetterId
                }

            } else {

                availableLetters
            }

        selectedLetter = candidates.randomOrNull()

        if (selectedLetter == null) return

        isPickingMemory = true

        updateInteractionState()

        memoryJar.shakeJar()

        memoryPreview.animate().cancel()

        memoryPreview.animate()
            .alpha(0.35f)
            .setDuration(200L)
            .start()

        memoryJar.removeCallbacks(
            revealRunnable
        )

        memoryJar.postDelayed(
            revealRunnable,
            500L
        )
    }

    // DISPLAY THE SELECTED MEMORY

    private fun showSelectedMemory(
        letter: LetterEntity,
        animate: Boolean = true
    ) {

        quoteMark.visibility = View.VISIBLE

        memoryMessage.text =
            createMemoryExcerpt(letter.message)

        memorySender.text =

            if (letter.isReceived) {

                "From ${letter.senderName}"

            } else {

                "To ${letter.recipientName}"
            }

        memoryDate.text =
            formatDate(letter.createdAt)

        memorySender.visibility =
            View.VISIBLE

        memoryDate.visibility =
            View.VISIBLE

        viewFullLetter.visibility =
            View.VISIBLE

        memoryPreview.animate().cancel()

        if (animate) {

            memoryPreview.alpha = 0f

            memoryPreview.translationY =
                dp(6f)

            memoryPreview.animate()

                .alpha(1f)

                .translationY(0f)

                .setDuration(280L)

                .start()

        } else {

            memoryPreview.alpha = 1f

            memoryPreview.translationY = 0f
        }
    }

    // KEEP LONG LETTERS INSIDE THE PREVIEW

    private fun createMemoryExcerpt(
        message: String
    ): String {

        val cleanedMessage = message

            .trim()

            .replace(
                Regex("\\s+"),
                " "
            )

        if (cleanedMessage.isBlank()) {

            return "A little note worth keeping."
        }

        val maxLength = 100

        if (cleanedMessage.length <= maxLength) {

            return cleanedMessage
        }

        val shortenedMessage =
            cleanedMessage.take(maxLength)

        val lastSpace =
            shortenedMessage.lastIndexOf(' ')

        val excerpt =

            if (lastSpace > 0) {

                shortenedMessage
                    .substring(0, lastSpace)

            } else {

                shortenedMessage
            }

        return "$excerpt…"
    }

    // EMPTY AND INITIAL STATES

    private fun showInitialState() {

        memoryPreview.animate().cancel()

        memoryPreview.alpha = 1f

        memoryPreview.translationY = 0f

        quoteMark.visibility = View.VISIBLE

        memoryMessage.text =

            if (availableLetters.isEmpty()) {

                "Your jar is waiting for its first memory."

            } else {

                "A little memory is waiting to be rediscovered."
            }

        memorySender.visibility =
            View.GONE

        memoryDate.visibility =
            View.GONE

        viewFullLetter.visibility =
            View.GONE
    }

    // ENABLE OR DISABLE INTERACTIONS

    private fun updateInteractionState() {

        val canPickMemory =
            availableLetters.isNotEmpty() &&
                    !isPickingMemory

        pickMemoryButton.isEnabled =
            canPickMemory

        memoryJar.isEnabled =
            canPickMemory

        memoryJar.isClickable =
            canPickMemory

        pickMemoryButton.alpha =

            if (canPickMemory) {

                1f

            } else {

                0.5f
            }

        viewFullLetter.isEnabled =
            selectedLetter != null &&
                    !isPickingMemory
    }

    // FORMAT LETTER DATE

    private fun formatDate(
        timestamp: Long
    ): String {

        return SimpleDateFormat(
            "MMMM d, yyyy",
            Locale.ENGLISH
        ).format(
            Date(timestamp)
        )
    }

    private fun cancelPendingReveal() {

        memoryJar.removeCallbacks(
            revealRunnable
        )

        isPickingMemory = false
    }

    private fun dp(value: Float): Float {

        return value *
                homeView.resources
                    .displayMetrics.density
    }

    // CLEAN UP WHEN HOME IS DESTROYED

    fun release() {

        cancelPendingReveal()

        memoryPreview.animate().cancel()

        memoryJar.setOnClickListener(null)

        pickMemoryButton.setOnClickListener(null)

        viewFullLetter.setOnClickListener(null)
    }
}
