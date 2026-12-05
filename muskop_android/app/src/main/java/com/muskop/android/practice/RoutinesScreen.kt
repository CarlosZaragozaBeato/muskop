package com.muskop.android.practice

import com.muskop.android.ui.SectionTab
import com.muskop.android.ui.SectionTabs
import android.os.SystemClock
import com.muskop.session.addSeconds
import com.muskop.session.PracticeClock
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.muskop.android.library.TabDocumentDetails
import com.muskop.android.library.ResourcePreview
import com.muskop.session.ActivePracticeSnapshot
import com.muskop.session.ResourceLearningUpdate
import com.muskop.session.PracticeTime
import com.muskop.session.PracticeEntryInput
import com.muskop.session.PracticeRoutine
import com.muskop.session.RoutineEditorInput
import com.muskop.session.RoutineImportBatch
import com.muskop.session.SessionDocument
import com.muskop.session.SessionResource
import com.muskop.session.activePractice
import com.muskop.session.resources
import com.muskop.session.routines
import com.muskop.session.totalMinutes
import java.text.SimpleDateFormat
import java.util.UUID
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.delay
import kotlin.math.max

private const val FREE_PRACTICE = "free"

@Composable
fun RoutinesScreen(
    session: SessionDocument,
    padding: PaddingValues,
    initialTarget: String? = null,
    initialResourceId: String? = null,
    initialRoutineDraft: RoutineEditorInput? = null,
    onInitialTargetConsumed: () -> Unit = {},
    onInitialRoutineDraftConsumed: () -> Unit = {},
    onRecordPractice: (PracticeEntryInput, (Result<Unit>) -> Unit) -> Unit,
    onReviewResourceLearning: (String, ResourceLearningUpdate, (Result<Unit>) -> Unit) -> Unit,
    onSaveActive: (ActivePracticeSnapshot) -> Unit,
    onClearActive: () -> Unit,
    onSaveRoutine: (RoutineEditorInput) -> Unit,
    onImportRoutines: (RoutineImportBatch, (Result<Int>) -> Unit) -> Unit,
    onDeleteRoutine: (String) -> Unit,
    onPracticeModeChanged: (Boolean) -> Unit = {},
    onPracticeFinished: () -> Unit = {},
    onPracticeAbandoned: () -> Unit = {},
    onOpenTuner: () -> Unit = {},
) {
    val routines = remember(session) { session.routines() }
    val resources = remember(session) { session.resources() }
    var returnedSnapshot by rememberSaveable { mutableStateOf<ActivePracticeSnapshot?>(null) }
    val persistedSnapshot = remember(session) { session.activePractice() }
    val stored = returnedSnapshot ?: persistedSnapshot
    var target by rememberSaveable { mutableStateOf<String?>(null) }
    var editingId by rememberSaveable { mutableStateOf<String?>(null) }
    var creatingRoutine by rememberSaveable { mutableStateOf(false) }
    var importOpen by rememberSaveable { mutableStateOf(false) }
    var routineDraft by remember { mutableStateOf<RoutineEditorInput?>(null) }
    var importNotice by rememberSaveable { mutableStateOf<String?>(null) }
    var practiceTarget by rememberSaveable { mutableStateOf<String?>(null) }
    var requestedFreePracticeResourceId by rememberSaveable { mutableStateOf<String?>(null) }

    var reviewEntry by rememberSaveable { mutableStateOf<PracticeEntryInput?>(null) }
    var reviewSnapshot by rememberSaveable { mutableStateOf<ActivePracticeSnapshot?>(null) }

    if (importOpen) {
        RoutineImportDialog(
            resources = resources,
            onReview = { imported ->
                routineDraft = imported
                editingId = null
                creatingRoutine = true
                importOpen = false
            },
            onImport = onImportRoutines,
            onImported = { count ->
                importOpen = false
                importNotice = "$count routines imported"
            },
            onClose = { importOpen = false },
        )
    }

    val inPractice = reviewEntry != null || !creatingRoutine && editingId == null &&
        (target == FREE_PRACTICE || (target != null && practiceTarget == target &&
            routines.any { it.id == target && it.blocks.isNotEmpty() }))
    LaunchedEffect(inPractice) { onPracticeModeChanged(inPractice) }
    DisposableEffect(Unit) { onDispose { onPracticeModeChanged(false) } }

    LaunchedEffect(initialTarget, initialResourceId) {
        if (initialTarget != null) {
            practiceTarget = null
            returnedSnapshot = null
            requestedFreePracticeResourceId = initialResourceId
            target = initialTarget
            onInitialTargetConsumed()
        }
    }
    LaunchedEffect(initialRoutineDraft) {
        if (initialRoutineDraft != null) {
            routineDraft = initialRoutineDraft
            editingId = null
            creatingRoutine = true
            onInitialRoutineDraftConsumed()
        }
    }
    reviewEntry?.let { entry ->
        PracticeSummaryScreen(
            session, entry, padding, onRecordPractice, onReviewResourceLearning,
            onDone = {
                reviewEntry = null
                reviewSnapshot = null
                returnedSnapshot = null
                onPracticeFinished()
            },
            onReturnToPractice = {
                reviewSnapshot?.let { snapshot ->
                    returnedSnapshot = snapshot
                    target = if (snapshot.kind == "free") FREE_PRACTICE else snapshot.routineId
                    practiceTarget = snapshot.routineId
                }
                reviewEntry = null
                reviewSnapshot = null
            },
        )
        return
    }
    fun review(entry: PracticeEntryInput, snapshot: ActivePracticeSnapshot) {
        reviewEntry = entry
        reviewSnapshot = snapshot
        returnedSnapshot = null
        practiceTarget = null
        target = null
    }
    if (creatingRoutine || editingId != null) {
        BackHandler { creatingRoutine = false; editingId = null; routineDraft = null }
        RoutineEditorScreen(
            routine = routines.firstOrNull { it.id == editingId },
            draft = routineDraft.takeIf { editingId == null },
            resources = resources,
            padding = padding,
            onSave = onSaveRoutine,
            onDelete = { routineId ->
                onDeleteRoutine(routineId)
                practiceTarget = null
                target = null
            },
            onBack = { creatingRoutine = false; editingId = null; routineDraft = null },
        )
        return
    }
    when (target) {
        FREE_PRACTICE -> FreePracticeScreen(
            padding = padding,
            resources = resources,
            resume = stored?.takeIf { it.kind == "free" },
            initialResourceId = requestedFreePracticeResourceId,
            onInitialResourceConsumed = { requestedFreePracticeResourceId = null },
            onSave = ::review,
            onPersist = onSaveActive,
            onClear = onClearActive,
            onBack = { returnedSnapshot = null; target = null; onPracticeAbandoned() },
            onOpenTuner = onOpenTuner,
        )
        null -> RoutineList(
            routines = routines,
            active = stored,
            padding = padding,
            onStartRoutine = { target = it.id },
            onStartFree = { target = FREE_PRACTICE },
            onResume = { target = if (it.kind == "free") FREE_PRACTICE else it.routineId },
            onDiscard = onClearActive,
            onCreateRoutine = { routineDraft = null; creatingRoutine = true },
            onImportRoutine = { importOpen = true },
            importNotice = importNotice,
        )
        else -> {
            val routine = routines.firstOrNull { it.id == target }
            if (routine == null) {
                LaunchedEffect(target) { target = null }
            } else if (practiceTarget != routine.id || routine.blocks.isEmpty()) {
                RoutinePreparationScreen(
                    routine = routine,
                    resources = resources.associateBy(SessionResource::id),
                    resume = stored?.takeIf { it.kind == "routine" && it.routineId == routine.id },
                    padding = padding,
                    onStart = { practiceTarget = routine.id },
                    onEdit = { routineDraft = null; editingId = routine.id },
                    onBack = { returnedSnapshot = null; target = null },
                )
            } else {
                RoutinePracticeScreen(
                    routine = routine,
                    resources = resources.associateBy(SessionResource::id),
                    resume = stored?.takeIf { it.kind == "routine" && it.routineId == routine.id },
                    padding = padding,
                    onSave = ::review,
                    initiallyPaused = returnedSnapshot != null,
                    onPersist = onSaveActive,
                    onClear = onClearActive,
                    onBack = { returnedSnapshot = null; practiceTarget = null; target = null; onPracticeAbandoned() },
                    onOpenTuner = onOpenTuner,
                )
            }
        }
    }
}

@Composable
private fun RoutineList(
    routines: List<PracticeRoutine>,
    active: ActivePracticeSnapshot?,
    padding: PaddingValues,
    onStartRoutine: (PracticeRoutine) -> Unit,
    onStartFree: () -> Unit,
    onResume: (ActivePracticeSnapshot) -> Unit,
    onDiscard: () -> Unit,
    onCreateRoutine: () -> Unit,
    onImportRoutine: () -> Unit,
    importNotice: String?,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(padding),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        importNotice?.let { notice ->
            item {
                Text(
                    notice,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
        active?.let { snapshot ->
            item {
                PendingPracticeCard(
                    snapshot = snapshot,
                    canResume = snapshot.kind == "free" ||
                        (snapshot.kind == "routine" && routines.any {
                            it.id == snapshot.routineId && it.blocks.isNotEmpty()
                        }),
                    onResume = onResume,
                    onDiscard = onDiscard,
                )
            }
        }
        item {
            Card(
                onClick = onStartFree,
                enabled = active == null || active.kind == "free",
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Icon(Icons.Rounded.Bolt, contentDescription = null)
                    Column(Modifier.weight(1f)) {
                        Text("Free practice", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Text(if (active?.kind == "routine") "Finish or discard the pending routine first" else "Play at your own pace", style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null)
                }
            }
        }
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Your routines", style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.weight(1f).semantics { heading() })
                FilledIconButton(onClick = onImportRoutine) {
                    Icon(Icons.Rounded.FileUpload, contentDescription = "Import routine")
                }
                Spacer(Modifier.width(8.dp))
                FilledIconButton(onClick = onCreateRoutine) {
                    Icon(Icons.Rounded.Add, contentDescription = "Create routine")
                }
            }
        }
        if (routines.isEmpty()) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                    Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Build your first routine", style = MaterialTheme.typography.titleMedium)
                        Text("Organize your practice into blocks, at your own pace.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Button(onClick = onCreateRoutine) {
                            Icon(Icons.Rounded.Add, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Create routine")
                        }
                    }
                }
            }
        }
        items(routines, key = PracticeRoutine::id) { routine ->
            Card(
                onClick = { onStartRoutine(routine) },
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Icon(Icons.AutoMirrored.Rounded.QueueMusic, contentDescription = null)
                        Column(Modifier.weight(1f)) {
                            Text(routine.name, style = MaterialTheme.typography.titleMedium,
                                maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Text(
                                "${routine.blocks.size} blocks · ${routine.totalMinutes()} min",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null)
                    }
                    routine.category?.takeIf(String::isNotBlank)?.let {
                        Text(it, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    routine.description?.takeIf(String::isNotBlank)?.let {
                        Text(it, style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

@Composable
private fun PendingPracticeCard(
    snapshot: ActivePracticeSnapshot,
    canResume: Boolean,
    onResume: (ActivePracticeSnapshot) -> Unit,
    onDiscard: () -> Unit,
) {
    val secondsLeft = snapshot.secondsLeft
    val detail = if (!canResume) {
        "This routine is unavailable or has no blocks. You can discard the saved practice."
    } else if (snapshot.kind == "routine" && secondsLeft != null) {
        "Block ${snapshot.blockIndex + 1} · ${formatDuration(secondsLeft)} remaining"
    } else {
        "${formatDuration(snapshot.elapsedBySkillSeconds.values.sum())} practiced"
    }
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(Icons.Rounded.Restore, contentDescription = null)
                Column(Modifier.weight(1f)) {
                    Text("Continue where you left off", fontWeight = FontWeight.SemiBold)
                    Text(snapshot.routineName, style = MaterialTheme.typography.titleMedium)
                    Text(detail, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Button(
                    onClick = { onResume(snapshot) },
                    enabled = canResume,
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Continue practice") }
                TextButton(onClick = onDiscard) { Text("Discard") }
            }
        }
    }
}

@Composable
private fun FreePracticeScreen(
    padding: PaddingValues,
    resources: List<SessionResource>,
    resume: ActivePracticeSnapshot?,
    initialResourceId: String?,
    onInitialResourceConsumed: () -> Unit,
    onSave: (PracticeEntryInput, ActivePracticeSnapshot) -> Unit,
    onPersist: (ActivePracticeSnapshot) -> Unit,
    onClear: () -> Unit,
    onBack: () -> Unit,
    onOpenTuner: () -> Unit,
) {
    var skill by rememberSaveable { mutableStateOf(resume?.skill ?: "general") }
    var running by rememberSaveable { mutableStateOf(false) }
    var time by rememberSaveable { mutableStateOf(PracticeTime(resume?.elapsedBySkillSeconds.orEmpty(), resume?.resourceSeconds.orEmpty(), resume?.resourceLastPracticedAt.orEmpty())) }
    val practiceId = rememberSaveable { resume?.practiceId ?: UUID.randomUUID().toString() }
    val elapsed = time.skillSeconds.values.sum()
    var selectedResourceId by rememberSaveable(practiceId) { mutableStateOf(resume?.selectedResourceId) }
    var section by rememberSaveable(practiceId) {
        mutableStateOf(if (selectedResourceId != null && resume?.showResource != false) PracticeSection.Score else PracticeSection.Session)
    }
    val selectedResource = resources.firstOrNull { it.id == selectedResourceId }
    fun snapshot() = ActivePracticeSnapshot("free", FREE_PRACTICE, "Free practice", skill, 0, null, time.skillSeconds,
        practiceId, time.resourceSeconds, time.resourceLastPracticedAt, selectedResourceId, section != PracticeSection.Session)
    val clock = remember(practiceId) { PracticeClock(SystemClock::elapsedRealtime).apply { if (running) start() } }
    fun syncTime(pause: Boolean = false) {
        val seconds = clock.takeSeconds(pause)
        if (seconds > 0) time = time.addSeconds(skill, selectedResource?.id, seconds = seconds)
    }
    val persistOnDispose = remember { mutableStateOf(true) }
    val checkpoint by rememberUpdatedState {
        syncTime(pause = true)
        if (time.totalSeconds > 0) onPersist(snapshot())
    }

    LaunchedEffect(initialResourceId, resources) {
        if (initialResourceId != null) {
            if (resources.any { it.id == initialResourceId }) {
                syncTime()
                selectedResourceId = initialResourceId
                section = PracticeSection.Score
            }
            onInitialResourceConsumed()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            if (persistOnDispose.value) checkpoint()
        }
    }
    val refreshClock by rememberUpdatedState { syncTime() }
    LaunchedEffect(running) {
        while (running) {
            delay(1_000)
            refreshClock()
        }
    }
    LaunchedEffect(skill, selectedResourceId, section != PracticeSection.Session) {
        if (elapsed > 0 && persistOnDispose.value) onPersist(snapshot())
    }
    LaunchedEffect(elapsed / 15) {
        if (elapsed >= 15 && persistOnDispose.value) onPersist(snapshot())
    }

    fun leavePending() {
        syncTime(pause = true)
        running = false
        persistOnDispose.value = false
        if (time.totalSeconds > 0) onPersist(snapshot()) else if (resume != null) onClear()
        onBack()
    }
    fun finishPractice() {
        syncTime(pause = true)
        running = false
        persistOnDispose.value = false
        val elapsed = time.totalSeconds
        if (elapsed > 0) {
            val minutes = max(1, elapsed / 60)
            onSave(
                PracticeEntryInput(
                    todayKey(), FREE_PRACTICE, "Free practice", minutes, false,
                    distributeMinutes(time.skillSeconds, minutes),
                    seconds = elapsed,
                    id = practiceId, resourceSeconds = time.resourceSeconds, resourceLastPracticedAt = time.resourceLastPracticedAt,
                ),
                snapshot(),
            )
        } else {
            if (resume != null) onClear()
            onBack()
        }
    }

    PausePracticeOnBackground {
        syncTime(pause = true)
        running = false
        if (persistOnDispose.value && time.totalSeconds > 0) onPersist(snapshot())
    }
    BackHandler(onBack = ::leavePending)
    val timerControls: @Composable () -> Unit = {
        PracticeControls(
            timer = formatDuration(elapsed),
            status = "Practice time",
            running = running,
            primaryLabel = if (running) "Pause" else if (elapsed > 0) "Continue" else "Start",
            onToggle = {
                val wasRunning = running
                if (wasRunning) syncTime(pause = true) else clock.start()
                running = !wasRunning
                onPersist(snapshot())
            },
            onFinish = ::finishPractice,
            finishEnabled = elapsed > 0,
        )
    }
    PracticeLayout(
        padding = padding,
        title = "Free practice",
        subtitle = if (running) "Practicing" else if (elapsed > 0) "Paused" else "Ready",
        onBack = ::leavePending,
        onOpenTuner = onOpenTuner,
        controls = {
            MetronomePanel()
            timerControls()
        },
    ) { contentModifier ->
        PracticeSections(contentModifier, selectedResource, section, { section = it }, timerControls) {
            PracticeResourceChooser(
                resources = resources,
                selected = selectedResource,
                onSelect = {
                    syncTime()
                    selectedResourceId = it?.id
                    section = if (it == null) PracticeSection.Session else PracticeSection.Score
                },
            )
            if (selectedResource == null && selectedResourceId != null) {
                Text("Previously selected resource unavailable. Choose another to record its practice time.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text("Practice focus", style = MaterialTheme.typography.titleMedium)
            SkillPicker(skill) { syncTime(); skill = it }
        }
    }
}

@Composable
private fun RoutinePracticeScreen(
    routine: PracticeRoutine,
    resources: Map<String, SessionResource>,
    resume: ActivePracticeSnapshot?,
    padding: PaddingValues,
    initiallyPaused: Boolean = false,
    onSave: (PracticeEntryInput, ActivePracticeSnapshot) -> Unit,
    onPersist: (ActivePracticeSnapshot) -> Unit,
    onClear: () -> Unit,
    onBack: () -> Unit,
    onOpenTuner: () -> Unit,
) {
    var blockIndex by rememberSaveable(routine.id) {
        mutableStateOf((resume?.blockIndex ?: 0).coerceIn(0, routine.blocks.lastIndex))
    }
    var running by rememberSaveable {
        mutableStateOf(!initiallyPaused && (resume?.let {
            !(it.secondsLeft == 0 && it.blockIndex >= routine.blocks.lastIndex)
        } ?: true))
    }
    var secondsLeft by rememberSaveable(routine.id) {
        mutableStateOf(resume?.secondsLeft ?: routine.blocks[blockIndex].minutes * 60)
    }
    var time by rememberSaveable(routine.id) { mutableStateOf(PracticeTime(resume?.elapsedBySkillSeconds.orEmpty(), resume?.resourceSeconds.orEmpty(), resume?.resourceLastPracticedAt.orEmpty())) }
    val practiceId = rememberSaveable(routine.id) { resume?.practiceId ?: UUID.randomUUID().toString() }
    var finished by rememberSaveable {
        mutableStateOf(
            resume?.let { snapshot ->
                snapshot.secondsLeft == 0 &&
                    snapshot.blockIndex.coerceIn(0, routine.blocks.lastIndex) == routine.blocks.lastIndex
            } == true,
        )
    }
    var showFinishDialog by rememberSaveable { mutableStateOf(false) }
    val displayedBlockIndex = blockIndex
    val block = routine.blocks[displayedBlockIndex]
    fun snapshot() = ActivePracticeSnapshot(
        "routine", routine.id, routine.name, null, blockIndex, secondsLeft, time.skillSeconds,
        practiceId, time.resourceSeconds, time.resourceLastPracticedAt,
    )
    val clock = remember(practiceId) { PracticeClock(SystemClock::elapsedRealtime).apply { if (running) start() } }
    fun syncTime(pause: Boolean = false) {
        var due = clock.takeSeconds(pause)
        while (due > 0 && !finished) {
            val current = routine.blocks[blockIndex]
            val consumed = minOf(due, secondsLeft.coerceAtLeast(0))
            if (consumed > 0) {
                time = time.addSeconds(current.skill ?: "general", current.resourceId?.takeIf(resources::containsKey), seconds = consumed)
                secondsLeft -= consumed
                due -= consumed
            }
            if (secondsLeft <= 0) {
                if (blockIndex == routine.blocks.lastIndex) {
                    finished = true
                    running = false
                    clock.takeSeconds(pause = true)
                } else {
                    blockIndex++
                    secondsLeft = routine.blocks[blockIndex].minutes * 60
                }
            }
        }
    }
    val persistOnDispose = remember { mutableStateOf(true) }
    val checkpoint by rememberUpdatedState {
        syncTime(pause = true)
        if (time.totalSeconds > 0) onPersist(snapshot())
    }
    DisposableEffect(Unit) {
        onDispose { if (persistOnDispose.value) checkpoint() }
    }
    val refreshClock by rememberUpdatedState { syncTime() }
    LaunchedEffect(running) {
        while (running) {
            delay(1_000)
            refreshClock()
        }
    }
    LaunchedEffect(time.totalSeconds / 15) {
        if (time.totalSeconds >= 15 && persistOnDispose.value) onPersist(snapshot())
    }
    LaunchedEffect(blockIndex) {
        if (time.totalSeconds > 0 && persistOnDispose.value) onPersist(snapshot())
    }

    fun leavePending() {
        syncTime(pause = true)
        running = false
        persistOnDispose.value = false
        if (time.skillSeconds.isNotEmpty()) onPersist(snapshot()) else onClear()
        onBack()
    }
    fun finishPractice(completed: Boolean) {
        syncTime(pause = true)
        running = false
        persistOnDispose.value = false
        val totalSeconds = time.skillSeconds.values.sum()
        if (totalSeconds > 0) {
            val minutes = max(1, totalSeconds / 60)
            onSave(
                PracticeEntryInput(
                    todayKey(), routine.id, routine.name, minutes, completed,
                    distributeMinutes(time.skillSeconds, minutes),
                    seconds = totalSeconds,
                    id = practiceId, resourceSeconds = time.resourceSeconds, resourceLastPracticedAt = time.resourceLastPracticedAt,
                ),
                snapshot(),
            )
        } else {
            onClear()
            onBack()
        }
    }

    PausePracticeOnBackground {
        syncTime(pause = true)
        running = false
        if (persistOnDispose.value && time.totalSeconds > 0) onPersist(snapshot())
    }
    BackHandler(onBack = ::leavePending)
    if (showFinishDialog) {
        AlertDialog(
            onDismissRequest = { showFinishDialog = false },
            title = { Text("Save partial practice?") },
            text = { Text("Your practiced time will be saved. This routine will remain incomplete.") },
            confirmButton = {
                TextButton(onClick = { showFinishDialog = false; finishPractice(false) }) { Text("Save practice") }
            },
            dismissButton = {
                TextButton(onClick = { showFinishDialog = false }) { Text("Keep practicing") }
            },
        )
    }
    val timerControls: @Composable () -> Unit = {
        PracticeControls(
            timer = formatDuration(secondsLeft),
            status = if (finished) {
                "Routine complete"
            } else {
                "Block ${blockIndex + 1}/${routine.blocks.size} · ${if (running) "Remaining" else "Paused"}"
            },
            running = running,
            primaryLabel = if (finished) "Save practice" else if (running) "Pause" else "Continue",
            onToggle = {
                val wasRunning = running
                if (wasRunning) syncTime(pause = true) else clock.start()
                running = !wasRunning
                onPersist(snapshot())
            },
            onFinish = {
                syncTime(pause = true)
                if (finished) finishPractice(true) else {
                    running = false
                    onPersist(snapshot())
                    showFinishDialog = true
                }
            },
            finishEnabled = time.skillSeconds.values.sum() > 0,
            finished = finished,
            onPrevious = {
                syncTime()
                if (!finished && blockIndex == displayedBlockIndex && blockIndex > 0) {
                    blockIndex -= 1
                    secondsLeft = routine.blocks[blockIndex].minutes * 60
                }
            },
            previousEnabled = blockIndex > 0,
            onNext = next@{
                syncTime()
                if (finished || blockIndex != displayedBlockIndex) return@next
                if (blockIndex == routine.blocks.lastIndex) {
                    clock.takeSeconds(pause = true)
                    running = false
                    secondsLeft = 0
                    finished = true
                } else {
                    blockIndex += 1
                    secondsLeft = routine.blocks[blockIndex].minutes * 60
                }
            },
            nextDescription = if (blockIndex == routine.blocks.lastIndex) "Complete routine" else "Next block",
        )
    }
    PracticeLayout(
        padding = padding,
        title = routine.name,
        subtitle = "Block ${blockIndex + 1} of ${routine.blocks.size}",
        onBack = ::leavePending,
        onOpenTuner = onOpenTuner,
        controls = {
            MetronomePanel(initialBpm = block.bpm)
            timerControls()
        },
    ) { contentModifier ->
        key(blockIndex) {
            val resource = block.resourceId?.let(resources::get)
            var section by rememberSaveable {
                mutableStateOf(if (resource == null) PracticeSection.Session else PracticeSection.Score)
            }
            PracticeSections(contentModifier, resource, section, { section = it }, timerControls) {
                Text(block.name, style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.semantics { heading() })
                block.notes?.takeIf { it.isNotBlank() }?.let { Text(it) }
                if (resource == null) {
                    PracticeFocusPanel(
                        time = formatDuration(secondsLeft),
                        label = "Time remaining",
                        status = if (finished) "Complete" else if (running) "Practicing" else "Paused",
                        progress = if (block.minutes > 0) 1f - secondsLeft.toFloat() / (block.minutes * 60) else null,
                    )
                    if (block.resourceId != null) Text("Linked resource unavailable.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    Text(resource.title, style = MaterialTheme.typography.titleMedium)
                }
            }
        }
    }
}

private enum class PracticeSection { Session, Score, Listen }

@Composable
private fun PracticeSections(
    modifier: Modifier,
    resource: SessionResource?,
    selected: PracticeSection,
    onSelect: (PracticeSection) -> Unit,
    timerControls: @Composable () -> Unit,
    sessionContent: @Composable () -> Unit,
) {
    val canListen = resource?.type.equals("TAB", ignoreCase = true)
    val current = when {
        resource == null -> PracticeSection.Session
        selected == PracticeSection.Listen && !canListen -> PracticeSection.Score
        else -> selected
    }
    Column(modifier) {
        SectionTabs {
            PracticeSection.entries.forEach { section ->
                val enabled = when (section) {
                    PracticeSection.Session -> true
                    PracticeSection.Score -> resource != null
                    PracticeSection.Listen -> canListen
                }
                val label = if (section == PracticeSection.Score && resource != null && !canListen) "Read" else section.name
                SectionTab(label, selected = current == section, enabled = enabled) { onSelect(section) }
            }
        }
        key(resource?.id) {
            val views = rememberSaveableStateHolder()
            views.SaveableStateProvider(current.name) {
                LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (current == PracticeSection.Session) {
                        item { Column(verticalArrangement = Arrangement.spacedBy(12.dp)) { sessionContent() } }
                        if (canListen && resource != null) item { TabDocumentDetails(resource.content) }
                    } else if (resource != null) {
                        item { Text(resource.title, style = MaterialTheme.typography.titleMedium) }
                        item {
                            ResourcePreview(resource, fullScreenPracticeControls = timerControls,
                                displayMode = if (current == PracticeSection.Listen) "listen" else "read")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SkillPicker(selected: String, onSelect: (String) -> Unit) {
    val skills = practiceSkills
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        skills.forEach { (id, label) ->
            FilterChip(selected = selected == id, onClick = { onSelect(id) }, label = { Text(label) })
        }
    }
}

private val practiceSkills = listOf(
    "general" to "General", "arpegios" to "Arpeggios", "cambios-acordes" to "Chord changes",
    "patrones" to "Patterns", "velocidad" to "Speed", "tecnica" to "Technique",
    "repertorio" to "Repertoire",
)

private fun formatDuration(seconds: Int): String {
    val normalized = seconds.coerceAtLeast(0)
    return "${normalized / 60}:${(normalized % 60).toString().padStart(2, '0')}"
}

private fun distributeMinutes(secondsBySkill: Map<String, Int>, totalMinutes: Int): Map<String, Int> {
    val totalSeconds = secondsBySkill.values.sum().coerceAtLeast(1)
    val base = secondsBySkill.mapValues { (_, seconds) -> seconds * totalMinutes / totalSeconds }.toMutableMap()
    var remaining = totalMinutes - base.values.sum()
    val byRemainder = secondsBySkill.keys.sortedByDescending { skill ->
        (secondsBySkill.getValue(skill) * totalMinutes) % totalSeconds
    }
    var index = 0
    while (remaining > 0 && byRemainder.isNotEmpty()) {
        val skill = byRemainder[index % byRemainder.size]
        base[skill] = base.getValue(skill) + 1
        remaining -= 1
        index += 1
    }
    return base.filterValues { it > 0 }
}

private fun todayKey(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
