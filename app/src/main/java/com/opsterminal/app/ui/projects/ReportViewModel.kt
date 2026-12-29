package com.opsterminal.app.ui.projects

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.opsterminal.app.domain.ProjectsRepository
import com.opsterminal.app.domain.Report
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ReportState(
    val report: Report? = null, // null = loading, or failed
    val hasFailed: Boolean = false,
    val isRefreshing: Boolean = false, // only when the user asked for it
    val completingTaskId: String? = null,
    val message: ReportMessage? = null,
)

sealed interface ReportMessage {
    data class TaskCompleted(val title: String) : ReportMessage
    data class TaskFailed(val title: String) : ReportMessage
    data object RefreshFailed : ReportMessage
}

@HiltViewModel
class ReportViewModel @Inject constructor(
    private val repository: ProjectsRepository,
) : ViewModel() {

    // null = the screen is closed
    private val _state = MutableStateFlow<ReportState?>(null)
    val state: StateFlow<ReportState?> = _state.asStateFlow()

    private var loadJob: Job? = null

    /** Opens the screen, or tries again after a failed load. */
    fun open() {
        _state.value = ReportState()
        load()
    }

    fun close() {
        _state.value = null
    }

    fun pullToRefresh() {
        if (_state.value?.report == null) return
        _state.update { it?.copy(isRefreshing = true) }
        refresh()
    }

    /** Updates the open report in the background: "today" may have changed. */
    fun refresh() {
        val current = _state.value ?: return
        if (current.report == null) return
        _state.value = current.copy(message = null)
        load()
    }

    /** [onChanged] lets the list know that the progress and the check-in changed. */
    fun completeTask(taskId: String, onChanged: () -> Unit) {
        val current = _state.value ?: return
        val report = current.report ?: return
        val task = (report.overdue + report.today).find { it.id == taskId } ?: return
        if (current.completingTaskId != null) return

        _state.value = current.copy(completingTaskId = taskId, message = null)
        viewModelScope.launch {
            try {
                repository.completeTask(taskId)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update {
                    it?.copy(completingTaskId = null, message = ReportMessage.TaskFailed(task.title))
                }
                return@launch
            }
            if (_state.value?.report != null) {
                // A load still running may have started before the task was completed
                loadJob?.cancel()
                // The task is done, so it leaves the report without waiting for a reload
                _state.update {
                    it?.copy(
                        report = it.report?.withoutTask(taskId),
                        isRefreshing = false,
                        completingTaskId = null,
                        message = ReportMessage.TaskCompleted(task.title),
                    )
                }
            }
            onChanged()
        }
    }

    private fun Report.withoutTask(taskId: String) = Report(
        overdue = overdue.filter { it.id != taskId },
        today = today.filter { it.id != taskId },
    )

    private fun load() {
        // Only the newest load counts: an older response must not replace it
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            try {
                val report = repository.getReport()
                _state.update { it?.copy(report = report, hasFailed = false, isRefreshing = false) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update {
                    if (it?.report == null) {
                        it?.copy(hasFailed = true)
                    } else {
                        it.copy(isRefreshing = false, message = it.message ?: ReportMessage.RefreshFailed)
                    }
                }
            }
        }
    }
}