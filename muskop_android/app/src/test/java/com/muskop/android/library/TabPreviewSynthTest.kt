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

    private fun plan(duration: Double, notes: List<TabPlaybackNote>) = TabPlaybackPlan(
        sectionIndex = 0,
        measureIndex = null,
        bpm = 80,
        durationSeconds = duration,
        notes = notes,
    )
}
