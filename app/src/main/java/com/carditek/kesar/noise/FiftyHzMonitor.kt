//
//package com.carditek.kesar.noise
//
//import androidx.lifecycle.LiveData
//import androidx.lifecycle.MutableLiveData
//import javax.inject.Inject
//import javax.inject.Singleton
//
//data class FiftyHzSecondResult(
//    val second: Int,
//    val amplitude: FiftyHzResult?,
//    val complete: Boolean
//)
//
//data class FiftyHzGroupResult(
//    val startSecond: Int,
//    val endSecond: Int,
//    val seconds: List<FiftyHzSecondResult>
//) {
//    val incompleteSeconds: Int
//        get() = seconds.count { !it.complete }
//}
//
//@Singleton
//class FiftyHzMonitor @Inject constructor(
//    private val analyzer: FiftyHzAnalyzer
//) {
//
//    companion object {
//        private const val REQUIRED_SECONDS = 20
//        private const val GROUP_SIZE = 5
//    }
//
//    private val lock = Any()
//
//    private var discardFirstBlock = false
//    private var monitoring = false
//    private var completedSeconds = 0
//
//    private val currentGroup =
//        mutableListOf<FiftyHzSecondResult>()
//
//    private val allGroups =
//        mutableListOf<FiftyHzGroupResult>()
//
//    private val _isMonitoring = MutableLiveData(false)
//    val isMonitoring: LiveData<Boolean> = _isMonitoring
//
//    private val _progress = MutableLiveData(0)
//    val progress: LiveData<Int> = _progress
//
//    private val _groups =
//        MutableLiveData<List<FiftyHzGroupResult>>(emptyList())
//
//    val groups: LiveData<List<FiftyHzGroupResult>> = _groups
//
//    /**
//     * Called when ECG recording stops.
//     */
//    fun start() {
//        synchronized(lock) {
//            completedSeconds = 0
//            currentGroup.clear()
//            monitoring = true
//            allGroups.clear()
//
//            // Discard the first partial one-second block.
//            discardFirstBlock = true
//
//            _progress.postValue(0)
//            _groups.postValue(emptyList())
//            _isMonitoring.postValue(true)
//        }
//    }
//
//    /**
//     * Called by DataHandler for every one-second raw ECG block.
//     *
//     * isComplete must be false if packet loss occurred
//     * during that one-second block.
//     */
//    fun acceptRawSecond(
//        rawData: ByteArray,
//        isComplete: Boolean
//    ) {
//        synchronized(lock) {
//
//            if (!monitoring) {
//                return
//            }
//
//            // Ignore the partial block containing pre-stop samples.
//            if (discardFirstBlock) {
//                discardFirstBlock = false
//                return
//            }
//
//            completedSeconds++
//
//            val result = if (
//                isComplete &&
//                rawData.size == 24000
//            ) {
//                analyzer.analyzeRawSecond(rawData)
//            } else {
//                null
//            }
//
//            val secondResult = FiftyHzSecondResult(
//                second = completedSeconds,
//                amplitude = result,
//                complete = isComplete && result != null
//            )
//
//            currentGroup.add(secondResult)
//
//            _progress.postValue(completedSeconds)
//
//            // Publish results after every five seconds.
//            if (completedSeconds % GROUP_SIZE == 0) {
//
//                val group = FiftyHzGroupResult(
//                    startSecond = completedSeconds - GROUP_SIZE + 1,
//                    endSecond = completedSeconds,
//                    seconds = currentGroup.toList()
//                )
//
//                allGroups.add(group)
//                currentGroup.clear()
//
//                _groups.postValue(allGroups.toList())
//            }
//
//            // Finish after 20 complete one-second blocks.
//            if (completedSeconds >= REQUIRED_SECONDS) {
//                monitoring = false
//                _isMonitoring.postValue(false)
//            }
//        }
//    }
//}




//
//package com.carditek.kesar.noise
//
//import androidx.lifecycle.LiveData
//import androidx.lifecycle.MutableLiveData
//import javax.inject.Inject
//import javax.inject.Singleton
//
//data class FiftyHzSecondResult(
//    val second: Int,
//    val amplitude: FiftyHzResult?,
//    val complete: Boolean
//)
//
//data class FiftyHzGroupResult(
//    val startSecond: Int,
//    val endSecond: Int,
//    val seconds: List<FiftyHzSecondResult>
//) {
//    val incompleteSeconds: Int
//        get() = seconds.count { !it.complete }
//}
//
//@Singleton
//class FiftyHzMonitor @Inject constructor(
//    private val analyzer: FiftyHzAnalyzer
//) {
//
//    companion object {
//        private const val REQUIRED_SECONDS = 20
//        private const val GROUP_SIZE = 5
//
//        private const val PACKET_SIZE = 244
//        private const val HEADER_SIZE = 4
//        private const val PAYLOAD_SIZE = 240
//
//        private const val PACKETS_PER_SECOND = 100
//        private const val RAW_SECOND_SIZE =
//            PACKETS_PER_SECOND * PAYLOAD_SIZE
//
//        private const val SERIAL_MASK = 0xFFFF
//        private const val MAX_FORWARD_GAP = 0x8000
//    }
//
//    private val lock = Any()
//
//    private var monitoring = false
//    private var discardFirstBlock = false
//    private var completedSeconds = 0
//
//    // Independent one-second packet assembler.
//    private var rawSecondBuffer =
//        ByteArray(RAW_SECOND_SIZE)
//
//    private var packetCount = 0
//    private var expectedSerial: Int? = null
//    private var currentBlockComplete = true
//
//    private val currentGroup =
//        mutableListOf<FiftyHzSecondResult>()
//
//    private val allGroups =
//        mutableListOf<FiftyHzGroupResult>()
//
//    private val _isMonitoring = MutableLiveData(false)
//    val isMonitoring: LiveData<Boolean> = _isMonitoring
//
//    private val _progress = MutableLiveData(0)
//    val progress: LiveData<Int> = _progress
//
//    private val _groups =
//        MutableLiveData<List<FiftyHzGroupResult>>(emptyList())
//
//    val groups: LiveData<List<FiftyHzGroupResult>> = _groups
//
//    /**
//     * Called when ECG recording stops.
//     */
//    fun start() {
//        synchronized(lock) {
//
//            monitoring = true
//            discardFirstBlock = true
//            completedSeconds = 0
//
//            packetCount = 0
//            expectedSerial = null
//            currentBlockComplete = true
//
//            rawSecondBuffer = ByteArray(RAW_SECOND_SIZE)
//
//            currentGroup.clear()
//            allGroups.clear()
//
//            _progress.postValue(0)
//            _groups.postValue(emptyList())
//            _isMonitoring.postValue(true)
//        }
//    }
//
//    /**
//     * Called by DataHandler for every valid BLE packet.
//     *
//     * packet = 244 bytes
//     * header = 4 bytes
//     * payload = 240 bytes
//     *
//     * serial = 16-bit packet serial number.
//     */
//    fun acceptPacket(
//        packet: ByteArray,
//        serial: Int
//    ) {
//        synchronized(lock) {
//
//            if (!monitoring) return
//
//            if (packet.size != PACKET_SIZE) return
//
//            val currentSerial = serial and SERIAL_MASK
//
//            // Initialize the serial sequence.
//            if (expectedSerial == null) {
//                expectedSerial = currentSerial
//            }
//
//            val expected = expectedSerial!!
//
//            val difference =
//                (currentSerial - expected) and SERIAL_MASK
//
//            // Ignore duplicate or old/out-of-order packets.
//            if (difference >= MAX_FORWARD_GAP) {
//                return
//            }
//
//            // A forward serial gap means packet loss.
//            if (difference > 0) {
//                currentBlockComplete = false
//            }
//
//            // Copy only the 240-byte ECG payload.
//            val destinationOffset = packetCount * PAYLOAD_SIZE
//
//            packet.copyInto(
//                destination = rawSecondBuffer,
//                destinationOffset = destinationOffset,
//                startIndex = HEADER_SIZE,
//                endIndex = PACKET_SIZE
//            )
//
//            packetCount++
//
//            expectedSerial =
//                (currentSerial + 1) and SERIAL_MASK
//
//            // Wait until 100 packets have been received.
//            if (packetCount == PACKETS_PER_SECOND) {
//
//                processCompletedSecond()
//
//                packetCount = 0
//                rawSecondBuffer = ByteArray(RAW_SECOND_SIZE)
//                currentBlockComplete = true
//            }
//        }
//    }
//
//    /**
//     * Processes one assembled 24,000-byte block.
//     */
//    private fun processCompletedSecond() {
//
//        // Discard the first monitoring block.
//        if (discardFirstBlock) {
//            discardFirstBlock = false
//            return
//        }
//
//        completedSeconds++
//
//        val result = if (currentBlockComplete) {
//            analyzer.analyzeRawSecond(rawSecondBuffer)
//        } else {
//            null
//        }
//
//        val secondResult = FiftyHzSecondResult(
//            second = completedSeconds,
//            amplitude = result,
//            complete = currentBlockComplete && result != null
//        )
//
//        currentGroup.add(secondResult)
//
//        _progress.postValue(completedSeconds)
//
//        // Publish after every five seconds.
//        if (completedSeconds % GROUP_SIZE == 0) {
//
//            val group = FiftyHzGroupResult(
//                startSecond = completedSeconds - GROUP_SIZE + 1,
//                endSecond = completedSeconds,
//                seconds = currentGroup.toList()
//            )
//
//            allGroups.add(group)
//            currentGroup.clear()
//
//            _groups.postValue(allGroups.toList())
//        }
//
//        // Stop after 20 analyzed blocks.
//        if (completedSeconds >= REQUIRED_SECONDS) {
//            monitoring = false
//            _isMonitoring.postValue(false)
//        }
//    }
//}



package com.carditek.kesar.noise

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import javax.inject.Inject
import javax.inject.Singleton

data class FiftyHzSecondResult(
    val second: Int,
    val amplitude: FiftyHzResult?,
    val complete: Boolean
)

data class FiftyHzGroupResult(
    val startSecond: Int,
    val endSecond: Int,
    val seconds: List<FiftyHzSecondResult>
) {
    val incompleteSeconds: Int
        get() = seconds.count { !it.complete }
}

@Singleton
class FiftyHzMonitor @Inject constructor(
    private val analyzer: FiftyHzAnalyzer
) {

    companion object {
        private const val REQUIRED_SECONDS = 20
        private const val GROUP_SIZE = 5

        private const val PACKET_SIZE = 244
        private const val HEADER_SIZE = 4
        private const val PAYLOAD_SIZE = 240

        private const val PACKETS_PER_SECOND = 100
        private const val RAW_SECOND_SIZE =
            PACKETS_PER_SECOND * PAYLOAD_SIZE

        private const val SERIAL_MASK = 0xFFFF
        private const val MAX_FORWARD_GAP = 0x8000
    }

    private val lock = Any()

    private var monitoring = false
    private var discardFirstBlock = false
    private var completedSeconds = 0

    // Independent one-second raw ECG buffer.
    private var rawSecondBuffer =
        ByteArray(RAW_SECOND_SIZE)

    private var packetCount = 0

    // Serial number expected for the next packet position.
    private var expectedSerial: Int? = null

    // False if at least one packet was missing in this block.
    private var currentBlockComplete = true

    private val currentGroup =
        mutableListOf<FiftyHzSecondResult>()

    private val allGroups =
        mutableListOf<FiftyHzGroupResult>()

    private val _isMonitoring = MutableLiveData(false)
    val isMonitoring: LiveData<Boolean> = _isMonitoring

    private val _progress = MutableLiveData(0)
    val progress: LiveData<Int> = _progress

    private val _groups =
        MutableLiveData<List<FiftyHzGroupResult>>(emptyList())

    val groups: LiveData<List<FiftyHzGroupResult>> = _groups

    /**
     * Called when ECG recording stops.
     */
    fun start() {
        synchronized(lock) {

            monitoring = true
         //   discardFirstBlock = true
            discardFirstBlock = false
            completedSeconds = 0

            packetCount = 0
            expectedSerial = null

            currentBlockComplete = true
            rawSecondBuffer = ByteArray(RAW_SECOND_SIZE)

            currentGroup.clear()
            allGroups.clear()

            _progress.postValue(0)
            _groups.postValue(emptyList())
            _isMonitoring.postValue(true)
        }
    }

    /**
     * Called by DataHandler for every valid BLE packet.
     *
     * Packet:
     * 4-byte header + 240-byte ECG payload.
     */
    fun acceptPacket(
        packet: ByteArray,
        serial: Int
    ) {
        synchronized(lock) {

            if (!monitoring) return
            if (packet.size != PACKET_SIZE) return

            val currentSerial = serial and SERIAL_MASK

            // Initialize sequence using the first packet received.
            if (expectedSerial == null) {
                expectedSerial = currentSerial
            }

            var expected = expectedSerial!!

            val difference =
                (currentSerial - expected) and SERIAL_MASK

            // Ignore duplicates and old/out-of-order packets.
            if (difference >= MAX_FORWARD_GAP) {
                return
            }

            // Reserve one position for every missing packet.
            var missingPackets = difference

            while (missingPackets > 0 && monitoring) {

                appendMissingPacket()

                expected = (expected + 1) and SERIAL_MASK
                expectedSerial = expected

                missingPackets--
            }

            if (!monitoring) return

            // Store the received packet at its correct position.
            appendReceivedPacket(packet)

            expectedSerial =
                (currentSerial + 1) and SERIAL_MASK
        }
    }

    /**
     * Adds a received packet's 240-byte payload.
     */
    private fun appendReceivedPacket(packet: ByteArray) {

        val destinationOffset = packetCount * PAYLOAD_SIZE

        packet.copyInto(
            destination = rawSecondBuffer,
            destinationOffset = destinationOffset,
            startIndex = HEADER_SIZE,
            endIndex = PACKET_SIZE
        )

        packetCount++

        finishBlockIfFull()
    }

    /**
     * Reserves a position for a missing packet.
     *
     * The buffer position remains empty (zero-filled).
     * The complete flag is set to false.
     */
    private fun appendMissingPacket() {

        currentBlockComplete = false

        // ByteArray is already zero-filled.
        // Advancing packetCount reserves the missing position.
        packetCount++

        finishBlockIfFull()
    }

    /**
     * Completes a block after exactly 100 packet positions.
     */
    private fun finishBlockIfFull() {

        if (packetCount != PACKETS_PER_SECOND) return

        processCompletedSecond()

        packetCount = 0
        rawSecondBuffer = ByteArray(RAW_SECOND_SIZE)
        currentBlockComplete = true
    }

    /**
     * Processes one assembled 24,000-byte block.
     */
    private fun processCompletedSecond() {

        if (!monitoring) return

        // Discard first complete monitoring block.
        if (discardFirstBlock) {
            discardFirstBlock = false
            return
        }

        completedSeconds++

        // Never analyze a block containing missing packets.
        val result = if (currentBlockComplete) {
            analyzer.analyzeRawSecond(rawSecondBuffer)
        } else {
            null
        }

        val secondResult = FiftyHzSecondResult(
            second = completedSeconds,
            amplitude = result,
            complete = currentBlockComplete && result != null
        )

        currentGroup.add(secondResult)

        _progress.postValue(completedSeconds)

        // Publish one group after every five seconds.
        if (completedSeconds % GROUP_SIZE == 0) {

            val group = FiftyHzGroupResult(
                startSecond = completedSeconds - GROUP_SIZE + 1,
                endSecond = completedSeconds,
                seconds = currentGroup.toList()
            )

            allGroups.add(group)
            currentGroup.clear()

            _groups.postValue(allGroups.toList())
        }

        // Finish after 20 analyzed seconds.
        if (completedSeconds >= REQUIRED_SECONDS) {
            monitoring = false
            _isMonitoring.postValue(false)
        }
    }

    /**
     * Stops monitoring when BLE disconnects.
     *
     * Preserves completed seconds and publishes any partial
     * analysis group. A partially received block is marked incomplete.
     */
    fun stopOnDisconnect() {
        synchronized(lock) {
            if (!monitoring) return

            // A partial block after the discarded first block
            // must never be analyzed as valid ECG data.
            if (!discardFirstBlock && packetCount > 0) {
                completedSeconds++

                currentGroup.add(
                    FiftyHzSecondResult(
                        second = completedSeconds,
                        amplitude = null,
                        complete = false
                    )
                )

                _progress.postValue(completedSeconds)
            }

            // Publish any remaining results, even if the group
            // contains fewer than five seconds.
            if (currentGroup.isNotEmpty()) {
                val group = FiftyHzGroupResult(
                    startSecond = currentGroup.first().second,
                    endSecond = currentGroup.last().second,
                    seconds = currentGroup.toList()
                )

                allGroups.add(group)
                currentGroup.clear()

                _groups.postValue(allGroups.toList())
            }

            // Stop accepting packets.
            monitoring = false
            packetCount = 0
            expectedSerial = null
            rawSecondBuffer = ByteArray(RAW_SECOND_SIZE)
            currentBlockComplete = true

            _isMonitoring.postValue(false)
        }
    }

    fun clearResults() {
        synchronized(lock) {
            _progress.postValue(0)
            _groups.postValue(emptyList())
        }
    }


}
