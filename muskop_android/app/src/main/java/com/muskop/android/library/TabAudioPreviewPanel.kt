package com.muskop.android.library

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.muskop.session.SessionResource
import com.muskop.session.TabSection
import com.muskop.session.TabPlaybackPlan
import com.muskop.session.tabDisplayNotes
import com.muskop.session.tabPlaybackPlan
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.coroutines.delay
import kotlin.math.floor

internal data class TabPreviewPosition(
    val sectionIndex: Int,
    val selectedMeasureIndex: Int?,
    val activeMeasureIndex: Int?,
    val playing: Boolean,
)

@Composable
internal fun TabAudioPreviewPanel(
    resource: SessionResource,
    sections: List<TabSection>,
    follow: Boolean,
    onFollowChange: (Boolean) -> Unit,
    onPositionChange: (TabPreviewPosition?) -> Unit = {},
) {
    val latestPositionChange by rememberUpdatedState(onPositionChange)
    val playableSections = remember(sections) {
        sections.indices.filter { sections[it].measures.isNotEmpty() }
    }
    if (playableSections.isEmpty()) return
    var sectionIndex by rememberSaveable(resource.id) { mutableIntStateOf(playableSections.first()) }
    var measureIndex by rememberSaveable(resource.id) { mutableStateOf<Int?>(null) }
    var fromMeasure by rememberSaveable(resource.id) { mutableStateOf(false) }
    var pickerOpen by rememberSaveable(resource.id) { mutableStateOf(false) }
    val effectiveSectionIndex = sectionIndex.takeIf { it in playableSections } ?: playableSections.first()
    val section = sections[effectiveSectionIndex]
    val effectiveMeasureIndex = measureIndex?.takeIf { it in section.measures.indices }
    val hasNotes = remember(section, effectiveMeasureIndex, fromMeasure) {
        val measures = effectiveMeasureIndex?.let { if (fromMeasure) section.measures.drop(it) else listOf(section.measures[it]) } ?: section.measures
        measures.any { tabDisplayNotes(it).isNotEmpty() }
    }
    val bpm = remember(resource, section) {
        section.bpm ?: ((resource.content as? JsonObject)?.get("baseBpm")?.jsonPrimitive?.intOrNull ?: 80)
    }
    var state by remember { mutableStateOf<TabPreviewState>(TabPreviewState.Idle) }
    var activePlan by remember { mutableStateOf<TabPlaybackPlan?>(null) }
    var progress by remember { mutableFloatStateOf(0f) }
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val engine = remember(context) {
        TabAudioPreviewEngine(context.applicationContext) { state = it }
    }
    DisposableEffect(engine) { onDispose(engine::release) }
    DisposableEffect(lifecycleOwner, engine) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) engine.pause()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    LaunchedEffect(resource, effectiveSectionIndex, effectiveMeasureIndex, fromMeasure) {
        engine.stop()
        activePlan = null
        progress = 0f
        latestPositionChange(TabPreviewPosition(effectiveSectionIndex, effectiveMeasureIndex, effectiveMeasureIndex, false))
    }
    LaunchedEffect(state) {
        when (state) {
            is TabPreviewState.Playing -> while (true) {
                progress = engine.progress()
                latestPositionChange(
                    TabPreviewPosition(
                        effectiveSectionIndex,
                        effectiveMeasureIndex,
                        activeMeasureIndex(activePlan, engine.positionSeconds(), section.measures.size, if (fromMeasure) effectiveMeasureIndex ?: 0 else 0),
                        true,
                    ),
                )
                delay(100)
            }
            is TabPreviewState.Completed -> {
                progress = 1f
                latestPositionChange(TabPreviewPosition(effectiveSectionIndex, effectiveMeasureIndex, activeMeasureIndex(activePlan, engine.positionSeconds(), section.measures.size, if (fromMeasure) effectiveMeasureIndex ?: 0 else 0), false))
            }
            is TabPreviewState.Paused -> latestPositionChange(
                TabPreviewPosition(
                    effectiveSectionIndex,
                    effectiveMeasureIndex,
                    activeMeasureIndex(activePlan, engine.positionSeconds(), section.measures.size, if (fromMeasure) effectiveMeasureIndex ?: 0 else 0),
                    false,
                ),
            )
            TabPreviewState.Idle -> {
                progress = 0f
                latestPositionChange(TabPreviewPosition(effectiveSectionIndex, effectiveMeasureIndex, effectiveMeasureIndex, false))
            }
            else -> Unit
        }
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(Icons.Rounded.GraphicEq, contentDescription = null)
                Column(Modifier.weight(1f)) {
                    Text("Guitar preview", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Synthesized on device · $bpm BPM",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(
                    onClick = {
                        when (state) {
                            is TabPreviewState.Playing -> engine.pause()
                            is TabPreviewState.Paused, is TabPreviewState.Completed -> engine.resumeOrReplay()
                            else -> {
                                val plan = if (fromMeasure && effectiveMeasureIndex != null) {
                                    tabPlaybackPlan(resource, effectiveSectionIndex)?.fromMeasure(effectiveMeasureIndex, section.measures.size)
                                } else tabPlaybackPlan(resource, effectiveSectionIndex, effectiveMeasureIndex)
                                activePlan = plan
                                engine.prepareAndPlay {
                                    plan
                                }
                            }
                        }
                    },
                    enabled = hasNotes && state !is TabPreviewState.Preparing,
                ) {
                    Icon(
                        if (state is TabPreviewState.Playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (state is TabPreviewState.Playing) "Pause guitar preview" else "Play guitar preview",
                    )
                }
                IconButton(onClick = engine::stop, enabled = state !is TabPreviewState.Idle) {
                    Icon(Icons.Rounded.Stop, contentDescription = "Stop guitar preview")
                }
            }
            TextButton(onClick = { pickerOpen = true }, modifier = Modifier.fillMaxWidth()) {
                Text(
                    section.name + (effectiveMeasureIndex?.let { if (fromMeasure) " · From measure ${it + 1}" else " · Measure ${it + 1}" } ?: " · Whole section"),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            FilterChip(selected = follow, onClick = { onFollowChange(!follow) }, label = { Text("Follow score") })
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.outlineVariant,
            )
            Text(
                previewStatus(state, hasNotes),
                style = MaterialTheme.typography.bodySmall,
                color = if (state is TabPreviewState.Error) MaterialTheme.colorScheme.error
                    else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }

    if (pickerOpen) {
        PreviewScopeDialog(
            sections = sections,
            playableSections = playableSections,
            onSelect = { selectedSection, selectedMeasure, startFromMeasure ->
                sectionIndex = selectedSection
                measureIndex = selectedMeasure
                fromMeasure = startFromMeasure
                pickerOpen = false
            },
            onClose = { pickerOpen = false },
        )
    }
}

internal fun activeMeasureIndex(plan: TabPlaybackPlan?, positionSeconds: Double, measureCount: Int, startMeasure: Int = 0): Int? {
    if (plan == null || measureCount <= 0) return null
    plan.measureIndex?.let { return it }
    if (startMeasure !in 0 until measureCount) return null
    val secondsPerMeasure = plan.durationSeconds / (measureCount - startMeasure)
    if (!secondsPerMeasure.isFinite() || secondsPerMeasure <= 0.0) return null
    return (startMeasure + floor(positionSeconds.coerceAtLeast(0.0) / secondsPerMeasure).toInt()).coerceIn(startMeasure, measureCount - 1)
}

internal fun TabPlaybackPlan.fromMeasure(startMeasure: Int, measureCount: Int): TabPlaybackPlan? {
    if (measureIndex != null || startMeasure !in 0 until measureCount) return null
    val offset = durationSeconds * startMeasure / measureCount
    return copy(durationSeconds = durationSeconds - offset,
        notes = notes.filter { it.startSeconds >= offset }.map { it.copy(startSeconds = it.startSeconds - offset) })
}

@Composable
private fun PreviewScopeDialog(
    sections: List<TabSection>,
    playableSections: List<Int>,
    onSelect: (Int, Int?, Boolean) -> Unit,
    onClose: () -> Unit,
) {
    data class Choice(val sectionIndex: Int, val measureIndex: Int?, val fromMeasure: Boolean, val label: String)
    val choices = remember(sections, playableSections) {
        playableSections.flatMap { sectionIndex ->
            val section = sections[sectionIndex]
            listOf(Choice(sectionIndex, null, false, "${section.name} · Whole section")) +
                section.measures.indices.map { measure ->
                    listOf(Choice(sectionIndex, measure, false, "${section.name} · Only measure ${measure + 1}"),
                        Choice(sectionIndex, measure, true, "${section.name} · From measure ${measure + 1}"))
                }.flatten()
        }
    }
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text("Preview scope") },
        text = {
            LazyColumn(Modifier.heightIn(max = 400.dp)) {
                items(choices) { choice ->
                    TextButton(
                        onClick = { onSelect(choice.sectionIndex, choice.measureIndex, choice.fromMeasure) },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(choice.label, modifier = Modifier.fillMaxWidth())
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onClose) { Text("Close") } },
    )
}

private fun previewStatus(state: TabPreviewState, hasNotes: Boolean): String = when (state) {
    TabPreviewState.Idle -> if (hasNotes) "Reference only · does not start or save a practice" else "No playable notes in this selection"
    TabPreviewState.Preparing -> "Preparing guitar sound…"
    is TabPreviewState.Playing -> if (state.truncated) "Playing first 2 minutes" else "Playing"
    is TabPreviewState.Paused -> if (state.truncated) "Paused · limited to 2 minutes" else "Paused"
    is TabPreviewState.Completed -> if (state.truncated) "Finished first 2 minutes" else "Finished"
    is TabPreviewState.Error -> state.message
}
