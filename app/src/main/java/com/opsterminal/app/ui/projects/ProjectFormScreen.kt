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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import java.time.LocalDate

@Composable
fun ProjectFormScreen(
    form: ProjectFormState,
    onSave: (name: String, description: String, dueDate: LocalDate?) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = OpsTheme.colors
    val type = OpsTheme.typography

    // Saveable, so the values survive a rotation
    var name by rememberSaveable { mutableStateOf("") }
    var description by rememberSaveable { mutableStateOf("") }
    var dueDate by rememberSaveable { mutableStateOf<LocalDate?>(null) }
    var isPickingDate by remember { mutableStateOf(false) }

    val canSave = name.isNotBlank() && !form.isSaving
    val save = { if (canSave) onSave(name, description, dueDate) }
    val nameFocus = remember { FocusRequester() }

    BackHandler(onBack = onClose)
    LaunchedEffect(Unit) { nameFocus.requestFocus() }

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
            text = "< Projects",
            style = type.body,
            color = colors.textDim,
            modifier = Modifier
                .clickable(onClick = onClose)
                .padding(vertical = 12.dp),
        )
        Text("New project", style = type.title, color = colors.text)

        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text("Name") },
            isError = form.error == ProjectFormError.NameTaken,
            enabled = !form.isSaving,
            textStyle = type.body,
            shape = OpsTheme.shapes.button,
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.None,
                imeAction = ImeAction.Done,
            ),
            keyboardActions = KeyboardActions(onDone = { save() }),
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(nameFocus),
        )
        OutlinedTextField(
            value = description,
            onValueChange = { description = it },
            label = { Text("Description (optional)") },
            enabled = !form.isSaving,
            textStyle = type.body,
            shape = OpsTheme.shapes.button,
            minLines = 2,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            modifier = Modifier.fillMaxWidth(),
        )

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

        form.error?.let { Text(errorText(it), style = type.mono, color = colors.alert) }

        Button(
            onClick = { save() },
            enabled = canSave,
            shape = OpsTheme.shapes.button,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 54.dp),
        ) {
            Text(if (form.isSaving) "Saving..." else "Add project", style = type.button)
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

private fun errorText(error: ProjectFormError): String = when (error) {
    // Paused and archived projects are not in the list, so the cause may not be obvious
    ProjectFormError.NameTaken -> "> That name is in use, maybe by a paused or archived project."
    ProjectFormError.Failed -> "> Could not save. Your text is still here, try again."
}

@Composable
private fun PreviewScreen(style: OpsStyle, form: ProjectFormState) {
    OpsTerminalTheme(style) {
        Surface {
            ProjectFormScreen(form, onSave = { _, _, _ -> }, onClose = {})
        }
    }
}

@Preview
@Composable
private fun CleanPreview() = PreviewScreen(OpsStyle.Clean, ProjectFormState())

@Preview
@Composable
private fun TerminalNameTakenPreview() =
    PreviewScreen(OpsStyle.Terminal, ProjectFormState(error = ProjectFormError.NameTaken))