package com.example.letterature.ui

import android.view.LayoutInflater
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.widget.AppCompatButton
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.letterature.R
import com.example.letterature.model.IncomingLetter
import com.example.letterature.model.IncomingLetterManager
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class InboxScreenController(
    private val inboxView: View,
    private val lifecycleOwner: LifecycleOwner,
    private val onAcceptRequest: (IncomingLetter) -> Unit,
    private val onDeclineRequest: (IncomingLetter) -> Unit,
    private val onPendingCountChanged: (Int) -> Unit
) {

    private val pendingCount =
        inboxView.findViewById<TextView>(
            R.id.inboxPendingCount
        )

    private val requestsScrollView =
        inboxView.findViewById<View>(
            R.id.inboxRequestsScrollView
        )

    private val requestsContainer =
        inboxView.findViewById<LinearLayout>(
            R.id.inboxRequestsContainer
        )

    private val emptyState =
        inboxView.findViewById<View>(
            R.id.inboxEmptyState
        )

    private var observationJob: Job? = null

    init {
        displayRequests(emptyList())
        observeIncomingRequests()
    }


    // OBSERVE TEMPORARY INCOMING LETTERS

    private fun observeIncomingRequests() {

        observationJob?.cancel()

        observationJob =
            lifecycleOwner.lifecycleScope.launch {

                lifecycleOwner.repeatOnLifecycle(
                    Lifecycle.State.STARTED
                ) {

                    IncomingLetterManager.pendingLetters
                        .collect { requests ->

                            displayRequests(requests)
                        }
                }
            }
    }

    // DISPLAY CURRENT PENDING REQUESTS

    private fun displayRequests(
        requests: List<IncomingLetter>
    ) {

        val sortedRequests = requests

            .distinctBy {
                it.letter.id
            }

            .sortedByDescending {
                it.receivedAt
            }

        pendingCount.text =
            "${sortedRequests.size} pending"

        onPendingCountChanged(
            sortedRequests.size
        )

        requestsContainer.removeAllViews()

        if (sortedRequests.isEmpty()) {

            emptyState.visibility =
                View.VISIBLE

            requestsScrollView.visibility =
                View.GONE

            return
        }

        emptyState.visibility =
            View.GONE

        requestsScrollView.visibility =
            View.VISIBLE

        sortedRequests.forEach { request ->

            val requestCard =
                createRequestCard(request)

            requestsContainer.addView(
                requestCard
            )
        }
    }

    // CREATE INDIVIDUAL REQUEST CARD

    private fun createRequestCard(
        request: IncomingLetter
    ): View {

        val card = LayoutInflater
            .from(inboxView.context)
            .inflate(
                R.layout.item_letter_request,
                requestsContainer,
                false
            )

        val senderName =
            card.findViewById<TextView>(
                R.id.requestSenderName
            )

        val receivedTime =
            card.findViewById<TextView>(
                R.id.requestReceivedTime
            )

        val acceptButton =
            card.findViewById<AppCompatButton>(
                R.id.requestAcceptButton
            )

        val declineButton =
            card.findViewById<AppCompatButton>(
                R.id.requestDeclineButton
            )

        // DISPLAY ACTUAL SENDER INFORMATION

        val name = request.letter.senderName
            .trim()
            .ifBlank {
                "Someone"
            }

        senderName.text =
            "$name wants to send you a note"

        receivedTime.text =
            "Request · ${formatReceivedTime(request.receivedAt)}"

        acceptButton.contentDescription =
            "Accept letter from $name"

        declineButton.contentDescription =
            "Decline letter from $name"

        // ACCEPT REQUEST

        acceptButton.setOnClickListener {

            val currentRequest =
                IncomingLetterManager.getIncomingLetter(
                    request.letter.id
                )

            if (currentRequest != null) {

                onAcceptRequest(currentRequest)

            } else {

                refreshRequests()
            }
        }

        // DECLINE REQUEST

        declineButton.setOnClickListener {

            val currentRequest =
                IncomingLetterManager.getIncomingLetter(
                    request.letter.id
                )

            if (currentRequest != null) {

                onDeclineRequest(currentRequest)

            } else {

                refreshRequests()
            }
        }

        return card
    }

    // FORMAT REQUEST ARRIVAL TIME

    private fun formatReceivedTime(
        timestamp: Long
    ): String {

        val elapsed =
            (System.currentTimeMillis() - timestamp)
                .coerceAtLeast(0L)

        val minutes =
            elapsed / 60_000L

        val hours =
            elapsed / 3_600_000L

        return when {

            minutes < 1 -> {

                "Just now"
            }

            minutes == 1L -> {

                "1 minute ago"
            }

            minutes < 60 -> {

                "$minutes minutes ago"
            }

            hours == 1L -> {

                "1 hour ago"
            }

            hours < 24 -> {

                "$hours hours ago"
            }

            else -> {

                SimpleDateFormat(
                    "MMM d, yyyy",
                    Locale.ENGLISH
                ).format(
                    Date(timestamp)
                )
            }
        }
    }

    // REFRESH WHEN THE INBOX IS OPENED

    fun refreshRequests() {

        displayRequests(
            IncomingLetterManager.pendingLetters.value
        )
    }

    // RELEASE RESOURCES

    fun release() {

        observationJob?.cancel()

        observationJob = null

        requestsContainer.removeAllViews()
    }
}
