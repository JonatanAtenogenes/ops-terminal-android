package com.opsterminal.app.ui.projects

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.opsterminal.app.ui.theme.OpsStyle
import com.opsterminal.app.ui.theme.OpsTheme
import java.time.LocalDate

@Composable
fun ProjectsRoute(
    style: OpsStyle,
    onOpenAppearance: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ProjectsViewModel = hiltViewModel(),
    detailViewModel: ProjectDetailViewModel = hiltViewModel(),
    inactiveViewModel: InactiveProjectsViewModel = hiltViewModel(),
    reportViewModel: ReportViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val isRefreshing by viewModel.isRefreshing.collectAsStateWithLifecycle()
    val form by viewModel.form.collectAsStateWithLifecycle()
    val projectForm by viewModel.projectForm.collectAsStateWithLifecycle()
    val detail by detailViewModel.state.collectAsStateWithLifecycle()
    val inactive by inactiveViewModel.state.collectAsStateWithLifecycle()
    val report by reportViewModel.state.collectAsStateWithLifecycle()
    var today by remember { mutableStateOf(LocalDate.now()) }
    val stateHolder = rememberSaveableStateHolder()

    // The app may come back on a different day than the one it was left on
    LifecycleResumeEffect(viewModel, detailViewModel, inactiveViewModel, reportViewModel) {
        today = LocalDate.now()
        viewModel.refresh()
        detailViewModel.refresh()
        inactiveViewModel.refresh()
        reportViewModel.refresh()
        onPauseOrDispose { }
    }

    // Closing the form may have changed the project behind it
    val isFormClosed = form == null
    LaunchedEffect(isFormClosed) {
        if (isFormClosed) detailViewModel.refresh()
    }

    // The detail loads its own data, which may be newer than the list
    val isDetailClosed = detail == null
    LaunchedEffect(isDetailClosed) {
        if (isDetailClosed) viewModel.reload()
    }

    val openForm = form
    if (openForm != null) {
        CheckInScreen(
            form = openForm,
            onSave = viewModel::saveForm,
            onClose = viewModel::closeForm,
            modifier = modifier,
        )
        return
    }

    val openProjectForm = projectForm
    if (openProjectForm != null) {
        ProjectFormScreen(
            form = openProjectForm,
            onSave = viewModel::saveProject,
            onClose = viewModel::closeProjectForm,
            modifier = modifier,
        )
        return
    }

    val openInactive = inactive
    if (openInactive != null) {
        RefreshBox(openInactive.isRefreshing, inactiveViewModel::pullToRefresh, modifier) {
            InactiveProjectsScreen(
                state = openInactive,
                onSetStatus = { projectId, status ->
                    inactiveViewModel.setStatus(projectId, status, onChanged = viewModel::refresh)
                },
                onDelete = inactiveViewModel::delete,
                onRetry = inactiveViewModel::open,
                onClose = inactiveViewModel::close,
            )
        }
        return
    }

    val openReport = report
    if (openReport != null) {
        RefreshBox(openReport.isRefreshing, reportViewModel::pullToRefresh, modifier) {
            ReportScreen(
                state = openReport,
                onCompleteTask = { taskId ->
                    reportViewModel.completeTask(taskId, onChanged = viewModel::refresh)
                },
                // The report closes, so going back from the project leads to the list
                onOpenProject = { task ->
                    reportViewModel.close()
                    detailViewModel.open(task.projectId, task.projectName)
                },
                onRetry = reportViewModel::open,
                onClose = reportViewModel::close,
            )
        }
        return
    }

    val openDetail = detail
    val openTaskForm = openDetail?.taskForm
    if (openDetail != null && openTaskForm != null) {
        TaskFormScreen(
            projectName = openDetail.name,
            form = openTaskForm,
            onSave = { title, priority, dueDate ->
                detailViewModel.saveTask(title, priority, dueDate, onChanged = viewModel::refresh)
            },
            onClose = detailViewModel::closeTaskForm,
            modifier = modifier,
        )
        return
    }

    if (openDetail != null) {
        RefreshBox(openDetail.isRefreshing, detailViewModel::pullToRefresh, modifier) {
            ProjectDetailScreen(
                state = openDetail,
                today = today,
                onAddTask = detailViewModel::openTaskForm,
                onCompleteTask = { taskId ->
                    detailViewModel.completeTask(taskId, onChanged = viewModel::refresh)
                },
                onDeleteTask = { taskId ->
                    detailViewModel.deleteTask(taskId, onChanged = viewModel::refresh)
                },
                onOpenForm = { viewModel.openForm(openDetail.projectId, openDetail.detail) },
                // The project is about to leave the list, so there is nothing left to show here
                onSetStatus = { status ->
                    viewModel.setStatus(openDetail.projectId, openDetail.name, status)
                    detailViewModel.close()
                },
                onRetry = detailViewModel::retry,
                onClose = detailViewModel::close,
            )
        }
        return
    }

    val onOpen: (String) -> Unit = { projectId ->
        (state as? ProjectsUiState.Loaded)?.projects
            ?.find { it.id == projectId }
            ?.let { detailViewModel.open(it.id, it.name) }
    }

    Column(modifier) {
        RefreshBox(isRefreshing, viewModel::pullToRefresh, Modifier.weight(1f)) {
            // Keeps the scroll position and the selection while another screen is open
            stateHolder.SaveableStateProvider("projects") {
                when (style) {
                    OpsStyle.Clean -> ProjectsClean(
                        state = state,
                        today = today,
                        onCheckIn = viewModel::checkIn,
                        onOpen = onOpen,
                        onRetry = viewModel::load,
                        onOpenAppearance = onOpenAppearance,
                    )

                    OpsStyle.Terminal -> ProjectsTerminal(
                        state = state,
                        today = today,
                        onCheckIn = viewModel::checkIn,
                        onOpen = onOpen,
                        onRetry = viewModel::load,
                        onOpenAppearance = onOpenAppearance,
                    )
                }
            }
        }
        // Outside both styles: they are the same actions, also needed with no projects
        if (state is ProjectsUiState.Loaded) {
            BottomActions(
                onAddProject = viewModel::openProjectForm,
                onOpenReport = reportViewModel::open,
                onOpenInactive = inactiveViewModel::open,
            )
        }
    }
}

@Composable
private fun BottomActions(
    onAddProject: () -> Unit,
    onOpenReport: () -> Unit,
    onOpenInactive: () -> Unit,
) {
    val colors = OpsTheme.colors
    val type = OpsTheme.typography

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "+ Add project",
            style = type.button,
            color = colors.accent,
            modifier = Modifier
                .clickable(onClick = onAddProject)
                .padding(vertical = 14.dp),
        )
        Text(
            text = "Report",
            style = type.body,
            color = colors.text,
            modifier = Modifier
                .clickable(onClick = onOpenReport)
                .padding(vertical = 14.dp),
        )
        Text(
            text = "Inactive",
            style = type.body,
            color = colors.textDim,
            modifier = Modifier
                .clickable(onClick = onOpenInactive)
                .padding(vertical = 14.dp),
        )
    }
}