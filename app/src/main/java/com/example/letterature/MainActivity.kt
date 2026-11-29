
package com.example.letterature

import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import com.example.letterature.bluetooth.BluetoothConnectionManager
import com.example.letterature.bluetooth.BluetoothDiscoveryManager
import com.example.letterature.data.local.LetterDao
import com.example.letterature.data.local.LetterDatabase
import com.example.letterature.data.local.LetterEntity
import com.example.letterature.model.Letter
import com.example.letterature.model.LetterProtocol
import com.example.letterature.model.LetterTransferState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID
import com.example.letterature.model.LetterAcknowledgment
import com.example.letterature.model.TransferStatus
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import com.example.letterature.model.IncomingLetter
import com.example.letterature.model.IncomingLetterManager
import androidx.lifecycle.Lifecycle
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import com.example.letterature.ui.ArchiveCardView
import com.example.letterature.ui.BottomNavigationView
import com.example.letterature.ui.HomeScreenController
import com.example.letterature.ui.BluetoothStatusView
import com.example.letterature.ui.SavedLetterViewer
import com.example.letterature.ui.InboxScreenController
import com.example.letterature.ui.SettingsScreenController
import androidx.lifecycle.repeatOnLifecycle
import com.example.letterature.ui.SavedScreenController
import com.example.letterature.model.LetterSerializer

class MainActivity : AppCompatActivity() {

    private lateinit var discoveryManager: BluetoothDiscoveryManager
    private lateinit var connectionManager: BluetoothConnectionManager
    private lateinit var letterDao: LetterDao

    private lateinit var pairedDevicesText: TextView
    private lateinit var deviceListText: TextView
    private lateinit var connectionStatusText: TextView

    private lateinit var messageInput: EditText
    private lateinit var receivedMessagesText: TextView

    private val foundDevices = mutableSetOf<String>()

    private var selectedDevice: BluetoothDevice? = null
    private var isConnecting = false
    private var isSendingLetter = false
    private var acknowledgmentTimeoutJob: Job? = null

    private var transmissionAttemptId = 0L

    private var pendingLetter: Letter? = null
    private var pendingRecipientAddress: String? = null

    private lateinit var mainScreenContainer: FrameLayout

    private lateinit var mainHomeScreen: View

    private lateinit var mainBottomNavigation: BottomNavigationView

    private lateinit var bluetoothTestingScreen: ScrollView

    private lateinit var mainSettingsScreen: View
    private lateinit var mainSavedScreen: View

    private var settingsScreenController:
            SettingsScreenController? = null

    private var savedScreenController: SavedScreenController? = null

    private var homeScreenController: HomeScreenController? = null

    private lateinit var mainInboxScreen: View

    private var inboxScreenController:
            InboxScreenController? = null

    // Incoming letter management

    private var isIncomingScreenOpen = false
    private val pendingIncomingPopupIds =
        linkedSetOf<String>()

    private val shownIncomingLetterIds =
        mutableSetOf<String>()

    private val processingIncomingLetterIds =
        mutableSetOf<String>()


// NORMAL LETTER COMPOSER

    private val letterComposerLauncher =
        registerForActivityResult(
            ActivityResultContracts.StartActivityForResult()
        ) { result ->

            if (result.resultCode == RESULT_OK) {

                handleComposedLetterResult(result.data)
            }
        }

// INCOMING LETTER SCREEN

    private val incomingLetterLauncher =
        registerForActivityResult(
            ActivityResultContracts.StartActivityForResult()
        ) { result ->

            isIncomingScreenOpen = false

            if (result.resultCode == RESULT_OK) {

                handleComposedLetterResult(result.data)
            }

            showPendingIncomingPopup()
        }

// SHARED NORMAL LETTER AND REPLY HANDLING

    private fun handleComposedLetterResult(
        data: Intent?
    ) {

        val encodedLetter = data?.getStringExtra(
            LetterComposerActivity.EXTRA_LETTER
        )

        val recipientAddress = data?.getStringExtra(
            BluetoothRadarActivity.EXTRA_RECIPIENT_ADDRESS
        )

        val letter = encodedLetter?.let {
            LetterProtocol.decode(it)
        }

        if (
            letter == null ||
            recipientAddress.isNullOrBlank()
        ) {

            Toast.makeText(
                this,
                "Unable to read the letter or identify its recipient.",
                Toast.LENGTH_LONG
            ).show()

            return
        }

        if (isSendingLetter) {

            Toast.makeText(
                this,
                "A letter is already being sent.",
                Toast.LENGTH_SHORT
            ).show()

            return
        }

        pendingLetter = letter
        pendingRecipientAddress = recipientAddress

        sendPersonalizedLetter(letter)
    }


    private val enableBluetoothLauncher =
        registerForActivityResult(
            ActivityResultContracts.StartActivityForResult()
        ) {
            checkBluetoothStatus(false)
            displayPairedDevices()
        }

    private val permissionLauncher =
        registerForActivityResult(
            ActivityResultContracts.RequestMultiplePermissions()
        ) { permissions ->

            if (permissions.values.all { it }) {

                checkBluetoothStatus()
                displayPairedDevices()

            } else {

                Toast.makeText(
                    this,
                    "Bluetooth permissions are required.",
                    Toast.LENGTH_LONG
                ).show()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge()
        setContentView(R.layout.layout_main_interface)

        ViewCompat.setOnApplyWindowInsetsListener(
            findViewById(R.id.mainInterface)
        ) { v, insets ->

            val systemBars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars()
            )

            v.setPadding(
                systemBars.left,
                systemBars.top,
                systemBars.right,
                systemBars.bottom
            )

            insets
        }

        discoveryManager = BluetoothDiscoveryManager(this)
        connectionManager =
            BluetoothConnectionManager.getInstance(this)

        letterDao = LetterDatabase.getDatabase(this).letterDao()

        setupBluetoothUI()
        setupMainInterface()
        initializeIncomingLetterStorage()
        observeSettingsBluetoothStatus()

        checkBluetoothAvailability()
        requestBluetoothPermissions()
    }


    // Save a sent or received letter in Room Database.

    private fun saveLetter(
        letter: Letter,
        isReceived: Boolean,
        onSaved: (() -> Unit)? = null
    ) {

        lifecycleScope.launch {

            try {

                val entity = LetterEntity(

                    // Basic letter information
                    id = letter.id,
                    senderName = letter.senderName,
                    recipientName = letter.recipientName,
                    message = letter.message,
                    stationeryId = letter.stationeryId,
                    createdAt = letter.createdAt,
                    isReceived = isReceived,

                    // Paper customization
                    paperColor = letter.paperColor,
                    paperTintOpacity = letter.paperTintOpacity,

                    // Text customization
                    textColor = letter.textColor,
                    textColorChosen = letter.textColorChosen,
                    fontId = letter.fontId,
                    fontSize = letter.fontSize,

                    // Text formatting
                    bold = letter.bold,
                    italic = letter.italic,
                    underline = letter.underline,
                    alignment = letter.alignment,

                // Collection management
                    isDraft = false,
                    isFavorite = false,

                // Sticker customization
                    stickersJson = LetterSerializer
                        .stickersToJson(letter.stickers)
                        .toString()
                )

                withContext(Dispatchers.IO) {

                    val existingLetter =
                        letterDao.getLetterById(letter.id)

                    letterDao.insertLetter(
                        entity.copy(
                            isFavorite =
                                existingLetter?.isFavorite ?: false
                        )
                    )
                }

                val type = if (isReceived) {
                    "Received"
                } else {
                    "Sent"
                }

                appendMessage(
                    "💾 $type letter saved locally."
                )

                onSaved?.invoke()

            } catch (e: kotlinx.coroutines.CancellationException) {

                throw e

            } catch (e: Exception) {

                appendMessage(
                    "Unable to save letter locally."
                )

                Toast.makeText(
                    this@MainActivity,
                    "Letter storage failed: ${e.message}",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }


    // Opens the new interactive stationery editor.
    private fun openLetterComposer() {

        val intent = Intent(
            this,
            StationeryEditorActivity::class.java
        )

        letterComposerLauncher.launch(intent)
    }

    // Creates the temporary Bluetooth testing interface.
    private fun setupBluetoothUI() {

        val root = findViewById<FrameLayout>(
            R.id.mainScreenContainer
        )

        val scrollView = ScrollView(this)

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(32, 32, 32, 32)
        }

        val title = TextView(this).apply {
            text = "LETTERature Bluetooth Testing"
            textSize = 22f
        }

        val myLettersButton = Button(this).apply {

            text = "My Letters 💌"

            setOnClickListener {

                val intent = Intent(
                    this@MainActivity,
                    LetterCollectionActivity::class.java
                )

                letterComposerLauncher.launch(intent)
            }
        }

        val incomingLettersButton = Button(this).apply {

            text = "Incoming Letters 💌"

            setOnClickListener {

                showPendingIncomingLetters()
            }
        }

        val writeLetterButton = Button(this).apply {

            text = "Write a Letter ✍️"

            setOnClickListener {
                openLetterComposer()
            }
        }

        val pairedTitle = TextView(this).apply {
            text = "Paired Devices"
            textSize = 18f
            setPadding(0, 32, 0, 8)
        }

        pairedDevicesText = TextView(this).apply {
            text = "Checking paired devices..."
            textSize = 16f
        }

        val refreshButton = Button(this).apply {

            text = "Refresh Paired Devices"

            setOnClickListener {
                displayPairedDevices()
            }
        }

        val nearbyTitle = TextView(this).apply {
            text = "Nearby Devices"
            textSize = 18f
            setPadding(0, 32, 0, 8)
        }

        val scanButton = Button(this).apply {

            text = "Scan Nearby Devices"

            setOnClickListener {

                foundDevices.clear()

                deviceListText.text =
                    "Searching for devices..."

                val started = discoveryManager.startDiscovery()

                if (!started) {

                    deviceListText.text =
                        "Unable to scan. Check Bluetooth and permissions."
                }
            }
        }

        deviceListText = TextView(this).apply {
            text = "No nearby devices found yet."
            textSize = 16f
        }

        val connectionTitle = TextView(this).apply {
            text = "Bluetooth Connection"
            textSize = 18f
            setPadding(0, 32, 0, 8)
        }

        connectionStatusText = TextView(this).apply {
            text = "Status: Not connected"
            textSize = 16f
            setPadding(0, 8, 0, 16)
        }

        val listenButton = Button(this).apply {

            text = "Start Listening"

            setOnClickListener {

                if (connectionManager.isConnected()) {

                    connectionStatusText.text =
                        "Status: Already connected"

                    return@setOnClickListener
                }

                discoveryManager.stopDiscovery()

                connectionStatusText.text =
                    "Status: Waiting for connection..."

                connectionManager.startServer(

                    onConnected = {

                        runOnUiThread {

                            isConnecting = false

                            connectionStatusText.text =
                                "Status: Connected! (Receiver)"

                            startReceivingMessages()
                        }
                    },

                    onError = { error ->

                        runOnUiThread {

                            connectionStatusText.text =
                                "Status: $error"
                        }
                    }
                )
            }
        }

        val connectButton = Button(this).apply {

            text = "Connect to Paired Device"

            setOnClickListener {
                showPairedDeviceDialog()
            }
        }

        val disconnectButton = Button(this).apply {

            text = "Disconnect"

            setOnClickListener {

                handleTransferDisconnection(
                    "Bluetooth was disconnected before delivery was confirmed."
                )

                connectionManager.disconnect()

                isConnecting = false

                connectionStatusText.text =
                    "Status: Disconnected"
            }
        }

        val messageTitle = TextView(this).apply {
            text = "Bluetooth Message Testing"
            textSize = 18f
            setPadding(0, 32, 0, 8)
        }

        messageInput = EditText(this).apply {
            hint = "Type a test message..."
            setSingleLine(true)
        }

        val sendButton = Button(this).apply {

            text = "Send Message"

            setOnClickListener {
                sendTestMessage()
            }
        }

        val sendLetterButton = Button(this).apply {

            text = "Send Test Letter 💌"

            setOnClickListener {
                sendTestLetter()
            }
        }

        val retryLetterButton = Button(this).apply {

            text = "Retry Unsent Letter"

            setOnClickListener {

                val letter = pendingLetter

                if (letter != null) {

                    sendPersonalizedLetter(letter)

                } else {

                    Toast.makeText(
                        this@MainActivity,
                        "No pending letter.",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }

        val receivedTitle = TextView(this).apply {
            text = "Message History"
            textSize = 18f
            setPadding(0, 24, 0, 8)
        }

        receivedMessagesText = TextView(this).apply {
            text = "No messages yet."
            textSize = 16f
        }

        val radarTestButton = Button(this).apply {

            text = "Open Bluetooth Radar"

            setOnClickListener {

                discoveryManager.stopDiscovery()

                val intent = Intent(
                    this@MainActivity,
                    BluetoothRadarActivity::class.java
                )

                startActivity(intent)
            }
        }


        val sendingPreviewButton = Button(this).apply {
            text = "Preview Sending Screen"

            setOnClickListener {
                val intent = Intent(
                    this@MainActivity,
                    LetterSendingActivity::class.java
                )

                startActivity(intent)
            }
        }


        container.addView(title)
        container.addView(myLettersButton)
        container.addView(incomingLettersButton)
        container.addView(writeLetterButton)
        container.addView(radarTestButton)
        container.addView(sendingPreviewButton)

        container.addView(pairedTitle)
        container.addView(pairedDevicesText)
        container.addView(refreshButton)

        container.addView(nearbyTitle)
        container.addView(scanButton)
        container.addView(deviceListText)

        container.addView(connectionTitle)
        container.addView(connectionStatusText)
        container.addView(listenButton)
        container.addView(connectButton)
        container.addView(disconnectButton)

        container.addView(messageTitle)
        container.addView(messageInput)
        container.addView(sendButton)
        container.addView(sendLetterButton)
        container.addView(retryLetterButton)

        container.addView(receivedTitle)
        container.addView(receivedMessagesText)

        scrollView.addView(container)

        bluetoothTestingScreen = scrollView

        bluetoothTestingScreen.visibility = View.GONE

        root.addView(
            bluetoothTestingScreen,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        )
    }

    // Sends an ordinary text message.
    private fun sendTestMessage() {

        val message = messageInput.text.toString().trim()

        if (message.isEmpty()) {

            Toast.makeText(
                this,
                "Please enter a message.",
                Toast.LENGTH_SHORT
            ).show()

            return
        }

        if (!connectionManager.isConnected()) {

            Toast.makeText(
                this,
                "Connect to a Bluetooth device first.",
                Toast.LENGTH_SHORT
            ).show()

            return
        }

        connectionManager.sendMessage(

            message = message,

            onSent = {

                runOnUiThread {

                    appendMessage("You: $message")
                    messageInput.text.clear()
                }
            },

            onError = { error ->

                runOnUiThread {

                    Toast.makeText(
                        this,
                        error,
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        )
    }

    // Creates a sample letter for Bluetooth testing.
    private fun sendTestLetter() {

        if (!connectionManager.isConnected()) {

            Toast.makeText(
                this,
                "Connect to a Bluetooth device first.",
                Toast.LENGTH_SHORT
            ).show()

            return
        }

        val letter = Letter(
            id = UUID.randomUUID().toString(),
            senderName = "Ana",
            recipientName = "Mia",
            message = "Hello from LETTERature! 💌",
            stationeryId = "floral-01"
        )

        transmitLetter(letter)
    }

    // Sends a personalized letter.

    private fun sendPersonalizedLetter(letter: Letter) {

        if (isSendingLetter) {

            Toast.makeText(
                this,
                "A letter is already being sent.",
                Toast.LENGTH_SHORT
            ).show()

            return
        }

        val expectedAddress = pendingRecipientAddress

        if (
            expectedAddress.isNullOrBlank() ||
            pendingLetter?.id != letter.id
        ) {

            Toast.makeText(
                this,
                "Unable to identify the intended recipient.",
                Toast.LENGTH_LONG
            ).show()

            return
        }

        LetterTransferState.start(
            letterId = letter.id,
            recipientName = letter.recipientName
        )

        val intent = Intent(
            this,
            LetterSendingActivity::class.java
        ).apply {

            putExtra(
                LetterSendingActivity.EXTRA_LETTER_ID,
                letter.id
            )
        }

        startActivity(intent)

        val connectedAddress =
            connectionManager.getConnectedDeviceAddress()

        if (connectedAddress != expectedAddress) {

            LetterTransferState.failed(
                letterId = letter.id,
                errorMessage =
                    "Reconnect to ${letter.recipientName} and try again."
            )

            return
        }

        startReceivingMessages()

        transmitLetter(
            letter = letter,
            expectedRecipientAddress = expectedAddress
        )
    }


    // Shared Bluetooth transfer for test and personalized letters.

    private fun transmitLetter(
        letter: Letter,
        expectedRecipientAddress: String? = null
    ) {

        if (isSendingLetter) {

            Toast.makeText(
                this,
                "A letter is already being sent.",
                Toast.LENGTH_SHORT
            ).show()

            return
        }

        if (!connectionManager.isConnected()) {

            LetterTransferState.failed(
                letterId = letter.id,
                errorMessage = "Bluetooth connection lost."
            )

            Toast.makeText(
                this,
                "No Bluetooth device is connected.",
                Toast.LENGTH_SHORT
            ).show()

            return
        }

        if (
            expectedRecipientAddress != null &&
            connectionManager.getConnectedDeviceAddress() !=
            expectedRecipientAddress
        ) {

            LetterTransferState.failed(
                letterId = letter.id,
                errorMessage = "The intended recipient is not connected."
            )

            Toast.makeText(
                this,
                "Reconnect to the intended recipient.",
                Toast.LENGTH_LONG
            ).show()

            return
        }

        isSendingLetter = true

        val currentAttemptId = ++transmissionAttemptId

        if (expectedRecipientAddress != null) {

            startAcknowledgmentTimeout(letter.id)
        }

        val encodedLetter = LetterProtocol.encode(letter)

        appendMessage(
            "✉️ Sending letter to ${letter.recipientName}..."
        )

        connectionManager.sendMessage(

            message = encodedLetter,

            expectedRecipientAddress = expectedRecipientAddress,

            onSent = {

                runOnUiThread {

                    if (currentAttemptId != transmissionAttemptId) {
                        return@runOnUiThread
                    }

                    if (expectedRecipientAddress != null) {

                        val transfer =
                            LetterTransferState.state.value

                        if (
                            transfer.letterId == letter.id &&
                            transfer.status == TransferStatus.SENDING
                        ) {

                            LetterTransferState.awaitingConfirmation(
                                letterId = letter.id
                            )

                            appendMessage(
                                "Waiting for delivery acknowledgment..."
                            )
                        }

                    } else {

                        // Preserve the temporary test-letter behavior.

                        isSendingLetter = false

                        appendMessage(
                            "💌 Test letter transmitted."
                        )

                        saveLetter(
                            letter = letter,
                            isReceived = false
                        )
                    }
                }
            },

            onError = { error ->

                runOnUiThread {

                    if (currentAttemptId != transmissionAttemptId) {
                        return@runOnUiThread
                    }

                    if (expectedRecipientAddress != null) {

                        val transfer =
                            LetterTransferState.state.value

                        if (
                            transfer.letterId == letter.id &&
                            (
                                    transfer.status == TransferStatus.SENDING ||
                                            transfer.status == TransferStatus.AWAITING_CONFIRMATION
                                    )
                        ) {

                            cancelAcknowledgmentTimeout()

                            isSendingLetter = false

                            LetterTransferState.failed(
                                letterId = letter.id,
                                errorMessage = error
                            )

                            appendMessage(
                                "Letter sending failed: $error"
                            )

                            Toast.makeText(
                                this,
                                "Letter sending failed: $error",
                                Toast.LENGTH_LONG
                            ).show()
                        }

                    } else {

                        isSendingLetter = false

                        appendMessage(
                            "Test letter sending failed: $error"
                        )

                        Toast.makeText(
                            this,
                            error,
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
            }
        )
    }


    private fun handleTransferDisconnection(
        errorMessage: String
    ) {

        val transfer = LetterTransferState.state.value

        val letterId = transfer.letterId ?: return

        if (
            transfer.status != TransferStatus.SENDING &&
            transfer.status != TransferStatus.AWAITING_CONFIRMATION
        ) return

        cancelAcknowledgmentTimeout()

        isSendingLetter = false

        LetterTransferState.failed(
            letterId = letterId,
            errorMessage = errorMessage
        )

        appendMessage(
            "Letter delivery interrupted: $errorMessage"
        )
    }

    private fun startAcknowledgmentTimeout(
        letterId: String
    ) {

        cancelAcknowledgmentTimeout()

        acknowledgmentTimeoutJob = lifecycleScope.launch {

            delay(15_000L)

            val transfer = LetterTransferState.state.value

            if (
                transfer.letterId == letterId &&
                (
                        transfer.status == TransferStatus.SENDING ||
                                transfer.status == TransferStatus.AWAITING_CONFIRMATION
                        )
            ) {

                isSendingLetter = false

                LetterTransferState.failed(
                    letterId = letterId,
                    errorMessage =
                        "No delivery confirmation was received. " +
                                "Please check your connection and try again."
                )

                appendMessage(
                    "Delivery acknowledgment timed out."
                )
            }

            acknowledgmentTimeoutJob = null
        }
    }

    private fun cancelAcknowledgmentTimeout() {

        acknowledgmentTimeoutJob?.cancel()

        acknowledgmentTimeoutJob = null
    }

    private fun handleLetterAcknowledgment(
        letterId: String,
        senderAddress: String
    ) {

        val letter = pendingLetter ?: return

        val expectedAddress =
            pendingRecipientAddress ?: return

        val transfer = LetterTransferState.state.value

        if (
            letter.id != letterId ||
            transfer.letterId != letterId ||
            senderAddress != expectedAddress
        ) {

            appendMessage(
                "Ignored unmatched delivery acknowledgment."
            )

            return
        }

        if (
            transfer.status != TransferStatus.SENDING &&
            transfer.status != TransferStatus.AWAITING_CONFIRMATION
        ) return

        cancelAcknowledgmentTimeout()

        LetterTransferState.delivered(letterId)

        isSendingLetter = false

        pendingLetter = null
        pendingRecipientAddress = null

        appendMessage(
            "✓ Letter delivery confirmed.\n" +
                    "To: ${letter.recipientName}\n" +
                    "Letter ID: ${letter.id}"
        )

        saveLetter(
            letter = letter,
            isReceived = false
        )
    }

    private fun sendLetterAcknowledgment(
        letterId: String,
        recipientAddress: String
    ) {

        if (
            connectionManager.getConnectedDeviceAddress() !=
            recipientAddress
        ) {

            appendMessage(
                "Unable to confirm delivery: connection changed."
            )

            return
        }

        val acknowledgment =
            LetterAcknowledgment.encode(letterId)

        connectionManager.sendMessage(

            message = acknowledgment,

            expectedRecipientAddress = recipientAddress,

            onSent = {

                runOnUiThread {

                    appendMessage(
                        "✓ Delivery acknowledgment sent."
                    )
                }
            },

            onError = { error ->

                runOnUiThread {

                    appendMessage(
                        "Acknowledgment failed: $error"
                    )
                }
            }
        )
    }

// PROCESS A RECEIVED PERSONALIZED LETTER

    private fun handleIncomingLetter(
        letter: Letter,
        senderAddress: String
    ) {

        if (!processingIncomingLetterIds.add(letter.id)) {
            return
        }

        lifecycleScope.launch {

            try {

                // Ensure persistent storage is initialized.

                IncomingLetterManager.initialize(
                    applicationContext
                )

                // Check whether the letter was already accepted.

                val existingLetter =
                    withContext(Dispatchers.IO) {

                        letterDao.getLetterById(letter.id)
                    }

                if (existingLetter != null) {

                    if (
                        existingLetter.isReceived &&
                        !existingLetter.isDraft
                    ) {

                        sendLetterAcknowledgment(
                            letterId = letter.id,
                            recipientAddress = senderAddress
                        )

                    } else {

                        appendMessage(
                            "Received a conflicting letter ID."
                        )
                    }

                    return@launch
                }

                // Store the pending request in Room.

                if (
                    !IncomingLetterManager.hasIncomingLetter(
                        letter.id
                    ) &&
                    letter.id !in shownIncomingLetterIds
                ) {

                    IncomingLetterManager.addIncomingLetter(
                        IncomingLetter(
                            letter = letter,
                            senderAddress = senderAddress
                        )
                    )

                    appendMessage(
                        "💌 Incoming letter from ${letter.senderName}. " +
                                "Awaiting recipient's decision."
                    )

                    pendingIncomingPopupIds.add(letter.id)

                    showPendingIncomingPopup()
                }

                // Confirm delivery only after successful storage
                // or recognition of a previously handled letter.

                sendLetterAcknowledgment(
                    letterId = letter.id,
                    recipientAddress = senderAddress
                )


            } catch (
                exception: kotlinx.coroutines.CancellationException
            ) {

                throw exception

            } catch (exception: Exception) {

                appendMessage(
                    "Unable to store the incoming letter."
                )

            } finally {

                processingIncomingLetterIds.remove(letter.id)
            }
        }
    }

    private fun showPendingIncomingLetters() {

        if (isIncomingScreenOpen || isSendingLetter) return

        val pendingLetters =
            IncomingLetterManager.pendingLetters.value

        if (pendingLetters.isEmpty()) {

            Toast.makeText(
                this,
                "No pending incoming letters.",
                Toast.LENGTH_SHORT
            ).show()

            return
        }

        val letterOptions = pendingLetters.map { incoming ->

            "Letter from ${
                incoming.letter.senderName.ifBlank {
                    "Someone"
                }
            }"

        }.toTypedArray()

        AlertDialog.Builder(this)

            .setTitle("Incoming Letters")

            .setItems(letterOptions) { _, which ->

                val letterId =
                    pendingLetters[which].letter.id

                if (
                    IncomingLetterManager.hasIncomingLetter(
                        letterId
                    )
                ) {

                    launchIncomingLetter(letterId)
                }
            }

            .setNegativeButton("Cancel", null)

            .show()
    }

    private fun showPendingIncomingPopup() {

        if (isFinishing || isDestroyed) return

        if (!lifecycle.currentState.isAtLeast(
                Lifecycle.State.RESUMED
            )
        ) return

        if (isIncomingScreenOpen || isSendingLetter) return

        while (pendingIncomingPopupIds.isNotEmpty()) {

            val letterId = pendingIncomingPopupIds.first()

            pendingIncomingPopupIds.remove(letterId)

            if (letterId in shownIncomingLetterIds) continue

            if (!IncomingLetterManager.hasIncomingLetter(letterId)) {
                continue
            }

            launchIncomingLetter(letterId)

            return
        }
    }

    private fun launchIncomingLetter(
        letterId: String,
        autoAccept: Boolean = false
    ) {

        if (isFinishing || isDestroyed) return

        if (isIncomingScreenOpen || isSendingLetter) return

        if (
            !IncomingLetterManager.hasIncomingLetter(
                letterId
            )
        ) return

        isIncomingScreenOpen = true

        shownIncomingLetterIds.add(letterId)

        val intent = Intent(
            this,
            IncomingLetterActivity::class.java
        ).apply {

            putExtra(
                IncomingLetterActivity.EXTRA_LETTER_ID,
                letterId
            )

            putExtra(
                IncomingLetterActivity.EXTRA_AUTO_ACCEPT,
                autoAccept
            )
        }

        try {

            incomingLetterLauncher.launch(intent)

        } catch (exception: Exception) {

            isIncomingScreenOpen = false

            shownIncomingLetterIds.remove(letterId)

            Toast.makeText(
                this,
                "Unable to open the incoming letter.",
                Toast.LENGTH_SHORT
            ).show()
        }
    }


    private fun declineInboxRequest(
        letterId: String
    ) {

        if (isIncomingScreenOpen) return

        val request =
            IncomingLetterManager.getIncomingLetter(
                letterId
            ) ?: return

        lifecycleScope.launch {

            try {

                // Permanently remove the pending request.

                IncomingLetterManager.removeIncomingLetter(
                    request.letter.id
                )

                shownIncomingLetterIds.add(
                    request.letter.id
                )

                Toast.makeText(
                    this@MainActivity,
                    "Letter request declined.",
                    Toast.LENGTH_SHORT
                ).show()

            } catch (e: kotlinx.coroutines.CancellationException) {

                throw e

            } catch (e: Exception) {

                Toast.makeText(
                    this@MainActivity,
                    "Unable to decline the letter. Please try again.",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    // Receives messages and saves valid letters.

    private fun startReceivingMessages() {

        connectionManager.startReceiving(

            onMessageReceived = { message, senderAddress ->

                runOnUiThread {


                    val letter = LetterProtocol.decode(message)

                    if (letter != null) {

                        handleIncomingLetter(
                            letter = letter,
                            senderAddress = senderAddress
                        )

                    } else if (
                        LetterAcknowledgment.isAcknowledgment(message)
                    ) {

                        val acknowledgedLetterId =
                            LetterAcknowledgment.decode(message)

                        if (acknowledgedLetterId != null) {

                            handleLetterAcknowledgment(
                                letterId = acknowledgedLetterId,
                                senderAddress = senderAddress
                            )

                        } else {

                            appendMessage(
                                "Invalid delivery acknowledgment."
                            )
                        }

                    } else if (
                        message.startsWith("LETTERATURE_LETTER:")
                    ) {

                        appendMessage(
                            "Received an invalid digital letter."
                        )

                    } else {

                        appendMessage("Received: $message")
                    }
                }
            },

            onDisconnected = {

                runOnUiThread {

                    handleTransferDisconnection(
                        "The recipient disconnected before delivery was confirmed."
                    )

                    isConnecting = false

                    connectionStatusText.text =
                        "Status: Disconnected"

                    Toast.makeText(
                        this,
                        "The other device disconnected.",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            },

            onError = { error ->

                runOnUiThread {

                    handleTransferDisconnection(error)

                    isConnecting = false

                    connectionStatusText.text =
                        "Status: Disconnected"

                    Toast.makeText(
                        this,
                        error,
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        )
    }


    private fun appendMessage(message: String) {

        if (
            receivedMessagesText.text.toString() ==
            "No messages yet."
        ) {

            receivedMessagesText.text = message

        } else {

            receivedMessagesText.append("\n\n$message")
        }
    }

    @Suppress("MissingPermission")
    private fun displayPairedDevices() {

        if (!hasConnectPermission()) {

            pairedDevicesText.text =
                "Bluetooth permission is required."

            return
        }

        val pairedDevices =
            discoveryManager.getPairedDevices().toList()

        if (pairedDevices.isEmpty()) {

            pairedDevicesText.text =
                "No paired Bluetooth devices found."

            selectedDevice = null

            return
        }

        val deviceNames = pairedDevices.mapIndexed { index, device ->

            "${index + 1}. ${device.name ?: "Unknown Device"}"
        }

        pairedDevicesText.text =
            deviceNames.joinToString("\n")

        selectedDevice = null
    }

    @Suppress("MissingPermission")
    private fun showPairedDeviceDialog() {

        if (!hasConnectPermission()) {

            Toast.makeText(
                this,
                "Bluetooth permission is required.",
                Toast.LENGTH_SHORT
            ).show()

            return
        }

        if (isConnecting) {

            Toast.makeText(
                this,
                "A connection attempt is already in progress.",
                Toast.LENGTH_SHORT
            ).show()

            return
        }

        if (connectionManager.isConnected()) {

            Toast.makeText(
                this,
                "Already connected. Disconnect first.",
                Toast.LENGTH_SHORT
            ).show()

            return
        }

        val pairedDevices =
            discoveryManager.getPairedDevices().toList()

        if (pairedDevices.isEmpty()) {

            Toast.makeText(
                this,
                "No paired devices found.",
                Toast.LENGTH_SHORT
            ).show()

            return
        }

        val deviceNames = pairedDevices.map { device ->

            device.name ?: "Unknown Device"

        }.toTypedArray()

        AlertDialog.Builder(this)

            .setTitle("Select Bluetooth Device")

            .setItems(deviceNames) { _, which ->

                selectedDevice = pairedDevices[which]

                val deviceName =
                    selectedDevice?.name ?: "Unknown Device"

                connectionStatusText.text =
                    "Selected device: $deviceName"

                Toast.makeText(
                    this,
                    "Selected: $deviceName",
                    Toast.LENGTH_SHORT
                ).show()

                connectToSelectedDevice()
            }

            .setNegativeButton("Cancel", null)

            .show()
    }

    private fun connectToSelectedDevice() {

        val device = selectedDevice

        if (device == null) {

            Toast.makeText(
                this,
                "Please select a Bluetooth device first.",
                Toast.LENGTH_SHORT
            ).show()

            return
        }

        if (isConnecting) return

        if (connectionManager.isConnected()) {

            connectionStatusText.text =
                "Status: Already connected"

            return
        }

        discoveryManager.stopDiscovery()

        isConnecting = true

        connectionStatusText.text =
            "Status: Connecting..."

        connectionManager.connectToDevice(

            device = device,

            onConnected = {

                runOnUiThread {

                    isConnecting = false

                    connectionStatusText.text =
                        "Status: Connected! (Sender)"

                    startReceivingMessages()
                }
            },

            onError = { error ->

                runOnUiThread {

                    isConnecting = false

                    connectionStatusText.text =
                        "Status: $error"
                }
            }
        )
    }

    private fun setupDeviceReceiver() {

        discoveryManager.registerReceiver(

            onDeviceFound = { device ->

                displayDiscoveredDevice(device)
            },

            onDiscoveryFinished = {

                if (foundDevices.isEmpty()) {

                    deviceListText.text =
                        "No nearby devices found."

                } else {

                    Toast.makeText(
                        this,
                        "Bluetooth scan completed!",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        )
    }

    @Suppress("MissingPermission")
    private fun displayDiscoveredDevice(device: BluetoothDevice) {

        if (!hasConnectPermission()) return

        val name = device.name ?: "Unknown Device"
        val address = device.address

        if (foundDevices.add(address)) {

            val entry = "$name\n$address"

            if (foundDevices.size == 1) {

                deviceListText.text = entry

            } else {

                deviceListText.append("\n\n$entry")
            }
        }
    }

    private fun hasConnectPermission(): Boolean {

        return Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
                ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.BLUETOOTH_CONNECT
                ) == PackageManager.PERMISSION_GRANTED
    }

    private fun checkBluetoothAvailability() {

        val bluetoothManager =
            getSystemService(
                Context.BLUETOOTH_SERVICE
            ) as BluetoothManager

        val adapter = bluetoothManager.adapter

        val message = if (adapter == null) {
            "Bluetooth is not supported."
        } else {
            "Bluetooth is supported!"
        }

        Toast.makeText(
            this,
            message,
            Toast.LENGTH_SHORT
        ).show()
    }

    private fun requestBluetoothPermissions() {

        val requiredPermissions =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {

                arrayOf(
                    Manifest.permission.BLUETOOTH_SCAN,
                    Manifest.permission.BLUETOOTH_CONNECT,
                    Manifest.permission.BLUETOOTH_ADVERTISE
                )

            } else {

                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION
                )
            }

        val missingPermissions = requiredPermissions.filter {

            ContextCompat.checkSelfPermission(
                this,
                it
            ) != PackageManager.PERMISSION_GRANTED
        }

        if (missingPermissions.isNotEmpty()) {

            permissionLauncher.launch(
                missingPermissions.toTypedArray()
            )

        } else {

            checkBluetoothStatus()
            displayPairedDevices()
        }
    }

    private fun initializeIncomingLetterStorage() {

        lifecycleScope.launch {

            try {

                IncomingLetterManager.initialize(
                    applicationContext
                )

                inboxScreenController?.refreshRequests()

            } catch (e: kotlinx.coroutines.CancellationException) {

                throw e

            } catch (e: Exception) {

                Toast.makeText(
                    this@MainActivity,
                    "Unable to load letter requests.",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    private fun setupMainInterface() {

        mainScreenContainer =
            findViewById(R.id.mainScreenContainer)

        mainHomeScreen =
            findViewById(R.id.mainHomeScreen)

        mainInboxScreen =
            findViewById(R.id.mainInboxScreen)

        mainInboxScreen.visibility = View.GONE

        mainBottomNavigation =
            findViewById(R.id.mainBottomNavigation)

        mainSettingsScreen = layoutInflater.inflate(
            R.layout.layout_settings,
            mainScreenContainer,
            false
        )

        mainSettingsScreen.visibility = View.GONE

        mainScreenContainer.addView(mainSettingsScreen)

        mainSavedScreen = layoutInflater.inflate(
            R.layout.activity_letter_collection,
            mainScreenContainer,
            false
        )

        mainSavedScreen.visibility = View.GONE

        mainScreenContainer.addView(mainSavedScreen)

        savedScreenController = SavedScreenController(

            activity = this,

            savedView = mainSavedScreen,

            letterDao = letterDao,

            onOpenDraft = { intent ->

                letterComposerLauncher.launch(intent)
            }
        )

        settingsScreenController = SettingsScreenController(

            activity = this,

            settingsView = mainSettingsScreen,

            connectionManager = connectionManager,

            onConnectionAction = {

                handleSettingsConnectionAction()
            },

            onOpenRadar = {

                openSettingsBluetoothRadar()
            }
        )

        homeScreenController = HomeScreenController(

            homeView = mainHomeScreen,

            lifecycleOwner = this,

            letterDao = letterDao,

            onOpenArchive = { archiveType ->

                openMainArchive(archiveType)
            },

            onOpenLetter = { letter ->

                openHomeMemoryLetter(letter)
            },

            onBluetoothClick = {

                showMainSettings()
            }
        )


        inboxScreenController = InboxScreenController(

            inboxView = mainInboxScreen,

            lifecycleOwner = this,

            onAcceptRequest = { request ->

                launchIncomingLetter(
                    letterId = request.letter.id,
                    autoAccept = true
                )
            },

            onDeclineRequest = { request ->

                declineInboxRequest(
                    request.letter.id
                )
            },

            onPendingCountChanged = { count ->

                mainBottomNavigation.setInboxPendingCount(count)
            }
        )


        mainBottomNavigation.setOnTabSelectedListener { tab ->

            when (tab) {

                BottomNavigationView.Tab.HOME -> {

                    showMainHome()
                }

                BottomNavigationView.Tab.SAVED -> {

                    showMainSaved()
                }

                BottomNavigationView.Tab.CREATE -> {

                    openLetterComposer()
                }

                BottomNavigationView.Tab.INBOX -> {

                    openMainInbox()
                }

                BottomNavigationView.Tab.SETTINGS -> {

                    showMainSettings()
                }
            }
        }

        showMainHome()
    }

    private fun showMainSaved(
        tab: SavedScreenController.CollectionTab? = null
    ) {

        mainHomeScreen.visibility = View.GONE

        mainInboxScreen.visibility = View.GONE

        mainSettingsScreen.visibility = View.GONE

        bluetoothTestingScreen.visibility = View.GONE

        mainSavedScreen.visibility = View.VISIBLE

        mainBottomNavigation.setSelectedTab(
            BottomNavigationView.Tab.SAVED
        )

        savedScreenController?.show(tab)
    }

    private fun showMainHome() {

        mainHomeScreen.visibility = View.VISIBLE

        mainInboxScreen.visibility = View.GONE

        mainSettingsScreen.visibility = View.GONE

        bluetoothTestingScreen.visibility = View.GONE

        mainBottomNavigation.setSelectedTab(
            BottomNavigationView.Tab.HOME
        )

        mainSavedScreen.visibility = View.GONE

        savedScreenController?.hide()

        refreshHomeBluetoothStatus()
    }

    private fun showMainSettings() {

        mainHomeScreen.visibility = View.GONE

        mainInboxScreen.visibility = View.GONE

        bluetoothTestingScreen.visibility = View.GONE

        mainSettingsScreen.visibility = View.VISIBLE

        mainBottomNavigation.setSelectedTab(
            BottomNavigationView.Tab.SETTINGS
        )

        mainSavedScreen.visibility = View.GONE

        savedScreenController?.hide()

        settingsScreenController?.refreshPenName()

        refreshHomeBluetoothStatus()
    }

    @Suppress("MissingPermission")
    private fun handleSettingsConnectionAction() {

            if (isFinishing || isDestroyed) return

            if (!hasConnectPermission()) {

                requestBluetoothPermissions()

                return
            }

            val adapter =
                discoveryManager.getBluetoothAdapter()

            if (adapter == null || !adapter.isEnabled) {

                checkBluetoothStatus()

                return
            }

            if (isConnecting || isSendingLetter) {

                Toast.makeText(
                    this,
                    "Please wait for the current operation to finish.",
                    Toast.LENGTH_SHORT
                ).show()

                return
            }

            when {

                // DISCONNECT THE CURRENT DEVICE

                connectionManager.isConnected() -> {

                    handleTransferDisconnection(
                        "Bluetooth was disconnected before delivery was confirmed."
                    )

                    connectionManager.disconnect()

                    isConnecting = false

                    selectedDevice = null

                    connectionStatusText.text =
                        "Status: Disconnected"

                    Toast.makeText(
                        this,
                        "Device disconnected.",
                        Toast.LENGTH_SHORT
                    ).show()
                }

                // STOP LISTENING

                connectionManager.isListening() -> {

                    connectionManager.stopServer()

                    connectionStatusText.text =
                        "Status: Not connected"
                }

                // START LISTENING

                else -> {

                    discoveryManager.stopDiscovery()

                    connectionStatusText.text =
                        "Status: Waiting for connection..."

                    connectionManager.startServer(

                        onConnected = {

                            runOnUiThread {

                                if (!isFinishing && !isDestroyed) {

                                    isConnecting = false

                                    if (connectionManager.isConnected()) {

                                        connectionStatusText.text =
                                            "Status: Connected! (Receiver)"

                                        startReceivingMessages()

                                        Toast.makeText(
                                            this@MainActivity,
                                            "Device connected!",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }

                                    refreshHomeBluetoothStatus()
                                }
                            }
                        },

                        onError = { error ->

                            runOnUiThread {

                                if (!isFinishing && !isDestroyed) {

                                    isConnecting = false

                                    connectionStatusText.text =
                                        "Status: $error"

                                    refreshHomeBluetoothStatus()

                                    Toast.makeText(
                                        this@MainActivity,
                                        error,
                                        Toast.LENGTH_LONG
                                    ).show()
                                }
                            }
                        }
                    )
                }
            }

            refreshHomeBluetoothStatus()
        }


// OPEN BLUETOOTH RADAR FROM SETTINGS

        @Suppress("MissingPermission")
        private fun openSettingsBluetoothRadar() {

            if (isFinishing || isDestroyed) return

            if (!hasConnectPermission()) {

                requestBluetoothPermissions()

                return
            }

            val adapter =
                discoveryManager.getBluetoothAdapter()

            if (adapter == null || !adapter.isEnabled) {

                checkBluetoothStatus()

                return
            }

            if (isConnecting || isSendingLetter) {

                Toast.makeText(
                    this,
                    "Please wait for the current operation to finish.",
                    Toast.LENGTH_SHORT
                ).show()

                return
            }

            // Stop waiting for incoming connections
            // before searching for an outgoing connection.

            connectionManager.stopServer()

            discoveryManager.stopDiscovery()

            refreshHomeBluetoothStatus()

            val intent = Intent(
                this,
                BluetoothRadarActivity::class.java
            )

            startActivity(intent)
        }

    private fun openMainArchive(
        archiveType: ArchiveCardView.ArchiveType?
    ) {

        val collectionTab =
            SavedScreenController.CollectionTab.entries
                .firstOrNull {
                    it.name == archiveType?.name
                }

        showMainSaved(collectionTab)
    }

    private fun openMainInbox() {

        mainHomeScreen.visibility = View.GONE

        bluetoothTestingScreen.visibility = View.GONE

        mainSettingsScreen.visibility = View.GONE

        mainInboxScreen.visibility = View.VISIBLE

        mainBottomNavigation.setSelectedTab(
            BottomNavigationView.Tab.INBOX
        )

        inboxScreenController?.refreshRequests()

        mainSavedScreen.visibility = View.GONE

        savedScreenController?.hide()
    }

    private fun restoreMainNavigationSelection() {

        val selectedTab = when {

            mainSavedScreen.visibility == View.VISIBLE ->
                BottomNavigationView.Tab.SAVED

            mainInboxScreen.visibility == View.VISIBLE ->
                BottomNavigationView.Tab.INBOX

            mainSettingsScreen.visibility == View.VISIBLE ->
                BottomNavigationView.Tab.SETTINGS

            else ->
                BottomNavigationView.Tab.HOME
        }

        mainBottomNavigation.setSelectedTab(selectedTab)
    }


    private fun openHomeMemoryLetter(
        letter: LetterEntity
    ) {

        SavedLetterViewer.show(

            activity = this,

            letter = letter,

            letterDao = letterDao
        )
    }


    @Suppress("MissingPermission")
    private fun refreshHomeBluetoothStatus() {

        val bluetoothManager =
            getSystemService(
                Context.BLUETOOTH_SERVICE
            ) as? BluetoothManager

        val adapter = bluetoothManager?.adapter

        val status = when {

            adapter == null -> {

                BluetoothStatusView.Status.UNAVAILABLE
            }

            !hasConnectPermission() -> {

                BluetoothStatusView.Status.UNKNOWN
            }

            !adapter.isEnabled -> {

                BluetoothStatusView.Status.OFF
            }

            connectionManager.isConnected() -> {

                BluetoothStatusView.Status.CONNECTED
            }

            else -> {

                BluetoothStatusView.Status.DISCONNECTED
            }
        }

        homeScreenController?.updateBluetoothStatus(
            status
        )
        settingsScreenController?.refreshBluetoothState()
    }

    @Suppress("MissingPermission")
    private fun checkBluetoothStatus(
        showEnableDialog: Boolean = true
    ) {

        val bluetoothManager =
            getSystemService(
                Context.BLUETOOTH_SERVICE
            ) as BluetoothManager

        val adapter = bluetoothManager.adapter ?: return

        if (!hasConnectPermission()) return

        if (adapter.isEnabled) {

            Toast.makeText(
                this,
                "Bluetooth is ON!",
                Toast.LENGTH_SHORT
            ).show()

        } else if (showEnableDialog) {

            val intent =
                Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE)

            enableBluetoothLauncher.launch(intent)
        }
    }

    @Suppress("MissingPermission")
    private fun synchronizeBluetoothConnection() {

        if (!hasConnectPermission()) return

        val connectedAddress =
            connectionManager.getConnectedDeviceAddress()

        if (connectedAddress == null) {

            if (!isConnecting) {

                connectionStatusText.text =
                    "Status: Not connected"
            }

            return
        }

        val adapter =
            discoveryManager.getBluetoothAdapter()
                ?: return

        val connectedDevice =
            adapter.getRemoteDevice(connectedAddress)

        val deviceName =
            connectedDevice.name ?: "Unknown Device"

        selectedDevice = connectedDevice

        isConnecting = false

        connectionStatusText.text =
            "Status: Connected to $deviceName"

        startReceivingMessages()
    }

    private fun observeSettingsBluetoothStatus() {

        lifecycleScope.launch {

            repeatOnLifecycle(Lifecycle.State.RESUMED) {

                while (true) {

                    if (
                        mainSettingsScreen.visibility == View.VISIBLE ||
                        mainHomeScreen.visibility == View.VISIBLE
                    ) {

                        refreshHomeBluetoothStatus()
                    }

                    delay(750L)
                }
            }
        }
    }

    override fun onStart() {

        super.onStart()

        setupDeviceReceiver()

        synchronizeBluetoothConnection()
    }


    override fun onResume() {

        super.onResume()

        refreshHomeBluetoothStatus()
    }

    override fun onPostResume() {

        super.onPostResume()

        showPendingIncomingPopup()
    }


    override fun onStop() {

        discoveryManager.unregisterReceiver()
        discoveryManager.stopDiscovery()

        super.onStop()
    }


    override fun onDestroy() {

        settingsScreenController?.release()

        savedScreenController?.release()

        settingsScreenController = null

        inboxScreenController?.release()

        inboxScreenController = null

        homeScreenController?.release()

        homeScreenController = null

        connectionManager.disconnect()

        super.onDestroy()
    }

}
