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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.opsterminal.app.R
import com.opsterminal.app.domain.ProjectOverview
import com.opsterminal.app.ui.theme.OpsTerminalTheme
import com.opsterminal.app.ui.theme.OpsTheme
import java.time.LocalDate

@Composable
fun ProjectsClean(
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
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        Header(today, onOpenAppearance)
        when (state) {
            ProjectsUiState.Loading -> StatusLine(
                if (rememberIsLoadingSlow()) "> Waking up the server, up to a minute..." else "> Loading projects...",
            )

            ProjectsUiState.Error -> {
                StatusLine("> Could not load projects.")
                PrimaryButton(text = "Retry", onClick = onRetry)
            }

            is ProjectsUiState.Loaded -> {
                if (state.projects.isNotEmpty()) {
                    ProjectList(state, today, onCheckIn, onOpen, Modifier.weight(1f))
                }
                StatusLine(statusText(state))
            }
        }
    }
}

@Composable
private fun Header(today: LocalDate, onOpenAppearance: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "> ops_terminal",
            style = OpsTheme.typography.title,
            color = OpsTheme.colors.text,
            modifier = Modifier.clickable(onClickLabel = "Change appearance", onClick = onOpenAppearance),
        )
        Text(today.format(HeaderDate), style = OpsTheme.typography.body, color = OpsTheme.colors.textDim)
    }
}

@Composable
private fun ProjectList(
    state: ProjectsUiState.Loaded,
    today: LocalDate,
    onCheckIn: (String) -> Unit,
    onOpen: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(modifier = modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Fixed key: with the project id, the list would scroll to follow it after a check-in
        item(key = "featured") {
            val project = state.projects.first()
            FeaturedCard(
                project = project,
                today = today,
                isCheckingIn = state.checkingInId == project.id,
                onCheckIn = { onCheckIn(project.id) },
                onOpen = { onOpen(project.id) },
            )
        }
        items(state.projects.drop(1), key = { it.id }) { project ->
            ProjectRow(
                project = project,
                isCheckingIn = state.checkingInId == project.id,
                onCheckIn = { onCheckIn(project.id) },
                onOpen = { onOpen(project.id) },
                modifier = Modifier.animateItem(),
            )
        }
    }
}

@Composable
private fun FeaturedCard(
    project: ProjectOverview,
    today: LocalDate,
    isCheckingIn: Boolean,
    onCheckIn: () -> Unit,
    onOpen: () -> Unit,
) {
    val colors = OpsTheme.colors
    val type = OpsTheme.typography

    Column(
        modifier = Modifier
            .fillMaxWidth()
            // Clipped first, so the touch ripple follows the rounded corners
            .clip(OpsTheme.shapes.card)
            .background(colors.accent)
            .clickable(onClickLabel = "Open project", onClick = onOpen)
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                text = project.name,
                style = type.projectName,
                color = colors.onAccent,
                modifier = Modifier
                    .weight(1f)
                    .alignByBaseline(),
            )
            Text(
                text = coldLabel(project.lastCheckIn, today),
                style = type.body,
                color = colors.onAccent,
                modifier = Modifier.alignByBaseline(),
            )
        }
        WeekBars(
            days = project.last7Days,
            height = 18.dp,
            active = colors.onAccent,
            inactive = Color.Transparent,
            outline = colors.onAccent,
        )
        project.nextStep?.let {
            Text("Left off at: $it", style = type.body, color = colors.onAccent)
        }
        Button(
            onClick = onCheckIn,
            enabled = !project.checkedInToday,
            shape = OpsTheme.shapes.button,
            colors = ButtonDefaults.buttonColors(
                containerColor = colors.onAccent,
                contentColor = colors.accent,
                disabledContainerColor = Color.Transparent,
                disabledContentColor = colors.onAccent,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 54.dp),
        ) {
            val label = when {
                isCheckingIn -> "Logging..."
                project.checkedInToday -> "Checked in"
                else -> "Log check-in"
            }
            Text(label, style = type.button)
        }
    }
}

@Composable
private fun ProjectRow(
    project: ProjectOverview,
    isCheckingIn: Boolean,
    onCheckIn: () -> Unit,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = OpsTheme.colors
    val type = OpsTheme.typography

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(OpsTheme.shapes.card)
            .background(colors.panel)
            .clickable(onClickLabel = "Open project", onClick = onOpen)
            .padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = project.name,
                    style = type.projectName,
                    color = colors.text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .alignByBaseline(),
                )
                Text(
                    text = "streak: ${project.currentStreak}",
                    style = type.body,
                    color = if (project.currentStreak == 0) colors.alert else colors.textDim,
                    modifier = Modifier.alignByBaseline(),
                )
            }
            project.nextStep?.let {
                Text(
                    text = it,
                    style = type.body,
                    color = colors.textDim,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            WeekBars(
                days = project.last7Days,
                height = 10.dp,
                active = colors.accent,
                inactive = colors.inactive,
            )
        }
        CheckInCircle(project, isCheckingIn, onCheckIn)
    }
}

@Composable
private fun CheckInCircle(project: ProjectOverview, isCheckingIn: Boolean, onCheckIn: () -> Unit) {
    val colors = OpsTheme.colors
    val description =
        if (project.checkedInToday) "${project.name} checked in today" else "Log check-in for ${project.name}"

    OutlinedIconButton(
        onClick = onCheckIn,
        enabled = !project.checkedInToday,
        shape = CircleShape,
        border = BorderStroke(2.dp, colors.accent),
        colors = IconButtonDefaults.outlinedIconButtonColors(
            contentColor = colors.accent,
            disabledContainerColor = colors.accent,
            disabledContentColor = colors.onAccent,
        ),
        modifier = Modifier
            .size(52.dp)
            .semantics { contentDescription = description },
    ) {
        when {
            isCheckingIn -> CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                color = colors.accent,
                strokeWidth = 2.dp,
            )

            project.checkedInToday -> Icon(painterResource(R.drawable.ic_check), contentDescription = null)
        }
    }
}

@Composable
private fun WeekBars(
    days: List<Boolean>,
    height: Dp,
    active: Color,
    inactive: Color,
    outline: Color = Color.Transparent,
) {
    val shape = RoundedCornerShape(4.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            // Read as one sentence instead of seven unlabeled boxes
            .clearAndSetSemantics {
                contentDescription = "Active ${days.count { it }} of the last ${days.size} days"
            },
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        days.forEach { isActive ->
            Box(
                Modifier
                    .weight(1f)
                    .height(height)
                    .background(if (isActive) active else inactive, shape)
                    .border(2.dp, outline, shape),
            )
        }
    }
}

@Composable
private fun PrimaryButton(text: String, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        shape = OpsTheme.shapes.button,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 54.dp),
    ) {
        Text(text, style = OpsTheme.typography.button)
    }
}

@Composable
private fun StatusLine(text: String) {
    Text(
        text = text,
        style = OpsTheme.typography.mono,
        color = OpsTheme.colors.textDim,
        // Announced by TalkBack when it changes
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
    )
}

private fun statusText(state: ProjectsUiState.Loaded): String = when (val message = state.message) {
    is ProjectsMessage.CheckInLogged -> "> Check-in logged for \"${message.projectName}\"."
    is ProjectsMessage.CheckInFailed -> "> Check-in failed for \"${message.projectName}\". Try again."
    is ProjectsMessage.NextStepSaved -> "> Left off at saved for \"${message.projectName}\"."
    is ProjectsMessage.ProjectAdded -> "> Project \"${message.projectName}\" added."
    is ProjectsMessage.StatusChanged ->
        "> \"${message.projectName}\" ${message.status.name.lowercase()}."
    is ProjectsMessage.StatusFailed -> "> Could not change \"${message.projectName}\". Try again."
    ProjectsMessage.RefreshFailed -> "> Could not refresh. Showing the last data."
    null -> if (state.projects.isEmpty()) "> No active projects." else "> ${state.projects.size} active"
}

internal val PreviewToday = LocalDate.of(2026, 12, 22)

internal val PreviewProjects = listOf(
    ProjectOverview("1", "EPUB reader", 0, 0, null, List(7) { false }, null),
    ProjectOverview(
        "2", "A project with a very long name", 60, 0,
        PreviewToday.minusDays(9), List(7) { false }, "pull Firestore data into Room",
    ),
    ProjectOverview(
        "3", "SoundPulse", 40, 3,
        PreviewToday, listOf(false, false, false, false, true, true, true), "tap a track to play it",
    ),
)

@Composable
private fun PreviewScreen(state: ProjectsUiState) {
    OpsTerminalTheme {
        Surface {
            ProjectsClean(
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
private fun EmptyPreview() = PreviewScreen(ProjectsUiState.Loaded(emptyList()))

@Preview
@Composable
private fun ErrorPreview() = PreviewScreen(ProjectsUiState.Error)