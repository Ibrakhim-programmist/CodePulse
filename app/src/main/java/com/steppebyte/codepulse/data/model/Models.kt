package com.steppebyte.codepulse.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class UserProfile(
    val id: String,
    val username: String,
    @SerialName("avatar_url") val avatarUrl: String? = null,
    val xp: Int = 0,
    @SerialName("streak_days") val streakDays: Int = 0
)

@Serializable
data class Track(
    val id: String,
    val title: String,
    val description: String,
    @SerialName("icon_name") val iconName: String,
    @SerialName("order_index") val orderIndex: Int
)

@Serializable
data class Lesson(
    val id: String,
    @SerialName("track_id") val trackId: String,
    val title: String,
    @SerialName("theory_markdown") val theoryMarkdown: String,
    @SerialName("xp_reward") val xpReward: Int,
    @SerialName("order_index") val orderIndex: Int
)

@Serializable
data class Question(
    val id: String,
    @SerialName("lesson_id") val lessonId: String,
    val type: String,
    @SerialName("code_snippet") val codeSnippet: String? = null,
    val options: List<String>,
    @SerialName("correct_answer") val correctAnswer: String,
    val explanation: String
)

@Serializable
data class UserProgress(
    val id: String? = null,
    @SerialName("user_id") val userId: String,
    @SerialName("lesson_id") val lessonId: String,
    val score: Int
)