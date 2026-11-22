package com.muskop.android.progress

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.muskop.session.AssessmentConfidence
import com.muskop.session.MusicalAssessmentInput
import com.muskop.session.MusicalProfileArea
import com.muskop.session.SessionDocument
import com.muskop.session.musicalMetadata
import com.muskop.session.musicalProfileAreas
import com.muskop.session.practiceEntries
import com.muskop.session.resources
import kotlin.math.roundToInt

@Composable
internal fun MusicalProfileSection(
    session: SessionDocument,
    onSaveAssessment: (MusicalAssessmentInput) -> Unit,
) {
    val areas = remember(session) { buildAreaViews(session) }
    val assessed = areas.filter { it.profile?.currentAssessment != null }
    val manualAverage = assessed.mapNotNull { it.profile?.currentAssessment?.score }.average()
        .takeUnless(Double::isNaN)?.roundToInt()
    var editing by remember { mutableStateOf<AreaView?>(null) }

    editing?.let { area ->
        AssessmentDialog(
            area = area,
            onDismiss = { editing = null },
            onSave = {
                onSaveAssessment(it)
                editing = null
            },
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            SectionTitle("Musical profile")
            Text(
                "Self-assessment and practice evidence are kept separate.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (manualAverage != null) {
                Text(
                    "Self-assessed overview · $manualAverage / 100 across ${assessed.size} areas",
                    style = MaterialTheme.typography.titleMedium,
                )
            } else {
                Text(
                    "Assess an area to create your first technical baseline.",
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
        areas.forEach { area ->
            MusicalAreaCard(area = area, onAssess = { editing = area })
        }
    }
}

@Composable
private fun MusicalAreaCard(area: AreaView, onAssess: () -> Unit) {
    val assessment = area.profile?.currentAssessment
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(area.label, style = MaterialTheme.typography.titleMedium)
                    Text(
                        assessment?.let { "Self-assessed · ${it.score} / 100 · ${it.confidence.label}" }
                            ?: "Not assessed",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                TextButton(onClick = onAssess) { Text(if (assessment == null) "Assess" else "Update") }
            }
            assessment?.let {
                LinearProgressIndicator(
                    progress = { it.score / 100f },
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.outlineVariant,
                )
                val previous = area.profile?.assessments?.dropLast(1)?.lastOrNull()
                if (previous != null) {
                    val delta = it.score - previous.score
                    Text(
                        "Last change · ${if (delta > 0) "+" else ""}$delta points",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                it.note?.let { note -> Text(note, style = MaterialTheme.typography.bodyMedium) }
            }
            Text(
                area.evidence.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            area.evidence.averageDifficulty?.let {
                Text(
                    "Material difficulty · $it / 5 (not your level)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun AssessmentDialog(
    area: AreaView,
    onDismiss: () -> Unit,
    onSave: (MusicalAssessmentInput) -> Unit,
) {
    var score by remember(area.id) {
        mutableFloatStateOf((area.profile?.currentAssessment?.score ?: 50).toFloat())
    }
    var confidence by remember(area.id) {
        mutableStateOf(area.profile?.currentAssessment?.confidence ?: AssessmentConfidence.MEDIUM)
    }
    var note by remember(area.id) { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(area.label) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Your current level · ${score.roundToInt()} / 100", style = MaterialTheme.typography.titleMedium)
                Slider(value = score, onValueChange = { score = it }, valueRange = 0f..100f, steps = 99)
                Text("How confident are you in this assessment?")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AssessmentConfidence.entries.forEach { value ->
                        FilterChip(
                            selected = confidence == value,
                            onClick = { confidence = value },
                            label = { Text(value.label) },
                        )
                    }
                }
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Evidence or observation") },
                    placeholder = { Text("Example: clean at 80 BPM") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2,
                )
                Text(
                    "Practice time will remain evidence and will not change this score automatically.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                onSave(MusicalAssessmentInput(
                    areaId = area.id,
                    areaLabel = area.label,
                    conceptIds = area.conceptIds,
                    score = score.roundToInt(),
                    confidence = confidence,
                    note = note,
                ))
            }) { Text("Save assessment") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

private data class AreaDefinition(
    val id: String,
    val label: String,
    val namespaces: Set<String>,
    val skills: Set<String>,
)

private data class AreaEvidence(
    val seconds: Int,
    val activeDays: Int,
    val practicedResources: Int,
    val averageDifficulty: Int?,
    val lastDate: String?,
) {
    val description: String get() = if (seconds <= 0) {
        "No attributed practice evidence yet."
    } else {
        val time = if (seconds < 3600) "${seconds / 60} min" else "${seconds / 3600} h ${(seconds % 3600) / 60} min"
        "$time · $activeDays active days · $practicedResources resources${lastDate?.let { " · Last $it" }.orEmpty()}"
    }
}

private data class AreaView(
    val id: String,
    val label: String,
    val conceptIds: List<String>,
    val profile: MusicalProfileArea?,
    val evidence: AreaEvidence,
)

private fun buildAreaViews(session: SessionDocument): List<AreaView> {
    val saved = session.musicalProfileAreas().associateBy(MusicalProfileArea::id)
    val definitions = (DEFAULT_AREAS + saved.values.filter { it.id !in DEFAULT_AREAS.map(AreaDefinition::id) }.map {
        AreaDefinition(it.id, it.label, emptySet(), emptySet())
    }).distinctBy(AreaDefinition::id)
    val resources = session.resources()
    val areaConcepts = definitions.associate { definition ->
        definition.id to resources.flatMap { it.musicalMetadata()?.concepts.orEmpty() }
            .filter { it.id.substringBefore(':') in definition.namespaces || it.id in saved[definition.id]?.conceptIds.orEmpty() }
            .map { it.id }.distinct()
    }
    val resourceAreas = resources.associate { resource ->
        val concepts = resource.musicalMetadata()?.concepts.orEmpty().map { it.id }.toSet()
        resource.id to definitions.filter { definition ->
            concepts.any { it.substringBefore(':') in definition.namespaces } ||
                concepts.any { it in saved[definition.id]?.conceptIds.orEmpty() } ||
                (definition.id == "area:repertoire" && resource.musicalMetadata()?.role == "song")
        }.map { it.id }.toSet()
    }
    val resourceDifficulty = resources.associate { it.id to it.musicalMetadata()?.difficulty?.level }
    val seconds = definitions.associate { it.id to 0 }.toMutableMap()
    val days = definitions.associate { it.id to mutableSetOf<String>() }
    val practicedResources = definitions.associate { it.id to mutableSetOf<String>() }
    val lastDates = mutableMapOf<String, String>()

    session.practiceEntries().forEach { entry ->
        val resourceSeconds = mutableMapOf<String, Int>()
        entry.resourceSeconds.forEach { (resourceId, value) ->
            resourceAreas[resourceId].orEmpty().forEach { areaId ->
                resourceSeconds[areaId] = (resourceSeconds[areaId] ?: 0) + value
                practicedResources.getValue(areaId) += resourceId
            }
        }
        definitions.forEach { definition ->
            val skillSeconds = entry.skillMinutes.filterKeys { it in definition.skills }.values.sum() * 60
            val attributed = maxOf(resourceSeconds[definition.id] ?: 0, skillSeconds)
            if (attributed > 0) {
                seconds[definition.id] = seconds.getValue(definition.id) + attributed
                days.getValue(definition.id) += entry.date
                if (entry.date > (lastDates[definition.id] ?: "")) lastDates[definition.id] = entry.date
            }
        }
    }

    return definitions.map { definition ->
        val relevantDifficulties = resources.filter { definition.id in resourceAreas[it.id].orEmpty() }
            .mapNotNull { resourceDifficulty[it.id] }
        AreaView(
            id = definition.id,
            label = saved[definition.id]?.label ?: definition.label,
            conceptIds = (saved[definition.id]?.conceptIds.orEmpty() + areaConcepts.getValue(definition.id)).distinct(),
            profile = saved[definition.id],
            evidence = AreaEvidence(
                seconds = seconds.getValue(definition.id),
                activeDays = days.getValue(definition.id).size,
                practicedResources = practicedResources.getValue(definition.id).size,
                averageDifficulty = relevantDifficulties.takeIf { it.isNotEmpty() }?.average()?.roundToInt(),
                lastDate = lastDates[definition.id],
            ),
        )
    }
}

private val AssessmentConfidence.label: String get() = name.lowercase().replaceFirstChar { it.uppercase() }

private val DEFAULT_AREAS = listOf(
    AreaDefinition("area:chord-changes", "Chord changes", setOf("transition"), setOf("cambios-acordes")),
    AreaDefinition("area:rhythm", "Rhythm", emptySet(), setOf("ritmo")),
    AreaDefinition("area:arpeggios", "Arpeggios", setOf("arpeggio"), setOf("arpegios")),
    AreaDefinition("area:scales", "Scales", setOf("scale"), setOf("escalas")),
    AreaDefinition("area:patterns", "Patterns", setOf("pattern"), setOf("patrones")),
    AreaDefinition("area:harmony", "Harmony", setOf("chord", "progression"), setOf("armonia")),
    AreaDefinition("area:technique", "Technique", setOf("technique"), setOf("tecnica", "velocidad")),
    AreaDefinition("area:repertoire", "Repertoire", emptySet(), setOf("repertorio")),
)
