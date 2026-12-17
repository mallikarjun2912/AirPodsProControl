package com.airpodspro.control.state

import android.content.Context
import android.content.Intent
import com.airpodspro.control.bluetooth.AacpBluetoothClient
import com.airpodspro.control.bluetooth.AppleBleScanner
import com.airpodspro.control.bluetooth.EarDetectionMediaController
import com.airpodspro.control.protocol.AacpProtocol
import com.airpodspro.control.protocol.AppleBleParser
import com.airpodspro.control.ui.AirPodsPopupActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Single source of truth shared between the main UI, iOS Popup Activity,
 * Foreground Service, and Android 17 Quick Settings Tile.
 */
object AirPodsRepository {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _state = MutableStateFlow(AirPodsUiState())
    val state: StateFlow<AirPodsUiState> = _state.asStateFlow()

    private var client: AacpBluetoothClient? = null
    private var bleScanner: AppleBleScanner? = null
    private var earMediaController: EarDetectionMediaController? = null
    private var appContext: Context? = null

    fun initialize(context: Context) {
        if (appContext != null) return
        val appCtx = context.applicationContext
        appContext = appCtx
        earMediaController = EarDetectionMediaController(appCtx)

        client = AacpBluetoothClient(
            context = appCtx,
            onEvent = ::handleIncomingEvent,
            onConnected = { name, address ->
                _state.update {
                    it.copy(
                        deviceName = name,
                        deviceAddress = address,
                        connectionState = ConnectionState.CONNECTED,
                        demoMode = false,
                        statusMessage = "Connected over Classic L2CAP (PSM 0x1001)"
                    )
                }
            },
            onDisconnected = { reason ->
                if (!_state.value.demoMode) {
                    _state.update {
                        it.copy(
                            connectionState = if (reason.startsWith("L2CAP error")) {
                                ConnectionState.ERROR
                            } else {
                                ConnectionState.DISCONNECTED
                            },
                            statusMessage = reason
                        )
                    }
                }
            }
        )

        bleScanner = AppleBleScanner(appCtx) { packet, _ ->
            handleBlePacket(packet)
        }
    }

    fun startBleMonitoring() {
        bleScanner?.start()
    }

    fun stopBleMonitoring() {
        bleScanner?.stop()
    }

    fun connectAirPods() {
        _state.update {
            it.copy(
                demoMode = false,
                connectionState = ConnectionState.CONNECTING,
                statusMessage = "Opening AACP L2CAP channel (0x1001)..."
            )
        }
        client?.connect()
    }

    fun disconnectAirPods() {
        client?.disconnect()
        _state.update {
            it.copy(
                demoMode = false,
                connectionState = ConnectionState.DISCONNECTED,
                statusMessage = "Disconnected"
            )
        }
    }

    fun toggleDemoMode(enabled: Boolean) {
        if (enabled) {
            client?.disconnect()
            _state.update {
                it.copy(
                    demoMode = true,
                    deviceName = "AirPods Pro (Simulator)",
                    connectionState = ConnectionState.CONNECTED,
                    statusMessage = "Interactive Simulator Mode — all iOS controls active",
                    leftBattery = PodBattery(94, isCharging = false),
                    rightBattery = PodBattery(91, isCharging = false),
                    caseBattery = PodBattery(78, isCharging = true),
                    primaryEarState = AacpProtocol.EarState.IN_EAR,
                    secondaryEarState = AacpProtocol.EarState.IN_EAR
                )
            }
        } else {
            disconnectAirPods()
        }
    }

    fun setNoiseControlMode(mode: AacpProtocol.NoiseControlMode) {
        _state.update { it.copy(noiseControlMode = mode) }
        if (_state.value.demoMode) return
        scope.launch {
            client?.sendCommand(AacpProtocol.buildNoiseControlPacket(mode))
        }
    }

    fun cycleNoiseControlMode(): AacpProtocol.NoiseControlMode {
        val order = listOf(
            AacpProtocol.NoiseControlMode.ANC,
            AacpProtocol.NoiseControlMode.TRANSPARENCY,
            AacpProtocol.NoiseControlMode.ADAPTIVE,
            AacpProtocol.NoiseControlMode.OFF
        )
        val currentIdx = order.indexOf(_state.value.noiseControlMode)
        val next = order[(currentIdx + 1) % order.size]
        setNoiseControlMode(next)
        return next
    }

    fun setConversationalAwareness(enabled: Boolean) {
        _state.update { it.copy(conversationalAwareness = enabled) }
        if (_state.value.demoMode) return
        scope.launch {
            client?.sendCommand(AacpProtocol.buildConversationalAwarenessPacket(enabled))
        }
    }

    fun setAdaptiveNoiseLevel(level: Int) {
        val clamped = level.coerceIn(0, 100)
        _state.update { it.copy(adaptiveNoiseLevel = clamped) }
        if (_state.value.demoMode) return
        scope.launch {
            client?.sendCommand(AacpProtocol.buildAdaptiveNoiseLevelPacket(clamped))
        }
    }

    fun toggleStemCycleBit(bit: Int) {
        val current = _state.value.stemCycleMask
        val updated = current xor bit
        // AirPods require at least 2 modes selected for stem press-and-hold
        if (Integer.bitCount(updated and 0x0F) < 2) return
        _state.update { it.copy(stemCycleMask = updated and 0x0F) }
        if (_state.value.demoMode) return
        scope.launch {
            client?.sendCommand(AacpProtocol.buildStemCycleMaskPacket(updated))
        }
    }

    fun setAutoEarDetection(enabled: Boolean) {
        _state.update { it.copy(autoEarDetectionEnabled = enabled) }
    }

    fun setPopupEnabled(enabled: Boolean) {
        _state.update { it.copy(popupEnabled = enabled) }
    }

    fun launchIosPopup() {
        val ctx = appContext ?: return
        val intent = Intent(ctx, AirPodsPopupActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
        runCatching { ctx.startActivity(intent) }
    }

    private fun handleBlePacket(packet: AppleBleParser.ProximityPacket) {
        if (_state.value.connectionState != ConnectionState.CONNECTED) {
            _state.update { current ->
                current.copy(
                    deviceName = packet.modelName,
                    leftBattery = PodBattery(packet.leftBattery, packet.leftCharging),
                    rightBattery = PodBattery(packet.rightBattery, packet.rightCharging),
                    caseBattery = PodBattery(packet.caseBattery, packet.caseCharging)
                )
            }
        }
        if (_state.value.popupEnabled && bleScanner?.shouldTriggerPopup(packet) == true) {
            launchIosPopup()
        }
    }

    private fun handleIncomingEvent(event: AacpProtocol.IncomingEvent) {
        when (event) {
            is AacpProtocol.IncomingEvent.BatteryUpdate -> {
                _state.update { current ->
                    var left = current.leftBattery
                    var right = current.rightBattery
                    var caseBat = current.caseBattery

                    for (comp in event.components) {
                        val pod = PodBattery(
                            percent = comp.level,
                            isCharging = comp.status == AacpProtocol.ChargingStatus.CHARGING
                        )
                        when (comp.componentId) {
                            AacpProtocol.COMP_LEFT -> left = pod
                            AacpProtocol.COMP_RIGHT, AacpProtocol.COMP_SINGLE -> right = pod
                            AacpProtocol.COMP_CASE -> caseBat = pod
                        }
                    }

                    current.copy(
                        leftBattery = left,
                        rightBattery = right,
                        caseBattery = caseBat
                    )
                }
            }

            is AacpProtocol.IncomingEvent.EarDetectionUpdate -> {
                _state.update {
                    it.copy(
                        primaryEarState = event.primary,
                        secondaryEarState = event.secondary
                    )
                }
                earMediaController?.onEarStateChanged(
                    primary = event.primary,
                    secondary = event.secondary,
                    enabled = _state.value.autoEarDetectionEnabled
                )
            }

            is AacpProtocol.IncomingEvent.NoiseControlUpdate -> {
                _state.update { it.copy(noiseControlMode = event.mode) }
            }

            is AacpProtocol.IncomingEvent.ConversationalAwarenessUpdate -> {
                _state.update { it.copy(conversationalAwareness = event.enabled) }
            }

            is AacpProtocol.IncomingEvent.AdaptiveNoiseLevelUpdate -> {
                _state.update { it.copy(adaptiveNoiseLevel = event.level) }
            }

            is AacpProtocol.IncomingEvent.StemCycleMaskUpdate -> {
                _state.update { it.copy(stemCycleMask = event.mask) }
            }

            is AacpProtocol.IncomingEvent.Unknown -> {
                _state.update { it.copy(lastPacketLog = event.rawHex) }
            }
        }
    }
}
