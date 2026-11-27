package com.muskop.session

import java.util.Locale
import kotlin.math.abs
import kotlin.math.pow
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull

data class TabPlaybackNote(
    val startSeconds: Double,
    val durationSeconds: Double,
    val frequencyHz: Double,
    val string: Int,
    val fret: Int,
)

data class TabPlaybackPlan(
    val sectionIndex: Int,
    val measureIndex: Int?,
    val bpm: Int,
    val durationSeconds: Double,
    val notes: List<TabPlaybackNote>,
)

/** Build a read-only audio timeline for one TAB section or one of its measures. */
fun tabPlaybackPlan(
    resource: SessionResource,
    sectionIndex: Int,
    measureIndex: Int? = null,
): TabPlaybackPlan? {
    if (!resource.type.equals("TAB", ignoreCase = true)) return null
    val document = resource.content as? JsonObject ?: return null
    val sections = resource.tabSections()
    val section = sections.getOrNull(sectionIndex) ?: return null
    if (section.measures.isEmpty()) return null
    if (measureIndex != null && measureIndex !in section.measures.indices) return null
    val measureBeats = tabMeasureLength(document.textValue("timeSignature")) ?: return null
    val bpm = (section.bpm ?: document["baseBpm"]?.let { (it as? JsonPrimitive)?.intOrNull } ?: DEFAULT_BPM)
        .coerceIn(MIN_BPM, MAX_BPM)
    val secondsPerBeat = 60.0 / bpm
    val tuning = document.arrayText("tuning").ifEmpty { STANDARD_TUNING }
    val openStrings = inferOpenStringMidi(tuning)
    val selectedMeasures = measureIndex?.let { listOf(it to section.measures[it]) }
        ?: section.measures.mapIndexed { index, measure -> index to measure }
    val firstMeasure = measureIndex ?: 0
    val notes = selectedMeasures.flatMap { (sourceMeasureIndex, measure) ->
        val localMeasureIndex = sourceMeasureIndex - firstMeasure
        (measure["events"] as? JsonArray).orEmpty().flatMap { item ->
            val event = item as? JsonObject ?: return@flatMap emptyList()
            val beat = (event["beat"] as? JsonPrimitive)?.doubleOrNull
                ?.takeIf { it.isFinite() && it >= 1.0 && it < 1.0 + measureBeats }
                ?: return@flatMap emptyList()
            val durationBeats = event.textValue("duration").durationBeats()
            val startSeconds = (localMeasureIndex * measureBeats + beat - 1.0) * secondsPerBeat
            val durationSeconds = durationBeats * secondsPerBeat
            (event["notes"] as? JsonArray).orEmpty().mapNotNull { noteItem ->
                val note = noteItem as? JsonObject ?: return@mapNotNull null
                val string = (note["string"] as? JsonPrimitive)?.intOrNull ?: return@mapNotNull null
                val fret = (note["fret"] as? JsonPrimitive)?.intOrNull ?: return@mapNotNull null
                val openMidi = openStrings.getOrNull(openStrings.size - string) ?: return@mapNotNull null
                if (fret !in 0..36) return@mapNotNull null
                TabPlaybackNote(
                    startSeconds = startSeconds,
                    durationSeconds = durationSeconds,
                    frequencyHz = midiFrequency(openMidi + fret),
                    string = string,
                    fret = fret,
                )
            }
        }
    }.sortedBy(TabPlaybackNote::startSeconds)
    val measureCount = if (measureIndex == null) section.measures.size else 1
    return TabPlaybackPlan(
        sectionIndex = sectionIndex,
        measureIndex = measureIndex,
        bpm = bpm,
        durationSeconds = measureCount * measureBeats * secondsPerBeat,
        notes = notes,
    )
}

private fun inferOpenStringMidi(tuning: List<String>): List<Int?> = tuning.mapIndexed { index, value ->
    val parsed = PITCH_REGEX.matchEntire(value.trim()) ?: return@mapIndexed null
    val pitchClass = pitchClass(parsed.groupValues[1], parsed.groupValues[2]) ?: return@mapIndexed null
    parsed.groupValues[3].toIntOrNull()?.let { octave -> return@mapIndexed (octave + 1) * 12 + pitchClass }
    val expected = if (tuning.size == 6) STANDARD_OPEN_MIDI[index] else 40 + index * 5
    (-2..2).map { octaveShift -> expected + octaveShift * 12 }
        .map { candidate -> candidate + Math.floorMod(pitchClass - candidate, 12) }
        .minByOrNull { candidate -> abs(candidate - expected) }
}

private fun pitchClass(letter: String, accidental: String): Int? {
    val natural = when (letter.uppercase(Locale.ROOT)) {
        "C" -> 0; "D" -> 2; "E" -> 4; "F" -> 5; "G" -> 7; "A" -> 9; "B" -> 11
        else -> return null
    }
    return Math.floorMod(natural + when (accidental) { "#", "♯" -> 1; "b", "♭" -> -1; else -> 0 }, 12)
}

private fun String?.durationBeats(): Double = when (this?.trim()?.lowercase(Locale.ROOT)) {
    "whole" -> 4.0
    "half" -> 2.0
    "eighth" -> 0.5
    "sixteenth" -> 0.25
    else -> 1.0
}

private fun midiFrequency(midi: Int): Double = 440.0 * 2.0.pow((midi - 69) / 12.0)

private fun JsonObject.textValue(key: String): String? = (this[key] as? JsonPrimitive)?.contentOrNull

private fun JsonObject.arrayText(key: String): List<String> = (this[key] as? JsonArray).orEmpty()
    .mapNotNull { (it as? JsonPrimitive)?.contentOrNull }

private val PITCH_REGEX = Regex("^([A-Ga-g])([#b♯♭]?)(-?\\d+)?$")
private val STANDARD_TUNING = listOf("E", "A", "D", "G", "B", "E")
private val STANDARD_OPEN_MIDI = listOf(40, 45, 50, 55, 59, 64)
private const val DEFAULT_BPM = 80
private const val MIN_BPM = 20
private const val MAX_BPM = 300
