//
//package com.carditek.kesar.noise
//import javax.inject.Inject
//import kotlin.math.PI
//import kotlin.math.cos
//import kotlin.math.roundToInt
//import kotlin.math.sqrt
//
//data class FiftyHzResult(
//    val lead1FrequencyHz: Double,
//    val lead1AmplitudeCounts: Double,
//    val lead2FrequencyHz: Double,
//    val lead2AmplitudeCounts: Double
//)
//
//class FiftyHzAnalyzer @Inject constructor() {
//
//    companion object {
//        private const val SAMPLE_RATE = 1000
//        private const val SAMPLE_COUNT = 1000
//        private const val BYTES_PER_SAMPLE = 24
//
//        // CH2 = Lead I, CH3 = Lead II
//        private const val LEAD1_OFFSET = 3
//        private const val LEAD2_OFFSET = 6
//
//        private const val TARGET_FREQUENCY = 50.0
//    }
//
//    fun analyzeRawSecond(rawData: ByteArray): FiftyHzResult? {
//
//        if (rawData.size != SAMPLE_COUNT * BYTES_PER_SAMPLE) {
//            return null
//        }
//
//        val lead1 = calculate50HzAmplitude(rawData, LEAD1_OFFSET)
//        val lead2 = calculate50HzAmplitude(rawData, LEAD2_OFFSET)
//
//        return FiftyHzResult(
//            lead1AmplitudeCounts = lead1,
//            lead2AmplitudeCounts = lead2
//        )
//    }
//
//    private fun calculate50HzAmplitude(
//        rawData: ByteArray,
//        channelOffset: Int
//    ): Double {
//
//        var sum = 0.0
//
//        for (i in 0 until SAMPLE_COUNT) {
//            val offset = i * BYTES_PER_SAMPLE + channelOffset
//            sum += read24(rawData, offset)
//        }
//
//        val mean = sum / SAMPLE_COUNT
//
//        val k = (
//                SAMPLE_COUNT * TARGET_FREQUENCY / SAMPLE_RATE
//                ).roundToInt()
//
//        val omega = 2.0 * PI * k / SAMPLE_COUNT
//        val coefficient = 2.0 * cos(omega)
//
//        var previous = 0.0
//        var previous2 = 0.0
//        var windowSum = 0.0
//
//        for (i in 0 until SAMPLE_COUNT) {
//
//            val offset = i * BYTES_PER_SAMPLE + channelOffset
//            val sample = read24(rawData, offset).toDouble()
//
//            val window = 0.5 * (
//                    1.0 - cos(2.0 * PI * i / (SAMPLE_COUNT - 1))
//                    )
//
//            windowSum += window
//
//            val input = (sample - mean) * window
//
//            val current =
//                input + coefficient * previous - previous2
//
//            previous2 = previous
//            previous = current
//        }
//
//        val power = (
//                previous * previous +
//                        previous2 * previous2 -
//                        coefficient * previous * previous2
//                ).coerceAtLeast(0.0)
//
//        return 2.0 * sqrt(power) / windowSum
//    }
//
//    private fun read24(
//        buffer: ByteArray,
//        offset: Int
//    ): Int {
//
//        var value =
//            (buffer[offset].toInt() and 0xFF) or
//                    ((buffer[offset + 1].toInt() and 0xFF) shl 8) or
//                    ((buffer[offset + 2].toInt() and 0xFF) shl 16)
//
//        if (value and 0x800000 != 0) {
//            value = value or -0x1000000
//        }
//
//        return value
//    }
//}



package com.carditek.kesar.noise

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sqrt
import javax.inject.Inject

data class FiftyHzResult(
    val lead1FrequencyHz: Double,
    val lead1AmplitudeCounts: Double,
    val lead2FrequencyHz: Double,
    val lead2AmplitudeCounts: Double
)

class FiftyHzAnalyzer @Inject constructor() {

    companion object {
        private const val SAMPLE_RATE = 1000
        private const val SAMPLE_COUNT = 1000
        private const val BYTES_PER_SAMPLE = 24

        // CH2 = Lead I, CH3 = Lead II
        private const val LEAD1_OFFSET = 3
        private const val LEAD2_OFFSET = 6

        private const val MIN_FREQUENCY = 48.0
        private const val MAX_FREQUENCY = 52.0
        private const val FREQUENCY_STEP = 0.5
    }

    private data class FrequencyResult(
        val frequencyHz: Double,
        val amplitudeCounts: Double
    )

    fun analyzeRawSecond(rawData: ByteArray): FiftyHzResult? {

        if (rawData.size != SAMPLE_COUNT * BYTES_PER_SAMPLE) {
            return null
        }

        val lead1 = findStrongestFrequency(rawData, LEAD1_OFFSET)
        val lead2 = findStrongestFrequency(rawData, LEAD2_OFFSET)

        return FiftyHzResult(
            lead1FrequencyHz = lead1.frequencyHz,
            lead1AmplitudeCounts = lead1.amplitudeCounts,
            lead2FrequencyHz = lead2.frequencyHz,
            lead2AmplitudeCounts = lead2.amplitudeCounts
        )
    }

    private fun findStrongestFrequency(
        rawData: ByteArray,
        channelOffset: Int
    ): FrequencyResult {

        var sum = 0.0

        for (i in 0 until SAMPLE_COUNT) {
            val offset = i * BYTES_PER_SAMPLE + channelOffset
            sum += read24(rawData, offset)
        }

        val mean = sum / SAMPLE_COUNT

        var strongestFrequency = MIN_FREQUENCY
        var strongestAmplitude = 0.0

        var frequency = MIN_FREQUENCY

        while (frequency <= MAX_FREQUENCY + 0.0001) {

            val amplitude = calculateAmplitude(
                rawData = rawData,
                channelOffset = channelOffset,
                mean = mean,
                frequency = frequency
            )

            if (amplitude > strongestAmplitude) {
                strongestAmplitude = amplitude
                strongestFrequency = frequency
            }

            frequency += FREQUENCY_STEP
        }

        return FrequencyResult(
            frequencyHz = strongestFrequency,
            amplitudeCounts = strongestAmplitude
        )
    }

    private fun calculateAmplitude(
        rawData: ByteArray,
        channelOffset: Int,
        mean: Double,
        frequency: Double
    ): Double {

        val k = SAMPLE_COUNT * frequency / SAMPLE_RATE
        val omega = 2.0 * PI * k / SAMPLE_COUNT
        val coefficient = 2.0 * cos(omega)

        var previous = 0.0
        var previous2 = 0.0
        var windowSum = 0.0

        for (i in 0 until SAMPLE_COUNT) {

            val offset = i * BYTES_PER_SAMPLE + channelOffset
            val sample = read24(rawData, offset).toDouble()

            val window = 0.5 * (
                    1.0 - cos(2.0 * PI * i / (SAMPLE_COUNT - 1))
                    )

            windowSum += window

            val input = (sample - mean) * window

            val current =
                input + coefficient * previous - previous2

            previous2 = previous
            previous = current
        }

        val power = (
                previous * previous +
                        previous2 * previous2 -
                        coefficient * previous * previous2
                ).coerceAtLeast(0.0)

        return 2.0 * sqrt(power) / windowSum
    }

    private fun read24(buffer: ByteArray, offset: Int): Int {

        var value =
            (buffer[offset].toInt() and 0xFF) or
                    ((buffer[offset + 1].toInt() and 0xFF) shl 8) or
                    ((buffer[offset + 2].toInt() and 0xFF) shl 16)

        if (value and 0x800000 != 0) {
            value = value or -0x1000000
        }

        return value
    }
}
