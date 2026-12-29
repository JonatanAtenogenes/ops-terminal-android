package com.opsterminal.app.ui.projects

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.opsterminal.app.domain.InactiveProject
import com.opsterminal.app.domain.ProjectStatus
import com.opsterminal.app.domain.ProjectsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class InactiveProjectsState(
    val projects: List<InactiveProject>? = null, // null = loading, or failed
    val hasFailed: Boolean = false,
    val changingId: String? = null, // project being restored, archived or deleted
    val failedName: String? = null, // project whose last change failed
)

@HiltViewModel
class InactiveProjectsViewModel @Inject constructor(
    private val repository: ProjectsRepository,
) : ViewModel() {

    // null = the screen is closed
    private val _state = MutableStateFlow<InactiveProjectsState?>(null)
    val state: StateFlow<InactiveProjectsState?> = _state.asStateFlow()

    /** Opens the screen, or tries again after a failed load. */
    fun open() {
        _state.value = InactiveProjectsState()
        viewModelScope.launch {
            try {
                val projects = repository.getInactiveProjects()
                _state.update { it?.copy(projects = projects) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it?.copy(hasFailed = true) }
            }
        }
    }

    fun close() {
        _state.value = null
    }

    /** [onChanged] lets the main list know that a project may be back. */
    fun setStatus(projectId: String, status: ProjectStatus, onChanged: () -> Unit) {
        change(
            projectId = projectId,
            request = { repository.setStatus(projectId, status) },
            newList = { it.withStatus(projectId, status) },
            onChanged = onChanged,
        )
    }

    // The main list only has active projects, so it does not need to know
    fun delete(projectId: String) {
        change(
            projectId = projectId,
            request = { repository.deleteProject(projectId) },
            newList = { projects -> projects.filter { it.id != projectId } },
        )
    }

    private fun change(
        projectId: String,
        request: suspend () -> Unit,
        newList: (List<InactiveProject>) -> List<InactiveProject>,
        onChanged: () -> Unit = {},
    ) {
        val current = _state.value ?: return
        val project = current.projects?.find { it.id == projectId } ?: return
        if (current.changingId != null) return

        _state.value = current.copy(changingId = projectId, failedName = null)
        viewModelScope.launch {
            try {
                request()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it?.copy(changingId = null, failedName = project.name) }
                return@launch
            }
            _state.update { it?.copy(projects = it.projects?.let(newList), changingId = null) }
            onChanged()
        }
    }

    // A restored project leaves this screen; an archived one only moves down
    private fun List<InactiveProject>.withStatus(projectId: String, status: ProjectStatus) =
        map { if (it.id == projectId) it.copy(status = status) else it }
            .filter { it.status != ProjectStatus.Active }
            .sortedBy { it.status }
}