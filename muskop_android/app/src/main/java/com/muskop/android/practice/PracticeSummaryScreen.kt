package com.muskop.android.practice

import com.muskop.android.ui.SectionTab
import com.muskop.android.ui.SectionTabs
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.TextButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.muskop.android.library.ResourceLearningControl
import com.muskop.android.library.organizationLabel
import com.muskop.session.PracticeEntryInput
import com.muskop.session.ResourceLearningUpdate
import com.muskop.session.SessionDocument
import com.muskop.session.practiceReview

@Composable
internal fun PracticeSummaryScreen(
    session: SessionDocument,
    input: PracticeEntryInput,
    padding: PaddingValues,
    onSavePractice: (PracticeEntryInput, (Result<Unit>) -> Unit) -> Unit,
    onSaveLearning: (String, ResourceLearningUpdate, (Result<Unit>) -> Unit) -> Unit,
    onDone: () -> Unit,
    onReturnToPractice: () -> Unit,
) {
    val review = remember(session, input.id) { input.id?.let(session::practiceReview) }
    var attempt by rememberSaveable(input.id) { mutableStateOf(0) }
    var saveError by remember { mutableStateOf<String?>(null) }
    var savingResource by remember { mutableStateOf<String?>(null) }
    var assessedResourceId by remember { mutableStateOf<String?>(null) }
    var assessmentMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(input.id, attempt) {
        if (review == null) {
            saveError = null
            onSavePractice(input) { result ->
                result.onFailure { saveError = it.message ?: "The practice could not be saved." }
            }
        }
    }
    // The history is the success signal, including when a save finishes during recreation.
    BackHandler {
        if (review != null && savingResource == null) onDone()
        else if (review == null && saveError != null) onReturnToPractice()
    }
    var showResources by rememberSaveable(input.id) { mutableStateOf(false) }
    val overviewScroll = rememberLazyListState()
    val resourcesScroll = rememberLazyListState()
    Column(Modifier.fillMaxSize().padding(padding)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Practice summary", style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.weight(1f).semantics { heading() })
            if (review != null) TextButton(onClick = onDone, enabled = savingResource == null) { Text("Done") }
        }
        if (review != null && review.resources.isNotEmpty()) {
            SectionTabs {
                SectionTab("Overview", selected = !showResources) { showResources = false }
                SectionTab("Resources · ${review.resources.size}", selected = showResources) { showResources = true }
            }
        }
        LazyColumn(
            Modifier.fillMaxWidth().weight(1f),
            state = if (showResources) resourcesScroll else overviewScroll,
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (review == null) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        if (saveError == null) {
                            CircularProgressIndicator()
                            Text("Saving your practice…")
                        } else {
                            Text("Practice has not been saved.", style = MaterialTheme.typography.titleMedium)
                            Text(saveError.orEmpty(), color = MaterialTheme.colorScheme.error)
                            Text("Your review is kept here. Retry to save it once.")
                            Button(onClick = { saveError = null; attempt += 1 }) { Text("Retry save") }
                            TextButton(onClick = onReturnToPractice) { Text("Return to practice") }
                        }
                    }
                }
            } else if (!showResources || review.resources.isEmpty()) {
                item {
                    SummaryCard {
                        Text(when {
                            review.entry.routineId == "free" -> "Free practice saved"
                            review.entry.completed -> "Routine completed"
                            else -> "Partial routine saved"
                        }, style = MaterialTheme.typography.labelLarge)
                        if (review.entry.routineId != "free") input.routineName?.let {
                            Text(it, style = MaterialTheme.typography.titleMedium)
                        }
                        Text(summaryDuration(review.entry.seconds.toLong()), style = MaterialTheme.typography.displaySmall)
                        if (review.resources.isEmpty()) {
                            Text("Practiced without a linked resource", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        } else {
                            Text(countLabel(review.resources.size, "resource") + " practiced")
                            if (review.unassignedSeconds > 0) Text(
                                "${summaryDuration(review.unassignedSeconds)} without a linked resource",
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                item {
                    SummaryCard {
                        Text("Day total · ${review.day.date}", style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.semantics { heading() })
                        Text(summaryDuration(review.day.seconds), style = MaterialTheme.typography.headlineMedium)
                        LinearProgressIndicator(
                            progress = { (review.entry.seconds.toFloat() / review.day.seconds.coerceAtLeast(1)).coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        val previous = (review.day.seconds - review.entry.seconds).coerceAtLeast(0)
                        Text(if (previous > 0) "${summaryDuration(previous)} earlier · ${summaryDuration(review.entry.seconds.toLong())} this practice"
                            else "First saved practice of the day", style = MaterialTheme.typography.bodySmall)
                        Text(listOf(countLabel(review.day.practiceCount, "practice"), countLabel(review.day.resourceCount, "resource"),
                            countLabel(review.day.completedRoutineCount, "completed routine")).joinToString(" · "),
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            } else {
                items(review.resources, key = { it.id }) { practiced ->
                    SummaryCard {
                        val resource = practiced.resource
                        Text(resource?.title ?: "Resource unavailable", style = MaterialTheme.typography.titleLarge)
                        Text("This practice · ${summaryDuration(practiced.seconds.toLong())}")
                        Text("All saved practice · ${summaryDuration(practiced.history.totalSeconds)} · ${countLabel(practiced.history.practiceCount, "practice")}",
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (resource != null) {
                            resource.organizationLabel()?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                            ResourceLearningControl(resource, onSave = { update ->
                                assessedResourceId = resource.id
                                savingResource = resource.id
                                assessmentMessage = null
                                onSaveLearning(resource.id, update) { result ->
                                    savingResource = null
                                    assessmentMessage = result.fold(
                                        onSuccess = { "Assessment saved · ${resource.title}" },
                                        onFailure = { "Assessment not saved · ${resource.title}: ${it.message ?: "Please try again."}" },
                                    )
                                }
                            }, modifier = Modifier.fillMaxWidth(), enabled = savingResource == null)
                            if (savingResource == resource.id) Text("Saving assessment…")
                            if (assessedResourceId == resource.id) assessmentMessage?.let { Text(it) }
                        } else Text("Its recorded time is kept. An assessment needs a resource with a unique id in Library.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryCard(content: @Composable () -> Unit) {
    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { content() }
    }
}

private fun summaryDuration(seconds: Long): String {
    val hours = seconds / 3600
    val minutes = seconds % 3600 / 60
    val remaining = seconds % 60
    return if (hours > 0) "${hours}h ${minutes}m ${remaining}s" else "${minutes}m ${remaining}s"
}

private fun countLabel(count: Int, singular: String): String = "$count $singular" + if (count == 1) "" else "s"
