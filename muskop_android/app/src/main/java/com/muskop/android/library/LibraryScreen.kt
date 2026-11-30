package com.muskop.android.library

import com.muskop.android.ui.SectionTab
import com.muskop.android.ui.SectionTabs
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.semantics.Role
import androidx.compose.material3.Switch
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material.icons.rounded.ZoomOut
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.muskop.session.SessionDocument
import com.muskop.session.SessionResource
import com.muskop.session.ResourceImportBatch
import com.muskop.session.ResourceEditorInput
import com.muskop.session.TabSection
import com.muskop.session.resources
import com.muskop.session.tabSections
import com.muskop.session.tabMeasureLength
import com.muskop.session.tabDisplayNotes
import com.muskop.session.tabDisplayStringCount
import com.muskop.session.ResourceOrganizationUpdate
import com.muskop.session.ResourceView
import com.muskop.session.ResourceStatus
import com.muskop.session.organizedResources
import com.muskop.session.organizationStatus
import com.muskop.session.isDaily
import com.muskop.session.ResourceLearningUpdate
import com.muskop.session.ResourcePracticeSummary
import com.muskop.session.StudyBlockInput
import com.muskop.session.resourcePracticeSummaries
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonPrimitive

@Composable
fun LibraryScreen(
    session: SessionDocument,
    padding: PaddingValues,
    onSaveResource: (ResourceEditorInput) -> Unit,
    onDeleteResource: (String) -> Unit,
    onUpdateResourceLearning: (String, ResourceLearningUpdate) -> Unit,
    onUpdateResourceOrganization: (String, ResourceOrganizationUpdate) -> Unit,
    onImportResources: (ResourceImportBatch, (Result<Int>) -> Unit) -> Unit,
    onPracticeResource: (String) -> Unit,
    onSaveStudyBlock: (StudyBlockInput) -> Unit,
    onDeleteStudyBlock: (String) -> Unit,
    requestedStudyBlockId: String?,
    requestedStudyStageId: String?,
    onStudyBlockTargetConsumed: () -> Unit,
    onPracticeStudyItem: (String, String, String) -> Unit,
) {
    val practiceSummaries = remember(session) { lazy { session.resourcePracticeSummaries() } }
    val resources = remember(session) { session.resources() }
    var selectedId by rememberSaveable { mutableStateOf<String?>(null) }
    val viewerStates = rememberSaveableStateHolder()
    var editingId by rememberSaveable { mutableStateOf<String?>(null) }
    var creatingResource by rememberSaveable { mutableStateOf(false) }
    val selected = resources.firstOrNull { it.id == selectedId }
    var query by rememberSaveable { mutableStateOf("") }
    var resultsRequested by rememberSaveable { mutableStateOf(false) }
    var selectedTag by rememberSaveable { mutableStateOf<String?>(null) }
    var resourceView by rememberSaveable { mutableStateOf(ResourceView.ACTIVE) }
    val listState = rememberLazyListState()
    var importOpen by rememberSaveable { mutableStateOf(false) }
    var importNotice by rememberSaveable { mutableStateOf<String?>(null) }
    LaunchedEffect(requestedStudyBlockId, requestedStudyStageId) {
        if (requestedStudyBlockId != null) {
            onStudyBlockTargetConsumed()
        }
    }
    if (importOpen) ResourceImportDialog(
        existingResources = resources, onImport = onImportResources,
        onClose = { importOpen = false },
        onImported = { count, inactive ->
            importOpen = false
            importNotice = "Imported $count resources." + if (inactive > 0) " $inactive are outside Active; use All resources to view them." else ""
            query = ""; selectedTag = null; resourceView = ResourceView.ACTIVE; resultsRequested = false
        },
    )

    if (creatingResource || editingId != null) {
        BackHandler { creatingResource = false; editingId = null }
        ResourceEditorScreen(
            resource = resources.firstOrNull { it.id == editingId },
            padding = padding,
            onSave = onSaveResource,
            onBack = { creatingResource = false; editingId = null },
        )
    } else if (selected != null) {
        key(selected.id) {
            viewerStates.SaveableStateProvider(selected.id) {
                ResourceViewer(
                    resource = selected,
                    practiceSummary = {
                        practiceSummaries.value[selected.id] ?: ResourcePracticeSummary(0, null, 0)
                    },
                    resources = resources,
                    padding = padding,
                    onBack = { selectedId = null },
                    onEdit = { editingId = it.id },
                    onUpdateBlock = { block ->
                        onSaveResource(
                            ResourceEditorInput(
                                id = selected.id,
                                title = selected.title,
                                type = selected.type,
                                category = selected.category,
                                tags = listOfNotNull(block?.trim()?.takeIf(String::isNotEmpty)),
                                content = selected.content,
                            ),
                        )
                    },
                    onDelete = {
                        onDeleteResource(selected.id)
                        selectedId = null
                    },
                    onUpdateLearning = { onUpdateResourceLearning(selected.id, it) },
                    onUpdateOrganization = { onUpdateResourceOrganization(selected.id, it) },
                    onToggleDaily = { onUpdateResourceOrganization(selected.id, ResourceOrganizationUpdate(daily = !selected.isDaily())) },
                    onPractice = { onPracticeResource(selected.id) },
                )
            }
        }
    } else {
        ResourceList(
            resources = resources,
            padding = padding,
            onSelect = { selectedId = it.id },
            onNewResource = { creatingResource = true },
            onImport = { importOpen = true },
            importNotice = importNotice,
            onDismissImportNotice = { importNotice = null },
            resourceView = resourceView,
            onViewChange = { resourceView = it },
            query = query,
            onQueryChange = { query = it },
            selectedTag = selectedTag,
            onTagChange = { selectedTag = it; resultsRequested = true },
            resultsRequested = resultsRequested,
            onRequestResults = { resultsRequested = true },
            onClearResults = { resultsRequested = false },
            listState = listState,
        )
    }
}

@Composable
private fun ResourceList(
    resources: List<SessionResource>,
    padding: PaddingValues,
    onSelect: (SessionResource) -> Unit,
    onNewResource: () -> Unit,
    onImport: () -> Unit,
    importNotice: String?,
    onDismissImportNotice: () -> Unit,
    resourceView: ResourceView,
    onViewChange: (ResourceView) -> Unit,
    query: String,
    onQueryChange: (String) -> Unit,
    selectedTag: String?,
    onTagChange: (String?) -> Unit,
    resultsRequested: Boolean,
    onRequestResults: () -> Unit,
    onClearResults: () -> Unit,
    listState: LazyListState,
) {
    val showResults = query.isNotBlank() || resultsRequested
    val availableResources = remember(resources, resourceView, showResults) {
        if (showResults) resources.organizedResources(resourceView) else emptyList()
    }
    val filtered = remember(availableResources, query, selectedTag) {
        val term = query.trim()
        availableResources.filter { resource ->
            val matchesQuery = term.isEmpty() ||
                resource.title.contains(term, ignoreCase = true) ||
                resource.tags.firstOrNull()?.contains(term, ignoreCase = true) == true
            val matchesTag = selectedTag == null || if (selectedTag == "__daily__") resource.isDaily()
                else resource.tags.firstOrNull()?.equals(selectedTag, ignoreCase = true) == true
            matchesQuery && matchesTag
        }
    }
    val hasFilters = query.isNotBlank() || selectedTag != null || resourceView != ResourceView.ACTIVE
    var filterMenuOpen by rememberSaveable { mutableStateOf(false) }
    fun clearFilters() { onQueryChange(""); onTagChange(null); onViewChange(ResourceView.ACTIVE); onClearResults() }

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize().padding(padding),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        importNotice?.let { notice -> item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(notice, Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurfaceVariant)
                IconButton(onClick = onDismissImportNotice) { Icon(Icons.Rounded.Close, contentDescription = "Dismiss import result") }
            }
        } }
        if (resources.isNotEmpty()) {
            item {
                LibraryBlockShelf(
                    resources = resources,
                    selectedTag = selectedTag,
                    resourceView = resourceView,
                    onSelect = { view, block -> onViewChange(view); onTagChange(block); onRequestResults() },
                )
            }
            item {
                BoxWithConstraints(Modifier.fillMaxWidth()) {
                    val compact = maxWidth < 340.dp || LocalDensity.current.fontScale >= 1.3f
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = query,
                            onValueChange = onQueryChange,
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            placeholder = { Text("Search") },
                            leadingIcon = if (compact) null else { { Icon(Icons.Rounded.Search, contentDescription = null) } },
                            trailingIcon = {
                                if (query.isNotEmpty()) {
                                    IconButton(onClick = { onQueryChange("") }) {
                                        Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                                    }
                                }
                            },
                        )
                        Box {
                            IconButton(onClick = { filterMenuOpen = true }) {
                                Icon(Icons.Rounded.Tune, contentDescription = "Filter resources")
                            }
                            DropdownMenu(expanded = filterMenuOpen, onDismissRequest = { filterMenuOpen = false }) {
                                Text("Status", style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
                                ResourceView.entries.forEach { option ->
                                    DropdownMenuItem(
                                        text = { Text(resourceViewLabel(option)) },
                                        leadingIcon = { if (resourceView == option) Icon(Icons.Rounded.Check, null) },
                                        onClick = { onViewChange(option); onRequestResults(); filterMenuOpen = false },
                                    )
                                }
                            }
                        }
                        if (compact) {
                            var actionsOpen by remember { mutableStateOf(false) }
                            Box {
                                IconButton(onClick = { actionsOpen = true }) {
                                    Icon(Icons.Rounded.MoreVert, contentDescription = "Add or import resources")
                                }
                                DropdownMenu(actionsOpen, onDismissRequest = { actionsOpen = false }) {
                                    DropdownMenuItem(text = { Text("Add resource") },
                                        onClick = { actionsOpen = false; onNewResource() })
                                    DropdownMenuItem(text = { Text("Import resources") },
                                        onClick = { actionsOpen = false; onImport() })
                                }
                            }
                        } else {
                            IconButton(onClick = onImport) { Icon(Icons.Rounded.FileUpload, contentDescription = "Import resources") }
                            IconButton(onClick = onNewResource) { Icon(Icons.Rounded.Add, contentDescription = "Add resource") }
                        }
                    }
                }
            }
            if (showResults) item {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("${filtered.size} ${if (filtered.size == 1) "resource" else "resources"}",
                        modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                    if (hasFilters) {
                        TextButton(onClick = ::clearFilters,
                            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurface)) { Text("Clear") }
                    }
                }
            }
        }
        if (resources.isNotEmpty() && !showResults) {
            item { Text("Search or choose a block to explore your resources.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
        if (filtered.isEmpty() && (showResults || resources.isEmpty())) {
            item {
                Card(modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                    Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(if (resources.isEmpty()) "Build your practice library" else if (!hasFilters) "No active resources" else "No matching resources",
                            style = MaterialTheme.typography.titleLarge)
                        Text(if (resources.isEmpty()) "Import a generated tablature or add your first practice resource."
                            else "Use Paused, Completed or All resources to review your other resources, or try another search.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Button(onClick = { if (resources.isEmpty()) onNewResource() else { clearFilters(); onViewChange(ResourceView.ALL); onRequestResults() } }) {
                            Text(if (resources.isEmpty()) "Add resource" else "Show all resources")
                        }
                        if (resources.isEmpty()) TextButton(onClick = onImport) { Text("Import resources") }
                    }
                }
            }
        }
        items(filtered, key = SessionResource::id) { resource ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                onClick = { onSelect(resource) },
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            ) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(resource.title, style = MaterialTheme.typography.titleMedium,
                            maxLines = 2, overflow = TextOverflow.Ellipsis)
                        resource.organizationLabel()?.let { Text(it, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                        resource.learningSummaryLabel()?.let {
                            Text("Learning · $it", style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        resource.tags.firstOrNull()?.let { block ->
                            Text(block, style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null)
                }
            }
        }
    }
}

private fun resourceTypeLabel(type: String): String = when (type.uppercase(java.util.Locale.ROOT)) {
    "TAB" -> "Tablature"
    "THEORY" -> "Theory"
    "CHORD" -> "Chords"
    "SNIPPET" -> "Snippet"
    "COLLECTION" -> "Collection"
    "MEDIA" -> "Media"
    else -> type
}

private fun resourceViewLabel(view: ResourceView): String = when (view) {
    ResourceView.ACTIVE -> "Active"
    ResourceView.HIDDEN -> "Paused"
    ResourceView.COMPLETED -> "Completed"
    ResourceView.ALL -> "All resources"
}

@Composable
private fun LibraryBlockShelf(
    resources: List<SessionResource>,
    selectedTag: String?,
    resourceView: ResourceView,
    onSelect: (ResourceView, String?) -> Unit,
) {
    val customBlocks = remember(resources) {
        resources.mapNotNull { it.tags.firstOrNull()?.trim()?.takeIf(String::isNotEmpty) }
            .filterNot { it.equals("Daily", ignoreCase = true) }
            .groupingBy { it }.eachCount().toList().sortedBy { it.first.lowercase(java.util.Locale.ROOT) }
    }
    val dailyCount = remember(resources) { resources.count { it.isDaily() } }
    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        item { LibraryBlockCard("All resources", resources.size, resourceView == ResourceView.ALL && selectedTag == null) { onSelect(ResourceView.ALL, null) } }
        item { LibraryBlockCard("Daily", dailyCount, selectedTag == "__daily__") { onSelect(ResourceView.ALL, "__daily__") } }
        items(customBlocks, key = { it.first }) { (block, count) ->
            LibraryBlockCard(block, count, selectedTag == block) { onSelect(ResourceView.ALL, block) }
        }
    }
}

@Composable
private fun LibraryBlockCard(title: String, count: Int, selected: Boolean, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        modifier = Modifier.width(158.dp).heightIn(min = 92.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (selected) MaterialTheme.colorScheme.primaryContainer
                else MaterialTheme.colorScheme.surfaceContainerLow,
        ),
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text("$count ${if (count == 1) "resource" else "resources"}",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun ResourceViewer(
    resource: SessionResource,
    practiceSummary: () -> ResourcePracticeSummary,
    resources: List<SessionResource>,
    padding: PaddingValues,
    onBack: () -> Unit,
    onEdit: (SessionResource) -> Unit,
    onUpdateBlock: (String?) -> Unit,
    onDelete: () -> Unit,
    onUpdateLearning: (ResourceLearningUpdate) -> Unit,
    onUpdateOrganization: (ResourceOrganizationUpdate) -> Unit,
    onToggleDaily: () -> Unit,
    onPractice: () -> Unit,
) {
    BackHandler(onBack = onBack)
    var confirmDelete by rememberSaveable(resource.id) { mutableStateOf(false) }
    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete resource?") },
            text = { Text("This resource will move to the session trash. Routine blocks linked to it will lose their resource link; your practice history remains saved.") },
            confirmButton = {
                TextButton(onClick = { confirmDelete = false; onDelete() }) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancel") } },
        )
    }
    var resourceTab by rememberSaveable(resource.id) { mutableStateOf("read") }
    LaunchedEffect(resourceTab) {
        if (resourceTab !in setOf("read", "listen", "options")) resourceTab = "options"
    }
    var blockDialogOpen by rememberSaveable(resource.id) { mutableStateOf(false) }
    var blockDraft by rememberSaveable(resource.id) { mutableStateOf(resource.tags.firstOrNull().orEmpty()) }
    if (blockDialogOpen) {
        val availableBlocks = remember(resources) {
            resources.mapNotNull { it.tags.firstOrNull()?.trim()?.takeIf(String::isNotEmpty) }
                .distinct().sortedBy { it.lowercase(java.util.Locale.ROOT) }
        }
        AlertDialog(
            onDismissRequest = { blockDialogOpen = false },
            title = { Text("Move to block") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (availableBlocks.isNotEmpty()) {
                        Text("Existing blocks", style = MaterialTheme.typography.labelLarge)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(availableBlocks, key = { it }) { block ->
                                FilterChip(
                                    selected = blockDraft == block,
                                    onClick = { blockDraft = block },
                                    label = { Text(block, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                )
                            }
                        }
                    }
                    OutlinedTextField(
                        value = blockDraft,
                        onValueChange = { blockDraft = it },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        label = { Text("Block") },
                        supportingText = { Text("Leave empty to remove this resource from its block.") },
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    onUpdateBlock(blockDraft.trim().takeIf(String::isNotEmpty))
                    blockDialogOpen = false
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { blockDialogOpen = false }) { Text("Cancel") } },
        )
    }
    val readState = rememberLazyListState()
    val listenState = rememberLazyListState()
    val optionsState = rememberLazyListState()
    val readingStates = rememberSaveableStateHolder()
    Column(Modifier.fillMaxSize().padding(padding)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back to library")
            }
            Text(resource.title, style = MaterialTheme.typography.titleLarge,
                maxLines = if (LocalDensity.current.fontScale >= 1.3f) 3 else 2, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).padding(end = 8.dp).semantics { heading() })
            IconButton(onClick = onPractice) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = "Practice this resource")
            }
        }
        SectionTabs {
            SectionTab("Score", selected = resourceTab == "read") { resourceTab = "read" }
            SectionTab("Listen", selected = resourceTab == "listen") { resourceTab = "listen" }
            SectionTab("Options & info", selected = resourceTab == "options") { resourceTab = "options" }
        }
        LazyColumn(
            state = when (resourceTab) {
                "options" -> optionsState
                "listen" -> listenState
                else -> readState
            },
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            if (resourceTab == "options") {
                item(key = "resource-controls") {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        ResourceLearningControl(resource, onUpdateLearning, Modifier.fillMaxWidth())
                        HorizontalDivider()
                        ResourceOrganizationControl(resource, onUpdateOrganization, Modifier.fillMaxWidth())
                    }
                }
                item(key = "resource-practice-summary") { ResourcePracticeSummaryPanel(practiceSummary()) }
                item(key = "resource-actions") {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        ResourceOptionRow("Block", resource.tags.firstOrNull() ?: "Unassigned", onClick = {
                            blockDraft = resource.tags.firstOrNull().orEmpty()
                            blockDialogOpen = true
                        })
                        HorizontalDivider()
                        Row(Modifier.fillMaxWidth().toggleable(value = resource.isDaily(),
                            role = Role.Switch, onValueChange = { onToggleDaily() }).heightIn(min = 48.dp).padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            Text("Include in Daily", Modifier.weight(1f))
                            Switch(checked = resource.isDaily(), onCheckedChange = null)
                        }
                        HorizontalDivider()
                        ResourceOptionRow("Edit resource", resourceTypeLabel(resource.type), onClick = { onEdit(resource) })
                    }
                }
                if (resource.type.equals("TAB", ignoreCase = true)) {
                    item(key = "tablature-information") { TabDocumentDetails(resource.content) }
                }
                item(key = "delete") {
                    TextButton(onClick = { confirmDelete = true }) {
                        Text("Delete resource", color = MaterialTheme.colorScheme.error)
                    }
                }
            } else {
                item(key = "resource-reading") {
                    readingStates.SaveableStateProvider(resourceTab) { ResourcePreview(resource, displayMode = resourceTab) }
                }
            }
        }
    }
}

@Composable
fun ResourcePreview(
    resource: SessionResource,
    fullScreenPracticeControls: (@Composable () -> Unit)? = null,
    displayMode: String = "practice",
) {
    when {
        resource.type.equals("TAB", ignoreCase = true) -> {
            val sections = remember(resource) { resource.tabSections() }
            if (sections.isEmpty()) {
                Text("This tablature has no visible sections.")
            } else {
                val tabDocument = resource.content as? JsonObject
                val signature = remember(tabDocument) {
                    (tabDocument?.get("timeSignature") as? kotlinx.serialization.json.JsonPrimitive)?.contentOrNull
                }
                val tuning = remember(tabDocument) {
                    (tabDocument?.get("tuning") as? JsonArray)
                        ?.mapNotNull { (it as? kotlinx.serialization.json.JsonPrimitive)?.contentOrNull }
                        .orEmpty()
                }
                val documentBpm = remember(tabDocument) {
                    (tabDocument?.get("baseBpm") as? kotlinx.serialization.json.JsonPrimitive)?.contentOrNull
                }
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    var showZoom by rememberSaveable(resource.id) { mutableStateOf(false) }
                    var zoom by rememberSaveable(resource.id) { mutableFloatStateOf(1f) }
                    var readerMode by rememberSaveable(resource.id, displayMode) { mutableStateOf(if (displayMode == "listen") "measure" else "score") }
                    var followPreview by rememberSaveable(resource.id, displayMode) { mutableStateOf(displayMode == "listen") }
                    var readingScore by rememberSaveable(resource.id) { mutableStateOf(false) }
                    var selectedBlock by rememberSaveable(resource.id) { androidx.compose.runtime.mutableIntStateOf(0) }
                    var selectedSection by rememberSaveable(resource.id) { androidx.compose.runtime.mutableIntStateOf(0) }
                    var previewPosition by remember(resource.id) { mutableStateOf<TabPreviewPosition?>(null) }
                    val practiceBlocks by remember(sections) { lazy { tabPracticeBlocks(sections) } }
                    val effectiveSection = selectedSection.coerceIn(sections.indices)
                    if (readingScore) {
                        TabReadingSheet(
                            title = resource.title,
                            onClose = { readingScore = false },
                            practiceControls = fullScreenPracticeControls,
                        ) { showDetails, scoreZoom ->
                            items(sections) { section ->
                                TabSectionViewer(section, signature, tuning, scoreZoom, documentBpm, showDetails)
                            }
                        }
                    }
                    if (displayMode != "read") TabAudioPreviewPanel(resource, sections, follow = followPreview, onFollowChange = { enabled ->
                        followPreview = enabled
                        if (enabled) {
                            readerMode = "measure"
                            previewPosition?.let { position ->
                                val measure = position.activeMeasureIndex ?: 0
                                practiceBlocks.indexOfFirst { it.sectionIndex == position.sectionIndex && it.measureIndex == measure }
                                    .takeIf { it >= 0 }?.let { selectedBlock = it }
                            }
                        }
                    }) { position ->
                        previewPosition = position
                        if (position != null) {
                            if (position.playing || followPreview) selectedSection = position.sectionIndex
                            position.activeMeasureIndex?.takeIf { followPreview }?.let { measureIndex ->
                                practiceBlocks.indexOfFirst {
                                    it.sectionIndex == position.sectionIndex && it.measureIndex == measureIndex
                                }.takeIf { it >= 0 }?.let { selectedBlock = it }
                            }
                        }
                    }
                    if (displayMode == "practice") TabDocumentDetails(resource.content)
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Row(Modifier.weight(1f).horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(selected = readerMode == "score", onClick = { readerMode = "score"; followPreview = false }, label = { Text("Score") })
                            FilterChip(selected = readerMode == "measure", onClick = { readerMode = "measure"; followPreview = false }, label = { Text("Measure practice") })
                        }
                        IconButton(onClick = { readingScore = true }) {
                            Icon(Icons.Rounded.Fullscreen, contentDescription = "Open all sections in full screen")
                        }
                        IconButton(onClick = { showZoom = !showZoom }) {
                            Icon(Icons.Rounded.ZoomIn, contentDescription = if (showZoom) "Hide zoom controls" else "Adjust tablature zoom")
                        }
                    }
                    if (readerMode == "score" && sections.size > 1) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(sections.size) { index ->
                                FilterChip(
                                    selected = effectiveSection == index,
                                    onClick = { selectedSection = index },
                                    label = { Text(sections[index].name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                )
                            }
                        }
                    }
                    if (showZoom) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { zoom = (zoom - 0.25f).coerceAtLeast(MIN_SCORE_ZOOM) }, enabled = zoom > MIN_SCORE_ZOOM) {
                                Icon(Icons.Rounded.ZoomOut, contentDescription = "Zoom out tablature")
                            }
                            TextButton(onClick = { zoom = 1f }, modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurface)) {
                                Text("Zoom ${(zoom * 100).toInt()}% · Reset")
                            }
                            IconButton(onClick = { zoom = (zoom + 0.25f).coerceAtMost(MAX_SCORE_ZOOM) }, enabled = zoom < MAX_SCORE_ZOOM) {
                                Icon(Icons.Rounded.ZoomIn, contentDescription = "Zoom in tablature")
                            }
                        }
                    }
                    if (readerMode == "score") {
                        val active = previewPosition?.takeIf { it.sectionIndex == effectiveSection }
                        TabSectionViewer(
                            sections[effectiveSection], signature, tuning, zoom, documentBpm,
                            activeMeasureIndex = active?.activeMeasureIndex,
                            playing = active?.playing == true,
                        )
                    } else {
                        TabPracticeViewer(
                            practiceBlocks, signature, tuning, zoom, documentBpm, selectedBlock,
                            following = followPreview && previewPosition?.playing == true,
                        ) { selectedBlock = it }
                    }
                }
            }
        }
        resource.type.equals("THEORY", ignoreCase = true) -> {
            if (displayMode == "listen") {
                Text("Guitar preview is available for tablature resources.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                SelectionContainer { Text(theoryBody(resource), style = MaterialTheme.typography.bodyLarge) }
            }
        }
        else -> Text("This resource type is preserved and will receive its own viewer in a future iteration.")
    }
}

private fun sectionKindLabel(kind: String): String = when (kind.lowercase(java.util.Locale.ROOT)) {
    "tab" -> "Tablature"
    "arpeggio" -> "Arpeggio"
    "fingerstyle" -> "Fingerstyle"
    "chords" -> "Chords"
    else -> kind
}

@Composable
private fun StudyNotes(notes: String?) {
    if (notes.isNullOrBlank()) return
    var expanded by rememberSaveable(notes) { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        TextButton(onClick = { expanded = !expanded },
            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurface)) {
            Text(if (expanded) "Hide study notes" else "Study notes")
        }
        if (expanded) SelectionContainer { Text(notes, style = MaterialTheme.typography.bodyMedium) }
    }
}

private data class TabPracticeBlock(val sectionIndex: Int, val section: TabSection, val measureIndex: Int?)

private fun tabPracticeBlocks(sections: List<TabSection>): List<TabPracticeBlock> =
    sections.flatMapIndexed { sectionIndex, section ->
        val measures = section.measures.indices.map { TabPracticeBlock(sectionIndex, section, it) }
        if (section.chords.isNotEmpty() || measures.isEmpty()) {
            measures + TabPracticeBlock(sectionIndex, section, null)
        } else measures
    }

@Composable
private fun TabPracticeViewer(
    blocks: List<TabPracticeBlock>,
    signature: String?,
    tuning: List<String>,
    zoom: Float,
    documentBpm: String?,
    selectedBlock: Int,
    following: Boolean = false,
    onSelectBlock: (Int) -> Unit,
) {
    if (blocks.isEmpty()) return
    var showBlockPicker by remember { mutableStateOf(false) }
    if (showBlockPicker) {
        AlertDialog(
            onDismissRequest = { showBlockPicker = false },
            title = { Text("Go to block") },
            text = {
                LazyColumn(Modifier.heightIn(max = 360.dp)) {
                    items(blocks.size) { blockIndex ->
                        val item = blocks[blockIndex]
                        val description = item.measureIndex?.let { "Measure ${it + 1}" }
                            ?: if (item.section.chords.isNotEmpty()) "Chords" else "Section"
                        TextButton(onClick = { onSelectBlock(blockIndex); showBlockPicker = false }, modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurface)) {
                            Text("${blockIndex + 1}. ${item.section.name} · $description", modifier = Modifier.fillMaxWidth())
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showBlockPicker = false },
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurface)) { Text("Close") } },
        )
    }
    val index = selectedBlock.coerceIn(blocks.indices)
    val block = blocks[index]
    val section = block.section
    val measure = block.measureIndex?.let { section.measures[it] }
    val notesByMeasure = remember(section) { section.measures.map(::tabDisplayNotes) }
    val notes = block.measureIndex?.let(notesByMeasure::get).orEmpty()
    var showPima by rememberSaveable(section.id, section.name) { mutableStateOf(true) }
    val length = remember(signature) { tabMeasureLength(signature) }
    val stringCount = remember(section, tuning) {
        tabDisplayStringCount(tuning.size, notesByMeasure.flatten().map { it.string })
    }
    Card(Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                IconButton(onClick = { onSelectBlock(index - 1) }, enabled = !following && index > 0) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous block")
                }
                TextButton(onClick = { showBlockPicker = true }, enabled = !following, modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurface)) {
                    Text((if (following) "Following · " else "") + "Block ${index + 1} of ${blocks.size}", style = MaterialTheme.typography.labelLarge)
                }
                IconButton(onClick = { onSelectBlock(index + 1) }, enabled = !following && index < blocks.lastIndex) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next block")
                }
            }
            LinearProgressIndicator(
                progress = { (index + 1).toFloat() / blocks.size },
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.outlineVariant,
            )
            Text(section.name, style = MaterialTheme.typography.titleMedium)
            Text(listOfNotNull(
                sectionKindLabel(section.kind),
                block.measureIndex?.let { "Measure ${it + 1}" },
                section.bpm?.let { "$it BPM" } ?: documentBpm?.let { "$it BPM" },
            ).joinToString(" · "), style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (measure != null) {
                val measureNumber = requireNotNull(block.measureIndex) + 1
                PimaReadingOptions(notes, showPima, onShowPima = { showPima = it })
                if (length == null) {
                    Text("This time signature cannot be drawn yet. See the note details below.", style = MaterialTheme.typography.bodySmall)
                } else {
                    if (notes.any { it.string !in 1..stringCount || it.beat < 1.0 || it.beat >= 1.0 + length }) {
                        Text("Some notes fall outside the diagram. See the details below.", style = MaterialTheme.typography.bodySmall)
                    }
                    androidx.compose.runtime.key(index) {
                        BoxWithConstraints(Modifier.fillMaxWidth()) {
                            val availableWidth = maxWidth
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                TabMeasureLines(measure, notes, measureNumber, length, stringCount, tuning, zoom, availableWidth, showPima)
                            }
                        }
                    }
                }
                androidx.compose.runtime.key(index) {
                    Column {
                        StudyNotes(section.notes)
                        TabMeasureDetails(measure, measureNumber, initiallyExpanded = length == null || notes.any {
                            it.string !in 1..stringCount || it.beat < 1.0 || it.beat >= 1.0 + length || (it.finger != null && it.pima == null)
                        })
                    }
                }
            } else {
                if (section.chords.isEmpty()) Text("This section has no measures.", style = MaterialTheme.typography.bodyMedium)
                section.chords.forEach { TabChordDetails(it) }
                StudyNotes(section.notes)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TabSectionViewer(
    section: TabSection,
    signature: String?,
    tuning: List<String>,
    zoom: Float,
    documentBpm: String?,
    showDetails: Boolean = true,
    activeMeasureIndex: Int? = null,
    playing: Boolean = false,
) {
    val notesByMeasure = remember(section) { section.measures.map(::tabDisplayNotes) }
    val notes = remember(section) { notesByMeasure.flatten() }
    var showPima by rememberSaveable(section.id, section.name) { mutableStateOf(true) }
    val stringCount = remember(section, tuning) { tabDisplayStringCount(tuning.size, notes.map { it.string }) }
    Card(modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(section.name, style = MaterialTheme.typography.titleMedium)
            PimaReadingOptions(notes, showPima, onShowPima = { showPima = it })
            Text(listOfNotNull(sectionKindLabel(section.kind), section.bpm?.let { "$it BPM" } ?: documentBpm?.let { "$it BPM" })
                .joinToString(" · "), style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            val measureBeats = remember(signature) { tabMeasureLength(signature) }
            if (section.measures.isNotEmpty() && measureBeats == null) {
                Text("This time signature cannot be drawn yet. Note details are shown below.", style = MaterialTheme.typography.bodySmall)
            }
            val outsideDiagram = remember(section, stringCount, measureBeats) {
                measureBeats != null && notes.any { it.string !in 1..stringCount || it.beat < 1.0 || it.beat >= 1.0 + measureBeats }
            }
            if (outsideDiagram) {
                Text("Some notes fall outside this diagram. Open the measure details to see them.", style = MaterialTheme.typography.bodySmall)
            }
            if (section.measures.isNotEmpty() && measureBeats != null) {
                BoxWithConstraints(Modifier.fillMaxWidth()) {
                    val availableWidth = maxWidth
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        section.measures.forEachIndexed { index, measure ->
                            TabMeasureLines(measure, notesByMeasure[index], index + 1, measureBeats, stringCount, tuning, zoom,
                                availableWidth, showPima, highlighted = index == activeMeasureIndex, playing = playing)
                        }
                    }
                }
            }
            if (showDetails) StudyNotes(section.notes)
            section.measures.forEachIndexed { index, measure ->
                val needsDetails = measureBeats == null || notesByMeasure[index].any {
                    it.string !in 1..stringCount || it.beat < 1.0 || it.beat >= 1.0 + measureBeats || (it.finger != null && it.pima == null)
                }
                if (showDetails || needsDetails) {
                    TabMeasureDetails(measure, index + 1, initiallyExpanded = needsDetails)
                }
            }
            if (section.chords.isNotEmpty()) {
                section.chords.forEach { chord -> TabChordDetails(chord) }
            }
        }
    }
}

private fun theoryBody(resource: SessionResource): String = (resource.content as? JsonObject)
    ?.get("body")
    ?.jsonPrimitive
    ?.contentOrNull
    ?: "This theory resource has no text content."
