package com.airpodspro.control.protocol

/**
 * Decodes Apple Continuity "Proximity Pairing" BLE manufacturer data (Company ID 0x004C, Type 0x07).
 * Used to trigger the iOS-style bottom sheet popup immediately when the AirPods Pro case lid opens.
 */
object AppleBleParser {

    const val APPLE_COMPANY_ID: Int = 0x004C
    const val PROXIMITY_PAIRING_TYPE: Byte = 0x07

    data class ProximityPacket(
        val modelName: String,
        val modelId: Int,
        val leftBattery: Int?,
        val rightBattery: Int?,
        val caseBattery: Int?,
        val leftCharging: Boolean,
        val rightCharging: Boolean,
        val caseCharging: Boolean,
        val lidOpen: Boolean,
        val lidCounter: Int
    )

    fun parse(manufacturerData: ByteArray): ProximityPacket? {
        if (manufacturerData.size < 10) return null
        if (manufacturerData[0] != PROXIMITY_PAIRING_TYPE) return null

        val modelId = ((manufacturerData[3].toInt() and 0xFF) shl 8) or
            (manufacturerData[4].toInt() and 0xFF)

        val status = manufacturerData[5].toInt() and 0xFF
        val batteries = manufacturerData[6].toInt() and 0xFF
        val flagsAndCase = manufacturerData[7].toInt() and 0xFF
        val lidByte = manufacturerData[8].toInt() and 0xFF

        val flipped = (status and 0x20) == 0
        val lowNibble = batteries and 0x0F
        val highNibble = (batteries ushr 4) and 0x0F
        val chargeFlags = (flagsAndCase ushr 4) and 0x0F
        val caseNibble = flagsAndCase and 0x0F

        val leftNibble = if (flipped) highNibble else lowNibble
        val rightNibble = if (flipped) lowNibble else highNibble

        val leftCharging = (chargeFlags and (if (flipped) 0x02 else 0x01)) != 0
        val rightCharging = (chargeFlags and (if (flipped) 0x01 else 0x02)) != 0
        val caseCharging = (chargeFlags and 0x04) != 0

        // Bit 3 of lid byte indicates closed (1) vs open (0) on AirPods Continuity beacons
        val lidOpen = (lidByte and 0x08) == 0
        val lidCounter = lidByte and 0x07

        return ProximityPacket(
            modelName = resolveModelName(modelId),
            modelId = modelId,
            leftBattery = nibbleToPercent(leftNibble),
            rightBattery = nibbleToPercent(rightNibble),
            caseBattery = nibbleToPercent(caseNibble),
            leftCharging = leftCharging,
            rightCharging = rightCharging,
            caseCharging = caseCharging,
            lidOpen = lidOpen,
            lidCounter = lidCounter
        )
    }

    private fun nibbleToPercent(nibble: Int): Int? =
        if (nibble in 0..10) (nibble * 10).coerceAtMost(100) else null

    private fun resolveModelName(modelId: Int): String = when (modelId) {
        0x0E20 -> "AirPods Pro"
        0x1420 -> "AirPods Pro 2"
        0x2420 -> "AirPods Pro 2 (USB-C)"
        0x2720 -> "AirPods Pro 3"
        0x1920 -> "AirPods 4"
        0x1B20 -> "AirPods 4 (ANC)"
        0x1320 -> "AirPods 3"
        0x0F20 -> "AirPods 2"
        0x0220 -> "AirPods 1"
        0x0A20 -> "AirPods Max"
        else -> "AirPods Pro"
    }
}
