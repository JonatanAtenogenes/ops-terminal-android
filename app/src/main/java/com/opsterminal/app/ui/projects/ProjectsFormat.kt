package com.opsterminal.app.ui.projects

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

internal val HeaderDate: DateTimeFormatter = DateTimeFormatter.ofPattern("EEE d MMM", Locale.ENGLISH)

internal fun coldLabel(lastCheckIn: LocalDate?, today: LocalDate): String {
    if (lastCheckIn == null) return "never started"
    return when (val days = ChronoUnit.DAYS.between(lastCheckIn, today)) {
        0L -> "today"
        1L -> "1 day cold"
        else -> "$days days cold"
    }
}