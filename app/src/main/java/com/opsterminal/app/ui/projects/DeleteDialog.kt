package com.opsterminal.app.ui.projects

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import com.opsterminal.app.ui.theme.OpsTheme

@Composable
internal fun DeleteDialog(
    title: String,
    text: String,
    onConfirm: () -> Unit,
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
        title = { Text(title, style = type.projectName) },
        text = { Text(text, style = type.body) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text("Delete", style = type.body, color = colors.alert)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", style = type.body) }
        },
    )
}