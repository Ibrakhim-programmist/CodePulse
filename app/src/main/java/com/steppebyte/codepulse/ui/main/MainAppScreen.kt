package com.steppebyte.codepulse.ui.main

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.steppebyte.codepulse.ui.blitz.BlitzScreen
import com.steppebyte.codepulse.ui.leaderboard.LeaderboardScreen
import com.steppebyte.codepulse.ui.learning.CoursesScreen
import com.steppebyte.codepulse.ui.learning.LearningViewModel
import com.steppebyte.codepulse.ui.learning.LessonQuizScreen
import com.steppebyte.codepulse.ui.screens.AboutScreen
import com.steppebyte.codepulse.ui.theme.AppThemeMode

@Composable
fun MainAppScreen(
    userId: String,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier,
    themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    onThemeModeChange: ((AppThemeMode) -> Unit)? = null,
    learningViewModel: LearningViewModel = viewModel(key = "learning_$userId")
) {
    val state by learningViewModel.uiState.collectAsState()
    var selectedTab by remember { mutableIntStateOf(0) }
    var showSignOutDialog by remember { mutableStateOf(false) }

    if (state.activeLesson != null) {
        BackHandler {
            learningViewModel.closeLesson()
        }
        LessonQuizScreen(
            state = state,
            onStartQuiz = { learningViewModel.startQuizPhase() },
            onSelectOption = { learningViewModel.selectOption(it) },
            onCheckAnswer = { learningViewModel.checkAnswer() },
            onNextQuestion = { learningViewModel.nextQuestion() },
            onClose = { learningViewModel.closeLesson() }
        )
        return
    }

    BackHandler(enabled = selectedTab != 0) {
        selectedTab = 0
    }

    if (showSignOutDialog) {
        AlertDialog(
            onDismissRequest = { showSignOutDialog = false },
            title = {
                Text(
                    text = "Выйти из аккаунта?",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text("Весь прогресс сохранён в облаке. Вы сможете вернуться в любой момент.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showSignOutDialog = false
                        onSignOut()
                    },
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Text("Выйти", fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showSignOutDialog = false }) {
                    Text("Отмена")
                }
            }
        )
    }

    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainer) {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = {
                        if (selectedTab != 0) {
                            selectedTab = 0
                            learningViewModel.loadDashboard()
                        }
                    },
                    icon = { Icon(Icons.Default.School, contentDescription = null) },
                    label = {
                        Text(
                            text = "Курсы",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = { Icon(Icons.Default.Bolt, contentDescription = null) },
                    label = {
                        Text(
                            text = "Блиц",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                )
                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = {
                        selectedTab = 2
                        learningViewModel.loadLeaderboard()
                    },
                    icon = { Icon(Icons.Default.EmojiEvents, contentDescription = null) },
                    label = {
                        Text(
                            text = "Рейтинг",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                )
                NavigationBarItem(
                    selected = selectedTab == 3,
                    onClick = { selectedTab = 3 },
                    icon = { Icon(Icons.Default.Info, contentDescription = null) },
                    label = {
                        Text(
                            text = "О проекте",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                )
            }
        }
    ) { innerPadding ->
        when (selectedTab) {
            0 -> CoursesScreen(
                state = state,
                onSelectTrack = { learningViewModel.selectTrack(it) },
                onStartLesson = { learningViewModel.startLesson(it) },
                onRetry = { learningViewModel.loadDashboard() },
                onStartMistakeReview = { learningViewModel.startMistakeReview() },
                onUploadAvatar = { learningViewModel.uploadAvatar(it) },
                onClearAvatarError = { learningViewModel.clearAvatarError() },
                modifier = Modifier.padding(innerPadding)
            )

            1 -> BlitzScreen(
                userId = userId,
                currentUserXp = state.profile?.xp ?: 0,
                onXpUpdated = { learningViewModel.updateProfileXp(it) },
                modifier = Modifier.padding(innerPadding)
            )

            2 -> LeaderboardScreen(
                users = state.leaderboard,
                currentUserId = state.profile?.id,
                onRefresh = { learningViewModel.loadLeaderboard() },
                modifier = Modifier.padding(innerPadding)
            )

            3 -> Column(modifier = Modifier.padding(innerPadding)) {
                AboutScreen(
                    themeMode = themeMode,
                    onThemeModeChange = onThemeModeChange,
                    modifier = Modifier.weight(1f)
                )
                OutlinedButton(
                    onClick = { showSignOutDialog = true },
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.4f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                        .height(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Logout,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Выйти из аккаунта", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}