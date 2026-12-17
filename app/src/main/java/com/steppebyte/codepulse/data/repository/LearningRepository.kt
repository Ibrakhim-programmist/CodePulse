package com.steppebyte.codepulse.data.repository

import com.steppebyte.codepulse.data.model.Lesson
import com.steppebyte.codepulse.data.model.Question
import com.steppebyte.codepulse.data.model.Track
import com.steppebyte.codepulse.data.model.UserProfile
import com.steppebyte.codepulse.data.model.UserProgress
import com.steppebyte.codepulse.data.remote.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Order
import io.github.jan.supabase.postgrest.rpc
import io.github.jan.supabase.storage.storage
import io.ktor.http.ContentType
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
private data class CompleteLessonRpcParams(
    @SerialName("p_lesson_id") val lessonId: String,
    @SerialName("p_score") val score: Int
)

@Serializable
private data class AddBlitzXpRpcParams(
    @SerialName("p_bonus_xp") val bonusXp: Int
)

@Serializable
private data class MistakeRow(
    @SerialName("user_id") val userId: String,
    @SerialName("question_id") val questionId: String
)

@Serializable
data class RpcRewardResult(
    val xp: Int,
    @SerialName("earned_xp") val earnedXp: Int,
    @SerialName("streak_days") val streakDays: Int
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

    suspend fun completeLessonWithResult(
        lesson: Lesson,
        score: Int
    ): RpcRewardResult {
        currentUserId() ?: throw IllegalStateException("Пользователь не авторизован")
        return client.postgrest.rpc(
            function = "complete_lesson_secure",
            parameters = CompleteLessonRpcParams(
                lessonId = lesson.id,
                score = score
            )
        ).decodeAs<RpcRewardResult>()
    }

    suspend fun completeLesson(
        lesson: Lesson,
        score: Int,
        alreadyCompleted: Boolean,
        currentXp: Int
    ): Int {
        currentUserId() ?: return currentXp
        return completeLessonWithResult(lesson, score).xp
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
        currentUserId() ?: return currentXp
        val result = client.postgrest.rpc(
            function = "add_blitz_xp_secure",
            parameters = AddBlitzXpRpcParams(bonusXp = bonusXp)
        ).decodeAs<RpcRewardResult>()
        return result.xp
    }

    suspend fun uploadAvatar(jpegBytes: ByteArray): String {
        val userId = currentUserId() ?: throw IllegalStateException("Пользователь не авторизован")
        val path = "$userId/avatar.jpg"
        val bucket = client.storage.from("avatars")
        bucket.upload(path = path, data = jpegBytes) {
            upsert = true
            contentType = ContentType.Image.JPEG
        }
        val publicUrl = "${bucket.publicUrl(path)}?v=${System.currentTimeMillis()}"
        client.from("profiles").update({
            set("avatar_url", publicUrl)
        }) {
            filter { eq("id", userId) }
        }
        return publicUrl
    }

    suspend fun getMistakeQuestionIds(): Set<String> {
        val userId = currentUserId() ?: return emptySet()
        return client.from("user_mistakes")
            .select {
                filter { eq("user_id", userId) }
            }
            .decodeList<MistakeRow>()
            .map { it.questionId }
            .toSet()
    }

    suspend fun recordMistake(questionId: String) {
        val userId = currentUserId() ?: return
        client.from("user_mistakes").upsert(
            MistakeRow(
                userId = userId,
                questionId = questionId
            )
        ) {
            onConflict = "user_id,question_id"
        }
    }

    suspend fun removeMistake(questionId: String) {
        val userId = currentUserId() ?: return
        client.from("user_mistakes").delete {
            filter {
                eq("user_id", userId)
                eq("question_id", questionId)
            }
        }
    }
}