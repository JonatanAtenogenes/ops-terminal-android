package com.opsterminal.app.ui.projects

import com.opsterminal.app.domain.ProjectOverview
import com.opsterminal.app.domain.ProjectStatus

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
    data class NextStepSaved(val projectName: String) : ProjectsMessage
    data class ProjectAdded(val projectName: String) : ProjectsMessage
    data class StatusChanged(val projectName: String, val status: ProjectStatus) : ProjectsMessage
    data class StatusFailed(val projectName: String) : ProjectsMessage

    data object RefreshFailed : ProjectsMessage
}

/** The check-in form, open for one project. The typed text lives in the screen. */
data class CheckInFormState(
    val project: ProjectOverview,
    val isSaving: Boolean = false,
    val hasFailed: Boolean = false,
)

/** The new project form. The typed values live in the screen. */
data class ProjectFormState(
    val isSaving: Boolean = false,
    val error: ProjectFormError? = null,
)

enum class ProjectFormError { NameTaken, Failed }