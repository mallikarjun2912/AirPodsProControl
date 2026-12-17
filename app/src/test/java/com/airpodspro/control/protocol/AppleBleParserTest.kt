package com.airpodspro.control.protocol

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppleBleParserTest {

    @Test
    fun parseProximityPairing_extractsModelBatteryAndLidState() {
        // Synthetic Continuity 0x07 payload for AirPods Pro 2 (USB-C) model 0x2420
        val payload = byteArrayOf(
            0x07, 0x19, 0x01,
            0x24, 0x20, // Model ID: AirPods Pro 2 (USB-C)
            0x20,       // Status (not flipped)
            0x89.toByte(), // High=8 (80%), Low=9 (90%)
            0x47,       // Charge flags=0x4 (case charging), Case=7 (70%)
            0x02,       // Lid open (bit 3 == 0), counter = 2
            0x00
        )

        val parsed = AppleBleParser.parse(payload)
        assertNotNull(parsed)
        assertEquals("AirPods Pro 2 (USB-C)", parsed!!.modelName)
        assertEquals(90, parsed.leftBattery)
        assertEquals(80, parsed.rightBattery)
        assertEquals(70, parsed.caseBattery)
        assertTrue(parsed.caseCharging)
        assertTrue(parsed.lidOpen)
        assertEquals(2, parsed.lidCounter)
    }
}
