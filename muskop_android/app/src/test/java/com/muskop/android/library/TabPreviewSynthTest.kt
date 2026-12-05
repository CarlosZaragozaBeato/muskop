package com.muskop.android.library

import com.muskop.session.TabPlaybackNote
import com.muskop.session.TabPlaybackPlan
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.test.assertEquals

class TabPreviewSynthTest {
    @Test fun `render creates a plucked signal at the scheduled position`() {
        val rendered = TabPreviewSynth.render(plan(
            duration = 1.0,
            notes = listOf(TabPlaybackNote(0.25, 0.25, 110.0, string = 5, fret = 0)),
        ))
        assertNotNull(rendered)
        val start = (0.25 * rendered.sampleRate).toInt()
        assertTrue(rendered.samples.take(start).all { it == 0.toShort() })
        assertTrue(rendered.samples.drop(start).take(rendered.sampleRate / 4).any { it != 0.toShort() })
        assertFalse(rendered.truncated)
    }

    @Test fun `render mixes simultaneous notes without clipping`() {
        val rendered = TabPreviewSynth.render(plan(
            duration = 0.5,
            notes = listOf(
                TabPlaybackNote(0.0, 0.25, 82.4069, 6, 0),
                TabPlaybackNote(0.0, 0.25, 329.6276, 1, 0),
            ),
        ))
        assertNotNull(rendered)
        assertTrue(rendered.samples.any { it != 0.toShort() })
        assertTrue(rendered.samples.all { it.toInt() in Short.MIN_VALUE..Short.MAX_VALUE })
    }

    @Test fun `render can be cancelled before allocating output`() {
        assertNull(TabPreviewSynth.render(plan(1.0, emptyList())) { true })
    }

    @Test fun `wav writer creates a valid mono pcm container`() {
        val file = kotlin.io.path.createTempFile("muskop-preview-", ".wav").toFile()
        try {
            writePcmWav(file, RenderedTabAudio(shortArrayOf(0, 32767, -32768), 24_000, 0.1, false))
            val bytes = file.readBytes()

            assertEquals("RIFF", bytes.copyOfRange(0, 4).toString(Charsets.US_ASCII))
            assertEquals("WAVE", bytes.copyOfRange(8, 12).toString(Charsets.US_ASCII))
            assertEquals("data", bytes.copyOfRange(36, 40).toString(Charsets.US_ASCII))
            assertEquals(50, bytes.size)
            assertEquals(listOf(0, 0, 255, 127, 0, 128), bytes.takeLast(6).map { it.toInt() and 0xff })
        } finally {
            file.delete()
        }
    }

    @Test fun `preview position resolves the active measure and clamps completion`() {
        val wholeSection = plan(duration = 16.0, notes = emptyList())

        assertEquals(0, activeMeasureIndex(wholeSection, 0.0, 4))
        assertEquals(1, activeMeasureIndex(wholeSection, 4.1, 4))
        assertEquals(3, activeMeasureIndex(wholeSection, 16.0, 4))
        assertNull(activeMeasureIndex(wholeSection, 1.0, 0))

        val oneMeasure = wholeSection.copy(measureIndex = 2, durationSeconds = 4.0)
        assertEquals(2, activeMeasureIndex(oneMeasure, 0.0, 4))
    }

    @Test fun `playback from a measure trims earlier notes and follows the original measure numbers`() {
        val original = plan(16.0, listOf(
            TabPlaybackNote(0.0, 1.0, 110.0, 5, 0),
            TabPlaybackNote(8.0, 1.0, 120.0, 5, 2),
            TabPlaybackNote(12.0, 1.0, 130.0, 5, 4),
        ))
        val tail = assertNotNull(original.fromMeasure(2, 4))
        assertEquals(8.0, tail.durationSeconds)
        assertEquals(listOf(0.0, 4.0), tail.notes.map { it.startSeconds })
        assertEquals(2, activeMeasureIndex(tail, 0.0, 4, 2))
        assertEquals(3, activeMeasureIndex(tail, 5.0, 4, 2))
        assertNull(original.fromMeasure(4, 4))
    }

    private fun plan(duration: Double, notes: List<TabPlaybackNote>) = TabPlaybackPlan(
        sectionIndex = 0,
        measureIndex = null,
        bpm = 80,
        durationSeconds = duration,
        notes = notes,
    )
}
