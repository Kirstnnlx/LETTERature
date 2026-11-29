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
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.ColorFilter
import android.graphics.PixelFormat
import android.graphics.drawable.Drawable
import android.view.Gravity
import android.widget.ImageView
import android.graphics.drawable.ColorDrawable
import android.view.WindowManager
import androidx.appcompat.widget.AppCompatButton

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

    // BLUETOOTH STATE RECEIVER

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

                        updateScanButtonAppearance()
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

    // BLUETOOTH DISABLED STATE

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

        updateScanButtonAppearance()
    }

    // PERMISSION DENIED STATE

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

        updateScanButtonAppearance()
    }


    private fun showPermissionSettingsDialog() {

        showRadarDialog(
            title = "Bluetooth access needed",
            message = "Please allow the required Bluetooth " +
                    "permissions in LETTERature's app settings.",
            positiveText = "Open Settings",
            negativeText = "Cancel",
            onPositive = {

                val intent = Intent(
                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS
                ).apply {

                    data = Uri.parse("package:$packageName")
                }

                startActivity(intent)
            }
        )
    }

    // ACTIVITY CREATION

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
        updateScanButtonAppearance()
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

    // COMPACT SCAN BUTTON APPEARANCE

    private fun updateScanButtonAppearance() {

        val currentText =
            scanAgainButton.text.toString()

        val iconRes = when {

            isScanning -> {

                scanAgainButton.text = "Stop scan"

                R.drawable.ic_scan_stop
            }

            currentText == "Turn on Bluetooth" ||
                    currentText == "Enable" -> {

                scanAgainButton.text = "Enable"

                0
            }

            currentText == "Grant permissions" ||
                    currentText == "Allow" -> {

                scanAgainButton.text = "Allow"

                0
            }

            else -> {

                scanAgainButton.text = "Scan again"

                R.drawable.ic_scan_refresh
            }
        }

        scanAgainButton
            .setCompoundDrawablesRelativeWithIntrinsicBounds(
                iconRes,
                0,
                0,
                0
            )

        scanAgainButton.compoundDrawablePadding = dp(5)

        scanAgainButton.contentDescription = when {

            isScanning ->
                "Stop Bluetooth scanning"

            scanAgainButton.text.toString() == "Enable" ->
                "Turn on Bluetooth"

            scanAgainButton.text.toString() == "Allow" ->
                "Grant Bluetooth permissions"

            else ->
                "Scan for nearby Bluetooth devices"
        }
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

        updateScanButtonAppearance()
    }

    // LOAD PREVIOUSLY PAIRED DEVICES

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

        radarView.addDevice(
            address = address,
            name = deviceName
        )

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

            val iconColor = when {

                isNearby && isPaired -> "#AEC5D9"

                isNearby -> "#C7D0AF"

                else -> "#D5B88D"
            }

            // CARD BACKGROUND

            val cardBackground = GradientDrawable().apply {

                cornerRadius = dp(16).toFloat()

                setColor(
                    Color.parseColor(
                        if (isSelected) "#EEE0DD"
                        else "#FFFCF7"
                    )
                )

                setStroke(
                    dp(if (isSelected) 2 else 1),
                    Color.parseColor(
                        if (isSelected) "#943D46"
                        else "#DFD1C5"
                    )
                )
            }

            // MAIN DEVICE CARD

            val deviceRow = LinearLayout(this).apply {

                orientation = LinearLayout.HORIZONTAL

                gravity = Gravity.CENTER_VERTICAL

                background = cardBackground

                minimumHeight = dp(66)

                setPadding(
                    dp(12),
                    dp(10),
                    dp(12),
                    dp(10)
                )

                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    bottomMargin = dp(8)
                }

                isClickable = true

                isFocusable = true

                this.isSelected = isSelected

                contentDescription =
                    "$deviceName, $deviceStatus" +
                            if (isSelected) ", Selected recipient"
                            else ""

                setOnClickListener {
                    selectRecipient(device)
                }
            }

            // COLORED DEVICE ILLUSTRATION

            val deviceIcon = ImageView(this).apply {

                layoutParams = LinearLayout.LayoutParams(
                    dp(42),
                    dp(42)
                ).apply {
                    marginEnd = dp(10)
                }

                setImageDrawable(
                    createRadarDeviceIcon(iconColor)
                )

                scaleType = ImageView.ScaleType.FIT_CENTER

                importantForAccessibility =
                    View.IMPORTANT_FOR_ACCESSIBILITY_NO
            }

            // DEVICE INFORMATION

            val informationContainer = LinearLayout(this).apply {

                orientation = LinearLayout.VERTICAL

                gravity = Gravity.CENTER_VERTICAL

                layoutParams = LinearLayout.LayoutParams(
                    0,
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    1f
                )
            }

            // DEVICE NAME

            val nameText = TextView(this).apply {

                text = deviceName

                textSize = 15f

                typeface = Typeface.create(
                    "sans-serif-medium",
                    Typeface.NORMAL
                )

                setTextColor(
                    Color.parseColor("#382B25")
                )

                maxLines = 1

                ellipsize =
                    android.text.TextUtils.TruncateAt.END
            }

            // DEVICE STATUS

            val statusText = TextView(this).apply {

                text = deviceStatus

                textSize = 11f

                typeface = Typeface.create(
                    "sans-serif",
                    Typeface.NORMAL
                )

                setTextColor(
                    Color.parseColor("#795548")
                )

                maxLines = 2

                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    topMargin = dp(4)
                }
            }

            informationContainer.addView(nameText)

            informationContainer.addView(statusText)

            // SELECTION INDICATOR

            val selectionIndicator = TextView(this).apply {

                layoutParams = LinearLayout.LayoutParams(
                    dp(22),
                    dp(22)
                ).apply {
                    marginStart = dp(10)
                }

                gravity = Gravity.CENTER

                includeFontPadding = false

                text =
                    if (isSelected) "✓"
                    else ""

                textSize = 13f

                typeface = Typeface.DEFAULT_BOLD

                setTextColor(
                    Color.parseColor("#FFF7EF")
                )

                background = GradientDrawable().apply {

                    shape = GradientDrawable.OVAL

                    setColor(
                        if (isSelected)
                            Color.parseColor("#943D46")
                        else
                            Color.TRANSPARENT
                    )

                    setStroke(
                        dp(1),
                        Color.parseColor(
                            if (isSelected) "#943D46"
                            else "#C9B5A2"
                        )
                    )
                }

                importantForAccessibility =
                    View.IMPORTANT_FOR_ACCESSIBILITY_NO
            }

            // ASSEMBLE CARD

            deviceRow.addView(deviceIcon)

            deviceRow.addView(informationContainer)

            deviceRow.addView(selectionIndicator)

            nearbyDevicesContainer.addView(deviceRow)
        }
    }

    // VINTAGE DEVICE ILLUSTRATION

    private fun createRadarDeviceIcon(
        bodyColor: String
    ): Drawable {

        return object : Drawable() {

            private val paint =
                Paint(Paint.ANTI_ALIAS_FLAG)

            override fun draw(canvas: Canvas) {

                canvas.save()

                val scale =
                    minOf(
                        bounds.width(),
                        bounds.height()
                    ) / 48f

                canvas.translate(
                    bounds.exactCenterX() - 24f * scale,
                    bounds.exactCenterY() - 24f * scale
                )

                canvas.scale(scale, scale)

                paint.style = Paint.Style.FILL

                // SOFT CIRCULAR BACKGROUND

                paint.color =
                    Color.parseColor("#F1E9DE")

                canvas.drawCircle(
                    24f,
                    24f,
                    22f,
                    paint
                )

                // SLIGHTLY TILTED PHONE

                canvas.save()

                canvas.rotate(-7f, 24f, 24f)

                val phoneBody =
                    RectF(11f, 4f, 37f, 44f)

                paint.color =
                    Color.parseColor(bodyColor)

                canvas.drawRoundRect(
                    phoneBody,
                    5f,
                    5f,
                    paint
                )

                // PHONE OUTLINE

                paint.style = Paint.Style.STROKE

                paint.strokeWidth = 1f

                paint.color =
                    Color.parseColor("#927B6C")

                canvas.drawRoundRect(
                    phoneBody,
                    5f,
                    5f,
                    paint
                )

                // PHONE SCREEN

                paint.style = Paint.Style.FILL

                paint.color =
                    Color.parseColor("#FFF7EF")

                canvas.drawRoundRect(
                    RectF(14f, 10f, 34f, 36f),
                    2f,
                    2f,
                    paint
                )

                // LITTLE ENVELOPE

                val envelope =
                    RectF(17f, 18f, 31f, 28f)

                paint.color =
                    Color.parseColor(bodyColor)

                canvas.drawRoundRect(
                    envelope,
                    1.5f,
                    1.5f,
                    paint
                )

                paint.style = Paint.Style.STROKE

                paint.strokeWidth = 0.7f

                paint.color =
                    Color.parseColor("#927B6C")

                canvas.drawRoundRect(
                    envelope,
                    1.5f,
                    1.5f,
                    paint
                )

                canvas.drawLine(
                    17f, 18f,
                    24f, 23f,
                    paint
                )

                canvas.drawLine(
                    24f, 23f,
                    31f, 18f,
                    paint
                )

                // SPEAKER AND HOME INDICATOR

                paint.strokeCap = Paint.Cap.ROUND

                paint.strokeWidth = 1.2f

                canvas.drawLine(
                    22f, 7f,
                    26f, 7f,
                    paint
                )

                canvas.drawLine(
                    22f, 40f,
                    26f, 40f,
                    paint
                )

                canvas.restore()

                // GOLDEN SPARKLE

                paint.color =
                    Color.parseColor("#C6A267")

                paint.strokeWidth = 1.5f

                canvas.drawLine(
                    41f, 4f,
                    41f, 12f,
                    paint
                )

                canvas.drawLine(
                    37f, 8f,
                    45f, 8f,
                    paint
                )

                canvas.restore()
            }

            override fun getIntrinsicWidth(): Int =
                dp(48)

            override fun getIntrinsicHeight(): Int =
                dp(48)

            override fun setAlpha(alpha: Int) {
                paint.alpha = alpha
            }

            override fun setColorFilter(
                colorFilter: ColorFilter?
            ) {
                paint.colorFilter = colorFilter
            }

            @Suppress("DEPRECATION")
            override fun getOpacity(): Int =
                PixelFormat.TRANSLUCENT
        }
    }

    // SELECT RECIPIENT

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

    // UPDATE CONNECTION BUTTON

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

    // CONNECT TO SELECTED RECIPIENT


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

            showRadarDialog(
                title = "Switch recipient?",
                message = "Your current Bluetooth connection " +
                        "will be closed to connect to $deviceName.",
                positiveText = "Connect",
                negativeText = "Cancel",
                onPositive = {

                    beginRecipientConnection(device)
                }
            )

        } else {

            beginRecipientConnection(device)
        }
    }

    // BEGIN CONNECTION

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


    private fun showRadarDialog(
        title: String,
        message: String,
        positiveText: String,
        negativeText: String? = null,
        cancelable: Boolean = true,
        isSuccess: Boolean = false,
        isError: Boolean = false,
        onPositive: () -> Unit = {}
    ) {

        val container = LinearLayout(this).apply {

            orientation = LinearLayout.VERTICAL

            gravity = Gravity.CENTER_HORIZONTAL

            setPadding(
                dp(24),
                dp(26),
                dp(24),
                dp(22)
            )

            background = GradientDrawable().apply {

                cornerRadius = dp(26).toFloat()

                setColor(
                    Color.parseColor("#FFFCF7")
                )

                setStroke(
                    dp(1),
                    Color.parseColor("#DFD1C5")
                )
            }
        }

        // ILLUSTRATION

        val illustrationContainer = FrameLayout(this).apply {

            layoutParams = LinearLayout.LayoutParams(
                dp(88),
                dp(88)
            )
        }

        val illustration = ImageView(this).apply {

            layoutParams = FrameLayout.LayoutParams(
                dp(80),
                dp(80),
                Gravity.CENTER
            )

            setImageResource(
                R.drawable.ic_bluetooth_radar
            )

            scaleType = ImageView.ScaleType.FIT_CENTER

            importantForAccessibility =
                View.IMPORTANT_FOR_ACCESSIBILITY_NO
        }

        illustrationContainer.addView(illustration)

        // CONNECTION STATUS INDICATOR

        if (isSuccess || isError) {

            val indicator = TextView(this).apply {

                layoutParams = FrameLayout.LayoutParams(
                    dp(30),
                    dp(30),
                    Gravity.BOTTOM or Gravity.END
                )

                text = if (isSuccess) "✓" else "!"

                textSize = 17f

                gravity = Gravity.CENTER

                includeFontPadding = false

                typeface = Typeface.DEFAULT_BOLD

                setTextColor(
                    Color.parseColor("#FFF7EF")
                )

                background = GradientDrawable().apply {

                    shape = GradientDrawable.OVAL

                    setColor(
                        Color.parseColor(
                            if (isSuccess) "#758D65"
                            else "#943D46"
                        )
                    )

                    setStroke(
                        dp(2),
                        Color.parseColor("#FFFCF7")
                    )
                }

                importantForAccessibility =
                    View.IMPORTANT_FOR_ACCESSIBILITY_NO
            }

            illustrationContainer.addView(indicator)
        }

        container.addView(illustrationContainer)

        // SERIF HEADING

        val titleText = TextView(this).apply {

            text = title

            textSize = 25f

            gravity = Gravity.CENTER

            typeface = Typeface.create(
                "serif",
                Typeface.BOLD
            )

            setTextColor(
                Color.parseColor("#382B25")
            )

            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = dp(14)
            }
        }

        container.addView(titleText)

        // DESCRIPTION

        val messageText = TextView(this).apply {

            text = message

            textSize = 13f

            gravity = Gravity.CENTER

            setTextColor(
                Color.parseColor("#795548")
            )

            setLineSpacing(
                dp(3).toFloat(),
                1f
            )

            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = dp(10)
            }
        }

        container.addView(messageText)

        // DIALOG INSTANCE

        val dialog = AlertDialog.Builder(this)
            .setView(container)
            .setCancelable(cancelable)
            .create()

        // BUTTON CONTAINER

        val buttonContainer = LinearLayout(this).apply {

            orientation = LinearLayout.HORIZONTAL

            gravity = Gravity.CENTER

            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = dp(24)
            }
        }

        // OPTIONAL SECONDARY BUTTON

        if (negativeText != null) {

            val negativeButton =
                AppCompatButton(this).apply {

                    text = negativeText

                    textSize = 13f

                    isAllCaps = false

                    background = ContextCompat.getDrawable(
                        this@BluetoothRadarActivity,
                        R.drawable.bg_incoming_decline
                    )

                    backgroundTintList = null

                    stateListAnimator = null

                    minWidth = 0
                    minimumWidth = 0

                    setPadding(
                        dp(8),
                        0,
                        dp(8),
                        0
                    )

                    setTextColor(
                        Color.parseColor("#943D46")
                    )

                    layoutParams = LinearLayout.LayoutParams(
                        0,
                        dp(48),
                        1f
                    ).apply {
                        marginEnd = dp(10)
                    }

                    setOnClickListener {
                        dialog.dismiss()
                    }
                }

            buttonContainer.addView(negativeButton)
        }

        // PRIMARY BUTTON

        val positiveButton =
            AppCompatButton(this).apply {

                text = positiveText

                textSize = 14f

                isAllCaps = false

                typeface = Typeface.DEFAULT_BOLD

                background = ContextCompat.getDrawable(
                    this@BluetoothRadarActivity,
                    R.drawable.bg_incoming_accept
                )

                backgroundTintList = null

                stateListAnimator = null

                minWidth = 0
                minimumWidth = 0

                setPadding(
                    dp(8),
                    0,
                    dp(8),
                    0
                )

                setTextColor(
                    Color.parseColor("#FFF7EF")
                )

                layoutParams = LinearLayout.LayoutParams(
                    0,
                    dp(48),
                    1f
                )

                setOnClickListener {

                    dialog.dismiss()

                    onPositive()
                }
            }

        buttonContainer.addView(positiveButton)

        container.addView(buttonContainer)

        // DISPLAY DIALOG

        dialog.show()

        dialog.setCanceledOnTouchOutside(cancelable)

        dialog.window?.apply {

            setBackgroundDrawable(
                ColorDrawable(Color.TRANSPARENT)
            )

            val dialogWidth = minOf(
                resources.displayMetrics.widthPixels - dp(40),
                dp(380)
            )

            setLayout(
                dialogWidth,
                WindowManager.LayoutParams.WRAP_CONTENT
            )

            addFlags(
                WindowManager.LayoutParams.FLAG_DIM_BEHIND
            )

            setDimAmount(0.45f)
        }
    }

    // CONNECTION SUCCESS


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

        showRadarDialog(
            title = "You're connected!",
            message = "You are now connected to $deviceName.",
            positiveText = "Done",
            cancelable = false,
            isSuccess = true,
            onPositive = {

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
        )
    }

    // CONNECTION FAILURE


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

        showRadarDialog(
            title = "Couldn't connect",
            message = "$error\n\n" +
                    "Make sure LETTERature is open " +
                    "on the recipient's device and " +
                    "ready to receive a connection.",
            positiveText = "OK",
            isError = true
        )
    }

    // EMPTY STATE

    private fun showEmptyState(message: String) {

        nearbyDevicesContainer.removeAllViews()

        val emptyTitle = when {

            isScanning ->
                "Looking for someone nearby..."

            deviceCountText.text.toString() ==
                    "Bluetooth unavailable" ->
                "Bluetooth is turned off"

            deviceCountText.text.toString() ==
                    "Permission required" ->
                "Bluetooth access needed"

            radarStatusText.text.toString() ==
                    "Unable to start Bluetooth scan." ->
                "Unable to scan"

            else ->
                "No devices found yet"
        }

        // EMPTY STATE CONTAINER

        val emptyContainer = LinearLayout(this).apply {

            orientation = LinearLayout.VERTICAL

            gravity = Gravity.CENTER

            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.MATCH_PARENT
            )

            setPadding(
                dp(16),
                dp(12),
                dp(16),
                dp(12)
            )
        }

        // BLUETOOTH ILLUSTRATION

        val emptyIcon = ImageView(this).apply {

            layoutParams = LinearLayout.LayoutParams(
                dp(64),
                dp(64)
            )

            setImageResource(
                R.drawable.ic_bluetooth_radar
            )

            scaleType = ImageView.ScaleType.FIT_CENTER

            importantForAccessibility =
                View.IMPORTANT_FOR_ACCESSIBILITY_NO
        }

        // EMPTY STATE TITLE

        val titleText = TextView(this).apply {

            text = emptyTitle

            textSize = 18f

            gravity = Gravity.CENTER

            typeface = Typeface.create(
                "serif",
                Typeface.BOLD
            )

            setTextColor(
                Color.parseColor("#382B25")
            )

            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = dp(10)
            }
        }

        // HELPFUL DESCRIPTION

        val descriptionText = TextView(this).apply {

            text = message

            textSize = 12f

            gravity = Gravity.CENTER

            setTextColor(
                Color.parseColor("#795548")
            )

            setLineSpacing(
                dp(2).toFloat(),
                1f
            )

            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = dp(6)
            }
        }

        // ASSEMBLE EMPTY STATE

        emptyContainer.addView(emptyIcon)

        emptyContainer.addView(titleText)

        emptyContainer.addView(descriptionText)

        nearbyDevicesContainer.addView(emptyContainer)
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

        updateScanButtonAppearance()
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

        updateScanButtonAppearance()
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
