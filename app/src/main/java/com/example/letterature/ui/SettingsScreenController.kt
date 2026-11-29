package com.example.letterature.ui

import android.Manifest
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.ColorStateList
import android.graphics.Color
import android.os.Build
import android.provider.Settings
import android.text.InputFilter
import android.view.View
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.AppCompatButton
import androidx.appcompat.widget.SwitchCompat
import androidx.core.content.ContextCompat
import com.example.letterature.R
import com.example.letterature.bluetooth.BluetoothConnectionManager
import com.example.letterature.data.local.UserPreferences
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.text.InputType
import android.view.Gravity
import android.view.WindowManager
import androidx.core.widget.doAfterTextChanged

class SettingsScreenController(
    private val activity: AppCompatActivity,
    private val settingsView: View,
    private val connectionManager: BluetoothConnectionManager,
    private val onConnectionAction: () -> Unit,
    private val onOpenRadar: () -> Unit
) {

    private val preferences =
        UserPreferences(activity)

    private val bluetoothAdapter =
        (
                activity.getSystemService(
                    Context.BLUETOOTH_SERVICE
                ) as? BluetoothManager
                )?.adapter

    // COLORS

    private val burgundy =
        Color.parseColor("#943D46")

    private val lightCream =
        Color.parseColor("#FFF7EF")

    private val mutedBrown =
        Color.parseColor("#927B6C")

    private val connectedGreen =
        Color.parseColor("#627A50")

    private val listeningGold =
        Color.parseColor("#A48142")

    // PROFILE VIEWS

    private val profileCard =
        settingsView.findViewById<View>(
            R.id.settingsProfileCard
        )

    private val profileIcon =
        settingsView.findViewById<TextView>(
            R.id.settingsProfileIcon
        )

    private val penName =
        settingsView.findViewById<TextView>(
            R.id.settingsPenName
        )

    // BLUETOOTH VIEWS

    private val bluetoothIcon =
        settingsView.findViewById<ImageView>(
            R.id.settingsBluetoothIcon
        )

    private val bluetoothStatus =
        settingsView.findViewById<TextView>(
            R.id.settingsBluetoothStatus
        )

    private val bluetoothSwitch =
        settingsView.findViewById<SwitchCompat>(
            R.id.settingsBluetoothSwitch
        )

    // CONNECTION VIEWS

    private val deviceIcon =
        settingsView.findViewById<ImageView>(
            R.id.settingsDeviceIcon
        )

    private val connectedDevice =
        settingsView.findViewById<TextView>(
            R.id.settingsConnectedDevice
        )

    private val connectionButton =
        settingsView.findViewById<AppCompatButton>(
            R.id.settingsConnectionButton
        )

    // RADAR VIEWS

    private val radarRow =
        settingsView.findViewById<View>(
            R.id.settingsRadarRow
        )

    private val radarIcon =
        settingsView.findViewById<ImageView>(
            R.id.settingsRadarIcon
        )

    // ABOUT VIEWS

    private val aboutRow =
        settingsView.findViewById<View>(
            R.id.settingsAboutRow
        )

    private val appVersion =
        settingsView.findViewById<TextView>(
            R.id.settingsAppVersion
        )

    private var updatingSwitch = false

    private var activeDialog: AlertDialog? = null

    init {

        setupIcons()

        setupSwitchColors()

        setupClickListeners()

        refreshPenName()

        displayAppVersion()

        refreshBluetoothState()
    }

    // SETUP ILLUSTRATED ICONS

    private fun setupIcons() {

        val profileDrawable =
            SettingsIconDrawable(
                SettingsIconDrawable.IconType.PROFILE
            )

        val profileSize = dp(52)

        profileDrawable.setBounds(
            0,
            0,
            profileSize,
            profileSize
        )

        profileIcon.text = ""

        profileIcon.background = null

        profileIcon.setCompoundDrawables(
            profileDrawable,
            null,
            null,
            null
        )

        setupImageIcon(
            bluetoothIcon,
            SettingsIconDrawable.IconType.BLUETOOTH
        )

        setupImageIcon(
            deviceIcon,
            SettingsIconDrawable.IconType.DEVICE
        )

        setupImageIcon(
            radarIcon,
            SettingsIconDrawable.IconType.RADAR
        )
    }

    private fun setupImageIcon(
        imageView: ImageView,
        iconType: SettingsIconDrawable.IconType
    ) {

        imageView.background = null

        imageView.setPadding(
            dp(1),
            dp(1),
            dp(1),
            dp(1)
        )

        imageView.scaleType =
            ImageView.ScaleType.FIT_CENTER

        imageView.setImageDrawable(
            SettingsIconDrawable(iconType)
        )
    }

    // STYLE BLUETOOTH SWITCH

    private fun setupSwitchColors() {

        val states = arrayOf(

            intArrayOf(
                -android.R.attr.state_enabled
            ),

            intArrayOf(
                android.R.attr.state_checked
            ),

            intArrayOf()
        )

        bluetoothSwitch.thumbTintList =
            ColorStateList(
                states,
                intArrayOf(
                    Color.parseColor("#DED5CD"),
                    lightCream,
                    lightCream
                )
            )

        bluetoothSwitch.trackTintList =
            ColorStateList(
                states,
                intArrayOf(
                    Color.parseColor("#DED5CD"),
                    burgundy,
                    Color.parseColor("#D8C8BE")
                )
            )
    }

    // CLICK LISTENERS

    private fun setupClickListeners() {

        profileCard.setOnClickListener {

            showPenNameDialog()
        }

        bluetoothSwitch
            .setOnCheckedChangeListener { _, _ ->

                if (!updatingSwitch) {

                    // Android manages Bluetooth activation
                    // and deactivation through system settings.

                    refreshBluetoothState()

                    openSystemBluetoothSettings()
                }
            }

        connectionButton.setOnClickListener {

            onConnectionAction()

            refreshBluetoothState()
        }

        radarRow.setOnClickListener {

            onOpenRadar()
        }

        aboutRow.setOnClickListener {

            showAboutDialog()
        }
    }

    // DISPLAY SAVED PEN NAME

    fun refreshPenName() {

        val savedName =
            preferences.getPenName()

        penName.text =
            savedName.ifBlank {
                "Your pen name"
            }
    }

    // EDIT PEN NAME


    private fun showPenNameDialog() {

        if (activity.isFinishing ||
            activity.isDestroyed
        ) return

        val espresso =
            Color.parseColor("#382B25")

        val maxLength =
            UserPreferences.MAX_PEN_NAME_LENGTH

        // MAIN DIALOG CONTAINER

        val container = LinearLayout(activity).apply {

            orientation = LinearLayout.VERTICAL

            gravity = Gravity.CENTER_HORIZONTAL

            setPadding(
                dp(24),
                dp(24),
                dp(24),
                dp(18)
            )

            background = GradientDrawable().apply {

                setColor(
                    Color.parseColor("#FFFCF8")
                )

                cornerRadius = dp(26).toFloat()
            }
        }

        // PROFILE ILLUSTRATION

        val illustration = ImageView(activity).apply {

            setImageDrawable(
                SettingsIconDrawable(
                    SettingsIconDrawable.IconType.PROFILE
                )
            )

            scaleType =
                ImageView.ScaleType.FIT_CENTER

            importantForAccessibility =
                View.IMPORTANT_FOR_ACCESSIBILITY_NO
        }

        container.addView(
            illustration,
            LinearLayout.LayoutParams(
                dp(76),
                dp(76)
            )
        )

        // DIALOG TITLE

        val title = TextView(activity).apply {

            text = "Your pen name"

            textSize = 26f

            setTextColor(espresso)

            typeface = Typeface.create(
                "serif",
                Typeface.BOLD
            )

            gravity = Gravity.CENTER
        }

        container.addView(
            title,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {

                topMargin = dp(10)
            }
        )

        // DIALOG DESCRIPTION

        val description = TextView(activity).apply {

            text =
                "What name would you like to sign " +
                        "your letters with?"

            textSize = 13f

            setTextColor(mutedBrown)

            gravity = Gravity.CENTER

            setLineSpacing(
                dp(3).toFloat(),
                1f
            )
        }

        container.addView(
            description,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {

                topMargin = dp(8)
            }
        )

        // ROUNDED PEN NAME INPUT

        val input = EditText(activity).apply {

            hint = "Enter your pen name"

            contentDescription = "Pen name"

            textSize = 16f

            setTextColor(espresso)

            setHintTextColor(mutedBrown)

            inputType =
                InputType.TYPE_CLASS_TEXT or
                        InputType.TYPE_TEXT_FLAG_CAP_WORDS

            setSingleLine(true)

            filters = arrayOf(
                InputFilter.LengthFilter(maxLength)
            )

            setPadding(
                dp(16),
                dp(12),
                dp(16),
                dp(12)
            )

            backgroundTintList = null

            background = GradientDrawable().apply {

                setColor(
                    Color.parseColor("#F7F2EB")
                )

                cornerRadius = dp(14).toFloat()

                setStroke(
                    dp(1),
                    Color.parseColor("#D8C8BE")
                )
            }

            setText(
                preferences.getPenName()
            )

            setSelection(text.length)
        }

        container.addView(
            input,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(54)
            ).apply {

                topMargin = dp(24)
            }
        )

        // LIVE CHARACTER COUNTER

        val characterCounter = TextView(activity).apply {

            text = "${input.text.length}/$maxLength"

            textSize = 11f

            setTextColor(mutedBrown)

            gravity = Gravity.END
        }

        container.addView(
            characterCounter,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {

                topMargin = dp(6)

                marginEnd = dp(4)
            }
        )

        input.doAfterTextChanged { editable ->

            characterCounter.text =
                "${editable?.length ?: 0}/$maxLength"
        }

        // CANCEL AND SAVE BUTTON ROW

        val buttonRow = LinearLayout(activity).apply {

            orientation = LinearLayout.HORIZONTAL

            gravity = Gravity.CENTER_VERTICAL
        }

        val cancelButton =
            AppCompatButton(activity).apply {

                text = "Cancel"

                textSize = 14f

                isAllCaps = false

                setTextColor(burgundy)

                typeface = Typeface.create(
                    "sans-serif",
                    Typeface.BOLD
                )

                background =
                    ContextCompat.getDrawable(
                        activity,
                        R.drawable.bg_incoming_decline
                    )

                backgroundTintList = null

                stateListAnimator = null

                minWidth = 0

                minimumWidth = 0

                minHeight = 0

                minimumHeight = 0
            }

        val saveButton =
            AppCompatButton(activity).apply {

                text = "Save"

                textSize = 14f

                isAllCaps = false

                setTextColor(lightCream)

                typeface = Typeface.create(
                    "sans-serif",
                    Typeface.BOLD
                )

                background =
                    ContextCompat.getDrawable(
                        activity,
                        R.drawable.bg_incoming_accept
                    )

                backgroundTintList = null

                stateListAnimator = null

                minWidth = 0

                minimumWidth = 0

                minHeight = 0

                minimumHeight = 0
            }

        buttonRow.addView(
            cancelButton,
            LinearLayout.LayoutParams(
                0,
                dp(48),
                1f
            ).apply {

                marginEnd = dp(6)
            }
        )

        buttonRow.addView(
            saveButton,
            LinearLayout.LayoutParams(
                0,
                dp(48),
                1f
            ).apply {

                marginStart = dp(6)
            }
        )

        container.addView(
            buttonRow,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {

                topMargin = dp(18)
            }
        )

        // CLEAR PEN NAME OPTION

        val clearButton = TextView(activity).apply {

            text = "Clear pen name"

            textSize = 12f

            setTextColor(mutedBrown)

            gravity = Gravity.CENTER

            paintFlags =
                paintFlags or
                        android.graphics.Paint.UNDERLINE_TEXT_FLAG

            isClickable = true

            isFocusable = true
        }

        container.addView(
            clearButton,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(48)
            ).apply {

                topMargin = dp(4)
            }
        )

        // CREATE CUSTOM DIALOG

        activeDialog?.dismiss()

        val dialog = AlertDialog.Builder(activity)

            .setView(container)

            .create()

        activeDialog = dialog

        // CANCEL WITHOUT SAVING

        cancelButton.setOnClickListener {

            dialog.dismiss()
        }

        // SAVE PEN NAME

        saveButton.setOnClickListener {

            preferences.savePenName(
                input.text.toString()
            )

            refreshPenName()

            dialog.dismiss()
        }

        // CLEAR THE INPUT

        clearButton.setOnClickListener {

            input.text.clear()
        }

        dialog.setOnDismissListener {

            if (activeDialog === dialog) {

                activeDialog = null
            }
        }

        dialog.show()

        // REMOVE DEFAULT ANDROID DIALOG BACKGROUND

        dialog.window?.apply {

            setBackgroundDrawable(
                ColorDrawable(Color.TRANSPARENT)
            )

            val dialogWidth = minOf(
                activity.resources.displayMetrics.widthPixels -
                        dp(40),
                dp(380)
            )

            setLayout(
                dialogWidth,
                WindowManager.LayoutParams.WRAP_CONTENT
            )

            addFlags(
                WindowManager.LayoutParams.FLAG_DIM_BEHIND
            )

            attributes = attributes.apply {

                dimAmount = 0.45f
            }

            setSoftInputMode(
                WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE or
                        WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN
            )
        }
    }

    // CHECK BLUETOOTH PERMISSION

    private fun hasConnectPermission(): Boolean {

        return Build.VERSION.SDK_INT <
                Build.VERSION_CODES.S ||

                ContextCompat.checkSelfPermission(
                    activity,
                    Manifest.permission.BLUETOOTH_CONNECT
                ) == PackageManager.PERMISSION_GRANTED
    }

    // REFRESH ACTUAL BLUETOOTH STATE

    @Suppress("MissingPermission")
    fun refreshBluetoothState() {

        val adapter = bluetoothAdapter

        val supported = adapter != null

        val hasPermission =
            hasConnectPermission()

        val enabled = try {

            adapter != null &&
                    hasPermission &&
                    adapter.isEnabled

        } catch (_: SecurityException) {

            false
        }

        val connected =
            enabled &&
                    connectionManager.isConnected()

        val listening =
            enabled &&
                    connectionManager.isListening()

        // Update the switch without triggering its listener.

        updatingSwitch = true

        try {

            bluetoothSwitch.isEnabled =
                supported

            bluetoothSwitch.isChecked =
                enabled

        } finally {

            updatingSwitch = false
        }

        // Bluetooth status.

        bluetoothStatus.text = when {

            !supported ->
                "Not supported"

            !hasPermission ->
                "Permission required"

            enabled ->
                "Enabled"

            else ->
                "Disabled"
        }

        bluetoothStatus.setTextColor(

            if (enabled) {

                connectedGreen

            } else {

                mutedBrown
            }
        )

        // Connection status.

        when {

            !supported -> {

                connectedDevice.text =
                    "Bluetooth unavailable"

                connectedDevice.setTextColor(
                    mutedBrown
                )

                updateConnectionButton(
                    label = "Listen",
                    enabled = false,
                    secondary = false
                )
            }

            !hasPermission -> {

                connectedDevice.text =
                    "Permission required"

                connectedDevice.setTextColor(
                    mutedBrown
                )

                updateConnectionButton(
                    label = "Listen",
                    enabled = false,
                    secondary = false
                )
            }

            !enabled -> {

                connectedDevice.text =
                    "Bluetooth is off"

                connectedDevice.setTextColor(
                    mutedBrown
                )

                updateConnectionButton(
                    label = "Listen",
                    enabled = false,
                    secondary = false
                )
            }

            connected -> {

                connectedDevice.text =
                    getConnectedDeviceName()

                connectedDevice.setTextColor(
                    connectedGreen
                )

                updateConnectionButton(
                    label = "Disconnect",
                    enabled = true,
                    secondary = true
                )
            }

            listening -> {

                connectedDevice.text =
                    "Waiting for connection..."

                connectedDevice.setTextColor(
                    listeningGold
                )

                updateConnectionButton(
                    label = "Stop",
                    enabled = true,
                    secondary = true
                )
            }

            else -> {

                connectedDevice.text =
                    "No device connected"

                connectedDevice.setTextColor(
                    mutedBrown
                )

                updateConnectionButton(
                    label = "Listen",
                    enabled = true,
                    secondary = false
                )
            }
        }

        radarRow.isEnabled = enabled

        radarRow.alpha =

            if (enabled) {

                1f

            } else {

                0.45f
            }
    }

    // GET REAL CONNECTED DEVICE NAME

    @Suppress("MissingPermission")
    private fun getConnectedDeviceName(): String {

        if (!hasConnectPermission()) {

            return "Device connected"
        }

        return try {

            val address =
                connectionManager
                    .getConnectedDeviceAddress()

            if (address.isNullOrBlank()) {

                "Device connected"

            } else {

                bluetoothAdapter
                    ?.getRemoteDevice(address)
                    ?.name
                    ?.takeIf { it.isNotBlank() }
                    ?: "Device connected"
            }

        } catch (_: SecurityException) {

            "Device connected"

        } catch (_: IllegalArgumentException) {

            "Device connected"
        }
    }

    // DYNAMIC CONNECTION BUTTON

    private fun updateConnectionButton(
        label: String,
        enabled: Boolean,
        secondary: Boolean
    ) {

        connectionButton.text = label

        connectionButton.isEnabled = enabled

        connectionButton.alpha =

            if (enabled) {

                1f

            } else {

                0.45f
            }

        val backgroundResource =

            if (secondary) {

                R.drawable.bg_incoming_decline

            } else {

                R.drawable.bg_incoming_accept
            }

        connectionButton.setBackgroundResource(
            backgroundResource
        )

        connectionButton.supportBackgroundTintList =
            null

        connectionButton.setTextColor(

            if (secondary) {

                burgundy

            } else {

                lightCream
            }
        )

        connectionButton.contentDescription =
            when (label) {

                "Listen" ->
                    "Listen for incoming Bluetooth connections"

                "Stop" ->
                    "Stop listening for connections"

                "Disconnect" ->
                    "Disconnect the connected Bluetooth device"

                else ->
                    label
            }
    }

    // OPEN ANDROID BLUETOOTH SETTINGS

    private fun openSystemBluetoothSettings() {

        try {

            activity.startActivity(
                Intent(
                    Settings.ACTION_BLUETOOTH_SETTINGS
                )
            )

        } catch (_: Exception) {

            activity.startActivity(
                Intent(
                    Settings.ACTION_SETTINGS
                )
            )
        }
    }

    // ABOUT LETTERATURE

    private fun showAboutDialog() {

        if (activity.isFinishing || activity.isDestroyed) return

        activeDialog?.dismiss()

        val container = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL

            setPadding(dp(24), dp(24), dp(24), dp(20))

            background = GradientDrawable().apply {
                setColor(Color.parseColor("#FFFCF7"))
                cornerRadius = dp(26).toFloat()
                setStroke(dp(1), Color.parseColor("#DFD1C5"))
            }
        }

        // TITLE

        val title = TextView(activity).apply {
            text = "About LETTERature"
            textSize = 25f
            setTextColor(Color.parseColor("#382B25"))
            typeface = Typeface.create("serif", Typeface.BOLD)
            gravity = Gravity.CENTER
        }

        container.addView(
            title,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        )

        // DIVIDER

        val divider = View(activity).apply {
            setBackgroundColor(Color.parseColor("#DFD1C5"))
        }

        container.addView(
            divider,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(1)
            ).apply {
                topMargin = dp(16)
                bottomMargin = dp(18)
            }
        )

        // APP DESCRIPTION

        val description = TextView(activity).apply {
            text =
                "LETTERature is an offline digital letter-writing " +
                        "application inspired by the charm of handwritten letters.\n\n" +

                        "Create personalized letters, exchange them through " +
                        "Bluetooth, and preserve meaningful memories in your " +
                        "own digital collection."

            textSize = 14f
            setTextColor(Color.parseColor("#795548"))
            typeface = Typeface.create("sans-serif", Typeface.NORMAL)
            setLineSpacing(dp(4).toFloat(), 1f)
        }

        container.addView(description)

        // OFFLINE NOTE

        val offlineNote = TextView(activity).apply {
            text = "No internet connection is required."
            textSize = 13f
            setTextColor(mutedBrown)
            typeface = Typeface.create("serif", Typeface.ITALIC)
            gravity = Gravity.CENTER
        }

        container.addView(
            offlineNote,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = dp(20)
            }
        )

        // SMALL CLOSE BUTTON

        val closeButton = AppCompatButton(activity).apply {
            text = "Close"
            textSize = 13f
            isAllCaps = false
            setTextColor(lightCream)

            typeface = Typeface.create(
                "sans-serif",
                Typeface.BOLD
            )

            background = GradientDrawable().apply {
                setColor(burgundy)
                cornerRadius = dp(12).toFloat()
            }

            backgroundTintList = null
            stateListAnimator = null

            minWidth = 0
            minimumWidth = 0
            minHeight = 0
            minimumHeight = 0

            setPadding(dp(16), 0, dp(16), 0)
        }

        container.addView(
            closeButton,
            LinearLayout.LayoutParams(
                dp(88),
                dp(48)
            ).apply {
                gravity = Gravity.END
                topMargin = dp(20)
            }
        )

        // CREATE DIALOG

        val scrollView = android.widget.ScrollView(activity).apply {
            isFillViewport = true
            isVerticalScrollBarEnabled = false
            addView(container)
        }

        val dialog = AlertDialog.Builder(activity)
            .setView(scrollView)
            .create()

        activeDialog = dialog

        closeButton.setOnClickListener {
            dialog.dismiss()
        }

        dialog.setOnDismissListener {
            if (activeDialog === dialog) {
                activeDialog = null
            }
        }

        dialog.show()

        dialog.window?.apply {

            setBackgroundDrawable(
                ColorDrawable(Color.TRANSPARENT)
            )

            setLayout(
                minOf(
                    activity.resources.displayMetrics.widthPixels - dp(40),
                    dp(380)
                ),
                WindowManager.LayoutParams.WRAP_CONTENT
            )

            addFlags(
                WindowManager.LayoutParams.FLAG_DIM_BEHIND
            )

            attributes = attributes.apply {
                dimAmount = 0.45f
            }
        }
    }

    // DISPLAY INSTALLED APPLICATION VERSION

    @Suppress("DEPRECATION")
    private fun displayAppVersion() {

        val version = try {

            activity.packageManager
                .getPackageInfo(
                    activity.packageName,
                    0
                )
                .versionName

        } catch (_: Exception) {

            null
        }

        appVersion.text =
            version ?: "Unavailable"
    }

    // DIALOG BUTTON STYLING

    private fun styleDialogButtons(
        dialog: AlertDialog
    ) {

        dialog.getButton(
            AlertDialog.BUTTON_POSITIVE
        )?.setTextColor(burgundy)

        dialog.getButton(
            AlertDialog.BUTTON_NEGATIVE
        )?.setTextColor(mutedBrown)

        dialog.getButton(
            AlertDialog.BUTTON_NEUTRAL
        )?.setTextColor(mutedBrown)
    }

    // CLEANUP

    fun release() {

        activeDialog?.dismiss()

        activeDialog = null

        profileCard.setOnClickListener(null)

        bluetoothSwitch
            .setOnCheckedChangeListener(null)

        connectionButton.setOnClickListener(null)

        radarRow.setOnClickListener(null)

        aboutRow.setOnClickListener(null)
    }

    private fun dp(value: Int): Int {

        return (
                value *
                        activity.resources.displayMetrics.density
                ).toInt()
    }
}
