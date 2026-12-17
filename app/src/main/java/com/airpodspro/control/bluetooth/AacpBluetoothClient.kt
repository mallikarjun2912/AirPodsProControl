package com.airpodspro.control.bluetooth

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothSocket
import android.content.Context
import android.util.Log
import com.airpodspro.control.protocol.AacpProtocol
import com.airpodspro.control.protocol.AacpProtocol.toHexString
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.lsposed.hiddenapibypass.HiddenApiBypass
import java.io.IOException

/**
 * Manages the Bluetooth Classic (BR/EDR) L2CAP socket on PSM 0x1001 to talk directly
 * with AirPods Pro over Apple's AACP protocol — works unrooted on Android 17 / Pixel 11 Pro.
 */
class AacpBluetoothClient(
    private val context: Context,
    private val onEvent: (AacpProtocol.IncomingEvent) -> Unit,
    private val onConnected: (name: String, address: String) -> Unit,
    private val onDisconnected: (String) -> Unit
) {

    companion object {
        private const val TAG = "AacpBluetoothClient"
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var socket: BluetoothSocket? = null
    private var readerJob: Job? = null

    private val bluetoothAdapter: BluetoothAdapter?
        get() = (context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager)?.adapter

    @SuppressLint("MissingPermission")
    fun findBondedAirPods(): BluetoothDevice? {
        val bonded = bluetoothAdapter?.bondedDevices.orEmpty()
        return bonded.firstOrNull { device ->
            val name = device.name?.lowercase().orEmpty()
            name.contains("airpods") || name.contains("beats")
        }
    }

    @SuppressLint("MissingPermission")
    fun connect(targetDevice: BluetoothDevice? = null) {
        disconnect()
        readerJob = scope.launch {
            val device = targetDevice ?: findBondedAirPods()
            if (device == null) {
                onDisconnected("No paired AirPods found. Pair them in Bluetooth Settings first.")
                return@launch
            }

            try {
                val l2capSocket = openClassicL2capSocket(device, AacpProtocol.L2CAP_PSM)
                socket = l2capSocket
                l2capSocket.connect()

                // Send mandatory AACP handshake, then subscribe to live notifications
                l2capSocket.outputStream.write(AacpProtocol.HANDSHAKE_PACKET)
                l2capSocket.outputStream.flush()
                delay(150)
                l2capSocket.outputStream.write(AacpProtocol.REQUEST_NOTIFICATIONS_PACKET)
                l2capSocket.outputStream.flush()

                onConnected(device.name ?: "AirPods Pro", device.address)
                readLoop(l2capSocket)
            } catch (e: Throwable) {
                Log.e(TAG, "L2CAP connection failed", e)
                closeQuietly()
                onDisconnected("L2CAP error: ${e.message ?: e.javaClass.simpleName}")
            }
        }
    }

    suspend fun sendCommand(packet: ByteArray): Boolean = withContext(Dispatchers.IO) {
        val current = socket ?: return@withContext false
        if (!current.isConnected) return@withContext false
        return@withContext try {
            current.outputStream.write(packet)
            current.outputStream.flush()
            Log.d(TAG, "TX: ${packet.toHexString()}")
            true
        } catch (e: IOException) {
            Log.e(TAG, "Write failed", e)
            false
        }
    }

    fun disconnect() {
        readerJob?.cancel()
        readerJob = null
        closeQuietly()
    }

    private fun readLoop(l2capSocket: BluetoothSocket) {
        val buffer = ByteArray(1024)
        val input = l2capSocket.inputStream
        while (scope.isActive && l2capSocket.isConnected) {
            val read = try {
                input.read(buffer)
            } catch (e: IOException) {
                if (scope.isActive) {
                    onDisconnected("Connection closed (${e.message ?: "disconnected"})")
                }
                break
            }
            if (read <= 0) {
                onDisconnected("AirPods disconnected")
                break
            }
            val packet = buffer.copyOf(read)
            Log.d(TAG, "RX: ${packet.toHexString()}")
            AacpProtocol.parsePacket(packet)?.let(onEvent)
        }
        closeQuietly()
    }

    /**
     * Opens a Bluetooth Classic BR/EDR L2CAP socket (not BLE CoC createL2capChannel).
     * Uses Android's hidden BluetoothDevice.createL2capSocket(int psm), which is unblocked
     * for non-root apps on Android 17 and Pixel Android 16 QPR3+.
     */
    private fun openClassicL2capSocket(device: BluetoothDevice, psm: Int): BluetoothSocket {
        val attempts = listOf("createL2capSocket", "createInsecureL2capSocket")
        var lastError: Throwable? = null

        for (methodName in attempts) {
            try {
                val created = HiddenApiBypass.invoke(
                    BluetoothDevice::class.java,
                    device,
                    methodName,
                    psm
                ) as? BluetoothSocket
                if (created != null) {
                    Log.i(TAG, "Opened L2CAP socket via BluetoothDevice.$methodName(0x${psm.toString(16)})")
                    return created
                }
            } catch (e: Throwable) {
                lastError = e
                Log.w(TAG, "$methodName failed: ${e.message}")
            }
        }

        throw IOException(
            "Unable to open Classic L2CAP socket on PSM 0x1001. Ensure AirPods are actively connected via Bluetooth audio.",
            lastError
        )
    }

    private fun closeQuietly() {
        runCatching { socket?.close() }
        socket = null
    }
}
