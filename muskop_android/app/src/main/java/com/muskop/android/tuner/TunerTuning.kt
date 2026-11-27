package com.muskop.android.tuner

import com.muskop.session.DEFAULT_TUNER_TUNING_ID

internal data class TunerTuning(
    val id: String,
    val name: String,
    val strings: List<GuitarString>,
) {
    val notesLabel: String = strings.joinToString(" ") { it.note }
}

internal val TUNER_TUNINGS = listOf(
    TunerTuning(
        id = DEFAULT_TUNER_TUNING_ID,
        name = "Standard",
        strings = guitarStrings("E2", "A2", "D3", "G3", "B3", "E4"),
    ),
    TunerTuning(
        id = "drop-d",
        name = "Drop D",
        strings = guitarStrings("D2", "A2", "D3", "G3", "B3", "E4"),
    ),
    TunerTuning(
        id = "half-step-down",
        name = "Half step down",
        strings = guitarStrings("E♭2", "A♭2", "D♭3", "G♭3", "B♭3", "E♭4"),
    ),
    TunerTuning(
        id = "d-standard",
        name = "D standard",
        strings = guitarStrings("D2", "G2", "C3", "F3", "A3", "D4"),
    ),
    TunerTuning(
        id = "open-g",
        name = "Open G",
        strings = guitarStrings("D2", "G2", "D3", "G3", "B3", "D4"),
    ),
    TunerTuning(
        id = "open-d",
        name = "Open D",
        strings = guitarStrings("D2", "A2", "D3", "F♯3", "A3", "D4"),
    ),
)

internal fun tunerTuning(id: String): TunerTuning =
    TUNER_TUNINGS.firstOrNull { it.id == id } ?: TUNER_TUNINGS.first()

private fun guitarStrings(vararg pitches: String): List<GuitarString> = pitches.mapIndexed { index, pitch ->
    val octave = pitch.last().digitToInt()
    val note = pitch.dropLast(1)
    GuitarString(
        label = (6 - index).toString(),
        note = note,
        octave = octave,
        midi = midi(note, octave),
    )
}

private fun midi(note: String, octave: Int): Int {
    val pitchClass = when (note) {
        "C" -> 0
        "C♯", "D♭" -> 1
        "D" -> 2
        "D♯", "E♭" -> 3
        "E" -> 4
        "F" -> 5
        "F♯", "G♭" -> 6
        "G" -> 7
        "G♯", "A♭" -> 8
        "A" -> 9
        "A♯", "B♭" -> 10
        "B" -> 11
        else -> error("Unsupported tuning note $note")
    }
    return (octave + 1) * 12 + pitchClass
}
