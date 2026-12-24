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

        viewModelScope.launch {
            val projects = try {
                repository.getOverview()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                return@launch // the list on screen is still useful
            }
            // If a check-in started meanwhile, its own reload is newer than this one
            if (_uiState.value === current) {
                _uiState.value = ProjectsUiState.Loaded(projects)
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
}