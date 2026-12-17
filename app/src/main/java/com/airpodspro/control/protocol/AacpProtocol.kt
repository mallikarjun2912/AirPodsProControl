package com.airpodspro.control.protocol

/**
 * Clean-room implementation of Apple's Accessory Control Protocol (AACP / AAP)
 * carried over Bluetooth Classic BR/EDR L2CAP PSM 0x1001.
 *
 * Packet formats documented by the open-source LibrePods and AAP-Protocol-Definition communities.
 */
object AacpProtocol {

    const val L2CAP_PSM: Int = 0x1001

    // Standard 4-byte AAP frame prefix: 04 00 04 00
    private val STANDARD_HEADER = byteArrayOf(0x04, 0x00, 0x04, 0x00)

    // Opcodes (bytes 4..5)
    const val OPCODE_BATTERY: Byte = 0x04
    const val OPCODE_EAR_DETECTION: Byte = 0x06
    const val OPCODE_CONTROL: Byte = 0x09
    const val OPCODE_REQUEST_NOTIFICATIONS: Byte = 0x0F

    // Control identifiers (byte 6 when opcode == 0x09)
    const val CTRL_NOISE_CONTROL_MODE: Byte = 0x0D
    const val CTRL_STEM_CYCLE_MODES: Byte = 0x1A
    const val CTRL_CONVERSATIONAL_AWARENESS: Byte = 0x28
    const val CTRL_ADAPTIVE_NOISE_LEVEL: Byte = 0x2E

    // Battery component IDs (verified on AirPods Pro / Pro 2 / Pro 3)
    const val COMP_SINGLE: Int = 0x01
    const val COMP_RIGHT: Int = 0x02
    const val COMP_LEFT: Int = 0x04
    const val COMP_CASE: Int = 0x08

    // Initial 16-byte handshake sent immediately after L2CAP socket connect
    val HANDSHAKE_PACKET: ByteArray = byteArrayOf(
        0x00, 0x00, 0x04, 0x00,
        0x01, 0x00, 0x02, 0x00,
        0x00, 0x00, 0x00, 0x00,
        0x00, 0x00, 0x00, 0x00
    )

    // Subscribe to unsolicited battery, ear-detection, and settings echoes
    val REQUEST_NOTIFICATIONS_PACKET: ByteArray = byteArrayOf(
        0x04, 0x00, 0x04, 0x00,
        0x0F, 0x00,
        0xFF.toByte(), 0xFF.toByte(), 0xFF.toByte(), 0xFF.toByte()
    )

    enum class NoiseControlMode(val wireByte: Byte, val label: String) {
        OFF(0x01, "Off"),
        ANC(0x02, "Noise Cancellation"),
        TRANSPARENCY(0x03, "Transparency"),
        ADAPTIVE(0x04, "Adaptive");

        companion object {
            fun fromByte(value: Byte): NoiseControlMode? =
                entries.firstOrNull { it.wireByte == value }
        }
    }

    enum class EarState(val wireByte: Byte) {
        IN_EAR(0x00),
        OUT_OF_EAR(0x01),
        IN_CASE(0x02),
        DISCONNECTED(0x03);

        companion object {
            fun fromByte(value: Byte): EarState =
                entries.firstOrNull { it.wireByte == value } ?: DISCONNECTED
        }
    }

    enum class ChargingStatus(val wireByte: Byte) {
        CHARGING(0x01),
        NOT_CHARGING(0x02),
        DISCONNECTED(0x04);

        companion object {
            fun fromByte(value: Byte): ChargingStatus =
                entries.firstOrNull { it.wireByte == value } ?: DISCONNECTED
        }
    }

    data class BatteryComponent(
        val componentId: Int,
        val level: Int?,
        val status: ChargingStatus
    )

    sealed class IncomingEvent {
        data class BatteryUpdate(val components: List<BatteryComponent>) : IncomingEvent()
        data class EarDetectionUpdate(val primary: EarState, val secondary: EarState) : IncomingEvent()
        data class NoiseControlUpdate(val mode: NoiseControlMode) : IncomingEvent()
        data class ConversationalAwarenessUpdate(val enabled: Boolean) : IncomingEvent()
        data class AdaptiveNoiseLevelUpdate(val level: Int) : IncomingEvent()
        data class StemCycleMaskUpdate(val mask: Int) : IncomingEvent()
        data class Unknown(val rawHex: String) : IncomingEvent()
    }

    fun buildNoiseControlPacket(mode: NoiseControlMode): ByteArray =
        buildControlPacket(CTRL_NOISE_CONTROL_MODE, mode.wireByte)

    fun buildConversationalAwarenessPacket(enabled: Boolean): ByteArray =
        buildControlPacket(CTRL_CONVERSATIONAL_AWARENESS, if (enabled) 0x01 else 0x02)

    fun buildAdaptiveNoiseLevelPacket(level: Int): ByteArray =
        buildControlPacket(CTRL_ADAPTIVE_NOISE_LEVEL, level.coerceIn(0, 100).toByte())

    /**
     * Bitmask for stem long-press cycle modes:
     * bit 0 (0x01) = Off, bit 1 (0x02) = ANC, bit 2 (0x04) = Transparency, bit 3 (0x08) = Adaptive.
     */
    fun buildStemCycleMaskPacket(mask: Int): ByteArray =
        buildControlPacket(CTRL_STEM_CYCLE_MODES, (mask and 0x0F).toByte())

    fun buildControlPacket(identifier: Byte, value: Byte): ByteArray = byteArrayOf(
        0x04, 0x00, 0x04, 0x00,
        OPCODE_CONTROL, 0x00,
        identifier, value,
        0x00, 0x00, 0x00
    )

    fun parsePacket(packet: ByteArray): IncomingEvent? {
        if (packet.size < 6) return null
        if (!hasStandardHeader(packet)) return null

        val opcode = packet[4]
        return when (opcode) {
            OPCODE_BATTERY -> parseBattery(packet)
            OPCODE_EAR_DETECTION -> parseEarDetection(packet)
            OPCODE_CONTROL -> parseControlEcho(packet)
            else -> IncomingEvent.Unknown(packet.toHexString())
        }
    }

    private fun parseBattery(packet: ByteArray): IncomingEvent.BatteryUpdate? {
        if (packet.size < 7) return null
        val count = packet[6].toInt() and 0xFF
        val components = mutableListOf<BatteryComponent>()

        for (i in 0 until count) {
            val offset = 7 + (i * 5)
            if (offset + 4 >= packet.size) break
            val compId = packet[offset].toInt() and 0xFF
            val rawLevel = packet[offset + 2].toInt() and 0xFF
            val status = ChargingStatus.fromByte(packet[offset + 3])
            val level = if (status == ChargingStatus.DISCONNECTED || rawLevel > 100) null else rawLevel
            components += BatteryComponent(
                componentId = compId,
                level = level,
                status = status
            )
        }
        return IncomingEvent.BatteryUpdate(components)
    }

    private fun parseEarDetection(packet: ByteArray): IncomingEvent.EarDetectionUpdate? {
        if (packet.size < 8) return null
        return IncomingEvent.EarDetectionUpdate(
            primary = EarState.fromByte(packet[6]),
            secondary = EarState.fromByte(packet[7])
        )
    }

    private fun parseControlEcho(packet: ByteArray): IncomingEvent? {
        if (packet.size < 8) return null
        val identifier = packet[6]
        val value = packet[7]
        return when (identifier) {
            CTRL_NOISE_CONTROL_MODE -> {
                NoiseControlMode.fromByte(value)?.let { IncomingEvent.NoiseControlUpdate(it) }
            }
            CTRL_CONVERSATIONAL_AWARENESS -> {
                when (value.toInt() and 0xFF) {
                    0x01 -> IncomingEvent.ConversationalAwarenessUpdate(true)
                    0x02 -> IncomingEvent.ConversationalAwarenessUpdate(false)
                    else -> null
                }
            }
            CTRL_ADAPTIVE_NOISE_LEVEL -> {
                IncomingEvent.AdaptiveNoiseLevelUpdate((value.toInt() and 0xFF).coerceIn(0, 100))
            }
            CTRL_STEM_CYCLE_MODES -> {
                IncomingEvent.StemCycleMaskUpdate(value.toInt() and 0x0F)
            }
            else -> IncomingEvent.Unknown(packet.toHexString())
        }
    }

    private fun hasStandardHeader(packet: ByteArray): Boolean {
        for (i in STANDARD_HEADER.indices) {
            if (packet[i] != STANDARD_HEADER[i]) return false
        }
        return true
    }

    fun ByteArray.toHexString(): String =
        joinToString(" ") { "%02X".format(it) }
}
