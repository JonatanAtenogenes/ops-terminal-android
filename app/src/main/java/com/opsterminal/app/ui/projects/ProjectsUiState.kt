package com.opsterminal.app.ui.projects

import com.opsterminal.app.domain.ProjectOverview

sealed interface ProjectsUiState {
    data object Loading : ProjectsUiState
    data object Error : ProjectsUiState
    data class Loaded(
        val projects: List<ProjectOverview>,
        val checkingInId: String? = null, // project whose check-in is being sent
        val message: ProjectsMessage? = null,
    ) : ProjectsUiState
}

sealed interface ProjectsMessage {
    data class CheckInLogged(val projectName: String) : ProjectsMessage
    data class CheckInFailed(val projectName: String) : ProjectsMessage
}