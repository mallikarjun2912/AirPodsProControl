package com.airpodspro.control.service

import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.airpodspro.control.protocol.AacpProtocol
import com.airpodspro.control.state.AirPodsRepository
import com.airpodspro.control.state.ConnectionState

/**
 * Android 17 Quick Settings tile mirroring iOS Control Center listening mode control.
 * Tap once to cycle: Noise Cancellation -> Transparency -> Adaptive -> Off.
 */
class AirPodsQuickSettingsTile : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        AirPodsRepository.initialize(this)
        refreshTile()
    }

    override fun onClick() {
        super.onClick()
        AirPodsRepository.initialize(this)
        val state = AirPodsRepository.state.value
        if (state.connectionState == ConnectionState.CONNECTED) {
            AirPodsRepository.cycleNoiseControlMode()
        } else {
            AirPodsRepository.connectAirPods()
        }
        refreshTile()
    }

    private fun refreshTile() {
        val tile = qsTile ?: return
        val state = AirPodsRepository.state.value
        tile.label = state.deviceName

        if (state.connectionState == ConnectionState.CONNECTED) {
            tile.subtitle = state.noiseControlMode.label
            tile.state = if (state.noiseControlMode == AacpProtocol.NoiseControlMode.OFF) {
                Tile.STATE_INACTIVE
            } else {
                Tile.STATE_ACTIVE
            }
        } else {
            tile.subtitle = "Tap to connect"
            tile.state = Tile.STATE_INACTIVE
        }
        tile.updateTile()
    }
}
