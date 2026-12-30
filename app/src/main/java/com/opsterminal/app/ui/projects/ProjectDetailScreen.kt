package com.opsterminal.app.ui.projects

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.opsterminal.app.domain.ProjectDetail
import com.opsterminal.app.domain.ProjectStatus
import com.opsterminal.app.domain.Task
import com.opsterminal.app.domain.TaskStatus
import com.opsterminal.app.ui.theme.OpsStyle
import com.opsterminal.app.ui.theme.OpsTerminalTheme
import com.opsterminal.app.ui.theme.OpsTheme
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val DueDate = DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH)

@Composable
fun ProjectDetailScreen(
    state: ProjectDetailState,
    today: LocalDate,
    onAddTask: () -> Unit,
    onCompleteTask: (String) -> Unit,
    onDeleteTask: (String) -> Unit,
    onOpenForm: () -> Unit,
    onSetStatus: (ProjectStatus) -> Unit,
    onRetry: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = OpsTheme.colors
    val type = OpsTheme.typography
    var taskToComplete by remember { mutableStateOf<Task?>(null) }
    var taskToDelete by remember { mutableStateOf<Task?>(null) }

    BackHandler(onBack = onClose)

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "< Projects",
                style = type.body,
                color = colors.textDim,
                modifier = Modifier
                    .clickable(onClick = onClose)
                    .padding(vertical = 12.dp),
            )
            Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.End) {
                // Waits for a task being changed, since both close or reload this screen
                val enabled = state.busyTaskId == null
                TextButton(onClick = { onSetStatus(ProjectStatus.Paused) }, enabled = enabled) {
                    Text("Pause", style = type.body)
                }
                TextButton(onClick = { onSetStatus(ProjectStatus.Archived) }, enabled = enabled) {
                    Text("Archive", style = type.body)
                }
            }
        }
        Text(state.name, style = type.title, color = colors.text)

        val detail = state.detail
        when {
            detail != null -> {
                DetailContent(
                    detail = detail,
                    today = today,
                    busyTaskId = state.busyTaskId,
                    onAddTask = onAddTask,
                    // A finished task can only be deleted
                    onTaskClick = { if (it.status == TaskStatus.Done) taskToDelete = it else taskToComplete = it },
                    modifier = Modifier.weight(1f),
                )
                state.message?.let { StatusLine(messageText(it)) }
                PrimaryButton(text = "Check-in and note", onClick = onOpenForm)
            }

            state.hasFailed -> {
                StatusLine("> Could not load the project.")
                PrimaryButton(text = "Retry", onClick = onRetry)
            }

            else -> StatusLine(
                if (rememberIsLoadingSlow()) "> Waking up the server, up to a minute..." else "> Loading project...",
            )
        }
    }

    taskToComplete?.let { task ->
        CompleteDialog(
            task = task,
            onConfirm = {
                taskToComplete = null
                onCompleteTask(task.id)
            },
            onDelete = {
                taskToComplete = null
                taskToDelete = task
            },
            onDismiss = { taskToComplete = null },
        )
    }

    taskToDelete?.let { task ->
        DeleteDialog(
            title = "Delete this task?",
            text = "${task.title}\n\nIt can't be restored from the app.",
            onConfirm = {
                taskToDelete = null
                onDeleteTask(task.id)
            },
            onDismiss = { taskToDelete = null },
        )
    }
}

@Composable
private fun DetailContent(
    detail: ProjectDetail,
    today: LocalDate,
    busyTaskId: String?,
    onAddTask: () -> Unit,
    onTaskClick: (Task) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = OpsTheme.colors
    val type = OpsTheme.typography
    val (done, pending) = detail.tasks.partition { it.status == TaskStatus.Done }

    LazyColumn(modifier = modifier) {
        item(key = "summary") {
            Column(
                modifier = Modifier.padding(bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                val about = listOfNotNull(
                    detail.description,
                    detail.dueDate?.let { "due: ${it.format(DueDate)}" },
                )
                if (about.isNotEmpty()) {
                    Text(about.joinToString("\n"), style = type.body, color = colors.textDim)
                }
                NextStepCard(detail.nextStep)
                ProgressRow(detail.percentage)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "tasks: ${detail.completed} completed, ${detail.pending} pending",
                        style = type.body,
                        color = colors.text,
                    )
                    Text(
                        text = "streak: ${detail.currentStreak}, longest: ${detail.longestStreak}",
                        style = type.body,
                        color = if (detail.currentStreak == 0) colors.alert else colors.text,
                    )
                    detail.onTimePercentage?.let {
                        Text(
                            text = onTimeText(it, detail.averageDelayDays),
                            style = type.body,
                            color = colors.text,
                        )
                    }
                }
            }
        }
        // Above the tasks, so a long list never hides it
        item(key = "add") {
            AddTaskRow(onAddTask)
        }
        if (detail.tasks.isEmpty()) {
            item(key = "empty") {
                Text("No tasks yet.", style = type.body, color = colors.textDim)
            }
        }
        // What is left to do goes first; finished tasks stay at the bottom
        items(pending + done, key = { it.id }) { task ->
            TaskRow(
                task = task,
                today = today,
                isBusy = task.id == busyTaskId,
                enabled = busyTaskId == null,
                onClick = { onTaskClick(task) },
                modifier = Modifier.animateItem(),
            )
        }
    }
}

@Composable
private fun NextStepCard(nextStep: String?) {
    val colors = OpsTheme.colors
    val type = OpsTheme.typography
    val shape = OpsTheme.shapes.card

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.panel, shape)
            .border(1.dp, colors.line, shape)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text("Left off at", style = type.body, fontWeight = FontWeight.Bold, color = colors.text)
        Text(nextStep ?: "Nothing written yet", style = type.body, color = colors.textDim)
    }
}

@Composable
private fun ProgressRow(percentage: Int) {
    val colors = OpsTheme.colors
    val shape = OpsTheme.shapes.bar
    Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            repeat(10) { index ->
                Box(
                    Modifier
                        .weight(1f)
                        .height(14.dp)
                        .background(if (index * 10 < percentage) colors.accent else colors.inactive, shape),
                )
            }
        }
        Text("$percentage%", style = OpsTheme.typography.body, color = colors.text)
    }
}

@Composable
private fun AddTaskRow(onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .heightIn(min = 52.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("+ Add task", style = OpsTheme.typography.button, color = OpsTheme.colors.accent)
    }
}

@Composable
private fun TaskRow(
    task: Task,
    today: LocalDate,
    isBusy: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = OpsTheme.colors
    val type = OpsTheme.typography
    val isDone = task.status == TaskStatus.Done
    val mark = when {
        isBusy -> "[…]"
        isDone -> "[x]"
        task.status == TaskStatus.InProgress -> "[~]"
        else -> "[ ]"
    }

    Column(modifier) {
        HorizontalDivider(color = colors.line)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(
                    enabled = enabled,
                    onClickLabel = if (isDone) "Delete task" else "Complete or delete task",
                    onClick = onClick,
                )
                .heightIn(min = 52.dp)
                .padding(vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(mark, style = type.mono, color = if (isDone) colors.textDim else colors.accent)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = task.title,
                    style = type.body,
                    color = if (isDone) colors.textDim else colors.text,
                    textDecoration = if (isDone) TextDecoration.LineThrough else null,
                )
                if (task.dueDate != null && !isDone) {
                    val isLate = task.dueDate < today
                    Text(
                        text = (if (isLate) "overdue: " else "due: ") + task.dueDate.format(DueDate),
                        style = type.mono,
                        color = if (isLate) colors.alert else colors.textDim,
                    )
                }
            }
            if (!isDone) Text(task.priority, style = type.mono, color = colors.textDim)
        }
    }
}

// Completing cannot be undone, so one accidental tap must not be enough
@Composable
private fun CompleteDialog(
    task: Task,
    onConfirm: () -> Unit,
    onDelete: () -> Unit,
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
        text = { Text("${task.title}\n\nThis also logs today's check-in.", style = type.body) },
        confirmButton = {
            TextButton(onClick = onConfirm) { Text("Complete", style = type.body) }
        },
        dismissButton = {
            // Opens its own confirmation, it does not delete yet
            TextButton(onClick = onDelete) { Text("Delete", style = type.body, color = colors.alert) }
            TextButton(onClick = onDismiss) { Text("Cancel", style = type.body) }
        },
    )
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
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
    )
}

private fun messageText(message: DetailMessage): String = when (message) {
    is DetailMessage.TaskAdded -> "> Added \"${message.title}\"."
    is DetailMessage.TaskCompleted -> "> Completed \"${message.title}\"."
    is DetailMessage.TaskFailed -> "> Could not complete \"${message.title}\". Try again."
    is DetailMessage.TaskDeleted -> "> Deleted \"${message.title}\"."
    is DetailMessage.DeleteFailed -> "> Could not delete \"${message.title}\". Try again."
    DetailMessage.RefreshFailed -> "> Could not refresh. Showing the last data."
}

private val PreviewDetail = ProjectDetail(
    nextStep = "Pull Firestore data into Room",
    percentage = 33,
    completed = 1,
    pending = 2,
    currentStreak = 0,
    longestStreak = 8,
    tasks = listOf(
        Task("1", "Room to Firestore sync", TaskStatus.Done, "high", null),
        Task("2", "Firestore to Room sync", TaskStatus.InProgress, "high", PreviewToday.minusDays(2)),
        Task("3", "Conflict screen", TaskStatus.Todo, "medium", PreviewToday.plusDays(6)),
    ),
)

@Composable
private fun PreviewScreen(style: OpsStyle, state: ProjectDetailState) {
    OpsTerminalTheme(style) {
        Surface {
            ProjectDetailScreen(
                state = state,
                today = PreviewToday,
                onAddTask = {},
                onCompleteTask = {},
                onDeleteTask = {},
                onOpenForm = {},
                onSetStatus = {},
                onRetry = {},
                onClose = {},
            )
        }
    }
}

@Preview
@Composable
private fun CleanPreview() =
    PreviewScreen(OpsStyle.Clean, ProjectDetailState("1", "Financial Help", PreviewDetail))

@Preview
@Composable
private fun TerminalPreview() =
    PreviewScreen(OpsStyle.Terminal, ProjectDetailState("1", "Financial Help", PreviewDetail))

@Preview
@Composable
private fun FailedPreview() =
    PreviewScreen(OpsStyle.Clean, ProjectDetailState("1", "Financial Help", hasFailed = true))