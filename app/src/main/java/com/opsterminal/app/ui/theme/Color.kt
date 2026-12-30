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

val PhosphorClean = OpsColors(
    background = Color(0xFF0A120C),
    panel = Color(0xFF15231A),
    text = Color(0xFFE2F3E6),
    textDim = Color(0xFF9DBCA5),
    accent = Color(0xFF4AF68A),
    onAccent = Color(0xFF06120A),
    line = Color(0xFF2B4433),
    inactive = Color(0xFF2B4433),
    alert = Color(0xFFFF8800),
)

val PhosphorTerminal = OpsColors(
    background = Color(0xFF050B06),
    panel = Color(0xFF050B06),
    text = Color(0xFF4AF68A),
    textDim = Color(0xFF4AF68A),
    accent = Color(0xFF4AF68A),
    onAccent = Color(0xFF050B06),
    line = Color(0xFF1F8F3F),
    inactive = Color(0xFF123D1F),
    alert = Color(0xFFFF8800),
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

val LcdClean = OpsColors(
    background = Color(0xFFC8D1B4),
    panel = Color(0xFFDBE2CC),
    text = Color(0xFF182016),
    textDim = Color(0xFF3F4A39),
    accent = Color(0xFF182016),
    onAccent = Color(0xFFDBE2CC),
    line = Color(0xFFA9B492),
    inactive = Color(0xFFA9B492),
    alert = Color(0xFF8C280B),
)

val LcdTerminal = OpsColors(
    background = Color(0xFFB9C4A2),
    panel = Color(0xFFB9C4A2),
    text = Color(0xFF182016),
    textDim = Color(0xFF182016),
    accent = Color(0xFF182016),
    onAccent = Color(0xFFB9C4A2),
    line = Color(0xFF616C52),
    inactive = Color(0xFFA7B38E),
    alert = Color(0xFF8C280B),
)

val BoneClean = OpsColors(
    background = Color(0xFF1B1A18),
    panel = Color(0xFF2A2825),
    text = Color(0xFFF0EBDF),
    textDim = Color(0xFFB8B2A5),
    accent = Color(0xFFE8E2D4),
    onAccent = Color(0xFF1B1A18),
    line = Color(0xFF4A4741),
    inactive = Color(0xFF4A4741),
    alert = Color(0xFFFF8F6B),
)

val BoneTerminal = OpsColors(
    background = Color(0xFF171614),
    panel = Color(0xFF171614),
    text = Color(0xFFE8E2D4),
    textDim = Color(0xFFE8E2D4),
    accent = Color(0xFFE8E2D4),
    onAccent = Color(0xFF171614),
    line = Color(0xFF6B665B),
    inactive = Color(0xFF35322D),
    alert = Color(0xFFFF8F6B),
)