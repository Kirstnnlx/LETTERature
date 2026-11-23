package com.example.letterature.bluetooth

import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothServerSocket
import android.bluetooth.BluetoothSocket
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import java.io.IOException
import java.util.UUID

class BluetoothConnectionManager(
    private val context: Context
) {

    companion object {
        const val SERVICE_NAME = "LETTERature"

        val LETTERATURE_UUID: UUID =
            UUID.fromString("a4e63f10-7b92-4c85-9d21-3f6b8e0a5c72")
    }

    private val bluetoothManager =
        context.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager

    private val bluetoothAdapter: BluetoothAdapter? =
        bluetoothManager.adapter

    @Volatile
    private var bluetoothSocket: BluetoothSocket? = null

    @Volatile
    private var serverSocket: BluetoothServerSocket? = null

    private val writeLock = Any()

    private fun hasConnectPermission(): Boolean {
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.BLUETOOTH_CONNECT
                ) == PackageManager.PERMISSION_GRANTED
    }

    // Connect to another Bluetooth device
    @Suppress("MissingPermission")
    fun connectToDevice(
        device: BluetoothDevice,
        onConnected: () -> Unit,
        onError: (String) -> Unit
    ) {
        if (!hasConnectPermission()) {
            onError("Bluetooth connection permission is missing.")
            return
        }

        Thread {
            var socket: BluetoothSocket? = null

            try {
                socket = device.createRfcommSocketToServiceRecord(
                    LETTERATURE_UUID
                )

                socket.connect()

                bluetoothSocket = socket
                onConnected()

            } catch (e: IOException) {
                try {
                    socket?.close()
                } catch (_: IOException) {
                }

                onError("Bluetooth connection failed: ${e.message}")
            }
        }.start()
    }

    // Wait for an incoming Bluetooth connection
    @Suppress("MissingPermission")
    fun startServer(
        onConnected: () -> Unit,
        onError: (String) -> Unit
    ) {
        val adapter = bluetoothAdapter

        if (adapter == null) {
            onError("Bluetooth is not supported.")
            return
        }

        if (!hasConnectPermission()) {
            onError("Bluetooth connection permission is missing.")
            return
        }

        if (!adapter.isEnabled) {
            onError("Please enable Bluetooth first.")
            return
        }

        Thread {
            var listeningSocket: BluetoothServerSocket? = null

            try {
                listeningSocket =
                    adapter.listenUsingRfcommWithServiceRecord(
                        SERVICE_NAME,
                        LETTERATURE_UUID
                    )

                serverSocket = listeningSocket

                val incomingSocket = listeningSocket.accept()

                bluetoothSocket = incomingSocket

                listeningSocket.close()
                serverSocket = null

                onConnected()

            } catch (e: IOException) {
                onError("Bluetooth server error: ${e.message}")

            } finally {
                try {
                    listeningSocket?.close()
                } catch (_: IOException) {
                }

                serverSocket = null
            }
        }.start()
    }

    // Send a text message through Bluetooth
    fun sendMessage(
        message: String,
        onSent: () -> Unit,
        onError: (String) -> Unit
    ) {
        val socket = bluetoothSocket

        if (socket == null || !socket.isConnected) {
            onError("No Bluetooth device is connected.")
            return
        }

        Thread {
            try {
                val messageBytes =
                    (message + "\n").toByteArray(Charsets.UTF_8)

                synchronized(writeLock) {
                    socket.outputStream.write(messageBytes)
                    socket.outputStream.flush()
                }

                onSent()

            } catch (e: IOException) {
                onError("Failed to send message: ${e.message}")
            }
        }.start()
    }

    // Receive messages and detect remote disconnections
    fun startReceiving(
        onMessageReceived: (String) -> Unit,
        onDisconnected: () -> Unit,
        onError: (String) -> Unit
    ) {
        val socket = bluetoothSocket

        if (socket == null || !socket.isConnected) {
            onError("No Bluetooth device is connected.")
            return
        }

        Thread {
            try {
                val reader = socket.inputStream
                    .bufferedReader(Charsets.UTF_8)

                while (true) {
                    val message = reader.readLine() ?: break

                    onMessageReceived(message)
                }

                // The other device closed its connection
                if (bluetoothSocket === socket) {
                    disconnect()
                    onDisconnected()
                }

            } catch (e: IOException) {
                // Ignore errors caused by a local disconnect
                if (bluetoothSocket === socket) {
                    disconnect()
                    onError(
                        "Bluetooth connection lost: ${e.message}"
                    )
                }
            }
        }.start()
    }

    // Stop waiting for incoming connections
    fun stopServer() {
        val socket = serverSocket
        serverSocket = null

        try {
            socket?.close()
        } catch (_: IOException) {
        }
    }

    // Close the current Bluetooth connection
    fun disconnect() {
        stopServer()

        val socket = bluetoothSocket
        bluetoothSocket = null

        try {
            socket?.close()
        } catch (_: IOException) {
        }
    }

    fun isConnected(): Boolean {
        return bluetoothSocket?.isConnected == true
    }
}
