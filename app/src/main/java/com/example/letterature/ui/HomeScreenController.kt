package com.example.letterature.ui

import android.view.View
import android.widget.TextView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.letterature.R
import com.example.letterature.data.local.LetterDao
import com.example.letterature.data.local.LetterEntity
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

class HomeScreenController(
    private val homeView: View,
    private val lifecycleOwner: LifecycleOwner,
    private val letterDao: LetterDao,
    private val onOpenArchive: (
        ArchiveCardView.ArchiveType?
    ) -> Unit,
    private val onOpenLetter: (LetterEntity) -> Unit,
    private val onBluetoothClick: () -> Unit
) {

    // ARCHIVE CARDS

    private val receivedCard =
        homeView.findViewById<ArchiveCardView>(
            R.id.homeReceivedCard
        )

    private val sentCard =
        homeView.findViewById<ArchiveCardView>(
            R.id.homeSentCard
        )

    private val draftsCard =
        homeView.findViewById<ArchiveCardView>(
            R.id.homeDraftsCard
        )

    private val favoritesCard =
        homeView.findViewById<ArchiveCardView>(
            R.id.homeFavoritesCard
        )

    private val viewAllLetters =
        homeView.findViewById<TextView>(
            R.id.homeViewAllLetters
        )

    private val bluetoothStatus =
        homeView.findViewById<BluetoothStatusView>(
            R.id.homeBluetoothStatus
        )

    // MEMORY JAR CONTROLLER

    private val memoryJarController =
        MemoryJarController(
            homeView = homeView,
            onOpenLetter = onOpenLetter
        )

    private var observationJob: Job? = null

    // COMBINED HOME DATA

    private data class HomeData(

        val received: List<LetterEntity>,

        val sent: List<LetterEntity>,

        val drafts: List<LetterEntity>,

        val favorites: List<LetterEntity>
    )

    init {

        configureArchiveCards()

        setupClickListeners()

        observeLetters()
    }

    // CONFIGURE CATEGORY COLORS AND ICONS

    private fun configureArchiveCards() {

        receivedCard.setArchiveType(
            ArchiveCardView.ArchiveType.RECEIVED
        )

        sentCard.setArchiveType(
            ArchiveCardView.ArchiveType.SENT
        )

        draftsCard.setArchiveType(
            ArchiveCardView.ArchiveType.DRAFTS
        )

        favoritesCard.setArchiveType(
            ArchiveCardView.ArchiveType.FAVORITES
        )

        receivedCard.setCount(0)

        sentCard.setCount(0)

        draftsCard.setCount(0)

        favoritesCard.setCount(0)
    }

    // ARCHIVE AND BLUETOOTH INTERACTIONS

    private fun setupClickListeners() {

        receivedCard.setOnClickListener {

            onOpenArchive(
                ArchiveCardView.ArchiveType.RECEIVED
            )
        }

        sentCard.setOnClickListener {

            onOpenArchive(
                ArchiveCardView.ArchiveType.SENT
            )
        }

        draftsCard.setOnClickListener {

            onOpenArchive(
                ArchiveCardView.ArchiveType.DRAFTS
            )
        }

        favoritesCard.setOnClickListener {

            onOpenArchive(
                ArchiveCardView.ArchiveType.FAVORITES
            )
        }

        viewAllLetters.setOnClickListener {

            onOpenArchive(null)
        }

        bluetoothStatus.setOnClickListener {

            onBluetoothClick()
        }
    }

    // OBSERVE ROOM DATABASE

    private fun observeLetters() {

        observationJob?.cancel()

        observationJob =
            lifecycleOwner.lifecycleScope.launch {

                lifecycleOwner.repeatOnLifecycle(
                    Lifecycle.State.STARTED
                ) {

                    combine(

                        letterDao.getReceivedLetters(),

                        letterDao.getSentLetters(),

                        letterDao.getDraftLetters(),

                        letterDao.getFavoriteLetters()

                    ) { received, sent, drafts, favorites ->

                        HomeData(

                            received = received,

                            sent = sent,

                            drafts = drafts,

                            favorites = favorites
                        )

                    }.collect { data ->

                        updateHomeData(data)
                    }
                }
            }
    }

    // UPDATE HOME SCREEN AUTOMATICALLY

    private fun updateHomeData(
        data: HomeData
    ) {

        // Update archive counts.

        receivedCard.setCount(
            data.received.size
        )

        sentCard.setCount(
            data.sent.size
        )

        draftsCard.setCount(
            data.drafts.size
        )

        favoritesCard.setCount(
            data.favorites.size
        )

        // Only saved sent and received letters
        // can become memories.

        val savedMemories =

            (data.received + data.sent)

                .filter { letter ->

                    !letter.isDraft
                }

                .distinctBy { letter ->

                    letter.id
                }

                .sortedByDescending { letter ->

                    letter.createdAt
                }

        memoryJarController.updateLetters(
            savedMemories
        )
    }

    fun updateBluetoothStatus(
        status: BluetoothStatusView.Status
    ) {

        bluetoothStatus.setStatus(status)
    }

    // RELEASE CONTROLLER RESOURCES

    fun release() {

        observationJob?.cancel()

        observationJob = null

        memoryJarController.release()

        receivedCard.setOnClickListener(null)

        sentCard.setOnClickListener(null)

        draftsCard.setOnClickListener(null)

        favoritesCard.setOnClickListener(null)

        viewAllLetters.setOnClickListener(null)

        bluetoothStatus.setOnClickListener(null)
    }
}
