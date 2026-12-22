package com.opsterminal.app.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

// Slots are named by purpose, not by color
@Immutable
data class OpsColors(
    val background: Color,
    val panel: Color,
    val text: Color,
    val textDim: Color,
    val accent: Color,
    val onAccent: Color,
    val line: Color,
    val inactive: Color,
    val alert: Color,
)

val MojaveClean = OpsColors(
    background = Color(0xFF16130E),
    panel = Color(0xFF27221A),
    text = Color(0xFFF3ECDF),
    textDim = Color(0xFFC4B9A5),
    accent = Color(0xFFFFB642),
    onAccent = Color(0xFF16130E),
    line = Color(0xFF4A4030),
    inactive = Color(0xFF4A4030),
    alert = Color(0xFFFF6B4A),
)

val MojaveTerminal = OpsColors(
    background = Color(0xFF120D05),
    panel = Color(0xFF120D05),
    text = Color(0xFFFFB642),
    textDim = Color(0xFFFFB642),
    accent = Color(0xFFFFB642),
    onAccent = Color(0xFF120D05),
    line = Color(0xFF8A5F1D),
    inactive = Color(0xFF3A2A0F),
    alert = Color(0xFFFF6B4A),
)