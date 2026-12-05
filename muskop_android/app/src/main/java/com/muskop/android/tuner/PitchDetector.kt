package com.muskop.android.tuner

import kotlin.math.sqrt

internal data class PitchEstimate(
    val frequencyHz: Double,
    val confidence: Double,
    val amplitude: Double,
)

/** Reusable YIN-style detector for monophonic guitar input. */
internal class PitchDetector(
    private val sampleRate: Int,
    private val windowSize: Int = 4096,
) {
    private val centered = DoubleArray(windowSize)
    private val normalizedDifference = DoubleArray(windowSize / 2 + 1)

    fun detect(samples: ShortArray, count: Int): PitchEstimate? {
        val size = count.coerceAtMost(windowSize)
        if (size < 1024) return null
        var sum = 0.0
        for (index in 0 until size) sum += samples[index]
        val mean = sum / size
        var energy = 0.0
        for (index in 0 until size) {
            val value = samples[index] - mean
            centered[index] = value
            energy += value * value
        }
        val amplitude = sqrt(energy / size) / Short.MAX_VALUE
        if (amplitude < MIN_AMPLITUDE) return null

        val minTau = (sampleRate / MAX_FREQUENCY_HZ).toInt().coerceAtLeast(2)
        val maxTau = (sampleRate / MIN_FREQUENCY_HZ).toInt()
            .coerceAtMost(size / 2)
            .coerceAtMost(normalizedDifference.lastIndex - 1)
        if (minTau >= maxTau) return null
        val comparisonSize = size - maxTau
        var runningSum = 0.0
        normalizedDifference[0] = 1.0
        for (tau in 1..maxTau) {
            var difference = 0.0
            for (index in 0 until comparisonSize) {
                val delta = centered[index] - centered[index + tau]
                difference += delta * delta
            }
            runningSum += difference
            normalizedDifference[tau] = if (runningSum == 0.0) 1.0 else difference * tau / runningSum
        }

        var candidate = -1
        for (tau in minTau until maxTau) {
            if (normalizedDifference[tau] < YIN_THRESHOLD &&
                normalizedDifference[tau] <= normalizedDifference[tau + 1]
            ) {
                candidate = tau
                break
            }
        }
        if (candidate < 0) {
            candidate = (minTau..maxTau).minByOrNull { normalizedDifference[it] } ?: return null
        }
        val confidence = 1.0 - normalizedDifference[candidate]
        if (confidence < MIN_CONFIDENCE) return null

        val left = normalizedDifference[candidate - 1]
        val center = normalizedDifference[candidate]
        val right = normalizedDifference[candidate + 1]
        val denominator = left - 2.0 * center + right
        val refinedTau = if (denominator == 0.0) candidate.toDouble()
            else candidate + 0.5 * (left - right) / denominator
        val frequency = sampleRate / refinedTau
        if (frequency !in MIN_FREQUENCY_HZ..MAX_FREQUENCY_HZ) return null
        return PitchEstimate(frequency, confidence.coerceIn(0.0, 1.0), amplitude)
    }

    private companion object {
        const val MIN_FREQUENCY_HZ = 70.0
        const val MAX_FREQUENCY_HZ = 1200.0
        // Guitar sustain becomes quiet long before the string stops being useful.
        // Periodicity and the tracker timeout still protect this lower level from noise.
        const val MIN_AMPLITUDE = 0.0025
        const val MIN_CONFIDENCE = 0.55
        const val YIN_THRESHOLD = 0.20
    }
}
