package com.muskop.android.library

import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.muskop.session.RoutineEditorInput
import com.muskop.session.ResourceStudyPath
import com.muskop.session.SessionResource
import com.muskop.session.StudyPathRoutineSelection
import com.muskop.session.routineDraft

internal fun LazyListScope.resourceStudyPathItems(
    path: ResourceStudyPath,
    onOpen: (SessionResource) -> Unit,
    onReadTarget: () -> Unit,
    onCreateRoutineDraft: (RoutineEditorInput) -> Unit,
) {
    item(key = "path-introduction") {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Study path", style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.semantics { heading() })
            Text("Target: ${path.target.title}", style = MaterialTheme.typography.titleMedium)
            if (path.requirements.isEmpty()) {
                Text("This resource does not list the concepts it applies. A study path needs that information to find preparation in your library.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                Button(onClick = onReadTarget) { Text("Read resource") }
            } else {
                Text("Explore the explanations, practice a matching exercise, then apply it to your target. Choose what helps with your current difficulty.")
                Text("${path.requirements.size - path.withoutPreparation.size} of ${path.requirements.size} listed concepts have preparation in your library.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("This describes available material, not readiness or mastery. The path updates as your library changes.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
    if (path.requirements.isEmpty()) return

    item(key = "path-routine-draft") {
        var showDraft by remember(path.target.id) { mutableStateOf(false) }
        if (showDraft) {
            StudyPathRoutineDraftDialog(
                path = path,
                onDismiss = { showDraft = false },
                onCreate = {
                    showDraft = false
                    onCreateRoutineDraft(it)
                },
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { showDraft = true }, modifier = Modifier.fillMaxWidth()) {
                Text("Prepare routine draft")
            }
            Text(
                "Choose useful material, then review every block and duration before saving.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }

    item(key = "path-understand") {
        StudyPathHeading("1 · Understand", "Optional explanations of concepts used by the target.")
        if (path.explanations.isEmpty()) Text("No matching explanations in your library yet.",
            color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    items(path.explanations, key = { "path-explain-${it.resource.id}" }) { ResourceConnectionCard(it, onOpen) }
    item(key = "path-prepare") {
        StudyPathHeading("2 · Prepare", "These resources train concepts the target uses. Pick an exercise for the concept you want to work on; you do not need to do every alternative.")
        if (path.preparation.isEmpty()) Text("No matching preparation resources in your library yet.",
            color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    items(path.preparation, key = { "path-prepare-${it.resource.id}" }) { ResourceConnectionCard(it, onOpen) }
    if (path.withoutPreparation.isNotEmpty()) {
        item(key = "path-missing") {
            StudyPathHeading("Preparation to add", "These listed concepts have no training resource in your library. You can ask your content agent for a focused exercise.")
        }
        items(path.withoutPreparation, key = { "path-gap-${it.id}" }) { concept ->
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(concept.label, style = MaterialTheme.typography.titleSmall)
                Text("In the target: ${locationLabel(concept.targetLocation)}", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
    item(key = "path-apply") {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            StudyPathHeading("3 · Apply", path.target.title)
            path.target.learningSummaryLabel()?.let {
                Text("Your assessment · $it", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text("Try the target at a comfortable tempo. Use its study notes to choose a section and what to listen for.")
            path.requirements.forEach { concept ->
                Text("${concept.label} · ${locationLabel(concept.targetLocation)}",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Button(onClick = onReadTarget) { Text("Read target") }
            Text("Use Learning status above to record your own assessment after practicing.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun StudyPathRoutineDraftDialog(
    path: ResourceStudyPath,
    onDismiss: () -> Unit,
    onCreate: (RoutineEditorInput) -> Unit,
) {
    val suggestedPreparation = remember(path) {
        path.requirements.mapNotNull { it.preparationResourceIds.firstOrNull() }.toSet()
    }
    var explanationIds by remember(path.target.id) { mutableStateOf(emptySet<String>()) }
    var preparationIds by remember(path.target.id) { mutableStateOf(suggestedPreparation) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Prepare routine") },
        text = {
            LazyColumn(
                modifier = Modifier.fillMaxWidth().heightIn(max = 480.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    Text(
                        "The target is always included. Select only the preparation that is useful now.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (path.explanations.isNotEmpty()) {
                    item { Text("Understand · optional", style = MaterialTheme.typography.titleSmall) }
                    items(path.explanations, key = { "draft-explain-${it.resource.id}" }) { connection ->
                        DraftResourceChoice(
                            title = connection.resource.title,
                            detail = connection.concepts.joinToString { it.label },
                            selected = connection.resource.id in explanationIds,
                            onToggle = { selected ->
                                explanationIds = explanationIds.toggle(connection.resource.id, selected)
                            },
                        )
                    }
                }
                if (path.preparation.isNotEmpty()) {
                    item { Text("Prepare", style = MaterialTheme.typography.titleSmall) }
                    items(path.preparation, key = { "draft-prepare-${it.resource.id}" }) { connection ->
                        DraftResourceChoice(
                            title = connection.resource.title,
                            detail = connection.concepts.joinToString { it.label },
                            selected = connection.resource.id in preparationIds,
                            onToggle = { selected ->
                                preparationIds = preparationIds.toggle(connection.resource.id, selected)
                            },
                        )
                    }
                }
                if (path.withoutPreparation.isNotEmpty()) {
                    item {
                        Text(
                            "${path.withoutPreparation.size} concepts still have no preparation resource and will not create empty blocks.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                item {
                    Text(
                        "Draft durations: 5 min per selected resource and 10 min for the target. You can change them next.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                onCreate(path.routineDraft(StudyPathRoutineSelection(
                    explanationResourceIds = explanationIds,
                    preparationResourceIds = preparationIds,
                )))
            }) { Text("Review draft") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun DraftResourceChoice(
    title: String,
    detail: String,
    selected: Boolean,
    onToggle: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().toggleable(
            value = selected,
            role = Role.Checkbox,
            onValueChange = onToggle,
        ).padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Checkbox(checked = selected, onCheckedChange = null)
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(detail, style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

private fun Set<String>.toggle(id: String, selected: Boolean): Set<String> =
    if (selected) this + id else this - id

@Composable
private fun StudyPathHeading(title: String, description: String) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(title, style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.semantics { heading() })
        Text(description, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
