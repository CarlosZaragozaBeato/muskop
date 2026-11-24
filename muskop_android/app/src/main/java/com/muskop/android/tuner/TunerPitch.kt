package com.muskop.android.tuner

import kotlin.math.abs
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.roundToInt

internal data class TunerPitch(
    val frequencyHz: Double,
    val note: String,
    val octave: Int,
    val midi: Int,
    val cents: Double,
    val standardString: GuitarString?,
)

internal data class GuitarString(val label: String, val note: String, val octave: Int, val midi: Int)

internal val STANDARD_TUNING = listOf(
    GuitarString("6", "E", 2, 40),
    GuitarString("5", "A", 2, 45),
    GuitarString("4", "D", 3, 50),
    GuitarString("3", "G", 3, 55),
    GuitarString("2", "B", 3, 59),
    GuitarString("1", "E", 4, 64),
)

internal fun tunerPitch(frequencyHz: Double): TunerPitch {
    val exactMidi = 69.0 + 12.0 * log2(frequencyHz / 440.0)
    val midi = exactMidi.roundToInt()
    val note = NOTE_NAMES[Math.floorMod(midi, 12)]
    val octave = midi / 12 - 1
    val targetFrequency = 440.0 * 2.0.pow((midi - 69) / 12.0)
    val cents = 1200.0 * log2(frequencyHz / targetFrequency)
    return TunerPitch(
        frequencyHz = frequencyHz,
        note = note,
        octave = octave,
        midi = midi,
        cents = cents,
        standardString = STANDARD_TUNING.firstOrNull { it.midi == midi },
    )
}

internal fun tuningInstruction(cents: Double): String = when {
    abs(cents) <= 5.0 -> "In tune"
    cents < 0.0 -> "Tune up"
    else -> "Tune down"
}

private fun log2(value: Double): Double = ln(value) / ln(2.0)

private val NOTE_NAMES = listOf("C", "C♯", "D", "D♯", "E", "F", "F♯", "G", "G♯", "A", "A♯", "B")
