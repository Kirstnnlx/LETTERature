package com.example.letterature.ui

import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.text.TextUtils
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.CheckBox
import android.widget.FrameLayout
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.room.withTransaction
import com.example.letterature.R
import com.example.letterature.StationeryEditorActivity
import com.example.letterature.data.local.LetterDao
import com.example.letterature.data.local.LetterDatabase
import com.example.letterature.data.local.LetterEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import android.widget.ImageView

class SavedScreenController(
    private val activity: AppCompatActivity,
    private val savedView: View,
    private val letterDao: LetterDao,
    private val onOpenDraft: (Intent) -> Unit
) {

    companion object {

        const val EXTRA_COLLECTION_TAB =
            "extra_collection_tab"

        const val STATE_COLLECTION_TAB =
            "state_collection_tab"
    }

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
    private lateinit var sectionLetterCount: TextView
    private lateinit var lettersContainer: LinearLayout

    private var lettersJob: Job? = null

    private val brown = Color.parseColor("#795548")
    private val espresso = Color.parseColor("#382B25")
    private val softTaupe = Color.parseColor("#EAE3DA")
    private val mutedBrown = Color.parseColor("#A89B93")

    enum class CollectionTab {
        DRAFTS,
        RECEIVED,
        SENT,
        FAVORITES
    }

    private var selectedTab = CollectionTab.DRAFTS

    init {

        initializeViews()

        setupCategoryIcons()

        setupListeners()
    }

    fun show(tab: CollectionTab? = null) {

        if (isDeletingDrafts) return

        loadLetters(tab ?: selectedTab)
    }

    fun hide() {

        lettersJob?.cancel()

        lettersJob = null

        isSelectionMode = false

        selectedDraftIds.clear()
    }

    fun release() {

        lettersJob?.cancel()

        lettersJob = null

        selectedDraftIds.clear()

        displayedLetters = emptyList()
    }

    // INITIALIZE VIEWS


    private fun initializeViews() {

        draftsButton =
            savedView.findViewById(R.id.draftsButton)

        inboxButton =
            savedView.findViewById(R.id.inboxButton)

        sentButton =
            savedView.findViewById(R.id.sentButton)

        favoritesButton =
            savedView.findViewById(R.id.favoritesButton)

        deleteActionsContainer =
            savedView.findViewById(
                R.id.deleteActionsContainer
            )

        selectAllDraftsCheckBox =
            savedView.findViewById(
                R.id.selectAllDraftsCheckBox
            )

        confirmDeleteDraftsButton =
            savedView.findViewById(
                R.id.confirmDeleteDraftsButton
            )

        deleteDraftsButton =
            savedView.findViewById(
                R.id.deleteDraftsButton
            )

        cancelSelectionButton =
            savedView.findViewById(
                R.id.cancelSelectionButton
            )

        sectionTitle =
            savedView.findViewById(
                R.id.sectionTitle
            )

        sectionLetterCount =
            savedView.findViewById(
                R.id.sectionLetterCount
            )

        lettersContainer =
            savedView.findViewById(
                R.id.lettersContainer
            )
    }


    private fun setupCategoryIcons() {

        applyCategoryIcon(
            draftsButton,
            ArchiveCardView.ArchiveType.DRAFTS
        )

        applyCategoryIcon(
            inboxButton,
            ArchiveCardView.ArchiveType.RECEIVED
        )

        applyCategoryIcon(
            sentButton,
            ArchiveCardView.ArchiveType.SENT
        )

        applyCategoryIcon(
            favoritesButton,
            ArchiveCardView.ArchiveType.FAVORITES
        )
    }

    private fun applyCategoryIcon(
        button: Button,
        type: ArchiveCardView.ArchiveType
    ) {

        val icon = ArchiveIconDrawable(type)

        val iconSize = dp(44)

        icon.setBounds(
            0,
            0,
            iconSize,
            iconSize
        )

        button.compoundDrawableTintList = null

        button.setCompoundDrawablesRelative(
            null,
            icon,
            null,
            null
        )

        button.compoundDrawablePadding = dp(4)

        button.gravity = Gravity.CENTER

        button.isAllCaps = false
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
        if (activity.isFinishing || activity.isDestroyed) return

        val draftIds = selectedDraftIds.toList()
        val count = draftIds.size
        val label = if (count == 1) "draft" else "drafts"

        val crimson = Color.parseColor("#943D46")
        val ivory = Color.parseColor("#FFFCF7")

        // DIALOG CONTAINER

        val container = LinearLayout(activity).apply {

            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL

            setPadding(dp(24), dp(24), dp(24), dp(22))

            background = GradientDrawable().apply {
                setColor(ivory)
                cornerRadius = dp(26).toFloat()
                setStroke(dp(1), Color.parseColor("#DFD1C5"))
            }
        }

        // ORIGINAL COLORED TRASH ICON

        val trashIcon = ImageView(activity).apply {

            layoutParams = LinearLayout.LayoutParams(
                dp(52),
                dp(52)
            )

            scaleType = ImageView.ScaleType.FIT_CENTER

            val originalIcon = deleteDraftsButton.drawable

            setImageDrawable(
                originalIcon?.constantState
                    ?.newDrawable(activity.resources)
                    ?.mutate()
                    ?: originalIcon
            )

            imageTintList = null
            clearColorFilter()

            importantForAccessibility =
                View.IMPORTANT_FOR_ACCESSIBILITY_NO
        }

        container.addView(trashIcon)

        // DIALOG TITLE

        val title = TextView(activity).apply {

            text = "Delete $count $label?"
            textSize = 24f

            typeface = Typeface.create(
                "serif",
                Typeface.BOLD
            )

            gravity = Gravity.CENTER
            setTextColor(espresso)

            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = dp(14)
            }
        }

        container.addView(title)

        // DESCRIPTION

        val description = TextView(activity).apply {

            text = "The selected $label will be permanently " +
                    "deleted. This cannot be undone."

            textSize = 14f

            typeface = Typeface.create(
                "sans-serif",
                Typeface.NORMAL
            )

            gravity = Gravity.CENTER
            setTextColor(brown)
            setLineSpacing(dp(3).toFloat(), 1f)

            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = dp(12)
            }
        }

        container.addView(description)

        // BUTTON CONTAINER

        val buttonRow = LinearLayout(activity).apply {

            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER

            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = dp(24)
            }
        }

        // CANCEL BUTTON

        val cancelButton =
            androidx.appcompat.widget.AppCompatButton(activity).apply {

                text = "Cancel"
                textSize = 14f
                isAllCaps = false

                typeface = Typeface.create(
                    "sans-serif",
                    Typeface.BOLD
                )

                setTextColor(crimson)

                backgroundTintList = null
                stateListAnimator = null

                minWidth = 0
                minimumWidth = 0
                minHeight = 0
                minimumHeight = 0

                setPadding(dp(8), 0, dp(8), 0)

                background = GradientDrawable().apply {
                    setColor(ivory)
                    cornerRadius = dp(12).toFloat()
                    setStroke(dp(1), crimson)
                }

                layoutParams = LinearLayout.LayoutParams(
                    0,
                    dp(48),
                    1f
                ).apply {
                    marginEnd = dp(6)
                }
            }

        // DELETE BUTTON

        val deleteButton =
            androidx.appcompat.widget.AppCompatButton(activity).apply {

                text = "Delete"
                textSize = 14f
                isAllCaps = false

                typeface = Typeface.create(
                    "sans-serif",
                    Typeface.BOLD
                )

                setTextColor(Color.WHITE)

                backgroundTintList = null
                stateListAnimator = null

                minWidth = 0
                minimumWidth = 0
                minHeight = 0
                minimumHeight = 0

                setPadding(dp(8), 0, dp(8), 0)

                background = GradientDrawable().apply {
                    setColor(crimson)
                    cornerRadius = dp(12).toFloat()
                }

                layoutParams = LinearLayout.LayoutParams(
                    0,
                    dp(48),
                    1f
                ).apply {
                    marginStart = dp(6)
                }
            }

        buttonRow.addView(cancelButton)
        buttonRow.addView(deleteButton)

        container.addView(buttonRow)

        // CREATE CUSTOM DIALOG

        val dialog = AlertDialog.Builder(activity)
            .setView(container)
            .create()

        cancelButton.setOnClickListener {
            dialog.dismiss()
        }

        deleteButton.setOnClickListener {
            dialog.dismiss()
            deleteSelectedDrafts(draftIds)
        }

        dialog.show()

        dialog.window?.apply {

            setBackgroundDrawableResource(
                android.R.color.transparent
            )

            val screenWidth =
                activity.resources.displayMetrics.widthPixels

            setLayout(
                (screenWidth - dp(40))
                    .coerceAtMost(dp(360)),
                ViewGroup.LayoutParams.WRAP_CONTENT
            )

            setDimAmount(0.45f)
            addFlags(
                android.view.WindowManager.LayoutParams
                    .FLAG_DIM_BEHIND
            )
        }
    }

    private fun deleteSelectedDrafts(
        draftIds: List<String>
    ) {

        if (isDeletingDrafts) return

        if (draftIds.isEmpty()) return

        isDeletingDrafts = true

        updateSelectionHeader()

        activity.lifecycleScope.launch {

            try {

                val deletedCount = withContext(Dispatchers.IO) {

                    val database = LetterDatabase.getDatabase(
                        activity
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
                    activity,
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
                    activity,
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
                "Your drafts"

            selectedTab == CollectionTab.RECEIVED ->
                "Received letters"

            selectedTab == CollectionTab.SENT ->
                "Sent letters"

            else ->
                "Your favorites"
        }

        val letterCount = displayedLetters.size

        val letterLabel = if (letterCount == 1) {
            "letter"
        } else {
            "letters"
        }

        sectionLetterCount.text =
            "$letterCount $letterLabel"

        sectionLetterCount.visibility =
            if (showSelectionControls) {
                View.GONE
            } else {
                View.VISIBLE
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

        lettersJob = activity.lifecycleScope.launch {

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

        button.backgroundTintList = null

        button.background = GradientDrawable().apply {

            cornerRadius = dp(16).toFloat()

            setColor(
                if (isSelected) {
                    Color.parseColor("#EBDCDD")
                } else {
                    Color.TRANSPARENT
                }
            )

            if (isSelected) {

                setStroke(
                    dp(1),
                    Color.parseColor("#DCC1BE")
                )
            }
        }

        button.setTextColor(
            if (isSelected) {
                Color.parseColor("#943D46")
            } else {
                brown
            }
        )

        button.typeface = Typeface.create(
            "sans-serif",
            if (isSelected) {
                Typeface.BOLD
            } else {
                Typeface.NORMAL
            }
        )

        button.isSelected = isSelected

        button.isEnabled = !isDeletingDrafts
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

            if (
                selectedTab != tab ||
                savedView.visibility != View.VISIBLE ||
                lettersContainer.width <= 0 ||
                displayedLetters != letters
            ) {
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

                val galleryRow = LinearLayout(activity).apply {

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

        val iconType = when (tab) {

            CollectionTab.DRAFTS ->
                ArchiveCardView.ArchiveType.DRAFTS

            CollectionTab.RECEIVED ->
                ArchiveCardView.ArchiveType.RECEIVED

            CollectionTab.SENT ->
                ArchiveCardView.ArchiveType.SENT

            CollectionTab.FAVORITES ->
                ArchiveCardView.ArchiveType.FAVORITES
        }

        val title = when (tab) {

            CollectionTab.DRAFTS ->
                "A blank page awaits"

            CollectionTab.RECEIVED ->
                "Waiting for a little hello"

            CollectionTab.SENT ->
                "Little letters, ready to travel"

            CollectionTab.FAVORITES ->
                "Keep a little memory"
        }

        val description = when (tab) {

            CollectionTab.DRAFTS ->
                "Your unfinished letters will find a home here."

            CollectionTab.RECEIVED ->
                "Letters from your friends will appear here."

            CollectionTab.SENT ->
                "Letters you send will be kept here."

            CollectionTab.FAVORITES ->
                "Letters close to your heart will appear here."
        }

        // EMPTY STATE CONTAINER

        val emptyContainer = LinearLayout(activity).apply {

            orientation = LinearLayout.VERTICAL

            gravity = Gravity.CENTER

            setPadding(
                dp(24),
                dp(32),
                dp(24),
                dp(40)
            )

            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        }

        // COLORED ILLUSTRATION

        val illustration = ImageView(activity).apply {

            layoutParams = LinearLayout.LayoutParams(
                dp(128),
                dp(128)
            )

            scaleType = ImageView.ScaleType.FIT_CENTER

            setImageDrawable(
                ArchiveIconDrawable(iconType)
            )

            importantForAccessibility =
                View.IMPORTANT_FOR_ACCESSIBILITY_NO
        }

        emptyContainer.addView(illustration)

        // EMPTY STATE TITLE

        val titleText = TextView(activity).apply {

            text = title

            textSize = 21f

            gravity = Gravity.CENTER

            setTextColor(
                Color.parseColor("#382B25")
            )

            typeface = Typeface.create(
                "serif",
                Typeface.NORMAL
            )

            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {

                topMargin = dp(20)
            }
        }

        emptyContainer.addView(titleText)

        // FRIENDLY DESCRIPTION

        val descriptionText = TextView(activity).apply {

            text = description

            textSize = 13f

            gravity = Gravity.CENTER

            setTextColor(
                Color.parseColor("#927B6C")
            )

            setLineSpacing(
                dp(3).toFloat(),
                1f
            )

            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {

                topMargin = dp(8)

                marginStart = dp(8)

                marginEnd = dp(8)
            }
        }

        emptyContainer.addView(descriptionText)

        lettersContainer.addView(emptyContainer)
    }

    // CREATE LETTER CARD


    private fun createLetterCard(
        letter: LetterEntity,
        previewSize: Int
    ): LinearLayout {

        val letterCard = LinearLayout(activity).apply {

            orientation = LinearLayout.VERTICAL

            setPadding(
                dp(8),
                dp(8),
                dp(8),
                dp(12)
            )

            background = GradientDrawable().apply {

                setColor(
                    Color.parseColor("#FFFCF7")
                )

                cornerRadius = dp(16).toFloat()

                val isSelectedForDeletion =
                    isSelectionMode &&
                            selectedDraftIds.contains(letter.id)

                setStroke(
                    dp(if (isSelectedForDeletion) 2 else 1),

                    Color.parseColor(
                        if (isSelectedForDeletion) {
                            "#943D46"
                        } else {
                            "#DFD1C5"
                        }
                    )
                )
            }

            isClickable = true
            isFocusable = true
        }

        // STATIONERY PREVIEW CONTAINER

        val previewContainer = FrameLayout(activity).apply {

            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                previewSize
            )

            background = GradientDrawable().apply {

                setColor(
                    Color.parseColor("#F3EDE5")
                )

                cornerRadius = dp(10).toFloat()
            }

            clipToOutline = true
        }

        // RENDER SAVED STATIONERY

        val stationeryPreview =
            StationeryPreviewRenderer.createPreview(
                context = activity,
                letter = letter,
                previewSize = previewSize
            )

        previewContainer.addView(stationeryPreview)

        // DRAFT DELETION SELECTION INDICATOR

        if (isSelectionMode && letter.isDraft) {

            val isSelected =
                selectedDraftIds.contains(letter.id)

            val selectionIndicator = TextView(activity).apply {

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
                    if (isSelected) "Selected"
                    else "Not selected"
            }

            previewContainer.addView(selectionIndicator)
        }

        letterCard.addView(previewContainer)

        // LETTER INFORMATION ROW

        val informationRow = LinearLayout(activity).apply {

            orientation = LinearLayout.HORIZONTAL

            gravity = Gravity.CENTER_VERTICAL

            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )

            setPadding(
                dp(4),
                dp(10),
                dp(4),
                0
            )
        }

        // SENDER / RECIPIENT AND DATE CONTAINER

        val informationContainer = LinearLayout(activity).apply {

            orientation = LinearLayout.VERTICAL

            layoutParams = LinearLayout.LayoutParams(
                0,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                1f
            )
        }

        // LETTER HEADING

        val nameText = TextView(activity).apply {

            text = when {

                letter.isDraft ->
                    "Untitled draft"

                letter.isReceived ->
                    "From: ${letter.senderName}"

                else ->
                    "To: ${letter.recipientName}"
            }

            textSize = 14f

            typeface = Typeface.create(
                "serif",
                Typeface.BOLD
            )

            setTextColor(espresso)

            maxLines = 1

            ellipsize = TextUtils.TruncateAt.END
        }

        informationContainer.addView(nameText)

        // SAVED DATE

        val dateText = TextView(activity).apply {

            text = SimpleDateFormat(
                "MMM dd, yyyy",
                Locale.getDefault()
            ).format(Date(letter.createdAt))

            textSize = 11f

            setTextColor(
                Color.parseColor("#927B6C")
            )

            setPadding(
                0,
                dp(4),
                0,
                0
            )
        }

        informationContainer.addView(dateText)

        informationRow.addView(informationContainer)

        // MUTED CRIMSON FAVORITE HEART

        if (!letter.isDraft) {

            val favoriteHeart = TextView(activity).apply {

                layoutParams = LinearLayout.LayoutParams(
                    dp(22),
                    dp(22)
                ).apply {

                    marginStart = dp(4)
                }

                text = "\u2665\uFE0E"

                textSize = 20f

                gravity = Gravity.CENTER

                includeFontPadding = false

                typeface = Typeface.DEFAULT

                setTextColor(
                    Color.parseColor("#943D46")
                )

                visibility =
                    if (letter.isFavorite) {
                        View.VISIBLE
                    } else {
                        View.INVISIBLE
                    }

                isClickable = false

                isFocusable = false

                contentDescription = "Favorite letter"
            }

            informationRow.addView(favoriteHeart)
        }

        letterCard.addView(informationRow)

        // DRAFT STATUS

        if (letter.isDraft) {

            val statusText = TextView(activity).apply {

                text = "Saved draft"

                textSize = 11f

                setTextColor(brown)

                setPadding(
                    dp(4),
                    dp(6),
                    dp(4),
                    0
                )
            }

            letterCard.addView(statusText)
        }

        // OPEN LETTER DETAILS WHEN TAPPED

        letterCard.setOnClickListener {

            if (isDeletingDrafts) {

                return@setOnClickListener
            }

            if (isSelectionMode && letter.isDraft) {

                toggleDraftSelection(letter.id)

            } else if (letter.isDraft) {

                val intent = Intent(
                    activity,
                    StationeryEditorActivity::class.java
                ).apply {

                    putExtra(
                        StationeryEditorActivity.EXTRA_DRAFT_ID,
                        letter.id
                    )
                }

                onOpenDraft(intent)

            } else {

                showLetter(letter)
            }
        }

        return letterCard
    }

    // DISPLAY LETTER DETAILS

    private fun showLetter(letter: LetterEntity) {

        if (letter.isDraft) return

        SavedLetterViewer.show(

            activity = activity,

            letter = letter,

            letterDao = letterDao
        )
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
                value * activity.resources.displayMetrics.density
                ).toInt()
    }
}