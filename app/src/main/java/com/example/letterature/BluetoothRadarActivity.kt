package com.example.letterature

import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.letterature.bluetooth.BluetoothDiscoveryManager
import com.example.letterature.ui.BluetoothRadarView
import android.graphics.drawable.GradientDrawable
import com.example.letterature.bluetooth.BluetoothConnectionManager
import androidx.appcompat.app.AlertDialog
import android.net.Uri
import android.provider.Settings
import android.content.BroadcastReceiver
import android.content.Context
import android.content.IntentFilter

class BluetoothRadarActivity : AppCompatActivity() {

    companion object {

        const val EXTRA_RECIPIENT_NAME =
            "extra_recipient_name"

        const val EXTRA_RECIPIENT_ADDRESS =
            "extra_recipient_address"
    }

    private lateinit var discoveryManager: BluetoothDiscoveryManager

    private lateinit var connectionManager: BluetoothConnectionManager

    private lateinit var radarContainer: FrameLayout
    private lateinit var radarView: BluetoothRadarView

    private lateinit var backButton: Button
    private lateinit var scanAgainButton: Button

    private lateinit var connectRecipientButton: Button

    private lateinit var radarStatusText: TextView
    private lateinit var radarSubtitle: TextView
    private lateinit var deviceCountText: TextView
    private lateinit var nearbyDevicesContainer: LinearLayout

    private val discoveredDevices =
        linkedMapOf<String, BluetoothDevice>()

    private val pairedDevices =
        linkedMapOf<String, BluetoothDevice>()

    private var isScanning = false

    private var hasStartedInitialScan = false

    private var selectedDevice: BluetoothDevice? = null

    private var isConnecting = false

    private val bluetoothStateReceiver =
        object : BroadcastReceiver() {

            override fun onReceive(
                context: Context?,
                intent: Intent?
            ) {

                if (intent?.action !=
                    BluetoothAdapter.ACTION_STATE_CHANGED
                ) return

                val state = intent.getIntExtra(
                    BluetoothAdapter.EXTRA_STATE,
                    BluetoothAdapter.ERROR
                )

                when (state) {

                    BluetoothAdapter.STATE_OFF -> {

                        if (isConnecting) {

                            showConnectionFailure(
                                "Bluetooth was turned off."
                            )
                        }

                        showBluetoothDisabledState()
                    }

                    BluetoothAdapter.STATE_ON -> {

                        radarSubtitle.text =
                            "Find nearby devices"

                        radarStatusText.text =
                            "Bluetooth is ready."

                        scanAgainButton.text =
                            "Scan again"
                    }
                }
            }
        }

    // BLUETOOTH PERMISSION REQUEST

    private val permissionLauncher =
        registerForActivityResult(
            ActivityResultContracts.RequestMultiplePermissions()
        ) {

            if (hasRequiredPermissions()) {

                startBluetoothScan()

            } else {

                showPermissionDeniedState()

                val permanentlyDenied =
                    requiredPermissions().any { permission ->

                        ContextCompat.checkSelfPermission(
                            this,
                            permission
                        ) != PackageManager.PERMISSION_GRANTED &&
                                !shouldShowRequestPermissionRationale(
                                    permission
                                )
                    }

                if (permanentlyDenied) {

                    showPermissionSettingsDialog()
                }
            }
        }

    // ENABLE BLUETOOTH REQUEST

    private val enableBluetoothLauncher =
        registerForActivityResult(
            ActivityResultContracts.StartActivityForResult()
        ) { result ->

            if (result.resultCode == RESULT_OK) {

                startBluetoothScan()

            } else {

                showBluetoothDisabledState()
            }
        }

    private fun showBluetoothDisabledState() {

        isScanning = false

        radarView.stopScanning()
        radarView.clearDevices()

        discoveredDevices.clear()
        pairedDevices.clear()

        selectedDevice = null

        updateConnectButton()

        radarSubtitle.text =
            "Bluetooth is turned off"

        radarStatusText.text =
            "Turn on Bluetooth to find recipients."

        deviceCountText.text =
            "Bluetooth unavailable"

        scanAgainButton.text =
            "Turn on Bluetooth"

        showEmptyState(
            "Enable Bluetooth to send letters " +
                    "to nearby devices."
        )
    }

    private fun showPermissionDeniedState() {

        isScanning = false

        radarView.stopScanning()
        radarView.clearDevices()

        discoveredDevices.clear()
        pairedDevices.clear()

        selectedDevice = null

        updateConnectButton()

        radarSubtitle.text =
            "Bluetooth access required"

        radarStatusText.text =
            "Allow permissions to find nearby recipients."

        deviceCountText.text =
            "Permission required"

        scanAgainButton.text =
            "Grant permissions"

        showEmptyState(
            "LETTERature needs Bluetooth permissions " +
                    "to discover and connect to nearby devices."
        )
    }

    private fun showPermissionSettingsDialog() {

        AlertDialog.Builder(this)
            .setTitle("Bluetooth permissions required")
            .setMessage(
                "Please allow the required permissions " +
                        "in LETTERature's app settings."
            )
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Open Settings") { _, _ ->

                val intent = Intent(
                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS
                ).apply {

                    data = Uri.parse("package:$packageName")
                }

                startActivity(intent)
            }
            .show()
    }

    override fun onCreate(savedInstanceState: Bundle?) {

        super.onCreate(savedInstanceState)

        enableEdgeToEdge()

        setContentView(R.layout.activity_bluetooth_radar)

        discoveryManager =
            BluetoothDiscoveryManager(this)

        connectionManager =
            BluetoothConnectionManager.getInstance(this)

        setupWindowInsets()
        initializeViews()
        setupRadar()
        setupListeners()
        updateConnectButton()
    }

    // WINDOW INSETS

    private fun setupWindowInsets() {

        ViewCompat.setOnApplyWindowInsetsListener(
            findViewById(R.id.main)
        ) { view, insets ->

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

    // INITIALIZE VIEWS

    private fun initializeViews() {

        radarContainer =
            findViewById(R.id.radarContainer)

        backButton =
            findViewById(R.id.radarBackButton)

        scanAgainButton =
            findViewById(R.id.scanAgainButton)

        radarStatusText =
            findViewById(R.id.radarStatusText)

        radarSubtitle =
            findViewById(R.id.radarSubtitle)

        deviceCountText =
            findViewById(R.id.deviceCountText)

        nearbyDevicesContainer =
            findViewById(R.id.nearbyDevicesContainer)

        connectRecipientButton =
            findViewById(R.id.connectRecipientButton)
    }

    // ATTACH RADAR VIEW

    private fun setupRadar() {

        findViewById<View>(
            R.id.radarPlaceholder
        ).visibility = View.GONE

        radarView = BluetoothRadarView(this)

        radarView.layoutParams =
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )

        radarContainer.addView(radarView)
    }

    // BUTTON LISTENERS

    private fun setupListeners() {

        backButton.setOnClickListener {

            finish()
        }

        scanAgainButton.setOnClickListener {

            if (isScanning) {

                stopBluetoothScan()

            } else {

                startBluetoothScan()
            }
        }

        connectRecipientButton.setOnClickListener {

            connectToRecipient()
        }
    }

    // REQUIRED PERMISSIONS

    private fun requiredPermissions(): Array<String> {

        return if (
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
        ) {

            arrayOf(
                Manifest.permission.BLUETOOTH_SCAN,
                Manifest.permission.BLUETOOTH_CONNECT
            )

        } else {

            arrayOf(
                Manifest.permission.ACCESS_FINE_LOCATION
            )
        }
    }

    private fun hasRequiredPermissions(): Boolean {

        return requiredPermissions().all { permission ->

            ContextCompat.checkSelfPermission(
                this,
                permission
            ) == PackageManager.PERMISSION_GRANTED
        }
    }

    // REGISTER DISCOVERY RECEIVER

    @Suppress("MissingPermission")
    private fun setupDiscoveryReceiver() {

        discoveryManager.registerReceiver(

            onDeviceFound = { device ->

                if (isScanning) {

                    addDiscoveredDevice(device)
                }
            },

            onDiscoveryFinished = {

                if (isScanning && hasRequiredPermissions()) {

                    val adapter =
                        discoveryManager.getBluetoothAdapter()

                    if (adapter?.isDiscovering == false) {

                        finishBluetoothScan()
                    }
                }
            }
        )
    }

    // START ACTUAL BLUETOOTH DISCOVERY

    @Suppress("MissingPermission")
    private fun startBluetoothScan() {

        if (isScanning) return

        if (!discoveryManager.isBluetoothSupported()) {

            radarStatusText.text =
                "Bluetooth is not supported on this device."

            return
        }

        if (!hasRequiredPermissions()) {

            permissionLauncher.launch(
                requiredPermissions()
            )

            return
        }

        val adapter =
            discoveryManager.getBluetoothAdapter()
                ?: return

        if (!adapter.isEnabled) {

            enableBluetoothLauncher.launch(
                Intent(
                    BluetoothAdapter.ACTION_REQUEST_ENABLE
                )
            )

            return
        }

        // Wait for any previous discovery to finish.

        if (adapter.isDiscovering) {

            radarStatusText.text =
                "Bluetooth is busy. Please try again."

            return
        }

        selectedDevice = null

        updateConnectButton()

        discoveredDevices.clear()

        loadPairedDevices()

        radarView.clearDevices()

        nearbyDevicesContainer.removeAllViews()

        deviceCountText.text =
            "Searching for devices..."

        radarStatusText.text =
            "Starting Bluetooth scan..."

        isScanning = true

        val started = try {

            discoveryManager.startDiscovery()

        } catch (e: SecurityException) {

            false
        }

        if (started) {

            radarView.startScanning()

            radarSubtitle.text =
                "Finding nearby devices"

            radarStatusText.text =
                "Scanning nearby devices..."

            scanAgainButton.text =
                "Stop scanning"

            if (getAvailableDevices().isEmpty()) {

                showEmptyState(
                    "Looking for nearby Bluetooth devices..."
                )

            } else {

                displayDiscoveredDevices()
            }

        } else {

            isScanning = false

            radarView.stopScanning()

            radarStatusText.text =
                "Unable to start Bluetooth scan."

            scanAgainButton.text =
                "Scan again"

            if (getAvailableDevices().isEmpty()) {

                deviceCountText.text =
                    "No devices found"

                showEmptyState(
                    "Check Bluetooth and try scanning again."
                )

            } else {

                displayDiscoveredDevices()
            }
        }
    }

    @Suppress("MissingPermission")
    private fun loadPairedDevices() {

        pairedDevices.clear()

        if (!hasRequiredPermissions()) return

        discoveryManager.getPairedDevices().forEach { device ->

            pairedDevices[device.address] = device
        }
    }

    private fun getAvailableDevices(): List<BluetoothDevice> {

        val combinedDevices =
            linkedMapOf<String, BluetoothDevice>()

        combinedDevices.putAll(discoveredDevices)

        pairedDevices.forEach { (address, device) ->

            if (!combinedDevices.containsKey(address)) {

                combinedDevices[address] = device
            }
        }

        return combinedDevices.values.toList()
    }

    // ADD REAL DISCOVERED DEVICES

    @Suppress("MissingPermission")
    private fun addDiscoveredDevice(
        device: BluetoothDevice
    ) {

        if (isConnecting || !hasRequiredPermissions()) return

        val address = device.address

        val deviceName =
            device.name ?: "Unknown Device"

        val isNewDevice =
            !discoveredDevices.containsKey(address)

        discoveredDevices[address] = device

        // Display the device on the radar.

        radarView.addDevice(
            address = address,
            name = deviceName
        )

        // Update the nearby devices list.

        if (isNewDevice) {

            displayDiscoveredDevices()
        }
    }

    // DISPLAY DISCOVERED DEVICES

    @Suppress("MissingPermission")
    private fun displayDiscoveredDevices() {

        nearbyDevicesContainer.removeAllViews()

        if (!hasRequiredPermissions()) return

        val availableDevices = getAvailableDevices()

        val nearbyCount = discoveredDevices.size

        val pairedOnlyCount =
            pairedDevices.keys.count { address ->

                !discoveredDevices.containsKey(address)
            }

        deviceCountText.text =
            "$nearbyCount nearby · $pairedOnlyCount paired only"

        availableDevices.forEach { device ->

            val deviceName =
                device.name ?: "Unknown Device"

            val isSelected =
                selectedDevice?.address == device.address

            val isNearby =
                discoveredDevices.containsKey(device.address)

            val isPaired =
                pairedDevices.containsKey(device.address)

            val deviceStatus = when {

                isNearby && isPaired ->
                    "Nearby · Paired"

                isNearby ->
                    "Discovered nearby"

                else ->
                    "Previously paired · Not detected"
            }

            val cardBackground = GradientDrawable().apply {

                cornerRadius = dp(14).toFloat()

                setColor(
                    Color.parseColor(
                        if (isSelected) "#F5DFE7"
                        else "#FFFFFF"
                    )
                )

                setStroke(
                    dp(if (isSelected) 2 else 1),
                    Color.parseColor(
                        if (isSelected) "#BD365E"
                        else "#E4DAD3"
                    )
                )
            }

            val deviceRow = TextView(this).apply {

                text = if (isSelected) {

                    "$deviceName\n$deviceStatus\nSelected recipient"

                } else {

                    "$deviceName\n$deviceStatus"
                }

                textSize = 15f

                setTextColor(
                    Color.parseColor("#382B25")
                )

                background = cardBackground

                setPadding(
                    dp(16),
                    dp(14),
                    dp(16),
                    dp(14)
                )

                layoutParams =
                    LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    ).apply {

                        bottomMargin = dp(8)
                    }

                isClickable = true

                isFocusable = true

                setOnClickListener {

                    selectRecipient(device)
                }
            }

            nearbyDevicesContainer.addView(deviceRow)
        }
    }

    @Suppress("MissingPermission")
    private fun selectRecipient(
        device: BluetoothDevice
    ) {

        if (isConnecting || !hasRequiredPermissions()) return

        if (isScanning) {

            stopBluetoothScan()
        }

        selectedDevice = device

        updateConnectButton()

        val deviceName =
            device.name ?: "Unknown Device"

        radarSubtitle.text =
            "Recipient selected"

        radarStatusText.text =
            "Selected: $deviceName"

        displayDiscoveredDevices()
    }

    @Suppress("MissingPermission")
    private fun updateConnectButton() {

        val device = selectedDevice

        if (device == null || !hasRequiredPermissions()) {

            connectRecipientButton.isEnabled = false

            connectRecipientButton.alpha = 0.5f

            connectRecipientButton.text =
                "Select a recipient"

        } else {

            val deviceName =
                device.name ?: "Unknown Device"

            connectRecipientButton.isEnabled = true

            connectRecipientButton.alpha = 1f

            connectRecipientButton.text =
                "Connect to $deviceName"
        }
    }

    @Suppress("MissingPermission")
    private fun connectToRecipient() {

        if (isConnecting) return

        if (!hasRequiredPermissions()) return

        val device = selectedDevice ?: return

        val deviceName =
            device.name ?: "Unknown Device"

        val adapter =
            discoveryManager.getBluetoothAdapter()
                ?: return

        if (!adapter.isEnabled) {

            radarStatusText.text =
                "Please turn on Bluetooth first."

            return
        }

        if (connectionManager.isConnectedTo(device)) {

            showConnectionSuccess(deviceName)

            return
        }

        if (connectionManager.isConnected()) {

            AlertDialog.Builder(this)
                .setTitle("Switch recipient?")
                .setMessage(
                    "Your current Bluetooth connection will be closed."
                )
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Connect") { _, _ ->

                    beginRecipientConnection(device)
                }
                .show()

        } else {

            beginRecipientConnection(device)
        }
    }

    @Suppress("MissingPermission")
    private fun beginRecipientConnection(
        device: BluetoothDevice
    ) {

        if (isConnecting || !hasRequiredPermissions()) return

        val deviceName =
            device.name ?: "Unknown Device"

        if (isScanning) {

            stopBluetoothScan()
        }

        val adapter =
            discoveryManager.getBluetoothAdapter()
                ?: return

        if (adapter.isDiscovering) {

            radarStatusText.text =
                "Finishing scan. Please tap Connect again."

            return
        }

        isConnecting = true

        connectionManager.disconnect()

        connectRecipientButton.isEnabled = false
        connectRecipientButton.alpha = 0.5f
        connectRecipientButton.text = "Connecting..."

        scanAgainButton.isEnabled = false
        backButton.isEnabled = false

        radarSubtitle.text =
            "Establishing connection"

        radarStatusText.text =
            "Connecting to $deviceName..."

        connectionManager.connectToDevice(

            device = device,

            onConnected = {

                runOnUiThread {

                    if (!isFinishing && !isDestroyed) {

                        if (connectionManager.isConnectedTo(device)) {

                            showConnectionSuccess(deviceName)

                        } else {

                            showConnectionFailure(
                                "Unable to verify the selected recipient."
                            )
                        }
                    }
                }
            },

            onError = { error ->

                runOnUiThread {

                    if (!isFinishing && !isDestroyed) {

                        showConnectionFailure(error)
                    }
                }
            }
        )
    }

    @Suppress("MissingPermission")
    private fun showConnectionSuccess(
        deviceName: String
    ) {

        isConnecting = false

        scanAgainButton.isEnabled = true
        backButton.isEnabled = true

        radarSubtitle.text =
            "Connection established"

        radarStatusText.text =
            "Connected to $deviceName"

        connectRecipientButton.isEnabled = true
        connectRecipientButton.alpha = 1f
        connectRecipientButton.text = "Connected"

        AlertDialog.Builder(this)
            .setTitle("Connection successful")
            .setMessage(
                "You are now connected to $deviceName."
            )
            .setCancelable(false)
            .setPositiveButton("Done") { _, _ ->

                val device = selectedDevice

                if (!hasRequiredPermissions()) {

                    showPermissionDeniedState()

                } else if (
                    device == null ||
                    !connectionManager.isConnectedTo(device)
                ) {

                    showConnectionFailure(
                        "The recipient is no longer connected."
                    )

                } else {

                    val resultIntent = Intent().apply {

                        putExtra(
                            EXTRA_RECIPIENT_NAME,
                            device.name ?: deviceName
                        )

                        putExtra(
                            EXTRA_RECIPIENT_ADDRESS,
                            device.address
                        )
                    }

                    setResult(
                        RESULT_OK,
                        resultIntent
                    )

                    finish()
                }
            }
            .show()
    }

    private fun showConnectionFailure(
        error: String
    ) {

        isConnecting = false

        scanAgainButton.isEnabled = true
        backButton.isEnabled = true

        radarSubtitle.text =
            "Connection unsuccessful"

        radarStatusText.text =
            "Unable to connect"

        updateConnectButton()

        AlertDialog.Builder(this)
            .setTitle("Connection failed")
            .setMessage(
                "$error\n\n" +
                        "Make sure LETTERature is open " +
                        "on the recipient's device and " +
                        "ready to receive a connection."
            )
            .setPositiveButton("OK", null)
            .show()
    }

    // EMPTY STATE

    private fun showEmptyState(message: String) {

        nearbyDevicesContainer.removeAllViews()

        val emptyText = TextView(this).apply {

            text = message

            textSize = 14f

            gravity = android.view.Gravity.CENTER

            setTextColor(
                Color.parseColor("#795548")
            )

            setPadding(
                dp(16),
                dp(24),
                dp(16),
                dp(24)
            )
        }

        nearbyDevicesContainer.addView(emptyText)
    }

    // DISCOVERY FINISHED

    private fun finishBluetoothScan() {

        isScanning = false

        radarView.stopScanning()

        radarSubtitle.text =
            "Find nearby devices"

        radarStatusText.text =
            "Scan completed"

        scanAgainButton.text =
            "Scan again"

        if (getAvailableDevices().isEmpty()) {

            deviceCountText.text =
                "No devices found"

            showEmptyState(
                "No nearby or paired devices found. " +
                        "Make sure the other device is discoverable."
            )

        } else {

            displayDiscoveredDevices()
        }
    }

    // STOP BLUETOOTH DISCOVERY

    private fun stopBluetoothScan() {

        val wasScanning = isScanning

        isScanning = false

        if (wasScanning) {

            discoveryManager.stopDiscovery()
        }

        radarView.stopScanning()

        radarSubtitle.text =
            "Find nearby devices"

        radarStatusText.text =
            "Scanning stopped"

        scanAgainButton.text =
            "Scan again"

        if (getAvailableDevices().isEmpty()) {

            deviceCountText.text =
                "No devices found"

            showEmptyState(
                "Tap Scan again to find nearby devices."
            )

        } else {

            displayDiscoveredDevices()
        }
    }

    // ACTIVITY LIFECYCLE

    override fun onStart() {

        super.onStart()

        setupDiscoveryReceiver()

        ContextCompat.registerReceiver(
            this,
            bluetoothStateReceiver,
            IntentFilter(
                BluetoothAdapter.ACTION_STATE_CHANGED
            ),
            ContextCompat.RECEIVER_EXPORTED
        )
    }

    override fun onResume() {

        super.onResume()

        if (!hasStartedInitialScan) {

            hasStartedInitialScan = true

            radarContainer.postDelayed({

                if (!isFinishing &&
                    !isDestroyed &&
                    lifecycle.currentState.isAtLeast(
                        androidx.lifecycle.Lifecycle.State.RESUMED
                    ) &&
                    !isScanning &&
                    !isConnecting
                ) {

                    startBluetoothScan()
                }

            }, 800L)
        }
    }

    override fun onStop() {

        unregisterReceiver(bluetoothStateReceiver)

        discoveryManager.unregisterReceiver()

        if (isScanning) {

            stopBluetoothScan()
        }

        super.onStop()
    }

    private fun dp(value: Int): Int {

        return (
                value * resources.displayMetrics.density
                ).toInt()
    }
}