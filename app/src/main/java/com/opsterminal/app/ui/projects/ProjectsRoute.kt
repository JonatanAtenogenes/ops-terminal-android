package com.opsterminal.app.ui.projects

import androidx.compose.runtime.Composable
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
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val form by viewModel.form.collectAsStateWithLifecycle()
    var today by remember { mutableStateOf(LocalDate.now()) }
    val stateHolder = rememberSaveableStateHolder()

    // The app may come back on a different day than the one it was left on
    LifecycleResumeEffect(viewModel) {
        today = LocalDate.now()
        viewModel.refresh()
        onPauseOrDispose { }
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

    // Keeps the scroll position and the selection while the form is open
    stateHolder.SaveableStateProvider("projects") {
        when (style) {
            OpsStyle.Clean -> ProjectsClean(
                state = state,
                today = today,
                onCheckIn = viewModel::checkIn,
                onOpen = viewModel::openForm,
                onRetry = viewModel::load,
                onToggleStyle = onToggleStyle,
                modifier = modifier,
            )

            OpsStyle.Terminal -> ProjectsTerminal(
                state = state,
                today = today,
                onCheckIn = viewModel::checkIn,
                onOpen = viewModel::openForm,
                onRetry = viewModel::load,
                onToggleStyle = onToggleStyle,
                modifier = modifier,
            )
        }
    }
}