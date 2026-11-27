package com.muskop.android.tuner

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class TunerTuningTest {
    @Test fun `resource tuning infers conventional guitar octaves`() {
        val tuning = resourceTunerTuning("Drop D song", listOf("D", "A", "D", "G", "B", "E"))

        assertEquals("From Drop D song", tuning?.name)
        assertEquals(listOf(38, 45, 50, 55, 59, 64), tuning?.strings?.map { it.midi })
        assertEquals(listOf("6", "5", "4", "3", "2", "1"), tuning?.strings?.map { it.label })
    }

    @Test fun `resource tuning accepts explicit octaves and ascii accidentals`() {
        val tuning = resourceTunerTuning("Eb", listOf("Eb2", "Ab2", "Db3", "Gb3", "Bb3", "Eb4"))

        assertEquals(listOf("E♭", "A♭", "D♭", "G♭", "B♭", "E♭"), tuning?.strings?.map { it.note })
        assertEquals(listOf(39, 44, 49, 54, 58, 63), tuning?.strings?.map { it.midi })
    }

    @Test fun `unsupported resource tunings do not open a misleading tuner`() {
        assertNull(resourceTunerTuning("Ukulele", listOf("G", "C", "E", "A")))
        assertNull(resourceTunerTuning("Broken", listOf("E2", "A", "D3", "G3", "B3", "E4")))
        assertNull(resourceTunerTuning("Broken", listOf("E", "A", "D", "G", "H", "E")))
    }
}
