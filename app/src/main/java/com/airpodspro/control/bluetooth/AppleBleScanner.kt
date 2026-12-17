package com.airpodspro.control.bluetooth

import android.annotation.SuppressLint
import android.bluetooth.BluetoothManager
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanFilter
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.Context
import android.util.Log
import com.airpodspro.control.protocol.AppleBleParser

/**
 * Listens for nearby Apple Continuity 0x004C BLE beacons to detect when the AirPods case
 * lid opens and trigger the iOS-style bottom sheet popup.
 */
class AppleBleScanner(
    private val context: Context,
    private val onPacket: (AppleBleParser.ProximityPacket, Int) -> Unit
) {

    companion object {
        private const val TAG = "AppleBleScanner"
        private const val MIN_RSSI_DBM = -72
    }

    private var scanning = false
    private var lastLidCounter = -1

    private val callback = object : ScanCallback() {
        override fun onScanResult(callbackType: Int, result: ScanResult) {
            if (result.rssi < MIN_RSSI_DBM) return
            val data = result.scanRecord?.getManufacturerSpecificData(AppleBleParser.APPLE_COMPANY_ID)
                ?: return
            val parsed = AppleBleParser.parse(data) ?: return
            onPacket(parsed, result.rssi)
        }

        override fun onScanFailed(errorCode: Int) {
            Log.w(TAG, "BLE scan failed with code $errorCode")
        }
    }

    fun shouldTriggerPopup(packet: AppleBleParser.ProximityPacket): Boolean {
        if (!packet.lidOpen) return false
        if (packet.lidCounter != lastLidCounter) {
            lastLidCounter = packet.lidCounter
            return true
        }
        return false
    }

    @SuppressLint("MissingPermission")
    fun start() {
        if (scanning) return
        val adapter = (context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager)?.adapter
        val scanner = adapter?.bluetoothLeScanner ?: return

        val filter = ScanFilter.Builder()
            .setManufacturerData(
                AppleBleParser.APPLE_COMPANY_ID,
                byteArrayOf(AppleBleParser.PROXIMITY_PAIRING_TYPE)
            )
            .build()

        val settings = ScanSettings.Builder()
            .setScanMode(ScanSettings.SCAN_MODE_LOW_POWER)
            .build()

        runCatching {
            scanner.startScan(listOf(filter), settings, callback)
            scanning = true
            Log.i(TAG, "Started Apple BLE proximity scanner")
        }.onFailure {
            Log.w(TAG, "Unable to start BLE scan: ${it.message}")
        }
    }

    @SuppressLint("MissingPermission")
    fun stop() {
        if (!scanning) return
        val adapter = (context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager)?.adapter
        runCatching { adapter?.bluetoothLeScanner?.stopScan(callback) }
        scanning = false
    }
}
