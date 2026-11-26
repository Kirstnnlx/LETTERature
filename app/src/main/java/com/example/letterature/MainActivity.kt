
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

    // Retains support for the original letter composer.
    private val letterComposerLauncher =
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

                val letter = encodedLetter?.let {
                    LetterProtocol.decode(it)
                }

                if (
                    letter != null &&
                    !recipientAddress.isNullOrBlank()
                ) {

                    if (isSendingLetter) {

                        Toast.makeText(
                            this,
                            "A letter is already being sent.",
                            Toast.LENGTH_SHORT
                        ).show()

                    } else {

                        pendingLetter = letter
                        pendingRecipientAddress = recipientAddress

                        sendPersonalizedLetter(letter)
                    }

                } else {

                    Toast.makeText(
                        this,
                        "Unable to read the letter or identify its recipient.",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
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
        setContentView(R.layout.activity_main)

        ViewCompat.setOnApplyWindowInsetsListener(
            findViewById(R.id.main)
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
                    isFavorite = false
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

        val root = findViewById<android.view.ViewGroup>(R.id.main)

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
        root.addView(scrollView)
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


    // Receives messages and saves valid letters.

    private fun startReceivingMessages() {

        connectionManager.startReceiving(

            onMessageReceived = { message, senderAddress ->

                runOnUiThread {

                    val letter = LetterProtocol.decode(message)

                    if (letter != null) {

                        appendMessage(
                            "💌 Letter Received\n" +
                                    "From: ${letter.senderName}\n" +
                                    "To: ${letter.recipientName}\n" +
                                    "Message: ${letter.message}\n" +
                                    "Stationery: ${letter.stationeryId}\n" +
                                    "Letter ID: ${letter.id}"
                        )

                        saveLetter(
                            letter = letter,
                            isReceived = true,

                            onSaved = {

                                sendLetterAcknowledgment(
                                    letterId = letter.id,
                                    recipientAddress = senderAddress
                                )
                            }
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

    override fun onStart() {

        super.onStart()

        setupDeviceReceiver()

        synchronizeBluetoothConnection()
    }

    override fun onStop() {

        discoveryManager.unregisterReceiver()
        discoveryManager.stopDiscovery()

        super.onStop()
    }

    override fun onDestroy() {

        connectionManager.disconnect()

        super.onDestroy()
    }
}
