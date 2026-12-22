package com.opsterminal.app.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp

// Temporary: removed once the project list exists
@Composable
fun ThemeSample(modifier: Modifier = Modifier) {
    val colors = OpsTheme.colors
    val type = OpsTheme.typography

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.background)
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text("> ops_terminal", style = type.title, color = colors.text)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.accent, OpsTheme.shapes.card)
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text("Financial Help", style = type.projectName, color = colors.onAccent)
            Text("Left off at: pull Firestore data into Room", style = type.body, color = colors.onAccent)
        }
        Text("streak: 0", style = type.body, color = colors.alert)
        Text("> Check-in logged for \"SoundPulse\".", style = type.mono, color = colors.textDim)
    }
}

@Preview
@Composable
private fun CleanPreview() {
    OpsTerminalTheme(OpsStyle.Clean) { ThemeSample() }
}

@Preview
@Composable
private fun TerminalPreview() {
    OpsTerminalTheme(OpsStyle.Terminal) { ThemeSample() }
}