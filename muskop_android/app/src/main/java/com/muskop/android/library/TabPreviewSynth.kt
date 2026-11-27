package com.muskop.android.library

import com.muskop.session.TabPlaybackPlan
import kotlin.math.abs
import kotlin.math.roundToInt

internal data class RenderedTabAudio(
    val samples: ShortArray,
    val sampleRate: Int,
    val sourceDurationSeconds: Double,
    val truncated: Boolean,
)

/** Small deterministic plucked-string synthesizer; no audio assets or network. */
internal object TabPreviewSynth {
    const val SAMPLE_RATE = 24_000
    const val MAX_PREVIEW_SECONDS = 120.0
    private const val RELEASE_SECONDS = 0.35

    fun render(plan: TabPlaybackPlan, cancelled: () -> Boolean = { false }): RenderedTabAudio? {
        if (cancelled()) return null
        val duration = plan.durationSeconds.coerceIn(0.1, MAX_PREVIEW_SECONDS)
        val sampleCount = (duration * SAMPLE_RATE).roundToInt().coerceAtLeast(1)
        val mix = FloatArray(sampleCount)
        plan.notes.forEachIndexed { noteIndex, note ->
            if (cancelled()) return null
            val start = (note.startSeconds * SAMPLE_RATE).roundToInt()
            if (start !in mix.indices) return@forEachIndexed
            val delayLength = (SAMPLE_RATE / note.frequencyHz).roundToInt().coerceAtLeast(2)
            val delay = FloatArray(delayLength)
            var random = (noteIndex + 1) * 1_103_515_245 + note.string * 12_345 + note.fret
            for (index in delay.indices) {
                random = random * 1_103_515_245 + 12_345
                delay[index] = (((random ushr 16) and 0x7fff) / 16_383.5f - 1f) * 0.32f
            }
            val soundingSamples = ((note.durationSeconds + RELEASE_SECONDS) * SAMPLE_RATE)
                .roundToInt().coerceAtLeast(delayLength).coerceAtMost(sampleCount - start)
            val releaseStart = (note.durationSeconds * SAMPLE_RATE).roundToInt().coerceAtMost(soundingSamples)
            var ringIndex = 0
            for (offset in 0 until soundingSamples) {
                if (offset and 0x0fff == 0 && cancelled()) return null
                val value = delay[ringIndex]
                val nextIndex = (ringIndex + 1) % delayLength
                delay[ringIndex] = (value + delay[nextIndex]) * 0.4985f
                ringIndex = nextIndex
                val envelope = if (offset < releaseStart) 1f else {
                    1f - (offset - releaseStart).toFloat() / (soundingSamples - releaseStart).coerceAtLeast(1)
                }
                mix[start + offset] += value * envelope
            }
        }
        val peak = mix.maxOfOrNull { abs(it) } ?: 0f
        val gain = if (peak > 0.92f) 0.92f / peak else 1f
        val pcm = ShortArray(sampleCount) { index ->
            (mix[index] * gain * Short.MAX_VALUE).roundToInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return RenderedTabAudio(
            samples = pcm,
            sampleRate = SAMPLE_RATE,
            sourceDurationSeconds = plan.durationSeconds,
            truncated = plan.durationSeconds > MAX_PREVIEW_SECONDS,
        )
    }
}
