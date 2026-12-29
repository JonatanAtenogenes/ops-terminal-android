package com.opsterminal.app.ui.projects

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.opsterminal.app.domain.DueTask
import com.opsterminal.app.domain.Report
import com.opsterminal.app.ui.theme.OpsStyle
import com.opsterminal.app.ui.theme.OpsTerminalTheme
import com.opsterminal.app.ui.theme.OpsTheme

@Composable
fun ReportScreen(
    state: ReportState,
    onCompleteTask: (String) -> Unit,
    onOpenProject: (DueTask) -> Unit,
    onRetry: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = OpsTheme.colors
    val type = OpsTheme.typography
    var selectedTask by remember { mutableStateOf<DueTask?>(null) }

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
        Text("Report", style = type.title, color = colors.text)

        val report = state.report
        when {
            report != null -> {
                if (report.overdue.isEmpty() && report.today.isEmpty()) {
                    StatusLine("> Nothing overdue or due today.")
                }
                LazyColumn(modifier = Modifier.weight(1f)) {
                    section("Overdue", report.overdue, state.completingTaskId) { selectedTask = it }
                    section("Due today", report.today, state.completingTaskId) { selectedTask = it }
                }
                state.message?.let { StatusLine(messageText(it)) }
            }

            state.hasFailed -> {
                StatusLine("> Could not load the report.")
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
                if (rememberIsLoadingSlow()) "> Waking up the server, up to a minute..." else "> Loading report...",
            )
        }
    }

    selectedTask?.let { task ->
        TaskDialog(
            task = task,
            onComplete = {
                selectedTask = null
                onCompleteTask(task.id)
            },
            onOpenProject = {
                selectedTask = null
                onOpenProject(task)
            },
            onDismiss = { selectedTask = null },
        )
    }
}

// An empty section is left out, header included
private fun LazyListScope.section(
    title: String,
    tasks: List<DueTask>,
    completingTaskId: String?,
    onTaskClick: (DueTask) -> Unit,
) {
    if (tasks.isEmpty()) return

    item(key = title) {
        Text(
            text = "$title: ${tasks.size}",
            style = OpsTheme.typography.projectName,
            color = OpsTheme.colors.text,
            modifier = Modifier
                .padding(top = 12.dp, bottom = 8.dp)
                .semantics { heading() },
        )
    }
    items(tasks, key = { it.id }) { task ->
        DueTaskRow(
            task = task,
            isCompleting = task.id == completingTaskId,
            enabled = completingTaskId == null,
            onClick = { onTaskClick(task) },
            modifier = Modifier.animateItem(),
        )
    }
}

@Composable
private fun DueTaskRow(
    task: DueTask,
    isCompleting: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = OpsTheme.colors
    val type = OpsTheme.typography

    Column(modifier) {
        HorizontalDivider(color = colors.line)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(enabled = enabled, onClickLabel = "Complete or open project", onClick = onClick)
                .heightIn(min = 52.dp)
                .padding(vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(if (isCompleting) "[…]" else "[ ]", style = type.mono, color = colors.accent)
            Column(modifier = Modifier.weight(1f)) {
                Text(task.title, style = type.body, color = colors.text)
                Text(task.projectName, style = type.mono, color = colors.textDim)
                if (task.daysLate > 0) {
                    Text(
                        text = if (task.daysLate == 1) "1 day late" else "${task.daysLate} days late",
                        style = type.mono,
                        color = colors.alert,
                    )
                }
            }
            Text(task.priority, style = type.mono, color = colors.textDim)
        }
    }
}

// Completing cannot be undone, so one accidental tap must not be enough
@Composable
private fun TaskDialog(
    task: DueTask,
    onComplete: () -> Unit,
    onOpenProject: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = OpsTheme.colors
    val type = OpsTheme.typography

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.panel,
        titleContentColor = colors.text,
        textContentColor = colors.textDim,
        shape = OpsTheme.shapes.card,
        title = { Text("Complete this task?", style = type.projectName) },
        text = {
            Text(
                text = "${task.title}\n\nThis also logs today's check-in for ${task.projectName}.",
                style = type.body,
            )
        },
        confirmButton = {
            TextButton(onClick = onComplete) { Text("Complete", style = type.body) }
        },
        dismissButton = {
            TextButton(onClick = onOpenProject) { Text("Open project", style = type.body) }
            TextButton(onClick = onDismiss) { Text("Cancel", style = type.body) }
        },
    )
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

private fun messageText(message: ReportMessage): String = when (message) {
    is ReportMessage.TaskCompleted -> "> Completed \"${message.title}\"."
    is ReportMessage.TaskFailed -> "> Could not complete \"${message.title}\". Try again."
    ReportMessage.RefreshFailed -> "> Could not refresh. Showing the last data."
}

private val PreviewState = ReportState(
    report = Report(
        overdue = listOf(
            DueTask("1", "Conflict screen", "high", "a", "financial-help", daysLate = 5),
            DueTask("2", "Move the logging test to Go", "low", "b", "home-server", daysLate = 1),
        ),
        today = listOf(
            DueTask("3", "Daily report and on-time stats", "medium", "c", "ops-terminal", daysLate = 0),
        ),
    ),
)

@Composable
private fun PreviewScreen(style: OpsStyle, state: ReportState) {
    OpsTerminalTheme(style) {
        Surface {
            ReportScreen(state, onCompleteTask = {}, onOpenProject = {}, onRetry = {}, onClose = {})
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
private fun EmptyPreview() =
    PreviewScreen(OpsStyle.Clean, ReportState(report = Report(emptyList(), emptyList())))