package com.opsterminal.app.ui.appearance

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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.opsterminal.app.ui.theme.Appearance
import com.opsterminal.app.ui.theme.OpsColors
import com.opsterminal.app.ui.theme.OpsPalette
import com.opsterminal.app.ui.theme.OpsStyle
import com.opsterminal.app.ui.theme.OpsTerminalTheme
import com.opsterminal.app.ui.theme.OpsTheme

// There is no separate preview: each choice applies right away to this same screen
@Composable
fun AppearanceScreen(
    appearance: Appearance,
    onPaletteChange: (OpsPalette) -> Unit,
    onStyleChange: (OpsStyle) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = OpsTheme.colors
    val type = OpsTheme.typography

    BackHandler(onBack = onClose)

    Column(
        modifier = modifier
            .fillMaxSize()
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
        Text("Appearance", style = type.title, color = colors.text)

        Options("Style") {
            OpsStyle.entries.forEach { style ->
                OptionRow(
                    label = style.name,
                    isSelected = style == appearance.style,
                    onSelect = { onStyleChange(style) },
                )
            }
        }
        Options("Theme") {
            OpsPalette.entries.forEach { palette ->
                OptionRow(
                    label = palette.label,
                    isSelected = palette == appearance.palette,
                    onSelect = { onPaletteChange(palette) },
                    swatch = palette.colors(appearance.style),
                )
            }
        }
    }
}

@Composable
private fun Options(title: String, rows: @Composable () -> Unit) {
    Column {
        Text(
            text = title,
            style = OpsTheme.typography.projectName,
            color = OpsTheme.colors.text,
            modifier = Modifier
                .padding(vertical = 8.dp)
                .semantics { heading() },
        )
        Column(Modifier.selectableGroup()) { rows() }
    }
}

@Composable
private fun OptionRow(
    label: String,
    isSelected: Boolean,
    onSelect: () -> Unit,
    swatch: OpsColors? = null,
) {
    val colors = OpsTheme.colors
    val type = OpsTheme.typography

    Column {
        HorizontalDivider(color = colors.line)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .selectable(selected = isSelected, role = Role.RadioButton, onClick = onSelect)
                .heightIn(min = 52.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(if (isSelected) "[x]" else "[ ]", style = type.mono, color = colors.accent)
            Text(label, style = type.body, color = colors.text, modifier = Modifier.weight(1f))
            if (swatch != null) Swatch(swatch)
        }
    }
}

/** The background, accent and alert of a theme, to recognize it before choosing it. */
@Composable
private fun Swatch(swatch: OpsColors) {
    Row(Modifier.border(1.dp, OpsTheme.colors.line)) {
        listOf(swatch.background, swatch.accent, swatch.alert).forEach { color ->
            Box(
                Modifier
                    .size(24.dp)
                    .background(color),
            )
        }
    }
}

@Composable
private fun PreviewScreen(appearance: Appearance) {
    OpsTerminalTheme(appearance.style, appearance.palette) {
        Surface {
            AppearanceScreen(appearance, onPaletteChange = {}, onStyleChange = {}, onClose = {})
        }
    }
}

@Preview
@Composable
private fun PhosphorPreview() = PreviewScreen(Appearance(OpsPalette.Phosphor, OpsStyle.Terminal))

@Preview
@Composable
private fun LcdPreview() = PreviewScreen(Appearance(OpsPalette.Lcd, OpsStyle.Terminal))

@Preview
@Composable
private fun BonePreview() = PreviewScreen(Appearance(OpsPalette.Bone, OpsStyle.Clean))