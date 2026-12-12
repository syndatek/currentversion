//
//package com.carditek.kesar.noise
//
//import org.junit.Assert.assertEquals
//import org.junit.Assert.assertNotNull
//import org.junit.Test
//import kotlin.math.PI
//import kotlin.math.roundToInt
//import kotlin.math.sin
//
//class FiftyHzAnalyzerTest {
//
//    companion object {
//        private const val SAMPLE_RATE = 1000
//        private const val SAMPLE_COUNT = 1000
//        private const val BYTES_PER_SAMPLE = 24
//
//        private const val LEAD1_OFFSET = 3
//        private const val LEAD2_OFFSET = 6
//    }
//
//    @Test
//    fun testNo50HzSignal() {
//
//        // All eight channels contain zero
//        val rawData = ByteArray(
//            SAMPLE_COUNT * BYTES_PER_SAMPLE
//        )
//
//        val analyzer = FiftyHzAnalyzer()
//        val result = analyzer.analyzeRawSecond(rawData)
//
//        assertNotNull(result)
//        result!!
//
//        assertEquals(0.0, result.lead1AmplitudeCounts, 0.1)
//        assertEquals(0.0, result.lead2AmplitudeCounts, 0.1)
//    }
//
//    @Test
//    fun testDcSignalOnly() {
//
//        val rawData = ByteArray(
//            SAMPLE_COUNT * BYTES_PER_SAMPLE
//        )
//
//        for (i in 0 until SAMPLE_COUNT) {
//
//            val base = i * BYTES_PER_SAMPLE
//
//            // Constant DC values, no 50 Hz sine wave
//            write24(rawData, base + LEAD1_OFFSET, 50000)
//            write24(rawData, base + LEAD2_OFFSET, 80000)
//        }
//
//        val analyzer = FiftyHzAnalyzer()
//        val result = analyzer.analyzeRawSecond(rawData)
//
//        assertNotNull(result)
//        result!!
//
//        assertEquals(0.0, result.lead1AmplitudeCounts, 1.0)
//        assertEquals(0.0, result.lead2AmplitudeCounts, 1.0)
//    }
//
//    @Test
//    fun test50HzSignalWithDcOffset() {
//
//        val rawData = ByteArray(
//            SAMPLE_COUNT * BYTES_PER_SAMPLE
//        )
//
//        val dcLead1 = 50000
//        val dcLead2 = 80000
//
//        val amplitudeLead1 = 100000
//        val amplitudeLead2 = 150000
//
//        for (i in 0 until SAMPLE_COUNT) {
//
//            val time = i.toDouble() / SAMPLE_RATE
//
//            val lead1 = dcLead1 + (
//                    amplitudeLead1 *
//                            kotlin.math.sin(2.0 * kotlin.math.PI * 50.0 * time)
//                    ).roundToInt()
//
//            val lead2 = dcLead2 + (
//                    amplitudeLead2 *
//                            kotlin.math.sin(2.0 * kotlin.math.PI * 50.0 * time)
//                    ).roundToInt()
//
//            val base = i * BYTES_PER_SAMPLE
//
//            write24(rawData, base + LEAD1_OFFSET, lead1)
//            write24(rawData, base + LEAD2_OFFSET, lead2)
//        }
//
//        val analyzer = FiftyHzAnalyzer()
//        val result = analyzer.analyzeRawSecond(rawData)
//
//        assertNotNull(result)
//        result!!
//
//        assertEquals(100000.0, result.lead1AmplitudeCounts, 2000.0)
//        assertEquals(150000.0, result.lead2AmplitudeCounts, 3000.0)
//    }
//
//
//    @Test
//    fun test50HzFrequencyTolerance() {
//
//        val testFrequencies = listOf(
//            48.0,
//            48.5,
//            49.0,
//            49.5,
//            50.0,
//            50.5,
//            51.0,
//            51.5,
//            52.0
//        )
//
//
//        for (frequency in testFrequencies) {
//
//            val rawData = ByteArray(
//                SAMPLE_COUNT * BYTES_PER_SAMPLE
//            )
//
//            val expectedAmplitude = 100000
//
//            for (i in 0 until SAMPLE_COUNT) {
//
//                val time = i.toDouble() / SAMPLE_RATE
//
//                val signal = (
//                        expectedAmplitude *
//                                kotlin.math.sin(
//                                    2.0 * kotlin.math.PI * frequency * time
//                                )
//                        ).roundToInt()
//
//                val base = i * BYTES_PER_SAMPLE
//
//                write24(
//                    rawData,
//                    base + LEAD1_OFFSET,
//                    signal
//                )
//
//                write24(
//                    rawData,
//                    base + LEAD2_OFFSET,
//                    signal
//                )
//            }
//
//            val analyzer = FiftyHzAnalyzer()
//            val result = analyzer.analyzeRawSecond(rawData)
//
//            assertNotNull("Null result at $frequency Hz", result)
//            result!!
//
//            println(
//                "Frequency: $frequency Hz | " +
//                        "Lead I: ${result.lead1AmplitudeCounts} | " +
//                        "Lead II: ${result.lead2AmplitudeCounts}"
//            )
//        }
//    }
//
//    @Test
//    fun test50HzAmplitudeOnLead1AndLead2() {
//
//        val rawData = ByteArray(
//            SAMPLE_COUNT * BYTES_PER_SAMPLE
//        )
//
//        val expectedLead1Amplitude = 100000
//        val expectedLead2Amplitude = 200000
//
//        for (i in 0 until SAMPLE_COUNT) {
//
//            val time = i.toDouble() / SAMPLE_RATE
//
//            val lead1Value = (
//                    expectedLead1Amplitude *
//                            sin(2.0 * PI * 50.0 * time)
//                    ).roundToInt()
//
//            val lead2Value = (
//                    expectedLead2Amplitude *
//                            sin(2.0 * PI * 50.0 * time)
//                    ).roundToInt()
//
//            val base = i * BYTES_PER_SAMPLE
//
//            write24(rawData, base + LEAD1_OFFSET, lead1Value)
//            write24(rawData, base + LEAD2_OFFSET, lead2Value)
//        }
//
//        val analyzer = FiftyHzAnalyzer()
//
//        val result = analyzer.analyzeRawSecond(rawData)
//
//        assertNotNull("Analyzer returned null", result)
//
//        result!!
//
//        assertEquals(
//            100000.0,
//            result.lead1AmplitudeCounts,
//            2000.0
//        )
//
//        assertEquals(
//            200000.0,
//            result.lead2AmplitudeCounts,
//            4000.0
//        )
//    }
//
//    private fun write24(
//        buffer: ByteArray,
//        offset: Int,
//        value: Int
//    ) {
//        buffer[offset] = (value and 0xFF).toByte()
//
//        buffer[offset + 1] =
//            ((value shr 8) and 0xFF).toByte()
//
//        buffer[offset + 2] =
//            ((value shr 16) and 0xFF).toByte()
//    }
//}




package com.carditek.kesar.noise

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import kotlin.math.PI
import kotlin.math.sin

class FiftyHzAnalyzerTest {

    companion object {
        private const val SAMPLE_COUNT = 1000
        private const val BYTES_PER_SAMPLE = 24
        private const val LEAD1_OFFSET = 3
        private const val LEAD2_OFFSET = 6
    }

    private val analyzer = FiftyHzAnalyzer()

    @Test
    fun testDetects50HzOnBothLeads() {
        val rawData = generateSignal(50.0, 100000.0)

        val result = analyzer.analyzeRawSecond(rawData)

        assertNotNull(result)
        assertEquals(50.0, result!!.lead1FrequencyHz, 0.001)
        assertEquals(50.0, result.lead2FrequencyHz, 0.001)
        assertEquals(100000.0, result.lead1AmplitudeCounts, 2000.0)
        assertEquals(100000.0, result.lead2AmplitudeCounts, 2000.0)
    }

    @Test
    fun testDetects49Hz() {
        val rawData = generateSignal(49.0, 100000.0)

        val result = analyzer.analyzeRawSecond(rawData)

        assertNotNull(result)
        assertEquals(49.0, result!!.lead1FrequencyHz, 0.001)
        assertEquals(49.0, result.lead2FrequencyHz, 0.001)
    }

    @Test
    fun testDetects51Hz() {
        val rawData = generateSignal(51.0, 100000.0)

        val result = analyzer.analyzeRawSecond(rawData)

        assertNotNull(result)
        assertEquals(51.0, result!!.lead1FrequencyHz, 0.001)
        assertEquals(51.0, result.lead2FrequencyHz, 0.001)
    }

    @Test
    fun testZeroSignal() {
        val rawData = ByteArray(SAMPLE_COUNT * BYTES_PER_SAMPLE)

        val result = analyzer.analyzeRawSecond(rawData)

        assertNotNull(result)
        assertEquals(0.0, result!!.lead1AmplitudeCounts, 0.001)
        assertEquals(0.0, result.lead2AmplitudeCounts, 0.001)
    }

    @Test
    fun testInvalidDataSize() {
        val result = analyzer.analyzeRawSecond(ByteArray(100))

        assertEquals(null, result)
    }

    private fun generateSignal(
        frequency: Double,
        amplitude: Double
    ): ByteArray {

        val rawData = ByteArray(SAMPLE_COUNT * BYTES_PER_SAMPLE)

        for (i in 0 until SAMPLE_COUNT) {

            val sample = (
                    amplitude * sin(
                        2.0 * PI * frequency * i / 1000.0
                    )
                    ).toInt()

            write24(rawData, i * BYTES_PER_SAMPLE + LEAD1_OFFSET, sample)
            write24(rawData, i * BYTES_PER_SAMPLE + LEAD2_OFFSET, sample)
        }

        return rawData
    }

    private fun write24(
        buffer: ByteArray,
        offset: Int,
        value: Int
    ) {
        buffer[offset] = (value and 0xFF).toByte()
        buffer[offset + 1] = ((value shr 8) and 0xFF).toByte()
        buffer[offset + 2] = ((value shr 16) and 0xFF).toByte()
    }
}
