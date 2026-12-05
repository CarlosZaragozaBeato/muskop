package com.muskop.android.library

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.muskop.android.practice.PracticeResourceChooser
import com.muskop.session.*

@Composable
internal fun StudyBlocksScreen(
    session: SessionDocument,
    resources: List<SessionResource>,
    padding: PaddingValues,
    onShowResources: () -> Unit,
    onSave: (StudyBlockInput) -> Unit,
    onDelete: (String) -> Unit,
    initialBlockId: String?,
    focusStageId: String?,
    onFocusConsumed: () -> Unit,
    onPracticeItem: (String, String, String) -> Unit,
) {
    val blocks = remember(session) { session.studyBlocks() }
    var selectedId by rememberSaveable { mutableStateOf(initialBlockId) }
    var focusedStageId by rememberSaveable { mutableStateOf(focusStageId) }
    var editingId by rememberSaveable { mutableStateOf<String?>(null) }
    var creating by rememberSaveable { mutableStateOf(false) }
    val selected = blocks.firstOrNull { it.id == selectedId }
    val editing = blocks.firstOrNull { it.id == editingId }
    LaunchedEffect(initialBlockId, focusStageId) {
        if (initialBlockId != null) {
            selectedId = initialBlockId
            focusedStageId = focusStageId
            onFocusConsumed()
        }
    }

    when {
        creating || editingId != null -> StudyBlockEditor(
            block = editing,
            resources = resources,
            padding = padding,
            onSave = { onSave(it); creating = false; editingId = null; selectedId = it.id ?: selectedId },
            onBack = { creating = false; editingId = null },
        )
        selected != null -> StudyBlockDetail(
            block = selected,
            resources = resources.associateBy(SessionResource::id),
            padding = padding,
            onBack = { selectedId = null },
            onEdit = { editingId = selected.id },
            onDelete = { onDelete(selected.id); selectedId = null },
            focusStageId = focusedStageId,
            onPracticeItem = { resourceId, stageId -> onPracticeItem(resourceId, selected.id, stageId) },
        )
        else -> StudyBlockList(
            blocks = blocks,
            padding = padding,
            onShowResources = onShowResources,
            onSelect = { selectedId = it.id },
            onCreate = { creating = true },
        )
    }
}

@Composable
private fun StudyBlockList(
    blocks: List<StudyBlock>,
    padding: PaddingValues,
    onShowResources: () -> Unit,
    onSelect: (StudyBlock) -> Unit,
    onCreate: () -> Unit,
) {
    BackHandler(onBack = onShowResources)
    var category by rememberSaveable { mutableStateOf("all") }
    val grouped = remember(blocks) { blocks.groupBy { it.kind?.value ?: "other" } }
    val categories = listOf(
        Triple("levels", "Levels", Icons.Rounded.Stairs),
        Triple("song", "Songs", Icons.Rounded.MusicNote),
        Triple("custom", "Custom", Icons.Rounded.Folder),
    ) + if (grouped.containsKey("other")) listOf(Triple("other", "Other", Icons.Rounded.FolderOpen)) else emptyList()
    val visibleBlocks = remember(blocks, category) {
        if (category == "all") blocks else blocks.filter { (it.kind?.value ?: "other") == category }
    }
    LazyColumn(
        Modifier.fillMaxSize().padding(padding),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onShowResources) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back to resources")
                }
                Column(Modifier.weight(1f)) {
                    Text("Study blocks", style = MaterialTheme.typography.headlineMedium)
                    Text("Ordered paths for levels, songs and custom plans",
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                FilledIconButton(onClick = onCreate) {
                    Icon(Icons.Rounded.Add, contentDescription = "Create study block")
                }
            }
        }
        if (blocks.isEmpty()) item {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Create your first study block", style = MaterialTheme.typography.titleLarge)
                    Text("Group existing resources into ordered stages without changing their Library status.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Button(onClick = onCreate) { Text("New study block") }
                }
            }
        }
        if (blocks.isNotEmpty()) {
            item {
                Text("Explore by category", style = MaterialTheme.typography.titleMedium)
            }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(categories, key = { it.first }) { (value, label, icon) ->
                        val count = grouped[value]?.size ?: 0
                        Surface(
                            onClick = { category = if (category == value) "all" else value },
                            shape = MaterialTheme.shapes.medium,
                            color = if (category == value) MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.surfaceContainerLow,
                        ) {
                            Column(Modifier.width(112.dp).padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(icon, contentDescription = null)
                                Text(label, style = MaterialTheme.typography.titleSmall)
                                Text("$count ${if (count == 1) "block" else "blocks"}", style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
            item {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(if (category == "all") "All study blocks" else categories.firstOrNull { it.first == category }?.second ?: "Study blocks",
                        style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    if (category != "all") TextButton(onClick = { category = "all" }) { Text("Show all") }
                }
            }
            if (visibleBlocks.isEmpty()) item {
                Text("No study blocks in this category yet.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        items(visibleBlocks, key = StudyBlock::id) { block ->
            val allItems = block.stages.flatMap(StudyStage::items)
            val completed = allItems.count { it.status == StudyItemStatus.COMPLETED }
            Card(onClick = { onSelect(block) }, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Text(block.title, style = MaterialTheme.typography.titleMedium,
                        maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text("${block.kind.label()} · ${block.status.label()} · ${block.stages.size} stages",
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (allItems.isNotEmpty()) {
                        LinearProgressIndicator(
                            progress = { completed.toFloat() / allItems.size },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Text("$completed / ${allItems.size} resources completed",
                            style = MaterialTheme.typography.bodySmall)
                    }
                    val missing = allItems.count { !it.resourceAvailable }
                    if (missing > 0) Text("$missing unavailable ${if (missing == 1) "resource" else "resources"}",
                        color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}

@Composable
private fun StudyBlockDetail(
    block: StudyBlock,
    resources: Map<String, SessionResource>,
    padding: PaddingValues,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    focusStageId: String?,
    onPracticeItem: (String, String) -> Unit,
) {
    BackHandler(onBack = onBack)
    var confirmDelete by rememberSaveable(block.id) { mutableStateOf(false) }
    if (confirmDelete) AlertDialog(
        onDismissRequest = { confirmDelete = false },
        title = { Text("Delete study block?") },
        text = { Text("The complete plan will move to session trash. Library resources and practice history remain unchanged.") },
        confirmButton = { TextButton({ confirmDelete = false; onDelete() }) { Text("Delete") } },
        dismissButton = { TextButton({ confirmDelete = false }) { Text("Cancel") } },
    )
    val listState = rememberLazyListState()
    LaunchedEffect(block.id, focusStageId) {
        val stageIndex = block.stages.indexOfFirst { it.id == focusStageId }
        if (stageIndex >= 0) {
            listState.animateScrollToItem(1 + (if (block.description == null) 0 else 1) + stageIndex)
        }
    }
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize().padding(padding),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back to study blocks") }
                Column(Modifier.weight(1f)) {
                    Text(block.title, style = MaterialTheme.typography.headlineSmall)
                    Text("${block.kind.label()} · ${block.status.label()}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(onClick = onEdit) { Icon(Icons.Rounded.Edit, "Edit study block") }
                IconButton(onClick = { confirmDelete = true }) { Icon(Icons.Rounded.DeleteOutline, "Delete study block") }
            }
        }
        block.description?.let { item { Text(it) } }
        if (block.stages.isEmpty()) item { Text("This block has no stages yet.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
        items(block.stages, key = StudyStage::id) { stage ->
            Card(
                Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = if (stage.id == focusStageId)
                    MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow),
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stage.title, style = MaterialTheme.typography.titleMedium)
                    Text(stage.status.label(), style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary)
                    stage.notes?.let { Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                    if (stage.items.isEmpty()) Text("No resources", style = MaterialTheme.typography.bodySmall)
                    stage.items.forEach { item ->
                        val resource = resources[item.resourceId]
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(resource?.title ?: "Unavailable resource",
                                    color = if (resource == null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface)
                                Text(listOfNotNull(item.role, item.status.label()).joinToString(" · "),
                                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                resource?.organizationLabel()?.let { organization ->
                                    Text(organization, style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            if (resource != null) {
                                IconButton(onClick = { onPracticeItem(resource.id, stage.id) }) {
                                    Icon(Icons.Rounded.PlayArrow, contentDescription = "Practice ${resource.title}")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StudyBlockEditor(
    block: StudyBlock?,
    resources: List<SessionResource>,
    padding: PaddingValues,
    onSave: (StudyBlockInput) -> Unit,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)
    var title by rememberSaveable(block?.id) { mutableStateOf(block?.title.orEmpty()) }
    var description by rememberSaveable(block?.id) { mutableStateOf(block?.description.orEmpty()) }
    var kind by rememberSaveable(block?.id) { mutableStateOf(block?.kind ?: StudyBlockKind.CUSTOM) }
    var status by rememberSaveable(block?.id) { mutableStateOf(block?.status ?: StudyBlockStatus.ACTIVE) }
    var stages by remember(block?.id) { mutableStateOf(block?.stages?.map(StudyStage::toInput).orEmpty()) }
    val valid = title.isNotBlank() && stages.all { it.title.isNotBlank() && it.items.all { item -> item.resourceId.isNotBlank() } }

    LazyColumn(
        Modifier.fillMaxSize().padding(padding),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Cancel editing") }
                Text(if (block == null) "New study block" else "Edit study block",
                    style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f))
                TextButton(enabled = valid, onClick = {
                    onSave(StudyBlockInput(block?.id, title, kind, description.ifBlank { null }, status, stages))
                }) { Text("Save") }
            }
        }
        item { OutlinedTextField(title, { title = it }, Modifier.fillMaxWidth(), label = { Text("Title") }, singleLine = true) }
        item { OutlinedTextField(description, { description = it }, Modifier.fillMaxWidth(), label = { Text("Description") }, minLines = 2) }
        item {
            Text("Type", style = MaterialTheme.typography.titleSmall)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(StudyBlockKind.entries, key = { it.name }) { option ->
                    FilterChip(kind == option, { kind = option }, label = { Text(option.label()) })
                }
            }
        }
        item {
            Text("Status", style = MaterialTheme.typography.titleSmall)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(StudyBlockStatus.entries, key = { it.name }) { option ->
                    FilterChip(status == option, { status = option }, label = { Text(option.label()) })
                }
            }
        }
        items(stages.indices.toList(), key = { stages[it].id ?: "new-$it" }) { index ->
            val stage = stages[index]
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Stage ${index + 1}", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                        IconButton(enabled = index > 0, onClick = { stages = stages.moved(index, index - 1) }) {
                            Icon(Icons.Rounded.KeyboardArrowUp, "Move stage up")
                        }
                        IconButton(enabled = index < stages.lastIndex, onClick = { stages = stages.moved(index, index + 1) }) {
                            Icon(Icons.Rounded.KeyboardArrowDown, "Move stage down")
                        }
                        IconButton(onClick = { stages = stages.toMutableList().apply { removeAt(index) } }) {
                            Icon(Icons.Rounded.DeleteOutline, "Remove stage")
                        }
                    }
                    OutlinedTextField(stage.title, { value -> stages = stages.updated(index, stage.copy(title = value)) },
                        Modifier.fillMaxWidth(), label = { Text("Stage title") }, singleLine = true)
                    OutlinedTextField(stage.notes.orEmpty(), { value -> stages = stages.updated(index, stage.copy(notes = value.ifBlank { null })) },
                        Modifier.fillMaxWidth(), label = { Text("Notes") })
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(StudyStageStatus.entries, key = { it.name }) { option ->
                            FilterChip(stage.status == option, { stages = stages.updated(index, stage.copy(status = option)) },
                                label = { Text(option.label()) })
                        }
                    }
                    stage.items.forEachIndexed { itemIndex, item ->
                        val selected = resources.firstOrNull { it.id == item.resourceId }
                        PracticeResourceChooser(resources, selected) { replacement ->
                            val items = stage.items.toMutableList()
                            if (replacement == null) items.removeAt(itemIndex)
                            else items[itemIndex] = item.copy(resourceId = replacement.id)
                            stages = stages.updated(index, stage.copy(items = items))
                        }
                        OutlinedTextField(
                            value = item.role.orEmpty(),
                            onValueChange = { value ->
                                val items = stage.items.toMutableList().apply {
                                    set(itemIndex, item.copy(role = value.ifBlank { null }))
                                }
                                stages = stages.updated(index, stage.copy(items = items))
                            },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("Role in this stage") },
                            singleLine = true,
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(StudyItemStatus.entries, key = { it.name }) { option ->
                                FilterChip(item.status == option, {
                                    val items = stage.items.toMutableList().apply { set(itemIndex, item.copy(status = option)) }
                                    stages = stages.updated(index, stage.copy(items = items))
                                }, label = { Text(option.label()) })
                            }
                        }
                    }
                    PracticeResourceChooser(resources, null) { resource ->
                        if (resource != null) {
                            stages = stages.updated(index, stage.copy(items = stage.items + StudyItemInput(resourceId = resource.id)))
                        }
                    }
                }
            }
        }
        item {
            OutlinedButton(onClick = { stages = stages + StudyStageInput(title = "New stage") }, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Rounded.Add, null); Spacer(Modifier.width(8.dp)); Text("Add stage")
            }
        }
    }
}

private fun StudyStage.toInput() = StudyStageInput(id, title, status ?: StudyStageStatus.PLANNED, notes,
    items.map { StudyItemInput(it.id, it.resourceId, it.role, it.status ?: StudyItemStatus.PLANNED) })

private fun <T> List<T>.updated(index: Int, value: T): List<T> = toMutableList().apply { set(index, value) }
private fun <T> List<T>.moved(from: Int, to: Int): List<T> = toMutableList().apply { add(to, removeAt(from)) }

private fun StudyBlockKind?.label() = when (this) {
    StudyBlockKind.LEVELS -> "Levels"; StudyBlockKind.SONG -> "Song"; StudyBlockKind.CUSTOM -> "Custom"; null -> "Unknown type"
}
private fun StudyBlockStatus?.label() = when (this) {
    StudyBlockStatus.ACTIVE -> "Active"; StudyBlockStatus.COMPLETED -> "Completed"; StudyBlockStatus.ARCHIVED -> "Archived"; null -> "Unknown status"
}
private fun StudyStageStatus?.label() = when (this) {
    StudyStageStatus.PLANNED -> "Planned"; StudyStageStatus.CURRENT -> "Current"; StudyStageStatus.COMPLETED -> "Completed"; null -> "Unknown status"
}
private fun StudyItemStatus?.label() = when (this) {
    StudyItemStatus.PLANNED -> "Planned"; StudyItemStatus.CURRENT -> "Current"; StudyItemStatus.COMPLETED -> "Completed"; StudyItemStatus.SKIPPED -> "Skipped"; null -> "Unknown status"
}
