package com.opsterminal.app.ui.projects

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.opsterminal.app.domain.ProjectOverview
import com.opsterminal.app.ui.theme.OpsStyle
import com.opsterminal.app.ui.theme.OpsTerminalTheme
import com.opsterminal.app.ui.theme.OpsTheme
import java.time.LocalDate

@Composable
fun ProjectsTerminal(
    state: ProjectsUiState,
    today: LocalDate,
    onCheckIn: (String) -> Unit,
    onOpen: (String) -> Unit,
    onRetry: () -> Unit,
    onOpenAppearance: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Header(today, onOpenAppearance)
        when (state) {
            ProjectsUiState.Loading -> CommandLine(
                if (rememberIsLoadingSlow()) "WAKING UP SERVER, UP TO A MINUTE" else "> load projects",
            )

            ProjectsUiState.Error -> {
                CommandLine("ERROR: could not load projects.")
                TerminalButton(text = "Retry", onClick = onRetry)
            }

            is ProjectsUiState.Loaded ->
                if (state.projects.isEmpty()) {
                    CommandLine("NO ACTIVE PROJECTS")
                } else {
                    LoadedContent(state, today, onCheckIn, onOpen, Modifier.weight(1f))
                }
        }
    }
}

@Composable
private fun Header(today: LocalDate, onOpenAppearance: () -> Unit) {
    val colors = OpsTheme.colors
    val type = OpsTheme.typography

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(
                text = "OPS TERMINAL",
                style = type.title,
                color = colors.text,
                modifier = Modifier
                    .alignByBaseline()
                    .clickable(onClickLabel = "Change appearance", onClick = onOpenAppearance),
            )
            Text(
                text = today.format(HeaderDate).uppercase(),
                style = type.body,
                color = colors.text,
                modifier = Modifier.alignByBaseline(),
            )
        }
        HorizontalDivider(color = colors.line)
    }
}

@Composable
private fun LoadedContent(
    state: ProjectsUiState.Loaded,
    today: LocalDate,
    onCheckIn: (String) -> Unit,
    onOpen: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    // Local to this screen: the Clean style has no selection
    var selectedId by rememberSaveable { mutableStateOf<String?>(null) }
    val selected = state.projects.find { it.id == selectedId } ?: state.projects.first()

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text(
            text = "ACTIVE PROJECTS: ${state.projects.size}",
            style = OpsTheme.typography.body,
            color = OpsTheme.colors.text,
        )
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .selectableGroup(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // No keys on purpose: the list must not scroll to follow a project that moves down
            items(state.projects) { project ->
                ProjectItem(
                    project = project,
                    today = today,
                    isSelected = project.id == selected.id,
                    onSelect = { selectedId = project.id },
                )
            }
        }
        CommandLine(commandText(state.message, selected))
        TerminalButton(
            text = when {
                state.checkingInId != null -> "Logging..."
                selected.checkedInToday -> "Checked in"
                else -> "Log check-in"
            },
            enabled = state.checkingInId == null && !selected.checkedInToday,
            onClick = {
                // Pin the selection, otherwise it would jump to the new first project
                selectedId = selected.id
                onCheckIn(selected.id)
            },
        )
        OutlinedButton(
            onClick = {
                selectedId = selected.id
                onOpen(selected.id)
            },
            enabled = state.checkingInId == null,
            shape = OpsTheme.shapes.button,
            border = BorderStroke(1.dp, OpsTheme.colors.line),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 50.dp),
        ) {
            Text("Open project", style = OpsTheme.typography.body)
        }
    }
}

@Composable
private fun ProjectItem(
    project: ProjectOverview,
    today: LocalDate,
    isSelected: Boolean,
    onSelect: () -> Unit,
) {
    val colors = OpsTheme.colors
    val type = OpsTheme.typography
    val shape = OpsTheme.shapes.card
    // A selected project inverts its colors, like a highlighted line in a terminal
    val ink = if (isSelected) colors.onAccent else colors.text

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (isSelected) colors.accent else Color.Transparent, shape)
            .border(1.dp, if (isSelected) colors.accent else colors.line, shape)
            .selectable(selected = isSelected, role = Role.RadioButton, onClick = onSelect)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = project.name,
                style = type.projectName,
                color = ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .alignByBaseline(),
            )
            Text(
                text = "streak: ${project.currentStreak}",
                style = type.body,
                fontWeight = FontWeight.Bold,
                color = if (project.currentStreak == 0 && !isSelected) colors.alert else ink,
                modifier = Modifier.alignByBaseline(),
            )
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ProgressBlocks(
                percentage = project.percentage,
                filled = ink,
                empty = if (isSelected) colors.line else colors.inactive,
                modifier = Modifier.weight(1f),
            )
            Text("${project.percentage}%", style = type.body, color = ink)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                text = project.nextStep.orEmpty(),
                style = type.mono,
                color = ink,
                // Only the selected project shows the whole text
                maxLines = if (isSelected) Int.MAX_VALUE else 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Text(coldLabel(project.lastCheckIn, today), style = type.mono, color = ink)
        }
    }
}

@Composable
private fun ProgressBlocks(percentage: Int, filled: Color, empty: Color, modifier: Modifier = Modifier) {
    Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        repeat(10) { index ->
            Box(
                Modifier
                    .weight(1f)
                    .height(12.dp)
                    .background(if (index * 10 < percentage) filled else empty),
            )
        }
    }
}

@Composable
private fun CommandLine(text: String) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = text,
            style = OpsTheme.typography.mono,
            color = OpsTheme.colors.text,
            modifier = Modifier
                .weight(1f, fill = false)
                .semantics { liveRegion = LiveRegionMode.Polite },
        )
        // Cursor: solid on purpose, blinking is tiring on a small screen
        Box(
            Modifier
                .size(width = 9.dp, height = 17.dp)
                .background(OpsTheme.colors.accent),
        )
    }
}

@Composable
private fun TerminalButton(text: String, onClick: () -> Unit, enabled: Boolean = true) {
    val colors = OpsTheme.colors
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = OpsTheme.shapes.button,
        colors = ButtonDefaults.buttonColors(
            containerColor = colors.accent,
            contentColor = colors.onAccent,
            disabledContainerColor = colors.inactive,
            disabledContentColor = colors.text,
        ),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 54.dp),
    ) {
        Text(text, style = OpsTheme.typography.button)
    }
}

// A message is only shown while its project is still the selected one
private fun commandText(message: ProjectsMessage?, selected: ProjectOverview): String = when {
    message is ProjectsMessage.CheckInLogged && message.projectName == selected.name ->
        "Check-in logged for \"${selected.name}\"."

    message is ProjectsMessage.CheckInFailed && message.projectName == selected.name ->
        "ERROR: check-in failed for \"${selected.name}\". Try again."

    message is ProjectsMessage.NextStepSaved && message.projectName == selected.name ->
        "Left off at saved for \"${selected.name}\"."

    message is ProjectsMessage.ProjectAdded && message.projectName == selected.name ->
        "Project \"${selected.name}\" added."

    // The project already left the list, so it cannot be compared with the selected one
    message is ProjectsMessage.StatusChanged ->
        "\"${message.projectName}\" ${message.status.name.lowercase()}."

    message is ProjectsMessage.StatusFailed ->
        "ERROR: could not change \"${message.projectName}\". Try again."

    message == ProjectsMessage.RefreshFailed -> "ERROR: could not refresh. Showing the last data."

    else -> "> log \"${selected.name}\""
}

@Composable
private fun PreviewScreen(state: ProjectsUiState) {
    OpsTerminalTheme(OpsStyle.Terminal) {
        Surface {
            ProjectsTerminal(
                state = state,
                today = PreviewToday,
                onCheckIn = {},
                onOpen = {},
                onRetry = {},
                onOpenAppearance = {},
            )
        }
    }
}

@Preview
@Composable
private fun LoadedPreview() = PreviewScreen(ProjectsUiState.Loaded(PreviewProjects))

@Preview
@Composable
private fun ErrorPreview() = PreviewScreen(ProjectsUiState.Error)