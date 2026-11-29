package com.example.letterature

import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.FrameLayout
import android.widget.ProgressBar
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.letterature.model.LetterTransferState
import com.example.letterature.model.TransferState
import com.example.letterature.model.TransferStatus
import com.example.letterature.ui.EnvelopeAnimationView
import kotlinx.coroutines.launch
import android.graphics.Color
import android.content.res.ColorStateList
import androidx.core.view.WindowInsetsControllerCompat

class LetterSendingActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_LETTER_ID = "extra_transfer_letter_id"
    }

    private lateinit var envelopeAnimationContainer: FrameLayout
    private lateinit var envelopeAnimationView: EnvelopeAnimationView
    private lateinit var envelopePlaceholder: TextView

    private lateinit var sendingTitle: TextView
    private lateinit var sendingSubtitle: TextView
    private lateinit var transferTitle: TextView
    private lateinit var sendingRecipientName: TextView

    private lateinit var transferProgressBar: ProgressBar
    private lateinit var transferStatusText: TextView
    private lateinit var sendingFooter: TextView

    private lateinit var retrySendingButton: Button
    private lateinit var returnFromSendingButton: Button

    private var expectedLetterId: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge()
        setContentView(R.layout.activity_letter_sending)

        expectedLetterId = intent.getStringExtra(EXTRA_LETTER_ID)

        initializeViews()
        setupWindowInsets()

        WindowInsetsControllerCompat(
            window,
            window.decorView
        ).apply {
            isAppearanceLightStatusBars = true
            isAppearanceLightNavigationBars = true
        }

        setupEnvelopeAnimation()
        setupListeners()
        setupInitialState()
        observeTransferState()
    }

    private fun initializeViews() {

        envelopeAnimationContainer =
            findViewById(R.id.envelopeAnimationContainer)

        envelopePlaceholder =
            findViewById(R.id.envelopePlaceholder)

        sendingTitle =
            findViewById(R.id.sendingTitle)

        sendingSubtitle =
            findViewById(R.id.sendingSubtitle)

        transferTitle =
            findViewById(R.id.transferTitle)

        sendingRecipientName =
            findViewById(R.id.sendingRecipientName)

        transferProgressBar =
            findViewById(R.id.transferProgressBar)

        transferStatusText =
            findViewById(R.id.transferStatusText)

        sendingFooter =
            findViewById(R.id.sendingFooter)

        retrySendingButton =
            findViewById(R.id.retrySendingButton)

        returnFromSendingButton =
            findViewById(R.id.returnFromSendingButton)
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

    private fun setupEnvelopeAnimation() {

        envelopePlaceholder.visibility = View.GONE

        envelopeAnimationView = EnvelopeAnimationView(this)

        envelopeAnimationContainer.addView(
            envelopeAnimationView,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        )
    }

    private fun setupListeners() {

        returnFromSendingButton.setOnClickListener {
            finish()
        }
    }

    private fun setupInitialState() {

        sendingTitle.text = "Off it goes!"

        sendingSubtitle.text =
            "A little piece of you, on its way."

        transferTitle.text =
            "Sending your note..."

        sendingRecipientName.text =
            if (expectedLetterId == null) {
                "Recipient preview"
            } else {
                "Preparing recipient..."
            }

        transferProgressBar.isIndeterminate = true

        transferStatusText.text =
            if (expectedLetterId == null) {
                "Animation preview only"
            } else {
                "Preparing your letter..."
            }

        sendingFooter.text =
            "Keep both devices connected via Bluetooth."

        retrySendingButton.visibility = View.GONE
        returnFromSendingButton.visibility = View.GONE
    }

    private fun observeTransferState() {

        val letterId = expectedLetterId ?: return

        lifecycleScope.launch {

            repeatOnLifecycle(Lifecycle.State.STARTED) {

                LetterTransferState.state.collect { state ->

                    if (state.letterId == letterId) {

                        renderTransferState(state)

                    } else {

                        showFailedState(
                            "This transfer is no longer available."
                        )
                    }
                }
            }
        }
    }

    private fun renderTransferState(state: TransferState) {

        sendingRecipientName.text =
            "To: ${state.recipientName}"

        when (state.status) {

            TransferStatus.IDLE -> {

                showFailedState(
                    "No active letter transfer."
                )
            }

            TransferStatus.SENDING -> {

                showSendingState()
            }

            TransferStatus.AWAITING_CONFIRMATION -> {

                showSendingState()

                transferStatusText.text =
                    "Confirming delivery..."
            }

            TransferStatus.DELIVERED -> {

                showDeliveredState()
            }

            TransferStatus.FAILED -> {

                showFailedState(
                    state.errorMessage
                        ?: "Unable to confirm delivery."
                )
            }
        }
    }

    private fun showSendingState() {

        sendingTitle.text = "Off it goes!"

        sendingSubtitle.text =
            "Your letter is on its way."

        transferTitle.text =
            "Sending letter..."

        transferStatusText.text =
            "Please keep both devices connected."

        transferProgressBar.visibility = View.VISIBLE
        transferProgressBar.isIndeterminate = true

        transferProgressBar.indeterminateTintList =
            ColorStateList.valueOf(
                Color.parseColor("#943D46")
            )

        sendingFooter.visibility = View.GONE

        retrySendingButton.visibility = View.GONE
        returnFromSendingButton.visibility = View.GONE

        envelopeAnimationView.startAnimation()
    }

    private fun showDeliveredState() {

        sendingTitle.text = "Made it!"

        sendingSubtitle.text =
            "Your letter has safely arrived."

        transferTitle.text =
            "Letter delivered!"

        transferStatusText.text =
            "Your recipient's device confirmed delivery."

        transferProgressBar.visibility = View.VISIBLE
        transferProgressBar.isIndeterminate = false

        transferProgressBar.progressTintList =
            ColorStateList.valueOf(
                Color.parseColor("#758D65")
            )

        transferProgressBar.progress = 100

        sendingFooter.visibility = View.GONE

        retrySendingButton.visibility = View.GONE

        returnFromSendingButton.text = "Done"
        returnFromSendingButton.visibility = View.VISIBLE

        envelopeAnimationView.stopAnimation()
    }

    private fun showFailedState(errorMessage: String) {

        sendingTitle.text = "Oh, dear!"

        sendingSubtitle.text =
            "We couldn't confirm your letter's delivery."

        transferTitle.text =
            "Delivery unsuccessful"

        transferStatusText.text = errorMessage

        transferProgressBar.isIndeterminate = false
        transferProgressBar.progress = 0
        transferProgressBar.visibility = View.GONE

        sendingFooter.visibility = View.GONE

        retrySendingButton.visibility = View.GONE

        returnFromSendingButton.text = "Go back"
        returnFromSendingButton.visibility = View.VISIBLE

        envelopeAnimationView.stopAnimation()
    }

    override fun onResume() {

        super.onResume()

        if (::envelopeAnimationView.isInitialized) {

            val state = LetterTransferState.state.value

            if (
                expectedLetterId == null ||
                (
                        state.letterId == expectedLetterId &&
                                (
                                        state.status == TransferStatus.SENDING ||
                                                state.status == TransferStatus.AWAITING_CONFIRMATION
                                        )
                        )
            ) {
                envelopeAnimationView.startAnimation()
            }
        }
    }

    override fun onPause() {

        if (::envelopeAnimationView.isInitialized) {
            envelopeAnimationView.stopAnimation()
        }

        super.onPause()
    }
}
