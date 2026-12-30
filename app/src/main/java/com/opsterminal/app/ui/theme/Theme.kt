package com.opsterminal.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf

enum class OpsStyle { Clean, Terminal }

private val LocalOpsColors = staticCompositionLocalOf { MojaveClean }
private val LocalOpsTypography = staticCompositionLocalOf { CleanTypography }
private val LocalOpsShapes = staticCompositionLocalOf { CleanShapes }

// Entry point for screens: OpsTheme.colors.accent, OpsTheme.typography.title
object OpsTheme {
    val colors: OpsColors
        @Composable @ReadOnlyComposable get() = LocalOpsColors.current

    val typography: OpsTypography
        @Composable @ReadOnlyComposable get() = LocalOpsTypography.current

    val shapes: OpsShapes
        @Composable @ReadOnlyComposable get() = LocalOpsShapes.current
}

@Composable
fun OpsTerminalTheme(
    style: OpsStyle = OpsStyle.Clean,
    palette: OpsPalette = OpsPalette.Mojave,
    content: @Composable () -> Unit,
) {
    val colors = palette.colors(style)
    val typography = when (style) {
        OpsStyle.Clean -> CleanTypography
        OpsStyle.Terminal -> TerminalTypography
    }
    val shapes = when (style) {
        OpsStyle.Clean -> CleanShapes
        OpsStyle.Terminal -> TerminalShapes
    }
    // Decides the colors that are not set below
    val baseScheme = if (palette.isLight) lightColorScheme() else darkColorScheme()

    CompositionLocalProvider(
        LocalOpsColors provides colors,
        LocalOpsTypography provides typography,
        LocalOpsShapes provides shapes,
    ) {
        // Material components read their colors from here
        MaterialTheme(
            colorScheme = baseScheme.copy(
                primary = colors.accent,
                onPrimary = colors.onAccent,
                background = colors.background,
                onBackground = colors.text,
                surface = colors.background,
                onSurface = colors.text,
                surfaceVariant = colors.panel,
                onSurfaceVariant = colors.textDim,
                outline = colors.line,
                error = colors.alert,
                // Dialogs and selected chips
                surfaceContainerHigh = colors.panel,
                secondaryContainer = colors.accent,
                onSecondaryContainer = colors.onAccent,
            ),
            content = content,
        )
    }
}