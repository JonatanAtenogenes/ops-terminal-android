package com.opsterminal.app.ui.theme

import androidx.annotation.FontRes
import androidx.compose.runtime.Immutable
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.opsterminal.app.R

// One variable file holds every weight, so each weight must be selected explicitly
@OptIn(ExperimentalTextApi::class)
private fun variableFont(@FontRes resId: Int, weight: FontWeight) = Font(
    resId = resId,
    weight = weight,
    variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight)),
)

private val Figtree = FontFamily(
    variableFont(R.font.figtree, FontWeight.Normal),
    variableFont(R.font.figtree, FontWeight.Medium),
    variableFont(R.font.figtree, FontWeight.SemiBold),
)

private val JetBrainsMono = FontFamily(
    variableFont(R.font.jetbrains_mono, FontWeight.Normal),
    variableFont(R.font.jetbrains_mono, FontWeight.Medium),
    variableFont(R.font.jetbrains_mono, FontWeight.Bold),
)

@Immutable
data class OpsTypography(
    val title: TextStyle,
    val projectName: TextStyle,
    val body: TextStyle,
    val button: TextStyle,
    val mono: TextStyle, // commits and confirmations, monospaced in both styles
)

private val MonoText = TextStyle(
    fontFamily = JetBrainsMono,
    fontWeight = FontWeight.Normal,
    fontSize = 14.sp,
    lineHeight = 1.4.em,
)

val CleanTypography = OpsTypography(
    title = TextStyle(fontFamily = JetBrainsMono, fontWeight = FontWeight.Medium, fontSize = 20.sp),
    projectName = TextStyle(fontFamily = Figtree, fontWeight = FontWeight.SemiBold, fontSize = 19.sp),
    body = TextStyle(fontFamily = Figtree, fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 1.4.em),
    button = TextStyle(fontFamily = Figtree, fontWeight = FontWeight.SemiBold, fontSize = 18.sp),
    mono = MonoText,
)

val TerminalTypography = OpsTypography(
    title = TextStyle(fontFamily = JetBrainsMono, fontWeight = FontWeight.Bold, fontSize = 23.sp),
    projectName = TextStyle(fontFamily = JetBrainsMono, fontWeight = FontWeight.Bold, fontSize = 18.sp),
    body = MonoText,
    button = TextStyle(fontFamily = JetBrainsMono, fontWeight = FontWeight.Bold, fontSize = 17.sp),
    mono = MonoText,
)