package com.airpodspro.control.protocol

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AacpProtocolTest {

    @Test
    fun buildNoiseControlPackets_matchVerifiedAapBytes() {
        assertArrayEquals(
            byteArrayOf(0x04, 0x00, 0x04, 0x00, 0x09, 0x00, 0x0D, 0x01, 0x00, 0x00, 0x00),
            AacpProtocol.buildNoiseControlPacket(AacpProtocol.NoiseControlMode.OFF)
        )
        assertArrayEquals(
            byteArrayOf(0x04, 0x00, 0x04, 0x00, 0x09, 0x00, 0x0D, 0x02, 0x00, 0x00, 0x00),
            AacpProtocol.buildNoiseControlPacket(AacpProtocol.NoiseControlMode.ANC)
        )
        assertArrayEquals(
            byteArrayOf(0x04, 0x00, 0x04, 0x00, 0x09, 0x00, 0x0D, 0x03, 0x00, 0x00, 0x00),
            AacpProtocol.buildNoiseControlPacket(AacpProtocol.NoiseControlMode.TRANSPARENCY)
        )
        assertArrayEquals(
            byteArrayOf(0x04, 0x00, 0x04, 0x00, 0x09, 0x00, 0x0D, 0x04, 0x00, 0x00, 0x00),
            AacpProtocol.buildNoiseControlPacket(AacpProtocol.NoiseControlMode.ADAPTIVE)
        )
    }

    @Test
    fun parseBatteryPacket_correctlyMapsRightLeftAndCase() {
        // Real AirPods Pro 2 capture: Right 100% not charging, Left 99% charging, Case 17% not charging
        val capture = byteArrayOf(
            0x04, 0x00, 0x04, 0x00, 0x04, 0x00, 0x03,
            0x02, 0x01, 0x64, 0x02, 0x01,
            0x04, 0x01, 0x63, 0x01, 0x01,
            0x08, 0x01, 0x11, 0x02, 0x01
        )
        val event = AacpProtocol.parsePacket(capture)
        assertTrue(event is AacpProtocol.IncomingEvent.BatteryUpdate)
        val update = event as AacpProtocol.IncomingEvent.BatteryUpdate
        assertEquals(3, update.components.size)

        assertEquals(AacpProtocol.COMP_RIGHT, update.components[0].componentId)
        assertEquals(100, update.components[0].level)
        assertEquals(AacpProtocol.ChargingStatus.NOT_CHARGING, update.components[0].status)

        assertEquals(AacpProtocol.COMP_LEFT, update.components[1].componentId)
        assertEquals(99, update.components[1].level)
        assertEquals(AacpProtocol.ChargingStatus.CHARGING, update.components[1].status)

        assertEquals(AacpProtocol.COMP_CASE, update.components[2].componentId)
        assertEquals(17, update.components[2].level)
        assertEquals(AacpProtocol.ChargingStatus.NOT_CHARGING, update.components[2].status)
    }

    @Test
    fun parseEarDetectionPacket_decodesInEarAndOutOfEar() {
        val packet = byteArrayOf(0x04, 0x00, 0x04, 0x00, 0x06, 0x00, 0x00, 0x01)
        val event = AacpProtocol.parsePacket(packet) as AacpProtocol.IncomingEvent.EarDetectionUpdate
        assertEquals(AacpProtocol.EarState.IN_EAR, event.primary)
        assertEquals(AacpProtocol.EarState.OUT_OF_EAR, event.secondary)
    }

    @Test
    fun parseConversationalAwarenessEcho_decodesEnabled() {
        val packet = byteArrayOf(0x04, 0x00, 0x04, 0x00, 0x09, 0x00, 0x28, 0x01, 0x00, 0x00, 0x00)
        val event = AacpProtocol.parsePacket(packet) as AacpProtocol.IncomingEvent.ConversationalAwarenessUpdate
        assertEquals(true, event.enabled)
    }
}
