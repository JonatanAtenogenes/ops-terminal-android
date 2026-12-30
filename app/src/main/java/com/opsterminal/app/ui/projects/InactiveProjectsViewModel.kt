package com.opsterminal.app.ui.projects

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.opsterminal.app.domain.InactiveProject
import com.opsterminal.app.domain.ProjectStatus
import com.opsterminal.app.domain.ProjectsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class InactiveProjectsState(
    val projects: List<InactiveProject>? = null, // null = loading, or failed
    val hasFailed: Boolean = false,
    val isRefreshing: Boolean = false, // only when the user asked for it
    val hasRefreshFailed: Boolean = false,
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

    private var loadJob: Job? = null

    /** Opens the screen, or tries again after a failed load. */
    fun open() {
        _state.value = InactiveProjectsState()
        load()
    }

    fun close() {
        _state.value = null
    }

    fun pullToRefresh() {
        if (_state.value?.projects == null) return
        _state.update { it?.copy(isRefreshing = true) }
        refresh()
    }

    /** Updates the open screen in the background, keeping its data. */
    fun refresh() {
        val current = _state.value ?: return
        if (current.projects == null) return
        _state.value = current.copy(hasRefreshFailed = false, failedName = null)
        load()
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

        _state.value = current.copy(changingId = projectId, failedName = null, hasRefreshFailed = false)
        viewModelScope.launch {
            try {
                request()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it?.copy(changingId = null, failedName = project.name) }
                return@launch
            }
            if (_state.value?.projects != null) {
                // A load still running may have started before the change
                loadJob?.cancel()
                _state.update {
                    it?.copy(projects = it.projects?.let(newList), changingId = null, isRefreshing = false)
                }
            }
            onChanged()
        }
    }

    // A restored project leaves this screen; an archived one only moves down
    private fun List<InactiveProject>.withStatus(projectId: String, status: ProjectStatus) =
        map { if (it.id == projectId) it.copy(status = status) else it }
            .filter { it.status != ProjectStatus.Active }
            .sortedBy { it.status }

    private fun load() {
        // Only the newest load counts: an older response must not replace it
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            try {
                val projects = repository.getInactiveProjects()
                _state.update { it?.copy(projects = projects, isRefreshing = false) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update {
                    if (it?.projects == null) {
                        it?.copy(hasFailed = true)
                    } else {
                        it.copy(isRefreshing = false, hasRefreshFailed = true)
                    }
                }
            }
        }
    }
}