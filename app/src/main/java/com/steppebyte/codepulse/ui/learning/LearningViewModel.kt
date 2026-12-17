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
    val mistakeQuestionIds: Set<String> = emptySet(),
    val mistakeQuestions: List<Question> = emptyList(),
    val isMistakeReview: Boolean = false,
    val fixedMistakesCount: Int = 0,
    val isUploadingAvatar: Boolean = false,
    val avatarError: String? = null,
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
                val mistakeIds = runCatching { repository.getMistakeQuestionIds() }.getOrDefault(emptySet())
                val mistakeQuestions = if (mistakeIds.isNotEmpty()) {
                    runCatching { repository.getAllQuestions().filter { it.id in mistakeIds } }
                        .getOrDefault(emptyList())
                } else {
                    emptyList()
                }

                _uiState.update {
                    it.copy(
                        isLoading = false,
                        profile = profile,
                        tracks = tracks,
                        lessons = lessons,
                        completedLessonIds = completed,
                        selectedTrackId = currentTrack,
                        mistakeQuestionIds = mistakeIds,
                        mistakeQuestions = mistakeQuestions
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
                        isMistakeReview = false,
                        fixedMistakesCount = 0,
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

    fun startMistakeReview() {
        val mistakes = _uiState.value.mistakeQuestions
        if (mistakes.isEmpty()) return

        val reviewLesson = Lesson(
            id = "mistake_review",
            trackId = "review",
            title = "Работа над ошибками",
            theoryMarkdown = "",
            xpReward = 0,
            orderIndex = 0
        )

        _uiState.update {
            it.copy(
                activeLesson = reviewLesson,
                isTheoryPhase = false,
                isMistakeReview = true,
                fixedMistakesCount = 0,
                questions = mistakes.shuffled(),
                currentQuestionIndex = 0,
                selectedOption = null,
                isAnswerChecked = false,
                correctCount = 0,
                isLessonFinished = false,
                lastEarnedXp = 0
            )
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

        if (!isCorrect) {
            val updatedIds = state.mistakeQuestionIds + question.id
            val updatedQuestions = if (state.mistakeQuestions.any { it.id == question.id }) {
                state.mistakeQuestions
            } else {
                state.mistakeQuestions + question
            }
            _uiState.update {
                it.copy(
                    isAnswerChecked = true,
                    mistakeQuestionIds = updatedIds,
                    mistakeQuestions = updatedQuestions
                )
            }
            viewModelScope.launch {
                runCatching { repository.recordMistake(question.id) }
            }
        } else {
            val wasMistake = question.id in state.mistakeQuestionIds
            val updatedIds = if (wasMistake) state.mistakeQuestionIds - question.id else state.mistakeQuestionIds
            val updatedQuestions = if (wasMistake) {
                state.mistakeQuestions.filterNot { it.id == question.id }
            } else {
                state.mistakeQuestions
            }
            _uiState.update {
                it.copy(
                    isAnswerChecked = true,
                    correctCount = it.correctCount + 1,
                    fixedMistakesCount = if (state.isMistakeReview && wasMistake) {
                        it.fixedMistakesCount + 1
                    } else {
                        it.fixedMistakesCount
                    },
                    mistakeQuestionIds = updatedIds,
                    mistakeQuestions = updatedQuestions
                )
            }
            if (wasMistake) {
                viewModelScope.launch {
                    runCatching { repository.removeMistake(question.id) }
                }
            }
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

        if (state.isMistakeReview) {
            _uiState.update {
                it.copy(
                    isLessonFinished = true,
                    lastEarnedXp = 0
                )
            }
            return
        }

        val alreadyCompleted = lesson.id in state.completedLessonIds
        val fallbackEarned = if (alreadyCompleted) 10 else lesson.xpReward

        viewModelScope.launch {
            try {
                val result = repository.completeLessonWithResult(
                    lesson = lesson,
                    score = state.correctCount
                )
                _uiState.update {
                    it.copy(
                        isLessonFinished = true,
                        lastEarnedXp = result.earnedXp,
                        completedLessonIds = it.completedLessonIds + lesson.id,
                        profile = it.profile?.copy(
                            xp = result.xp,
                            streakDays = result.streakDays
                        )
                    )
                }
                loadLeaderboard()
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLessonFinished = true,
                        lastEarnedXp = fallbackEarned,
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
                isLessonFinished = false,
                isMistakeReview = false,
                fixedMistakesCount = 0
            )
        }
    }

    fun uploadAvatar(jpegBytes: ByteArray) {
        viewModelScope.launch {
            _uiState.update { it.copy(isUploadingAvatar = true, avatarError = null) }
            try {
                val avatarUrl = repository.uploadAvatar(jpegBytes)
                _uiState.update {
                    it.copy(
                        isUploadingAvatar = false,
                        profile = it.profile?.copy(avatarUrl = avatarUrl)
                    )
                }
                loadLeaderboard()
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isUploadingAvatar = false,
                        avatarError = e.localizedMessage ?: "Не удалось загрузить фото"
                    )
                }
            }
        }
    }

    fun clearAvatarError() {
        _uiState.update { it.copy(avatarError = null) }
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