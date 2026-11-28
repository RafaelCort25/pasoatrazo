package com.pasoatrazo.domain.model

import kotlinx.serialization.Serializable

/** Per-lesson progress. [completedSteps] is a count, not a bitmap: steps are linear. */
@Serializable
data class LessonProgress(
    val lessonId: String,
    val completedSteps: Int = 0,
    val completed: Boolean = false,
    val lastPracticedAt: Long = 0L,
)

@Serializable
data class StreakState(
    val currentStreak: Int = 0,
    val longestStreak: Int = 0,
    val lastPracticeEpochDay: Long? = null,
)
