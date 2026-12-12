//
//package com.carditek.kesar.noise
//
//import androidx.arch.core.executor.testing.InstantTaskExecutorRule
//import org.junit.Assert.*
//import org.junit.Rule
//import org.junit.Test
//
//class FiftyHzMonitorTest {
//
//    @get:Rule
//    val instantTaskExecutorRule = InstantTaskExecutorRule()
//
//    private val monitor = FiftyHzMonitor(FiftyHzAnalyzer())
//
//    private fun createValidRawData(): ByteArray {
//        val data = ByteArray(24000)
//
//        // A valid-sized zero signal for both leads.
//        return data
//    }
//
//    @Test
//    fun firstBlockIsDiscarded() {
//        monitor.start()
//
//        monitor.acceptRawSecond(createValidRawData(), true)
//
//        assertEquals(0, monitor.progress.value)
//        assertTrue(monitor.isMonitoring.value == true)
//        assertTrue(monitor.groups.value.isNullOrEmpty())
//    }
//
//    @Test
//    fun publishesFourGroupsAfterTwentySeconds() {
//        monitor.start()
//
//        // First block is discarded.
//        monitor.acceptRawSecond(createValidRawData(), true)
//
//        // Next 20 blocks are analyzed.
//        repeat(20) {
//            monitor.acceptRawSecond(createValidRawData(), true)
//        }
//
//        assertEquals(20, monitor.progress.value)
//        assertEquals(4, monitor.groups.value?.size)
//
//        val groups = monitor.groups.value!!
//
//        assertEquals(1, groups[0].startSecond)
//        assertEquals(5, groups[0].endSecond)
//
//        assertEquals(6, groups[1].startSecond)
//        assertEquals(10, groups[1].endSecond)
//
//        assertEquals(11, groups[2].startSecond)
//        assertEquals(15, groups[2].endSecond)
//
//        assertEquals(16, groups[3].startSecond)
//        assertEquals(20, groups[3].endSecond)
//
//        assertFalse(monitor.isMonitoring.value == true)
//    }
//
//    @Test
//    fun incompleteBlockIsMarkedIncomplete() {
//        monitor.start()
//
//        // Discard first block.
//        monitor.acceptRawSecond(createValidRawData(), true)
//
//        // Second block is incomplete.
//        monitor.acceptRawSecond(createValidRawData(), false)
//
//        assertEquals(1, monitor.progress.value)
//
//        val result = monitor.groups.value
//
//        // Group is published after five analyzed blocks,
//        // so inspect after sending four more.
//        repeat(4) {
//            monitor.acceptRawSecond(createValidRawData(), true)
//        }
//
//        val firstGroup = monitor.groups.value!!.first()
//
//        assertEquals(1, firstGroup.incompleteSeconds)
//        assertFalse(firstGroup.seconds[0].complete)
//    }
//}




package com.carditek.kesar.noise

import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class FiftyHzMonitorTest {

    @get:Rule
    val instantTaskExecutorRule = InstantTaskExecutorRule()

    private val monitor = FiftyHzMonitor(FiftyHzAnalyzer())

    companion object {
        private const val PACKETS_PER_SECOND = 100
        private const val PACKET_SIZE = 244
    }

    private fun createPacket(serial: Int): ByteArray {
        val packet = ByteArray(PACKET_SIZE)

        packet[0] = (serial and 0xFF).toByte()
        packet[1] = ((serial ushr 8) and 0xFF).toByte()

        return packet
    }

    private fun sendSecond(
        startSerial: Int,
        missingSerials: Set<Int> = emptySet()
    ) {
        for (i in 0 until PACKETS_PER_SECOND) {
            val serial = (startSerial + i) and 0xFFFF

            if (serial in missingSerials) continue

            monitor.acceptPacket(createPacket(serial), serial)
        }
    }

    @Test
    fun disconnectAfterTwoCompleteSecondsPreservesResults() {
        monitor.start()

        sendSecond(0)
        sendSecond(100)

        monitor.stopOnDisconnect()

        assertFalse(monitor.isMonitoring.value == true)
        assertEquals(2, monitor.progress.value)

        val groups = monitor.groups.value.orEmpty()

        assertEquals(1, groups.size)
        assertEquals(2, groups[0].seconds.size)
        assertEquals(0, groups[0].incompleteSeconds)
    }

    @Test
    fun disconnectDuringPartialSecondMarksItIncomplete() {
        monitor.start()

        sendSecond(0)

        for (serial in 100 until 150) {
            monitor.acceptPacket(createPacket(serial), serial)
        }

        monitor.stopOnDisconnect()

        val groups = monitor.groups.value.orEmpty()

        assertEquals(1, groups.size)
        assertEquals(2, groups[0].seconds.size)
        assertEquals(1, groups[0].incompleteSeconds)
        assertFalse(groups[0].seconds[1].complete)
        assertNull(groups[0].seconds[1].amplitude)
    }

    @Test
    fun disconnectDuringPartialFirstSecondMarksItIncomplete() {
        monitor.start()

        for (serial in 0 until 50) {
            monitor.acceptPacket(createPacket(serial), serial)
        }

        monitor.stopOnDisconnect()

        assertFalse(monitor.isMonitoring.value == true)
        assertEquals(1, monitor.progress.value)

        val groups = monitor.groups.value.orEmpty()

        assertEquals(1, groups.size)
        assertEquals(1, groups[0].seconds.size)
        assertEquals(1, groups[0].incompleteSeconds)
        assertFalse(groups[0].seconds[0].complete)
        assertNull(groups[0].seconds[0].amplitude)
    }

    @Test
    fun disconnectAfterFiveSecondsPreservesCompletedGroup() {
        monitor.start()

        repeat(5) { second ->
            sendSecond(second * 100)
        }

        monitor.stopOnDisconnect()

        val groups = monitor.groups.value.orEmpty()

        assertEquals(1, groups.size)
        assertEquals(1, groups[0].startSecond)
        assertEquals(5, groups[0].endSecond)
        assertEquals(5, groups[0].seconds.size)
        assertEquals(0, groups[0].incompleteSeconds)
    }

    @Test
    fun firstBlockIsAnalyzed() {
        monitor.start()

        sendSecond(1000)

        assertEquals(1, monitor.progress.value)
        assertEquals(true, monitor.isMonitoring.value)
        assertTrue(monitor.groups.value.orEmpty().isEmpty())
    }

    @Test
    fun publishesFourGroupsAfterTwentySeconds() {
        monitor.start()

        repeat(20) { second ->
            sendSecond(second * 100)
        }

        assertEquals(20, monitor.progress.value)

        val groups = monitor.groups.value!!

        assertEquals(4, groups.size)

        assertEquals(1, groups[0].startSecond)
        assertEquals(5, groups[0].endSecond)

        assertEquals(6, groups[1].startSecond)
        assertEquals(10, groups[1].endSecond)

        assertEquals(11, groups[2].startSecond)
        assertEquals(15, groups[2].endSecond)

        assertEquals(16, groups[3].startSecond)
        assertEquals(20, groups[3].endSecond)

        assertEquals(false, monitor.isMonitoring.value)
    }

    @Test
    fun missingPacketMarksBlockIncomplete() {
        monitor.start()

        sendSecond(0)

        sendSecond(
            startSerial = 100,
            missingSerials = setOf(150)
        )

        assertEquals(2, monitor.progress.value)

        repeat(3) { second ->
            sendSecond(200 + second * 100)
        }

        val firstGroup = monitor.groups.value!!.first()

        assertEquals(1, firstGroup.incompleteSeconds)
        assertTrue(firstGroup.seconds[0].complete)
        assertFalse(firstGroup.seconds[1].complete)
        assertNull(firstGroup.seconds[1].amplitude)
    }

    @Test
    fun multipleMissingPacketsMarkBlockIncomplete() {
        monitor.start()

        sendSecond(0)

        sendSecond(
            startSerial = 100,
            missingSerials = setOf(110, 120, 130)
        )

        assertEquals(2, monitor.progress.value)

        repeat(3) { second ->
            sendSecond(200 + second * 100)
        }

        val firstGroup = monitor.groups.value!!.first()

        assertEquals(1, firstGroup.incompleteSeconds)
        assertTrue(firstGroup.seconds[0].complete)
        assertFalse(firstGroup.seconds[1].complete)
        assertNull(firstGroup.seconds[1].amplitude)
    }

    @Test
    fun duplicatePacketIsIgnored() {
        monitor.start()

        val firstPacket = createPacket(1000)

        monitor.acceptPacket(firstPacket, 1000)
        monitor.acceptPacket(firstPacket, 1000)

        for (serial in 1001..1099) {
            monitor.acceptPacket(createPacket(serial), serial)
        }

        assertEquals(1, monitor.progress.value)
        assertEquals(true, monitor.isMonitoring.value)
    }

    @Test
    fun serialRolloverFrom65535ToZeroWorks() {
        monitor.start()

        sendSecond(65500)
        sendSecond(64)

        assertEquals(2, monitor.progress.value)
        assertEquals(true, monitor.isMonitoring.value)
    }
}
