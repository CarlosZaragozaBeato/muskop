package com.muskop.android.tuner

import kotlin.math.abs

/** Smooths accepted pitches and expires the last reading after a short sustain gap. */
internal class PitchSignalTracker(
    private val holdDurationNanos: Long = 1_200_000_000L,
    private val targetStrings: List<GuitarString> = STANDARD_TUNING,
) {
    private val recentFrequencies = ArrayDeque<Double>()
    private var lastDetectedAtNanos: Long? = null
    private var lastPitch: TunerPitch? = null

    fun update(estimate: PitchEstimate?, nowNanos: Long): TunerSignal {
        if (estimate != null) {
            val rawPitch = tunerPitch(estimate.frequencyHz, targetStrings)
            if (lastPitch?.let { abs(it.midi - rawPitch.midi) >= 2 } == true) {
                recentFrequencies.clear()
            }
            recentFrequencies.addLast(estimate.frequencyHz)
            if (recentFrequencies.size > SMOOTHING_WINDOW) recentFrequencies.removeFirst()
            val smoothedPitch = tunerPitch(medianFrequency(), targetStrings)
            lastPitch = smoothedPitch
            lastDetectedAtNanos = nowNanos
            return TunerSignal.Detected(smoothedPitch, estimate.confidence)
        }

        val pitch = lastPitch
        val detectedAt = lastDetectedAtNanos
        if (pitch != null && detectedAt != null && nowNanos - detectedAt <= holdDurationNanos) {
            return TunerSignal.Fading(pitch)
        }
        clear()
        return TunerSignal.Weak
    }

    fun clear() {
        recentFrequencies.clear()
        lastDetectedAtNanos = null
        lastPitch = null
    }

    private fun medianFrequency(): Double {
        val sorted = DoubleArray(recentFrequencies.size)
        recentFrequencies.forEachIndexed { index, frequency -> sorted[index] = frequency }
        sorted.sort()
        return sorted[sorted.size / 2]
    }

    private companion object {
        const val SMOOTHING_WINDOW = 5
    }
}
