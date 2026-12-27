package com.opsterminal.app.ui.projects

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.opsterminal.app.ui.theme.OpsStyle
import java.time.LocalDate

@Composable
fun ProjectsRoute(
    style: OpsStyle,
    onToggleStyle: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ProjectsViewModel = hiltViewModel(),
    detailViewModel: ProjectDetailViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val form by viewModel.form.collectAsStateWithLifecycle()
    val detail by detailViewModel.state.collectAsStateWithLifecycle()
    var today by remember { mutableStateOf(LocalDate.now()) }
    val stateHolder = rememberSaveableStateHolder()

    // The app may come back on a different day than the one it was left on
    LifecycleResumeEffect(viewModel, detailViewModel) {
        today = LocalDate.now()
        viewModel.refresh()
        detailViewModel.refresh()
        onPauseOrDispose { }
    }

    // Closing the form may have changed the project behind it
    val isFormClosed = form == null
    LaunchedEffect(isFormClosed) {
        if (isFormClosed) detailViewModel.refresh()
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
        ProjectDetailScreen(
            state = openDetail,
            today = today,
            onAddTask = detailViewModel::openTaskForm,
            onCompleteTask = { taskId ->
                detailViewModel.completeTask(taskId, onChanged = viewModel::refresh)
            },
            onOpenForm = { viewModel.openForm(openDetail.projectId) },
            onRetry = detailViewModel::retry,
            onClose = detailViewModel::close,
            modifier = modifier,
        )
        return
    }

    val onOpen: (String) -> Unit = { projectId ->
        (state as? ProjectsUiState.Loaded)?.projects
            ?.find { it.id == projectId }
            ?.let { detailViewModel.open(it.id, it.name) }
    }

    // Keeps the scroll position and the selection while another screen is open
    stateHolder.SaveableStateProvider("projects") {
        when (style) {
            OpsStyle.Clean -> ProjectsClean(
                state = state,
                today = today,
                onCheckIn = viewModel::checkIn,
                onOpen = onOpen,
                onRetry = viewModel::load,
                onToggleStyle = onToggleStyle,
                modifier = modifier,
            )

            OpsStyle.Terminal -> ProjectsTerminal(
                state = state,
                today = today,
                onCheckIn = viewModel::checkIn,
                onOpen = onOpen,
                onRetry = viewModel::load,
                onToggleStyle = onToggleStyle,
                modifier = modifier,
            )
        }
    }
}