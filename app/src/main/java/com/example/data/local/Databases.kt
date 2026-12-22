package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [QuestionEntity::class, TopicEntity::class, ImageAssetEntity::class],
    version = 2,
    exportSchema = false
)
abstract class FreeQuestionDatabase : RoomDatabase() {
    abstract fun questionDao(): QuestionBankDao

    companion object {
        @Volatile
        private var instance: FreeQuestionDatabase? = null

        fun getInstance(context: Context): FreeQuestionDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    FreeQuestionDatabase::class.java,
                    "free_questions.db"
                ).fallbackToDestructiveMigration(dropAllTables = true).build().also { instance = it }
            }
    }
}

@Database(
    entities = [QuestionEntity::class, TopicEntity::class, ImageAssetEntity::class],
    version = 2,
    exportSchema = false
)
abstract class ProQuestionDatabase : RoomDatabase() {
    abstract fun questionDao(): QuestionBankDao

    companion object {
        @Volatile
        private var instance: ProQuestionDatabase? = null

        fun getInstance(context: Context): ProQuestionDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    ProQuestionDatabase::class.java,
                    "pro_questions.db"
                ).fallbackToDestructiveMigration(dropAllTables = true).build().also { instance = it }
            }
    }
}

@Database(
    entities = [
        LocalUserEntity::class,
        TestAttemptEntity::class,
        AttemptAnswerEntity::class,
        StarredQuestionEntity::class,
        RemarkEntity::class,
        TranslationCacheEntity::class,
        PaymentEntity::class,
        ContributionEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class AppUserDatabase : RoomDatabase() {
    abstract fun userDao(): UserDao

    companion object {
        @Volatile
        private var instance: AppUserDatabase? = null

        fun getInstance(context: Context): AppUserDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppUserDatabase::class.java,
                    "app_user.db"
                ).fallbackToDestructiveMigration(dropAllTables = true).build().also { instance = it }
            }
    }
}
