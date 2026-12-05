package com.muskop.android.tuner

import com.muskop.session.SUPPORTED_TUNER_TUNING_IDS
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
        assertNull(detector.detect(sine(110.0, amplitude = 50), SIZE))
    }

    @Test fun `quiet guitar sustain still produces a pitch`() {
        val estimate = PitchDetector(SAMPLE_RATE).detect(sine(110.0, amplitude = 180), SIZE)
        assertNotNull(estimate)
        assertTrue(abs(estimate.frequencyHz - 110.0) < 0.7)
    }

    @Test fun `tracker holds briefly then expires a missing signal`() {
        val tracker = PitchSignalTracker(holdDurationNanos = 1_000L)
        val estimate = PitchEstimate(110.0, confidence = 0.9, amplitude = 0.1)
        assertTrue(tracker.update(estimate, nowNanos = 10_000L) is TunerSignal.Detected)
        assertTrue(tracker.update(null, nowNanos = 10_500L) is TunerSignal.Fading)
        assertTrue(tracker.update(null, nowNanos = 11_001L) is TunerSignal.Weak)
    }

    @Test fun `frequency maps to note cents and standard string`() {
        val pitch = tunerPitch(440.0)
        assertEquals("A", pitch.note)
        assertEquals(4, pitch.octave)
        assertTrue(abs(pitch.cents) < 0.01)
        assertNull(pitch.targetString)

        val lowE = tunerPitch(82.4069)
        assertEquals("E", lowE.note)
        assertEquals("6", lowE.targetString?.label)
        assertEquals("In tune", tuningInstruction(lowE.cents))
    }

    @Test fun `selected alternative tuning maps its open strings`() {
        val dropD = tunerTuning("drop-d")
        val lowD = tunerPitch(73.4162, dropD.strings)

        assertEquals("D", lowD.note)
        assertEquals("6", lowD.targetString?.label)
        assertNull(tunerPitch(82.4069, dropD.strings).targetString)
    }

    @Test fun `all tuning presets define six ordered guitar strings`() {
        assertEquals(6, TUNER_TUNINGS.size)
        assertEquals(SUPPORTED_TUNER_TUNING_IDS, TUNER_TUNINGS.map(TunerTuning::id).toSet())
        TUNER_TUNINGS.forEach { tuning ->
            assertEquals(listOf("6", "5", "4", "3", "2", "1"), tuning.strings.map { it.label })
            assertEquals(6, tuning.strings.size)
        }
        assertEquals("standard", tunerTuning("missing").id)
    }

    private fun sine(frequency: Double, amplitude: Int = 12_000): ShortArray = ShortArray(SIZE) { index ->
        (sin(2.0 * PI * frequency * index / SAMPLE_RATE) * amplitude).toInt().toShort()
    }

    private companion object {
        const val SAMPLE_RATE = 44_100
        const val SIZE = 4096
    }
}
