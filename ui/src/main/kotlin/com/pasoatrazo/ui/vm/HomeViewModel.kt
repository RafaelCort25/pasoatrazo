package com.pasoatrazo.ui.vm

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pasoatrazo.domain.model.Lesson
import com.pasoatrazo.domain.model.LessonLevel
import com.pasoatrazo.domain.model.LessonProgress
import com.pasoatrazo.domain.model.StreakState
import com.pasoatrazo.domain.progress.EpochDays
import com.pasoatrazo.domain.progress.StreakCalculator
import com.pasoatrazo.domain.repo.DrawingSummary
import com.pasoatrazo.ui.AppDependencies
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.TimeZone

data class CatalogueUiState(
    val loading: Boolean = true,
    val lessons: List<Lesson> = emptyList(),
    val loadIssues: List<String> = emptyList(),
    val progress: Map<String, LessonProgress> = emptyMap(),
)

/** Shared catalogue state for the home screen and the lessons list. */
class CatalogueViewModel(
    private val deps: AppDependencies,
) : ViewModel() {

    private val _state = MutableStateFlow(CatalogueUiState())
    val state: StateFlow<CatalogueUiState> = _state.asStateFlow()

    val levels: List<LessonLevel> = listOf(
        LessonLevel.BEGINNER,
        LessonLevel.INTERMEDIATE,
        LessonLevel.ADVANCED,
    )

    init {
        viewModelScope.launch {
            val lessons = runCatching { deps.lessonRepository.lessons() }.getOrDefault(emptyList())
            val issues = runCatching { deps.lessonRepository.loadIssues() }.getOrDefault(emptyList())
            _state.update { it.copy(lessons = lessons, loadIssues = issues, loading = false) }
        }
        viewModelScope.launch {
            deps.progressRepository.observeProgress().collect { progress ->
                _state.update { it.copy(progress = progress) }
            }
        }
    }

    fun lessonsFor(level: LessonLevel?): List<Lesson> =
        if (level == null) state.value.lessons else state.value.lessons.filter { it.level == level }

    fun progressFor(lessonId: String): LessonProgress? = state.value.progress[lessonId]

    fun completedCount(): Int = _state.value.lessons.count { lesson ->
        _state.value.progress[lesson.id]?.completed == true
    }
}

data class HomeUiState(
    val loading: Boolean = true,
    val lessons: List<Lesson> = emptyList(),
    val progress: Map<String, LessonProgress> = emptyMap(),
    val streakDays: Int = 0,
    val longestStreak: Int = 0,
    val lastDrawing: DrawingSummary? = null,
    val completedLessons: Int = 0,
    val totalLessons: Int = 0,
)

class HomeViewModel(
    private val deps: AppDependencies,
) : ViewModel() {

    private val _state = MutableStateFlow(HomeUiState())
    val state: StateFlow<HomeUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val lessons = runCatching { deps.lessonRepository.lessons() }.getOrDefault(emptyList())
            _state.update { it.copy(lessons = lessons, loading = false, totalLessons = lessons.size) }
        }
        viewModelScope.launch {
            deps.progressRepository.observeProgress().collect { progress ->
                _state.update { current ->
                    current.copy(
                        progress = progress,
                        completedLessons = current.lessons.count { progress[it.id]?.completed == true },
                    )
                }
            }
        }
        viewModelScope.launch {
            deps.progressRepository.observeStreak().collect { streak ->
                val today = todayEpochDay()
                _state.update {
                    it.copy(
                        streakDays = StreakCalculator.displayStreak(streak, today),
                        longestStreak = streak.longestStreak,
                    )
                }
            }
        }
        viewModelScope.launch {
            deps.drawingRepository.observeDrawings().collect { drawings ->
                _state.update { it.copy(lastDrawing = drawings.firstOrNull()) }
            }
        }
    }

    fun streakState(streak: StreakState): Int = StreakCalculator.displayStreak(streak, todayEpochDay())
}

/**
 * Today, in local days since the epoch.
 *
 * `java.util.Calendar` is used instead of `java.time` because minSdk is 24 and the domain layer
 * deliberately stays free of desugaring requirements.
 */
internal fun todayEpochDay(nowMillis: Long = System.currentTimeMillis()): Long {
    val offset = TimeZone.getDefault().getOffset(nowMillis)
    return EpochDays.fromLocalMillis(nowMillis, offset)
}
