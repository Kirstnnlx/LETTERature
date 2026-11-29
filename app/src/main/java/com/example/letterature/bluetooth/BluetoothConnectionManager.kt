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

class BluetoothConnectionManager private constructor(
    private val context: Context
) {

    companion object {

        const val SERVICE_NAME = "LETTERature"

        val LETTERATURE_UUID: UUID =
            UUID.fromString(
                "a4e63f10-7b92-4c85-9d21-3f6b8e0a5c72"
            )

        @Volatile
        private var INSTANCE: BluetoothConnectionManager? = null

        fun getInstance(
            context: Context
        ): BluetoothConnectionManager {

            return INSTANCE ?: synchronized(this) {

                INSTANCE ?: BluetoothConnectionManager(
                    context.applicationContext
                ).also {

                    INSTANCE = it
                }
            }
        }
    }

    private val bluetoothManager =
        context.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager

    private val bluetoothAdapter: BluetoothAdapter? =
        bluetoothManager.adapter

    @Volatile
    private var bluetoothSocket: BluetoothSocket? = null

    @Volatile
    private var serverSocket: BluetoothServerSocket? = null

    private val serverLock = Any()

    private var serverGeneration = 0L

    @Volatile
    private var serverListening = false

    private val writeLock = Any()

    private val receivingLock = Any()

    private var receivingSocket: BluetoothSocket? = null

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

        val generation = synchronized(serverLock) {

            if (serverListening || isConnected()) return

            serverGeneration += 1

            serverListening = true

            serverGeneration
        }

        Thread {

            var listeningSocket: BluetoothServerSocket? = null

            try {

                val socket =
                    adapter.listenUsingRfcommWithServiceRecord(
                        SERVICE_NAME,
                        LETTERATURE_UUID
                    )

                listeningSocket = socket

                val canContinue = synchronized(serverLock) {

                    if (
                        serverGeneration != generation ||
                        !serverListening
                    ) {

                        false

                    } else {

                        serverSocket = socket

                        true
                    }
                }

                if (!canContinue) return@Thread

                val incomingSocket = socket.accept()

                val connectionAccepted =
                    synchronized(serverLock) {

                        if (
                            serverGeneration == generation &&
                            serverListening &&
                            !isConnected()
                        ) {

                            bluetoothSocket = incomingSocket

                            serverListening = false

                            serverSocket = null

                            true

                        } else {

                            false
                        }
                    }

                if (!connectionAccepted) {

                    try {

                        incomingSocket.close()

                    } catch (_: IOException) {
                    }

                    return@Thread
                }

                try {

                    socket.close()

                } catch (_: IOException) {
                }

                onConnected()

            } catch (e: IOException) {

                val shouldReportError =
                    synchronized(serverLock) {

                        if (
                            serverGeneration == generation &&
                            serverListening
                        ) {

                            serverListening = false

                            serverSocket = null

                            true

                        } else {

                            false
                        }
                    }

                if (shouldReportError) {

                    onError(
                        "Bluetooth server error: ${e.message}"
                    )
                }

            } catch (e: SecurityException) {

                val shouldReportError =
                    synchronized(serverLock) {

                        if (
                            serverGeneration == generation &&
                            serverListening
                        ) {

                            serverListening = false

                            serverSocket = null

                            true

                        } else {

                            false
                        }
                    }

                if (shouldReportError) {

                    onError(
                        "Bluetooth permission error: ${e.message}"
                    )
                }

            } finally {

                try {

                    listeningSocket?.close()

                } catch (_: IOException) {
                }

                synchronized(serverLock) {

                    if (serverGeneration == generation) {

                        serverSocket = null

                        serverListening = false
                    }
                }
            }

        }.start()
    }

    // Send a text message through Bluetooth
    @Suppress("MissingPermission")
    fun sendMessage(
        message: String,
        onSent: () -> Unit,
        onError: (String) -> Unit,
        expectedRecipientAddress: String? = null
    ) {

        if (!hasConnectPermission()) {

            onError("Bluetooth connection permission is missing.")

            return
        }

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

                    if (!hasConnectPermission()) {

                        throw SecurityException(
                            "Bluetooth connection permission is missing."
                        )
                    }

                    if (
                        bluetoothSocket !== socket ||
                        !socket.isConnected
                    ) {

                        throw IOException(
                            "The Bluetooth connection has changed."
                        )
                    }

                    if (
                        expectedRecipientAddress != null &&
                        socket.remoteDevice.address !=
                        expectedRecipientAddress
                    ) {

                        throw IOException(
                            "The intended recipient is not connected."
                        )
                    }

                    socket.outputStream.write(messageBytes)
                    socket.outputStream.flush()
                }

                onSent()

            } catch (e: IOException) {

                onError(
                    "Failed to send message: ${e.message}"
                )

            } catch (e: SecurityException) {

                onError(
                    "Bluetooth permission error: ${e.message}"
                )
            }

        }.start()
    }

    // Receive messages and detect remote disconnections

    @Suppress("MissingPermission")
    fun startReceiving(
        onMessageReceived: (String, String) -> Unit,
        onDisconnected: () -> Unit,
        onError: (String) -> Unit
    ) {

        if (!hasConnectPermission()) {

            onError("Bluetooth connection permission is missing.")

            return
        }

        val socket = bluetoothSocket

        if (socket == null || !socket.isConnected) {

            onError("No Bluetooth device is connected.")

            return
        }

        val senderAddress = try {

            socket.remoteDevice.address

        } catch (e: SecurityException) {

            onError("Unable to identify the connected device.")

            return
        }

        synchronized(receivingLock) {

            // Prevent multiple readers on the same socket.

            if (receivingSocket === socket) return

            receivingSocket = socket
        }

        Thread {

            try {

                val reader = socket.inputStream
                    .bufferedReader(Charsets.UTF_8)

                while (true) {

                    val message = reader.readLine() ?: break

                    if (bluetoothSocket !== socket) break

                    onMessageReceived(
                        message,
                        senderAddress
                    )
                }

                // Detect remote disconnection.

                if (bluetoothSocket === socket) {

                    disconnect()

                    onDisconnected()
                }

            } catch (e: IOException) {

                // Ignore errors caused by local disconnection.

                if (bluetoothSocket === socket) {

                    disconnect()

                    onError(
                        "Bluetooth connection lost: ${e.message}"
                    )
                }

            } catch (e: SecurityException) {

                if (bluetoothSocket === socket) {

                    disconnect()

                    onError(
                        "Bluetooth permission error: ${e.message}"
                    )
                }

            } finally {

                synchronized(receivingLock) {

                    if (receivingSocket === socket) {

                        receivingSocket = null
                    }
                }
            }

        }.start()
    }



    // Stop waiting for incoming connections
    fun stopServer() {

        val socket = synchronized(serverLock) {

            serverGeneration += 1

            serverListening = false

            val currentSocket = serverSocket

            serverSocket = null

            currentSocket
        }

        try {

            socket?.close()

        } catch (_: IOException) {
        }
    }

    // Check whether the device is waiting for a connection
    fun isListening(): Boolean {

        return serverListening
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

    @Suppress("MissingPermission")
    fun getConnectedDeviceAddress(): String? {

        if (!hasConnectPermission()) return null

        val socket = bluetoothSocket ?: return null

        if (!socket.isConnected) return null

        return socket.remoteDevice.address
    }

    fun isConnectedTo(device: BluetoothDevice): Boolean {

        if (!hasConnectPermission()) return false

        return getConnectedDeviceAddress() == device.address
    }
}
