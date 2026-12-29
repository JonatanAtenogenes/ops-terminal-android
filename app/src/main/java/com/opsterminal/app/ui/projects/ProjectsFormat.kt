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

internal fun onTimeText(percentage: Int, averageDelayDays: Double?): String {
    if (averageDelayDays == null) return "on time: $percentage%"
    // 2.0 reads better as 2
    val days = averageDelayDays.toString().removeSuffix(".0")
    val unit = if (days == "1") "day" else "days"
    return "on time: $percentage%, $days $unit late on average when delayed"
}