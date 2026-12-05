package com.muskop.android.session

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.muskop.session.SessionDocument
import com.muskop.session.PracticeEntryInput
import com.muskop.session.PracticeGoals
import com.muskop.session.MusicalAssessmentInput
import com.muskop.session.ActivePracticeSnapshot
import com.muskop.session.RoutineEditorInput
import com.muskop.session.ResourceEditorInput
import com.muskop.session.ResourceImportBatch
import com.muskop.session.RoutineImportBatch
import com.muskop.session.importResources
import com.muskop.session.importRoutines
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.CancellationException
import com.muskop.session.ResourceOrganizationUpdate
import com.muskop.session.updateResourceOrganization
import com.muskop.session.ResourceLearningUpdate
import com.muskop.session.updateResourceLearning
import com.muskop.session.clearActivePractice
import com.muskop.session.recordPractice
import com.muskop.session.saveActivePractice
import com.muskop.session.saveRoutine
import com.muskop.session.savePracticeGoals
import com.muskop.session.saveMusicalAssessment
import com.muskop.session.deleteRoutine
import com.muskop.session.saveResource
import com.muskop.session.deleteResource
import com.muskop.session.deleteCompletedResources
import com.muskop.session.StudyBlockInput
import com.muskop.session.saveStudyBlock
import com.muskop.session.deleteStudyBlock
import com.muskop.session.saveTunerTuning
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

sealed interface SessionUiState {
    data object Loading : SessionUiState
    data object Empty : SessionUiState
    data class Ready(val session: SessionDocument) : SessionUiState
    data class Error(val message: String, val session: SessionDocument? = null) : SessionUiState
}

class SessionViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = AndroidSessionRepository(application)
    private val mutableState = MutableStateFlow<SessionUiState>(SessionUiState.Loading)
    private val mutationMutex = Mutex()

    val state: StateFlow<SessionUiState> = mutableState.asStateFlow()

    init {
        refresh()
    }

    fun refresh() = replaceSession("The session could not be opened") { repository.loadActive() }

    fun create(username: String) = replaceSession("The session could not be created") {
        repository.create(username)
    }

    fun importSession(uri: Uri) = replaceSession("The session could not be imported") {
        repository.importFrom(uri)
    }

    private fun replaceSession(message: String, load: suspend () -> SessionDocument?) {
        viewModelScope.launch {
            mutationMutex.withLock {
                val previous = when (val current = mutableState.value) {
                    is SessionUiState.Ready -> current.session
                    is SessionUiState.Error -> current.session
                    else -> null
                }
                mutableState.value = SessionUiState.Loading
                mutableState.value = try {
                    load()?.let(SessionUiState::Ready) ?: SessionUiState.Empty
                } catch (cancelled: CancellationException) { throw cancelled }
                catch (error: Exception) { SessionUiState.Error(error.message ?: message, previous) }
            }
        }
    }

    fun exportSession(uri: Uri) {
        viewModelScope.launch {
            mutationMutex.withLock {
                val session = (mutableState.value as? SessionUiState.Ready)?.session ?: return@withLock
                try {
                    repository.exportTo(uri, session)
                } catch (cancelled: CancellationException) { throw cancelled }
                catch (error: Exception) {
                    mutableState.value = SessionUiState.Error(error.message ?: "The session could not be exported", session)
                }
            }
        }
    }

    fun recordPractice(entry: PracticeEntryInput, onResult: (Result<Unit>) -> Unit) {
        mutateWithResult(onResult) { session -> session.recordPractice(entry) }
    }

    fun reviewResourceLearning(resourceId: String, input: ResourceLearningUpdate, onResult: (Result<Unit>) -> Unit) {
        mutateWithResult(onResult) { session -> session.updateResourceLearning(resourceId, input) }
    }

    private fun mutateWithResult(onResult: (Result<Unit>) -> Unit, update: (SessionDocument) -> SessionDocument) {
        viewModelScope.launch {
            mutationMutex.withLock {
                val session = (mutableState.value as? SessionUiState.Ready)?.session
                val result = try {
                    checkNotNull(session) { "Open a session before saving." }
                    val updated = update(session)
                    repository.save(updated)
                    mutableState.value = SessionUiState.Ready(updated)
                    Result.success(Unit)
                } catch (cancelled: CancellationException) { throw cancelled }
                catch (error: Exception) { Result.failure(error) }
                onResult(result)
            }
        }
    }

    fun saveActivePractice(snapshot: ActivePracticeSnapshot) {
        mutateSession("The active practice could not be saved") { session -> session.saveActivePractice(snapshot) }
    }

    fun clearActivePractice() {
        mutateSession("The active practice could not be cleared") { session -> session.clearActivePractice() }
    }

    fun saveRoutine(input: RoutineEditorInput) {
        mutateSession("The routine could not be saved") { session -> session.saveRoutine(input) }
    }

    fun deleteRoutine(routineId: String) {
        mutateSession("The routine could not be deleted") { session -> session.deleteRoutine(routineId) }
    }

    fun savePracticeGoals(goals: PracticeGoals) {
        mutateSession("The practice goals could not be saved") { session -> session.savePracticeGoals(goals) }
    }

    fun saveMusicalAssessment(input: MusicalAssessmentInput) {
        mutateSession("The musical assessment could not be saved") { session -> session.saveMusicalAssessment(input) }
    }

    fun saveResource(input: ResourceEditorInput) {
        mutateSession("The resource could not be saved") { session -> session.saveResource(input) }
    }

    fun importResources(batch: ResourceImportBatch, onResult: (Result<Int>) -> Unit) {
        viewModelScope.launch {
            mutationMutex.withLock {
                val session = (mutableState.value as? SessionUiState.Ready)?.session
                if (session == null) {
                    onResult(Result.failure(IllegalStateException("Open a session before importing resources.")))
                    return@withLock
                }
                val result = try {
                    val updated = withContext(Dispatchers.Default) { session.importResources(batch) }
                    repository.save(updated)
                    mutableState.value = SessionUiState.Ready(updated)
                    Result.success(batch.size)
                } catch (cancelled: CancellationException) { throw cancelled }
                catch (error: Exception) { Result.failure(error) }
                onResult(result)
            }
        }
    }

    fun importRoutines(batch: RoutineImportBatch, onResult: (Result<Int>) -> Unit) {
        viewModelScope.launch {
            mutationMutex.withLock {
                val session = (mutableState.value as? SessionUiState.Ready)?.session
                if (session == null) {
                    onResult(Result.failure(IllegalStateException("Open a session before importing routines.")))
                    return@withLock
                }
                val result = try {
                    val updated = withContext(Dispatchers.Default) { session.importRoutines(batch) }
                    repository.save(updated)
                    mutableState.value = SessionUiState.Ready(updated)
                    Result.success(batch.routines.size)
                } catch (cancelled: CancellationException) { throw cancelled }
                catch (error: Exception) { Result.failure(error) }
                onResult(result)
            }
        }
    }

    fun deleteCompletedResources(ids: Set<String>, onResult: (Result<Unit>) -> Unit) {
        mutateWithResult(onResult) { it.deleteCompletedResources(ids) }
    }

    fun deleteResource(resourceId: String) {
        mutateSession("The resource could not be deleted") { session -> session.deleteResource(resourceId) }
    }

    fun updateResourceLearning(resourceId: String, input: ResourceLearningUpdate) {
        mutateSession("The learning status could not be saved") { session -> session.updateResourceLearning(resourceId, input) }
    }

    fun updateResourceOrganization(resourceId: String, input: ResourceOrganizationUpdate) {
        mutateSession("The resource organization could not be saved") { session -> session.updateResourceOrganization(resourceId, input) }
    }

    fun saveStudyBlock(input: StudyBlockInput) {
        mutateSession("The study block could not be saved") { session -> session.saveStudyBlock(input) }
    }

    fun deleteStudyBlock(blockId: String) {
        mutateSession("The study block could not be deleted") { session -> session.deleteStudyBlock(blockId) }
    }

    fun saveTunerTuning(tuningId: String) {
        mutateSession("The tuner tuning could not be saved") { session -> session.saveTunerTuning(tuningId) }
    }

    private fun mutateSession(errorMessage: String, update: (SessionDocument) -> SessionDocument) {
        viewModelScope.launch {
            mutationMutex.withLock {
                val session = (mutableState.value as? SessionUiState.Ready)?.session ?: return@withLock
                try {
                    val updated = update(session)
                    repository.save(updated)
                    mutableState.value = SessionUiState.Ready(updated)
                } catch (cancelled: CancellationException) { throw cancelled }
                catch (error: Exception) {
                    mutableState.value = SessionUiState.Error(error.message ?: errorMessage, session)
                }
            }
        }
    }
}
