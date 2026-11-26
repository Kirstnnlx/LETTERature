package com.example.letterature

import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.doOnLayout
import kotlin.math.roundToInt
import android.content.Intent
import android.text.InputType
import android.widget.EditText
import androidx.appcompat.app.AlertDialog
import com.example.letterature.model.LetterMapper
import com.example.letterature.model.LetterProtocol
import java.util.UUID
import com.example.letterature.bluetooth.BluetoothConnectionManager

class LetterPreviewActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_EDITOR_STATE = "extra_editor_state"
        const val EXTRA_CANVAS_SIZE = "extra_canvas_size"
    }

    private lateinit var rootLayout: LinearLayout

    private lateinit var previewCanvas: FrameLayout
    private lateinit var templateBackground: ImageView
    private lateinit var paperColorLayer: View
    private lateinit var messageText: TextView

    private lateinit var recipientCard: LinearLayout
    private lateinit var recipientInitial: TextView
    private lateinit var recipientNameText: TextView
    private lateinit var recipientConnectionStatus: TextView

    private lateinit var previewSubtitle: TextView
    private lateinit var previewTransferInfo: TextView

    private lateinit var backButton: Button
    private lateinit var editNoteButton: Button
    private lateinit var confirmSendButton: Button

    private val espresso = Color.parseColor("#382B25")
    private val brown = Color.parseColor("#795548")
    private val rose = Color.parseColor("#BD365E")
    private val softPink = Color.parseColor("#EBC7CD")
    private val taupe = Color.parseColor("#D8C8BE")

    private var editorState: EditorState? = null
    private var originalCanvasSize = 0

    private lateinit var connectionManager: BluetoothConnectionManager

    private var recipientName: String? = null
    private var recipientAddress: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge()
        setContentView(R.layout.activity_letter_preview)

        connectionManager =
            BluetoothConnectionManager.getInstance(this)

        initializeViews()
        setupWindowInsets()
        setupAppearance()
        setupListeners()
        receiveEditorState()
        receiveRecipientInformation()
        setupCanvas()
    }

    // INITIALIZE VIEWS

    private fun initializeViews() {

        rootLayout = findViewById(R.id.main)

        previewCanvas = findViewById(R.id.previewCanvas)
        templateBackground =
            findViewById(R.id.previewTemplateBackground)

        paperColorLayer =
            findViewById(R.id.previewPaperColorLayer)

        messageText =
            findViewById(R.id.previewMessageText)

        recipientCard = findViewById(R.id.recipientCard)
        recipientInitial = findViewById(R.id.recipientInitial)
        recipientNameText = findViewById(R.id.recipientNameText)

        recipientConnectionStatus =
            findViewById(R.id.recipientConnectionStatus)

        previewSubtitle = findViewById(R.id.previewSubtitle)
        previewTransferInfo = findViewById(R.id.previewTransferInfo)

        backButton = findViewById(R.id.previewBackButton)
        editNoteButton = findViewById(R.id.editNoteButton)
        confirmSendButton = findViewById(R.id.confirmSendButton)
    }

    // WINDOW INSETS

    private fun setupWindowInsets() {

        ViewCompat.setOnApplyWindowInsetsListener(rootLayout) { view, insets ->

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

    // SCREEN APPEARANCE

    private fun setupAppearance() {

        recipientCard.background = GradientDrawable().apply {
            setColor(Color.WHITE)
            cornerRadius = dp(20).toFloat()
            setStroke(dp(1), taupe)
        }

        recipientInitial.background = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(softPink)
        }

        recipientInitial.setTextColor(rose)

        recipientNameText.text = "No recipient selected"

        recipientConnectionStatus.text = "Connection checked before sending"
        recipientConnectionStatus.setTextColor(brown)

        previewSubtitle.text = "This is how your note will look"

        previewTransferInfo.text = "Send your note via Bluetooth"

        confirmSendButton.isEnabled = false
        confirmSendButton.alpha = 0.5f
    }

    // BUTTON LISTENERS

    private fun setupListeners() {

        backButton.setOnClickListener {
            finish()
        }

        editNoteButton.setOnClickListener {
            finish()
        }

        confirmSendButton.setOnClickListener {

            showSendConfirmation()
        }
    }

    private fun showSendConfirmation() {

        val state = editorState ?: return
        val selectedRecipient = recipientName ?: return

        if (state.message.isBlank()) {

            Toast.makeText(
                this,
                "Your note is empty.",
                Toast.LENGTH_SHORT
            ).show()

            return
        }

        if (!isRecipientConnected()) {

            updateRecipientCard()

            Toast.makeText(
                this,
                "Recipient disconnected. Please reconnect.",
                Toast.LENGTH_LONG
            ).show()

            return
        }

        val container = LinearLayout(this).apply {

            orientation = LinearLayout.VERTICAL

            setPadding(
                dp(24),
                dp(12),
                dp(24),
                dp(8)
            )
        }

        val senderInput = EditText(this).apply {

            hint = "Your name"

            inputType =
                InputType.TYPE_CLASS_TEXT or
                        InputType.TYPE_TEXT_FLAG_CAP_WORDS

            setSingleLine(true)
        }

        container.addView(senderInput)

        val dialog = AlertDialog.Builder(this)

            .setTitle("Send your note")

            .setMessage(
                "Send your note to $selectedRecipient?"
            )

            .setView(container)

            .setNegativeButton("Cancel", null)

            .setPositiveButton("Send", null)

            .create()

        dialog.show()

        dialog.getButton(
            AlertDialog.BUTTON_POSITIVE
        ).apply {

            setTextColor(rose)

            setOnClickListener {

                val senderName =
                    senderInput.text.toString().trim()

                if (senderName.isBlank()) {

                    senderInput.error = "Enter your name"

                    return@setOnClickListener
                }

                if (!isRecipientConnected()) {

                    dialog.dismiss()

                    updateRecipientCard()

                    Toast.makeText(
                        this@LetterPreviewActivity,
                        "Recipient disconnected. Please reconnect.",
                        Toast.LENGTH_LONG
                    ).show()

                    return@setOnClickListener
                }

                dialog.dismiss()

                returnConfirmedLetter(
                    senderName,
                    selectedRecipient
                )
            }
        }
    }

    private fun returnConfirmedLetter(
        senderName: String,
        recipientName: String
    ) {

        val state = editorState ?: return

        val address = recipientAddress ?: return

        if (!isRecipientConnected()) {

            updateRecipientCard()

            Toast.makeText(
                this,
                "Recipient is no longer connected.",
                Toast.LENGTH_LONG
            ).show()

            return
        }

        val draftId = intent.getStringExtra(
            "extra_draft_id"
        )

        val letterId =
            draftId ?: UUID.randomUUID().toString()

        val createdAt = intent.getLongExtra(
            "extra_draft_created_at",
            System.currentTimeMillis()
        )

        val letter = LetterMapper.fromEditorState(

            state = state,

            senderName = senderName,

            recipientName = recipientName,

            id = letterId,

            createdAt = createdAt
        )

        val encodedLetter =
            LetterProtocol.encode(letter)

        val resultIntent = Intent().apply {

            putExtra(
                LetterComposerActivity.EXTRA_LETTER,
                encodedLetter
            )

            putExtra(
                BluetoothRadarActivity.EXTRA_RECIPIENT_ADDRESS,
                address
            )

            putExtra(
                BluetoothRadarActivity.EXTRA_RECIPIENT_NAME,
                recipientName
            )
        }

        setResult(
            RESULT_OK,
            resultIntent
        )

        finish()
    }

    // RECEIVE CUSTOMIZED LETTER DATA

    @Suppress("DEPRECATION")
    private fun receiveEditorState() {

        editorState = if (
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
        ) {
            intent.getSerializableExtra(
                EXTRA_EDITOR_STATE,
                EditorState::class.java
            )
        } else {
            intent.getSerializableExtra(
                EXTRA_EDITOR_STATE
            ) as? EditorState
        }

        originalCanvasSize = intent.getIntExtra(
            EXTRA_CANVAS_SIZE,
            0
        )

        val state = editorState

        if (state == null) {

            Toast.makeText(
                this,
                "Unable to load letter preview",
                Toast.LENGTH_SHORT
            ).show()

            finish()
            return
        }

        renderLetter(state)
    }

    private fun receiveRecipientInformation() {

        recipientName = intent.getStringExtra(
            BluetoothRadarActivity.EXTRA_RECIPIENT_NAME
        )

        recipientAddress = intent.getStringExtra(
            BluetoothRadarActivity.EXTRA_RECIPIENT_ADDRESS
        )

        updateRecipientCard()
    }

    private fun isRecipientConnected(): Boolean {

        val address = recipientAddress ?: return false

        return connectionManager.getConnectedDeviceAddress() ==
                address
    }

    private fun updateRecipientCard() {

        val name = recipientName

        if (
            name.isNullOrBlank() ||
            recipientAddress.isNullOrBlank()
        ) {

            recipientInitial.text = "?"

            recipientNameText.text =
                "No recipient selected"

            recipientConnectionStatus.text =
                "Select a recipient first"

            recipientConnectionStatus.setTextColor(brown)

            confirmSendButton.isEnabled = false
            confirmSendButton.alpha = 0.5f

            return
        }

        recipientInitial.text =
            name.take(1).uppercase()

        recipientNameText.text = name

        val connected = isRecipientConnected()

        if (connected) {

            recipientConnectionStatus.text =
                "Connected via Bluetooth"

            recipientConnectionStatus.setTextColor(
                Color.parseColor("#388E3C")
            )

            previewTransferInfo.text =
                "Ready to send your note via Bluetooth"

        } else {

            recipientConnectionStatus.text =
                "Recipient disconnected"

            recipientConnectionStatus.setTextColor(
                Color.parseColor("#B84545")
            )

            previewTransferInfo.text =
                "Return to the editor to reconnect"
        }

        confirmSendButton.isEnabled = connected

        confirmSendButton.alpha =
            if (connected) 1f else 0.5f
    }

    override fun onResume() {
        super.onResume()

        updateRecipientCard()
    }

    // RESPONSIVE SQUARE CANVAS

    private fun setupCanvas() {

        val parent = previewCanvas.parent as View

        parent.doOnLayout {

            val availableWidth =
                parent.width -
                        parent.paddingLeft -
                        parent.paddingRight

            val canvasSize = minOf(
                availableWidth,
                dp(420)
            )

            if (canvasSize <= 0) return@doOnLayout

            previewCanvas.layoutParams =
                previewCanvas.layoutParams.apply {
                    width = canvasSize
                    height = canvasSize
                }

            editorState?.let { state ->

                val scale = if (originalCanvasSize > 0) {
                    canvasSize.toFloat() /
                            originalCanvasSize.toFloat()
                } else {
                    1f
                }

                messageText.textSize =
                    state.fontSize * scale

                val margin =
                    (dp(24) * scale).roundToInt()

                val params =
                    messageText.layoutParams as FrameLayout.LayoutParams

                params.setMargins(
                    margin,
                    margin,
                    margin,
                    margin
                )

                messageText.layoutParams = params
            }
        }
    }

    // RENDER CUSTOMIZED LETTER

    private fun renderLetter(state: EditorState) {

        renderTemplate(state)
        renderPaperColor(state)
        renderText(state)
    }

    // STATIONERY TEMPLATE

    private fun renderTemplate(state: EditorState) {

        templateBackground.setImageDrawable(null)
        templateBackground.clearColorFilter()

        val template = state.template

        if (template.isNullOrBlank()) {

            previewCanvas.setBackgroundColor(Color.WHITE)
            previewCanvas.elevation = dp(2).toFloat()

            return
        }

        try {

            val bitmap = assets.open("templates/$template").use { stream ->
                BitmapFactory.decodeStream(stream)
            } ?: throw IllegalStateException("Invalid template")

            templateBackground.setImageBitmap(bitmap)

            previewCanvas.setBackgroundColor(Color.TRANSPARENT)
            previewCanvas.elevation = 0f

        } catch (exception: Exception) {

            previewCanvas.setBackgroundColor(Color.WHITE)
            previewCanvas.elevation = dp(2).toFloat()

            Toast.makeText(
                this,
                "Unable to load stationery template",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    // PAPER COLOR AND TINT

    private fun renderPaperColor(state: EditorState) {

        templateBackground.clearColorFilter()

        paperColorLayer.setBackgroundColor(
            Color.TRANSPARENT
        )

        val paperColor = state.paperColor

        if (templateBackground.drawable == null) {

            previewCanvas.setBackgroundColor(
                paperColor ?: Color.WHITE
            )

            return
        }

        if (paperColor != null) {

            val opacity = (
                    state.paperTintOpacity
                        .coerceIn(0, 100) / 100f * 255
                    ).roundToInt()

            val tintColor = Color.argb(
                opacity,
                Color.red(paperColor),
                Color.green(paperColor),
                Color.blue(paperColor)
            )

            templateBackground.setColorFilter(
                tintColor,
                PorterDuff.Mode.SRC_ATOP
            )
        }
    }

    // TEXT FORMATTING

    private fun renderText(state: EditorState) {

        messageText.text = state.message

        messageText.setTextColor(state.textColor)

        messageText.textSize = state.fontSize.toFloat()

        val baseTypeface = loadTypeface(state.fontId)

        val supportsBold = state.fontId in setOf(
            "builtin/classic",
            "builtin/modern",
            "builtin/minimal"
        )

        val useBold = state.bold && supportsBold

        val style = when {
            useBold && state.italic -> Typeface.BOLD_ITALIC
            useBold -> Typeface.BOLD
            state.italic -> Typeface.ITALIC
            else -> Typeface.NORMAL
        }

        messageText.setTypeface(
            baseTypeface,
            style
        )

        messageText.paintFlags = if (state.underline) {

            messageText.paintFlags or
                    Paint.UNDERLINE_TEXT_FLAG

        } else {

            messageText.paintFlags and
                    Paint.UNDERLINE_TEXT_FLAG.inv()
        }

        val horizontalGravity = when (state.alignment) {
            0 -> Gravity.LEFT
            2 -> Gravity.RIGHT
            else -> Gravity.CENTER_HORIZONTAL
        }

        messageText.gravity =
            horizontalGravity or Gravity.CENTER_VERTICAL
    }

    // LOAD BUILT-IN AND CUSTOM FONTS

    private fun loadTypeface(fontId: String): Typeface {

        return when (fontId) {

            "builtin/classic" ->
                Typeface.create(
                    "serif",
                    Typeface.NORMAL
                )

            "builtin/modern" ->
                Typeface.create(
                    "sans-serif",
                    Typeface.NORMAL
                )

            "builtin/typewriter" ->
                Typeface.create(
                    "monospace",
                    Typeface.NORMAL
                )

            "builtin/poster" ->
                Typeface.create(
                    "sans-serif-black",
                    Typeface.NORMAL
                )

            "builtin/minimal" ->
                Typeface.create(
                    "sans-serif-light",
                    Typeface.NORMAL
                )

            else -> {
                try {
                    Typeface.createFromAsset(
                        assets,
                        fontId
                    )
                } catch (exception: Exception) {
                    Typeface.SERIF
                }
            }
        }
    }

    // DP CONVERSION

    private fun dp(value: Int): Int {

        return (
                value * resources.displayMetrics.density
                ).roundToInt()
    }
}
