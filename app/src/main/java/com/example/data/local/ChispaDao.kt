package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ChispaDao {
    // ── User Languages ──────────────────────────────────────────────────────
    @Query("SELECT * FROM user_languages ORDER BY isActive DESC, code ASC")
    fun observeLanguages(): Flow<List<UserLanguageEntity>>

    @Query("SELECT * FROM user_languages WHERE isActive = 1 LIMIT 1")
    fun observeActiveLanguage(): Flow<UserLanguageEntity?>

    @Query("SELECT * FROM user_languages WHERE isActive = 1 LIMIT 1")
    suspend fun getActiveLanguage(): UserLanguageEntity?

    @Query("SELECT * FROM user_languages WHERE code = :code LIMIT 1")
    suspend fun getLanguage(code: String): UserLanguageEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLanguage(language: UserLanguageEntity)

    @Query("UPDATE user_languages SET isActive = 0")
    suspend fun deactivateAllLanguages()

    @Query("UPDATE user_languages SET isActive = 1 WHERE code = :code")
    suspend fun activateLanguage(code: String)

    // ── Study Lessons ───────────────────────────────────────────────────────
    @Query("SELECT * FROM study_lessons WHERE studyLanguageCode = :code ORDER BY week ASC, day ASC, id ASC")
    fun observeLessons(code: String): Flow<List<StudyLessonEntity>>

    @Query("SELECT COUNT(*) FROM study_lessons WHERE studyLanguageCode = :code")
    suspend fun countLessons(code: String): Int

    @Query("DELETE FROM study_lessons WHERE studyLanguageCode = :code")
    suspend fun deleteLessonsForLanguage(code: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLessons(lessons: List<StudyLessonEntity>)

    @Query("UPDATE study_lessons SET isCompleted = :completed WHERE id = :id")
    suspend fun setLessonCompleted(id: Long, completed: Boolean)

    // ── Flashcards ──────────────────────────────────────────────────────────
    @Query("SELECT * FROM flashcards WHERE studyLanguageCode = :code ORDER BY createdAt DESC")
    fun observeFlashcards(code: String): Flow<List<FlashcardEntity>>

    @Query("SELECT * FROM flashcards WHERE studyLanguageCode = :code AND suspended = 0 AND nextReviewEpochDay <= :todayEpochDay ORDER BY nextReviewEpochDay ASC, id ASC")
    fun observeDueFlashcards(code: String, todayEpochDay: Long): Flow<List<FlashcardEntity>>

    @Query("SELECT COUNT(*) FROM flashcards WHERE studyLanguageCode = :code")
    suspend fun countFlashcards(code: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFlashcard(card: FlashcardEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFlashcards(cards: List<FlashcardEntity>)

    @Update
    suspend fun updateFlashcard(card: FlashcardEntity)

    @Query("DELETE FROM flashcards WHERE id = :id")
    suspend fun deleteFlashcard(id: Long)

    // ── Conversations & Messages ────────────────────────────────────────────
    @Query("SELECT * FROM conversations WHERE studyLanguageCode = :code ORDER BY updatedAt DESC")
    fun observeConversations(code: String): Flow<List<ConversationEntity>>

    @Query("SELECT * FROM conversations WHERE id = :id LIMIT 1")
    suspend fun getConversation(id: Long): ConversationEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertConversation(conversation: ConversationEntity): Long

    @Query("UPDATE conversations SET updatedAt = :timestamp WHERE id = :id")
    suspend fun touchConversation(id: Long, timestamp: Long)

    @Query("DELETE FROM messages WHERE conversationId = :conversationId")
    suspend fun deleteMessagesForConversation(conversationId: Long)

    @Query("DELETE FROM conversations WHERE id = :id")
    suspend fun deleteConversation(id: Long)

    @Query("SELECT * FROM messages WHERE conversationId = :conversationId ORDER BY createdAt ASC, id ASC")
    fun observeMessages(conversationId: Long): Flow<List<MessageEntity>>

    @Query("SELECT * FROM messages WHERE conversationId = :conversationId ORDER BY createdAt ASC, id ASC")
    suspend fun getMessages(conversationId: Long): List<MessageEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: MessageEntity): Long

    // ── Global Tutor Memories ───────────────────────────────────────────────
    @Query("SELECT * FROM tutor_memories ORDER BY createdAt DESC")
    fun observeMemories(): Flow<List<TutorMemoryEntity>>

    @Query("SELECT * FROM tutor_memories ORDER BY createdAt DESC LIMIT 12")
    suspend fun getRecentMemories(): List<TutorMemoryEntity>

    @Query("SELECT * FROM tutor_memories ORDER BY createdAt DESC")
    suspend fun getAllMemories(): List<TutorMemoryEntity>

    @Query("SELECT * FROM user_languages ORDER BY code ASC")
    suspend fun getAllLanguages(): List<UserLanguageEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMemory(memory: TutorMemoryEntity): Long

    @Query("DELETE FROM tutor_memories WHERE id = :id")
    suspend fun deleteMemory(id: Long)
}
