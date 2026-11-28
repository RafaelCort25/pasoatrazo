package com.pasoatrazo.data.repo

import com.pasoatrazo.data.db.ProgressDao
import com.pasoatrazo.data.db.LessonProgressEntity
import com.pasoatrazo.data.db.StreakEntity
import com.pasoatrazo.domain.model.LessonProgress
import com.pasoatrazo.domain.model.StreakState
import com.pasoatrazo.domain.progress.StreakCalculator
import com.pasoatrazo.domain.repo.ProgressRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlin.math.max

class RoomProgressRepository(
    private val dao: ProgressDao,
    private val ioDispatcher: CoroutineDispatcher,
    private val clock: () -> Long = System::currentTimeMillis,
) : ProgressRepository {

    override fun observeProgress(): Flow<Map<String, LessonProgress>> =
        dao.observeAll().map { rows ->
            rows.associate { row ->
                row.lessonId to LessonProgress(
                    lessonId = row.lessonId,
                    completedSteps = row.completedSteps,
                    completed = row.completed,
                    lastPracticedAt = row.lastPracticedAt,
                )
            }
        }

    override fun observeStreak(): Flow<StreakState> =
        dao.observeStreak().map { entity -> entity.toDomain() }

    override suspend fun markStepCompleted(
        lessonId: String,
        stepIndex: Int,
        totalSteps: Int,
        todayEpochDay: Long,
    ) = withContext(ioDispatcher) {
        val existing = dao.find(lessonId)
        val reachedSteps = max(existing?.completedSteps ?: 0, stepIndex + 1)
        val completed = totalSteps > 0 && reachedSteps >= totalSteps
        dao.upsert(
            LessonProgressEntity(
                lessonId = lessonId,
                completedSteps = reachedSteps.coerceAtMost(max(totalSteps, 0)),
                completed = completed,
                lastPracticedAt = clock(),
            ),
        )
        recordPractice(todayEpochDay)
    }

    override suspend fun markLessonCompleted(lessonId: String, totalSteps: Int, todayEpochDay: Long) =
        withContext(ioDispatcher) {
            val existing = dao.find(lessonId)
            dao.upsert(
                LessonProgressEntity(
                    lessonId = lessonId,
                    completedSteps = max(existing?.completedSteps ?: 0, totalSteps.coerceAtLeast(0)),
                    completed = true,
                    lastPracticedAt = clock(),
                ),
            )
            recordPractice(todayEpochDay)
        }

    override suspend fun resetProgress() = withContext(ioDispatcher) {
        dao.clearProgress()
        dao.upsertStreak(StreakEntity(currentStreak = 0, longestStreak = 0, lastPracticeEpochDay = null))
    }

    private suspend fun recordPractice(todayEpochDay: Long) {
        val current = dao.streak()?.toDomain() ?: StreakState()
        val updated = StreakCalculator.record(current, todayEpochDay)
        dao.upsertStreak(
            StreakEntity(
                currentStreak = updated.currentStreak,
                longestStreak = updated.longestStreak,
                lastPracticeEpochDay = updated.lastPracticeEpochDay,
            ),
        )
    }

    private fun StreakEntity?.toDomain(): StreakState = this?.let {
        StreakState(
            currentStreak = it.currentStreak,
            longestStreak = it.longestStreak,
            lastPracticeEpochDay = it.lastPracticeEpochDay,
        )
    } ?: StreakState()
}
