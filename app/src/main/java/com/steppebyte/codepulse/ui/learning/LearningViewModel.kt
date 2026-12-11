package com.steppebyte.codepulse.ui.learning

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.steppebyte.codepulse.data.model.Lesson
import com.steppebyte.codepulse.data.model.Question
import com.steppebyte.codepulse.data.model.Track
import com.steppebyte.codepulse.data.model.UserProfile
import com.steppebyte.codepulse.data.repository.LearningRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LearningUiState(
    val isLoading: Boolean = true,
    val profile: UserProfile? = null,
    val tracks: List<Track> = emptyList(),
    val lessons: List<Lesson> = emptyList(),
    val completedLessonIds: Set<String> = emptySet(),
    val leaderboard: List<UserProfile> = emptyList(),
    val selectedTrackId: String? = null,
    val activeLesson: Lesson? = null,
    val isTheoryPhase: Boolean = true,
    val questions: List<Question> = emptyList(),
    val currentQuestionIndex: Int = 0,
    val selectedOption: String? = null,
    val isAnswerChecked: Boolean = false,
    val correctCount: Int = 0,
    val isLessonFinished: Boolean = false,
    val lastEarnedXp: Int = 0,
    val errorMessage: String? = null
)

class LearningViewModel(
    private val repository: LearningRepository = LearningRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow(LearningUiState())
    val uiState: StateFlow<LearningUiState> = _uiState.asStateFlow()

    init {
        loadDashboard()
        loadLeaderboard()
    }

    fun loadDashboard() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            try {
                val profile = repository.getProfile()
                val tracks = repository.getTracks()
                val lessons = repository.getLessons()
                val completed = repository.getCompletedLessonIds()
                val currentTrack = _uiState.value.selectedTrackId ?: tracks.firstOrNull()?.id

                _uiState.update {
                    it.copy(
                        isLoading = false,
                        profile = profile,
                        tracks = tracks,
                        lessons = lessons,
                        completedLessonIds = completed,
                        selectedTrackId = currentTrack
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = e.localizedMessage ?: "Не удалось загрузить курсы"
                    )
                }
            }
        }
    }

    fun selectTrack(trackId: String) {
        _uiState.update { it.copy(selectedTrackId = trackId) }
    }

    fun startLesson(lesson: Lesson) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            try {
                val questions = repository.getQuestionsForLesson(lesson.id)
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        activeLesson = lesson,
                        isTheoryPhase = true,
                        questions = questions,
                        currentQuestionIndex = 0,
                        selectedOption = null,
                        isAnswerChecked = false,
                        correctCount = 0,
                        isLessonFinished = false,
                        lastEarnedXp = 0
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = e.localizedMessage ?: "Ошибка загрузки урока"
                    )
                }
            }
        }
    }

    fun startQuizPhase() {
        val state = _uiState.value
        if (state.questions.isEmpty()) {
            finishLesson()
        } else {
            _uiState.update { it.copy(isTheoryPhase = false) }
        }
    }

    fun selectOption(option: String) {
        if (_uiState.value.isAnswerChecked) return
        _uiState.update { it.copy(selectedOption = option) }
    }

    fun checkAnswer() {
        val state = _uiState.value
        val question = state.questions.getOrNull(state.currentQuestionIndex) ?: return
        val chosen = state.selectedOption ?: return
        val isCorrect = chosen == question.correctAnswer

        _uiState.update {
            it.copy(
                isAnswerChecked = true,
                correctCount = if (isCorrect) it.correctCount + 1 else it.correctCount
            )
        }
    }

    fun nextQuestion() {
        val state = _uiState.value
        val nextIndex = state.currentQuestionIndex + 1
        if (nextIndex < state.questions.size) {
            _uiState.update {
                it.copy(
                    currentQuestionIndex = nextIndex,
                    selectedOption = null,
                    isAnswerChecked = false
                )
            }
        } else {
            finishLesson()
        }
    }

    private fun finishLesson() {
        val state = _uiState.value
        val lesson = state.activeLesson ?: return
        val currentXp = state.profile?.xp ?: 0
        val alreadyCompleted = lesson.id in state.completedLessonIds
        val earned = if (alreadyCompleted) 10 else lesson.xpReward

        viewModelScope.launch {
            try {
                val updatedXp = repository.completeLesson(
                    lesson = lesson,
                    score = state.correctCount,
                    alreadyCompleted = alreadyCompleted,
                    currentXp = currentXp
                )
                _uiState.update {
                    it.copy(
                        isLessonFinished = true,
                        lastEarnedXp = earned,
                        completedLessonIds = it.completedLessonIds + lesson.id,
                        profile = it.profile?.copy(xp = updatedXp)
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLessonFinished = true,
                        lastEarnedXp = earned,
                        errorMessage = e.localizedMessage
                    )
                }
            }
        }
    }

    fun closeLesson() {
        _uiState.update {
            it.copy(
                activeLesson = null,
                questions = emptyList(),
                isLessonFinished = false
            )
        }
    }

    fun loadLeaderboard() {
        viewModelScope.launch {
            try {
                val topUsers = repository.getLeaderboard()
                _uiState.update { it.copy(leaderboard = topUsers) }
            } catch (_: Exception) {
            }
        }
    }

    fun updateProfileXp(newXp: Int) {
        _uiState.update {
            it.copy(profile = it.profile?.copy(xp = newXp))
        }
        loadLeaderboard()
    }

}