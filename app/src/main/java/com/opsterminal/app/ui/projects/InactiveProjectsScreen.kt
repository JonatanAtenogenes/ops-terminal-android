package com.opsterminal.app.ui.projects

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.opsterminal.app.domain.InactiveProject
import com.opsterminal.app.domain.ProjectStatus
import com.opsterminal.app.ui.theme.OpsStyle
import com.opsterminal.app.ui.theme.OpsTerminalTheme
import com.opsterminal.app.ui.theme.OpsTheme

@Composable
fun InactiveProjectsScreen(
    state: InactiveProjectsState,
    onSetStatus: (String, ProjectStatus) -> Unit,
    onDelete: (String) -> Unit,
    onRetry: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = OpsTheme.colors
    val type = OpsTheme.typography
    var projectToDelete by remember { mutableStateOf<InactiveProject?>(null) }

    BackHandler(onBack = onClose)

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            text = "< Projects",
            style = type.body,
            color = colors.textDim,
            modifier = Modifier
                .clickable(onClick = onClose)
                .padding(vertical = 12.dp),
        )
        Text("Paused and archived", style = type.title, color = colors.text)

        val projects = state.projects
        when {
            projects != null -> {
                if (projects.isEmpty()) StatusLine("> Nothing here. Every project is active.")
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(projects, key = { it.id }) { project ->
                        InactiveProjectCard(
                            project = project,
                            isChanging = project.id == state.changingId,
                            enabled = state.changingId == null,
                            onSetStatus = { onSetStatus(project.id, it) },
                            onDelete = { projectToDelete = project },
                            modifier = Modifier.animateItem(),
                        )
                    }
                }
                state.failedName?.let { StatusLine("> Could not change \"$it\". Try again.") }
                if (state.hasRefreshFailed) StatusLine("> Could not refresh. Showing the last data.")
            }

            state.hasFailed -> {
                StatusLine("> Could not load the projects.")
                Button(
                    onClick = onRetry,
                    shape = OpsTheme.shapes.button,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 54.dp),
                ) {
                    Text("Retry", style = type.button)
                }
            }

            else -> StatusLine(
                if (rememberIsLoadingSlow()) "> Waking up the server, up to a minute..." else "> Loading projects...",
            )
        }
    }

    projectToDelete?.let { project ->
        DeleteDialog(
            title = "Delete ${project.name}?",
            text = "Its tasks and check-ins go with it. It can't be restored from the app.",
            onConfirm = {
                projectToDelete = null
                onDelete(project.id)
            },
            onDismiss = { projectToDelete = null },
        )
    }
}

@Composable
private fun InactiveProjectCard(
    project: InactiveProject,
    isChanging: Boolean,
    enabled: Boolean,
    onSetStatus: (ProjectStatus) -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = OpsTheme.colors
    val type = OpsTheme.typography
    val shape = OpsTheme.shapes.card
    val isPaused = project.status == ProjectStatus.Paused

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.panel, shape)
            .border(1.dp, colors.line, shape)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = project.name,
                style = type.projectName,
                color = colors.text,
                modifier = Modifier
                    .weight(1f)
                    .alignByBaseline(),
            )
            Text(
                text = when {
                    isChanging -> "saving..."
                    isPaused -> "paused"
                    else -> "archived"
                },
                style = type.body,
                color = colors.textDim,
                modifier = Modifier.alignByBaseline(),
            )
        }
        project.nextStep?.let { Text(it, style = type.body, color = colors.textDim) }
        Row {
            TextButton(onClick = { onSetStatus(ProjectStatus.Active) }, enabled = enabled) {
                Text("Restore", style = type.body)
            }
            if (isPaused) {
                TextButton(onClick = { onSetStatus(ProjectStatus.Archived) }, enabled = enabled) {
                    Text("Archive", style = type.body)
                }
            }
            // Keeps Delete away from the actions that can be reverted
            Spacer(Modifier.weight(1f))
            TextButton(
                onClick = onDelete,
                enabled = enabled,
                colors = ButtonDefaults.textButtonColors(contentColor = colors.alert),
            ) {
                Text("Delete", style = type.body)
            }
        }
    }
}

@Composable
private fun StatusLine(text: String) {
    Text(
        text = text,
        style = OpsTheme.typography.mono,
        color = OpsTheme.colors.textDim,
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
    )
}

private val PreviewState = InactiveProjectsState(
    projects = listOf(
        InactiveProject("1", "home-server", ProjectStatus.Paused, "Move the logging test to Go"),
        InactiveProject("2", "old-project", ProjectStatus.Archived, null),
    ),
)

@Composable
private fun PreviewScreen(style: OpsStyle, state: InactiveProjectsState) {
    OpsTerminalTheme(style) {
        Surface {
            InactiveProjectsScreen(
                state = state,
                onSetStatus = { _, _ -> },
                onDelete = {},
                onRetry = {},
                onClose = {},
            )
        }
    }
}

@Preview
@Composable
private fun CleanPreview() = PreviewScreen(OpsStyle.Clean, PreviewState)

@Preview
@Composable
private fun TerminalPreview() = PreviewScreen(OpsStyle.Terminal, PreviewState)

@Preview
@Composable
private fun EmptyPreview() = PreviewScreen(OpsStyle.Clean, InactiveProjectsState(projects = emptyList()))