package com.steppebyte.codepulse.data.repository

import com.steppebyte.codepulse.data.model.Lesson
import com.steppebyte.codepulse.data.model.Question
import com.steppebyte.codepulse.data.model.Track
import com.steppebyte.codepulse.data.model.UserProfile
import com.steppebyte.codepulse.data.model.UserProgress
import com.steppebyte.codepulse.data.remote.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Order
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
private data class ProgressPayload(
    @SerialName("user_id") val userId: String,
    @SerialName("lesson_id") val lessonId: String,
    val score: Int
)

class LearningRepository {
    private val client = SupabaseClient.client

    fun currentUserId(): String? = client.auth.currentUserOrNull()?.id

    suspend fun getProfile(): UserProfile? {
        val userId = currentUserId() ?: return null
        return client.from("profiles")
            .select {
                filter { eq("id", userId) }
            }
            .decodeSingleOrNull<UserProfile>()
    }

    suspend fun getTracks(): List<Track> {
        return client.from("tracks")
            .select {
                order("order_index", Order.ASCENDING)
            }
            .decodeList<Track>()
    }

    suspend fun getLessons(): List<Lesson> {
        return client.from("lessons")
            .select {
                order("order_index", Order.ASCENDING)
            }
            .decodeList<Lesson>()
    }

    suspend fun getCompletedLessonIds(): Set<String> {
        val userId = currentUserId() ?: return emptySet()
        return client.from("user_progress")
            .select {
                filter { eq("user_id", userId) }
            }
            .decodeList<UserProgress>()
            .map { it.lessonId }
            .toSet()
    }

    suspend fun getQuestionsForLesson(lessonId: String): List<Question> {
        return client.from("questions")
            .select {
                filter { eq("lesson_id", lessonId) }
            }
            .decodeList<Question>()
    }

    suspend fun completeLesson(
        lesson: Lesson,
        score: Int,
        alreadyCompleted: Boolean,
        currentXp: Int
    ): Int {
        val userId = currentUserId() ?: return currentXp
        client.from("user_progress").upsert(
            ProgressPayload(
                userId = userId,
                lessonId = lesson.id,
                score = score
            )
        ) {
            onConflict = "user_id,lesson_id"
        }

        val earnedXp = if (alreadyCompleted) 10 else lesson.xpReward
        val updatedXp = currentXp + earnedXp

        client.from("profiles").update({
            set("xp", updatedXp)
        }) {
            filter { eq("id", userId) }
        }

        return updatedXp
    }

    suspend fun getAllQuestions(): List<Question> {
        return client.from("questions")
            .select()
            .decodeList<Question>()
    }

    suspend fun getLeaderboard(): List<UserProfile> {
        return client.from("profiles")
            .select {
                order("xp", Order.DESCENDING)
                limit(20)
            }
            .decodeList<UserProfile>()
    }

    suspend fun addBonusXp(bonusXp: Int, currentXp: Int): Int {
        val userId = currentUserId() ?: return currentXp
        val updatedXp = currentXp + bonusXp
        client.from("profiles").update({
            set("xp", updatedXp)
        }) {
            filter { eq("id", userId) }
        }
        return updatedXp
    }

}