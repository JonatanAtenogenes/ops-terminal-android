package com.opsterminal.app.ui.projects

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.opsterminal.app.domain.ProjectsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ProjectsViewModel @Inject constructor(
    private val repository: ProjectsRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow<ProjectsUiState>(ProjectsUiState.Loading)
    val uiState: StateFlow<ProjectsUiState> = _uiState.asStateFlow()

    // null = the form is closed
    private val _form = MutableStateFlow<CheckInFormState?>(null)
    val form: StateFlow<CheckInFormState?> = _form.asStateFlow()

    init {
        load()
    }

    fun load() {
        _uiState.value = ProjectsUiState.Loading
        viewModelScope.launch {
            _uiState.value = try {
                ProjectsUiState.Loaded(repository.getOverview())
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                ProjectsUiState.Error
            }
        }
    }

    /** Updates the list in the background, keeping the current one on screen. */
    fun refresh() {
        val current = _uiState.value as? ProjectsUiState.Loaded ?: return
        if (current.checkingInId != null) return
        viewModelScope.launch { reload(current, message = null) }
    }

    fun checkIn(projectId: String) {
        val current = _uiState.value as? ProjectsUiState.Loaded ?: return
        val project = current.projects.find { it.id == projectId } ?: return
        // One check-in at a time, and only one per day
        if (current.checkingInId != null || project.checkedInToday) return

        _uiState.value = current.copy(checkingInId = projectId, message = null)
        viewModelScope.launch {
            _uiState.value = try {
                repository.checkIn(projectId)
                ProjectsUiState.Loaded(
                    projects = repository.getOverview(),
                    message = ProjectsMessage.CheckInLogged(project.name),
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // Keep the list on screen; retrying is safe, the API stores one check-in per day
                current.copy(message = ProjectsMessage.CheckInFailed(project.name))
            }
        }
    }

    fun openForm(projectId: String) {
        val current = _uiState.value as? ProjectsUiState.Loaded ?: return
        if (current.checkingInId != null) return
        _form.value = current.projects.find { it.id == projectId }?.let { CheckInFormState(it) }
    }

    fun closeForm() {
        if (_form.value?.isSaving != true) _form.value = null
    }

    fun saveForm(note: String, nextStep: String, logCheckIn: Boolean) {
        val form = _form.value ?: return
        if (form.isSaving) return
        val project = form.project
        val newNextStep = nextStep.trim().ifEmpty { null }

        _form.value = form.copy(isSaving = true, hasFailed = false)
        viewModelScope.launch {
            try {
                if (logCheckIn) repository.checkIn(project.id, note.trim().ifEmpty { null })
                if (newNextStep != project.nextStep) repository.setNextStep(project.id, newNextStep)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // The form stays open with the text; saving again is safe
                _form.value = form.copy(hasFailed = true)
                return@launch
            }

            _form.value = null
            val message =
                if (logCheckIn) ProjectsMessage.CheckInLogged(project.name)
                else ProjectsMessage.NextStepSaved(project.name)
            val current = _uiState.value as? ProjectsUiState.Loaded ?: return@launch
            val shown = current.copy(message = message)
            _uiState.value = shown
            reload(shown, message)
        }
    }

    // A failed reload is ignored: the list on screen is still useful
    private suspend fun reload(shown: ProjectsUiState.Loaded, message: ProjectsMessage?) {
        val projects = try {
            repository.getOverview()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            return
        }
        // If something changed meanwhile, such as a check-in, its own reload is newer
        if (_uiState.value == shown) {
            _uiState.value = ProjectsUiState.Loaded(projects, message = message)
        }
    }
}