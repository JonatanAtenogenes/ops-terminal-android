package com.opsterminal.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp

@Immutable
data class OpsShapes(
    val card: Shape,
    val button: Shape,
)

val CleanShapes = OpsShapes(
    card = RoundedCornerShape(20.dp),
    button = RoundedCornerShape(16.dp),
)

val TerminalShapes = OpsShapes(
    card = RoundedCornerShape(4.dp),
    button = RoundedCornerShape(4.dp),
)