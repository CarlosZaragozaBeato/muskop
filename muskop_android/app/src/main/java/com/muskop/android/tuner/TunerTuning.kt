package com.muskop.android.tuner

import com.muskop.session.DEFAULT_TUNER_TUNING_ID
import com.muskop.session.SessionResource
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlin.math.abs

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

internal fun SessionResource.resourceTunerTuning(): TunerTuning? {
    if (!type.equals("TAB", ignoreCase = true)) return null
    val tuning = ((content as? JsonObject)?.get("tuning") as? JsonArray)
        ?.mapNotNull { (it as? JsonPrimitive)?.contentOrNull }
        ?: return null
    return resourceTunerTuning(title, tuning)
}

internal fun resourceTunerTuning(title: String, tuning: List<String>): TunerTuning? {
    if (tuning.size != 6) return null
    val parsed = tuning.map { parseTuningNote(it) ?: return null }
    val hasOctaves = parsed.map { it.octave != null }.distinct()
    if (hasOctaves.size != 1) return null
    val midis = if (parsed.first().octave != null) {
        parsed.map { note -> (note.octave!! + 1) * 12 + note.pitchClass }
    } else {
        val result = mutableListOf<Int>()
        val firstPitchClass = Math.floorMod(parsed.first().pitchClass, 12)
        val first = (0..6).map { octave -> (octave + 1) * 12 + firstPitchClass }
            .minBy { midi -> abs(midi - 40) }
        result += first
        parsed.drop(1).forEach { note ->
            val pitchClass = Math.floorMod(note.pitchClass, 12)
            val next = (0..7).map { octave -> (octave + 1) * 12 + pitchClass }
                .firstOrNull { midi -> midi > result.last() } ?: return null
            result += next
        }
        result
    }
    if (midis.any { it !in 24..88 }) return null
    val strings = parsed.zip(midis).mapIndexed { index, (note, midi) ->
        GuitarString(
            label = (6 - index).toString(),
            note = note.display,
            octave = midi / 12 - 1,
            midi = midi,
        )
    }
    return TunerTuning(
        id = "resource:${strings.joinToString("-") { it.midi.toString() }}",
        name = "From $title",
        strings = strings,
    )
}

private data class ParsedTuningNote(val display: String, val pitchClass: Int, val octave: Int?)

private fun parseTuningNote(raw: String): ParsedTuningNote? {
    val match = Regex("^([A-Ga-g])([#♯b♭]?)(-?\\d+)?$").matchEntire(raw.trim()) ?: return null
    val base = match.groupValues[1].uppercase()
    val accidental = match.groupValues[2]
    val displayAccidental = when (accidental) { "#", "♯" -> "♯"; "b", "♭" -> "♭"; else -> "" }
    val pitchClass = when (base) { "C" -> 0; "D" -> 2; "E" -> 4; "F" -> 5; "G" -> 7; "A" -> 9; "B" -> 11; else -> return null }
    val adjusted = when (displayAccidental) { "♯" -> pitchClass + 1; "♭" -> pitchClass - 1; else -> pitchClass }
    val octave = match.groupValues[3].takeIf(String::isNotEmpty)?.toIntOrNull()
    return ParsedTuningNote(base + displayAccidental, adjusted, octave)
}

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
