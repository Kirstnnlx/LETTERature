package com.example.letterature.bluetooth

import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat

class BluetoothDiscoveryManager(
    private val context: Context
) {

    private val bluetoothManager =
        context.getSystemService(
            Context.BLUETOOTH_SERVICE
        ) as BluetoothManager

    private val bluetoothAdapter: BluetoothAdapter? =
        bluetoothManager.adapter

    private var deviceReceiver: BluetoothDeviceReceiver? = null

    // Checks whether Bluetooth hardware is available
    fun isBluetoothSupported(): Boolean {
        return bluetoothAdapter != null
    }

    // Returns the Bluetooth adapter
    fun getBluetoothAdapter(): BluetoothAdapter? {
        return bluetoothAdapter
    }

    // Checks Bluetooth scanning permissions
    fun hasDiscoveryPermission(): Boolean {

        val permission =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                Manifest.permission.BLUETOOTH_SCAN
            } else {
                Manifest.permission.ACCESS_FINE_LOCATION
            }

        return ContextCompat.checkSelfPermission(
            context,
            permission
        ) == PackageManager.PERMISSION_GRANTED
    }

    // Checks permission to access Bluetooth device information
    private fun hasConnectPermission(): Boolean {

        return Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.BLUETOOTH_CONNECT
                ) == PackageManager.PERMISSION_GRANTED
    }

    // Registers a receiver for Bluetooth discovery events
    fun registerReceiver(
        onDeviceFound: (BluetoothDevice) -> Unit,
        onDiscoveryFinished: () -> Unit
    ) {

        if (deviceReceiver != null) {
            return
        }

        val receiver = BluetoothDeviceReceiver(
            onDeviceFound,
            onDiscoveryFinished
        )

        val filter = IntentFilter().apply {
            addAction(BluetoothDevice.ACTION_FOUND)
            addAction(BluetoothAdapter.ACTION_DISCOVERY_FINISHED)
        }

        ContextCompat.registerReceiver(
            context,
            receiver,
            filter,
            ContextCompat.RECEIVER_EXPORTED
        )

        deviceReceiver = receiver
    }

    // Starts searching for nearby Bluetooth devices
    @Suppress("MissingPermission")
    fun startDiscovery(): Boolean {

        val adapter = bluetoothAdapter ?: return false

        if (!hasDiscoveryPermission() || !hasConnectPermission()) {
            return false
        }

        if (!adapter.isEnabled) {
            return false
        }

        // Stop any previous scan before starting a new one
        if (adapter.isDiscovering) {
            adapter.cancelDiscovery()
        }

        return adapter.startDiscovery()
    }

    // Stops Bluetooth device discovery
    @Suppress("MissingPermission")
    fun stopDiscovery() {

        val adapter = bluetoothAdapter ?: return

        if (!hasDiscoveryPermission() || !hasConnectPermission()) {
            return
        }

        if (adapter.isDiscovering) {
            adapter.cancelDiscovery()
        }
    }

    // Returns devices previously paired with this phone
    @Suppress("MissingPermission")
    fun getPairedDevices(): Set<BluetoothDevice> {

        val adapter = bluetoothAdapter ?: return emptySet()

        // Android 12+ requires BLUETOOTH_CONNECT permission
        if (!hasConnectPermission()) {
            return emptySet()
        }

        return adapter.bondedDevices ?: emptySet()
    }

    // Unregisters the Bluetooth receiver
    fun unregisterReceiver() {

        deviceReceiver?.let { receiver ->
            context.unregisterReceiver(receiver)
            deviceReceiver = null
        }
    }
}
