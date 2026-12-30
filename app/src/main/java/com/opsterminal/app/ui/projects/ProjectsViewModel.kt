package com.opsterminal.app.ui.projects

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.opsterminal.app.domain.ProjectDetail
import com.opsterminal.app.domain.ProjectNameTakenException
import com.opsterminal.app.domain.ProjectStatus
import com.opsterminal.app.domain.ProjectsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

@HiltViewModel
class ProjectsViewModel @Inject constructor(
    private val repository: ProjectsRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow<ProjectsUiState>(ProjectsUiState.Loading)
    val uiState: StateFlow<ProjectsUiState> = _uiState.asStateFlow()

    // True only while a refresh asked by the user is running
    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    // null = the form is closed
    private val _form = MutableStateFlow<CheckInFormState?>(null)
    val form: StateFlow<CheckInFormState?> = _form.asStateFlow()

    // null = the form is closed
    private val _projectForm = MutableStateFlow<ProjectFormState?>(null)
    val projectForm: StateFlow<ProjectFormState?> = _projectForm.asStateFlow()

    private var reloadJob: Job? = null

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

    fun pullToRefresh() {
        if (_uiState.value !is ProjectsUiState.Loaded) return
        _isRefreshing.value = true
        refresh()
    }

    /** Updates the list in the background, keeping the current one on screen. */
    fun refresh() {
        val current = _uiState.value as? ProjectsUiState.Loaded ?: return
        _uiState.value = current.copy(message = null)
        reload()
    }

    /** Same as [refresh], but the message on screen stays. */
    fun reload() {
        if (_uiState.value !is ProjectsUiState.Loaded) return
        // Only the newest reload counts: an older response must not replace it
        reloadJob?.cancel()
        reloadJob = viewModelScope.launch {
            val projects = try {
                repository.getOverview()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                null
            }
            _isRefreshing.value = false

            // Copied from the current state, which may have a check-in in progress
            val current = _uiState.value as? ProjectsUiState.Loaded ?: return@launch
            _uiState.value = if (projects != null) {
                current.copy(
                    projects = projects,
                    message = current.message.takeIf { it != ProjectsMessage.RefreshFailed },
                )
            } else {
                // What was just saved matters more than the failed reload
                current.copy(message = current.message ?: ProjectsMessage.RefreshFailed)
            }
        }
    }

    fun checkIn(projectId: String) {
        val current = _uiState.value as? ProjectsUiState.Loaded ?: return
        val project = current.projects.find { it.id == projectId } ?: return
        // One check-in at a time, and only one per day
        if (current.checkingInId != null || project.checkedInToday) return

        _uiState.value = current.copy(checkingInId = projectId, message = null)
        viewModelScope.launch {
            val result = try {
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
            // A reload still running may have started before the check-in
            reloadJob?.cancel()
            _isRefreshing.value = false
            _uiState.value = result
        }
    }

    /** [detail] is newer than the list when the form opens from the project. */
    fun openForm(projectId: String, detail: ProjectDetail? = null) {
        val current = _uiState.value as? ProjectsUiState.Loaded ?: return
        if (current.checkingInId != null) return
        val project = current.projects.find { it.id == projectId } ?: return
        _form.value = CheckInFormState(
            if (detail != null) project.copy(nextStep = detail.nextStep) else project,
        )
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
            showAndReload(
                if (logCheckIn) ProjectsMessage.CheckInLogged(project.name)
                else ProjectsMessage.NextStepSaved(project.name),
            )
        }
    }

    fun openProjectForm() {
        val current = _uiState.value as? ProjectsUiState.Loaded ?: return
        if (current.checkingInId == null) _projectForm.value = ProjectFormState()
    }

    fun closeProjectForm() {
        if (_projectForm.value?.isSaving != true) _projectForm.value = null
    }

    fun saveProject(name: String, description: String, dueDate: LocalDate?) {
        val form = _projectForm.value ?: return
        val trimmedName = name.trim()
        if (form.isSaving || trimmedName.isEmpty()) return

        _projectForm.value = ProjectFormState(isSaving = true)
        viewModelScope.launch {
            val error = try {
                repository.createProject(trimmedName, description.trim().ifEmpty { null }, dueDate)
                null
            } catch (e: CancellationException) {
                throw e
            } catch (e: ProjectNameTakenException) {
                ProjectFormError.NameTaken
            } catch (e: Exception) {
                ProjectFormError.Failed
            }

            if (error != null) {
                // The form stays open with what was typed
                _projectForm.value = ProjectFormState(error = error)
            } else {
                _projectForm.value = null
                showAndReload(ProjectsMessage.ProjectAdded(trimmedName))
            }
        }
    }

    /** Pauses or archives a project. It leaves the list once the API confirms it. */
    fun setStatus(projectId: String, projectName: String, status: ProjectStatus) {
        viewModelScope.launch {
            try {
                repository.setStatus(projectId, status)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val current = _uiState.value as? ProjectsUiState.Loaded ?: return@launch
                _uiState.value = current.copy(message = ProjectsMessage.StatusFailed(projectName))
                return@launch
            }
            showAndReload(ProjectsMessage.StatusChanged(projectName, status))
        }
    }

    // The message shows right away: the change is saved even if the reload fails
    private fun showAndReload(message: ProjectsMessage) {
        val current = _uiState.value as? ProjectsUiState.Loaded ?: return
        _uiState.value = current.copy(message = message)
        reload()
    }
}