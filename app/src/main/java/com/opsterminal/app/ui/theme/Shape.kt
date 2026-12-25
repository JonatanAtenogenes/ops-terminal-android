package com.opsterminal.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp

@Immutable
data class OpsShapes(
    val card: Shape,
    val button: Shape,
    val bar: Shape, // each block of a progress bar
)

val CleanShapes = OpsShapes(
    card = RoundedCornerShape(20.dp),
    button = RoundedCornerShape(16.dp),
    bar = RoundedCornerShape(4.dp),
)

val TerminalShapes = OpsShapes(
    card = RoundedCornerShape(4.dp),
    button = RoundedCornerShape(4.dp),
    bar = RectangleShape,
)