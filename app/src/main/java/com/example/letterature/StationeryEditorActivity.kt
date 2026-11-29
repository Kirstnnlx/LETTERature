package com.example.letterature

import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.*
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.inputmethod.InputMethodManager
import android.widget.*
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.doOnLayout
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt
import androidx.lifecycle.lifecycleScope
import com.example.letterature.data.local.LetterDatabase
import com.example.letterature.data.local.LetterEntity
import com.example.letterature.model.LetterMapper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID
import androidx.activity.result.contract.ActivityResultContracts
import com.example.letterature.bluetooth.BluetoothConnectionManager
import com.example.letterature.model.LetterSerializer


class StationeryEditorActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_DRAFT_ID = "extra_draft_id"

        const val EXTRA_REPLY_RECIPIENT_NAME =
            "extra_reply_recipient_name"

        const val EXTRA_REPLY_RECIPIENT_ADDRESS =
            "extra_reply_recipient_address"
    }

    private lateinit var rootLayout: LinearLayout
    private lateinit var editorWorkspace: FrameLayout
    private lateinit var stationeryCanvas: FrameLayout
    private lateinit var templateBackground: ImageView
    private lateinit var paperColorLayer: View
    private lateinit var stickerLayer: FrameLayout
    private lateinit var stickerSelectionOverlay: FrameLayout
    private var stickerSelectionOutline: View? = null
    private var selectionCorners: FloatArray? = null
    private lateinit var editorMessageInput: EditText

    private lateinit var customizationPanel: LinearLayout
    private lateinit var panelHandle: FrameLayout
    private lateinit var handleIndicator: View
    private lateinit var panelTitle: TextView
    private lateinit var toolPanelScrollView: ScrollView
    private lateinit var toolPanelContent: LinearLayout

    private lateinit var backButton: Button
    private lateinit var undoButton: ImageButton
    private lateinit var redoButton: ImageButton
    private lateinit var editorSendButton: Button

    private lateinit var paperButton: Button
    private lateinit var colorButton: Button
    private lateinit var textButton: Button
    private lateinit var stickersButton: Button
    private lateinit var saveButton: Button
    private lateinit var toolbarButtons: List<Button>

    private lateinit var fontSizeSliderContainer: LinearLayout
    private lateinit var fontSizeValue: TextView
    private lateinit var fontSizeSliderHost: FrameLayout
    private lateinit var verticalFontSlider: VerticalFontSizeSlider

    private val brown = Color.parseColor("#795548")
    private val espresso = Color.parseColor("#382B25")
    private val taupe = Color.parseColor("#D8C8BE")
    private val paperWhite = Color.parseColor("#FAF9F7")
    private val panelColor = Color.parseColor("#EAE3DA")
    private val mutedBrown = Color.parseColor("#AD9D90")

    private val referenceCanvasSize = 280
    private val referenceTextMargin = 24

    private val minimumFontSize = 10
    private val maximumFontSize = 48
    private var selectedFontSize = 18

    private enum class EditorTool {
        TEMPLATE, COLOR, TEXT, STICKERS
    }

    private enum class ColorTarget {
        PAPER, TEXT
    }

    private var selectedTool: EditorTool? = null
    private var selectedColorTarget = ColorTarget.PAPER
    private var isPanelExpanded = false
    private var selectedTemplate: String? = null

    private var paperColor: Int? = null
    private var paperTintOpacity = 40
    private var selectedTextColor = espresso
    private var textColorChosen = false

    private val presetColors = listOf(
        "#FFFFFF", "#F5E6D3", "#EBC7CD",
        "#D9E5F4", "#DCE8D4", "#E5DAF0",
        "#D8C8BE", "#F5EFC6", "#E9B8A5",
        "#AEC5D9", "#795548", "#8B4148",
        "#382B25", "#555555", "#000000"
    )

    private val colorSwatches =
        mutableMapOf<Int, TextView>()

    private var colorHexLabel: TextView? = null

    private data class TemplateCategory(
        val name: String,
        val templates: List<String>
    )

    private var templateCategories =
        emptyList<TemplateCategory>()

    private var stickerFiles = emptyList<String>()
    private var selectedSticker: ImageView? = null

    private data class StickerGeometry(
        var centerX: Float = 0.5f,
        var centerY: Float = 0.5f,
        var size: Float = 0.25f,
        var rotation: Float = 0f
    )

    private val stickerGeometry = linkedMapOf<ImageView, StickerGeometry>()

    private var stickerDeleteHandle: ImageView? = null
    private var stickerRotateHandle: ImageView? = null
    private var stickerResizeHandle: ImageView? = null

    private enum class StickerHandleType {
        DELETE,
        ROTATE,
        RESIZE
    }

    private val templateCards =
        mutableMapOf<String, FrameLayout>()

    private var handleStartY = 0f
    private var handleStartHeight = 0
    private var isDraggingHandle = false

    // FONT COLLECTION

    private data class FontOption(
        val id: String,
        val name: String,
        val face: Typeface
    )

    private var fontOptions = emptyList<FontOption>()
    private var selectedFontId = ""

    private val fontCards =
        mutableMapOf<String, TextView>()

    private var boldText = false
    private var italicText = false
    private var underlineText = false
    private var textAlignmentIndex = 1

    private val editorHistory = EditorHistory(50)
    private var isRestoringHistory = false
    private var isHistoryInitialized = false

    // Draft management
    private var currentDraftId: String? = null
    private var draftCreatedAt: Long = System.currentTimeMillis()
    private var isSavingDraft = false

    // Reply management
    private var replyRecipientName: String? = null
    private var replyRecipientAddress: String? = null

    private val bluetoothRadarLauncher =
        registerForActivityResult(
            ActivityResultContracts.StartActivityForResult()
        ) { result ->

            if (result.resultCode == RESULT_OK) {

                val recipientName =
                    result.data?.getStringExtra(
                        BluetoothRadarActivity.EXTRA_RECIPIENT_NAME
                    )

                val recipientAddress =
                    result.data?.getStringExtra(
                        BluetoothRadarActivity.EXTRA_RECIPIENT_ADDRESS
                    )

                if (
                    !recipientName.isNullOrBlank() &&
                    !recipientAddress.isNullOrBlank()
                ) {


                    val intendedAddress = replyRecipientAddress

// Prevent replies from being accidentally
// addressed to another Bluetooth device.

                    if (
                        !intendedAddress.isNullOrBlank() &&
                        !intendedAddress.equals(
                            recipientAddress,
                            ignoreCase = true
                        )
                    ) {

                        Toast.makeText(
                            this,
                            "Please reconnect to the original sender.",
                            Toast.LENGTH_LONG
                        ).show()

                    } else {

                        val displayName =
                            if (!intendedAddress.isNullOrBlank()) {
                                replyRecipientName ?: recipientName
                            } else {
                                recipientName
                            }

                        openLetterPreview(
                            displayName,
                            recipientAddress
                        )
                    }


                } else {

                    Toast.makeText(
                        this,
                        "Unable to identify the recipient.",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }

    private val letterPreviewLauncher =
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

    private val formattingButtons =
        mutableMapOf<Int, ImageButton>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge()
        setContentView(R.layout.activity_stationery_editor)

        androidx.core.view.WindowInsetsControllerCompat(
            window,
            window.decorView
        ).apply {
            isAppearanceLightStatusBars = true
            isAppearanceLightNavigationBars = true
        }

        initializeViews()
        setupWindowInsets()
        setupCanvas()
        setupFontSizeSlider()
        setupListeners()
        setupPanelHandle()

        loadTemplateCategories()
        loadStickerFiles()
        loadCustomFonts()
        applyPaperAppearance()

        val defaultFont = fontOptions.firstOrNull {
            it.id == "builtin/classic"
        } ?: fontOptions.first()

        applySelectedFont(defaultFont)

        closePanel()
        rootLayout.requestFocus()

        initializeEditorHistory()
        setupTextHistory()

        // Read recipient information when composing a reply.

        replyRecipientName = intent.getStringExtra(
            EXTRA_REPLY_RECIPIENT_NAME
        )?.takeIf { it.isNotBlank() }

        replyRecipientAddress = intent.getStringExtra(
            EXTRA_REPLY_RECIPIENT_ADDRESS
        )?.takeIf { it.isNotBlank() }

        val draftId = intent.getStringExtra(EXTRA_DRAFT_ID)

        if (!draftId.isNullOrBlank()) {
            loadSavedDraft(draftId)
        }
    }

    private fun captureEditorState(): EditorState {

        return EditorState(
            message = editorMessageInput.text.toString(),
            template = selectedTemplate,
            paperColor = paperColor,
            paperTintOpacity = paperTintOpacity,
            textColor = selectedTextColor,
            textColorChosen = textColorChosen,
            fontId = selectedFontId,
            fontSize = selectedFontSize,
            bold = boldText,
            italic = italicText,
            underline = underlineText,
            alignment = textAlignmentIndex,

            stickers = stickerGeometry.map { (sticker, geometry) ->

                StickerState(
                    filename = sticker.tag as String,
                    centerX = geometry.centerX,
                    centerY = geometry.centerY,
                    size = geometry.size,
                    rotation = geometry.rotation
                )
            }
        )
    }

    private fun loadSavedDraft(draftId: String) {

        saveButton.isEnabled = false
        editorSendButton.isEnabled = false
        editorMessageInput.isEnabled = false

        paperButton.isEnabled = false
        colorButton.isEnabled = false
        textButton.isEnabled = false
        stickersButton.isEnabled = false

        lifecycleScope.launch {

            try {

                val draft = withContext(Dispatchers.IO) {

                    LetterDatabase
                        .getDatabase(this@StationeryEditorActivity)
                        .letterDao()
                        .getLetterById(draftId)
                }

                if (draft == null || !draft.isDraft) {

                    Toast.makeText(
                        this@StationeryEditorActivity,
                        "Draft not found.",
                        Toast.LENGTH_SHORT
                    ).show()

                    finish()

                    return@launch
                }

                val savedState = EditorState(

                    message = draft.message,

                    template = draft.stationeryId.takeUnless {
                        it == "blank" || it.isBlank()
                    },

                    paperColor = draft.paperColor,

                    paperTintOpacity = draft.paperTintOpacity,

                    textColor = draft.textColor,

                    textColorChosen = draft.textColorChosen,

                    fontId = draft.fontId,

                    fontSize = draft.fontSize,

                    bold = draft.bold,

                    italic = draft.italic,

                    underline = draft.underline,

                    alignment = draft.alignment,

                    stickers = LetterSerializer.stickersFromJson(
                        org.json.JSONArray(draft.stickersJson)
                    )
                )

                // Preserve the original draft identity.

                currentDraftId = draft.id
                draftCreatedAt = draft.createdAt

                // Restore all saved customizations.

                restoreEditorState(savedState)

                // Start a fresh Undo/Redo history.

                initializeEditorHistory()

                closePanel()
                rootLayout.requestFocus()

            } catch (e: Exception) {

                Toast.makeText(
                    this@StationeryEditorActivity,
                    "Unable to open draft.",
                    Toast.LENGTH_LONG
                ).show()

                finish()

            } finally {

                saveButton.isEnabled = true
                editorSendButton.isEnabled = true
                editorMessageInput.isEnabled = true

                paperButton.isEnabled = true
                colorButton.isEnabled = true
                textButton.isEnabled = true
                stickersButton.isEnabled = true
            }
        }
    }

    private fun saveDraft() {

        if (isSavingDraft) return

        val state = captureEditorState()

        val draftId = currentDraftId
            ?: UUID.randomUUID().toString()

        isSavingDraft = true
        saveButton.isEnabled = false

        lifecycleScope.launch {

            try {

                val letter = LetterMapper.fromEditorState(
                    state = state,
                    senderName = "",
                    recipientName = "",
                    id = draftId,
                    createdAt = draftCreatedAt
                )

                val entity = LetterEntity(
                    id = letter.id,
                    senderName = letter.senderName,
                    recipientName = letter.recipientName,
                    message = letter.message,
                    stationeryId = letter.stationeryId,
                    createdAt = letter.createdAt,

                    isReceived = false,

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

                    isDraft = true,
                    isFavorite = false,
                    stickersJson = LetterSerializer
                        .stickersToJson(letter.stickers)
                        .toString()
                )

                withContext(Dispatchers.IO) {

                    LetterDatabase
                        .getDatabase(this@StationeryEditorActivity)
                        .letterDao()
                        .insertLetter(entity)
                }

                currentDraftId = draftId

                Toast.makeText(
                    this@StationeryEditorActivity,
                    "Draft saved successfully.",
                    Toast.LENGTH_SHORT
                ).show()

            } catch (e: Exception) {

                Toast.makeText(
                    this@StationeryEditorActivity,
                    "Unable to save draft: ${e.message}",
                    Toast.LENGTH_LONG
                ).show()

            } finally {

                isSavingDraft = false
                saveButton.isEnabled = true
            }
        }
    }


    private fun openBluetoothRadar() {

        if (isSavingDraft) return

        val state = captureEditorState()

        if (state.message.isBlank()) {

            Toast.makeText(
                this,
                "Write something before sending your note",
                Toast.LENGTH_SHORT
            ).show()

            return
        }

        hideKeyboard()

        closePanel()

        val intendedName = replyRecipientName
        val intendedAddress = replyRecipientAddress

        // Reply directly if the original sender
        // is still connected.

        if (
            !intendedName.isNullOrBlank() &&
            !intendedAddress.isNullOrBlank() &&
            BluetoothConnectionManager
                .getInstance(applicationContext)
                .getConnectedDeviceAddress() == intendedAddress
        ) {

            openLetterPreview(
                recipientName = intendedName,
                recipientAddress = intendedAddress
            )

            return
        }

        // Otherwise, open Bluetooth radar.

        val intent = Intent(
            this,
            BluetoothRadarActivity::class.java
        )

        bluetoothRadarLauncher.launch(intent)
    }


    private fun openLetterPreview(
        recipientName: String,
        recipientAddress: String
    ) {

        val state = captureEditorState()

        if (state.message.isBlank()) {

            Toast.makeText(
                this,
                "Write something before sending your note",
                Toast.LENGTH_SHORT
            ).show()

            return
        }

        val intent = Intent(
            this,
            LetterPreviewActivity::class.java
        ).apply {

            putExtra(
                LetterPreviewActivity.EXTRA_EDITOR_STATE,
                state
            )

            putExtra(
                LetterPreviewActivity.EXTRA_CANVAS_SIZE,
                stationeryCanvas.width
            )

            putExtra(
                "extra_draft_id",
                currentDraftId
            )

            putExtra(
                "extra_draft_created_at",
                draftCreatedAt
            )

            putExtra(
                BluetoothRadarActivity.EXTRA_RECIPIENT_NAME,
                recipientName
            )

            putExtra(
                BluetoothRadarActivity.EXTRA_RECIPIENT_ADDRESS,
                recipientAddress
            )
        }

        letterPreviewLauncher.launch(intent)
    }

    private fun initializeEditorHistory() {
        editorHistory.initialize(captureEditorState())
        isHistoryInitialized = true
        updateHistoryButtons()
    }

    private fun recordEditorState() {
        if (!isHistoryInitialized || isRestoringHistory) {
            return
        }

        editorHistory.record(captureEditorState())
        updateHistoryButtons()
    }

    private fun updateHistoryButtons() {

        val canUndo = editorHistory.canUndo()
        val canRedo = editorHistory.canRedo()

        undoButton.isEnabled = canUndo
        redoButton.isEnabled = canRedo

        undoButton.alpha = if (canUndo) 1f else 0.4f
        redoButton.alpha = if (canRedo) 1f else 0.4f

        undoButton.setColorFilter(
            if (canUndo) brown else Color.GRAY
        )

        redoButton.setColorFilter(
            if (canRedo) brown else Color.GRAY
        )
    }

    private fun setupTextHistory() {

        editorMessageInput.addTextChangedListener(
            object : TextWatcher {

                override fun beforeTextChanged(
                    s: CharSequence?,
                    start: Int,
                    count: Int,
                    after: Int
                ) {}

                override fun onTextChanged(
                    s: CharSequence?,
                    start: Int,
                    before: Int,
                    count: Int
                ) {}

                override fun afterTextChanged(
                    s: Editable?
                ) {
                    recordEditorState()
                }
            }
        )
    }

    private fun restoreStickers(stickers: List<StickerState>) {

        selectSticker(null)

        stickerLayer.removeAllViews()
        stickerGeometry.clear()

        stickers.forEach { state ->

            val bitmap = loadStickerBitmap(
                state.filename,
                dp(320)
            ) ?: return@forEach

            val geometry = StickerGeometry(
                centerX = state.centerX,
                centerY = state.centerY,
                size = state.size,
                rotation = state.rotation
            )

            val sticker = ImageView(this).apply {

                setImageBitmap(bitmap)

                scaleType = ImageView.ScaleType.FIT_CENTER

                layoutParams = FrameLayout.LayoutParams(
                    1, 1,
                    Gravity.TOP or Gravity.LEFT
                )

                tag = state.filename

                contentDescription =
                    "Sticker ${state.filename.substringBeforeLast(".")}"
            }

            stickerGeometry[sticker] = geometry

            stickerLayer.addView(sticker)

            applyStickerGeometry(sticker, geometry)

            makeStickerDraggable(sticker)
        }
    }

    private fun restoreEditorState(state: EditorState) {

        isRestoringHistory = true

        try {
            paperColor = state.paperColor
            paperTintOpacity = state.paperTintOpacity
            selectedTextColor = state.textColor
            textColorChosen = state.textColorChosen

            if (selectedTemplate != state.template) {
                val template = state.template

                if (template == null) {
                    applyBlankTemplate()
                } else {
                    applyTemplate(template)
                }
            }

            selectedFontId = state.fontId
            boldText = state.bold
            italicText = state.italic
            underlineText = state.underline
            textAlignmentIndex = state.alignment

            if (editorMessageInput.text.toString() != state.message) {
                editorMessageInput.setText(state.message)

                editorMessageInput.setSelection(
                    editorMessageInput.text.length
                )
            }

            editorMessageInput.setTextColor(selectedTextColor)

            applyFontSize(state.fontSize)
            applyTextFormatting()
            applyPaperAppearance()
            restoreStickers(state.stickers)

            updateTemplateSelection()
            updateFontCardSelection()
            updateFormattingButtons()
            updateColorSwatchSelection()

            if (selectedTool == EditorTool.COLOR) {
                showColorPanel()
            }

        } finally {
            isRestoringHistory = false
            updateHistoryButtons()
        }
    }



    // INITIALIZE VIEWS

    private fun initializeViews() {
        rootLayout = findViewById(R.id.main)
        editorWorkspace = findViewById(R.id.editorWorkspace)
        stationeryCanvas = findViewById(R.id.stationeryCanvas)
        templateBackground = findViewById(R.id.templateBackground)
        paperColorLayer = findViewById(R.id.paperColorLayer)
        stickerLayer = findViewById(R.id.stickerLayer)
        stickerSelectionOverlay = findViewById(R.id.stickerSelectionOverlay)
        editorMessageInput = findViewById(R.id.editorMessageInput)

        customizationPanel = findViewById(R.id.customizationPanel)
        panelHandle = findViewById(R.id.panelHandle)
        handleIndicator = findViewById(R.id.handleIndicator)
        panelTitle = findViewById(R.id.panelTitle)
        toolPanelScrollView = findViewById(R.id.toolPanelScrollView)
        toolPanelContent = findViewById(R.id.toolPanelContent)

        backButton = findViewById(R.id.backButton)
        undoButton = findViewById(R.id.undoButton)
        redoButton = findViewById(R.id.redoButton)
        editorSendButton = findViewById(R.id.editorSendButton)

        paperButton = findViewById(R.id.paperButton)
        colorButton = findViewById(R.id.colorButton)
        textButton = findViewById(R.id.textButton)
        stickersButton = findViewById(R.id.stickersButton)
        saveButton = findViewById(R.id.saveButton)

        fontSizeSliderContainer =
            findViewById(R.id.fontSizeSliderContainer)

        fontSizeValue =
            findViewById(R.id.fontSizeValue)

        fontSizeSliderHost =
            findViewById(R.id.fontSizeSliderHost)

        toolbarButtons = listOf(
            paperButton,
            colorButton,
            textButton,
            stickersButton,
            saveButton
        )

        undoButton.isEnabled = false
        redoButton.isEnabled = false
        editorSendButton.isEnabled = true
        styleEditorTopButtons()

        editorMessageInput.setTextColor(selectedTextColor)

        templateBackground.scaleType =
            ImageView.ScaleType.FIT_CENTER

        customizationPanel.setBackgroundResource(
            R.drawable.bg_editor_panel
        )

        handleIndicator.background =
            roundedBackground(
                Color.parseColor("#C8B6A6"),
                4
            )
    }

    private fun styleEditorTopButtons() {

        val burgundy = Color.parseColor("#943D46")
        val ivory = Color.parseColor("#FFFCF7")

        backButton.backgroundTintList = null
        editorSendButton.backgroundTintList = null

        backButton.background = roundedBackground(
            ivory,
            12,
            Color.parseColor("#DFD1C5")
        )

        editorSendButton.background = roundedBackground(
            burgundy,
            12
        )

        backButton.setTextColor(burgundy)
        editorSendButton.setTextColor(ivory)

        setEditorButtonIcon(
            backButton,
            "Back",
            R.drawable.ic_arrow_left,
            burgundy
        )

        setEditorButtonIcon(
            editorSendButton,
            "Send",
            R.drawable.ic_preview_send,
            ivory
        )
    }

    private fun setEditorButtonIcon(
        button: Button,
        label: String,
        iconRes: Int,
        color: Int
    ) {

        val icon = androidx.core.content.ContextCompat
            .getDrawable(this, iconRes)
            ?.mutate() ?: return

        val iconSize = dp(16)
        val gap = dp(6)

        icon.setTint(color)
        icon.setBounds(0, 0, iconSize, iconSize)

        button.text = label
        button.gravity = Gravity.CENTER_VERTICAL or Gravity.START
        button.includeFontPadding = false
        button.setSingleLine(true)

        button.compoundDrawablePadding = gap

        button.setCompoundDrawablesRelative(
            icon, null, null, null
        )

        button.post {

            val textWidth =
                button.paint.measureText(label).roundToInt()

            val contentWidth =
                iconSize + gap + textWidth

            val padding =
                ((button.width - contentWidth) / 2)
                    .coerceAtLeast(0)

            button.setPaddingRelative(
                padding, 0, padding, 0
            )
        }
    }

    // WINDOW INSETS

    private fun setupWindowInsets() {
        ViewCompat.setOnApplyWindowInsetsListener(
            rootLayout
        ) { view, insets ->

            val bars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars()
            )

            val keyboard = insets.getInsets(
                WindowInsetsCompat.Type.ime()
            )

            view.setPadding(
                bars.left,
                bars.top,
                bars.right,
                maxOf(bars.bottom, keyboard.bottom)
            )

            if (
                insets.isVisible(
                    WindowInsetsCompat.Type.ime()
                ) &&
                editorMessageInput.hasFocus() &&
                customizationPanel.visibility == View.VISIBLE
            ) {
                closePanel()
            }

            insets
        }
    }

    // RESPONSIVE CANVAS

    private fun setupCanvas() {
        editorWorkspace.doOnLayout {
            resizeCanvas()
        }

        // Reproject sticker geometry whenever the actual paper is laid out.
        stickerLayer.addOnLayoutChangeListener { _, l, t, r, b, ol, ot, oright, ob ->
            if (r - l != oright - ol || b - t != ob - ot) {
                stickerGeometry.forEach { (sticker, geometry) ->
                    applyStickerGeometry(sticker, geometry)
                }
            }
        }

        // The paper can move even when its size stays the same.
        // Pre-draw runs after layout, so controls always use current coordinates.
        editorWorkspace.viewTreeObserver.addOnPreDrawListener {
            updateStickerHandles()
            true
        }

        editorWorkspace.addOnLayoutChangeListener {
                _, left, top, right, bottom,
                oldLeft, oldTop, oldRight, oldBottom ->

            if (
                right - left != oldRight - oldLeft ||
                bottom - top != oldBottom - oldTop
            ) {
                resizeCanvas()
            }
        }
    }


    private fun resizeCanvas() {

        val reservedWidth =
            if (
                fontSizeSliderContainer.visibility ==
                View.VISIBLE
            ) {
                dp(48)
            } else {
                0
            }

        val availableWidth =
            editorWorkspace.width -
                    editorWorkspace.paddingLeft -
                    editorWorkspace.paddingRight -
                    reservedWidth

        val availableHeight =
            editorWorkspace.height -
                    editorWorkspace.paddingTop -
                    editorWorkspace.paddingBottom

        val size = minOf(
            availableWidth,
            availableHeight
        ).coerceAtLeast(1)

        val leftMargin = reservedWidth +
                ((availableWidth - size) / 2)
                    .coerceAtLeast(0)

        val params =
            stationeryCanvas.layoutParams
                    as FrameLayout.LayoutParams

        if (
            params.width != size ||
            params.height != size ||
            params.leftMargin != leftMargin ||
            params.gravity !=
            (Gravity.LEFT or Gravity.CENTER_VERTICAL)
        ) {

            params.width = size
            params.height = size

            params.gravity =
                Gravity.LEFT or Gravity.CENTER_VERTICAL

            params.leftMargin = leftMargin
            params.rightMargin = 0

            stationeryCanvas.layoutParams = params
        }

        // Preserve text proportions when the canvas resizes.

        updateCanvasTextScale(size)
    }


    // INSTAGRAM-STYLE FONT SIZE SLIDER

    private fun setupFontSizeSlider() {
        verticalFontSlider = VerticalFontSizeSlider()

        fontSizeSliderHost.removeAllViews()

        fontSizeSliderHost.addView(
            verticalFontSlider,
            FrameLayout.LayoutParams(-1, -1)
        )

        applyFontSize(selectedFontSize)

        fontSizeSliderContainer.visibility = View.GONE
    }


    private fun updateCanvasTextScale(
        canvasSize: Int = stationeryCanvas.width
    ) {

        if (canvasSize <= 0) return

        val referenceSize = dp(referenceCanvasSize)

        val scale =
            canvasSize.toFloat() / referenceSize.toFloat()

        val baseTextSize = TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_SP,
            selectedFontSize.toFloat(),
            resources.displayMetrics
        )

        // Scale the text proportionally to the canvas.

        editorMessageInput.setTextSize(
            TypedValue.COMPLEX_UNIT_PX,
            baseTextSize * scale
        )

        // Scale the message margins proportionally.

        val scaledMargin =
            (dp(referenceTextMargin) * scale).roundToInt()

        val params =
            editorMessageInput.layoutParams
                    as FrameLayout.LayoutParams

        if (
            params.leftMargin != scaledMargin ||
            params.topMargin != scaledMargin ||
            params.rightMargin != scaledMargin ||
            params.bottomMargin != scaledMargin
        ) {

            params.setMargins(
                scaledMargin,
                scaledMargin,
                scaledMargin,
                scaledMargin
            )

            editorMessageInput.layoutParams = params
        }
    }



    private fun applyFontSize(size: Int) {

        selectedFontSize = size.coerceIn(
            minimumFontSize,
            maximumFontSize
        )

        val canvasSize =
            stationeryCanvas.width.takeIf { it > 0 }
                ?: dp(referenceCanvasSize)

        updateCanvasTextScale(canvasSize)

        fontSizeValue.text = selectedFontSize.toString()

        verticalFontSlider.contentDescription =
            "Font size $selectedFontSize"

        verticalFontSlider.invalidate()
    }


    private fun updateFontSliderVisibility() {
        fontSizeSliderContainer.visibility =
            if (
                selectedTool == EditorTool.TEXT &&
                customizationPanel.visibility == View.VISIBLE
            ) {
                View.VISIBLE
            } else {
                View.GONE
            }

        editorWorkspace.post {
            resizeCanvas()
        }
    }

    private inner class VerticalFontSizeSlider :
        View(this@StationeryEditorActivity) {

        private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        private var dragging = false

        init {
            isClickable = true
            isFocusable = true
        }

        private fun trackTop() = dp(14).toFloat()

        private fun trackBottom() =
            (height - dp(14)).toFloat()
                .coerceAtLeast(trackTop() + 1f)

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)

            if (height < dp(30)) return

            val cx = width / 2f
            val top = trackTop()
            val bottom = trackBottom()

            val track = Path().apply {
                moveTo(cx - dp(5), top)
                lineTo(cx + dp(5), top)
                lineTo(cx + dp(1), bottom)
                lineTo(cx - dp(1), bottom)
                close()
            }

            paint.style = Paint.Style.FILL
            paint.color = taupe

            canvas.drawPath(track, paint)

            val fraction =
                (selectedFontSize - minimumFontSize)
                    .toFloat() /
                        (maximumFontSize - minimumFontSize)

            val thumbY =
                bottom - fraction * (bottom - top)

            val radius =
                dp(if (dragging) 12 else 10).toFloat()

            paint.color = Color.parseColor("#22795548")

            canvas.drawCircle(
                cx,
                thumbY + dp(2),
                radius + dp(1),
                paint
            )

            paint.color = Color.WHITE

            canvas.drawCircle(
                cx, thumbY, radius + dp(2), paint
            )

            paint.color = Color.parseColor("#943D46")

            canvas.drawCircle(
                cx, thumbY, radius, paint
            )
        }

        private fun updateFromTouch(y: Float) {
            val top = trackTop()
            val bottom = trackBottom()

            val fraction =
                (1f - (y - top) / (bottom - top))
                    .coerceIn(0f, 1f)

            applyFontSize(
                (
                        minimumFontSize +
                                fraction *
                                (maximumFontSize - minimumFontSize)
                        ).roundToInt()
            )
        }

        override fun onTouchEvent(
            event: MotionEvent
        ): Boolean {

            if (height < dp(30)) return false

            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    dragging = true

                    parent.requestDisallowInterceptTouchEvent(
                        true
                    )

                    updateFromTouch(event.y)
                    invalidate()

                    return true
                }


                MotionEvent.ACTION_MOVE -> {
                    updateFromTouch(event.y)
                    return true
                }

                MotionEvent.ACTION_UP -> {
                    updateFromTouch(event.y)
                    dragging = false

                    parent.requestDisallowInterceptTouchEvent(
                        false
                    )

                    invalidate()
                    performClick()
                    recordEditorState()

                    return true
                }

                MotionEvent.ACTION_CANCEL -> {
                    dragging = false

                    parent.requestDisallowInterceptTouchEvent(
                        false
                    )

                    invalidate()
                    recordEditorState()

                    return true
                }
            }

            return super.onTouchEvent(event)
        }


        override fun performClick(): Boolean {
            super.performClick()
            return true
        }
    }

    // BUTTON LISTENERS

    private fun setupListeners() {

        editorMessageInput.setOnTouchListener { _, event ->

            if (event.actionMasked == MotionEvent.ACTION_DOWN) {
                selectSticker(null)
            }

            false
        }

        stickerLayer.isClickable = false

        stationeryCanvas.setOnClickListener {
            selectSticker(null)
        }
        editorWorkspace.setOnClickListener {
            selectSticker(null)
        }

        editorSendButton.setOnClickListener {
            selectSticker(null)
            openBluetoothRadar()
        }

        undoButton.setOnClickListener {
            editorHistory.undo()?.let { state ->
                restoreEditorState(state)
            }
        }

        redoButton.setOnClickListener {
            editorHistory.redo()?.let { state ->
                restoreEditorState(state)
            }
        }

        backButton.setOnClickListener {
            finish()
        }

        paperButton.setOnClickListener {
            toggleTool(EditorTool.TEMPLATE)
        }

        colorButton.setOnClickListener {
            toggleTool(EditorTool.COLOR)
        }

        textButton.setOnClickListener {
            toggleTool(EditorTool.TEXT)
        }

        stickersButton.setOnClickListener {
            toggleTool(EditorTool.STICKERS)
        }

        saveButton.setOnClickListener {
            selectSticker(null)
            closePanel()
            saveDraft()
        }
    }

    // CUSTOMIZATION PANEL

    private fun toggleTool(tool: EditorTool) {
        if (
            selectedTool == tool &&
            customizationPanel.visibility == View.VISIBLE
        ) {
            closePanel()
            return
        }

        hideKeyboard()

        rootLayout.post {
            openPanel(tool)
        }
    }

    private fun openPanel(tool: EditorTool) {
        selectedTool = tool
        isPanelExpanded = false

        customizationPanel.visibility = View.VISIBLE

        showToolPanel(tool)
        setPanelHeight(getDefaultPanelHeight())
        highlightSelectedTool()
        updateFontSliderVisibility()
    }

    private fun closePanel() {
        selectedTool = null
        isPanelExpanded = false

        customizationPanel.visibility = View.GONE

        highlightSelectedTool()
        updateFontSliderVisibility()
    }

    private fun hideKeyboard() {
        val manager =
            getSystemService(INPUT_METHOD_SERVICE)
                    as InputMethodManager

        manager.hideSoftInputFromWindow(
            editorMessageInput.windowToken,
            0
        )

        editorMessageInput.clearFocus()
        rootLayout.requestFocus()
    }

    private fun getUsableHeight(): Int {
        return (
                rootLayout.height -
                        rootLayout.paddingTop -
                        rootLayout.paddingBottom -
                        dp(141)
                ).coerceAtLeast(1)
    }

    private fun getDefaultPanelHeight(): Int {
        val preferredHeight = when (selectedTool) {
            EditorTool.TEMPLATE ->
                getThumbnailSize() * 2 + dp(108)

            EditorTool.COLOR -> dp(340)

            EditorTool.TEXT -> dp(210)

            else -> dp(220)
        }

        return minOf(
            preferredHeight,
            (getUsableHeight() * 0.48f).toInt()
        ).coerceAtLeast(1)
    }

    private fun getExpandedPanelHeight(): Int {
        return (getUsableHeight() * 0.70f)
            .toInt()
            .coerceAtLeast(1)
    }

    private fun setPanelHeight(height: Int) {
        val params = customizationPanel.layoutParams

        params.height = height.coerceAtLeast(1)

        customizationPanel.layoutParams = params
    }

    private fun setupPanelHandle() {
        panelHandle.setOnClickListener {
            if (isPanelExpanded) {
                isPanelExpanded = false
                setPanelHeight(getDefaultPanelHeight())
            } else {
                closePanel()
            }
        }

        panelHandle.setOnTouchListener { view, event ->

            when (event.actionMasked) {

                MotionEvent.ACTION_DOWN -> {
                    handleStartY = event.rawY

                    handleStartHeight =
                        customizationPanel.height

                    isDraggingHandle = false

                    view.parent.requestDisallowInterceptTouchEvent(
                        true
                    )

                    true
                }

                MotionEvent.ACTION_MOVE -> {
                    val movement =
                        handleStartY - event.rawY

                    if (abs(movement) > dp(8)) {
                        isDraggingHandle = true
                    }

                    if (isDraggingHandle) {
                        setPanelHeight(
                            (
                                    handleStartHeight +
                                            movement.toInt()
                                    ).coerceIn(
                                    1,
                                    getExpandedPanelHeight()
                                )
                        )
                    }

                    true
                }

                MotionEvent.ACTION_UP -> {
                    view.parent.requestDisallowInterceptTouchEvent(
                        false
                    )

                    val movement =
                        handleStartY - event.rawY

                    when {
                        !isDraggingHandle ->
                            view.performClick()

                        movement > dp(40) -> {
                            isPanelExpanded = true

                            setPanelHeight(
                                getExpandedPanelHeight()
                            )
                        }

                        movement < -dp(40) -> {
                            if (isPanelExpanded) {
                                isPanelExpanded = false

                                setPanelHeight(
                                    getDefaultPanelHeight()
                                )
                            } else {
                                closePanel()
                            }
                        }

                        else -> {
                            setPanelHeight(
                                if (isPanelExpanded) {
                                    getExpandedPanelHeight()
                                } else {
                                    getDefaultPanelHeight()
                                }
                            )
                        }
                    }

                    true
                }

                MotionEvent.ACTION_CANCEL -> {
                    view.parent.requestDisallowInterceptTouchEvent(
                        false
                    )

                    setPanelHeight(
                        if (isPanelExpanded) {
                            getExpandedPanelHeight()
                        } else {
                            getDefaultPanelHeight()
                        }
                    )

                    true
                }

                else -> false
            }
        }
    }

    private fun showToolPanel(tool: EditorTool) {
        toolPanelContent.removeAllViews()

        templateCards.clear()
        colorSwatches.clear()
        fontCards.clear()
        formattingButtons.clear()

        when (tool) {
            EditorTool.TEMPLATE -> {
                panelTitle.text = "Choose a Template"
                showTemplateGallery()
            }

            EditorTool.COLOR -> {
                panelTitle.text = "Customize Colors"
                showColorPanel()
            }

            EditorTool.TEXT -> {
                panelTitle.text = "Format Text"
                showTextPanel()
            }

            EditorTool.STICKERS -> {
                panelTitle.text = "Choose Stickers"
                showStickerGallery()
            }
        }

        toolPanelScrollView.post {
            toolPanelScrollView.scrollTo(0, 0)
        }
    }

    // 5 BUILT-IN AND 15 CUSTOM FONTS

    private fun loadCustomFonts() {

        val builtInFonts = listOf(
            FontOption(
                id = "builtin/classic",
                name = "Classic",
                face = Typeface.create(
                    "serif",
                    Typeface.NORMAL
                )
            ),

            FontOption(
                id = "builtin/modern",
                name = "Modern",
                face = Typeface.create(
                    "sans-serif",
                    Typeface.NORMAL
                )
            ),

            FontOption(
                id = "builtin/typewriter",
                name = "Typewriter",
                face = Typeface.create(
                    "monospace",
                    Typeface.NORMAL
                )
            ),

            FontOption(
                id = "builtin/poster",
                name = "Poster",
                face = Typeface.create(
                    "sans-serif-black",
                    Typeface.NORMAL
                )
            ),

            FontOption(
                id = "builtin/minimal",
                name = "Minimal",
                face = Typeface.create(
                    "sans-serif-light",
                    Typeface.NORMAL
                )
            )
        )

        val files = try {
            assets.list("fonts").orEmpty()
        } catch (e: Exception) {
            emptyArray<String>()
        }

        val customFonts = files.filter {
            it.endsWith(".ttf", true) ||
                    it.endsWith(".otf", true)
        }.sortedBy {
            it.lowercase(Locale.ROOT)
        }.mapNotNull { file ->

            try {
                val name = file.substringBeforeLast('.')
                    .replace(
                        Regex("([A-Z])([A-Z][a-z])"),
                        "$1 $2"
                    )
                    .replace(
                        Regex("([a-z0-9])([A-Z])"),
                        "$1 $2"
                    )
                    .replace('_', ' ')
                    .replace('-', ' ')

                FontOption(
                    id = "fonts/$file",
                    name = name,
                    face = Typeface.createFromAsset(
                        assets,
                        "fonts/$file"
                    )
                )

            } catch (e: Exception) {

                android.util.Log.w(
                    "LETTERature",
                    "Unable to load font: $file",
                    e
                )

                null
            }
        }

        fontOptions = builtInFonts + customFonts

        if (customFonts.isEmpty()) {
            Toast.makeText(
                this,
                "Using built-in fonts.",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    // INSTAGRAM-STYLE TEXT PANEL

    private fun showTextPanel() {
        fontCards.clear()
        formattingButtons.clear()

        val fontScrollView =
            HorizontalScrollView(this).apply {

                isHorizontalScrollBarEnabled = false
                isFillViewport = false
                overScrollMode = View.OVER_SCROLL_NEVER
                clipToPadding = false

                layoutParams =
                    LinearLayout.LayoutParams(-1, -2)
            }

        val fontRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL

            layoutParams =
                FrameLayout.LayoutParams(-2, -2)

            setPadding(
                0, dp(4), 0, dp(4)
            )
        }

        fontOptions.forEach { font ->

            val fontCard = TextView(this).apply {

                val sample = "Aa\n${font.name}"

                val content = android.text.SpannableString(sample)

                content.setSpan(
                    android.text.style.RelativeSizeSpan(2.2f),
                    0,
                    2,
                    android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
                )

                text = content
                textSize = 11f
                typeface = font.face

                gravity = Gravity.CENTER
                includeFontPadding = true
                maxLines = 2

                setPadding(dp(8), dp(4), dp(8), dp(4))

                layoutParams = LinearLayout.LayoutParams(
                    dp(88), dp(70)
                ).apply {
                    marginEnd = dp(8)
                }

                isClickable = true
                isFocusable = true

                contentDescription = "${font.name} font"

                setOnClickListener {

                    applySelectedFont(font)
                    updateFontCardSelection()

                    scrollToSelectedFont(
                        fontScrollView,
                        fontRow
                    )
                }
            }

            fontCards[font.id] = fontCard
            fontRow.addView(fontCard)
        }

        fontScrollView.addView(fontRow)
        toolPanelContent.addView(fontScrollView)

        addTextFormattingToolbar()

        updateFontCardSelection()
        updateFormattingButtons()

        fontScrollView.doOnLayout {
            scrollToSelectedFont(
                fontScrollView,
                fontRow
            )
        }
    }

    private fun applySelectedFont(font: FontOption) {
        selectedFontId = font.id

        if (!supportsBold()) {
            boldText = false
        }

        if (!supportsItalic()) {
            italicText = false
        }

        applyTextFormatting()
        updateFormattingButtons()
        recordEditorState()
    }

    private fun supportsBold(): Boolean {
        return selectedFontId in setOf(
            "builtin/classic",
            "builtin/modern",
            "builtin/minimal"
        )
    }

    private fun supportsItalic(): Boolean {
        return true
    }
    // BOLD, ITALIC, UNDERLINE AND ALIGNMENT

    private fun applyTextFormatting() {
        val baseFont = fontOptions.firstOrNull {
            it.id == selectedFontId
        }?.face ?: Typeface.SERIF

        val useBold = boldText && supportsBold()
        val useItalic = italicText && supportsItalic()

        val style = when {
            useBold && useItalic -> Typeface.BOLD_ITALIC
            useBold -> Typeface.BOLD
            useItalic -> Typeface.ITALIC
            else -> Typeface.NORMAL
        }

        editorMessageInput.setTypeface(baseFont, style)

        editorMessageInput.paintFlags = if (underlineText) {
            editorMessageInput.paintFlags or
                    Paint.UNDERLINE_TEXT_FLAG
        } else {
            editorMessageInput.paintFlags and
                    Paint.UNDERLINE_TEXT_FLAG.inv()
        }

        val alignment = when (textAlignmentIndex) {
            0 -> Gravity.LEFT
            2 -> Gravity.RIGHT
            else -> Gravity.CENTER_HORIZONTAL
        }

        editorMessageInput.gravity =
            alignment or Gravity.CENTER_VERTICAL

        editorMessageInput.requestLayout()
        editorMessageInput.invalidate()
    }

    private fun updateFontCardSelection() {

        val burgundy = Color.parseColor("#943D46")
        val rose = Color.parseColor("#EBDCDD")
        val cream = Color.parseColor("#F7F2EB")
        val border = Color.parseColor("#DFD1C5")

        fontCards.forEach { (id, card) ->

            val active = id == selectedFontId

            card.isSelected = active

            card.setTextColor(
                if (active) burgundy else brown
            )

            card.background = RippleDrawable(

                ColorStateList.valueOf(
                    Color.parseColor("#18943D46")
                ),

                roundedBackground(
                    if (active) rose else cream,
                    12,
                    if (active) burgundy else border
                ),

                null
            )
        }
    }

    private fun scrollToSelectedFont(
        scrollView: HorizontalScrollView,
        fontRow: LinearLayout
    ) {
        val card = fontCards[selectedFontId] ?: return

        scrollView.post {

            if (card.parent != fontRow) return@post

            val targetX =
                card.left -
                        (scrollView.width - card.width) / 2

            val maxScroll =
                (fontRow.width - scrollView.width)
                    .coerceAtLeast(0)

            scrollView.smoothScrollTo(
                targetX.coerceIn(0, maxScroll),
                0
            )
        }
    }

    // ICON-ONLY FORMATTING TOOLBAR

    private fun addTextFormattingToolbar() {

        val row = LinearLayout(this).apply {

            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL

            layoutParams = LinearLayout.LayoutParams(
                -1, dp(52)
            ).apply {
                topMargin = dp(8)
            }

            background = roundedBackground(
                Color.parseColor("#F0E8DF"),
                14
            )

            setPadding(dp(4), dp(4), dp(4), dp(4))
        }

        val descriptions = listOf(
            "Bold",
            "Italic",
            "Underline",
            "Text alignment"
        )

        descriptions.forEachIndexed { index, description ->

            val button = ImageButton(this).apply {

                layoutParams =
                    LinearLayout.LayoutParams(
                        0, dp(44), 1f
                    ).apply {
                        marginStart = dp(2)
                        marginEnd = dp(2)
                    }

                scaleType = ImageView.ScaleType.CENTER
                contentDescription = description

                setPadding(
                    dp(8), dp(8), dp(8), dp(8)
                )

                setOnClickListener {

                    when (index) {
                        0 -> boldText = !boldText

                        1 -> italicText = !italicText

                        2 -> underlineText = !underlineText

                        3 -> {
                            textAlignmentIndex =
                                (textAlignmentIndex + 1) % 3
                        }
                    }

                    applyTextFormatting()
                    updateFormattingButtons()
                    recordEditorState()
                }
            }

            formattingButtons[index] = button

            if (index == 3) {

                val divider = View(this).apply {

                    setBackgroundColor(
                        Color.parseColor("#D8C8BE")
                    )

                    layoutParams = LinearLayout.LayoutParams(
                        dp(1), dp(24)
                    ).apply {
                        marginStart = dp(4)
                        marginEnd = dp(4)
                    }
                }

                row.addView(divider)
            }

            row.addView(button)
        }

        toolPanelContent.addView(row)
    }

    private fun updateFormattingButtons() {

        formattingButtons.forEach { (index, button) ->

            val supported = when (index) {
                0 -> supportsBold()
                1 -> supportsItalic()
                else -> true
            }

            val active = supported && when (index) {
                0 -> boldText
                1 -> italicText
                2 -> underlineText
                else -> false
            }

            button.isEnabled = supported
            button.isClickable = supported
            button.isSelected = active

            button.alpha = if (supported) {
                1f
            } else {
                0.40f
            }

            button.background = RippleDrawable(
                ColorStateList.valueOf(
                    Color.parseColor("#18943D46")
                ),

                roundedBackground(
                    if (active) {
                        Color.parseColor("#FFFCF7")
                    } else {
                        Color.TRANSPARENT
                    },
                    10
                ),

                null
            )

            val iconColor = when {
                !supported -> Color.parseColor("#AD9D90")
                active -> Color.parseColor("#943D46")
                else -> brown
            }

            button.setImageDrawable(
                FormattingIconDrawable(
                    index,
                    iconColor
                )
            )

            button.contentDescription = when (index) {
                0 -> if (supported) {
                    "Bold"
                } else {
                    "Bold unavailable for this font"
                }

                1 -> if (supported) {
                    "Italic"
                } else {
                    "Italic unavailable for this font"
                }

                2 -> "Underline"

                3 -> when (textAlignmentIndex) {
                    0 -> "Align left"
                    2 -> "Align right"
                    else -> "Align center"
                }

                else -> ""
            }
        }
    }

    private inner class FormattingIconDrawable(
        private val iconType: Int,
        private val iconColor: Int
    ) : Drawable() {

        private val paint =
            Paint(Paint.ANTI_ALIAS_FLAG)

        override fun draw(canvas: Canvas) {
            canvas.save()

            canvas.translate(
                bounds.left.toFloat(),
                bounds.top.toFloat()
            )

            canvas.scale(
                bounds.width() / 24f,
                bounds.height() / 24f
            )

            paint.color = iconColor
            paint.style = Paint.Style.FILL
            paint.textAlign = Paint.Align.CENTER
            paint.textSize = 21f

            when (iconType) {

                // BOLD
                0 -> {
                    paint.typeface = Typeface.create(
                        "sans-serif",
                        Typeface.BOLD
                    )

                    canvas.drawText(
                        "B", 12f, 19f, paint
                    )
                }

                // ITALIC
                1 -> {
                    paint.typeface = Typeface.create(
                        "serif",
                        Typeface.ITALIC
                    )

                    canvas.drawText(
                        "I", 12f, 19f, paint
                    )
                }

                // UNDERLINE
                2 -> {
                    paint.typeface = Typeface.create(
                        "sans-serif",
                        Typeface.NORMAL
                    )

                    canvas.drawText(
                        "U", 12f, 17f, paint
                    )

                    paint.strokeWidth = 1.8f

                    canvas.drawLine(
                        5f, 21f, 19f, 21f, paint
                    )
                }

                // ALIGNMENT
                3 -> {
                    paint.style = Paint.Style.STROKE
                    paint.strokeWidth = 1.8f
                    paint.strokeCap = Paint.Cap.ROUND

                    val lengths = floatArrayOf(
                        18f, 11f, 18f, 11f
                    )

                    lengths.forEachIndexed { i, length ->

                        val start =
                            when (textAlignmentIndex) {
                                0 -> 3f
                                2 -> 21f - length
                                else -> (24f - length) / 2f
                            }

                        val y = 5f + i * 4.5f

                        canvas.drawLine(
                            start,
                            y,
                            start + length,
                            y,
                            paint
                        )
                    }
                }
            }

            canvas.restore()
        }

        override fun getIntrinsicWidth() = dp(24)

        override fun getIntrinsicHeight() = dp(24)

        override fun setAlpha(alpha: Int) {
            paint.alpha = alpha
            invalidateSelf()
        }

        override fun setColorFilter(
            colorFilter: ColorFilter?
        ) {
            paint.colorFilter = colorFilter
            invalidateSelf()
        }

        @Suppress("DEPRECATION")
        override fun getOpacity() =
            PixelFormat.TRANSLUCENT
    }

    // STICKER COLLECTION

    private fun loadStickerFiles() {

        stickerFiles = try {

            assets.list("stickers")
                .orEmpty()
                .filter {
                    it.endsWith(".png", ignoreCase = true)
                }
                .sortedWith(
                    compareBy<String> {
                        it.substringBeforeLast(".")
                            .toIntOrNull() ?: Int.MAX_VALUE
                    }.thenBy { it }
                )

        } catch (e: Exception) {

            android.util.Log.e(
                "LETTERature",
                "Unable to load stickers",
                e
            )

            emptyList()
        }
    }

    private fun loadStickerBitmap(
        filename: String,
        requestedSize: Int
    ): Bitmap? {

        return try {

            val path = "stickers/$filename"

            val options = BitmapFactory.Options().apply {
                inJustDecodeBounds = true
            }

            assets.open(path).use {
                BitmapFactory.decodeStream(it, null, options)
            }

            var sampleSize = 1

            while (
                options.outWidth / (sampleSize * 2) >= requestedSize &&
                options.outHeight / (sampleSize * 2) >= requestedSize
            ) {
                sampleSize *= 2
            }

            options.inJustDecodeBounds = false
            options.inSampleSize = sampleSize
            options.inPreferredConfig = Bitmap.Config.ARGB_8888

            assets.open(path).use {
                BitmapFactory.decodeStream(it, null, options)
            }

        } catch (e: Exception) {
            null
        }
    }

    private fun showStickerGallery() {

        if (stickerFiles.isEmpty()) {
            showPanelPlaceholder("No stickers found.")
            return
        }

        val columns = 4

        stickerFiles.chunked(columns).forEach { stickers ->

            val row = LinearLayout(this).apply {

                orientation = LinearLayout.HORIZONTAL

                layoutParams = LinearLayout.LayoutParams(
                    -1, -2
                ).apply {
                    bottomMargin = dp(8)
                }
            }

            repeat(columns) { index ->

                val cell = FrameLayout(this).apply {

                    layoutParams = LinearLayout.LayoutParams(
                        0, dp(76), 1f
                    ).apply {
                        marginStart = dp(4)
                        marginEnd = dp(4)
                    }
                }

                if (index < stickers.size) {

                    val filename = stickers[index]

                    val sticker = ImageView(this).apply {

                        layoutParams = FrameLayout.LayoutParams(
                            -1, -1
                        )

                        scaleType = ImageView.ScaleType.FIT_CENTER

                        setPadding(
                            dp(8), dp(8), dp(8), dp(8)
                        )

                        background = roundedBackground(
                            Color.parseColor("#F7F2EB"),
                            12,
                            Color.parseColor("#DFD1C5")
                        )

                        setImageBitmap(
                            loadStickerBitmap(filename, dp(76))
                        )

                        contentDescription =
                            "Sticker ${filename.substringBeforeLast(".")}"

                        isClickable = true
                        isFocusable = true

                        setOnClickListener {
                            addStickerToCanvas(filename)
                        }
                    }

                    cell.addView(sticker)
                }

                row.addView(cell)
            }

            toolPanelContent.addView(row)
        }
    }

    private fun addStickerToCanvas(filename: String) {
        if (stickerLayer.width <= 0) return
        val bitmap = loadStickerBitmap(filename, dp(320)) ?: return
        val geometry = StickerGeometry()
        val sticker = ImageView(this).apply {
            setImageBitmap(bitmap)
            scaleType = ImageView.ScaleType.FIT_CENTER
            layoutParams = FrameLayout.LayoutParams(1, 1, Gravity.TOP or Gravity.LEFT)
            tag = filename
            contentDescription = "Sticker ${filename.substringBeforeLast(".")}"
        }
        stickerGeometry[sticker] = geometry
        stickerLayer.addView(sticker)
        applyStickerGeometry(sticker, geometry)
        makeStickerDraggable(sticker)
        selectSticker(sticker)
        recordEditorState()
    }

    private fun applyStickerGeometry(sticker: ImageView, geometry: StickerGeometry) {
        val paperWidth = stickerLayer.width.toFloat()
        val paperHeight = stickerLayer.height.toFloat()
        if (paperWidth <= 0f || paperHeight <= 0f) return

        // Keep an unscaled base view, then scale its artwork around its center.
        // A fixed base relative to the paper makes layout changes predictable.
        val base = (paperWidth * 0.25f).roundToInt().coerceAtLeast(1)
        val params = sticker.layoutParams as FrameLayout.LayoutParams
        if (params.width != base || params.height != base) {
            params.width = base
            params.height = base
            sticker.layoutParams = params
        }
        sticker.pivotX = base / 2f
        sticker.pivotY = base / 2f
        sticker.scaleX = geometry.size * paperWidth / base
        sticker.scaleY = sticker.scaleX
        sticker.rotation = geometry.rotation
        sticker.translationX = geometry.centerX * paperWidth - base / 2f
        sticker.translationY = geometry.centerY * paperHeight - base / 2f
        updateStickerHandles()
    }

    private fun makeStickerDraggable(sticker: ImageView) {
        var startRawX = 0f
        var startRawY = 0f
        var startCenterX = 0f
        var startCenterY = 0f
        sticker.isClickable = true
        sticker.isFocusable = true
        sticker.setOnTouchListener { view, event ->
            val geometry = stickerGeometry[sticker] ?: return@setOnTouchListener false
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    selectSticker(sticker)
                    startRawX = event.rawX
                    startRawY = event.rawY
                    startCenterX = geometry.centerX
                    startCenterY = geometry.centerY
                    view.parent.requestDisallowInterceptTouchEvent(true)
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val width = stickerLayer.width.toFloat().coerceAtLeast(1f)
                    val height = stickerLayer.height.toFloat().coerceAtLeast(1f)
                    geometry.centerX = (startCenterX + (event.rawX - startRawX) / width).coerceIn(0f, 1f)
                    geometry.centerY = (startCenterY + (event.rawY - startRawY) / height).coerceIn(0f, 1f)
                    constrainStickerGeometry(geometry)
                    applyStickerGeometry(sticker, geometry)
                    true
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {

                    view.parent.requestDisallowInterceptTouchEvent(false)

                    if (event.actionMasked == MotionEvent.ACTION_UP) {
                        view.performClick()
                    }

                    recordEditorState()

                    true
                }
                else -> false
            }
        }
    }

    // Keep the selection handles inside the usable workspace, not inside the paper.
    // Artwork can overlap the paper edge; the actual paper still clips that artwork.
    private fun constrainStickerGeometry(geometry: StickerGeometry) {

        geometry.centerX = geometry.centerX.coerceIn(0f, 1f)

        geometry.centerY = geometry.centerY.coerceIn(0f, 1f)

        geometry.size = geometry.size.coerceIn(0.10f, 0.75f)
    }

    private inner class StickerHandleDrawable(
        private val type: StickerHandleType,
        private val iconColor: Int
    ) : Drawable() {

        private val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        override fun draw(canvas: Canvas) {

            canvas.save()

            canvas.translate(
                bounds.left.toFloat(),
                bounds.top.toFloat()
            )

            canvas.scale(
                bounds.width() / 24f,
                bounds.height() / 24f
            )

            paint.color = iconColor
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 2f
            paint.strokeCap = Paint.Cap.ROUND
            paint.strokeJoin = Paint.Join.ROUND

            when (type) {

                StickerHandleType.DELETE -> {

                    canvas.drawLine(
                        6f, 6f, 18f, 18f, paint
                    )

                    canvas.drawLine(
                        18f, 6f, 6f, 18f, paint
                    )
                }

                StickerHandleType.ROTATE -> {

                    canvas.drawArc(
                        4f, 4f,
                        20f, 20f,
                        -45f, 285f,
                        false,
                        paint
                    )

                    val arrow = Path().apply {
                        moveTo(8f, 5f)
                        lineTo(8f, 11f)
                        lineTo(2f, 5f)
                    }

                    // Draw a clear arrowhead at the end of the arc.
                    arrow.reset()
                    arrow.moveTo(2f, 4f)
                    arrow.lineTo(8f, 5.07f)
                    arrow.lineTo(7f, 11f)

                    canvas.drawPath(arrow, paint)
                }

                StickerHandleType.RESIZE -> {

                    canvas.drawLine(
                        5f, 19f, 19f, 5f, paint
                    )

                    val arrows = Path().apply {

                        moveTo(5f, 12f)
                        lineTo(5f, 19f)
                        lineTo(12f, 19f)

                        moveTo(12f, 5f)
                        lineTo(19f, 5f)
                        lineTo(19f, 12f)
                    }

                    canvas.drawPath(arrows, paint)
                }
            }

            canvas.restore()
        }

        override fun getIntrinsicWidth() = dp(24)

        override fun getIntrinsicHeight() = dp(24)

        override fun setAlpha(alpha: Int) {
            paint.alpha = alpha
            invalidateSelf()
        }

        override fun setColorFilter(colorFilter: ColorFilter?) {
            paint.colorFilter = colorFilter
            invalidateSelf()
        }

        @Suppress("DEPRECATION")
        override fun getOpacity() = PixelFormat.TRANSLUCENT
    }

    private fun createStickerHandle(
        type: StickerHandleType
    ): ImageView {

        val burgundy = Color.parseColor("#943D46")
        val ivory = Color.parseColor("#FFFCF7")

        val iconColor =
            if (type == StickerHandleType.DELETE) ivory
            else burgundy

        return ImageView(this).apply {

            layoutParams = FrameLayout.LayoutParams(
                dp(26), dp(26), Gravity.TOP or Gravity.LEFT
            )

            background = GradientDrawable().apply {

                shape = GradientDrawable.OVAL

                setColor(
                    if (type == StickerHandleType.DELETE)
                        burgundy
                    else ivory
                )

                setStroke(dp(1), burgundy)
            }

            setPadding(dp(4), dp(4), dp(4), dp(4))

            scaleType = ImageView.ScaleType.FIT_CENTER

            setImageDrawable(
                StickerHandleDrawable(type, iconColor)
            )

            elevation = dp(6).toFloat()

            isClickable = true
            isFocusable = true

            contentDescription = when (type) {
                StickerHandleType.DELETE -> "Delete sticker"
                StickerHandleType.ROTATE -> "Rotate sticker"
                StickerHandleType.RESIZE -> "Resize sticker"
            }
        }
    }

    private fun removeStickerHandles() {
        stickerSelectionOverlay.removeAllViews()
        stickerSelectionOutline = null
        selectionCorners = null
        stickerDeleteHandle = null
        stickerRotateHandle = null
        stickerResizeHandle = null
    }

    private fun updateStickerHandles() {
        val sticker = selectedSticker ?: return
        val geometry = stickerGeometry[sticker] ?: return
        val w = stickerLayer.width.toFloat()
        val h = stickerLayer.height.toFloat()
        if (w <= 0f || h <= 0f || stickerSelectionOverlay.width <= 0) return

        val paper = IntArray(2)
        val overlay = IntArray(2)
        stickerLayer.getLocationOnScreen(paper)
        stickerSelectionOverlay.getLocationOnScreen(overlay)
        val cx = paper[0] - overlay[0] + geometry.centerX * w
        val cy = paper[1] - overlay[1] + geometry.centerY * h
        val half = geometry.size * w / 2f
        val corners = floatArrayOf(-half, -half, half, -half, half, half, -half, half)
        val matrix = Matrix().apply {
            setRotate(geometry.rotation)
            postTranslate(cx, cy)
        }
        matrix.mapPoints(corners)
        if (selectionCorners?.contentEquals(corners) != true) {
            selectionCorners = corners
            stickerSelectionOutline?.invalidate()
        }

        fun place(handle: ImageView?, x: Float, y: Float) {
            handle ?: return
            // TOP|LEFT children have origin (0,0) in the overlay.
            handle.translationX = x - dp(26) / 2f
            handle.translationY = y - dp(26) / 2f
        }
        place(stickerDeleteHandle, corners[0], corners[1])
        place(stickerRotateHandle, corners[2], corners[3])
        place(stickerResizeHandle, corners[4], corners[5])
    }

    private fun createStickerSelectionOutline(): View {
        return object : View(this) {
            private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#943D46")
                style = Paint.Style.STROKE
                strokeWidth = dp(1).toFloat()
                pathEffect = DashPathEffect(floatArrayOf(dp(5).toFloat(), dp(3).toFloat()), 0f)
            }
            private val path = Path()
            override fun onDraw(canvas: Canvas) {
                super.onDraw(canvas)
                val points = selectionCorners ?: return
                path.reset()
                path.moveTo(points[0], points[1])
                for (i in 2..6 step 2) path.lineTo(points[i], points[i + 1])
                path.close()
                canvas.drawPath(path, paint)
            }
        }.apply {
            isClickable = false
            isFocusable = false
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
            layoutParams = FrameLayout.LayoutParams(-1, -1)
        }
    }

    private fun stickerTouchVector(geometry: StickerGeometry, event: MotionEvent): Pair<Float, Float> {
        val location = IntArray(2)
        stickerLayer.getLocationOnScreen(location)
        return Pair(
            event.rawX - location[0] - geometry.centerX * stickerLayer.width,
            event.rawY - location[1] - geometry.centerY * stickerLayer.height
        )
    }

    private fun setupStickerRotation(handle: ImageView) {
        var startAngle = 0f
        var startRotation = 0f
        var centerX = 0f
        var centerY = 0f
        fun angle(event: MotionEvent): Float = Math.toDegrees(
            kotlin.math.atan2((event.rawY - centerY).toDouble(), (event.rawX - centerX).toDouble())
        ).toFloat()
        handle.setOnTouchListener { view, event ->
            val sticker = selectedSticker ?: return@setOnTouchListener false
            val geometry = stickerGeometry[sticker] ?: return@setOnTouchListener false
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    val vector = stickerTouchVector(geometry, event)
                    centerX = event.rawX - vector.first
                    centerY = event.rawY - vector.second
                    startAngle = angle(event)
                    startRotation = geometry.rotation
                    view.parent.requestDisallowInterceptTouchEvent(true)
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    geometry.rotation = (startRotation + angle(event) - startAngle) % 360f
                    constrainStickerGeometry(geometry)
                    applyStickerGeometry(sticker, geometry)
                    true
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {

                    view.parent.requestDisallowInterceptTouchEvent(false)

                    recordEditorState()

                    true
                }
                else -> false
            }
        }
    }

    private fun setupStickerResize(handle: ImageView) {
        var startDistance = 1f
        var startSize = 0.25f
        var centerX = 0f
        var centerY = 0f
        fun distance(event: MotionEvent) = kotlin.math.hypot(event.rawX - centerX, event.rawY - centerY)
        handle.setOnTouchListener { view, event ->
            val sticker = selectedSticker ?: return@setOnTouchListener false
            val geometry = stickerGeometry[sticker] ?: return@setOnTouchListener false
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    val vector = stickerTouchVector(geometry, event)
                    centerX = event.rawX - vector.first
                    centerY = event.rawY - vector.second
                    startDistance = distance(event).coerceAtLeast(1f)
                    startSize = geometry.size
                    view.parent.requestDisallowInterceptTouchEvent(true)
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    geometry.size = (startSize * distance(event) / startDistance).coerceIn(0.10f, 0.75f)
                    constrainStickerGeometry(geometry)
                    applyStickerGeometry(sticker, geometry)
                    true
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {

                    view.parent.requestDisallowInterceptTouchEvent(false)

                    recordEditorState()

                    true
                }
                else -> false
            }
        }
    }

    private fun selectSticker(sticker: ImageView?) {
        if (selectedSticker === sticker) return
        removeStickerHandles()
        selectedSticker = sticker
        if (sticker == null) return
        stickerSelectionOutline = createStickerSelectionOutline().also {
            stickerSelectionOverlay.addView(it)
        }
        stickerDeleteHandle = createStickerHandle(StickerHandleType.DELETE).apply {
            setOnClickListener {
                val target = selectedSticker ?: return@setOnClickListener
                selectSticker(null)
                stickerGeometry.remove(target)
                stickerLayer.removeView(target)
                recordEditorState()
            }
        }
        stickerRotateHandle = createStickerHandle(StickerHandleType.ROTATE).apply {
            setupStickerRotation(this)
        }
        stickerResizeHandle = createStickerHandle(StickerHandleType.RESIZE).apply {
            setupStickerResize(this)
        }
        listOfNotNull(stickerDeleteHandle, stickerRotateHandle, stickerResizeHandle).forEach {
            stickerSelectionOverlay.addView(it)
        }
        updateStickerHandles()
    }

    // TEMPLATE GALLERY

    private fun isImageFile(filename: String): Boolean {
        return filename.endsWith(".png", true) ||
                filename.endsWith(".jpg", true) ||
                filename.endsWith(".jpeg", true) ||
                filename.endsWith(".webp", true)
    }

    private fun loadTemplateCategories() {

        val categories =
            mutableListOf<TemplateCategory>()

        try {
            val entries =
                assets.list("templates")
                    ?.toList()
                    .orEmpty()

            val categoryOrder = listOf(
                "gradient",
                "ruffle",
                "coquette",
                "plaid",
                "midnight",
                "sweetheart",
                "scrapbook"
            )

            val folders = entries
                .filterNot { isImageFile(it) }
                .sortedWith(
                    compareBy<String> { folder ->
                        categoryOrder.indexOf(
                            folder.lowercase(Locale.ROOT)
                        ).let { index ->
                            if (index == -1) Int.MAX_VALUE
                            else index
                        }
                    }.thenBy { it }
                )

            folders.forEach { folder ->

                val files =
                    assets.list("templates/$folder")
                        ?.filter { isImageFile(it) }
                        ?.sorted()
                        .orEmpty()

                if (files.isNotEmpty()) {

                    val name = folder
                        .replace("_", " ")
                        .replace("-", " ")
                        .split(" ")
                        .filter { it.isNotBlank() }
                        .joinToString(" ") { word ->
                            word.replaceFirstChar {
                                it.titlecase(Locale.ROOT)
                            }
                        }

                    categories.add(
                        TemplateCategory(
                            "$name Templates",
                            files.map { "$folder/$it" }
                        )
                    )
                }
            }

            val uncategorized =
                entries.filter {
                    isImageFile(it)
                }.sorted()

            if (uncategorized.isNotEmpty()) {
                categories.add(
                    TemplateCategory(
                        "Other Templates",
                        uncategorized
                    )
                )
            }

        } catch (e: Exception) {

            Toast.makeText(
                this,
                "Unable to load template categories.",
                Toast.LENGTH_SHORT
            ).show()
        }

        templateCategories = categories
    }

    private fun loadTemplateBitmap(
        relativePath: String,
        requestedSize: Int
    ): Bitmap? {

        return try {

            val path = "templates/$relativePath"

            val options = BitmapFactory.Options().apply {
                inJustDecodeBounds = true
            }

            assets.open(path).use {
                BitmapFactory.decodeStream(
                    it, null, options
                )
            }

            if (
                options.outWidth <= 0 ||
                options.outHeight <= 0
            ) {
                return null
            }

            var sampleSize = 1

            while (
                options.outWidth / (sampleSize * 2) >=
                requestedSize &&
                options.outHeight / (sampleSize * 2) >=
                requestedSize
            ) {
                sampleSize *= 2
            }

            options.inJustDecodeBounds = false
            options.inSampleSize = sampleSize

            options.inPreferredConfig =
                Bitmap.Config.ARGB_8888

            assets.open(path).use {
                BitmapFactory.decodeStream(
                    it, null, options
                )
            }

        } catch (e: Exception) {
            null
        }
    }

    private fun getThumbnailSize(): Int {

        val screenWidth =
            rootLayout.width.takeIf { it > 0 }
                ?: resources.displayMetrics.widthPixels

        val availableWidth =
            screenWidth -
                    rootLayout.paddingLeft -
                    rootLayout.paddingRight -
                    toolPanelContent.paddingLeft -
                    toolPanelContent.paddingRight -
                    customizationPanel.paddingLeft -
                    customizationPanel.paddingRight -
                    dp(16)

        return (availableWidth / 3)
            .coerceAtLeast(dp(40))
    }

    private fun showTemplateGallery() {

        addBlankTemplateOption()

        if (templateCategories.isEmpty()) {

            showPanelPlaceholder(
                "No stationery templates found."
            )

        } else {

            templateCategories.forEach { category ->
                addCategoryHeading(category.name)
                addCategoryGrid(category.templates)
            }
        }

        updateTemplateSelection()
    }

    private fun addBlankTemplateOption() {

        val card = FrameLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                -1, dp(44)
            ).apply {
                bottomMargin = dp(10)
            }

            isClickable = true
            isFocusable = true
            contentDescription = "Blank stationery"
        }

        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL

            setPadding(dp(12), 0, dp(12), 0)

            layoutParams = FrameLayout.LayoutParams(-1, -1)
        }

        // Small blank paper preview

        val paperPreview = View(this).apply {
            background = roundedBackground(
                Color.WHITE,
                3,
                Color.parseColor("#D8C8BE")
            )

            layoutParams = LinearLayout.LayoutParams(
                dp(22), dp(26)
            )
        }

        val label = TextView(this).apply {
            text = "Blank stationery"
            textSize = 13f
            setTextColor(espresso)

            typeface = Typeface.create(
                "sans-serif-medium",
                Typeface.NORMAL
            )

            layoutParams = LinearLayout.LayoutParams(
                0, -2, 1f
            ).apply {
                marginStart = dp(12)
            }
        }

        row.addView(paperPreview)
        row.addView(label)

        card.addView(row)

        card.setOnClickListener {
            applyBlankTemplate()
        }

        templateCards["__blank__"] = card

        toolPanelContent.addView(card)
    }

    private fun addCategoryHeading(name: String) {

        val heading = TextView(this).apply {

            text = name
            textSize = 15f

            setTextColor(espresso)

            typeface = Typeface.create(
                "serif",
                Typeface.BOLD
            )

            includeFontPadding = false

            layoutParams = LinearLayout.LayoutParams(
                -1, -2
            ).apply {
                topMargin = dp(12)
                bottomMargin = dp(10)
            }
        }

        toolPanelContent.addView(heading)
    }

    private fun addCategoryGrid(
        templates: List<String>
    ) {

        val thumbnailSize = getThumbnailSize()

        templates.chunked(3).forEach { rowTemplates ->

            val row = LinearLayout(this).apply {

                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.START

                layoutParams =
                    LinearLayout.LayoutParams(
                        -1, -2
                    ).apply {
                        bottomMargin = dp(8)
                    }
            }

            rowTemplates.forEachIndexed { index, path ->

                addTemplateThumbnail(
                    row,
                    path,
                    thumbnailSize,
                    index < 2
                )
            }

            toolPanelContent.addView(row)
        }
    }

    private fun addTemplateThumbnail(
        container: LinearLayout,
        relativePath: String,
        thumbnailSize: Int,
        addMargin: Boolean
    ) {

        val bitmap = loadTemplateBitmap(
            relativePath,
            thumbnailSize
        ) ?: return

        val card = FrameLayout(this).apply {

            layoutParams =
                LinearLayout.LayoutParams(
                    thumbnailSize,
                    thumbnailSize
                ).apply {
                    if (addMargin) {
                        marginEnd = dp(8)
                    }
                }

            setPadding(
                dp(4), dp(4), dp(4), dp(4)
            )

            isClickable = true
            isFocusable = true
        }

        val thumbnail = ImageView(this).apply {

            layoutParams =
                FrameLayout.LayoutParams(-1, -1)

            scaleType = ImageView.ScaleType.FIT_CENTER

            setBackgroundColor(Color.TRANSPARENT)
            setImageBitmap(bitmap)

            contentDescription =
                relativePath.substringAfterLast("/")
                    .substringBeforeLast(".")
                    .replace("_", " ")
        }

        card.contentDescription =
            thumbnail.contentDescription

        card.addView(thumbnail)

        card.setOnClickListener {
            applyTemplate(relativePath)
        }

        templateCards[relativePath] = card

        container.addView(card)
    }

    private fun applyTemplate(relativePath: String) {

        val bitmap =
            loadTemplateBitmap(relativePath, 1080)

        if (bitmap == null) {

            Toast.makeText(
                this,
                "Unable to load stationery template.",
                Toast.LENGTH_SHORT
            ).show()

            return
        }

        selectedTemplate = relativePath

        templateBackground.setImageBitmap(bitmap)

        applyPaperAppearance()
        updateTemplateSelection()
        recordEditorState()
    }

    private fun applyBlankTemplate() {

        selectedTemplate = null

        templateBackground.setImageDrawable(null)

        applyPaperAppearance()
        updateTemplateSelection()
        recordEditorState()
    }

    private fun updateTemplateSelection() {

        val active = selectedTemplate ?: "__blank__"
        val burgundy = Color.parseColor("#943D46")

        templateCards.forEach { (path, card) ->

            val selected = path == active

            card.isSelected = selected

            card.background = GradientDrawable().apply {

                cornerRadius = dp(12).toFloat()

                setColor(
                    when {
                        selected -> Color.parseColor("#EBDCDD")
                        path == "__blank__" -> Color.parseColor("#FFFCF7")
                        else -> Color.TRANSPARENT
                    }
                )

                setStroke(
                    dp(if (selected) 2 else 1),
                    if (selected) burgundy
                    else Color.parseColor("#DFD1C5")
                )
            }
        }
    }

    // PAPER COLOR AND TRANSPARENCY

    private fun applyPaperAppearance() {

        paperColorLayer.setBackgroundColor(
            Color.TRANSPARENT
        )

        templateBackground.clearColorFilter()

        if (selectedTemplate == null) {

            stationeryCanvas.setBackgroundColor(
                paperColor ?: Color.WHITE
            )

            stationeryCanvas.elevation =
                dp(2).toFloat()

        } else {

            stationeryCanvas.setBackgroundColor(
                Color.TRANSPARENT
            )

            stationeryCanvas.elevation = 0f

            paperColor?.let { color ->

                val alpha =
                    (paperTintOpacity * 255 / 100)
                        .coerceIn(0, 255)

                val tint = Color.argb(
                    alpha,
                    Color.red(color),
                    Color.green(color),
                    Color.blue(color)
                )

                templateBackground.colorFilter =
                    PorterDuffColorFilter(
                        tint,
                        PorterDuff.Mode.SRC_ATOP
                    )
            }
        }
    }

    // COLOR PANEL

    private fun showColorPanel() {

        toolPanelContent.removeAllViews()
        colorSwatches.clear()

        addColorTargetButtons()
        addColorPaletteHeader()
        addColorPalette()

        if (
            selectedColorTarget == ColorTarget.PAPER &&
            selectedTemplate != null
        ) {
            addTintOpacityControl()
        }

        updateColorSwatchSelection()
    }

    private fun addColorPaletteHeader() {

        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL

            layoutParams = LinearLayout.LayoutParams(
                -1, dp(48)
            )
        }

        val label = TextView(this).apply {
            text = "Color palette"
            textSize = 13f
            setTextColor(brown)

            typeface = Typeface.create(
                "sans-serif-medium",
                Typeface.NORMAL
            )

            layoutParams = LinearLayout.LayoutParams(
                0, -2, 1f
            )
        }

        val resetButton = TextView(this).apply {
            text = "↺  Reset"
            textSize = 12f
            setTextColor(Color.parseColor("#943D46"))

            gravity = Gravity.CENTER

            layoutParams = LinearLayout.LayoutParams(
                dp(72), dp(48)
            )

            isClickable = true
            isFocusable = true
            contentDescription = "Reset selected color"

            setOnClickListener {
                resetSelectedColor()
            }
        }

        val hexLabel = TextView(this).apply {
            textSize = 11f
            setTextColor(Color.parseColor("#927B6C"))
            gravity = Gravity.CENTER_VERTICAL

            layoutParams = LinearLayout.LayoutParams(
                -2, -1
            ).apply {
                marginEnd = dp(8)
            }
        }

        colorHexLabel = hexLabel

        row.addView(label)
        row.addView(hexLabel)
        row.addView(resetButton)

        toolPanelContent.addView(row)
    }

    private fun addColorTargetButtons() {

        val burgundy = Color.parseColor("#943D46")
        val inactiveColor = Color.parseColor("#927B6C")

        val row = LinearLayout(this).apply {

            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL

            background = roundedBackground(
                Color.parseColor("#F0E8DF"),
                14
            )

            setPadding(dp(4), dp(4), dp(4), dp(4))

            layoutParams = LinearLayout.LayoutParams(
                -1, dp(48)
            ).apply {
                bottomMargin = dp(10)
            }
        }

        listOf(
            ColorTarget.PAPER to "Paper",
            ColorTarget.TEXT to "Text"
        ).forEach { (target, label) ->

            val active = selectedColorTarget == target

            val button = Button(this).apply {

                text = label
                textSize = 13f
                isAllCaps = false
                isSelected = active

                gravity = Gravity.CENTER

                typeface = Typeface.create(
                    "sans-serif-medium",
                    Typeface.NORMAL
                )

                layoutParams = LinearLayout.LayoutParams(
                    0, -1, 1f
                )

                minWidth = 0
                minimumWidth = 0
                minHeight = 0
                minimumHeight = 0

                setPadding(0, 0, 0, 0)

                backgroundTintList = null
                stateListAnimator = null

                background = roundedBackground(
                    if (active) Color.parseColor("#FFFCF7")
                    else Color.TRANSPARENT,
                    10
                )

                setTextColor(
                    if (active) burgundy else inactiveColor
                )

                setOnClickListener {
                    selectedColorTarget = target
                    showColorPanel()
                }
            }

            row.addView(button)
        }

        toolPanelContent.addView(row)
    }

    private fun getActiveColor(): Int? {

        return when (selectedColorTarget) {

            ColorTarget.PAPER -> paperColor

            ColorTarget.TEXT ->
                if (textColorChosen) {
                    selectedTextColor
                } else {
                    null
                }
        }
    }

    private fun rainbowColors() = intArrayOf(
        Color.RED,
        Color.YELLOW,
        Color.GREEN,
        Color.CYAN,
        Color.BLUE,
        Color.MAGENTA,
        Color.RED
    )

    private fun createCustomColorSwatch(): View {

        return object : View(this) {

            private val paint =
                Paint(Paint.ANTI_ALIAS_FLAG)

            override fun onDraw(canvas: Canvas) {
                super.onDraw(canvas)

                val cx = width / 2f
                val cy = height / 2f

                val radius =
                    minOf(width, height) / 2f - dp(2)

                if (radius <= 0f) return

                paint.shader = SweepGradient(
                    cx,
                    cy,
                    rainbowColors(),
                    null
                )

                canvas.drawCircle(
                    cx, cy, radius, paint
                )

                paint.shader = null
                paint.color = Color.WHITE

                canvas.drawCircle(
                    cx,
                    cy,
                    radius * 0.65f,
                    paint
                )

                paint.color = espresso
                paint.strokeWidth = dp(2).toFloat()
                paint.strokeCap = Paint.Cap.ROUND

                val plus = radius * 0.30f

                canvas.drawLine(
                    cx - plus,
                    cy,
                    cx + plus,
                    cy,
                    paint
                )

                canvas.drawLine(
                    cx,
                    cy - plus,
                    cx,
                    cy + plus,
                    paint
                )
            }

        }.apply {

            contentDescription = "Choose custom color"

            isClickable = true
            isFocusable = true

            setOnClickListener {
                showCustomColorDialog()
            }
        }
    }

    // RESPONSIVE COLOR PALETTE

    private fun addColorPalette() {

        val colors =
            listOf<String?>(null) + presetColors

        val container = LinearLayout(this).apply {

            orientation = LinearLayout.VERTICAL

            layoutParams =
                LinearLayout.LayoutParams(-1, -2)
        }

        toolPanelContent.addView(container)

        var previousWidth = 0

        fun buildPalette(availableWidth: Int) {

            if (availableWidth <= 0) return

            container.removeAllViews()
            colorSwatches.clear()

            val columns =
                (availableWidth / dp(38))
                    .coerceIn(1, 8)

            val cellWidth =
                availableWidth / columns

            val swatchSize = minOf(
                dp(34),
                (cellWidth - dp(6)).coerceAtLeast(1)
            )

            colors.chunked(columns).forEach { rowColors ->

                val row = LinearLayout(this).apply {

                    orientation = LinearLayout.HORIZONTAL

                    layoutParams =
                        LinearLayout.LayoutParams(
                            -1, -2
                        ).apply {
                            bottomMargin = dp(8)
                        }
                }

                repeat(columns) { index ->

                    val cell = FrameLayout(this).apply {

                        layoutParams =
                            LinearLayout.LayoutParams(
                                0,
                                maxOf(
                                    dp(44),
                                    swatchSize + dp(4)
                                ),
                                1f
                            )
                    }

                    if (index < rowColors.size) {

                        val hex = rowColors[index]

                        val params =
                            FrameLayout.LayoutParams(
                                swatchSize,
                                swatchSize,
                                Gravity.CENTER
                            )

                        if (hex == null) {

                            val swatch =
                                createCustomColorSwatch()

                            swatch.layoutParams = params

                            cell.addView(swatch)

                            cell.setOnClickListener {
                                showCustomColorDialog()
                            }

                        } else {

                            val color =
                                Color.parseColor(hex)

                            val swatch =
                                TextView(this).apply {

                                    layoutParams = params

                                    gravity = Gravity.CENTER
                                    textSize = 18f

                                    isClickable = true
                                    isFocusable = true

                                    contentDescription =
                                        "Select color $hex"

                                    setOnClickListener {

                                        if (
                                            getActiveColor() ==
                                            color
                                        ) {
                                            resetSelectedColor()
                                        } else {
                                            applySelectedColor(
                                                color
                                            )
                                        }
                                    }
                                }

                            colorSwatches[color] = swatch

                            cell.addView(swatch)

                            cell.setOnClickListener {
                                swatch.performClick()
                            }
                        }
                    }

                    row.addView(cell)
                }

                container.addView(row)
            }

            updateColorSwatchSelection()
        }

        container.doOnLayout {

            val width = container.width

            if (
                width > 0 &&
                width != previousWidth
            ) {
                previousWidth = width
                buildPalette(width)
            }
        }

        container.addOnLayoutChangeListener {
                _, left, _, right, _, _, _, _, _ ->

            val width = right - left

            if (
                width > 0 &&
                width != previousWidth
            ) {

                previousWidth = width

                container.post {

                    if (
                        container.parent == toolPanelContent &&
                        selectedTool == EditorTool.COLOR
                    ) {
                        buildPalette(width)
                    }
                }
            }
        }
    }

    private fun applySelectedColor(color: Int) {

        when (selectedColorTarget) {

            ColorTarget.PAPER -> {
                paperColor = color
                applyPaperAppearance()
            }

            ColorTarget.TEXT -> {
                selectedTextColor = color
                textColorChosen = true

                editorMessageInput.setTextColor(color)
            }
        }

        updateColorSwatchSelection()
        recordEditorState()
    }

    private fun updateColorSwatchSelection() {

        val activeColor = getActiveColor()

        val displayColor = activeColor ?: when (selectedColorTarget) {
            ColorTarget.PAPER -> Color.WHITE
            ColorTarget.TEXT -> espresso
        }

        colorHexLabel?.text = String.format(
            Locale.ROOT,
            "#%06X",
            displayColor and 0xFFFFFF
        )

        colorSwatches.forEach { (color, swatch) ->

            val selected = color == activeColor

            swatch.isSelected = selected

            swatch.background =
                GradientDrawable().apply {

                    shape = GradientDrawable.OVAL

                    setColor(color)

                    setStroke(
                        dp(if (selected) 2 else 1),
                        if (selected) {
                            Color.parseColor("#943D46")
                        } else {
                            Color.parseColor("#DFD1C5")
                        }
                    )
                }

            swatch.text =
                if (selected) "✓" else ""

            val brightness =
                Color.red(color) * 0.299 +
                        Color.green(color) * 0.587 +
                        Color.blue(color) * 0.114

            swatch.setTextColor(
                if (brightness < 140) {
                    Color.WHITE
                } else {
                    espresso
                }
            )
        }
    }

    // CUSTOM COLOR PICKER

    private fun showCustomColorDialog() {

        val currentColor =
            when (selectedColorTarget) {
                ColorTarget.PAPER ->
                    paperColor ?: Color.WHITE

                ColorTarget.TEXT ->
                    selectedTextColor
            }

        val hsv = FloatArray(3)

        Color.colorToHSV(currentColor, hsv)

        var updating = false

        val container = LinearLayout(this).apply {

            orientation = LinearLayout.VERTICAL

            setPadding(
                dp(20), dp(20),
                dp(20), dp(20)
            )

            background = roundedBackground(
                Color.parseColor("#FFFCF7"),
                26,
                Color.parseColor("#DFD1C5")
            )

            isFocusableInTouchMode = true
        }

        val title = TextView(this).apply {
            text = "Custom Color"
            textSize = 25f
            setTextColor(espresso)

            typeface = Typeface.create(
                "serif",
                Typeface.BOLD
            )

            gravity = Gravity.CENTER
            includeFontPadding = false

            layoutParams = LinearLayout.LayoutParams(
                -1, -2
            ).apply {
                bottomMargin = dp(16)
            }
        }

        container.addView(title)

        val preview = View(this)

        val hex = EditText(this).apply {

            hint = "#RRGGBB"
            setSingleLine(true)
            textSize = 15f

            setTextColor(espresso)
            setHintTextColor(Color.parseColor("#927B6C"))

            typeface = Typeface.create(
                "sans-serif",
                Typeface.NORMAL
            )

            backgroundTintList = null

            background = roundedBackground(
                Color.parseColor("#F7F2EB"),
                12,
                Color.parseColor("#DFD1C5")
            )

            setPadding(dp(14), dp(12), dp(14), dp(12))

            contentDescription = "HEX color code"
        }

        lateinit var field: View
        lateinit var hueBar: View

        fun refresh(updateHex: Boolean) {

            val color = Color.HSVToColor(hsv)

            preview.background =
                GradientDrawable().apply {

                    shape = GradientDrawable.OVAL

                    setColor(color)

                    setStroke(
                        dp(1),
                        Color.parseColor("#BBAEA4")
                    )
                }

            if (updateHex) {

                updating = true

                hex.setText(
                    String.format(
                        Locale.ROOT,
                        "#%06X",
                        color and 0xFFFFFF
                    )
                )

                hex.error = null
                updating = false
            }

            field.invalidate()
            hueBar.invalidate()
        }

        fun picker(isHue: Boolean): View {

            return object : View(this) {

                private val paint =
                    Paint(Paint.ANTI_ALIAS_FLAG)

                override fun onDraw(canvas: Canvas) {

                    super.onDraw(canvas)

                    val pad = dp(10).toFloat()

                    val w =
                        (width - 2 * pad)
                            .coerceAtLeast(1f)

                    val h =
                        (height - 2 * pad)
                            .coerceAtLeast(1f)

                    if (isHue) {

                        paint.shader = LinearGradient(
                            pad,
                            0f,
                            pad + w,
                            0f,
                            rainbowColors(),
                            null,
                            Shader.TileMode.CLAMP
                        )

                        canvas.drawRoundRect(
                            pad,
                            pad,
                            pad + w,
                            pad + h,
                            h / 2,
                            h / 2,
                            paint
                        )

                    } else {

                        val hueColor =
                            Color.HSVToColor(
                                floatArrayOf(
                                    hsv[0], 1f, 1f
                                )
                            )

                        paint.shader = LinearGradient(
                            pad,
                            0f,
                            pad + w,
                            0f,
                            Color.WHITE,
                            hueColor,
                            Shader.TileMode.CLAMP
                        )

                        canvas.drawRect(
                            pad,
                            pad,
                            pad + w,
                            pad + h,
                            paint
                        )

                        paint.shader = LinearGradient(
                            0f,
                            pad,
                            0f,
                            pad + h,
                            Color.TRANSPARENT,
                            Color.BLACK,
                            Shader.TileMode.CLAMP
                        )

                        canvas.drawRect(
                            pad,
                            pad,
                            pad + w,
                            pad + h,
                            paint
                        )
                    }

                    paint.shader = null

                    val x = pad + w *
                            if (isHue) {
                                hsv[0] / 360f
                            } else {
                                hsv[1]
                            }

                    val y = pad + h *
                            if (isHue) {
                                0.5f
                            } else {
                                1f - hsv[2]
                            }

                    paint.color = Color.DKGRAY

                    canvas.drawCircle(
                        x, y, dp(10).toFloat(), paint
                    )

                    paint.color = Color.WHITE

                    canvas.drawCircle(
                        x, y, dp(9).toFloat(), paint
                    )

                    paint.color = Color.HSVToColor(
                        if (isHue) {
                            floatArrayOf(
                                hsv[0], 1f, 1f
                            )
                        } else {
                            hsv
                        }
                    )

                    canvas.drawCircle(
                        x, y, dp(6).toFloat(), paint
                    )
                }

                override fun onTouchEvent(
                    event: MotionEvent
                ): Boolean {

                    when (event.actionMasked) {

                        MotionEvent.ACTION_DOWN,
                        MotionEvent.ACTION_MOVE,
                        MotionEvent.ACTION_UP -> {

                            parent.requestDisallowInterceptTouchEvent(
                                true
                            )

                            val pad = dp(10).toFloat()

                            val x = (
                                    (event.x - pad) /
                                            (width - 2 * pad)
                                                .coerceAtLeast(1f)
                                    ).coerceIn(0f, 1f)

                            val y = (
                                    (event.y - pad) /
                                            (height - 2 * pad)
                                                .coerceAtLeast(1f)
                                    ).coerceIn(0f, 1f)

                            if (isHue) {

                                hsv[0] =
                                    (x * 360f)
                                        .coerceAtMost(359.99f)

                            } else {

                                hsv[1] = x
                                hsv[2] = 1f - y
                            }

                            refresh(true)

                            if (
                                event.actionMasked ==
                                MotionEvent.ACTION_UP
                            ) {

                                parent.requestDisallowInterceptTouchEvent(
                                    false
                                )

                                performClick()
                            }

                            return true
                        }

                        MotionEvent.ACTION_CANCEL -> {

                            parent.requestDisallowInterceptTouchEvent(
                                false
                            )

                            return true
                        }
                    }

                    return super.onTouchEvent(event)
                }

                override fun performClick(): Boolean {
                    super.performClick()
                    return true
                }
            }
        }

        field = picker(false).apply {
            contentDescription =
                "Saturation and brightness"
        }

        hueBar = picker(true).apply {
            contentDescription = "Hue"
        }

        container.addView(
            field,
            LinearLayout.LayoutParams(
                -1, dp(160)
            )
        )

        container.addView(
            hueBar,
            LinearLayout.LayoutParams(
                -1, dp(42)
            )
        )

        val row = LinearLayout(this).apply {

            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL

            layoutParams =
                LinearLayout.LayoutParams(
                    -1, -2
                ).apply {
                    topMargin = dp(8)
                }
        }

        row.addView(
            preview,

            LinearLayout.LayoutParams(
                dp(36), dp(36)
            ).apply {
                marginEnd = dp(12)
            }
        )

        row.addView(
            hex,
            LinearLayout.LayoutParams(
                0, -2, 1f
            )
        )

        container.addView(row)

        fun parseHex(): Int? {

            val value = hex.text.toString()
                .trim()
                .removePrefix("#")

            return if (
                value.matches(
                    Regex("[0-9a-fA-F]{6}")
                )
            ) {
                Color.parseColor("#$value")
            } else {
                null
            }
        }

        hex.addTextChangedListener(
            object : TextWatcher {

                override fun beforeTextChanged(
                    s: CharSequence?,
                    start: Int,
                    count: Int,
                    after: Int
                ) {}

                override fun onTextChanged(
                    s: CharSequence?,
                    start: Int,
                    before: Int,
                    count: Int
                ) {

                    if (!updating) {

                        parseHex()?.let { color ->

                            Color.colorToHSV(
                                color, hsv
                            )

                            hex.error = null

                            refresh(false)
                        }
                    }
                }

                override fun afterTextChanged(
                    s: Editable?
                ) {}
            }
        )

        refresh(true)

// CUSTOM ACTION BUTTONS

        val buttonRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.END

            layoutParams = LinearLayout.LayoutParams(
                -1, -2
            ).apply {
                topMargin = dp(20)
            }
        }

        val cancelButton = Button(this).apply {
            text = "Cancel"
            textSize = 13f
            isAllCaps = false

            setTextColor(Color.parseColor("#943D46"))

            backgroundTintList = null
            stateListAnimator = null

            background = roundedBackground(
                Color.parseColor("#FFFCF7"),
                12,
                Color.parseColor("#943D46")
            )

            minWidth = 0
            minimumWidth = 0

            layoutParams = LinearLayout.LayoutParams(
                dp(84), dp(48)
            ).apply {
                marginEnd = dp(8)
            }
        }

        val applyButton = Button(this).apply {
            text = "Apply"
            textSize = 13f
            isAllCaps = false

            setTextColor(Color.parseColor("#FFF7EF"))

            backgroundTintList = null
            stateListAnimator = null

            background = roundedBackground(
                Color.parseColor("#943D46"),
                12
            )

            minWidth = 0
            minimumWidth = 0

            layoutParams = LinearLayout.LayoutParams(
                dp(84), dp(48)
            )
        }

        buttonRow.addView(cancelButton)
        buttonRow.addView(applyButton)

        container.addView(buttonRow)

// CREATE CUSTOM DIALOG

        val scroll = ScrollView(this).apply {
            isVerticalScrollBarEnabled = false
            addView(container)
        }

        val dialog = AlertDialog.Builder(this)
            .setView(scroll)
            .create()

        cancelButton.setOnClickListener {
            dialog.dismiss()
        }

        applyButton.setOnClickListener {

            val color = parseHex()

            if (color == null) {
                hex.error = "Enter a valid six-digit HEX color."
            } else {
                applySelectedColor(color)
                dialog.dismiss()
            }
        }

        container.requestFocus()

        dialog.show()

        dialog.window?.apply {

            setBackgroundDrawable(
                ColorDrawable(Color.TRANSPARENT)
            )

            setLayout(
                minOf(
                    resources.displayMetrics.widthPixels - dp(40),
                    dp(380)
                ),
                android.view.WindowManager.LayoutParams.WRAP_CONTENT
            )

            addFlags(
                android.view.WindowManager.LayoutParams.FLAG_DIM_BEHIND
            )

            attributes = attributes.apply {
                dimAmount = 0.45f
            }

            setSoftInputMode(
                android.view.WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE or
                        android.view.WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN
            )
        }
    }

    // PAPER TINT OPACITY

    private fun addTintOpacityControl() {

        val label = TextView(this).apply {

            text = "Paper Tint: $paperTintOpacity%"
            textSize = 13f

            setTextColor(brown)

            layoutParams =
                LinearLayout.LayoutParams(
                    -1, -2
                ).apply {
                    topMargin = dp(8)
                }
        }

        val slider = SeekBar(this).apply {

            max = 100
            progress = paperTintOpacity

            contentDescription = "Paper tint opacity"

            progressTintList =
                ColorStateList.valueOf(Color.parseColor("#943D46"))

            thumbTintList =
                ColorStateList.valueOf(Color.parseColor("#943D46"))

            progressBackgroundTintList =
                ColorStateList.valueOf(Color.parseColor("#DFD1C5"))

            layoutParams =
                LinearLayout.LayoutParams(
                    -1, dp(44)
                )

            setOnSeekBarChangeListener(
                object : SeekBar.OnSeekBarChangeListener {

                    override fun onProgressChanged(
                        seekBar: SeekBar?,
                        progress: Int,
                        fromUser: Boolean
                    ) {

                        paperTintOpacity = progress

                        label.text =
                            "Paper Tint: $progress%"

                        applyPaperAppearance()
                    }

                    override fun onStartTrackingTouch(
                        seekBar: SeekBar?
                    ) {}

                    override fun onStopTrackingTouch(seekBar: SeekBar?) {
                        recordEditorState()
                    }
                }
            )
        }

        toolPanelContent.addView(label)
        toolPanelContent.addView(slider)
    }

    private fun addResetColorButton() {

        val button = Button(this).apply {

            text =
                if (
                    selectedColorTarget ==
                    ColorTarget.PAPER
                ) {
                    "Remove Paper Color"
                } else {
                    "Remove Text Color"
                }

            textSize = 13f
            isAllCaps = false

            layoutParams =
                LinearLayout.LayoutParams(
                    -1, dp(44)
                ).apply {
                    topMargin = dp(4)
                }

            setTextColor(brown)

            backgroundTintList =
                ColorStateList.valueOf(taupe)

            setOnClickListener {
                resetSelectedColor()
            }
        }

        toolPanelContent.addView(button)
    }

    private fun resetSelectedColor() {

        when (selectedColorTarget) {

            ColorTarget.PAPER -> {

                paperColor = null
                paperTintOpacity = 40

                applyPaperAppearance()
            }

            ColorTarget.TEXT -> {

                textColorChosen = false
                selectedTextColor = espresso

                editorMessageInput.setTextColor(
                    espresso
                )
            }
        }

        showColorPanel()
        recordEditorState()
    }

    // SHARED PANEL UTILITIES

    private fun showPanelPlaceholder(
        message: String
    ) {

        val placeholder = TextView(this).apply {

            text = message
            textSize = 14f
            gravity = Gravity.CENTER

            setTextColor(brown)

            layoutParams =
                LinearLayout.LayoutParams(-1, -2)

            setPadding(
                dp(16), dp(16),
                dp(16), dp(16)
            )
        }

        toolPanelContent.addView(placeholder)
    }

    private fun roundedBackground(
        color: Int,
        radius: Int,
        strokeColor: Int? = null
    ): GradientDrawable {

        return GradientDrawable().apply {

            setColor(color)

            cornerRadius = dp(radius).toFloat()

            strokeColor?.let {
                setStroke(dp(1), it)
            }
        }
    }

    // BOTTOM NAVIGATION

    private fun highlightSelectedTool() {

        val activeButton = when (selectedTool) {

            EditorTool.TEMPLATE -> paperButton
            EditorTool.COLOR -> colorButton
            EditorTool.TEXT -> textButton
            EditorTool.STICKERS -> stickersButton
            null -> null
        }

        toolbarButtons.forEachIndexed { index, button ->

            val active = button == activeButton

            button.isSelected = active
            button.backgroundTintList = null

            button.background = RippleDrawable(
                ColorStateList.valueOf(
                    Color.parseColor("#18795548")
                ),

                ColorDrawable(Color.TRANSPARENT),

                roundedBackground(
                    Color.WHITE,
                    12
                )
            )

            button.setPadding(
                0, dp(4), 0, dp(4)
            )

            button.gravity = Gravity.CENTER
            button.isAllCaps = false
            button.includeFontPadding = false

            button.setTextColor(
                if (active) Color.parseColor("#943D46") else brown
            )

            button.typeface = Typeface.create(
                "sans-serif-medium",

                if (active) {
                    Typeface.BOLD
                } else {
                    Typeface.NORMAL
                }
            )

            button.textSize = 11f
            button.letterSpacing = 0f

            button.compoundDrawablePadding = dp(4)

            button.compoundDrawableTintList = null

            val icon = ToolbarIconDrawable(
                index,
                active
            )

            icon.setBounds(
                0,
                0,
                dp(48),
                dp(32)
            )

            button.setCompoundDrawables(
                null,
                icon,
                null,
                null
            )
        }
    }

    // CUSTOM BOTTOM NAVIGATION ICONS

    private inner class ToolbarIconDrawable(
        private val iconType: Int,
        private val selected: Boolean
    ) : Drawable() {

        private val paint =
            Paint(Paint.ANTI_ALIAS_FLAG)

        private var drawableAlpha = 255

        override fun draw(canvas: Canvas) {

            canvas.save()

            canvas.translate(
                bounds.left.toFloat(),
                bounds.top.toFloat()
            )

            canvas.scale(
                bounds.width() / 48f,
                bounds.height() / 32f
            )

            if (selected) {

                paint.style = Paint.Style.FILL
                paint.color = Color.parseColor("#EBDCDD")
                paint.alpha = drawableAlpha

                canvas.drawRoundRect(
                    0f,
                    0f,
                    48f,
                    32f,
                    16f,
                    16f,
                    paint
                )
            }

            canvas.translate(12f, 4f)

            paint.color =
                if (selected) Color.parseColor("#943D46") else brown

            paint.alpha = drawableAlpha

            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 1.7f
            paint.strokeCap = Paint.Cap.ROUND
            paint.strokeJoin = Paint.Join.ROUND

            when (iconType) {

                // TEMPLATE
                0 -> {

                    canvas.drawRoundRect(
                        3f,
                        3f,
                        21f,
                        21f,
                        2.5f,
                        2.5f,
                        paint
                    )

                    canvas.drawLine(
                        3f, 9f, 21f, 9f, paint
                    )

                    canvas.drawLine(
                        10f, 9f, 10f, 21f, paint
                    )
                }

                // COLOR
                1 -> {

                    val palette = Path().apply {

                        moveTo(12f, 3f)

                        cubicTo(
                            6f, 3f,
                            3f, 7f,
                            3f, 12f
                        )

                        cubicTo(
                            3f, 17f,
                            7f, 21f,
                            12f, 21f
                        )

                        cubicTo(
                            15f, 21f,
                            16f, 19f,
                            14f, 17f
                        )

                        cubicTo(
                            12f, 15f,
                            14f, 13f,
                            17f, 14f
                        )

                        cubicTo(
                            23f, 16f,
                            23f, 3f,
                            12f, 3f
                        )

                        close()
                    }

                    canvas.drawPath(palette, paint)

                    paint.style = Paint.Style.FILL

                    canvas.drawCircle(
                        8f, 8f, 1.4f, paint
                    )

                    canvas.drawCircle(
                        13f, 7f, 1.4f, paint
                    )

                    canvas.drawCircle(
                        17.5f, 9f, 1.4f, paint
                    )

                    canvas.drawCircle(
                        7f, 13f, 1.4f, paint
                    )
                }

                // TEXT
                2 -> {

                    canvas.drawLine(
                        4f, 4f, 20f, 4f, paint
                    )

                    canvas.drawLine(
                        4f, 4f, 4f, 7f, paint
                    )

                    canvas.drawLine(
                        20f, 4f, 20f, 7f, paint
                    )

                    canvas.drawLine(
                        12f, 4f, 12f, 20f, paint
                    )

                    canvas.drawLine(
                        8f, 20f, 16f, 20f, paint
                    )
                }

                // STICKERS
                3 -> {

                    val sticker = Path().apply {

                        moveTo(6f, 3f)
                        lineTo(18f, 3f)

                        quadTo(
                            21f, 3f,
                            21f, 6f
                        )

                        lineTo(21f, 14f)
                        lineTo(14f, 21f)
                        lineTo(6f, 21f)

                        quadTo(
                            3f, 21f,
                            3f, 18f
                        )

                        lineTo(3f, 6f)

                        quadTo(
                            3f, 3f,
                            6f, 3f
                        )

                        close()
                    }

                    canvas.drawPath(
                        sticker, paint
                    )

                    val fold = Path().apply {

                        moveTo(14f, 21f)
                        lineTo(14f, 17f)

                        quadTo(
                            14f, 14f,
                            17f, 14f
                        )

                        lineTo(21f, 14f)
                    }

                    canvas.drawPath(
                        fold, paint
                    )

                    paint.style = Paint.Style.FILL

                    canvas.drawCircle(
                        8f, 9f, 1.1f, paint
                    )

                    canvas.drawCircle(
                        16f, 9f, 1.1f, paint
                    )

                    paint.style = Paint.Style.STROKE

                    canvas.drawArc(
                        8f,
                        9f,
                        16f,
                        16f,
                        20f,
                        140f,
                        false,
                        paint
                    )
                }

                // SAVE
                4 -> {

                    val disk = Path().apply {

                        moveTo(4f, 3f)
                        lineTo(17f, 3f)
                        lineTo(21f, 7f)
                        lineTo(21f, 20f)

                        quadTo(
                            21f, 21f,
                            20f, 21f
                        )

                        lineTo(4f, 21f)

                        quadTo(
                            3f, 21f,
                            3f, 20f
                        )

                        lineTo(3f, 4f)

                        quadTo(
                            3f, 3f,
                            4f, 3f
                        )

                        close()
                    }

                    canvas.drawPath(
                        disk, paint
                    )

                    canvas.drawRect(
                        7f,
                        3f,
                        16f,
                        9f,
                        paint
                    )

                    canvas.drawRoundRect(
                        7f,
                        13f,
                        17f,
                        21f,
                        1f,
                        1f,
                        paint
                    )
                }
            }

            canvas.restore()
        }

        override fun getIntrinsicWidth() = dp(48)

        override fun getIntrinsicHeight() = dp(32)

        override fun setAlpha(alpha: Int) {

            drawableAlpha =
                alpha.coerceIn(0, 255)

            invalidateSelf()
        }

        override fun setColorFilter(
            colorFilter: ColorFilter?
        ) {

            paint.colorFilter = colorFilter

            invalidateSelf()
        }

        @Suppress("DEPRECATION")
        override fun getOpacity() =
            PixelFormat.TRANSLUCENT
    }

    // DENSITY CONVERSION

    private fun dp(value: Int): Int {

        return (
                value * resources.displayMetrics.density
                ).toInt()
    }
}