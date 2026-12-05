package com.muskop.android.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.muskop.android.R
import com.muskop.android.library.LibraryScreen
import com.muskop.android.practice.RoutinesScreen
import com.muskop.android.progress.ProgressScreen
import com.muskop.android.session.SessionUiState
import com.muskop.android.tuner.TunerDialog
import com.muskop.session.ActivePracticeSnapshot
import com.muskop.session.PracticeEntryInput
import com.muskop.session.PracticeGoals
import com.muskop.session.MusicalAssessmentInput
import com.muskop.session.ResourceImportBatch
import com.muskop.session.ResourceEditorInput
import com.muskop.session.ResourceOrganizationUpdate
import com.muskop.session.ResourceLearningUpdate
import com.muskop.session.RoutineEditorInput
import com.muskop.session.RoutineImportBatch
import com.muskop.session.SessionDocument
import com.muskop.session.StudyBlockInput
import com.muskop.session.DEFAULT_TUNER_TUNING_ID
import com.muskop.session.tunerTuningId

private const val FREE_PRACTICE_TARGET = "free"

private enum class Destination(val label: String, val icon: ImageVector) {
    Home("Home", Icons.Rounded.Home),
    Routines("Practice", Icons.AutoMirrored.Rounded.QueueMusic),
    Library("Library", Icons.Rounded.LibraryMusic),
    Progress("Progress", Icons.Rounded.BarChart),
    Settings("Settings", Icons.Rounded.Settings),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MuskopApp(
    state: SessionUiState,
    onCreateSession: (String) -> Unit,
    onImportSession: () -> Unit,
    onExportSession: () -> Unit,
    onRetry: () -> Unit,
    onRecordPractice: (PracticeEntryInput, (Result<Unit>) -> Unit) -> Unit,
    onReviewResourceLearning: (String, ResourceLearningUpdate, (Result<Unit>) -> Unit) -> Unit,
    onSaveActivePractice: (ActivePracticeSnapshot) -> Unit,
    onClearActivePractice: () -> Unit,
    onSaveRoutine: (RoutineEditorInput) -> Unit,
    onImportRoutines: (RoutineImportBatch, (Result<Int>) -> Unit) -> Unit,
    onDeleteRoutine: (String) -> Unit,
    onSavePracticeGoals: (PracticeGoals) -> Unit,
    onSaveMusicalAssessment: (MusicalAssessmentInput) -> Unit,
    onSaveResource: (ResourceEditorInput) -> Unit,
    onImportResources: (ResourceImportBatch, (Result<Int>) -> Unit) -> Unit,
    onDeleteResource: (String) -> Unit,
    onDeleteCompletedResources: (Set<String>, (Result<Unit>) -> Unit) -> Unit,
    onUpdateResourceLearning: (String, ResourceLearningUpdate) -> Unit,
    onUpdateResourceOrganization: (String, ResourceOrganizationUpdate) -> Unit,
    onSaveStudyBlock: (StudyBlockInput) -> Unit,
    onDeleteStudyBlock: (String) -> Unit,
    onSaveTunerTuning: (String) -> Unit,
) {
    var destination by rememberSaveable { mutableStateOf(Destination.Home) }
    var pendingPractice by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingPracticeResource by rememberSaveable { mutableStateOf<String?>(null) }
    var returnStudyBlockId by rememberSaveable { mutableStateOf<String?>(null) }
    var returnStudyStageId by rememberSaveable { mutableStateOf<String?>(null) }
    var practiceUiActive by remember { mutableStateOf(false) }
    var tunerOpen by rememberSaveable { mutableStateOf(false) }
    val practiceMode = practiceUiActive && destination == Destination.Routines && state is SessionUiState.Ready

    Scaffold(
        topBar = {
            if (!practiceMode) {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Image(
                                painter = painterResource(R.drawable.muskop_brand),
                                contentDescription = null,
                                modifier = Modifier.height(36.dp).width(36.dp),
                                contentScale = ContentScale.Fit,
                            )
                            Spacer(Modifier.width(10.dp))
                            val title = if (state is SessionUiState.Ready && destination != Destination.Home) destination.label else "Muskop"
                            Text(title, style = MaterialTheme.typography.headlineSmall)
                        }
                    },
                )
            }
        },
        bottomBar = {
            if (state is SessionUiState.Ready && !practiceMode) {
                NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
                    Destination.entries.filter { it != Destination.Routines }.forEach { item ->
                        NavigationBarItem(
                            selected = destination == item,
                            onClick = { destination = item },
                            colors = NavigationBarItemDefaults.colors(
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            ),
                            icon = { Icon(item.icon, contentDescription = null) },
                            label = { Text(item.label) },
                        )
                    }
                }
            }
        },
    ) { padding ->
        when (state) {
            SessionUiState.Loading -> LoadingContent(padding)
            SessionUiState.Empty -> WelcomeContent(padding, onCreateSession, onImportSession)
            is SessionUiState.Ready -> DestinationContent(
                padding = padding,
                destination = destination,
                session = state.session,
                pendingPractice = pendingPractice,
                pendingPracticeResource = pendingPracticeResource,
                requestedStudyBlockId = returnStudyBlockId.takeIf { destination == Destination.Library },
                requestedStudyStageId = returnStudyStageId.takeIf { destination == Destination.Library },
                onStartPractice = { target ->
                    returnStudyBlockId = null
                    returnStudyStageId = null
                    pendingPractice = target
                    pendingPracticeResource = null
                    destination = Destination.Routines
                },
                onStartResourcePractice = { resourceId ->
                    returnStudyBlockId = null
                    returnStudyStageId = null
                    pendingPractice = FREE_PRACTICE_TARGET
                    pendingPracticeResource = resourceId
                    destination = Destination.Routines
                },
                onPracticeConsumed = {
                    pendingPractice = null
                    pendingPracticeResource = null
                },
                onStartStudyBlockPractice = { resourceId, blockId, stageId ->
                    returnStudyBlockId = blockId
                    returnStudyStageId = stageId
                    pendingPractice = FREE_PRACTICE_TARGET
                    pendingPracticeResource = resourceId
                    destination = Destination.Routines
                },
                onPracticeFinished = {
                    if (returnStudyBlockId != null) destination = Destination.Library
                },
                onStudyBlockTargetConsumed = {
                    returnStudyBlockId = null
                    returnStudyStageId = null
                },
                onPracticeModeChanged = { practiceUiActive = it },
                onOpenTuner = { tunerOpen = true },
                onImportSession = onImportSession,
                onExportSession = onExportSession,
                onRecordPractice = onRecordPractice,
                onReviewResourceLearning = onReviewResourceLearning,
                onSaveActivePractice = onSaveActivePractice,
                onClearActivePractice = onClearActivePractice,
                onSaveRoutine = onSaveRoutine,
                onImportRoutines = onImportRoutines,
                onDeleteRoutine = onDeleteRoutine,
                onSavePracticeGoals = onSavePracticeGoals,
                onSaveMusicalAssessment = onSaveMusicalAssessment,
                onSaveResource = onSaveResource,
                onImportResources = onImportResources,
                onDeleteResource = onDeleteResource,
                onDeleteCompletedResources = onDeleteCompletedResources,
                onUpdateResourceLearning = onUpdateResourceLearning,
                onUpdateResourceOrganization = onUpdateResourceOrganization,
                onSaveStudyBlock = onSaveStudyBlock,
                onDeleteStudyBlock = onDeleteStudyBlock,
            )
            is SessionUiState.Error -> ErrorContent(padding, state, onImportSession, onRetry)
        }
    }
    if (tunerOpen) {
        val readySession = (state as? SessionUiState.Ready)?.session
        TunerDialog(
            selectedTuningId = readySession?.tunerTuningId()
                ?: DEFAULT_TUNER_TUNING_ID,
            onSelectTuning = onSaveTunerTuning,
            onClose = { tunerOpen = false },
        )
    }
}

@Composable
private fun DestinationContent(
    padding: PaddingValues,
    destination: Destination,
    session: SessionDocument,
    pendingPractice: String?,
    pendingPracticeResource: String?,
    requestedStudyBlockId: String?,
    requestedStudyStageId: String?,
    onStartPractice: (String) -> Unit,
    onStartResourcePractice: (String) -> Unit,
    onPracticeConsumed: () -> Unit,
    onStartStudyBlockPractice: (String, String, String) -> Unit,
    onPracticeFinished: () -> Unit,
    onStudyBlockTargetConsumed: () -> Unit,
    onPracticeModeChanged: (Boolean) -> Unit,
    onOpenTuner: () -> Unit,
    onImportSession: () -> Unit,
    onExportSession: () -> Unit,
    onRecordPractice: (PracticeEntryInput, (Result<Unit>) -> Unit) -> Unit,
    onReviewResourceLearning: (String, ResourceLearningUpdate, (Result<Unit>) -> Unit) -> Unit,
    onSaveActivePractice: (ActivePracticeSnapshot) -> Unit,
    onClearActivePractice: () -> Unit,
    onSaveRoutine: (RoutineEditorInput) -> Unit,
    onImportRoutines: (RoutineImportBatch, (Result<Int>) -> Unit) -> Unit,
    onDeleteRoutine: (String) -> Unit,
    onSavePracticeGoals: (PracticeGoals) -> Unit,
    onSaveMusicalAssessment: (MusicalAssessmentInput) -> Unit,
    onSaveResource: (ResourceEditorInput) -> Unit,
    onImportResources: (ResourceImportBatch, (Result<Int>) -> Unit) -> Unit,
    onDeleteResource: (String) -> Unit,
    onDeleteCompletedResources: (Set<String>, (Result<Unit>) -> Unit) -> Unit,
    onUpdateResourceLearning: (String, ResourceLearningUpdate) -> Unit,
    onUpdateResourceOrganization: (String, ResourceOrganizationUpdate) -> Unit,
    onSaveStudyBlock: (StudyBlockInput) -> Unit,
    onDeleteStudyBlock: (String) -> Unit,
) {
    when (destination) {
        Destination.Home -> HomeScreen(session, padding, onStartPractice, onStartResourcePractice, onOpenTuner)
        Destination.Routines -> RoutinesScreen(
            session = session,
            padding = padding,
            initialTarget = pendingPractice,
            initialResourceId = pendingPracticeResource,
            onInitialTargetConsumed = onPracticeConsumed,
            onPracticeModeChanged = onPracticeModeChanged,
            onRecordPractice = onRecordPractice,
            onReviewResourceLearning = onReviewResourceLearning,
            onSaveActive = onSaveActivePractice,
            onClearActive = onClearActivePractice,
            onSaveRoutine = onSaveRoutine,
            onImportRoutines = onImportRoutines,
            onDeleteRoutine = onDeleteRoutine,
            onPracticeFinished = onPracticeFinished,
            onPracticeAbandoned = onStudyBlockTargetConsumed,
            onOpenTuner = onOpenTuner,
        )
        Destination.Library -> LibraryScreen(
            session = session,
            padding = padding,
            onSaveResource = onSaveResource,
            onDeleteResource = onDeleteResource,
            onUpdateResourceLearning = onUpdateResourceLearning,
            onUpdateResourceOrganization = onUpdateResourceOrganization,
            onImportResources = onImportResources,
            onPracticeResource = onStartResourcePractice,
            onSaveStudyBlock = onSaveStudyBlock,
            onDeleteStudyBlock = onDeleteStudyBlock,
            requestedStudyBlockId = requestedStudyBlockId,
            requestedStudyStageId = requestedStudyStageId,
            onStudyBlockTargetConsumed = onStudyBlockTargetConsumed,
            onPracticeStudyItem = onStartStudyBlockPractice,
        )
        Destination.Progress -> ProgressScreen(session, padding, onSavePracticeGoals, onSaveMusicalAssessment)
        Destination.Settings -> SettingsScreen(
            session = session,
            padding = padding,
            onImportSession = onImportSession,
            onExportSession = onExportSession,
            onDeleteResource = onDeleteResource,
            onDeleteCompletedResources = onDeleteCompletedResources,
            onUpdateResourceOrganization = onUpdateResourceOrganization,
        )
    }
}

@Composable
private fun LoadingContent(padding: PaddingValues) {
    Column(
        modifier = Modifier.fillMaxSize().padding(padding),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) { CircularProgressIndicator() }
}

@Composable
private fun WelcomeContent(
    padding: PaddingValues,
    onCreateSession: (String) -> Unit,
    onImportSession: () -> Unit,
) {
    var username by remember { mutableStateOf("") }
    Column(
        modifier = Modifier.fillMaxSize().padding(padding).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text("Your guitar practice, in your files", style = MaterialTheme.typography.headlineSmall)
        Text("Create a local session or import an existing one.")
        OutlinedTextField(
            value = username,
            onValueChange = { username = it },
            label = { Text("Session name") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
        )
        Button(onClick = { onCreateSession(username) }, enabled = username.isNotBlank()) {
            Text("Create session")
        }
        Button(onClick = onImportSession) { Text("Import session") }
    }
}

@Composable
private fun ErrorContent(
    padding: PaddingValues,
    state: SessionUiState.Error,
    onImportSession: () -> Unit,
    onRetry: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxSize().padding(padding).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text("The session could not be opened", style = MaterialTheme.typography.headlineSmall)
        Text(state.message)
        Button(onClick = onRetry) { Text("Try again") }
        Button(onClick = onImportSession) { Text("Choose another file") }
    }
}
