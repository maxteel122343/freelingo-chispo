package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        UserLanguageEntity::class,
        StudyLessonEntity::class,
        FlashcardEntity::class,
        ConversationEntity::class,
        MessageEntity::class,
        TutorMemoryEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class ChispaDatabase : RoomDatabase() {
    abstract fun dao(): ChispaDao

    companion object {
        @Volatile
        private var instance: ChispaDatabase? = null

        fun getInstance(context: Context): ChispaDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    ChispaDatabase::class.java,
                    "chispa_local.db",
                ).build().also { instance = it }
            }
    }
}
