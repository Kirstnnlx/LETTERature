package com.example.letterature

import android.os.Bundle
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.AppCompatButton
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowCompat
import androidx.lifecycle.lifecycleScope
import com.example.letterature.data.local.LetterDatabase
import com.example.letterature.data.local.LetterEntity
import com.example.letterature.model.IncomingLetter
import com.example.letterature.model.IncomingLetterManager
import com.example.letterature.ui.EnvelopeAnimationView
import com.example.letterature.ui.EnvelopeOpeningView
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import android.widget.FrameLayout
import android.widget.ImageView
import androidx.activity.OnBackPressedCallback
import androidx.core.view.doOnLayout
import com.example.letterature.ui.LetterBackgroundBlur
import com.example.letterature.ui.StationeryPreviewRenderer
import kotlin.math.roundToInt
import android.content.Intent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.room.withTransaction
import androidx.core.view.WindowInsetsControllerCompat
import com.example.letterature.model.LetterSerializer
import android.os.Handler
import android.os.Looper
class IncomingLetterActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_LETTER_ID =
            "extra_incoming_letter_id"

        const val EXTRA_AUTO_ACCEPT =
            "extra_auto_accept"
    }

    private lateinit var envelopeAnimationView:
            EnvelopeAnimationView

    private lateinit var envelopeOpeningView:
            EnvelopeOpeningView

    private lateinit var letterTitle: TextView
    private lateinit var senderMessage: TextView

    private lateinit var senderNameText: TextView
    private lateinit var senderFromLabel: TextView

    private lateinit var decisionButtons:
            LinearLayout

    private lateinit var acceptButton:
            AppCompatButton

    private lateinit var declineButton:
            AppCompatButton

    private var incomingLetter: IncomingLetter? = null
    private var acceptedLetter: LetterEntity? = null
    private var acceptedSenderAddress: String? = null

    private var isProcessing = false
    private var isOpening = false
    private var isLetterOpened = false

    private val incomingTimeoutHandler =
        Handler(Looper.getMainLooper())

    private val incomingTimeoutRunnable = Runnable {

        if (
            !isFinishing &&
            !isDestroyed &&
            !isProcessing &&
            !isOpening &&
            !isLetterOpened
        ) {
            finish()
        }
    }

    private lateinit var incomingLetterScene: View
    private lateinit var blurBackground: ImageView

    private lateinit var expandedLetterOverlay: FrameLayout
    private lateinit var expandedLetterContent: LinearLayout
    private lateinit var expandedStationeryContainer: FrameLayout

    private lateinit var expandedLetterSender: TextView

    private lateinit var closeExpandedLetterButton: AppCompatButton
    private lateinit var favoriteExpandedLetterButton: AppCompatButton
    private lateinit var replyExpandedLetterButton: AppCompatButton

    private var isLetterExpanded = false
    private var isUpdatingFavorite = false

    private var previousAccessibilityMode =
        View.IMPORTANT_FOR_ACCESSIBILITY_AUTO


    private val replyEditorLauncher =
        registerForActivityResult(
            ActivityResultContracts.StartActivityForResult()
        ) { result ->

            if (result.resultCode == RESULT_OK) {

                val replyData = result.data

                if (replyData != null) {

                    setResult(RESULT_OK, replyData)

                    finish()
                }
            }
        }

    private fun styleReplyButton() {

        val button = findViewById<
                androidx.appcompat.widget.AppCompatButton
                >(R.id.replyExpandedLetterButton)

        val icon = androidx.core.content.ContextCompat
            .getDrawable(this, R.drawable.ic_reply)
            ?.mutate() ?: return

        val iconSize = (
                18 * resources.displayMetrics.density
                ).toInt()

        icon.setBounds(0, 0, iconSize, iconSize)

        button.text = "Reply"

        val label = android.text.SpannableString("  Reply")

        label.setSpan(
            android.text.style.ImageSpan(
                icon,
                android.text.style.DynamicDrawableSpan.ALIGN_CENTER
            ),
            0,
            1,
            android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
        )

        button.text = label
        button.gravity = android.view.Gravity.CENTER
        button.contentDescription = "Reply"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        WindowCompat.setDecorFitsSystemWindows(
            window,
            false
        )

        setContentView(
            R.layout.activity_incoming_letter
        )

        setupWindowInsets()

        WindowInsetsControllerCompat(
            window,
            window.decorView
        ).apply {
            isAppearanceLightStatusBars = true
            isAppearanceLightNavigationBars = true
        }

        initializeViews()
        styleReplyButton()
        setupEnvelopeAnimation()
        setupButtonListeners()
        setupExpandedLetterOverlay()
        setupBackNavigation()
        loadIncomingLetter()
        handleAutomaticAcceptance()

        if (incomingLetter != null && !isFinishing) {
            incomingTimeoutHandler.postDelayed(
                incomingTimeoutRunnable,
                60_000L
            )
        }
    }

    private fun setupWindowInsets() {

        ViewCompat.setOnApplyWindowInsetsListener(
            findViewById(R.id.main)
        ) { view, insets ->

            val systemBars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars()
            )

            view.setPadding(
                systemBars.left,
                systemBars.top,
                systemBars.right,
                systemBars.bottom
            )

            insets
        }
    }

    private fun initializeViews() {

        envelopeAnimationView = findViewById(
            R.id.incomingEnvelopeAnimation
        )

        envelopeOpeningView = findViewById(
            R.id.incomingEnvelopeOpening
        )

        letterTitle = findViewById(
            R.id.incomingLetterTitle
        )

        senderMessage = findViewById(
            R.id.incomingSenderMessage
        )

        senderNameText = findViewById(
            R.id.incomingSenderName
        )

        senderFromLabel = findViewById(
            R.id.incomingFromLabel
        )

        decisionButtons = findViewById(
            R.id.incomingDecisionButtons
        )

        acceptButton = findViewById(
            R.id.acceptLetterButton
        )

        declineButton = findViewById(
            R.id.declineLetterButton
        )
    }

    private fun setupEnvelopeAnimation() {

        envelopeAnimationView.animationMode =
            EnvelopeAnimationView.AnimationMode.INCOMING

        envelopeOpeningView.visibility = View.GONE
    }

    private fun setupButtonListeners() {

        acceptButton.setOnClickListener {
            acceptIncomingLetter()
        }

        declineButton.setOnClickListener {
            declineIncomingLetter()
        }
    }


    private fun setupExpandedLetterOverlay() {

        incomingLetterScene = findViewById(
            R.id.incomingLetterScene
        )

        blurBackground = findViewById(
            R.id.incomingBlurBackground
        )

        expandedLetterOverlay = findViewById(
            R.id.expandedLetterOverlay
        )

        expandedLetterContent = findViewById(
            R.id.expandedLetterContent
        )

        expandedStationeryContainer = findViewById(
            R.id.expandedStationeryContainer
        )

        expandedLetterSender = findViewById(
            R.id.expandedLetterSender
        )

        closeExpandedLetterButton = findViewById(
            R.id.closeExpandedLetterButton
        )

        favoriteExpandedLetterButton = findViewById(
            R.id.favoriteExpandedLetterButton
        )

        replyExpandedLetterButton = findViewById(
            R.id.replyExpandedLetterButton
        )

        expandedLetterOverlay.visibility = View.GONE

        closeExpandedLetterButton.setOnClickListener {
            hideExpandedLetter()
        }

        expandedLetterOverlay.setOnClickListener {
            hideExpandedLetter()
        }

        expandedLetterContent.setOnClickListener {
            // Prevent taps on the letter content
            // from closing the overlay.
        }

        favoriteExpandedLetterButton.isEnabled = true

        favoriteExpandedLetterButton.setOnClickListener {
            toggleFavorite()
        }


        replyExpandedLetterButton.isEnabled = true

        replyExpandedLetterButton.setOnClickListener {
            openReplyEditor()
        }

    }

    private fun setupBackNavigation() {

        onBackPressedDispatcher.addCallback(
            this,
            object : OnBackPressedCallback(true) {

                override fun handleOnBackPressed() {

                    if (isLetterExpanded) {

                        hideExpandedLetter()

                    } else if (!isProcessing && !isOpening) {

                        finish()
                    }
                }
            }
        )
    }


    private fun loadIncomingLetter() {

        val letterId = intent.getStringExtra(
            EXTRA_LETTER_ID
        )

        if (letterId.isNullOrBlank()) {
            showUnavailableLetter()
            return
        }

        incomingLetter =
            IncomingLetterManager.getIncomingLetter(
                letterId
            )

        val receivedLetter = incomingLetter

        if (receivedLetter == null) {
            showUnavailableLetter()
            return
        }

        val senderName =
            receivedLetter.letter.senderName
                .ifBlank { "Someone" }

        letterTitle.text = "You've got a letter!"

        senderFromLabel.visibility = View.VISIBLE

        senderNameText.visibility = View.VISIBLE
        senderNameText.text = senderName

        senderMessage.text = "Would you like to open it?"

        acceptButton.isEnabled = true
        declineButton.isEnabled = true
    }

    // ACCEPT AND SAVE LETTER

    private fun acceptIncomingLetter() {

        if (
            isProcessing ||
            isOpening ||
            isLetterOpened
        ) return

        val receivedLetter = incomingLetter ?: return
        val letter = receivedLetter.letter

        setProcessing(true)

        lifecycleScope.launch {

            val savedLetter = try {

                val database = LetterDatabase.getDatabase(
                    applicationContext
                )

                val savedEntity = database.withTransaction {

                    val letterDao = database.letterDao()

                    val pendingLetterDao =
                        database.pendingLetterDao()

                    val pendingRequest =
                        pendingLetterDao.getPendingLetterById(
                            letter.id
                        )

                    val existingLetter =
                        letterDao.getLetterById(
                            letter.id
                        )

                    if (pendingRequest == null &&
                        existingLetter == null
                    ) {

                        throw IllegalStateException(
                            "This request is no longer available."
                        )
                    }

                    val entity = if (existingLetter == null) {

                        val letterEntity = LetterEntity(

                            id = letter.id,
                            senderName = letter.senderName,
                            recipientName = letter.recipientName,
                            message = letter.message,
                            stationeryId = letter.stationeryId,
                            createdAt = letter.createdAt,

                            isReceived = true,

                            paperColor = letter.paperColor,
                            paperTintOpacity = letter.paperTintOpacity,

                            textColor = letter.textColor,
                            textColorChosen = letter.textColorChosen,
                            fontId = letter.fontId,
                            fontSize = letter.fontSize,

                            bold = letter.bold,
                            italic = letter.italic,
                            underline = letter.underline,
                            alignment = letter.alignment,

                            isDraft = false,
                            isFavorite = false,

                        // Sticker customization
                            stickersJson = LetterSerializer
                                .stickersToJson(letter.stickers)
                                .toString()
                        )

                        letterDao.insertLetter(
                            letterEntity
                        )

                        letterEntity

                    } else {

                        if (
                            !existingLetter.isReceived ||
                            existingLetter.isDraft
                        ) {

                            throw IllegalStateException(
                                "A conflicting letter already exists."
                            )
                        }

                        existingLetter
                    }

                    // Remove the pending request in the
                    // same transaction as saving the letter.

                    pendingLetterDao.deletePendingLetter(
                        letter.id
                    )

                    entity
                }

                // Synchronize the Inbox with Room.

                try {

                    IncomingLetterManager.initialize(
                        applicationContext
                    )

                } catch (exception: CancellationException) {

                    throw exception

                } catch (exception: Exception) {

                    Toast.makeText(
                        this@IncomingLetterActivity,
                        "Letter saved. Inbox refresh failed.",
                        Toast.LENGTH_SHORT
                    ).show()
                }

                savedEntity

            } catch (exception: CancellationException) {

                throw exception

            } catch (exception: Exception) {

                Toast.makeText(
                    this@IncomingLetterActivity,
                    "Couldn't save the letter. Please try again.",
                    Toast.LENGTH_SHORT
                ).show()

                setProcessing(false)

                return@launch
            }

            acceptedLetter = savedLetter

            acceptedSenderAddress =
                receivedLetter.senderAddress

            incomingLetter = null

            onLetterAccepted(savedLetter)
        }
    }

// DECLINE LETTER

    private fun declineIncomingLetter() {

        if (
            isProcessing ||
            isOpening ||
            isLetterOpened
        ) return

        val receivedLetter = incomingLetter ?: return

        setProcessing(true)

        acceptButton.text = "Accept"
        declineButton.text = "Declining..."

        lifecycleScope.launch {

            try {

                IncomingLetterManager.removeIncomingLetter(
                    receivedLetter.letter.id
                )

                incomingLetter = null

                finish()

            } catch (exception: CancellationException) {

                throw exception

            } catch (exception: Exception) {

                Toast.makeText(
                    this@IncomingLetterActivity,
                    "Couldn't decline the letter. Please try again.",
                    Toast.LENGTH_SHORT
                ).show()

                declineButton.text = "Decline"

                setProcessing(false)
            }
        }
    }

    // OPEN THE PERSONALIZED LETTER

    private fun onLetterAccepted(
        letter: LetterEntity
    ) {

        if (isFinishing || isDestroyed) return

        isOpening = true

        senderFromLabel.visibility = View.GONE
        senderNameText.visibility = View.GONE

        // Prepare the actual customized stationery.

        try {

            envelopeOpeningView.setPersonalizedLetter(
                letter
            )

        } catch (exception: Exception) {

            Toast.makeText(
                this,
                "Your letter was saved, but its preview couldn't be displayed.",
                Toast.LENGTH_LONG
            ).show()

            finish()

            return
        }

        // Stop the floating sealed envelope.

        envelopeAnimationView.stopAnimation()

        envelopeAnimationView.visibility =
            View.GONE

        // Display the opening animation.

        envelopeOpeningView.visibility =
            View.VISIBLE

        decisionButtons.visibility = View.GONE

        letterTitle.text =
            "Opening your letter..."

        senderMessage.text =
            "A little something from " +
                    letter.senderName.ifBlank { "someone" } +
                    "."

        envelopeOpeningView.startOpening {

            if (!isFinishing && !isDestroyed) {

                onEnvelopeOpened()
            }
        }
    }

    // KEEP THE OPENED ENVELOPE ON SCREEN

    private fun onEnvelopeOpened() {

        val letter = acceptedLetter ?: return

        isOpening = false
        isProcessing = false
        isLetterOpened = true

        letterTitle.animate()
            .alpha(0f)
            .setDuration(150L)
            .withEndAction {

                letterTitle.text =
                    "A letter from " +
                            letter.senderName.ifBlank { "someone" }

                letterTitle.animate()
                    .alpha(1f)
                    .setDuration(250L)
                    .start()
            }
            .start()

        senderMessage.animate()
            .alpha(0f)
            .setDuration(150L)
            .withEndAction {

                senderMessage.text =
                    "Tap the letter to read it."

                senderMessage.animate()
                    .alpha(1f)
                    .setDuration(250L)
                    .start()
            }
            .start()

        decisionButtons.visibility = View.GONE

        // Enable interaction with the opened envelope.

        envelopeOpeningView.isClickable = true
        envelopeOpeningView.isFocusable = true

        envelopeOpeningView.contentDescription =
            "Open letter from ${letter.senderName}"

        envelopeOpeningView.importantForAccessibility =
            View.IMPORTANT_FOR_ACCESSIBILITY_YES

        envelopeOpeningView.setOnClickListener {

            if (isLetterOpened) {

                showExpandedLetter()
            }
        }

        senderMessage.setOnClickListener {

            if (isLetterOpened) {

                showExpandedLetter()
            }
        }
    }

    // EXPANDED LETTER VIEW
    // Temporary behavior until the overlay is created.


    private fun showExpandedLetter() {

        if (isLetterExpanded) return

        val letter = acceptedLetter ?: return

        isLetterExpanded = true

        // Remove any previous stationery preview.

        expandedStationeryContainer.removeAllViews()

        // Display the actual sender's name.

        expandedLetterSender.text =
            "From ${letter.senderName.ifBlank { "Someone" }}"

        updateFavoriteButton()

        // Blur the original incoming letter screen.

        LetterBackgroundBlur.apply(
            incomingLetterScene,
            blurBackground
        )

        // Prevent accessibility focus from moving
        // behind the expanded letter.

        previousAccessibilityMode =
            incomingLetterScene.importantForAccessibility

        incomingLetterScene.importantForAccessibility =
            View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS

        // Reveal the expanded overlay.

        expandedLetterOverlay.alpha = 0f

        expandedLetterOverlay.visibility =
            View.VISIBLE

        expandedLetterOverlay.doOnLayout {

            if (!isLetterExpanded) return@doOnLayout

            val availableWidth =
                expandedLetterOverlay.width - dp(24)

            val availableHeight =
                expandedLetterOverlay.height - dp(220)

            val previewSize = minOf(
                availableWidth,
                availableHeight
            ).coerceAtLeast(1)

            // Maintain the original square proportions.

            expandedStationeryContainer.layoutParams =
                LinearLayout.LayoutParams(
                    previewSize,
                    previewSize
                )

            // Render the actual personalized letter.

            val stationeryPreview =
                StationeryPreviewRenderer.createPreview(
                    context = this,
                    letter = letter,
                    previewSize = previewSize
                )

            expandedStationeryContainer.addView(
                stationeryPreview
            )

            // Smooth enlargement animation.

            expandedLetterContent.scaleX = 0.78f
            expandedLetterContent.scaleY = 0.78f

            expandedLetterOverlay.animate()
                .alpha(1f)
                .setDuration(240L)
                .start()

            expandedLetterContent.animate()
                .scaleX(1f)
                .scaleY(1f)
                .setDuration(300L)
                .start()

            closeExpandedLetterButton.requestFocus()
        }
    }


// OPEN EDITOR FOR REPLY

    private fun openReplyEditor() {

        val letter = acceptedLetter ?: return

        val senderAddress = acceptedSenderAddress

        if (senderAddress.isNullOrBlank()) {

            Toast.makeText(
                this,
                "Unable to identify the original sender.",
                Toast.LENGTH_SHORT
            ).show()

            return
        }

        val intent = Intent(
            this,
            StationeryEditorActivity::class.java
        ).apply {

            putExtra(
                StationeryEditorActivity.EXTRA_REPLY_RECIPIENT_NAME,
                letter.senderName
            )

            putExtra(
                StationeryEditorActivity.EXTRA_REPLY_RECIPIENT_ADDRESS,
                senderAddress
            )
        }

        replyEditorLauncher.launch(intent)
    }

// TOGGLE LETTER FAVORITE

    private fun toggleFavorite() {

        if (isUpdatingFavorite) return

        val letter = acceptedLetter ?: return

        isUpdatingFavorite = true

        favoriteExpandedLetterButton.isEnabled = false

        val newFavoriteStatus = !letter.isFavorite

        lifecycleScope.launch {

            try {

                withContext(Dispatchers.IO) {

                    val letterDao =
                        LetterDatabase.getDatabase(
                            applicationContext
                        ).letterDao()

                    letterDao.updateFavorite(
                        letter.id,
                        newFavoriteStatus
                    )
                }

                acceptedLetter = letter.copy(
                    isFavorite = newFavoriteStatus
                )

                updateFavoriteButton()

                Toast.makeText(
                    this@IncomingLetterActivity,
                    if (newFavoriteStatus) {
                        "Added to Favorites"
                    } else {
                        "Removed from Favorites"
                    },
                    Toast.LENGTH_SHORT
                ).show()

            } catch (exception: CancellationException) {

                throw exception

            } catch (exception: Exception) {

                Toast.makeText(
                    this@IncomingLetterActivity,
                    "Couldn't update Favorites. Please try again.",
                    Toast.LENGTH_SHORT
                ).show()

            } finally {

                isUpdatingFavorite = false

                favoriteExpandedLetterButton.isEnabled = true
            }
        }
    }

// UPDATE FAVORITE BUTTON APPEARANCE

    private fun updateFavoriteButton() {

        val isFavorite =
            acceptedLetter?.isFavorite == true

        favoriteExpandedLetterButton.text =
            if (isFavorite) {
                "♥ Favorited"
            } else {
                "♡ Favorite"
            }
    }


    private fun hideExpandedLetter() {

        if (!isLetterExpanded) return

        isLetterExpanded = false

        expandedLetterOverlay.animate().cancel()
        expandedLetterContent.animate().cancel()

        expandedLetterContent.animate()
            .scaleX(0.78f)
            .scaleY(0.78f)
            .setDuration(180L)
            .start()

        expandedLetterOverlay.animate()
            .alpha(0f)
            .setDuration(180L)
            .withEndAction {

                if (!isLetterExpanded) {

                    expandedLetterOverlay.visibility =
                        View.GONE

                    expandedStationeryContainer.removeAllViews()

                    LetterBackgroundBlur.clear(
                        incomingLetterScene,
                        blurBackground
                    )

                    incomingLetterScene.importantForAccessibility =
                        previousAccessibilityMode

                    expandedLetterContent.scaleX = 1f
                    expandedLetterContent.scaleY = 1f

                    envelopeOpeningView.requestFocus()
                }
            }
            .start()
    }

    private fun dp(value: Int): Int {

        return (
                value * resources.displayMetrics.density
                ).roundToInt()
    }


    private fun setProcessing(processing: Boolean) {

        isProcessing = processing

        acceptButton.isEnabled = !processing
        declineButton.isEnabled = !processing

        acceptButton.text = if (processing) {
            "Opening..."
        } else {
            "Accept"
        }

        acceptButton.alpha =
            if (processing) 0.7f else 1f

        declineButton.alpha =
            if (processing) 0.7f else 1f
    }

    private fun showUnavailableLetter() {

        Toast.makeText(
            this,
            "This letter is no longer available.",
            Toast.LENGTH_SHORT
        ).show()

        finish()
    }

    private fun handleAutomaticAcceptance() {

        val shouldAutoAccept =
            intent.getBooleanExtra(
                EXTRA_AUTO_ACCEPT,
                false
            )

        if (!shouldAutoAccept) return

        if (incomingLetter == null) return

        intent.removeExtra(EXTRA_AUTO_ACCEPT)

        acceptButton.post {

            if (
                !isFinishing &&
                !isDestroyed &&
                incomingLetter != null &&
                acceptButton.isEnabled
            ) {

                acceptButton.performClick()
            }
        }
    }


    override fun onResume() {

        super.onResume()

        if (
            !isOpening &&
            !isLetterOpened
        ) {
            envelopeAnimationView.startAnimation()
        }
    }

    override fun onPause() {

        envelopeAnimationView.stopAnimation()

        super.onPause()
    }

    override fun onDestroy() {

        incomingTimeoutHandler.removeCallbacks(
            incomingTimeoutRunnable
        )

        envelopeAnimationView.stopAnimation()
        envelopeOpeningView.stopAnimation()

        super.onDestroy()
    }
}
