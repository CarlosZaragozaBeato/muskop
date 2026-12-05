package com.muskop.android.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.muskop.android.library.organizationLabel
import com.muskop.session.*

@Composable
fun SettingsScreen(
    session: SessionDocument,
    padding: PaddingValues,
    onImportSession: () -> Unit,
    onExportSession: () -> Unit,
    onDeleteResource: (String) -> Unit,
    onDeleteCompletedResources: (Set<String>, (Result<Unit>) -> Unit) -> Unit,
    onUpdateResourceOrganization: (String, ResourceOrganizationUpdate) -> Unit,
) {
    val inventory = remember(session) { session.inventory() }
    val resources = remember(session) { session.resources() }
    val routineLinks = remember(session) {
        session.routines().flatMap { it.blocks }.mapNotNull { it.resourceId }
            .groupingBy { it }.eachCount()
    }
    val types = remember(resources) { resources.map { it.type.uppercase() }.distinct().sorted() }
    val statusCounts = remember(resources) { ResourceStatus.entries.associateWith(resources::countStatus) }
    var query by rememberSaveable { mutableStateOf("") }
    var view by rememberSaveable { mutableStateOf(ResourceView.ALL) }
    var type by rememberSaveable { mutableStateOf<String?>(null) }
    var deleteCandidate by rememberSaveable { mutableStateOf<String?>(null) }
    var confirmCompleted by rememberSaveable { mutableStateOf(false) }
    var deletingCompleted by remember { mutableStateOf(false) }
    var bulkMessage by remember { mutableStateOf<String?>(null) }
    val completedCount = statusCounts.getValue(ResourceStatus.COMPLETED)
    var managingResources by rememberSaveable { mutableStateOf(false) }
    val filtered = remember(resources, query, type, view) {
        val term = query.trim()
        resources.filter { resource ->
            (term.isEmpty() || resource.title.contains(term, ignoreCase = true)) &&
                (type == null || resource.type.equals(type, ignoreCase = true)) &&
                when (view) {
                    ResourceView.ACTIVE -> resource.organizationStatus() == ResourceStatus.ACTIVE
                    ResourceView.HIDDEN -> resource.organizationStatus() == ResourceStatus.HIDDEN
                    ResourceView.COMPLETED -> resource.organizationStatus() == ResourceStatus.COMPLETED
                    ResourceView.ALL -> true
                }
            }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(padding),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Icon(Icons.Rounded.Person, null, tint = MaterialTheme.colorScheme.primary)
                        Column {
                            Text(session.username, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                            Text("Session v${session.version}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Icon(Icons.Rounded.Folder, null, tint = MaterialTheme.colorScheme.primary)
                        Text("${inventory.resources} resources · ${inventory.routines} routines · ${inventory.practiceEntries} practices")
                    }
                }
            }
        }
        item {
            Card(onClick = { managingResources = !managingResources }, modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Folder, contentDescription = null)
                    Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                        Text("Manage resources", style = MaterialTheme.typography.titleMedium)
                        Text("${resources.size} resources", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Icon(if (managingResources) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = if (managingResources) "Hide resource management" else "Show resource management")
                }
            }
        }
        if (managingResources) {
        item {
            Text(
                "${statusCounts[ResourceStatus.ACTIVE]} active · " +
                    "${statusCounts[ResourceStatus.HIDDEN]} hidden · " +
                    "${statusCounts[ResourceStatus.COMPLETED]} completed",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        item {
            Column {
                TextButton(onClick = { confirmCompleted = true; bulkMessage = null },
                    enabled = completedCount > 0 && !deletingCompleted) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = null)
                    Text("Delete all completed ($completedCount)", Modifier.padding(start = 8.dp))
                }
                bulkMessage?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
            }
        }
        item {
            OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth(), label = { Text("Search resources") }, singleLine = true)
        }
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(ResourceView.entries, key = { it.name }) { option ->
                    FilterChip(view == option, { view = option }, label = { Text(option.viewLabel()) })
                }
            }
        }
        if (types.isNotEmpty()) item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item { FilterChip(type == null, { type = null }, label = { Text("All types") }) }
                items(types, key = { it }) { option ->
                    FilterChip(type == option, { type = option }, label = { Text(option) })
                }
            }
        }
        if (filtered.isEmpty()) item {
            Text("No resources match these filters.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else items(filtered, key = { it.id }) { resource ->
            ResourceManagementCard(
                resource = resource,
                routineLinks = routineLinks[resource.id] ?: 0,
                onStatus = { status ->
                    if (status != resource.organizationStatus()) {
                        onUpdateResourceOrganization(resource.id, ResourceOrganizationUpdate(status = status))
                    }
                },
                onDelete = { deleteCandidate = resource.id },
            )
        }
        }
        item { Text("Session file", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(top = 6.dp)) }
        item {
            FilledTonalButton(onExportSession, Modifier.fillMaxWidth()) {
                Icon(Icons.Rounded.Download, null); Text("Export backup", Modifier.padding(start = 10.dp))
            }
        }
        item {
            FilledTonalButton(onImportSession, Modifier.fillMaxWidth()) {
                Icon(Icons.Rounded.FileUpload, null); Text("Import another session", Modifier.padding(start = 10.dp))
            }
        }
    }

    if (confirmCompleted) {
        AlertDialog(
            onDismissRequest = { confirmCompleted = false },
            title = { Text("Delete all completed resources?") },
            text = { Text("Move $completedCount completed resources from the entire library to session trash? Linked routine blocks will lose their resource links. Practice history stays saved.") },
            confirmButton = {
                TextButton(enabled = completedCount > 0 && !deletingCompleted, onClick = {
                    val ids = resources.filter { it.organizationStatus() == ResourceStatus.COMPLETED }.map { it.id }.toSet()
                    deletingCompleted = true
                    confirmCompleted = false
                    onDeleteCompletedResources(ids) { result ->
                        deletingCompleted = false
                        bulkMessage = result.fold(
                            onSuccess = { "Moved $completedCount to session trash." },
                            onFailure = { it.message ?: "Completed resources could not be deleted." },
                        )
                    }
                }) { Text("Move to trash", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { confirmCompleted = false }) { Text("Cancel") } },
        )
    }
    deleteCandidate?.let { resourceId ->
        val resource = resources.firstOrNull { it.id == resourceId }
        if (resource == null) deleteCandidate = null else AlertDialog(
            onDismissRequest = { deleteCandidate = null },
            title = { Text("Delete resource?") },
            text = {
                Text(buildString {
                    append("“${resource.title}” will move to session trash. Practice history remains saved.")
                    val count = routineLinks[resourceId] ?: 0
                    if (count > 0) append(" $count routine ${if (count == 1) "block" else "blocks"} will lose the resource link.")
                })
            },
            confirmButton = { TextButton({ deleteCandidate = null; onDeleteResource(resourceId) }) { Text("Delete") } },
            dismissButton = { TextButton({ deleteCandidate = null }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun ResourceManagementCard(
    resource: SessionResource,
    routineLinks: Int,
    onStatus: (ResourceStatus) -> Unit,
    onDelete: () -> Unit,
) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(resource.title, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text(buildString {
                        append(resource.type.uppercase())
                        resource.category?.let { append(" · $it") }
                        if (routineLinks > 0) append(" · $routineLinks routine ${if (routineLinks == 1) "block" else "blocks"}")
                    }, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete ${resource.title}")
                }
            }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(ResourceStatus.entries, key = { it.name }) { status ->
                    FilterChip(
                        selected = resource.organizationStatus() == status,
                        onClick = { onStatus(status) },
                        label = { Text(status.organizationLabel()) },
                    )
                }
            }
        }
    }
}

private fun List<SessionResource>.countStatus(status: ResourceStatus) = count { it.organizationStatus() == status }

private fun ResourceView.viewLabel(): String = when (this) {
    ResourceView.ACTIVE -> "Active"
    ResourceView.HIDDEN -> "Hidden"
    ResourceView.COMPLETED -> "Completed"
    ResourceView.ALL -> "All"
}
