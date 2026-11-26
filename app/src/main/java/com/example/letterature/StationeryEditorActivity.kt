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

class StationeryEditorActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_DRAFT_ID = "extra_draft_id"
    }

    private lateinit var rootLayout: LinearLayout
    private lateinit var editorWorkspace: FrameLayout
    private lateinit var stationeryCanvas: FrameLayout
    private lateinit var templateBackground: ImageView
    private lateinit var paperColorLayer: View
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

    private data class TemplateCategory(
        val name: String,
        val templates: List<String>
    )

    private var templateCategories =
        emptyList<TemplateCategory>()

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

                    openLetterPreview(
                        recipientName,
                        recipientAddress
                    )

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

        initializeViews()
        setupWindowInsets()
        setupCanvas()
        setupFontSizeSlider()
        setupListeners()
        setupPanelHandle()

        loadTemplateCategories()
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
            alignment = textAlignmentIndex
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

                    alignment = draft.alignment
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
                    isFavorite = false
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

        editorMessageInput.setTextColor(selectedTextColor)

        templateBackground.scaleType =
            ImageView.ScaleType.FIT_CENTER

        customizationPanel.background =
            GradientDrawable().apply {
                setColor(panelColor)

                cornerRadii = floatArrayOf(
                    dp(16).toFloat(), dp(16).toFloat(),
                    dp(16).toFloat(), dp(16).toFloat(),
                    0f, 0f, 0f, 0f
                )
            }

        handleIndicator.background =
            roundedBackground(mutedBrown, 4)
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

    private fun applyFontSize(size: Int) {
        selectedFontSize = size.coerceIn(
            minimumFontSize,
            maximumFontSize
        )

        editorMessageInput.setTextSize(
            TypedValue.COMPLEX_UNIT_SP,
            selectedFontSize.toFloat()
        )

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

            paint.color = brown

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

        editorSendButton.setOnClickListener {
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
                        dp(133)
                ).coerceAtLeast(1)
    }

    private fun getDefaultPanelHeight(): Int {
        val preferredHeight = when (selectedTool) {
            EditorTool.TEMPLATE ->
                getThumbnailSize() * 2 + dp(108)

            EditorTool.COLOR -> dp(340)

            EditorTool.TEXT -> dp(190)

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

                showPanelPlaceholder(
                    "Your sticker collection will appear here."
                )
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
                text = font.name
                textSize = 18f
                typeface = font.face

                gravity = Gravity.CENTER
                includeFontPadding = true
                setSingleLine(true)

                minWidth = dp(88)

                setPadding(
                    dp(16), dp(4),
                    dp(16), dp(4)
                )

                layoutParams =
                    LinearLayout.LayoutParams(
                        -2, dp(56)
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
        fontCards.forEach { (id, card) ->

            val active = id == selectedFontId

            card.isSelected = active

            card.setTextColor(
                if (active) Color.WHITE else brown
            )

            card.background = RippleDrawable(
                ColorStateList.valueOf(
                    Color.parseColor("#22795548")
                ),

                roundedBackground(
                    if (active) brown else paperWhite,
                    14,
                    if (active) brown else taupe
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
            gravity = Gravity.CENTER

            layoutParams =
                LinearLayout.LayoutParams(
                    -2, dp(52)
                ).apply {
                    gravity = Gravity.CENTER_HORIZONTAL
                    topMargin = dp(8)
                }

            background = roundedBackground(
                paperWhite, 18
            )

            setPadding(
                dp(4), dp(4), dp(4), dp(4)
            )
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
                        dp(44), dp(44)
                    ).apply {
                        marginStart = dp(3)
                        marginEnd = dp(3)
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
                    Color.parseColor("#22795548")
                ),
                roundedBackground(
                    if (active) {
                        brown
                    } else {
                        Color.TRANSPARENT
                    },
                    12
                ),
                null
            )

            val iconColor = when {
                !supported -> Color.GRAY
                active -> Color.WHITE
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

            val folders = entries
                .filterNot { isImageFile(it) }
                .sortedWith(
                    compareBy<String> {
                        if (it.equals("gradient", true)) {
                            0
                        } else {
                            1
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
                    dp(24) -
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

            layoutParams =
                LinearLayout.LayoutParams(
                    -1, dp(38)
                ).apply {
                    bottomMargin = dp(8)
                }

            isClickable = true
            isFocusable = true

            contentDescription = "Blank stationery"
        }

        val label = TextView(this).apply {

            text = "Blank Stationery"
            textSize = 13f
            gravity = Gravity.CENTER

            setTextColor(brown)

            layoutParams =
                FrameLayout.LayoutParams(-1, -1)
        }

        card.addView(label)

        card.setOnClickListener {
            applyBlankTemplate()
        }

        templateCards["__blank__"] = card

        toolPanelContent.addView(card)
    }

    private fun addCategoryHeading(name: String) {

        val heading = TextView(this).apply {

            text = name
            textSize = 14f

            setTextColor(brown)
            setTypeface(typeface, Typeface.BOLD)

            layoutParams =
                LinearLayout.LayoutParams(
                    -1, -2
                ).apply {
                    topMargin = dp(8)
                    bottomMargin = dp(8)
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

        templateCards.forEach { (path, card) ->

            val selected = path == active

            card.isSelected = selected

            card.background = GradientDrawable().apply {

                cornerRadius = dp(8).toFloat()

                setColor(
                    if (path == "__blank__") {
                        Color.WHITE
                    } else {
                        Color.TRANSPARENT
                    }
                )

                setStroke(
                    dp(if (selected) 3 else 1),
                    if (selected) brown else taupe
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

        addCategoryHeading(
            if (selectedColorTarget == ColorTarget.PAPER) {
                "Paper Color"
            } else {
                "Text Color"
            }
        )

        addColorPalette()

        if (
            selectedColorTarget == ColorTarget.PAPER &&
            selectedTemplate != null
        ) {
            addTintOpacityControl()
        }

        addResetColorButton()
        updateColorSwatchSelection()
    }

    private fun addColorTargetButtons() {

        val row = LinearLayout(this).apply {

            orientation = LinearLayout.HORIZONTAL

            layoutParams =
                LinearLayout.LayoutParams(
                    -1, -2
                ).apply {
                    bottomMargin = dp(4)
                }
        }

        listOf(
            ColorTarget.PAPER to "Paper Color",
            ColorTarget.TEXT to "Text Color"
        ).forEach { (target, label) ->

            val button = Button(this).apply {

                text = label
                textSize = 12f
                isAllCaps = false

                layoutParams =
                    LinearLayout.LayoutParams(
                        0, dp(44), 1f
                    ).apply {
                        marginStart = dp(4)
                        marginEnd = dp(4)
                    }

                setTextColor(espresso)

                backgroundTintList =
                    ColorStateList.valueOf(
                        if (selectedColorTarget == target) {
                            taupe
                        } else {
                            paperWhite
                        }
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
                (availableWidth / dp(44))
                    .coerceIn(1, 12)

            val cellWidth =
                availableWidth / columns

            val swatchSize = minOf(
                dp(44),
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

        colorSwatches.forEach { (color, swatch) ->

            val selected = color == activeColor

            swatch.isSelected = selected

            swatch.background =
                GradientDrawable().apply {

                    shape = GradientDrawable.OVAL

                    setColor(color)

                    setStroke(
                        dp(if (selected) 3 else 1),

                        if (selected) {
                            brown
                        } else {
                            Color.parseColor("#BBAEA4")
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
                dp(16), dp(8),
                dp(16), dp(16)
            )

            isFocusableInTouchMode = true
        }

        val preview = View(this)

        val hex = EditText(this).apply {

            hint = "#RRGGBB"
            setSingleLine(true)
            textSize = 16f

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

        val scroll = ScrollView(this).apply {
            addView(container)
        }

        val dialog = AlertDialog.Builder(this)
            .setTitle("Custom Color")
            .setView(scroll)
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Apply", null)
            .create()

        dialog.setOnShowListener {

            dialog.getButton(
                AlertDialog.BUTTON_POSITIVE
            ).setOnClickListener {

                val color = parseHex()

                if (color == null) {

                    hex.error =
                        "Enter a valid six-digit HEX color."

                } else {

                    applySelectedColor(color)
                    dialog.dismiss()
                }
            }
        }

        dialog.window?.setSoftInputMode(
            android.view.WindowManager.LayoutParams
                .SOFT_INPUT_STATE_ALWAYS_HIDDEN
        )

        container.requestFocus()

        dialog.show()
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
                ColorStateList.valueOf(brown)

            thumbTintList =
                ColorStateList.valueOf(brown)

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
                if (active) espresso else brown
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
                paint.color = brown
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
                if (selected) Color.WHITE else brown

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