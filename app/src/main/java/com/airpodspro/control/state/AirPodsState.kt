package com.airpodspro.control.state

import com.airpodspro.control.protocol.AacpProtocol

enum class ConnectionState {
    DISCONNECTED,
    CONNECTING,
    CONNECTED,
    ERROR
}

data class PodBattery(
    val percent: Int? = null,
    val isCharging: Boolean = false
)

data class AirPodsUiState(
    val deviceName: String = "AirPods Pro",
    val deviceAddress: String? = null,
    val connectionState: ConnectionState = ConnectionState.DISCONNECTED,
    val statusMessage: String = "Pair your AirPods Pro in Android Bluetooth settings, then tap Connect.",
    val demoMode: Boolean = false,
    val leftBattery: PodBattery = PodBattery(),
    val rightBattery: PodBattery = PodBattery(),
    val caseBattery: PodBattery = PodBattery(),
    val noiseControlMode: AacpProtocol.NoiseControlMode = AacpProtocol.NoiseControlMode.ANC,
    val conversationalAwareness: Boolean = false,
    val adaptiveNoiseLevel: Int = 50,
    val autoEarDetectionEnabled: Boolean = true,
    val primaryEarState: AacpProtocol.EarState = AacpProtocol.EarState.DISCONNECTED,
    val secondaryEarState: AacpProtocol.EarState = AacpProtocol.EarState.DISCONNECTED,
    val stemCycleMask: Int = 0x0E, // Default: ANC (0x02) + Transparency (0x04) + Adaptive (0x08)
    val popupEnabled: Boolean = true,
    val lastPacketLog: String = ""
)
