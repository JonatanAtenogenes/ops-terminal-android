package com.opsterminal.app.domain

import java.time.LocalDate

data class ProjectOverview(
    val id: String,
    val name: String,
    val percentage: Int,
    val currentStreak: Int,
    val lastCheckIn: LocalDate?, // null = never worked on
    val last7Days: List<Boolean>, // oldest to newest, the last one is today
    val nextStep: String?, // "Left off at"
) {
    val checkedInToday: Boolean get() = last7Days.lastOrNull() == true
}