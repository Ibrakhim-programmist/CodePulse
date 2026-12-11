package com.steppebyte.codepulse.ui.main

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.steppebyte.codepulse.ui.blitz.BlitzScreen
import com.steppebyte.codepulse.ui.leaderboard.LeaderboardScreen
import com.steppebyte.codepulse.ui.learning.CoursesScreen
import com.steppebyte.codepulse.ui.learning.LearningViewModel
import com.steppebyte.codepulse.ui.learning.LessonQuizScreen
import com.steppebyte.codepulse.ui.screens.AboutScreen

@Composable
fun MainAppScreen(
    userId: String,
    onSignOut: () -> Unit,
    learningViewModel: LearningViewModel = viewModel(key = "learning_$userId")
) {
    val state by learningViewModel.uiState.collectAsState()
    var selectedTab by remember { mutableIntStateOf(0) }

    if (state.activeLesson != null) {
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

    Scaffold(
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = { Icon(Icons.Default.School, contentDescription = null) },
                    label = { Text("Курсы") }
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = { Icon(Icons.Default.Bolt, contentDescription = null) },
                    label = { Text("Блиц") }
                )
                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = {
                        selectedTab = 2
                        learningViewModel.loadLeaderboard()
                    },
                    icon = { Icon(Icons.Default.EmojiEvents, contentDescription = null) },
                    label = { Text("Рейтинг") }
                )
                NavigationBarItem(
                    selected = selectedTab == 3,
                    onClick = { selectedTab = 3 },
                    icon = { Icon(Icons.Default.Info, contentDescription = null) },
                    label = { Text("О проекте") }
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
                AboutScreen(modifier = Modifier.weight(1f))
                OutlinedButton(
                    onClick = onSignOut,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 12.dp)
                ) {
                    Text("Выйти из аккаунта")
                }
            }
        }
    }
}