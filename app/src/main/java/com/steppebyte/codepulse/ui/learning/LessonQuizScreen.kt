package com.steppebyte.codepulse.ui.learning

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.steppebyte.codepulse.ui.components.CodeSnippetCard
import com.steppebyte.codepulse.ui.components.TheoryContent
import kotlin.math.ceil

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LessonQuizScreen(
    state: LearningUiState,
    onStartQuiz: () -> Unit,
    onSelectOption: (String) -> Unit,
    onCheckAnswer: () -> Unit,
    onNextQuestion: () -> Unit,
    onClose: () -> Unit
) {
    val lesson = state.activeLesson ?: return
    val haptic = LocalHapticFeedback.current
    val screenPhase = when {
        state.isLessonFinished -> 2
        state.isTheoryPhase -> 0
        else -> 1
    }

    val readMinutes = remember(lesson.theoryMarkdown) {
        val words = lesson.theoryMarkdown.split(Regex("""\s+""")).count { it.isNotBlank() }
        maxOf(1, ceil(words / 110.0).toInt())
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = lesson.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        lineHeight = 20.sp,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onClose) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = "Закрыть")
                    }
                }
            )
        }
    ) { innerPadding ->
        AnimatedContent(
            targetState = screenPhase,
            transitionSpec = { fadeIn(tween(240)) togetherWith fadeOut(tween(160)) },
            modifier = Modifier.fillMaxSize(),
            label = "lesson_phase_transition"
        ) { phase ->
            when (phase) {
                2 -> {
                    val total = state.questions.size.coerceAtLeast(1)
                    val accuracy = (state.correctCount * 100) / total

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                            modifier = Modifier.size(96.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.EmojiEvents,
                                    contentDescription = null,
                                    modifier = Modifier.size(52.dp),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(18.dp))
                        Text(
                            text = if (state.isMistakeReview) "Разбор завершён!" else "Урок завершён!",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = if (state.isMistakeReview) {
                                "Исправлено ошибок: ${state.fixedMistakesCount} из ${state.questions.size}"
                            } else {
                                "Правильных ответов: ${state.correctCount} из ${state.questions.size}"
                            },
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Text(
                                    text = "Точность: $accuracy%",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color(0xFF16A34A).copy(alpha = 0.15f)
                            ) {
                                Text(
                                    text = if (state.isMistakeReview) "Закреплено" else "+${state.lastEarnedXp} XP",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF16A34A),
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(32.dp))
                        Button(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onClose()
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                        ) {
                            Text("Вернуться к курсам", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                0 -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 18.dp, vertical = 12.dp)
                        ) {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(18.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.MenuBook,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier
                                                    .padding(8.dp)
                                                    .size(20.dp)
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Конспект урока",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Text(
                                                text = lesson.title,
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                lineHeight = 21.sp
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(14.dp))

                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        MetaPill(Icons.Default.Schedule, "~$readMinutes мин")
                                        MetaPill(Icons.Default.Quiz, "${state.questions.size} вопр.")
                                        MetaPill(
                                            Icons.Default.Star,
                                            "+${lesson.xpReward} XP",
                                            tint = Color(0xFFD97706)
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(18.dp))

                            TheoryContent(markdown = lesson.theoryMarkdown)

                            Spacer(modifier = Modifier.height(20.dp))
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Surface(color = MaterialTheme.colorScheme.background) {
                            Button(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onStartQuiz()
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 18.dp, vertical = 14.dp)
                                    .height(52.dp)
                            ) {
                                Text(
                                    text = "Перейти к практике (${state.questions.size} вопр.)",
                                    fontWeight = FontWeight.SemiBold
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                else -> {
                    val currentQuestion = state.questions.getOrNull(state.currentQuestionIndex) ?: return@AnimatedContent
                    val rawProgress = (state.currentQuestionIndex + 1).toFloat() / state.questions.size.coerceAtLeast(1)
                    val animatedProgress by animateFloatAsState(
                        targetValue = rawProgress,
                        animationSpec = tween(durationMillis = 360),
                        label = "lesson_progress"
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 18.dp, vertical = 12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Вопрос ${state.currentQuestionIndex + 1} из ${state.questions.size}",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                val badgeText = when (currentQuestion.type) {
                                    "predict_output" -> "Predict the Output"
                                    "find_bug" -> "Find the Bug"
                                    else -> "Quiz"
                                }
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant
                                ) {
                                    Text(
                                        text = badgeText,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            LinearProgressIndicator(
                                progress = { animatedProgress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(4.dp))
                            )

                            Spacer(modifier = Modifier.height(16.dp))

                            AnimatedContent(
                                targetState = state.currentQuestionIndex,
                                transitionSpec = {
                                    (slideInHorizontally { it / 3 } + fadeIn(tween(220))) togetherWith
                                            (slideOutHorizontally { -it / 3 } + fadeOut(tween(180)))
                                },
                                label = "lesson_question_slide"
                            ) { qIndex ->
                                val question = state.questions.getOrNull(qIndex) ?: return@AnimatedContent
                                Column {
                                    val taskPrompt = when (question.type) {
                                        "predict_output" -> "Что выведет или вернёт этот код?"
                                        "find_bug" -> "Найдите ошибку или уязвимость в коде:"
                                        else -> "Выберите правильный вариант:"
                                    }

                                    Text(
                                        text = taskPrompt,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        lineHeight = 23.sp
                                    )

                                    if (!question.codeSnippet.isNullOrBlank()) {
                                        Spacer(modifier = Modifier.height(12.dp))
                                        CodeSnippetCard(code = question.codeSnippet)
                                    }

                                    Spacer(modifier = Modifier.height(16.dp))

                                    question.options.forEachIndexed { optIdx, option ->
                                        val isSelected = state.selectedOption == option
                                        val isCorrect = option == question.correctAnswer
                                        val letter = ('A' + optIdx).toString()

                                        val targetBorderColor = when {
                                            state.isAnswerChecked && isCorrect -> Color(0xFF16A34A)
                                            state.isAnswerChecked && isSelected && !isCorrect -> Color(0xFFDC2626)
                                            isSelected -> MaterialTheme.colorScheme.primary
                                            else -> MaterialTheme.colorScheme.outlineVariant
                                        }

                                        val targetContainerColor = when {
                                            state.isAnswerChecked && isCorrect -> Color(0xFF16A34A).copy(alpha = 0.12f)
                                            state.isAnswerChecked && isSelected && !isCorrect -> Color(0xFFDC2626).copy(alpha = 0.12f)
                                            isSelected -> MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)
                                            else -> MaterialTheme.colorScheme.surface
                                        }

                                        val borderColor by animateColorAsState(
                                            targetValue = targetBorderColor,
                                            animationSpec = tween(200),
                                            label = "option_border"
                                        )
                                        val containerColor by animateColorAsState(
                                            targetValue = targetContainerColor,
                                            animationSpec = tween(200),
                                            label = "option_bg"
                                        )

                                        Card(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 5.dp)
                                                .clickable(enabled = !state.isAnswerChecked) {
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    onSelectOption(option)
                                                },
                                            shape = RoundedCornerShape(14.dp),
                                            border = BorderStroke(
                                                if (isSelected || state.isAnswerChecked) 1.8.dp else 1.dp,
                                                borderColor
                                            ),
                                            colors = CardDefaults.cardColors(containerColor = containerColor)
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(14.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                val badgeBg = when {
                                                    state.isAnswerChecked && isCorrect -> Color(0xFF16A34A)
                                                    state.isAnswerChecked && isSelected && !isCorrect -> Color(0xFFDC2626)
                                                    isSelected -> MaterialTheme.colorScheme.primary
                                                    else -> MaterialTheme.colorScheme.surfaceVariant
                                                }
                                                val badgeFg = when {
                                                    state.isAnswerChecked && (isCorrect || isSelected) -> Color.White
                                                    isSelected -> MaterialTheme.colorScheme.onPrimary
                                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                                }

                                                Surface(
                                                    shape = RoundedCornerShape(9.dp),
                                                    color = badgeBg,
                                                    modifier = Modifier.size(30.dp)
                                                ) {
                                                    Box(contentAlignment = Alignment.Center) {
                                                        when {
                                                            state.isAnswerChecked && isCorrect -> Icon(
                                                                Icons.Default.Check,
                                                                contentDescription = null,
                                                                tint = badgeFg,
                                                                modifier = Modifier.size(17.dp)
                                                            )
                                                            state.isAnswerChecked && isSelected && !isCorrect -> Icon(
                                                                Icons.Default.Close,
                                                                contentDescription = null,
                                                                tint = badgeFg,
                                                                modifier = Modifier.size(17.dp)
                                                            )
                                                            else -> Text(
                                                                text = letter,
                                                                fontWeight = FontWeight.Bold,
                                                                fontSize = 13.sp,
                                                                color = badgeFg
                                                            )
                                                        }
                                                    }
                                                }

                                                Spacer(modifier = Modifier.width(12.dp))

                                                Text(
                                                    text = option,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    lineHeight = 20.sp,
                                                    modifier = Modifier.weight(1f)
                                                )
                                            }
                                        }
                                    }

                                    AnimatedVisibility(
                                        visible = state.isAnswerChecked,
                                        enter = fadeIn(tween(240)) + expandVertically(),
                                        exit = fadeOut(tween(150))
                                    ) {
                                        val answeredRight = state.selectedOption == question.correctAnswer
                                        val accentColor = if (answeredRight) Color(0xFF16A34A) else Color(0xFFDC2626)

                                        Card(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(top = 12.dp),
                                            shape = RoundedCornerShape(14.dp),
                                            border = BorderStroke(1.dp, accentColor.copy(alpha = 0.4f)),
                                            colors = CardDefaults.cardColors(
                                                containerColor = accentColor.copy(alpha = 0.08f)
                                            )
                                        ) {
                                            Column(modifier = Modifier.padding(14.dp)) {
                                                Text(
                                                    text = if (answeredRight) "Верно!" else "Разбор ошибки",
                                                    fontWeight = FontWeight.Bold,
                                                    color = accentColor,
                                                    style = MaterialTheme.typography.labelLarge
                                                )
                                                Spacer(modifier = Modifier.height(4.dp))
                                                Text(
                                                    text = question.explanation,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    lineHeight = 19.sp
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Surface(color = MaterialTheme.colorScheme.background) {
                            Button(
                                onClick = {
                                    if (state.isAnswerChecked) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onNextQuestion()
                                    } else {
                                        val isRight = state.selectedOption == currentQuestion.correctAnswer
                                        haptic.performHapticFeedback(
                                            if (isRight) HapticFeedbackType.TextHandleMove else HapticFeedbackType.LongPress
                                        )
                                        onCheckAnswer()
                                    }
                                },
                                enabled = state.selectedOption != null,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 18.dp, vertical = 14.dp)
                                    .height(52.dp)
                            ) {
                                val buttonText = when {
                                    !state.isAnswerChecked -> "Проверить ответ"
                                    state.currentQuestionIndex + 1 < state.questions.size -> "Следующий вопрос"
                                    state.isMistakeReview -> "Завершить разбор"
                                    else -> "Завершить урок"
                                }
                                Text(buttonText, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MetaPill(
    icon: ImageVector,
    label: String,
    tint: Color = MaterialTheme.colorScheme.onSurfaceVariant
) {
    Surface(
        shape = RoundedCornerShape(9.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}