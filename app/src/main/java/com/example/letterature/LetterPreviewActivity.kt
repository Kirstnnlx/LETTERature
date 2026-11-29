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
import android.util.TypedValue
import com.example.letterature.data.local.UserPreferences
import androidx.core.view.WindowInsetsControllerCompat
import android.graphics.drawable.ColorDrawable
import android.view.WindowManager
import android.content.res.ColorStateList
import android.widget.ScrollView
import androidx.appcompat.widget.AppCompatButton
import androidx.appcompat.widget.AppCompatEditText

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
    private val rose = Color.parseColor("#943D46")
    private val softPink = Color.parseColor("#EBDCDD")
    private val taupe = Color.parseColor("#DFD1C5")
    private val sageGreen = Color.parseColor("#527048")
    private val mutedBrown = Color.parseColor("#927B6C")

    private var editorState: EditorState? = null

    private val referenceCanvasSize = 280
    private val referenceTextMargin = 24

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

        WindowInsetsControllerCompat(
            window,
            window.decorView
        ).apply {
            isAppearanceLightStatusBars = true
            isAppearanceLightNavigationBars = true
        }

        // Warm ivory recipient card.

        recipientCard.background = GradientDrawable().apply {

            setColor(
                Color.parseColor("#FFFCF7")
            )

            cornerRadius = dp(18).toFloat()

            setStroke(dp(1), taupe)
        }

        // Vintage recipient illustration.

        recipientInitial.text = ""

        recipientInitial.setBackgroundResource(
            R.drawable.ic_preview_recipient
        )

        recipientNameText.text = "No recipient selected"

        recipientNameText.setTextColor(espresso)

        recipientConnectionStatus.text =
            "Not connected"

        recipientConnectionStatus.setTextColor(
            mutedBrown
        )

        // Preview introduction.

        previewSubtitle.text =
            "A little piece of you, ready to travel."

        previewSubtitle.setTextColor(mutedBrown)

        previewTransferInfo.text =
            "Sent directly, no internet needed."

        previewTransferInfo.setTextColor(mutedBrown)

        // Bottom action buttons.

        editNoteButton.backgroundTintList = null

        confirmSendButton.backgroundTintList = null

        setCenteredButtonIcon(
            editNoteButton,
            "Edit note",
            R.drawable.ic_preview_edit
        )

        setCenteredButtonIcon(
            confirmSendButton,
            "Send letter",
            R.drawable.ic_preview_send
        )

        confirmSendButton.isEnabled = false

        confirmSendButton.alpha = 0.5f
    }


    private fun setCenteredButtonIcon(
        button: Button,
        label: String,
        iconResId: Int
    ) {

        val icon = androidx.core.content.ContextCompat
            .getDrawable(this, iconResId)
            ?.mutate() ?: return

        icon.setBounds(
            0,
            0,
            dp(18),
            dp(18)
        )

        val buttonText = android.text.SpannableString(
            "\uFFFC\u00A0\u00A0$label"
        )

        buttonText.setSpan(
            android.text.style.ImageSpan(
                icon,
                android.text.style.DynamicDrawableSpan.ALIGN_CENTER
            ),
            0,
            1,
            android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
        )

        button.setCompoundDrawablesRelative(
            null,
            null,
            null,
            null
        )

        button.compoundDrawablePadding = 0

        button.gravity = Gravity.CENTER

        button.isAllCaps = false

        button.setSingleLine(true)

        button.includeFontPadding = false

        button.text = buttonText

        button.contentDescription = label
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

        // DIALOG CONTAINER

        val container = LinearLayout(this).apply {

            orientation = LinearLayout.VERTICAL

            gravity = Gravity.CENTER_HORIZONTAL

            setPadding(
                dp(22),
                dp(12),
                dp(22),
                dp(24)
            )

            background = GradientDrawable().apply {

                setColor(Color.parseColor("#FFFCF7"))

                cornerRadius = dp(28).toFloat()

                setStroke(
                    dp(1),
                    Color.parseColor("#DFD1C5")
                )
            }
        }

        val scrollContainer = ScrollView(this).apply {

            isFillViewport = true

            isVerticalScrollBarEnabled = false

            overScrollMode = View.OVER_SCROLL_NEVER

            addView(container)
        }

        val dialog = AlertDialog.Builder(this)
            .setView(scrollContainer)
            .create()

        // CLOSE BUTTON

        val closeRow = LinearLayout(this).apply {

            orientation = LinearLayout.HORIZONTAL

            gravity = Gravity.END

            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(40)
            )
        }

        val closeButton = AppCompatButton(this).apply {

            layoutParams = LinearLayout.LayoutParams(
                dp(40),
                dp(40)
            )

            text = "×"

            textSize = 26f

            setTextColor(mutedBrown)

            gravity = Gravity.CENTER

            minWidth = 0
            minHeight = 0
            minimumWidth = 0
            minimumHeight = 0

            setPadding(0, 0, 0, 0)

            background = ColorDrawable(Color.TRANSPARENT)

            stateListAnimator = null

            contentDescription = "Close confirmation"

            setOnClickListener {
                dialog.dismiss()
            }
        }

        closeRow.addView(closeButton)

        container.addView(closeRow)

        // VINTAGE ENVELOPE ILLUSTRATION

        val envelopeImage = ImageView(this).apply {

            layoutParams = LinearLayout.LayoutParams(
                dp(190),
                dp(112)
            )

            setImageResource(
                R.drawable.ic_send_confirmation
            )

            scaleType = ImageView.ScaleType.FIT_CENTER

            importantForAccessibility =
                View.IMPORTANT_FOR_ACCESSIBILITY_NO
        }

        container.addView(envelopeImage)

        // DIALOG TITLE

        val titleText = TextView(this).apply {

            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {

                topMargin = dp(12)
            }

            text = "Ready to send?"

            textSize = 27f

            typeface = Typeface.create(
                "serif",
                Typeface.BOLD
            )

            setTextColor(espresso)

            gravity = Gravity.CENTER
        }

        container.addView(titleText)

        // COMBINED TO AND FROM CARD

        val mailingCard = LinearLayout(this).apply {

            orientation = LinearLayout.VERTICAL

            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {

                topMargin = dp(22)
            }

            setPadding(
                dp(14),
                dp(14),
                dp(14),
                dp(16)
            )

            background = GradientDrawable().apply {

                setColor(
                    Color.parseColor("#F5EEE4")
                )

                cornerRadius = dp(18).toFloat()

                setStroke(
                    dp(1),
                    Color.parseColor("#DFD1C5")
                )
            }
        }

        val recipientRow = LinearLayout(this).apply {

            orientation = LinearLayout.HORIZONTAL

            gravity = Gravity.CENTER_VERTICAL

            isBaselineAligned = false

            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }
        // RECIPIENT ILLUSTRATION

        val recipientIcon = ImageView(this).apply {

            layoutParams = LinearLayout.LayoutParams(
                dp(48),
                dp(48)
            )

            setImageResource(
                R.drawable.ic_preview_recipient
            )

            scaleType = ImageView.ScaleType.FIT_CENTER

            importantForAccessibility =
                View.IMPORTANT_FOR_ACCESSIBILITY_NO
        }

        recipientRow.addView(recipientIcon)

        // RECIPIENT DETAILS

        val recipientDetails = LinearLayout(this).apply {

            orientation = LinearLayout.VERTICAL

            layoutParams = LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT,
                1f
            ).apply {

                marginStart = dp(10)
                marginEnd = dp(6)
            }
        }

        val toLabel = TextView(this).apply {

            text = "TO"

            textSize = 10f

            letterSpacing = 0.12f

            setTextColor(mutedBrown)
        }

        recipientDetails.addView(toLabel)

        val recipientValue = TextView(this).apply {

            text = selectedRecipient

            textSize = 19f

            typeface = Typeface.create(
                "serif",
                Typeface.BOLD
            )

            setTextColor(espresso)

            maxLines = 2

            ellipsize = android.text.TextUtils.TruncateAt.END
        }

        recipientDetails.addView(recipientValue)

        val connectionLabel = TextView(this).apply {

            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )

            text = "●  Connected"

            textSize = 11f

            setTextColor(sageGreen)

            setPadding(0, dp(4), 0, 0)
        }

        recipientDetails.addView(connectionLabel)

        recipientRow.addView(recipientDetails)

        val bluetoothIcon = ImageView(this).apply {

            layoutParams = LinearLayout.LayoutParams(
                dp(26),
                dp(26)
            )

            setImageResource(R.drawable.ic_bluetooth_radar)

            scaleType = ImageView.ScaleType.FIT_CENTER

            importantForAccessibility =
                View.IMPORTANT_FOR_ACCESSIBILITY_NO
        }

        recipientRow.addView(bluetoothIcon)

        mailingCard.addView(recipientRow)

        // DIVIDER

        val divider = View(this).apply {

            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(1)
            ).apply {

                topMargin = dp(14)

                bottomMargin = dp(14)
            }

            setBackgroundColor(
                Color.parseColor("#DFD1C5")
            )
        }

        mailingCard.addView(divider)

        // FROM LABEL

        val fromLabel = TextView(this).apply {

            text = "FROM"

            textSize = 10f

            letterSpacing = 0.12f

            setTextColor(mutedBrown)
        }

        mailingCard.addView(fromLabel)

        // EDITABLE PEN NAME FIELD

        val senderInput = AppCompatEditText(this).apply {

            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(52)
            ).apply {

                topMargin = dp(8)
            }

            hint = "Enter your pen name"

            setHintTextColor(mutedBrown)

            setTextColor(espresso)

            textSize = 15f

            inputType =
                InputType.TYPE_CLASS_TEXT or
                        InputType.TYPE_TEXT_FLAG_CAP_WORDS

            setSingleLine(true)

            gravity = Gravity.CENTER_VERTICAL

            background = GradientDrawable().apply {

                setColor(
                    Color.parseColor("#FFFCF7")
                )

                cornerRadius = dp(12).toFloat()

                setStroke(
                    dp(1),
                    Color.parseColor("#CEBCAE")
                )
            }

            backgroundTintList = null

            setPadding(
                dp(12),
                dp(8),
                dp(12),
                dp(8)
            )

            setCompoundDrawablesRelativeWithIntrinsicBounds(
                0,
                0,
                R.drawable.ic_preview_edit,
                0
            )

            compoundDrawablePadding = dp(10)

            // Prefill the saved pen name.

            val savedPenName =
                UserPreferences(
                    this@LetterPreviewActivity
                ).getPenName()

            setText(savedPenName)

            setSelection(text?.length ?: 0)
        }

        fromLabel.labelFor = View.generateViewId()
        senderInput.id = fromLabel.labelFor

        mailingCard.addView(senderInput)

        // PEN NAME HELPER TEXT

        val nameHelper = TextView(this).apply {

            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {

                topMargin = dp(8)
            }

            text = "Your pen name, as seen by the recipient."

            textSize = 11f

            setTextColor(mutedBrown)
        }

        mailingCard.addView(nameHelper)

        container.addView(mailingCard)

        // ACTION BUTTONS

        val actionRow = LinearLayout(this).apply {

            orientation = LinearLayout.HORIZONTAL

            gravity = Gravity.CENTER_VERTICAL

            isBaselineAligned = false

            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {

                topMargin = dp(22)
            }
        }

        // CANCEL BUTTON

        val cancelButton = AppCompatButton(this).apply {

            layoutParams = LinearLayout.LayoutParams(
                0,
                dp(48),
                1f
            ).apply {

                marginEnd = dp(5)
            }

            text = "Cancel"

            textSize = 14f

            isAllCaps = false

            setTypeface(null, Typeface.BOLD)

            setTextColor(rose)

            gravity = Gravity.CENTER

            setBackgroundResource(
                R.drawable.bg_incoming_decline
            )

            backgroundTintList = null

            stateListAnimator = null

            minWidth = 0

            minHeight = 0

            setPadding(
                dp(4),
                0,
                dp(4),
                0
            )

            setOnClickListener {

                dialog.dismiss()
            }
        }

        // SEND LETTER BUTTON

        val sendButton = AppCompatButton(this).apply {

            layoutParams = LinearLayout.LayoutParams(
                0,
                dp(48),
                1.5f
            ).apply {

                marginStart = dp(5)
            }

            textSize = 14f

            isAllCaps = false

            setTypeface(null, Typeface.BOLD)

            setTextColor(
                Color.parseColor("#FFF7EF")
            )

            setBackgroundResource(
                R.drawable.bg_incoming_accept
            )

            backgroundTintList = null

            stateListAnimator = null

            minWidth = 0

            minHeight = 0

            setPadding(
                dp(6),
                0,
                dp(6),
                0
            )
        }

        setCenteredButtonIcon(
            sendButton,
            "Send letter",
            R.drawable.ic_preview_send
        )

        actionRow.addView(cancelButton)

        actionRow.addView(sendButton)

        container.addView(actionRow)

        // VALIDATE AND CONFIRM THE LETTER

        sendButton.setOnClickListener {

            val senderName =
                senderInput.text.toString().trim()

            if (senderName.isBlank()) {

                senderInput.error = "Enter your name"

                senderInput.requestFocus()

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

            sendButton.isEnabled = false

            dialog.dismiss()

            returnConfirmedLetter(
                senderName,
                selectedRecipient
            )
        }

        // Prevent automatic keyboard opening.

        container.isFocusableInTouchMode = true

        container.requestFocus()

        // SHOW THE CUSTOM DIALOG

        dialog.show()

        dialog.window?.apply {

            setBackgroundDrawable(
                ColorDrawable(Color.TRANSPARENT)
            )

            val dialogWidth = minOf(
                resources.displayMetrics.widthPixels - dp(32),
                dp(380)
            )

            setLayout(
                dialogWidth,
                WindowManager.LayoutParams.WRAP_CONTENT
            )

            setGravity(Gravity.CENTER)

            addFlags(
                WindowManager.LayoutParams.FLAG_DIM_BEHIND
            )

            setDimAmount(0.45f)

            setSoftInputMode(
                WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE or
                        WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN
            )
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

        // Keep the illustration instead of showing an initial.

        recipientInitial.text = ""

        if (
            name.isNullOrBlank() ||
            recipientAddress.isNullOrBlank()
        ) {

            recipientNameText.text =
                "No recipient selected"

            recipientConnectionStatus.text =
                "Select a recipient first"

            recipientConnectionStatus.setTextColor(
                mutedBrown
            )

            previewTransferInfo.text =
                "Return to the editor to select a recipient."

            confirmSendButton.isEnabled = false

            confirmSendButton.alpha = 0.5f

            return
        }

        recipientNameText.text = name

        val connected = isRecipientConnected()

        if (connected) {

            recipientConnectionStatus.text =
                "●  Connected via Bluetooth"

            recipientConnectionStatus.setTextColor(
                sageGreen
            )

            previewTransferInfo.text =
                "Sent directly, no internet needed."

        } else {

            recipientConnectionStatus.text =
                "●  Recipient disconnected"

            recipientConnectionStatus.setTextColor(
                rose
            )

            previewTransferInfo.text =
                "Return to the editor to reconnect."
        }

        confirmSendButton.isEnabled = connected

        confirmSendButton.alpha =
            if (connected) 1f else 0.5f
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

                val referenceSize =
                    dp(referenceCanvasSize)

                val scale =
                    canvasSize.toFloat() /
                            referenceSize.toFloat()

                // Match the editor's proportional text size.

                val baseTextSize =
                    TypedValue.applyDimension(
                        TypedValue.COMPLEX_UNIT_SP,
                        state.fontSize.toFloat(),
                        resources.displayMetrics
                    )

                messageText.setTextSize(
                    TypedValue.COMPLEX_UNIT_PX,
                    baseTextSize * scale
                )

                // Match the editor's proportional margins.

                val margin =
                    (dp(referenceTextMargin) * scale)
                        .roundToInt()

                val params =
                    messageText.layoutParams
                            as FrameLayout.LayoutParams

                params.setMargins(
                    margin,
                    margin,
                    margin,
                    margin
                )

                messageText.layoutParams = params
                renderStickers(state, canvasSize)
            }
        }
    }


    // RENDER CUSTOMIZED LETTER

    private fun renderLetter(state: EditorState) {

        renderTemplate(state)
        renderPaperColor(state)
        renderText(state)
    }

    private fun renderStickers(
        state: EditorState,
        canvasSize: Int
    ) {

        // Remove previously rendered stickers.
        val existingStickers = previewCanvas.findViewWithTag<FrameLayout>(
            "preview_sticker_layer"
        )

        if (existingStickers != null) {
            previewCanvas.removeView(existingStickers)
        }

        val stickerLayer = FrameLayout(this).apply {

            tag = "preview_sticker_layer"

            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )

            clipChildren = true
            clipToPadding = true

            isClickable = false
            isFocusable = false
        }

        previewCanvas.addView(stickerLayer)

        state.stickers.forEach { sticker ->

            val bitmap = try {

                assets.open(
                    "stickers/${sticker.filename}"
                ).use { stream ->
                    BitmapFactory.decodeStream(stream)
                }

            } catch (exception: Exception) {
                null
            } ?: return@forEach

            val baseSize = (canvasSize * 0.25f)
                .roundToInt()
                .coerceAtLeast(1)

            val stickerView = ImageView(this).apply {

                setImageBitmap(bitmap)

                scaleType = ImageView.ScaleType.FIT_CENTER

                layoutParams = FrameLayout.LayoutParams(
                    baseSize,
                    baseSize,
                    Gravity.TOP or Gravity.LEFT
                )

                pivotX = baseSize / 2f
                pivotY = baseSize / 2f

                scaleX = sticker.size * canvasSize / baseSize
                scaleY = scaleX

                rotation = sticker.rotation

                translationX =
                    sticker.centerX * canvasSize - baseSize / 2f

                translationY =
                    sticker.centerY * canvasSize - baseSize / 2f

                isClickable = false
                isFocusable = false
            }

            stickerLayer.addView(stickerView)
        }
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
