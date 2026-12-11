package com.steppebyte.codepulse.ui.blitz

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.steppebyte.codepulse.data.model.Question
import com.steppebyte.codepulse.data.repository.LearningRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class BlitzPhase {
    READY, PLAYING, FINISHED
}

data class BlitzUiState(
    val phase: BlitzPhase = BlitzPhase.READY,
    val isLoading: Boolean = false,
    val timeLeft: Int = 60,
    val questions: List<Question> = emptyList(),
    val currentIndex: Int = 0,
    val score: Int = 0,
    val streak: Int = 0,
    val earnedXp: Int = 0,
    val lastAnswerCorrect: Boolean? = null,
    val errorMessage: String? = null
)

class BlitzViewModel(
    private val repository: LearningRepository = LearningRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow(BlitzUiState())
    val uiState: StateFlow<BlitzUiState> = _uiState.asStateFlow()

    private var timerJob: Job? = null

    fun startBlitz(currentUserXp: Int, onXpUpdated: (Int) -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            try {
                val pool = repository.getAllQuestions().shuffled()
                if (pool.isEmpty()) {
                    _uiState.update {
                        it.copy(isLoading = false, errorMessage = "В базе пока нет вопросов")
                    }
                    return@launch
                }

                _uiState.update {
                    BlitzUiState(
                        phase = BlitzPhase.PLAYING,
                        isLoading = false,
                        timeLeft = 60,
                        questions = pool,
                        currentIndex = 0,
                        score = 0,
                        streak = 0
                    )
                }

                timerJob?.cancel()
                timerJob = viewModelScope.launch {
                    while (_uiState.value.timeLeft > 0 && _uiState.value.phase == BlitzPhase.PLAYING) {
                        delay(1000L)
                        _uiState.update { state ->
                            val nextTime = (state.timeLeft - 1).coerceAtLeast(0)
                            state.copy(timeLeft = nextTime)
                        }
                    }
                    if (_uiState.value.phase == BlitzPhase.PLAYING) {
                        finishBlitz(currentUserXp, onXpUpdated)
                    }
                }
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                _uiState.update {
                    it.copy(isLoading = false, errorMessage = e.localizedMessage ?: "Ошибка запуска")
                }
            }
        }
    }

    fun submitAnswer(option: String) {
        val state = _uiState.value
        if (state.phase != BlitzPhase.PLAYING) return
        val question = state.questions.getOrNull(state.currentIndex) ?: return

        val isCorrect = option == question.correctAnswer
        val nextIndex = (state.currentIndex + 1) % state.questions.size
        val reshuffled = if (nextIndex == 0) state.questions.shuffled() else state.questions

        _uiState.update {
            it.copy(
                score = if (isCorrect) it.score + 1 else it.score,
                streak = if (isCorrect) it.streak + 1 else 0,
                lastAnswerCorrect = isCorrect,
                currentIndex = nextIndex,
                questions = reshuffled
            )
        }
    }

    private suspend fun finishBlitz(fallbackXp: Int, onXpUpdated: (Int) -> Unit) {
        val earned = _uiState.value.score * 15
        _uiState.update {
            it.copy(phase = BlitzPhase.FINISHED, earnedXp = earned)
        }
        if (earned > 0) {
            try {
                val actualXp = repository.getProfile()?.xp ?: fallbackXp
                val updated = repository.addBonusXp(earned, actualXp)
                onXpUpdated(updated)
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                _uiState.update {
                    it.copy(errorMessage = e.localizedMessage ?: "Ошибка сохранения XP")
                }
            }
        }
    }

    fun resetToReady() {
        timerJob?.cancel()
        _uiState.value = BlitzUiState(phase = BlitzPhase.READY)
    }

    override fun onCleared() {
        timerJob?.cancel()
        super.onCleared()
    }
}