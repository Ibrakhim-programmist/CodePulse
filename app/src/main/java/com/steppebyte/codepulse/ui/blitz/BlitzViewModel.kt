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
    val bestStreak: Int = 0,
    val earnedXp: Int = 0,
    val isSavingResult: Boolean = false,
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
        if (_uiState.value.isLoading || _uiState.value.phase == BlitzPhase.PLAYING) return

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

                _uiState.value = BlitzUiState(
                    phase = BlitzPhase.PLAYING,
                    isLoading = false,
                    timeLeft = 60,
                    questions = pool,
                    currentIndex = 0,
                    score = 0,
                    streak = 0,
                    bestStreak = 0
                )

                timerJob?.cancel()
                timerJob = viewModelScope.launch {
                    while (_uiState.value.timeLeft > 0 && _uiState.value.phase == BlitzPhase.PLAYING) {
                        delay(1000L)
                        _uiState.update { state ->
                            if (state.phase != BlitzPhase.PLAYING) state
                            else state.copy(timeLeft = (state.timeLeft - 1).coerceAtLeast(0))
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
        val nextRawIndex = state.currentIndex + 1
        val wrapped = nextRawIndex >= state.questions.size
        val nextIndex = if (wrapped) 0 else nextRawIndex
        val nextQuestions = if (wrapped) {
            val shuffled = state.questions.shuffled()
            if (shuffled.size > 1 && shuffled.first().id == question.id) {
                shuffled.drop(1) + shuffled.first()
            } else {
                shuffled
            }
        } else {
            state.questions
        }
        val nextStreak = if (isCorrect) state.streak + 1 else 0
        val nextBestStreak = maxOf(state.bestStreak, nextStreak)

        _uiState.update {
            it.copy(
                score = if (isCorrect) it.score + 1 else it.score,
                streak = nextStreak,
                bestStreak = nextBestStreak,
                lastAnswerCorrect = isCorrect,
                currentIndex = nextIndex,
                questions = nextQuestions
            )
        }

        if (!isCorrect) {
            viewModelScope.launch {
                runCatching { repository.recordMistake(question.id) }
            }
        }
    }

    private fun finishBlitz(fallbackXp: Int, onXpUpdated: (Int) -> Unit) {
        if (_uiState.value.phase != BlitzPhase.PLAYING) return
        val earned = _uiState.value.score * 15
        _uiState.update {
            it.copy(
                phase = BlitzPhase.FINISHED,
                earnedXp = earned,
                isSavingResult = earned > 0,
                errorMessage = null
            )
        }
        if (earned > 0) {
            viewModelScope.launch {
                try {
                    val actualXp = repository.getProfile()?.xp ?: fallbackXp
                    val updated = repository.addBonusXp(earned, actualXp)
                    _uiState.update { state ->
                        if (state.phase == BlitzPhase.FINISHED) state.copy(isSavingResult = false)
                        else state
                    }
                    onXpUpdated(updated)
                } catch (e: Exception) {
                    if (e is CancellationException) throw e
                    _uiState.update { state ->
                        if (state.phase == BlitzPhase.FINISHED) {
                            state.copy(
                                isSavingResult = false,
                                errorMessage = e.localizedMessage ?: "Ошибка сохранения XP"
                            )
                        } else {
                            state
                        }
                    }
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