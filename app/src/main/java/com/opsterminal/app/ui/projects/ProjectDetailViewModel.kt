package com.opsterminal.app.ui.projects

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.opsterminal.app.domain.ProjectDetail
import com.opsterminal.app.domain.ProjectsRepository
import com.opsterminal.app.domain.TaskStatus
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

data class ProjectDetailState(
    val projectId: String,
    val name: String, // known from the list, so the title shows while loading
    val detail: ProjectDetail? = null, // null = loading, or failed
    val hasFailed: Boolean = false,
    val isRefreshing: Boolean = false, // only when the user asked for it
    val completingTaskId: String? = null,
    val deletingTaskId: String? = null,
    val taskForm: TaskFormState? = null, // null = the form is closed
    val message: DetailMessage? = null,
) {
    /** Only one task changes at a time. */
    val busyTaskId: String? get() = completingTaskId ?: deletingTaskId
}

/** The new task form. The typed values live in the screen. */
data class TaskFormState(
    val isSaving: Boolean = false,
    val hasFailed: Boolean = false,
)

sealed interface DetailMessage {
    data class TaskAdded(val title: String) : DetailMessage
    data class TaskCompleted(val title: String) : DetailMessage
    data class TaskFailed(val title: String) : DetailMessage
    data class TaskDeleted(val title: String) : DetailMessage
    data class DeleteFailed(val title: String) : DetailMessage
    data object RefreshFailed : DetailMessage
}

@HiltViewModel
class ProjectDetailViewModel @Inject constructor(
    private val repository: ProjectsRepository,
) : ViewModel() {

    // null = no project is open
    private val _state = MutableStateFlow<ProjectDetailState?>(null)
    val state: StateFlow<ProjectDetailState?> = _state.asStateFlow()

    private var loadJob: Job? = null

    fun open(projectId: String, name: String) {
        _state.value = ProjectDetailState(projectId, name)
        load(projectId)
    }

    fun close() {
        _state.value = null
    }

    fun retry() {
        val current = _state.value ?: return
        _state.value = current.copy(hasFailed = false)
        load(current.projectId)
    }

    fun pullToRefresh() {
        if (_state.value?.detail == null) return
        _state.update { it?.copy(isRefreshing = true) }
        refresh()
    }

    /** Updates the open project in the background, keeping its data on screen. */
    fun refresh() {
        val current = _state.value ?: return
        if (current.detail == null) return
        _state.value = current.copy(message = null)
        load(current.projectId)
    }

    fun openTaskForm() {
        _state.update { it?.copy(taskForm = TaskFormState(), message = null) }
    }

    fun closeTaskForm() {
        _state.update { if (it?.taskForm?.isSaving == true) it else it?.copy(taskForm = null) }
    }

    /** [onChanged] lets the list know that the progress changed. */
    fun saveTask(title: String, priority: String, dueDate: LocalDate?, onChanged: () -> Unit) {
        val current = _state.value ?: return
        val form = current.taskForm ?: return
        val trimmedTitle = title.trim()
        if (form.isSaving || trimmedTitle.isEmpty()) return

        _state.value = current.copy(taskForm = TaskFormState(isSaving = true))
        viewModelScope.launch {
            try {
                repository.createTask(current.projectId, trimmedTitle, priority, dueDate)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // The form stays open with what was typed
                updateIfOpen(current.projectId) { copy(taskForm = TaskFormState(hasFailed = true)) }
                return@launch
            }
            updateIfOpen(current.projectId) {
                copy(taskForm = null, message = DetailMessage.TaskAdded(trimmedTitle))
            }
            onChanged()
            reloadIfOpen(current.projectId)
        }
    }

    /** [onChanged] lets the list know that the progress and the check-in changed. */
    fun completeTask(taskId: String, onChanged: () -> Unit) {
        val current = _state.value ?: return
        val detail = current.detail ?: return
        val task = detail.tasks.find { it.id == taskId } ?: return
        if (current.busyTaskId != null || task.status == TaskStatus.Done) return

        _state.value = current.copy(completingTaskId = taskId, message = null)
        viewModelScope.launch {
            try {
                repository.completeTask(taskId)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                updateIfOpen(current.projectId) {
                    copy(completingTaskId = null, message = DetailMessage.TaskFailed(task.title))
                }
                return@launch
            }
            onChanged()

            val updated = try {
                repository.getDetail(current.projectId)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // The task was saved: show it as done even if the reload failed
                detail.copy(tasks = detail.tasks.map { if (it.id == taskId) it.copy(status = TaskStatus.Done) else it })
            }
            updateIfOpen(current.projectId) {
                // A load still running may have started before the task was completed
                loadJob?.cancel()
                copy(
                    detail = updated,
                    isRefreshing = false,
                    completingTaskId = null,
                    message = DetailMessage.TaskCompleted(task.title),
                )
            }
        }
    }

    /** [onChanged] lets the list know that the progress changed. */
    fun deleteTask(taskId: String, onChanged: () -> Unit) {
        val current = _state.value ?: return
        val task = current.detail?.tasks?.find { it.id == taskId } ?: return
        if (current.busyTaskId != null) return

        _state.value = current.copy(deletingTaskId = taskId, message = null)
        viewModelScope.launch {
            try {
                repository.deleteTask(taskId)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                updateIfOpen(current.projectId) {
                    copy(deletingTaskId = null, message = DetailMessage.DeleteFailed(task.title))
                }
                return@launch
            }
            // Removed right away; the reload then brings the new progress
            updateIfOpen(current.projectId) {
                copy(
                    detail = detail?.withoutTask(taskId),
                    deletingTaskId = null,
                    message = DetailMessage.TaskDeleted(task.title),
                )
            }
            onChanged()
            reloadIfOpen(current.projectId)
        }
    }

    private fun ProjectDetail.withoutTask(taskId: String) =
        copy(tasks = tasks.filter { it.id != taskId })

    // Another project may be open by now, and its load must not be cancelled
    private fun reloadIfOpen(projectId: String) {
        if (_state.value?.projectId == projectId) load(projectId)
    }

    private fun load(projectId: String) {
        // Only the newest load counts: an older response must not replace it
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            try {
                val loaded = repository.getDetail(projectId)
                updateIfOpen(projectId) { copy(detail = loaded, hasFailed = false, isRefreshing = false) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                updateIfOpen(projectId) {
                    if (detail == null) {
                        copy(hasFailed = true)
                    } else {
                        // What was just saved matters more than the failed reload
                        copy(isRefreshing = false, message = message ?: DetailMessage.RefreshFailed)
                    }
                }
            }
        }
    }

    // A late response must not reopen a closed project or change a different one
    private fun updateIfOpen(projectId: String, change: ProjectDetailState.() -> ProjectDetailState) {
        _state.update { current ->
            if (current != null && current.projectId == projectId) current.change() else current
        }
    }
}