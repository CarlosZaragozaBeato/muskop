package com.muskop.android.library

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.width
import androidx.compose.ui.unit.dp
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.Modifier
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive

@Composable
fun TabMeasureGrid(
    measure: JsonObject,
    onToggle: (Double, Int, Int?) -> Unit,
    onRhythm: (Double) -> Unit,
) {
    val events = measure["events"] as? JsonArray ?: JsonArray(emptyList())
    Row {
        Column {
            Box(Modifier.width(24.dp).height(20.dp))
            Box(Modifier.width(24.dp).height(40.dp), contentAlignment = Alignment.CenterStart) {
                Text("R", style = MaterialTheme.typography.labelSmall)
            }
            (1..6).forEach { string ->
                Box(Modifier.width(24.dp).height(48.dp), contentAlignment = Alignment.CenterStart) {
                    Text("$string", style = MaterialTheme.typography.labelMedium)
                }
            }
        }
        Column(Modifier.horizontalScroll(rememberScrollState())) {
            Row(Modifier.height(20.dp)) {
                (0..15).forEach { slot ->
                    Text(if (slot % 4 == 0) "${slot / 4 + 1}" else "·", modifier = Modifier.width(48.dp), style = MaterialTheme.typography.labelSmall)
                }
            }
            Row(Modifier.height(40.dp)) {
                (0..15).forEach { slot ->
                    val beat = 1.0 + slot / 4.0
                    val event = events.eventAt(beat)
                    val hasNotes = ((event?.get("notes") as? JsonArray)?.isNotEmpty() == true)
                    val duration = event?.get("duration")?.jsonPrimitive?.contentOrNull.durationLabel()
                    TextButton(
                        onClick = { onRhythm(beat) },
                        modifier = Modifier.width(48.dp),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp),
                    ) {
                        Text(if (event == null) "+R" else if (hasNotes) duration else "R$duration")
                    }
                }
            }
            (1..6).forEach { string ->
                Row {
                (0..15).forEach { slot ->
                    val beat = 1.0 + slot / 4.0
                    val fret = events.eventAt(beat)?.let { event ->
                        (event["notes"] as? JsonArray)?.firstOrNull { note ->
                                (note as? JsonObject)?.get("string")?.jsonPrimitive?.intOrNull == string
                        }?.let { (it as? JsonObject)?.get("fret")?.jsonPrimitive?.intOrNull }
                    }
                    TextButton(onClick = { onToggle(beat, string, fret) }, modifier = Modifier.width(48.dp), contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)) { Text(fret?.toString() ?: "·") }
                }
            }
            }
        }
    }
}

private fun JsonArray.eventAt(beat: Double): JsonObject? = firstOrNull { event ->
    (event as? JsonObject)?.get("beat")?.jsonPrimitive?.doubleOrNull == beat
} as? JsonObject

private fun String?.durationLabel(): String = when (this) {
    "whole" -> "1"
    "half" -> "1/2"
    "eighth" -> "1/8"
    "sixteenth" -> "1/16"
    else -> "1/4"
}
