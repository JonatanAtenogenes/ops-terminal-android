package com.opsterminal.app.ui.projects

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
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
    val today = LocalDate.now()

    when (style) {
        OpsStyle.Clean -> ProjectsClean(
            state = state,
            today = today,
            onCheckIn = viewModel::checkIn,
            onRetry = viewModel::load,
            onToggleStyle = onToggleStyle,
            modifier = modifier,
        )

        OpsStyle.Terminal -> ProjectsTerminal(
            state = state,
            today = today,
            onCheckIn = viewModel::checkIn,
            onRetry = viewModel::load,
            onToggleStyle = onToggleStyle,
            modifier = modifier,
        )
    }
}