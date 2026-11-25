package com.muskop.session

import java.util.Locale
import kotlin.math.floor
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull

/** Read projection only; the document remains untouched, including unsupported finger values. */
data class TabDisplayNote(
    val beat: Double,
    val string: Int,
    val fret: Int,
    val finger: String?,
    val duration: String? = null,
    val technique: String? = null,
) {
    val pima: String? get() = finger?.trim()?.lowercase(Locale.ROOT)?.takeIf { it in setOf("p", "i", "m", "a") }
    val techniqueKind: TabTechniqueKind? get() = technique.tabTechniqueKind()
}

enum class TabRhythmKind { WHOLE, HALF, QUARTER, EIGHTH, SIXTEENTH }

enum class TabTechniqueKind { HAMMER, PULL, SLIDE, BEND, VIBRATO, PALM_MUTE, HARMONIC }

data class TabRhythmMarker(val beat: Double, val duration: String?, val rest: Boolean) {
    val kind: TabRhythmKind? get() = duration.tabRhythmKind()
}

data class TabTechniqueLink(
    val from: TabDisplayNote,
    val to: TabDisplayNote,
    val kind: TabTechniqueKind,
)

fun String?.tabRhythmKind(): TabRhythmKind? = when (this?.trim()?.lowercase(Locale.ROOT)) {
    "whole" -> TabRhythmKind.WHOLE
    "half" -> TabRhythmKind.HALF
    "quarter" -> TabRhythmKind.QUARTER
    "eighth" -> TabRhythmKind.EIGHTH
    "sixteenth" -> TabRhythmKind.SIXTEENTH
    else -> null
}

fun String?.tabTechniqueKind(): TabTechniqueKind? = when (this?.trim()?.lowercase(Locale.ROOT)) {
    "hammer", "hammeron", "hammer-on" -> TabTechniqueKind.HAMMER
    "pull", "pulloff", "pull-off" -> TabTechniqueKind.PULL
    "slide" -> TabTechniqueKind.SLIDE
    "bend" -> TabTechniqueKind.BEND
    "vibrato" -> TabTechniqueKind.VIBRATO
    "palmmute", "palm-mute" -> TabTechniqueKind.PALM_MUTE
    "harmonic" -> TabTechniqueKind.HARMONIC
    else -> null
}

/** Connect destination-marked legato/slide notes to the preceding note on that string. */
fun tabTechniqueLinks(notes: List<TabDisplayNote>): List<TabTechniqueLink> {
    val previousByString = mutableMapOf<Int, TabDisplayNote>()
    return buildList {
        notes.groupBy { it.beat }.toSortedMap().values.forEach { simultaneous ->
            simultaneous.forEach { note ->
                val kind = note.techniqueKind
                val previous = previousByString[note.string]
                if (previous != null && kind in CONNECTION_TECHNIQUES) {
                    add(TabTechniqueLink(previous, note, kind!!))
                }
            }
            simultaneous.forEach { note -> previousByString[note.string] = note }
        }
    }
}

private val CONNECTION_TECHNIQUES = setOf(
    TabTechniqueKind.HAMMER,
    TabTechniqueKind.PULL,
    TabTechniqueKind.SLIDE,
)

fun tabRhythmMarkers(measure: JsonObject): List<TabRhythmMarker> = (measure["events"] as? JsonArray)
    .orEmpty().mapNotNull { item ->
        val event = item as? JsonObject ?: return@mapNotNull null
        val beat = (event["beat"] as? JsonPrimitive)?.doubleOrNull?.takeIf { it.isFinite() }
            ?: return@mapNotNull null
        val notes = event["notes"] as? JsonArray
        TabRhythmMarker(
            beat = beat,
            duration = (event["duration"] as? JsonPrimitive)?.contentOrNull,
            rest = notes == null || notes.isEmpty(),
        )
    }

fun tabDisplayNotes(measure: JsonObject): List<TabDisplayNote> = (measure["events"] as? JsonArray)
    .orEmpty().flatMap { item ->
        val event = item as? JsonObject ?: return@flatMap emptyList()
        val beat = (event["beat"] as? JsonPrimitive)?.doubleOrNull?.takeIf { it.isFinite() }
            ?: return@flatMap emptyList()
        val duration = (event["duration"] as? JsonPrimitive)?.contentOrNull
        (event["notes"] as? JsonArray).orEmpty().mapNotNull { noteItem ->
            val note = noteItem as? JsonObject ?: return@mapNotNull null
            val string = (note["string"] as? JsonPrimitive)?.intOrNull ?: return@mapNotNull null
            val fret = (note["fret"] as? JsonPrimitive)?.intOrNull ?: return@mapNotNull null
            TabDisplayNote(
                beat = beat,
                string = string,
                fret = fret,
                finger = (note["finger"] as? JsonPrimitive)?.contentOrNull,
                duration = duration,
                technique = (note["technique"] as? JsonPrimitive)?.contentOrNull,
            )
        }
    }

data class TabReadingColumn(val beat: Double, val xDp: Float, val notes: List<TabDisplayNote>)

data class TabReadingRow(
    val widthDp: Float,
    val startBeat: Double,
    val endBeat: Double,
    val startXDp: Float,
    val endXDp: Float,
    val columns: List<TabReadingColumn>,
) {
    /** Interpolate pulse guides through the same spacing as notes, including expanded dense attacks. */
    fun xAt(beat: Double): Float {
        val anchors = (listOf(startBeat to startXDp) + columns.map { it.beat to it.xDp } + (endBeat to endXDp))
            .distinctBy { it.first }
        val bounded = beat.coerceIn(startBeat, endBeat)
        val pair = anchors.zipWithNext().firstOrNull { (a, b) -> bounded in a.first..b.first }
            ?: return endXDp
        val (a, b) = pair
        return a.second + ((bounded - a.first) / (b.first - a.first)).toFloat() * (b.second - a.second)
    }
}

/** Paginate complete attacks, keeping simultaneous notes together and a minimum horizontal gap. */
fun tabReadingRows(
    notes: List<TabDisplayNote>, measureBeats: Double, stringCount: Int,
    availableWidthDp: Float, scale: Float,
): List<TabReadingRow> {
    require(measureBeats.isFinite() && measureBeats > 0 && scale.isFinite() && scale > 0)
    val groups = notes.filter { it.string in 1..stringCount && it.beat >= 1 && it.beat < 1 + measureBeats }
        .groupBy { it.beat }.toSortedMap().entries.toList()
    val fretWidth = (groups.flatMap { it.value }.maxOfOrNull { it.fret.toString().length } ?: 2) * 10f + 6f
    val left = maxOf(40f, fretWidth / 2f + 24f) * scale
    val rightPadding = maxOf(20f, fretWidth / 2f + 4f) * scale
    val gap = maxOf(40f, fretWidth + 8f) * scale
    // Extreme zoom/font size may require scrolling a single row; never shrink annotations to fit.
    val available = availableWidthDp.coerceAtLeast(left + rightPadding + 44f * scale)
    val capacity = (floor((available - left - rightPadding) / gap).toInt() + 1).coerceAtLeast(1)
    val chunks = groups.chunked(capacity).ifEmpty { listOf(emptyList()) }
    return chunks.mapIndexed { index, chunk ->
        val start = if (index == 0) 1.0 else chunk.first().key
        val end = chunks.getOrNull(index + 1)?.first()?.key ?: (1.0 + measureBeats)
        val width = maxOf(240f * scale, left + rightPadding + (chunk.size - 1).coerceAtLeast(0) * gap).coerceAtMost(available)
        val right = width - rightPadding
        val extra = (right - left - (chunk.size - 1).coerceAtLeast(0) * gap).coerceAtLeast(0f)
        val columns = chunk.mapIndexed { columnIndex, entry ->
            val x = left + columnIndex * gap + ((entry.key - start) / (end - start)).toFloat() * extra
            TabReadingColumn(entry.key, x, entry.value)
        }
        TabReadingRow(width, start, end, left, right, columns)
    }
}
