package com.opsterminal.app.ui.projects

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.opsterminal.app.ui.theme.OpsStyle
import com.opsterminal.app.ui.theme.OpsTerminalTheme
import com.opsterminal.app.ui.theme.OpsTheme
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

// Same values as the API
private val Priorities = listOf("low", "medium", "high")

@Composable
fun TaskFormScreen(
    projectName: String,
    form: TaskFormState,
    onSave: (title: String, priority: String, dueDate: LocalDate?) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = OpsTheme.colors
    val type = OpsTheme.typography

    // Saveable, so the values survive a rotation
    var title by rememberSaveable { mutableStateOf("") }
    var priority by rememberSaveable { mutableStateOf("medium") }
    var dueDate by rememberSaveable { mutableStateOf<LocalDate?>(null) }
    var isPickingDate by remember { mutableStateOf(false) }

    val canSave = title.isNotBlank() && !form.isSaving
    val save = { if (canSave) onSave(title, priority, dueDate) }
    val titleFocus = remember { FocusRequester() }

    BackHandler(onBack = onClose)
    // Opens the keyboard right away: adding a task should take seconds
    LaunchedEffect(Unit) { titleFocus.requestFocus() }

    Column(
        modifier = modifier
            .fillMaxSize()
            // Keeps the button reachable while the keyboard is open
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            text = "< $projectName",
            style = type.body,
            color = colors.textDim,
            modifier = Modifier
                .clickable(onClick = onClose)
                .padding(vertical = 12.dp),
        )
        Text("New task", style = type.title, color = colors.text)

        OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            label = { Text("Title") },
            enabled = !form.isSaving,
            textStyle = type.body,
            shape = OpsTheme.shapes.button,
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Sentences,
                imeAction = ImeAction.Done,
            ),
            keyboardActions = KeyboardActions(onDone = { save() }),
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(titleFocus),
        )

        Text("Priority", style = type.body, color = colors.textDim)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Priorities.forEach { option ->
                FilterChip(
                    selected = option == priority,
                    onClick = { priority = option },
                    enabled = !form.isSaving,
                    label = { Text(option, style = type.body) },
                )
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = { isPickingDate = true }, enabled = !form.isSaving) {
                Text(dueDate?.let { "Due ${it.format(HeaderDate)}" } ?: "Add due date", style = type.body)
            }
            if (dueDate != null) {
                TextButton(onClick = { dueDate = null }, enabled = !form.isSaving) {
                    Text("Clear", style = type.body)
                }
            }
        }

        if (form.hasFailed) {
            Text("> Could not save. Your text is still here, try again.", style = type.mono, color = colors.alert)
        }

        Button(
            onClick = { save() },
            enabled = canSave,
            shape = OpsTheme.shapes.button,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 54.dp),
        ) {
            Text(if (form.isSaving) "Saving..." else "Add task", style = type.button)
        }
    }

    if (isPickingDate) {
        DueDateDialog(
            initialDate = dueDate,
            onConfirm = {
                dueDate = it
                isPickingDate = false
            },
            onDismiss = { isPickingDate = false },
        )
    }
}

// The picker works with UTC midnights, so UTC is used on both sides. With the phone's time zone,
// the chosen day would move back by one in Mexico
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DueDateDialog(initialDate: LocalDate?, onConfirm: (LocalDate?) -> Unit, onDismiss: () -> Unit) {
    val type = OpsTheme.typography
    val pickerState = rememberDatePickerState(
        initialSelectedDateMillis = initialDate?.atStartOfDay(ZoneOffset.UTC)?.toInstant()?.toEpochMilli(),
    )

    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    onConfirm(
                        pickerState.selectedDateMillis?.let {
                            Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate()
                        },
                    )
                },
            ) { Text("OK", style = type.body) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", style = type.body) }
        },
    ) {
        DatePicker(state = pickerState)
    }
}

@Composable
private fun PreviewScreen(style: OpsStyle, form: TaskFormState) {
    OpsTerminalTheme(style) {
        Surface {
            TaskFormScreen("Financial Help", form, onSave = { _, _, _ -> }, onClose = {})
        }
    }
}

@Preview
@Composable
private fun CleanPreview() = PreviewScreen(OpsStyle.Clean, TaskFormState())

@Preview
@Composable
private fun TerminalFailedPreview() = PreviewScreen(OpsStyle.Terminal, TaskFormState(hasFailed = true))