package com.pasoatrazo.ui.vm

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pasoatrazo.domain.model.Lesson
import com.pasoatrazo.domain.model.LessonStep
import com.pasoatrazo.ui.AppDependencies
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LessonPlayerUiState(
    val loading: Boolean = true,
    val lesson: Lesson? = null,
    val stepIndex: Int = 0,
    val showResult: Boolean = false,
    val finished: Boolean = false,
    val notFound: Boolean = false,
    /** Incremented to ask the canvas to clear the practice layer (repeat step). */
    val clearSignal: Int = 0,
)

sealed interface PlayerEvent {
    data object Finished : PlayerEvent
}

class LessonPlayerViewModel(
    private val deps: AppDependencies,
    private val lessonId: String,
) : ViewModel() {

    private val _state = MutableStateFlow(LessonPlayerUiState())
    val state: StateFlow<LessonPlayerUiState> = _state.asStateFlow()

    private val events = Channel<PlayerEvent>(Channel.BUFFERED)
    val playerEvents = events.receiveAsFlow()

    init {
        viewModelScope.launch {
            val lesson = runCatching { deps.lessonRepository.lesson(lessonId) }.getOrNull()
            _state.update {
                it.copy(loading = false, lesson = lesson, notFound = lesson == null)
            }
        }
    }

    val currentStep: LessonStep?
        get() = _state.value.lesson?.stepAt(_state.value.stepIndex)

    fun next() {
        val lesson = _state.value.lesson ?: return
        val step = _state.value.stepIndex
        markStep(lesson, step)
        if (step >= lesson.stepCount - 1) {
            viewModelScope.launch {
                deps.progressRepository.markLessonCompleted(
                    lessonId = lesson.id,
                    totalSteps = lesson.stepCount,
                    todayEpochDay = todayEpochDay(),
                )
            }
            _state.update { it.copy(finished = true) }
            events.trySend(PlayerEvent.Finished)
        } else {
            _state.update { it.copy(stepIndex = step + 1, showResult = false) }
        }
    }

    fun previous() {
        _state.update { current ->
            if (current.stepIndex <= 0) current
            else current.copy(stepIndex = current.stepIndex - 1, showResult = false)
        }
    }

    fun repeatStep() {
        _state.update { it.copy(clearSignal = it.clearSignal + 1, showResult = false) }
    }

    fun toggleResult() {
        _state.update { it.copy(showResult = !it.showResult) }
    }

    fun dismissFinished() {
        _state.update { it.copy(finished = false) }
    }

    private fun markStep(lesson: Lesson, stepIndex: Int) {
        viewModelScope.launch {
            deps.progressRepository.markStepCompleted(
                lessonId = lesson.id,
                stepIndex = stepIndex,
                totalSteps = lesson.stepCount,
                todayEpochDay = todayEpochDay(),
            )
        }
    }
}
