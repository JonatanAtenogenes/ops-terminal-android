package com.opsterminal.app.domain

/** Pending tasks of every active project that are due today or earlier. */
data class Report(
    val overdue: List<DueTask>, // the most overdue first
    val today: List<DueTask>,
)

data class DueTask(
    val id: String,
    val title: String,
    val priority: String, // "low", "medium" or "high"
    val projectId: String,
    val projectName: String,
    val daysLate: Int, // 0 = due today
)