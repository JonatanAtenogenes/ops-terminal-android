package com.opsterminal.app.ui.projects

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.milliseconds

/** True once loading takes long enough to suggest the server was asleep. */
@Composable
internal fun rememberIsLoadingSlow(): Boolean {
    var isSlow by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(5_000.milliseconds)
        isSlow = true
    }
    return isSlow
}