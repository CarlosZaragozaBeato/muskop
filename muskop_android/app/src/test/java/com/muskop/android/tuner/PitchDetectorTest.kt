package com.muskop.android.tuner

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PitchDetectorTest {
    @Test fun `detects low and high standard guitar strings`() {
        listOf(82.41, 110.0, 329.63).forEach { expected ->
            val estimate = PitchDetector(SAMPLE_RATE).detect(sine(expected), SIZE)
            assertNotNull(estimate)
            assertTrue(abs(estimate.frequencyHz - expected) < 0.7,
                "Expected $expected Hz but detected ${estimate.frequencyHz}")
            assertTrue(estimate.confidence > 0.8)
        }
    }

    @Test fun `silence and very weak input do not produce a pitch`() {
        val detector = PitchDetector(SAMPLE_RATE)
        assertNull(detector.detect(ShortArray(SIZE), SIZE))
        assertNull(detector.detect(sine(110.0, amplitude = 100), SIZE))
    }

    @Test fun `frequency maps to note cents and standard string`() {
        val pitch = tunerPitch(440.0)
        assertEquals("A", pitch.note)
        assertEquals(4, pitch.octave)
        assertTrue(abs(pitch.cents) < 0.01)
        assertNull(pitch.standardString)

        val lowE = tunerPitch(82.4069)
        assertEquals("E", lowE.note)
        assertEquals("6", lowE.standardString?.label)
        assertEquals("In tune", tuningInstruction(lowE.cents))
    }

    private fun sine(frequency: Double, amplitude: Int = 12_000): ShortArray = ShortArray(SIZE) { index ->
        (sin(2.0 * PI * frequency * index / SAMPLE_RATE) * amplitude).toInt().toShort()
    }

    private companion object {
        const val SAMPLE_RATE = 44_100
        const val SIZE = 4096
    }
}
