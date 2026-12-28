package com.opsterminal.app.domain

import java.time.LocalDate

data class ProjectDetail(
    val nextStep: String?, // "Left off at"
    val percentage: Int,
    val completed: Int,
    val pending: Int,
    val currentStreak: Int,
    val longestStreak: Int,
    val tasks: List<Task>,
    val description: String? = null,
    val dueDate: LocalDate? = null,
)

data class Task(
    val id: String,
    val title: String,
    val status: TaskStatus,
    val priority: String, // "low", "medium" or "high"
    val dueDate: LocalDate?,
)

enum class TaskStatus { Todo, InProgress, Done }