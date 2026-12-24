package com.opsterminal.app.ui.projects

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.opsterminal.app.ui.theme.OpsStyle
import com.opsterminal.app.ui.theme.OpsTerminalTheme
import com.opsterminal.app.ui.theme.OpsTheme

// Same limit as the API
private const val NEXT_STEP_MAX_LENGTH = 500

@Composable
fun CheckInScreen(
    form: CheckInFormState,
    onSave: (note: String, nextStep: String, logCheckIn: Boolean) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = OpsTheme.colors
    val type = OpsTheme.typography
    val project = form.project

    // Saveable, so the text survives a rotation
    var note by rememberSaveable(project.id) { mutableStateOf("") }
    var nextStep by rememberSaveable(project.id) { mutableStateOf(project.nextStep.orEmpty()) }
    val nextStepChanged = nextStep.trim() != project.nextStep.orEmpty()

    BackHandler(onBack = onClose)

    Column(
        modifier = modifier
            .fillMaxSize()
            // Keeps the buttons reachable while the keyboard is open
            .imePadding()
            .verticalScroll(rememberScrollState())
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
        Text(project.name, style = type.title, color = colors.text)

        OutlinedTextField(
            value = note,
            onValueChange = { note = it },
            label = { Text("What did you do? (optional)") },
            supportingText = if (project.checkedInToday) {
                { Text("Replaces today's note. Leave it empty to keep it.") }
            } else {
                null
            },
            enabled = !form.isSaving,
            textStyle = type.body,
            shape = OpsTheme.shapes.button,
            minLines = 3,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = nextStep,
            onValueChange = { nextStep = it.take(NEXT_STEP_MAX_LENGTH) },
            label = { Text("Left off at") },
            enabled = !form.isSaving,
            textStyle = type.body,
            shape = OpsTheme.shapes.button,
            minLines = 2,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            modifier = Modifier.fillMaxWidth(),
        )

        if (form.hasFailed) {
            Text("> Could not save. Your text is still here, try again.", style = type.mono, color = colors.alert)
        }

        Button(
            // Once checked in, a new check-in is only sent to save a note
            onClick = { onSave(note, nextStep, !project.checkedInToday || note.isNotBlank()) },
            enabled = !form.isSaving && (!project.checkedInToday || note.isNotBlank() || nextStepChanged),
            shape = OpsTheme.shapes.button,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 54.dp),
        ) {
            val label = when {
                form.isSaving -> "Saving..."
                project.checkedInToday -> "Save"
                else -> "Log check-in"
            }
            Text(label, style = type.button)
        }
        // Lets the user plan a project without claiming progress on it
        if (!project.checkedInToday) {
            TextButton(
                onClick = { onSave("", nextStep, false) },
                enabled = !form.isSaving && nextStepChanged,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
            ) {
                Text("Save Left off at only", style = type.body)
            }
        }
    }
}

@Preview
@Composable
private fun CleanPreview() {
    OpsTerminalTheme {
        Surface {
            CheckInScreen(CheckInFormState(PreviewProjects[1]), onSave = { _, _, _ -> }, onClose = {})
        }
    }
}

@Preview
@Composable
private fun TerminalFailedPreview() {
    OpsTerminalTheme(OpsStyle.Terminal) {
        Surface {
            CheckInScreen(
                form = CheckInFormState(PreviewProjects[2], hasFailed = true),
                onSave = { _, _, _ -> },
                onClose = {},
            )
        }
    }
}