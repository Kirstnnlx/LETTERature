package com.example.letterature

import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.TextUtils
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import com.example.letterature.data.local.LetterDao
import com.example.letterature.data.local.LetterDatabase
import com.example.letterature.data.local.LetterEntity
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import android.widget.FrameLayout
import com.example.letterature.ui.StationeryPreviewRenderer
import android.content.Intent
import android.view.View
import android.widget.ImageButton
import android.widget.CheckBox
import android.widget.Toast
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.room.withTransaction
import androidx.activity.result.contract.ActivityResultContracts

class LetterCollectionActivity : AppCompatActivity() {

    private lateinit var letterDao: LetterDao

    private lateinit var draftsButton: Button
    private lateinit var inboxButton: Button
    private lateinit var sentButton: Button
    private lateinit var favoritesButton: Button

    private lateinit var deleteDraftsButton: ImageButton
    private lateinit var cancelSelectionButton: Button

    private lateinit var deleteActionsContainer: LinearLayout
    private lateinit var selectAllDraftsCheckBox: CheckBox
    private lateinit var confirmDeleteDraftsButton: Button

    private var isUpdatingSelectAll = false
    private var isDeletingDrafts = false

    private var isSelectionMode = false

    private val selectedDraftIds = mutableSetOf<String>()

    private var displayedLetters = emptyList<LetterEntity>()

    private lateinit var sectionTitle: TextView
    private lateinit var lettersContainer: LinearLayout

    private var lettersJob: Job? = null

    private val brown = Color.parseColor("#795548")
    private val espresso = Color.parseColor("#382B25")
    private val softTaupe = Color.parseColor("#EAE3DA")
    private val mutedBrown = Color.parseColor("#A89B93")

    private enum class CollectionTab {
        DRAFTS,
        RECEIVED,
        SENT,
        FAVORITES
    }

    private var selectedTab = CollectionTab.DRAFTS

    private val draftEditorLauncher =
        registerForActivityResult(
            ActivityResultContracts.StartActivityForResult()
        ) { result ->

            if (result.resultCode == RESULT_OK) {

                val encodedLetter = result.data?.getStringExtra(
                    LetterComposerActivity.EXTRA_LETTER
                )

                val recipientAddress = result.data?.getStringExtra(
                    BluetoothRadarActivity.EXTRA_RECIPIENT_ADDRESS
                )

                val recipientName = result.data?.getStringExtra(
                    BluetoothRadarActivity.EXTRA_RECIPIENT_NAME
                )

                if (
                    !encodedLetter.isNullOrBlank() &&
                    !recipientAddress.isNullOrBlank() &&
                    !recipientName.isNullOrBlank()
                ) {

                    val resultIntent = Intent().apply {

                        putExtra(
                            LetterComposerActivity.EXTRA_LETTER,
                            encodedLetter
                        )

                        putExtra(
                            BluetoothRadarActivity.EXTRA_RECIPIENT_ADDRESS,
                            recipientAddress
                        )

                        putExtra(
                            BluetoothRadarActivity.EXTRA_RECIPIENT_NAME,
                            recipientName
                        )
                    }

                    setResult(RESULT_OK, resultIntent)

                    finish()

                } else {

                    Toast.makeText(
                        this,
                        "Unable to prepare the letter for sending.",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge()
        setContentView(R.layout.activity_letter_collection)

        setupWindowInsets()

        letterDao = LetterDatabase
            .getDatabase(this)
            .letterDao()

        initializeViews()
        setupListeners()

        // Open Drafts by default.
        loadLetters(CollectionTab.DRAFTS)
    }

    // WINDOW INSETS

    private fun setupWindowInsets() {

        val root = findViewById<LinearLayout>(R.id.main)

        val originalLeft = root.paddingLeft
        val originalTop = root.paddingTop
        val originalRight = root.paddingRight
        val originalBottom = root.paddingBottom

        ViewCompat.setOnApplyWindowInsetsListener(root) { view, insets ->

            val systemBars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars()
            )

            view.setPadding(
                originalLeft + systemBars.left,
                originalTop + systemBars.top,
                originalRight + systemBars.right,
                originalBottom + systemBars.bottom
            )

            insets
        }
    }

    // INITIALIZE VIEWS

    private fun initializeViews() {

        draftsButton = findViewById(R.id.draftsButton)
        inboxButton = findViewById(R.id.inboxButton)
        sentButton = findViewById(R.id.sentButton)
        favoritesButton = findViewById(R.id.favoritesButton)

        deleteActionsContainer =
            findViewById(R.id.deleteActionsContainer)

        selectAllDraftsCheckBox =
            findViewById(R.id.selectAllDraftsCheckBox)

        confirmDeleteDraftsButton =
            findViewById(R.id.confirmDeleteDraftsButton)

        deleteDraftsButton = findViewById(R.id.deleteDraftsButton)

        cancelSelectionButton = findViewById(R.id.cancelSelectionButton)

        sectionTitle = findViewById(R.id.sectionTitle)

        lettersContainer = findViewById(
            R.id.lettersContainer
        )
    }

    // TAB LISTENERS

    private fun setupListeners() {

        draftsButton.setOnClickListener {
            loadLetters(CollectionTab.DRAFTS)
        }

        inboxButton.setOnClickListener {
            loadLetters(CollectionTab.RECEIVED)
        }

        sentButton.setOnClickListener {
            loadLetters(CollectionTab.SENT)
        }

        favoritesButton.setOnClickListener {
            loadLetters(CollectionTab.FAVORITES)
        }

        deleteDraftsButton.setOnClickListener {
            enterSelectionMode()
        }

        cancelSelectionButton.setOnClickListener {
            exitSelectionMode()
        }

        selectAllDraftsCheckBox.setOnCheckedChangeListener { _, isChecked ->

            if (!isUpdatingSelectAll &&
                isSelectionMode &&
                !isDeletingDrafts
            ) {

                selectedDraftIds.clear()

                if (isChecked) {

                    selectedDraftIds.addAll(
                        displayedLetters
                            .filter { it.isDraft }
                            .map { it.id }
                    )
                }

                updateSelectionHeader()

                displayLetters(displayedLetters, selectedTab)
            }
        }

        confirmDeleteDraftsButton.setOnClickListener {

            showDeleteConfirmation()
        }
    }

    private fun toggleDraftSelection(draftId: String) {

        if (isDeletingDrafts) return

        if (!isSelectionMode) return

        if (selectedTab != CollectionTab.DRAFTS) return

        if (selectedDraftIds.contains(draftId)) {

            selectedDraftIds.remove(draftId)

        } else {

            selectedDraftIds.add(draftId)
        }

        updateSelectionHeader()

        displayLetters(displayedLetters, selectedTab)
    }

    private fun showDeleteConfirmation() {

        if (!isSelectionMode) return

        if (selectedTab != CollectionTab.DRAFTS) return

        if (selectedDraftIds.isEmpty()) return

        if (isDeletingDrafts) return

        val draftIds = selectedDraftIds.toList()

        val count = draftIds.size

        val label = if (count == 1) {
            "draft"
        } else {
            "drafts"
        }

        val dialog = AlertDialog.Builder(this)

            .setTitle("Delete $count $label?")

            .setMessage(
                "The selected $label will be permanently " +
                        "deleted. This cannot be undone."
            )

            .setNegativeButton("Cancel", null)

            .setPositiveButton("Delete") { _, _ ->

                deleteSelectedDrafts(draftIds)
            }

            .create()

        dialog.show()

        dialog.getButton(
            AlertDialog.BUTTON_POSITIVE
        ).setTextColor(
            Color.parseColor("#B84545")
        )
    }

    private fun deleteSelectedDrafts(
        draftIds: List<String>
    ) {

        if (isDeletingDrafts) return

        if (draftIds.isEmpty()) return

        isDeletingDrafts = true

        updateSelectionHeader()

        lifecycleScope.launch {

            try {

                val deletedCount = withContext(Dispatchers.IO) {

                    val database = LetterDatabase.getDatabase(
                        this@LetterCollectionActivity
                    )

                    database.withTransaction {

                        var count = 0

                        draftIds.forEach { draftId ->

                            val draft =
                                letterDao.getLetterById(draftId)

                            // Delete only valid draft records.

                            if (draft != null && draft.isDraft) {

                                letterDao.deleteLetter(draftId)

                                count++
                            }
                        }

                        count
                    }
                }

                isSelectionMode = false

                selectedDraftIds.clear()

                Toast.makeText(
                    this@LetterCollectionActivity,
                    if (deletedCount == 1) {
                        "Draft deleted."
                    } else {
                        "$deletedCount drafts deleted."
                    },
                    Toast.LENGTH_SHORT
                ).show()

                loadLetters(CollectionTab.DRAFTS)

            } catch (e: Exception) {

                Toast.makeText(
                    this@LetterCollectionActivity,
                    "Unable to delete drafts.",
                    Toast.LENGTH_LONG
                ).show()

            } finally {

                isDeletingDrafts = false

                updateSelectionHeader()
            }
        }
    }

    private fun enterSelectionMode() {

        if (selectedTab != CollectionTab.DRAFTS) return

        if (displayedLetters.isEmpty()) return

        isSelectionMode = true

        selectedDraftIds.clear()

        updateSelectionHeader()

        displayLetters(displayedLetters, selectedTab)
    }

    private fun exitSelectionMode() {

        isSelectionMode = false

        selectedDraftIds.clear()

        updateSelectionHeader()

        displayLetters(displayedLetters, selectedTab)
    }

    private fun updateSelectionHeader() {

        val isDraftsTab =
            selectedTab == CollectionTab.DRAFTS

        val showSelectionControls =
            isDraftsTab && isSelectionMode

        deleteDraftsButton.visibility =
            if (isDraftsTab && !isSelectionMode) {
                View.VISIBLE
            } else {
                View.GONE
            }

        deleteDraftsButton.isEnabled =
            displayedLetters.isNotEmpty() &&
                    !isDeletingDrafts

        deleteDraftsButton.alpha =
            if (deleteDraftsButton.isEnabled) 1f else 0.4f

        cancelSelectionButton.visibility =
            if (showSelectionControls) {
                View.VISIBLE
            } else {
                View.GONE
            }

        cancelSelectionButton.isEnabled =
            !isDeletingDrafts

        deleteActionsContainer.visibility =
            if (showSelectionControls) {
                View.VISIBLE
            } else {
                View.GONE
            }

        sectionTitle.text = when {

            showSelectionControls ->
                "${selectedDraftIds.size} selected"

            selectedTab == CollectionTab.DRAFTS ->
                "Drafts"

            selectedTab == CollectionTab.RECEIVED ->
                "Received"

            selectedTab == CollectionTab.SENT ->
                "Sent Letters"

            else ->
                "Favorites"
        }

        // Synchronize the Select all checkbox.

        isUpdatingSelectAll = true

        selectAllDraftsCheckBox.isChecked =
            displayedLetters.isNotEmpty() &&
                    displayedLetters.all {
                        selectedDraftIds.contains(it.id)
                    }

        isUpdatingSelectAll = false

        selectAllDraftsCheckBox.isEnabled =
            !isDeletingDrafts

        // Update the Delete button.

        confirmDeleteDraftsButton.text =
            if (isDeletingDrafts) {
                "Deleting..."
            } else {
                "Delete (${selectedDraftIds.size})"
            }

        confirmDeleteDraftsButton.isEnabled =
            showSelectionControls &&
                    selectedDraftIds.isNotEmpty() &&
                    !isDeletingDrafts

        confirmDeleteDraftsButton.alpha =
            if (confirmDeleteDraftsButton.isEnabled) {
                1f
            } else {
                0.5f
            }

        // Prevent tab switching during deletion.

        draftsButton.isEnabled = !isDeletingDrafts
        inboxButton.isEnabled = !isDeletingDrafts
        sentButton.isEnabled = !isDeletingDrafts
        favoritesButton.isEnabled = !isDeletingDrafts
    }


    // LOAD LETTERS FROM ROOM

    private fun loadLetters(tab: CollectionTab) {

        lettersJob?.cancel()

        isSelectionMode = false

        selectedDraftIds.clear()

        displayedLetters = emptyList()

        lettersContainer.removeAllViews()

        selectedTab = tab

        updateTabSelection()

        updateSelectionHeader()

        lettersJob = lifecycleScope.launch {

            val lettersFlow = when (tab) {

                CollectionTab.DRAFTS ->
                    letterDao.getDraftLetters()

                CollectionTab.RECEIVED ->
                    letterDao.getReceivedLetters()

                CollectionTab.SENT ->
                    letterDao.getSentLetters()

                CollectionTab.FAVORITES ->
                    letterDao.getFavoriteLetters()
            }

            lettersFlow.collect { letters ->

                displayedLetters = letters

                selectedDraftIds.retainAll(
                    letters.map { it.id }.toSet()
                )

                if (letters.isEmpty()) {
                    isSelectionMode = false
                }

                updateSelectionHeader()

                displayLetters(letters, tab)
            }
        }
    }

    // SELECTED TAB APPEARANCE

    private fun updateTabSelection() {

        styleTab(
            draftsButton,
            selectedTab == CollectionTab.DRAFTS
        )

        styleTab(
            inboxButton,
            selectedTab == CollectionTab.RECEIVED
        )

        styleTab(
            sentButton,
            selectedTab == CollectionTab.SENT
        )

        styleTab(
            favoritesButton,
            selectedTab == CollectionTab.FAVORITES
        )
    }

    private fun styleTab(
        button: Button,
        isSelected: Boolean
    ) {

        button.backgroundTintList =
            ColorStateList.valueOf(
                if (isSelected) brown else softTaupe
            )

        button.setTextColor(
            if (isSelected) Color.WHITE else brown
        )

        button.isSelected = isSelected

        button.isEnabled = true
    }

    // DISPLAY LETTERS

    private fun displayLetters(
        letters: List<LetterEntity>,
        tab: CollectionTab
    ) {

        lettersContainer.removeAllViews()

        if (letters.isEmpty()) {
            displayEmptyState(tab)
            return
        }

        lettersContainer.post {

            if (selectedTab != tab) {
                return@post
            }

            lettersContainer.removeAllViews()

            val availableWidth =
                lettersContainer.width -
                        lettersContainer.paddingLeft -
                        lettersContainer.paddingRight

            val gap = dp(12)

            val cardWidth = (availableWidth - gap) / 2

            val previewSize = (cardWidth - dp(16))
                .coerceAtLeast(1)

            letters.chunked(2).forEach { rowLetters ->

                val galleryRow = LinearLayout(this).apply {

                    orientation = LinearLayout.HORIZONTAL

                    layoutParams = LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                    ).apply {
                        bottomMargin = gap
                    }
                }

                rowLetters.forEachIndexed { index, letter ->

                    val card = createLetterCard(
                        letter,
                        previewSize
                    )

                    card.layoutParams =
                        LinearLayout.LayoutParams(
                            cardWidth,
                            ViewGroup.LayoutParams.WRAP_CONTENT
                        ).apply {

                            if (index == 0) {
                                marginEnd = gap
                            }
                        }

                    galleryRow.addView(card)
                }

                lettersContainer.addView(galleryRow)
            }
        }
    }

    // EMPTY STATE

    private fun displayEmptyState(
        tab: CollectionTab
    ) {

        val emptyMessage = when (tab) {

            CollectionTab.DRAFTS ->
                "No saved drafts yet.\nYour unfinished notes will appear here."

            CollectionTab.RECEIVED ->
                "No received letters yet.\nLetters from your friends will appear here."

            CollectionTab.SENT ->
                "No sent letters yet.\nLetters you send will appear here."

            CollectionTab.FAVORITES ->
                "No favorite letters yet.\nYour favorite notes will appear here."
        }

        val emptyText = TextView(this).apply {

            text = emptyMessage

            textSize = 15f

            setTextColor(brown)

            gravity = Gravity.CENTER

            setPadding(
                dp(16),
                dp(40),
                dp(16),
                dp(40)
            )

            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        }

        lettersContainer.addView(emptyText)
    }

    // CREATE LETTER CARD

    private fun createLetterCard(
        letter: LetterEntity,
        previewSize: Int
    ): LinearLayout {

        val letterCard = LinearLayout(this).apply {

            orientation = LinearLayout.VERTICAL

            setPadding(
                dp(8),
                dp(8),
                dp(8),
                dp(12)
            )

            background = GradientDrawable().apply {

                setColor(Color.WHITE)

                cornerRadius = dp(14).toFloat()

                val isSelectedForDeletion =
                    isSelectionMode &&
                            selectedDraftIds.contains(letter.id)

                setStroke(
                    dp(if (isSelectedForDeletion) 2 else 1),
                    Color.parseColor(
                        if (isSelectedForDeletion) {
                            "#B84545"
                        } else {
                            "#EAE3DA"
                        }
                    )
                )
            }

            isClickable = true
            isFocusable = true
        }

        // Stationery preview container

        val previewContainer = FrameLayout(this).apply {

            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                previewSize
            )

            background = GradientDrawable().apply {

                setColor(
                    Color.parseColor("#F5F2EF")
                )

                cornerRadius = dp(8).toFloat()
            }

            clipToOutline = true
        }

        // Render the saved stationery.

        val stationeryPreview =
            StationeryPreviewRenderer.createPreview(
                context = this,
                letter = letter,
                previewSize = previewSize
            )

        previewContainer.addView(stationeryPreview)

// Show selection indicator in deletion mode.

        if (isSelectionMode && letter.isDraft) {

            val isSelected = selectedDraftIds.contains(letter.id)

            val selectionIndicator = TextView(this).apply {

                layoutParams = FrameLayout.LayoutParams(
                    dp(26),
                    dp(26)
                ).apply {

                    gravity = Gravity.TOP or Gravity.END

                    topMargin = dp(6)
                    marginEnd = dp(6)
                }

                text = if (isSelected) "✓" else ""

                textSize = 16f

                gravity = Gravity.CENTER

                includeFontPadding = false

                setTypeface(null, Typeface.BOLD)

                setTextColor(Color.WHITE)

                background = GradientDrawable().apply {

                    shape = GradientDrawable.OVAL

                    setColor(
                        if (isSelected) {
                            Color.parseColor("#B84545")
                        } else {
                            Color.WHITE
                        }
                    )

                    setStroke(
                        dp(2),
                        Color.parseColor("#B84545")
                    )
                }

                isClickable = false
                isFocusable = false

                contentDescription =
                    if (isSelected) "Selected" else "Not selected"
            }

            previewContainer.addView(selectionIndicator)
        }
        letterCard.addView(previewContainer)

        // Letter heading

        val nameText = TextView(this).apply {

            text = when {

                letter.isDraft ->
                    "Untitled draft"

                letter.isReceived ->
                    "From: ${letter.senderName}"

                else ->
                    "To: ${letter.recipientName}"
            }

            textSize = 14f

            setTypeface(
                null,
                Typeface.BOLD
            )

            setTextColor(espresso)

            maxLines = 1

            ellipsize = TextUtils.TruncateAt.END

            setPadding(
                dp(4),
                dp(10),
                dp(4),
                0
            )
        }

        letterCard.addView(nameText)

        // Saved date

        val dateText = TextView(this).apply {

            text = SimpleDateFormat(
                "MMM dd, yyyy",
                Locale.getDefault()
            ).format(Date(letter.createdAt))

            textSize = 11f

            setTextColor(brown)

            setPadding(
                dp(4),
                dp(4),
                dp(4),
                0
            )
        }

        letterCard.addView(dateText)

        // Draft or favorite indicator

        if (letter.isDraft || letter.isFavorite) {

            val statusText = TextView(this).apply {

                text = if (letter.isDraft) {
                    "Saved draft"
                } else {
                    "♥ Favorite"
                }

                textSize = 11f

                setTextColor(
                    if (letter.isFavorite) {
                        Color.parseColor("#8B4148")
                    } else {
                        brown
                    }
                )

                setPadding(
                    dp(4),
                    dp(6),
                    dp(4),
                    0
                )
            }

            letterCard.addView(statusText)
        }

        // Open letter details when tapped.

        letterCard.setOnClickListener {

            if (isDeletingDrafts) {

                return@setOnClickListener
            }

            if (isSelectionMode && letter.isDraft) {

                toggleDraftSelection(letter.id)

            } else if (letter.isDraft) {

                val intent = Intent(
                    this,
                    StationeryEditorActivity::class.java
                ).apply {

                    putExtra(
                        StationeryEditorActivity.EXTRA_DRAFT_ID,
                        letter.id
                    )
                }

                draftEditorLauncher.launch(intent)

            } else {

                showLetter(letter)
            }
        }

        return letterCard
    }

    // DISPLAY LETTER DETAILS

    private fun showLetter(letter: LetterEntity) {

        if (letter.isDraft) {

            val draftDetails = """
                ${letter.message.ifBlank { "Unfinished stationery" }}

                Stationery: ${letter.stationeryId}
                Font: ${letter.fontId}
                Font size: ${letter.fontSize}

                Saved: ${formatDate(letter.createdAt)}
            """.trimIndent()

            AlertDialog.Builder(this)

                .setTitle("Saved draft")

                .setMessage(draftDetails)

                .setPositiveButton("Close", null)

                .show()

            return
        }

        val letterDetails = """
            From: ${letter.senderName}
            To: ${letter.recipientName}
            Date: ${formatDate(letter.createdAt)}

            ${letter.message}

            Stationery: ${letter.stationeryId}
        """.trimIndent()

        AlertDialog.Builder(this)

            .setTitle("💌 Letter")

            .setMessage(letterDetails)

            .setPositiveButton("Close", null)

            .show()
    }

    // FORMAT DATE

    private fun formatDate(timestamp: Long): String {

        val formatter = SimpleDateFormat(
            "MMM dd, yyyy • hh:mm a",
            Locale.getDefault()
        )

        return formatter.format(Date(timestamp))
    }

    // CONVERT DP TO PIXELS

    private fun dp(value: Int): Int {

        return (
                value * resources.displayMetrics.density
                ).toInt()
    }
}